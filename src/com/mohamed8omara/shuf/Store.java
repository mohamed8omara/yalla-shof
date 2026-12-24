package com.mohamed8omara.shuf;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Local storage: sources (credentials sealed), favourites, settings and the parsed playlist cache. */
public class Store {
    private static final String PREFS = "shuf";
    private static final String K_SOURCES = "sources";
    private static final String K_FAVS = "favs";
    private static final String K_NUMBERS = "show_numbers";
    private static final String K_RAIL = "rail_hidden";
    private static final String K_ASPECT = "aspect";
    private static final String K_BUFFER = "buffer_seconds";
    private static final String K_DISCLAIMER = "disclaimer_v1";
    private static final String K_LAST_SOURCE = "last_source";
    private static final String K_STREAM_MODE = "stream_mode";
    private static final String K_TMDB = "tmdb_key";
    private static final String K_EXT_DL = "external_downloader";
    private static final String K_EXT_PKG = "external_downloader_pkg";

    private static Store instance;
    private final SharedPreferences prefs;
    /** Ratings TMDB returned for items the user opened: only real ones ever land here. */
    private static final String K_RATE = "tmdb_rate_";
    private final Context ctx;

    private Store(Context c) {
        ctx = c.getApplicationContext();
        prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c);
        return instance;
    }

    // ---------- sources ----------

    public List<Source> sources() {
        List<Source> out = new ArrayList<>();
        String raw = prefs.getString(K_SOURCES, "[]");
        List<Object> arr = Json.asArray(Json.parse(raw));
        if (arr == null) return out;
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            Source s = new Source();
            s.id = Json.str(m, "id");
            s.name = Json.str(m, "n", "مصدر");
            s.type = Json.str(m, "t", Source.TYPE_XTREAM);
            String blob = Json.str(m, "d");
            String plain = Secure.decrypt(blob);
            if (plain == null) {
                s.broken = true;
            } else {
                Source full = Source.fromJson(Json.object(plain));
                if (full != null) {
                    s.server = full.server;
                    s.username = full.username;
                    s.password = full.password;
                    s.url = full.url;
                }
            }
            out.add(s);
        }
        return out;
    }

    public Source source(String id) {
        for (Source s : sources()) if (s.id.equals(id)) return s;
        return null;
    }

    public void saveSource(Source s) {
        if (s.id == null) s.id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        List<Source> list = sources();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(s.id)) {
                list.set(i, s);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(s);
        persist(list);
    }

    public void deleteSource(String id) {
        List<Source> list = sources();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) {
                list.remove(i);
                break;
            }
        }
        persist(list);
        File f = cacheFile(id);
        if (f.exists()) f.delete();
        Set<String> favs = favorites();
        Set<String> keep = new LinkedHashSet<>();
        for (String k : favs) if (!k.startsWith(id + "|")) keep.add(k);
        prefs.edit().putStringSet(K_FAVS, keep).apply();
    }

    private void persist(List<Source> list) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Source s = list.get(i);
            if (i > 0) b.append(',');
            b.append('{')
                    .append(Json.quote("id")).append(':').append(Json.quote(s.id)).append(',')
                    .append(Json.quote("n")).append(':').append(Json.quote(s.name)).append(',')
                    .append(Json.quote("t")).append(':').append(Json.quote(s.type)).append(',')
                    .append(Json.quote("d")).append(':').append(Json.quote(Secure.encrypt(s.toJson())))
                    .append('}');
        }
        b.append(']');
        prefs.edit().putString(K_SOURCES, b.toString()).apply();
    }

    // ---------- favourites ----------

    public Set<String> favorites() {
        try {
            return new LinkedHashSet<>(prefs.getStringSet(K_FAVS, new LinkedHashSet<String>()));
        } catch (Exception e) {
            return new LinkedHashSet<>();
        }
    }

    public boolean isFavorite(String sourceId, String channelKey) {
        return favorites().contains(sourceId + "|" + channelKey);
    }

    public void addFavorites(String sourceId, java.util.Collection<Channel> channels) {
        Set<String> favs = favorites();
        for (Channel c : channels) favs.add(sourceId + "|" + c.key());
        prefs.edit().putStringSet(K_FAVS, favs).apply();
    }

    public boolean toggleFavorite(String sourceId, String channelKey) {
        Set<String> favs = favorites();
        String key = sourceId + "|" + channelKey;
        boolean added;
        if (favs.contains(key)) {
            favs.remove(key);
            added = false;
        } else {
            favs.add(key);
            added = true;
        }
        prefs.edit().putStringSet(K_FAVS, favs).apply();
        return added;
    }

    public void addEpisodeFavorites(String sourceId, java.util.Collection<Channel> channels) {
        SharedPreferences.Editor edit = prefs.edit();
        for (Channel c : channels) {
            String sealed = Secure.encrypt(c.toJson());
            if (sealed != null) edit.putString("bookmark:" + sourceId + "|" + c.key(), sealed);
        }
        edit.apply();
        addFavorites(sourceId, channels);
    }

    public List<Channel> favoriteEpisodes(String sourceId) {
        List<Channel> out = new ArrayList<>();
        String prefix = sourceId + "|episode:";
        for (String key : favorites()) {
            if (!key.startsWith(prefix)) continue;
            String text = Secure.decrypt(prefs.getString("bookmark:" + key, null));
            if (text != null) {
                Map<String, Object> data = Json.object(text);
                if (data != null) out.add(Channel.fromJson(data));
            }
        }
        return out;
    }

    public void clearFavorites() {
        SharedPreferences.Editor e = prefs.edit().putStringSet(K_FAVS, new LinkedHashSet<String>());
        for (String k : prefs.getAll().keySet()) if (k.startsWith("bookmark:")) e.remove(k);
        e.apply();
    }

    // ---------- settings ----------

    public boolean showNumbers() { return prefs.getBoolean(K_NUMBERS, true); }

    public void setShowNumbers(boolean v) { prefs.edit().putBoolean(K_NUMBERS, v).apply(); }

    public int aspect() { return prefs.getInt(K_ASPECT, 1); }   // 1 = FILL: الفيديو يملأ الشاشة

    public void setAspect(int v) { prefs.edit().putInt(K_ASPECT, v).apply(); }

    public int bufferSeconds() { return prefs.getInt(K_BUFFER, 20); }

    public void setBufferSeconds(int v) { prefs.edit().putInt(K_BUFFER, v).apply(); }

    public boolean disclaimerAccepted() { return prefs.getBoolean(K_DISCLAIMER, false); }

    public void setDisclaimerAccepted(boolean v) { prefs.edit().putBoolean(K_DISCLAIMER, v).apply(); }

    /** 0 = auto, 1 = MPEG-TS (.ts), 2 = HLS (.m3u8) */
    public int streamMode() { return prefs.getInt(K_STREAM_MODE, 0); }

    public void setStreamMode(int m) { prefs.edit().putInt(K_STREAM_MODE, m).apply(); }

    public String lastSource() { return prefs.getString(K_LAST_SOURCE, null); }

    /** When on, downloads are handed to another app instead of being saved here. */
    public boolean externalDownloader() { return prefs.getBoolean(K_EXT_DL, false); }

    public void setExternalDownloader(boolean v) { prefs.edit().putBoolean(K_EXT_DL, v).apply(); }

    public String externalPackage() { return prefs.getString(K_EXT_PKG, ""); }

    public void setExternalPackage(String pkg) { prefs.edit().putString(K_EXT_PKG, pkg == null ? "" : pkg).apply(); }

    /** Play the next episode by itself when one ends. On unless the user turns it off. */
    /** TMDB integration: off by default, the user turns it on from settings. */
    public boolean tmdbEnabled() { return prefs.getBoolean("tmdb_enabled", false); }

    public void setTmdbEnabled(boolean v) { prefs.edit().putBoolean("tmdb_enabled", v).apply(); }

    public boolean autoplayNext() { return prefs.getBoolean("autoplay_next", true); }

    public void setAutoplayNext(boolean v) { prefs.edit().putBoolean("autoplay_next", v).apply(); }

    /** One play of a title counts once; the home screen ranks «الأكثر مشاهدة» from these. */
    public void bumpViews(String key) {
        if (key == null || key.isEmpty()) return;
        prefs.edit().putLong("views:" + key, views(key) + 1).apply();
    }

    public long views(String key) {
        return key == null ? 0 : prefs.getLong("views:" + key, 0);
    }

    /** Seconds to wait before retrying a temporary failure; 0 means the built-in growing wait. */
    public int retrySeconds() { return prefs.getInt("retry_seconds", 0); }

    public void setRetrySeconds(int v) { prefs.edit().putInt("retry_seconds", v).apply(); }

    public void setLastSource(String id) { prefs.edit().putString(K_LAST_SOURCE, id).apply(); }

    private static String progressPrefix(String id) { return "resume:" + id + "|"; }

    private static String stableMediaKey(String key) {
        try {
            byte[] hash = java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(hash, android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP);
        } catch (java.security.NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    /** The key of the item watched most recently, or null. */
    public String lastWatchKey(String id) {
        return id == null ? null : prefs.getString("last_watch:" + id, null);
    }

    public long watchingPosition(String id, String key) {
        if (id == null || key == null) return 0;
        return prefs.getLong(progressPrefix(id) + stableMediaKey(key), 0);
    }

    public void saveWatching(String id, String key, String url, String title, String image, boolean episode, long position) {
        if (id == null || key == null || url == null) return;
        if (position > 0) prefs.edit().putString("last_watch:" + id, key).apply();
        String k = progressPrefix(id) + stableMediaKey(key);
        SharedPreferences.Editor e = prefs.edit();
        if (position <= 0) e.remove(k).remove("meta:" + k);
        else {
            e.putLong(k, position);
            if (!prefs.contains("meta:" + k)) {
                Channel c = new Channel();
                c.id = key; c.name = title; c.url = episode ? url : null; c.logo = episode ? image : null;
                c.episode = episode; c.vod = true;
                String sealed = Secure.encrypt(c.toJson());
                if (sealed != null && sealed.startsWith("v1:")) e.putString("meta:" + k, sealed);
            }
        }
        e.apply();
    }

    public Set<String> watchingKeys(String id) {
        // Hashed keys, so URLs and credentials never appear as preference keys.
        Set<String> out = new java.util.HashSet<>();
        String prefix = progressPrefix(id);
        for (String k : prefs.getAll().keySet()) if (k.startsWith(prefix)) out.add(k.substring(prefix.length()));
        return out;
    }

    public boolean hasWatchingKey(Set<String> keys, String item) {
        return !keys.isEmpty() && item != null && keys.contains(stableMediaKey(item));
    }

    public List<Channel> watchingEpisodes(String id) {
        List<Channel> out = new ArrayList<>();
        for (String key : watchingKeys(id)) {
            String data = Secure.decrypt(prefs.getString("meta:" + progressPrefix(id) + key, null));
            if (data != null) {
                Map<String, Object> m = Json.object(data);
                if (m != null) {
                    Channel c = Channel.fromJson(m);
                    if (c.episode && c.url != null) out.add(c);
                }
            }
        }
        return out;
    }

    public long accountExpiry(String id) { return prefs.getLong("xtream_expiry:" + id, 0); }

    public void setAccountExpiry(String id, long value) {
        if (id == null) return;
        SharedPreferences.Editor e = prefs.edit();
        if (value > 0) e.putLong("xtream_expiry:" + id, value); else e.remove("xtream_expiry:" + id);
        e.apply();
    }

    // ---------- playlist cache ----------

    private File cacheFile(String sourceId) {
        return new File(ctx.getFilesDir(), "playlist_" + sourceId + ".json");
    }

    public static class Playlist {
        public final List<Category> categories = new ArrayList<>();
        public final List<Channel> channels = new ArrayList<>();
        public long savedAt;
        /** XMLTV guide address declared by an M3U playlist (url-tvg / x-tvg-url). */
        public String tvgUrl;
    }

    // ---------- XMLTV guide cache ----------

    private File guideFile(String sourceId) {
        return new File(ctx.getFilesDir(), "guide_" + sourceId + ".json");
    }

    /** The programme guide kept for one source, per XMLTV channel id. */
    public static class Guide {
        public long at;
        public final Map<String, List<Xmltv.Prog>> byChannel = new java.util.LinkedHashMap<>();
    }

    public void saveGuide(String sourceId, Guide g) {
        StringBuilder b = new StringBuilder();
        b.append("{\"at\":").append(g.at).append(",\"ch\":{");
        boolean first = true;
        for (Map.Entry<String, List<Xmltv.Prog>> e : g.byChannel.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append(Json.quote(e.getKey())).append(":[");
            List<Xmltv.Prog> list = e.getValue();
            for (int i = 0; i < list.size(); i++) {
                Xmltv.Prog p = list.get(i);
                if (i > 0) b.append(',');
                b.append("{\"s\":").append(p.start).append(",\"e\":").append(p.stop)
                        .append(",\"t\":").append(Json.quote(p.title)).append('}');
            }
            b.append(']');
        }
        b.append("}}");
        try (FileOutputStream out = new FileOutputStream(guideFile(sourceId))) {
            out.write(b.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) { }
    }

    public Guide loadGuide(String sourceId) {
        File f = guideFile(sourceId);
        if (!f.exists()) return null;
        try {
            Map<String, Object> root = Json.object(readFile(f));
            if (root == null) return null;
            Guide g = new Guide();
            g.at = Json.num(root, "at", 0);
            Map<String, Object> ch = Json.asObject(root.get("ch"));
            if (ch != null) {
                for (Map.Entry<String, Object> e : ch.entrySet()) {
                    List<Object> list = Json.asArray(e.getValue());
                    if (list == null) continue;
                    List<Xmltv.Prog> progs = new ArrayList<>();
                    for (Object o : list) {
                        Map<String, Object> m = Json.asObject(o);
                        if (m == null) continue;
                        Xmltv.Prog p = new Xmltv.Prog();
                        p.start = Json.num(m, "s", 0);
                        p.stop = Json.num(m, "e", 0);
                        p.title = Json.str(m, "t", "");
                        progs.add(p);
                    }
                    g.byChannel.put(e.getKey(), progs);
                }
            }
            return g;
        } catch (Exception e) {
            return null;
        }
    }

    public void savePlaylist(String sourceId, Playlist p) {
        StringBuilder b = new StringBuilder();
        b.append("{\"savedAt\":").append(System.currentTimeMillis())
                .append(",\"tvg\":").append(p.tvgUrl == null ? "null" : Json.quote(p.tvgUrl))
                .append(",\"categories\":[");
        for (int i = 0; i < p.categories.size(); i++) {
            Category c = p.categories.get(i);
            if (i > 0) b.append(',');
            b.append('{').append(Json.quote("id")).append(':').append(Json.quote(c.id)).append(',')
                    .append(Json.quote("name")).append(':').append(Json.quote(c.name)).append('}');
        }
        b.append("],\"channels\":[");
        for (int i = 0; i < p.channels.size(); i++) {
            if (i > 0) b.append(',');
            b.append(p.channels.get(i).toJson());
        }
        b.append("]}");
        try (FileOutputStream out = new FileOutputStream(cacheFile(sourceId))) {
            out.write(b.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) { }
    }

    public Playlist loadPlaylist(String sourceId) {
        File f = cacheFile(sourceId);
        if (!f.exists()) return null;
        try {
            String text = readFile(f);
            Map<String, Object> root = Json.object(text);
            if (root == null) return null;
            Playlist p = new Playlist();
            p.savedAt = Json.num(root, "savedAt", 0);
            p.tvgUrl = Json.str(root, "tvg");
            List<Object> cats = Json.asArray(root.get("categories"));
            if (cats != null) {
                for (Object o : cats) {
                    Map<String, Object> m = Json.asObject(o);
                    if (m != null) p.categories.add(new Category(Json.str(m, "id"), Json.str(m, "name", "")));
                }
            }
            List<Object> chans = Json.asArray(root.get("channels"));
            if (chans != null) {
                for (Object o : chans) {
                    Map<String, Object> m = Json.asObject(o);
                    if (m != null) p.channels.add(Channel.fromJson(m));
                }
            }
            return p;
        } catch (Exception e) {
            return null;
        }
    }

    private static String readFile(File f) throws IOException {
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    public void clearPlaylist(String sourceId) {
        File f = cacheFile(sourceId);
        if (f.exists()) f.delete();
    }

    /** TMDB key, sealed with the keystore key. Empty when the user has not added one. */
    public String tmdbKey() {
        String blob = prefs.getString(K_TMDB, "");
        if (blob == null || blob.isEmpty()) return "";
        try { return Secure.decrypt(blob); } catch (Exception e) { return ""; }
    }

    public void setTmdbKey(String key) {
        String k = key == null ? "" : key.trim();
        if (k.isEmpty()) { prefs.edit().remove(K_TMDB).apply(); return; }
        try { prefs.edit().putString(K_TMDB, Secure.encrypt(k)).apply(); } catch (Exception ignored) { }
    }

    // ---- player engine preferences (libVLC) ----
    public boolean decoderHw() { return prefs.getBoolean("decoder_hw", true); }

    public void setDecoderHw(boolean v) { prefs.edit().putBoolean("decoder_hw", v).apply(); }

    /** Subtitle text encoding for libVLC; null means let VLC detect it. */
    public String subEncoding() { return prefs.getString("sub_enc", null); }

    public void setSubEncoding(String v) {
        if (v == null) prefs.edit().remove("sub_enc").apply();
        else prefs.edit().putString("sub_enc", v).apply();
    }

    public String rating(String sourceId, String key) {
        return prefs.getString(K_RATE + sourceId + "|" + key, null);
    }

    public void putRating(String sourceId, String key, String rating) {
        if (rating == null || rating.trim().isEmpty()) return;
        prefs.edit().putString(K_RATE + sourceId + "|" + key, rating.trim()).apply();
    }

    /** The side list of categories, hidden by the user: the grid then takes the whole width. */
    public boolean railHidden() { return prefs.getBoolean(K_RAIL, false); }

    public void setRailHidden(boolean v) { prefs.edit().putBoolean(K_RAIL, v).apply(); }

    /** Episodes the panel says a series has, remembered from the series page. */
    public int episodeCount(String sourceId, String key) {
        return prefs.getInt("ep_count_" + sourceId + "|" + key, 0);
    }

    public void putEpisodeCount(String sourceId, String key, int n) {
        if (n > 0) prefs.edit().putInt("ep_count_" + sourceId + "|" + key, n).apply();
    }
}
