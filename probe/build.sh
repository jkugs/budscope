#!/bin/bash
set -eu
cd "$(dirname "$0")"
sdk=${ANDROID_HOME:-$HOME/Android/Sdk}
export PATH="$sdk/build-tools/36.0.0:$PATH"
platform=$sdk/platforms/android-36/android.jar
stdlib="$(dirname "$(readlink -f "$(asdf which kotlinc)")")/../lib/kotlin-stdlib.jar"
mkdir -p out
kotlinc Main.kt TapService.kt TapDetector.kt Solo.kt Controls.kt Rate.kt Tuning.kt AutoStart.kt Click.kt Saved.kt -classpath "$platform" -d out/code.jar
d8 --min-api 33 --lib "$platform" --output out out/code.jar "$stdlib"
aapt package -f -M AndroidManifest.xml -S res -I "$platform" -F out/base.apk
(cd out && zip -q base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android --out out/Budscope.apk out/aligned.apk
apksigner verify out/Budscope.apk
