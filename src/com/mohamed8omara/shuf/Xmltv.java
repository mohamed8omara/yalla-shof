package com.mohamed8omara.shuf;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.zip.GZIPInputStream;

/**
 * XMLTV guide reader: the file an M3U playlist points at with url-tvg / x-tvg-url.
 * Only the channels the playlist actually carries are kept, so a 100 MB guide still fits.
 */
public final class Xmltv {

    /** One programme on one channel. */
    public static class Prog {
        public long start, stop;
        public String title;
    }

    /** A guide that is mostly empty is not worth keeping: this is the floor. */
    public static final int MIN_PROGRAMMES = 20;

    /** The server may hand back a .gz body without saying so; sniff the magic bytes. */
    public static byte[] unzip(byte[] raw) throws IOException {
        if (raw == null || raw.length < 2 || (raw[0] & 0xff) != 0x1f || (raw[1] & 0xff) != 0x8b) return raw;
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(raw))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    /** Parses the guide and returns it per channel id, sorted by start time. */
    public static Map<String, List<Prog>> parse(byte[] xml, Set<String> wanted) throws IOException {
        try {
            return parseInner(xml, wanted);
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new IOException("bad guide: " + e.getMessage());
        }
    }

    private static Map<String, List<Prog>> parseInner(byte[] xml, Set<String> wanted) throws Exception {
        Map<String, List<Prog>> out = new HashMap<>();
        if (xml == null || xml.length == 0) return out;
        XmlPullParser p = Xml.newPullParser();
        p.setInput(new ByteArrayInputStream(xml), null);
        String channel = null, title = null;
        long start = 0, stop = 0;
        boolean inTitle = false;
        int event = p.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                String tag = p.getName();
                if ("programme".equals(tag)) {
                    channel = p.getAttributeValue(null, "channel");
                    start = time(p.getAttributeValue(null, "start"));
                    stop = time(p.getAttributeValue(null, "stop"));
                    title = null;
                } else if ("title".equals(tag)) {
                    inTitle = true;
                }
            } else if (event == XmlPullParser.END_TAG) {
                String tag = p.getName();
                if ("title".equals(tag)) {
                    inTitle = false;
                } else if ("programme".equals(tag)) {
                    if (channel != null && title != null && start > 0
                            && (wanted == null || wanted.contains(channel))) {
                        Prog prog = new Prog();
                        prog.start = start;
                        prog.stop = stop > start ? stop : start + 60L * 60L * 1000L;
                        prog.title = title;
                        List<Prog> list = out.get(channel);
                        if (list == null) {
                            list = new ArrayList<>();
                            out.put(channel, list);
                        }
                        list.add(prog);
                    }
                    channel = null;
                    title = null;
                }
            } else if (event == XmlPullParser.TEXT && inTitle) {
                String text = p.getText();
                if (text != null) {
                    text = text.trim();
                    if (!text.isEmpty()) title = title == null ? text : title + " " + text;
                }
            }
            event = p.next();
        }
        Comparator<Prog> byStart = new Comparator<Prog>() {
            @Override public int compare(Prog a, Prog b) { return Long.compare(a.start, b.start); }
        };
        for (List<Prog> list : out.values()) Collections.sort(list, byStart);
        return out;
    }

    /** "20261219120000 +0200" (the offset is optional and means UTC when absent). */
    public static long time(String value) {
        if (value == null) return 0;
        String v = value.trim();
        if (v.isEmpty()) return 0;
        boolean offset = v.length() > 15;
        try {
            SimpleDateFormat f = new SimpleDateFormat(offset ? "yyyyMMddHHmmss Z" : "yyyyMMddHHmmss", Locale.US);
            if (!offset) f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(v).getTime();
        } catch (Exception e) {
            return 0;
        }
    }

    /** {now, next} titles for a moment in time; either side may be null. */
    public static String[] nowNext(List<Prog> list, long now) {
        if (list == null || list.isEmpty()) return null;
        Prog current = null, next = null;
        for (Prog p : list) {
            if (p.start <= now && p.stop > now) {
                current = p;
            } else if (p.start > now) {
                next = p;
                break;
            }
        }
        if (current == null && next == null) return null;
        return new String[]{current == null ? null : current.title, next == null ? null : next.title};
    }
}
