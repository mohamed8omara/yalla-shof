package com.mohamed8omara.shuf;

import java.util.*;
import java.util.Locale;

/** Arabic-aware text matching: strips diacritics and unifies the letter shapes people type. */
public final class Search {

    public static String norm(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0610 && c <= 0x061A) continue;
            if (c >= 0x064B && c <= 0x065F) continue;
            if (c == 0x0670 || c == 0x0640) continue;
            switch (c) {
                case 'أ': case 'إ': case 'آ': case 'ٱ': c = 'ا'; break;
                case 'ى': c = 'ي'; break;
                case 'ة': c = 'ه'; break;
                case 'ؤ': c = 'و'; break;
                case 'ئ': c = 'ي'; break;
                default: break;
            }
            b.append(c);
        }
        return b.toString().toLowerCase(Locale.ROOT).trim();
    }

    public static boolean matches(String haystack, String needleNorm) {
        if (needleNorm == null || needleNorm.isEmpty()) return true;
        return norm(haystack).contains(needleNorm);
    }

    public static final class Index {
        private final List<Channel> all;
        private final String[] titles, groups;
        private final Map<String, Posting> grams = new HashMap<>();

        public Index(List<Channel> channels) {
            all = channels;
            titles = new String[all.size()];
            groups = new String[all.size()];
            for (int i = 0; i < all.size(); i++) {
                if (Thread.currentThread().isInterrupted()) return;
                Channel channel = all.get(i);
                add(titles[i] = norm(channel.name), i);
                add(groups[i] = norm(channel.group), i);
            }
        }

        private void add(String text, int i) {
            for (int pos = 0; pos < text.length(); pos++) {
                for (int len = 1; len <= 3 && pos + len <= text.length(); len++) {
                    String key = text.substring(pos, pos + len);
                    Posting p = grams.get(key);
                    if (p == null) grams.put(key, p = new Posting());
                    p.add(i);
                }
            }
        }

        void run(String query, List<Channel> live, List<Channel> movies, List<Channel> series) {
            String q = norm(query);
            if (q.isEmpty()) return;
            int width = Math.min(3, q.length());
            Posting best = null;
            for (int pos = 0; pos + width <= q.length(); pos++) {
                Posting p = grams.get(q.substring(pos, pos + width));
                if (p == null) return;
                if (best == null || p.size < best.size) best = p;
            }
            for (int at = 0; best != null && at < best.size; at++) {
                if (Thread.currentThread().isInterrupted()) return;
                int i = best.ids[at];
                if (!titles[i].contains(q) && !groups[i].contains(q)) continue;
                Channel c = all.get(i);
                if (c.series) series.add(c);
                else if (c.vod) movies.add(c);
                else live.add(c);
            }
        }
    }

    private static final class Posting {
        int[] ids = new int[4];
        int size;
        void add(int i) {
            if (size > 0 && ids[size - 1] == i) return;
            if (size == ids.length) ids = Arrays.copyOf(ids, size * 2);
            ids[size++] = i;
        }
    }
}
