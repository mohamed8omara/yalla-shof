package com.mohamed8omara.shuf;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Small TMDB client: search, details, seasons and episodes. The key comes from the user at runtime. */
public final class Tmdb {
    public static final String IMG = "https://image.tmdb.org/t/p/w342";
    public static final String IMG_BIG = "https://image.tmdb.org/t/p/w780";
    private static final String API = "https://api.themoviedb.org/3";

    public static class Item {
        public String id = "";
        public String title;
        public String poster;
        public String backdrop;
        public String overview;
        public String year = "";
        public String rating = "";
        public String status = "";
        public String kind = "movie";
        public String cast = "";
        public String genres = "";
        public final List<String[]> seasons = new ArrayList<>();  // {number, name, episodes}
        public final List<Item> similar = new ArrayList<>();
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s == null ? "" : s, "UTF-8"); } catch (UnsupportedEncodingException e) { return ""; }
    }

    private static String get(String key, String path) throws Exception {
        String sep = path.contains("?") ? "&" : "?";
        String url = API + path + sep + "language=ar";
        if (key.length() > 60) return Http.getAuth(url, key);
        return Http.get(url + "&api_key=" + enc(key), null);
    }

    public static boolean looksValid(String key) {
        if (key == null) return false;
        String k = key.trim();
        return k.length() >= 20;
    }

    /** Best match for a channel/movie name, or null when nothing matches or the key fails. */
    public static Item find(String key, String name) {
        try {
            String json = get(key, "/search/multi?query=" + enc(clean(name)));
            Map<String, Object> root = Json.asObject(Json.parse(json));
            List<Object> results = Json.asArray(root.get("results"));
            if (results == null || results.isEmpty()) return null;
            for (Object r : results) {
                Map<String, Object> m = Json.asObject(r);
                String media = Json.str(m, "media_type");
                if (!"movie".equals(media) && !"tv".equals(media)) continue;
                Item it = new Item();
                it.kind = media;
                it.title = "tv".equals(media) ? Json.str(m, "name") : Json.str(m, "title");
                String date = "tv".equals(media) ? Json.str(m, "first_air_date") : Json.str(m, "release_date");
                it.year = date != null && date.length() >= 4 ? date.substring(0, 4) : "";
                it.overview = Json.str(m, "overview");
                String p = Json.str(m, "poster_path");
                String b = Json.str(m, "backdrop_path");
                it.poster = p == null ? null : IMG + p;
                it.backdrop = b == null ? null : IMG_BIG + b;
                double vote = Json.num(m, "vote_average", 0);
                it.rating = vote > 0 ? String.format(java.util.Locale.US, "%.1f", vote) : "";
                it.id = String.valueOf((long) Json.num(m, "id", 0));
                details(key, it);
                return it;
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static void details(String key, Item it) {
        try {
            String json = get(key, "/" + it.kind + "/" + it.id + "?append_to_response=credits,similar");
            Map<String, Object> m = Json.asObject(Json.parse(json));
            String st = Json.str(m, "status");
            if (st != null) it.status = st;
            StringBuilder genres = new StringBuilder();
            List<Object> gs = Json.asArray(m.get("genres"));
            if (gs != null) {
                for (Object o : gs) {
                    String nm = Json.str(Json.asObject(o), "name");
                    if (nm != null) { if (genres.length() > 0) genres.append(" · "); genres.append(nm); }
                }
            }
            it.genres = genres.toString();
            StringBuilder cast = new StringBuilder();
            Map<String, Object> credits = Json.asObject(m.get("credits"));
            if (credits != null) {
                List<Object> c = Json.asArray(credits.get("cast"));
                if (c != null) {
                    int n = 0;
                    for (Object o : c) {
                        if (n++ >= 8) break;
                        String nm = Json.str(Json.asObject(o), "name");
                        if (nm != null) { if (cast.length() > 0) cast.append(" · "); cast.append(nm); }
                    }
                }
            }
            it.cast = cast.toString();
            List<Object> seasons = Json.asArray(m.get("seasons"));
            if (seasons != null) {
                for (Object o : seasons) {
                    Map<String, Object> s = Json.asObject(o);
                    long num = Json.num(s, "season_number", 0);
                    if (num <= 0) continue;
                    String nm = Json.str(s, "name");
                    it.seasons.add(new String[]{String.valueOf(num), nm == null ? "" : nm,
                            String.valueOf(Json.num(s, "episode_count", 0))});
                }
            }
            Map<String, Object> sim = Json.asObject(m.get("similar"));
            if (sim != null) {
                List<Object> rs = Json.asArray(sim.get("results"));
                if (rs != null) {
                    int n = 0;
                    for (Object o : rs) {
                        if (n++ >= 12) break;
                        Map<String, Object> s = Json.asObject(o);
                        Item si = new Item();
                        si.kind = it.kind;
                        si.title = "tv".equals(it.kind) ? Json.str(s, "name") : Json.str(s, "title");
                        String p = Json.str(s, "poster_path");
                        si.poster = p == null ? null : IMG + p;
                        it.similar.add(si);
                    }
                }
            }
        } catch (Exception ignored) { }
    }

    /** Episodes of one season: {number, name, still}. */
    public static List<String[]> episodes(String key, String seriesId, String season) {
        List<String[]> out = new ArrayList<>();
        try {
            String json = get(key, "/tv/" + seriesId + "/season/" + season);
            Map<String, Object> m = Json.asObject(Json.parse(json));
            List<Object> eps = Json.asArray(m.get("episodes"));
            if (eps != null) {
                for (Object o : eps) {
                    Map<String, Object> e = Json.asObject(o);
                    String still = Json.str(e, "still_path");
                    String nm = Json.str(e, "name");
                    out.add(new String[]{String.valueOf(Json.num(e, "episode_number", 0)),
                            nm == null ? "" : nm, still == null ? null : IMG + still});
                }
            }
        } catch (Exception ignored) { }
        return out;
    }

    /** Strips quality tags, years, brackets and decorations so the search has a chance. */
    static String clean(String name) {
        if (name == null) return "";
        String s = name;
        s = s.replaceAll("(?i)\\[[^\\]]*\\]", " ");
        s = s.replaceAll("(?i)\\([^\\)]*\\)", " ");
        s = s.replaceAll("(?i)\\b(4k|8k|uhd|fhd|hd|sd|1080p|720p|480p|360p|hevc|x265|x264|aac|dts|multi|dual)\\b", " ");
        s = s.replaceAll("(?i)\\bS\\d{1,2}(E\\d{1,3})?\\b", " ");
        s = s.replaceAll("(?i)\\b\\d{1,2}x\\d{1,3}\\b", " ");
        s = s.replaceAll("\\b(19|20)\\d{2}\\b", " ");
        s = s.replaceAll("[_|]+", " ");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }
}
