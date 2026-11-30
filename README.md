# DVR Viewer

**Author:** Jatin (`Engineered by Jatin 🚀`)

A native Android TV / Fire TV application built in Kotlin and Jetpack Compose for TV to stream live camera feeds from **CP Plus / Dahua DVRs and NVRs** over local **RTSP**. Designed specifically for low-RAM TV sticks (tested on Amazon Fire TV Stick `AFTSS` with ~0.9 GB RAM and Android 9 / API 28), full D-pad remote control navigation, low latency, and secure local credential storage.

---

## Table of Contents
1. [Prerequisites & Network Requirements](#prerequisites--network-requirements)
2. [Features](#features)
3. [Tech Stack & Versions](#tech-stack--versions)
4. [Project Architecture & File Structure](#project-architecture--file-structure)
5. [RTSP Streaming & Authentication Details](#rtsp-streaming--authentication-details)
6. [Low-Latency, Performance & Reliability](#low-latency-performance--reliability)
7. [Security & Credential Storage](#security--credential-storage)
8. [Remote Control & D-Pad Navigation](#remote-control--d-pad-navigation)
9. [Android TV / Fire TV Manifest Requirements](#android-tv--fire-tv-manifest-requirements)
10. [Build, Test & Sideload Instructions](#build-test--sideload-instructions)
11. [Finding Your DVR IP & Enabling RTSP](#finding-your-dvr-ip--enabling-rtsp)
12. [Troubleshooting](#troubleshooting)

---

## Prerequisites & Network Requirements

### 1. Network Requirements
- **Same Local Network (LAN / Wi-Fi):** The Android TV / Fire TV device and the CP Plus / Dahua DVR must be on the **same local subnet** (e.g., both on `192.168.x.x`), unless a LAN-to-LAN VPN (such as Tailscale) is configured.
- **No AP / Client Isolation:** Router settings like **AP Isolation**, **Client Isolation**, or **Guest Wi-Fi** must be disabled so the TV can open direct TCP connections to the DVR's LAN IP.
- **Port Reachability:** TCP port **`554`** (or your custom RTSP port) must be reachable from the TV to the DVR with no local firewall blocking it.
- **Static DVR IP (Recommended):** Assign a static IP or router DHCP reservation to the DVR so its local IP never changes after a reboot or power outage.
- **Bandwidth & Wi-Fi:**
  - `2×2` grid (4 sub-streams) typically uses ~2–6 Mbps total; **5 GHz Wi-Fi or Ethernet** is recommended for low-latency, stutter-free playback.
  - Keep **Force RTP over TCP** enabled (default `ON`) if your TV is on Wi-Fi, as UDP RTSP packets frequently drop over wireless links.
- **Remote Viewing Note:** RTSP streams directly over your LAN IP with zero cloud dependency; viewing from outside your home network requires a VPN (e.g., Tailscale) or port forwarding + DDNS.

### 2. DVR / NVR Prerequisites
- **Supported Hardware:** CP Plus / Dahua DVR or NVR supporting the `/cam/realmonitor?channel=<N>&subtype=<0|1>` RTSP path (or any IP camera/DVR via per-channel **Custom RTSP URL Override**).
- **RTSP Enabled:** RTSP service enabled in DVR **Network → Connection** settings (default port `554`).
- **Codec Compatibility:**
  - **H.264** is recommended for maximum compatibility across all Android TV / Fire TV sticks, especially for multi-camera grid decoding.
  - **H.265 (HEVC)** is supported if the TV hardware has an HEVC decoder, though low-RAM sticks may only decode 1–2 H.265 streams simultaneously.
- **Sub-Stream Enabled:** Ensure each channel's **Sub-Stream (`subtype=1`)** is enabled on the DVR for smooth `2×2`, `3×2`, or `3×3` grid viewing.
- **Concurrent Connection Limit:** Many DVRs cap concurrent RTSP sessions (often 4–8 streams). Keep **Cameras per Page** at `4` on entry-level DVRs.

### 3. TV / Streaming Device Prerequisites
- **OS Version:** Android TV or Amazon Fire TV running **Android 8.0 (API 26) or higher**.
- **Hardware:** TV / streaming stick with hardware H.264 (or HEVC) video decoding and at least **~1 GB RAM** (4-camera sub-stream grid verified on 0.9 GB RAM Fire TV Stick `AFTSS`).
- **Sideloading Enabled:** **Developer Options → ADB Debugging** (and/or **Apps from Unknown Sources**) enabled on the TV if installing the APK via ADB.

### 4. Build & Development Prerequisites (for compiling from source)
- **Java:** JDK 17 or newer (verified with JDK 19).
- **Android SDK:** `platforms;android-34` and `build-tools;34.0.0`, pointed to by `local.properties` (`sdk.dir=...`).
- **ADB:** Android SDK Platform Tools (`adb`) for wireless/USB sideloading.

---

## Features

### 1. First-Run Setup Screen (`SetupScreen`)
- D-pad-friendly form for **DVR IP Address** (generic placeholder `192.168.1.100`), **RTSP Port** (default `554`), **Username**, **Password** (masked), and **Number of Channels** (`4 ch`, `8 ch`, `16 ch`).
- **Test Connection** button plays Channel 1 in a live 16:9 preview box with a 10-second timeout and reports either a live stream confirmation or a specific error message (including H.265/HEVC decoder warnings).
- **Save & Open Grid** persists credentials securely and navigates straight to the Home grid.

### 2. Multi-Camera Home Grid (`HomeScreen`)
- **Configurable Grid Size:** `4` cameras per page (`2×2`, default), `6` (`3×2`), or `9` (`3×3`) per page.
- **Sub-Stream by Default:** Uses the low-bandwidth sub-stream (`subtype=1`) muted by default in the grid for smooth multi-camera decoding on 0.9 GB RAM TV hardware.
- **Edge-to-Edge Video:** Uses `AspectRatioFrameLayout.RESIZE_MODE_FILL` so every camera feed stretches cleanly to fill its tile window with no left/right black bars.
- **Page Navigation & Staggered Connection Pool:**
  - Only players on the **currently visible page** are active; off-page players are released immediately.
  - New page players start with a **200 ms stagger** between channels so the DVR's concurrent RTSP session handler is not overloaded.
  - Dedicated **Refresh** button in the top bar tears down and reconnects all visible streams on demand.
- **Favorites Mode:** Pin 1–4 key cameras in Settings and toggle **★ Favorites** on Home to view them together on a single page.
- **Auto-Cycle Mode:** Automatically rotates through pages every `10s`, `15s`, `30s`, or `60s` (configurable). Toggled via **Play/Pause** on the remote or the **Auto Cycle** button; **any D-pad press pauses auto-cycle**.

### 3. Fullscreen Channel View (`FullscreenScreen`)
- Selecting any tile opens that channel on the **Main Stream** (`subtype=0`) with optional audio (unmuted by default in fullscreen, toggleable).
- **Left / Right** switches to the previous or next channel.
- **Up** opens a bottom **Jump to Channel** overlay bar + audio mute toggle.
- Auto-hiding top-left status overlay displays channel name, live/reconnecting/error badge, and remote hints, fading out after 3 seconds once playing.
- **Back** returns to the Home grid on the **exact same page and focused tile**.

### 4. Settings Screen (`SettingsScreen`)
- Edit DVR IP, RTSP Port, Username, Password, and Total Channels (`4`, `8`, `16`).
- Configure **Cameras per Page** (`4`, `6`, `9`), **Auto-Cycle Interval** (`10s`, `15s`, `30s`, `60s`), **Grid Stream Quality**, and **Fullscreen Stream Quality**.
- Toggle **Force RTP over TCP** (default `ON`) and **Grid Audio** (default `Muted`).
- Per-channel editor: rename any channel, pin/unpin as a **Favorite**, or set a **Custom RTSP URL Override**.
- **Clear Credentials** button wipes the Keystore-encrypted username/password and saved DVR IP/port and returns directly to the blank Setup screen.
- Pinned bottom footer: `Engineered by Jatin 🚀`.

---

## Tech Stack & Versions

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

---

## Project Architecture & File Structure

```text
dvr-viewer/
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── local.properties
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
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
        │           │   ├── SetupViewModel.kt
        │           │   └── SetupScreen.kt
        │           ├── home/
        │           │   ├── HomeViewModel.kt
        │           │   └── HomeScreen.kt
        │           ├── fullscreen/
        │           │   ├── FullscreenViewModel.kt
        │           │   └── FullscreenScreen.kt
        │           └── settings/
        │               ├── SettingsViewModel.kt
        │               └── SettingsScreen.kt
        └── test/java/com/dvrviewer/app/domain/rtsp/
            ├── RtspUrlBuilderTest.kt
            └── ReconnectPolicyTest.kt
```

---

## RTSP Streaming & Authentication Details

### CP Plus / Dahua URL Format
Generated automatically by `RtspUrlBuilder`:
- **Main stream (`subtype=0`):**
  ```text
  rtsp://<user>:<pass>@<ip>:<port>/cam/realmonitor?channel=<N>&subtype=0
  ```
- **Sub stream (`subtype=1`):**
  ```text
  rtsp://<user>:<pass>@<ip>:<port>/cam/realmonitor?channel=<N>&subtype=1
  ```
- Special characters in username and password are percent-encoded per RFC 3986 (`+` converted to `%20`, `@` to `%40`, `#` to `%23`, etc.).
- If a channel has a **Custom RTSP URL** configured in Settings, `RtspUrlBuilder.build()` returns that URL verbatim instead.

### Handling `@` in Passwords (`RtspAuthProxy`)
Media3 `1.4.1`'s internal `RtspMessageUtil.removeUserInfo(uri)` calls `uri.getAuthority()` (which decodes `%40` back into `@`) and splits on the first `@`, causing `UnknownHostException` whenever a password contains `@`.

To solve this cleanly while targeting `compileSdk = 34`:
- `RtspAuthProxy.createIfNeeded(url)` detects `%40` / `@` in `encodedUserInfo`.
- It binds a local `ServerSocket` explicitly to **IPv4 `127.0.0.1`** (`InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))` — avoiding Android's `getLoopbackAddress()` returning IPv6 `::1`) on an ephemeral port.
- `ExoPlayer` connects to `rtsp://127.0.0.1:<localPort>/...` with no credentials in the URI.
- The proxy forwards RTSP requests to the real DVR, intercepts `401 Unauthorized` challenges, computes **MD5 Digest** (or **Basic**) `Authorization` headers, and switches to raw bidirectional socket streaming once `PLAY` returns `200 OK` so interleaved RTP-over-TCP frames flow without overhead.

---

## Low-Latency, Performance & Reliability

- **Low-Latency Buffering (`ExoStreamPlayer`):**
  - `minBufferMs = 500`
  - `maxBufferMs = 1_000`
  - `bufferForPlaybackMs = 300`
  - `bufferForPlaybackAfterRebufferMs = 500`
  - `setPrioritizeTimeOverSizeThresholds(true)`
- **Transport:** `RtspMediaSource.Factory().setForceUseRtpTcp(forceTcp).setTimeoutMs(8_000L)` (TCP forced by default to prevent Wi-Fi UDP packet loss).
- **Exponential Backoff (`ReconnectPolicy`):** On network/stream errors or stream end, retries at `1s → 2s → 4s → 8s → 16s → 30s` (capped at `30s`), displaying `Reconnecting (attempt)...` on the tile or fullscreen overlay. Resets to `1s` on `STATE_READY`.
- **Lifecycle & Memory Safety:**
  - `HomeViewModel` holds `players: Map<Int, StreamPlayer>` directly inside `HomeUiState` and keys each `AndroidView` on `(channelNumber, player)` with `player.attachView(view)` so page switches and **Refresh** always rebind cleanly.
  - `ON_STOP` / `onCleared` immediately stop and release all `ExoPlayer` instances and close any active `RtspAuthProxy` sockets.
- **HEVC / H.265 Runtime Check (`CodecSupport`):** Checks `MediaCodecList` for a hardware `video/hevc` decoder when a `DecoderInitializationException` occurs. If missing, stops retrying and instructs the user to switch the DVR stream to **H.264**.
- **Pluggable Player Interface (`StreamPlayer`):** All ViewModels and Composables depend only on `StreamPlayer` / `StreamPlayerFactory` (injected by `AppModule`), making a `libVLC` fallback drop-in ready.

---

## Security & Credential Storage

- **Credentials (`CredentialStore`):** Username and password are stored in `EncryptedSharedPreferences` (`dvr_secure_prefs`) encrypted using an Android Keystore `MasterKey` (`AES256_GCM` key scheme, `AES256_SIV` key encryption, `AES256_GCM` value encryption).
- **Preferences (`SettingsRepository`):** Non-sensitive settings (IP, port, channel names, page size, stream quality, TCP toggle, favorites) are stored in Jetpack `DataStore` (`dvr_settings`).
- **Zero Credential Logging:** Passwords and full RTSP URLs are never written to `Logcat`. `ExoStreamPlayer` logs only `errorCodeName`, `host`, `port`, and exception class/message. `RtspUrlBuilder.redact()` masks userinfo (`rtsp://***:***@...`).
- **Clear Credentials:** Available in **Settings → Clear Credentials** to wipe both `EncryptedSharedPreferences` and saved DVR connection fields.

---

## Remote Control & D-Pad Navigation

| Screen | Remote Key | Action |
|---|---|---|
| **Home Grid** | `D-Pad Up/Down/Left/Right` | Move focus between tiles and top bar (pauses Auto-Cycle) |
| **Home Grid** | `D-Pad Left/Right` at grid edge | Switch to previous / next camera page |
| **Home Grid** | `CHANNEL_UP` / `CHANNEL_DOWN` | Next / Previous camera page |
| **Home Grid** | `MEDIA_PLAY_PAUSE` | Toggle Auto-Cycle page rotation |
| **Home Grid** | `OK` / `Enter` | Open focused camera in Fullscreen (Main stream) |
| **Fullscreen** | `D-Pad Left` / `CHANNEL_DOWN` | Previous camera |
| **Fullscreen** | `D-Pad Right` / `CHANNEL_UP` | Next camera |
| **Fullscreen** | `D-Pad Up` | Open bottom **Jump to Channel** bar + Mute toggle |
| **Fullscreen** | `D-Pad Down` | Close channel bar |
| **Fullscreen** | `OK` / `Enter` | Show status overlay |
| **Fullscreen** | `VOLUME_MUTE` / `MEDIA_PLAY_PAUSE` | Toggle audio mute |
| **Fullscreen** | `Back` | Close channel bar, or return to same Home grid page & tile |

---

## Android TV / Fire TV Manifest Requirements

Configured in `app/src/main/AndroidManifest.xml`:
- `android.permission.INTERNET` & `android.permission.ACCESS_NETWORK_STATE`
- `<uses-feature android:name="android.software.leanback" android:required="true" />`
- `<uses-feature android:name="android.hardware.touchscreen" android:required="false" />`
- `LEANBACK_LAUNCHER` category on `MainActivity` (`landscape` locked)
- `android:banner="@drawable/tv_banner"` (`320×180dp`) & `android:icon="@drawable/ic_launcher"`
- `android:usesCleartextTraffic="true"` and `FLAG_KEEP_SCREEN_ON` in `MainActivity`

---

## Build, Test & Sideload Instructions

### Prerequisites
- JDK 17 or newer (tested with JDK 19)
- Android SDK with `platforms;android-34` and `build-tools;34.0.0` configured in `local.properties` (`sdk.dir=...`)

### Commands (PowerShell / Windows)
```powershell
cd dvr-viewer

# Run unit tests (RtspUrlBuilderTest & ReconnectPolicyTest)
.\gradlew.bat testDebugUnitTest

# Build standalone debug APK
.\gradlew.bat assembleDebug

# Install onto Android TV / Fire TV over ADB
adb connect <TV_IP>:5555
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

---

## Finding Your DVR IP & Enabling RTSP

1. **Find the DVR IP Address:**
   - On your DVR's connected monitor (or your router's DHCP client list), go to **Main Menu → Network → TCP/IP** and note the IPv4 address.
   - Assign a **Static IP** or router **DHCP Reservation** so the DVR IP never changes after a power outage.
2. **Verify RTSP Port:**
   - Open **Main Menu → Network → Connection** on the DVR and confirm **RTSP Port** is **`554`** and enabled.
3. **Verify Credentials:**
   - Ensure the username (usually `admin`) and password work on the DVR's local web login (`http://<DVR_IP>`).

---

## Troubleshooting

- **Can't connect / Timeout / `ERROR_CODE_IO_UNSPECIFIED`:**
  - Verify the TV and DVR are on the same local subnet (`192.168.x.x`) and not on a guest/isolated Wi-Fi SSID.
  - Keep **Force RTP over TCP** enabled in **Settings** (many routers/TV sticks drop UDP RTSP traffic on Wi-Fi).
  - Double-check username, password, and RTSP port (`554`).
- **Black screen or `"HEVC (H.265) hardware decoder not supported"`:**
  - Many CP Plus DVRs default Main Stream (`subtype=0`) to **H.265 (HEVC)**, which older TV sticks may not decode in hardware (or may limit to 1–2 concurrent H.265 streams).
  - Log into your DVR → **Camera / Encode** settings and set Compression to **H.264**, or keep Grid Quality on **Sub (Low bandwidth)**.
- **Grid feels sluggish or drops streams on 1 GB RAM TV sticks:**
  - Keep **Cameras per Page** at **`4`** (`2×2`) and **Grid Stream Quality** at **Sub (Low bandwidth)**.
  - Use **★ Favorites** to pin your 4 most important cameras onto one single page.
- **Refresh or page return doesn't show live video:**
  - Press **Refresh** in the top bar on the Home screen to tear down and re-establish all 4 visible RTSP sessions.
