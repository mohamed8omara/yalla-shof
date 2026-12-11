package com.mohamed8omara.shuf;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import androidx.core.app.NotificationCompat;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * One download at a time, on purpose: the subscription allows a handful of connections,
 * so downloads never run in parallel and never retry in a loop.
 * Progress is resumed with an HTTP Range request instead of starting over.
 */
public final class Downloader {

    /** Same user agent the player sends, so the panel sees one kind of client. */
    public static final String UA = "ExoPlayerLib/1.4.1";

    public static final int QUEUED = 0, RUNNING = 1, PAUSED = 2, DONE = 3, FAILED = 4, CANCELED = 5;

    public static class Job {
        public String id;
        public String name;
        public String url;
        public volatile long done;
        public volatile long total;
        public volatile int state = QUEUED;
        public String error;
        public File file;
        public volatile boolean cancelRequested;
        public String mime;
        public String publishedName;
    }

    public interface Listener { void onChanged(); }

    private static Downloader instance;
    private final Context ctx;
    private final List<Job> jobs = new CopyOnWriteArrayList<>();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private Thread worker;
    private volatile boolean running;

    /** Set while the player is on screen: downloads wait instead of taking a second connection. */
    private static final java.util.Set<Object> players = new java.util.HashSet<>();
    private static boolean transfer;
    public static synchronized void claimPlayback(Object owner) { players.add(owner); }
    public static synchronized void releasePlayback(Object owner) { players.remove(owner); }
    public static synchronized boolean readyForPlayback() { return !transfer; }
    private static synchronized boolean watching() { return !players.isEmpty(); }
    private static synchronized boolean beginTransfer() {
        if (watching()) return false;
        transfer = true;
        return true;
    }
    private static synchronized void endTransfer() { transfer = false; }

    public static androidx.media3.exoplayer.source.DefaultMediaSourceFactory mediaSources(Context c) {
        androidx.media3.datasource.DefaultHttpDataSource.Factory http =
            new androidx.media3.datasource.DefaultHttpDataSource.Factory().setUserAgent(UA);
        return new androidx.media3.exoplayer.source.DefaultMediaSourceFactory(
            new androidx.media3.datasource.DefaultDataSource.Factory(c, http));
    }

    public static final int OK = 0, NO_LIVE = 1, NO_SERIES = 2, NO_FILE = 3;

