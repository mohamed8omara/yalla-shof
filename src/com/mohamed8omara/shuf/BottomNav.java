package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

/**
 * شريط التنقل العائم: خمس تابات في بار مدوّر شفاف شوية بيطفو فوق المحتوى،
 * والتاب النشط جوه دايرة بيضا طالعة لفوق والأيقونة بلون الأكسنت والاسم تحتها.
 * الشريط نفسه في كل الشاشات، والسحب بين الأقسام بيتعمل من هنا كمان.
 */
public final class BottomNav {

    public static final int TAB_HOME = 0, TAB_LIVE = 1, TAB_MOVIES = 2, TAB_SERIES = 3, TAB_MORE = 4,
            TAB_NONE = -1;

    /** ارتفاع البار العائم نفسه (من غير الدايرة الطالعة). */
    public static final int BAR_H = 62;
    private static final int SIDE_MARGIN = 12;
    private static final int BOTTOM_MARGIN = 12;
    private static final int CIRCLE = 46;
    private static final int CIRCLE_LIFT = 14;

    private BottomNav() { }

    /** يحط الشريط العائم فوق المحتوى. المحتوى بيفضل ماشي تحته والبار شفاف شوية. */
    public static void attach(Activity a, int active, String sourceId) {
        View content = a.findViewById(android.R.id.content);
        if (!(content instanceof FrameLayout)) return;
        FrameLayout host = (FrameLayout) content;
        host.setClipChildren(false);

        View previous = host.findViewWithTag("bottom_nav_bar");
        if (previous != null) host.removeView(previous);

        // الشريط عائم فوق المحتوى: مفيش مساحة محجوزة، بس آخر عنصر لازم يوصله السكرول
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
            root.setPadding(root.getPaddingLeft(), root.getPaddingTop(), root.getPaddingRight(), base);
        }
        reserveListSpace(a);

        LinearLayout nav = new LinearLayout(a);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        nav.setGravity(Gravity.CENTER_VERTICAL);
        nav.setBackground(barBackground(a));
        nav.setClipChildren(false);
        nav.setClipToPadding(false);
        if (Build.VERSION.SDK_INT >= 21) nav.setElevation(Ui.dp(a, 10));

        item(a, nav, active, R.string.home_nav, R.drawable.ic_home, sourceId, TAB_HOME);
        item(a, nav, active, R.string.home_live_008, R.drawable.ic_tv, sourceId, TAB_LIVE);
        item(a, nav, active, R.string.home_movies, R.drawable.ic_movie_home, sourceId, TAB_MOVIES);
        item(a, nav, active, R.string.home_series, R.drawable.ic_series_home, sourceId, TAB_SERIES);
        item(a, nav, active, R.string.more, R.drawable.ic_more, sourceId, TAB_MORE);

