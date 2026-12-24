package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * «حسابي»: the things that belong to the person using the app rather than to a source.
 * The TMDB key lives here in plain sight instead of being buried in the settings list,
 * with what it does, whether it is set, and where to get one.
 */
public class AccountActivity extends Activity {

    private Store store;
    private EditText keyField;
    private TextView keyState;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        store = Store.get(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(getResources().getColor(R.color.bg));
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), dp(24));
        scroll.addView(root, new LinearLayout.LayoutParams(-1, -2));

        // ---- top bar
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(R.string.account);
        title.setTextColor(getResources().getColor(R.color.text));
        title.setTextSize(20);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);
        TextView back = new TextView(this);
        back.setText(R.string.back);
        back.setTextColor(getResources().getColor(R.color.accent));
        back.setTextSize(14);
        back.setPadding(dp(10), dp(6), dp(10), dp(6));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        root.addView(head);

        // ---- TMDB key card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.topMargin = dp(12);
        root.addView(card, cardParams);

        TextView label = new TextView(this);
        label.setText(R.string.account_tmdb);
        label.setTextColor(getResources().getColor(R.color.text));
        label.setTextSize(16);
        label.setTypeface(null, android.graphics.Typeface.BOLD);
        card.addView(label);

        TextView sub = new TextView(this);
        sub.setText(R.string.account_tmdb_sub);
        sub.setTextColor(getResources().getColor(R.color.text_dim));
        sub.setTextSize(12);
        sub.setPadding(0, dp(4), 0, dp(10));
        card.addView(sub);

        keyField = new EditText(this);
        keyField.setHint(R.string.account_tmdb_hint);
        keyField.setText(store.tmdbKey());
        keyField.setTextColor(getResources().getColor(R.color.text));
        keyField.setHintTextColor(getResources().getColor(R.color.text_dim));
        keyField.setTextSize(14);
        keyField.setSingleLine(true);
        keyField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        keyField.setBackgroundResource(R.drawable.bg_card);
        keyField.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.addView(keyField, new LinearLayout.LayoutParams(-1, -2));

        keyState = new TextView(this);
        keyState.setTextSize(12);
        keyState.setPadding(0, dp(8), 0, dp(6));
        card.addView(keyState);
        refreshKeyState();

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(buttons, new LinearLayout.LayoutParams(-1, -2));
        buttons.addView(action(R.string.account_save, R.color.accent, v -> saveKey()));
        buttons.addView(action(R.string.account_clear, R.color.text_dim, v -> clearKey()));
        buttons.addView(action(R.string.account_get_key, R.color.accent, v -> openTmdb()));

        TextView notice = new TextView(this);
        notice.setText(R.string.tmdb_notice);
        notice.setTextColor(getResources().getColor(R.color.text_dim));
        notice.setTextSize(11);
        notice.setPadding(0, dp(12), 0, 0);
        card.addView(notice);

        // ---- about card
        LinearLayout about = new LinearLayout(this);
        about.setOrientation(LinearLayout.VERTICAL);
        about.setBackgroundResource(R.drawable.bg_card);
        about.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout.LayoutParams aboutParams = new LinearLayout.LayoutParams(-1, -2);
        aboutParams.topMargin = dp(12);
        root.addView(about, aboutParams);

        TextView aboutTitle = new TextView(this);
        aboutTitle.setText(R.string.account_about);
        aboutTitle.setTextColor(getResources().getColor(R.color.text));
        aboutTitle.setTextSize(16);
        aboutTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        about.addView(aboutTitle);

        TextView version = new TextView(this);
        version.setText(getString(R.string.account_version, versionName()));
        version.setTextColor(getResources().getColor(R.color.text_dim));
        version.setTextSize(13);
        version.setPadding(0, dp(8), 0, dp(2));
        about.addView(version);

        TextView sources = new TextView(this);
        int n = store.sources() == null ? 0 : store.sources().size();
        sources.setText(getString(R.string.account_sources, n));
        sources.setTextColor(getResources().getColor(R.color.text_dim));
        sources.setTextSize(13);
        sources.setPadding(0, dp(2), 0, dp(2));
        about.addView(sources);

        TextView folder = new TextView(this);
        folder.setText(R.string.account_downloads);
        folder.setTextColor(getResources().getColor(R.color.text_dim));
        folder.setTextSize(13);
        folder.setPadding(0, dp(2), 0, 0);
        about.addView(folder);

        TextView toSettings = new TextView(this);
        toSettings.setText(R.string.settings);
        toSettings.setTextColor(getResources().getColor(R.color.accent));
        toSettings.setTextSize(14);
        toSettings.setTypeface(Ui.plex(this, 500));
        toSettings.setPadding(0, dp(12), 0, 0);
        toSettings.setOnClickListener(v -> startActivity(new Intent(AccountActivity.this, SettingsActivity.class)));
        about.addView(toSettings);

        TextView notice2 = new TextView(this);
        notice2.setText(R.string.account_license);
        notice2.setTextColor(getResources().getColor(R.color.text_dim));
        notice2.setTextSize(11);
        notice2.setPadding(0, dp(10), 0, 0);
        about.addView(notice2);

        setContentView(scroll);
    }

    private void refreshKeyState() {
        boolean has = store.tmdbKey() != null && !store.tmdbKey().trim().isEmpty();
        keyState.setText(has ? R.string.account_tmdb_on : R.string.account_tmdb_none);
        keyState.setTextColor(getResources().getColor(has ? R.color.accent : R.color.text_dim));
    }

    private void saveKey() {
        store.setTmdbKey(keyField.getText().toString());
        refreshKeyState();
        Ui.toast(this, getString(R.string.tmdb_saved));
    }

    private void clearKey() {
        store.setTmdbKey("");
        keyField.setText("");
        refreshKeyState();
        Ui.toast(this, getString(R.string.tmdb_cleared));
    }

    private void openTmdb() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.themoviedb.org/settings/api")));
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.dl_link_bad));
        }
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    private TextView action(int label, int color, View.OnClickListener click) {
        TextView v = new TextView(this);
        v.setText(label);
        v.setTextColor(getResources().getColor(color));
        v.setTextSize(14);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(14), dp(10), dp(14), dp(10));
        v.setOnClickListener(click);
        Ui.focusLift(v, 1.02f);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.setMarginEnd(dp(8));
        v.setLayoutParams(p);
        return v;
    }

    private int dp(float v) { return Ui.dp(this, v); }
}
