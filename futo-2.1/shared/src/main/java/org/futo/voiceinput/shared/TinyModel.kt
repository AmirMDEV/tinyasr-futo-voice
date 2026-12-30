package org.futo.voiceinput.shared

import android.content.Context
import java.io.File

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import local.tinyvoice.Voice
import org.futo.voiceinput.shared.types.*
import org.futo.voiceinput.shared.ggml.WhisperGGML
import org.json.JSONArray

private val engineLock = Mutex()

class TinyModel(val script: String, override val name: Int) : ModelLoader {
    override val id = "tinyasr-$script"
    override val legacyId = LegacyId.None
    override val caps = ModelCapabilities(
        setOf(Language.English, Language.Japanese, Language.Chinese),
        supportsLanguageDetection = false, supportsPersonalDict = false, supportsStreaming = true
    )
    override fun key(context: Context) = id
    override fun exists(context: Context) = true
    override fun getRequiredDownloadList(context: Context, forUpgrade: Boolean) = emptyList<String>()
    override fun loadGGML(context: Context): WhisperGGML = error("TinyASR uses its native session")

    private fun extract(context: Context, asset: String): String {
        val dst = File(context.noBackupFilesDir, "tiny-c2e03f2-$asset")
        if (!dst.isFile) {
            val tmp = File(dst.path + ".tmp")
            try {
                context.assets.open(asset).use { input ->
                    tmp.outputStream().use { input.copyTo(it, 65536) }
                }
                check(tmp.renameTo(dst))
            } finally { tmp.delete() }
        }
        return dst.path
    }

    private fun StringBuilder.words(list: JSONArray?) {
        if (list == null) return
        for (i in 0 until list.length()) {
            val word = list.getJSONObject(i)
            if (isNotEmpty() && !word.optBoolean("join")) append(' ')
            append(word.getString("text"))
        }
    }

    suspend fun transcribe(context: Context, language: Language, audio: Flow<FloatArray>,
                           callback: ModelInferenceCallback): String = engineLock.withLock {
        val (file, code) = when (language) {
            Language.English -> "en-ru-uk" to "en"
            Language.Japanese -> "ja" to "ja"
            Language.Chinese -> "zh" to script
            else -> error("Unsupported TinyASR language")
        }
        val model = Voice.load(extract(context, "$file.tzf"), extract(context, "silero_vad.onnx"))
        try {
            currentCoroutineContext().ensureActive()
            val session = Voice.begin(model, code)
            try {
                val finalText = StringBuilder()
                val pcm = ShortArray(1600)
                suspend fun process(count: Int) {
                    currentCoroutineContext().ensureActive()
                    val events = JSONArray(String(Voice.feed(session, pcm, count), Charsets.UTF_8))
                    var shown: StringBuilder? = null
                    for (i in 0 until events.length()) {
                        val e = events.getJSONObject(i)
                        when (val type = e.getString("type")) {
                            "commit", "replace" -> {
                                if (type == "replace") finalText.clear()
                                finalText.words(e.getJSONArray("words"))
                                shown = finalText
                            }
                            "partial" -> shown = StringBuilder(finalText).apply {
                                words(e.optJSONArray("open"))
                                words(e.optJSONArray("tail"))
                            }
                        }
                    }
                    val result = shown?.toString()
                    if (count > 0 && !result.isNullOrBlank()) withContext(Dispatchers.Main) {
                        callback.partialResult(result)
                    }
                }
                audio.collect { block ->
                    for (offset in block.indices step pcm.size) {
                        val size = minOf(pcm.size, block.size - offset)
                        for (i in 0 until size) pcm[i] = (block[offset+i]*32767f).toInt().coerceIn(-32768,32767).toShort()
                        process(size)
                    }
                }
                process(0)
                finalText.toString().trim()
            } finally { Voice.closeSession(session) }
        } finally { Voice.unload(model) }
    }
}

