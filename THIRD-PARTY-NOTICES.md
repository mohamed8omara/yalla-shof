# Third-party notices

## libVLC (full build only)

The full build of Yalla Nshof uses libVLC from the VLC project through the official artifact
`org.videolan.android:libvlc-all:3.6.5`.

- License: GNU Lesser General Public License v2.1 (LGPL-2.1).
- License text: https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html
- Project: https://www.videolan.org/vlc/libvlc.html · Source: https://code.videolan.org/videolan/vlc-android
- The library is used unmodified and linked dynamically: its `.so` files ship separately inside the
  APK under `lib/<abi>/`, so they can be replaced with another compatible libVLC build.
- Users who do not want libVLC at all can use the light build, which ships Media3/ExoPlayer only and
  contains no libVLC code or native libraries.
- libVLC is not relicensed by this project; copyright stays with VideoLAN and the VLC authors.

## Media3 / ExoPlayer (both builds)

AndroidX Media3, Apache License 2.0 — https://developer.android.com/jetpack/androidx/releases/media3

## AndroidX Core / Lifecycle

Apache License 2.0.

## TMDB

"This product uses the TMDB API but is not endorsed or certified by TMDB."

## ffmpeg (through ffmpeg-kit-min 8.1.9)

The arm64 build can remux a finished transport stream to MP4 with ffmpeg, using the
`dev.ffmpegkit-maintained:ffmpeg-kit-min:8.1.9` Android library (an AAR that packages
ffmpeg built with `--enable-lgpl`). ffmpeg is licensed under the LGPL version 3; the
library is used as a separate component, unmodified, and only through its public API.
No ffmpeg source is included in this repository.

- ffmpeg: https://ffmpeg.org/ — LGPL v3 — source for the exact build: https://github.com/ffmpegkit-maintained/ffmpeg
- ffmpeg-kit packaging: https://github.com/ffmpegkit-maintained/ffmpeg-kit — LGPL v3
- The library ships arm64-v8a and x86_64 only, so the armeabi-v7a APK does not include it.

"This product uses the TMDB API but is not endorsed or certified by TMDB."
