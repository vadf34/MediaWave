# MediaWave

<div align="center">

**A modern media downloader and player for Android**

Download videos and audio from YouTube, TikTok, Instagram, and 1,800+ other sites

![Android](https://img.shields.io/badge/Android-10%2B-brightgreen?logo=android)
![Version](https://img.shields.io/badge/Version-1.1.0-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-purple?logo=kotlin)
[![Download APK](https://img.shields.io/badge/Download-APK-green?style=flat&logo=android)](https://github.com/vadf34/MediaWave/releases/latest)

**🌍 English · [Українська](README.uk.md) · [Русский](README.ru.md)**

</div>

---

## 📱 Screenshots

<div align="center">

| Home | History | Profile Parser | Platform Selector | Settings |
|:-------:|:-------:|:--------------:|:---------------:|:---------:|
| <img src="docs/screenshots/screen_home.png?v=2" width="140"/> | <img src="docs/screenshots/screen_history.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser.png?v=2" width="140"/> | <img src="docs/screenshots/screen_parser_select.png?v=2" width="140"/> | <img src="docs/screenshots/screen_settings.png?v=2" width="140"/> |

</div>

---

## ✨ Features

### ▶️ Built-in player
Open any downloaded file straight from **History** and keep watching or listening without leaving the app. The player supports:

- a queue of all completed, locally downloaded files;
- previous/next track navigation;
- seek bar, ±10 second skip and playback speed (0.5×–2×);
- a playlist sheet with thumbnails;
- local files only — no direct URL or streaming playback.

External players are still available from the item menu with **Open with another app**.

### 🔗 URL-based download
Copy a link to any video or post and paste it into the app, or enable **Auto paste** to fill the field from the clipboard on launch. The download engine is powered by yt-dlp, which can be updated from Settings.

### 👤 Profile parser
Enter a username or account URL to browse videos and photos from a profile. Supported platforms include Instagram, TikTok, YouTube, Twitter/X, Facebook, VKontakte, Reddit, Pinterest, Twitch and Rumble. Select the files you want and download them together.

### 📋 Download history
Every download is stored with its status, thumbnail, creator, timestamp and file size. Filter the library by **All / Video / Audio**, play completed files in the built-in player, copy the source link, share the file or remove it.

### 🎬 Manual format & quality selection
Before downloading, MediaWave can fetch real formats from yt-dlp and let you choose exactly what to save:

- **Quick presets** — HD, Standard, Audio only (MP3);
- **Manual formats** — pick a specific video/audio format (resolution, container, fps, codec, approximate size);
- **Subtitles** — download available/manual or auto subtitles and optionally embed them into video files.

### 🍪 Cookie profiles
Import cookies from your browser to download private or authenticated content. Multiple profiles are supported and only enabled profiles are used for matching downloads.

### ⚡ Background downloads
Downloads continue in a Foreground Service while the app is minimized. An ongoing notification shows progress and speed, and completed or failed downloads get a separate notification. Links shared to MediaWave can start downloading even when the app was not open.

### 🎨 Theme and design
A dark-first Material 3 interface with deeper surfaces, an accent gradient, floating navigation, refreshed cards and subtle transitions. Light theme is also supported.

### 🌍 Languages
The interface can be switched between **Ukrainian, Russian, English, German, Spanish, French, Portuguese and Chinese**. Ukrainian, Russian and English are fully translated; the other locales fall back to English for newer strings.

---

## 📂 Storage locations

| Type | Public directory | Fallback without all-files access |
|-----|------------------|-----------------------------------|
| 🎬 Video | `Movies/MediaWave` | `Android/data/com.mediawave.downloader/files/Movies/MediaWave` |
| 🎵 Audio | `Music/MediaWave` | `Android/data/com.mediawave.downloader/files/Music/MediaWave` |
| 👤 Profile downloads | `Movies/MediaWave/<Platform>_<username>` or `Music/MediaWave/<Platform>_<username>` | app-specific `Movies` / `Music` folders |

The debug build uses the `com.mediawave.downloader.debug` package, so its fallback path contains `.debug`.

---

## 🛠️ Tech stack

| Component | Technology |
|-----------|-----------|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository |
| DI | Hilt |
| Database | Room |
| Download engine | youtubedl-android (yt-dlp, FFmpeg, Aria2c) |
| Media playback | AndroidX Media3 / ExoPlayer |
| Navigation | Navigation Compose |
| Preferences | DataStore Preferences |
| Image loading | Coil |
| Serialization | Kotlinx Serialization |

---

## 📋 Requirements

- Android **10+** (API 29)
- Internet connection
- ~50 MB of free storage for the yt-dlp binary (downloaded automatically on first launch)
- JDK 17 and Android SDK 34 to build from source

---

## 🚀 Build instructions

1. Clone the repository.
2. Open the project in **Android Studio Hedgehog** or later.
3. Sync Gradle.
4. Run on a physical device or emulator (API 29+).

From the command line:

```bash
git clone https://github.com/vadf34/MediaWave.git
cd MediaWave
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

---

## 📁 Project structure

```
app/src/main/java/com/mediawave/downloader/
├── MainActivity.kt                  — app entry point and navigation
├── MediaWaveApp.kt                  — Application class (Hilt)
├── data/
│   ├── db/                          — Room database and DAOs
│   ├── model/                       — data models
│   └── repository/                  — repositories and DataStore
├── di/                              — Hilt modules
├── download/
│   ├── DownloadManager.kt           — download queue and yt-dlp integration
│   └── DownloadService.kt           — foreground service and notifications
├── ui/
│   ├── screens/
│   │   ├── home/                    — URL input and download screen
│   │   ├── history/                 — library, filters and playback entry point
│   │   ├── player/                  — built-in Media3 player and queue
│   │   ├── profile/                 — profile parser
│   │   ├── settings/                — app settings and backup
│   │   └── cookies/                 — cookie management
│   └── theme/                       — Material 3 theme, colors and gradients
└── util/
    ├── BackupManager.kt             — settings/history backup and restore
    └── LocaleHelper.kt              — locale/language switching
```

---

## ☕ Support the project

If you enjoy using MediaWave and would like to support its development, you can do so here:

[![Donate](https://img.shields.io/badge/Donate-Donatello-5865F2?style=for-the-badge&logo=ko-fi&logoColor=white)](https://donatello.to/nexid)

[![Support me on Ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/nexid)

![USDT](https://img.shields.io/badge/USDT%20(TRC20)-26A17B?style=for-the-badge&logo=tether&logoColor=white) `TQfyjiAByrvJDke6dGgvzC8NN8TKifkCMY`

Any support motivates faster bug fixes! ✨
