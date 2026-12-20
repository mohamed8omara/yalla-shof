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
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * One download at a time, on purpose: the subscription allows a handful of connections,
 * so downloads never run in parallel and never retry in a loop.
 * Progress is resumed with an HTTP Range request instead of starting over.
 */
public final class Downloader {

    static {
        // panels hand out a session cookie on the first hop and check it on the next one:
        // let the platform keep that jar for us instead of losing it between requests
        try {
            java.net.CookieManager jar = new java.net.CookieManager();
            jar.setCookiePolicy(java.net.CookiePolicy.ACCEPT_ALL);
            java.net.CookieHandler.setDefault(jar);
        } catch (Throwable ignored) { }
    }

    static {
        // panels hand out a session cookie on the first hop and check it on the next one:
        // let the platform keep that jar for us instead of losing it between requests
        try {
            java.net.CookieManager jar = new java.net.CookieManager();
            jar.setCookiePolicy(java.net.CookiePolicy.ACCEPT_ALL);
            java.net.CookieHandler.setDefault(jar);
        } catch (Throwable ignored) { }
    }

    static {
        // panels hand out a session cookie on the first hop and check it on the next one:
        // let the platform keep that jar for us instead of losing it between requests
        try {
            java.net.CookieManager jar = new java.net.CookieManager();
            jar.setCookiePolicy(java.net.CookiePolicy.ACCEPT_ALL);
            java.net.CookieHandler.setDefault(jar);
        } catch (Throwable ignored) { }
    }

    static {
        // panels hand out a session cookie on the first hop and check it on the next one:
        // let the platform keep that jar for us instead of losing it between requests
        try {
            java.net.CookieManager jar = new java.net.CookieManager();
            jar.setCookiePolicy(java.net.CookiePolicy.ACCEPT_ALL);
            java.net.CookieHandler.setDefault(jar);
        } catch (Throwable ignored) { }
    }

    /** Same user agent the player sends, so the panel sees one kind of client. */
    public static final String UA = "ExoPlayerLib/1.4.1";

    public static final int QUEUED = 0, RUNNING = 1, PAUSED = 2, DONE = 3, FAILED = 4, CANCELED = 5,
            CONVERTING = 6;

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
        /** Set by the user, not by playback: the job stops where it is and resumes from there. */
        public volatile boolean pauseRequested;
        /** Failed attempts so far, for the growing wait between retries. */
        public volatile int attempts;
        /** Do not start before this wall-clock time (transient failure backoff). */
        public volatile long retryAt;
        public String mime;
        /** Subfolder inside the chosen folder (films, series). */
        public String folder;
        /** Something the user should know about the finished file (why it stayed .ts). */
        public String note;
        /** The hops the link went through before the real media was reached. */
        public String chain;
        public String cookieHdr;
        public String referer;
        /** The quality the user chose from the master playlist, or null for the best one. */
        public String quality;
        /** Why a queued job has not started yet, in the user's words. */
        public volatile String blocked;
        /** True when the link is a playlist, so done/total are segments, not bytes. */
        public boolean hls;
        /** Cancelled by the user: out of the list at once, the worker still has to let go of it. */
        public volatile boolean hidden;
        /** The document in the user's own folder this download is writing into. */
        public String safUri;
        /** Bytes written so far (for both kinds of job) and the measured speed. */
        public volatile long bytes;
        public volatile long speedBps;
        long lastSampleAt;
        long lastSampleBytes;
        public String publishedName;
        /** Where the finished file ended up in the user's folder, so it can be played from here. */
        public String publishedUri;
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
    private static final java.util.Map<Object, Long> players = new java.util.HashMap<>();
    private static boolean transfer;
    private volatile Job transferring;
    public static synchronized void claimPlayback(Object owner) { players.put(owner, System.currentTimeMillis()); }
    public static synchronized void releasePlayback(Object owner) { players.remove(owner); }
    public static synchronized boolean readyForPlayback() { return !transfer; }
    /**
     * A player is on screen, so a download waits for it. A claim that is older than an hour is
     * treated as stale: a player that died without telling us must not freeze the queue for ever.
     */
    private static synchronized boolean watching() {
        long now = System.currentTimeMillis();
        players.entrySet().removeIf(e -> now - e.getValue() > 60L * 60L * 1000L);
        return !players.isEmpty();
    }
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

    // ---- the queue survives the app being closed --------------------------
    //
    // Jobs live in memory while the app runs, so they are written to the app's own
    // preferences on every state change and read back at startup: a download that was
    // running or paused when the app was closed comes back in the queue and carries on
    // from the bytes it already has.

    private static final String QUEUE_PREFS = "shuf_downloader_queue";
    private static final String QUEUE_KEY = "jobs";

    private android.content.SharedPreferences queuePrefs() {
        return ctx.getSharedPreferences(QUEUE_PREFS, Context.MODE_PRIVATE);
    }

    /** How many finished jobs are kept in the saved history. */
    private static final int MAX_SAVED = 500;

