<div align="center">

<img src="public/pwa-512x512.png" width="116" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow 2.0

**Native offline-first EPUB reader for Android — rewritten in Kotlin & Jetpack Compose as the major successor to v1.6.0, with zero network permissions and automatic in-place library migration.**

[![Version](https://img.shields.io/badge/version-v2.0.0-0ea5e9?style=flat-square)](#download--install-android-apk)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B%20APK-14b8a6?style=flat-square)](#download--install-android-apk)
[![Stack](https://img.shields.io/badge/built%20with-Kotlin%20%C2%B7%20Jetpack%20Compose%20%C2%B7%20WebView%20Sandbox-6366f1?style=flat-square)](#architecture--local-development)
[![Storage](https://img.shields.io/badge/privacy-Zero%20Network%20Permissions-334155?style=flat-square)](#standout-features)

[Project Website](https://ravenmask777.github.io/BookFlow/) · [Screenshots](#screenshots) · [What's New in 2.0](#standout-features) · [Download & Upgrade from v1.6.0](#download--install-android-apk) · [Architecture & Build](#architecture--local-development) · [Legacy v1.x Archive](old-bookflow/README.md)

</div>

---

## Screenshots

> Captures from **BookFlow** (`app.bookflow.reader`), featuring the adaptive origami-boat emblem and native reading surfaces (currently at **v2.0.0** — see [`RELEASE_NOTES.md`](RELEASE_NOTES.md) and [`CHANGELOG.md`](CHANGELOG.md)).

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-dark.png" alt="BookFlow Library in Material Ocean Dark" width="210" />
      <br />
      <sub><strong>Offline Library (Ocean Dark)</strong><br />Grid/List shelf, progress bars &amp; adaptive line-art badge</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-light.png" alt="BookFlow Library in Material Daylight Light UI" width="210" />
      <br />
      <sub><strong>Adaptive Light UI</strong><br />Theme-reactive icon, cards &amp; Material Daylight palette</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/reader-view.png" alt="BookFlow Immersive EPUB Reader View" width="210" />
      <br />
      <sub><strong>Immersive Reader</strong><br />Zero-clutter typography &amp; customizable bottom status bar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/visual-options.png" alt="BookFlow Visual Options Bottom Sheet" width="210" />
      <br />
      <sub><strong>Visual Typography Studio</strong><br />EPUB CSS alignment, bundled fonts, weight &amp; smoothing controls</sub>
    </td>
  </tr>
</table>

---

## Standout Features

### Native Kotlin & Jetpack Compose Architecture (v2.0.0)
- **Complete Rewrite from Capacitor to Native Android**: Replaced the v1.6.0 WebView wrapper (`old-bookflow/`) with a modular Kotlin + Jetpack Compose shell (`android/`), streaming ZIP/OPF EPUB parser (`:core:epub`), and isolated virtual-origin document sandbox (`https://reader.bookflow.invalid/`).
- **Zero Network & Background Permissions**: Clean `AndroidManifest.xml` with zero `INTERNET`, background service, notification, or telemetry permissions—verified automatically on every release build via `aapt2`.
- **Automatic Read-Only Migration from v1.6.0**: Upgrading in-place from `v1.6.0` (`app.bookflow.reader`) automatically detects legacy `bookflow_offline_db` IndexedDB storage (`android/migration`), reconstructs EPUB 3.0 archives, and imports books, reading positions, bookmarks, highlights/notes, glossary rules, and typography preferences without modifying or deleting legacy data.

### Fluid EPUB Reading & Page Transitions
- **Hardware-Smooth Page Turns**: Supports **Paged** mode with native Canvas-rendered **3D Curl**, Slide, Cover, Shift, Fade, and Instant transitions, plus **Vertical Scroll** mode with circular pull-to-load chapter boundaries.
- **Instant Resume on Launch**: Automatically reopens your most recently read EPUB directly at its saved chapter and exact durable anchor/page position.
- **9-Zone Tap Grid & Edge Gestures**: Configurable tap zones for Paged and Vertical modes, left-edge brightness and right-edge font-size gestures, auto-scroll, and hardware volume/page key turns.

### Precision Typography Studio
- **11 Bundled OFL-1.1 WOFF2 Fonts + Custom Font Imports**: Ships crisp offline-first serif, sans-serif, and monospace WOFF2 families directly inside the APK alongside `.ttf`/`.otf`/`.woff`/`.woff2` user font imports and publisher font detection.
- **EPUB-Aware Style Controls**: Inspects each EPUB's CSS defaults so toggles (font size, weight, scale, bold, italic, underline, text shadow, smooth font anti-aliasing, hyphenation, justification, margins, and spacing) align accurately with book styling.
- **7 Reader Themes & Material You UI Customization**: Adaptive dark and light UI themes, 8 customizable UI color tokens, paper/cosmic background textures, bluelight filter, screen dimmer, and dark-mode illustration inversion.

### Study, Annotations & Privacy Backups
- **Rich Selection & Footnote Engine**: Highlight fills, underlines, strikethroughs, and squiggly annotations; attached study notes; inline footnote popups; in-book chapter search; and live term-replacement glossaries (with modified EPUB export).
- **EPUB Image Gallery, Quote Cards & Reading Calendar**: Inspect high-resolution book illustrations with bounded LRU bitmap caching, export styled PNG quote cards, track daily reading time/streaks, and export/import portable JSON backups.

---

## Download & Install Android APK

### Download
- **Latest Public Releases**: **[GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)**
- **GitHub Pages Info & Release Hub**: **[ravenmask777.github.io/BookFlow](https://ravenmask777.github.io/BookFlow/)**
- **Package ID**: `app.bookflow.reader`
- **Current Release**: `v2.0.0` (`versionCode 20000`)

### Fresh Installation
1. Open **[BookFlow Releases](https://github.com/RavenMask777/BookFlow/releases)** on Android (`8.0+`) and download **`BookFlow-v2.0.0-universal.apk`**.
2. Open the `.apk` and allow **Install unknown apps** if prompted.
3. Launch **BookFlow** and import any `.epub` file from device storage.

### Upgrading from BookFlow v1.6.0 (Important)
- **Install `BookFlow-v2.0.0-universal.apk` directly over v1.6.0 — do NOT uninstall first.**
- BookFlow v2.0.0 keeps the exact same package ID (`app.bookflow.reader`), higher monotonic `versionCode` (`20000 > 10600`), and the same permanent release signing certificate.
- On first launch after upgrading, BookFlow automatically migrates your v1.6.0 IndexedDB library, progress, bookmarks, annotations, glossaries, and settings in read-only mode.
- *(Optional precaution: export a `.json` backup inside v1.6.0 before updating.)*

---

## Architecture & Local Development

### Prerequisites
- **Java 21 + Android SDK (API 35/36) + Gradle 8.11.1** for native Android builds (`android/`).
- **[Bun](https://bun.sh/)** or **Node.js 24+** for rebuilding the TypeScript WebView reader runtime (`android/reader/runtime-js`) and the GitHub Pages site (`src/`).

### Android Native App (`android/`)

```bash
bun install                          # Install JS tooling for reader runtime & Pages site
bun run runtime:test                 # Run TypeScript reader runtime unit & stress tests
bun run runtime:build                # Bundle reader_runtime.js into android/reader/webview assets

gradle -p android testDebugUnitTest  # Run Kotlin unit, EPUB parser, export & UI model tests
gradle -p android assembleDebug      # Build side-by-side .debug APK (app.bookflow.reader.debug)
gradle -p android assembleRelease    # Build R8-minified signed release APK (requires keystore env vars)
```

### GitHub Pages Showcase (`src/`)

```bash
bun run dev      # Preview the BookFlow 2.0 GitHub Pages site at http://localhost:3000
bun run lint     # Typecheck active Pages & reader runtime TypeScript code
bun run build    # Build production GitHub Pages bundle into dist/
```

### Release & Signing Infrastructure (GitHub Actions)
- **`.github/workflows/release-apk.yml`**: Triggered on `v*` tags matching `package.json` or manual `workflow_dispatch`. Tests the TypeScript runtime and Kotlin modules, builds R8-minified `assembleRelease` from `android/`, signs with permanent repository secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`), verifies `apksigner` SHA-256 + `aapt2` badging (`app.bookflow.reader`, monotonic `versionCode`, zero network/background permissions), and publishes **`BookFlow-v<version>-universal.apk`** to GitHub Releases.
- **`.github/workflows/android-ci.yml`**: Runs runtime tests, Kotlin unit tests, and debug APK manifest checks on pushes/PRs touching `android/`.
- **`.github/workflows/deploy-pages.yml`**: Builds and publishes the BookFlow 2.0 GitHub Pages portal from `main`.

---

## Repository Structure

```text
├── android/                # Main BookFlow 2.0 native Kotlin + Jetpack Compose Android project
│   ├── app/                # Compose UI, LibraryRepository, bitmap cache, R8 config & tests
│   ├── core/               # :core:common, :core:model, :core:epub (streaming parser & term export)
│   ├── reader/             # :reader:style (11 WOFF2 fonts), :reader:webview, :reader:runtime-js, :reader:controller
│   └── migration/          # Read-only v1.6.0 IndexedDB -> v2.0.0 streaming migrator
├── old-bookflow/           # Archived BookFlow v1.0.0–v1.6.0 React + Capacitor Android codebase
├── src/                    # BookFlow 2.0 GitHub Pages ("About" & release portal) web source
├── docs/                   # WebView security reference, device test protocol & UI screenshots
├── scripts/                # Local release keystore helper (init-release-keystore.mjs)
├── .github/workflows/      # Android CI, signed release APK publishing & GitHub Pages deployment
├── CHANGELOG.md            # Versioned changelog (v1.4.0 -> v2.0.0)
└── RELEASE_NOTES.md        # Release notes attached to public GitHub Releases
```
