package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class SourcesActivity extends Activity {
    private Store store;
    private final List<Source> items = new ArrayList<>();
    private Adapter adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_sources);
        store = Store.get(this);
        findViewById(R.id.btn_search).setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        ListView list = findViewById(R.id.list_sources);
        adapter = new Adapter();
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.empty));
        findViewById(R.id.btn_add).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SourcesActivity.this, SourceEditActivity.class));
            }
        });
        findViewById(R.id.btn_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SourcesActivity.this, SettingsActivity.class));
            }
        });
        Ui.disclaimer(this, store, false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        items.clear();
        items.addAll(store.sources());
        adapter.notifyDataSetChanged();
    }

    public void showDisclaimer() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialog_disclaimer, null);
        final AlertDialog d = Ui.dialog(this).setView(v).setCancelable(false).create();
        v.findViewById(R.id.btn_ok).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) {
                store.setDisclaimerAccepted(true);
                d.dismiss();
            }
        });
        d.show();
    }

    private void open(Source s) {
        if (s.broken) {
            Ui.toast(this, getString(R.string.credential_locked));
            return;
        }
        store.setLastSource(s.id);
        Intent i = new Intent(this, HomeActivity.class);
        i.putExtra(ChannelsActivity.EXTRA_SOURCE, s.id);
        startActivity(i);
    }

    private void menu(View anchor, final Source s) {
        PopupMenu pm = new PopupMenu(this, anchor);
        pm.getMenu().add(0, 1, 0, R.string.edit);
        pm.getMenu().add(0, 2, 1, R.string.delete);
        pm.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(android.view.MenuItem item) {
                if (item.getItemId() == 1) {
                    Intent i = new Intent(SourcesActivity.this, SourceEditActivity.class);
                    i.putExtra(ChannelsActivity.EXTRA_SOURCE, s.id);
                    startActivity(i);
                } else {
                    Ui.confirm(SourcesActivity.this, getString(R.string.confirm_delete_source),
                            getString(R.string.yes), new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) {
                                    store.deleteSource(s.id);
                                    onResume();
                                }
                            });
                }
                return true;
            }
        });
        pm.show();
    }

    private class Adapter extends BaseAdapter {
        @Override public int getCount() { return items.size(); }
        @Override public Object getItem(int i) { return items.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int pos, View convert, ViewGroup parent) {
            View v = convert != null ? convert
                    : LayoutInflater.from(SourcesActivity.this).inflate(R.layout.item_source, parent, false);
            final Source s = items.get(pos);
            TextView avatar = v.findViewById(R.id.avatar);
            TextView name = v.findViewById(R.id.name);
            TextView meta = v.findViewById(R.id.meta);
            View card = v.findViewById(R.id.card);
            ImageButton more = v.findViewById(R.id.btn_more);

            String label = s.name == null ? "?" : s.name.trim();
            avatar.setText(label.isEmpty() ? "?" : label.substring(0, 1));
            name.setText(label.isEmpty() ? getString(R.string.app_name) : label);
            String type = s.isXtream() ? getString(R.string.type_xtream) : getString(R.string.type_m3u);
            meta.setText(s.broken ? getString(R.string.credential_locked) : type + " • " + s.hostLabel());

            card.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) { open(s); }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override public boolean onLongClick(View x) { menu(x, s); return true; }
            });
            more.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View x) { menu(x, s); }
            });
            Ui.focusLift(card, 1.02f);
            return v;
        }
    }
}
