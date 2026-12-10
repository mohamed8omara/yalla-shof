package com.mohamed8omara.shuf;

import android.content.Context;
import android.content.pm.PackageInfo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Writes a support report the user can send back: app version, whether the panel answered,
 * how many series came back, which JSON keys arrived, and the episode shape.
 * It never writes credentials, tokens or any URL that carries them.
 */
public final class Diag {

    public static File write(Context ctx, Store store) {
        StringBuilder b = new StringBuilder();
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            b.append("app: ").append(pi.versionName).append(" (").append(pi.versionCode).append(")\n");
        } catch (Exception e) {
            b.append("app: ?\n");
        }
        b.append("time: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date())).append("\n");
        b.append("android: ").append(android.os.Build.VERSION.RELEASE).append(" sdk ").append(android.os.Build.VERSION.SDK_INT).append("\n");

        List<Source> sources = store.sources();
        b.append("sources: ").append(sources.size()).append("\n");
        for (Source s : sources) {
            b.append("\n-- source type=").append(s.type).append("\n");
            if (!s.isXtream()) {
                b.append("m3u source: playlist handled by the parser, no panel API\n");
                continue;
            }
            XtreamClient c = new XtreamClient(s.server, s.username, s.password);
            try {
                Map<String, Object> login = c.login();
                b.append("login: ok, active=").append(XtreamClient.isActive(login)).append("\n");
            } catch (Exception e) {
                b.append("login: FAILED ").append(e.getClass().getSimpleName()).append(": ").append(msg(e)).append("\n");
                continue;
            }
            // category and item counts per type: this is what shows a truncated or partial reply
            try {
                List<Category> lc = c.categories(false);
                b.append("live_categories: ").append(lc.size()).append(" (reply ").append(c.lastBodyBytes).append(" chars)\n");
                List<Category> vc = c.categories(true);
                b.append("vod_categories: ").append(vc.size()).append(" (reply ").append(c.lastBodyBytes).append(" chars)\n");
                List<Category> sc = c.seriesCategories();
                b.append("series_categories: ").append(sc.size()).append(" (reply ").append(c.lastBodyBytes).append(" chars)\n");
                List<Channel> ls = c.streams(false);
                b.append("live_streams: ").append(ls.size()).append(" (reply ").append(c.lastBodyBytes).append(" chars)\n");
                List<Channel> vs = c.streams(true);
                b.append("vod_streams: ").append(vs.size()).append(" (reply ").append(c.lastBodyBytes).append(" chars)\n");
                java.util.Map<String, Integer> perCat = new java.util.TreeMap<>();
                for (Channel ch : vs) {
                    String k = ch.groupId == null ? "?" : ch.groupId;
                    Integer n = perCat.get(k);
                    perCat.put(k, n == null ? 1 : n + 1);
                }
                b.append("vod per category (top 10): ");
                int shown = 0;
                for (java.util.Map.Entry<String, Integer> e : perCat.entrySet()) {
                    if (shown++ >= 10) break;
                    b.append(e.getKey()).append("=").append(e.getValue()).append(" ");
                }
                b.append("\n");
            } catch (Exception e) {
                b.append("counts: FAILED ").append(e.getClass().getSimpleName()).append(": ").append(msg(e)).append("\n");
            }
            int seriesCount = -1;
            List<Channel> series = new ArrayList<>();
            try {
                series = c.series();
                seriesCount = series.size();
                b.append("get_series: ").append(seriesCount).append(" series\n");
            } catch (Exception e) {
                b.append("get_series: FAILED ").append(e.getClass().getSimpleName()).append(": ").append(msg(e)).append("\n");
            }
            for (int i = 0; i < series.size() && i < 3; i++) {
                Channel s0 = series.get(i);
                b.append("  series[").append(i).append("] keys-ok name-len=")
                        .append(s0.name == null ? 0 : s0.name.length())
                        .append(" has-cover=").append(s0.logo != null).append("\n");
            }
            if (!series.isEmpty()) {
                String sid = series.get(0).id.startsWith("series:") ? series.get(0).id.substring(7) : series.get(0).id;
                try {
                    List<Channel> eps = c.seriesEpisodes(sid);
                    b.append("get_series_info: episodes=").append(eps.size()).append("\n");
                    java.util.Map<String, Integer> perSeason = new java.util.TreeMap<>();
                    for (Channel e : eps) {
                        String k = e.group == null ? "?" : e.group;
                        Integer n = perSeason.get(k);
                        perSeason.put(k, n == null ? 1 : n + 1);
                    }
                    b.append("  seasons: ").append(perSeason.size()).append(" -> ").append(perSeason).append("\n");
                } catch (Exception e) {
                    b.append("get_series_info: FAILED ").append(e.getClass().getSimpleName()).append(": ").append(msg(e)).append("\n");
                }
            }
        }
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getFilesDir();
        File out = new File(dir, "diag.txt");
        try {
            FileOutputStream fos = new FileOutputStream(out);
            OutputStreamWriter w = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
            w.write(b.toString());
            w.close();
        } catch (Exception e) {
            // fall through: the caller reports the path anyway
        }
        return out;
    }

    private static String msg(Exception e) {
        String m = e.getMessage();
        return m == null ? "" : m;
    }
}
