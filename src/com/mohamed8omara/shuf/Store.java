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
    private static final String K_ASPECT = "aspect";
    private static final String K_BUFFER = "buffer_seconds";
    private static final String K_DISCLAIMER = "disclaimer_v1";
    private static final String K_LAST_SOURCE = "last_source";
    private static final String K_STREAM_MODE = "stream_mode";
    private static final String K_TMDB = "tmdb_key";

    private static Store instance;
    private final SharedPreferences prefs;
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

    public void clearFavorites() {
        prefs.edit().putStringSet(K_FAVS, new LinkedHashSet<String>()).apply();
    }

    // ---------- settings ----------

    public boolean showNumbers() { return prefs.getBoolean(K_NUMBERS, true); }

    public void setShowNumbers(boolean v) { prefs.edit().putBoolean(K_NUMBERS, v).apply(); }

    public int aspect() { return prefs.getInt(K_ASPECT, 0); }

    public void setAspect(int v) { prefs.edit().putInt(K_ASPECT, v).apply(); }

    public int bufferSeconds() { return prefs.getInt(K_BUFFER, 20); }

    public void setBufferSeconds(int v) { prefs.edit().putInt(K_BUFFER, v).apply(); }

    public boolean disclaimerAccepted() { return prefs.getBoolean(K_DISCLAIMER, false); }

    public void setDisclaimerAccepted(boolean v) { prefs.edit().putBoolean(K_DISCLAIMER, v).apply(); }

    /** 0 = auto, 1 = MPEG-TS (.ts), 2 = HLS (.m3u8) */
    public int streamMode() { return prefs.getInt(K_STREAM_MODE, 0); }

    public void setStreamMode(int m) { prefs.edit().putInt(K_STREAM_MODE, m).apply(); }

    public String lastSource() { return prefs.getString(K_LAST_SOURCE, null); }

    public void setLastSource(String id) { prefs.edit().putString(K_LAST_SOURCE, id).apply(); }

    // ---------- playlist cache ----------

    private File cacheFile(String sourceId) {
        return new File(ctx.getFilesDir(), "playlist_" + sourceId + ".json");
    }

    public static class Playlist {
        public final List<Category> categories = new ArrayList<>();
        public final List<Channel> channels = new ArrayList<>();
        public long savedAt;
    }

    public void savePlaylist(String sourceId, Playlist p) {
        StringBuilder b = new StringBuilder();
        b.append("{\"savedAt\":").append(System.currentTimeMillis()).append(",\"categories\":[");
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
}
