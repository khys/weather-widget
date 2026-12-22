#!/bin/bash
# Play Console 内部テスト用 AAB を手作業で作るスクリプト。
# 先に build-manual.sh を実行して dex とコンパイル済みリソースを用意すること。
# 生成物: WeatherWidget.aab（統一鍵で署名。Play ではアップロード鍵として使う想定）
# バージョン: versionCode 18 / versionName 0.6.1 (AndroidManifest / build-manual.sh と合わせて変更)
set -e
cd "$(dirname "$0")"
TC="${ANDROID_TOOLCHAIN:-$HOME/workspace/android-toolchain}"
export JAVA_HOME="${JAVA_HOME:-$TC/jdk}"
BT="$TC/sdk/build-tools/36.0.0"
AJAR="$TC/sdk/platforms/android-36/android.jar"
PATH="$JAVA_HOME/bin:$BT:$PATH"
OUT=build-manual
AAB_OUT=build-aab
BUNDLETOOL="$TC/dl/bundletool-all-1.18.3.jar"

if [ ! -f "$OUT/dex/classes.dex" ] || [ ! -f "$OUT/res.zip" ]; then
  echo "ERROR: run build-manual.sh first" >&2
  exit 1
fi
if [ ! -f "$BUNDLETOOL" ]; then
  echo "ERROR: bundletool not found: $BUNDLETOOL" >&2
  exit 1
fi

rm -rf "$AAB_OUT"; mkdir -p "$AAB_OUT/base/manifest" "$AAB_OUT/base/dex"

echo "[1/4] aapt2 link (proto format)"
aapt2 link --proto-format -o "$AAB_OUT/proto.apk" -I "$AJAR" \
  --manifest app/src/main/AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 36 \
  --version-code 18 --version-name 0.6.1 --auto-add-overlay \
  "$OUT/res.zip"

echo "[2/4] assemble base module"
(cd "$AAB_OUT" && unzip -q -o proto.apk -d proto && \
  mv proto/AndroidManifest.xml base/manifest/AndroidManifest.xml && \
  mv proto/res base/res && mv proto/resources.pb base/resources.pb)
cp "$OUT/dex/classes"*.dex "$AAB_OUT/base/dex/"
(cd "$AAB_OUT/base" && zip -q -r ../base.zip .)

echo "[3/4] bundletool build-bundle + validate"
java -jar "$BUNDLETOOL" build-bundle --modules="$AAB_OUT/base.zip" \
  --output="$AAB_OUT/unsigned.aab" --overwrite
java -jar "$BUNDLETOOL" validate --bundle="$AAB_OUT/unsigned.aab"

echo "[4/4] sign (unified key as upload key)"
UNIFIED_KS="${MUSE_UNIFIED_KS:-$HOME/workspace/signing/muse-unified.keystore}"
UNIFIED_PW_FILE="${MUSE_UNIFIED_PW_FILE:-$HOME/workspace/signing/.keystore-password}"
if [ ! -f "$UNIFIED_KS" ] || [ ! -f "$UNIFIED_PW_FILE" ]; then
  echo "ERROR: unified signing key not found: $UNIFIED_KS" >&2
  exit 1
fi
MUSE_KS_PASS="$(head -n 1 "$UNIFIED_PW_FILE")"
export MUSE_KS_PASS
cp "$AAB_OUT/unsigned.aab" WeatherWidget.aab
jarsigner -keystore "$UNIFIED_KS" -storepass:env MUSE_KS_PASS \
  -keypass:env MUSE_KS_PASS -sigalg SHA256withRSA -digestalg SHA-256 \
  WeatherWidget.aab muse
unset MUSE_KS_PASS
jarsigner -verify WeatherWidget.aab
java -jar "$BUNDLETOOL" validate --bundle=WeatherWidget.aab
ls -la WeatherWidget.aab
