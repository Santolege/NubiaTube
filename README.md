<p align="center">
  <img src="assets/icon.png" alt="NubiaTube Icon" width="144" height="144" />
</p>

<h1 align="center">NubiaTube</h1>

<p align="center">
  <b>Fast Native YouTube Client &amp; Live Streaming Studio for Legacy Android (6.0+)</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-6.0%2B%20(API%2023)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 6.0+" />
  <img src="https://img.shields.io/badge/Release-v1.1.0-FF0033?style=for-the-badge" alt="Release v1.1.0" />
  <img src="https://img.shields.io/badge/License-MIT-blue?style=for-the-badge" alt="MIT License" />
  <img src="https://img.shields.io/badge/Languages-EN%20%7C%20RU%20%7C%20UK-orange?style=for-the-badge" alt="EN RU UK" />
</p>

---

**NubiaTube** is a lightweight, native Android YouTube client and full-featured **online live streaming studio** engineered specifically for older smartphones running **Android 6.0 Marshmallow (API 23) and above** (tested and tuned on **Nubia Z17 mini / NX569J, Snapdragon 652, Android 6.0.1**).

Modern official YouTube and streaming apps have dropped support for Android 6.0–7.1 or consume 400+ MB of RAM with severe UI lag. **NubiaTube** brings fast 60 FPS browsing, hardware-accelerated video playback, background audio, and pro-grade RTMP/RTMPS live broadcasting back to older phones in a **~13 MB APK** (~54 MB RAM, ~360 ms cold start).

---

## Key Highlights

### Built for Legacy Android 6.0+ Devices
- **Zero-bloat native Android Views + RecyclerView** (no heavy Jetpack Compose / Electron / full-app WebView overhead).
- **Hardware-accelerated H.264 decoding & encoding** (`OMX.qcom.video.decoder.avc` / `OMX.qcom.video.encoder.avc`).
- **Native Camera1 HAL (`RtmpCamera1`)** with background-thread initialization — avoids `Camera2` HAL1 deadlocks common on Android 6.0–7.1 Qualcomm devices.
- **Clean RTMP Audio (`TimestampMode.BUFFER`, 44.1 kHz Stereo AAC-LC, `VOICE_RECOGNITION`)** — prevents periodic clicking/crackling on YouTube Live ingest.
- **3 Languages Built-In**: **English**, **Russian (Русский)**, and **Ukrainian (Українська)** with an in-app language switcher (`ⓘ` → Language).

---

## Features

### 1. Fast YouTube Client
- **Home Feed & Categories**: Trending, Subscriptions, Live Streams, Music, Gaming, Tech, News, Sports with pull-to-refresh.
- **Search & Deep Links**: Instant YouTube search with **All / Live Only** filter, plus direct URL paste and system link handling (`youtube.com`, `youtu.be`).
- **Hardware-Accelerated Video Player (Media3 ExoPlayer)**:
  - Quality selector (up to 1080p) & playback speed (`0.5x` – `2.0x`).
  - Fullscreen landscape mode & live HLS support.
  - Automatic InnerTube client rotation + User-Agent matching + seamless embedded player fallback (eliminates `ERROR_CODE_IO_BAD_HTTP_STATUS` / HTTP 403 errors).
  - Live Chat viewer when watching live streams (with highlighted Super Chats) and Related Videos.
- **Background Playback (Screen-Off Audio)**:
  - Built-in `BackgroundPlaybackService` Foreground Service with lockscreen/notification media controls (`-10s`, `Play/Pause`, `+10s`, `Stop`) and `WakeLock`.
  - Toggleable per session via the **BG ✓** button in the player.
- **Google / YouTube Account Sign-In**:
  - Optional sign-in via built-in `GoogleLoginActivity` (`Cookie` + `SAPISIDHASH`) to unlock your personal Home feed, **Subscriptions** tab, and one-tap authenticated **YouTube Studio Live**.
- **Local Library**: Watch History, Saved videos, and Channel Subscriptions (works even without signing in).

### 2. Pro Online Live Streaming Studio
- **YouTube Live RTMP / RTMPS Broadcasting**:
  - Built-in presets for **YouTube Primary** (`rtmps://a.rtmps.youtube.com/live2`), **YouTube Backup**, and **Custom RTMP/RTMPS** servers.
  - One-tap **YouTube Studio ↗** inside the app to grab your Stream Key.
- **Test Stream Mode (`TEST`)**:
  - Run an offline test broadcast through the exact same **H.264 + AAC** pipeline without going live on YouTube, then immediately watch & listen to the recorded clip inside the built-in player.
