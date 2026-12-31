#!/bin/bash
# Manual Android build: aapt2 + javac + d8 + zipalign + apksigner (no Gradle).
set -e
export JAVA_HOME=${JAVA_HOME:-/home/sandbox/jdk17}
export PATH=$JAVA_HOME/bin:$PATH
SDK=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/android-sdk}}
BT=$SDK/build-tools/34.0.0
PLAT=$SDK/platforms/android-34/android.jar
APP=$(cd "$(dirname "$0")" && pwd)
OUT=${OUT:-$APP/dist/shuf-0.0.10.apk}
mkdir -p "$(dirname "$OUT")"
shopt -s nullglob
cd "$APP"
if [ ! -x "$BT/aapt2" ] || [ ! -r "$PLAT" ]; then
  printf '%s\n' 'Android SDK platform 34 and build-tools 34.0.0 are required.' >&2
  exit 1
fi
ENGINE=${ENGINE:-vlc}
jars=()
for j in libs/*.jar; do
  if [ "$ENGINE" = "exo" ] && [ "$(basename "$j")" = "libvlc.jar" ]; then continue; fi
  # ffmpeg ships arm64 only: no jar where its libraries are not packaged
  if [ "$(basename "$j")" = "ffmpegkit.jar" ] && { [ "$ENGINE" = "exo" ] || [ "$ABIS" = "armeabi-v7a" ]; }; then continue; fi
  jars+=("$j")
done
if [ "${#jars[@]}" -eq 0 ]; then
  printf '%s\n' 'Missing dependencies: see BUILD_REQUIREMENTS.md.' >&2
  exit 1
fi
rm -rf build && mkdir -p build/flat build/classes build/dex build/gen

echo "[1/6] resources"
$BT/aapt2 compile --dir res -o build/res.zip
mkdir -p build/flat/app && unzip -q -o build/res.zip -d build/flat/app
for d in libres/*/; do
  n=$(basename "$d")
  $BT/aapt2 compile --dir "$d" -o "build/lib_$n.zip"
  mkdir -p "build/flat/$n"
  unzip -q -o "build/lib_$n.zip" -d "build/flat/$n"
done

echo "[2/6] link"
EXTRAS=""
for p in androidx.media3.exoplayer androidx.media3.exoplayer.hls androidx.media3.common \
         androidx.media3.datasource androidx.media3.extractor androidx.media3.container \
         androidx.media3.decoder androidx.media3.database androidx.core androidx.lifecycle; do
  EXTRAS="$EXTRAS --extra-packages $p"
done
$BT/aapt2 link -o build/app.unsigned.apk -I "$PLAT" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 24 --target-sdk-version 34 --auto-add-overlay $EXTRAS \
  $(find build/flat -name '*.flat')

echo "[3/6] javac"
CP="$PLAT"
for j in libs/*.jar; do CP="$CP:$j"; done
if [ ! -d "engine/$ENGINE" ]; then
  printf '%s\n' "Unknown engine: $ENGINE (use vlc or exo)." >&2
  exit 1
fi
javac -encoding UTF-8 -source 11 -target 11 -nowarn -classpath "$CP" -d build/classes \
  $(find src build/gen -name '*.java') $(find "engine/$ENGINE" -name '*.java')

echo "[4/6] d8"
$BT/d8 --lib "$PLAT" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class') "${jars[@]}"

echo "[5/6] package"
cp build/app.unsigned.apk build/app.apk
(cd build/dex && zip -q -j ../app.apk classes.dex)
# native libraries (libVLC): package only the ABIs we ship, so one APK stays small
if [ "$ENGINE" = "vlc" ]; then
for abi in ${ABIS:-arm64-v8a armeabi-v7a}; do
  if [ -d "jni/$abi" ]; then
    rm -rf "build/lib"; mkdir -p "build/lib"
    cp -r "jni/$abi" "build/lib/$abi"
    (cd build && zip -q -y -r app.apk "lib/$abi")
  fi
done
fi
$BT/zipalign -f 4 build/app.apk build/app.aligned.apk

echo "[6/6] sign"
# بيانات التوقيع: متغيرات البيئة أولًا، وبعدها keystore/signing.properties (ملف محلي مش على الريبو)
if [ -f keystore/signing.properties ]; then
  # shellcheck disable=SC1091
  . keystore/signing.properties
fi
KS=${KS:-$APP/keystore/keystore.jks}
ALIAS=${ALIAS:-shuf}
if [ ! -r "$KS" ]; then
  printf '%s\n' "Set KS to the signing keystore (see BUILD.md, قسم التوقيع)." >&2
  exit 1
fi
: "${KSPASS:?Set KSPASS to the keystore password (see BUILD.md)}"
KEYPASS=${KEYPASS:-$KSPASS}
export KSPASS KEYPASS
$BT/apksigner sign --ks "$KS" --ks-key-alias "$ALIAS" --ks-pass env:KSPASS --key-pass env:KEYPASS \
  --out "$OUT" build/app.aligned.apk
$BT/apksigner verify --print-certs "$OUT"

# بصمة الشهادة: البناء بيفشل لو المفتاح اتغير، عشان التحديث فوق النسخ القديمة يفضل شغال
PINNED=$(tr -d '[:space:]' < "$APP/keystore/fingerprint.txt" | tr 'A-Z' 'a-z')
SIGNED=$($BT/apksigner verify --print-certs "$OUT" | awk -F': ' '/SHA-256 digest/ {print $2; exit}' | tr 'A-Z' 'a-z')
if [ "$SIGNED" != "$PINNED" ]; then
  printf '%s\n' "خطأ: الشهادة اللي اتوقّع بيها الملف ($SIGNED) مش نفس الشهادة المثبتة ($PINNED)." \
    "الملف اتبنى بمفتاح غلط ومش هيتثبت فوق النسخة القديمة." >&2
  rm -f "$OUT"
  exit 1
fi
printf '%s\n' "التوقيع مطابق للبصمة المثبتة: $SIGNED"
ls -l "$OUT"
