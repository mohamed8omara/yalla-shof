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

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.tint(getWindow());
        dl = Downloader.get(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getResources().getColor(R.color.bg));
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
        head.addView(close);
        root.addView(head);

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
        empty.setVisibility(dl.jobs().isEmpty() ? View.VISIBLE : View.GONE);
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return dl.jobs().size(); }
        @Override public Object getItem(int i) { return dl.jobs().get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup p) {
            final Downloader.Job j = dl.jobs().get(i);
            LinearLayout row = new LinearLayout(DownloadsActivity.this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_card);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            row.setLayoutParams(lp);

            TextView name = new TextView(DownloadsActivity.this);
            name.setText(j.name);
            name.setTextColor(getResources().getColor(R.color.text));
            name.setTextSize(14);
            name.setMaxLines(2);
            row.addView(name);

            TextView st = new TextView(DownloadsActivity.this);
            st.setText(stateText(j));
            st.setTextColor(getResources().getColor(j.state == Downloader.FAILED ? R.color.accent : R.color.text_dim));
            st.setTextSize(12);
            st.setPadding(0, dp(4), 0, 0);
            row.addView(st);
            if (j.state == Downloader.RUNNING || j.state == Downloader.PAUSED) {
                android.widget.ProgressBar progress = new android.widget.ProgressBar(DownloadsActivity.this, null,
                        android.R.attr.progressBarStyleHorizontal);
                progress.setIndeterminate(j.total <= 0 && j.state == Downloader.RUNNING);
                progress.setMax(100);
                if (j.total > 0) progress.setProgress((int) (j.done * 100 / j.total));
                row.addView(progress, new LinearLayout.LayoutParams(-1, dp(12)));
            }

            row.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { actions(j); }
            });
            return row;
        }
    }

    private String stateText(Downloader.Job j) {
        switch (j.state) {
            case Downloader.RUNNING: return pct(j) + " · " + getString(R.string.dl_running);
            case Downloader.PAUSED: return pct(j) + " · " + getString(R.string.dl_waiting);
            case Downloader.DONE: return getString(R.string.dl_done) + " · " + j.file.getName();
            case Downloader.FAILED: return getString(R.string.dl_failed) + " — " + j.error;
            case Downloader.CANCELED: return getString(R.string.dl_canceled);
            default: return getString(R.string.dl_queued);
        }
    }

    private String pct(Downloader.Job j) {
        if (j.total <= 0) return j.done / 1024 + " KB";
        return (j.done * 100 / j.total) + "%";
    }

    private void actions(final Downloader.Job j) {
        final List<String> opts = new ArrayList<>();
        if (j.state == Downloader.RUNNING || j.state == Downloader.QUEUED || j.state == Downloader.PAUSED) opts.add(getString(R.string.cancel));
        if (j.state == Downloader.FAILED || j.state == Downloader.CANCELED) opts.add(getString(R.string.retry));
        if (j.state == Downloader.DONE && j.file.isFile()) opts.add(getString(R.string.play));
        if (j.state != Downloader.RUNNING && j.state != Downloader.PAUSED) opts.add(getString(R.string.delete));
        new AlertDialog.Builder(this)
                .setTitle(j.name)
                .setItems(opts.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        String pick = opts.get(which);
                        if (pick.equals(getString(R.string.cancel))) dl.cancel(j.id);
                        else if (pick.equals(getString(R.string.retry))) dl.retry(j.id);
                        else if (pick.equals(getString(R.string.play))) {
                            android.content.Intent i = new android.content.Intent(DownloadsActivity.this, PlayerActivity.class);
                            i.putExtra("url", android.net.Uri.fromFile(j.file).toString());
                            i.putExtra("name", j.name);
                            i.putExtra("vod", true);
                            startActivity(i);
                        } else dl.remove(j.id);
                    }
                })
                .show();
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