- **Camera & Screen Broadcast**:
  - **Camera Stream**: Front/back camera switch, flashlight/torch, pinch-to-zoom, tap-to-focus.
  - **Screen Stream (`MediaProjection`)**: Broadcast mobile games or apps with microphone audio via foreground `ScreenStreamService`.
- **Pro Stream Controls & Overlays**:
  - Real-time **OpenGL Video Filters** (Beauty, Sharpen, B&W, Sepia, Contrast, Warm).
  - **Animated Decorative Stream Themes (On-the-Fly)**: Switch or disable anytime during a live broadcast — burned directly into the RTMP video stream! Includes 4 animated **New Year themes** (spruce branches + ornaments + fine falling snow, flying carved snowflakes blizzard, glowing festive garland + gold sparkles, and an **Interactive Snow Drift** where snow slowly piles up to 50% of the screen and you wave your hand in front of the camera to sweep it away in a 10-second cycle), plus **Neon Cyberpunk**, **Fire Live Sparks**, and **Cinema Viewfinder**.
  - **Interactive Viewer Games (Live Chat & Likes)**: Viewers interact with your stream in real time — every new **stream like** or heart (`❤️`, `лайк`, `сердце`, `like`, `love`) throws a 3D heart-snowball at the camera; typing snow words (`снежок`, `снег`, `сніжок`, `сніг`, `snow`, `❄`) launches a 3D flying snowball that splats on the lens with the viewer's nickname and melts away; also supports `помидор/tomato` 🍅, `огонь/fire` 🔥, Super Chat salvos, on-the-fly toggle, and a **Test Snowball** button.
  - **Text Watermark / Ticker** burned directly into the outgoing RTMP video stream.
  - **BRB / Privacy Pause** mode — hides camera & mutes mic without dropping the RTMP connection.
  - **Local MP4 Recording (DVR)** while streaming or offline (`Movies/NubiaTube`).
  - **Adaptive Bitrate (ABR)** + **Auto-Reconnect** (up to 5 retries) on network drops.
  - **Live Telemetry HUD**: Status, duration timer, resolution/FPS, upload bitrate (`kbps`), battery %, and mic status.
- **Live Chat & Donation Alerts**:
  - Semi-transparent **YouTube Live Chat overlay** directly over your camera preview.
  - **Smart Live Chat Voice Readout (TTS)**: Automatically reads incoming chat comments aloud — detects when you are speaking on the mic and waits for a natural pause (1.5s silence) or a **5-second max timeout** so it never talks over you; toggleable in 1 tap on the chat header (`🔊 TTS`) or in settings, with a built-in test button.
  - **Super Chat & Donation Alerts**: Animated gold alert banner, chime sound, **Text-to-Speech (TTS)** voice readout, OpenGL burn-in onto the stream, plus support for **DonationAlerts / DonatePay** transparent widget URLs and a **Test Alert** button.

---

## Installation

1. Download the latest **`NubiaTube-v1.1.0.apk`** from the [Releases](https://github.com/Santolege/NubiaTube/releases) page.
2. On your Android 6.0+ device, enable **Settings → Security → Unknown sources**.
3. Open the downloaded `.apk` file and tap **Install**.
4. Grant **Camera**, **Microphone**, and **Storage** permissions when launching the Live Streaming Studio.

---

## Quick Start: How to Stream to YouTube Live

1. Open **NubiaTube** and tap **● GO LIVE** (or the **Live** tab).
2. Tap the **Settings gear** (bottom right).
3. Tap **YT Studio ↗** (or open YouTube Studio on PC) and copy your **Stream Key**.
4. Paste your **Stream Key** (server `rtmps://a.rtmps.youtube.com/live2` is pre-filled).
5. Recommended settings for Android 6.0 devices (Snapdragon 652 / similar):
   - **Resolution**: `720p HD (1280x720)`
   - **FPS**: `30 FPS`
   - **Video Bitrate**: `2500 kbps` with **Adaptive Bitrate (ABR)** enabled
   - **Audio Bitrate**: `128 kbps AAC`
6. *(Optional)* Paste your live stream URL/ID for the **Live Chat overlay**, or a **DonationAlerts** widget URL for on-screen donation alerts.
7. Tap **TEST** first to verify camera & microphone quality offline, then tap **● GO LIVE**!

---

## Building from Source

### Requirements
- **JDK 17**
- **Gradle 8.10.2+**
- **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`, `minSdk 23`)

### Build Commands
```bash
git clone https://github.com/Santolege/NubiaTube.git
cd NubiaTube
gradle assembleDebug
```
The compiled APK will be located at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Author & License

- **Author**: [Santolege](https://github.com/Santolege)
- **Version**: 1.1.0
- **Year**: 2026
- **License**: [MIT License](LICENSE)
