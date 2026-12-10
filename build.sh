#!/bin/bash
# Manual Android build: aapt2 + javac + d8 + zipalign + apksigner (no Gradle).
set -e
export JAVA_HOME=${JAVA_HOME:-/home/sandbox/jdk17}
export PATH=$JAVA_HOME/bin:$PATH
SDK=/home/sandbox/android-sdk
BT=$SDK/build-tools/34.0.0
PLAT=$SDK/platforms/android-34/android.jar
APP=$(cd "$(dirname "$0")" && pwd)
OUT=${OUT:-/downloads/shuf-0.0.2.apk}
cd "$APP"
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
javac -encoding UTF-8 -source 11 -target 11 -nowarn -classpath "$CP" -d build/classes \
  $(find src build/gen -name '*.java')

echo "[4/6] d8"
LIBS=$(ls libs/*.jar)
$BT/d8 --lib "$PLAT" --min-api 24 --output build/dex \
  $(find build/classes -name '*.class') $LIBS

echo "[5/6] package"
cp build/app.unsigned.apk build/app.apk
(cd build/dex && zip -q -j ../app.apk classes.dex)
$BT/zipalign -f 4 build/app.apk build/app.aligned.apk

echo "[6/6] sign"
KS=${KS:-/home/sandbox/keystore.jks}
if [ ! -f "$KS" ]; then
  $JAVA_HOME/bin/keytool -genkeypair -keystore "$KS" -alias shuf -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass android -keypass android -dname "CN=Shuf, O=Shuf, C=EG" >/dev/null 2>&1
fi
$BT/apksigner sign --ks "$KS" --ks-pass pass:android --key-pass pass:android --out "$OUT" build/app.aligned.apk
$BT/apksigner verify --print-certs "$OUT" | head -4
ls -l "$OUT"
