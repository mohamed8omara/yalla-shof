package com.mohamed8omara.shuf;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import androidx.core.app.NotificationCompat;

/**
 * Keeps the download queue running while the app is in the background or the screen is off.
 *
 * The queue works on a thread inside this process, and Android freezes or kills a background
 * process that has no foreground service: that is why a download stopped the moment the user
 * left the app. The service holds the process up and shows the ongoing notification; the
 * progress updates come from the same notification id, so the row the user sees keeps moving.
 */
public class DownloadService extends Service {

    static final int NOTIF_ID = 1001;
    static final String CHANNEL = "shuf_downloads";
    private PowerManager.WakeLock lock;

    /** Called by the queue when it starts working; safe to call when it is already running. */
    static void start(Context c) {
        Intent i = new Intent(c, DownloadService.class);
        try {
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
            else c.startService(i);
        } catch (Exception ignored) { }
    }

    /** Called when the queue has nothing left to do. */
    static void stop(Context c) {
        try { c.stopService(new Intent(c, DownloadService.class)); } catch (Exception ignored) { }
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "shuf:downloads");
            lock.setReferenceCounted(false);
            try { lock.acquire(); } catch (Exception ignored) { }
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIF_ID, build());
        return START_STICKY;
    }

    @Override public void onDestroy() {
        if (lock != null && lock.isHeld()) {
            try { lock.release(); } catch (Exception ignored) { }
        }
        super.onDestroy();
    }

    private Notification build() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "التحميلات", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(c);
        }
        Intent open = new Intent(this, DownloadsActivity.class);
        int flags = Build.VERSION.SDK_INT >= 23
                ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                : PendingIntent.FLAG_UPDATE_CURRENT;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags);
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(getString(R.string.downloads))
                .setContentText(getString(R.string.dl_bg_running))
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }
}
