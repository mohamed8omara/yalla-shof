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
    private TextView dlTop;                       // how many transfers are running, in the top bar
    private Downloader.Listener dlListener;
    private Store.Playlist currentPlaylist;
    private boolean visible;
    private ImageButton btnReload;
    private int pendingScroll = -1;
    private boolean loading;
    private RowAdapter adapter;
    private ProgressBar progress;
    private TextView status;
    private LinearLayout cats;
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
        ((TextView) findViewById(R.id.source_name)).setText(tab == 2 ? getString(R.string.home_fav)
                : posterMode() ? getString(tab == 1 ? R.string.home_movies : R.string.home_series) : source.name);
        if (posterMode()) {
            findViewById(R.id.preview_box).setVisibility(View.GONE);
            findViewById(R.id.catalog_search_row).setVisibility(View.GONE);
            android.widget.ImageButton action = findViewById(R.id.btn_settings);
            action.setImageResource(R.drawable.ic_search);
            action.setContentDescription(getString(R.string.search));
            addBulkDownload();
        }
        list = findViewById(R.id.channels);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);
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
        previewBox = findViewById(R.id.preview_box);
        previewSurface = findViewById(R.id.preview_surface);
        previewTitle = findViewById(R.id.preview_title);
        epgNow = findViewById(R.id.epg_now);
        epgNext = findViewById(R.id.epg_next);
        previewPlay = findViewById(R.id.preview_play);

        adapter = new RowAdapter();
        list.setAdapter(adapter);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        list.requestFocus();

        selBar = findViewById(R.id.sel_bar);
        View titleView = findViewById(R.id.source_name);
        if (titleView != null && titleView.getParent() instanceof android.view.ViewGroup) {
            dlTop = new TextView(this);
            dlTop.setTextSize(12);
            dlTop.setTextColor(getResources().getColor(R.color.accent));
            dlTop.setPadding(px(6), 0, px(6), 0);
            dlTop.setOnClickListener(v -> startActivity(new android.content.Intent(this, DownloadsActivity.class)));
            ((android.view.ViewGroup) titleView.getParent()).addView(dlTop, 1,
                    new android.widget.LinearLayout.LayoutParams(-2, -2));
        }
        dlListener = () -> runOnUiThread(this::updateDlTop);
        Downloader.get(this).addListener(dlListener);
        updateDlTop();
        findViewById(R.id.sel_close).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exitSelect(); }
        });
        findViewById(R.id.sel_fav).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                java.util.List<Channel> ordinary = new java.util.ArrayList<>(), episodeItems = new java.util.ArrayList<>();
                for (Channel c : selSet) (c.episode ? episodeItems : ordinary).add(c);
                if (!ordinary.isEmpty()) store.addFavorites(source.id, ordinary);
                if (!episodeItems.isEmpty()) store.addEpisodeFavorites(source.id, episodeItems);
                android.widget.Toast.makeText(ChannelsActivity.this, getString(R.string.selected_n, selSet.size()), android.widget.Toast.LENGTH_SHORT).show();
                exitSelect(); filter();
            }
        });
        findViewById(R.id.sel_dl).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                DownloadSelection.enqueue(ChannelsActivity.this, selSet);
                exitSelect();
            }
        });
        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btn_refresh).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { load(true); }
        });
        btnReload = findViewById(R.id.btn_reload);
        btnReload.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { reloadPlaylist(); }
        });
        findViewById(R.id.btn_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!posterMode()) startActivity(new Intent(ChannelsActivity.this, SettingsActivity.class));
                else {
                    Intent i = new Intent(ChannelsActivity.this, SearchActivity.class);
                    i.putExtra("source", source.id);
                    startActivity(i);
                }
            }
        });
        previewPlay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (previewChannel != null) play(previewChannel); }
        });
        Ui.focusLift(previewPlay, 1.04f);
        previewBox.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (previewChannel == null) return;
                if (!previewStarted) {
                    startPreview(previewChannel);
                } else {
                    play(previewChannel);
                }
            }
        });

        previewPlayer = new ExoPlayer.Builder(this).setMediaSourceFactory(Downloader.mediaSources(this)).build();
        previewPlayer.setVolume(0f);
        previewPlayer.setVideoSurfaceView(previewSurface);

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
        btnReload.setEnabled(false);
        android.view.animation.Animation spin = android.view.animation.AnimationUtils.loadAnimation(this, R.anim.spin);
        btnReload.startAnimation(spin);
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

    private void buildCats() {
        if (pendingCat != null) {
            selectedCat = pendingCat;
            pendingCat = null;
        }
        cats.removeAllViews();
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        if (posterMode() && currentPlaylist != null) {
            String prefix = tab == 1 ? "vod:" : "series:";
            for (Category cat : currentPlaylist.categories) if (cat.id != null && cat.id.startsWith(prefix))
                counts.put(cat.name, null);
        }
        Set<String> favorites = store.favorites();
        Set<String> progressIds = store.watchingKeys(source.id);
        int total = 0, fav = 0, resume = 0, recent = 0;
        for (Channel c : all) {
            if (!inTab(c)) continue;
            total++;
            if (favorites.contains(source.id + "|" + c.key())) fav++;
            if (store.hasWatchingKey(progressIds, c.key())) resume++;
            if (isRecent(c)) recent++;
            String group = c.group == null ? "" : c.group.trim();
            if (!group.isEmpty()) {
                Integer count = counts.get(group);
                counts.put(group, count == null ? 1 : count + 1);
            }
        }
        if (posterMode() && tab == 3) resume = store.watchingEpisodes(source.id).size();
        addCategory(null, getString(R.string.all), currentPlaylist == null || (tab == 3 && seriesError != null && !"empty".equals(seriesError)) ? null : total);
        if (posterMode()) {
            addCategory(FAVORITES, getString(R.string.home_fav), fav);
            addCategory(RESUME, getString(R.string.continue_watching), resume);
            addCategory(RECENT, getString(R.string.recently_added), recent > 0 ? recent : null);
        }
        if (tab != 2)
            for (Map.Entry<String, Integer> group : counts.entrySet()) addCategory(group.getKey(), group.getKey(), group.getValue());
    }

    private boolean isRecent(Channel c) {
        long now = System.currentTimeMillis() / 1000L;
        return c.addedAt > 0 && c.addedAt <= now && c.addedAt >= now - 30 * 86400L;
    }

    private void addCategory(String key, String label, Integer count) {
        boolean selected = java.util.Objects.equals(key, selectedCat);
        TextView chip = new TextView(this);
        chip.setText(posterMode() && count != null ? label + "  ·  " + count : label);
        chip.setTextSize(13);
        chip.setTextColor(getColor(selected && !posterMode() ? R.color.accent_ink : R.color.text));
        chip.setBackgroundResource(posterMode() ? (selected ? R.drawable.bg_home_card : R.drawable.bg_home_action) : R.drawable.sel_chip);
        chip.setSelected(selected);
        chip.setGravity(Gravity.CENTER);
        chip.setFocusable(true);
        chip.setMaxLines(posterMode() ? 2 : 1);
        chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
        chip.setPadding(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, Ui.dp(this, posterMode() ? 47 : 38));
        if (cats.getChildCount() > 0) lp.topMargin = Ui.dp(this, 5);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> { exitSelect(); selectedCat = key; buildCats(); filter(); });
        Ui.focusLift(chip, 1.03f);
        cats.addView(chip);
    }

    private void filter() {
        shown.clear();
        if (posterMode() && tab == 3 && RESUME.equals(selectedCat)) shown.addAll(store.watchingEpisodes(source.id));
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
                shown.add(c);
            }
        }
        if (tab == 2 && !posterMode() && selectedCat == null) shown.addAll(store.favoriteEpisodes(source.id));
        adapter.notifyDataSetChanged();
        list.setSelection(0);
        if (shown.isEmpty()) {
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
        if (!posterMode()) setPreview(shown.isEmpty() ? null : shown.get(0));
    }

    private void setPreview(final Channel c) {
        if (c == previewChannel) return;
        previewChannel = c;
        if (c == null) {
            previewTitle.setText(getString(R.string.pick_channel));
            previewPlay.setVisibility(View.GONE);
            epgNow.setText("");
            epgNext.setText("");
            stopPreview();
            return;
        }
        previewTitle.setText(c.name);
        previewPlay.setVisibility(View.VISIBLE);
        epgNow.setText("");
        epgNext.setText("");
        previewStarted = false;
        stopPreview();
        if (pendingPreview != null) handler.removeCallbacks(pendingPreview);
        fetchEpg(c);
    }

    private void stopPreview() {
        previewStarted = false;
        if (previewPlayer != null) { previewPlayer.stop(); previewPlayer.clearMediaItems(); }
        Downloader.releasePlayback(this);
        if (previewPlay != null) previewPlay.setVisibility(previewChannel == null ? View.GONE : View.VISIBLE);
    }

    @Override public void onBackPressed() {
        if (selMode) exitSelect(); else super.onBackPressed();
    }

    /** Nothing plays on its own: the muted preview starts only when the user taps it. */
    private void startPreview(Channel c) {
        if (previewPlayer == null || c == null || !visible) return;
        previewStarted = true;
        previewPlay.setVisibility(View.GONE);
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
        if (!source.isXtream() || c.vod || c.id == null) {
            epgNow.setText("");
            epgNext.setText("");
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
        if (e == null || e.length == 0) {
            epgNow.setText("");
            epgNext.setText("");
            return;
        }
        epgNow.setText(getString(R.string.now) + ": " + e[0]);
        if (e.length > 1 && e[1] != null && !e[1].isEmpty()) {
            epgNext.setText(getString(R.string.next) + ": " + e[1]);
        } else {
            epgNext.setText("");
        }
    }

    private void play(Channel c) {
        if (c.series && c.id != null && c.id.startsWith("series:")) {
            Intent d = new Intent(this, DetailActivity.class);
            d.putExtra("name", c.name);
            d.putExtra("vod", true);
            d.putExtra("series", true);
            d.putExtra("series_id", c.id != null && c.id.startsWith("series:") ? c.id.substring(7) : c.id);
            d.putExtra("logo", c.logo);
            d.putExtra("source", source.id);
            d.putExtra("key", c.key());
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
        dlTop.setText(n > 0 ? getString(R.string.dl_active_n, n) : "");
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
        dl.setPadding(px(10), px(10), px(10), px(10));
        dl.setContentDescription(getString(R.string.download));
        dl.setOnClickListener(v -> DownloadSelection.enqueue(this, java.util.Collections.singletonList(c)));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                px(44), px(44), android.view.Gravity.TOP | android.view.Gravity.START);
        lp.topMargin = px(2);
        lp.leftMargin = px(2);
        box.addView(dl, lp);
    }

    /**
     * «تحميل شامل» in the header: everything on this screen goes into the download queue at once,
     * which is the same selection the long-press menu offers, without picking items one by one.
     */
    private void addBulkDownload() {
        View header = findViewById(R.id.source_name);
        if (header == null || !(header.getParent() instanceof android.view.ViewGroup)) return;
        android.view.ViewGroup bar = (android.view.ViewGroup) header.getParent();
        TextView bulk = new TextView(this);
        bulk.setText(R.string.bulk_download);
        bulk.setTextSize(11.5f);
        bulk.setTextColor(getColor(R.color.accent_ink));
        bulk.setTypeface(null, android.graphics.Typeface.BOLD);
        bulk.setGravity(Gravity.CENTER);
        bulk.setBackgroundResource(R.drawable.bg_rail_selected);
        bulk.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        bulk.setContentDescription(getString(R.string.bulk_download));
        bulk.setOnClickListener(v -> {
            List<Channel> all = new ArrayList<>(shown);
            if (all.isEmpty()) { Ui.toast(this, getString(R.string.downloads_empty)); return; }
            DownloadSelection.enqueue(this, all);
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, Ui.dp(this, 32));
        p.setMarginStart(Ui.dp(this, 8));
        bar.addView(bulk, p);
    }

    private View poster(int pos, View convert, ViewGroup parent) {
        View row = convert != null ? convert : LayoutInflater.from(this).inflate(R.layout.item_catalog_poster, parent, false);
        Channel c = shown.get(pos);
        View card = row.findViewById(R.id.card);
        TextView title = row.findViewById(R.id.name);
        ImageView cover = row.findViewById(R.id.logo);
        android.widget.ImageButton heart = row.findViewById(R.id.poster_heart);
        boolean favorite = store.isFavorite(source.id, c.key());
        heart.setImageResource(favorite ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
        heart.setContentDescription(getString(favorite ? R.string.fav_remove : R.string.fav_add));
        heart.setOnClickListener(v -> {
            if (c.episode && !store.isFavorite(source.id, c.key())) store.addEpisodeFavorites(source.id, java.util.Collections.singletonList(c));
            else store.toggleFavorite(source.id, c.key());
            buildCats(); filter();
        });
        withBadge(title, c);
        card.setAlpha(!selMode || selSet.contains(c) ? 1f : 0.55f);
        ImageLoader.get().load(c.logo, cover, tab == 1 ? R.drawable.ic_movie_home : R.drawable.ic_series_home);
        addPosterDownload(heart, c);
        card.setOnClickListener(v -> { if (selMode) toggleSel(c, card); else if (RESUME.equals(selectedCat)) resume(c); else play(c); });
        card.setOnLongClickListener(v -> {
            selMode = true;
            selBar.setVisibility(View.VISIBLE);
            toggleSel(c, card);
            return true;
        });
        return row;
    }

    private class RowAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            if (posterMode()) return poster(pos, convert, parent);
            View v = convert != null ? convert
                    : LayoutInflater.from(ChannelsActivity.this).inflate(R.layout.item_channel, parent, false);
            final Channel c = shown.get(pos);
            TextView name = v.findViewById(R.id.name);
            TextView group = v.findViewById(R.id.group);
            TextView num = v.findViewById(R.id.num);
            ImageView logo = v.findViewById(R.id.logo);
            View card = v.findViewById(R.id.card);
            card.setAlpha(!selMode || selSet.contains(c) ? 1f : 0.55f);
            name.setText(c.name);
            String badge = Downloader.badge(ChannelsActivity.this, c.url);
            if (badge != null) {
                group.setText(badge);
                group.setTextColor(getResources().getColor(R.color.accent));
            } else {
                group.setText(c.group == null ? "" : c.group);
                group.setTextColor(getResources().getColor(R.color.text_dim));
            }
            if (store.showNumbers() && c.num > 0) {
                num.setVisibility(View.VISIBLE);
                num.setText(String.valueOf(c.num));
            } else {
                num.setVisibility(View.GONE);
            }
            ImageLoader.get().load(c.logo, logo, R.drawable.ic_tv);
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
                    if (has) setPreview(c);
                }
            });
            return v;
        }
    }
}
