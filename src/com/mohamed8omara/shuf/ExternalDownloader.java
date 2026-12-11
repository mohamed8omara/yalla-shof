package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;

import java.util.Collection;
import java.util.List;

/**
 * Hands a download to an app the user picked instead of saving it inside يلا نشوف.
 *
 * The link sent is the real stream link the panel gave us, and nothing is written to the
 * app's own download list: the file is not being downloaded here. Before sending, the app
 * is checked to exist and to accept the link, so a wrong package name is reported to the
 * user instead of silently losing the download.
 */
final class ExternalDownloader {

    /** Known download managers. Each id was checked against the app's own published package name. */
    static final String[][] KNOWN = {
        {"YTDLnis", "com.deniscerri.ytdl"},
        {"1DM", "idm.internet.download.manager"},
        {"ADM", "com.dv.adm"},
        {"FDM", "org.freedownloadmanager.fdm"},
    };

    static final int SENT = 0, NOT_CHOSEN = 1, NOT_INSTALLED = 2, NOT_ACCEPTED = 3;

    private ExternalDownloader() { }

    static String nameOf(Context c, String pkg) {
        if (pkg == null || pkg.trim().isEmpty()) return "";
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getPackageInfo(pkg.trim(), 0).applicationInfo));
        } catch (Exception e) {
            return pkg.trim();
        }
    }

    /** The intents a download manager can take a link with, in the order we try them. */
    private static Intent[] candidates(String url) {
        Uri uri = Uri.parse(url);
        Intent view = new Intent(Intent.ACTION_VIEW, uri);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, url);
        return new Intent[]{view, send};
    }

    private static boolean accepted(Activity a, Intent intent, String pkg) {
        intent.setPackage(pkg);
        List<ResolveInfo> list = a.getPackageManager().queryIntentActivities(intent, 0);
        return list != null && !list.isEmpty();
    }

    private static boolean installed(Activity a, String pkg) {
        try {
            a.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Sends every item's real link to the chosen app. Returns one of the status codes above. */
    static int send(Activity activity, Collection<Channel> items, String pkg) {
        if (pkg == null || pkg.trim().isEmpty()) return NOT_CHOSEN;
        pkg = pkg.trim();
        Intent usable = null;
        for (Intent intent : candidates("http://example.com/")) {
            // the same shape of intent the real link will use
            if (accepted(activity, intent, pkg)) { usable = intent; break; }
        }
        if (usable == null) return installed(activity, pkg) ? NOT_ACCEPTED : NOT_INSTALLED;
        for (Channel c : items) {
            if (c.url == null) continue;
            Intent intent = usable.getAction().equals(Intent.ACTION_SEND)
                ? candidates(c.url)[1] : candidates(c.url)[0];
            intent.setPackage(pkg);
            try {
                activity.startActivity(intent);
            } catch (Exception e) {
                return installed(activity, pkg) ? NOT_ACCEPTED : NOT_INSTALLED;
            }
        }
        return SENT;
    }

    static void explain(Activity activity, int status, String pkg) {
        int text;
        String name = nameOf(activity, pkg);
        switch (status) {
            case NOT_CHOSEN:
                android.widget.Toast.makeText(activity, activity.getString(R.string.ext_not_chosen),
                        android.widget.Toast.LENGTH_LONG).show();
                return;
            case NOT_INSTALLED:
                text = R.string.ext_not_installed;
                break;
            case NOT_ACCEPTED:
                text = R.string.ext_not_accepted;
                break;
            default:
                return;
        }
        android.widget.Toast.makeText(activity, activity.getString(text, name),
                android.widget.Toast.LENGTH_LONG).show();
    }
}
