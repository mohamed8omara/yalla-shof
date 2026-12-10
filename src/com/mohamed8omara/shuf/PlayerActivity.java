package com.mohamed8omara.shuf;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.common.TrackGroup;
import androidx.media3.common.TrackSelectionOverride;
import androidx.media3.common.TrackSelectionParameters;
import androidx.media3.common.Tracks;
import androidx.media3.common.VideoSize;
import androidx.media3.exoplayer.DefaultLoadControl;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.ArrayList;
import java.util.List;

public class PlayerActivity extends Activity {
    private ExoPlayer player;
    private Store store;
    private AspectFrameLayout container;
    private SurfaceView surface;
    private View controls;
    private View centreRow;
    private LinearLayout errorBox;
    private TextView title, errorText, timePos, timeDur, liveBadge, btnAudio, btnQuality, btnAspect, btnFav;
    private ImageButton btnPlay;
    private ImageButton btnFull;
    private SeekBar seek;
    private ProgressBar buffering;
    private View seekRow;
    private TextView btnSpeed, btnSub;
    private View levelBox;
    private TextView levelText;
    private ProgressBar levelBar;
    private float speed = 1f;
    private android.media.AudioManager audioMgr;
    private float brightness = -1f;
    private android.view.GestureDetector gestures;
    private boolean swiping;
    private float downY, downX;
    private float swipeStartValue;
    private boolean swipeIsBrightness;

    private String url, name, sourceId, key, streamId;
    private boolean vod;
    private final List<String> candidates = new ArrayList<>();
    private String firstErrorMsg;
    private int candIndex = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideControls = new Runnable() {
        @Override public void run() { showControls(false); }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateProgress();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_player);
        store = Store.get(this);
        url = getIntent().getStringExtra("url");
        name = getIntent().getStringExtra("name");
        sourceId = getIntent().getStringExtra("source");
        key = getIntent().getStringExtra("key");
        streamId = getIntent().getStringExtra("stream_id");
        vod = getIntent().getBooleanExtra("vod", false);

