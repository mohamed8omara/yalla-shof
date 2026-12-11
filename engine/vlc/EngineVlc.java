package com.mohamed8omara.shuf;

import android.content.Context;
import android.net.Uri;
import android.view.SurfaceView;

import org.videolan.libvlc.LibVLC;
import org.videolan.libvlc.Media;
import org.videolan.libvlc.MediaPlayer;
import org.videolan.libvlc.interfaces.IMedia;
import org.videolan.libvlc.interfaces.IVLCVout;

import java.util.ArrayList;

/**
 * libVLC engine (LGPL 2.1, used through the published Maven artifact and dynamically linked).
 * Everything engine specific lives here; the player screen only talks to Engine.
 */
public class EngineVlc implements Engine {
    private static LibVLC libVLC;

    private final MediaPlayer player;
    private final IVLCVout vout;
    private final Store store;
    private Listener listener;
    private boolean hw;
    private String externalSub;

    public EngineVlc(Context ctx, SurfaceView surface) {
        store = Store.get(ctx);
        hw = store.decoderHw();
        if (libVLC == null) {
            ArrayList<String> args = new ArrayList<>();
            args.add("--audio-time-stretch");
            args.add("--no-drop-late-frames");
            args.add("--no-skip-frames");
            libVLC = new LibVLC(ctx.getApplicationContext(), args);
        }
        player = new MediaPlayer(libVLC);
        player.setEventListener(this::onEvent);
        vout = player.getVLCVout();
        vout.setVideoView(surface);
        vout.attachViews();
    }

    private void onEvent(MediaPlayer.Event e) {
        if (e == null || listener == null) return;
        switch (e.type) {
            case MediaPlayer.Event.Playing:
                listener.onBuffering(false);
                listener.onPlaying();
                listener.onTracks();
                break;
            case MediaPlayer.Event.Paused:
                listener.onPaused();
                break;
            case MediaPlayer.Event.Buffering:
                listener.onBuffering(e.getBuffering() < 100f);
                break;
            case MediaPlayer.Event.Opening:
                listener.onBuffering(true);
                break;
            case MediaPlayer.Event.EndReached:
                listener.onEnded();
                break;
            case MediaPlayer.Event.EncounteredError:
                listener.onError();
                break;
            case MediaPlayer.Event.TimeChanged:
            case MediaPlayer.Event.LengthChanged:
            case MediaPlayer.Event.SeekableChanged:
                listener.onProgress(player.getTime(), player.getLength());
                break;
            case MediaPlayer.Event.Vout:
            case MediaPlayer.Event.ESSelected:
                onVideoOut();
                listener.onTracks();
                break;
            case MediaPlayer.Event.ESAdded:
            case MediaPlayer.Event.ESDeleted:
                listener.onTracks();
                break;
            default:
                break;
        }
    }

    private void onVideoOut() {
        IMedia.VideoTrack t = player.getCurrentVideoTrack();
        if (t != null && t.width > 0 && t.height > 0 && listener != null) {
            listener.onVideoSize(t.width, t.height);
        }
    }

    @Override public void setListener(Listener l) { listener = l; }

    @Override
    public void play(String url, long startMs) {
        Media media = new Media(libVLC, Uri.parse(url));
        if (!hw) media.addOption(":avcodec-hw=none");
        if (startMs > 1000) media.addOption(":start-time=" + (startMs / 1000.0));
        int cache = Math.max(500, store.bufferSeconds() * 1000);
        media.addOption(":network-caching=" + cache);
        media.addOption(":live-caching=" + cache);
        String enc = store.subEncoding();
        if (enc != null) media.addOption(":subsdec-encoding=" + enc);
        player.setMedia(media);
        media.release();
        if (externalSub != null) player.addSlave(IMedia.Slave.Type.Subtitle, Uri.parse(externalSub), true);
        player.play();
    }

    @Override public void stop() { player.stop(); }

    @Override
    public void release() {
        try { player.setEventListener(null); } catch (Exception ignored) { }
        try { player.stop(); } catch (Exception ignored) { }
        try { if (vout != null && vout.areViewsAttached()) vout.detachViews(); } catch (Exception ignored) { }
        try { player.release(); } catch (Exception ignored) { }
    }

    @Override public void pause() { player.pause(); }

    @Override public void resume() { player.play(); }

    @Override public boolean isPlaying() { return player.isPlaying(); }

    @Override public void seekTo(long ms) { player.setTime(Math.max(0, ms)); }

    @Override public long position() { return player.getTime(); }

    @Override public long duration() { return player.getLength(); }

    @Override public void setRate(float rate) { player.setRate(rate); }

    @Override public void setVolume(int volume) { player.setVolume(volume); }

    @Override public void setScale(float scale) { player.setScale(scale); }

    @Override
    public void setWindowSize(int w, int h) {
        try { if (vout != null && w > 0 && h > 0) vout.setWindowSize(w, h); } catch (Exception ignored) { }
    }

    @Override
    public Track[] audioTracks() {
        MediaPlayer.TrackDescription[] t = player.getAudioTracks();
        if (t == null) return new Track[0];
        Track[] out = new Track[t.length];
        for (int i = 0; i < t.length; i++) out[i] = new Track(t[i].id, t[i].name);
        return out;
    }

    @Override public void selectAudio(int id) { player.setAudioTrack(id); }

    @Override
    public Track[] videoTracks() {
        MediaPlayer.TrackDescription[] t = player.getVideoTracks();
        if (t == null) return new Track[0];
        Track[] out = new Track[t.length];
        for (int i = 0; i < t.length; i++) out[i] = new Track(t[i].id, t[i].name);
        return out;
    }

    @Override public void selectVideo(int id) { player.setVideoTrack(id); }

    @Override
    public Track[] subtitleTracks() {
        MediaPlayer.TrackDescription[] t = player.getSpuTracks();
        if (t == null) return new Track[0];
        Track[] out = new Track[t.length];
        for (int i = 0; i < t.length; i++) out[i] = new Track(t[i].id, t[i].name);
        return out;
    }

    @Override public void selectSubtitle(int id) { player.setSpuTrack(id); }

    @Override
    public boolean addExternalSubtitle(String uri) {
        externalSub = uri;
        return player.addSlave(IMedia.Slave.Type.Subtitle, Uri.parse(uri), true);
    }

    @Override public long subtitleDelay() { return player.getSpuDelay(); }

    @Override public void setSubtitleDelay(long micros) { player.setSpuDelay(micros); }

    @Override
    public boolean supports(String feature) {
        if (FEATURE_HW_TOGGLE.equals(feature)) return true;
        return FEATURE_SUB_ENCODING.equals(feature) || FEATURE_SUB_DELAY.equals(feature)
                || FEATURE_EXTERNAL_SUB.equals(feature) || FEATURE_SCALE.equals(feature)
                || FEATURE_VIDEO_TRACKS.equals(feature);
    }

    @Override public String name() { return "libVLC " + LibVLC.version(); }
}
