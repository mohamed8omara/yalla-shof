package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

/** Home: big cards for live / favourites / VOD, tiles for the rest. */
public class HomeActivity extends Activity {

    private Store store;
    private Source source;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_home);
        store = Store.get(this);
        source = store.source(getIntent().getStringExtra(ChannelsActivity.EXTRA_SOURCE));
        if (source == null) { finish(); return; }

        TextView name = findViewById(R.id.home_source);
        name.setText(source.name);

        findViewById(R.id.nav_home).setSelected(true);
        findViewById(R.id.nav_live).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTab(0); }
        });
        findViewById(R.id.nav_movies).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTab(1); }
        });
        findViewById(R.id.nav_series).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTab(3); }
        });
        findViewById(R.id.nav_fav).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTab(2); }
        });
        findViewById(R.id.nav_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(HomeActivity.this, SettingsActivity.class)); }
        });
        card(R.id.card_live, 0);
        card(R.id.card_movies, 1);
        card(R.id.card_series, 3);
        card(R.id.card_fav, 2);
        tile(R.id.tile_sources);
        tile(R.id.tile_settings);
        tile(R.id.tile_disclaimer);
        tile(R.id.tile_about);

        findViewById(R.id.tile_sources).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(HomeActivity.this, SourcesActivity.class)); }
        });
        findViewById(R.id.tile_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(HomeActivity.this, SettingsActivity.class)); }
        });
        findViewById(R.id.tile_disclaimer).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.disclaimer(HomeActivity.this, store, true); }
        });
        findViewById(R.id.tile_about).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.dialog(HomeActivity.this)
                        .setTitle(R.string.set_about)
                        .setMessage(R.string.about_body)
                        .setPositiveButton(R.string.yes, null)
                        .show();
            }
        });
    }

    private void openTab(int tab) {
        store.setLastSource(source.id);
        Intent i = new Intent(HomeActivity.this, ChannelsActivity.class);
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, source.id);
        i.putExtra(ChannelsActivity.EXTRA_TAB, tab);
        startActivity(i);
    }

    private void card(int id, final int tab) {
        View v = findViewById(id);
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                store.setLastSource(source.id);
                Intent i = new Intent(HomeActivity.this, ChannelsActivity.class);
                i.putExtra(ChannelsActivity.EXTRA_SOURCE, source.id);
                i.putExtra(ChannelsActivity.EXTRA_TAB, tab);
                startActivity(i);
            }
        });
        Ui.focusLift(v, 1.03f);
    }

    private void tile(int id) {
        Ui.focusLift(findViewById(id), 1.05f);
    }
}
