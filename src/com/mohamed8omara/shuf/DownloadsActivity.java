package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Download queue: one job at a time, resume with Range, cancel and retry by tap. */
public class DownloadsActivity extends Activity implements Downloader.Listener {

    private Downloader dl;
    private ListView list;
    private Adapter adapter;
    private TextView empty;
    private TextView resumeRow;
    private Downloader.Job resumeTarget;
    private boolean selMode;
    private final java.util.LinkedHashSet<String> sel = new java.util.LinkedHashSet<>();
    private LinearLayout selBar;
    private LinearLayout bulkRow;
    private TextView selCount;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        dl = Downloader.get(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.bg));
        // the queue is Arabic-first: force RTL from the code, not from the device locale
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(this);
        title.setText(R.string.downloads);
        title.setTextColor(getResources().getColor(R.color.text));
        title.setTextSize(20);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);
        TextView close = new TextView(this);
        close.setText(R.string.back);
        close.setTextColor(getResources().getColor(R.color.accent));
        close.setTextSize(14);
        close.setPadding(dp(10), dp(6), dp(10), dp(6));
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        TextView linkBtn = new TextView(this);
        linkBtn.setText(R.string.dl_link);
        linkBtn.setTextColor(getResources().getColor(R.color.accent));
        linkBtn.setTextSize(14);
        linkBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        linkBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { addFromLink(); }
        });
        head.addView(linkBtn);
        head.addView(close);
        root.addView(head);

        // selection mode: long-press any row to pick several and act on all of them
        selBar = new LinearLayout(this);
        selBar.setOrientation(LinearLayout.VERTICAL);
        selBar.setBackgroundResource(R.drawable.bg_card);
        selBar.setPadding(dp(10), dp(8), dp(10), dp(8));
        selBar.setVisibility(View.GONE);
        LinearLayout selTop = new LinearLayout(this);
        selTop.setOrientation(LinearLayout.HORIZONTAL);
        selTop.setGravity(Gravity.CENTER_VERTICAL);
        TextView selExit = new TextView(this);
        selExit.setText("\u2715");
        selExit.setTextColor(getResources().getColor(R.color.accent));
        selExit.setTextSize(18);
        selExit.setPadding(dp(8), dp(2), dp(8), dp(2));
        selExit.setContentDescription(getString(R.string.dl_sel_exit));
        selExit.setOnClickListener(v -> exitSelect());
        selTop.addView(selExit);
        selCount = new TextView(this);
        selCount.setTextColor(getResources().getColor(R.color.text));
        selCount.setTextSize(15);
        selCount.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selTop.addView(selCount);
        TextView all = new TextView(this);
        all.setText(R.string.dl_select_all);
        all.setTextColor(getResources().getColor(R.color.accent));
        all.setTextSize(14);
        all.setPadding(dp(8), dp(4), dp(8), dp(4));
        all.setOnClickListener(v -> {
            sel.clear();
            for (Downloader.Job j : dl.visibleJobs()) sel.add(j.id);
            refreshSel();
        });
        selTop.addView(all);
        selBar.addView(selTop);

        LinearLayout selActions = new LinearLayout(this);
        selActions.setOrientation(LinearLayout.HORIZONTAL);
        selActions.setPadding(0, dp(6), 0, 0);
        selActions.addView(selAction(R.string.delete, v -> {
            List<String> ids = new ArrayList<>(sel);
            for (String id : ids) dl.removeAny(id);
            Ui.toast(this, getString(R.string.dl_delete_n, Ui.arabic(String.valueOf(ids.size()))));
            exitSelect();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selActions.addView(selAction(R.string.dl_pause, v -> {
            for (String id : new ArrayList<>(sel)) dl.pause(id);
            exitSelect();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selActions.addView(selAction(R.string.cancel, v -> {
            for (String id : new ArrayList<>(sel)) dl.cancel(id);
            exitSelect();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selActions.addView(selAction(R.string.retry, v -> {
            for (String id : new ArrayList<>(sel)) dl.retry(id);
            exitSelect();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        selBar.addView(selActions);
        root.addView(selBar);

        // the whole queue in one tap: stop everything, carry on, or tidy the finished rows away
        LinearLayout bulk = new LinearLayout(this);
        bulkRow = bulk;
        bulk.setOrientation(LinearLayout.HORIZONTAL);
        bulk.setPadding(0, dp(6), 0, dp(6));
        bulk.addView(bulkButton(R.string.dl_pause_all, new View.OnClickListener() {
            @Override public void onClick(View v) { dl.pauseAll(); refreshResumeRow(); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bulk.addView(bulkButton(R.string.dl_resume_all, new View.OnClickListener() {
            @Override public void onClick(View v) { dl.resumeAll(); refreshResumeRow(); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bulk.addView(bulkButton(R.string.dl_clear_done, new View.OnClickListener() {
            @Override public void onClick(View v) { dl.clearFinished(); refreshResumeRow(); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        root.addView(bulk);

        resumeRow = new TextView(this);
        resumeRow.setTextColor(getResources().getColor(R.color.text));
        resumeRow.setBackgroundResource(R.drawable.bg_card);
        resumeRow.setTextSize(14);
        resumeRow.setPadding(dp(12), dp(12), dp(12), dp(12));
        resumeRow.setVisibility(View.GONE);
        resumeRow.setOnClickListener(v -> {
            Downloader.Job j = resumeTarget;
            if (j == null) return;
            if (j.state == Downloader.PAUSED) dl.resume(j.id);
            else if (j.state == Downloader.FAILED || j.state == Downloader.CANCELED) dl.retry(j.id);
            refreshResumeRow();
        });
        root.addView(resumeRow);

        empty = new TextView(this);
        empty.setText(R.string.downloads_empty);
        empty.setTextColor(getResources().getColor(R.color.text_dim));
        empty.setTextSize(13);
        empty.setPadding(0, dp(20), 0, 0);
        root.addView(empty);

        list = new ListView(this);
        list.setDivider(null);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        llp.topMargin = dp(10);
        list.setLayoutParams(llp);
        root.addView(list);

        adapter = new Adapter();
        list.setAdapter(adapter);
        setContentView(root);
        dl.addListener(this);
        refresh();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        dl.removeListener(this);
    }

    @Override public void onChanged() { refresh(); }

    private void refresh() {
        adapter.notifyDataSetChanged();
        empty.setVisibility(dl.visibleJobs().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return dl.visibleJobs().size(); }
        @Override public Object getItem(int i) { return dl.visibleJobs().get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup p) {
            final Downloader.Job j = dl.visibleJobs().get(i);
            LinearLayout row = new LinearLayout(DownloadsActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            row.setLayoutParams(lp);

            LinearLayout top = new LinearLayout(DownloadsActivity.this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            if (selMode) {
                TextView tick = new TextView(DownloadsActivity.this);
                tick.setText("\u2713");
                tick.setTextSize(14);
                tick.setGravity(Gravity.CENTER);
                tick.setBackgroundResource(R.drawable.bg_circle_dark);
                tick.setTextColor(getResources().getColor(sel.contains(j.id) ? R.color.accent : R.color.text_dim));
                tick.setAlpha(sel.contains(j.id) ? 1f : 0.35f);
                LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(dp(22), dp(22));
                tp.setMarginEnd(dp(8));
                top.addView(tick, tp);
            }
            TextView name = new TextView(DownloadsActivity.this);
            name.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            name.setText(j.name);
            name.setTextColor(getResources().getColor(R.color.text));
            name.setTextSize(14);
            name.setMaxLines(2);
            top.addView(name);
            row.addView(top);

            TextView st = new TextView(DownloadsActivity.this);
            st.setText(stateText(j) + sizeText(j));
            st.setTextColor(getResources().getColor(j.state == Downloader.FAILED ? R.color.accent : R.color.text_dim));
            st.setTextSize(12);
            st.setPadding(0, dp(4), 0, 0);
            row.addView(st);
            if (j.state == Downloader.RUNNING || j.state == Downloader.PAUSED) {
                android.widget.ProgressBar progress = new android.widget.ProgressBar(DownloadsActivity.this, null,
                        android.R.attr.progressBarStyleHorizontal);
                progress.setIndeterminate(j.state == Downloader.CONVERTING || (j.total <= 0 && j.state == Downloader.RUNNING));
                progress.setMax(100);
                if (j.total > 0) progress.setProgress((int) (j.done * 100 / j.total));
                row.addView(progress, new LinearLayout.LayoutParams(-1, dp(12)));
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    if (selMode) {
                        if (!sel.remove(j.id)) sel.add(j.id);
                        refreshSel();
                    } else actions(j);
                }
            });
            row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View v) {
                    if (!selMode) { enterSelect(j.id); return true; }
                    if (!sel.remove(j.id)) sel.add(j.id);
                    refreshSel();
                    return true;
                }
            });
            return row;
        }
    }

    private TextView selAction(int text, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextColor(getResources().getColor(R.color.accent));
        b.setTextSize(13);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(2), dp(8), dp(2), dp(8));
        b.setBackgroundResource(R.drawable.bg_home_action);
        b.setOnClickListener(click);
        return b;
    }

    private void enterSelect(String id) {
        selMode = true;
        sel.clear();
        if (id != null) sel.add(id);
        refreshSel();
    }

    private void exitSelect() {
        selMode = false;
        sel.clear();
        refreshSel();
    }

    private void refreshSel() {
        if (selBar != null) selBar.setVisibility(selMode ? View.VISIBLE : View.GONE);
        // the queue-wide buttons step aside while a selection is being made
        if (bulkRow != null) bulkRow.setVisibility(selMode ? View.GONE : View.VISIBLE);
        if (resumeRow != null && selMode) resumeRow.setVisibility(View.GONE);
        if (selCount != null) selCount.setText(getString(R.string.dl_selected_n,
                Ui.arabic(String.valueOf(sel.size()))));
        if (empty != null) empty.setText(selMode ? R.string.dl_sel_hint : R.string.downloads_empty);
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    /** Any link the user pastes joins the same queue: one file, segments, resume, chosen folder. */
    private void addFromLink() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint(R.string.dl_link_hint);
        input.setTextColor(getResources().getColor(R.color.text));
        input.setSingleLine(false);
        input.setTextSize(14);
        int pad = dp(16);
        input.setPadding(pad, pad, pad, pad);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.dl_link_title)
                .setView(input)
                .setPositiveButton(R.string.dl_link_ok, null)
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String url = input.getText().toString().trim();
                if (url.isEmpty() || !(url.startsWith("http://") || url.startsWith("https://"))) {
                    Ui.toast(DownloadsActivity.this, getString(R.string.dl_link_bad));
                    return;
                }
                String name = android.net.Uri.parse(url).getLastPathSegment();
                if (name != null) {
                    int cut = name.lastIndexOf('.');
                    if (cut > 0) name = name.substring(0, cut);
                }
                Downloader.get(DownloadsActivity.this).enqueue(name, url, null, null);
                dialog.dismiss();
                Ui.toast(DownloadsActivity.this, getString(R.string.dl_link_added));
            }
        });
    }

    @Override public void onBackPressed() {
        if (selMode) { exitSelect(); return; }
        super.onBackPressed();
    }

    /** The job worth continuing: a paused one, or the last one that failed. */
    private void refreshResumeRow() {
        if (resumeRow == null) return;
        resumeTarget = null;
        for (Downloader.Job j : dl.jobs()) {
            if (j.state == Downloader.PAUSED) { resumeTarget = j; break; }
        }
        if (resumeTarget == null) {
            for (Downloader.Job j : dl.jobs()) {
                if (j.state == Downloader.FAILED || j.state == Downloader.CANCELED) resumeTarget = j;
            }
        }
        if (resumeTarget == null) { resumeRow.setVisibility(View.GONE); return; }
        String where = resumeTarget.total > 0
                ? (resumeTarget.done * 100 / resumeTarget.total) + "%" : resumeTarget.done / 1024 + " KB";
        resumeRow.setText(getString(resumeTarget.state == Downloader.PAUSED
                ? R.string.dl_continue_here : R.string.dl_retry_here, resumeTarget.name, where));
        resumeRow.setVisibility(View.VISIBLE);
    }

    private String stateText(Downloader.Job j) {
        String q = j.quality == null ? "" : j.quality + " · ";
        switch (j.state) {
            case Downloader.RUNNING: return q + pct(j) + " · " + getString(R.string.dl_running);
            case Downloader.PAUSED: return q + pct(j) + " · " + getString(j.pauseRequested ? R.string.dl_paused_user : R.string.dl_waiting);
            case Downloader.QUEUED: return q + getString(R.string.dl_queued)
                    + (j.blocked == null ? "" : " · " + j.blocked);
            case Downloader.DONE: return q + getString(R.string.dl_done)
                    + (j.note == null ? "" : " · " + j.note);
            case Downloader.FAILED: return q + getString(R.string.dl_failed) + " — " + j.error;
            case Downloader.CANCELED: return q + getString(R.string.dl_canceled);
            case Downloader.CONVERTING: return q + getString(R.string.dl_converting);
            default: return q + getString(R.string.dl_queued);
        }
    }

    /** Only the last step of a redirect chain belongs in the row; the whole chain is in the log. */
    private static String lastHop(String chain) {
        int cut = chain.lastIndexOf("\u2192 ");
        String last = cut >= 0 ? chain.substring(cut + 2) : chain;
        return last.length() <= 90 ? last : last.substring(0, 60) + "\u2026" + last.substring(last.length() - 24);
    }

    /** One of the three queue-wide actions, drawn like the small text buttons in the header. */
    private TextView bulkButton(int text, View.OnClickListener click) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextColor(getResources().getColor(R.color.accent));
        b.setTextSize(13);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(4), dp(9), dp(4), dp(9));
        b.setBackgroundResource(R.drawable.bg_home_action);
        b.setOnClickListener(click);
        return b;
    }

    /** « · 12.3 من 45.6 ميجا» while a transfer is running, so the row is not just a percentage. */
    private String sizeText(Downloader.Job j) {
        if (j.state == Downloader.DONE) {
            long len = j.file != null && j.file.isFile() ? j.file.length() : 0;
            if (len <= 0) len = j.bytes;      // a finished file may already be moved into the user's folder
            return len > 0 ? " · " + mb(len) : "";
        }
        if (j.state != Downloader.RUNNING && j.state != Downloader.PAUSED && j.state != Downloader.QUEUED) return "";
        StringBuilder out = new StringBuilder();
        long loaded = loadedBytes(j);
        if (j.hls) {
            // a playlist is counted in parts, and the count starts at one: "الجزء 1 من 20"
            if (j.total > 0) out.append(" · ").append(getString(R.string.dl_segments,
                    partNo(j), Math.max(0, j.total)));
            if (loaded > 0) out.append(" · ").append(getString(R.string.dl_loaded_mb, num(loaded)));
        } else if (j.total > 0 && j.total >= loaded) {
            out.append(" · ").append(getString(R.string.dl_loaded_of, num(loaded), num(j.total)));
        } else if (loaded > 0) {
            out.append(" · ").append(getString(R.string.dl_loaded_mb, num(loaded)));
        }
        if (j.speedBps >= 1024 && j.state == Downloader.RUNNING) {
            out.append(" · ").append(num(j.speedBps)).append("/").append(getString(R.string.sec));
            if (!j.hls && j.total > j.bytes) {
                long left = (j.total - j.bytes) / j.speedBps;
                out.append(" · ").append(getString(R.string.dl_left, clock(left)));
            }
        }
        return out.toString();
    }

    /** How much has actually been written so far, across every part and every resume. */
    private long loadedBytes(Downloader.Job j) {
        if (!j.hls) return Math.max(j.bytes, j.done);
        java.io.File part = j.file == null ? null : new java.io.File(j.file.getAbsolutePath() + ".part");
        long len = part != null && part.isFile() ? part.length() : 0;
        return len > 0 ? len : j.bytes;
    }

    /** A size in megabytes, digits only, for the sentences that already say «ميجا». */
    private String num(long bytes) {
        return Ui.arabic(String.format(java.util.Locale.ROOT, "%.1f", bytes / (1024.0 * 1024.0)));
    }

    private String clock(long seconds) {
        long s = Math.max(0, seconds);
        if (s >= 3600) return String.format(java.util.Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
        return String.format(java.util.Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    /** Which part is being fetched right now, counting from one. */
    private int partNo(Downloader.Job j) {
        int total = (int) Math.max(0, j.total);
        int n = (int) j.done + (j.state == Downloader.RUNNING ? 1 : 0);
        if (total > 0) n = Math.min(total, n);
        return Math.max(1, n);
    }

    private String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%.1f", bytes / (1024.0 * 1024.0)) + " " + getString(R.string.mb);
    }

    private String pct(Downloader.Job j) {
        if (j.total <= 0) return j.done / 1024 + " KB";
        return (j.done * 100 / j.total) + "%";
    }

    /** The part file the transfer is writing, which is also what the preview plays. */
    private java.io.File partOf(Downloader.Job j) {
        return new java.io.File(j.file.getAbsolutePath() + ".part");
    }

    /** What can be previewed right now: the document being written, or the old part file. */
    private String previewUri(Downloader.Job j) {
        if (j.safUri != null) return j.safUri;
        java.io.File part = partOf(j);
        return part.isFile() && part.length() > 0 ? android.net.Uri.fromFile(part).toString() : null;
    }

    private void playUri(String uri, String name) {
        android.content.Intent i = new android.content.Intent(this, PlayerActivity.class);
        i.putExtra("url", uri);
        i.putExtra("name", name);
        i.putExtra("vod", true);
        startActivity(i);
    }

    private void actions(final Downloader.Job j) {
        final List<String> opts = new ArrayList<>();
        if (j.state == Downloader.QUEUED) {
            opts.add(getString(R.string.dl_start_now));
            opts.add(getString(R.string.dl_pause));
        }
        if (j.state == Downloader.RUNNING) opts.add(getString(R.string.dl_pause));
        if (j.state == Downloader.PAUSED) opts.add(getString(R.string.dl_resume));
        if (j.state == Downloader.RUNNING || j.state == Downloader.PAUSED) opts.add(getString(R.string.dl_preview));
        if (j.state == Downloader.RUNNING || j.state == Downloader.QUEUED || j.state == Downloader.PAUSED)
            opts.add(getString(R.string.cancel));
        if (j.state == Downloader.FAILED || j.state == Downloader.CANCELED) opts.add(getString(R.string.retry));
        if (j.state == Downloader.DONE) opts.add(getString(R.string.play));
        if (j.url != null && !j.url.isEmpty()) opts.add(getString(R.string.dl_copy_link));
        if (SafStore.folder(this) != null) opts.add(getString(R.string.dl_open_folder));
        if (j.state != Downloader.RUNNING && j.state != Downloader.PAUSED) opts.add(getString(R.string.delete));
        new AlertDialog.Builder(this)
                .setTitle(j.name)
                .setItems(opts.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        String pick = opts.get(which);
                        if (pick.equals(getString(R.string.dl_start_now))) dl.startNow(j.id);
                        else if (pick.equals(getString(R.string.dl_pause))) dl.pause(j.id);
                        else if (pick.equals(getString(R.string.dl_resume))) dl.resume(j.id);
                        else if (pick.equals(getString(R.string.dl_preview))) {
                            String uri = previewUri(j);
                            if (uri != null) playUri(uri, j.name);
                            else Ui.toast(DownloadsActivity.this, getString(R.string.dl_preview_none));
                        }
                        else if (pick.equals(getString(R.string.cancel))) dl.cancel(j.id);
                        else if (pick.equals(getString(R.string.retry))) dl.retry(j.id);
                        else if (pick.equals(getString(R.string.play))) {
                            // the finished file lives in the folder the user picked: look it up
                            // there first, because the uri saved at publish time dies with the grant
                            android.net.Uri inFolder = SafStore.find(DownloadsActivity.this, j.publishedName);
                            if (inFolder != null) playUri(inFolder.toString(), j.name);
                            else if (j.publishedUri != null) playUri(j.publishedUri, j.name);
                            else if (j.file.isFile()) playUri(android.net.Uri.fromFile(j.file).toString(), j.name);
                            else {
                                Ui.toast(DownloadsActivity.this, getString(R.string.dl_file_gone));
                                startActivity(new android.content.Intent(DownloadsActivity.this, SettingsActivity.class));
                            }
                        }
                        else if (pick.equals(getString(R.string.dl_copy_link))) {
                            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                                    getSystemService(CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("link", j.url));
                                Ui.toast(DownloadsActivity.this, getString(R.string.dl_copied));
                            }
                        }
                        else if (pick.equals(getString(R.string.dl_open_folder))) {
                            android.net.Uri folder = SafStore.folder(DownloadsActivity.this);
                            try {
                                android.content.Intent open = new android.content.Intent(android.content.Intent.ACTION_VIEW);
                                open.setDataAndType(folder, "vnd.android.document/directory");
                                startActivity(open);
                            } catch (Exception e) {
                                Ui.toast(DownloadsActivity.this, getString(R.string.dl_folder_missing));
                            }
                        } else dl.remove(j.id);
                    }
                })
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
