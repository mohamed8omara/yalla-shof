package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The card that shows while an update downloads: a dim screen, one rounded card in the middle,
 * a circular ring with the percentage inside it and one line under it. It follows يلا نشوف's own
 * colours — red for the mark, gold for the ring — not صَلِّ's green.
 *
 * The card appears the moment the transfer starts, follows the bytes as they arrive, and when the
 * ring closes the line turns gold, says the file is ready, and the installer opens.
 */
final class UpdateCard {

    private static final int CARD_W = 320;      // dp
    private static final int RADIUS = 28;       // dp, card corners
    private static final int RING = 176;        // dp, ring diameter
    private static final int RING_STROKE = 12;  // dp

    private final Dialog dialog;
    private final Ring ring;
    private final TextView caption;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private UpdateCard(Activity act, String version) {
        Context c = act;
        dialog = new Dialog(act);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.dimAmount = 0.82f;              // the screen behind the card goes dark
            w.setAttributes(lp);
        }
        dialog.setCancelable(false);

        FrameLayout scrim = new FrameLayout(act);
        scrim.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scrim.setBackgroundColor(Color.parseColor("#E6000000"));

        LinearLayout card = new LinearLayout(act);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#141A22"));
        bg.setCornerRadius(dp(c, RADIUS));
        bg.setStroke(Math.max(1, (int) dp(c, 1)), Color.parseColor("#66F0B429"));
        card.setBackground(bg);
        int pad = (int) dp(c, 22);
        card.setPadding(pad, pad, pad, pad);

        FrameLayout.LayoutParams cardParams = new FrameLayout.LayoutParams(
                (int) dp(c, CARD_W), ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.gravity = Gravity.CENTER;
        scrim.addView(card, cardParams);

        // ---- top row: the mark in a red circle, then the title and the new version
        LinearLayout top = new LinearLayout(act);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.addView(top, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout badge = new FrameLayout(act);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(Color.parseColor("#FF4D4F"));
        badge.setBackground(circle);
        badge.addView(new DownloadGlyph(act), new FrameLayout.LayoutParams(
                (int) dp(c, 22), (int) dp(c, 22), Gravity.CENTER));
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                (int) dp(c, 44), (int) dp(c, 44));
        badgeParams.setMarginEnd((int) dp(c, 12));
        top.addView(badge, badgeParams);

        LinearLayout words = new LinearLayout(act);
        words.setOrientation(LinearLayout.VERTICAL);
        top.addView(words, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(act);
        title.setText(Update.t("تحديث يلا نشوف", "Yalla Nshof update"));
        title.setTextColor(Color.parseColor("#F5F7FA"));
        title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        words.addView(title);

        TextView ver = new TextView(act);
        ver.setText(version == null || version.isEmpty() ? "" : version);
        ver.setTextColor(Color.parseColor("#94A3B3"));
        ver.setTextSize(14);
        ver.setPadding(0, (int) dp(c, 2), 0, 0);
        words.addView(ver);

        // ---- the ring with the percentage inside it
        ring = new Ring(act);
        LinearLayout.LayoutParams ringParams = new LinearLayout.LayoutParams(
                (int) dp(c, RING), (int) dp(c, RING));
        ringParams.topMargin = (int) dp(c, 20);
        ringParams.bottomMargin = (int) dp(c, 16);
        card.addView(ring, ringParams);

        // ---- one line under the ring
        caption = new TextView(act);
        caption.setText(Update.t("بيتنزّل التحديث…", "Downloading the update…"));
        caption.setTextColor(Color.parseColor("#94A3B3"));
        caption.setTextSize(14);
        caption.setGravity(Gravity.CENTER);
        card.addView(caption);

        dialog.setContentView(scrim);
        Window dw = dialog.getWindow();
        if (dw != null) dw.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT);
    }

    /** Opens the card and returns the handle the download thread talks to. */
    static UpdateCard show(Activity act, String version) {
        UpdateCard card = new UpdateCard(act, version);
        try {
            card.dialog.show();
        } catch (Exception ignored) {
        }
        return card;
    }

    void setProgress(final int pct) {
        ui.post(() -> ring.setProgress(pct));
    }

