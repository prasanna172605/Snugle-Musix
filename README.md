<div align="center">
  <h1>Snuggle Musix</h1>
  <p><b>A Kotlin Multiplatform music player for Android, Windows Desktop, and iOS featuring Liquid Glass UI, synchronized lyrics, regional recommendations, Song DNA, and cross-device continuity.</b></p>
  <p>Version <b>1.0.6</b> · Licensed under <b>GPL-3.0</b></p>
</div>

---

## Supported Platforms

| Platform | Target / Packaging | Status |
| :--- | :--- | :--- |
| **Android** | Universal & ABI-split APKs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), FOSS & GMS variants | Supported |
| **Windows Desktop** | Compose Multiplatform JVM + LibVLC (`Snuggle Musix-1.0.6.exe` installer) | Supported & Verified |
| **iOS** | Kotlin Multiplatform `iosArm64` / `iosSimulatorArm64` + SwiftUI Xcode wrapper (`iosApp`) | Paused; no new iOS release |

---

## Screenshots

### Mobile (Android)

<p align="center">
  <img src="Screenshots/Mobile/mobile_showcase_01.jpg" alt="Snuggle Musix Mobile — Personalized Home, Live Lyrics &amp; Spotify Library" width="900"/>
</p>
<p align="center">
  <img src="Screenshots/Mobile/mobile_showcase_02.jpg" alt="Snuggle Musix Mobile — Your Library, Listen Together &amp; Snuggle Connect" width="900"/>
</p>

### Desktop (Windows)

<p align="center">
  <img src="Screenshots/Desktop/desktop_showcase_03.jpg" alt="Snuggle Musix Desktop — Personalized Home &amp; Search" width="900"/>
</p>
<p align="center">
  <img src="Screenshots/Desktop/desktop_showcase_04.jpg" alt="Snuggle Musix Desktop — Your Library &amp; Most Played" width="900"/>
</p>
<p align="center">
  <img src="Screenshots/Desktop/desktop_showcase_05.jpg" alt="Snuggle Musix Desktop — Liquid Glass Sharing &amp; Snuggle Connect" width="900"/>
</p>

---

## Features

- **Liquid Glass UI** — Real-time backdrop refraction, soft edge highlights, draggable navbar pill on Android, and continuous glass menus/sheets across Mobile and Desktop.
- **Regional & Personalized Home Feed** — Region-aware recommendations, mood filters, and animated Song Carousel.
- **Multi-Provider Playback & Audio Lab** — InnerTube / NewPipe fallback and authorized audio extension support with strict track-matching validation (`TrackMatcher`), 10-band Equalizer, and DSP effects (`:dsp-core`, `:audio-dsp`).
- **Synchronized Lyrics & Best Part** — Multi-provider lyrics (`LRCLIB`, `BetterLyrics`, `KuGou`, `YouLy+`, and `:snugglemusix` lyrics API) with word/line sync and instant Best Part jump.
- **Song DNA** — Track backstory, annotations, and metadata powered by Genius and Wikipedia.
- **Snuggle Connect & Listen Together** — Local-network device discovery (`_echomusic._tcp.local.` mDNS/NSD) for playback handoff and remote control, plus shared Listen Together rooms.
- **Snuggle Wrapped & Listening Stats** — Listening analytics, artist/track history, and shareable Wrapped cards (`snuggle wrapped.png`).
- **Spotify Integration** — Connect your Spotify account to browse/import playlists.
- **Desktop Keyboard Shortcuts** — `Space` (Play/Pause), `Left`/`Right` (Seek), `Up`/`Down` (Volume), `Ctrl+F` (Search), `Ctrl+S` (Shuffle), `Backspace` (Back).

---

## Project Structure

```text
Snuggle Musix KMP/
├── app/            # Android application (Media3, Room, Hilt, Compose UI)
├── shared/         # Kotlin Multiplatform shared UI, state, models, and platform bridges
├── desktopApp/     # Windows Desktop Compose Multiplatform entry point & jpackage config
├── iosApp/         # SwiftUI iOS wrapper & Xcode project linking :shared
├── snugglemusix/   # Lyrics API client module
├── innertube/      # InnerTube music catalog & stream extractor
├── core/           # Shared Android database & preference keys
├── lyrics/         # Unified multi-provider lyrics aggregator
├── playback/       # Playback queue & audio utilities
├── dsp-core/       # Cross-platform PCM DSP processor
├── audio-dsp/      # Android audio DSP bindings
├── lrclib/         # LRCLIB lyrics provider
├── kugou/          # KuGou lyrics provider
├── betterlyrics/   # BetterLyrics provider
├── youlyplus/      # YouLy+ lyrics provider
├── paxsenixlyrics/ # Paxsenix lyrics provider
├── metadata/       # Audio metadata helpers
└── Screenshots/    # Mobile & Desktop screenshots
```

---

## Build Requirements & Instructions

### Prerequisites

- **JDK 21** (e.g. Eclipse Temurin 21)
- **Android SDK** (compileSdk 37, targetSdk 36, minSdk 26, NDK `28.2.13676358`)
- **macOS + Xcode 16+** (for iOS `.ipa` archive/export via GitHub Actions)

### Android Build

```bash
# Universal Release APK (GMS variant with Google Cast support)
./gradlew :app:assembleUniversalGmsRelease

# ARM64 Debug APK
./gradlew :app:assembleArm64FossDebug
```

### Windows Desktop Build

```bash
# Build Windows x64 installer (.exe)
./gradlew :desktopApp:packageExe

# Build portable app image
./gradlew :desktopApp:createDistributable
```

### iOS Release Build (GitHub Actions)

Use the `.github/workflows/ios-release.yml` workflow on a `macos-15` runner to compile `:shared:embedAndSignAppleFrameworkForXcode` (Release) and archive/export `iosApp`.

---

## License & Attribution

Snuggle Musix is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for the full license text.

Built with gratitude for the open-source ecosystem, including upstream foundations and inspirations from **Echo Music**, **OuterTune**, **InnerTune**, **SimpMusic**, **LRCLIB**, **NewPipe Extractor**, and **VLCJ**.

### Upstream credits

Snuggle Musix retains GPL-3.0 upstream attribution. Selected fixes adapted from [Echo Music](https://github.com/EchoMusicApp/Echo-Music) v1.4.13 and later main: custom artwork preservation, exact-title search ranking, metadata-only PNG share-card UI, metadata native-library fallback and opt-in screen-off volume controls.

Optional Last.fm API configuration: set `LASTFM_API_KEY` and `LASTFM_SECRET` in private local.properties or GitHub Actions secrets, not in source code.