        nav.setTag("bottom_nav_bar");
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, Ui.dp(a, BAR_H), Gravity.BOTTOM);
        lp.setMargins(Ui.dp(a, SIDE_MARGIN), 0, Ui.dp(a, SIDE_MARGIN), Ui.dp(a, BOTTOM_MARGIN));
        host.addView(nav, lp);
    }

    /** القايمة لازم تفضل قادرة توصل لآخر صف فوق البار العائم. */
    private static void reserveListSpace(Activity a) {
        View v = a.findViewById(R.id.channels);
        if (v instanceof ListView) {
            ListView list = (ListView) v;
            if (list.getTag(R.id.nav_base_padding) == null) {
                list.setTag(R.id.nav_base_padding, list.getPaddingBottom());
                list.setClipToPadding(false);
                list.setPadding(list.getPaddingLeft(), list.getPaddingTop(), list.getPaddingRight(),
                        Ui.dp(a, BAR_H + BOTTOM_MARGIN + 16));
            }
        }
    }

    /** البار: زوايا مدورة كبيرة، سطح التطبيق بشفافية خفيفة، وخط رفيع حواليه. */
    private static GradientDrawable barBackground(Activity a) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(Ui.dp(a, BAR_H / 2f));
        d.setColor(withAlpha(a.getColor(R.color.surface), 0xF2));
        d.setStroke(Math.max(1, Ui.dp(a, 1)), withAlpha(a.getColor(R.color.stroke), 0xFF));
        return d;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static void item(Activity a, LinearLayout nav, int activeTab, int label, int icon,
                             final String sourceId, final int tab) {
        final boolean on = tab == activeTab;
        FrameLayout cell = new FrameLayout(a);
        cell.setFocusable(true);
        cell.setClickable(true);
        cell.setContentDescription(a.getString(label));
        // فييدباك على كل لمسة
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setCornerRadius(Ui.dp(a, BAR_H / 2f));
        cell.setForeground(new RippleDrawable(
                ColorStateList.valueOf(a.getColor(R.color.accent_glow)), null, mask));
        if (Build.VERSION.SDK_INT >= 21) cell.setClipChildren(false);

        // الدايرة البيضا للتاب النشط: طالعة لفوق من حافة البار
        FrameLayout circle = new FrameLayout(a);
        GradientDrawable disc = new GradientDrawable();
        disc.setShape(GradientDrawable.OVAL);
        disc.setColor(a.getColor(R.color.cream));
        circle.setBackground(disc);
        if (Build.VERSION.SDK_INT >= 21) {
            circle.setElevation(Ui.dp(a, 8));
            circle.setTranslationY(-Ui.dp(a, CIRCLE_LIFT));
        }
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Ui.dp(a, CIRCLE), Ui.dp(a, CIRCLE),
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        cell.addView(circle, cp);

        ImageView glyph = new ImageView(a);
        glyph.setImageResource(icon);
        glyph.setScaleType(ImageView.ScaleType.FIT_CENTER);
        glyph.setColorFilter(a.getColor(on ? R.color.accent : R.color.text_dim));
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(Ui.dp(a, 22), Ui.dp(a, 22),
                Gravity.CENTER);
        circle.addView(glyph, gp);

        TextView text = new TextView(a);
        text.setText(label);
        text.setTextSize(10);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(1);
        text.setTypeface(Typeface.create("sans-serif", on ? Typeface.BOLD : Typeface.NORMAL));
        text.setTextColor(a.getColor(on ? R.color.accent : R.color.text_dim));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1, -2,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        tp.bottomMargin = Ui.dp(a, 8);
        cell.addView(text, tp);

        cell.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (on) return;
                go(a, tab, sourceId, 0);
            }
        });
        nav.addView(cell, new LinearLayout.LayoutParams(0, -1, 1f));
    }

    /** فتح تاب من البار أو من السحب. */
    public static void go(Activity a, int tab, String sourceId, int direction) {
        Intent i;
        if (tab == TAB_HOME) {
            i = new Intent(a, HomeActivity.class);
        } else if (tab == TAB_MORE) {
            i = new Intent(a, MoreActivity.class);
        } else {
            i = new Intent(a, ChannelsActivity.class);
            i.putExtra(ChannelsActivity.EXTRA_TAB, tab == TAB_LIVE ? 0 : tab == TAB_MOVIES ? 1
                    : tab == TAB_SERIES ? 3 : 2);
        }
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, sourceId);
        a.startActivity(i);
        if (direction < 0) {
            a.overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        } else if (direction > 0) {
            a.overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        } else {
            a.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
    }

    /** سحب بين الأقسام: يمين/شمال ينقلك للتاب اللي جنبه. */
    public static GestureDetector swipe(final Activity a, final int active, final String sourceId) {
        return new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent e) { return false; }

            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) < Ui.dp(a, 60) || Math.abs(dx) < Math.abs(dy) * 1.5f) return false;
                int order = active;
                // الشاشات اللي مش من الخمسة (زي المفضلة) مالهاش سحب
                if (order < TAB_HOME || order > TAB_MORE) return false;
                int next = dx < 0 ? order + 1 : order - 1;
                if (next < TAB_HOME || next > TAB_MORE) return false;
                go(a, next, sourceId, dx < 0 ? 1 : -1);
                return true;
            }
        });
    }
}
