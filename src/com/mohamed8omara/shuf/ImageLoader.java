package com.mohamed8omara.shuf;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small logo loader: memory cache plus a bounded thread pool, no external library. */
public final class ImageLoader {
    private static ImageLoader inst;
    private final LruCache<String, Bitmap> cache;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());

    private ImageLoader() {
        int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
        cache = new LruCache<String, Bitmap>(maxKb) {
            @Override protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount() / 1024;
            }
        };
    }

    public static synchronized ImageLoader get() {
        if (inst == null) inst = new ImageLoader();
        return inst;
    }

    /** Told when a logo could not be fetched, so the caller can show its own fallback. */
    public interface OnFail { void onFail(); }

    public void load(final String url, final ImageView view, final int fallback) {
        load(url, view, fallback, null);
    }

    public void load(final String url, final ImageView view, final int fallback, final OnFail onFail) {
        if (url == null || url.isEmpty()) {
            view.setImageResource(fallback);
            if (onFail != null) onFail.onFail();
            return;
        }
        Bitmap hit = cache.get(url);
        if (hit != null) {
            view.setImageBitmap(hit);
            return;
        }
        view.setImageResource(fallback);
        view.setTag(url);
        pool.execute(new Runnable() {
            @Override public void run() {
                final Bitmap bmp = fetch(url);
                if (bmp == null) {
                    if (onFail != null) main.post(new Runnable() {
                        @Override public void run() {
                            if (url.equals(view.getTag())) onFail.onFail();
                        }
                    });
                    return;
                }
                cache.put(url, bmp);
                main.post(new Runnable() {
                    @Override public void run() {
                        if (url.equals(view.getTag())) view.setImageBitmap(bmp);
                    }
                });
            }
        });
    }

    private Bitmap fetch(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(12000);
            c.setRequestProperty("User-Agent", Http.UA);
            c.setInstanceFollowRedirects(true);
            if (c.getResponseCode() >= 400) return null;
            InputStream in = c.getInputStream();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            byte[] data = readAll(in, 3 * 1024 * 1024);
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= 220 && o.outHeight / (sample * 2) >= 120) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o2);
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static byte[] readAll(InputStream in, int max) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        int total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > max) break;
            bos.write(buf, 0, n);
        }
        in.close();
        return bos.toByteArray();
    }
}