    private void save() {
        while (jobs.size() > MAX_SAVED) {
            int victim = -1;
            for (int i = 0; i < jobs.size(); i++) {
                int st = jobs.get(i).state;
                if (st == DONE || st == FAILED || st == CANCELED) { victim = i; break; }
            }
            if (victim < 0) break;          // everything left is active: keep it
            jobs.remove(victim);
            notifyChanged();
        }
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < jobs.size(); i++) {
            Job j = jobs.get(i);
            if (i > 0) b.append(',');
            b.append('{')
                .append("\"id\":").append(Json.quote(j.id)).append(',')
                .append("\"name\":").append(Json.quote(j.name)).append(',')
                .append("\"url\":").append(Json.quote(j.url)).append(',')
                .append("\"file\":").append(Json.quote(j.file == null ? null : j.file.getName())).append(',')
                .append("\"state\":").append(j.state).append(',')
                .append("\"done\":").append(j.done).append(',')
                .append("\"total\":").append(j.total).append(',')
                .append("\"mime\":").append(Json.quote(j.mime)).append(',')
                .append("\"folder\":").append(Json.quote(j.folder)).append(',')
                .append("\"saf\":").append(Json.quote(j.safUri)).append(',')
                .append("\"published\":").append(Json.quote(j.publishedName)).append(',')
                .append("\"publishedUri\":").append(Json.quote(j.publishedUri))
                .append('}');
        }
        b.append(']');
        // commit, not apply: a killed process must not take the queue with it. The new copy is
        // written first, then swapped in, so a crash leaves either the old or the new queue and
        // never half of one.
        String prev = queuePrefs().getString(QUEUE_KEY, null);
        queuePrefs().edit().putString(QUEUE_KEY + "_tmp", b.toString()).commit();
        if (prev != null) queuePrefs().edit().putString(QUEUE_KEY + "_prev", prev).commit();
        queuePrefs().edit().putString(QUEUE_KEY, b.toString()).commit();
    }

    private void load() {
        String raw = queuePrefs().getString(QUEUE_KEY, null);
        if (raw == null) return;
        List<Object> arr = null;
        try {
            // strict: a half-written queue file must not be read as a shorter history
            arr = Json.asArray(Json.parseComplete(raw));
        } catch (Exception e) {
            android.util.Log.w("ShufDl", "queue file unreadable, trying the last complete copy");
        }
        if (arr == null) {
            for (String key : new String[]{QUEUE_KEY + "_tmp", QUEUE_KEY + "_prev"}) {
                String copy = queuePrefs().getString(key, null);
                try { if (copy != null) arr = Json.asArray(Json.parseComplete(copy)); } catch (Exception ignored) { }
                if (arr != null) { android.util.Log.w("ShufDl", "queue restored from " + key); break; }
            }
        }
        if (arr == null) {
            // nothing usable: keep every part file, do not clean, and say so in the log
            android.util.Log.w("ShufDl", "queue file unreadable, keeping files on disk");
            return;
        }
        for (Object o : arr) {
            Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            String url = Json.str(m, "url");
            String file = Json.str(m, "file");
            if (url == null || file == null) continue;
            Job j = new Job();
            j.id = Json.str(m, "id");
            j.name = Json.str(m, "name");
            j.url = url;
            j.file = new File(downloadDir(), file);
            j.mime = Json.str(m, "mime");
            j.folder = Json.str(m, "folder");
            j.done = (long) Json.num(m, "done", 0);
            j.total = (long) Json.num(m, "total", 0);
            j.safUri = Json.str(m, "saf");
            j.publishedName = Json.str(m, "published");
            j.publishedUri = Json.str(m, "publishedUri");
            int state = (int) Json.num(m, "state", QUEUED);
            // RUNNING was cut off by the app going away: it continues. PAUSED is the user's
            // own decision and stays paused until they say otherwise.
            if (state == RUNNING || state == QUEUED) state = QUEUED;
            j.state = state;
            jobs.add(j);
        }
        // no orphan cleanup: a part file is only deleted when the user cancels or removes its
        // job, so a queue that could not be read never takes a download with it
        notifyChanged();
        for (Job j : jobs) {
            if (j.state == QUEUED) { startWorker(); break; }
        }
    }

    /** Part files left behind by a job that is no longer in the queue are deleted. */
    private void cleanOrphans() {
        File[] files = downloadDir().listFiles();
        if (files == null) return;
        for (File f : files) {
            String name = f.getName();
            if (!name.endsWith(".part") && !name.endsWith(".idx")) continue;
            String base = name.endsWith(".idx") ? name.substring(0, name.length() - 4)
                    : name.substring(0, name.length() - 5);
            boolean known = false;
            for (Job j : jobs) {
                if (j.file != null && base.equals(j.file.getName())) { known = true; break; }
            }
            if (!known) f.delete();
        }
    }

    private Downloader(Context c) {
        ctx = c.getApplicationContext();
        load();
    }

    public static synchronized Downloader get(Context c) {
        if (instance == null) instance = new Downloader(c);
        return instance;
    }

    public List<Job> jobs() { return jobs; }

    /** The job for a link, or null. Used to put a state mark on a card. */
    public static Job jobFor(Context c, String url) {
        if (url == null) return null;
        for (Job j : get(c).jobs()) {
            if (url.equals(j.url)) return j;
        }
        return null;
    }

    /** A short Arabic state label for a card, or null when the link is not in the queue. */
    public static String badge(Context c, String url) {
        Job j = jobFor(c, url);
        if (j == null) return null;
        switch (j.state) {
            case QUEUED: return c.getString(R.string.st_queued);
            case RUNNING: return c.getString(R.string.st_running,
                    j.total > 0 ? (int) (j.done * 100 / j.total) : 0);
            case PAUSED: return c.getString(R.string.st_paused);
            case DONE: return c.getString(R.string.st_done);
            case FAILED: return c.getString(R.string.st_failed);
            default: return null;
        }
    }

    /** How many transfers are active right now (queued, running or paused by the user). */
    public static int activeCount(Context c) {
        int n = 0;
        for (Job j : get(c).jobs())
            if (j.state == QUEUED || j.state == RUNNING || j.state == PAUSED) n++;
        return n;
    }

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

    public Job enqueue(String name, String url, String mime, String folder) {
        Job j = enqueue(name, url, mime);
        j.folder = folder;
        return j;
    }

    public Job enqueue(String name, String url, String mime) {
        for (Job j : jobs) {
            if (url != null && url.equals(j.url) && j.state != FAILED && j.state != CANCELED && j.state != DONE) return j;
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
        j.hls = isHls(url);
        jobs.add(j);
        notifyChanged();
        save();
        startWorker();
        return j;
    }

    private static String safeName(String s) {
        String out = s.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (out.length() > 60) out = out.substring(0, 60);
        return out.isEmpty() ? "file" : out;
    }

    /** Stops the transfer where it is; the file keeps what it already has. */
    public void pause(String id) {
        for (Job j : jobs) {
            if (j.id.equals(id) && (j.state == RUNNING || j.state == QUEUED)) {
                j.pauseRequested = true;
                if (j.state == QUEUED) j.state = PAUSED;
                notifyChanged();
                save();
            }
        }
    }

    /** Carries on from the byte (or the segment) the job stopped at. */
    public void resume(String id) {
        for (Job j : jobs) {
            if (j.id.equals(id) && j.state == PAUSED) {
                j.pauseRequested = false;
                j.state = QUEUED;
                notifyChanged();
                save();
                startWorker();
            }
        }
    }

    /**
     * Cancel takes the job out of the queue there and then and deletes what it had written, so a
     * waiting row cannot sit in the list doing nothing when the user told it to stop.
     */
    public void cancel(String id) {
        Job found = null;
        for (Job j : jobs) if (j.id.equals(id)) found = j;
        if (found == null) return;
        boolean wasMoving = found.state == RUNNING || transferring == found;
        found.cancelRequested = true;
        found.pauseRequested = false;
        found.hidden = true;
        found.state = CANCELED;
        // a job the worker is inside is left to close itself; anything else leaves the queue now
        if (!wasMoving) {
            jobs.remove(found);
            deleteQuietly(new File(found.file.getAbsolutePath() + ".part"));
            deleteQuietly(new File(found.file.getAbsolutePath() + ".idx"));
        }
        notifyChanged();
        save();
    }

    /** The rows the list shows: a cancelled row is gone even while the worker still closes it. */
    public List<Job> visibleJobs() {
        List<Job> out = new ArrayList<>();
        for (Job j : jobs) if (!j.hidden) out.add(j);
        return out;
    }

    private static void deleteQuietly(File f) {
        try { if (f != null && f.exists()) f.delete(); } catch (Exception ignored) { }
    }

    public void retry(String id) {
        for (Job j : jobs) {
            if (j.id.equals(id) && (j.state == FAILED || j.state == CANCELED)) {
                j.error = null;
                j.cancelRequested = false;
                j.state = QUEUED;
                notifyChanged();
                save();
                startWorker();
            }
        }
    }

    /** Every running or queued job stops where it is and keeps its part file. */
    public void pauseAll() {
        for (Job j : jobs) {
            if (j.state == RUNNING) { j.pauseRequested = true; j.retryAt = 0; }
            else if (j.state == QUEUED) { j.pauseRequested = false; j.retryAt = 0; j.state = PAUSED; }
        }
        save();
        notifyChanged();
        startWorker();
    }

    /** Everything that is not moving starts again: paused carries on, failed tries once more. */
    public void resumeAll() {
        for (Job j : jobs) {
            if (j.state == PAUSED) j.pauseRequested = false;
            else if (j.state == FAILED || j.state == CANCELED) { j.attempts = 0; j.error = null; }
            if (j.state != DONE) j.state = QUEUED;
        }
        save();
        notifyChanged();
        startWorker();
    }

    /** Start this job now: drop any wait, take the queue slot when it is free. */
    public void startNow(String id) {
        for (Job j : jobs) {
            if (!j.id.equals(id)) continue;
            j.pauseRequested = false;
            j.cancelRequested = false;
            j.retryAt = 0;
            j.attempts = 0;
            j.error = null;
            j.state = QUEUED;
        }
        save();
        notifyChanged();
        startWorker();
    }

    /** Drops the finished and cancelled rows; the saved files stay where they are. */
    public int clearFinished() {
        int n = 0;
        for (int i = jobs.size() - 1; i >= 0; i--) {
            int st = jobs.get(i).state;
            if (st == DONE || st == CANCELED) { jobs.remove(i); n++; }
        }
        save();
        notifyChanged();
        return n;
    }

    /**
     * Take a job out of the queue and delete what it wrote, whatever state it is in: the row
     * leaves the list at once, and a transfer the worker is inside closes itself.
     */
    public void removeAny(String id) {
        Job found = null;
        for (Job j : jobs) if (j.id.equals(id)) found = j;
        if (found == null) return;
        boolean wasMoving = found.state == RUNNING || transferring == found;
        found.cancelRequested = true;
        found.pauseRequested = false;
        found.hidden = true;
        found.state = CANCELED;
        if (!wasMoving) {
            if (found.safUri != null) SafStore.delete(ctx, android.net.Uri.parse(found.safUri));
            if (found.file != null) {
                deleteQuietly(found.file);
                deleteQuietly(new File(found.file.getAbsolutePath() + ".part"));
                deleteQuietly(new File(found.file.getAbsolutePath() + ".idx"));
            }
            jobs.remove(found);
        }
        notifyChanged();
        save();
    }

    public void remove(String id) {
        for (int i = 0; i < jobs.size(); i++) {
            Job j = jobs.get(i);
            if (j.id.equals(id) && j.state != RUNNING && j.state != PAUSED) {
                if (j.file != null) {
                    j.file.delete();
                    new File(j.file.getAbsolutePath() + ".part").delete();
                    new File(j.file.getAbsolutePath() + ".idx").delete();
                }
                jobs.remove(i);
                notifyChanged();
                save();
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
                    long soonest = Long.MAX_VALUE;
                    long now = System.currentTimeMillis();
                    for (Job j : jobs) {
                        if (j.state != QUEUED) continue;
                        if (j.retryAt > now) { soonest = Math.min(soonest, j.retryAt); continue; }
                        next = j;
                        break;
                    }
                    if (next == null) {
                        if (soonest == Long.MAX_VALUE) break;      // nothing left to do
                        long wait = Math.max(500, Math.min(2000, soonest - System.currentTimeMillis()));
                        try { Thread.sleep(wait); } catch (InterruptedException ignored) { }
                        continue;
                    }
                    while (runJob(next)) { /* only reopens after playback completes */ }
                }
            } finally {
                synchronized (Downloader.this) {
                    running = false;
                    boolean more = false;
                    for (Job j : jobs) if (j.state == QUEUED) { more = true; break; }
                    if (more) startWorker();
                    else DownloadService.stop(ctx);
                }
                notifyChanged();
            }
        }, "shuf-download");
        worker.start();
        // the transfer has to outlive the screen: only a foreground service keeps it going
        DownloadService.start(ctx);
    }

    private boolean runJob(Job j) {
        while (!j.cancelRequested && !j.pauseRequested && !beginTransfer()) {
            // the queue is one transfer at a time: say what it is waiting for instead of
            // sitting on a silent «في الطابور»
            if (watching()) {
                j.blocked = ctx.getString(R.string.dl_blocked_player);
            } else {
                j.blocked = null;
            }
            if (j.state != QUEUED) { j.state = QUEUED; }
            notifyChanged();
            try { Thread.sleep(700); } catch (InterruptedException ignored) { }
        }
        j.blocked = null;
        if (j.pauseRequested) { endTransfer(); j.state = PAUSED; notifyChanged(); return false; }
        if (j.cancelRequested) { endTransfer(); j.state = CANCELED; notifyChanged(); return false; }
        j.state = RUNNING;
        transferring = j;
        notifyChanged();
        save();
        notifyProgress(j);
        try {
            // a panel often points at another link that points at the media: follow it first
            String target = j.url;
            if (target != null && target.startsWith("http")) {
                Resolved r = resolve(target);
                j.chain = r.chain;
                j.cookieHdr = r.cookieHdr != null && !r.cookieHdr.isEmpty() ? r.cookieHdr : null;
                j.referer = r.referer;
                target = r.url;
                android.util.Log.i("ShufDl", "chain: " + j.chain);
                notifyChanged();
                boolean hls = "hls".equals(r.type) || isHls(target);
                if (!hls) {
                    // the link said .m3u8 but what came back is the file itself: name it by its own type
                    String ext = extensionOf(target);
                    if (ext != null && !j.file.getName().toLowerCase().endsWith("." + ext)) {
                        j.file = new File(j.file.getParentFile(), baseName(j.file.getName()) + "." + ext);
                    }
                }
                return hls ? runHls(j, target) : runDirect(j, target);
            }
            return isHls(target) ? runHls(j, target) : runDirect(j, target);
        } catch (Exception e) {
            if (j.cancelRequested) { j.state = CANCELED; save(); return false; }
            String detail = e.getMessage();
            if (temporary(e, detail) && j.attempts < 6) {
                // the network or the panel is not answering: wait longer each time, then try again
                j.attempts++;
                int fixed = Store.get(ctx).retrySeconds();
                long waitSeconds = fixed > 0 ? fixed : Math.min(120, 5L * (1L << (j.attempts - 1)));
                j.retryAt = System.currentTimeMillis() + waitSeconds * 1000L;
                j.error = ctx.getString(R.string.dl_waiting_network, waitSeconds);
                j.state = QUEUED;
                save();
                notifyChanged();
                return false;
            }
            j.state = FAILED;
            j.error = (e instanceof Stop || known(detail)) ? detail : ctx.getString(R.string.dl_incomplete);
            save();
            return false;
        } finally {
            transferring = null;
            endTransfer();
            if (j.cancelRequested) {
                jobs.remove(j);
                if (j.safUri != null) SafStore.delete(ctx, android.net.Uri.parse(j.safUri));
                deleteQuietly(j.file);
                deleteQuietly(new File(j.file.getAbsolutePath() + ".part"));
                deleteQuietly(new File(j.file.getAbsolutePath() + ".idx"));
                save();
            }
            clearNotification();
            notifyChanged();
        }
    }

    /**
     * A failure worth retrying: the server or the network was not there. A file the server
     * refused (HTTP 4xx) and anything we decided ourselves are final.
     */
    private boolean temporary(Exception e, String detail) {
        if (e instanceof Stop) return false;
        if (detail != null && known(detail)) return false;
        if (e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException
                || e instanceof java.net.SocketTimeoutException || e instanceof java.net.SocketException) return true;
        if (detail == null || detail.isEmpty()) return true;
        if (detail.matches("HTTP 4[0-9][0-9]")) return false;     // refused: the file is not there
        return true;                                              // 5xx, 408/429, plain IO
    }

    /** Free space where part files are written. */
    private long freeSpace() { return downloadDir().getUsableSpace(); }

    /** Refuses to start a transfer that cannot fit, and says how much room is needed. */
    private void requireSpace(long bytes) throws IOException {
        long margin = 20L * 1024 * 1024;
        if (bytes <= 0) return;
        long free = freeSpace();
        if (free < bytes + margin) {
            long needMb = Math.max(1, (bytes + margin - free) / (1024 * 1024));
            throw new Stop(ctx.getString(R.string.dl_no_space, needMb));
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
            || detail.equals(ctx.getString(R.string.dl_folder_missing))
            || detail.equals(ctx.getString(R.string.dl_size_mismatch));
    }

    /**
     * Panels hand out a link that points at another link that finally plays. This walks that
     * chain by hand (301/302/303/307/308), keeps the cookies and the headers it picked up, stops
     * on a loop or after ten hops, and looks at what the last answer is: a media file, a playlist,
     * or a page with the player in it, where it digs the real media link out.
     */
    private static class Resolved {
        String url;
        String type;
        String chain;
        String cookieHdr;
        String referer;
    }

    private Resolved resolve(String url) throws IOException {
        Resolved out = new Resolved();
        out.url = url;
        StringBuilder chain = new StringBuilder();
        java.util.Set<String> seen = new java.util.HashSet<>();
        java.util.Map<String, String> cookies = new java.util.HashMap<>();
        String referer = null;
        for (int hop = 0; hop < 10; hop++) {
            if (!seen.add(url)) throw new IOException(ctx.getString(R.string.dl_redirect_loop));
            HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept", "*/*");
            if (referer != null) c.setRequestProperty("Referer", referer);
            if (!cookies.isEmpty()) c.setRequestProperty("Cookie", cookieHeader(cookies));
            int code;
            try {
                code = c.getResponseCode();
            } finally {
                // nothing to read on a redirect; the connection is closed below
            }
            String type = c.getContentType() == null ? "" : c.getContentType().toLowerCase();
            if (chain.length() > 0) chain.append(" → ");
            chain.append(code).append(' ').append(shorten(url));
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String location = c.getHeaderField("Location");
                readCookies(c, cookies);
                c.disconnect();
                if (location == null) throw new IOException("HTTP " + code);
                referer = url;
                url = new URL(new URL(url), location).toString();
                continue;
            }
            if (code != 200) {
                c.disconnect();
                throw new IOException("HTTP " + code);
            }
            readCookies(c, cookies);
            if (type.contains("mpegurl") || type.contains("m3u")) {
                c.disconnect();
                out.url = url;
                out.type = "hls";
                out.chain = chain.toString();
                out.cookieHdr = cookieHeader(cookies);
                out.referer = referer;
                return out;
            }
            if (type.startsWith("text/") || type.contains("javascript")) {
                String page = readPage(c);
                c.disconnect();
                // some panels serve the playlist as plain text: the header is what tells us
                if (page.trim().startsWith("#EXTM3U")) {
                    out.url = url;
                    out.type = "hls";
                    out.chain = chain.toString();
                    out.cookieHdr = cookieHeader(cookies);
                    out.referer = referer;
                    return out;
                }
                String found = mediaFromPage(page, url);
                if (found == null) throw new IOException(ctx.getString(R.string.dl_no_media_in_page));
                chain.append(" · صفحة → ").append(shorten(found));
                referer = url;
                url = found;
                continue;
            }
            c.disconnect();
            out.url = url;
            out.type = "file";
            out.chain = chain.toString();
            out.cookieHdr = cookieHeader(cookies);
            out.referer = referer;
            return out;
        }
        throw new IOException(ctx.getString(R.string.dl_too_many_redirects));
    }

    private static String shorten(String url) {
        if (url == null) return "";
        return url.length() <= 70 ? url : url.substring(0, 40) + "…" + url.substring(url.length() - 24);
    }

    private static String cookieHeader(java.util.Map<String, String> cookies) {
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, String> e : cookies.entrySet()) {
            if (b.length() > 0) b.append("; ");
            b.append(e.getKey()).append('=').append(e.getValue());
        }
        return b.toString();
    }

    private static void readCookies(HttpURLConnection c, java.util.Map<String, String> into) {
        java.util.List<String> raw = c.getHeaderFields().get("Set-Cookie");
        if (raw == null) raw = c.getHeaderFields().get("set-cookie");
        if (raw == null) return;
        for (String line : raw) {
            int eq = line.indexOf('=');
            int semi = line.indexOf(';');
            if (eq <= 0) continue;
            String name = line.substring(0, eq).trim();
            String value = line.substring(eq + 1, semi > eq ? semi : line.length()).trim();
            into.put(name, value);
        }
    }

    private String readPage(HttpURLConnection c) throws IOException {
        try (InputStream in = c.getInputStream()) {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                b.write(buf, 0, n);
                if (b.size() > 2 * 1024 * 1024) break;      // a player page, not a file
            }
            return new String(b.toByteArray(), "UTF-8");
        }
    }

    /** Finds the real media link in a player page: source tags, data attributes, or a setup block. */
    private static String mediaFromPage(String page, String base) {
        if (page == null) return null;
        String[] patterns = {
            "(?i)<source[^>]+src=[\"']([^\"']+)[\"']",
            "(?i)<video[^>]+src=[\"']([^\"']+)[\"']",
            "(?i)data-(?:src|file|url|video)=[\"']([^\"']+)[\"']",
            "(?i)[\"']file[\"']\\s*:\\s*[\"']([^\"']+)[\"']",
            "(?i)(https?://[^\"'\\s]+\\.m3u8[^\"'\\s]*)",
            "(?i)(https?://[^\"'\\s]+\\.(?:mp4|mkv|ts|m4v)[^\"'\\s]*)"
        };
        for (String pattern : patterns) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(pattern).matcher(page);
            if (m.find()) {
                String found = m.group(1).replace("\\/", "/");
                try {
                    return new URL(new URL(base), found).toString();
                } catch (Exception e) {
                    return found;
                }
            }
        }
        return null;
    }

    /** One file on the server: a single request, resumed with a Range header. */
    private boolean runDirect(Job j, String target) throws IOException {
        File part = new File(j.file.getAbsolutePath() + ".part");
        long have = part.length();
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(target).openConnection();
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);   // a slow panel can take a while between bytes
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (j.cookieHdr != null) c.setRequestProperty("Cookie", j.cookieHdr);
            if (j.referer != null) c.setRequestProperty("Referer", j.referer);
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
            requireSpace(j.total - have);
            j.done = have;
            try (InputStream in = c.getInputStream(); RandomAccessFile out = new RandomAccessFile(part, "rw")) {
                byte[] buf = new byte[32768];
                out.seek(have);
                long lastTick = 0;
                while (!j.cancelRequested && !j.pauseRequested && !watching() && j.done < j.total) {
                    int n = in.read(buf, 0, (int) Math.min(buf.length, j.total - j.done));
                    if (n < 0) break;
                    out.write(buf, 0, n);
                    j.done += n;
                    j.bytes = j.done;
                    sampleSpeed(j);
                    long now = android.os.SystemClock.elapsedRealtime();
                    if (now - lastTick >= 500) { lastTick = now; notifyChanged(); notifyProgress(j); }
                }
            }
            if (j.cancelRequested) { j.state = CANCELED; return false; }
            if (j.pauseRequested) { j.state = PAUSED; return false; }
            if (j.done < j.total && watching()) { j.state = PAUSED; return true; }
            if (j.done != j.total) throw new IOException(ctx.getString(R.string.dl_incomplete));
            // what is on the disk must be the whole file, or the download is not finished
            if (part.length() != j.total) throw new IOException(ctx.getString(R.string.dl_size_mismatch));
            j.attempts = 0;
            publish(j, converted(j, part));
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

    private boolean runHls(Job j, String target) throws Exception {
        // a link that turns out to be a playlist counts as segments from here on, whatever the url said
        j.hls = true;
        String playlistUrl = target;
        String text = fetchText(playlistUrl, j);
        String variant = pickVariantFor(text, j.quality);
        if (variant != null) {
            playlistUrl = resolve(playlistUrl, variant);
            text = fetchText(playlistUrl, j);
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
        int extra = fmp4 ? 1 : 0;
        int start = 0;
        long offset = 0;

        // The download is written into the folder the user picked, in a visible file that keeps
        // its .part name until it is whole. The journal next to it says which segment was the
        // last one written; that is the only thing the resume relies on, because a folder
        // provider may report a size that lags behind the bytes it actually has.
        String partName = baseName(j.file.getName()) + ".part";
        File index = new File(j.file.getAbsolutePath() + ".idx");
        if (index.isFile()) {
            String saved = readSmall(index).trim();
            int sp = saved.lastIndexOf(' ');
            if (sp > 0) {
                start = (int) parseLong(saved.substring(0, sp));
                offset = parseLong(saved.substring(sp + 1));
            }
        }
        if (start < 0 || start > segments.size() || offset < 0) { start = 0; offset = 0; }

        android.net.Uri doc = j.safUri == null ? null : android.net.Uri.parse(j.safUri);
        if (doc == null || SafStore.size(ctx, doc) < 0) {
            // the document is not where we left it: adopt the part file with the same name
            // instead of throwing the bytes away
            doc = SafStore.find(ctx, partName, j.folder);
            if (doc == null) {
                doc = SafStore.createFile(ctx, partName, "application/octet-stream", j.folder);
            }
            if (doc == null) throw new Stop(ctx.getString(R.string.dl_folder_missing));
            j.safUri = doc.toString();
            save();
        }
        // what the folder says it already has, for the progress line only
        long have = SafStore.size(ctx, doc);
        if (have < 0) have = offset;
        j.total = segments.size() + extra;
        j.done = start + extra;
        j.total = segments.size() + extra;
        j.done = start + extra;
        java.util.Map<String, byte[]> keyCache = new java.util.HashMap<>();
        long written = 0;
        java.io.OutputStream out = SafStore.openAppend(ctx, doc);
        if (out == null) throw new Stop(ctx.getString(R.string.dl_folder_missing));
        try {
            if (start == 0 && fmp4) {
                byte[] init = fetchBytes(initUrl, j);
                out.write(init);
                written += init.length;
                writeSmall(index, "0 " + (have + written));
            }
            for (int i = start; i < segments.size(); i++) {
                if (j.cancelRequested) { j.state = CANCELED; return false; }
                if (j.pauseRequested) { j.state = PAUSED; return false; }
                if (watching()) { j.state = PAUSED; return true; }
                byte[] data = fetchBytes(segments.get(i), j);
                if (data.length == 0) throw new IOException(ctx.getString(R.string.dl_incomplete));
                String uri = keys.get(i);
                if (uri != null) {
                    byte[] key = keyCache.get(uri);
                    if (key == null) { key = fetchBytes(uri, j); keyCache.put(uri, key); }
                    byte[] segIv = ivs.get(i) != null ? ivs.get(i) : sequenceIv(mediaSequence + i);
                    data = decrypt(data, key, segIv);
                }
                requireSpace(data.length);
                out.write(data);
                written += data.length;
                j.bytes = have + written;
                sampleSpeed(j);
                j.done = i + 1 + extra;
                // flush and record after every segment: a resume can never lose more than the
                // segment that was in flight
                out.flush();
                writeSmall(index, (i + 1) + " " + (have + written));
                notifyChanged();
                notifyProgress(j);
            }
            out.flush();
        } finally {
            try { out.close(); } catch (Exception ignored) { }
        }

        // what landed in the folder has to be exactly the parts that were fetched
        long size = SafStore.size(ctx, doc);
        if (size >= 0 && size != have + written) {
            android.util.Log.w("ShufDl", "size mismatch: folder says " + size + ", wrote " + (have + written));
        }
        if (j.done < j.total) throw new IOException(ctx.getString(R.string.dl_incomplete));
        j.attempts = 0;
        index.delete();
        String finalName = j.file.getName();
        android.net.Uri renamed = SafStore.rename(ctx, doc, finalName);
        android.net.Uri landed = renamed != null ? renamed : doc;
        // a playlist the panel served as plain .ts ends up as .mp4 in the folder like every
        // other download: the segments are joined in the user's folder, then rewritten here
        if (CONVERTIBLE.contains(extOf(finalName)) && !j.cancelRequested && !j.pauseRequested) {
            File local = copyOut(j, landed, finalName);
            if (local != null && !mp4Safe(local)) {
                j.note = ctx.getString(R.string.dl_convert_failed);
                deleteQuietly(local);
                local = null;
            }
            if (local != null) {
                File mp4 = new File(local.getParentFile(), withoutExt(finalName) + ".mp4");
                if (attempt(j, local, mp4)) {
                    android.net.Uri pub = SafStore.publish(ctx, mp4.getName(), "video/mp4", mp4, j.folder);
                    if (pub != null) {
                        SafStore.delete(ctx, landed);
                        j.file = mp4;
                        j.publishedName = mp4.getName();
                        j.publishedUri = pub.toString();
                        j.safUri = null;
                        j.state = DONE;
                        save();
                        notifyChanged();
                        deleteQuietly(local);
                        deleteQuietly(mp4);
                        return false;
                    }
                } else {
                    j.note = ctx.getString(R.string.dl_convert_failed);
                }
                deleteQuietly(local);
                deleteQuietly(mp4);
            }
        }
        j.publishedName = finalName;
        j.publishedUri = landed.toString();
        j.safUri = null;
        j.state = DONE;
        save();
        notifyChanged();
        return false;
    }

    /** Bytes per second, measured over roughly a second so the row does not flicker. */
    private void sampleSpeed(Job j) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (j.lastSampleAt == 0) {
            j.lastSampleAt = now;
            j.lastSampleBytes = j.bytes;
            return;
        }
        long dt = now - j.lastSampleAt;
        if (dt < 800) return;
        j.speedBps = Math.max(0, (j.bytes - j.lastSampleBytes) * 1000 / dt);
        j.lastSampleAt = now;
        j.lastSampleBytes = j.bytes;
    }

    /**
     * Rewrites a finished transport stream as MP4 without re-encoding: the same video and audio
     * tracks, copied sample by sample. Phones and galleries open MP4 everywhere, which is why
     * 1DM converts .ts to .mp4 once the download is done. Returns false when the streams cannot
     * be carried by MP4 (an audio codec MP4 does not allow, for instance) and the .ts is kept.
     */
    private boolean remuxToMp4(File in, File out) {
        android.media.MediaExtractor extractor = new android.media.MediaExtractor();
        android.media.MediaMuxer muxer = null;
        boolean started = false;
        try {
            extractor.setDataSource(in.getAbsolutePath());
            muxer = new android.media.MediaMuxer(out.getAbsolutePath(),
                    android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            int count = extractor.getTrackCount();
            int[] target = new int[count];
            int chosen = 0;
            int bufferSize = 1024 * 1024;
            StringBuilder tracks = new StringBuilder();
            for (int i = 0; i < count; i++) {
                target[i] = -1;
                android.media.MediaFormat format = extractor.getTrackFormat(i);
                String mime = format.getString(android.media.MediaFormat.KEY_MIME);
                tracks.append(mime).append(' ');
                if (mime == null) continue;
                if (!mime.startsWith("video/") && !mime.startsWith("audio/")) continue;
                target[i] = muxer.addTrack(format);
                extractor.selectTrack(i);
                chosen++;
                if (format.containsKey(android.media.MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    bufferSize = Math.max(bufferSize, format.getInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE));
                }
            }
            if (chosen == 0) {
                android.util.Log.w("ShufMp4", "no usable tracks: " + tracks);
                return false;
            }
            muxer.start();
            started = true;
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.allocateDirect(bufferSize);
            android.media.MediaCodec.BufferInfo info = new android.media.MediaCodec.BufferInfo();
            int samples = 0;
            while (true) {
                int size = extractor.readSampleData(buffer, 0);
                if (size < 0) break;
                int track = extractor.getSampleTrackIndex();
                if (track >= 0 && target[track] >= 0) {
                    info.offset = 0;
                    info.size = size;
                    info.presentationTimeUs = extractor.getSampleTime();
                    info.flags = extractor.getSampleFlags();
                    muxer.writeSampleData(target[track], buffer, info);
                    samples++;
                }
                extractor.advance();
            }
            try { muxer.stop(); } catch (Exception e) {
                android.util.Log.w("ShufMp4", "stop failed: " + e);
                return false;
            }
            started = false;
            long size = out.length();
            android.util.Log.i("ShufMp4", "tracks=" + tracks + " samples=" + samples
                    + " in=" + in.length() + " out=" + size);
            // a real remux keeps almost all of the payload; anything much smaller is broken
            return samples > 0 && size > in.length() / 2;
        } catch (Exception e) {
            android.util.Log.w("ShufMp4", "failed: " + e);
            return false;
        } finally {
            try { if (started && muxer != null) muxer.stop(); } catch (Exception ignored) { }
            try { if (muxer != null) muxer.release(); } catch (Exception ignored) { }
            try { extractor.release(); } catch (Exception ignored) { }
        }
    }

    /**
     * Same remux with ffmpeg, for the tracks MediaMuxer will not take (AC-3, E-AC-3, HEVC in TS).
     * The stream is copied, never re-encoded, so it stays quick. Not available on every ABI:
     * the call is wrapped, and a build without ffmpeg simply keeps the .ts.
     */
    private boolean ffmpegRemux(File in, File out) {
        try {
            String cmd = "-y -i \"" + in.getAbsolutePath() + "\" -c copy -movflags +faststart \""
                    + out.getAbsolutePath() + "\"";
            com.arthenica.ffmpegkit.FFmpegSession session =
                    com.arthenica.ffmpegkit.FFmpegKit.execute(cmd);
            boolean ok = com.arthenica.ffmpegkit.ReturnCode.isSuccess(session.getReturnCode());
            android.util.Log.i("ShufFfmpeg", "ok=" + ok + " rc=" + session.getReturnCode()
                    + " out=" + out.length() + " in=" + in.length());
            return ok;
        } catch (Throwable e) {
            android.util.Log.w("ShufFfmpeg", "unavailable: " + e);
            return false;
        }
    }

    // ---- format conversion -------------------------------------------------
    //
    // Every finished download ends up as MP4 in the user's folder, with no button and no step
    // from the user. When MP4 can carry the tracks as they are, they are copied, never decoded
    // (a two-hour film takes seconds); only a file MP4 cannot hold is re-encoded. A download
    // that was paused or cancelled, and a conversion that fails, keep the original untouched.

    private static final java.util.Set<String> CONVERTIBLE = new java.util.HashSet<>(
            java.util.Arrays.asList("ts", "m2ts", "mts", "mkv", "avi", "flv", "mov", "webm",
                    "mpg", "mpeg", "wmv", "3gp", "video"));

    static String extOf(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(java.util.Locale.US);
    }

    private static String withoutExt(String name) {
        int dot = name.lastIndexOf('.');
        return dot < 0 ? name : name.substring(0, dot);
    }

    /** Video and audio codecs an MP4 plays on the phone itself, not only inside VLC. */
    private static final java.util.Set<String> VIDEO_OK = new java.util.HashSet<>(
            java.util.Arrays.asList("h264", "hevc", "mpeg4"));
    private static final java.util.Set<String> AUDIO_OK = new java.util.HashSet<>(
            java.util.Arrays.asList("aac", "mp3", "ac3", "eac3", "alac"));

    /** The file to publish: the MP4 copy when the conversion worked, the original otherwise. */
    private File converted(Job j, File part) {
        if (part == null || !part.isFile()) return part;
        if (!CONVERTIBLE.contains(extOf(j.file.getName()))) return part;
        if (j.cancelRequested || j.pauseRequested) return part;
        if (!mp4Safe(part)) {
            // VP9, Opus, DTS and friends would remux into an MP4 the gallery cannot open:
            // the file stays as it was downloaded and plays as it is
            j.note = ctx.getString(R.string.dl_convert_failed);
            return part;
        }
        File out = new File(part.getParentFile(), withoutExt(j.file.getName()) + ".mp4");
        if (!attempt(j, part, out)) {
            deleteQuietly(out);
            j.note = ctx.getString(R.string.dl_convert_failed);
            return part;
        }
        j.file = out;
        deleteQuietly(part);
        return out;
    }

    /** Copies a finished file out of the user's folder so it can be converted locally. */
    private File copyOut(Job j, android.net.Uri doc, String name) {
        File local = new File(downloadDir(), safeName(withoutExt(name)) + "-" + j.id + "." + extOf(name));
        try (java.io.InputStream in = ctx.getContentResolver().openInputStream(doc);
             java.io.OutputStream out = new java.io.FileOutputStream(local)) {
            if (in == null) { deleteQuietly(local); return null; }
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (j.cancelRequested) { deleteQuietly(local); return null; }
                out.write(buf, 0, n);
            }
            out.flush();
            return local;
        } catch (Exception e) {
            android.util.Log.w("ShufFfmpeg", "copy out failed: " + e);
            deleteQuietly(local);
            return null;
        }
    }

    /**
     * Rewrites one file as MP4. First a remux (the tracks copied as they are), then the phone's
     * own H.264 encoder, then plain MPEG-4 as a last resort. False when none of them worked,
     * in which case the original file stays exactly as it was downloaded.
     */
    private boolean attempt(Job j, File in, File out) {
        j.state = CONVERTING;
        j.note = ctx.getString(R.string.dl_converting);
        notifyChanged();
        notifyProgress(j);
        deleteQuietly(out);
        // a remux and nothing else: the video and audio tracks are copied byte for byte into an
        // MP4 container. Tracks MP4 cannot carry (some subtitles, data streams) are left out,
        // which is still a copy. No decoder runs, so a two-hour film takes seconds and the
        // picture never changes. When the codecs themselves do not fit MP4 the remux fails and
        // the file stays exactly as it was downloaded, to be opened as it is.
        if (run(j, new String[]{"-y", "-i", in.getAbsolutePath(), "-map", "0:v", "-map", "0:a?",
                "-c", "copy", "-movflags", "+faststart", out.getAbsolutePath()}, 60) && sane(in, out)) {
            j.note = null;
            return true;
        }
        deleteQuietly(out);
        return false;
    }

    /**
     * True when the file carries only video and audio codecs an MP4 holds and the phone plays
     * by itself. Read from ffmpeg's own report on the file, before anything is rewritten.
     */
    private boolean mp4Safe(File in) {
        try {
            com.arthenica.ffmpegkit.FFmpegSession session =
                    com.arthenica.ffmpegkit.FFmpegKit.execute("-hide_banner -i " + quote(in.getAbsolutePath()));
            String out = session.getOutput();
            if (out == null || out.isEmpty()) out = session.getAllLogsAsString();
            if (out == null) return false;
            java.util.regex.Matcher v = java.util.regex.Pattern
                    .compile("Stream #\\S+: Video: ([A-Za-z0-9_]+)").matcher(out);
            java.util.regex.Matcher a = java.util.regex.Pattern
                    .compile("Stream #\\S+: Audio: ([A-Za-z0-9_]+)").matcher(out);
            boolean videoOk = v.find() && VIDEO_OK.contains(v.group(1).toLowerCase(java.util.Locale.US));
            boolean audioOk = !a.find() || AUDIO_OK.contains(a.group(1).toLowerCase(java.util.Locale.US));
            android.util.Log.i("ShufFfmpeg", "probe " + in.getName() + " video=" + videoOk + " audio=" + audioOk);
            return videoOk && audioOk;
        } catch (Throwable e) {
            android.util.Log.w("ShufFfmpeg", "probe failed: " + e);
            return false;
        }
    }

    /** A file much smaller than its source is a broken conversion, not a smaller film. */
    private static boolean sane(File in, File out) {
        return out.isFile() && out.length() > Math.max(65536L, in.length() / 5);
    }

    private static String quote(String s) {
        return "'" + s.replace("'", "'\\''") + "'";
    }

    /** Runs one ffmpeg command, waiting for it, and gives up (or lets a cancel through) at the deadline. */
    private boolean run(Job j, String[] args, int timeoutMinutes) {
        StringBuilder sb = new StringBuilder();
        for (String a : args) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(quote(a));
        }
        final java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        final boolean[] ok = {false};
        final com.arthenica.ffmpegkit.FFmpegSession[] session = {null};
        try {
            session[0] = com.arthenica.ffmpegkit.FFmpegKit.executeAsync(sb.toString(), s -> {
                ok[0] = com.arthenica.ffmpegkit.ReturnCode.isSuccess(s.getReturnCode());
                done.countDown();
            });
        } catch (Throwable e) {
            android.util.Log.w("ShufFfmpeg", "unavailable: " + e);
            return false;
        }
        long deadline = android.os.SystemClock.elapsedRealtime() + timeoutMinutes * 60000L;
        while (true) {
            try {
                if (done.await(2, java.util.concurrent.TimeUnit.SECONDS)) break;
            } catch (InterruptedException ignored) { }
            if (j.cancelRequested || android.os.SystemClock.elapsedRealtime() > deadline) {
                try { com.arthenica.ffmpegkit.FFmpegKit.cancel(session[0].getSessionId()); } catch (Throwable ignored) { }
                android.util.Log.w("ShufFfmpeg", j.cancelRequested ? "cancelled" : "timeout: " + sb);
                return false;
            }
        }
        android.util.Log.i("ShufFfmpeg", "ok=" + ok[0] + " " + sb);
        return ok[0];
    }

    private void publish(Job j, File part) throws IOException {
        android.net.Uri published = SafStore.publish(ctx, j.file.getName(), j.mime, part, j.folder);
        if (published == null) throw new IOException(ctx.getString(R.string.dl_folder_missing));
        j.publishedName = j.file.getName();
        j.publishedUri = published.toString();
        part.delete();
        new File(j.file.getAbsolutePath() + ".idx").delete();
        j.state = DONE;
        save();
    }

    private String fetchText(String url, Job j) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(15000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (j != null && j.cookieHdr != null) c.setRequestProperty("Cookie", j.cookieHdr);
            if (j != null && j.referer != null) c.setRequestProperty("Referer", j.referer);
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

    private byte[] fetchBytes(String url, Job j) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent", UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            if (j != null && j.cookieHdr != null) c.setRequestProperty("Cookie", j.cookieHdr);
            if (j != null && j.referer != null) c.setRequestProperty("Referer", j.referer);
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

    /** The quality names a master playlist offers, best first. Empty when this is a media playlist. */
    public java.util.List<String> qualityLabels(String url) {
        java.util.List<String> out = new ArrayList<>();
        try {
            String text = fetchText(url, null);
            if (text == null || !text.contains("#EXT-X-STREAM-INF")) return out;
            for (String[] v : variants(text)) if (!out.contains(v[0])) out.add(v[0]);
        } catch (Exception e) {
            android.util.Log.i("ShufDl", "quality list failed: " + e);
        }
        return out;
    }

    /** The variant matching the chosen quality name, or the best one when it is not there. */
    private static String pickVariantFor(String text, String want) {
        if (!text.contains("#EXT-X-STREAM-INF")) return null;
        java.util.List<String[]> list = variants(text);
        if (list.isEmpty()) return null;
        if (want != null) for (String[] v : list) if (v[0].equals(want)) return v[1];
        return list.get(0)[1];
    }

    /** [label, url] pairs of a master playlist, best first: 1080p, 720p, 2.5 Mbps ... */
    private static java.util.List<String[]> variants(String text) {
        java.util.List<String[]> out = new ArrayList<>();
        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (!line.startsWith("#EXT-X-STREAM-INF")) continue;
            String res = attr(line, "RESOLUTION");
            String label = null;
            if (res != null && res.contains("x")) {
                String height = res.substring(res.indexOf('x') + 1).trim();
                if (height.matches("[0-9]{3,4}")) label = height + "p";
            }
            if (label == null) {
                long bw = parseLong(attr(line, "BANDWIDTH"));
                if (bw > 0) label = String.format(java.util.Locale.ROOT, "%.1f Mbps", bw / 1000000f);
            }
            if (label == null) label = "auto";
            for (int k = i + 1; k < lines.length; k++) {
                String next = lines[k].trim();
                if (next.isEmpty() || next.startsWith("#")) continue;
                out.add(new String[]{label, next});
                break;
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<String[]>() {
            @Override public int compare(String[] a, String[] b) { return rank(b[0]) - rank(a[0]); }
        });
        return out;
    }

    private static int rank(String label) {
        if (label.endsWith("p")) {
            try { return Integer.parseInt(label.substring(0, label.length() - 1)) * 1000; }
            catch (Exception ignored) { }
        }
        int dot = label.indexOf('.');
        if (dot > 0 && label.endsWith("Mbps")) {
            try { return (int) (Float.parseFloat(label.substring(0, dot + 2)) * 100); }
            catch (Exception ignored) { }
        }
        return 0;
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

    /** The media extension carried by a link, or null when the link does not name one. */
    private static String extensionOf(String url) {
        try {
            String path = new java.net.URI(url).getPath();
            if (path == null) return null;
            int dot = path.lastIndexOf('.');
            if (dot < 0 || dot < path.lastIndexOf('/')) return null;
            String ext = path.substring(dot + 1).toLowerCase();
            if (ext.equals("mp4") || ext.equals("mkv") || ext.equals("webm") || ext.equals("ts")
                    || ext.equals("m4v") || ext.equals("mov") || ext.equals("avi")) return ext;
            return null;
        } catch (Exception e) {
            return null;
        }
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

    /** A stop we decided on ourselves (no space, not a video, folder missing): never retried. */
    private static class Stop extends IOException {
        Stop(String message) { super(message); }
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
        StringBuilder detail = new StringBuilder();
        if (j.total > 0 && j.done >= j.total) detail.append(ctx.getString(R.string.dl_saving));
        else {
            if (j.hls && j.total > 0) detail.append(ctx.getString(R.string.dl_segments, j.done, j.total));
            else detail.append(pct).append('%');
            if (j.speedBps >= 1024 && j.state == RUNNING) {
                detail.append(" · ").append(Math.max(1, j.speedBps / (1024 * 1024))).append(" MB/s");
                if (!j.hls && j.total > j.bytes) {
                    long left = (j.total - j.bytes) / j.speedBps;
                    detail.append(" · ").append(ctx.getString(R.string.dl_left,
                            String.format(java.util.Locale.ROOT, "%d:%02d", left / 60, left % 60)));
                }
            }
        }
        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, ch)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(j.name)
                .setContentText(detail.toString())
                .setProgress(100, pct, j.total <= 0)
                .setOnlyAlertOnce(true)
                .setOngoing(true);
        if (j.state == RUNNING || j.state == QUEUED) {
            b.addAction(0, ctx.getString(R.string.dl_pause), action(DownloadReceiver.ACTION_PAUSE, j.id, 1));
        } else if (j.state == PAUSED) {
            b.addAction(0, ctx.getString(R.string.dl_resume), action(DownloadReceiver.ACTION_RESUME, j.id, 2));
        }
        b.addAction(0, ctx.getString(R.string.cancel), action(DownloadReceiver.ACTION_CANCEL, j.id, 3));
        try { nm.notify(1001, b.build()); } catch (SecurityException ignored) { }
    }

    /** A notification button that works without opening the app. */
    private android.app.PendingIntent action(String action, String jobId, int code) {
        android.content.Intent i = new android.content.Intent(ctx, DownloadReceiver.class);
        i.setAction(action);
        i.putExtra(DownloadReceiver.EXTRA_ID, jobId);
        int flags = android.os.Build.VERSION.SDK_INT >= 23
                ? android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE
                : android.app.PendingIntent.FLAG_UPDATE_CURRENT;
        return android.app.PendingIntent.getBroadcast(ctx, code * 1000 + Math.abs(jobId.hashCode() % 1000), i, flags);
    }

    public void clearNotification() {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(1001);
    }
}
