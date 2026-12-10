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
    public static final String EXTRA_SOURCE = "source_id";
    public static final String EXTRA_TAB = "tab";
    private static final long CACHE_MAX_AGE = 6L * 60 * 60 * 1000;

    private Store store;
    private Source source;
    private ListView list;
    private ImageButton btnReload;
    private int pendingScroll = -1;
    private boolean loading;
    private RowAdapter adapter;
    private ProgressBar progress;
    private TextView status;
    private EditText search;
    private LinearLayout cats;
    private TextView tabLive, tabVod, tabFav, navSeries;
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
    private String query = "";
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
        ((TextView) findViewById(R.id.source_name)).setText(source.name);
        list = findViewById(R.id.channels);
        progress = findViewById(R.id.progress);
        status = findViewById(R.id.status);
        search = findViewById(R.id.search);
        cats = findViewById(R.id.cats);
        tabLive = findViewById(R.id.tab_live);
        tabVod = findViewById(R.id.tab_vod);
        tabFav = findViewById(R.id.tab_fav);
        navSeries = findViewById(R.id.nav_series);
        previewBox = findViewById(R.id.preview_box);
        previewSurface = findViewById(R.id.preview_surface);
        previewTitle = findViewById(R.id.preview_title);
        epgNow = findViewById(R.id.epg_now);
        epgNext = findViewById(R.id.epg_next);
        previewPlay = findViewById(R.id.preview_play);

        adapter = new RowAdapter();
        list.setAdapter(adapter);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        search.clearFocus();
        list.requestFocus();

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
            @Override public void onClick(View v) { startActivity(new Intent(ChannelsActivity.this, SettingsActivity.class)); }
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

        tabLive.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tab = 0; applyTabs(); filter(); }
        });
        tabVod.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tab = 1; applyTabs(); filter(); }
        });
        tabFav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { tab = 2; applyTabs(); filter(); }
        });
        View navHome = findViewById(R.id.nav_home);
        View navSettings = findViewById(R.id.nav_settings);
        if (navHome != null) {
            navHome.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { finish(); }
            });
            Ui.focusLift(navHome, 1.0f);
        }
        if (navSettings != null) {
            navSettings.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { startActivity(new Intent(ChannelsActivity.this, SettingsActivity.class)); }
            });
            Ui.focusLift(navSettings, 1.0f);
        }
        Ui.focusLift(tabLive, 1.0f);
        Ui.focusLift(tabVod, 1.0f);
        Ui.focusLift(tabFav, 1.0f);
        if (navSeries != null) {
            navSeries.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { tab = 3; applyTabs(); filter(); }
            });
            Ui.focusLift(navSeries, 1.0f);
        }

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                query = e.toString().trim().toLowerCase(Locale.ROOT);
                filter();
            }
        });

        previewPlayer = new ExoPlayer.Builder(this).build();
        previewPlayer.setVolume(0f);
        previewPlayer.setVideoSurfaceView(previewSurface);

        applyTabs();
        load(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) filter();
        if (previewStarted && previewChannel != null && previewPlayer != null) previewPlayer.play();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (previewPlayer != null) previewPlayer.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        pool.shutdownNow();
        if (previewPlayer != null) {
            previewPlayer.release();
            previewPlayer = null;
        }
    }

    private void applyTabs() {
        TextView[] tabs = {tabLive, tabVod, tabFav, navSeries};
        int[] ids = {0, 1, 2, 3};
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == null) continue;
            boolean on = ids[i] == tab;
            tabs[i].setSelected(on);
            tabs[i].setTextColor(getColor(on ? R.color.accent_ink : R.color.text));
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
        Map<String, String> names = new HashMap<>();
        for (Category c : liveCats) { names.put(c.id, c.name); p.categories.add(c); }
        for (Category c : vodCats) {
            names.put(c.id, c.name);
            p.categories.add(c);
        }
        for (Channel c : client.streams(false)) {
            c.group = names.get(c.groupId);
            if (c.group == null) c.group = "قنوات";
            p.channels.add(c);
        }
        for (Channel c : client.streams(true)) {
            c.group = names.get(c.groupId);
            if (c.group == null) c.group = "أفلام";
            p.channels.add(c);
        }
        // series come from their own panel endpoints, not from the VOD stream list
        seriesError = null;
        try {
            Map<String, String> sNames = new HashMap<>();
            for (Category c : client.seriesCategories()) sNames.put(c.id, c.name);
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
            c.series = looksLikeSeries(c.name);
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
        if (tab == 0) return !c.vod;
        if (tab == 1) return c.vod && !c.series;
        if (tab == 3) return c.series;
        return store.isFavorite(source.id, c.key());
    }

    private static boolean looksLikeSeries(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("مسلسل") || n.contains("season") || n.contains("s01") || n.contains("s02")
                || n.contains("s03") || n.contains("حلقة") || n.contains("episode")
                || n.matches(".*\\bs\\d{1,2}\\s*e\\d{1,3}\\b.*");
    }

    private void buildCats() {
        cats.removeAllViews();
        Set<String> names = new LinkedHashSet<>();
        names.add(getString(R.string.all));
        for (Channel c : all) {
            if (!inTab(c)) continue;
            if (c.group != null && !c.group.trim().isEmpty()) names.add(c.group.trim());
        }
        int i = 0;
        for (final String label : names) {
            boolean selected = (i == 0 && selectedCat == null) || label.equals(selectedCat);
            TextView chip = new TextView(this);
            chip.setText(label);
            chip.setTextSize(13);
            chip.setTextColor(getColor(selected ? R.color.accent_ink : R.color.text));
            chip.setBackgroundResource(R.drawable.sel_chip);
            chip.setSelected(selected);
            chip.setGravity(Gravity.CENTER);
            chip.setFocusable(true);
            chip.setMaxLines(1);
            chip.setEllipsize(android.text.TextUtils.TruncateAt.END);
            chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 38));
            if (i > 0) lp.topMargin = Ui.dp(this, 5);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    selectedCat = label.equals(getString(R.string.all)) ? null : label;
                    buildCats();
                    filter();
                }
            });
            Ui.focusLift(chip, 1.05f);
            cats.addView(chip);
            i++;
        }
    }

    private void filter() {
        shown.clear();
        for (Channel c : all) {
            if (!inTab(c)) continue;
            if (selectedCat != null) {
                String g = c.group == null ? "" : c.group.trim();
                if (!g.equals(selectedCat)) continue;
            }
            if (!query.isEmpty()) {
                String n = c.name == null ? "" : c.name.toLowerCase(Locale.ROOT);
                if (!n.contains(query)) continue;
            }
            shown.add(c);
        }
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
        setPreview(shown.isEmpty() ? null : shown.get(0));
    }

    private void setPreview(final Channel c) {
        if (c == previewChannel) return;
        previewChannel = c;
        if (c == null) {
            previewTitle.setText(getString(R.string.pick_channel));
            previewPlay.setVisibility(View.GONE);
            epgNow.setText("");
            epgNext.setText("");
            if (previewPlayer != null) previewPlayer.stop();
            return;
        }
        previewTitle.setText(c.name);
        previewPlay.setVisibility(View.VISIBLE);
        epgNow.setText("");
        epgNext.setText("");
        previewStarted = false;
        if (previewPlayer != null) previewPlayer.stop();
        if (pendingPreview != null) handler.removeCallbacks(pendingPreview);
        fetchEpg(c);
    }

    /** Nothing plays on its own: the muted preview starts only when the user taps it. */
    private void startPreview(Channel c) {
        if (previewPlayer == null || c == null) return;
        previewStarted = true;
        previewPlay.setVisibility(View.GONE);
        try {
            previewPlayer.setMediaItem(MediaItem.fromUri(c.url));
            previewPlayer.prepare();
            previewPlayer.setPlayWhenReady(true);
        } catch (Exception ignored) { }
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
        if (c.series) {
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
        if (c.vod) {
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

    private class RowAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            View v = convert != null ? convert
                    : LayoutInflater.from(ChannelsActivity.this).inflate(R.layout.item_channel, parent, false);
            final Channel c = shown.get(pos);
            TextView name = v.findViewById(R.id.name);
            TextView group = v.findViewById(R.id.group);
            TextView num = v.findViewById(R.id.num);
            ImageView logo = v.findViewById(R.id.logo);
            View card = v.findViewById(R.id.card);
            name.setText(c.name);
            group.setText(c.group == null ? "" : c.group);
            if (store.showNumbers() && c.num > 0) {
                num.setVisibility(View.VISIBLE);
                num.setText(String.valueOf(c.num));
            } else {
                num.setVisibility(View.GONE);
            }
            ImageLoader.get().load(c.logo, logo, R.drawable.ic_tv);
            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) { play(c); }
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
