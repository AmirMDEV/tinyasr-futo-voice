# TinyASR · FUTO Voice 2.1

This is a modified, independently signed build for personal use. Based on
https://github.com/futo-org/voice-input/tree/v2.1 (afd4b508) with its F-Droid flavor.
FUTO Source First License 1.0 and upstream notices are in LICENSE.md and README.md.
TinyASR source is from https://github.com/dkaraush/tinyasr at
c2e03f26442ab2e4b9e14c3919a85eede2f86d84 (native/LICENSE).
See app/src/main/assets for Silero VAD and additional notices.

## Setup

Install TinyASR-FUTO-2.1.apk on Android 9+ ARM64. Open TinyASR · FUTO Voice 2.1,
grant microphone access and enable the input method. Use FUTO Keyboard as the
default keyboard. Select TinyASR · FUTO Voice 2.1 under Voice Input > External
engine in FUTO Keyboard. This package is local.tinyvoice.futo. It can coexist
with the official app and the older companion.

Tap the keyboard microphone and pick English, Japanese or Chinese. Dictate and
tap to finish, or allow silence detection. For Traditional Chinese, choose
TinyASR · EN / 日本語 / 繁體中文 in the app's multilingual model settings.
For English, keep the separate English model disabled to use the multilingual
selection. TinyASR uses manual language selection, no personal dictionary.
All three TinyASR models run locally. The app retains the upstream internet
permission for other model downloads and payment functionality.

## Build from this directory

Use a short Windows path, Android SDK 36 with build tools 36, JDK 21, PowerShell
and the included Gradle wrapper. Set ANDROID_HOME and JAVA_HOME. The TinyASR models are included in app/src/main/assets. Android unpacks the .gz files at build time.

    $env:VERSION_CODE='376'
    $env:VERSION_NAME='v2.1-tinyasr'
    ./gradlew.bat :app:assembleFDroidRelease

Gradle retrieves the upstream asr4all model. The release output is unsigned.
Use zipalign and apksigner with your own Android key. A different signing
certificate requires uninstalling the previous modified build before installing.

The included FUTO native libraries are from the upstream v2.1 build 375 APK,
with vad-release.aar from the pinned android-libs submodule. TinyASR's libvoice.so
is included, built using Rust 1.101.0, Android NDK r27d and the following commands
from the native directory, with the NDK LLVM bin directory on PATH.

    rustup target add aarch64-linux-android
    cargo build --release --features c-api --target aarch64-linux-android
    clang.exe --target=aarch64-linux-android28 -shared -fPIC -O3 -Iinclude bridge.c target/aarch64-linux-android/release/libtinyasr.a -lm -ldl -llog "-Wl,-z,defs,-z,max-page-size=16384,--gc-sections,--exclude-libs,ALL" -s -o ../app/src/main/jniLibs/arm64-v8a/libvoice.so

Test speech.cjs with upstream tinyasr/web/tinyasr.wasm, model files in assets/
and 16 kHz PCM16 mono hello.wav, ja.wav and zh.wav. This checks model output
using WebAssembly. Device tests still needed for FUTO switching, repeated
sessions, cancellation and text insertion.

