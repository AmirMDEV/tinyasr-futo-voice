# TinyASR Voice

[Download the signed APK](https://github.com/AmirMDEV/tinyasr-futo-voice/releases/download/v1.0.0/TinyASR-Voice.apk) · [SHA-256 checksum](https://github.com/AmirMDEV/tinyasr-futo-voice/releases/download/v1.0.0/SHA256SUMS)

## Install and dictate

This independent Android voice input method runs locally on ARM64 Android 9+.
It uses FUTO Keyboard's external engine option. No FUTO code is bundled.
Open TinyASR Voice, grant microphone access and enable the input method.
Keep FUTO as your keyboard. In FUTO Keyboard settings choose Voice Input >
External engine > TinyASR Voice. Tap the microphone, select EN, 日本語,
简体 or 繁體, tap Record, wait for Listening, speak, then tap Insert.
Cancel discards the recording. Speech is processed in memory. The app
saves language choice and unpacks each model privately on first use.
Android can show a general keyboard trust warning when enabling an IME.
The app has RECORD_AUDIO permission and no INTERNET permission.

## Rebuild on Windows (PowerShell 7.4+)

Extract this archive in a new directory and run commands from that directory.
Place JDK 17 in jdk17.0.21_1, Android platform 35 in android-35,
Android Build Tools 35.0.1 in android-15 and NDK r27d in android-ndk-r27d.
Adjust paths in src/build.ps1 and src/native.ps1 if necessary.
Install Rust stable with rustup. The original build used Rust 1.101.0.

```powershell
git clone https://github.com/dkaraush/tinyasr
git -C tinyasr checkout c2e03f26442ab2e4b9e14c3919a85eede2f86d84
rustup target add aarch64-linux-android
cargo build --manifest-path tinyasr/Cargo.toml --release --features c-api --target aarch64-linux-android
New-Item -ItemType Directory -Force lib/arm64-v8a,assets
Copy-Item tinyasr/models/en-ru-uk.tzf.gz,tinyasr/models/ja.tzf.gz,tinyasr/models/zh.tzf.gz,tinyasr/models/silero_vad.onnx.gz,tinyasr/LICENSE,SILERO_LICENSE assets
./src/native.ps1
./src/build.ps1
```

The build creates its own local signing key and password file. Keep both
private. A rebuild with a different signature requires uninstalling the
previous TinyASR Voice package first. Leave FUTO Keyboard installed.

## Testing

Model smoke test: node speech.cjs with 16 kHz mono signed PCM16 WAV files
hello.wav, ja.wav and zh.wav in the working directory. This exercises the
upstream WebAssembly API against the same assets, not the Android runtime.
For device testing, check cancellation during loading and recording, return
to FUTO, and insertion into a plain text editor in each language.

## Credits

TinyASR library and models by dkaraush and contributors, Apache-2.0.
https://github.com/dkaraush/tinyasr
Silero VAD by Silero Team, MIT. https://github.com/snakers4/silero-vad
See LICENSE and SILERO_LICENSE. The original companion code in src is
also available under Apache-2.0.


