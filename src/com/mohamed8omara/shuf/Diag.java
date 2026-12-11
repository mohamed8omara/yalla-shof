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
            List<Channel> series = new ArrayList<>();
            try {
                appendCounts(b, "live", c.categories(false), c.streams(false));
                appendCounts(b, "vod", c.categories(true), c.streams(true));
                List<Category> sc = c.seriesCategories();
                series = c.series();
                appendCounts(b, "series", sc, series);
                for (int i = 0; i < c.seriesSampleKeys.size(); i++) {
                    b.append("  series[").append(i).append("] keys: ").append(c.seriesSampleKeys.get(i)).append("\n");
                }
            } catch (Exception e) {
                b.append("counts: FAILED ").append(msg(e)).append("\n");
                continue;
            }
            if (!series.isEmpty()) {
                String sid = series.get(0).id.startsWith("series:") ? series.get(0).id.substring(7) : series.get(0).id;
                try {
                    List<Channel> eps = c.seriesEpisodes(sid);
                    b.append("get_series_info: shape=")
                            .append(c.lastInfoHasSeasons ? (c.lastInfoHasEpisodes ? "both" : "seasons") : (c.lastInfoHasEpisodes ? "episodes" : "neither"))
                            .append(" episodes=").append(eps.size()).append("\n");
                    java.util.Map<String, Integer> perSeason = new java.util.TreeMap<>();
                    for (Channel e : eps) {
                        String k = e.group != null && e.group.matches("[0-9]{1,4}") ? e.group : "unknown";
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
            return null;
        }
        return out;
    }

    private static void appendCounts(StringBuilder b, String type, List<Category> categories, List<Channel> channels) {
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (Channel channel : channels) {
            String key = channel.groupId;
            Integer n = counts.get(key);
            counts.put(key, n == null ? 1 : n + 1);
        }
        b.append(type).append("_categories: ").append(categories.size()).append("\n");
        b.append(type).append("_items: ").append(channels.size()).append("\n");
        int assigned = 0;
        for (int i = 0; i < categories.size(); i++) {
            Integer n = counts.remove(categories.get(i).id);
            if (n == null) n = 0;
            assigned += n;
            b.append("  category #").append(i + 1).append(": ").append(n).append("\n");
        }
        b.append("  unassigned_items: ").append(channels.size() - assigned).append("\n");
    }

    private static String msg(Exception e) {
        String m = e.getMessage();
        if (m != null && m.matches("HTTP [0-9]{3}|body over 200MB|incomplete or invalid JSON \\([0-9]+ chars\\)|unexpected JSON shape|reply too large for device memory")) return m;
        return "request failed";
    }
}
