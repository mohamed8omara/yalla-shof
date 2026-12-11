package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** One search box over channels, movies and series together, with the results in sections. */
public class SearchActivity extends Activity {

    private Store store;
    private Source source;
    private final java.util.concurrent.ExecutorService work = java.util.concurrent.Executors.newSingleThreadExecutor();
    private Search.Index index;
    private java.util.concurrent.Future<?> pending;
    private EditText box;
    private int generation;
    private Adapter adapter;
    private TextView empty;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        store = Store.get(this);
        String sourceId = getIntent().getStringExtra("source");
        if (sourceId == null) sourceId = store.lastSource();
        source = sourceId == null ? null : store.source(sourceId);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(getResources().getColor(R.color.bg));
        root.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        box = new EditText(this);
        box.setHint(R.string.search_all_hint);
        box.setTextColor(getResources().getColor(R.color.text));
        box.setHintTextColor(getResources().getColor(R.color.text_dim));
        box.setTextSize(14);
        box.setSingleLine(true);
        box.setBackgroundResource(R.drawable.bg_field);
        box.setPadding(dp(14), 0, dp(14), 0);
        box.setLayoutParams(new LinearLayout.LayoutParams(0, dp(46), 1f));
        head.addView(box);
        TextView close = new TextView(this);
        close.setText(R.string.back);
        close.setTextColor(getResources().getColor(R.color.accent));
        close.setTextSize(14);
        close.setPadding(dp(10), dp(6), dp(4), dp(6));
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        head.addView(close);
        root.addView(head);

        empty = new TextView(this);
        empty.setTextColor(getResources().getColor(R.color.text_dim));
        empty.setTextSize(13);
        empty.setPadding(0, dp(18), 0, 0);
        root.addView(empty);

        ListView list = new ListView(this);
        list.setDivider(null);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        lp.topMargin = dp(8);
        list.setLayoutParams(lp);
        root.addView(list);
        adapter = new Adapter();
        list.setAdapter(adapter);
        setContentView(root);

        box.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { query(s.toString()); }
            @Override public void afterTextChanged(Editable s) { }
        });
        empty.setText(R.string.search_indexing);
        work.submit(() -> {
            Store.Playlist p = source == null ? null : PlaylistSession.get(source.id);
            if (p == null && source != null) p = store.loadPlaylist(source.id);
            final Search.Index built = p == null ? null : new Search.Index(p.channels);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                index = built;
                if (built == null) empty.setText(R.string.search_not_loaded);
                else query(box.getText().toString());
            });
        });
    }

    @Override protected void onDestroy() {
        work.shutdownNow();
        super.onDestroy();
    }

    private void query(String q) {
        final Search.Index current = index;
        if (current == null) return;
        final int request = ++generation;
        if (pending != null) pending.cancel(true);
        pending = work.submit(() -> {
            List<Channel> live = new ArrayList<>(), movies = new ArrayList<>(), series = new ArrayList<>();
            current.run(q, live, movies, series);
            List<Object> rows = new ArrayList<>();
            if (!live.isEmpty()) { rows.add(getString(R.string.nav_live)); rows.addAll(live); }
            if (!movies.isEmpty()) { rows.add(getString(R.string.nav_movies)); rows.addAll(movies); }
            if (!series.isEmpty()) { rows.add(getString(R.string.nav_series)); rows.addAll(series); }
            runOnUiThread(() -> {
                if (isDestroyed() || request != generation) return;
                adapter.rows = rows;
                adapter.notifyDataSetChanged();
                empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                empty.setText(Search.norm(q).isEmpty() ? R.string.search_all_hint : R.string.search_all_none);
            });
        });
    }

    private class Adapter extends BaseAdapter {
        private List<Object> rows = new ArrayList<>();

        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int i) { return rows.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override public View getView(int i, View v, ViewGroup p) {
            Object o = rows.get(i);
            if (o instanceof String) {
                TextView h = new TextView(SearchActivity.this);
                h.setText((String) o);
                h.setTextColor(getResources().getColor(R.color.accent));
                h.setTextSize(13);
                h.setPadding(dp(4), dp(14), dp(4), dp(6));
                return h;
            }
            final Channel c = (Channel) o;
            LinearLayout row = new LinearLayout(SearchActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(6);
            row.setLayoutParams(lp);
            TextView name = new TextView(SearchActivity.this);
            name.setText(c.name == null ? "" : c.name);
            name.setTextColor(getResources().getColor(R.color.text));
            name.setTextSize(14);
            row.addView(name);
            TextView g = new TextView(SearchActivity.this);
            g.setText(c.group == null ? "" : c.group);
            g.setTextColor(getResources().getColor(R.color.text_dim));
            g.setTextSize(12);
            row.addView(g);
            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View view) { open(c); }
            });
            return row;
        }
    }

    private void open(Channel c) {
        if (c.series && c.id != null && c.id.startsWith("series:")) {
            Intent d = new Intent(this, DetailActivity.class);
            d.putExtra("name", c.name);
            d.putExtra("vod", true);
            d.putExtra("series", true);
            d.putExtra("series_id", c.id != null && c.id.startsWith("series:") ? c.id.substring(7) : c.id);
            d.putExtra("logo", c.logo);
            d.putExtra("source", source == null ? null : source.id);
            d.putExtra("key", c.key());
            startActivity(d);
            return;
        }
        if (c.vod && !c.episode) {
            Intent d = new Intent(this, DetailActivity.class);
            d.putExtra("url", c.url);
            d.putExtra("name", c.name);
            d.putExtra("vod", true);
            d.putExtra("logo", c.logo);
            d.putExtra("source", source == null ? null : source.id);
            d.putExtra("key", c.key());
            d.putExtra("stream_id", c.id);
            startActivity(d);
            return;
        }
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("url", c.url);
        i.putExtra("name", c.name);
        i.putExtra("vod", false);
        i.putExtra("source", source == null ? null : source.id);
        i.putExtra("key", c.key());
        i.putExtra("stream_id", c.id);
        startActivity(i);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
