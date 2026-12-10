package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * Movie / series page: TMDB data when the user has added a key, panel data otherwise.
 * Nothing here plays until the user taps the play button.
 */
public class DetailActivity extends Activity {
    private Store store;
    private String name, url, sourceId, key, streamId, logo;
    private boolean vod, series;
    private Tmdb.Item item;
    private LinearLayout seasons, episodes, similar;
    private TextView seasonsLabel, similarLabel, castLabel, cast, overview, meta, genres, title, hint;
    private int selectedSeason = -1;
    private boolean hasKey;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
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

        findViewById(R.id.btn_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });

        title = (TextView) findViewById(R.id.title);
        meta = (TextView) findViewById(R.id.meta);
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

        ((TextView) findViewById(R.id.kind_badge)).setText(series ? R.string.detail_series : R.string.detail_movie);
        title.setText(name == null ? "" : name);
        overview.setText(R.string.detail_loading);
        if (logo != null && !logo.isEmpty()) {
            ImageLoader.get().load(logo, (ImageView) findViewById(R.id.poster), R.drawable.bg_card);
        }

        findViewById(R.id.play).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { play(); }
        });

        String tmdbKey = store.tmdbKey();
        hasKey = Tmdb.looksValid(tmdbKey);
        if (!hasKey) {
            showPanelOnly();
        } else {
            load(tmdbKey);
        }
    }

    private void showPanelOnly() {
        hint.setVisibility(hasKey ? View.GONE : View.VISIBLE);
        overview.setText(R.string.detail_no_match);
        castLabel.setVisibility(View.GONE);
        cast.setVisibility(View.GONE);
        seasonsLabel.setVisibility(View.GONE);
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
                        if (found == null) { showPanelOnly(); return; }
                        item = found;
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
        if (!item.status.isEmpty()) { if (m.length() > 0) m.append(" · "); m.append(item.status); }
        meta.setText(m.toString());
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
        if (!item.seasons.isEmpty()) {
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
            chip.setText(getString(R.string.season) + " " + s[0]);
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
                        if (eps.isEmpty()) {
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

    private View episodeRow(String[] e) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(10), dp(10), dp(10));
        row.setBackgroundResource(R.drawable.bg_card);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        row.setLayoutParams(lp);

        TextView num = new TextView(this);
        num.setText(e[0]);
        num.setTextColor(getResources().getColor(R.color.accent));
        num.setTextSize(13);
        num.setMinWidth(dp(28));
        row.addView(num);

        TextView nm = new TextView(this);
        nm.setText(e[1] == null || e[1].isEmpty() ? (getString(R.string.episodes) + " " + e[0]) : e[1]);
        nm.setTextColor(getResources().getColor(R.color.text));
        nm.setTextSize(13);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nm.setLayoutParams(nlp);
        row.addView(nm);
        return row;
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
        i.putExtra("vod", vod);
        i.putExtra("source", sourceId);
        i.putExtra("key", key);
        i.putExtra("stream_id", streamId);
        startActivity(i);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
