package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChannelsActivity extends Activity {

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        DownloadSelection.onPickerResult(this, request, result, data);
    }
    public static final String EXTRA_SOURCE = "source_id";
    public static final String EXTRA_TAB = "tab";
    public static final String EXTRA_CAT = "cat";
    public static final String EXTRA_RELOAD = "reload";
    private static final long CACHE_MAX_AGE = 6L * 60 * 60 * 1000;

    private Store store;
    private Source source;
    private ListView list;
    private boolean selMode = false;
    private final java.util.LinkedHashSet<Channel> selSet = new java.util.LinkedHashSet<>();
    private View selBar;
    private TextView dlTop;
    private android.widget.ProgressBar dlRing;
    private LinearLayout dlStrip;                       // how many transfers are running, on the strip under the bar
    private Downloader.Listener dlListener;
    private Store.Playlist currentPlaylist;
    private boolean visible;
    private ImageButton btnReload;
    private int pendingScroll = -1;
    private boolean loading;
    /** «الكل» بيعرض الأقسام الأساسية الأول، مش قايمة أفلام أو مسلسلات مبعثرة. */
    private boolean catGrid;
    /** شاشة الأفلام/المسلسلات بتفتح على التصنيفات كصفوف تحت بعضها زي قايمة القنوات. */
    private boolean catRows;
    private int page = 90;                 // قد إيه من القسم ظاهر دلوقتي
    private int matched;                   // القسم فيه قد إيه بالكل
    private final List<String[]> catCards = new ArrayList<>();
    private View moreFooter;
    private TextView moreLabel;
    public static final String SECTIONS = "@sections";
    private RowAdapter adapter;
    private ProgressBar progress;
    private TextView status;
    private LinearLayout cats;
    private final java.util.HashMap<String, Integer> watchedCache = new java.util.HashMap<>();
    private String seriesError;   // why the series list is empty, shown instead of a silent blank tab
    private FrameLayout previewBox;
    private SurfaceView previewSurface;
    private TextView previewTitle, epgNow, epgNext, previewPlay;

    private final List<Channel> all = new ArrayList<>();
    private final List<Category> categories = new ArrayList<>();
    private final List<Channel> shown = new ArrayList<>();
    private final Map<String, String[]> epgCache = new HashMap<>();
    private int tab = 0;
    private String selectedCat = null;
    private String pendingCat = null;      // a category to open once the lists are built
    public static final String FAVORITES = "@favorites", RESUME = "@resume", RECENT = "@recent";
    private Channel previewChannel;
    private ExoPlayer previewPlayer;
    private int epgToken = 0;
    /** XMLTV guide for an M3U source, per channel id; null until it is downloaded or loaded. */
    private Map<String, List<Xmltv.Prog>> guide;
    private long guideAt;
    private boolean guideLoading;
    private static final long GUIDE_MAX_AGE = 12L * 60 * 60 * 1000;
    private static final int GUIDE_MAX_BYTES = 80 * 1024 * 1024;

    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingPreview;
    private boolean previewStarted;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_channels);
        store = Store.get(this);
        source = store.source(getIntent().getStringExtra(EXTRA_SOURCE));
        if (source == null) {
            finish();
            return;
        }
        tab = getIntent().getIntExtra(EXTRA_TAB, 0);
        pendingCat = getIntent().getStringExtra(EXTRA_CAT);
        selectedCat = null;
        catGrid = false;
        catRows = posterMode() && tab != 2;
        ((TextView) findViewById(R.id.source_name)).setText(tab == 2 ? getString(R.string.home_fav)
                : posterMode() ? getString(tab == 1 ? R.string.home_movies : R.string.home_series) : source.name);
        if (posterMode()) {
            // a layout variant (the TV one) may not carry every view: never assume one exists
            hide(R.id.preview_box);
            android.widget.ImageButton action = findViewById(R.id.btn_settings);
            if (action != null) {
                action.setImageResource(R.drawable.ic_search);
                action.setContentDescription(getString(R.string.search));
            }
        }
        list = findViewById(R.id.channels);
        // الشريط السفلي المشترك: نفس الخمس تابات في كل الشاشات
        int active = tab == 0 ? BottomNav.TAB_LIVE : tab == 1 ? BottomNav.TAB_MOVIES
                : tab == 3 ? BottomNav.TAB_SERIES : BottomNav.TAB_NONE;
        BottomNav.attach(this, active, source.id);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);
        hide(R.id.btn_reload);   // التحديث في الهيدر، مش جنب البحث
        View headerRefresh = findViewById(R.id.btn_refresh);
        if (headerRefresh != null) headerRefresh.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reloadPlaylist(); }
        });
        View searchAll = findViewById(R.id.btn_search);
        if (searchAll != null) {
            searchAll.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Intent s = new Intent(ChannelsActivity.this, SearchActivity.class);
                    s.putExtra("source", source.id);
                    startActivity(s);
                }
            });
        }
        cats = findViewById(R.id.cats);
        // the side list can be folded away so the grid takes the whole width; the choice sticks
        final View railButton = findViewById(R.id.btn_rail);
        if (railButton != null) {
            railButton.setVisibility(posterMode() ? View.VISIBLE : View.GONE);
            railButton.setOnClickListener(v -> {
                store.setRailHidden(!store.railHidden());
                applyRail(railButton);
            });
            applyRail(railButton);
        }
        previewBox = findViewById(R.id.preview_box);
        // المعاينة اتشالت من الشاشة خلاص: القائمة بتبدأ بالبحث والتصنيفات والقنوات
        if (previewBox != null) previewBox.setVisibility(View.GONE);
        previewSurface = findViewById(R.id.preview_surface);
        previewTitle = findViewById(R.id.preview_title);
        epgNow = findViewById(R.id.epg_now);
        epgNext = findViewById(R.id.epg_next);
        previewPlay = findViewById(R.id.preview_play);

        moreFooter = buildMoreFooter();
        list.addFooterView(moreFooter, null, false);
        adapter = new RowAdapter();
        list.setAdapter(adapter);
        // آخر صف مايتقطعش تحت شريط التنقل
        list.setPadding(0, 0, 0, px(96));
        list.setClipToPadding(false);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        list.requestFocus();

        selBar = findViewById(R.id.sel_bar);
        // the transfer state rides inside the bar as a small chip: the title keeps its own space
        // and the chip can never push it out of the bar (that happened on a 360dp phone)
        View titleView = findViewById(R.id.source_name);
        if (titleView != null && titleView instanceof TextView) {
            ((TextView) titleView).setGravity(android.view.Gravity.CENTER);
        }
        if (titleView != null && titleView.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup bar = (android.view.ViewGroup) titleView.getParent();
            dlStrip = new LinearLayout(this);
            dlStrip.setOrientation(LinearLayout.HORIZONTAL);
            dlStrip.setGravity(android.view.Gravity.CENTER_VERTICAL);
            dlStrip.setBackgroundResource(R.drawable.bg_chip_gold);
            dlStrip.setPadding(px(8), 0, px(8), 0);
            dlStrip.setVisibility(View.GONE);
            dlStrip.setOnClickListener(v -> startActivity(new android.content.Intent(this, DownloadsActivity.class)));

            dlRing = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
            dlRing.setIndeterminate(true);
            dlStrip.addView(dlRing, new LinearLayout.LayoutParams(px(13), px(13)));

            dlTop = new TextView(this);
            dlTop.setTextSize(10);
            dlTop.setTextColor(getResources().getColor(R.color.accent));
            dlTop.setSingleLine(true);
            dlTop.setTypeface(null, android.graphics.Typeface.BOLD);
            LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
            tp.setMarginStart(px(5));
            dlStrip.addView(dlTop, tp);

            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, px(26));
            cp.setMarginEnd(px(6));
            bar.addView(dlStrip, bar.indexOfChild(titleView) + 1, cp);
        }
        dlListener = () -> runOnUiThread(this::updateDlTop);
        Downloader.get(this).addListener(dlListener);
        updateDlTop();
        View selClose = findViewById(R.id.sel_close);
        if (selClose != null) selClose.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exitSelect(); }
        });
        View selFav = findViewById(R.id.sel_fav);
        if (selFav != null) selFav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                java.util.List<Channel> ordinary = new java.util.ArrayList<>(), episodeItems = new java.util.ArrayList<>();
                for (Channel c : selSet) (c.episode ? episodeItems : ordinary).add(c);
                if (!ordinary.isEmpty()) store.addFavorites(source.id, ordinary);
                if (!episodeItems.isEmpty()) store.addEpisodeFavorites(source.id, episodeItems);
                android.widget.Toast.makeText(ChannelsActivity.this, getString(R.string.selected_n, selSet.size()), android.widget.Toast.LENGTH_SHORT).show();
                exitSelect(); filter();
            }
        });
        View selDl = findViewById(R.id.sel_dl);
        if (selDl != null) selDl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                DownloadSelection.enqueue(ChannelsActivity.this, selSet);
                exitSelect();
            }
        });
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { backOut(); }
        });
        findViewById(R.id.btn_refresh).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(true); }
        });
        btnReload = findViewById(R.id.btn_reload);
        if (btnReload != null) btnReload.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reloadPlaylist(); }
        });
        // مفيش زرار إعدادات فوق: الأيقونة دي بحث في كل الشاشات
        // البحث في الخانة بس، مش أيقونة فوق كمان
        hide(R.id.btn_settings);
        if (previewPlay != null) {
            previewPlay.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { if (previewChannel != null) play(previewChannel); }
            });
            Ui.focusLift(previewPlay, 1.04f);
        }
        if (previewBox != null) previewBox.setClickable(false);

        previewPlayer = new ExoPlayer.Builder(this).setMediaSourceFactory(Downloader.mediaSources(this)).build();
        previewPlayer.setVolume(0f);
        if (previewSurface != null) previewPlayer.setVideoSurfaceView(previewSurface);

        if (getIntent().getBooleanExtra(EXTRA_RELOAD, false)) reloadPlaylist(); else load(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        visible = true;
        if (adapter != null) { buildCats(); filter(); }
    }

    @Override
    protected void onPause() {
        super.onPause();
        visible = false;
        stopPreview();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dlListener != null) Downloader.get(this).removeListener(dlListener);
        handler.removeCallbacksAndMessages(null);
        pool.shutdownNow();
        if (previewPlayer != null) {
            previewPlayer.release();
            previewPlayer = null;
        }
    }

    /** Reloads the playlist from the source, keeps the current category, list position and favourites. */
    private void reloadPlaylist() {
        if (loading) return;
        pendingScroll = list.getFirstVisiblePosition();
        loading = true;
        if (btnReload != null) {
            btnReload.setEnabled(false);
            android.view.animation.Animation spin = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.spin);
            btnReload.startAnimation(spin);
        }
        status.setVisibility(View.VISIBLE);
        status.setText(R.string.reloading);
        load(true);
    }

    private void stopReloadAnimation() {
        loading = false;
        if (btnReload == null) return;
        btnReload.clearAnimation();
        btnReload.setEnabled(true);
    }

    private void load(final boolean force) {
        if (!force) {
            Store.Playlist cached = store.loadPlaylist(source.id);
            if (cached != null && !cached.channels.isEmpty()) {
                apply(cached);
                if (System.currentTimeMillis() - cached.savedAt > CACHE_MAX_AGE) load(true);
                return;
            }
        }
        progress.setVisibility(View.VISIBLE);
        status.setVisibility(View.VISIBLE);
        status.setText(R.string.loading);
        pool.execute(new Runnable() {
            @Override public void run() {
                try {
                    Store.Playlist p = source.isXtream() ? fetchXtream() : fetchM3u();
                    store.savePlaylist(source.id, p);
                    final Store.Playlist fp = p;
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            progress.setVisibility(View.GONE);
                            status.setVisibility(View.GONE);
                            apply(fp);
                            stopReloadAnimation();
                            Ui.toast(ChannelsActivity.this, getString(R.string.reload_done));
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            progress.setVisibility(View.GONE);
                            status.setVisibility(View.VISIBLE);
                            status.setText(getString(R.string.loading_failed) + " — "
                                    + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
                            stopReloadAnimation();
                        }
                    });
                }
            }
        });
    }

    private Store.Playlist fetchXtream() throws Exception {
        XtreamClient client = new XtreamClient(source.server, source.username, source.password);
        Store.Playlist p = new Store.Playlist();
        List<Category> liveCats = client.categories(false);
        List<Category> vodCats = client.categories(true);
        Map<String, String> liveNames = new HashMap<>(), vodNames = new HashMap<>();
        for (Category c : liveCats) { liveNames.put(c.id, c.name); p.categories.add(new Category("live:" + c.id, c.name)); }
        for (Category c : vodCats) { vodNames.put(c.id, c.name); p.categories.add(new Category("vod:" + c.id, c.name)); }
        for (Channel c : client.streams(false)) {
            c.group = liveNames.get(c.groupId);
            if (c.group == null) c.group = "قنوات";
            p.channels.add(c);
        }
        for (Channel c : client.streams(true)) {
            c.group = vodNames.get(c.groupId);
            if (c.group == null) c.group = "أفلام";
            p.channels.add(c);
        }
        // series come from their own panel endpoints, not from the VOD stream list
        seriesError = null;
        try {
            Map<String, String> sNames = new HashMap<>();
            for (Category c : client.seriesCategories()) { sNames.put(c.id, c.name); p.categories.add(new Category("series:" + c.id, c.name)); }
            List<Channel> ser = client.series();
            for (Channel c : ser) {
                String g = sNames.get(c.groupId);
                c.group = (g == null || g.trim().isEmpty()) ? "مسلسلات" : g;
                p.channels.add(c);
            }
            if (ser.isEmpty()) seriesError = "empty";
        } catch (IOException e) {
            seriesError = String.valueOf(e.getMessage());
        }
        return p;
    }

    private Store.Playlist fetchM3u() throws Exception {
        Http.Result r = Http.getAuto(source.url, null);
        String body = r.body;
        if (r.url != null && !r.url.equals(source.url)) {
            source.url = r.url;
            store.saveSource(source);
        }
        List<Channel> parsed = M3UParser.parse(body);
        if (parsed.isEmpty()) throw new Exception("الملف مفيهوش قنوات");
        Store.Playlist p = new Store.Playlist();
        // an M3U list may declare its own XMLTV guide; without it there is no EPG for this source
        p.tvgUrl = M3UParser.tvgUrl(body);
        Map<String, Category> seen = new HashMap<>();
        for (Channel c : parsed) {
            String g = c.group == null || c.group.isEmpty() ? "عام" : c.group;
            c.group = g;
            c.groupId = g;
            if (!seen.containsKey(g)) {
                Category cat = new Category(g, g);
                seen.put(g, cat);
                p.categories.add(cat);
            }
            p.channels.add(c);
        }
        return p;
    }

    private void apply(Store.Playlist p) {
        exitSelect();
        currentPlaylist = p;
        PlaylistSession.set(source.id, currentPlaylist);
        maybeLoadGuide();
        if (p.channels.isEmpty()) {
            status.setVisibility(View.VISIBLE);
            status.setText(R.string.no_channels);
            all.clear();
            categories.clear();
            buildCats();
            filter();
            return;
        }
        all.clear();
        all.addAll(p.channels);
        categories.clear();
        categories.addAll(p.categories);
        buildCats();
        filter();
        if (pendingScroll > 0) {
            final int keep = pendingScroll;
            pendingScroll = -1;
            list.post(new Runnable() {
                @Override public void run() { list.setSelection(keep); }
            });
        }
    }

    private boolean inTab(Channel c) {
        if (tab == 0) return !c.vod && !c.series;
        if (tab == 1) return c.vod && !c.series;
        if (tab == 3) return c.series;
        return store.isFavorite(source.id, c.key());
    }

    private boolean posterMode() { return tab == 1 || tab == 2 || tab == 3; }

    /** Hides a view if this layout variant has it; a missing view is not an error. */
    private void hide(int id) {
        View v = findViewById(id);
        if (v != null) v.setVisibility(View.GONE);
    }

    private static void visibility(View v, int value) {
        if (v != null) v.setVisibility(value);
    }

    private void buildCats() {
        if (pendingCat != null) {
            selectedCat = pendingCat;
            pendingCat = null;
        }
        if (cats == null) return;
        cats.removeAllViews();
        catCards.clear();
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (Channel c : all) {
            if (!inTab(c)) continue;
            String group = c.group == null ? "" : c.group.trim();
            if (group.isEmpty()) continue;
            Integer n = counts.get(group);
            counts.put(group, n == null ? 1 : n + 1);
        }
        for (Map.Entry<String, Integer> group : counts.entrySet()) {
            catCards.add(new String[]{group.getKey(), String.valueOf(group.getValue())});
            addCategory(group.getKey(), prettyGroup(group.getKey()), group.getValue());
        }
        // الشريط يبدأ من أول تصنيف كل مرة، مش من نصّه
        final View rail = (View) cats.getParent();
        if (rail instanceof android.widget.HorizontalScrollView) {
            rail.post(new Runnable() {
                @Override public void run() { rail.scrollTo(0, 0); }
            });
        }
    }

    /** أسماء المجموعات جاية من المصدر بحروف كابيتال: بتتعرض مقروءة من غير ما تتغيّر */
    private static String prettyGroup(String g) {
        if (g == null || g.isEmpty()) return "";
        boolean hasLower = false;
        for (int i = 0; i < g.length(); i++) if (Character.isLowerCase(g.charAt(i))) { hasLower = true; break; }
        if (hasLower) return g;
        StringBuilder sb = new StringBuilder();
        for (String w : g.split("\\s+")) {
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            if (w.length() <= 3) sb.append(w.toUpperCase(java.util.Locale.ROOT));
            else sb.append(w.substring(0, 1).toUpperCase(java.util.Locale.ROOT))
                    .append(w.substring(1).toLowerCase(java.util.Locale.ROOT));
        }
        return sb.length() == 0 ? g : sb.toString();
    }

    /** Shows or hides the categories rail, and keeps the button saying what it will do. */
    private void applyRail(View railButton) {
        boolean hidden = posterMode() && store.railHidden();
        View rail = cats == null ? null : (View) cats.getParent();
        if (rail != null) rail.setVisibility(hidden ? View.GONE : View.VISIBLE);
        if (railButton != null) {
            railButton.setContentDescription(getString(hidden ? R.string.rail_show : R.string.rail_hide));
            railButton.setAlpha(hidden ? 0.55f : 1f);
        }
    }

    private boolean isRecent(Channel c) {
        long now = System.currentTimeMillis() / 1000L;
        return c.addedAt > 0 && c.addedAt <= now && c.addedAt >= now - 30 * 86400L;
    }

    private void addCategory(String key, String label, Integer count) {
        boolean selected = java.util.Objects.equals(key, selectedCat);
        TextView chip = new TextView(this);
        chip.setText(count != null ? label + "  ·  " + Ui.arabic(String.valueOf(count)) : label);
        chip.setTextSize(13);
        chip.setTypeface(Ui.plex(this, selected ? 600 : 500));
        chip.setTextColor(getColor(selected ? R.color.accent_ink : R.color.secondary));
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip);
        chip.setSelected(selected);
        chip.setGravity(Gravity.CENTER);
        chip.setFocusable(true);
        chip.setMaxLines(1);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Ui.dp(this, UiDimensions.CHIP));
        if (cats.getChildCount() > 0) lp.setMarginStart(Ui.dp(this, 8));
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            exitSelect();
            selectedCat = key;
            // «الكل» في الأفلام والمسلسلات بيعرض الأقسام الأساسية الأول
            catGrid = false;
            catRows = false;
            page = 90;
            buildCats();
            filter();
        });
        Ui.focusLift(chip, 1.03f);
        cats.addView(chip);
    }

    private void filter() {
        shown.clear();
        List<Channel> full = new ArrayList<>();
        if (catRows) {
            matched = catCards.size();
        } else if (catGrid) {
            matched = catCards.size();
        } else {
            if (posterMode() && tab == 3 && RESUME.equals(selectedCat)) full.addAll(store.watchingEpisodes(source.id));
            else {
                Set<String> fav = store.favorites();
                Set<String> watching = store.watchingKeys(source.id);
                for (Channel c : all) {
                    if (!inTab(c)) continue;
                    if (FAVORITES.equals(selectedCat) && !fav.contains(source.id + "|" + c.key())) continue;
                    if (RESUME.equals(selectedCat) && !store.hasWatchingKey(watching, c.key())) continue;
                    if (RECENT.equals(selectedCat) && !isRecent(c)) continue;
                    if (selectedCat != null && !FAVORITES.equals(selectedCat) && !RESUME.equals(selectedCat) && !RECENT.equals(selectedCat)) {
                        String g = c.group == null ? "" : c.group.trim();
                        if (!g.equals(selectedCat)) continue;
                    }
                    full.add(c);
                }
            }
            if (tab == 2 && !posterMode() && selectedCat == null) full.addAll(store.favoriteEpisodes(source.id));
            matched = full.size();
            shown.addAll(full.subList(0, Math.min(matched, Math.max(page, 1))));
        }
        adapter.notifyDataSetChanged();
        list.setSelection(0);
        updateMore();
        TextView head = findViewById(R.id.source_name);
        if (head != null) {
            if (!catRows && !catGrid && selectedCat != null && !selectedCat.startsWith("@"))
                head.setText(prettyGroup(selectedCat));
            else head.setText(tab == 2 ? getString(R.string.home_fav)
                    : posterMode() ? getString(tab == 1 ? R.string.home_movies : R.string.home_series) : source.name);
        }
        if (matched == 0) {
            if (progress.getVisibility() != View.VISIBLE) {
                status.setVisibility(View.VISIBLE);
                if (tab == 3) {
                    // never leave the series tab blank without saying why
                    if ("empty".equals(seriesError)) status.setText(R.string.series_empty);
                    else if (seriesError != null) status.setText(getString(R.string.series_failed) + " — " + seriesError);
                    else status.setText(R.string.series_none);
                } else {
                    status.setText(R.string.empty_list);
                }
            }
        } else if (progress.getVisibility() != View.VISIBLE) {
            status.setVisibility(View.GONE);
        }
        if (previewBox != null) previewBox.setVisibility(View.GONE);
    }

    /** زرار «إظهار المزيد» تحت القسم: بيكمّل نفس القسم بدل ما يقطعه. */
    private void updateMore() {
        if (moreFooter == null) return;
        boolean more = !catRows && !catGrid && matched > shown.size();
        moreFooter.setVisibility(more ? View.VISIBLE : View.GONE);
        if (more && moreLabel != null) {
            moreLabel.setText(getString(R.string.show_more, Ui.arabic(String.valueOf(matched - shown.size()))));
        }
    }

    private void setPreview(final Channel c) {
        if (c == previewChannel) return;
        previewChannel = c;
        if (c == null) {
            if (previewTitle != null) previewTitle.setText(getString(R.string.pick_channel));
            visibility(previewPlay, View.GONE);
            if (epgNow != null) epgNow.setText("");
            if (epgNext != null) epgNext.setText("");
            stopPreview();
            return;
        }
        if (previewTitle != null) previewTitle.setText(c.name);
        visibility(previewPlay, View.VISIBLE);
        if (epgNow != null) epgNow.setText("");
        if (epgNext != null) epgNext.setText("");
        previewStarted = false;
        stopPreview();
        if (pendingPreview != null) handler.removeCallbacks(pendingPreview);
        fetchEpg(c);
    }

    private void stopPreview() {
        previewStarted = false;
        if (previewPlayer != null) { previewPlayer.stop(); previewPlayer.clearMediaItems(); }
        Downloader.releasePlayback(this);
        visibility(previewPlay, previewChannel == null ? View.GONE : View.VISIBLE);
    }

    private void backOut() {
        if (!catRows && posterMode()) {
            // الرجوع من تصنيف يرجّعك لقايمة التصنيفات
            catRows = true;
            selectedCat = null;
            catGrid = false;
            page = 90;
            filter();
            return;
        }
        finish();
    }

    @Override public void onBackPressed() {
        if (selMode) { exitSelect(); return; }
        if (!catRows && posterMode()) { backOut(); return; }
        super.onBackPressed();
    }

    /** Nothing plays on its own: the muted preview starts only when the user taps it. */
    private void startPreview(Channel c) {
        if (previewPlayer == null || c == null || !visible) return;
        previewStarted = true;
        visibility(previewPlay, View.GONE);
        Downloader.claimPlayback(this);
        startPreviewWhenReady(c);
    }

    private void startPreviewWhenReady(Channel c) {
        if (!previewStarted || !visible || c != previewChannel) return;
        if (!Downloader.readyForPlayback()) {
            handler.postDelayed(() -> startPreviewWhenReady(c), 120);
            return;
        }
        try {
            previewPlayer.setMediaItem(MediaItem.fromUri(c.url));
            previewPlayer.prepare();
            previewPlayer.setPlayWhenReady(true);
        } catch (Exception ignored) { stopPreview(); }
    }

    private void fetchEpg(final Channel c) {
        if (c.vod || c.series) {
            if (epgNow != null) epgNow.setText("");
            if (epgNext != null) epgNext.setText("");
            return;
        }
        if (!source.isXtream()) {
            showEpg(guideNowNext(c));
            return;
        }
        if (c.id == null) {
            if (epgNow != null) epgNow.setText("");
            if (epgNext != null) epgNext.setText("");
            return;
        }
        String[] cached = epgCache.get(c.id);
        if (cached != null) {
            showEpg(cached);
            return;
        }
        final int token = ++epgToken;
        pool.execute(new Runnable() {
            @Override public void run() {
                String[] e = null;
                try {
                    e = new XtreamClient(source.server, source.username, source.password).shortEpg(c.id);
                } catch (Exception ignored) { }
                final String[] fe = e;
                if (fe != null) epgCache.put(c.id, fe);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (token == epgToken && previewChannel == c) showEpg(fe);
                    }
                });
            }
        });
    }

    private void showEpg(String[] e) {
        if (epgNow == null || epgNext == null) return;
        if (e == null || e.length == 0) {
            epgNow.setText("");
            epgNext.setText("");
            return;
        }
        epgNow.setText(e[0] == null ? "" : getString(R.string.now) + ": " + e[0]);
        if (e.length > 1 && e[1] != null && !e[1].isEmpty()) {
            epgNext.setText(getString(R.string.next) + ": " + e[1]);
        } else {
            epgNext.setText("");
        }
    }

    /** {now, next} from the XMLTV guide for an M3U channel, matched by tvg-id. */
    private String[] guideNowNext(Channel c) {
        if (guide == null || c == null) return null;
        List<Xmltv.Prog> list = c.tvgId == null ? null : guide.get(c.tvgId);
        if (list == null && c.id != null) list = guide.get(c.id);
        return list == null ? null : Xmltv.nowNext(list, System.currentTimeMillis());
    }

    /**
     * Loads the guide an M3U playlist points at: the cached copy first, a download only when it is
     * older than GUIDE_MAX_AGE. Runs off the UI thread; the preview updates when it lands.
     */
    private void maybeLoadGuide() {
        if (source == null || source.isXtream()) return;
        final Store.Playlist p = currentPlaylist;
        if (p == null || p.tvgUrl == null || p.tvgUrl.isEmpty()) return;
        if (guideLoading) return;
        if (guide != null && System.currentTimeMillis() - guideAt < GUIDE_MAX_AGE) return;
        final java.util.Set<String> wanted = new java.util.HashSet<>();
        for (Channel c : p.channels) if (c.tvgId != null) wanted.add(c.tvgId);
        if (wanted.isEmpty()) return;
        guideLoading = true;
        final String sourceId = source.id;
        final String tvgUrl = p.tvgUrl;
        pool.execute(new Runnable() {
            @Override public void run() {
                Store.Guide loaded = null;
                long now = System.currentTimeMillis();
                Store.Guide cached = store.loadGuide(sourceId);
                if (cached != null && now - cached.at < GUIDE_MAX_AGE && !cached.byChannel.isEmpty()) {
                    loaded = cached;
                } else {
                    try {
                        byte[] raw = Xmltv.unzip(Http.getBytes(tvgUrl));
                        if (raw.length > GUIDE_MAX_BYTES) throw new java.io.IOException("guide too large");
                        Map<String, List<Xmltv.Prog>> table = Xmltv.parse(raw, wanted);
                        if (table.isEmpty()) throw new java.io.IOException("guide has none of these channels");
                        Store.Guide fresh = new Store.Guide();
                        fresh.at = now;
                        fresh.byChannel.putAll(table);
                        store.saveGuide(sourceId, fresh);
                        loaded = fresh;
                    } catch (Exception ignored) {
                        // no guide for this source: the preview simply shows no now/next
                    }
                }
                final Store.Guide f = loaded;
                guideLoading = false;
                if (f == null) return;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        guide = f.byChannel;
                        guideAt = f.at;
                        if (previewChannel != null) showEpg(guideNowNext(previewChannel));
                    }
                });
            }
        });
    }

    private void play(Channel c) {
        try {
            playOrOpen(c);
        } catch (Throwable t) {
            Ui.toast(this, getString(R.string.open_failed) + "\n" + t);
        }
    }

    private void playOrOpen(Channel c) {
        if (c.series && c.id != null && c.id.startsWith("series:")) {
            Intent d = new Intent(this, DetailActivity.class);
            d.putExtra("name", c.name);
            d.putExtra("vod", true);
            d.putExtra("series", true);
            d.putExtra("series_id", c.id != null && c.id.startsWith("series:") ? c.id.substring(7) : c.id);
            d.putExtra("logo", c.logo);
            d.putExtra("source", source.id);
            d.putExtra("key", c.key());
            d.putExtra("tab", tab);
            startActivity(d);
            return;
        }
        if (c.vod && !c.episode) {
            Intent d = new Intent(this, DetailActivity.class);
            d.putExtra("url", c.url);
            d.putExtra("name", c.name);
            d.putExtra("vod", true);
            d.putExtra("series", c.series);
            d.putExtra("logo", c.logo);
            d.putExtra("source", source.id);
            d.putExtra("key", c.key());
            d.putExtra("stream_id", c.id);
            d.putExtra("tab", tab);
            startActivity(d);
            return;
        }
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("url", c.url);
        i.putExtra("name", c.name);
        i.putExtra("vod", c.vod);
        i.putExtra("source", source.id);
        i.putExtra("key", c.key());
        i.putExtra("stream_id", c.id);
        startActivity(i);
    }

    private void toggleSel(Channel c, View card) {
        if (selSet.contains(c)) selSet.remove(c); else selSet.add(c);
        if (list != null) list.invalidateViews();
        TextView cnt = findViewById(R.id.sel_count);
        if (cnt != null) cnt.setText(getString(R.string.selected_n, selSet.size()));
        if (selSet.isEmpty()) exitSelect();
    }

    private void exitSelect() {
        selMode = false;
        selSet.clear();
        if (selBar != null) selBar.setVisibility(View.GONE);
        if (list != null) list.invalidateViews();
    }

    private void resume(Channel c) {
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("url", c.url);
        i.putExtra("name", c.name);
        i.putExtra("logo", c.logo);
        i.putExtra("vod", true);
        i.putExtra("source", source.id);
        i.putExtra("key", c.key());
        i.putExtra("episode", c.episode);
        startActivity(i);
    }

    private int px(int dp) { return (int) (dp * getResources().getDisplayMetrics().density); }

    private void updateDlTop() {
        if (dlTop == null) return;
        int n = Downloader.activeCount(this);
        if (dlStrip != null) dlStrip.setVisibility(n > 0 ? View.VISIBLE : View.GONE);
        if (n <= 0) { dlTop.setText(""); return; }
        long done = 0, total = 0;
        for (Downloader.Job j : Downloader.get(this).jobs()) {
            if (j.state != Downloader.RUNNING && j.state != Downloader.QUEUED) continue;
            done += j.done;
            total += j.total;
        }
        String count = Ui.arabic(String.valueOf(n));
        if (total > 0 && done >= 0) {
            int pct = (int) Math.min(100, done * 100 / total);
            dlTop.setText(getString(R.string.dl_chip_n, count, Ui.arabic(String.valueOf(pct))));
        } else {
            dlTop.setText(getString(R.string.dl_active_n, n));
        }
    }

    /** Puts the transfer state on a card title as a second, smaller line. */
    private void withBadge(TextView title, Channel c) {
        String badge = Downloader.badge(ChannelsActivity.this, c.url);
        String name = c.name == null ? "" : c.name;
        if (badge == null) { title.setText(name); return; }
        android.text.SpannableString sp = new android.text.SpannableString(name + "\n" + badge);
        int start = name.length() + 1;
        sp.setSpan(new android.text.style.AbsoluteSizeSpan(11, true), start, sp.length(),
                android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sp.setSpan(new android.text.style.ForegroundColorSpan(getResources().getColor(R.color.accent)),
                start, sp.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        title.setText(sp);
    }

    /**
     * A download button on the poster itself for on-demand titles. A series is a folder of
     * episodes, so it gets its button on its page (one tap for the whole season) instead.
     */
    private void addPosterDownload(android.widget.ImageButton heart, final Channel c) {
        if (!(heart.getParent() instanceof android.widget.FrameLayout)) return;
        if (!c.vod || c.series || c.episode) return;
        android.widget.FrameLayout box = (android.widget.FrameLayout) heart.getParent();
        View existing = box.findViewWithTag("dl_" + c.key());
        if (existing != null) {
            existing.setOnClickListener(v -> DownloadSelection.enqueue(this, java.util.Collections.singletonList(c)));
            return;
        }
        ImageView dl = new ImageView(this);
        dl.setTag("dl_" + c.key());
        dl.setImageResource(R.drawable.ic_download);
        dl.setBackgroundResource(R.drawable.bg_circle_dark);
        dl.setPadding(px(5), px(5), px(5), px(5));
        dl.setContentDescription(getString(R.string.download));
        dl.setOnClickListener(v -> DownloadSelection.enqueue(this, java.util.Collections.singletonList(c)));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                Ui.dp(this, 28), Ui.dp(this, 28), android.view.Gravity.TOP | android.view.Gravity.START);
        lp.topMargin = px(8);
        lp.leftMargin = px(8);
        box.addView(dl, lp);
    }

    /**
     * One row of the grid: the list area split five ways, so five rows show without scrolling.
     * The card keeps a 36px meta strip and gives the rest to the poster image.
     */
    private int posterCardHeight() {
        // مقاس واحد لكل البوسترات: ٢:٣ زي بوسترات الأفلام، من عرض العمود مش من طول الشاشة
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        // عرض البوستر بيتحسب من عرض الشاشة: ٣ أعمدة + هامشين + فراغين
        int gap = Ui.dp(this, UiDimensions.POSTER_GAP);
        int column = (dm.widthPixels - 2 * Ui.dp(this, UiDimensions.SIDE) - 2 * gap) / UiDimensions.COLUMNS;
        return Math.max(Ui.dp(this, 110), column * 3 / 2);
    }

    /** The bar along the bottom, the same five places as the home screen, current one in gold. */
    private void buildBottomNav() {
        View content = findViewById(android.R.id.content);
        if (!(content instanceof android.view.ViewGroup) || ((android.view.ViewGroup) content).getChildCount() == 0) return;
        View first = ((android.view.ViewGroup) content).getChildAt(0);
        if (!(first instanceof LinearLayout)) return;
        LinearLayout root = (LinearLayout) first;
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nav.setGravity(android.view.Gravity.CENTER_VERTICAL);
        nav.setBackgroundResource(R.drawable.bg_nav_bar);
        root.addView(nav, new LinearLayout.LayoutParams(-1, Ui.dp(this, UiDimensions.NAV)));
        addNavItem(nav, 0, R.string.home_live_008, R.drawable.ic_tv);
        addNavItem(nav, 1, R.string.home_movies, R.drawable.ic_movie_home);
        addNavItem(nav, 3, R.string.home_series, R.drawable.ic_series_home);
        addNavItem(nav, 2, R.string.home_fav, R.drawable.ic_heart_outline);
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(android.view.Gravity.CENTER);
        item.setFocusable(true);
        item.setContentDescription(getString(R.string.downloads));
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(R.drawable.ic_download);
        glyph.setColorFilter(getColor(R.color.text_dim));
        item.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19)));
        TextView label = new TextView(this);
        label.setText(R.string.downloads);
        label.setTextSize(10);
        label.setTextColor(getColor(R.color.text_dim));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(this, 3);
        item.addView(label, lp);
        item.setOnClickListener(v -> startActivity(new android.content.Intent(this, DownloadsActivity.class)));
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1f));
    }

    private void addNavItem(LinearLayout nav, final int target, int label, int icon) {
        boolean on = tab == target;
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(android.view.Gravity.CENTER);
        item.setFocusable(true);
        item.setContentDescription(getString(label));
        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(getColor(on ? R.color.accent : R.color.text_dim));
        item.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(this, 19), Ui.dp(this, 19)));
        TextView name = new TextView(this);
        name.setText(label);
        name.setTextSize(10);
        name.setTextColor(getColor(on ? R.color.accent : R.color.text_dim));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = Ui.dp(this, 3);
        item.addView(name, lp);
        item.setOnClickListener(v -> {
            if (target == tab) return;
            android.content.Intent i = new android.content.Intent(this, ChannelsActivity.class);
            i.putExtra(EXTRA_SOURCE, source.id);
            i.putExtra(EXTRA_TAB, target);
            i.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
        nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1f));
    }

    /** Rounds the card itself, so the poster inside is cut to the same corners. */
    private void setRoundOutline(View card) {
        if (card == null || "rounded".equals(card.getTag())) return;
        card.setTag("rounded");
        final int radius = Ui.dp(this, 6);
        card.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, Math.max(1, v.getWidth()), Math.max(1, v.getHeight()), radius);
            }
        });
        card.setClipToOutline(true);
    }

    /** The quality the playlist itself states in the name, or null when it says nothing. */
    private String qualityOf(String name) {
        if (name == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?i)(?<![a-z0-9])(4k|uhd|fhd|full ?hd|hd|sd|1080p|720p|480p)(?![a-z0-9])")
                .matcher(name);
        if (!m.find()) return null;
        String v = m.group(1).toUpperCase(java.util.Locale.US).replace(" ", "");
        if (v.equals("FULLHD") || v.equals("1080P")) return "FHD";
        if (v.equals("720P")) return "HD";
        if (v.equals("480P")) return "SD";
        return v;
    }

    /** How many episodes of this series have been watched, from what the player recorded. */
    private int watchedEpisodes(String sourceId, String seriesKey) {
        Integer cached = watchedCache.get(seriesKey);
        if (cached != null) return cached;
        int n = 0;
        for (Channel e : store.watchingEpisodes(sourceId)) {
            String g = e.groupId != null ? e.groupId : e.group;
            if (seriesKey.equals(g)) n++;
        }
        watchedCache.put(seriesKey, n);
        return n;
    }

    /** The year the name states, or null when it states none. */
    private String yearOf(String name) {
        if (name == null) return null;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?<!\\d)(19|20)\\d{2}(?!\\d)").matcher(name);
        String last = null;
        while (m.find()) last = m.group();
        if (last == null) return null;
        int y = Integer.parseInt(last);
        int now = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
        return y >= 1900 && y <= now + 2 ? last : null;
    }

    private View poster(int pos, View convert, ViewGroup parent) {
        View row = convert != null ? convert : LayoutInflater.from(this).inflate(R.layout.item_catalog_poster, parent, false);
        bindPoster(row, shown.get(pos));
        return row;
    }

    /** Paints one poster card; the same card is used alone or two to a row. */
    private void bindPoster(View row, Channel c) {
        View card = row.findViewById(R.id.card);
        TextView title = row.findViewById(R.id.name);
        ImageView cover = row.findViewById(R.id.logo);
        TextView letter = row.findViewById(R.id.letter);
        if (letter != null) {
            if (Avatar.missing(c.logo)) {
                letter.setVisibility(View.VISIBLE);
                letter.setText(Avatar.letter(c.name));
                letter.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Avatar.color(c.name)));
                cover.setVisibility(View.GONE);
            } else {
                letter.setVisibility(View.GONE);
                cover.setVisibility(View.VISIBLE);
            }
        }
        android.widget.ImageButton heart = row.findViewById(R.id.poster_heart);
        // القلب وزرار التحميل اتشالوا من البوستر: المفضلة والتحميل في شاشة التفاصيل
        heart.setVisibility(View.GONE);
        boolean favorite = store.isFavorite(source.id, c.key());
        heart.setImageResource(favorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        heart.setContentDescription(getString(favorite ? R.string.fav_remove : R.string.fav_add));
        heart.setOnClickListener(v -> {
            if (c.episode && !store.isFavorite(source.id, c.key())) store.addEpisodeFavorites(source.id, java.util.Collections.singletonList(c));
            else store.toggleFavorite(source.id, c.key());
            buildCats(); filter();
        });
        title.setText(c.name == null ? "" : c.name);
        title.setTypeface(Ui.plex(this, 500));
        TextView q = row.findViewById(R.id.q_chip);
        TextView yr = row.findViewById(R.id.year);
        TextView epChip = row.findViewById(R.id.ep_chip);
        // عدد الحلقات بقى شارة على البوستر نفسها
        if (epChip != null) epChip.setVisibility(View.GONE);
        // عدد الحلقات بقى في صفحة التفاصيل، مش على الكارت
        TextView epBadge = row.findViewById(R.id.ep_badge);
        if (epBadge != null) epBadge.setVisibility(View.GONE);
        TextView rate = row.findViewById(R.id.rating);
        TextView star = row.findViewById(R.id.star);
        String quality = qualityOf(c.name);
        String year = yearOf(c.name);
        if (q != null) {
            q.setVisibility(quality == null ? View.GONE : View.VISIBLE);
            if (quality != null) q.setText(quality);
        }
        String sub = c.episodeDuration != null && !c.episodeDuration.isEmpty()
                ? Ui.arabic(c.episodeDuration) : (year == null ? "" : Ui.arabic(year));
        if (yr != null) {
            yr.setVisibility(sub.isEmpty() ? View.GONE : View.VISIBLE);
            if (!sub.isEmpty()) yr.setText(sub);
        }
        if (rate != null && star != null) {
            String r = store.rating(source.id, c.key());
            boolean has = r != null && r.length() > 0;
            rate.setVisibility(has ? View.VISIBLE : View.GONE);
            star.setVisibility(has ? View.VISIBLE : View.GONE);
            if (has) rate.setText(Ui.arabic(r));
        }
        // a transfer shows on the download button itself, never as words across the poster
        View dlButton = ((View) row.findViewById(R.id.logo).getParent()).findViewWithTag("dl_" + c.key());
        if (dlButton instanceof ImageView) {
            ((ImageView) dlButton).setColorFilter(Downloader.badge(this, c.url) != null
                    ? getColor(R.color.accent) : getColor(R.color.text));
        }
        card.setAlpha(!selMode || selSet.contains(c) ? 1f : 0.55f);
        setRoundOutline(card);
        final ImageView poster = cover;
        final TextView posterLetter = letter;
        ImageLoader.get().load(c.logo, poster, tab == 1 ? R.drawable.ic_movie_home : R.drawable.ic_series_home,
                new ImageLoader.OnFail() {
                    @Override public void onFail() {
                        poster.setVisibility(View.GONE);
                        if (posterLetter != null) {
                            posterLetter.setVisibility(View.VISIBLE);
                            posterLetter.setText(Avatar.letter(c.name));
                            posterLetter.setBackgroundTintList(
                                    android.content.res.ColorStateList.valueOf(Avatar.color(c.name)));
                        }
                    }
                });
        // no download button on the poster any more
        card.setOnClickListener(v -> { if (selMode) toggleSel(c, card); else if (RESUME.equals(selectedCat)) resume(c); else play(c); });
        card.setOnLongClickListener(v -> {
            selMode = true;
            selBar.setVisibility(View.VISIBLE);
            toggleSel(c, card);
            return true;
        });
    }

    /** Three posters to a row in the film and series screens. */
    private View posterRow(int rowIndex, View convert, ViewGroup parent) {
        LinearLayout row;
        if (convert instanceof LinearLayout && ((LinearLayout) convert).getChildCount() == 3) {
            row = (LinearLayout) convert;
        } else {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            int side = Ui.dp(this, UiDimensions.SIDE);
            int gap = Ui.dp(this, UiDimensions.POSTER_GAP) / 2;
            row.setPadding(side, Ui.dp(this, 8), side, Ui.dp(this, 8));
            for (int k = 0; k < 3; k++) {
                View cell = LayoutInflater.from(this).inflate(R.layout.item_catalog_poster, row, false);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
                lp.setMarginStart(gap);
                lp.setMarginEnd(gap);
                row.addView(cell, lp);
            }
        }
        int cardH = posterCardHeight();
        int imgH = cardH;
        for (int k = 0; k < 3; k++) {
            int index = rowIndex * 3 + k;
            View cell = row.getChildAt(k);
            View box = (View) cell.findViewById(R.id.logo).getParent();
            if (box.getLayoutParams().height != imgH) {
                box.getLayoutParams().height = imgH;
                box.setLayoutParams(box.getLayoutParams());
            }

            if (index < shown.size()) {
                cell.setVisibility(View.VISIBLE);
                bindPoster(cell, shown.get(index));
            } else {
                cell.setVisibility(View.INVISIBLE);
            }
        }
        return row;
    }

    /** تصنيف كصف زي صف القناة: الاسم يمين، العدد شمال، وسهم في أقصى الشمال. */
    private View catListRow(int pos, View convert, ViewGroup parent) {
        LinearLayout row;
        if (convert instanceof LinearLayout && "catlist".equals(convert.getTag())) {
            row = (LinearLayout) convert;
        } else {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setTag("catlist");
            row.setBackgroundResource(R.drawable.bg_card_round);
            row.setFocusable(true);
            int side = Ui.dp(this, UiDimensions.SIDE);
            row.setPadding(side, 0, side, 0);

            TextView name = new TextView(this);
            name.setId(android.R.id.text1);
            name.setTextSize(14);
            name.setTextColor(getColor(R.color.text));
            name.setGravity(android.view.Gravity.START | android.view.Gravity.CENTER_VERTICAL);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0, -1, 1f));

            TextView count = new TextView(this);
            count.setId(android.R.id.text2);
            count.setTextSize(12);
            count.setTextColor(getColor(R.color.text_dim));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.setMarginStart(Ui.dp(this, 10));
            row.addView(count, cp);

            ImageView chevron = new ImageView(this);
            chevron.setId(android.R.id.icon);
            chevron.setImageResource(R.drawable.ic_chevron);
            chevron.setColorFilter(getColor(R.color.text_dim));
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18));
            ip.setMarginStart(Ui.dp(this, 6));
            row.addView(chevron, ip);

            LinearLayout.LayoutParams outer = new LinearLayout.LayoutParams(-1, Ui.dp(this, 72));
            int gap = Ui.dp(this, UiDimensions.POSTER_GAP) / 2;
            outer.topMargin = gap;
            outer.bottomMargin = gap;
            row.setLayoutParams(outer);
        }
        final String[] data = catCards.get(pos);
        ((TextView) row.findViewById(android.R.id.text1)).setText(prettyGroup(data[0]));
        ((TextView) row.findViewById(android.R.id.text2)).setText(getString(R.string.items_count, Ui.arabic(data[1])));
        row.setOnClickListener(v -> {
            selectedCat = data[0];
            catRows = false;
            catGrid = false;
            page = 90;
            filter();
        });
        return row;
    }

    /** The main lists of the section, as cards: pick one to see what is inside it. */
    private View catRow(int rowIndex, View convert, ViewGroup parent) {
        LinearLayout row;
        if (convert instanceof LinearLayout && "catrow".equals(convert.getTag())) {
            row = (LinearLayout) convert;
        } else {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            row.setTag("catrow");
            row.setPadding(px(18), px(10), px(18), px(10));
            for (int k = 0; k < 3; k++) {
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setBackgroundResource(R.drawable.bg_card_round);
                cell.setPadding(px(12), px(14), px(12), px(14));
                cell.setFocusable(true);
                TextView title = new TextView(this);
                title.setId(android.R.id.text1);
                title.setTextSize(14);
                title.setMaxLines(2);
                title.setEllipsize(android.text.TextUtils.TruncateAt.END);
                title.setTextColor(getColor(R.color.cream));
                cell.addView(title, new LinearLayout.LayoutParams(-1, -2));
                TextView count = new TextView(this);
                count.setId(android.R.id.text2);
                count.setTextSize(11);
                count.setTextColor(getColor(R.color.faint));
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
                cp.topMargin = px(4);
                cell.addView(count, cp);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(84), 1f);
                lp.setMarginStart(px(5));
                lp.setMarginEnd(px(5));
                row.addView(cell, lp);
            }
        }
        for (int k = 0; k < 3; k++) {
            int index = rowIndex * 3 + k;
            View cell = row.getChildAt(k);
            if (index < catCards.size()) {
                cell.setVisibility(View.VISIBLE);
                final String name = catCards.get(index)[0];
                final int count = Integer.parseInt(catCards.get(index)[1]);
                ((TextView) cell.findViewById(android.R.id.text1)).setText(name);
                TextView c2 = cell.findViewById(android.R.id.text2);
                c2.setText(Ui.arabic(String.valueOf(count)));
                c2.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
                cell.setOnClickListener(v -> {
                    selectedCat = name;
                    catGrid = false;
                    page = 90;
                    buildCats();
                    filter();
                });
            } else {
                cell.setVisibility(View.INVISIBLE);
            }
        }
        return row;
    }

    private View buildMoreFooter() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER);
        box.setPadding(px(14), px(10), px(14), px(10));
        box.setVisibility(View.GONE);
        moreLabel = new TextView(this);
        moreLabel.setTextSize(13);
        moreLabel.setTextColor(getColor(R.color.accent_ink));
        moreLabel.setGravity(android.view.Gravity.CENTER);
        moreLabel.setBackgroundResource(R.drawable.bg_chip_selected);
        moreLabel.setPadding(px(18), px(10), px(18), px(10));
        moreLabel.setFocusable(true);
        moreLabel.setOnClickListener(v -> {
            page += 90;
            filter();
        });
        box.addView(moreLabel, new LinearLayout.LayoutParams(-2, -2));
        return box;
    }

    private class RowAdapter extends BaseAdapter {
        @Override public int getCount() {
            if (catRows) return catCards.size();
            if (catGrid) return (catCards.size() + 2) / 3;
            if (posterMode()) return (shown.size() + 2) / 3;
            return shown.size();
        }
        @Override public Object getItem(int i) {
            if (catRows) return catCards.isEmpty() ? null : catCards.get(Math.min(i, catCards.size() - 1))[0];
            if (catGrid) return catCards.isEmpty() ? null : catCards.get(Math.min(i * 3, catCards.size() - 1))[0];
            if (posterMode()) return shown.get(Math.min(i * 3, Math.max(0, shown.size() - 1)));
            return shown.get(i);
        }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            if (catRows) return catListRow(pos, convert, parent);
            if (catGrid) return catRow(pos, convert, parent);
            if (posterMode()) return posterRow(pos, convert, parent);
            View v = convert != null ? convert
                    : LayoutInflater.from(ChannelsActivity.this).inflate(R.layout.item_channel, parent, false);
            final Channel c = shown.get(pos);
            TextView name = v.findViewById(R.id.name);
            TextView group = v.findViewById(R.id.group);
            TextView num = v.findViewById(R.id.num);
            ImageView logo = v.findViewById(R.id.logo);
            View card = v.findViewById(R.id.card);
            card.setAlpha(!selMode || selSet.contains(c) ? 1f : 0.55f);
            final TextView letter = v.findViewById(R.id.letter);
            final ImageView cover = logo;
            name.setText(c.name == null ? "" : c.name);
            if (num != null) {
                if (store.showNumbers() && c.num > 0) {
                    num.setVisibility(View.VISIBLE);
                    num.setText(Ui.arabic(String.valueOf(c.num)));
                } else {
                    num.setVisibility(View.GONE);
                }
            }
            String badge = Downloader.badge(ChannelsActivity.this, c.url);
            String sub = badge != null ? badge : (c.group == null ? "" : c.group.trim());
            // العنوان الفرعي بيقول تصنيف القناة نفسها، ومش بيتكرر لو هو نفس اسمها
            if (sub.equalsIgnoreCase(c.name == null ? "" : c.name.trim())) sub = "";
            group.setText(sub);
            group.setVisibility(sub.isEmpty() ? View.GONE : View.VISIBLE);
            group.setTextColor(getResources().getColor(badge != null ? R.color.accent : R.color.text_dim));
            letter.setText(Avatar.letter(c.name));
            letter.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Avatar.color(c.name)));
            if (Avatar.missing(c.logo)) {
                cover.setVisibility(View.GONE);
                letter.setVisibility(View.VISIBLE);
            } else {
                cover.setVisibility(View.VISIBLE);
                letter.setVisibility(View.GONE);
                cover.setTag(c.logo);
                ImageLoader.get().load(c.logo, cover, R.drawable.ic_tv, new ImageLoader.OnFail() {
                    @Override public void onFail() {
                        cover.setVisibility(View.GONE);
                        letter.setVisibility(View.VISIBLE);
                    }
                });
            }
            final View rowCard = card;
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) {
                    if (selMode) { toggleSel(c, rowCard); } else { play(c); }
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View x) {
                    if (!selMode) { selMode = true; if (selBar != null) selBar.setVisibility(View.VISIBLE); }
                    toggleSel(c, rowCard);
                    return true;
                }
            });
            card.setOnFocusChangeListener(new View.OnFocusChangeListener() {
                @Override public void onFocusChange(View view, boolean has) {
                    view.animate().scaleX(has ? 1.02f : 1f).scaleY(has ? 1.02f : 1f).setDuration(100).start();
                    if (has && previewBox != null) previewBox.setVisibility(View.GONE);
                }
            });
            return v;
        }
    }
}
