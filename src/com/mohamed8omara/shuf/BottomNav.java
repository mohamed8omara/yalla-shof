package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * شريط التنقل السفلي: نفس الخمس تابات ونفس الترتيب في كل الشاشات،
 * بنفس المقاسات والألوان (UiDimensions + ألوان الثيم).
 */
public final class BottomNav {

    public static final int TAB_HOME = 0, TAB_LIVE = 1, TAB_MOVIES = 2, TAB_SERIES = 3, TAB_NONE = -1;

    private BottomNav() { }

    /** يحط الشريط تحت المحتوى ويحجز مساحته عشان آخر صف مايتغطاش. */
    public static void attach(Activity a, int active, String sourceId) {
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) return;
        FrameLayout host = (FrameLayout) content;

        // الشريط بيتشال قبل ما يتحط تاني، والهامش بيتحسب من الأصل مش بيتراكم
        View previous = host.findViewWithTag("bottom_nav_bar");
        if (previous != null) host.removeView(previous);

        View root = host.getChildAt(0);
        if (root != null) {
            Object stored = root.getTag(R.id.nav_base_padding);
            int base;
            if (stored instanceof Integer) {
                base = (Integer) stored;
            } else {
                base = root.getPaddingBottom();
                root.setTag(R.id.nav_base_padding, base);
            }
            root.setPadding(root.getPaddingLeft(), root.getPaddingTop(), root.getPaddingRight(),
                    base + Ui.dp(a, UiDimensions.NAV));
        }
        LinearLayout nav = new LinearLayout(a);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackgroundResource(R.drawable.bg_nav_bar);

        item(a, nav, active == TAB_HOME, R.string.home_nav, R.drawable.ic_home,
                v -> {
                    if (a instanceof HomeActivity) return;
                    Intent home = new Intent(a, HomeActivity.class);
                    home.putExtra(ChannelsActivity.EXTRA_SOURCE, sourceId);
                    a.startActivity(home);
                });
        item(a, nav, active == TAB_LIVE, R.string.home_live_008, R.drawable.ic_tv,
                v -> open(a, sourceId, 0));
        item(a, nav, active == TAB_MOVIES, R.string.home_movies, R.drawable.ic_movie_home,
                v -> open(a, sourceId, 1));
        item(a, nav, active == TAB_SERIES, R.string.home_series, R.drawable.ic_series_home,
                v -> open(a, sourceId, 3));

        nav.setTag("bottom_nav_bar");
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, UiDimensions.NAV), Gravity.BOTTOM);
        host.addView(nav, lp);
    }

    private static void open(Activity a, String sourceId, int tab) {
        Intent i = new Intent(a, ChannelsActivity.class);
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, sourceId);
        i.putExtra(ChannelsActivity.EXTRA_TAB, tab);
        a.startActivity(i);
    }

    private static void item(Activity a, LinearLayout nav, boolean on, int label, int icon,
                             View.OnClickListener click) {
        LinearLayout cell = new LinearLayout(a);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setFocusable(true);
        cell.setContentDescription(a.getString(label));
        ImageView glyph = new ImageView(a);
        glyph.setImageResource(icon);
        glyph.setColorFilter(a.getColor(on ? R.color.accent : R.color.text_dim));
        cell.addView(glyph, new LinearLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22)));
        TextView text = new TextView(a);
        text.setText(label);
        text.setTextSize(10);
        text.setTypeface(Typeface.create("sans-serif", on ? Typeface.BOLD : Typeface.NORMAL));
        text.setTextColor(a.getColor(on ? R.color.accent : R.color.text_dim));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = Ui.dp(a, 3);
        cell.addView(text, tp);
        cell.setOnClickListener(click);
        nav.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
    }
}
