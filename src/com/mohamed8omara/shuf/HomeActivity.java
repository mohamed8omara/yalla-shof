package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class HomeActivity extends Activity {
    private Store store;
    private Source source;
    private TextView expiry;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_home);
        store = Store.get(this);
        source = store.source(getIntent().getStringExtra(ChannelsActivity.EXTRA_SOURCE));
        if (source == null) { finish(); return; }
        LinearLayout content = findViewById(R.id.home_content);
        LinearLayout tools = row();
        LinearLayout.LayoutParams toolsParams = new LinearLayout.LayoutParams(-1, dp(44));
        content.addView(tools, toolsParams);
        tools.addView(iconButton(R.drawable.ic_search, R.string.search, v -> {
            Intent i = new Intent(this, SearchActivity.class);
            i.putExtra("source", source.id);
            startActivity(i);
        }), new LinearLayout.LayoutParams(dp(44), -1));
        tools.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        tools.addView(iconButton(R.drawable.ic_back, R.string.back, v -> finish()), new LinearLayout.LayoutParams(dp(44), -1));
        ImageView brand = symbol(R.drawable.ic_logo, R.color.accent);
        content.addView(brand, new LinearLayout.LayoutParams(dp(44), dp(36)));
        TextView title = text(R.string.app_name, 26, R.color.text);
        title.setTypeface(null, Typeface.BOLD);
        content.addView(title);
        TextView plan = text(0, 14, R.color.text_dim);
        String label = source.name == null ? "" : source.name.trim();
        if (!label.isEmpty() && !label.equals(source.username) && !label.equals(source.password) && !label.contains("://")) {
            plan.setText(label);
            plan.setMaxLines(2);
            content.addView(plan);
        }
        expiry = text(0, 12, R.color.text_dim);
        content.addView(expiry);
        refreshExpiry();
        addContinueRow(content);
        addCard(content, R.string.home_live_008, R.drawable.ic_tv, 0);
        addCard(content, R.string.home_movies, R.drawable.ic_movie_home, 1);
        addCard(content, R.string.home_series, R.drawable.ic_series_home, 3);
        addDownloadCard(content);
        LinearLayout first = row(), second = row();
        addActions(content, first, R.string.settings, R.drawable.ic_settings, v -> startActivity(new Intent(this, SettingsActivity.class)),
                R.string.home_reload_008, R.drawable.ic_refresh, v -> open(0, true));
        addActions(content, second, R.string.home_fav, R.drawable.ic_star_outline, v -> openFavorites(),
                R.string.home_exit_008, R.drawable.ic_exit_home, v -> finishAffinity());
        checkSource();
    }

    @Override protected void onResume() { super.onResume(); if (expiry != null) refreshExpiry(); }

    /**
     * Straight into the saved list: films, series and channels together, which is the tab that
     * reads the favourite store for every kind of item. (The old version opened the films tab on
     * a favourite category, so it showed an empty list unless the user had saved films.)
     */
    private void openFavorites() {
        store.setLastSource(source.id);
        open(2, false);
    }

    /** Opens the source list on purpose, so the last source is not opened again for the user. */
    private void changeSource() {
        Intent i = new Intent(this, SourcesActivity.class);
        i.putExtra(SourcesActivity.EXTRA_PICK, true);
        startActivity(i);
        finish();
    }

    /**
     * One quick call to the panel so a source that stopped working says so here, with a way out,
     * instead of leaving the user on a home screen that opens into empty lists.
     */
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

    private void refreshExpiry() {
        long seconds = source.isXtream() ? store.accountExpiry(source.id) : 0;
        expiry.setVisibility(seconds > 0 ? View.VISIBLE : View.GONE);
        if (seconds > 0) {
            DateFormat formatter = DateFormat.getDateInstance(DateFormat.MEDIUM, new Locale("ar", "EG"));
            expiry.setText(getString(R.string.home_expiry_008, formatter.format(new Date(seconds * 1000L))));
        }
    }

    private void open(int tab, boolean reload) {
        store.setLastSource(source.id);
        Intent i = new Intent(this, ChannelsActivity.class);
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, source.id);
        i.putExtra(ChannelsActivity.EXTRA_TAB, tab);
        i.putExtra(ChannelsActivity.EXTRA_RELOAD, reload);
        startActivity(i);
    }

    /**
     * The last thing watched that was left halfway: poster, title, how far in, and one tap back
     * into the player at that second. Nothing is shown when there is no such item.
     */
    private void addContinueRow(LinearLayout parent) {
        if (source == null) return;
        String key = store.lastWatchKey(source.id);
        if (key == null) return;
        long position = store.watchingPosition(source.id, key);
        if (position <= 0) return;
        Channel found = null;
        for (Channel c : store.watchingEpisodes(source.id)) if (key.equals(c.key())) { found = c; break; }
        if (found == null) {
            Store.Playlist playlist = store.loadPlaylist(source.id);
            if (playlist != null) for (Channel c : playlist.channels) if (key.equals(c.key())) { found = c; break; }
        }
        if (found == null || found.url == null) return;
        final Channel item = found;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_home_card);
        card.setPadding(dp(8), dp(8), dp(8), dp(8));
        card.setFocusable(true);

        ImageView poster = new ImageView(this);
        poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(poster, new LinearLayout.LayoutParams(dp(56), dp(80)));
        if (item.logo != null && !item.logo.isEmpty()) ImageLoader.get().load(item.logo, poster, R.drawable.bg_card);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams labelsParams = new LinearLayout.LayoutParams(0, -2, 1f);
        labelsParams.setMarginStart(dp(10));
        card.addView(labels, labelsParams);
        TextView title = text(0, 15, R.color.text);
        title.setText(getString(R.string.home_continue) + " · " + (item.name == null ? "" : item.name));
        title.setTypeface(null, Typeface.BOLD);
        title.setMaxLines(2);
        labels.addView(title);
        TextView where = text(0, 12, R.color.accent);
        where.setText(getString(R.string.home_continue_at, clock(position)));
        labels.addView(where);

        card.setOnClickListener(v -> {
            Intent i = new Intent(this, PlayerActivity.class);
            i.putExtra("url", item.url);
            i.putExtra("name", item.name);
            i.putExtra("logo", item.logo);
            i.putExtra("vod", true);
            i.putExtra("source", source.id);
            i.putExtra("key", item.key());
            i.putExtra("episode", item.episode);
            startActivity(i);
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(96));
        p.topMargin = dp(8);
        parent.addView(card, p);
    }

    private String clock(long seconds) {
        long s = Math.max(0, seconds);
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    /** The downloads screen, with how many are running, so it is not hidden in Settings. */
    private void addDownloadCard(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.bg_home_card);
        card.setFocusable(true);
        card.addView(symbol(R.drawable.ic_download, R.color.accent), new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView title = text(R.string.downloads, 18, R.color.text);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-2, -2);
        textParams.topMargin = dp(3);
        card.addView(title, textParams);
        int running = 0;
        for (Downloader.Job j : Downloader.get(this).jobs())
            if (j.state == Downloader.RUNNING || j.state == Downloader.QUEUED || j.state == Downloader.PAUSED) running++;
        if (running > 0) {
            TextView badge = text(0, 12, R.color.accent);
            badge.setText(getString(R.string.dl_running_n, running));
            card.addView(badge);
        }
        card.setOnClickListener(v -> startActivity(new Intent(this, DownloadsActivity.class)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(82));
        p.topMargin = dp(8);
        parent.addView(card, p);
    }

    private void addCard(LinearLayout parent, int label, int icon, int type) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setBackgroundResource(R.drawable.bg_home_card);
        card.setFocusable(true);
        card.setContentDescription(getString(label));
        card.addView(symbol(icon, R.color.accent), new LinearLayout.LayoutParams(dp(30), dp(30)));
        TextView title = text(label, 18, R.color.text);
        title.setTypeface(null, Typeface.BOLD);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(-2, -2);
        textParams.topMargin = dp(3);
        card.addView(title, textParams);
        card.setOnClickListener(v -> open(type, false));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(82));
        p.topMargin = dp(8);
        parent.addView(card, p);
    }

    private void addActions(LinearLayout parent, LinearLayout row, int first, int firstIcon, View.OnClickListener a,
                            int second, int secondIcon, View.OnClickListener b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(48));
        p.topMargin = dp(8);
        parent.addView(row, p);
        row.addView(action(first, firstIcon, a), new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout.LayoutParams last = new LinearLayout.LayoutParams(0, -1, 1);
        last.setMarginStart(dp(8));
        row.addView(action(second, secondIcon, b), last);
    }

    private View action(int label, int icon, View.OnClickListener listener) {
        LinearLayout action = row();
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(5), 0, dp(5), 0);
        action.setBackgroundResource(R.drawable.bg_home_action);
        action.setFocusable(true);
        action.setContentDescription(getString(label));
        action.setOnClickListener(listener);
        action.addView(symbol(icon, R.color.accent), new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView text = text(label, 13, R.color.text);
        text.setMaxLines(2);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMarginStart(dp(5));
        action.addView(text, p);
        return action;
    }

    private View iconButton(int icon, int label, View.OnClickListener listener) {
        android.widget.ImageButton v = new android.widget.ImageButton(this);
        v.setImageResource(icon);
        v.setColorFilter(getColor(R.color.text_dim));
        v.setBackgroundResource(R.drawable.bg_home_action);
        v.setPadding(dp(12), dp(12), dp(12), dp(12));
        v.setContentDescription(getString(label));
        v.setOnClickListener(listener);
        return v;
    }

    private ImageView symbol(int icon, int color) {
        ImageView v = new ImageView(this);
        v.setImageResource(icon);
        v.setColorFilter(getColor(color));
        v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return v;
    }

    private TextView text(int label, int size, int color) {
        TextView v = new TextView(this);
        if (label != 0) v.setText(label);
        v.setGravity(Gravity.CENTER);
        v.setTextColor(getColor(color));
        v.setTextSize(size);
        return v;
    }
    private LinearLayout row() { LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); return row; }
    private int dp(int v) { return Ui.dp(this, v); }
}