    /** The ring closed: the line turns gold and says the file is ready for the installer. */
    void done() {
        ui.post(() -> {
            ring.setProgress(100);
            caption.setText(Update.t("خلص التحميل، جاهز للتثبيت", "Download finished, ready to install"));
            caption.setTextColor(Color.parseColor("#F0B429"));
        });
    }

    /** The transfer stopped before the end: say so on the card itself. */
    void failed() {
        ui.post(() -> {
            caption.setText(Update.t("التنزيل ما كملش", "The download did not finish"));
            caption.setTextColor(Color.parseColor("#FF4D4F"));
        });
    }

    void dismiss() {
        ui.post(() -> {
            try {
                dialog.dismiss();
            } catch (Exception ignored) {
            }
        });
    }

    /** Lets the gold line sit for a moment before the installer takes over. */
    void dismissAfter(final long millis) {
        ui.postDelayed(this::dismiss, millis);
    }

    private static float dp(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    /** The ring: a dim track, a gold arc that grows with the download, and a dot at its head. */
    private static final class Ring extends View {
        private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();
        private int pct;

        Ring(Context c) {
            super(c);
            float stroke = dp(c, RING_STROKE);
            track.setStyle(Paint.Style.STROKE);
            track.setStrokeWidth(stroke);
            track.setStrokeCap(Paint.Cap.ROUND);
            track.setColor(Color.parseColor("#2A3340"));
            arc.setStyle(Paint.Style.STROKE);
            arc.setStrokeWidth(stroke);
            arc.setStrokeCap(Paint.Cap.ROUND);
            arc.setColor(Color.parseColor("#F0B429"));
            head.setStyle(Paint.Style.FILL);
            head.setColor(Color.WHITE);
            label.setTextAlign(Paint.Align.CENTER);
            label.setFakeBoldText(true);
        }

        void setProgress(int p) {
            pct = Math.max(0, Math.min(100, p));
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float size = Math.min(getWidth(), getHeight());
            float stroke = dp(getContext(), RING_STROKE);
            float inset = stroke / 2f + dp(getContext(), 4);
            box.set((getWidth() - size) / 2f + inset, (getHeight() - size) / 2f + inset,
                    (getWidth() + size) / 2f - inset, (getHeight() + size) / 2f - inset);
            canvas.drawArc(box, 0, 360, false, track);
            if (pct > 0) {
                float sweep = 360f * pct / 100f;
                canvas.drawArc(box, -90, sweep, false, arc);
                // the small white dot riding the head of the arc, like a clock hand's tip
                double angle = Math.toRadians(-90 + sweep);
                float cx = box.centerX() + (float) (Math.cos(angle) * box.width() / 2f);
                float cy = box.centerY() + (float) (Math.sin(angle) * box.height() / 2f);
                canvas.drawCircle(cx, cy, dp(getContext(), 4.5f), head);
            }
            boolean full = pct >= 100;
            label.setColor(Color.parseColor(full ? "#F0B429" : "#F5F7FA"));
            label.setTextSize(dp(getContext(), full ? 30 : 28));
            String text = pct + "%";
            Paint.FontMetrics fm = label.getFontMetrics();
            float baseline = getHeight() / 2f - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(text, getWidth() / 2f, baseline, label);
        }
    }

    /** A download arrow, drawn rather than shipped as another asset. */
    private static final class DownloadGlyph extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        DownloadGlyph(Context c) {
            super(c);
            p.setColor(Color.WHITE);
            p.setStrokeWidth(dp(c, 2.2f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStyle(Paint.Style.STROKE);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            float cx = w / 2f;
            float top = h * 0.16f, bottom = h * 0.66f;
            canvas.drawLine(cx, top, cx, bottom, p);
            canvas.drawLine(cx - w * 0.20f, bottom - h * 0.18f, cx, bottom, p);
            canvas.drawLine(cx + w * 0.20f, bottom - h * 0.18f, cx, bottom, p);
            canvas.drawLine(w * 0.24f, h * 0.82f, w * 0.76f, h * 0.82f, p);
        }
    }
}