        container = findViewById(R.id.video_container);
        surface = findViewById(R.id.surface);
        controls = findViewById(R.id.controls);
        errorBox = findViewById(R.id.error_box);
        errorText = findViewById(R.id.error_text);
        title = findViewById(R.id.title);
        timePos = findViewById(R.id.time_pos);
        timeDur = findViewById(R.id.time_dur);
        liveBadge = findViewById(R.id.live_badge);
        btnAudio = findViewById(R.id.btn_audio);
        btnQuality = findViewById(R.id.btn_quality);
        btnAspect = findViewById(R.id.btn_aspect);
        btnFav = findViewById(R.id.btn_fav);
        btnPlay = findViewById(R.id.btn_play);
        btnFull = findViewById(R.id.btn_full);
        if (btnFull != null) {
            btnFull.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { toggleFullscreen(); }
            });
        }
        seek = findViewById(R.id.seek);
        buffering = findViewById(R.id.buffering);
        seekRow = findViewById(R.id.seek_row);
        btnSpeed = findViewById(R.id.btn_speed);
        btnSub = findViewById(R.id.btn_sub);
        levelBox = findViewById(R.id.level_box);
        centreRow = findViewById(R.id.centre_row);

        // keep the control rows clear of the system navigation bar (gesture or 3-button)
        final View bottomControls = findViewById(R.id.bottom_controls);
        if (bottomControls != null) {
            bottomControls.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int pad = (int) (16 * getResources().getDisplayMetrics().density);
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                            pad + insets.getSystemWindowInsetBottom());
                    return insets;
                }
            });
        }
        levelText = findViewById(R.id.level_text);
        levelBar = findViewById(R.id.level_bar);
        audioMgr = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);

        title.setText(name);
        container.setMode(store.aspect());
        updateAspectLabel();
        updateFavLabel();

        findViewById(R.id.btn_close).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btn_retry).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { start(url); }
        });
        btnPlay.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { togglePlay(); }
        });
        btnAudio.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showAudioTracks(); }
        });
        btnQuality.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showQuality(); }
        });
        btnAspect.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { cycleAspect(); }
        });
        btnFav.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleFav(); }
        });
        findViewById(R.id.btn_mode).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showMode(); }
        });
        findViewById(R.id.btn_back10).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { seekBy(-10000); }
        });
        findViewById(R.id.btn_fwd10).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { seekBy(10000); }
        });
        btnSpeed.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSpeed(); }
        });
        btnSub.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showSubtitles(); }
        });
        installGestures();
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser && player != null) {
                    player.seekTo(p);
                    timePos.setText(Ui.clock(p));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { handler.removeCallbacks(hideControls); }
            @Override public void onStopTrackingTouch(SeekBar sb) { scheduleHide(); }
        });
        View.OnClickListener show = new View.OnClickListener() {
            @Override public void onClick(View v) { showControls(true); }
        };
        findViewById(R.id.root).setOnClickListener(show);
        start(url);
        showControls(true);
        handler.post(tick);
    }

    private void start(String target) {
        errorBox.setVisibility(View.GONE);
        if (centreRow != null) centreRow.setVisibility(View.VISIBLE);
        buffering.setVisibility(View.VISIBLE);
        if (player != null) {
            player.release();
            player = null;
        }
        int secs = store.bufferSeconds();
        DefaultLoadControl loadControl = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(secs * 1000, secs * 4000, 1200, 2500)
                .build();
        player = new ExoPlayer.Builder(this).setLoadControl(loadControl).build();
        player.setVideoSurfaceView(surface);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (state == Player.STATE_BUFFERING) buffering.setVisibility(View.VISIBLE);
                else buffering.setVisibility(View.GONE);
            }

            @Override public void onIsPlayingChanged(boolean playing) {
                btnPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
            }

            @Override public void onVideoSizeChanged(VideoSize size) {
                container.setVideoSize(size.width, size.height);
            }

            @Override public void onTracksChanged(Tracks tracks) {
                updateQualityLabel();
            }

            @Override public void onPlayerError(PlaybackException error) {
                buffering.setVisibility(View.GONE);
                String cur = error.getErrorCodeName();
                if (error.getCause() != null && error.getCause().getMessage() != null) {
                    cur = cur + "\n" + error.getCause().getMessage();
                }
                if (firstErrorMsg == null) firstErrorMsg = cur;
                if (candIndex + 1 < candidates.size()) {
                    candIndex++;
                    errorBox.setVisibility(View.GONE);
                    if (centreRow != null) centreRow.setVisibility(View.VISIBLE);
                    buffering.setVisibility(View.VISIBLE);
                    player.setMediaItem(MediaItem.fromUri(candidates.get(candIndex)));
                    player.prepare();
                    player.setPlayWhenReady(true);
                    return;
                }
                errorBox.setVisibility(View.VISIBLE);
                if (centreRow != null) centreRow.setVisibility(View.GONE);
                String msg = cur;
                boolean sslNow = msg.toLowerCase().contains("ssl") || msg.toLowerCase().contains("handshake")
                        || msg.toLowerCase().contains("cert");
                boolean sslFirst = firstErrorMsg != null && (firstErrorMsg.toLowerCase().contains("ssl")
                        || firstErrorMsg.toLowerCase().contains("handshake")
                        || firstErrorMsg.toLowerCase().contains("cert"));
                if (sslNow && firstErrorMsg != null && !sslFirst) msg = firstErrorMsg;
                errorText.setText(getString(R.string.error_playback) + "\n" + msg);
            }
        });
        buildCandidates(target);
        player.setMediaItem(MediaItem.fromUri(candidates.get(0)));
        player.prepare();
        player.setPlayWhenReady(true);
        seekRow.setVisibility(vod ? View.VISIBLE : View.GONE);
        liveBadge.setVisibility(vod ? View.GONE : View.VISIBLE);
        handler.post(tick);
    }

    private static String withExt(String u, String ext) {
        if (u == null || ext == null) return null;
        int q = u.indexOf('?');
        String path = q >= 0 ? u.substring(0, q) : u;
        String query = q >= 0 ? u.substring(q) : "";
        int dot = path.lastIndexOf('.');
        int slash = path.lastIndexOf('/');
        if (dot > slash) path = path.substring(0, dot);
        String out = path + ext + query;
        return out.equals(u) ? null : out;
    }

    /** Auto = same link, then the other container, then the other scheme; explicit modes start there. */
    private void buildCandidates(String base) {
        candidates.clear();
        candIndex = 0;
        int mode = store.streamMode();
        String lower = base.toLowerCase();
        String otherExt = lower.endsWith(".m3u8") ? ".ts" : (lower.endsWith(".ts") ? ".m3u8" : null);
        if (mode == 1) {
            String ts = withExt(base, ".ts");
            candidates.add(ts == null ? base : ts);
            return;
        }
        if (mode == 2) {
            String hls = withExt(base, ".m3u8");
            candidates.add(hls == null ? base : hls);
            return;
        }
        candidates.add(base);
        String alt = withExt(base, otherExt);
        if (alt != null) candidates.add(alt);
        String scheme = Http.swapScheme(base);
        if (scheme != null) {
            candidates.add(scheme);
            String alt2 = withExt(scheme, otherExt);
            if (alt2 != null) candidates.add(alt2);
        }
    }

    private void showMode() {
        final String[] labels = {getString(R.string.mode_auto), getString(R.string.mode_ts), getString(R.string.mode_hls)};
        Ui.dialog(this).setTitle(R.string.stream_mode)
                .setSingleChoiceItems(labels, store.streamMode(), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        store.setStreamMode(which);
                        d.dismiss();
                        String cur = candidates.isEmpty() ? url : candidates.get(candIndex);
                        start(cur);
                    }
                }).show();
    }

    private void togglePlay() {
        if (player == null) return;
        if (player.isPlaying()) player.pause();
        else player.play();
        showControls(true);
    }

    private void updateProgress() {
        if (player == null) return;
        long dur = player.getDuration();
        long pos = player.getCurrentPosition();
        if (dur != C.TIME_UNSET && dur > 0) {
            seek.setMax((int) dur);
            seek.setProgress((int) pos);
            timeDur.setText(Ui.clock(dur));
            seekRow.setVisibility(View.VISIBLE);
        } else if (vod) {
            seekRow.setVisibility(View.VISIBLE);
        } else {
            seekRow.setVisibility(View.GONE);
        }
        timePos.setText(Ui.clock(pos));
    }

    private void showControls(boolean show) {
        controls.setVisibility(show ? View.VISIBLE : View.GONE);
        // the top bar stays: the user must always be able to leave the player, even on an error screen
        View topBar = findViewById(R.id.top_bar);
        if (topBar != null) {
            topBar.setVisibility(View.VISIBLE);
            findViewById(R.id.title).setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            findViewById(R.id.live_badge).setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            findViewById(R.id.btn_full).setVisibility(show ? View.VISIBLE : View.INVISIBLE);
        }
        if (show) scheduleHide();
        else handler.removeCallbacks(hideControls);
    }

    private void seekBy(long ms) {
        if (player == null) return;
        long target = player.getCurrentPosition() + ms;
        long dur = player.getDuration();
        if (dur > 0) target = Math.max(0, Math.min(dur, target));
        else target = Math.max(0, target);
        player.seekTo(target);
        updateProgress();
        showControls(true);
    }

    private void showSpeed() {
        if (player == null) return;
        final float[] values = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f};
        String[] labels = new String[values.length];
        int checked = 2;
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i] == 1f ? "عادي" : values[i] + "x";
            if (Math.abs(values[i] - speed) < 0.01f) checked = i;
        }
        Ui.dialog(this).setTitle(R.string.speed)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        speed = values[which];
                        player.setPlaybackParameters(new androidx.media3.common.PlaybackParameters(speed));
                        btnSpeed.setText(speed == 1f ? getString(R.string.speed) : speed + "x");
                        d.dismiss();
                    }
                }).show();
    }

    private void showSubtitles() {
        if (player == null) return;
        final List<Tracks.Group> groups = new ArrayList<>();
        final List<Integer> indexes = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (Tracks.Group g : player.getCurrentTracks().getGroups()) {
            if (g.getType() != C.TRACK_TYPE_TEXT) continue;
            for (int i = 0; i < g.length; i++) {
                Format f = g.getTrackFormat(i);
                String label = f.label != null ? f.label : (f.language != null ? f.language : "ترجمة " + (i + 1));
                labels.add(label);
                groups.add(g);
                indexes.add(i);
            }
        }
        if (labels.isEmpty()) {
            Ui.toast(this, getString(R.string.no_subtitles));
            return;
        }
        labels.add(0, getString(R.string.subtitles_off));
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.subtitles)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        TrackSelectionParameters.Builder p = player.getTrackSelectionParameters().buildUpon();
                        if (which == 0) {
                            p.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true);
                            p.clearOverridesOfType(C.TRACK_TYPE_TEXT);
                            btnSub.setText(R.string.subtitles);
                        } else {
                            int idx = which - 1;
                            p.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false);
                            p.setOverrideForType(new TrackSelectionOverride(groups.get(idx).getMediaTrackGroup(), indexes.get(idx)));
                            btnSub.setText(R.string.subtitles_on);
                        }
                        player.setTrackSelectionParameters(p.build());
                    }
                }).show();
    }

    private void installGestures() {
        gestures = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(android.view.MotionEvent e) {
                showControls(controls.getVisibility() != View.VISIBLE);
                return true;
            }

            @Override public boolean onDoubleTap(android.view.MotionEvent e) {
                float x = e.getX();
                float w = container.getWidth();
                if (x < w * 0.35f) seekBy(-10000);
                else if (x > w * 0.65f) seekBy(10000);
                else togglePlay();
                return true;
            }
        });
        container.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {
                gestures.onTouchEvent(e);
                switch (e.getActionMasked()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        downY = e.getY();
                        downX = e.getX();
                        swiping = false;
                        swipeIsBrightness = e.getX() < v.getWidth() / 2f;
                        swipeStartValue = swipeIsBrightness ? currentBrightness() : currentVolume();
                        return true;
                    case android.view.MotionEvent.ACTION_MOVE:
                        float dy = downY - e.getY();
                        float dx = Math.abs(e.getX() - downX);
                        if (!swiping && Math.abs(dy) > dp(28) && Math.abs(dy) > dx) swiping = true;
                        if (swiping) {
                            float span = Math.max(1f, v.getHeight() * 0.7f);
                            float delta = dy / span;
                            if (swipeIsBrightness) setBrightness(swipeStartValue + delta);
                            else setVolume(swipeStartValue + delta);
                            return true;
                        }
                        return true;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        if (swiping) hideLevelSoon();
                        swiping = false;
                        return true;
                }
                return false;
            }
        });
    }

    private float currentBrightness() {
        if (brightness >= 0) return brightness;
        float w = getWindow().getAttributes().screenBrightness;
        return w >= 0 ? w : 0.5f;
    }

    private void setBrightness(float value) {
        brightness = Math.max(0.05f, Math.min(1f, value));
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = brightness;
        getWindow().setAttributes(lp);
        showLevel(getString(R.string.brightness), Math.round(brightness * 100));
    }

    private float currentVolume() {
        int max = audioMgr.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
        int cur = audioMgr.getStreamVolume(android.media.AudioManager.STREAM_MUSIC);
        return max <= 0 ? 0 : (float) cur / max;
    }

    private void setVolume(float value) {
        int max = audioMgr.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC);
        int v = Math.round(Math.max(0f, Math.min(1f, value)) * max);
        audioMgr.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, v, 0);
        showLevel(getString(R.string.volume), max <= 0 ? 0 : Math.round(v * 100f / max));
    }

    private void showLevel(String label, int percent) {
        levelText.setText(label + " " + percent + "%");
        levelBar.setProgress(percent);
        levelBox.setVisibility(View.VISIBLE);
        handler.removeCallbacks(hideLevel);
    }

    private final Runnable hideLevel = new Runnable() {
        @Override public void run() { levelBox.setVisibility(View.GONE); }
    };

    private void hideLevelSoon() {
        handler.removeCallbacks(hideLevel);
        handler.postDelayed(hideLevel, 900);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void scheduleHide() {
        handler.removeCallbacks(hideControls);
        handler.postDelayed(hideControls, 4500);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (controls.getVisibility() != View.VISIBLE) {
                showControls(true);
                return true;
            }
            scheduleHide();
        }
        return super.dispatchKeyEvent(event);
    }

    private void cycleAspect() {
        int next = (container.getMode() + 1) % 4;
        container.setMode(next);
        store.setAspect(next);
        updateAspectLabel();
    }

    private void updateAspectLabel() {
        int[] labels = {R.string.aspect_fit, R.string.aspect_fill, R.string.aspect_stretch, R.string.aspect_original};
        btnAspect.setText(labels[container.getMode()]);
    }

    private void updateFavLabel() {
        boolean fav = store.isFavorite(sourceId, key);
        btnFav.setText(fav ? R.string.fav_remove : R.string.fav_add);
    }

    private void toggleFav() {
        boolean added = store.toggleFavorite(sourceId, key);
        updateFavLabel();
        Ui.toast(this, getString(added ? R.string.fav_add : R.string.fav_remove));
    }

    private void updateQualityLabel() {
        if (player == null) return;
        List<String> heights = new ArrayList<>();
        for (Tracks.Group g : player.getCurrentTracks().getGroups()) {
            if (g.getType() != C.TRACK_TYPE_VIDEO) continue;
            for (int i = 0; i < g.length; i++) {
                Format f = g.getTrackFormat(i);
                if (f.height > 0) heights.add(f.height + "p");
            }
        }
        if (heights.isEmpty()) btnQuality.setText(R.string.quality);
        else btnQuality.setText(heights.get(heights.size() - 1));
    }

    private void showAudioTracks() {
        if (player == null) return;
        final List<Tracks.Group> groups = new ArrayList<>();
        final List<Integer> indexes = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (Tracks.Group g : player.getCurrentTracks().getGroups()) {
            if (g.getType() != C.TRACK_TYPE_AUDIO) continue;
            for (int i = 0; i < g.length; i++) {
                Format f = g.getTrackFormat(i);
                String label = f.label != null ? f.label : (f.language != null ? f.language : "مسار " + (i + 1));
                if (f.channelCount > 0) label = label + " • " + f.channelCount + "ch";
                labels.add(label);
                groups.add(g);
                indexes.add(i);
            }
        }
        if (labels.isEmpty()) {
            Ui.toast(this, getString(R.string.no_options));
            return;
        }
        labels.add(0, getString(R.string.auto));
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.audio_track)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        TrackSelectionParameters.Builder p = player.getTrackSelectionParameters().buildUpon();
                        if (which == 0) {
                            p.clearOverridesOfType(C.TRACK_TYPE_AUDIO);
                        } else {
                            int idx = which - 1;
                            p.setOverrideForType(new TrackSelectionOverride(groups.get(idx).getMediaTrackGroup(), indexes.get(idx)));
                        }
                        player.setTrackSelectionParameters(p.build());
                    }
                }).show();
    }

    private void showQuality() {
        if (player == null) return;
        final List<TrackGroup> groupList = new ArrayList<>();
        final List<Integer> indexList = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (Tracks.Group g : player.getCurrentTracks().getGroups()) {
            if (g.getType() != C.TRACK_TYPE_VIDEO) continue;
            for (int i = 0; i < g.length; i++) {
                Format f = g.getTrackFormat(i);
                String label;
                if (f.height > 0) label = f.height + "p";
                else if (f.bitrate > 0) label = (f.bitrate / 1000) + " kbps";
                else label = "مسار " + (i + 1);
                if (f.width > 0 && f.height > 0) label = f.width + "×" + f.height;
                labels.add(label);
                groupList.add(g.getMediaTrackGroup());
                indexList.add(i);
            }
        }
        if (labels.isEmpty()) {
            Ui.toast(this, getString(R.string.no_options));
            return;
        }
        labels.add(0, getString(R.string.auto));
        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(R.string.quality)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        TrackSelectionParameters.Builder p = player.getTrackSelectionParameters().buildUpon();
                        if (which == 0) {
                            p.clearOverridesOfType(C.TRACK_TYPE_VIDEO);
                        } else {
                            int idx = which - 1;
                            p.setOverrideForType(new TrackSelectionOverride(groupList.get(idx), indexList.get(idx)));
                        }
                        player.setTrackSelectionParameters(p.build());
                    }
                }).show();
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    }

    /** One button, two states: force landscape fullscreen, then back to the normal sensor view. */
    private void toggleFullscreen() {
        if (isLandscape()) {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        } else {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }
        updateFullscreenIcon();
    }

    private void updateFullscreenIcon() {
        if (btnFull == null) return;
        boolean land = isLandscape();
        btnFull.setImageResource(land ? R.drawable.ic_fullscreen_exit : R.drawable.ic_fullscreen);
        btnFull.setContentDescription(getString(land ? R.string.fullscreen_exit : R.string.fullscreen));
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration cfg) {
        super.onConfigurationChanged(cfg);
        updateFullscreenIcon();
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        enterMiniPlayer();
    }

    /** Automatic mini player: shrinks into a floating window while playback continues (Android 8+). */
    private void enterMiniPlayer() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        if (player == null || !player.isPlaying()) return;
        if (isInPictureInPictureMode()) return;
        try {
            android.app.PictureInPictureParams.Builder b = new android.app.PictureInPictureParams.Builder();
            b.setAspectRatio(new android.util.Rational(16, 9));
            enterPictureInPictureMode(b.build());
        } catch (Exception ignored) { }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean inPip, android.content.res.Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        if (controls != null) controls.setVisibility(inPip ? View.GONE : View.VISIBLE);
        if (levelBox != null) levelBox.setVisibility(View.GONE);
        if (!inPip) showControls(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateFullscreenIcon();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (player != null) player.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
