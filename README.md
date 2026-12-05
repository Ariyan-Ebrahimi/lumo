<div align="center">

# Lumo

**A fast, full-featured video player for Android, powered by libVLC.**

[![Release](https://img.shields.io/github/v/release/Ariyan-Ebrahimi/lumo?color=E8B43A)](https://github.com/Ariyan-Ebrahimi/lumo/releases/latest)
![Android](https://img.shields.io/badge/Android-10%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Engine](https://img.shields.io/badge/engine-libVLC%203.7-FF8800?logo=vlcmediaplayer&logoColor=white)

[Download APK](https://github.com/Ariyan-Ebrahimi/lumo/releases/latest) · [Features](#features) · [Build](#build-from-source)

</div>

---

Lumo plays almost any video file (MKV, MP4, AVI, WebM, HEVC, and more) with VLC's engine, wrapped in a dark "Midnight Gold" interface built with Jetpack Compose. It adds offline AI subtitles, a built-in downloader and a private vault.

## Features

### Playback
- **libVLC engine:** plays nearly every container and codec, with embedded audio and subtitle tracks
- **Gesture controls:** swipe to seek, swipe the edges for brightness and volume, pinch to zoom
- **Volume boost:** up to 200%
- **Aspect ratios:** Best fit, Fill, Stretch, plus 12 fixed ratios
- **Resume:** picks up where you stopped, with a one-tap *Start over*
- **Seek preview:** shows frame thumbnails while you drag the seek bar
- **Picture-in-picture** and **background playback**, with a media notification
- **Sleep timer**, **jump to time**, **playback speed**, **A-B repeat**, **bookmarks**, **repeat one/all**
- **10-band equalizer** with presets, and a **night mode** that evens out loud and quiet parts
- **Play as audio**, **orientation lock** and **kids lock** (hold for 2 seconds to unlock)

### Subtitles
- Pick embedded tracks or load an external file, and adjust subtitle and audio delay
- **OpenSubtitles search and download** (you enter your own free API key)
- **Offline AI subtitles:** on-device speech recognition (Vosk) for English, Persian and Turkish, with optional on-device translation (ML Kit)

### Library
- Home screen with *Continue watching*, the newest videos, sorting, and grid or list view
- Folder browsing, search and watch statistics
- **Open with Lumo** from any app (Telegram, file managers, browsers)
- Rename, share and delete files, or **save a video as audio** (`.m4a`)
- **Private vault:** hide videos behind a PIN or fingerprint
- **Continue watching** home screen widget
- **Cast** to devices on your network that support it

### Downloader
- Download videos from YouTube, TikTok, Instagram and other sites (powered by yt-dlp)
- Share a link to Lumo from any app to start a download
- Saves files to `Movies/Lumo`, where they show up in the library

## Install

1. Download `Lumo-v2.0.0.apk` from the [latest release](https://github.com/Ariyan-Ebrahimi/lumo/releases/latest).
2. Open it on your phone and allow installs from unknown sources if Android asks.

**Requirements:** Android 10 (API 29) or newer, on a 64-bit ARM device (`arm64-v8a`).

## Build from source

Requirements: JDK 17 and the Android SDK (compile SDK 36).

```bash
git clone https://github.com/Ariyan-Ebrahimi/lumo.git
cd lumo
./gradlew testDebugUnitTest assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

## Project structure

```
app/src/main/java/com/lumo/video/
├── data/        MediaStore repository, settings and stores, downloader,
│                subtitles (OpenSubtitles, Vosk), vault, audio export
├── playback/    libVLC player, media session service, sound engine
├── ui/          one Compose file per screen (library, player, folders, ...)
└── MainActivity.kt, ContinueWidget.kt
stitch_midnight_gold_video_player/   original UI design mockups
```

## Built with

- [Kotlin](https://kotlinlang.org/) and [Jetpack Compose](https://developer.android.com/compose)
- [libVLC for Android](https://code.videolan.org/videolan/vlc-android): playback engine
- [AndroidX Media3](https://developer.android.com/media/media3): media session and notification
- [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) (yt-dlp + FFmpeg): downloader
- [Vosk](https://alphacephei.com/vosk/): offline speech recognition
- [ML Kit Translation](https://developers.google.com/ml-kit/language/translation): on-device translation
- [Coil](https://coil-kt.github.io/coil/): thumbnails

## Disclaimer

Only download content you have the right to download. Lumo is not affiliated with VideoLAN, YouTube, TikTok or Instagram.
