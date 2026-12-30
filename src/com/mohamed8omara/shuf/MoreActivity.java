package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * «المزيد»: التاب الخامس في البار العائم. البحث والتحميلات والمفضلة والإعدادات
 * بقت جوه شاشة واحدة، زي ما البار الجديد بيطلب.
 */
public class MoreActivity extends Activity {

    private Store store;
    private Source source;
    private GestureDetector swipe;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        store = Store.get(this);
        source = store.source(getIntent().getStringExtra(ChannelsActivity.EXTRA_SOURCE));
        if (source == null) { finish(); return; }
        setContentView(build());
        BottomNav.attach(this, BottomNav.TAB_MORE, source.id);
        swipe = BottomNav.swipe(this, BottomNav.TAB_MORE, source.id);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (swipe != null) swipe.onTouchEvent(e);
        return super.dispatchTouchEvent(e);
    }

    private View build() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_home_bg);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(16), dp(10), dp(16), dp(6));
        TextView title = new TextView(this);
        title.setText(R.string.more);
        title.setTextSize(22);
        title.setTypeface(Ui.display(this));
        title.setTextColor(getColor(R.color.text));
        header.addView(title);
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(UiDimensions.HEADER)));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(dp(16), dp(4), dp(16), dp(BottomNav.BAR_H + 30));
        scroll.addView(inner, new LinearLayout.LayoutParams(-1, -2));

        inner.addView(row(R.drawable.ic_search, R.string.search, R.string.search_all_hint,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        Intent i = new Intent(MoreActivity.this, SearchActivity.class);
                        i.putExtra("source", source.id);
                        startActivity(i);
                    }
                }));
        inner.addView(row(R.drawable.ic_download, R.string.downloads, R.string.downloads,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(MoreActivity.this, DownloadsActivity.class));
                    }
                }));
        inner.addView(row(R.drawable.ic_heart_outline, R.string.home_fav, R.string.home_fav_sub,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        store.setLastSource(source.id);
                        Intent i = new Intent(MoreActivity.this, ChannelsActivity.class);
                        i.putExtra(ChannelsActivity.EXTRA_SOURCE, source.id);
                        i.putExtra(ChannelsActivity.EXTRA_TAB, 2);
                        startActivity(i);
                    }
                }));
        inner.addView(row(R.drawable.ic_settings, R.string.settings, R.string.home_settings,
                new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        startActivity(new Intent(MoreActivity.this, SettingsActivity.class));
                    }
                }));
        return root;
    }

    private View row(int icon, int title, int sub, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setFocusable(true);
        card.setOnClickListener(click);
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadius(dp(UiDimensions.RADIUS));
        card.setForeground(new RippleDrawable(ColorStateList.valueOf(getColor(R.color.accent_glow)), null, mask));

        ImageView glyph = new ImageView(this);
        glyph.setImageResource(icon);
        glyph.setColorFilter(getColor(R.color.accent));
        card.addView(glyph, new LinearLayout.LayoutParams(dp(22), dp(22)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1f);
        tp.setMarginStart(dp(12));
        card.addView(texts, tp);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(15);
        t.setTextColor(getColor(R.color.cream));
        t.setTypeface(Ui.plex(this, 600));
        texts.addView(t);
        TextView s = new TextView(this);
        s.setText(sub);
        s.setTextSize(11);
        s.setTextColor(getColor(R.color.text_dim));
        s.setMaxLines(1);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        texts.addView(s);

        ImageView chevron = new ImageView(this);
        chevron.setImageResource(R.drawable.ic_chevron_left);
        chevron.setColorFilter(getColor(R.color.text_dim));
        card.addView(chevron, new LinearLayout.LayoutParams(dp(14), dp(14)));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        Ui.focusLift(card, 1.01f);
        return card;
    }

    private int dp(int v) { return Ui.dp(this, v); }
}
