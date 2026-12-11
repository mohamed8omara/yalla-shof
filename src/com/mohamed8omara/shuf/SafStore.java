package com.mohamed8omara.shuf;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Downloads land in a folder the user picks with the system folder picker (Storage Access
 * Framework), so the file shows up in their own Files app on Android 7 and 11+ without any
 * storage permission. Nothing here writes outside the folder the user granted.
 */
public final class SafStore {
    private static final String KEY = "download_tree";
    private static final String KEY_LABEL = "download_tree_label";

    private SafStore() { }

    public static Intent picker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        return intent;
    }

    public static void remember(Context ctx, Uri tree) {
        if (tree == null) return;
        try {
            ctx.getContentResolver().takePersistableUriPermission(tree,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // The grant is not persistable on some providers; the session grant still works.
        }
        prefs(ctx).edit().putString(KEY, tree.toString()).putString(KEY_LABEL, labelOf(ctx, tree)).apply();
    }

    public static boolean has(Context ctx) {
        return tree(ctx) != null;
    }

    /** Drops the remembered folder, so the next download asks for one again. */
    public static void clear(Context ctx) {
        prefs(ctx).edit().remove(KEY).remove(KEY_LABEL).apply();
    }

    public static Uri tree(Context ctx) {
        String value = prefs(ctx).getString(KEY, null);
        return value == null ? null : Uri.parse(value);
    }

    public static String label(Context ctx) {
        return prefs(ctx).getString(KEY_LABEL, null);
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences("shuf", Context.MODE_PRIVATE);
    }

    private static String labelOf(Context ctx, Uri tree) {
        try {
            Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
            try (Cursor c = ctx.getContentResolver().query(doc,
                    new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                if (c != null && c.moveToFirst()) return c.getString(0);
            }
        } catch (Exception ignored) {
            // fall through to the last path segment
        }
        String last = tree.getLastPathSegment();
        return last == null ? tree.toString() : last.substring(last.indexOf(':') + 1);
    }

    /** Copies the finished part file into the user's folder; returns the visible file name or null. */
    public static String publish(Context ctx, String fileName, String mime, File source) {
        Uri tree = tree(ctx);
        if (tree == null) return null;
        ContentResolver resolver = ctx.getContentResolver();
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        String type = mime == null || mime.isEmpty() ? "application/octet-stream" : mime;
        String displayName = fileName;
        try {
            Uri target = DocumentsContract.createDocument(resolver, parent, type, displayName);
            if (target == null) return null;
            try (InputStream in = new FileInputStream(source); OutputStream out = resolver.openOutputStream(target, "w")) {
                if (out == null) return null;
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
                out.flush();
            }
            return displayName;
        } catch (SecurityException e) {
            clear(ctx);   // the grant was revoked: ask for a folder again next time
            return null;
        } catch (IOException e) {
            return null;
        }
    }
}
