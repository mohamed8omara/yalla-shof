# يلا نشوف · Yalla Nshof

<p align="center"><img src="assets/logo.png" alt="يلا نشوف" width="160"></p>

مشغّل IPTV عربي لأندرويد — Xtream Codes و M3U، واجهة عربية RTL، ويعمل على الموبايل والأندرويد تي في.

An Arabic-first Android IPTV player for Xtream Codes and M3U sources. Full RTL interface, phone and Android TV layouts.

---

## العربية

### المميزات

- إضافة مصادر تشغيل: حساب Xtream Codes (سيرفر + مستخدم + كلمة مرور) أو رابط M3U.
- بيانات المصادر متخزنة مشفّرة على الجهاز (AES-GCM بمفتاح من Android Keystore)، والتطبيق يتصل بمزوّد المصدر، ولو فعّلت TMDB ممكن يطلب بيانات الأفلام والمسلسلات منه.
- قايمة قنوات بأقسامها، بحث، مفضلة، وأرقام قنوات.
- معاينة لايف صامتة داخل شاشة القنوات، مع «دلوقتي» و«بعد كده» من دليل البرامج لو المصدر بيوفّره.
- مشغل كامل الشاشة على Media3/ExoPlayer: تشغيل/إيقاف، تقديم وتأخير، اختيار مسار الصوت، اختيار الجودة، نسب العرض، مفضلة.
- **نمط البث**: تلقائي / MPEGTS (.ts) / HLS (.m3u8)، في الإعدادات والمشغل.
- تعامل مرن مع الـscheme: مفيش فرض https، ولو اللينك فشل بخطأ TLS بيتجرب الـscheme التاني مرة واحدة ويتحفظ اللي نجح.
- واجهة عربية RTL بالكامل، وثيم داكن، ودعم D-pad والتركيز على الأندرويد تي في.
- مدير تحميل بقطع واستكمال من يوميات كل جزء، ومجلد تحميل يختاره المستخدم، وتحميل من أي لينك تلصقه (m3u8 أو mp4 أو أي رابط مباشر).
- كل ملف بيكتمل بيتحوّل لـ MP4 أوتوماتيك بـremux (نسخ المسارات من غير إعادة ترميز)؛ ولو الصيغة مش بتنفع معاها MP4 الملف بيفضل زي ما هو ويفتح عادي.
- شاشة «حسابي» فيها مفتاح TMDB ظاهر مع حالته.
- شاشة تنويه مسؤولية عند أول تشغيل، ومن الإعدادات، وفي «حول التطبيق».

### المتطلبات

- أندرويد 7.0 (API 24) أو أحدث.
- JDK 17، وAndroid SDK فيه build-tools 34.0.0 وplatform android-34.

### البناء

المشروع بيتبني بأدوات الـSDK مباشرة (`aapt2` + `javac` + `d8` + `apksigner`) من غير Gradle:

```bash
# 1) نزّل مكتبات Media3 1.4.1 (AAR) من Maven Central وفكّها:
#    androidx.media3:media3-exoplayer, media3-exoplayer-hls, media3-common,
#    media3-datasource, media3-extractor, media3-container, media3-decoder,
#    media3-database  (الإصدار 1.4.1)
#    وحطّ ملفات الـjar في libs/ والـres المفكوكة في libres/<lib>/
# 2) عدّل المسارات في أعلى build.sh (JDK / SDK / keystore)
./build.sh
```

الـ`build.sh` بيعمل: تجميع الموارد، ربطها مع موارد المكتبات، تجميع الجافا، d8، تجميع الـAPK، والتوقيع. الناتج `shuf-<version>.apk`.


### نسختان: محرك كامل ومحرك خفيف

نفس الكود بيطلع نسختين، والفرق في المحرك بس (اختيار وقت البناء):

```bash
ENGINE=vlc ABIS=arm64-v8a ./build.sh        # نسخة libVLC (كل الصيغ + ترجمة خارجية وترميز وتزامن + HW/SW)
ENGINE=exo ABIS=arm64-v8a ./build.sh        # نسخة خفيفة Media3/ExoPlayer (من غير أي مكتبات أصلية)
```

