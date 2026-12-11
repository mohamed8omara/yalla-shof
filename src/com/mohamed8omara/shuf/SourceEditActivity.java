package com.mohamed8omara.shuf;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import java.util.List;
import java.util.Map;

public class SourceEditActivity extends Activity {
    private Store store;
    private Source editing;
    private boolean xtream = true;
    private EditText name, server, user, pass, url;
    private TextView status;
    private Source testedSource;
    private long testedExpiry;
    private View groupXtream, groupM3u;
    private TextView typeXtream, typeM3u;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_source_edit);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        store = Store.get(this);
        name = findViewById(R.id.name);
        server = findViewById(R.id.server);
        user = findViewById(R.id.user);
        pass = findViewById(R.id.pass);
        url = findViewById(R.id.url);
        status = findViewById(R.id.status);
        groupXtream = findViewById(R.id.group_xtream);
        groupM3u = findViewById(R.id.group_m3u);
        typeXtream = findViewById(R.id.type_xtream);
        typeM3u = findViewById(R.id.type_m3u);

        String id = getIntent().getStringExtra(ChannelsActivity.EXTRA_SOURCE);
        if (id != null) {
            editing = store.source(id);
            if (editing != null) {
                ((TextView) findViewById(R.id.title)).setText(R.string.edit_source);
                name.setText(editing.name);
                server.setText(editing.server);
                user.setText(editing.username);
                pass.setText(editing.password);
                url.setText(editing.url);
                xtream = editing.isXtream();
            }
        }
        applyType();

        typeXtream.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { xtream = true; applyType(); }
        });
        typeM3u.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { xtream = false; applyType(); }
        });
        findViewById(R.id.btn_test).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { runTest(); }
        });
        findViewById(R.id.btn_save).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { save(); }
        });
        Ui.focusLift(typeXtream, 1.0f);
        Ui.focusLift(typeM3u, 1.0f);
    }

    private void applyType() {
        groupXtream.setVisibility(xtream ? View.VISIBLE : View.GONE);
        groupM3u.setVisibility(xtream ? View.GONE : View.VISIBLE);
        typeXtream.setSelected(xtream);
        typeM3u.setSelected(!xtream);
        typeXtream.setTextColor(getColor(xtream ? R.color.accent_ink : R.color.text));
        typeM3u.setTextColor(getColor(xtream ? R.color.text : R.color.accent_ink));
    }

    private String text(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    private boolean validate() {
        if (text(name).isEmpty()) {
            status.setText(R.string.need_name);
            return false;
        }
        if (xtream) {
            if (text(server).isEmpty() || text(user).isEmpty() || text(pass).isEmpty()) {
                status.setText(R.string.need_fields);
                return false;
            }
        } else if (text(url).isEmpty()) {
            status.setText(R.string.need_fields);
            return false;
        }
        return true;
    }

    private Source build() {
        Source s = editing != null ? editing : new Source();
        s.name = text(name);
        s.type = xtream ? Source.TYPE_XTREAM : Source.TYPE_M3U;
        s.server = xtream ? XtreamClient.normalize(text(server)) : null;
        s.username = xtream ? text(user) : null;
        s.password = xtream ? text(pass) : null;
        s.url = xtream ? null : text(url);
        return s;
    }

    private void save() {
        if (!validate()) return;
        Source old = editing == null ? null : store.source(editing.id);
        Source saved = build();
        store.saveSource(saved);
        if (sameAccount(saved, testedSource)) store.setAccountExpiry(saved.id, testedExpiry);
        else if (!sameAccount(saved, old)) store.setAccountExpiry(saved.id, 0);
        Ui.toast(this, getString(R.string.saved));
        finish();
    }

    private static boolean sameAccount(Source a, Source b) {
        return a != null && b != null && a.isXtream() && b.isXtream()
            && java.util.Objects.equals(a.server, b.server) && java.util.Objects.equals(a.username, b.username)
            && java.util.Objects.equals(a.password, b.password);
    }

    private void runTest() {
        if (!validate()) return;
        status.setText(R.string.testing);
        final Source s = Source.fromJson(Json.object(build().toJson()));
        new Thread(new Runnable() {
            @Override public void run() {
                String msg;
                try {
                    if (s.isXtream()) {
                        XtreamClient client = new XtreamClient(s.server, s.username, s.password);
                        Map<String, Object> login = client.login();
                        final String resolved = client.baseUrl();
                        if (resolved != null && !resolved.equals(s.server)) {
                            s.server = resolved;
                            runOnUiThread(new Runnable() {
                                @Override public void run() { server.setText(resolved); }
                            });
                        }
                        final long expiry = XtreamClient.accountExpiry(login);
                        runOnUiThread(() -> { testedSource = s; testedExpiry = expiry; });
                        if (!XtreamClient.isActive(login)) {
                            Map<String, Object> info = Json.asObject(login.get("user_info"));
                            String st = info == null ? "?" : Json.str(info, "status", "?");
                            msg = getString(R.string.test_fail, "الحساب مش نشط (" + st + ")");
                        } else {
                            List<Channel> live = client.streams(false);
                            List<Channel> vod = client.streams(true);
                            msg = getString(R.string.test_ok, live.size(), vod.size())
                                    + "\n" + client.baseUrl();
                        }
                    } else {
                        String body = Http.get(s.url);
                        List<Channel> all = M3UParser.parse(body);
                        int vodCount = 0;
                        for (Channel c : all) if (c.vod) vodCount++;
                        msg = getString(R.string.test_ok, all.size() - vodCount, vodCount);
                    }
                } catch (Exception e) {
                    msg = getString(R.string.test_fail, e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                }
                final String out = msg;
                final boolean ok = msg.startsWith(getString(R.string.test_ok, 0, 0).substring(0, 4));
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        status.setTextColor(getColor(ok ? R.color.success : R.color.live));
                        status.setText(out);
                    }
                });
            }
        }).start();
    }
}
