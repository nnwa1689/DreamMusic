# DreamMusic

English | [繁體中文](README.zh-TW.md)

An unofficial, Apple TV-inspired **Apple Music** client built for **Android TV / Google TV** using Jetpack Compose and a background MusicKit WebView playback engine.

> **Disclaimer**: DreamMusic is an independent, unofficial open-source project for personal and educational use. It is not affiliated with, endorsed by, or sponsored by Apple Inc. An active Apple Music subscription is required to stream full tracks via official Widevine DRM.

## Screenshots

### Now Playing & Time-Synced Lyrics (Collapsed Sidebar)
![DreamMusic Time-Synced Lyrics](screenshots/05_lyrics.png)

| Home & Synced Library | Now Playing |
| :---: | :---: |
| ![Home](screenshots/01_home.png) | ![Now Playing](screenshots/04_now_playing.png) |

| Album / Playlist Detail | Artist Page |
| :---: | :---: |
| ![Album Detail](screenshots/02_collection.png) | ![Artist Page](screenshots/03_artist.png) |

## Features

- **Native Apple TV-Style UI (Jetpack Compose)**
  - Borderless frosted glass sidebar (collapsible to a compact `78dp` icon rail) with live clock.
  - Pure rounded artwork cards with smooth focus lift, zero clutter, and single-click D-pad responsiveness.
  - Embedded **GenSenRounded2TW (源泉圓體台灣版)** for crisp 10-foot Traditional Chinese / English / Japanese readability.
- **Full Library & Synced Playlists**
  - Syncs your Apple Music playlists, recently played items, library artists, library albums, and songs directly via Apple Music REST API.
  - Dedicated **Artist Pages** (all catalog albums + top songs), **Complete Album** lookup from library albums, **Full Albums Grid**, and catalog **Search**.
  - **1-Click Favorite & Add to Playlist**: Toggle Apple Music Favorites (with batch status sync across all lists and Now Playing) and add any track to your editable playlists via a frosted-glass TV picker.
- **Settings, About & Multi-Language UI**
  - Dedicated **Settings** screen (animated **Resync Library** with last-synced timestamp, custom Apple TV-style frosted-glass **Language** picker for `System Default` / `繁體中文` / `English`, **WebView Mode**, **Sign Out**, **Stop & Exit**, and **About DreamMusic**), keeping the sidebar clean with only navigation tabs and collapse toggle.
- **2GB RAM TV Box Memory Optimization**
  - Disables hidden WebView image loading in Native mode (`blockNetworkImage`), uses `RGB_565` with a 10% Coil memory cache cap, and renders a crisp `720×720` blurred album backdrop for smooth performance on 2GB RAM Google TV boxes.
- **Time-Synced Lyrics (TTML)**
  - Borderless floating lyrics over a deepened blurred album backdrop with `0.85s` lead-time highlighting, smooth auto-scroll, and click-to-seek on any lyric line.
  - 1-click lyrics shortcut in the bottom mini-player bar; press **Back** to dismiss lyrics cleanly.
- **Uninterrupted Background Playback & Low Overhead**
  - Foreground `mediaPlayback` service (`PlaybackService`) with `PARTIAL_WAKE_LOCK` and `MediaSessionCompat`.
  - Decoupled playback clock `StateFlow` prevents full-screen recomposition while playing; lightweight `240x240` artwork source for smooth TV GPU blur.
  - 4-layer playback fallback chain (`collection queue` → `batch songs` → `library ID` → `catalog ID`) with instant loading feedback and error toasts.
- **Seamless First-Time Login & Full Logout**
  - Auto-taps the Apple Music web Sign-In button using native Android `MotionEvent` (with a blocking loading overlay to prevent accidental remote presses), supports cross-origin Apple ID / 2FA modals via native virtual cursor, and automatically returns to Native TV Mode once authorized.
  - 1-minute connection timeout guidance and full **Logout** (clears cookies, `WebStorage`, cache, and in-memory state).
- **Multi-Language UI (English & Traditional Chinese)**
  - Follows your Android TV system language by default (English fallback for all other regions), with an in-app **Language** switcher in the sidebar and menu (`System Default` / `繁體中文` / `English`) that applies immediately without interrupting music playback.

## Tech Stack

- **Language & Build**: Kotlin 2.2.10, Android Gradle Plugin 9.0.0, Gradle 9.1.0 (`minSdk 26`, `targetSdk 35`, `compileSdk 36`)
- **UI**: Jetpack Compose (BOM `2025.05.00`), Material 3, Coil Compose `2.7.0`
- **Networking**: OkHttp `4.12.0`, Kotlin Coroutines `1.9.0`
- **Media**: AndroidX Media `1.7.0`, Chromium WebView Widevine EME + MusicKit JS

## Tested Device & Performance

Measured over a 90-second active browsing + playback + live-lyrics session (sampled every 5s via `adb dumpsys meminfo` & `dumpsys cpuinfo`):

- **Device**: Xiaomi TV Box (`MiTV-AFMU0`)
- **OS**: Google TV / Android 14 (API 34)
- **RAM**: 2 GB (`1917 MB` usable)
- **Display**: 1920 × 1080 (`xhdpi`)

| Metric | Min | Avg | Max | Notes |
| :--- | :---: | :---: | :---: | :--- |
| **Total PSS** | `347.3 MB` | `~404 MB` | `429.6 MB` | Stable across session (no memory leak) |
| **Java Heap** | `9.3 MB` | `~12.8 MB` | `15.2 MB` | Kotlin / Jetpack Compose UI |
| **Native Heap** | `17.0 MB` | `~20.2 MB` | `23.2 MB` | Steady native footprint |
| **Graphics (GPU)** | `148.4 MB` | `~197 MB` | `211.4 MB` | Background WebView layer + Compose blur |
| **CPU Usage** | — | `~18.5%` | — | ~74% of 1 core on quad-core SoC during active navigation + playback |

## Build & Install

```bash
# Build Debug APK
./gradlew assembleDebug

# Install to Android TV / Google TV over ADB
adb connect <TV_IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Remote Shortcuts

| Button | Action |
| :--- | :--- |
| D-pad / OK | Navigate and select |
| Back | Dismiss lyrics / navigate back; minimizes to background (keeps playing) at root |
| Menu / Long-press Back | Open TV menu (Switch Native/WebView mode, Virtual Cursor, Stop & Exit) |
| Media Keys | Play / Pause / Next / Previous |

## Credits & Licenses

- Concept by **teddream.tw**, developed with **Antigravity**.
- Source code licensed under the [MIT License](LICENSE).
- Bundled font: **GenSenRounded2TW (源泉圓體)** by [ButTaiwan/gensen-font](https://github.com/ButTaiwan/gensen-font), licensed under **SIL Open Font License 1.1**.
