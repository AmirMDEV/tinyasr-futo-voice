$bin="android-ndk-r27d/toolchains/llvm/prebuilt/windows-x86_64/bin"
& "$bin/clang.exe" --target=aarch64-linux-android28 -shared -fPIC -O3 -Itinyasr/include src/bridge.c tinyasr/target/aarch64-linux-android/release/libtinyasr.a -lm -ldl -llog '-Wl,-z,defs,-z,max-page-size=16384,--gc-sections,--exclude-libs,ALL' -s -o lib/arm64-v8a/libvoice.so
