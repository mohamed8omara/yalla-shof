package com.mohamed8omara.shuf;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Xtream Codes compatible API client (player_api.php).
 * Written from the publicly documented Xtream panel API; no third-party code copied.
 */
public class XtreamClient {
    private String base;
    private final String user;
    private final String pass;

    public XtreamClient(String server, String user, String pass) {
        this.base = normalize(server);
        this.user = user == null ? "" : user.trim();
        this.pass = pass == null ? "" : pass;
    }

    public static String normalize(String server) {
        String s = server == null ? "" : server.trim();
        if (s.isEmpty()) return s;
        if (!s.startsWith("http://") && !s.startsWith("https://")) s = "http://" + s;
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    private static String enc(String v) {
        try { return URLEncoder.encode(v == null ? "" : v, "UTF-8"); } catch (UnsupportedEncodingException e) { return ""; }
    }

    public String baseUrl() { return base; }

    private static String apiUrlOn(String b, String user, String pass, String action) {
        StringBuilder sb = new StringBuilder(b).append("/player_api.php?username=").append(enc(user))
                .append("&password=").append(enc(pass));
        if (action != null) sb.append("&action=").append(action);
        return sb.toString();
    }

    /** Size in characters of the last panel reply, so a truncated or empty answer is visible. */
    public int lastBodyBytes;

    /** Calls the panel API and remembers the scheme (http/https) that actually worked. */
    private String call(String action) throws IOException {
        Http.Result r = Http.getAuto(apiUrl(action), null);
        if (r.url != null && !r.url.equals(apiUrl(action))) {
            String swapped = Http.swapScheme(base);
            if (swapped != null && r.url.startsWith(swapped)) base = swapped;
        }
        lastBodyBytes = r.body == null ? 0 : r.body.length();
        return r.body;
    }

    public String apiUrl(String action) {
        StringBuilder b = new StringBuilder(base).append("/player_api.php?username=").append(enc(user))
                .append("&password=").append(enc(pass));
        if (action != null) b.append("&action=").append(action);
        return b.toString();
    }

    public Map<String, Object> login() throws IOException {
        Map<String, Object> m = Json.object(call(null));
        if (m == null) throw new IOException("رد غير مفهوم من السيرفر");
        return m;
    }

    public static boolean isActive(Map<String, Object> login) {
        if (login == null) return false;
        Map<String, Object> info = Json.asObject(login.get("user_info"));
        if (info == null) return false;
        String st = Json.str(info, "status", "");
        return "Active".equalsIgnoreCase(st) || "1".equals(Json.str(info, "auth", ""))
                || "1".equals(Json.str(info, "status", ""));
    }

    public List<Category> categories(boolean vod) throws IOException {
        String action = vod ? "get_vod_categories" : "get_live_categories";
        List<Object> arr = Json.asArray(Json.parse(call(action)));
        List<Category> out = new ArrayList<>();
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            String id = Json.str(m, "category_id");
            String name = Json.str(m, "category_name", "بدون قسم");
            if (id != null) out.add(new Category(id, name));
        }
        return out;
    }

