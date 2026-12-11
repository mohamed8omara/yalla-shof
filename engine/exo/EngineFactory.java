package com.mohamed8omara.shuf;

import android.content.Context;
import android.view.SurfaceView;

/** Build-time engine choice: the light build ships Media3/ExoPlayer and no libVLC. */
public class EngineFactory {
    /** Shown in About: engine name and licence. */
    public static final String ABOUT_ENGINE = "المشغل: Media3 / ExoPlayer (Apache-2.0).";

    public static Engine create(Context c, SurfaceView surface) {
        return new EngineExo(c, surface);
    }
}
