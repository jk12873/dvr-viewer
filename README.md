<div align="center">

<img src="docs/screenshots/app-banner.png" alt="DVR Viewer Banner" width="100%" />

# 📺 DVR Viewer

**A native Android TV / Fire TV RTSP camera viewer for CP Plus & Dahua DVRs/NVRs**

Built with Kotlin, Jetpack Compose for TV, and Media3 ExoPlayer — engineered for low-RAM TV sticks (~0.9 GB RAM), full D-pad remote control navigation, low-latency streaming, and Keystore-encrypted local credentials.

[![Download APK](https://img.shields.io/badge/Download-DVR--Viewer.apk-22C55E?style=for-the-badge&logo=android&logoColor=white)](https://github.com/jk12873/dvr-viewer/raw/main/downloads/DVR-Viewer.apk)

[![Kotlin](https://img.shields.io/badge/Kotlin-1.9.24-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Android TV](https://img.shields.io/badge/Platform-Android%20TV%20%2F%20Fire%20TV-3DDC84?logo=android&logoColor=white)](https://developer.android.com/tv)
[![Min SDK](https://img.shields.io/badge/API-26%2B%20(Android%208.0)-0EA5E9)](https://developer.android.com/tools/releases/platforms)
[![Media3](https://img.shields.io/badge/Media3%20ExoPlayer-1.4.1-38BDF8)](https://developer.android.com/media/media3)
[![Compose BOM](https://img.shields.io/badge/Jetpack%20Compose-2024.06.00-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)

[Download App](#-download-app) • [Screenshots](#-screenshots) • [Features](#-features) • [How It Works](#-how-it-works) • [Remote Controls](#-remote-control--d-pad-navigation) • [Build & Sideload](#-build-test--sideload-instructions) • [Troubleshooting](#-troubleshooting)

</div>

---

## 📥 Download App

Pre-built APK ready to sideload onto **Android TV** and **Amazon Fire TV** (Android 8.0 / API 26+):

* **Direct Download:** [DVR-Viewer.apk](https://github.com/jk12873/dvr-viewer/raw/main/downloads/DVR-Viewer.apk) *(20 MB — stored in [`downloads/DVR-Viewer.apk`](downloads/DVR-Viewer.apk))*

### Quick Sideload
1. Enable **ADB Debugging** (and **Apps from Unknown Sources**) in your TV's Developer Options.
2. Install from your computer over ADB:
   ```bash
   adb connect <TV_IP>:5555
   adb install -r DVR-Viewer.apk
   ```
   *(Or open the direct download link above inside the **Downloader** app on Fire TV / Android TV.)*

---

## 📸 Screenshots

| **Multi-Camera Home Grid (`2×2` / `3×2` / `3×3`)** | **Fullscreen HD View + Jump-to-Channel Bar** |
| :---: | :---: |
| <img src="docs/screenshots/home-grid.png" alt="Home Grid" width="100%"/> | <img src="docs/screenshots/fullscreen-view.png" alt="Fullscreen View" width="100%"/> |
| Sub-stream (`subtype=1`) grid with 200 ms staggered connect, `★ Favorites`, and Auto-Cycle | Main stream (`subtype=0`) with auto-hiding status overlay & `D-Pad Up` channel switcher |

<details>
<summary><b>🛠️ View First-Run Setup & Live Connection Test Screen</b></summary>
<br/>
<div align="center">
  <img src="docs/screenshots/setup-screen.png" alt="Setup Screen with Live Preview" width="85%" />
</div>
<p align="center"><i>D-pad-friendly setup form with instant Channel 1 RTSP test preview and H.265/HEVC decoder diagnostics.</i></p>
</details>

---

## ✨ Features

* **🖥️ Configurable Multi-Camera Grid:** View `4` (`2×2`, default), `6` (`3×2`), or `9` (`3×3`) cameras per page with edge-to-edge `RESIZE_MODE_FILL` tiles.
* **⚡ Built for Low-RAM TV Sticks:** Tested on Amazon Fire TV Stick (`AFTSS`, ~0.9 GB RAM, Android 9 / API 28). Only visible-page players stay active, with a **200 ms stagger** between connections so your DVR isn't overloaded.
* **🎬 Fullscreen HD & Quick Switcher:** Selecting any camera opens the Main Stream (`subtype=0`) with audio. Use `◀ / ▶` to cycle channels or `▲` to open the **Jump to Channel** bar + Mute toggle.
* **★ Favorites & Auto-Cycle:** Pin 1–4 priority cameras to a single page, or enable **Auto-Cycle** (`10s`, `15s`, `30s`, `60s`) to rotate pages automatically (pauses on any D-pad input).
* **🔐 Keystore-Encrypted Credentials:** Username and password are stored in `EncryptedSharedPreferences` (`AES256_GCM` / `AES256_SIV`) with zero credential logging to `Logcat`.
* **🔑 `@` Password Fix (`RtspAuthProxy`):** Transparent local IPv4 (`127.0.0.1`) RTSP Digest/Basic auth proxy works around Media3 `1.4.1`'s `@`-in-userinfo bug.

---

## 🔄 How It Works

```mermaid
flowchart LR
    UI["TV UI (Compose for TV)<br/>Setup · Home · Fullscreen · Settings"] --> Builder["RtspUrlBuilder<br/>RFC 3986 encoding + Custom URL"]
    Builder --> Check{"Password contains<br/>@ (%40)?"}
    Check -- "Yes" --> Proxy["RtspAuthProxy<br/>127.0.0.1 ephemeral port<br/>MD5 Digest / Basic Auth"]
    Check -- "No" --> Player["ExoStreamPlayer<br/>Media3 1.4.1 (RTP over TCP)"]
    Proxy --> Player
    Player --> DVR["CP Plus / Dahua DVR<br/>/cam/realmonitor?channel=N&subtype=0|1"]
    Player -. "On Error" .-> Backoff["ReconnectPolicy<br/>1s → 2s → 4s → 8s → 16s → 30s"]
```

---

## 🎮 Remote Control & D-Pad Navigation

| Screen | Remote Key | Action |
|---|---|---|
| **Home Grid** | `D-Pad Up / Down / Left / Right` | Move focus between tiles & top bar *(pauses Auto-Cycle)* |
| **Home Grid** | `D-Pad Left / Right` *(at edge)* | Switch to previous / next camera page |
| **Home Grid** | `CHANNEL_UP` / `CHANNEL_DOWN` | Next / Previous camera page |
| **Home Grid** | `MEDIA_PLAY_PAUSE` | Toggle Auto-Cycle page rotation |
| **Home Grid** | `OK` / `Enter` | Open focused camera in Fullscreen *(Main stream)* |
| **Fullscreen** | `D-Pad Left` / `CHANNEL_DOWN` | Previous camera |
| **Fullscreen** | `D-Pad Right` / `CHANNEL_UP` | Next camera |
| **Fullscreen** | `D-Pad Up` | Open bottom **Jump to Channel** bar + Mute toggle |
| **Fullscreen** | `D-Pad Down` | Close channel bar |
| **Fullscreen** | `OK` / `Enter` | Show status overlay |
| **Fullscreen** | `VOLUME_MUTE` / `MEDIA_PLAY_PAUSE` | Toggle audio mute |
| **Fullscreen** | `Back` | Close channel bar, or return to same Home grid page & tile |

---

## 📋 Prerequisites

<details>
<summary><b>1. Network & DVR / NVR Requirements</b></summary>

* **Same Local Network (LAN / Wi-Fi):** The Android TV / Fire TV and DVR must be on the same local subnet (e.g., `192.168.x.x`), unless bridged via a LAN-to-LAN VPN (such as Tailscale).
* **No AP / Client Isolation:** Disable **AP Isolation**, **Client Isolation**, or **Guest Wi-Fi** on your router so the TV can reach the DVR directly.
* **Port Reachability:** TCP port **`554`** (or your custom RTSP port) must be enabled in DVR **Main Menu → Network → Connection**.
* **Static IP (Recommended):** Assign a static IP or router DHCP reservation to the DVR.
* **Codec & Sub-Stream:**
  * **H.264** is recommended for multi-camera grid decoding across all TV sticks. **H.265 (HEVC)** is supported if the TV has a hardware HEVC decoder (low-RAM sticks may limit concurrent HEVC streams to 1–2).
  * Ensure each channel's **Sub-Stream (`subtype=1`)** is enabled on the DVR for smooth `2×2` / `3×2` / `3×3` grid playback.
* **Wi-Fi Tip:** Keep **Force RTP over TCP** enabled (default `ON`) to prevent UDP packet drops over Wi-Fi; 5 GHz Wi-Fi or Ethernet is recommended.

</details>

<details>
<summary><b>2. TV Device & Build Prerequisites</b></summary>

* **TV Device:** Android TV or Amazon Fire TV running **Android 8.0 (API 26)+** with hardware H.264 (or HEVC) decoding and **ADB Debugging / Unknown Sources** enabled for sideloading.
* **Build Environment:** JDK 17+ (tested with JDK 19), Android SDK (`platforms;android-34`, `build-tools;34.0.0`) configured via `local.properties` (`sdk.dir=...`).

</details>

---

## 🛠️ Tech Stack & Architecture

<details>
<summary><b>Tech Stack & Dependency Versions</b></summary>

| Component | Version / Detail |
|---|---|
| Language | Kotlin `1.9.24` (JVM target `17`) |
| UI Framework | Jetpack Compose (BOM `2024.06.00`, Compiler `1.5.14`) |
| Compose for TV | `androidx.tv:tv-material:1.0.0`, `androidx.tv:tv-foundation:1.0.0-alpha11` |
| Architecture | MVVM (`ViewModel` + `StateFlow` + `LifecycleEventObserver`) |
| Navigation | `androidx.navigation:navigation-compose:2.7.7` |
| Media Player | Media3 ExoPlayer `1.4.1` (`media3-exoplayer`, `media3-exoplayer-rtsp`, `media3-ui`) |
| Dependency Injection | Hilt `2.51.1` + KSP `1.9.24-1.0.20` (`hilt-navigation-compose:1.2.0`) |
| Settings Storage | `androidx.datastore:datastore-preferences:1.1.1` |
| Secure Credentials | `androidx.security:security-crypto:1.1.0-alpha06` (`EncryptedSharedPreferences`) |
| Async | `kotlinx-coroutines-android:1.8.1` |
| Unit Testing | `junit:4.13.2`, `kotlinx-coroutines-test:1.8.1` |
| Build System | Gradle `8.9`, Android Gradle Plugin `8.5.2`, Kotlin DSL + Version Catalog |
| SDK Levels | `minSdk = 26` (Android 8.0), `targetSdk = 34`, `compileSdk = 34` |

</details>

<details>
<summary><b>Project Structure</b></summary>

```text
dvr-viewer/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── docs/
│   └── screenshots/
│       ├── home-grid.png
│       ├── fullscreen-view.png
│       └── setup-screen.png
├── README.md
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/
        │   │   ├── drawable/
        │   │   │   ├── ic_launcher.xml      # Adaptive vector app icon
        │   │   │   └── tv_banner.xml        # 320x180dp Android TV / Leanback banner
        │   │   └── values/
        │   │       ├── strings.xml
        │   │       └── themes.xml
        │   └── java/com/dvrviewer/app/
        │       ├── DvrApplication.kt        # @HiltAndroidApp entry point
        │       ├── MainActivity.kt          # FLAG_KEEP_SCREEN_ON + NavHost
        │       ├── data/
        │       │   ├── CredentialStore.kt   # Keystore-backed EncryptedSharedPreferences
        │       │   └── SettingsRepository.kt# DataStore + CredentialStore Flow
        │       ├── di/
        │       │   └── AppModule.kt         # Provides StreamPlayerFactory
        │       ├── domain/
        │       │   ├── model/
        │       │   │   └── DvrConfig.kt     # StreamQuality, ChannelConfig, DvrSettings, StreamState
        │       │   └── rtsp/
        │       │       ├── RtspUrlBuilder.kt# Dahua/CP Plus URL builder, encoder & redactor
        │       │       └── ReconnectPolicy.kt# Exponential backoff policy
        │       ├── player/
        │       │   ├── StreamPlayer.kt      # Player abstraction + StreamPlayerFactory
        │       │   ├── ExoStreamPlayer.kt   # Media3 ExoPlayer RTSP implementation
        │       │   ├── RtspAuthProxy.kt     # Local IPv4 loopback RTSP Digest/Basic auth proxy
        │       │   └── CodecSupport.kt      # Runtime hardware HEVC (H.265) decoder check
        │       └── ui/
        │           ├── theme/Theme.kt       # DvrColors, DvrViewerTheme, DvrActionButton, TvTextField, EngineeredFooter
        │           ├── setup/
        │           ├── home/
        │           ├── fullscreen/
        │           └── settings/
        └── test/java/com/dvrviewer/app/domain/rtsp/
            ├── RtspUrlBuilderTest.kt
            └── ReconnectPolicyTest.kt
```

</details>

<details>
<summary><b>RTSP, Buffering, Security & Manifest Internals</b></summary>

* **CP Plus / Dahua URL Format (`RtspUrlBuilder`):**
  * Main stream (`subtype=0`): `rtsp://<user>:<pass>@<ip>:<port>/cam/realmonitor?channel=<N>&subtype=0`
  * Sub stream (`subtype=1`): `rtsp://<user>:<pass>@<ip>:<port>/cam/realmonitor?channel=<N>&subtype=1`
  * Percent-encodes special characters per RFC 3986 (`+` → `%20`, `@` → `%40`, `#` → `%23`, etc.) or returns per-channel **Custom RTSP URL Override** verbatim.
* **Handling `@` in Passwords (`RtspAuthProxy`):**
  * Detects `%40` / `@` in `encodedUserInfo`, binds a local `ServerSocket` to IPv4 `127.0.0.1` on an ephemeral port, intercepts `401 Unauthorized` challenges with **MD5 Digest** or **Basic** `Authorization` headers, and switches to raw bidirectional socket streaming once `PLAY` returns `200 OK`.
* **Low-Latency Buffering (`ExoStreamPlayer`):**
  * `minBufferMs = 500`, `maxBufferMs = 1_000`, `bufferForPlaybackMs = 300`, `bufferForPlaybackAfterRebufferMs = 500`, `setPrioritizeTimeOverSizeThresholds(true)`, `setForceUseRtpTcp(forceTcp)`, `setTimeoutMs(8_000L)`.
* **Exponential Backoff (`ReconnectPolicy`):**
  * Retries at `1s → 2s → 4s → 8s → 16s → 30s` (capped at `30s`) and resets to `1s` on `STATE_READY`.
* **HEVC Runtime Check (`CodecSupport`):**
  * Checks `MediaCodecList` for a hardware `video/hevc` decoder on `DecoderInitializationException`; if unsupported, stops retrying and prompts the user to switch the DVR stream to **H.264**.
* **Security & Zero Credential Logging:**
  * Credentials stored in `EncryptedSharedPreferences` (`dvr_secure_prefs`) with an Android Keystore `MasterKey` (`AES256_GCM` / `AES256_SIV`).
  * Non-sensitive preferences stored in Jetpack `DataStore` (`dvr_settings`).
  * `ExoStreamPlayer` logs only `errorCodeName`, `host`, `port`, and exception class/message; `RtspUrlBuilder.redact()` masks userinfo (`rtsp://***:***@...`).
  * **Settings → Clear Credentials** wipes both `EncryptedSharedPreferences` and saved DVR IP/port.
* **Android TV Manifest (`AndroidManifest.xml`):**
  * `INTERNET`, `ACCESS_NETWORK_STATE`, `android.software.leanback` (`required="true"`), `LEANBACK_LAUNCHER` (`landscape`), `usesCleartextTraffic="true"`, and `FLAG_KEEP_SCREEN_ON`.

</details>

---

## 🚀 Build, Test & Sideload Instructions

### PowerShell (Windows)
```powershell
git clone https://github.com/jk12873/dvr-viewer.git
cd dvr-viewer

# Run unit tests (RtspUrlBuilderTest & ReconnectPolicyTest)
.\gradlew.bat testDebugUnitTest

# Build standalone debug APK
.\gradlew.bat assembleDebug

# Install onto Android TV / Fire TV over ADB
adb connect <TV_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### macOS / Linux
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
adb connect <TV_IP>:5555
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔍 Finding Your DVR IP & Troubleshooting

<details>
<summary><b>How to Find Your DVR IP & Enable RTSP</b></summary>

1. **Find the DVR IP Address:** On your DVR's monitor (or router DHCP client list), open **Main Menu → Network → TCP/IP** and note the IPv4 address. Assign a **Static IP** or DHCP reservation.
2. **Verify RTSP Port:** Open **Main Menu → Network → Connection** on the DVR and confirm **RTSP Port** is **`554`** and enabled.
3. **Verify Credentials:** Confirm your username (usually `admin`) and password work on the DVR's local web login (`http://<DVR_IP>`).

</details>

<details>
<summary><b>Common Issues & Fixes</b></summary>

* **Can't connect / Timeout / `ERROR_CODE_IO_UNSPECIFIED`:**
  * Verify the TV and DVR are on the same local subnet (`192.168.x.x`) and not on a guest/isolated Wi-Fi SSID.
  * Keep **Force RTP over TCP** enabled in **Settings**.
  * Double-check username, password, and RTSP port (`554`).
* **Black screen or `"HEVC (H.265) hardware decoder not supported"`:**
  * Many CP Plus DVRs default Main Stream (`subtype=0`) to **H.265 (HEVC)**. Log into your DVR → **Camera / Encode** settings and switch Compression to **H.264**, or keep Grid Quality on **Sub (Low bandwidth)**.
* **Grid feels sluggish or drops streams on 1 GB RAM TV sticks:**
  * Keep **Cameras per Page** at **`4`** (`2×2`) and **Grid Stream Quality** at **Sub (Low bandwidth)**, or use **★ Favorites** to pin your 4 most important cameras onto one page.
* **Refresh or page return doesn't show live video:**
  * Press **Refresh** in the top bar on the Home screen to tear down and re-establish all visible RTSP sessions.

</details>

---

<p align="center">
  <b>Author:</b> Jatin (<i>Engineered by Jatin 🚀</i>)
</p>
