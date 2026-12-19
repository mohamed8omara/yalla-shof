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

    /**
     * Finds a file in the chosen folder by its name. Used when the uri we stored at publish
     * time is no longer usable, so a finished download stays playable.
     */
    public static Uri find(Context ctx, String name, String subfolder) {
        Uri tree = tree(ctx);
        if (tree == null || name == null || name.isEmpty()) return null;
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        if (subfolder != null && !subfolder.isEmpty()) {
            Uri dir = find(ctx, subfolder);
            if (dir != null) parent = dir;
        }
        try {
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree,
                    DocumentsContract.getDocumentId(parent));
            try (android.database.Cursor c = ctx.getContentResolver().query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                while (c != null && c.moveToNext()) {
                    String display = c.getString(1);
                    if (display == null) continue;
                    if (display.equals(name) || display.replaceAll("\\([0-9]+\\)", "").trim().equals(name))
                        return DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0));
                }
            }
        } catch (Exception ignored) { }
        return null;
    }

    public static Uri find(Context ctx, String name) {
        Uri tree = tree(ctx);
        if (tree == null || name == null || name.isEmpty()) return null;
        ContentResolver resolver = ctx.getContentResolver();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree,
                DocumentsContract.getTreeDocumentId(tree));
        android.database.Cursor c = null;
        try {
            c = resolver.query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null);
            if (c == null) return null;
            while (c.moveToNext()) {
                if (name.equals(c.getString(1)))
                    return DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0));
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) try { c.close(); } catch (Exception ignored) { }
        }
        return null;
    }

    /** The download folder itself, so the user can open it in the phone's file manager. */
    public static Uri folder(Context ctx) {
        Uri tree = tree(ctx);
        if (tree == null) return null;
        return DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
    }

    /** Copies the finished part file into the user's folder; returns the new file or null. */
    public static Uri publish(Context ctx, String fileName, String mime, File source) {
        return publish(ctx, fileName, mime, source, null);
    }

    /**
     * Same, but inside a named subfolder of the chosen folder (the way a download manager keeps
     * films and episodes apart). The subfolder is created once and reused.
     */
    public static Uri publish(Context ctx, String fileName, String mime, File source, String subfolder) {
        Uri target = create(ctx, fileName, mime, source, subfolder);
        return target;
    }

    private static Uri create(Context ctx, String fileName, String mime, File source, String subfolder) {
        Uri tree = tree(ctx);
        if (tree == null) return null;
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        if (subfolder != null && !subfolder.isEmpty()) {
            Uri dir = find(ctx, subfolder);
            if (dir == null) {
                try {
                    dir = DocumentsContract.createDocument(ctx.getContentResolver(), parent,
                            DocumentsContract.Document.MIME_TYPE_DIR, subfolder);
                } catch (Exception ignored) {
                }
            }
            if (dir != null) parent = dir;
        }
        ContentResolver resolver = ctx.getContentResolver();
        String type = mime == null || mime.isEmpty() ? "application/octet-stream" : mime;
        try {
            Uri target = DocumentsContract.createDocument(resolver, parent, type, fileName);
            if (target == null) return null;
            try (InputStream in = new FileInputStream(source); OutputStream out = resolver.openOutputStream(target, "w")) {
                if (out == null) return null;
                byte[] buffer = new byte[65536];
                int read;
                while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
                out.flush();
            }
            return target;
        } catch (SecurityException e) {
            clear(ctx);
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    /** Kept for the old call shape: copies into the folder root. */
    private static Uri publishRoot(Context ctx, String fileName, String mime, File source) {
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
            return target;
        } catch (SecurityException e) {
            clear(ctx);   // the grant was revoked: ask for a folder again next time
            return null;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Creates the document a running download writes into, inside the folder the user picked
     * (or its films/series subfolder). The file is visible in the phone's file manager from
     * the first byte, which is the whole point: no hidden temporary copy.
     */
    public static Uri createFile(Context ctx, String fileName, String mime, String subfolder) {
        Uri tree = tree(ctx);
        if (tree == null) return null;
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        if (subfolder != null && !subfolder.isEmpty()) {
            Uri dir = find(ctx, subfolder);
            if (dir == null) {
                try {
                    dir = DocumentsContract.createDocument(ctx.getContentResolver(), parent,
                            DocumentsContract.Document.MIME_TYPE_DIR, subfolder);
                } catch (Exception ignored) { }
            }
            if (dir != null) parent = dir;
        }
        try {
            return DocumentsContract.createDocument(ctx.getContentResolver(), parent,
                    mime == null || mime.isEmpty() ? "application/octet-stream" : mime, fileName);
        } catch (SecurityException e) {
            clear(ctx);
            return null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Appends to a document without truncating it: how a resumed download carries on. */
    public static java.io.OutputStream openAppend(Context ctx, Uri doc) {
        try {
            return ctx.getContentResolver().openOutputStream(doc, "wa");
        } catch (Exception e) {
            return null;
        }
    }

    /** Bytes already in the document, or -1 when it is gone or unreadable. */
    public static long size(Context ctx, Uri doc) {
        if (doc == null) return -1;
        try (android.database.Cursor c = ctx.getContentResolver().query(doc,
                new String[]{DocumentsContract.Document.COLUMN_SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) return c.getLong(0);
        } catch (Exception ignored) { }
        return -1;
    }

    public static Uri rename(Context ctx, Uri doc, String newName) {
        try {
            return DocumentsContract.renameDocument(ctx.getContentResolver(), doc, newName);
        } catch (Exception e) {
            return null;
        }
    }

    public static void delete(Context ctx, Uri doc) {
        if (doc == null) return;
        try { DocumentsContract.deleteDocument(ctx.getContentResolver(), doc); } catch (Exception ignored) { }
    }

    /**
     * Removes every leftover document with this name (and the " (1)", " (2)" copies a provider
     * makes when a name is taken), so a restarted download never piles up stray part files.
     */
    public static void deleteStale(Context ctx, String fileName, String subfolder) {
        Uri tree = tree(ctx);
        if (tree == null || fileName == null) return;
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        if (subfolder != null && !subfolder.isEmpty()) {
            Uri dir = find(ctx, subfolder);
            if (dir != null) parent = dir;
        }
        String base = fileName.replaceAll("\\([0-9]+\\)", "").trim();
        String stem = base.endsWith(".part") ? base.substring(0, base.length() - 5) : base;
        try {
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree,
                    DocumentsContract.getDocumentId(parent));
            try (android.database.Cursor c = ctx.getContentResolver().query(children, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
                while (c != null && c.moveToNext()) {
                    String name = c.getString(1);
                    if (name == null) continue;
                    String clean = name.replaceAll("\\([0-9]+\\)", "").trim();
                    if (clean.equals(base) || (clean.startsWith(stem) && clean.endsWith(".part"))) {
                        Uri doc = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0));
                        try { DocumentsContract.deleteDocument(ctx.getContentResolver(), doc); } catch (Exception ignored) { }
                    }
                }
            }
        } catch (Exception ignored) { }
    }
}
