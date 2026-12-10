package com.mohamed8omara.shuf;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class ChannelAdapter extends BaseAdapter {
    public interface OnPick { void onPick(Channel c); }

    private final Context ctx;
    private final List<Channel> items = new ArrayList<>();
    private final OnPick pick;
    private final boolean showNumbers;

    public ChannelAdapter(Context c, boolean showNumbers, OnPick pick) {
        this.ctx = c;
        this.showNumbers = showNumbers;
        this.pick = pick;
    }

    public void setItems(List<Channel> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @Override public int getCount() { return items.size(); }
    @Override public Object getItem(int i) { return items.get(i); }
    @Override public long getItemId(int i) { return i; }

    @Override
    public View getView(int pos, View convert, ViewGroup parent) {
        View v = convert != null ? convert
                : LayoutInflater.from(ctx).inflate(R.layout.item_channel, parent, false);
        final Channel c = items.get(pos);
        TextView name = v.findViewById(R.id.name);
        TextView num = v.findViewById(R.id.num);
        ImageView logo = v.findViewById(R.id.logo);
        View card = v.findViewById(R.id.card);

        name.setText(c.name);
        if (showNumbers && c.num > 0) {
            num.setVisibility(View.VISIBLE);
            num.setText(String.valueOf(c.num));
        } else {
            num.setVisibility(View.GONE);
        }
        ImageLoader.get().load(c.logo, logo, R.drawable.ic_tv);
        card.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View x) { pick.onPick(c); }
        });
        Ui.focusLift(card, 1.05f);
        return v;
    }
}
