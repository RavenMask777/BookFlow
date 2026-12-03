<div align="center">

<img src="public/pwa-512x512.png" width="116" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**Offline-first EPUB reader for Android & the Web — built for crisp typography, fluid page turns, and total visual control.**

[![Version](https://img.shields.io/badge/version-v1.3.2-0ea5e9?style=flat-square)](#build--release-android-apk)
[![Platform](https://img.shields.io/badge/platform-Android%20APK%20%7C%20PWA-14b8a6?style=flat-square)](#install--deploy)
[![Stack](https://img.shields.io/badge/built%20with-React%2019%20%C2%B7%20TypeScript%20%C2%B7%20Capacitor-6366f1?style=flat-square)](#local-development)
[![Storage](https://img.shields.io/badge/privacy-100%25%20Local%20IndexedDB-334155?style=flat-square)](#standout-features)

[Screenshots](#screenshots) · [Standout Features](#standout-features) · [Typography & Controls](#typography--control-highlights) · [Android APK & PWA](#install--deploy) · [Local Development](#local-development)

</div>

---

## Screenshots

> Captures from **BookFlow v1.3.2**, featuring the minimalist origami-boat line-art mark that adapts dynamically to every light, dark, and custom Material You palette.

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

### Fluid Reading Engine
- **Two Reading Modes**: Switch seamlessly between **Paged** mode (with finger-following **3D Page Curl**, Slide, Cover, Shift, Fade, or Instant transitions) and **Vertical Scroll** mode with circular pull-to-load next/previous chapters.
- **Immersive Full-Screen Reading**: Edge-to-edge Android Capacitor `SystemBars` integration and clean auto-hiding top/bottom reader chrome with an interactive chapter scrubber.
- **Multi-Column Wide View**: Optional two-column book layout on tablets and desktop viewports.

### Precision Typography Studio
- **Interactive Font Size Wheel**: Scrollable drum-wheel size selector (`10px–36px`) paired with live split-screen text preview.
- **Dedicated Font Weight & Scale Card**: Fine-tune stroke thickness (`300 Light` to `800 Extra Bold`) and scale (`70%–200%`), synced cleanly with one-tap **Bold**, **Italic**, **Underline**, **Shadow**, **Hyphenation**, and **Justified** formatting toggles.
- **Independent Spacing & Margins**: Separate control cards for line height, paragraph spacing, letter spacing, and per-edge margins (defaulting to balanced `26px` left/right and `36px` top/bottom).
- **Custom Fonts & Original Reset**: Import `.ttf`, `.otf`, `.woff`, or `.woff2` font files (validated locally), browse device/publisher fonts, or restore **EPUB Original Default** formatting in one tap without losing your color theme.

### Adaptive Themes & Eye Care
- **Material You UI Theming**: Pick from **3 UI geometries** (`Material You`, `Tonal M3`, `Crisp Compact`), **8 curated Dark & Light presets**, or customize **8 individual UI color tokens** with an HSV/RGB color wheel.
- **Theme-Adaptive Identity**: The origami paper boat line-art emblem (`AppLogoMark` and `icon.svg`) inherits active theme colors across dark, light, and custom color schemes.
- **Reader Canvas & Image Magic**: Custom reading paper textures, background opacity/blur controls, automatic dark-mode illustration inversion, transparent text-image background processing, **Bluelight Filter**, and **Screen Dimmer**.

### Study, Glossaries & Media Tools
- **Smart Highlights, Notes & Footnotes**: Custom selection handles, multi-color highlights, attached notes, and instant **Footnote Popups** for inline/endnote links without losing your page.
- **Term & Name Replacement Glossary**: Define live find-and-replace rules (case-sensitive or whole-word) across chapters—ideal for character aliases and translated terms.
- **Focus Aids & Gestures**: **Bionic Reading**, 4-style customizable **Reading Ruler**, first-line indentation, blank-line trimming, **9-zone tap grid**, edge-swipe brightness & font resizing, auto-scroll, and built-in **Text-to-Speech (TTS)**.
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

## Install & Deploy

### Build & Release Android APK

BookFlow ships with `.github/workflows/release-apk.yml`, which compiles the offline bundle into a Capacitor Android APK (`app.bookflow.reader`) with the monochrome origami-boat launcher icons and publishes **`BookFlow-v<version>.apk`** to **GitHub Releases**:

1. **Automatic Release on `main` or Tag (`v*`)**: Pushing a bumped `package.json` version to `main` (e.g. `1.3.2`) or pushing a tag (`git tag v1.3.2 && git push origin v1.3.2`) builds and attaches the `.apk` automatically.
2. **Manual Trigger**: Open **Actions → Build & Release Android APK → Run workflow** on GitHub.

<details>
<summary>Optional: Sign APK releases with your own Android Keystore</summary>

Without extra secrets, the workflow outputs a ready-to-install sideload APK. To sign release builds with your keystore, add these 4 repository secrets under **Settings → Secrets and variables → Actions**:

- `ANDROID_KEYSTORE_BASE64` — base64-encoded `.jks` / `.keystore` file
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

</details>

### Deploy Offline PWA to GitHub Pages

1. On GitHub, open **Settings → Pages → Build and deployment → Source** and choose **GitHub Actions**.
2. Push to `main` (`.github/workflows/deploy-pages.yml` automatically runs `bun run lint`, unit tests, and publishes the installable offline PWA).

---

## Local Development

```bash
bun install       # Install dependencies
bun run dev       # Start dev server at http://localhost:3000
bun run lint      # Run TypeScript check (tsc --noEmit)
bun run build     # Build offline production PWA into dist/
```

Run the unit & parser test suite:

```bash
bun x tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts
```

<details>
<summary>Project Structure</summary>

```text
├── public/                 # Minimalist adaptive SVG icon & monochrome PWA/APK launcher PNGs
├── docs/screenshots/       # Current v1.3.2 UI screenshots featured in README
├── src/
│   ├── components/         # Bookshelf, Reader, Paged Curl, Settings Sheet, Gallery, Modals
│   ├── utils/              # EPUB parser, pagination, themes, footnotes, glossary, IndexedDB
│   └── types/              # TypeScript interfaces for books, settings & reader state
├── QA/scripts/             # Exhaustive automated unit tests
└── .github/workflows/      # Automated Android APK Release & GitHub Pages workflows
```

</details>
