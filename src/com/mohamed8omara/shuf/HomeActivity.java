package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The home screen, first screen of the redesigned look: a hero with the app's own branding, four
 * coloured shortcuts, a rail of every section with its count, rows of posters, and a bottom bar.
 * Everything here opens a screen that already exists; nothing is a placeholder button.
 */
public class HomeActivity extends Activity {
    private static final int NAV = 0, NAV_LIVE = 1, NAV_MOVIES = 2, NAV_SERIES = 3, NAV_SETTINGS = 4;

    private Store store;
    private Source source;
    private Store.Playlist playlist;
    private LinearLayout rail;
    private LinearLayout heroBox;
    private LinearLayout rows;
    private LinearLayout nav;
    private TextView expiry;
    private boolean loading;
    private View headerBar;
    private boolean headerCollapsed;
    private android.view.GestureDetector swipe;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        store = Store.get(this);
        source = store.source(getIntent().getStringExtra(ChannelsActivity.EXTRA_SOURCE));
        if (source == null) { finish(); return; }
        setContentView(build());
        swipe = BottomNav.swipe(this, BottomNav.TAB_HOME, source.id);
        playlist = store.loadPlaylist(source.id);
        rebuild();
        if (playlist == null) loadInBackground();
        checkSource();
    }

    @Override public boolean dispatchTouchEvent(android.view.MotionEvent e) {
        if (swipe != null) swipe.onTouchEvent(e);
        return super.dispatchTouchEvent(e);
    }

    @Override protected void onResume() {
        super.onResume();
        playlist = store.loadPlaylist(source.id);
        rebuild();
        Update.autoCheck(this);
    }

    // ------------------------------------------------------------------ shell

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_home_bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        root.addView(header(), new LinearLayout.LayoutParams(-1, dp(UiDimensions.HEADER)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        watchHeader(scroll);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(14), dp(10), dp(14), dp(74));
        scroll.addView(inner, new LinearLayout.LayoutParams(-1, -2));

        heroBox = new LinearLayout(this);
        heroBox.setOrientation(LinearLayout.VERTICAL);
        inner.addView(heroBox, margin(-1, -2, 6));

        // الأقسام في تبويب الأفلام/المسلسلات، فالرئيسية صفوف بس من غير قايمة جانبية
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        inner.addView(rows, margin(-1, -2, 14));

        // الشريط السفلي بيتركّب من BottomNav فوق المحتوى
        return root;
    }

    /** الهيدر بيصغر مع السكرول وبيرجع لما تنزل لأول الصفحة. */
    private void watchHeader(ScrollView scroll) {
        final int full = dp(UiDimensions.HEADER);
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                boolean collapse = y > dp(16);
                if (collapse == headerCollapsed || headerBar == null) return;
                headerCollapsed = collapse;
                android.animation.ValueAnimator anim = android.animation.ValueAnimator.ofInt(
                        headerBar.getLayoutParams().height, collapse ? 0 : full);
                anim.setDuration(180);
                anim.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                    @Override public void onAnimationUpdate(android.animation.ValueAnimator a) {
                        int h = (int) a.getAnimatedValue();
                        ViewGroup.LayoutParams lp = headerBar.getLayoutParams();
                        lp.height = h;
                        headerBar.setLayoutParams(lp);
                        headerBar.setAlpha(full == 0 ? 1f : h / (float) full);
                    }
                });
                anim.start();
            }
        });
    }

    /** الهيدر: اسم «يلا نشوف» يمين، وأربع أيقونات دايرية شمال (المفضلة، التحميل، البحث، التحديث). */
    private View header() {
        LinearLayout bar = new LinearLayout(this);
        headerBar = bar;
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(8), dp(14), dp(6));

        LinearLayout mark = new LinearLayout(this);
        mark.setOrientation(LinearLayout.HORIZONTAL);
        mark.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo_mark);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        mark.addView(logo, new LinearLayout.LayoutParams(dp(26), dp(26)));
        TextView word = text(R.string.app_name, 20, R.color.text);
        word.setTypeface(Ui.display(this));
        word.setOnClickListener(v -> startActivity(new Intent(this, AccountActivity.class)));
        // ضغطة مطوّلة على الاسم = الإعدادات (ومعاها إدارة المصادر)
        word.setOnLongClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        });
        LinearLayout.LayoutParams wordParams = new LinearLayout.LayoutParams(-2, -2);
        wordParams.setMarginStart(dp(7));
        mark.addView(word, wordParams);
        bar.addView(mark);

        bar.addView(new LinearLayout(this), new LinearLayout.LayoutParams(0, 1, 1f));

        bar.addView(iconButton(R.drawable.ic_heart_outline, R.string.home_fav, v -> openFavorites()), roundParams(0));
        bar.addView(iconButton(R.drawable.ic_download, R.string.downloads,
                v -> startActivity(new Intent(this, DownloadsActivity.class))), roundParams(8));
        bar.addView(iconButton(R.drawable.ic_search, R.string.search, v -> {
            Intent i = new Intent(this, SearchActivity.class);
            i.putExtra("source", source.id);
            startActivity(i);
        }), roundParams(8));
        bar.addView(iconButton(R.drawable.ic_refresh_cw, R.string.home_reload_008, v -> {
            playlist = null;
            rebuild();
            loadInBackground();
        }), roundParams(8));
        // جير الإعدادات ظاهر في هيدر الرئيسية بس، بنفس مقاس الأيقونات التانية
        bar.addView(iconButton(R.drawable.ic_settings, R.string.settings,
                v -> startActivity(new Intent(this, SettingsActivity.class))), roundParams(8));
        return bar;
    }

    private LinearLayout.LayoutParams roundParams(int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(40), dp(40));
        if (gap > 0) p.setMarginStart(dp(gap));
        return p;
    }

    /** ثلاث كروت أقسام (مباشر / أفلام / مسلسلات) بدل السلايدر: صورة القسم والاسم فوقها. */
    private void buildSections(List<Channel> films, List<Channel> series, List<Channel> live) {
        if (heroBox == null) return;
        heroBox.removeAllViews();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        int[] tabs = {0, 1, 3};
        int[] labels = {R.string.home_live_008, R.string.home_movies, R.string.home_series};
        List<List<Channel>> art = new ArrayList<>();
        art.add(live); art.add(films); art.add(series);

        for (int i = 0; i < 3; i++) {
            final int tab = tabs[i];
            android.widget.FrameLayout card = new android.widget.FrameLayout(this);
            card.setBackgroundResource(R.drawable.bg_section_card);
            card.setFocusable(true);
            card.setOnClickListener(v -> open(tab, false));
            card.setContentDescription(getString(labels[i]));

            String url = firstArt(art.get(i));
            if (url != null) {
                ImageView pic = new ImageView(this);
                pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
                card.addView(pic, new android.widget.FrameLayout.LayoutParams(-1, -1));
                ImageLoader.get().load(url, pic, R.drawable.bg_poster_placeholder);
            }
            View scrim = new View(this);
            scrim.setBackgroundResource(R.drawable.bg_section_scrim);
            card.addView(scrim, new android.widget.FrameLayout.LayoutParams(-1, -1));

            TextView name = text(labels[i], 15, R.color.text);
            name.setTypeface(Ui.display(this));
            name.setGravity(Gravity.BOTTOM | Gravity.START);
            android.widget.FrameLayout.LayoutParams np =
                    new android.widget.FrameLayout.LayoutParams(-2, -2);
            np.gravity = Gravity.BOTTOM | Gravity.START;
            np.setMargins(dp(12), dp(10), dp(12), dp(10));
            card.addView(name, np);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(96), 1f);
            if (i > 0) lp.setMarginEnd(dp(10));
            row.addView(card, lp);
        }
        heroBox.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private String firstArt(List<Channel> list) {
        if (list == null) return null;
        for (Channel c : list) if (c.logo != null && !c.logo.isEmpty()) return c.logo;
        return null;
    }

    /**
     * A slider of the first few titles the panel returns: artwork, kind, name, and one golden
     * button. Dots under it follow the page the user is on.
     */
    private void buildHero(List<Channel> films, List<Channel> series) {
        if (heroBox == null) return;
        heroBox.removeAllViews();
        List<Channel> picks = new ArrayList<>();
        for (Channel c : series) if (c.logo != null && !c.logo.isEmpty()) { picks.add(c); if (picks.size() == 2) break; }
        for (Channel c : films) if (c.logo != null && !c.logo.isEmpty()) { picks.add(c); if (picks.size() == 4) break; }
        if (picks.isEmpty()) {
            for (Channel c : series) { picks.add(c); if (picks.size() == 2) break; }
            for (Channel c : films) { picks.add(c); if (picks.size() == 4) break; }
        }

        final HorizontalScrollView slider = new HorizontalScrollView(this);
        slider.setHorizontalScrollBarEnabled(false);
        slider.setClipToPadding(false);
        LinearLayout pages = new LinearLayout(this);
        pages.setOrientation(LinearLayout.HORIZONTAL);
        pages.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        slider.addView(pages, new LinearLayout.LayoutParams(-2, -2));
        heroBox.addView(slider, new LinearLayout.LayoutParams(-1, dp(250)));

        final LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        dots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(-1, dp(18));
        dotParams.topMargin = dp(6);
        heroBox.addView(dots, dotParams);

        if (picks.isEmpty()) {
            pages.addView(slidePage(null), new LinearLayout.LayoutParams(dp(316), -1));
            return;
        }
        for (int i = 0; i < picks.size(); i++) {
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(316), -1);
            if (i > 0) pp.setMarginEnd(dp(10));
            pages.addView(slidePage(picks.get(i)), pp);
            View dot = new View(this);
            dot.setBackgroundResource(i == 0 ? R.drawable.bg_dot_on : R.drawable.bg_dot_off);
            LinearLayout.LayoutParams dp2 = new LinearLayout.LayoutParams(dp(7), dp(7));
            dp2.setMarginStart(dp(4));
            dp2.setMarginEnd(dp(4));
            dots.addView(dot, dp2);
        }
        final int count = picks.size();
        slider.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override public void onScrollChange(View v, int x, int y, int oldX, int oldY) {
                int page = Math.round((float) x / dp(326));
                if (page < 0) page = 0;
                if (page >= count) page = count - 1;
                for (int i = 0; i < dots.getChildCount(); i++)
                    dots.getChildAt(i).setBackgroundResource(i == page ? R.drawable.bg_dot_on : R.drawable.bg_dot_off);
            }
        });
    }

    /** One page of the slider. A null item is the plain branded banner. */
    private View slidePage(final Channel item) {
        android.widget.FrameLayout page = new android.widget.FrameLayout(this);
        page.setBackgroundResource(R.drawable.bg_hero_home);

        if (item != null && item.logo != null && !item.logo.isEmpty()) {
            ImageView art = new ImageView(this);
            art.setScaleType(ImageView.ScaleType.CENTER_CROP);
            page.addView(art, new android.widget.FrameLayout.LayoutParams(-1, -1));
            ImageLoader.get().load(item.logo, art, R.drawable.bg_hero_home);
        }
        View scrim = new View(this);
        scrim.setBackgroundResource(R.drawable.bg_hero_scrim);
        page.addView(scrim, new android.widget.FrameLayout.LayoutParams(-1, -1));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.BOTTOM);
        body.setPadding(dp(14), dp(12), dp(14), dp(14));
        page.addView(body, new android.widget.FrameLayout.LayoutParams(-1, -1));

        if (item != null) {
            TextView kind = text(item.series ? R.string.home_series : item.vod ? R.string.home_movies : R.string.home_live_008, 11, R.color.accent);
            kind.setGravity(Gravity.START);
            kind.setLetterSpacing(0.06f);
            body.addView(kind);
            TextView name = text(0, 26, R.color.cream);
            name.setText(item.name);
            name.setTypeface(Ui.display(this));
            name.setGravity(Gravity.START);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            body.addView(name);

            // التوقيع البصري: خط ذهبي رفيع فوق سطر البيانات
            body.addView(Ui.titer(this, item.series ? getString(R.string.home_series) : item.vod ? getString(R.string.home_movies) : getString(R.string.home_live_008)));

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            TextView watch = new TextView(this);
            watch.setText(R.string.watch_now);
            watch.setTextSize(15);
            watch.setTypeface(Ui.plex(this, 600));
            watch.setTextColor(getColor(R.color.accent_ink));
            watch.setGravity(Gravity.CENTER);
            watch.setBackgroundResource(R.drawable.bg_gold_pill);
            watch.setPadding(dp(20), 0, dp(20), 0);
            android.graphics.drawable.Drawable playIcon = getDrawable(R.drawable.ic_play);
            if (playIcon != null) {
                playIcon = playIcon.mutate();
                playIcon.setTint(getColor(R.color.accent_ink));
                int sz = dp(18);
                playIcon.setBounds(0, 0, sz, sz);
                watch.setCompoundDrawablesRelative(playIcon, null, null, null);
                watch.setCompoundDrawablePadding(dp(8));
            }
            watch.setOnClickListener(v -> openItem(item));
            actions.addView(watch, new LinearLayout.LayoutParams(0, dp(46), 1f));

            ImageView fav = roundButton(R.drawable.ic_plus, R.color.cream);
            fav.setOnClickListener(v -> { store.toggleFavorite(source.id, item.key()); rebuild(); });
            LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(46), dp(46));
            fp.setMarginStart(dp(10));
            actions.addView(fav, fp);

            ImageView get = roundButton(R.drawable.ic_download, R.color.cream);
            get.setOnClickListener(v -> DownloadSelection.enqueue(this, java.util.Collections.singletonList(item)));
            LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(dp(46), dp(46));
            gp.setMarginStart(dp(10));
            actions.addView(get, gp);

            LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
            ap.topMargin = dp(10);
            body.addView(actions, ap);
        } else {
            TextView name = text(R.string.app_name, 20, R.color.text);
            name.setTypeface(null, Typeface.BOLD);
            name.setGravity(Gravity.START);
            body.addView(name);
            expiry = text(0, 11, R.color.accent);
            expiry.setGravity(Gravity.START);
            body.addView(expiry);
            refreshExpiry();
        }
        return page;
    }

    /** One shortcut: a surface card, a gold glyph, the title and how many items it holds. */
    private View section(int label, int icon, int background, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(12), 0, dp(12), 0);
        card.setFocusable(true);
        card.setOnClickListener(click);
        card.setContentDescription(getString(label));

        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(getColor(R.color.accent));
        card.addView(glyph, new LinearLayout.LayoutParams(dp(26), dp(26)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMarginStart(dp(9));
        card.addView(labels, p);
        TextView title = text(label, 15, R.color.cream);
        title.setTypeface(Ui.plex(this, 600));
        title.setGravity(Gravity.START);
        labels.addView(title);
        TextView count = text(0, 11, R.color.faint);
        count.setGravity(Gravity.START);
        count.setTag("count:" + label);
        labels.addView(count);
        Ui.focusLift(card, 1.01f);
        return card;
    }

    private TextView chip(int label, int icon) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextSize(11);
        v.setTextColor(getColor(R.color.text));
        v.setGravity(Gravity.CENTER);
        v.setBackgroundResource(R.drawable.bg_home_action);
        v.setPadding(dp(10), 0, dp(10), 0);
        return v;
    }

    // ------------------------------------------------------------------ data

    private void rebuild() {
        if (rows == null) return;
        Set<String> favs = store.favorites();
        int movies = 0, series = 0, live = 0;
        List<Channel> filmList = new ArrayList<>(), seriesList = new ArrayList<>(), liveList = new ArrayList<>();
        if (playlist != null) {
            for (Channel c : playlist.channels) {
                if (c.series) { series++; seriesList.add(c); }
                else if (c.vod) { movies++; filmList.add(c); }
                else { live++; liveList.add(c); }
            }
        }
        int favCount = 0;
        if (playlist != null) for (Channel c : playlist.channels) if (favs.contains(source.id + "|" + c.key())) favCount++;

        filmList = unique(filmList);
        seriesList = unique(seriesList);
        liveList = unique(liveList);
        rows.removeAllViews();
        addPosterRow("", R.string.continue_watching, continueItems(), -1, true);
        addPosterRow("", R.string.most_watched, mostWatched(filmList, seriesList), 1, false);
        addPosterRow("", R.string.home_movies, filmList, 1, false);
        addPosterRow("", R.string.home_series, seriesList, 3, false);
        // مفيش كروت إعدادات/مصادر في آخر الرئيسية

        BottomNav.attach(this, BottomNav.TAB_HOME, source.id);
        buildSections(filmList, seriesList, liveList);
        setCounts(movies, series, live, favCount);
    }

    /** مدخل واضح للمصادر والإعدادات في آخر الرئيسية. */
    private View bottomLinks() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(18);
        box.setLayoutParams(bp);
        // زرار «المصادر» اتشال: إدارة المصادر بقت جوه الإعدادات بس
        box.addView(linkCard(R.drawable.ic_settings, R.string.settings, R.string.home_settings,
                v -> startActivity(new Intent(this, SettingsActivity.class)), true));
        return box;
    }

    private View linkCard(int icon, int title, int sub, View.OnClickListener click, boolean first) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_home_card);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setFocusable(true);
        card.setOnClickListener(click);

        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(getColor(R.color.accent));
        card.addView(glyph, new LinearLayout.LayoutParams(dp(18), dp(18)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
        tp.setMarginStart(dp(10));
        card.addView(texts, tp);
        TextView t = text(title, 14, R.color.text);
        t.setTypeface(Ui.plex(this, 600));
        texts.addView(t);
        TextView s2 = text(sub, 11, R.color.text_dim);
        s2.setMaxLines(1);
        s2.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(s2);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        if (!first) lp.setMarginStart(dp(10));
        card.setLayoutParams(lp);
        return card;
    }

    private void setCounts(int movies, int series, int live, int favs) {
        View root = getWindow().getDecorView();
        tag(root, R.string.home_movies, movies);
        tag(root, R.string.home_series, series);
        tag(root, R.string.home_live_008, live);
        tag(root, R.string.tv_channels, live);
        tag(root, R.string.home_fav, favs);
    }

    private void tag(View v, int label, int count) {
        if (v == null) return;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) tag(g.getChildAt(i), label, count);
            return;
        }
        Object t = v.getTag();
        if (t instanceof String && ((String) t).equals("count:" + label) && v instanceof TextView) {
            ((TextView) v).setText(String.valueOf(count));
        }
    }

    private List<Channel> continueItems() {
        List<Channel> out = new ArrayList<>();
        String key = store.lastWatchKey(source.id);
        if (key == null) return out;
        for (Channel c : store.watchingEpisodes(source.id)) if (key.equals(c.key())) { out.add(c); return out; }
        if (playlist != null) for (Channel c : playlist.channels) if (key.equals(c.key())) { out.add(c); return out; }
        return out;
    }

    /** Real ranking: the titles this device has actually played, most played first. */
    private List<Channel> mostWatched(List<Channel> films, List<Channel> series) {
        List<Channel> all = new ArrayList<>(films);
        all.addAll(series);
        List<Channel> played = new ArrayList<>();
        for (Channel c : all) if (store.views(c.key()) > 0) played.add(c);
        java.util.Collections.sort(played, new java.util.Comparator<Channel>() {
            @Override public int compare(Channel a, Channel b) {
                return Long.compare(store.views(b.key()), store.views(a.key()));
            }
        });
        return played;
    }

    private List<Channel> recent(List<Channel> films, List<Channel> series) {
        List<Channel> out = new ArrayList<>();
        long now = System.currentTimeMillis() / 1000L;
        List<Channel> all = new ArrayList<>(films);
        all.addAll(series);
        for (Channel c : all) if (c.addedAt > 0 && c.addedAt <= now && c.addedAt >= now - 30 * 86400L) out.add(c);
        return out;
    }

    private void railRow(int label, int count, int icon, View.OnClickListener click, boolean selected) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.HORIZONTAL);
        item.setGravity(Gravity.CENTER_VERTICAL);
        item.setBackgroundResource(selected ? R.drawable.bg_rail_selected : R.drawable.bg_home_action);
        item.setPadding(dp(7), dp(8), dp(7), dp(8));
        item.setFocusable(true);
        item.setOnClickListener(click);
        item.setContentDescription(getString(label));

        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(selected ? getColor(R.color.accent_ink) : getColor(R.color.accent));
        item.addView(glyph, new LinearLayout.LayoutParams(dp(15), dp(15)));

        TextView name = text(label, 10.5f, selected ? R.color.accent_ink : R.color.text);
        name.setGravity(Gravity.START);
        name.setMaxLines(2);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1f);
        np.setMarginStart(dp(5));
        item.addView(name, np);

        if (count >= 0) {
            TextView badge = text(0, 10, selected ? R.color.accent_ink : R.color.text_dim);
            badge.setText(String.valueOf(count));
            item.addView(badge);
        }
        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_left);
        chevron.setColorFilter(selected ? getColor(R.color.accent_ink) : getColor(R.color.text_dim));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(11), dp(11));
        cp.setMarginStart(dp(3));
        item.addView(chevron, cp);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(6);
        rail.addView(item, p);
    }

    private void addPosterRow(String emoji, int label, List<Channel> items, final int tab) {
        addPosterRow(emoji, label, items, tab, false);
    }

    private void addPosterRow(String emoji, int label, List<Channel> items, final int tab, boolean progress) {
        if (items.isEmpty()) return;
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = dp(12);
        rows.addView(head, hp);

        TextView mark = text(0, 12, R.color.accent);
        mark.setText(emoji);
        head.addView(mark);
        TextView title = text(label, 17, R.color.cream);
        title.setTypeface(Ui.plex(this, 600));
        title.setGravity(Gravity.START);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
        tp.setMarginStart(dp(5));
        head.addView(title, tp);
        if (tab >= 0) {
            TextView more = text(R.string.more, 12, R.color.accent);
            more.setText(getString(R.string.more) + "  \u2039");
            more.setTypeface(Ui.plex(this, 500));
            more.setOnClickListener(v -> open(tab, false));
            head.addView(more);
        }

        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setClipToPadding(false);
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        line.setPadding(0, 0, dp(16), 0);
        scroller.addView(line, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(6);
        rows.addView(scroller, sp);

        int shown = 0;
        for (Channel c : items) {
            if (shown++ >= 12) break;
            line.addView(posterCard(c, progress), margin(dp(94), dp(158), 12, true));
        }
    }

    private View posterCard(final Channel c) {
        return posterCard(c, false);
    }

    private View posterCard(final Channel c, boolean progress) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setFocusable(true);
        card.setOnClickListener(v -> openItem(c));
        card.setContentDescription(c.name);

        android.widget.FrameLayout frame = new android.widget.FrameLayout(this);
        card.addView(frame, new LinearLayout.LayoutParams(-1, dp(141)));
        ImageView poster = new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(poster, new android.widget.FrameLayout.LayoutParams(-1, -1));
        poster.setBackgroundResource(R.drawable.bg_poster_placeholder);
        final TextView letter = new TextView(this);
        letter.setGravity(Gravity.CENTER);
        letter.setTextSize(28);
        letter.setTextColor(getColor(R.color.text));
        letter.setText(Avatar.letter(c.name));
        letter.setBackgroundResource(R.drawable.bg_letter_tile);
        letter.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Avatar.color(c.name)));
        letter.setVisibility(View.GONE);
        frame.addView(letter, new android.widget.FrameLayout.LayoutParams(-1, -1));
        if (c.logo != null && !c.logo.isEmpty()) {
            final ImageView pv = poster;
            ImageLoader.get().load(c.logo, poster, R.drawable.bg_poster_placeholder, new ImageLoader.OnFail() {
                @Override public void onFail() {
                    pv.setVisibility(View.GONE);
                    letter.setVisibility(View.VISIBLE);
                }
            });
        } else {
            poster.setVisibility(View.GONE);
            letter.setVisibility(View.VISIBLE);
        }

        TextView name = text(0, 12, R.color.cream);
        name.setText(c.name);
        name.setTypeface(Ui.plex(this, 500));
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        name.setGravity(Gravity.START);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(-1, -2);
        nameParams.topMargin = dp(6);
        card.addView(name, nameParams);

        TextView meta = text(0, 12, R.color.text_dim);
        meta.setText(c.series ? getString(R.string.home_series) : c.vod ? getString(R.string.home_movies) : getString(R.string.home_live_008));
        meta.setGravity(Gravity.START);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = dp(2);
        card.addView(meta, mp);
        return card;
    }

    private ImageView overlay(int icon) {
        ImageView v = new ImageView(this);
        v.setImageResource(icon);
        v.setColorFilter(getColor(R.color.accent));
        v.setBackgroundResource(R.drawable.bg_overlay_button);
        v.setPadding(dp(9), dp(9), dp(9), dp(9));
        return v;
    }

    private void buildNav() {
        nav.removeAllViews();
        nav.setBackgroundColor(getColor(R.color.ink));
        navItem(NAV, R.string.home_nav, R.drawable.ic_home, v -> { });
        navItem(NAV_LIVE, R.string.home_live_008, R.drawable.ic_tv, v -> open(0, false));
        navItem(NAV_MOVIES, R.string.home_movies, R.drawable.ic_film, v -> open(1, false));
        navItem(NAV_SERIES, R.string.home_series, R.drawable.ic_clapperboard, v -> open(3, false));
    }

    /** A round outline button on the hero: cream glyph on the ink surface. */
    private ImageView roundButton(int icon, int color) {
        ImageView v = new ImageView(this);
        v.setImageResource(icon);
        v.setColorFilter(getColor(color));
        v.setBackgroundResource(R.drawable.bg_circle_dark);
        v.setPadding(dp(12), dp(12), dp(12), dp(12));
        v.setFocusable(true);
        return v;
    }

    private void navItem(int which, int label, int icon, View.OnClickListener click) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setFocusable(true);
        item.setOnClickListener(click);
        item.setContentDescription(getString(label));
        boolean on = which == NAV;
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(getColor(on ? R.color.accent : R.color.faint));
        item.addView(glyph, new LinearLayout.LayoutParams(dp(21), dp(21)));
        TextView name = text(label, 10, on ? R.color.accent : R.color.faint);
        name.setTypeface(Ui.plex(this, on ? 600 : 500));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.topMargin = dp(3);
        item.addView(name, p);
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1f));
    }

    private void openItem(Channel c) {
        Intent i = new Intent(this, DetailActivity.class);
        i.putExtra("source", source.id);
        i.putExtra("key", c.key());
        i.putExtra("stream_id", c.id);
        i.putExtra("name", c.name);
        i.putExtra("logo", c.logo);
        i.putExtra("url", c.url);
        i.putExtra("series", c.series);
        i.putExtra("vod", c.vod);
        startActivity(i);
    }

    // ------------------------------------------------------------------ actions

    private void openFavorites() {
        store.setLastSource(source.id);
        open(2, false);
    }

    private void open(int tab, boolean reload) {
        store.setLastSource(source.id);
        Intent i = new Intent(this, ChannelsActivity.class);
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, source.id);
        i.putExtra(ChannelsActivity.EXTRA_TAB, tab);
        i.putExtra(ChannelsActivity.EXTRA_RELOAD, reload);
        startActivity(i);
    }

    private void about() {
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.about_app)
                .setMessage(getString(R.string.about_body, versionName()))
                .setPositiveButton(R.string.close, null)
                .show();
    }

    private void loadInBackground() {
        if (loading || source == null || !source.isXtream()) return;
        loading = true;
        final Source s = source;
        new Thread(new Runnable() {
            @Override public void run() {
                Store.Playlist p = new Store.Playlist();
                try {
                    XtreamClient client = new XtreamClient(s.server, s.username, s.password);
                    p.channels.addAll(client.streams(false));
                    p.channels.addAll(client.streams(true));
                    p.channels.addAll(client.series());
                    store.savePlaylist(s.id, p);
                } catch (Exception e) {
                    android.util.Log.i("ShufHome", "playlist load failed: " + e);
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        loading = false;
                        playlist = store.loadPlaylist(s.id);
                        rebuild();
                    }
                });
            }
        }, "shuf-home-load").start();
    }

    private void checkSource() {
        if (source == null || !source.isXtream()) return;
        final Source s = source;
        new Thread(new Runnable() {
            @Override public void run() {
                String problem = null;
                try {
                    Map<String, Object> login = new XtreamClient(s.server, s.username, s.password).login();
                    if (!XtreamClient.isActive(login)) problem = getString(R.string.src_inactive);
                } catch (Exception e) {
                    String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
                    problem = getString(R.string.src_unreachable_body, m);
                }
                if (problem == null || isFinishing()) return;
                final String text = problem;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (isFinishing()) return;
                        new android.app.AlertDialog.Builder(HomeActivity.this)
                                .setTitle(R.string.src_unreachable_title)
                                .setMessage(text)
                                .setPositiveButton(R.string.retry, new android.content.DialogInterface.OnClickListener() {
                                    @Override public void onClick(android.content.DialogInterface d, int w) { checkSource(); }
                                })
                                .setNegativeButton(R.string.home_change_008, new android.content.DialogInterface.OnClickListener() {
                                    @Override public void onClick(android.content.DialogInterface d, int w) { changeSource(); }
                                })
                                .setCancelable(false)
                                .show();
                    }
                });
            }
        }, "shuf-source-check").start();
    }

    private void changeSource() {
        Intent i = new Intent(this, SourcesActivity.class);
        i.putExtra(SourcesActivity.EXTRA_PICK, true);
        startActivity(i);
        finish();
    }

    private void refreshExpiry() {
        if (expiry == null) return;
        long seconds = source.isXtream() ? store.accountExpiry(source.id) : 0;
        expiry.setVisibility(seconds > 0 ? View.VISIBLE : View.GONE);
        if (seconds > 0) {
            DateFormat formatter = DateFormat.getDateInstance(DateFormat.MEDIUM, new Locale("ar", "EG"));
            expiry.setText(getString(R.string.home_expiry_008, formatter.format(new Date(seconds * 1000L))));
        }
    }

    // ------------------------------------------------------------------ small helpers

    private View iconButton(int icon, int label, View.OnClickListener listener) {
        android.widget.ImageButton v = new android.widget.ImageButton(this);
        v.setImageResource(icon);
        v.setColorFilter(getColor(R.color.text));
        v.setScaleType(android.widget.ImageView.ScaleType.CENTER_INSIDE);
        v.setBackgroundResource(R.drawable.bg_home_action);
        v.setPadding(dp(8), dp(8), dp(8), dp(8));
        v.setContentDescription(getString(label));
        v.setOnClickListener(listener);
        return v;
    }

    private TextView text(int label, float size, int color) {
        TextView v = new TextView(this);
        if (label != 0) v.setText(label);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(getColor(color));
        v.setTextSize(size);
        return v;
    }

    private LinearLayout.LayoutParams margin(int w, int h, int top) { return margin(w, h, top, false); }

    private LinearLayout.LayoutParams margin(int w, int h, int top, boolean horizontal) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        if (top > 0) { if (horizontal) p.setMarginEnd(dp(top)); else p.topMargin = dp(top); }
        return p;
    }

    private int dp(int v) { return Ui.dp(this, v); }

    /** نفس العنوان ممكن ييجي مرتين من السيرفر (فيلم ومسلسل بنفس الاسم) — بيظهر مرة واحدة. */
    private static List<Channel> unique(List<Channel> in) {
        List<Channel> out = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Channel c : in) {
            String k = (c.name == null ? "" : c.name.trim()) + "|" + c.key();
            String n = c.name == null ? "" : c.name.trim();
            if (seen.contains(k) || seen.contains("n:" + n)) continue;
            seen.add(k);
            seen.add("n:" + n);
            out.add(c);
        }
        return out;
    }

    /** الإصدار الحقيقي من الحزمة. */
    private String versionName() { return Ui.versionName(this); }
}
