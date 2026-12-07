<div align="center">

<img src="public/pwa-512x512.png" width="116" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**Offline-first EPUB reader for Android & the Web — built for crisp typography, fluid page turns, and total visual control.**

[![Version](https://img.shields.io/badge/version-v1.5.0-0ea5e9?style=flat-square)](#download--install-android-apk)
[![Platform](https://img.shields.io/badge/platform-Android%20APK%20%7C%20PWA-14b8a6?style=flat-square)](#download--install-android-apk)
[![Stack](https://img.shields.io/badge/built%20with-React%2019%20%C2%B7%20TypeScript%20%C2%B7%20Capacitor-6366f1?style=flat-square)](#local-development)
[![Storage](https://img.shields.io/badge/privacy-100%25%20Local%20IndexedDB-334155?style=flat-square)](#standout-features)

[Screenshots](#screenshots) · [Standout Features](#standout-features) · [Download & Update APK](#download--install-android-apk) · [Typography & Controls](#typography--control-highlights) · [Local Development](#local-development) · [Troubleshooting](#troubleshooting)

</div>

---

## Screenshots

> Captures from **BookFlow**, featuring the minimalist origami-boat line-art mark that adapts dynamically to every light, dark, and custom Material You palette (currently at **v1.5.0** — see [`RELEASE_NOTES.md`](RELEASE_NOTES.md) and [`CHANGELOG.md`](CHANGELOG.md)).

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
      <sub><strong>Immersive Reader</strong><br />Balanced 26px/36px margins &amp; customizable mini status bar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/visual-options.png" alt="BookFlow Visual Options Bottom Sheet" width="210" />
      <br />
      <sub><strong>Visual Typography Studio</strong><br />Scroll wheel, Font Weight &amp; Scale, Bold &amp; Spacing cards</sub>
    </td>
  </tr>
</table>

---

## Standout Features

### Fluid EPUB Reading & Resume
- **Resilient EPUB Parsing & Rendering**: Handles standard EPUB 2/3 archives, XML namespace prefixes (`<opf:...>`, `<xhtml:...>`), self-closing XHTML `<script/>` tags, backslash archive paths, scoped publisher CSS & `@font-face` fonts, CSS trap neutralization, and inline theme color adaptation.
- **Instant Resume on Launch**: Automatically reopens your most recently read EPUB directly at its saved chapter and vertical scroll or paged page position (with **Back to library** and `?view=library` when you want the shelf).
- **Two Reading Modes**: Switch seamlessly between **Paged** mode (with finger-following **3D Page Curl**, Slide, Cover, Shift, Fade, or Instant transitions) and **Vertical Scroll** mode with circular pull-to-load next/previous chapters.
- **Immersive Full-Screen Reading**: Edge-to-edge Android Capacitor `SystemBars` integration and clean auto-hiding top/bottom reader chrome with an interactive chapter scrubber.
- **Multi-Column Wide View**: Optional two-column book layout on tablets and desktop viewports.

### Precision Typography Studio
- **27 Curated Reading Fonts & Live Preview**: Browse categorized **Sans-serif** (`12`, with **Helvetica** as the automatic default for EPUBs without embedded font files), **Serif** (`10`), and **Rounded** (`5`) typefaces rendered with real font previews and a shared comparison paragraph.
- **Interactive Font Size Wheel**: Scrollable drum-wheel size selector (`10px–36px`) paired with live split-screen text preview.
- **Dedicated Font Weight & Scale Card**: Fine-tune stroke thickness (`300 Light` to `800 Extra Bold`) and scale (`70%–200%`), synced cleanly with one-tap **Bold**, **Italic**, **Underline**, **Shadow**, **Hyphenation**, and **Justified** formatting toggles.
- **Independent Spacing & Margins**: Separate control cards for line height, paragraph spacing, letter spacing, and per-edge margins (defaulting to balanced `26px` left/right and `36px` top/bottom).
- **Custom Fonts & Original Reset**: Import `.ttf`, `.otf`, `.woff`, or `.woff2` font files (validated locally), browse device/publisher fonts, or restore **EPUB Original Default** formatting in one tap without losing your color theme.

### Adaptive Themes & Eye Care
- **Material You UI Theming**: Pick from **3 UI geometries** (`Material You`, `Tonal M3`, `Crisp Compact`), **8 curated Dark & Light presets**, or customize **8 individual UI color tokens** with an HSV/RGB color wheel.
- **Theme-Adaptive Identity**: The origami paper boat line-art emblem (`AppLogoMark` and `icon.svg`) inherits active theme colors across dark, light, and custom color schemes.
- **Reader Canvas & Image Magic**: Custom reading paper textures, background opacity/blur controls, automatic dark-mode illustration inversion, transparent text-image background processing, **Bluelight Filter**, and **Screen Dimmer**.

### Opt-In Read Aloud (TTS), Study & Media Tools
- **Strictly Opt-In Read Aloud (Web Speech & Native Android TTS)**: Disabled by default so normal reading never initializes speech engines, notifications, or lock-screen media controls unless you explicitly turn TTS on (`Options → TTS`) or confirm the Read Aloud prompt.
- **Optional Playback Controls & Android Integration**: When enabled, enjoy a floating playback bar, paragraph/chapter navigation, live sentence highlighting, auto-scroll page turning, rate (`0.50x–2.50x`) & pitch (`0.50–2.00`) tuning, Sleep Timer (`15m–60m` or `End of Chapter`), per-book voice overrides, optional playback notifications, lock-screen controls, background playback, and a passive-until-active home-screen widget.
- **Redesigned Selection Context Menu**: Instant-opening floating toolbar with 1-tap highlight swatches & 4 styles (`Solid Fill`, `Underline`, `Strikethrough`, `Squiggly`), draggable teardrop handles with a magnifying loupe, a frequency-ordered 5-action primary bar, and a customizable **More** drawer for *Reading & Tools*, *Reference & Language*, and *Ask AI*.
- **Smart Footnotes & Replacement Glossaries**: Instant **Footnote Popups** for inline/endnote links, plus live find-and-replace rules (case-sensitive or whole-word) across chapters—ideal for character aliases and translated terms.
- **Focus Aids & Gestures**: **Bionic Reading**, 4-style customizable **Reading Ruler**, first-line indentation, blank-line trimming, **9-zone tap grid**, edge-swipe brightness & font resizing, and auto-scroll.
- **EPUB Image Gallery & Quote Cards**: Browse every extracted illustration in a zoomable lightbox with working web & Android APK downloads, or export styled **Quote Cards** as PNG images.
- **Reading Calendar & 100% Local Backups**: Track daily reading streaks, annual stats, WPM, and time remaining per book—stored privately in IndexedDB with full **JSON Backup & Restore**.

---

## Typography & Control Highlights

| Area | Controls & Ranges |
| :--- | :--- |
| **Visual Typography** | Font size wheel (`10–36px`), Font Weight (`300–800`), Font Scale (`70%–200%`), Bold / Italic / Underline / Shadow / Hyphenation / Justify toggles, Original / Left / Center / Right alignment |
| **Spacing & Margins** | Line height (`1.1–2.4`), Paragraph spacing (`0.4–2.2em`), Letter spacing (`-0.04–0.15em`), Margins (`8–64px` H · default `26px`, `8–72px` V · default `36px`) |
| **Page & Motion** | Paged vs. Vertical Scroll, 6 turn animations (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`, `Instant`), Animation speed (`120–650ms`) |
| **Status Bar & Control** | Configurable mini status bar (battery, clock, chapter name, chapter/total pages, `%` progress), 9 customizable tap zones, edge gestures, custom search/translate/AI lookup targets |

---

## Download & Install Android APK

### Download
- **Latest Stable Releases**: **[GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)**
- **Package ID**: `app.bookflow.reader`
- **Current Release**: `v1.5.0` (`versionCode 10500`)

### Fresh Installation
1. Open **[BookFlow Releases](https://github.com/RavenMask777/BookFlow/releases)** on your Android device and download the latest `BookFlow-v*.apk`.
2. Open the downloaded `.apk` file and approve **Install unknown apps** for your browser or file manager if prompted by Android.
3. Launch **BookFlow** and import any `.epub` file from your device storage.

### Updating an Existing Installation
- **Install directly over your previous BookFlow version without uninstalling.**
- Because every official release uses the same package ID (`app.bookflow.reader`), a higher monotonic `versionCode`, and the same permanent release signing certificate, Android performs an in-place update while keeping your imported EPUBs, saved chapters/positions, notes, highlights, glossaries, themes, and TTS settings intact.
- **Important**: Never uninstall BookFlow before updating unless you intend to wipe local IndexedDB storage (or first export a **JSON Backup** from the Library drawer).

### Deploy Offline PWA to GitHub Pages
1. On GitHub, open **Settings → Pages → Build and deployment → Source** and choose **GitHub Actions**.
2. Push to `main` (`.github/workflows/deploy-pages.yml` automatically runs `bun run lint`, unit tests, and publishes the installable offline PWA).

---

## Local Development

### Prerequisites
- [Bun](https://bun.sh/) (or Node.js 24+ / TypeScript) for web development, linting, and unit tests.
- **Java 21 + Android SDK + Capacitor CLI** (for local Android APK builds).

### Web & Unit Testing

```bash
bun install       # Install dependencies
bun run dev       # Start dev server at http://localhost:3000
bun run lint      # Run TypeScript check (tsc --noEmit)
bun run build     # Build offline production PWA into dist/
```

Run the full unit, parser, and release-config test suite:

```bash
bun x tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts
```

### Building Android APKs Locally

1. Configure signing credentials (never commit real passwords or `.jks` files):
   ```bash
   cp keystore.properties.example keystore.properties
   # Edit keystore.properties with your local storeFile path, keyAlias, and passwords
   ```
2. Build the web bundle and initialize/sync Capacitor Android:
   ```bash
   bun run build
   npx cap add android        # First time only (android/ is git-ignored)
   npx cap sync android
   bun run android:configure  # Copies native-android Java/XML, icons, signing & version
   ```
3. Build a debug or signed release APK:
   ```bash
   cd android
   ./gradlew assembleDebug    # Debug APK
   ./gradlew assembleRelease  # Signed Release APK -> android/app/build/outputs/apk/release/app-release.apk
   ```

### Release & Signing Infrastructure (GitHub Actions)

BookFlow's `.github/workflows/release-apk.yml` automatically builds, signs, verifies (`apksigner` certificate SHA-256 + `aapt2` badging), and publishes **`BookFlow-v<version>.apk`** to **[GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** on pushes to `main` (when `package.json` version has not been released yet), pushes of `v*` tags, or manual `workflow_dispatch`:

- Reads release credentials exclusively from GitHub Actions secrets (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) and cleans up the temporary runner keystore immediately after Gradle finishes.
- Enforces monotonic `versionCode` increases (`major * 10000 + minor * 100 + patch`, e.g., `1.4.0 -> 10400`, `1.4.1 -> 10401`, `1.5.0 -> 10500`) and `applicationId = app.bookflow.reader`.

---

## Troubleshooting

- **APK Update Blocked ("App not installed as package conflicts / signature mismatch")**: Ensure both the installed APK and the new APK came from official signed **[GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** (do not mix debug builds with permanent release-signed APKs). Do not uninstall first—export a JSON backup if needed.
- **No TTS Sound or Want Playback Notifications**: Read Aloud is opt-in starting in `v1.4.1`. Open a book → **Options → TTS**, turn **Enable Text-to-Speech** ON, and enable **Show TTS playback notification**, **Enable lock-screen playback controls**, or **Allow background TTS playback** as desired.
- **Want the Library Shelf Instead of Auto-Resuming Last Book**: Tap the top-left **Back to library** arrow in reader chrome, or open with `?view=library` in the browser.
- **Bug Reports**: Open an issue at **[GitHub Issues](https://github.com/RavenMask777/BookFlow/issues)**.

---

<details>
<summary>Repository Structure</summary>

```text
├── .github/workflows/      # Release APK build/sign/publish & GitHub Pages deploy workflows
├── native-android/         # Native Java TTS plugin/service/widget, widget XML, and signing.gradle(.kts)
├── scripts/                # Capacitor Android project configurator & local keystore bootstrapper
├── public/                 # Minimalist adaptive SVG icon & monochrome PWA/APK launcher PNGs
├── docs/
│   ├── screenshots/        # BookFlow UI screenshots featured in this README
│   └── qa/                 # Historical QA plans, bug reports, feature inventory, and test matrix
├── QA/scripts/             # Exhaustive automated unit & EPUB stress tests executed in CI
├── src/
│   ├── components/         # Bookshelf, Reader, Paged Curl, Settings Sheet, TTS Panel, Modals
│   ├── hooks/              # TTS session, SystemBars, fullscreen, image hydration, PWA install
│   ├── utils/              # EPUB parser/CSS, pagination, themes, footnotes, glossary, IndexedDB
│   └── types/              # TypeScript interfaces for books, settings & reader state
├── CHANGELOG.md            # Versioned change history
├── RELEASE_NOTES.md        # Release notes attached to GitHub Releases
└── keystore.properties.example
```

</details>
