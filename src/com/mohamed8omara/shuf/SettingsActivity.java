package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

public class SettingsActivity extends Activity {
    private Store store;
    private TextView valueAspect, valueBuffer;

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == 41 && result == RESULT_OK && data != null) {
            SafStore.remember(this, data.getData());
            updateDownloadDir(findViewById(R.id.value_download_dir));
        }
    }

    private void updateDownloadDir(TextView value) {
        if (value == null) return;
        String label = SafStore.label(this);
        value.setText(label == null ? R.string.download_dir_none : R.string.download_dir_set);
        if (label != null) value.append(" " + label);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_settings);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_search).setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        store = Store.get(this);
        valueAspect = findViewById(R.id.value_aspect);
        valueBuffer = findViewById(R.id.value_buffer);
        ((TextView) findViewById(R.id.about)).setText(
                getString(R.string.about_body, versionName()) + "\n\n" + EngineFactory.ABOUT_ENGINE);

        final Switch numbers = findViewById(R.id.sw_numbers);
        numbers.setChecked(store.showNumbers());
        numbers.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean checked) {
                store.setShowNumbers(checked);
            }
        });
        View rowNumbers = findViewById(R.id.row_numbers);
        rowNumbers.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { numbers.setChecked(!numbers.isChecked()); }
        });
        Ui.focusLift(rowNumbers, 1.01f);

        updateAspect();
        View rowAspect = findViewById(R.id.row_aspect);
        rowAspect.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickAspect(); }
        });
        Ui.focusLift(rowAspect, 1.01f);

        SeekBar buffer = findViewById(R.id.seek_buffer);
        buffer.setMax(50);
        buffer.setProgress(Math.max(0, Math.min(50, store.bufferSeconds() - 10)));
        valueBuffer.setText(store.bufferSeconds() + " " + getString(R.string.seconds));
        buffer.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                int secs = 10 + p;
                valueBuffer.setText(secs + " " + getString(R.string.seconds));
                if (fromUser) store.setBufferSeconds(secs);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });

        View rowClear = findViewById(R.id.row_clear_fav);
        rowClear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.confirm(SettingsActivity.this, getString(R.string.confirm_clear_fav), getString(R.string.yes),
                        new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) { store.clearFavorites(); }
                        });
            }
        });
        Ui.focusLift(rowClear, 1.01f);

        View rowDownloads = findViewById(R.id.row_downloads);
        if (rowDownloads != null) {
            rowDownloads.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new android.content.Intent(SettingsActivity.this, DownloadsActivity.class));
                }
            });
        }
        View rowDiag = findViewById(R.id.row_diag);
        if (rowDiag != null) {
            rowDiag.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Ui.toast(SettingsActivity.this, getString(R.string.series_loading));
                    new Thread(new Runnable() {
                        @Override public void run() {
                            final java.io.File f = Diag.write(SettingsActivity.this, store);
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    Ui.toast(SettingsActivity.this, f == null ? getString(R.string.diag_save_failed) : getString(R.string.diag_done, f.getAbsolutePath()));
                                }
                            });
                        }
                    }).start();
                }
            });
        }
        final TextView dirValue = findViewById(R.id.value_download_dir);
        updateDownloadDir(dirValue);
        findViewById(R.id.row_download_dir).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivityForResult(SafStore.picker(), 41);
            }
        });
        final TextView extValue = findViewById(R.id.value_ext_app);
        updateExternalApp(extValue);
        final Switch extSwitch = findViewById(R.id.sw_ext_dl);
        extSwitch.setChecked(store.externalDownloader());
        extSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean checked) {
                store.setExternalDownloader(checked);
                if (checked && store.externalPackage().isEmpty()) pickExternalApp();
            }
        });
        final android.widget.Switch autoplay = findViewById(R.id.sw_autoplay);
        autoplay.setChecked(store.autoplayNext());
        autoplay.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean checked) {
                store.setAutoplayNext(checked);
            }
        });
        findViewById(R.id.row_autoplay).setOnClickListener(v -> autoplay.setChecked(!autoplay.isChecked()));

        final TextView retryValue = findViewById(R.id.value_retry);
        updateRetryValue(retryValue);
        findViewById(R.id.row_retry).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final int[] options = {0, 5, 15, 30, 60};
                final String[] labels = new String[options.length];
                labels[0] = getString(R.string.retry_auto);
                for (int i = 1; i < options.length; i++) labels[i] = getString(R.string.retry_secs, options[i]);
                int current = 0;
                for (int i = 0; i < options.length; i++) if (options[i] == store.retrySeconds()) current = i;
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle(R.string.set_retry)
                        .setSingleChoiceItems(labels, current, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface d, int which) {
                                store.setRetrySeconds(options[which]);
                                updateRetryValue(retryValue);
                                d.dismiss();
                            }
                        })
                        .show();
            }
        });

        View rowExtDl = findViewById(R.id.row_ext_dl);
        rowExtDl.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { extSwitch.setChecked(!extSwitch.isChecked()); }
        });
        Ui.focusLift(rowExtDl, 1.01f);
        View rowExtApp = findViewById(R.id.row_ext_app);
        rowExtApp.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { pickExternalApp(); }
        });
        Ui.focusLift(rowExtApp, 1.01f);

        View rowSources = findViewById(R.id.row_sources);
        if (rowSources.getParent() instanceof android.view.ViewGroup) {
            android.view.ViewGroup parent = (android.view.ViewGroup) rowSources.getParent();
            parent.removeView(rowSources);
            parent.addView(rowSources, Math.min(1, parent.getChildCount()));   // right under the top bar
        }
        rowSources.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent sources = new Intent(SettingsActivity.this, SourcesActivity.class);
                sources.putExtra(SourcesActivity.EXTRA_PICK, true);
                startActivity(sources);
            }
        });
        Ui.focusLift(rowSources, 1.01f);

        // مفتاح TMDB: مقفول افتراضياً، وبيفتح/يقفل كل تكامل TMDB فوراً
        final TextView tmdbSub = findViewById(R.id.tmdb_sub);
        if (tmdbSub != null) {
            boolean saved = store.tmdbKey() != null && !store.tmdbKey().trim().isEmpty();
            tmdbSub.setText(saved ? R.string.tmdb_key_saved : R.string.tmdb_key_missing);
        }
        final android.widget.Switch swTmdb = findViewById(R.id.sw_tmdb);
        swTmdb.setChecked(store.tmdbEnabled());
        swTmdb.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean checked) {
                store.setTmdbEnabled(checked);
            }
        });
        View rowTmdb = findViewById(R.id.row_tmdb);
        rowTmdb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { swTmdb.setChecked(!swTmdb.isChecked()); }
        });
        // لينك واضح لخانة المفتاح نفسها
        View keyLink = findViewById(R.id.tmdb_key_link);
        if (keyLink != null) {
            keyLink.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    startActivity(new Intent(SettingsActivity.this, AccountActivity.class));
                }
            });
        }
        // الضغطة المطوّلة على الصف برضه تفتح شاشة الحساب
        rowTmdb.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                startActivity(new Intent(SettingsActivity.this, AccountActivity.class));
                return true;
            }
        });
        Ui.focusLift(rowTmdb, 1.01f);

        View rowDisclaimer = findViewById(R.id.row_disclaimer);
        rowDisclaimer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.disclaimer(SettingsActivity.this, store, false); }
        });
        Ui.focusLift(rowDisclaimer, 1.01f);

        // 0.3.0: updates straight from the GitHub releases, the same shape as صَلِّ.
        final Switch updAuto = findViewById(R.id.sw_update_auto);
        updAuto.setChecked(Update.autoEnabled(this));
        updAuto.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(android.widget.CompoundButton btn, boolean checked) {
                Update.setAutoEnabled(SettingsActivity.this, checked);
            }
        });
        View rowUpdAuto = findViewById(R.id.row_update_auto);
        rowUpdAuto.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { updAuto.setChecked(!updAuto.isChecked()); }
        });
        Ui.focusLift(rowUpdAuto, 1.01f);

        View rowUpd = findViewById(R.id.row_update_check);
        rowUpd.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Update.check(SettingsActivity.this, true); }
        });
        Ui.focusLift(rowUpd, 1.01f);
        updateUpdateValue();
    }

    private void updateUpdateValue() {
        TextView v = findViewById(R.id.value_update);
        if (v != null) v.setText(Update.statusLine(this));
    }

    @Override protected void onResume() {
        super.onResume();
        updateUpdateValue();
    }

    private void updateRetryValue(TextView v) {
        int secs = store.retrySeconds();
        v.setText(secs > 0 ? getString(R.string.retry_secs, secs) : getString(R.string.retry_auto));
    }

    private void updateExternalApp(TextView value) {
        if (value == null) return;
        String pkg = store.externalPackage();
        if (pkg == null || pkg.isEmpty()) {
            value.setText(R.string.ext_app_none);
        } else {
            value.setText(ExternalDownloader.nameOf(this, pkg) + "  ·  " + pkg);
        }
    }

    /** The known download managers, plus a field for any other app the user has. */
    private void pickExternalApp() {
        final String[][] known = ExternalDownloader.KNOWN;
        final String[] labels = new String[known.length + 1];
        for (int i = 0; i < known.length; i++) labels[i] = known[i][0] + "\n" + known[i][1];
        labels[known.length] = getString(R.string.ext_add_own);
        new AlertDialog.Builder(this)
                .setTitle(R.string.ext_choose_title)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which < known.length) {
                            store.setExternalPackage(known[which][1]);
                            updateExternalApp(findViewById(R.id.value_ext_app));
                            Ui.toast(SettingsActivity.this, getString(R.string.ext_pkg_saved));
                        } else {
                            editExternalPackage();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void editExternalPackage() {
        final EditText input = new EditText(this);
        input.setHint(R.string.ext_pkg_hint);
        input.setTextSize(13);
        input.setSingleLine(true);
        input.setText(store.externalPackage());
        new AlertDialog.Builder(this)
                .setTitle(R.string.ext_pkg_title)
                .setView(input)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String pkg = input.getText().toString().trim();
                        if (!pkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+")) {
                            Ui.toast(SettingsActivity.this, getString(R.string.ext_pkg_bad));
                            return;
                        }
                        store.setExternalPackage(pkg);
                        updateExternalApp(findViewById(R.id.value_ext_app));
                        Ui.toast(SettingsActivity.this, getString(R.string.ext_pkg_saved));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void editTmdb() {
        final EditText input = new EditText(this);
        input.setHint(R.string.tmdb_dialog_hint);
        input.setTextSize(13);
        input.setSingleLine(true);
        input.setText(store.tmdbKey());
        new AlertDialog.Builder(this)
                .setTitle(R.string.tmdb_dialog_title)
                .setView(input)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        store.setTmdbKey(input.getText().toString());
                        Ui.toast(SettingsActivity.this, getString(R.string.tmdb_saved));
                    }
                })
                .setNeutralButton(R.string.clear, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        store.setTmdbKey("");
                        Ui.toast(SettingsActivity.this, getString(R.string.tmdb_cleared));
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void updateAspect() {
        int[] labels = {R.string.aspect_fit, R.string.aspect_fill, R.string.aspect_stretch, R.string.aspect_original};
        valueAspect.setText(labels[Math.max(0, Math.min(3, store.aspect()))]);
    }

    private void pickAspect() {
        final String[] labels = {getString(R.string.aspect_fit), getString(R.string.aspect_fill),
                getString(R.string.aspect_stretch), getString(R.string.aspect_original)};
        Ui.dialog(this).setTitle(R.string.set_aspect)
                .setSingleChoiceItems(labels, store.aspect(), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        store.setAspect(which);
                        updateAspect();
                        d.dismiss();
                    }
                }).show();
    }

    /** الإصدار الحقيقي من الحزمة. */
    private String versionName() { return Ui.versionName(this); }
}
