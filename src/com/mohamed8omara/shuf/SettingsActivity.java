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

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_settings);
        store = Store.get(this);
        valueAspect = findViewById(R.id.value_aspect);
        valueBuffer = findViewById(R.id.value_buffer);
        ((TextView) findViewById(R.id.about)).setText(R.string.about_body);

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
                                    Ui.toast(SettingsActivity.this, getString(R.string.diag_done, f.getAbsolutePath()));
                                }
                            });
                        }
                    }).start();
                }
            });
        }
        View rowSources = findViewById(R.id.row_sources);
        rowSources.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, SourcesActivity.class));
            }
        });
        Ui.focusLift(rowSources, 1.01f);

        View rowTmdb = findViewById(R.id.row_tmdb);
        rowTmdb.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { editTmdb(); }
        });
        Ui.focusLift(rowTmdb, 1.01f);

        View rowDisclaimer = findViewById(R.id.row_disclaimer);
        rowDisclaimer.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.disclaimer(SettingsActivity.this, store, false); }
        });
        Ui.focusLift(rowDisclaimer, 1.01f);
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
}
