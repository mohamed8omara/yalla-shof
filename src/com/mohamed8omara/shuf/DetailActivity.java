package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Movie / series page: TMDB data when the user has added a key, panel data otherwise.
 * Nothing here plays until the user taps the play button.
 */
public class DetailActivity extends Activity {

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        DownloadSelection.onPickerResult(this, request, result, data);
    }
    private Store store;
    private String name, url, sourceId, key, streamId, logo, seriesId;
    private boolean vod, series;
    private final Map<String, List<Channel>> panelSeasons = new TreeMap<>();
    private String panelError;
    private final java.util.LinkedHashSet<Channel> selectedEpisodes = new java.util.LinkedHashSet<>();
    /** صور الحلقات اللي اتعرضت خلاص، عشان مفيش صورة واحدة تتكرر على كل صف. */
    private final java.util.HashSet<String> seenEpisodeThumbs = new java.util.HashSet<>();
    private final java.util.Map<Channel, View> episodeRows = new java.util.LinkedHashMap<>();
    private LinearLayout episodeActions;
    private TextView episodeCount;
    private Tmdb.Item item;
    private LinearLayout seasons, episodes, similar;
    private TextView seasonsLabel, similarLabel, castLabel, cast, overview, meta, genres, title, hint;
    private int selectedSeason = -1;
    private boolean hasKey;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            build();
        } catch (Throwable t) {
            showFailure(t);
        }
    }

    /** شاشة بديلة بسيطة بدل ما التطبيق يقفل لو حاجة في الصفحة وقعت */
    private void showFailure(Throwable t) {
        try {
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setBackgroundColor(0xFF0E1620);
            box.setGravity(Gravity.CENTER);
            int pad = (int) (24 * getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad, pad, pad);
            TextView head = new TextView(this);
            head.setText(name == null ? getString(R.string.app_name) : name);
            head.setTextColor(0xFFF2F5F8);
            head.setTextSize(18);
            head.setGravity(Gravity.CENTER);
            box.addView(head);
            TextView why = new TextView(this);
            why.setText(getString(R.string.detail_failed) + "\n" + t);
            why.setTextColor(0xFF9FB0C0);
            why.setTextSize(12);
            why.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = pad / 2;
            box.addView(why, lp);
            TextView back = new TextView(this);
            back.setText(R.string.back);
            back.setTextColor(0xFF061A24);
            back.setBackgroundResource(R.drawable.bg_chip_selected);
            back.setPadding(pad, pad / 2, pad, pad / 2);
            back.setGravity(Gravity.CENTER);
            back.setFocusable(true);
            back.setOnClickListener(v -> finish());
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
            bl.topMargin = pad;
            bl.gravity = Gravity.CENTER;
            box.addView(back, bl);
            setContentView(box);
        } catch (Throwable ignored) {
            finish();
        }
    }

    private void build() {
        Ui.tint(getWindow());
        setContentView(R.layout.activity_detail);
        store = Store.get(this);
        Intent i = getIntent();
        name = i.getStringExtra("name");
        url = i.getStringExtra("url");
        sourceId = i.getStringExtra("source");
        key = i.getStringExtra("key");
        streamId = i.getStringExtra("stream_id");
        logo = i.getStringExtra("logo");
        vod = i.getBooleanExtra("vod", true);
        series = i.getBooleanExtra("series", false);
        seriesId = i.getStringExtra("series_id");

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        title = (TextView) findViewById(R.id.title);
        title.setTypeface(Ui.display(this));
        meta = (TextView) findViewById(R.id.meta);
        meta.setTypeface(Ui.plex(this, 500));
        genres = (TextView) findViewById(R.id.genres);
        overview = (TextView) findViewById(R.id.overview);
        cast = (TextView) findViewById(R.id.cast);
        castLabel = (TextView) findViewById(R.id.cast_label);
        seasonsLabel = (TextView) findViewById(R.id.seasons_label);
        similarLabel = (TextView) findViewById(R.id.similar_label);
        hint = (TextView) findViewById(R.id.tmdb_hint);
        seasons = (LinearLayout) findViewById(R.id.seasons);
        episodes = (LinearLayout) findViewById(R.id.episodes);
        similar = (LinearLayout) findViewById(R.id.similar);

        // التبويبات: الحلقات / معلومات / مشابه — نفس تقسيم اللوحة
        final TextView tabEp = (TextView) findViewById(R.id.tab_episodes);
        final TextView tabInfo = (TextView) findViewById(R.id.tab_info);
        final TextView tabSim = (TextView) findViewById(R.id.tab_similar);
        View.OnClickListener tabClick = v -> {
            boolean ep = v.getId() == R.id.tab_episodes;
            boolean info = v.getId() == R.id.tab_info;
            showTab(ep, info, !ep && !info);
            markTab(tabEp, ep);
            markTab(tabInfo, info);
            markTab(tabSim, !ep && !info);
        };
        tabEp.setOnClickListener(tabClick);
        tabInfo.setOnClickListener(tabClick);
        tabSim.setOnClickListener(tabClick);
        // الافتراضي: الحلقات لو المسلسل فيه حلقات، وإلا معلومات
        markTab(tabEp, false);
        markTab(tabInfo, true);
        markTab(tabSim, false);
        showTab(false, true, false);

        // نفس الشريط السفلي، والتاب المحدد هو اللي جيت منه
        int fromTab = getIntent().getIntExtra("tab", series ? 3 : 1);
        BottomNav.attach(this, fromTab == 0 ? BottomNav.TAB_LIVE : fromTab == 1 ? BottomNav.TAB_MOVIES
                : fromTab == 3 ? BottomNav.TAB_SERIES : BottomNav.TAB_NONE, sourceId);
        // من غير TMDB مفيش صورة خلفية: الهيرو بيتقصّر ومفيش مساحة سودة فاضية
        // الشريط اللي فوق اتشال خالص: الصفحة بتبدأ بالبوستر والاسم، وسهم الرجوع عايم فوق المحتوى
        View heroBox = findViewById(R.id.hero);
        if (heroBox != null) heroBox.setVisibility(View.GONE);
        View contentRoot = findViewById(android.R.id.content);
        if (contentRoot instanceof android.widget.FrameLayout) {
            android.widget.ImageButton floatingBack = new android.widget.ImageButton(this);
            floatingBack.setImageResource(R.drawable.ic_back);
            floatingBack.setBackgroundResource(R.drawable.bg_button_secondary);
            floatingBack.setContentDescription(getString(R.string.back));
            floatingBack.setPadding(dp(10), dp(10), dp(10), dp(10));
            floatingBack.setOnClickListener(v -> finish());
            // على الشمال فوق، بعيد عن البوستر اللي على اليمين
            android.widget.FrameLayout.LayoutParams fp = new android.widget.FrameLayout.LayoutParams(
                    dp(40), dp(40), Gravity.TOP | Gravity.END);
            fp.setMargins(0, dp(10), dp(10), 0);
            ((android.widget.FrameLayout) contentRoot).addView(floatingBack, fp);
            // المحتوى ينزل شوية تحت الزرار العايم
            View scroller = findViewById(android.R.id.content);
            ViewGroup inner = null;
            if (scroller instanceof ViewGroup && ((ViewGroup) scroller).getChildCount() > 0) {
                View first = ((ViewGroup) scroller).getChildAt(0);
                if (first instanceof ViewGroup && ((ViewGroup) first).getChildCount() > 0
                        && ((ViewGroup) first).getChildAt(0) instanceof ViewGroup) {
                    inner = (ViewGroup) ((ViewGroup) first).getChildAt(0);
                }
            }
            if (inner != null) inner.setPadding(inner.getPaddingLeft(), dp(56),
                    inner.getPaddingRight(), inner.getPaddingBottom());
        }
        // شارة «فيلم/مسلسل» كانت معلقة في الفراغ: النوع بيبان من العنوان والبيانات
        findViewById(R.id.kind_badge).setVisibility(View.GONE);
        // تاب الحلقات للمسلسلات بس
        View tabEpisodes = findViewById(R.id.tab_episodes);
        if (!series && tabEpisodes != null) tabEpisodes.setVisibility(View.GONE);
        title.setText(name == null ? "" : name);
        overview.setText(R.string.detail_loading);
        if (logo != null && !logo.isEmpty()) {
            ImageLoader.get().load(logo, (ImageView) findViewById(R.id.poster), R.drawable.bg_card);
        }

        findViewById(R.id.play).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { play(); }
        });

        String tmdbKey = store.tmdbKey();
        // TMDB مقفول افتراضياً: مفيش أي طلب لحد ما المستخدم يفتحه من الإعدادات
        hasKey = store.tmdbEnabled() && Tmdb.looksValid(tmdbKey);
        if (isPanelSeries()) {
            // episodes come from the panel itself; TMDB only decorates the page
            hint.setVisibility(View.GONE);
            ImageView backdropImage = findViewById(R.id.backdrop);
            backdropImage.setVisibility(View.GONE);
            View hero = (View) backdropImage.getParent();
            android.view.ViewGroup.LayoutParams heroParams = hero.getLayoutParams();
            heroParams.height = dp(118);
            hero.setLayoutParams(heroParams);
            hero.setBackgroundResource(R.drawable.bg_hero_fallback);
            TextView favorite = findViewById(R.id.play);
            favorite.setText(store.isFavorite(sourceId, key) ? R.string.fav_remove : R.string.fav_add);
            favorite.setOnClickListener(v -> {
                boolean isFavorite = store.toggleFavorite(sourceId, key);
                favorite.setText(isFavorite ? R.string.fav_remove : R.string.fav_add);
            });
            if (hasKey) load(tmdbKey); else showPanelOnly();
            loadPanelSeries();
        } else if (!hasKey) {
            showPanelOnly();
        } else {
            load(tmdbKey);
        }
    }

    /** الاسم اللي المستخدم داس عليه مقابل الاسم اللي TMDB رجّعه. */
    private static boolean sameTitle(String mine, String theirs) {
        String a = norm(mine), b = norm(theirs);
        if (a.isEmpty() || b.isEmpty()) return false;
        return a.equals(b) || a.startsWith(b) || b.startsWith(a);
    }

    private static String norm(String s) {
        if (s == null) return "";
        String lower = s.toLowerCase(java.util.Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lower.length(); i++) {
            char ch = lower.charAt(i);
            if (Character.isLetterOrDigit(ch)) sb.append(ch);
            else if (Character.isWhitespace(ch)) sb.append(' ');
        }
        return sb.toString().trim();
    }

    /** حالة العمل من TMDB إنجليزي: بتتعرض عربي. */
    private String arStatus(String status) {
        if (status == null) return "";
        String t = status.trim();
        String low = t.toLowerCase(java.util.Locale.ROOT);
        if (low.startsWith("returning")) return "مسلسل مستمر";
        if (low.equals("ended")) return "منتهي";
        if (low.equals("released")) return "صادر";
        if (low.equals("in production")) return "تحت الإنتاج";
        if (low.equals("canceled") || low.equals("cancelled")) return "متوقف";
        if (low.equals("planned")) return "مخطط";
        if (low.equals("rumored")) return "متداول";
        if (low.equals("pilot")) return "حلقة تجريبية";
        return t;
    }

    private boolean isPanelSeries() {
        return seriesId != null && !seriesId.isEmpty();
    }

    /** عدد الحلقات جنب البوستر في صفحة التفاصيل. */
    private void showEpisodeCount() {
        if (meta == null) return;
        int n = store.episodeCount(sourceId, key);
        if (n <= 0 && !panelSeasons.isEmpty()) {
            n = 0;
            for (List<Channel> list : panelSeasons.values()) n += list.size();
        }
        if (n <= 0) return;
        String count = getString(R.string.episodes_count, Ui.arabic(String.valueOf(n)));
        String current = meta.getText() == null ? "" : meta.getText().toString().trim();
        if (current.contains(count)) return;
        meta.setText(current.isEmpty() ? count : current + "  ·  " + count);
    }

    private void showPanelOnly() {
        hint.setVisibility(View.GONE);
        overview.setText(R.string.detail_no_match);
        castLabel.setVisibility(View.GONE);
        cast.setVisibility(View.GONE);
        if (!isPanelSeries()) seasonsLabel.setVisibility(View.GONE);
        similarLabel.setVisibility(View.GONE);
        meta.setText(series ? getString(R.string.detail_series) : getString(R.string.detail_movie));
    }

    private void load(final String tmdbKey) {
        final String query = name == null ? "" : name;
        new Thread(new Runnable() {
            @Override public void run() {
                final Tmdb.Item found = Tmdb.find(tmdbKey, query);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing()) return;
                        // TMDB بيرجّع أقرب نتيجة بالاسم، وساعات حاجة تانية خالص:
                        // مش بنقبل النتيجة غير لو الاسم نفسه، وإلا الصفحة تفضل على بيانات المصدر
                        if (found == null || !sameTitle(name, found.title)) { showPanelOnly(); return; }
                        item = found;
                        if (found.rating != null && !found.rating.isEmpty()) {
                            store.putRating(sourceId, key, found.rating);
                        }
                        bind();
                    }
                });
            }
        }).start();
    }

    private void bind() {
        hint.setVisibility(View.GONE);
        if (item.title != null && !item.title.isEmpty()) title.setText(item.title);
        if (item.backdrop != null) {
            ImageLoader.get().load(item.backdrop, (ImageView) findViewById(R.id.backdrop), R.drawable.bg_hero);
        }
        if (item.poster != null) {
            ImageLoader.get().load(item.poster, (ImageView) findViewById(R.id.poster), R.drawable.bg_card);
        }
        StringBuilder m = new StringBuilder();
        if (!item.year.isEmpty()) m.append(item.year);
        if (!item.rating.isEmpty()) { if (m.length() > 0) m.append(" · "); m.append("★ ").append(item.rating); }
        if (!item.status.isEmpty()) { if (m.length() > 0) m.append(" · "); m.append(arStatus(item.status)); }
        meta.setText(Ui.arabic(m.toString()));
        genres.setText(item.genres);
        if (item.overview != null && !item.overview.trim().isEmpty()) {
            overview.setText(item.overview.trim());
        } else {
            overview.setText(R.string.detail_no_match);
        }
        if (item.cast != null && !item.cast.isEmpty()) {
            castLabel.setVisibility(View.VISIBLE);
            cast.setVisibility(View.VISIBLE);
            cast.setText(item.cast);
        }
        showEpisodeCount();
        if (!isPanelSeries() && !item.seasons.isEmpty()) {
            seasonsLabel.setVisibility(View.VISIBLE);
            buildSeasons();
        }
        if (!item.similar.isEmpty()) {
            similarLabel.setVisibility(View.VISIBLE);
            buildSimilar();
        }
    }

    private void buildSeasons() {
        seasons.removeAllViews();
        for (int i = 0; i < item.seasons.size(); i++) {
            final String[] s = item.seasons.get(i);
            TextView chip = new TextView(this);
            chip.setText(getString(R.string.season) + " " + Ui.arabic(s[0]));
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setBackgroundResource(R.drawable.sel_chip);
            chip.setTextColor(Color.WHITE);
            chip.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openSeason(s[0]); }
            });
            seasons.addView(chip);
        }
        openSeason(item.seasons.get(0)[0]);
    }

    private void openSeason(final String number) {
        if (item == null) return;
        seenEpisodeThumbs.clear();
        episodes.removeAllViews();
        TextView loading = new TextView(this);
        loading.setText(R.string.detail_loading);
        loading.setTextColor(getResources().getColor(R.color.text_dim));
        loading.setTextSize(12);
        episodes.addView(loading);
        final String tmdbKey = store.tmdbKey();
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String[]> eps = Tmdb.episodes(tmdbKey, item.id, number);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing()) return;
                        episodes.removeAllViews();
                        if (eps == null || eps.isEmpty()) {
                            TextView t = new TextView(DetailActivity.this);
                            t.setText(R.string.detail_no_match);
                            t.setTextColor(getResources().getColor(R.color.text_dim));
                            t.setTextSize(12);
                            episodes.addView(t);
                            return;
                        }
                        for (String[] e : eps) episodes.addView(episodeRow(e));
                    }
                });
            }
        }).start();
    }

    /** صف الحلقة زي اللوحة: نص (عنوان + سطر بيانات) على اليمين، صورة مصغّرة على الشمال، وأيقونة تحميل. */
    private View episodeRow(String[] e) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(10), dp(4), dp(10));
        row.setBackgroundResource(R.drawable.sel_episode_row);
        row.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        row.setLayoutParams(lp);

        // الصورة بتتكرر من المصدر على كل الحلقات: لو اتشافت قبل كده بنعرض رقم الحلقة بدالها
        String thumbUrl = e.length > 3 && e[3] != null ? e[3] : "";
        View left;
        if (!thumbUrl.isEmpty() && seenEpisodeThumbs.add(thumbUrl)) {
            ImageView thumb = new ImageView(this);
            thumb.setBackgroundResource(R.drawable.bg_card_round);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageLoader.get().load(thumbUrl, thumb, R.drawable.bg_card_round);
            left = thumb;
        } else {
            TextView numBox = new TextView(this);
            numBox.setBackgroundResource(R.drawable.bg_card_round);
            numBox.setGravity(Gravity.CENTER);
            numBox.setTextColor(getColor(R.color.text_dim));
            numBox.setTextSize(13);
            numBox.setText(Ui.arabic(e[0] == null ? "" : e[0].trim()));
            left = numBox;
        }
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(96), dp(56));
        tp.setMarginEnd(dp(12));
        row.addView(left, tp);

        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(words, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        String code = e[0] == null ? "" : e[0].trim();
        String number = Ui.arabic(code);
        TextView nm = new TextView(this);
        String title = e[1] == null ? "" : e[1].trim();
        String bare = code.replaceAll("\\D", "");
        // المصدر بيرجّع اسم المسلسل نفسه أو الكود مرتين: بنستبدلهم بـ«الحلقة n»
        if (title.isEmpty() || title.equalsIgnoreCase(name == null ? "" : name.trim())
                || title.equalsIgnoreCase(code)
                || title.toUpperCase(java.util.Locale.ROOT).startsWith(code.toUpperCase(java.util.Locale.ROOT))) {
            title = getString(R.string.episodes) + " " + (bare.isEmpty() ? number : Ui.arabic(bare));
        }
        nm.setText(Ui.arabic(title));
        nm.setTextColor(getResources().getColor(R.color.cream));
        nm.setTextSize(14);
        nm.setTypeface(Ui.plex(this, 500));
        nm.setGravity(Gravity.START);
        nm.setMaxLines(1);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(nm);

        TextView meta = new TextView(this);
        meta.setText(e[2] == null || e[2].isEmpty() ? "" : Ui.arabic(e[2]));
        meta.setTextColor(getResources().getColor(R.color.faint));
        meta.setTextSize(11);
        meta.setGravity(Gravity.START);
        meta.setMaxLines(1);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = dp(4);
        words.addView(meta, mp);

        ImageView dl = new ImageView(this);
        dl.setImageResource(R.drawable.ic_download);
        dl.setColorFilter(getResources().getColor(R.color.faint));
        dl.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(dp(34), dp(34));
        dp2.setMarginStart(dp(8));
        dl.setContentDescription(getString(R.string.download));
        row.addView(dl, dp2);
        return row;
    }

    private void loadPanelSeries() {
        seasonsLabel.setVisibility(View.VISIBLE);
        episodes.removeAllViews();
        TextView loading = new TextView(this);
        loading.setText(R.string.series_loading);
        loading.setTextColor(getResources().getColor(R.color.text_dim));
        loading.setTextSize(12);
        episodes.addView(loading);
        new Thread(new Runnable() {
            @Override public void run() {
                List<Channel> eps = new ArrayList<>();
                String err = null;
                try {
                    Source src = store.source(sourceId);
                    if (src == null || !src.isXtream()) {
                        err = "السورس مش Xtream";
                    } else {
                        eps = new XtreamClient(src.server, src.username, src.password).seriesEpisodes(seriesId);
                    }
                } catch (Exception e) {
                    err = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                }
                if (eps != null && !eps.isEmpty()) store.putEpisodeCount(sourceId, key, eps.size());
                final List<Channel> fEps = eps;
                final String fErr = err;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing()) return;
                        episodes.removeAllViews();
                        if (fErr != null) {
                            panelError = fErr;
                            TextView t = new TextView(DetailActivity.this);
                            t.setText(getString(R.string.series_failed) + " — " + fErr);
                            t.setTextColor(getResources().getColor(R.color.text_dim));
                            t.setTextSize(12);
                            episodes.addView(t);
                            return;
                        }
                        if (fEps.isEmpty()) {
                            TextView t = new TextView(DetailActivity.this);
                            t.setText(R.string.series_no_episodes);
                            t.setTextColor(getResources().getColor(R.color.text_dim));
                            t.setTextSize(12);
                            episodes.addView(t);
                            return;
                        }
                        panelSeasons.clear();
                        for (Channel e : fEps) {
                            String k = e.group == null ? "1" : e.group;
                            List<Channel> l = panelSeasons.get(k);
                            if (l == null) { l = new ArrayList<>(); panelSeasons.put(k, l); }
                            l.add(e);
                        }
                        showEpisodeCount();
                        buildPanelSeasons();
                    }
                });
            }
        }).start();
    }

    private void buildPanelSeasons() {
        seasons.removeAllViews();
        for (final String key : panelSeasons.keySet()) {
            TextView chip = new TextView(this);
            chip.setText(getString(R.string.season) + " " + Ui.arabic(key) + "  ·  "
                    + Ui.arabic(String.valueOf(panelSeasons.get(key).size())));
            chip.setTag(key);
            chip.setTextSize(12);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            chip.setBackgroundResource(R.drawable.sel_chip);
            chip.setTextColor(Color.WHITE);
            chip.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(dp(8));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { openPanelSeason(key); }
            });
            seasons.addView(chip);
        }
        if (!panelSeasons.isEmpty()) openPanelSeason(panelSeasons.keySet().iterator().next());
    }

    private void openPanelSeason(String key) {
        seenEpisodeThumbs.clear();
        selectedEpisodes.clear();
        for (int idx = 0; idx < seasons.getChildCount(); idx++) {
            View chip = seasons.getChildAt(idx);
            boolean selected = key.equals(chip.getTag());
            chip.setBackgroundResource(selected ? R.drawable.bg_home_card : R.drawable.bg_home_action);
        }
        episodeRows.clear();
        episodes.removeAllViews();
        episodeActions = new LinearLayout(this);
        episodeActions.setGravity(Gravity.CENTER_VERTICAL);
        episodeActions.setOrientation(LinearLayout.HORIZONTAL);
        episodeCount = new TextView(this);
        episodeCount.setTextColor(getColor(R.color.text));
        episodeActions.addView(episodeCount, new LinearLayout.LayoutParams(0, dp(48), 1));
        episodeCount.setGravity(Gravity.CENTER_VERTICAL);
        episodeAction(R.string.fav_add_many, v -> {
            store.addEpisodeFavorites(sourceId, selectedEpisodes);
            Ui.toast(this, getString(R.string.selected_n, selectedEpisodes.size()));
            clearEpisodeSelection();
        });
        episodeAction(R.string.download, v -> {
            DownloadSelection.enqueue(this, selectedEpisodes);
            clearEpisodeSelection();
        });
        episodeAction(R.string.close, v -> clearEpisodeSelection());
        episodes.addView(episodeActions);
        episodeActions.setVisibility(View.GONE);
        List<Channel> list = panelSeasons.get(key);
        if (list == null) return;
        episodes.addView(bulkRow(key, list));
        // the season's episodes travel with the player, so it can move to the next one by itself
        StringBuilder epsJson = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Channel x = list.get(i);
            if (i > 0) epsJson.append(',');
            epsJson.append("{\"n\":").append(Json.quote(x.name == null ? "" : x.name))
                    .append(",\"u\":").append(Json.quote(x.url == null ? "" : x.url))
                    .append(",\"k\":").append(Json.quote(x.key()))
                    .append(",\"i\":").append(Json.quote(x.id == null ? "" : x.id))
                    .append('}');
        }
        epsJson.append(']');
        final String queue = epsJson.toString();
        for (final Channel e : list) {
            final int epIndex = list.indexOf(e);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(10), dp(10), dp(10));
            row.setBackgroundResource(R.drawable.bg_card);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            row.setLayoutParams(lp);

            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams pic = new LinearLayout.LayoutParams(dp(84), dp(54));
            pic.setMarginEnd(dp(10));
            row.addView(thumb, pic);
            ImageLoader.get().load(e.logo == null ? logo : e.logo, thumb, R.drawable.ic_series_home);
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            TextView nm = new TextView(this);
            String display = e.name;
            if (key.matches("[0-9]{1,3}") && e.num > 0) display += "  " + String.format(java.util.Locale.ROOT,"S%02dE%02d", Integer.parseInt(key), e.num);
            if (key.matches("[0-9]{1,3}")) {
                String seriesName = name == null ? "" : name;
                String ep = String.format(java.util.Locale.ROOT, "S%02dE%02d", Integer.parseInt(key), Math.max(1, e.num));
                String head = seriesName.isEmpty() ? ep : seriesName + " " + ep;
                String title = e.name == null ? "" : e.name.trim();
                // the server often names the episode after the series and the number, so appending
                // it again gave "حي محتمل S01E25 — حي محتمل S01E25"
                if (title.isEmpty() || title.equalsIgnoreCase(head) || title.equalsIgnoreCase(ep)) e.downloadName = head;
                else if (title.contains(ep)) e.downloadName = title;
                else e.downloadName = head + " — " + title;
            }
            String badge = Downloader.badge(this, e.url);
            if (badge == null) {
                nm.setText(display);
            } else {
                android.text.SpannableString sp = new android.text.SpannableString(display + "  ·  " + badge);
                sp.setSpan(new android.text.style.ForegroundColorSpan(getColor(R.color.accent)),
                        display.length(), sp.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                nm.setText(sp);
            }
            nm.setTextColor(getColor(R.color.text));
            nm.setTextSize(14);
            labels.addView(nm);
            if (e.episodeDuration != null) {
                TextView runtime = new TextView(this);
                runtime.setText(e.episodeDuration);
                runtime.setTextColor(getColor(R.color.text_dim));
                runtime.setTextSize(12);
                labels.addView(runtime);
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (!selectedEpisodes.isEmpty()) { toggleEpisode(e); return; }
                    Intent p = new Intent(DetailActivity.this, PlayerActivity.class);
                    p.putExtra("url", e.url);
                    p.putExtra("name", e.name);
                    p.putExtra("vod", true);
                    p.putExtra("source", sourceId);
                    p.putExtra("key", e.key());
                    p.putExtra("episode", true);
                    p.putExtra("logo", e.logo == null ? logo : e.logo);
                    p.putExtra("stream_id", e.id);
                    p.putExtra("eps", queue);
                    p.putExtra("ep_index", epIndex);
                    startActivity(p);
                }
            });
            row.addView(rowActions(e), new LinearLayout.LayoutParams(-2, -2));
            episodeRows.put(e, row);
            row.setOnLongClickListener(v -> { toggleEpisode(e); return true; });
            row.setFocusable(true);
            episodes.addView(row);
        }
    }

    /** «تحميل كل حلقات الموسم» — asks first, then queues what is not already there. */
    private View bulkRow(final String season, final List<Channel> list) {
        final TextView b = new TextView(this);
        b.setText(getString(R.string.dl_all_episodes, Ui.arabic(String.valueOf(list.size()))));
        b.setTextColor(getColor(R.color.text));
        b.setBackgroundResource(R.drawable.sel_chip);
        b.setGravity(Gravity.CENTER);
        b.setTextSize(13);
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(UiDimensions.CHIP)));
        b.setFocusable(true);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                int pending = 0;
                for (Channel e : list) if (Downloader.jobFor(DetailActivity.this, e.url) == null) pending++;
                new android.app.AlertDialog.Builder(DetailActivity.this)
                        .setTitle(R.string.dl_all_title)
                        .setMessage(getString(R.string.dl_all_body, list.size(), pending))
                        .setPositiveButton(R.string.yes, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int w) {
                                List<Channel> queue = new ArrayList<>();
                                for (Channel e : list) if (Downloader.jobFor(DetailActivity.this, e.url) == null) queue.add(e);
                                DownloadSelection.enqueue(DetailActivity.this, queue);
                            }
                        })
                        .setNegativeButton(R.string.no, null)
                        .show();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        b.setLayoutParams(lp);
        return b;
    }

    /** Download and favourite buttons that sit on the row itself, not behind a long press. */
    private LinearLayout rowActions(final Channel e) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        ImageView dl = new ImageView(this);
        dl.setImageResource(R.drawable.ic_download);
        dl.setContentDescription(getString(R.string.download));
        dl.setPadding(dp(6), dp(6), dp(6), dp(6));
        dl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                DownloadSelection.enqueue(DetailActivity.this, java.util.Collections.singletonList(e));
            }
        });
        ImageView star = new ImageView(this);
        star.setPadding(dp(6), dp(6), dp(6), dp(6));
        star.setImageResource(store.isFavorite(sourceId, e.key()) ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        star.setContentDescription(getString(store.isFavorite(sourceId, e.key()) ? R.string.fav_remove : R.string.fav_add));
        star.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!store.isFavorite(sourceId, e.key())) store.addEpisodeFavorites(sourceId, java.util.Collections.singletonList(e));
                else store.toggleFavorite(sourceId, e.key());
                ((ImageView) v).setImageResource(store.isFavorite(sourceId, e.key()) ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
            }
        });
        box.addView(dl, new LinearLayout.LayoutParams(dp(34), dp(34)));
        box.addView(star, new LinearLayout.LayoutParams(dp(34), dp(34)));
        return box;
    }

    private void episodeAction(int label, View.OnClickListener action) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextColor(getColor(R.color.text));
        b.setBackgroundResource(R.drawable.sel_chip);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), 0, dp(10), 0);
        b.setFocusable(true);
        b.setOnClickListener(action);
        episodeActions.addView(b, new LinearLayout.LayoutParams(-2, dp(44)));
    }

    private void toggleEpisode(Channel c) {
        if (!selectedEpisodes.remove(c)) selectedEpisodes.add(c);
        refreshEpisodeSelection();
    }

    private void clearEpisodeSelection() { selectedEpisodes.clear(); refreshEpisodeSelection(); }

    private void refreshEpisodeSelection() {
        episodeActions.setVisibility(selectedEpisodes.isEmpty() ? View.GONE : View.VISIBLE);
        episodeCount.setText(getString(R.string.selected_n, selectedEpisodes.size()));
        for (Map.Entry<Channel, View> e : episodeRows.entrySet())
            e.getValue().setAlpha(selectedEpisodes.isEmpty() || selectedEpisodes.contains(e.getKey()) ? 1f : 0.55f);
    }

    @Override public void onBackPressed() {
        if (selectedEpisodes.isEmpty()) super.onBackPressed(); else clearEpisodeSelection();
    }

    private void buildSimilar() {
        similar.removeAllViews();
        for (Tmdb.Item s : item.similar) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(84), dp(120));
            lp.setMarginEnd(dp(8));
            iv.setLayoutParams(lp);
            iv.setBackgroundResource(R.drawable.bg_card);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (s.poster != null) ImageLoader.get().load(s.poster, iv, R.drawable.bg_card);
            similar.addView(iv);
        }
    }

    private void play() {
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("url", url);
        i.putExtra("name", name);
        i.putExtra("logo", logo);
        i.putExtra("vod", vod);
        i.putExtra("source", sourceId);
        i.putExtra("key", key);
        i.putExtra("stream_id", streamId);
        startActivity(i);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    /** يظهر قسم واحد من التلاتة ويخفي الباقي — الحالة بتتحسب من المحتوى نفسه كل مرة. */
    private void showTab(boolean episodesOn, boolean infoOn, boolean similarOn) {
        View seasonsLabel = findViewById(R.id.seasons_label);
        View castView = findViewById(R.id.cast);
        View castLabelView = findViewById(R.id.cast_label);
        View simView = findViewById(R.id.similar);
        View simLabel = findViewById(R.id.similar_label);
        View hintView = findViewById(R.id.tmdb_hint);
        boolean hasEpisodes = episodes != null && episodes.getChildCount() > 0;
        boolean hasSeasons = seasons != null && seasons.getChildCount() > 0;
        boolean hasSimilar = simView != null && ((ViewGroup) simView).getChildCount() > 0;
        boolean hasCast = castView != null && ((TextView) castView).getText().length() > 0;
        boolean hasOverview = overview != null && overview.getText().length() > 0;
        if (seasons != null) seasons.setVisibility(episodesOn && hasSeasons ? View.VISIBLE : View.GONE);
        if (seasonsLabel != null) seasonsLabel.setVisibility(episodesOn && hasSeasons ? View.VISIBLE : View.GONE);
        if (episodes != null) episodes.setVisibility(episodesOn && hasEpisodes ? View.VISIBLE : View.GONE);
        if (overview != null) overview.setVisibility(infoOn && hasOverview ? View.VISIBLE : View.GONE);
        if (castView != null) castView.setVisibility(infoOn && hasCast ? View.VISIBLE : View.GONE);
        if (castLabelView != null) castLabelView.setVisibility(infoOn && hasCast ? View.VISIBLE : View.GONE);
        if (hintView != null) hintView.setVisibility(View.GONE);
        if (seasonsLabel != null && infoOn) seasonsLabel.setVisibility(View.GONE);
        if (simView != null) simView.setVisibility(similarOn && hasSimilar ? View.VISIBLE : View.GONE);
        if (simLabel != null) simLabel.setVisibility(similarOn && hasSimilar ? View.VISIBLE : View.GONE);
    }

    /** التبويب المختار: كريمي بخط عريض وخط ذهبي تحته، والباقي باهت. */
    private void markTab(TextView tab, boolean on) {
        if (tab == null) return;
        tab.setTextColor(getColor(on ? R.color.cream : R.color.faint));
        tab.setTypeface(Ui.plex(this, on ? 600 : 500));
        if (on) tab.setBackgroundResource(R.drawable.bg_tab_underline);
        else tab.setBackground(null);
    }
}
