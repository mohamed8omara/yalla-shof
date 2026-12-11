package com.mohamed8omara.shuf;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Player screenshots go into the phone's own gallery folder, not the app's private data:
 * Pictures/YallaNshof. On Android 10+ through MediaStore (with IS_PENDING while the file is
 * being written); on Android 7-9 by writing the file and asking the media scanner to index it.
 */
final class Gallery {
    static final String FOLDER = "YallaNshof";

    private Gallery() { }

    /** True on Android 7-9 before the user allows writing pictures to shared storage. */
    static boolean needsPermission(Context ctx) {
        return Build.VERSION.SDK_INT < 29 && ctx.checkSelfPermission(
                android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    /** Returns where the picture went ("Pictures/YallaNshof/name"), or null if it could not be saved. */
    static String save(Context ctx, Bitmap bmp, String name) {
        return Build.VERSION.SDK_INT >= 29 ? saveModern(ctx, bmp, name) : saveLegacy(ctx, bmp, name);
    }

    private static String saveModern(Context ctx, Bitmap bmp, String name) {
        ContentResolver resolver = ctx.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/" + FOLDER);
        values.put(MediaStore.Images.Media.IS_PENDING, 1);
        Uri uri = null;
        try {
            uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) return null;
            try (OutputStream out = resolver.openOutputStream(uri)) {
                if (out == null) return null;
                if (!bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)) return null;
                out.flush();
            }
            ContentValues ready = new ContentValues();
            ready.put(MediaStore.Images.Media.IS_PENDING, 0);
            resolver.update(uri, ready, null, null);
            return Environment.DIRECTORY_PICTURES + "/" + FOLDER + "/" + name;
        } catch (Exception e) {
            if (uri != null) {
                try { resolver.delete(uri, null, null); } catch (Exception ignored) { }
            }
            return null;
        }
    }

    private static String saveLegacy(Context ctx, Bitmap bmp, String name) {
        try {
            File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_PICTURES), FOLDER);
            if (!dir.exists() && !dir.mkdirs()) return null;
            File out = new File(dir, name);
            try (FileOutputStream fos = new FileOutputStream(out)) {
                if (!bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)) return null;
            }
            MediaScannerConnection.scanFile(ctx, new String[]{out.getAbsolutePath()},
                    new String[]{"image/jpeg"}, null);
            return Environment.DIRECTORY_PICTURES + "/" + FOLDER + "/" + name;
        } catch (Exception e) {
            return null;
        }
    }
}
