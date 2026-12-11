# بناء يلا نشوف 0.0.7

الأرشيف فيه السورس والموارد وسكريبت البناء. لا يحتوي على SDK أو مفتاح التوقيع أو حساب أو كلمة مرور أو مفتاح TMDB. نزّل مكتبات البناء من Google Maven وMaven Central، مش من أرشيف التطبيق.

- JDK 17، وAndroid SDK Platform 34 وBuild-Tools 34.0.0.
- الملفات التالية هي نسخ الاعتماديات المستخدمة لبناء النسخة. لو المكتبة بصيغة AAR، فك `classes.jar` في `libs/` باسم المكتبة، وفك `res/` لمجلدها الخاص داخل `libres/`. لو المكتبة JAR، ضعها كما هي في `libs/`.

```text
annotation-1.3.0.jar
annotation-experimental-1.3.1.jar
checker-qual-3.42.0.jar
collection-1.2.0.jar
core-1.8.0.jar
core-common-2.1.0.jar
error_prone_annotations-2.23.0.jar
exifinterface-1.3.6.jar
failureaccess-1.0.2.jar
guava-33.0.0-android.jar
j2objc-annotations-3.0.0.jar
jsr305-3.0.2.jar
lifecycle-common-2.3.1.jar
lifecycle-runtime-2.3.1.jar
media3-common-1.4.1.jar
media3-container-1.4.1.jar
media3-database-1.4.1.jar
media3-datasource-1.4.1.jar
media3-decoder-1.4.1.jar
media3-exoplayer-1.4.1.jar
media3-exoplayer-hls-1.4.1.jar
media3-extractor-1.4.1.jar
versionedparcelable-1.1.1.jar
```

اضبط `JAVA_HOME` و`ANDROID_SDK_ROOT` حسب مكان الأدوات عندك. استخدم مفتاح توقيعك الخاص. التحديث فوق النسخة الموقعة الحالية يتطلب المفتاح نفسه، وهو غير موجود في الأرشيف.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_SDK_ROOT=/path/to/android-sdk
export KS=/path/to/keystore.jks
read -rsp 'Keystore password: ' KSPASS; echo
export KSPASS
# إذا كانت كلمة مرور المفتاح مختلفة، عيّن متغير KEYPASS أيضًا.
./build.sh
unset KSPASS KEYPASS
```

الناتج الافتراضي: `dist/shuf-0.0.7.apk`. لتغيير المسار استخدم `OUT`. بناء الـAPK وفحص توقيعه لا يغني عن اختبار التطبيق على موبايل.
