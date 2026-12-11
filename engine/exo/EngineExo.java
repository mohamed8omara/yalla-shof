package com.mohamed8omara.shuf;

import android.content.Context;
import android.view.SurfaceView;

import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.PlaybackParameters;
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

/** Media3 / ExoPlayer engine: the light build, no native libraries. */
public class EngineExo implements Engine {
    private final ExoPlayer player;
    private final Store store;
    private Listener listener;

    private final List<TrackGroup> audioGroups = new ArrayList<>();
    private final List<Integer> audioIndexes = new ArrayList<>();
    private final List<TrackGroup> videoGroups = new ArrayList<>();
    private final List<Integer> videoIndexes = new ArrayList<>();
    private final List<TrackGroup> textGroups = new ArrayList<>();
    private final List<Integer> textIndexes = new ArrayList<>();

    public EngineExo(Context ctx, SurfaceView surface) {
        store = Store.get(ctx);
        int secs = Math.max(5, store.bufferSeconds());
        DefaultLoadControl load = new DefaultLoadControl.Builder()
                .setBufferDurationsMs(secs * 1000, secs * 4000, 1200, 2500)
                .build();
        player = new ExoPlayer.Builder(ctx)
                .setLoadControl(load)
                .setMediaSourceFactory(Downloader.mediaSources(ctx))
                .build();
        player.setVideoSurfaceView(surface);
        player.addListener(new Player.Listener() {
            @Override public void onPlaybackStateChanged(int state) {
                if (listener != null) listener.onBuffering(state == Player.STATE_BUFFERING);
                if (state == Player.STATE_ENDED && listener != null) listener.onEnded();
            }

            @Override public void onIsPlayingChanged(boolean playing) {
                if (listener == null) return;
                if (playing) listener.onPlaying();
                else listener.onPaused();
            }

            @Override public void onVideoSizeChanged(VideoSize size) {
                if (listener != null && size.width > 0 && size.height > 0) {
                    listener.onVideoSize(size.width, size.height);
                }
            }

            @Override public void onTracksChanged(Tracks tracks) {
                rebuildTrackLists();
                if (listener != null) listener.onTracks();
            }

            @Override public void onPlayerError(PlaybackException error) {
                if (listener != null) listener.onError();
            }
        });
    }

    private void rebuildTrackLists() {
        audioGroups.clear(); audioIndexes.clear();
        videoGroups.clear(); videoIndexes.clear();
        textGroups.clear(); textIndexes.clear();
        Tracks tracks = player.getCurrentTracks();
        for (Tracks.Group g : tracks.getGroups()) {
            for (int i = 0; i < g.length; i++) {
                int type = g.getType();
                if (type == C.TRACK_TYPE_AUDIO) { audioGroups.add(g.getMediaTrackGroup()); audioIndexes.add(i); }
                else if (type == C.TRACK_TYPE_VIDEO) { videoGroups.add(g.getMediaTrackGroup()); videoIndexes.add(i); }
                else if (type == C.TRACK_TYPE_TEXT) { textGroups.add(g.getMediaTrackGroup()); textIndexes.add(i); }
            }
        }
    }

    private static String label(androidx.media3.common.Format f, String fallback) {
        if (f.label != null) return f.label;
        if (f.language != null) return f.language;
        if (f.height > 0) return f.height + "p";
        return fallback;
    }

    @Override public void setListener(Listener l) { listener = l; }

    @Override
    public void play(String url, long startMs) {
        player.setMediaItem(MediaItem.fromUri(url), startMs > 0 ? startMs : C.TIME_UNSET);
        player.prepare();
        player.setPlayWhenReady(true);
    }

    @Override public void stop() { player.stop(); }

    @Override public void release() { player.release(); }

    @Override public void pause() { player.pause(); }

    @Override public void resume() { player.play(); }

    @Override public boolean isPlaying() { return player.isPlaying(); }

    @Override public void seekTo(long ms) { player.seekTo(Math.max(0, ms)); }

    @Override public long position() { return player.getCurrentPosition(); }

    @Override public long duration() { return player.getDuration(); }

    @Override public void setRate(float rate) { player.setPlaybackParameters(new PlaybackParameters(rate)); }

    @Override public void setVolume(int volume) { player.setVolume(Math.max(0, Math.min(100, volume)) / 100f); }

    @Override public void setScale(float scale) { }

    @Override public void setWindowSize(int width, int height) { }

    @Override
    public Track[] audioTracks() {
        rebuildTrackLists();
        Track[] out = new Track[audioGroups.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = new Track(i, label(audioGroups.get(i).getFormat(audioIndexes.get(i)), "مسار " + (i + 1)));
        }
        return out;
    }

    @Override
    public void selectAudio(int id) {
        if (id < 0 || id >= audioGroups.size()) return;
        TrackSelectionParameters.Builder b = player.getTrackSelectionParameters().buildUpon();
        b.setOverrideForType(new TrackSelectionOverride(audioGroups.get(id), audioIndexes.get(id)));
        player.setTrackSelectionParameters(b.build());
    }

    @Override
    public Track[] videoTracks() {
        rebuildTrackLists();
        Track[] out = new Track[videoGroups.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = new Track(i, label(videoGroups.get(i).getFormat(videoIndexes.get(i)), "جودة " + (i + 1)));
        }
        return out;
    }

    @Override
    public void selectVideo(int id) {
        if (id < 0 || id >= videoGroups.size()) return;
        TrackSelectionParameters.Builder b = player.getTrackSelectionParameters().buildUpon();
        b.setOverrideForType(new TrackSelectionOverride(videoGroups.get(id), videoIndexes.get(id)));
        player.setTrackSelectionParameters(b.build());
    }

    @Override
    public Track[] subtitleTracks() {
        rebuildTrackLists();
        Track[] out = new Track[textGroups.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = new Track(i, label(textGroups.get(i).getFormat(textIndexes.get(i)), "ترجمة " + (i + 1)));
        }
        return out;
    }

    @Override
    public void selectSubtitle(int id) {
        TrackSelectionParameters.Builder b = player.getTrackSelectionParameters().buildUpon();
        if (id < 0) {
            b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true);
            b.clearOverridesOfType(C.TRACK_TYPE_TEXT);
        } else if (id < textGroups.size()) {
            b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false);
            b.setOverrideForType(new TrackSelectionOverride(textGroups.get(id), textIndexes.get(id)));
        }
        player.setTrackSelectionParameters(b.build());
    }

    @Override public boolean addExternalSubtitle(String uri) { return false; }

    @Override public long subtitleDelay() { return 0; }

    @Override public void setSubtitleDelay(long micros) { }

    @Override
    public boolean supports(String feature) {
        return FEATURE_VIDEO_TRACKS.equals(feature);
    }

    @Override public String name() { return "Media3 ExoPlayer"; }
}
