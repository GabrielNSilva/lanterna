#!/usr/bin/env bash
# Gradle-free build: aapt2 + javac + d8 + zipalign + apksigner.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
BT="$SDK/build-tools/33.0.1"
PLATFORM="$SDK/platforms/android-34/android.jar"
OUT=build

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes"

echo "[1/6] aapt2 compile/link"
"$BT/aapt2" compile --dir app/res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/lanterna-unsigned.apk" -I "$PLATFORM" \
    --manifest app/AndroidManifest.xml --java "$OUT/gen" "$OUT/res.zip"

echo "[2/6] javac"
javac --release 8 -classpath "$PLATFORM" -nowarn \
    -d "$OUT/classes" $(find app/src "$OUT/gen" -name '*.java')

echo "[3/6] d8"
"$BT/d8" --release --lib "$PLATFORM" --min-api 26 \
    --output "$OUT" $(find "$OUT/classes" -name '*.class')

echo "[4/6] packaging dex"
(cd "$OUT" && zip -qj lanterna-unsigned.apk classes.dex)

echo "[5/6] zipalign"
"$BT/zipalign" -f -p 4 "$OUT/lanterna-unsigned.apk" "$OUT/lanterna-aligned.apk"

echo "[6/6] signing"
KS=release.keystore
if [ ! -f "$KS" ]; then
    keytool -genkeypair -keystore "$KS" -alias lanterna -keyalg RSA -keysize 2048 \
        -validity 10950 -storepass lanterna -keypass lanterna -dname "CN=Lanterna OSS"
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:lanterna --out Lanterna.apk "$OUT/lanterna-aligned.apk"
"$BT/apksigner" verify Lanterna.apk

echo "OK -> Lanterna.apk ($(du -h Lanterna.apk | cut -f1 | tr -d ' '))"
