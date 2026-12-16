<div align="center">

<img src="public/pwa-512x512.png" width="112" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**A fast, strictly offline EPUB reader for Android — edit recurring names or typos across any book, customize every page detail, and export clean EPUB files.**

[![Version](https://img.shields.io/badge/version-v2.0.2-0ea5e9?style=flat-square)](#download--upgrade-from-v160)
[![License](https://img.shields.io/badge/license-Apache--2.0-14b8a6?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-6366f1?style=flat-square)](#download--upgrade-from-v160)
[![Privacy](https://img.shields.io/badge/privacy-Zero%20Network%20Permissions-334155?style=flat-square)](DISCLAIMER.md)

[About & Live Feature Site](https://ravenmask777.github.io/BookFlow/) · [Edit & Export EPUB](#edit--export-modified-epubs) · [Screenshots](#screenshots) · [Download APK](#download--upgrade-from-v160) · [Licenses & Disclaimer](#licenses--disclaimer)

</div>

---

## Edit & Export Modified EPUBs

Fixing inconsistent character names, awkward translations, or spelling mistakes across an EPUB shouldn't require unpacking ZIP files on a PC.

BookFlow lets you build per-book or global **Find & Replace rules** right from the reader:
- **Live Non-Destructive Preview**: See replacements update cleanly inside the chapter while keeping your original `.epub` untouched.
- **Smart Whole-Word & Case Rules**: Apply multiple ordered replacements across prose without breaking HTML/XML tags, headings, illustrations, or stylesheets.
- **Standalone EPUB Export**: Export a brand-new `.epub` copy with covers, embedded fonts, artwork, and balanced paragraph spacing preserved so it opens anywhere.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/reader-view.png" alt="BookFlow Distraction-Free Reader View" width="210" />
      <br />
      <sub><strong>Distraction-Free Reader</strong><br />Crisp serif prose, uniform spacing &amp; customizable status bar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/visual-options.png" alt="BookFlow Visual Typography Studio" width="210" />
      <br />
      <sub><strong>Typography &amp; Edit Studio</strong><br />Live font size, weight, spacing, themes &amp; 9-zone taps</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-dark.png" alt="BookFlow Offline Library in Dark Mode" width="210" />
      <br />
      <sub><strong>Offline Library (Dark)</strong><br />Shelf grid/list, reading progress &amp; cover calendar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-light.png" alt="BookFlow Adaptive Daylight UI" width="210" />
      <br />
      <sub><strong>Adaptive Daylight UI</strong><br />Light/dark palettes, textures &amp; gallery background picker</sub>
    </td>
  </tr>
</table>

---

## Why Readers Choose BookFlow

- **Typography & Textures That Behave**: Ships with **11 bundled OFL-1.1 WOFF2 fonts** (`Literata`, `Source Serif 4`, `EB Garamond`, `Lora`, `OpenDyslexic`, and more), custom `.ttf`/`.otf`/`.woff2` font imports, publisher CSS inspection, light/dark reading themes, built-in paper textures, and Android Photo Picker custom backgrounds.
- **Natural Page Turns & Tap Controls**: Choose **Paged Mode** (3D Curl, Slide, Cover, Shift, Fade) or **Vertical Scroll** with bottom-to-top chapter transitions, instant chapter/position restore, edge brightness/font gestures, and customizable 9-zone tap grids (top-left Contents, top-right Bookmark).
- **Highlights, Notes, Calendar & Shares**: Highlight text in Fill, Underline, Strike, or Wavy styles; preview notes in popups just like footnotes; look up passages in installed browser/AI/dictionary apps; view embedded EPUB images; and track books read by cover on your **Reading Calendar**.
- **100% Offline Privacy**: Zero `INTERNET` or background permissions in `AndroidManifest.xml`. Everything—including local `.json` backups—stays on your device.

---

## Download & Upgrade from v1.6.0

- **Latest Release**: **[BookFlow v2.0.2 on GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** (`BookFlow-v2.0.2-universal.apk`)
- **Package ID**: `app.bookflow.reader` · **Version Code**: `20002` · **Minimum Android**: `8.0+`

### Fresh Install
1. Download **`BookFlow-v2.0.2-universal.apk`** from **[Releases](https://github.com/RavenMask777/BookFlow/releases)**.
2. Allow **Install unknown apps** when Android prompts, then open BookFlow and tap **Import EPUB**.

### Updating from BookFlow v1.6.0
- **Install `BookFlow-v2.0.2-universal.apk` directly over v1.6.0 — do NOT uninstall first.**
- Because `v2.0.2` uses the exact same package ID (`app.bookflow.reader`) and permanent release signing key, it upgrades in-place and automatically imports your existing library, reading progress, bookmarks, highlights, and glossary rules on first launch. *(Optional: export a `.json` backup from v1.6.0 before updating.)*

---

## Licenses & Disclaimer

| Document | Scope |
| :--- | :--- |
| **[`LICENSE`](LICENSE)** | **Apache License 2.0** — BookFlow Android app, EPUB parser/exporter, and GitHub Pages site |
| **[`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md)** | **SIL OFL-1.1** attributions for all 11 bundled reading fonts plus Android/Jetpack/Web dependencies |
| **[`DISCLAIMER.md`](DISCLAIMER.md)** | Offline zero-network guarantee, non-destructive EPUB exports, AS-IS warranty, and Android sideload notice |

> **Note on Google Play Protect**: Open-source licenses ensure full legal compliance and code transparency, **but they do not disable Google Play Protect scanning** on APKs installed outside the Google Play Store. Because BookFlow uses zero network permissions and one consistent release signing key, every approved update installs cleanly in-place.

---

## Build Locally & Repository Layout

```bash
bun install                          # Install web & reader runtime dependencies
bun run runtime:test                 # Test the TypeScript reader runtime
bun run runtime:build                # Bundle reader_runtime.js into Android assets
gradle -p android testDebugUnitTest  # Run Kotlin unit, EPUB parser & export tests
gradle -p android assembleDebug      # Build side-by-side debug APK
bun run dev                          # Preview the GitHub Pages site at http://localhost:3000
```

```text
├── android/                  # Native Kotlin + Jetpack Compose app (v2.0.2)
├── old-bookflow/             # Archived BookFlow v1.0.0–v1.6.0 React + Capacitor code
├── src/                      # GitHub Pages showcase & release portal
├── docs/                     # Device test guide & screenshots
├── LICENSE                   # Apache-2.0 License
├── THIRD_PARTY_LICENSES.md   # Bundled OFL-1.1 fonts & dependency notices
├── DISCLAIMER.md             # Privacy, EPUB export & sideload disclaimer
└── CHANGELOG.md              # Full version history
```