- نسخة libVLC: arm64-v8a ≈ 24.5 ميجا · armeabi-v7a ≈ 21.8 ميجا (المكتبات الأصلية هي معظم الحجم).
- النسخة الخفيفة: ≈ 2.9 ميجا للمعماريتين.
- الأدوات اللي مش موجودة في النسخة الخفيفة (ترميز الترجمة، تزامن الترجمة، ملف ترجمة خارجي، تبديل HW/SW، التكبير) بتظهر برسالة «غير متاح في النسخة الخفيفة» بدل ما تبقى أزرار ميتة.
- تراخيص المكتبات في `THIRD-PARTY-NOTICES.md`، وإشعار libVLC (LGPL 2.1) ظاهر كذلك في «حول التطبيق».

> الـkeystore مش في الريبو. عشان تعمل نسخة موقّعة، استخدم مفتاحك الخاص وحطه في مسار بيقراه `build.sh`.

راجع [متطلبات البناء](BUILD_REQUIREMENTS.md) لقائمة المكتبات وإعداد التوقيع.

### هيكل المشروع

```
src/com/mohamed8omara/shuf/   كود التطبيق (Java)
res/                          الموارد: layouts, drawables, values, values-television
AndroidManifest.xml
build.sh                      سكربت البناء والتوقيع
```

### تنويه

يلا نشوف مشغّل فقط. التطبيق لا يوفّر ولا يستضيف ولا يوزّع أي قنوات أو بثّ أو مصادر. أنت تضيف بياناتك من مزوّدك (لينك M3U أو حساب Xtream)، وأنت المسؤول عن اشتراكك وعن المحتوى الذي تشغّله.

Yalla Nshof is a player only. It does not provide, host or distribute any channels, streams or sources. You add your own provider details, and you are responsible for your subscription and the content you play.

---

## English

### Features

- Add sources: an Xtream Codes account (server, username, password) or an M3U URL.
- Source credentials are stored encrypted on the device (AES-GCM with an Android Keystore key). The app connects to the source provider and can request movie or series metadata from TMDB if enabled.
- Channel list with categories, search, favourites and channel numbers.
- Muted live preview inside the channel screen, with NOW / NEXT from the provider's EPG when available.
- Full-screen Media3/ExoPlayer player: play/pause, seek, audio track selection, quality selection, aspect ratios, favourite toggle.
- **Stream mode**: auto / MPEGTS (.ts) / HLS (.m3u8), available in both settings and the player.
- Tolerant scheme handling: https is never forced; if a URL fails with a TLS error the other scheme is tried once and the working one is remembered.
- Full Arabic RTL interface, dark theme, and D-pad focus support for Android TV.
- A responsibility notice on first run, from settings, and in About.

### Requirements

- Android 7.0 (API 24) or newer.
- JDK 17 and an Android SDK with build-tools 34.0.0 and platform android-34.

### Build

The project builds directly with the SDK tools (`aapt2`, `javac`, `d8`, `apksigner`), no Gradle:

```bash
# 1) Download the Media3 1.4.1 AARs from Maven Central and unpack them:
#    androidx.media3:media3-exoplayer, media3-exoplayer-hls, media3-common,
#    media3-datasource, media3-extractor, media3-container, media3-decoder,
#    media3-database  (version 1.4.1)
#    Put the jars in libs/ and the unpacked res in libres/<lib>/
# 2) Adjust the paths at the top of build.sh (JDK / SDK / keystore)
./build.sh
```

`build.sh` compiles resources, links them with the library resources, compiles Java, runs d8, packages the APK and signs it. The output is `shuf-<version>.apk`.

> No keystore is included. Sign with your own key by pointing `build.sh` at it.

### Third-party

- Playback: [AndroidX Media3 / ExoPlayer](https://github.com/androidx/media) — Apache License 2.0.
- Optional metadata: this product uses the TMDB API but is not endorsed or certified by TMDB.

### Licence

MIT — see [LICENSE](LICENSE). Copyright (c) 2026 Mohamed Omara.

> Versioning: decimal counting — 0.1.4, 0.1.5 … 0.1.9, then 0.2.0; 0.9 becomes 1.0. There is no 0.10 in any position.