    /**
     * Why an item can or cannot be downloaded. Only live is refused for being live: a live
     * channel never ends, so there is no file to save. A movie or an episode is on-demand
     * whatever container the server uses, and an HLS one is saved by joining its segments,
     * so the extension of the URL never decides this.
     */
    public static int check(Channel c) {
        if (c == null || c.url == null || c.url.isEmpty()) return NO_FILE;
        if (c.series && !c.episode) return NO_SERIES;      // a series is a folder of episodes, not a file
        if (!c.vod && !c.episode) return NO_LIVE;          // live channel: nothing to save
        android.net.Uri u = android.net.Uri.parse(c.url);
        String scheme = u.getScheme();
        if (!("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) || u.getPath() == null) return NO_FILE;
        return OK;
    }

    public static boolean supports(Channel c) { return check(c) == OK; }

    /** A playlist that lists segments instead of one file. */
    public static boolean isHls(String url) {
        if (url == null) return false;
        String path = android.net.Uri.parse(url).getPath();
        return path != null && path.toLowerCase(java.util.Locale.ROOT).endsWith(".m3u8");
    }

    private Downloader(Context c) { ctx = c.getApplicationContext(); }

    public static synchronized Downloader get(Context c) {
        if (instance == null) instance = new Downloader(c);
        return instance;
    }

    public List<Job> jobs() { return jobs; }

    public void addListener(Listener l) { if (!listeners.contains(l)) listeners.add(l); }

    public void removeListener(Listener l) { listeners.remove(l); }

    private void notifyChanged() {
        ui.post(new Runnable() {
            @Override public void run() {
                for (Listener l : listeners) l.onChanged();
            }
        });
    }

    /** Part file location while downloading; the finished file is published to the user's folder. */
    public File downloadDir() {
        File d = ctx.getExternalFilesDir("downloads");
        if (d == null) d = new File(ctx.getFilesDir(), "downloads");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public Job enqueue(String name, String url) {
        return enqueue(name, url, null);
    }

    public Job enqueue(String name, String url, String mime) {
        for (Job j : jobs) {
            if (url != null && url.equals(j.url) && j.state != FAILED && j.state != CANCELED) return j;
        }
        Job j = new Job();
        j.id = UUID.randomUUID().toString().substring(0, 8);
        j.name = name == null || name.trim().isEmpty() ? "ملف" : name.trim();
        j.url = url;
        String path = android.net.Uri.parse(url).getLastPathSegment();
        String ext = path == null ? "" : path.replaceFirst("^.*(?=\\.)", "");
        if (!ext.matches("\\.[A-Za-z0-9]{2,5}")) ext = ".video";
        j.file = new File(downloadDir(), safeName(j.name) + "-" + j.id + ext);
        j.mime = mime;
        jobs.add(j);
        notifyChanged();
        startWorker();
        return j;
    }

    private static String safeName(String s) {
        String out = s.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (out.length() > 60) out = out.substring(0, 60);
        return out.isEmpty() ? "file" : out;
    }

    public void cancel(String id) {
        for (Job j : jobs) {
            if (j.id.equals(id)) {
                j.cancelRequested = true;
                if (j.state == QUEUED) { j.state = CANCELED; notifyChanged(); }
            }
        }
    }

    public void retry(String id) {
        for (Job j : jobs) {
            if (j.id.equals(id) && (j.state == FAILED || j.state == CANCELED)) {
                j.error = null;
                j.cancelRequested = false;
                j.state = QUEUED;
                notifyChanged();
                startWorker();
            }
        }
    }

    public void remove(String id) {
        for (int i = 0; i < jobs.size(); i++) {
            Job j = jobs.get(i);
            if (j.id.equals(id) && j.state != RUNNING && j.state != PAUSED) {
                if (j.file != null) {
                    j.file.delete();
                    new File(j.file.getAbsolutePath() + ".part").delete();
                }
                jobs.remove(i);
                notifyChanged();
                return;
            }
        }
    }

    private synchronized void startWorker() {
        if (running) return;
        running = true;
        worker = new Thread(() -> {
            try {
                while (true) {
                    Job next = null;
                    for (Job j : jobs) if (j.state == QUEUED) { next = j; break; }
                    if (next == null) break;
                    while (runJob(next)) { /* only reopens after playback completes */ }
                }
            } finally {
                synchronized (Downloader.this) {
                    running = false;
                    for (Job j : jobs) if (j.state == QUEUED) { startWorker(); break; }
                }
                notifyChanged();
            }
        }, "shuf-download");
        worker.start();
    }

    private boolean runJob(Job j) {
        while (!j.cancelRequested && !beginTransfer()) {
            if (j.state != PAUSED) { j.state = PAUSED; notifyChanged(); }
            try { Thread.sleep(150); } catch (InterruptedException ignored) { }
        }
        if (j.cancelRequested) { endTransfer(); j.state = CANCELED; notifyChanged(); return false; }
        j.state = RUNNING;
        notifyChanged();
        notifyProgress(j);
        try {
            return isHls(j.url) ? runHls(j) : runDirect(j);
        } catch (Exception e) {
            if (j.cancelRequested) { j.state = CANCELED; return false; }
            j.state = FAILED;
            String detail = e.getMessage();
            j.error = known(detail) ? detail : ctx.getString(R.string.dl_incomplete);
            return false;
        } finally {
            endTransfer();
            clearNotification();
            notifyChanged();
        }
    }

    /** Our own messages reach the user as they are; anything else is reported as an incomplete download. */
    private boolean known(String detail) {
        if (detail == null) return false;
        if (detail.matches("HTTP [0-9]+")) return true;
        return detail.equals(ctx.getString(R.string.dl_range_required))
            || detail.equals(ctx.getString(R.string.dl_incomplete))
            || detail.equals(ctx.getString(R.string.dl_direct_only))
            || detail.equals(ctx.getString(R.string.dl_hls_encrypted))
            || detail.equals(ctx.getString(R.string.dl_folder_missing));
    }

    /** One file on the server: a single request, resumed with a Range header. */
    private boolean runDirect(Job j) throws IOException {
        File part = new File(j.file.getAbsolutePath() + ".part");
        long have = part.length();
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(j.url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(10000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
            int code = c.getResponseCode();
            if (watching()) { j.state = PAUSED; return true; }
            if (code != 200 && code != 206) throw new IOException("HTTP " + code);
            if (have > 0 && code != 206) throw new IOException(ctx.getString(R.string.dl_range_required));
            String kind = c.getContentType();
            if (kind != null && (kind.startsWith("text/") || kind.contains("mpegurl") || kind.contains("json")))
                throw new IOException(ctx.getString(R.string.dl_direct_only));
            long length = parseLong(c.getHeaderField("Content-Length"));
            if (code == 206) {
                java.util.regex.Matcher range = java.util.regex.Pattern.compile("bytes ([0-9]+)-([0-9]+)/([0-9]+)")
                    .matcher(String.valueOf(c.getHeaderField("Content-Range")));
                if (!range.matches() || parseLong(range.group(1)) != have
                        || parseLong(range.group(2)) + 1 != parseLong(range.group(3)))
                    throw new IOException(ctx.getString(R.string.dl_range_required));
                j.total = parseLong(range.group(3));
            } else {
                if (length <= 0) throw new IOException(ctx.getString(R.string.dl_direct_only));
                j.total = length;
            }
            j.done = have;
            try (InputStream in = c.getInputStream(); RandomAccessFile out = new RandomAccessFile(part, "rw")) {
                byte[] buf = new byte[32768];
                out.seek(have);
                long lastTick = 0;
                while (!j.cancelRequested && !watching() && j.done < j.total) {
                    int n = in.read(buf, 0, (int) Math.min(buf.length, j.total - j.done));
                    if (n < 0) break;
                    out.write(buf, 0, n);
                    j.done += n;
                    long now = android.os.SystemClock.elapsedRealtime();
                    if (now - lastTick >= 500) { lastTick = now; notifyChanged(); notifyProgress(j); }
                }
            }
            if (j.cancelRequested) { j.state = CANCELED; return false; }
            if (j.done < j.total && watching()) { j.state = PAUSED; return true; }
            if (j.done != j.total) throw new IOException(ctx.getString(R.string.dl_incomplete));
            publish(j, part);
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    // ---- HLS (m3u8) -------------------------------------------------------
    //
    // A movie or an episode the panel serves as HLS has no single file to fetch: the
    // playlist lists the segments, and they are joined here, in order, into one file.
    // The segments are counted for progress, and the position is written next to the
    // part file so a download paused for playback carries on instead of starting over.

    private boolean runHls(Job j) throws Exception {
        String playlistUrl = j.url;
        String text = fetchText(playlistUrl);
        String variant = pickVariant(text);
        if (variant != null) {
            playlistUrl = resolve(playlistUrl, variant);
            text = fetchText(playlistUrl);
        }
        List<String> segments = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        List<byte[]> ivs = new ArrayList<>();
        String initUrl = null;
        long mediaSequence = 0;
        String keyUri = null;
        byte[] keyIv = null;
        for (String raw : text.split("\n")) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) {
                mediaSequence = parseLong(line.substring("#EXT-X-MEDIA-SEQUENCE:".length()).trim());
                if (mediaSequence < 0) mediaSequence = 0;
                continue;
            }
            if (line.startsWith("#EXT-X-MAP")) {
                String uri = attr(line, "URI");
                if (uri != null) initUrl = resolve(playlistUrl, uri);
                continue;
            }
            if (line.startsWith("#EXT-X-KEY")) {
                String method = attr(line, "METHOD");
                if (method == null || "NONE".equalsIgnoreCase(method)) { keyUri = null; keyIv = null; continue; }
                if (!"AES-128".equalsIgnoreCase(method)) throw new IOException(ctx.getString(R.string.dl_hls_encrypted));
                keyUri = resolve(playlistUrl, attr(line, "URI"));
                keyIv = iv(attr(line, "IV"));
                continue;
            }
            if (line.startsWith("#")) continue;
            segments.add(resolve(playlistUrl, line));
            keys.add(keyUri);
            ivs.add(keyIv);
        }
        if (segments.isEmpty()) throw new IOException(ctx.getString(R.string.dl_direct_only));
        boolean fmp4 = initUrl != null;
        j.file = new File(j.file.getParentFile(), baseName(j.file.getName()) + (fmp4 ? ".mp4" : ".ts"));
        j.mime = fmp4 ? "video/mp4" : "video/mp2t";
        File part = new File(j.file.getAbsolutePath() + ".part");
        File index = new File(j.file.getAbsolutePath() + ".idx");
        int extra = fmp4 ? 1 : 0;
        int start = 0;
        long offset = 0;
        if (part.isFile() && index.isFile()) {
            String[] saved = readSmall(index).trim().split(" ");
            if (saved.length == 2) { start = (int) parseLong(saved[0]); offset = parseLong(saved[1]); }
        }
        if (start < 0 || start > segments.size() || offset < 0 || !part.isFile()) { start = 0; offset = 0; }
        if (start == 0) part.delete();
        j.total = segments.size() + extra;
        j.done = start + extra;
        java.util.Map<String, byte[]> keyCache = new java.util.HashMap<>();
        try (RandomAccessFile out = new RandomAccessFile(part, "rw")) {
            if (start == 0) {
                out.setLength(0);
                if (fmp4) { out.write(fetchBytes(initUrl)); writeSmall(index, "0 " + out.length()); }
            } else {
                out.seek(offset);
            }
            for (int i = start; i < segments.size(); i++) {
                if (j.cancelRequested) { j.state = CANCELED; return false; }
                if (watching()) { j.state = PAUSED; return true; }
                byte[] data = fetchBytes(segments.get(i));
                String uri = keys.get(i);
                if (uri != null) {
                    byte[] key = keyCache.get(uri);
                    if (key == null) { key = fetchBytes(uri); keyCache.put(uri, key); }
                    byte[] segIv = ivs.get(i) != null ? ivs.get(i) : sequenceIv(mediaSequence + i);
                    data = decrypt(data, key, segIv);
                }
                out.write(data);
                j.done = i + 1 + extra;
                writeSmall(index, (i + 1) + " " + out.length());
                notifyChanged();
                notifyProgress(j);
            }
        }
        publish(j, part);
        return false;
    }

    private void publish(Job j, File part) throws IOException {
        String published = SafStore.publish(ctx, j.file.getName(), j.mime, part);
        if (published == null) throw new IOException(ctx.getString(R.string.dl_folder_missing));
        j.publishedName = published;
        part.delete();
        new File(j.file.getAbsolutePath() + ".idx").delete();
        j.state = DONE;
    }

    private String fetchText(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            try (InputStream in = c.getInputStream()) {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    b.write(buf, 0, n);
                    if (b.size() > 4 * 1024 * 1024) break;   // a playlist, not a file
                }
                return new String(b.toByteArray(), "UTF-8");
            }
        } finally {
            c.disconnect();
        }
    }

    private byte[] fetchBytes(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) throw new IOException("HTTP " + code);
            try (InputStream in = c.getInputStream()) {
                java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) b.write(buf, 0, n);
                return b.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    /** The highest-bandwidth variant of a master playlist, or null when this is already a media playlist. */
    private static String pickVariant(String text) {
        String best = null;
        long bestBandwidth = -1;
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (!line.startsWith("#EXT-X-STREAM-INF")) continue;
            long bandwidth = parseLong(attr(line, "BANDWIDTH"));
            for (int k = i + 1; k < lines.length; k++) {
                String next = lines[k].trim();
                if (next.isEmpty() || next.startsWith("#")) continue;
                if (bandwidth >= bestBandwidth) { bestBandwidth = bandwidth; best = next; }
                break;
            }
        }
        return best;
    }

    private static String resolve(String base, String ref) {
        if (ref == null) return null;
        try { return new java.net.URI(base).resolve(ref).toString(); } catch (Exception e) { return ref; }
    }

    /** Value of a playlist attribute, quoted or not. */
    private static String attr(String line, String name) {
        java.util.regex.Matcher m = java.util.regex.Pattern
            .compile(name + "=(\"([^\"]*)\"|[^,]*)").matcher(line);
        if (!m.find()) return null;
        String v = m.group(2) != null ? m.group(2) : m.group(1);
        return v == null ? null : v.trim();
    }

    private static byte[] iv(String value) {
        if (value == null) return null;
        String hex = value.startsWith("0x") || value.startsWith("0X") ? value.substring(2) : value;
        if (!hex.matches("[0-9a-fA-F]{1,32}")) return null;
        while (hex.length() < 32) hex = "0" + hex;
        byte[] out = new byte[16];
        for (int i = 0; i < 16; i++) out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    /** The default AES-128 IV: the segment's media sequence number as a 128-bit big-endian number. */
    private static byte[] sequenceIv(long sequence) {
        byte[] out = new byte[16];
        for (int i = 15; i >= 0 && sequence > 0; i--) { out[i] = (byte) (sequence & 0xFF); sequence >>= 8; }
        return out;
    }

    private static byte[] decrypt(byte[] data, byte[] key, byte[] iv) throws Exception {
        javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding");
        cipher.init(javax.crypto.Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "AES"),
                new javax.crypto.spec.IvParameterSpec(iv));
        return cipher.doFinal(data);
    }

    private static String baseName(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String readSmall(File f) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            byte[] b = new byte[(int) Math.min(64, r.length())];
            r.readFully(b);
            return new String(b, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }

    private static void writeSmall(File f, String value) {
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            byte[] b = value.getBytes("UTF-8");
            r.setLength(0);
            r.write(b);
        } catch (Exception ignored) { }
    }

    private static long parseLong(String value) {
        try { return Long.parseLong(value); } catch (Exception e) { return -1; }
    }

    // ---- notification ------------------------------------------------------

    public void notifyProgress(Job j) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        String ch = "shuf_downloads";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(ch, "التحميلات", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(c);
        }
        int pct = j.total > 0 ? (int) (j.done * 100 / j.total) : 0;
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, ch)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(j.name)
                .setContentText(j.total > 0 && j.done >= j.total ? ctx.getString(R.string.dl_saving) : pct + "%")
                .setProgress(100, pct, j.total <= 0)
                .setOngoing(true);
        try { nm.notify(1001, b.build()); } catch (SecurityException ignored) { }
    }

    public void clearNotification() {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(1001);
    }
}
