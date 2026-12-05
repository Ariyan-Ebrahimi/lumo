# Lumo

An Android video player built with Kotlin, Jetpack Compose and libVLC.

- Plays local videos (MediaStore library, folders, "Open with" from other apps)
- VLC-style player: swipe seek/brightness/volume (up to 200% boost), aspect ratios, tracks, subtitle/audio delay, sleep timer, A-B repeat, bookmarks, equalizer, picture-in-picture, background play
- Subtitle download (OpenSubtitles, bring your own API key) and offline AI subtitles (Vosk) with translation
- Video downloader (yt-dlp) via Share, private PIN vault, kids lock, save as audio, home screen widget

## Build

```
./gradlew assembleDebug
```

Requires JDK 17 and the Android SDK (minSdk 29). Design mockups are in `stitch_midnight_gold_video_player/`.
