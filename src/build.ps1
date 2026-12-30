$ErrorActionPreference='Stop'
$PSNativeCommandUseErrorActionPreference=$true
$env:JAVA_HOME=(Resolve-Path jdk17.0.21_1).Path
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$android="android-35/android.jar"
$tools="android-15"
New-Item -ItemType Directory -Force classes,dex | Out-Null
& "$tools/aapt2.exe" compile --dir src/res -o res.zip
& "$tools/aapt2.exe" link -I $android --manifest src/AndroidManifest.xml -A assets -0 gz -o unsigned.apk res.zip
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "android-15/core-lambda-stubs.jar;$android" -d classes src/Setup.java src/Voice.java
jar cf app.jar -C classes .
java -cp "$tools/lib/d8.jar" com.android.tools.r8.D8 --min-api 28 --lib $android --output dex app.jar
jar u0f unsigned.apk -C dex classes.dex lib/arm64-v8a/libvoice.so
& "$tools/zipalign.exe" -f -P 16 4 unsigned.apk aligned.apk
if(!(Test-Path voice.p12)){
 $env:VOICEPASS=[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(24))
 $env:VOICEPASS | Set-Content signing.txt
 keytool -genkeypair -keystore voice.p12 -alias voice -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=TinyASR Voice Local" -storepass:env VOICEPASS
}
$env:VOICEPASS=Get-Content signing.txt
java -jar "$tools/lib/apksigner.jar" sign --ks voice.p12 --ks-pass env:VOICEPASS --v4-signing-enabled false --out TinyASR-Voice.apk aligned.apk
java -jar "$tools/lib/apksigner.jar" verify --verbose TinyASR-Voice.apk
& "$tools/aapt.exe" dump badging TinyASR-Voice.apk | Select-String 'package:|native-code|permission|ime|sdkVersion|launchable'