    public List<Channel> streams(boolean vod) throws IOException {
        String action = vod ? "get_vod_streams" : "get_live_streams";
        List<Object> arr = Json.asArray(Json.parse(call(action)));
        List<Channel> out = new ArrayList<>();
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            String id = Json.str(m, "stream_id");
            if (id == null) continue;
            Channel c = new Channel();
            c.id = id;
            c.name = Json.str(m, "name", "قناة");
            c.logo = Json.str(m, "stream_icon");
            c.groupId = Json.str(m, "category_id");
            c.num = (int) Json.num(m, "num", 0);
            c.vod = vod;
            if (vod) {
                String ext = Json.str(m, "container_extension", "mp4");
                c.url = base + "/movie/" + enc(user) + "/" + enc(pass) + "/" + id + "." + ext;
            } else {
                c.url = liveUrl(id);
            }
            out.add(c);
        }
        return out;
    }


    // ---- series (panel side) -------------------------------------------------

    public List<Category> seriesCategories() throws IOException {
        List<Object> arr = Json.asArray(Json.parse(call("get_series_categories")));
        List<Category> out = new ArrayList<>();
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            String id = Json.str(m, "category_id");
            if (id != null) out.add(new Category(id, Json.str(m, "category_name", "بدون قسم")));
        }
        return out;
    }

    /** Series list from the panel (get_series). Each entry is a series, not an episode. */
    public List<Channel> series() throws IOException {
        List<Object> arr = Json.asArray(Json.parse(call("get_series")));
        List<Channel> out = new ArrayList<>();
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            String sid = Json.str(m, "series_id");
            if (sid == null) continue;
            Channel c = new Channel();
            c.id = "series:" + sid;
            c.name = Json.str(m, "name", "مسلسل");
            c.logo = Json.str(m, "cover");
            c.groupId = Json.str(m, "category_id");
            c.vod = true;
            c.series = true;
            out.add(c);
        }
        return out;
    }

    /** Episodes of one series (get_series_info), already mapped to the panel's real stream URLs. */
    public List<Channel> seriesEpisodes(String seriesId) throws IOException {
        Map<String, Object> root = Json.object(call("get_series_info&series_id=" + enc(seriesId)));
        List<Channel> out = new ArrayList<>();
        if (root == null) return out;
        Map<String, Object> eps = Json.asObject(root.get("episodes"));
        if (eps != null) {
            for (Map.Entry<String, Object> e : eps.entrySet()) {
                String season = e.getKey();
                List<Object> list = Json.asArray(e.getValue());
                if (list == null) continue;
                for (Object o : list) {
                    Map<String, Object> m = Json.asObject(o);
                    if (m == null) continue;
                    String eid = Json.str(m, "id");
                    if (eid == null) eid = Json.str(m, "stream_id");
                    if (eid == null) continue;
                    String ext = Json.str(m, "container_extension", "mp4");
                    Channel c = new Channel();
                    c.id = eid;
                    c.vod = true;
                    c.num = (int) Json.num(m, "episode_num", 0);
                    String t = Json.str(m, "title", "");
                    String se = Json.str(m, "season", season);
                    c.group = se == null ? season : se;
                    c.name = t.isEmpty() ? ("حلقة " + c.num) : t;
                    c.url = base + "/series/" + enc(user) + "/" + enc(pass) + "/" + eid + "." + ext;
                    out.add(c);
                }
            }
        }
        return out;
    }

    /** True when the last get_series reply was an empty list rather than an error. */
    public static boolean looksLikeEmptySeries(List<Channel> s) { return s == null || s.isEmpty(); }

    /** Current and next programme titles from the panel's short EPG. */
    public String[] shortEpg(String streamId) throws IOException {
        String url = apiUrl("get_short_epg") + "&stream_id=" + enc(streamId) + "&limit=2";
        Http.Result r = Http.getAuto(url, null);
        if (r.url != null && !r.url.equals(url)) {
            String swapped = Http.swapScheme(base);
            if (swapped != null && r.url.startsWith(swapped)) base = swapped;
        }
        Map<String, Object> root = Json.object(r.body);
        List<Object> list = Json.asArray(root == null ? null : root.get("epg_listings"));
        if (list == null || list.isEmpty()) return null;
        String[] out = new String[list.size()];
        for (int i = 0; i < list.size() && i < 2; i++) {
            Map<String, Object> m = Json.asObject(list.get(i));
            out[i] = decode(Json.str(m, "title", ""));
        }
        return out;
    }

    private static String decode(String b64) {
        if (b64 == null || b64.isEmpty()) return "";
        try {
            byte[] raw = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            String t = new String(raw, "UTF-8").trim();
            return t.isEmpty() ? b64 : t;
        } catch (Exception e) {
            return b64;
        }
    }

    public String liveUrl(String streamId, String ext) {
        return base + "/live/" + enc(user) + "/" + enc(pass) + "/" + streamId + "." + ext;
    }

    public String liveUrl(String streamId) {
        return base + "/live/" + enc(user) + "/" + enc(pass) + "/" + streamId + ".m3u8";
    }

    public String liveUrlTs(String streamId) {
        return base + "/live/" + enc(user) + "/" + enc(pass) + "/" + streamId + ".ts";
    }
}
