#!/bin/sh
# 手工构建链：aapt2 / javac / d8 / zipalign / apksigner
set -e

: "${ANDROID_HOME:?set ANDROID_HOME}"
: "${JAVA_HOME:?set JAVA_HOME}"

BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
VERSION_CODE=23
VERSION_NAME=3.2
ROOT=$(cd "$(dirname "$0")" && pwd)
WORK=$(mktemp -d)
OUT="$ROOT/dist"
mkdir -p "$OUT"

cd "$ROOT/app"
"$BT/aapt2" compile --dir res -o "$WORK/res.zip"
"$BT/aapt2" link -o "$WORK/base.apk" -I "$AJ" \
  --manifest AndroidManifest.xml -R "$WORK/res.zip" -A assets \
  --java "$WORK/gen" --min-sdk-version 24 --target-sdk-version 34 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME"

mkdir -p "$WORK/classes" "$WORK/dex"
"$JAVA_HOME/bin/javac" -nowarn -source 8 -target 8 -bootclasspath "$AJ" -cp "$AJ" \
  -d "$WORK/classes" java/com/as/autostart/MainActivity.java "$WORK/gen/com/as/autostart/R.java"

"$BT/d8" --lib "$AJ" --min-api 24 --output "$WORK/dex" $(find "$WORK/classes" -name '*.class')
cp "$WORK/base.apk" "$WORK/app.apk"
(cd "$WORK/dex" && zip -q -X "$WORK/app.apk" classes.dex)
"$BT/zipalign" -f 4 "$WORK/app.apk" "$WORK/aligned.apk"

KS="$ROOT/keystore/as.jks"
if [ -f "$KS" ]; then
  "$BT/apksigner" sign --min-sdk-version 21 --ks "$KS" --ks-key-alias key \
    --ks-pass pass:as123456 --key-pass pass:as123456 \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --out "$OUT/AutoStartManager-$VERSION_NAME.apk" "$WORK/aligned.apk"
else
  cp "$WORK/aligned.apk" "$OUT/AutoStartManager-$VERSION_NAME-unsigned.apk"
  echo "keystore/as.jks 不存在，输出未签名包"
fi

echo "产物：$OUT"
