package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.LayoutInflater;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

import java.util.Locale;

public final class Ui {
    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** The same number in the digits the rest of the interface uses. */
    /** الإصدار الحقيقي من الحزمة، مش رقم مكتوب في الكود. */
    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "";
        }
    }

    public static String arabic(String s) {
        if (s == null) return "";
        char[] d = "\u0660\u0661\u0662\u0663\u0664\u0665\u0666\u0667\u0668\u0669".toCharArray();
        StringBuilder b = new StringBuilder();
        for (char ch : s.toCharArray()) b.append(ch >= '0' && ch <= '9' ? d[ch - '0'] : ch);
        return b.toString();
    }


    // ---- «دار السينما»: الخطوط والتوقيع البصري ---------------------------------

    /** Noto Naskh Arabic Bold: العناوين المصوّرة بس (اسم الفيلم/المسلسل). */
    public static android.graphics.Typeface display(Context c) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) return c.getResources().getFont(R.font.naskh_bold);
        } catch (Throwable ignored) { }
        return android.graphics.Typeface.create("serif", android.graphics.Typeface.BOLD);
    }

    /** IBM Plex Sans Arabic بوزن 400/500/600/700 — يرجع لخط النظام على الإصدارات الأقدم. */
    public static android.graphics.Typeface plex(Context c, int weight) {
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            try {
                int id = weight >= 700 ? R.font.plex_bold
                        : weight >= 600 ? R.font.plex_semibold
                        : weight >= 500 ? R.font.plex_medium
                        : R.font.plex_regular;
                return c.getResources().getFont(id);
            } catch (Throwable ignored) { }
        }
        android.graphics.Typeface base = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL);
        return weight >= 600 ? android.graphics.Typeface.create(base, android.graphics.Typeface.BOLD) : base;
    }

    /**
     * شريط التيتر: خط ذهبي رفيع فوق سطر البيانات (السنة · المدة · النوع · اللغة).
     * التوقيع البصري بيتكرر تحت كل عنوان في التطبيق.
     */
    public static android.view.View titer(Context c, String meta) {
        android.widget.LinearLayout box = new android.widget.LinearLayout(c);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.view.View line = new android.view.View(c);
        line.setBackgroundColor(c.getResources().getColor(R.color.accent));
        box.addView(line, new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 1))));
        android.widget.TextView text = new android.widget.TextView(c);
        text.setText(meta == null ? "" : meta);
        text.setTextColor(c.getResources().getColor(R.color.secondary));
        text.setTextSize(12);
        text.setTypeface(plex(c, 400));
        text.setPadding(0, dp(c, 8), 0, dp(c, 8));
        box.addView(text);
        return box;
    }

    public static void toast(Context c, String msg) {
        if (msg == null) return;
        Toast.makeText(c, msg, Toast.LENGTH_SHORT).show();
    }

    /** D-pad friendly focus feedback: the card lifts and grows a little. */
    public static void focusLift(final View v, final float scale) {
        v.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View view, boolean has) {
                view.animate().scaleX(has ? scale : 1f).scaleY(has ? scale : 1f)
                        .setDuration(110).start();
            }
        });
    }

    public static String clock(long ms) {
        if (ms < 0) ms = 0;
        long total = ms / 1000;
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long s = total % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    public static AlertDialog.Builder dialog(Context c) {
        AlertDialog.Builder b = new AlertDialog.Builder(c, android.R.style.Theme_Material_Dialog_Alert);
        return b;
    }

    public static void tint(Window w) {
        if (w == null) return;
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    }

    /** First-run responsibility notice; also reachable again from Settings. */
    public static void disclaimer(final Activity a, final Store store, boolean force) {
        if (!force && store.disclaimerAccepted()) return;
        View v = LayoutInflater.from(a).inflate(R.layout.dialog_disclaimer, null);
        final AlertDialog d = dialog(a).setView(v).setCancelable(force).create();
        v.findViewById(R.id.btn_ok).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                store.setDisclaimerAccepted(true);
                d.dismiss();
            }
        });
        d.show();
    }

    public static void confirm(Context c, String msg, String yes, DialogInterface.OnClickListener ok) {
        dialog(c).setMessage(msg)
                .setNegativeButton(R.string.no, null)
                .setPositiveButton(yes, ok)
                .show();
    }
}
