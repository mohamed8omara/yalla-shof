package com.mohamed8omara.shuf;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * The buttons on the download notification. A download manager is controlled from outside the
 * app: pause, carry on, or cancel without opening anything.
 */
public class DownloadReceiver extends BroadcastReceiver {
    public static final String ACTION_PAUSE = "com.mohamed8omara.shuf.DL_PAUSE";
    public static final String ACTION_RESUME = "com.mohamed8omara.shuf.DL_RESUME";
    public static final String ACTION_CANCEL = "com.mohamed8omara.shuf.DL_CANCEL";
    public static final String EXTRA_ID = "job_id";

    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String id = intent.getStringExtra(EXTRA_ID);
        if (id == null) return;
        Downloader dl = Downloader.get(context);
        switch (intent.getAction()) {
            case ACTION_PAUSE: dl.pause(id); break;
            case ACTION_RESUME: dl.resume(id); break;
            case ACTION_CANCEL: dl.cancel(id); break;
        }
    }
}
