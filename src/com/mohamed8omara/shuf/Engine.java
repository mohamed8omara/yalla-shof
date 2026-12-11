package com.mohamed8omara.shuf;

/** Playback engine boundary: libVLC in the full build, Media3/ExoPlayer in the light build. */
public interface Engine {
    String FEATURE_SUB_ENCODING = "subEncoding";
    String FEATURE_SUB_DELAY = "subDelay";
    String FEATURE_HW_TOGGLE = "hwToggle";
    String FEATURE_EXTERNAL_SUB = "externalSub";
    String FEATURE_SCALE = "scale";
    String FEATURE_VIDEO_TRACKS = "videoTracks";

    class Track {
        public final int id;
        public final String label;
        public Track(int id, String label) { this.id = id; this.label = label; }
    }

    interface Listener {
        void onPlaying();
        void onPaused();
        void onEnded();
        void onError();
        void onBuffering(boolean buffering);
        void onVideoSize(int width, int height);
        void onTracks();

        void onProgress(long position, long duration);
    }

    void setListener(Listener l);

    void play(String url, long startMs);

    void stop();

    void release();

    void pause();

    void resume();

    boolean isPlaying();

    void seekTo(long ms);

    long position();

    long duration();

    void setRate(float rate);

    void setVolume(int volume);

    void setScale(float scale);

    void setWindowSize(int width, int height);

    Track[] audioTracks();

    void selectAudio(int id);

    Track[] videoTracks();

    void selectVideo(int id);

    Track[] subtitleTracks();

    void selectSubtitle(int id);

    boolean addExternalSubtitle(String uri);

    long subtitleDelay();

    void setSubtitleDelay(long micros);

    boolean supports(String feature);

    String name();
}
