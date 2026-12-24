package com.mohamed8omara.shuf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads extended M3U / M3U8 playlists (the format published by IPTV panels and public lists). */
public final class M3UParser {
    private static final Pattern ATTR = Pattern.compile("([A-Za-z0-9_-]+)=\"([^\"]*)\"");

    public static List<Channel> parse(String text) {
        List<Channel> out = new ArrayList<>();
        if (text == null) return out;
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        String name = null;
        String logo = null;
        String group = null;
        String tvgId = null;
        String extGrp = null;
        int num = 0;
        boolean pending = false;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#EXTINF")) {
                pending = true;
                logo = attrLoose(line, "tvg-logo");
                if (logo == null || logo.isEmpty()) logo = attrLoose(line, "logo");
                if (logo == null || logo.isEmpty()) logo = attrLoose(line, "tvg-logo-small");
                tvgId = attr(line, "tvg-id");
                String g = attrLoose(line, "group-title");
                group = g;
                String n = afterComma(line);
                if (n == null || n.isEmpty()) n = attr(line, "tvg-name");
                name = n;
                num++;
            } else if (line.startsWith("#EXTGRP:")) {
                extGrp = line.substring("#EXTGRP:".length()).trim();
            } else if (line.startsWith("#")) {
                continue;
            } else {
                Channel c = new Channel();
                c.url = line;
                c.name = (name == null || name.isEmpty()) ? guessName(line) : name;
                c.logo = (logo == null || logo.isEmpty()) ? null : logo;
                c.group = (group == null || group.isEmpty()) ? (extGrp == null ? "" : extGrp) : group;
                c.groupId = c.group;
                c.id = tvgId != null && !tvgId.isEmpty() ? tvgId + "@" + line : line;
                c.tvgId = tvgId != null && !tvgId.isEmpty() ? tvgId : null;
                c.num = num;
                try {
                    String path = new java.net.URI(line).getPath();
                    c.series = path != null && path.startsWith("/series/");
                } catch (java.net.URISyntaxException ignored) { }
                c.episode = c.series;
                c.vod = c.series || looksLikeVod(line);
                out.add(c);
                name = null;
                logo = null;
                tvgId = null;
                group = null;
                extGrp = null;
                pending = false;
            }
        }
        return out;
    }

    /** The guide address a playlist declares: url-tvg="..." or x-tvg-url="..." on the #EXTM3U line. */
    public static String tvgUrl(String text) {
        if (text == null) return null;
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        for (int i = 0; i < lines.length && i < 20; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("#")) break;
            String v = attrLoose(line, "url-tvg");
            if (v == null || v.isEmpty()) v = attrLoose(line, "x-tvg-url");
            if (v != null && !v.isEmpty()) return v.split(",")[0].trim();
        }
        return null;
    }

    static boolean looksLikeVod(String url) {
        String u = url.toLowerCase(Locale.US);
        int q = u.indexOf('?');
        if (q > 0) u = u.substring(0, q);
        return u.endsWith(".mp4") || u.endsWith(".mkv") || u.endsWith(".avi")
                || u.endsWith(".mov") || u.endsWith(".m4v") || u.endsWith(".webm")
                || u.endsWith(".flv") || u.contains("/movie/");
    }

    private static String guessName(String url) {
        int q = url.indexOf('?');
        String u = q > 0 ? url.substring(0, q) : url;
        int slash = u.lastIndexOf('/');
        String last = slash >= 0 ? u.substring(slash + 1) : u;
        int dot = last.lastIndexOf('.');
        if (dot > 0) last = last.substring(0, dot);
        return last.isEmpty() ? url : last;
    }

    private static String attr(String line, String key) {
        Matcher m = ATTR.matcher(line);
        while (m.find()) {
            if (key.equalsIgnoreCase(m.group(1))) return m.group(2).trim();
        }
        return null;
    }

    /** Some lists write the attribute without quotes; accept both forms. */
    private static String attrLoose(String line, String key) {
        String v = attr(line, key);
        if (v != null && !v.isEmpty()) return v;
        Matcher m = Pattern.compile("(?i)" + Pattern.quote(key) + "=([^\\s,\"]+)").matcher(line);
        return m.find() ? m.group(1).trim() : null;
    }

    private static String afterComma(String line) {
        int c = line.lastIndexOf(',');
        if (c < 0 || c >= line.length() - 1) return null;
        return line.substring(c + 1).trim();
    }
}
