package com.mohamed8omara.shuf;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.Gravity;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** Playback screen. All engine work goes through {@link Engine} so the light build can swap it. */
public class PlayerActivity extends Activity {
    private static final int REQ_SUB = 51;

    private Engine engine;
    private boolean started;
    private final Runnable begin = this::beginPlayback;
    private void beginPlayback() { start(url); }

    private Store store;
    private AspectFrameLayout container;
    private SurfaceView surface;
    private View controls, seekRow, errorBox, levelBox, topBar;
    private LinearLayout centreRow;
    private TextView title, errorText, timePos, timeDur, liveBadge;
    private TextView btnAudio, btnQuality, btnAspect, btnFav, btnSpeed, btnSub, btnSync, btnDecoder,
            btnMute, btnZoom, btnTimer, btnCapture, btnRestart;
    private ImageButton btnPlay, btnFull, btnLock, btnRotate, btnUnlock;
    private SeekBar seek;
    private ProgressBar buffering;
    private TextView levelText;
    private ProgressBar levelBar;

    private float speed = 1f;
    private int zoomIndex = 0;
    private boolean muted, locked, hwDecoder;
    private final Runnable sleepStop = new Runnable() {
        @Override public void run() {
            if (engine != null && engine.isPlaying()) engine.pause();
            updatePlayIcon();
            Ui.toast(PlayerActivity.this, getString(R.string.pause));
        }
    };
    private android.media.AudioManager audioMgr;
    private float brightness = -1f;
    private android.view.GestureDetector gestures;
    private boolean swiping;
    private float downY, downX, swipeStartValue;
    private boolean swipeIsBrightness;

    private String url, name, sourceId, key, streamId, artwork;
    private boolean vod, episode;
    private boolean counted;

    /** The episodes of the season being watched, so the player can move to the next one. */
    private final java.util.List<String[]> epQueue = new java.util.ArrayList<>();
    private int epIndex = -1;
    private View nextCard;
    private TextView nextLabel;
    private boolean nextCardDismissed, switching;
    private long lastPos, lastDur;
    private String externalSub;
    private long savedWatching, lastWrite, resumeAt;
    private final List<String> candidates = new ArrayList<>();
    private int candIndex = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideControls = new Runnable() {
        @Override public void run() { showControls(false); }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            updateProgress();
            checkNextEpisode();
            if (engine != null && engine.isPlaying()
                    && android.os.SystemClock.elapsedRealtime() - lastWrite >= 5000L) persistWatching(false);
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_player);
        // المشغل يفتح لاندسكيب على طول؛ زرار التدوير يرجّعه بورتريه لو المستخدم عايز.
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        store = Store.get(this);
        url = getIntent().getStringExtra("url");
        name = getIntent().getStringExtra("name");
        sourceId = getIntent().getStringExtra("source");
        key = getIntent().getStringExtra("key");
        streamId = getIntent().getStringExtra("stream_id");
        vod = getIntent().getBooleanExtra("vod", false);
        episode = getIntent().getBooleanExtra("episode", false);
        artwork = getIntent().getStringExtra("logo");
        if (vod) savedWatching = store.watchingPosition(sourceId, key);
        resumeAt = savedWatching;
        hwDecoder = store.decoderHw();

