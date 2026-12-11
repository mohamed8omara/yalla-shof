package com.mohamed8omara.shuf;

final class PlaylistSession {
    private static String lastId;
    private static java.lang.ref.WeakReference<Store.Playlist> playlist;
    static synchronized void set(String id, Store.Playlist p) {
        lastId = id;
        playlist = new java.lang.ref.WeakReference<>(p);
    }
    static synchronized Store.Playlist get(String id) {
        return id.equals(lastId) && playlist != null ? playlist.get() : null;
    }
}
