# سجل التغييرات · Yalla Nshof Changelog

كل التغييرات المهمة في يلا نشوف بتتسجل هنا. الصيغة مبنية على [Keep a Changelog](https://keepachangelog.com/)، والترقيم على [SemVer](https://semver.org/).

## الترقيم

العد عشري: 0.1.4 ثم 0.1.5 … لحد 0.1.9، وبعدها 0.2.0، و0.9 تبقى 1.0. مفيش 0.10 في أي خانة. الرقم بيتغير لما محمد يقوله بس.

## [0.6.6] - 2026-12-30 (test build)

- بار تنقل عائم جديد زي المرجع: خمس تابات في بار مدوّر كبير الحواف، شفاف شوية وطافي فوق المحتوى، والتاب النشط جوه دايرة بيضا بارزة لفوق والأيقونة بلون الأكسنت والاسم تحتها.
- المحتوى بيدخل تحت البار، والقوايم بتحجز مساحة لآخر صف فوقه.
- «المزيد» تاب خامس: البحث والتحميلات والمفضلة والإعدادات جواه.
- الهيدر بيصغر مع السكرول وبيرجع لما ترجع لأول الصفحة.
- سحب يمين وشمال بين الأقسام الخمسة.
- فييدباك على كل لمسة: ريبل على تابات البار وصفوف «المزيد».

## [0.6.5] - 2026-12-24 (test build)

- «حول التطبيق» shows the real version read from the package, not a number typed in the code.
- Every update line is Arabic now: the update check, the current version line, the daily switch and its explanation. English text no longer appears whatever the phone language is.
- The TMDB row shows the key state: «المفتاح متحفظ على الجهاز» or «مفيش مفتاح متحفظ» with the link to add or change it.

## [0.6.4] - 2026-12-24 (test build)
- Settings has a clear «إضافة أو تغيير المفتاح ›» link inside the TMDB row, so the key screen is one tap away.
- The dark bar on top of the film and series page is gone entirely: the page starts with the poster and the name, and the back arrow floats over the content with no bar behind it.
- «المواسم» only shows in the episodes tab; the information tab no longer carries an empty heading.
- The data line is fully Arabic, digits included: «٢٠٢٦ · مسلسل مستمر · ٦ حلقات» instead of the English status.
- The TMDB notice line is off the film and series page; it stays in the about screen only.

- The series page starts with a slim top bar instead of a dark empty box; the poster, the title, the type and the data sit right under it, fully visible.
- Episode rows show the code once, not twice.
- When the panel sends the series name as the episode name, the row says «الحلقة ١» instead.
- A poster that repeats on every episode is not shown again: the row shows the episode number in a rounded box instead.
- Season chips, the download-all button and the episode data use Arabic-Indic digits and the shared sizes.

## [0.6.3] - 2026-12-24 (test build)

- The film and series page no longer opens with an empty black hero: when TMDB is off there is no backdrop, so the hero shrinks to a thin bar and the page starts with the poster and the title.
- The English TMDB notice is gone from the page while TMDB is off.
- The «الحلقات» tab only shows for series; a film has information and similar only.
- The «فيلم / مسلسل» badge is off the hero; the type is clear from the title and the data line.
- The teal line under the title is a short 56dp rule instead of a long one that gets cut.

## [0.6.2] - 2026-12-24 (test build)
- The empty space under the home content no longer grows on every tap: the bar is removed before it is added again and the bottom padding is always the original padding plus 76, never added on top of itself.
- TMDB has a switch in settings: off by default, stored between launches. While it is off nothing calls TMDB and every film and series page is built from the source data only. Turning it on brings the TMDB search, details, posters and episodes back.
- The TMDB key entry moved behind a long press on that row; the row itself toggles the switch.
- Home rows: the cards are one size, names take two lines, the line under the name is bigger and brighter, the rail ends with a margin so the last card is not cut, and «الأكثر مشاهدة» has its «المزيد» link. A card with no poster shows the title's letter instead of a blank box.

- A settings gear is back in the home header, the same size and style as the other header icons. The long press on the app name still opens settings too.
- No sources button anywhere; managing sources stays inside settings.
- Settings is reachable from the home screen only.

## [0.6.1] - 2026-12-24 (test build)

- Category rows show the name only: the item count is gone, the name is centred, and the chevron stays at the far left. The same for films, series and live.
- Channel rows in live lost the line under the name; the name alone, centred, like the category rows.
- Names keep the locale text direction, so a Latin name is centred the same way as an Arabic one.

## [0.6.0] - 2026-12-24 (test build)
- Category rows match the channel rows: the name on the right, the count on the left, a chevron at the far left, 72 high with the content centred, surface #132231 with a 1dp border, 16 side margin and 10 between the rows.

- The bottom bar is the four tabs he drew: home, live, films, series, with home on the right. Downloads and favourites are not tabs any more; they stay as the header icons on the home screen.
- Same new design: 76 high, thin outline icons of one size and weight, a label under each, the current tab in #23DCBE and the rest in #9BABBB, surface #111F2E with a 1dp top border.
- The bar is fixed on every screen: home, live, films, series, the category lists, the posters grid and the film/series page.
- The right tab is marked on each screen, and the film/series page marks the section it was opened from.

## [0.5.9] - 2026-12-24 (test build)

- One bottom bar on every screen: home, live, films, series, the category lists, the posters grid and the film/series page. Same five tabs, same order.
- The bar is built in one place with the new design: 76 high, thin outline icons all the same weight and size, a label under each, the selected tab in #23DCBE and the rest in #9BABBB, surface #111F2E with a 1dp top border.
- The bar sits below the content, and every screen reserves its height so the last row is never covered.
- On a film or series page the right tab is marked, depending on where the page was opened from.

## [0.5.8] - 2026-12-24 (test build)

- Design system applied across the app: background #08121D, surface #111F2E, cards #132231, accent #23DCBE (the old #40C4B4 is gone), text #F0F5FA, secondary #9BABBB, borders #27394B.
- One place for the sizes: side margin 16, header 64 with 52 buttons, search field 56, category chips 48, poster gap 10, bottom bar 76, corner radius 16. Films, series and live all read the same values.
- The poster width is computed from the screen width at three columns with a 2:3 ratio and centre-crop, the name sits under the poster, and both screens share the same structure.
- Cards get 16dp corners and a 1dp border in the new border colour.

## [0.5.7] - 2026-12-24 (test build)

- The line under a poster shows the duration, or the year when the source has no duration. The playlist group name is no longer repeated under every card.
- Long names take two lines before they are cut.
- Every poster cell keeps its own gap, so the cards are the same width on the films and the series screens.
- The thin grey bar on the side of the list is gone.
- One search only: the field stays, the search icon in the top bar is removed.
- Inside a category the header shows the category name, and back returns to the categories.
- The grid fills the width: a small side margin, bigger posters and one even gap between the cards.
- No episode badge on the grid cards; the episode count sits next to the poster inside the detail page.

## [0.5.6] - 2026-12-24 (test build)
- The films and series screens open on the categories as rows under each other, the same shape as the channel rows: the category name on the right, the number of titles on the left, and an arrow to go in. Picking a category shows its 3-column grid, and back returns to the categories.
- Films and series cards follow the reference: a small dark badge on the poster's corner with the episode count, the name in bold under the poster, and a thin grey line under it with the category and the duration.
- The transport row is one size: lock, previous episode, back 10, play, forward 10, next episode and rotate share the same diameter and spacing, centred, with play the only larger, teal button. Nothing is cut at the edge.
- The progress bar and the times sit above the buttons, and the landscape/portrait button is down with them.
- All the player options moved into one three-dot menu in the top bar: audio, subtitles, quality, aspect, speed, zoom, sync, decoder, stream mode, mute, timer, restart, capture and favourite. The chip row under the video is gone, in landscape and in portrait alike.

- Player timing follows the Arabic layout: the current time sits on the right and the bar fills from right to left.
- The centre buttons fit the screen: lock, back 10, play, forward 10 and rotate are centred with nothing cut at the edge.
- The tool chips start from the first chip, and the stray English labels are gone: the quality chip no longer reads «Disable», and the decoder chip says عتاد / برنامج instead of HW / SW.
- The episode code (S01E130) is out of the Arabic title: the title stays clean and the code sits in its own small badge.
- The player still opens in landscape; the rotate and fullscreen buttons toggle it and keep playback running.

## [0.5.5] - 2026-12-24 (test build)

- Opening a film or a series no longer swaps it for another title: the TMDB lookup is only used when its name matches the item that was tapped, so a lookalike can no longer replace the poster, the title or the story.
- A failed episode request no longer takes the page down.
- Crash on opening a film or a series: the detail page can no longer take the app down. It is built inside a guard, and if anything fails the page shows a short message with the reason and a back button instead of closing. Tapping an item is guarded the same way.
- Category chips are back on all three sections: live shows the channel categories, films shows the film categories, series shows the series categories. Pick one and its list opens.
- The chips start from the first category every time, so nothing is cut at the edge.
- Category names from the playlist are shown in readable case, not all caps, in the same font as the rest of the screen. The name itself is not translated.
- One balanced search row: the field takes the width and the stray reload circle next to it is gone; reload sits in the top bar only.
- Channel numbers are their own column at the start of the row, before the name, in Arabic-Indic digits at a readable size.
- The «الكل / المفضلة / استكمال المشاهدة» chips stay removed.
- No settings or sources buttons anywhere: settings opens with a long press on the app name, and source management is inside settings.
- Header icons rebuilt: one size, one weight, one flat surface colour, no gold border and no gradient.
- The sources screen no longer bounces back to the last source when it is opened from inside the app.

 - 2026-12-24 (test build)

- The «المصادر» button is gone, and so is every settings button: no gear in the top bar and no settings card at the end of the home screen.
- Settings now opens with a long press on the app name in the home header. Source management (add, edit, delete, switch) is inside Settings.
- Header icons rebuilt: one size, one weight, one flat surface colour, no gold border and no gradient behind them. They are the same four everywhere: favourites, downloads, search, refresh.
- The icon that sat at the top of the channel screens as settings is a search button now.
- Tapping «المصادر» used to open the app's launcher screen, which jumped straight back to the last source, so it looked like a glitch. The sources screen stays on its list when it is opened from inside the app.

 - 2026-12-24 (test build)

- The «المصادر» button is gone from the app. Managing sources lives in Settings only.
- Tapping «المصادر» used to open the app's launcher screen, which immediately jumped back to the last source, so it looked like a glitch. The sources screen now stays on its list when it is opened from inside the app, and only opens the last source on a real launch from the launcher.
- Settings keeps its «المصادر» row: add, edit, delete and switch sources from there.

## [0.5.4] - 2026-12-24 (test build)

- The chip strip at the top (الكل / المفضلة / استكمال المشاهدة / حديثاً and the category chips) is gone from the live, films and series screens. The section opens straight on its list, right under the header.
- The three main sections are containers: live holds channels, films holds films, series holds series.
- Posters: the heart and the download button are off the cards.
- Three posters to a row, with the name under each one.
- Wider gaps between the posters and between the rows, so they are no longer stuck together.
- Channel logos, channel names and channel numbers are left exactly as the source sends them.

## [0.5.3] - 2026-12-24 (test build)

- Live screen: the preview player card is gone. The screen starts with search, the category strip and the channel list.
- Channel rows: the line under the name is that channel's own category. It is hidden when it adds nothing (same as the name).
- Channel rows: the channel number moved inside the row, in front of the name, so it is no longer clipped at the edge.
- Logos: the playlist's logo address is read with or without quotes and under more than one attribute name. If a logo still fails to load, the row shows the channel's own letter instead of a blank box.
- Category strip: it starts from the first category each time, with no half-cut chip at the edge.
- Movies and series: the heart and download buttons are off the posters. Favourites and downloads stay in the detail screen and on long-press.
- Movies and series: every poster now has a fixed 2:3 ratio with a consistent crop, the name under it, and the year, rating and episode count on one line.
- Movies and series: bottom padding, so the last row is no longer cut by the navigation bar.
- Category counts use Arabic-Indic digits, like the rest of the app.
- Films and series open on the section's main lists («الأقسام») as cards, so «الكل» no longer drops you into a flat list of films or series. A separate «كل الأفلام» / «كل المسلسلات» chip still shows everything.
- The film and series grid is three posters wide, with the name under each poster.
- «إظهار المزيد» under a section loads the next batch of the same section instead of stopping at the first page.
- The settings gear is back in the top bar, next to search, refresh and rotate.

## [0.5.2] - 2026-12-24 (test build)

### Changed — لوحة qwen: كحلي وتركواز
- **الألوان**: الأرضية #0E1620، السطح #16202C، المرتفع #1D2A38، الخط #263545، النص #F2F5F8، والتركواز #40C4B4 لون العلامة في كل مكان. الأحمر لشارة «مباشر» بس.
- **الرئيسية**: الهيدر اسم «يلا نشوف» يمين وأربع أيقونات دايرية شمال (المفضلة، التحميل، البحث، التحديث)؛ السلايدر اتشال وبقى مكانه تلات كروت أقسام (مباشر/أفلام/مسلسلات) بتعتيم تحت النص؛ الصفوف بقت «استكمال المشاهدة» بأول حاجة، وبعدها «الأكثر مشاهدة»، «الأفلام»، «المسلسلات».
- **مدخل المصادر والإعدادات**: كرتين في آخر الرئيسية، عشان يبقى فيه طريق واضح للاتنين من غير ما نزحم الهيدر.
- **بوسترات القنوات**: لو القناة مالهاش tvg-logo بيظهر أول حرف من اسمها على لون ثابت مشتق من الاسم، بدل أيقونة عامة.
- **المشغل**: بيفتح لاندسكيب على طول، وزرار التدوير والقفل والسحب (يمين صوت، شمال سطوع) شغالين.
- **سهم الرجوع**: بينعكس مع اتجاه الواجهة (يمين في العربي) في كل الشاشات.

## [0.5.1] - 2026-12-24 (test build)

### Changed — الباص التاني من «دار السينما»
- **شرايط الأقسام الأفقية** في الأفلام والمسلسلات والمفضلة: القايمة الجانبية الرأسية اتشالت وبقت شرايط (chips) أفقية فوق القايمة، المختار ذهبي مليان والباقي حبر بحدود الخط.
- **تبويبات صفحة التفاصيل**: الحلقات / معلومات / مشابه بخط تحته ذهبي للتبويب المختار، والمحتوى بيتبدّل بين التلاتة بدل ما يكون كله تحت بعضه.
- **صفوف المفضلة والقنوات**: صورة مصغّرة بحواف مدوّرة، الاسم كريمي، والسطر التاني باهت، وارتفاع الصف 72dp.
- **شريط المعلومات في شاشة التلفزيون**: خط التيتر الذهبي فوق اسم البرنامج، و«الآن» بكريمي و«بعده» باهت.

## [0.5.0] - 2026-12-24 (test build)

### Changed — الاتجاه البصري «دار السينما»
- **الألوان**: الحبر #0C0A09 أرضية، السطح #17130F، المرتفع #221C16، الخط #3A2F25، الكريم #F6EDDF للنص، الثانوي #BCAB98، الباهت #9C8D7B، والذهبي #E9B44C لون العلامة. الأحمر #C0392B بقى لشارة «مباشر» بس — كل الألوان الحمراء/البنفسجي/الأخضر اللي كانت في الاختصارات اتشالت وبقت أسطح محايدة.
- **الخطوط**: IBM Plex Sans Arabic (400/500/600/700) لكل الواجهة، وNoto Naskh Arabic Bold للعناوين المصوّرة (اسم الفيلم/المسلسل في الرئيسية وصفحة التفاصيل).
- **الأيقونات**: Lucide (شبكة ٢٤، سُمك ٢) بدل إيموجي/أيقونات قديمة في الشريط العلوي والتنقّل السفلي والاختصارات.
- **الحواف والمسافات**: 10/14/18/24 و4/8/12/16/20/24/32، وإطار تركيز 2dp ذهبي لكل عنصر قابل للتركيز (ريموت التلفزيون كمان).
- **الرئيسية**: هيرو جديد بحواف 24 — العنوان بخط النسخ، وتحت العنوان **شريط التيتر** (خط ذهبي رفيع + سطر بيانات)، وزرار «شغل» ذهبي عريض وجنبه دايرتين (مفضلة + تحميل). الاختصارات بقت كروت سطح بعلامة ذهبية، وعناوين الصفوف «الكل ‹» بالذهبي، وكروت البوسترات بحواف 14 واسم كريمي وسطر نوع باهت.
- **الأفلام/المسلسلات**: كروت البوسترات بخط Plex، شارة الجودة/التقييم بذهبي، والعناوين بكريمي.
- **صفحة التفاصيل**: العنوان بخط النسخ 26sp، وشريط التيتر تحت العنوان، وزرار التشغيل الذهبي.
- **المشغل والتلفزيون**: الألوان والحواف وإطار التركيز بقت من نفس النظام.

### ملاحظات
- دي طبقة الشكل بس: التحميل والاستكمال والمفضلة والمشغل والتحديث الداخلي زي ما هما بالظبط.
- أيقونة التطبيق (أحمر + مثلث ذهبي) ما اتلمستش.

## [0.4.1] - 2026-12-20 (test build)

### Changed
- **كارت تنزيل التحديث بقى زي كارت صَلِّ**: بدل سطر «بينزّل… %» في نافذة، بقى كارت بحواف مدوّرة في نص الشاشة والشاشة اللي وراه معتمة. جواه أيقونة التنزيل في دايرة حمرا، «تحديث يلا نشوف» ورقم الإصدار الجديد، حلقة تقدّم دائرية والنسبة المئوية في نصها، وسطر تحت الحلقة: «بيتنزّل التحديث…» وبعدها «خلص التحميل، جاهز للتثبيت» بالذهبي.
- الكارت بيظهر أول ما التنزيل يبدأ، والحلقة بتتحرك مع البايتات (كل ١٪)، وعند ١٠٠٪ الحلقة بتقفل والسطر بيبقى ذهبي وبعدها المثبّت بيفتح. لو التنزيل اتقطع السطر بيقول «التنزيل ما كملش» والكارت بيقفل.
- ألوان يلا نشوف: أحمر للعلامة وذهبي للحلقة — مش أخضر صَلِّ.

## [0.4.0] - 2026-12-20 (test build)

### Added
- **تحميل من لينك**: في شاشة التحميل فيه زرار «تحميل من لينك» — تلصق أي رابط مباشر (m3u8 أو mp4 أو أي ملف) ويدخل نفس مدير التحميل: نفس القطع والاستكمال من اليوميات، ونفس مجلد التحميل اللي محمد اختاره.
- **تحويل الصيغة أوتوماتيك (remux بس، مفيش إعادة ترميز)**: كل تحميل بيخلص بيتحوّل لـ MP4 في الخلفية من غير أي زرار — الفيديو والصوت بيتنقلوا زي ما هما بالبايت لمحتوى MP4 (نسخ، ثواني حتى لفيلم ساعتين، والصورة مابتتغيرش). المسارات اللي MP4 مش بيشيلها (بعض الترجمة ومسارات البيانات) بتتشال والباقي بيتنسخ زي ما هو. قبل أي نسخ التطبيق بيقرأ كوديك الفيديو والصوت من الملف نفسه: لو من النوع اللي MP4 والجاليري بيفتحوه (H.264/HEVC/MPEG-4 مع AAC/MP3/AC3/EAC3/ALAC) بيتعمل remux؛ لو حاجة تانية زي VP9 أو Opus أو DTS الملف بيفضل بصيغته الأصلية زي ما اتحمّل ويفتح عادي، ومكتوب في الصف السبب. التحويل مابيشتغلش على ملف ناقص أو متوقف.
- **شاشة «حسابي»**: مفتاح TMDB بقى ظاهر فيها (مع حالته: متسجّل ولا لأ)، أزرار حفظ/مسح/رابط عمل مفتاح جديد، وتنبيه TMDB المطلوب، وكمان الإصدار وعدد المصادر. الدخول ليها من زرار «حسابي» في الشريط العلوي للرئيسية، وصف «مفتاح TMDB» في الإعدادات بقى يفتحها.

### Notes
- مفيش مكتبة جديدة: التحويل بيستخدم ffmpeg المبني والمدمج في التطبيق أصلاً (ffmpeg-kit min، LGPL، في `jni/` و`THIRD-PARTY-NOTICES.md`)، فمفيش زيادة في حجم الـAPK من التحويل.

## [0.3.1] - 2026-12-20 (test build)

### Changed
- **أيقونة التطبيق بقت الشعار بتاع يلا نشوف**: الأيقونة القديمة اتشالت وحلّ محلها العلامة (البادج الأحمر بالمثلث الذهبي والخط) على خلفية سودا.
- أيقونة أندرويد كاملة: **adaptive icon** على أندرويد 8+ (خلفية سودا `#000000` والعلامة في النص جوه المنطقة الآمنة)، وأيقونات `mipmap` بكل المقاسات (mdpi 48 / hdpi 72 / xhdpi 96 / xxhdpi 144 / xxxhdpi 192) ونسخة دائرية (`ic_launcher_round`) مربوطة بـ`android:roundIcon`.
- نسخة **512×512** للمتاجر في `assets/logo.png`، والشعار ظهر في هيدر الشاشة الرئيسية جنب اسم التطبيق وفي شاشة المصادر وفي أول الـREADME.
- شكل الشعار نفسه ما اتغيّرش — ده اللوجو النهائي اللي محمد اختاره (أحمر بمثلث ذهبي)، مستخدم زي ما هو.

## [0.3.0] - 2026-12-19 (test build)

### Added
- **تحديث داخلي تلقائي من جيتهوب**: التطبيق بقى يقرأ آخر إصدار على جيتهوب مرة واحدة في اليوم لما تفتحه، ويقارن رقم النسخة اللي في اسم ملف الـAPK (`shuf-0.3.0-30-arm64.apk`) بالنسخة اللي على التليفون، ولو فيه أحدث بيظهرلك إنذار «تحديث متوفر» فيه **رقم النسخة الجديدة وقائمة التغييرات زي ما هي مكتوبة في الريلز**، قبل ما تنزّل أي حاجة.
- **تنزيل مرة واحدة والتثبيت من جوّه التطبيق**: الـAPK بينزل من جيتهوب لملف واحد، وبيتحفظ نسخة في مجلد التنزيلات تشوفها بنفسك، وبعدها بيطلب منك تثبيته بشاشة النظام العادية. مفيش تثبيت صامت، والتطبيق بيطلب صلاحية `REQUEST_INSTALL_PACKAGES`، ولو مش مفعّلة بيوديك للإعدادات ويقولك ترجع تحقق تاني والملف مش هينزل تاني.
- **مش بينزّل نفس النسخة مرتين**: الملف بيتسجل برقم النسخة، وبيتأكد إنه فعلًا التطبيق ده بنفس الإصدار وبنفس مفتاح التوقيع قبل ما يعتبره جاهز للتثبيت. لو الملف اتشال أو كان ناقص، بينزل مرة واحدة بس تاني.
- **مفتاح في الإعدادات**: «تحقق تلقائي كل يوم» (شغال افتراضيًا)، و«تحقق من التحديثات» للفحص اليدوي، وتحتهم الإصدار الحالي وحالة الملف لو نزل خلاص.
- **لو قلت «لاحقًا»**: مفيش إزعاج، والفحص التلقائي مش بيرجع غير لما تفتح التطبيق تاني في يوم تاني.

### Changed
- **حول التطبيق**: رقم الإصدار بقى 0.3.0.

### Tests
- **اختبارات فحص التحديث** (`test/UpdateTest.java`): قراءة رقم النسخة من اسم ملف الـAPK (بصيغة `-30-arm64` و`-30` و`-30-v7a`)، اختيار أعلى نسخة لو الريل فيه أكتر من APK، تجاهل الريل اللي مفيهوش APK أو اللي اسمه مفيهوش رقم نسخة، والاحتفاظ بنصوص التغييرات والعنوان عشان تظهر في الإنذار.

## [0.2.9] - 2026-12-19 (test build)

### Added
- **دليل البرامج (EPG) لمصادر M3U**: التطبيق بيقرأ عنوان الدليل من هيدر البلاي ليست (`url-tvg` أو `x-tvg-url`)، بينزّل XMLTV ويفك ضغطه لو كان gzip، ويطابق القنوات بـ`tvg-id`، فبيظهر «الآن» و«بعد كده» في المعاينة زي الـXtream بالظبط. الدليل بيتخزن على الجهاز ١٢ ساعة وبيتحدث في الخلفية، وبيتحتفظ بالقنوات اللي في البلاي ليست بس فملف كبير مش بيفرّغ الذاكرة.
- **ريموت التلفزيون في المشغل**: وسط = تشغيل/إيقاف، يمين/شمال = تقديم/تأخير ١٠ ثواني، وأزرار الوسائط في الريموت (تشغيل/إيقاف، التالي، السابق، إيقاف) شغالة. أول ضغطة بتظهر الأدوات، واللي بعدها بتنفّذ.
- **شكل واضح للتركيز**: إطار ذهبي حوالين الزرار اللي الريموت واقف عليه، والتركيز بيبدأ على زرار التشغيل.
- **نسخ تلفزيون** لشاشتي التفاصيل والإعدادات: نفس العناصر بمقاسات ومسافات أكبر تناسب المشاهدة من بعيد.

### Tests
- اختبارات الدليل: قراءة توقيت XMLTV بالمنطقة الزمنية، اختيار «الآن/اللي بعده»، عنوان الدليل في الهيدر (بالعلامات ومن غيرها)، وtvg-id على القناة.
- اختبارات عقد الموارد بقت تشمل نسخ التلفزيون الجديدة.

## [0.2.8] - 2026-12-19 (test build)

### Fixed
- **كراش شاشة القنوات على أندرويد تي في**: نسخة الليآوت الخاصة بالتلفزيون (`layout-television/activity_channels.xml`) كانت ناقصة عناصر موجودة في نسخة الموبايل: زر إعادة تحميل البلاي ليست، زر إخفاء/إظهار الشريط الجانبي، صف البحث الشامل، وشريط التحديد المتعدد (العدّاد + المفضلة + التحميل + إغلاق). الكود كان بينادي على العناصر دي من غير فحص، فالتطبيق كان بيقفل عند فتح شاشة القنوات على التلفزيون. الليآوت اتكمّل، والكود بقى بيتأكد إن العنصر موجود قبل أي استخدام (التحميل، التحديد المتعدد، المعاينة، الـEPG).
- **«حول التطبيق»**: رقم الإصدار كان 0.1.5، بقى 0.2.8.

### Changed
- **شاشة التحميلات**: اتجاه RTL متثبت بالكود على الشاشة وصفوفها، مش معتمد على لغة الجهاز.

### Added
- **اختبارات عقد الموارد** (`test/ContractTest.java`): بتتأكد إن كل نسخة ليآوت (زي نسخة التلفزيون) فيها نفس عناصر النسخة الأساسية، وإن كل `R.id` في الكود موجود في ليآوت، وإن رقم الإصدار متساوي في المانيفست ونصوص «حول التطبيق» وسجل التغييرات.

## [0.2.7] - 2026-12-13 (test build)

### Fixed
- **الاستكمال بقى من اليوميات مش من حجم المجلد**: بعد كل جزء بيتكتب سطر «رقم الجزء + البايتات» بعد الـflush، والقرار وقت الرجوع بيتاخد من السطر ده بس. حجم المستند اللي مزوّد المجلد بيقوله بقى للعرض فقط، فمش بيعمل «ابدأ من الأول» لما يتأخر أو يرجّع رقم غلط.
- **مفيش مسح لأي ملف جزء**: لو عنوان المستند ضاع، التطبيق بيدوّر على `.part` بنفس الاسم في المجلد ويتبنّاه. الحذف بقى بس لما المستخدم يلغي أو يحذف.
- **حفظ الطابور ذري**: بيتكتب نسخة كاملة الأول وبعدين بتتبدّل، والرجوع للنسخة الاحتياطية بقى آخر حل، ومن غير أي مسح.
- **إزالة cleanOrphans**: مكانش بيمسح أي جزء لطلب لسه موجود، لكن لو القائمة اتقرأت ناقصة كان بيمسح ملفات مش في القائمة. اتشال خلاص.

## [0.2.6] - 2026-12-13 (test build)

### Added
- **إخفاء القائمة الجانبية**: زرار صغير في الهيدر بيطوي شريط التصنيفات ويرجّعه، والاختيار محفوظ ويفضل زي ما هو بعد قفل التطبيق. لما الشريط يختفي الشبكة تاخد العرض كله و٢×٥ تفضل زي ما هي. شغال على شاشتي الأفلام والمسلسلات.
- **تقدم الحلقات على بوستر المسلسل**: «Ep ٣/١٢» — عدد الحلقات اللي اتفرجت عليها من إجمالي حلقات السيرفر. بيظهر بس لما الرقمين معروفين (الإجمالي بيتسجل أول ما تفتح صفحة المسلسل).

### Fixed
- **الحواف المدورة للكارت** بقت ظاهرة فعلًا (outline صريح + clip، مش background بس).
- **سرعة التحميل** مبقتش تظهر «٠.٠ ميجا/ث» وهي مش بتتحسب.

## [0.2.5] - 2026-12-12 (test build)

### Fixed
- **الملف بيتكتب على طول في المجلد اللي اخترته**: التحميل بقى بيفتح ملف `<الاسم>.part` جوه مجلد التحميل اللي محمد اختاره ويكتب فيه جزء ورا جزء، فالملف ظاهر في تطبيق الملفات من أول بايت. لما يخلص بيتغيّر اسمه للملف النهائي من غير أي نسخ، فمفيش مرحلة دمج تفشل.
- **الاستكمال بقى صح**: كان العدّاد بيتصفّر مع كل تشغيل ويتقارن بحجم الملف كله، فأي استكمال كان بيطلع «الحجم مش مطابق» وبعدها «فشل» — دلوقتي المقارنة مع حجم المستند اللي في المجلد + عدد الأجزاء.
- **سجل التحميلات محفوظ**: حفظ فوري (commit) بنسخة احتياطية من آخر قائمة سليمة، وقراءة صارمة؛ ملف قائمة تالف مبيمسحش الملفات اللي على القرص، والتاريخ بقى ٥٠٠ طلب بدل ٥٠.
- **معاينة الملف وهو بينزل** بقت من المستند نفسه.

## [0.2.4] - 2026-12-12 (test build)

### Fixed
- **التحميل بقى يكمّل في الخلفية**: الطابور بيشتغل جوه foreground service بإشعار تقدّم، فمش بيتوقف لما تخرج من التطبيق أو تقفل الشاشة. لما ترجع للتطبيق التقدّم زي ما هو، ولو أندرويد قفل العملية الطابور بيكمّل من نفس النقطة (Range/المقطع اللي وقف عنده).

## [0.2.3] - 2026-12-12 (test build)

### Added
- **وضع تحديد في قائمة التحميلات**: ضغطة مطوّلة على أي تحميل بتفتح وضع التحديد، تختار كذا واحد أو «تحديد الكل»، وتنفّذ على المحدد: حذف، إيقاف مؤقت، إلغاء، أو إعادة المحاولة. فيه شريط فوق بيقول كام عنصر محدد، وزر ✕ للخروج، وزرار الرجوع بيخرج من الوضع الأول.

### Fixed
- **السطر التاني في صف التحميل بقى ميتا بس**: الحجم والحالة والجودة، من غير اسم الملف ومن غير تكرار اسم الحلقة.
- **عدّ الأجزاء يبدأ من ١**: «الجزء ١ من ٩» بدل «الجزء ٠ من ٩».
- **الصفوف اللي خلصت بتعرض حجمها**.

## [0.2.2] - 2026-12-12 (test build)

### Added
- **عدد الأجزاء في صف التحميل**: التحميل اللي بيتجمّع من مقاطع بقى مكتوب فيه «الجزء ٣ من ٩» بدل ما يقول حجم مش معروف.

### Fixed
- **إلغاء طلب في الطابور** بقى يشيله من القائمة فورًا ويمسح الملف الجزئي بتاعه، بدل ما يفضل قاعد مكانه. ونفس الحاجة للطلب الشغال: الصف بيختفي على طول والتحميل اللي بعده بيكمل عادي.
- **«ميجا من ٠.٠ ميجا»** اتشال: الحجم الكلي مبيظهرش غير لما يكون معروف فعلاً، وإلا بيمشي على اللي اتحمّل بس.
- **اسم الحلقة كان بيتكرر** («حي محتمل S01E25 — حي محتمل S01E25»)؛ بقى اسم واحد نظيف.

## [0.2.1] - 2026-12-12 (test build)

### Added
- **شيب التحميل في الهيدر** بقى شيب صغير مدمج جوه الشريط نفسه (دايرة + «١ تحميل شغال (٧٤٪)») جنب العنوان، وبيضغط عليه يفتح التحميلات. العنوان بقى في النص ومش بيتزقّ بره الشريط مهما ضاق العرض.
- **الكارت بقى زي المرجع**: الاسم على الصورة نفسها فوق تدرج غامق، وتحته سطر ميتا فيه شيب الجودة (4K/HD) والسنة والتقييم بنجمة، والقلب فوق شمال وزرار التحميل فوق يمين.
- **الشيب المختار في الشريط الجانبي** بقى ذهبي مليان، والباقي كروت غامقة.
- **الارتفاع محسوب على خمس صفوف**: عشر بوسترات ظاهرة من غير تمرير، والكارت بيقيس نفسه من ارتفاع الشاشة.

### Removed
- **زرار «تحميل شامل»** اتشال من شاشة الأفلام/المسلسلات بالكامل، والتحميل بقى فردي من على كل بوستر.
- **البانر الترويجي** في آخر الشاشة الرئيسية اتشال.

### Added
- **شبكة الأفلام والمسلسلات بقت عمودين** زي المرجع: كارتين في الصف، وعلى كل كارت قلب مفضلة وزرار تحميل والاسم تحته.
- **زرار «الحلقة السابقة» و«الحلقة التالية» في المشغل**، ظاهرين في الكنترول على طول (مش في قائمة)، والمشغل بيفضل في سياق الموسم.
- **كارت «الحلقة التالية»** بيظهر قبل آخر 15 ثانية، فيه اسم الحلقة والعدّاد وزرار إلغاء.
- **التشغيل التلقائي**: لما الحلقة تخلص بينتقل للي بعدها لوحده، وآخر حلقة في الموسم بتقول «خلصت السلسلة».
- **إعداد جديد**: «التشغيل التلقائي للحلقة التالية» مفعّل افتراضيًا ومحترم لو اتقفل.

## [0.2.0] - 2026-12-12 (test build)

### Changed
- **الرئيسية اتصممت من جديد** (كحلي وذهبي): هيدر ثابت فيه بحث وتحديث ووردمارك «يلا نشوف» وإعدادات، سلايدر هيرو بصورة حقيقية من السيرفر ونقاط تحته، أربع كروت أقسام بألوان مشبعة (أفلام / مسلسلات / بث مباشر / قنوات TV)، شريط جانبي بأيقونة واسم وعدد وسهم والمختار ذهبي، صفوف بعناوين فيها أيقونة و«المزيد ←»، على كل بوستر قلب وتحميل ودايرة تشغيل، بانر ترويجي في الآخر، وخلفية بتوهج.
- **«الأكثر مشاهدة» بقى حقيقي**: عدّاد مشاهدات محلي بيزيد مرة كل تشغيل، والصف بيترتب على أساسه.
- **شاشة الأفلام والمسلسلات**: زرار «تحميل شامل» في الهيدر بيحط كل اللي في الشاشة في الطابور، والشريط الجانبي فيه كل الأقسام وأعدادها.
- **«عن التطبيق»** في الشريط الجانبي وفيه إشعار TMDB.

### Known gaps
- شبكة الأفلام والمسلسلات لسه عمود واحد لكل بوستر (مش عمودين).
- صفحة المسلسل وزرار «الحلقة التالية» في المشغل لسه في النسخة الجاية.

## [0.1.9] - 2026-12-12 (test build)

### Fixed
- **الطابور مبقاش يعلّق**: التحميل اللي كان شغال وقت قفل التطبيق بيرجع ويكمّل لوحده، بدل ما يفضل «في الطابور» للأبد. السبب كان إن الطابور المحفوظ كان بيرجع العناصر لحالة الانتظار من غير ما يشغّل العامل اللي بينفّذها.
- **حجز المشغل مكانش بيبلّغ**: لو المشغل مفتوح والتحميل مستني، السطر بقى يقول «مستني المشغل يقفل» بدل السكوت، وحجز المشغل اللي بيقفل من غير ما يبلّغ بقى بيتلغي بعد ساعة بدل ما يجمّد الطابور.
- **قايمة السطر بقت بالإجراء الصح لحالته**: «ابدأ الآن» و«إيقاف مؤقت» لللي في الطابور، «إيقاف مؤقت» للشغال، «استكمال» للموقوف، «إعادة محاولة» للفاشل.
- «إيقاف الكل» بقى بيوقف اللي في الطابور فورًا بدل ما يسيبه معلّق، والتحميل الموقوف بإيد المستخدم بيفضل موقوف بعد إعادة التشغيل.

### Changed
- سطر التحويلات الطويل اتقصّر لآخر خطوة بس؛ السلسلة الكاملة بتتكتب في اللوج للتشخيص.

## [0.1.8] - 2026-12-12 (test build)

### Added
- **اختيار جودة التحميل**: لو الرابط ماستر بلاي ليست، التطبيق بيسأل قبل ما يبدأ (أعلى جودة / 1080p / 720p …)، والجودة المختارة بتتحمّل فعلًا وبتظهر في سطر التحميل.
- **شاشة التحميلات**: إيقاف الكل، تشغيل الكل، مسح المنتهي.
- **فاصل إعادة المحاولة** في الإعدادات: تلقائي (5 ثانية وبيزيد) أو 5 / 15 / 30 / 60 ثانية.
- **نسخ الرابط** من قايمة سطر التحميل.

## [0.1.7] - 2026-12-12 (test build)

### Fixed
- **تاب المفضلة بيرسم كل عنصر حسب نوعه**: الفيلم والمسلسل بيطلعوا بصورتهم في شبكة البوسترات، ومفيش شارة «مباشر» ولا مستطيل معاينة إلا للقناة.
- تاب المفضلة مش بيعرض تصنيفات الأفلام، عشان ما يخفيش المسلسلات المحفوظة.

## [0.1.6] - 2026-12-12 (test build)

### Added
- **تتبّع التحويلات في التحميل**: 301/302/303/307/308 لحد آخر رابط (بحد أقصى 10 خطوات، وكشف الحلقات المغلقة)، مع نقل الكوكيز والـReferer والـUser-Agent مع كل خطوة، وقراءة صفحة HTML لسحب رابط الميديا الحقيقي.
- **ffmpeg** (ffmpeg-kit-min 8.1.9، LGPL v3) في نسخة arm64 كخطة بديلة لما MediaMuxer يرفض المسارات (AC-3 / E-AC-3 / HEVC في ts). نسخة v7a بقت مش مدعومة لأن ffmpeg مالوش نسخة لها.
- ملف التحميل بياخد امتداده من الرابط النهائي بعد التحويل (مش من الرابط الأصلي).

## [0.1.5] - 2026-12-12 (test build)

### Added
- **A finished playlist download is rewritten as MP4 without re-encoding.** The joined transport stream is copied track by track into an MP4 with the phone's own muxer, so the file opens in any player and gallery; if the streams cannot live in an MP4 the `.ts` is kept instead of losing the file.
- **Speed and time left in the row and in the notification**: megabytes per second, the size so far, and how long is left, plus pause / resume / cancel buttons on the notification itself so a download can be controlled without opening the app.
- **Files are named and filed like a download manager**: an episode is saved as «<المسلسل> S01E02 — <عنوان الحلقة>.mp4» inside a `مسلسلات` subfolder of the chosen folder, a film inside `أفلام`. The subfolder is created once and reused.

### Changed
- The playlist row shows the segment count instead of a byte size, because a playlist has no total size before it is fetched.

### Sizes
- libVLC build: arm64-v8a 24.6 MB · armeabi-v7a 21.9 MB
- Light build: 2.9 MB

## [0.1.4] - 2026-12-11 (test build)

### Added
- **The download queue is saved and comes back after the app is closed.** A transfer that was running or paused is restored in the queue at startup and carries on from the bytes it already has, instead of vanishing with the process. Part files left behind by jobs that are no longer in the queue are deleted at startup.

- **Free space is checked before a transfer starts**, and the message says how many megabytes are missing instead of failing halfway.
- **A network or panel that is not answering is not treated as a failure.** The job waits and retries with a growing gap (5s, 10s, 20s, 40s, 80s, 120s) and shows «مستني الشبكة…»; only a file the server refuses, or a decision of our own, ends a job as failed.
- **The finished size is verified**: the bytes received, the total the server announced and the size on disk must agree, otherwise the job is marked «ناقص» instead of done.
- **Cards show the transfer state** (في الطابور / بيتحمّل % / متوقف / متحمل / فشل) on movie and series cards and on episode rows, and the top bar shows how many transfers are running.

- **Download and favourite buttons sit on the row**: every episode row has a download button and a star, and every movie poster has a download button. Both use the same favourites store as the rest of the app, so the star is the same favourite the app already knows.
- **«تحميل كل الحلقات» above the season**: asks first (how many episodes, how many will actually be added, that the size is not known before downloading), skips what is already downloaded or queued, and then the queue runs them one after another without blocking the app.
- **«كمّل من مكانك» on the home screen**: the last movie or episode that was left halfway, with its poster, its name and the second it stopped at; one tap opens the player and continues from there. It is the shortcut to the resume that already exists since 0.0.8, and it does not appear at all when there is nothing to continue. The position comes from the stored watch progress; the app does not store a duration, so the row shows the stopping time rather than a percentage.
- **A second «كمّل من مكانك» row on the downloads screen** that resumes a paused transfer (or retries the last failed one) with one tap.

### Fixed
- Asking for the same link again after it had finished used to return the old finished job, so a download could not be repeated without deleting it first; only an active job now blocks a new one.
- Deleting a job also removes its resume index file, not just the part file.

## [0.0.12] - 2026-12-11 (test build)

### Added
- **The app opens on the source you were last in**, not on the source list. The last source is remembered between launches; a source that was deleted or cannot be decrypted is skipped. The list is still one back press away.
- **A downloads card on the home screen**, with how many transfers are running, so the queue is not hidden inside Settings.
- **Pause and resume from the download list.** The transfer stops where it is and carries on from the same byte (or the same segment for a playlist) instead of starting over.
- **Preview while downloading**: plays the part file that has already arrived, so the file can be watched before it finishes.

### Fixed
- Playing a finished download now uses the file in the folder the user picked (its `content://` address) instead of the app's temporary copy, which was deleted after saving, so the play action was always missing.
- A paused download says «موقوف مؤقتًا» instead of the message meant for playback pauses.
- **A source that stopped working says so**: one quick call to the panel on the home screen, and a panel that is unreachable (or an inactive subscription) shows «المصدر مش راضي يفتح» with the reason and two buttons, «إعادة المحاولة» and «تغيير المصدر», instead of opening into empty lists.

### Changed
- «تغيير المصدر» now opens the source list on purpose, so the last source is not opened again for the user.

### Sizes
- libVLC build: arm64-v8a 24.5 MB · armeabi-v7a 21.8 MB
- Light build: 2.9 MB

**Verified on the emulator (Android 7.1, API 24):** the app cold-starts straight into the last source; the downloads card is on the home screen; a running download shows its percentage; pause holds the file at exactly the segments that arrived (1,404,548 bytes = five segments) and the row reads «موقوف مؤقتًا»; the preview opens that part file and the player starts decoding it; a stopped panel shows the new dialog with both buttons. **Not verified:** playback to the end (the emulator's software AAC decoder fails to initialise, so audio cannot start there), resume-to-completion in one run, the progress notification on Android 13+, and everything on محمد's phone.



### Fixed
- **Episodes and movies are never refused as "live" any more.** The download guard asked whether the link ended in `.m3u8`, `.ts` or `.m2ts` and treated those as live streams, so a series episode the panel serves as HLS was refused with the live-stream message. The guard now asks only what the item is: a live channel (nothing to save), a series folder (its episodes are downloaded from its page), or an on-demand item (always downloadable). The URL's container no longer decides anything.
- A live channel, a series folder and a broken link now each get their own Arabic message instead of one misleading sentence.

### Added
- **HLS downloads.** When a movie or an episode comes as a playlist, the segments are fetched in order and joined into one file: `.ts` for MPEG-TS, `.mp4` when the playlist uses fragmented MP4. Master playlists pick the highest-bandwidth variant, AES-128 encrypted playlists are decrypted (explicit `IV` or the media sequence number), and a download paused for playback resumes at the next segment instead of starting over.
- **Hand downloads to another app.** Settings → «تحميل ببرنامج خارجي»: a list of known download managers (YTDLnis, 1DM, ADM, FDM, with their published package names) plus a field for any other app's package name. The real stream link is sent to that app; nothing is recorded in this app's download list, and the folder setting is not used. The chosen app is checked first: if it is not installed, or is installed but does not accept the link, the user is told plainly instead of losing the download. When the switch is off, downloads work exactly as before.
- `<queries>` in the manifest, so Android 11+ can see the apps we hand a link to.

### Changed
- The empty download list now says to long-press a movie or an episode.

### Sizes
- libVLC build: arm64-v8a 24.5 MB · armeabi-v7a 21.8 MB
- Light build: 2.9 MB

**Verified on the emulator (Android 7.1, API 24):** an HLS episode downloads and lands in the chosen folder at 2,441,932 bytes, byte-identical to the sum of its nine segments; the external hand-off reaches a stand-in downloader app with the real stream link for both an episode and a movie; the settings screen shows the app list and the package field. **Not verified:** the AES-128 and master-playlist paths, the live refusal message on screen, and anything on محمد's phone or his real panel.



### Added
- The first download asks for the folder itself: if no download folder is saved yet, a short Arabic dialog says the app needs one folder to write its files into (MP4 / MKV / whatever the server serves) and that it is asked once only. The system folder picker opens straight from that dialog, the grant is stored, and the download that was queued starts as soon as the folder is chosen. Cancelling the picker says plainly that nothing was saved.
- Player screenshots go to the phone gallery instead of the app's private data: `Pictures/YallaNshof`. Android 10 and newer write through MediaStore with `IS_PENDING`; Android 7-9 write the file and ask the media scanner to index it, with the normal storage permission requested at that moment (the manifest caps `WRITE_EXTERNAL_STORAGE` at API 28).
- Screenshot capture now retries a failed surface copy and falls back to a window copy (Android 8+) and then to a frame pulled from the stream, so one flaky path no longer loses the picture.

### Changed
- The screenshot toast now shows the gallery path the picture went to.
- A revoked download folder is forgotten, so the next download asks for one again instead of failing.

### Sizes
- libVLC build: arm64-v8a 24.5 MB · armeabi-v7a 21.8 MB
- Light build: 2.9 MB, one APK for both architectures (no native libraries)

**Verified on the emulator (Android 7.1, API 24):** no folder saved -> download tapped -> the Arabic dialog appears -> the picker opens -> choosing Movies resumes the download -> the file lands in `/sdcard/Movies` at 2,263,926 bytes. All variants build and sign.

**Not verified yet:** the gallery screenshot end to end. On the emulator the frame copy from the video surface returns `ERROR_SOURCE_INVALID` (code 3) because the AVD renders in software; the window-copy fallback needs Android 8+ and the stream fallback returns no frame for the test file there. This needs a real phone to confirm.

## [0.0.9] - 2026-12-10 (test build)

### Added
- Two builds from the same source: full (libVLC) and light (Media3/ExoPlayer) with an identical UI. Pick with `ENGINE=vlc` or `ENGINE=exo`.
- New player UI: floating circular buttons over the video (lock, screenshot, zoom, mute, sleep timer, speed, subtitle sync, HW/SW, audio track, subtitles, quality, aspect, stream mode, favourite) plus a rotate button that flips orientation without stopping playback. Swipe for brightness (left) and volume (right), horizontal seek.
- External subtitle file, subtitle encoding (UTF-8 / Windows-1256) and subtitle sync in the libVLC build.
- User-chosen download folder through the Storage Access Framework; finished files are published there and show up in the Files app.

### Changed
- Landscape player fills the screen: libVLC output size now follows layout changes instead of a timer.
- Tool row scrolls horizontally with fading edges; the close button stays visible but dimmed when the controls hide.
- Seek bar is explicitly LTR: elapsed on the left, duration on the right.
- Item kind (movie / episode / live) comes from the panel `stream_type`, never from the URL extension. Live channels have no timeline at all.

### Sizes
- libVLC build: arm64-v8a 24.5 MB · armeabi-v7a 21.8 MB
- Light build: 2.9 MB for both architectures (no native libraries)

### Licensing
- libVLC is used as an LGPL-2.1 library through the official Maven artifact, dynamically linked and replaceable. See `THIRD-PARTY-NOTICES.md` and the in-app About screen.

**Verified:** both builds for both architectures build and sign; a movie and a real HLS live channel play on the emulator in both builds; the live badge shows only for live streams; landscape fills the screen.

**Still needs a real device:** the SAF download folder end to end, external subtitles and Windows-1256 on real files, downloads on a slow network.

## [0.0.7] - 2026-12-10 (نسخة اختبار)

- اتشال شريط التنقل السفلي من الرئيسية والقنوات واتشالت المساحة المحجوزة له. التنقل من كروت الرئيسية وزر الرجوع.
- بحث واحد في القنوات والأفلام والمسلسلات للمصدر الحالي. النتائج في أقسام منفصلة. البحث بفهرس في الذاكرة ويتعامل مع العربي من غير تشكيل والإنجليزي.
- التحديد المتعدد بالضغط المطول وإضافة العناصر للمفضلة. تحميل ملفات الفيديو المباشرة في طابور واحد، مع تقدم وإلغاء واستكمال عبر Range لو السيرفر يدعمه. لما التشغيل يطلب الاتصال، التحميل يقف قبل فتح اتصال المشغل. مفيش إعادة تلقائية بعد الخطأ، ومفيش تنزيل للبث الحي أو HLS في النسخة دي.
- التقرير التشخيصي يعرض أعداد القنوات والأفلام والمسلسلات لكل تصنيف وشكل رد الحلقات، بدون بيانات الدخول أو الروابط. الرد المقطوع أو غير الصالح يظهر كخطأ بدل ما يرجع عناصر ناقصة في صمت. حد الحماية الحالي للرد الواحد 200 ميجابايت، وممكن ذاكرة الجهاز تفرض حد أقل.

**اتحققنا من:** البناء والتوقيع وبيانات حزمة 0.0.7 (versionCode 7، Android 7 أو أحدث). البحث العربي والإنجليزي وتصنيف النتائج على 250,003 عنصر تجريبي، ورفض نماذج JSON مقطوعة.

**لسه محتاج اختبار على جهاز:** التحديد والتحميل والإشعار والاستكمال، شكل الرئيسية والقنوات بعد إزالة الشريط، والبحث والمسلسلات على بيانات الاشتراك الحقيقية. لا توجد لقطات مؤكدة لهذه النسخة حتى الآن. لم نختبر على سيرفر الاشتراك ولم يُدمج ملف إضافي.

## [0.0.6] — 2026-12-10

### أضيف
- **مسلسلات Xtream من البانل نفسه**: get_series_categories و get_series و get_series_info. تاب المسلسلات بقى بيعرض مسلسلات السيرفر بتصنيفاتها، مش تخمين من الاسم.
- **الحلقات مربوطة بالسترومات الحقيقية**: كل حلقة بتاخد stream_id بتاعها من get_series_info وبتتفتح في المشغل مباشرة.
- **شاشة تفاصيل المسلسل من بيانات البانل**: المواسم والحلقات بتيجي من السيرفر، وTMDB بقى إضافة للبوستر والتقييم بس. لو مفيش مفتاح TMDB أو البحث فشل، الصفحة بتفضل شغالة بالحلقات.
- **تقرير تشخيصي في الإعدادات**: بيكتب ملف فيه نسخة التطبيق، نتيجة الاتصال بالسيرفر، عدد الكاتيجوريز لكل نوع (مباشر/VOD/مسلسلات) وعدد العناصر في كل واحدة، عدد المسلسلات، وشكل رد get_series_info وعدد الحلقات لكل موسم — من غير أي يوزر أو باسورد أو توكن أو رابط فيه بيانات دخول.

### اتصلح
- **حد الـ40 ميجا اتشال**: قراءة البلاي ليست بقت لحد 200 ميجا، وأي قطع بيطلع خطأ ظاهر بدل ما يقطع في صمت (وده اللي كان بيخلي قوائم وكاتيجوريز كتير تختفي).
- **تاب المسلسلات مبقاش فاضي في صمت**: بيقول «مفيش مسلسلات في الاشتراك» أو «السيرفر رفض طلب المسلسلات أو الرد مش مفهوم» مع السبب.
- **التصنيف من البانل**: الأفلام والمسلسلات بتتقسم بالـ category_id بتاع السيرفر مش بالاسم (الاسم لسه مستخدم في قوايم M3U لأنها مفيهاش بيانات تصنيف).

### ملاحظات
- الشكل المبني عليه البارسنج هو مواصفة Xtream العلنية. **لسه ما اتأكدش على رد سيرفر محمد الحقيقي** لأن سيرفره بيرفض الاتصال من شبكة الداتا سنتر بتاعتنا (403 من Cloudflare). أول تشغيل على موبايله مع التقرير التشخيصي هيوضح لو فيه فروق.

## [0.0.5] — 2026-12-10

### اتصلح
- **سطح الفيديو بقى في نص الشاشة** رأسيًا وأفقيًا: مسافة فوق ومسافة تحت زي بعض، بنسبة العرض الصح، في أي وضع عرض أو وهو لسه بيحمّل.
- **شاشة الخطأ والتحميل**: الرسالة وزر «إعادة المحاولة» في نص المساحة الحرة بدل ما يكونوا مرفوعين فوق.
- **زر الإغلاق (X) بقى ظاهر دايمًا** في المشغل، حتى لو باقي الكنترولز مخفية أو الشاشة شايفة رسالة خطأ، فالمستخدم يقدر يخرج في أي وقت.
- **خط شرايح التصنيفات اتكبّر** لـ13sp بسطر واحد ونص مختصر لو طال، والشرايح لسه جوه العمود اليمين.
- **زر تحديث القايمة**: مهلة الشبكة بقت 20 ثانية للاتصال و45 للقراءة، والتحديث الفاشل مش بيمسح القايمة المعروضة. وكان بيطلع توست «تعذّر تحديث القايمة» حتى لما التحديث ينجح — بقى يطلع «اتحدّثت القايمة».

### ملاحظات
- توسيط الفيديو **مش متأكد منه بصريًا على المحاكي**: المحاكي هنا مش بيفك ترميز H.264 خالص، فمفيش لقطة فيها فيديو حقيقي. محتاج تأكيد على موبايل حقيقي.

## [0.0.4] — 2026-12-10

### أضيف
- **زر تحديث القايمة**: دايرة صغيرة بعلامة سهمين فوق قايمة القنوات (بره منطقة المحتوى)، بتعمل ريفريش للقايمة من المصدر وتجيب التصنيفات والقنوات الجديدة، مع رسالة «بيتم تحديث القايمة…» ولفة على الزر، ورسالة واضحة لو المصدر وقع. بتفضل مكانه في القايمة والمفضلة زي ما هما.
- **أزرار المشغل**: −10 ثانية و +10 ثانية في شريط الكنترولز السفلي جنب التشغيل/الإيقاف، اختيار السرعة (0.5x–2x)، اختيار الترجمة، واختيار مسار الصوت والجودة ونسبة العرض.
- **إيماءات المشغل**: ضغطة واحدة تظهر/تخفي الكنترولز، دبل تيب يمين/شمال = ±10 ثانية، دبل تيب في النص = تشغيل/إيقاف، سحب رأسي على النص الشمال = السطوع وعلى اليمين = الصوت، مع مؤشر بالنسبة المئوية.
- **المشغل المصغر التلقائي**: الفيديو بيكمل في نافذة صغيرة (صورة داخل صورة) لما يخرج من التطبيق، على أندرويد 8 وأحدث.

### اتصلح
- كنترولز المشغل مبقتش تلزق في شريط تنقل النظام (مسافة سفلية بتتحسب من الشريط).
- أزرار الـ10 ثواني خرجت من نص الشاشة، ومش بتظهر فوق رسالة خطأ أو بوستر.
- قايمة القنوات وعمود التصنيفات بقى ليهم مسافة سفلية، فآخر صف بيتزحلق كامل فوق الشريط السفلي.

### ملاحظات
- صف التشغيل/الإيقاف وأزرار الـ10 ثواني **مش متأكد منه على المحاكي**: المحاكي هنا مش بيقدر يفك ترميز H.264 خالص، فالصف مش ظاهر في أي لقطة. محتاج تأكيد على موبايل حقيقي.
- الصور اللي في الريبورت متصورة على المحاكي؛ شكل الكنترولز والإيماءات هو اللي متأكد منه، مش التشغيل نفسه.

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

