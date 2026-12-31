# بناء يلا نشوف وتوقيعه

التطبيق مش بيتبني بـGradle: `build.sh` بينده `aapt2` و`javac` و`d8` و`zipalign` و`apksigner`
على طول. مفيش `app/build.gradle` في الريبو، والإعدادات اللي جراديول كان هياخدها من
`gradle.properties` مكانها هنا: متغيرات بيئة أو `keystore/signing.properties`.

## ١) الأدوات

- JDK 17 (`JAVA_HOME`).
- Android SDK: `platforms/android-34` و`build-tools/34.0.0` (`ANDROID_SDK_ROOT`).
- مكتبات البناء في `libs/` — القايمة كاملة في [BUILD_REQUIREMENTS.md](BUILD_REQUIREMENTS.md).
  بتنزّل من Google Maven وMaven Central؛ لو المكتبة AAR، فك `classes.jar` في `libs/`،
  و`res/` بتاعها في `libres/<اسم المكتبة>/`.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK_ROOT=/path/to/android-sdk
```

## ٢) مفتاح التوقيع

المفتاح مش في الريبو (الريبو عام). تفاصيل ليه، والبصمة المثبتة، وطريقة الاسترجاع من
خزنة Instinct: [keystore/README.md](keystore/README.md).

```bash
export KSPASS='...'                       # من الحقل storepass في الخزنة
keystore/restore.sh /path/to/base64.txt   # يعمل keystore/keystore.jks ويتأكد من البصمة
```

أو حط بياناتك المحلية في `keystore/signing.properties` (مش بيتحفظ على الريبو):

```bash
cp keystore/signing.properties.example keystore/signing.properties
# عدّل KS و ALIAS و KSPASS و KEYPASS
```

`build.sh` بيقرأ الملف ده لو موجود، ومتغيرات البيئة بتغلب عليه.

## ٣) البناء

```bash
ENGINE=vlc ABIS=arm64-v8a OUT=dist/shuf-0.6.6-66-arm64.apk ./build.sh
```

- `ENGINE`: `vlc` (الافتراضي، نفس اللي بيتنشر) أو `exo` (نسخة بدون مكتبات VLC).
- `ABIS`: المساحات اللي بتتحط في الـAPK، الافتراضي `arm64-v8a armeabi-v7a`.
- `OUT`: مسار الملف الناتج.

## ٤) التوقيع والتحقق

آخر خطوة في `build.sh` بتوقّع بـ`apksigner` وبعدها بتقارن شهادة الملف بالبصمة المثبتة في
`keystore/fingerprint.txt`:

```
b7b4cc72dc6501778fa6b1a065033e7bd2e5cb9d74688575ed471f850a0220a8
```

لو الشهادة مختلفة، البناء بيفشل والملف بيتشال — عشان ما تطلعش نسخة مش هتتثبت فوق اللي
على موبايل محمد. للتحقق اليدوي:

```bash
$ANDROID_SDK_ROOT/build-tools/34.0.0/apksigner verify --print-certs dist/shuf-0.6.6-66-arm64.apk
```

## ٥) ملاحظة

بناء الـAPK وفحص توقيعه مش بديل عن تجربة التطبيق على موبايل.
