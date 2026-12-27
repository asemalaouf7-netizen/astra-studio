#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${SDK_DIR:-$PWD/sdk}"
BT="${ANDROID_BUILDTOOLS:-$SDK/android-15}"
PLAT="${ANDROID_JAR:-$SDK/android-35/android.jar}"
ECJ="${ECJ_JAR:-$PWD/downloads/ecj.jar}"
mkdir -p build/classes build/dex build/generated deliverables
"$BT/aapt2" compile --dir src/res -o build/compiled.zip
"$BT/aapt2" link -I "$PLAT" --manifest src/AndroidManifest.xml --java build/generated -o build/resources.apk build/compiled.zip
java -jar "$ECJ" -proc:none -source 1.8 -target 1.8 -bootclasspath "$PLAT:$BT/core-lambda-stubs.jar" -d build/classes $(find src/java build/generated -name '*.java')
(cd build/classes && zip -q -r ../classes.jar .)
"$BT/d8" --min-api 26 --lib "$PLAT" --output build/dex build/classes.jar
cp build/resources.apk build/unaligned.apk
zip -q -j build/unaligned.apk build/dex/classes.dex
"$BT/zipalign" -f -p 4 build/unaligned.apk build/aligned.apk
if [ "${ASTRA_UNSIGNED:-0}" = "1" ]; then
    "$BT/zipalign" -c -p 4 build/aligned.apk
    echo "Unsigned source-review APK: build/aligned.apk"
    exit 0
fi
KEYSTORE="${ASTRA_KEYSTORE:-$PWD/build/private-signing/astra-studio.p12}"
KEYPASS="${ASTRA_KEYPASS_FILE:-$PWD/build/private-signing/signing.pass}"
test -f "$KEYSTORE" && test -f "$KEYPASS" || { echo "Signing credential unavailable; refusing to replace it"; exit 1; }
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass file:"$KEYPASS" --ks-key-alias astra-studio --out deliverables/Astra-Studio-v0.6.1-preview.apk build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs deliverables/Astra-Studio-v0.6.1-preview.apk
"$BT/zipalign" -c -p 4 deliverables/Astra-Studio-v0.6.1-preview.apk
"$BT/aapt" dump badging deliverables/Astra-Studio-v0.6.1-preview.apk
"$BT/aapt" dump permissions deliverables/Astra-Studio-v0.6.1-preview.apk
sha256sum deliverables/Astra-Studio-v0.6.1-preview.apk
