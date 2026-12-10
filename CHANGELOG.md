# سجل التغييرات · Yalla Nshof Changelog

كل التغييرات المهمة في يلا نشوف بتتسجل هنا. الصيغة مبنية على [Keep a Changelog](https://keepachangelog.com/)، والترقيم على [SemVer](https://semver.org/).

## [0.0.3] — 2026-12-10

### اتصلح
- **بادج «مباشر»** في كارت التلفزيون المباشر بقى بيعرض الكلمة كاملة (كان حبة حمرا فاضية لأن الكارت اتقصّر والنص اتشرشح).
- **البحث في TMDB بقى بيتعامل مع أسماء الحلقات**: أسماء زي «Breaking Bad S01E01» أو «1x01» بتتشال قبل البحث، فالمسلسل بقى يتعرّف عليه وتظهر المواسم والحلقات.
- رسالة صفحة التفاصيل بقت تفرّق بين «مفيش مفتاح TMDB» و«مفيش نتيجة مطابقة» بدل ما تقول أضف المفتاح في الحالتين.

### اتأكد
- صفحة تفاصيل مسلسل حقيقي: Breaking Bad — 2008 · ★8.0 · Ended، تصنيفات دراما/جريمة، قصة بالعربي، وقايمة حلقات الموسم الأول بأسمائها العربية.

## [0.0.2] — 2026-12-10

### أضيف
- **صفحة تفاصيل الفيلم والمسلسل ببيانات TMDB**: الغلاف والباك-دروب، الاسم بالعربي، سنة الإصدار، التقييم، الحالة، التصنيفات، القصة، الأبطال، المواسم والحلقات، والأعمال المشابهة.
- خانة **مفتاح TMDB** في الإعدادات (بيتخزن مشفّر بمفتاح Android Keystore، ومفيش أي مفتاح جوه الكود أو الريبو). التطبيق بيشتغل عادي من غير مفتاح وبيعرض بيانات المصدر الأساسية.
- تنويه TMDB المطلوب في صفحة التفاصيل وفي «حول التطبيق».
- شريط التنقل السفلي بقى موجود على شاشة الرئيسية كمان، بنفس الستة عناصر ونفس العنصر المختار (الرئيسية).

### اتصلح
- **الرئيسية**: الكروت والمربعات بقت كلها فوق الشريط السفلي ومفيش حاجة مستخبية وراه، ومفيش نص مقطوع جوه كروت الأفلام والمسلسلات، وباقي المحتوى بيسكرول على الشاشات القصيرة.
- **شاشة القنوات**: عمود التصنيفات على أقصى اليمين والقايمة على شماله في تخطيط عربي سليم، والقايمة ليها مساحة مستقلة فمفيش صف بيدخل تحت البانل.

### ملاحظات
- التشغيل لسه بيبدأ بضغطة المستخدم بس: مفيش تشغيل تلقائي لأي حاجة.
- المشغل: Media3 / ExoPlayer 1.4.1 (Apache-2.0). بيانات الأفلام والمسلسلات: TMDB API (الاستخدام غير تجاري).

## [0.0.1] — 2026-12-10

### أضيف
- شاشة رئيسية جديدة بالكروت: تلفزيون مباشر، المفضلة، أفلام ومسلسلات، وتايلز للمصادر والإعدادات والتنويه وحول التطبيق.
- شاشة القنوات بهيكل تلات أجزاء: معاينة لايف فوق ببادج «مباشر»، قايمة القنوات بأرقامها، وعمود تصنيفات جانبي، وشريط سفلي (الرئيسية / قنوات / أفلام / المفضلة / الإعدادات).
- **نمط البث** في الإعدادات وفي المشغل: الافتراضي (تلقائي) / MPEGTS (.ts) / HLS (.m3u8).
- تعامل مرن مع الـscheme: مفيش فرض https، وfallback تلقائي بين http وhttps مرة واحدة، مع حفظ الـscheme اللي نجح.
- رسالة واضحة لما المصدر يرجع صفر قنوات، ومؤشر تحميل.
- شاشة تنويه المسؤولية (أول تشغيل + الإعدادات + سطر قصير على شاشة الدخول + «حول التطبيق»).
- دعم الأندرويد تي في: intent-filter للـLEANBACK، بانر، وتركيز D-pad مع تأثير تكبير على الكروت.

### اتصلح
- **TLS**: التطبيق كان بيفشل على سيرفرات http برسالة «Unable to parse TLS packet header». بقى بيستخدم نفس الـscheme الموجود في اللينك، وبيقبل عنوان سيرفر من غير scheme (بيجرّب http الأول ثم https).
- المشغل بقى يعرض خطأ المحاولة الأولى الحقيقية بدل خطأ SSL مضلل لما كل المحاولات تفشل.
- زرار «تشغيل» في المعاينة بيختفي لما مفيش قناة مختارة.
- لوحة المفاتيح مبقتش تفتح لوحدها على شاشة القنوات.

### ملاحظات
- الإصدار الأول. صفحات تفاصيل المسلسلات، اختيار الترجمة والصوت والسرعة، المشغل المصغر، وإيماءات الإضاءة والصوت — كلها في خطة 0.0.2.
- بيانات المصادر متخزنة مشفّرة على الجهاز بمفتاح من Android Keystore.
- المشغل: Media3 / ExoPlayer 1.4.1 (Apache-2.0).

---

## English

### Added
- New card-based home screen: live TV, favourites, movies and series, plus tiles for sources, settings, notice and about.
- Three-part channel screen: live preview with a LIVE badge on top, numbered channel list, side category column, and a bottom bar (Home / Channels / Movies / Favourites / Settings).
- **Stream mode** in settings and in the player: auto / MPEGTS (.ts) / HLS (.m3u8).
- Tolerant scheme handling: https is never forced, automatic one-shot http/https fallback, and the working scheme is remembered.
- Clear message when a source returns zero channels, plus a loading indicator.
- Responsibility notice (first run, settings, a short line on the source screen, and About).
- Android TV support: LEANBACK intent filter, banner, D-pad focus with a card lift effect.

### Fixed
- **TLS**: the app failed against plain http servers with "Unable to parse TLS packet header". It now keeps the scheme from the URL and accepts a scheme-less host (tries http first, then https).
- The player now surfaces the first real attempt error instead of a misleading SSL error when every attempt fails.
- The preview play button is hidden when no channel is selected.
- The keyboard no longer opens by itself on the channel screen.

### Notes
- First release. Series detail pages, subtitle/audio/speed selection, mini player and brightness/volume gestures are planned for 0.0.2.
- Source credentials are stored encrypted on device with an Android Keystore key.
- Player: Media3 / ExoPlayer 1.4.1 (Apache-2.0).
