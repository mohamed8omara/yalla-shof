package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Turns a selection into downloads. If the user never picked a download folder, the folder
 * picker opens right away with a short explanation instead of failing later with an error:
 * the permission is asked once, stored, and reused for every download after that.
 *
 * What cannot be downloaded is said plainly and for the right reason: a live channel has no
 * file to save, a series is a folder of episodes, and anything else is a link that is not a
 * video file at all. Movies and episodes are never refused for being "live".
 */
final class DownloadSelection {
    static final int REQUEST_FOLDER = 42;
    private static final List<Channel> pending = new ArrayList<>();
    private static int pendingReason = Downloader.OK;

    private DownloadSelection() { }

    static void enqueue(Activity activity, Collection<Channel> items) {
        List<Channel> supported = new ArrayList<>();
        int reason = Downloader.OK;
        for (Channel c : items) {
            int why = Downloader.check(c);
            if (why == Downloader.OK) supported.add(c);
            else if (reason == Downloader.OK) reason = why;
        }
        if (supported.isEmpty()) {
            explain(activity, reason);
            return;
        }
        Store store = Store.get(activity);
        if (store.externalDownloader()) {
            String pkg = store.externalPackage();
            int status = ExternalDownloader.send(activity, supported, pkg);
            if (status == ExternalDownloader.SENT) {
                android.widget.Toast.makeText(activity,
                        activity.getString(R.string.ext_sent, ExternalDownloader.nameOf(activity, pkg)),
                        android.widget.Toast.LENGTH_SHORT).show();
            } else {
                ExternalDownloader.explain(activity, status, pkg);
            }
            return;   // nothing is recorded here: the file is not downloaded in this app
        }
        if (SafStore.tree(activity) == null) {
            pending.clear();
            pending.addAll(supported);
            pendingReason = reason;
            askForFolder(activity);
            return;
        }
        start(activity, supported, items.size(), reason);
    }

    private static void explain(Activity activity, int reason) {
        int text = reason == Downloader.NO_LIVE ? R.string.dl_live_only
                 : reason == Downloader.NO_SERIES ? R.string.dl_series_folder
                 : R.string.dl_direct_only;
        android.widget.Toast.makeText(activity, activity.getString(text),
                android.widget.Toast.LENGTH_LONG).show();
    }

    private static void askForFolder(final Activity activity) {
        new AlertDialog.Builder(activity)
                .setTitle(R.string.dl_perm_title)
                .setMessage(R.string.dl_perm_body)
                .setPositiveButton(R.string.dl_perm_ok, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        activity.startActivityForResult(SafStore.picker(), REQUEST_FOLDER);
                    }
                })
                .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        pending.clear();
                        pendingReason = Downloader.OK;
                    }
                })
                .setCancelable(false)
                .show();
    }

    /** Host activities call this from onActivityResult; true when the result was ours. */
    static boolean onPickerResult(Activity activity, int request, int result, Intent data) {
        if (request != REQUEST_FOLDER) return false;
        if (result == Activity.RESULT_OK && data != null && data.getData() != null) {
            SafStore.remember(activity, data.getData());
            List<Channel> items = new ArrayList<>(pending);
            int reason = pendingReason;
            pending.clear();
            pendingReason = Downloader.OK;
            start(activity, items, items.size(), reason);
        } else {
            pending.clear();
            pendingReason = Downloader.OK;
            android.widget.Toast.makeText(activity, activity.getString(R.string.dl_no_folder),
                    android.widget.Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    /**
     * Before anything is queued, a link that is a master playlist is asked what it offers, so the
     * quality is the user's choice instead of "whatever is biggest". One fetch, off the UI thread;
     * a plain media playlist or a plain file goes straight through.
     */
    private static void start(final Activity activity, final List<Channel> items, final int requested, final int reason) {
        Channel probe = null;
        for (Channel c : items) if (Downloader.supports(c)) { probe = c; break; }
        if (probe == null || probe.url == null || !probe.url.startsWith("http")) {
            startWith(activity, items, requested, reason, null);
            return;
        }
        final String url = probe.url;
        final Downloader downloader = Downloader.get(activity);
        new Thread(new Runnable() {
            @Override public void run() {
                final List<String> labels = downloader.qualityLabels(url);
                activity.runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (activity.isFinishing() || labels.size() < 2) {
                            startWith(activity, items, requested, reason, null);
                            return;
                        }
                        final String[] options = new String[labels.size() + 1];
                        options[0] = activity.getString(R.string.dl_quality_auto);
                        for (int i = 0; i < labels.size(); i++) options[i + 1] = labels.get(i);
                        new AlertDialog.Builder(activity)
                                .setTitle(R.string.dl_quality_title)
                                .setItems(options, new DialogInterface.OnClickListener() {
                                    @Override public void onClick(DialogInterface d, int which) {
                                        startWith(activity, items, requested, reason,
                                                which == 0 ? null : labels.get(which - 1));
                                    }
                                })
                                .setCancelable(true)
                                .show();
                    }
                });
            }
        }).start();
    }

    private static void startWith(Activity activity, List<Channel> items, int requested, int reason, String quality) {
        int n = 0;
        Downloader downloader = Downloader.get(activity);
        for (Channel c : items) {
            if (!Downloader.supports(c)) continue;
            String name = c.downloadName != null && !c.downloadName.trim().isEmpty() ? c.downloadName : c.name;
            Downloader.Job job = downloader.enqueue(name, c.url, null,
                    c.episode ? activity.getString(R.string.dl_folder_series)
                              : activity.getString(R.string.dl_folder_movies));
            job.quality = quality;
            n++;
        }
        if (n == 0) {
            explain(activity, reason == Downloader.OK ? Downloader.NO_FILE : reason);
            return;
        }
        String text = activity.getString(R.string.dl_added, n);
        if (n < requested) {
            int rest = reason == Downloader.NO_LIVE ? R.string.dl_live_only
                     : reason == Downloader.NO_SERIES ? R.string.dl_series_folder
                     : R.string.dl_direct_only;
            text += "\n" + activity.getString(rest);
        }
        android.widget.Toast.makeText(activity, text, android.widget.Toast.LENGTH_SHORT).show();
        if (android.os.Build.VERSION.SDK_INT >= 33 && activity.checkSelfPermission(
            android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            activity.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 714);
    }
}