        container = findViewById(R.id.video_container);
        surface = findViewById(R.id.surface);
        controls = findViewById(R.id.controls);
        topBar = findViewById(R.id.top_bar);
        errorBox = findViewById(R.id.error_box);
        errorText = findViewById(R.id.error_text);
        title = findViewById(R.id.title);
        timePos = findViewById(R.id.time_pos);
        timeDur = findViewById(R.id.time_dur);
        liveBadge = findViewById(R.id.live_badge);
        btnPlay = findViewById(R.id.btn_play);
        btnFull = findViewById(R.id.btn_full);
        seek = findViewById(R.id.seek);
        buffering = findViewById(R.id.buffering);
        seekRow = findViewById(R.id.seek_row);
        centreRow = findViewById(R.id.centre_row);
        // سطر الأدوات كله اتلم في قايمة ٣ نقط فوق
        View toolRow = findViewById(R.id.tool_row);
        if (toolRow != null && toolRow.getParent() instanceof View) {
            ((View) toolRow.getParent()).setVisibility(View.GONE);
        }
        findViewById(R.id.btn_more).setOnClickListener(v -> showTools(v));
        levelBox = findViewById(R.id.level_box);
        levelText = findViewById(R.id.level_text);
        levelBar = findViewById(R.id.level_bar);
        btnAudio = findViewById(R.id.btn_audio);
        btnQuality = findViewById(R.id.btn_quality);
        btnAspect = findViewById(R.id.btn_aspect);
        btnFav = findViewById(R.id.btn_fav);
        btnSpeed = findViewById(R.id.btn_speed);
        btnSub = findViewById(R.id.btn_sub);
        btnSync = findViewById(R.id.btn_sync);
        btnDecoder = findViewById(R.id.btn_decoder);
        btnMute = findViewById(R.id.btn_mute);
        btnZoom = findViewById(R.id.btn_zoom);
        btnTimer = findViewById(R.id.btn_timer);
        btnCapture = findViewById(R.id.btn_capture);
        btnRestart = findViewById(R.id.btn_restart);
        btnLock = findViewById(R.id.btn_lock);
        btnRotate = findViewById(R.id.btn_rotate);
        btnUnlock = findViewById(R.id.btn_unlock);
        audioMgr = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);

        if (seekRow != null) seekRow.setVisibility(vod ? View.VISIBLE : View.GONE);
        if (liveBadge != null) liveBadge.setVisibility(vod ? View.GONE : View.VISIBLE);

        final View bottomControls = findViewById(R.id.bottom_controls);
        if (bottomControls != null) {
            bottomControls.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int pad = (int) (22 * getResources().getDisplayMetrics().density);
                    v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(),
                            pad + insets.getSystemWindowInsetBottom());
                    return insets;
                }
            });
        }

        setPlayerTitle(name);
        container.setMode(store.aspect());
        updateAspectLabel();
        updateFavLabel();
        updateDecoderLabel();
        updateSpeedLabel();

        findViewById(R.id.btn_close).setOnClickListener(v -> finish());
        findViewById(R.id.btn_retry).setOnClickListener(v -> {
            resumeAt = 0;
            start(url);
        });
        btnPlay.setOnClickListener(v -> togglePlay());
        btnFull.setOnClickListener(v -> toggleFullscreen());
        btnRotate.setOnClickListener(v -> toggleRotate());
        btnLock.setOnClickListener(v -> setLocked(true));
        btnUnlock.setOnClickListener(v -> setLocked(false));
        btnAudio.setOnClickListener(v -> showAudioTracks());
        btnQuality.setOnClickListener(v -> showQuality());
        btnAspect.setOnClickListener(v -> cycleAspect());
        btnFav.setOnClickListener(v -> toggleFav());
        btnSpeed.setOnClickListener(v -> showSpeed());
        btnSub.setOnClickListener(v -> showSubtitles());
        btnSync.setOnClickListener(v -> showSubtitleSync());
        btnDecoder.setOnClickListener(v -> showDecoder());
        btnMute.setOnClickListener(v -> toggleMute());
        btnZoom.setOnClickListener(v -> cycleZoom());
        btnTimer.setOnClickListener(v -> showSleepTimer());
        btnCapture.setOnClickListener(v -> captureFrame());
        btnRestart.setOnClickListener(v -> seekTo(0));
        findViewById(R.id.btn_mode).setOnClickListener(v -> showMode());
        readEpisodeQueue();
        addEpisodeButtons();
        findViewById(R.id.btn_back10).setOnClickListener(v -> seekBy(-10000));
        findViewById(R.id.btn_fwd10).setOnClickListener(v -> seekBy(10000));

        container.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b,
                                                 int ol, int ot, int or, int ob) {
                int w = r - l, h = b - t;
                if (w > 0 && h > 0 && engine != null) engine.setWindowSize(w, h);
            }
        });
        installGestures();
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                if (fromUser) {
                    if (engine != null) engine.seekTo(p);
                    timePos.setText(Ui.clock(p));
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { handler.removeCallbacks(hideControls); }
            @Override public void onStopTrackingTouch(SeekBar sb) { scheduleHide(); }
        });
        findViewById(R.id.root).setOnClickListener(v -> {
            if (!locked) showControls(true);
        });
        installTvFocus();
        showControls(true);
        handler.post(tick);
    }

    /**
     * A TV remote has no touch: every control must be reachable with the D-pad and must show
     * where the focus is. Sizes stay as they are; only the ring and the focusability are added.
     */
    private void installTvFocus() {
        if (!Tv.isTv(this)) return;
        int[] ids = {R.id.btn_play, R.id.btn_back10, R.id.btn_fwd10, R.id.btn_rotate, R.id.btn_lock,
                R.id.btn_close, R.id.btn_full, R.id.btn_unlock, R.id.btn_retry, R.id.btn_audio,
                R.id.btn_quality, R.id.btn_aspect, R.id.btn_fav, R.id.btn_speed, R.id.btn_sub,
                R.id.btn_sync, R.id.btn_decoder, R.id.btn_mute, R.id.btn_zoom, R.id.btn_timer,
                R.id.btn_capture, R.id.btn_restart, R.id.btn_mode};
        for (int id : ids) {
            View v = findViewById(id);
            if (v == null) continue;
            v.setFocusable(true);
            v.setFocusableInTouchMode(false);
            v.setForeground(getDrawable(R.drawable.focus_ring));
        }
        if (seek != null) seek.setFocusable(true);
    }

    // ---------- engine ----------

    /** Reads the season list the detail screen handed over, and which episode this is. */
    private void readEpisodeQueue() {
        String raw = getIntent().getStringExtra("eps");
        epIndex = getIntent().getIntExtra("ep_index", -1);
        if (raw == null) return;
        java.util.List<Object> list = Json.asArray(Json.parse(raw));
        if (list == null) return;
        for (Object o : list) {
            java.util.Map<String, Object> m = Json.asObject(o);
            if (m == null) continue;
            epQueue.add(new String[]{Json.str(m, "n"), Json.str(m, "u"), Json.str(m, "k"), Json.str(m, "i")});
        }
        if (epIndex < 0 || epIndex >= epQueue.size()) epIndex = epQueue.isEmpty() ? -1 : 0;
    }

    /** «الحلقة السابقة» و«الحلقة التالية» next to play, shown only when there is such an episode. */
    private void addEpisodeButtons() {
        if (centreRow == null || epQueue.isEmpty()) return;
        if (epIndex > 0) {
            android.widget.ImageButton prev = new android.widget.ImageButton(this);
            prev.setImageResource(R.drawable.ic_ep_prev);
            prev.setColorFilter(getColor(R.color.text));
            prev.setBackgroundResource(R.drawable.bg_circle_dark);
            prev.setPadding(dp(8), dp(8), dp(8), dp(8));
            prev.setContentDescription(getString(R.string.prev_episode));
            prev.setOnClickListener(v -> playEpisode(epIndex - 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMarginStart(dp(8));
            centreRow.addView(prev, 1, lp);
        }
        if (epIndex >= 0 && epIndex + 1 < epQueue.size()) {
            android.widget.ImageButton next = new android.widget.ImageButton(this);
            next.setImageResource(R.drawable.ic_ep_next);
            next.setColorFilter(getColor(R.color.accent));
            next.setBackgroundResource(R.drawable.bg_circle_dark);
            next.setPadding(dp(8), dp(8), dp(8), dp(8));
            next.setContentDescription(getString(R.string.next_episode));
            next.setOnClickListener(v -> playEpisode(epIndex + 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.setMarginStart(dp(8));
            centreRow.addView(next, lp);
        }
    }

    /** Moves the player to another episode of the same season, keeping the queue. */
    private void playEpisode(int index) {
        if (index < 0 || index >= epQueue.size() || switching) return;
        String[] ep = epQueue.get(index);
        if (ep[1] == null || ep[1].isEmpty()) return;
        switching = true;
        epIndex = index;
        url = ep[1];
        name = ep[0] == null || ep[0].isEmpty() ? name : ep[0];
        if (ep[2] != null && !ep[2].isEmpty()) key = ep[2];
        if (ep[3] != null && !ep[3].isEmpty()) streamId = ep[3];
        counted = false;
        nextCardDismissed = false;
        if (title != null) setPlayerTitle(name);
        hideNextCard();
        if (engine != null) { try { engine.stop(); } catch (Exception ignored) { } }
        start(url);
        handler.postDelayed(() -> switching = false, 1500);
    }

    /** 15 seconds before the end: a card with the next episode and a countdown, if autoplay is on. */
    private void checkNextEpisode() {
        if (epQueue.isEmpty() || epIndex < 0 || epIndex + 1 >= epQueue.size()) return;
        long dur = lastDur;
        long pos = lastPos;
        if (dur <= 0) return;
        if (pos >= dur - 15000 && pos < dur - 400) {
            if (!nextCardDismissed && store.autoplayNext()) showNextCard(dur - pos);
        }
        if (pos >= dur - 900 && !switching) {
            if (store.autoplayNext() && !nextCardDismissed) playEpisode(epIndex + 1);
            else if (!nextCardDismissed) {
                Ui.toast(this, getString(R.string.series_finished));
                nextCardDismissed = true;
            }
        }
    }

    private void showNextCard(long msLeft) {
        if (nextCard == null) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_card);
            card.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(230), -2);
            lp.gravity = Gravity.BOTTOM | Gravity.START;
            lp.setMargins(dp(18), 0, 0, dp(96));
            ((android.view.ViewGroup) findViewById(R.id.root)).addView(card, lp);

            TextView head = new TextView(this);
            head.setText(R.string.up_next);
            head.setTextColor(getColor(R.color.accent));
            head.setTextSize(11);
            card.addView(head);
            nextLabel = new TextView(this);
            nextLabel.setTextColor(getColor(R.color.text));
            nextLabel.setTextSize(13);
            nextLabel.setMaxLines(2);
            card.addView(nextLabel);
            TextView cancel = new TextView(this);
            cancel.setText(R.string.cancel);
            cancel.setTextColor(getColor(R.color.text_dim));
            cancel.setTextSize(11);
            cancel.setPadding(0, dp(6), 0, 0);
            cancel.setOnClickListener(v -> { nextCardDismissed = true; hideNextCard(); });
            card.addView(cancel);
            nextCard = card;
        }
        String[] next = epQueue.get(epIndex + 1);
        nextLabel.setText((next[0] == null ? "" : next[0]) + " · " + Math.max(1, msLeft / 1000) + "s");
        nextCard.setVisibility(View.VISIBLE);
    }

    private void hideNextCard() {
        if (nextCard != null) nextCard.setVisibility(View.GONE);
    }

    private void start(String target) {
        if (!started || isFinishing()) return;
        Downloader.claimPlayback(this);
        if (!Downloader.readyForPlayback()) {
            handler.postDelayed(() -> start(target), 120);
            return;
        }
        errorBox.setVisibility(View.GONE);
        if (centreRow != null) centreRow.setVisibility(View.VISIBLE);
        buffering.setVisibility(View.VISIBLE);
        releaseEngine();
        engine = EngineFactory.create(this, surface);
        engine.setListener(new Engine.Listener() {
            @Override public void onPlaying() {
                buffering.setVisibility(View.GONE);
                resumeAt = 0;
                updatePlayIcon();
                updateTrackLabels();
            }
            @Override public void onPaused() { updatePlayIcon(); }
            @Override public void onEnded() {
                buffering.setVisibility(View.GONE);
                persistWatching(true);
                updatePlayIcon();
                if (!epQueue.isEmpty() && epIndex >= 0 && epIndex + 1 < epQueue.size()
                        && store.autoplayNext() && !nextCardDismissed) {
                    playEpisode(epIndex + 1);
                } else if (!epQueue.isEmpty()) {
                    Ui.toast(PlayerActivity.this, getString(R.string.series_finished));
                }
            }
            @Override public void onError() { onEngineError(); }
            @Override public void onBuffering(boolean on) {
                buffering.setVisibility(on ? View.VISIBLE : View.GONE);
            }
            @Override public void onVideoSize(int w, int h) {
                container.setVideoSize(w, h);
                if (engine != null && container.getWidth() > 0) {
                    engine.setWindowSize(container.getWidth(), container.getHeight());
                }
            }
            @Override public void onProgress(long pos, long dur) { lastPos = pos; lastDur = dur; updateProgress(); }
            @Override public void onTracks() { updateTrackLabels(); }
        });
        buildCandidates(target);
        playCandidate(0);
        seekRow.setVisibility(vod ? View.VISIBLE : View.GONE);
        liveBadge.setVisibility(vod ? View.GONE : View.VISIBLE);
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private void playCandidate(int index) {
        if (engine == null || index < 0 || index >= candidates.size()) return;
        candIndex = index;
        engine.play(candidates.get(index), resumeAt);
    }

    private void onEngineError() {
        buffering.setVisibility(View.GONE);
        if (candIndex + 1 < candidates.size()) {
            errorBox.setVisibility(View.GONE);
            if (centreRow != null) centreRow.setVisibility(View.VISIBLE);
            buffering.setVisibility(View.VISIBLE);
            playCandidate(candIndex + 1);
            return;
        }
        errorBox.setVisibility(View.VISIBLE);
        if (centreRow != null) centreRow.setVisibility(View.GONE);
        errorText.setText(getString(R.string.error_playback) + "\n" + getString(R.string.pl_error_hint));
    }

    private void releaseEngine() {
        if (engine != null) {
            try { engine.release(); } catch (Exception ignored) { }
            engine = null;
        }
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
        if (vod || base.startsWith("file:")) {
            candidates.add(base);
            return;
        }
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
                        resumeAt = engine == null ? 0 : engine.position();
                        start(url);
                    }
                }).show();
    }

    // ---------- playback controls ----------

    private void togglePlay() {
        if (engine == null) return;
        if (engine.isPlaying()) engine.pause();
        else engine.resume();
        showControls(true);
        handler.postDelayed(this::updatePlayIcon, 250);
    }

    private void updatePlayIcon() {
        if (btnPlay == null) return;
        boolean playing = engine != null && engine.isPlaying();
        btnPlay.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private void seekTo(long ms) {
        if (engine == null) return;
        long dur = engine.duration();
        long target = Math.max(0, ms);
        if (dur > 0) target = Math.min(dur, target);
        engine.seekTo(target);
        updateProgress();
        showControls(true);
    }

    private void seekBy(long ms) {
        if (engine == null) return;
        seekTo(engine.position() + ms);
    }

    private void updateProgress() {
        if (engine == null) return;
        long dur = engine.duration();
        long pos = engine.position();
        // a live channel has no timeline at all, even when the engine reports some length
        if (!vod) {
            seekRow.setVisibility(View.GONE);
            return;
        }
        if (dur > 0) {
            seek.setMax((int) dur);
            seek.setProgress((int) Math.max(0, Math.min(dur, pos)));
            timeDur.setText(Ui.clock(dur));
            seekRow.setVisibility(View.VISIBLE);
        } else {
            seekRow.setVisibility(View.VISIBLE);
        }
        timePos.setText(Ui.clock(pos));
    }

    private void showControls(boolean show) {
        if (locked) return;
        controls.setVisibility(show ? View.VISIBLE : View.GONE);
        if (topBar != null) {
            topBar.setVisibility(View.VISIBLE);
            title.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            liveBadge.setVisibility(show && !vod ? View.VISIBLE : View.INVISIBLE);
            if (btnFull != null) btnFull.setVisibility(show ? View.VISIBLE : View.INVISIBLE);
            View close = findViewById(R.id.btn_close);
            if (close != null) close.setAlpha(show ? 1f : 0.35f);
        }
        if (show) {
            scheduleHide();
            // on a TV the D-pad needs somewhere to land; the play button is the natural home
            if (Tv.isTv(this) && btnPlay != null && getCurrentFocus() == null) btnPlay.requestFocus();
        } else {
            handler.removeCallbacks(hideControls);
        }
    }

    private void scheduleHide() {
        handler.removeCallbacks(hideControls);
        handler.postDelayed(hideControls, 4500);
    }

    private void setLocked(boolean on) {
        locked = on;
        handler.removeCallbacks(hideControls);
        controls.setVisibility(on ? View.GONE : View.VISIBLE);
        if (topBar != null) topBar.setVisibility(on ? View.GONE : View.VISIBLE);
        if (levelBox != null) levelBox.setVisibility(View.GONE);
        btnUnlock.setVisibility(on ? View.VISIBLE : View.GONE);
        if (!on) showControls(true);
    }

    private void showSpeed() {
        if (engine == null) return;
        final float[] values = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f};
        String[] labels = new String[values.length];
        int checked = 2;
        for (int i = 0; i < values.length; i++) {
            labels[i] = values[i] == 1f ? getString(R.string.auto) : values[i] + "x";
            if (Math.abs(values[i] - speed) < 0.01f) checked = i;
        }
        Ui.dialog(this).setTitle(R.string.speed)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        speed = values[which];
                        engine.setRate(speed);
                        updateSpeedLabel();
                        d.dismiss();
                    }
                }).show();
    }

    private void updateSpeedLabel() {
        if (btnSpeed != null) btnSpeed.setText(speed == 1f ? getString(R.string.speed) : speed + "x");
    }

    private void cycleZoom() {
        if (engine == null) return;
        if (!engine.supports(Engine.FEATURE_SCALE)) { unsupported(); return; }
        final float[] zooms = {1f, 1.2f, 1.5f, 2f};
        zoomIndex = (zoomIndex + 1) % zooms.length;
        engine.setScale(zooms[zoomIndex]);
        btnZoom.setText(zoomIndex == 0 ? "1x" : zooms[zoomIndex] + "x");
        Ui.toast(this, getString(R.string.pl_zoom) + " " + zooms[zoomIndex] + "x");
        showControls(true);
    }

    private void toggleMute() {
        muted = !muted;
        if (engine != null) engine.setVolume(muted ? 0 : 100);
        btnMute.setText(muted ? getString(R.string.auto) : getString(R.string.pl_mute));
        Ui.toast(this, muted ? getString(R.string.pl_mute) : getString(R.string.volume));
        showControls(true);
    }

    private void showSleepTimer() {
        final int[] mins = {0, 15, 30, 45, 60, 90};
        String[] labels = new String[mins.length];
        labels[0] = getString(R.string.pl_sleep_off);
        for (int i = 1; i < mins.length; i++) labels[i] = getString(R.string.pl_minutes, mins[i]);
        Ui.dialog(this).setTitle(R.string.pl_sleep_title)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        handler.removeCallbacks(sleepStop);
                        if (which == 0) {
                            btnTimer.setText(getString(R.string.pl_timer));
                        } else {
                            long ms = mins[which] * 60000L;
                            handler.postDelayed(sleepStop, ms);
                            btnTimer.setText(mins[which] + "د");
                            Ui.toast(PlayerActivity.this,
                                    getString(R.string.pl_sleep_set, getString(R.string.pl_minutes, mins[which])));
                        }
                        d.dismiss();
                    }
                }).show();
    }

    private void captureFrame() {
        showControls(true);
        grabFrame(0);
    }

    /** PixelCopy can fail right after a seek or on the first frame; retry a few times before giving up. */
    private void grabFrame(final int attempt) {
        if (surface == null || surface.getWidth() <= 0 || surface.getHeight() <= 0) {
            Ui.toast(this, getString(R.string.pl_capture_failed));
            return;
        }
        final Bitmap bmp = Bitmap.createBitmap(surface.getWidth(), surface.getHeight(), Bitmap.Config.ARGB_8888);
        try {
            android.view.PixelCopy.request(surface, bmp, new android.view.PixelCopy.OnPixelCopyFinishedListener() {
                @Override public void onPixelCopyFinished(int result) {
                    if (result == android.view.PixelCopy.SUCCESS) {
                        saveShot(bmp);
                        return;
                    }
                    android.util.Log.w("YallaNshof", "PixelCopy failed code=" + result + " attempt=" + attempt);
                    if (attempt < 2) {
                        handler.postDelayed(new Runnable() {
                            @Override public void run() { grabFrame(attempt + 1); }
                        }, 250);
                    } else {
                        grabWindowFrame();
                    }
                }
            }, handler);
        } catch (Exception e) {
            android.util.Log.w("YallaNshof", "PixelCopy threw " + e);
            Ui.toast(this, getString(R.string.pl_capture_failed));
        }
    }

    /** Some devices refuse a copy straight from the video surface; the window copy covers them (8.0+). */
    private void grabWindowFrame() {
        if (android.os.Build.VERSION.SDK_INT < 26) {
            grabFromStream();
            return;
        }
        try {
            View root = getWindow().getDecorView();
            final Bitmap bmp = Bitmap.createBitmap(root.getWidth(), root.getHeight(), Bitmap.Config.ARGB_8888);
            android.view.PixelCopy.request(getWindow(), bmp, new android.view.PixelCopy.OnPixelCopyFinishedListener() {
                @Override public void onPixelCopyFinished(int result) {
                    if (result == android.view.PixelCopy.SUCCESS) {
                        saveShot(bmp);
                    } else {
                        android.util.Log.w("YallaNshof", "window PixelCopy failed code=" + result);
                        grabFromStream();
                    }
                }
            }, handler);
        } catch (Exception e) {
            android.util.Log.w("YallaNshof", "window PixelCopy threw " + e);
            grabFromStream();
        }
    }

    /** Last resort: pull the frame from the stream itself, which works even when the surface copy fails. */
    private void grabFromStream() {
        final String src = url;
        final long at = engine != null ? engine.position() : 0;
        if (src == null || !(src.startsWith("http://") || src.startsWith("https://"))) {
            Ui.toast(this, getString(R.string.pl_capture_failed));
            return;
        }
        new Thread(new Runnable() {
            @Override public void run() {
                android.media.MediaMetadataRetriever retriever = new android.media.MediaMetadataRetriever();
                Bitmap frame = null;
                try {
                    java.util.HashMap<String, String> headers = new java.util.HashMap<>();
                    headers.put("User-Agent", Downloader.UA);
                    retriever.setDataSource(src, headers);
                    frame = retriever.getFrameAtTime(at * 1000L,
                            android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
                } catch (Exception e) {
                    android.util.Log.w("YallaNshof", "frame grab failed " + e);
                } finally {
                    try { retriever.release(); } catch (Exception ignored) { }
                }
                final Bitmap shot = frame;
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        if (shot != null) saveShot(shot);
                        else Ui.toast(PlayerActivity.this, getString(R.string.pl_capture_failed));
                    }
                });
            }
        }, "shuf-shot").start();
    }

    /** Bitmap waiting for the storage permission on Android 7-9. */
    private Bitmap pendingShot;

    private void saveShot(Bitmap bmp) {
        if (Gallery.needsPermission(this)) {
            pendingShot = bmp;
            requestPermissions(new String[]{android.Manifest.permission.WRITE_EXTERNAL_STORAGE}, 715);
            return;
        }
        writeShot(bmp);
    }

    private void writeShot(Bitmap bmp) {
        String name = "YallaNshof-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss",
                java.util.Locale.US).format(new java.util.Date()) + ".jpg";
        String where = Gallery.save(this, bmp, name);
        if (where == null) {
            Ui.toast(this, getString(R.string.pl_capture_failed));
            return;
        }
        Ui.toast(this, getString(R.string.pl_capture_done) + "\n" + where);
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] granted) {
        super.onRequestPermissionsResult(request, permissions, granted);
        if (request != 715) return;
        Bitmap shot = pendingShot;
        pendingShot = null;
        if (shot == null) return;
        if (granted.length > 0 && granted[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            writeShot(shot);
        } else {
            Ui.toast(this, getString(R.string.pl_capture_failed));
        }
    }

    // ---------- tracks ----------

    private void unsupported() {
        Ui.toast(this, getString(R.string.pl_not_in_light));
    }

    private void showAudioTracks() {
        if (engine == null) return;
        final Engine.Track[] list = engine.audioTracks();
        if (list.length == 0) {
            Ui.toast(this, getString(R.string.no_options));
            return;
        }
        String[] labels = new String[list.length];
        for (int i = 0; i < list.length; i++) labels[i] = list[i].label;
        Ui.dialog(this).setTitle(R.string.audio_track)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        engine.selectAudio(list[which].id);
                        d.dismiss();
                    }
                }).show();
    }

    private void showQuality() {
        if (engine == null) return;
        if (!engine.supports(Engine.FEATURE_VIDEO_TRACKS)) { unsupported(); return; }
        final Engine.Track[] list = engine.videoTracks();
        if (list.length == 0) {
            Ui.toast(this, getString(R.string.no_options));
            return;
        }
        String[] labels = new String[list.length];
        for (int i = 0; i < list.length; i++) labels[i] = list[i].label;
        Ui.dialog(this).setTitle(R.string.quality)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        engine.selectVideo(list[which].id);
                        d.dismiss();
                    }
                }).show();
    }

    private void showSubtitles() {
        if (engine == null) return;
        final Engine.Track[] tracks = engine.subtitleTracks();
        List<String> labels = new ArrayList<>();
        labels.add(getString(R.string.subtitles_off));
        for (Engine.Track t : tracks) labels.add(t.label);
        boolean canFile = engine.supports(Engine.FEATURE_EXTERNAL_SUB);
        boolean canSync = engine.supports(Engine.FEATURE_SUB_DELAY);
        boolean canEnc = engine.supports(Engine.FEATURE_SUB_ENCODING);
        if (canFile) labels.add(getString(R.string.pl_sub_file));
        if (canSync) labels.add(getString(R.string.pl_sync));
        if (canEnc) labels.add(getString(R.string.pl_sub_encoding));
        final int trackCount = tracks.length;
        Ui.dialog(this).setTitle(R.string.subtitles)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            engine.selectSubtitle(-1);
                            btnSub.setText(getString(R.string.subtitles));
                        } else if (which <= trackCount) {
                            engine.selectSubtitle(tracks[which - 1].id);
                            btnSub.setText(getString(R.string.subtitles_on));
                        } else {
                            int extra = which - trackCount - 1;
                            int idx = 0;
                            if (canFile && extra == idx++) { pickSubtitleFile(); d.dismiss(); return; }
                            if (canSync && extra == idx++) { showSubtitleSync(); d.dismiss(); return; }
                            if (canEnc && extra == idx) { showSubtitleEncoding(); d.dismiss(); return; }
                        }
                        d.dismiss();
                    }
                }).show();
    }

    private void pickSubtitleFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"text/*", "application/octet-stream", "application/x-subrip"});
        try {
            startActivityForResult(i, REQ_SUB);
        } catch (Exception e) {
            Ui.toast(this, getString(R.string.no_options));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_SUB && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            externalSub = uri.toString();
            if (engine != null) {
                boolean ok = engine.addExternalSubtitle(externalSub);
                if (ok) btnSub.setText(getString(R.string.subtitles_on));
                else Ui.toast(this, getString(R.string.no_options));
            }
        }
    }

    private void showSubtitleSync() {
        if (engine == null) return;
        if (!engine.supports(Engine.FEATURE_SUB_DELAY)) { unsupported(); return; }
        long cur = engine.subtitleDelay();
        String titleText = getString(R.string.pl_sync) + " (" + (cur / 1000) + " ms)";
        final long[] steps = {0, 250000L, -250000L, 500000L, -500000L, 1000000L, -1000000L};
        String[] labels = {"تصفير", "تقديم 0.25 ث", "تأخير 0.25 ث", "تقديم 0.5 ث", "تأخير 0.5 ث",
                "تقديم 1 ث", "تأخير 1 ث"};
        Ui.dialog(this).setTitle(titleText)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        long next = which == 0 ? 0 : engine.subtitleDelay() + steps[which];
                        engine.setSubtitleDelay(next);
                        Ui.toast(PlayerActivity.this, getString(R.string.pl_sync) + " " + (next / 1000) + " ms");
                        d.dismiss();
                    }
                }).show();
    }

    private void showSubtitleEncoding() {
        if (!engine.supports(Engine.FEATURE_SUB_ENCODING)) { unsupported(); return; }
        final String[] values = {null, "UTF-8", "Windows-1256"};
        String[] labels = {getString(R.string.pl_enc_auto), "UTF-8", "Windows-1256"};
        String cur = store.subEncoding();
        int checked = 0;
        for (int i = 1; i < values.length; i++) if (values[i].equals(cur)) checked = i;
        Ui.dialog(this).setTitle(R.string.pl_sub_encoding)
                .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        store.setSubEncoding(values[which]);
                        d.dismiss();
                        resumeAt = engine == null ? 0 : engine.position();
                        start(url);
                    }
                }).show();
    }

    private void showDecoder() {
        if (!engine.supports(Engine.FEATURE_HW_TOGGLE)) { unsupported(); return; }
        final String[] labels = {getString(R.string.pl_decoder_hw), getString(R.string.pl_decoder_sw)};
        Ui.dialog(this).setTitle(R.string.pl_decoder)
                .setSingleChoiceItems(labels, hwDecoder ? 0 : 1, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        hwDecoder = which == 0;
                        store.setDecoderHw(hwDecoder);
                        updateDecoderLabel();
                        d.dismiss();
                        resumeAt = engine == null ? 0 : engine.position();
                        start(url);
                    }
                }).show();
    }

    private void updateDecoderLabel() {
        if (btnDecoder != null) btnDecoder.setText(hwDecoder ? R.string.decoder_hw : R.string.decoder_sw);
    }

    private void updateTrackLabels() {
        if (engine == null) return;
        if (btnQuality != null) {
            Engine.Track[] v = engine.videoTracks();
            btnQuality.setText(v.length > 0 ? trackLabel(v[0].label, getString(R.string.quality)) : getString(R.string.quality));
        }
        if (btnSub != null) {
            Engine.Track[] s = engine.subtitleTracks();
            btnSub.setText(s.length > 0 ? getString(R.string.subtitles_on) : getString(R.string.subtitles));
        }
    }

    // ---------- gestures ----------

    private void installGestures() {
        gestures = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(android.view.MotionEvent e) {
                if (locked) return true;
                showControls(controls.getVisibility() != View.VISIBLE);
                return true;
            }

            @Override public boolean onDoubleTap(android.view.MotionEvent e) {
                if (locked) return true;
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
                if (locked) return true;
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

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return super.dispatchKeyEvent(event);
        int code = event.getKeyCode();
        if (locked) return super.dispatchKeyEvent(event);

        // the media keys of a TV remote work whatever the controls are doing
        if (code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_HEADSETHOOK
                || code == KeyEvent.KEYCODE_MEDIA_PLAY || code == KeyEvent.KEYCODE_MEDIA_PAUSE) {
            togglePlay();
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD || code == KeyEvent.KEYCODE_MEDIA_NEXT) {
            seekBy(10000);
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_REWIND || code == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
            seekBy(-10000);
            return true;
        }
        if (code == KeyEvent.KEYCODE_MEDIA_STOP) {
            finish();
            return true;
        }

        if (controls.getVisibility() != View.VISIBLE) {
            // the first press only brings the controls back; it never acts blindly
            showControls(true);
            return true;
        }
        if (Tv.isTv(this)) {
            View focus = getCurrentFocus();
            int id = focus == null ? View.NO_ID : focus.getId();
            boolean onNothing = id == View.NO_ID || id == R.id.controls || id == R.id.root;
            if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER
                    || code == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (onNothing) {
                    togglePlay();
                    return true;
                }
                return super.dispatchKeyEvent(event);
            }
            if (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT) {
                // on the centre button (or on the video itself) left/right seek instead of
                // walking the focus around; anywhere else the D-pad moves between controls
                if (onNothing || id == R.id.btn_play) {
                    if (vod) {
                        seekBy(code == KeyEvent.KEYCODE_DPAD_LEFT ? -10000 : 10000);
                        return true;
                    }
                }
            }
        }
        scheduleHide();
        return super.dispatchKeyEvent(event);
    }

    // ---------- aspect, favorites, orientation ----------

    private void cycleAspect() {
        int next = (container.getMode() + 1) % 4;
        container.setMode(next);
        store.setAspect(next);
        updateAspectLabel();
        if (engine != null) engine.setWindowSize(container.getWidth(), container.getHeight());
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
        showControls(true);
    }

    /** «احتمال الحب S01E130» → العنوان لوحده والكود في شارة منفصلة. */
    private void setPlayerTitle(String raw) {
        String text = raw == null ? "" : raw;
        String code = null;
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(.*?)\\s*[\\s·-]*\\bS(\\d{1,3})\\s*E(\\d{1,4})\\b\\s*$")
                .matcher(text);
        if (m.matches() && m.group(1).trim().length() > 0) {
            text = m.group(1).trim();
            code = "S" + m.group(2) + "E" + m.group(3);
        }
        title.setText(text);
        TextView badge = findViewById(R.id.ep_badge);
        if (badge != null) {
            badge.setVisibility(code == null ? View.GONE : View.VISIBLE);
            if (code != null) badge.setText(code);
        }
    }

    /** أسماء المسارات جاية من المحرك إنجليزي (Disable/None): بتتعرض عربي أو تتشال. */
    private String trackLabel(String label, String fallback) {
        if (label == null) return fallback;
        String t = label.trim();
        if (t.isEmpty()) return fallback;
        String low = t.toLowerCase(java.util.Locale.ROOT);
        if (low.equals("disable") || low.equals("disabled") || low.equals("none")
                || low.equals("off") || low.equals("no subtitles")) return fallback;
        return t;
    }

    /** كل خيارات المشغل في قايمة واحدة، في اللاندسكيب والبورتريه. */
    private void showTools(View anchor) {
        final int[] chips = {R.id.btn_audio, R.id.btn_sub, R.id.btn_quality, R.id.btn_aspect,
                R.id.btn_speed, R.id.btn_zoom, R.id.btn_sync, R.id.btn_decoder, R.id.btn_mode,
                R.id.btn_mute, R.id.btn_timer, R.id.btn_restart, R.id.btn_capture, R.id.btn_fav};
        final int[] labels = {R.string.audio_track, R.string.subtitles, R.string.quality, R.string.aspect,
                R.string.speed, R.string.pl_zoom, R.string.pl_sync, R.string.pl_decoder, R.string.stream_mode,
                R.string.pl_mute, R.string.pl_timer, R.string.pl_restart, R.string.pl_capture, R.string.fav_add};
        android.widget.PopupMenu pm = new android.widget.PopupMenu(this, anchor);
        for (int i = 0; i < chips.length; i++) pm.getMenu().add(0, i, i, labels[i]);
        pm.setOnMenuItemClickListener(new android.widget.PopupMenu.OnMenuItemClickListener() {
            @Override public boolean onMenuItemClick(android.view.MenuItem item) {
                int i = item.getItemId();
                View chip = findViewById(chips[i]);
                if (chip != null) chip.performClick();
                return true;
            }
        });
        pm.show();
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    }

    private void toggleFullscreen() {
        if (isLandscape()) {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        } else {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }
        updateFullscreenIcon();
    }

    /** The rotate button flips the screen orientation and playback keeps running. */
    private void toggleRotate() {
        if (isLandscape()) {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        } else {
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        }
        updateFullscreenIcon();
        showControls(true);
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
        applyImmersive();
        if (controls != null && !locked) showControls(true);
        updateFullscreenIcon();
        if (container != null) container.requestLayout();
        handler.postDelayed(this::syncWindow, 120);
        handler.postDelayed(this::syncWindow, 450);
        handler.postDelayed(this::syncWindow, 900);
    }

    private void syncWindow() {
        if (engine != null && container.getWidth() > 0 && container.getHeight() > 0) {
            engine.setWindowSize(container.getWidth(), container.getHeight());
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        enterMiniPlayer();
    }

    private void enterMiniPlayer() {
        if (android.os.Build.VERSION.SDK_INT < 26) return;
        if (engine == null || !engine.isPlaying()) return;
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

    /** In landscape the player goes edge to edge: no status bar, no navigation bar. */
    private void applyImmersive() {
        boolean landscape = getResources().getConfiguration().orientation
                == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        View decor = getWindow().getDecorView();
        if (landscape) {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } else {
            decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    // ---------- lifecycle ----------

    @Override
    protected void onResume() {
        super.onResume();
        applyImmersive();
        started = true;
        if (engine == null) handler.post(begin);
        updateFullscreenIcon();
    }

    private void persistWatching(boolean ended) {
        if (!vod || engine == null || sourceId == null || key == null) return;
        long position = engine.position(), duration = engine.duration();
        lastWrite = android.os.SystemClock.elapsedRealtime();
        if (ended) position = 0;
        else if (duration <= 0 || position < 1000) return;
        savedWatching = position;
        store.saveWatching(sourceId, key, url, name, artwork, episode, position);
        if (key != null && !counted) { counted = true; store.bumpViews(key); }
    }

    @Override
    protected void onPause() {
        super.onPause();
        persistWatching(false);
        started = false;
        handler.removeCallbacks(begin);
        releaseEngine();
        Downloader.releasePlayback(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        Downloader.releasePlayback(this);
        releaseEngine();
    }
}
