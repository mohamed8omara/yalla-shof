package com.mohamed8omara.shuf;

import android.content.Context;
import android.view.SurfaceView;

/** Build-time engine choice: the full build ships libVLC. */
public class EngineFactory {
    /** Shown in About: engine name and licence. */
    public static final String ABOUT_ENGINE = "المشغل: libVLC (مكتبة LGPL 2.1، تعمل كدالة خارجية قابلة للاستبدال).\nlibVLC — https://www.videolan.org/vlc/libvlc.html";

    public static Engine create(Context c, SurfaceView surface) {
        return new EngineVlc(c, surface);
    }
}
