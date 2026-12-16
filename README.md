<div align="center">

<img src="public/pwa-512x512.png" width="112" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**Read it. Fix it. Keep it.**

BookFlow is an offline EPUB reader for Android that lets you fix a book while you're reading it. Character name keeps changing? Awkward translated term? Same typo in every chapter? Add a Find & Replace rule and see the change right on the page. When you're happy, export a new EPUB with your edits built in — your original file stays untouched.

[![Version](https://img.shields.io/badge/version-v2.0.2-0ea5e9?style=flat-square)](#download--upgrade-from-v160)
[![License](https://img.shields.io/badge/license-Apache--2.0-14b8a6?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-6366f1?style=flat-square)](#download--upgrade-from-v160)
[![Privacy](https://img.shields.io/badge/privacy-Zero%20Network%20Permissions-334155?style=flat-square)](#private-by-design)

[Live Site & Demo](https://ravenmask777.github.io/BookFlow/) · [Edit as You Read](#edit-as-you-read) · [Screenshots](#screenshots) · [Download APK](#download--upgrade-from-v160) · [Licenses & Disclaimer](#licenses--disclaimer)

</div>

---

## Edit as you read

<div align="center">
  <img src="docs/screenshots/edit-before-after.png" alt="Before and After preview of BookFlow replacing character and place names inside an EPUB before export" width="100%" />
</div>

- **Rules for a single book or your whole library**: Keep one-off fixes scoped to the current novel or apply recurring glossary fixes everywhere.
- **Whole-word and case matching, longest-match first**: Prevents partial-word accidents and safely resolves overlapping rules in visible prose without touching HTML/XML tags or illustrations.
- **Live preview inside the chapter**: Toggle or adjust rules as you read without losing your place.
- **Export a standalone copy**: Saves a brand-new `.epub` with your edits built in and covers, fonts, styles, and artwork preserved — your original `.epub` stays untouched.

---

## Read your way

- **Paged mode with page-turn animations, or vertical scroll**: Smooth 3D Curl, Slide, Cover, Shift, and Fade turns, or Vertical Scroll with bottom-to-top chapter transitions.
- **11 bundled fonts, plus your own imports**: Ships with 11 OFL-1.1 WOFF2 fonts (`Literata`, `Source Serif 4`, `EB Garamond`, `Lora`, `OpenDyslexic`, and more) alongside `.ttf`, `.otf`, `.woff`, and `.woff2` imports.
- **Themes, paper textures, and custom backgrounds**: Light and dark presets, adaptive paper textures, and custom gallery images via Android Photo Picker.
- **Customizable 9-zone tap controls**: Separate tap layouts for Paged and Vertical modes (top-left Contents centered on your chapter, top-right Bookmarks, plus edge brightness and font-size swipes).
- **Highlights, notes, bookmarks, and a reading calendar**: Style highlights, view study notes in popups like footnotes, look up passages in installed browser/AI/dictionary apps, and track books read by cover on your calendar.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/reader-view.png" alt="BookFlow Distraction-Free Reader View" width="210" />
      <br />
      <sub><strong>Reader</strong><br />Crisp typography &amp; customizable status bar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/visual-options.png" alt="BookFlow Visual Typography Studio" width="210" />
      <br />
      <sub><strong>Typography &amp; Controls</strong><br />Live font size, spacing, themes &amp; 9-zone taps</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-dark.png" alt="BookFlow Offline Library in Dark Mode" width="210" />
      <br />
      <sub><strong>Offline Library (Dark)</strong><br />Shelf grid/list, progress &amp; reading calendar</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/library-light.png" alt="BookFlow Adaptive Daylight UI" width="210" />
      <br />
      <sub><strong>Adaptive Daylight UI</strong><br />Light/dark palettes &amp; custom textures</sub>
    </td>
  </tr>
</table>

---

## Private by design

No internet permission. No accounts, ads, or trackers. Your books, progress, highlights, notes, and glossary rules stay on your device, with portable local `.json` backups whenever you want them.

---

## Download & Upgrade from v1.6.0

*Free and open source (Apache 2.0) · Android 8.0+*

- **Latest Release**: **[BookFlow v2.0.2 on GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** (`BookFlow-v2.0.2-universal.apk`)
- **Package ID**: `app.bookflow.reader` · **Version Code**: `20002`

### Fresh Install
1. Download **`BookFlow-v2.0.2-universal.apk`** from **[Releases](https://github.com/RavenMask777/BookFlow/releases)**.
2. Allow **Install unknown apps** when Android prompts, then open BookFlow and import any `.epub` file.

### Updating from BookFlow v1.6.0
- **Install `BookFlow-v2.0.2-universal.apk` directly over v1.6.0 — do NOT uninstall first.**
- Because `v2.0.2` uses the same package ID (`app.bookflow.reader`) and permanent release signing key, it upgrades in-place and imports your existing library, progress, bookmarks, annotations, and glossary rules automatically. *(Optional: export a `.json` backup inside v1.6.0 first.)*

---

## Licenses & Disclaimer

| Document | Scope |
| :--- | :--- |
| **[`LICENSE`](LICENSE)** | **Apache License 2.0** — BookFlow Android app, EPUB parser/exporter, and GitHub Pages site |
| **[`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md)** | **SIL OFL-1.1** attributions for all 11 bundled reading fonts plus Android/Jetpack/Web dependencies |
| **[`DISCLAIMER.md`](DISCLAIMER.md)** | Offline zero-network guarantee, non-destructive EPUB exports, AS-IS warranty, and Android sideload notice |

> **Note on Google Play Protect**: Open-source licenses provide legal clarity and transparency, **but they do not disable Google Play Protect scanning** on APKs installed outside Google Play. Because BookFlow uses zero network permissions and one consistent signing key, approved updates install cleanly in-place.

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
