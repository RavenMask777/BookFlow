<div align="center">

<img src="public/pwa-512x512.png" width="112" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**Read it. Fix it. Keep it.**

BookFlow is an offline EPUB reader for Android built for readers who want full control over both **the prose** and **the page**. Fix recurring names or typos with **Edit Term**, rewrite clunky translations line-by-line with **Whole-Paragraph Editing**, send any chapter directly to installed AI apps with **Chapter Sharing to AI**, and **export a clean edited EPUB copy** while your original file stays untouched.

[![Version](https://img.shields.io/badge/version-v2.0.25-8b5cf6?style=flat-square)](#download--upgrade-from-v160)
[![License](https://img.shields.io/badge/license-Apache--2.0-14b8a6?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-6366f1?style=flat-square)](#download--upgrade-from-v160)
[![Privacy](https://img.shields.io/badge/privacy-Zero%20Network%20Permissions-334155?style=flat-square)](#private-by-design)

[Live Interactive Site & UI Panel Tour](https://ravenmask777.github.io/BookFlow/) · [Flagship Editing & AI Workflow](#flagship-editing--ai-workflow) · [UI Setting Panels](#ui-setting-panels--options) · [Text Rendering](#how-bookflow-renders-text) · [Download APK](#download--upgrade-from-v160) · [Licenses & Disclaimer](#licenses--disclaimer)

</div>

---

## Flagship Editing & AI Workflow

BookFlow's signature tools work right from the reading selection bar and export straight back into a portable `.epub`.

<table>
  <tr>
    <td align="center" width="25%">
      <a href="public/screenshots/selection-menu.jpg">
        <img src="public/screenshots/selection-menu.jpg" alt="BookFlow Selection Context Menu with Edit Para, Replace, Share, Share Ch, Lookup and Quote" width="205" />
      </a>
      <br />
      <sub><strong>1. Long-Press Menu</strong><br /><code>Edit Para</code>, <code>Replace</code>, <code>Share Ch</code> &amp; highlights right over the page</sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/term-edits.jpg">
        <img src="public/screenshots/term-edits.jpg" alt="BookFlow Term and Paragraph Edits sheet with Find and Replace and Export EPUB Copy" width="205" />
      </a>
      <br />
      <sub><strong>2. Edit Term &amp; Export</strong><br />Whole-word, case matching, Book/Global scope &amp; <code>Export EPUB Copy</code></sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/edit-paragraph.jpg">
        <img src="public/screenshots/edit-paragraph.jpg" alt="BookFlow Edit Whole Paragraph sheet with Original Paragraph untouched alongside Modified Text" width="205" />
      </a>
      <br />
      <sub><strong>3. Edit Whole Paragraph</strong><br />Keep untouched original visible, paste fixed text, reset anytime</sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/share-chapter-ai.jpg">
        <img src="public/screenshots/share-chapter-ai.jpg" alt="BookFlow Share Chapter File sheet sending txt or html chapters directly to ChatGPT, Gemini, Claude, Indus, or Grok" width="205" />
      </a>
      <br />
      <sub><strong>4. Share Chapter to AI</strong><br />Send full <code>.txt</code> or <code>.html</code> chapters (with edits) to ChatGPT, Gemini, Claude &amp; Grok</sub>
    </td>
  </tr>
</table>

<div align="center">
  <img src="public/screenshots/edit-before-after.png" alt="Before and After preview of BookFlow replacing character and place names inside an EPUB before export" width="100%" />
</div>

### How the three flagship features work together

1. **Edit Term (Find & Replace Glossary + EPUB Export)**
   - Add rules for **This Book** or across **All Books (Global)** with **Whole Word** and **Match Case** toggles.
   - Longest-match-first ordering updates prose live on the page and inside search without touching HTML tags, stylesheets, or illustrations.
   - Tap **Export EPUB Copy** to build a standalone modified `.epub` with covers, fonts, CSS, and artwork preserved — your original `.epub` is never overwritten.
2. **Whole-Paragraph Editing (`Edit Para`)**
   - Long-press any awkward translated sentence or paragraph and tap **Edit Para**.
   - View **Original Paragraph (Untouched)** right above your **Modified Text** box, with one-tap **Copy Original**, **Paste**, and **Reset**.
   - Saved paragraph rewrites display immediately inside the reader, appear in chapter search, and are baked directly into exported EPUB copies.
3. **Chapter Sharing to AI Apps (`Share Ch`)**
   - Tap **Share Ch** from the selection menu or top toolbar to export the current chapter (already including your saved edits and glossary rules) as **Plain Text (`.txt`)** or **Chapter HTML (`.html`)**.
   - Open the Android **System Share Sheet** or send the chapter file directly to installed AI apps (**ChatGPT**, **Gemini**, **Claude**, **Indus**, **Grok**), ask for cleaner translation or grammar fixes, and paste back into **Edit Whole Paragraph**.

---

## UI Setting Panels & Options

Click any panel below to inspect full-size screenshots, or open the **[interactive panel explorer](https://ravenmask777.github.io/BookFlow/#gallery)** on the web showcase.

<table>
  <tr>
    <td align="center" width="20%">
      <a href="public/screenshots/visual-options.png">
        <img src="public/screenshots/visual-options.png" alt="BookFlow Visual UI Settings Panel" width="175" />
      </a>
      <br />
      <sub><strong>Visual Tab</strong><br />Paged / Vertical, 6 animations, font size wheel, 11 OFL + custom fonts, spacing &amp; margins</sub>
    </td>
    <td align="center" width="20%">
      <a href="public/screenshots/themes-options.png">
        <img src="public/screenshots/themes-options.png" alt="BookFlow Themes UI Settings Panel" width="175" />
      </a>
      <br />
      <sub><strong>Themes Tab</strong><br />7 built-in presets, HSV color pickers, paper textures, Gallery Photo Picker &amp; 40% default opacity</sub>
    </td>
    <td align="center" width="20%">
      <a href="public/screenshots/status-options.png">
        <img src="public/screenshots/status-options.png" alt="BookFlow Status Bar UI Settings Panel" width="175" />
      </a>
      <br />
      <sub><strong>Status Tab</strong><br />Live preview bar, chapter/page/total/%/battery/clock toggles, top or bottom edge &amp; corner taps</sub>
    </td>
    <td align="center" width="20%">
      <a href="public/screenshots/focus-options.png">
        <img src="public/screenshots/focus-options.png" alt="BookFlow Focus & Eye Care UI Settings Panel" width="175" />
      </a>
      <br />
      <sub><strong>Focus Tab</strong><br />Bionic Reading, Auto-Scroll, highlight styles, system Auto Brightness, Reading Ruler &amp; Bluelight filter</sub>
    </td>
    <td align="center" width="20%">
      <a href="public/screenshots/control-options.png">
        <img src="public/screenshots/control-options.png" alt="BookFlow 9-Zone Control UI Settings Panel" width="175" />
      </a>
      <br />
      <sub><strong>Control Tab</strong><br />Separate Paged vs Vertical 9-zone grids, Swap L/R, left-edge brightness &amp; right-edge font swipes</sub>
    </td>
  </tr>
</table>

<details>
<summary><strong>See reader &amp; library screens + full options breakdown</strong></summary>

<br />

<table>
  <tr>
    <td align="center" width="33%">
      <a href="public/screenshots/reader-view.png">
        <img src="public/screenshots/reader-view.png" alt="BookFlow Distraction-Free Reader View" width="210" />
      </a>
      <br />
      <sub><strong>Distraction-Free Reader</strong><br />Relative font scaling keeps headings proportional</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/library-dark.png">
        <img src="public/screenshots/library-dark.png" alt="BookFlow Offline Library in Dark Mode" width="210" />
      </a>
      <br />
      <sub><strong>Offline Library (Dynamic Violet)</strong><br />Shelf filters, book search &amp; reading calendar</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/library-light.png">
        <img src="public/screenshots/library-light.png" alt="BookFlow Adaptive Daylight UI" width="210" />
      </a>
      <br />
      <sub><strong>Adaptive Daylight UI</strong><br />Customizable Material light &amp; dark UI palettes</sub>
    </td>
  </tr>
</table>

- **Visual**: Switch between Horizontal Paged (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`, `Instant` + duration `150–1200 ms`) and Vertical Scroll (smooth bottom-to-top chapter transitions). Adjust proportional font size wheel (`10–36px`), 11 bundled OFL-1.1 fonts + `.ttf/.otf/.woff/.woff2` imports, weight (`300–800`), alignment, line/paragraph/letter spacing, and 4-edge margins, or tap **EPUB Default** to resync.
- **Themes**: Pick from 7 built-in dark & paper palettes, save custom themes, tune 4 HSV color slots, add paper/linen/parchment/starry textures or a custom image via Android's **Gallery Photo Picker** (40% default opacity + blur), and invert diagrams in dark mode.
- **Status**: Live edge preview bar showing battery %, 12h/24h clock, chapter name, chapter pages `(X/Y)`, total book pages `[X/Total]`, and overall progress `%` — pinned at top or bottom edge with configurable left/right corner tap actions.
- **Focus**: Toggle Bionic Reading, Highlight First Word, continuous Auto-Scroll (`1–10`), default highlight style (`Fill`, `Underline`, `Strike`, `Wavy`), preferred dictionary app, **Auto Brightness** obeying Android's system slider, draggable Reading Ruler overlay, Bluelight filter, Extra Dimmer, and footnote/note popups.
- **Control**: Customize independent 3x3 9-zone tap layouts for Paged and Vertical modes (defaulting to Top-Left Contents centered on your current chapter and Top-Right Bookmarks), one-tap **Swap L/R**, plus left-edge brightness and right-edge font-size swipes.

</details>

---

## How BookFlow Renders Text

BookFlow pairs a **sandboxed Android System WebView (Chromium/Blink)** reading engine with native **Kotlin + Jetpack Compose** controls and Canvas page transitions (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`). Instead of leaving WebView at default settings, BookFlow tunes every stage of the pipeline for crisp glyph clarity and accurate EPUB layout.

| Approach | Rendering Engine | EPUB / CSS Fidelity | Text Sharpness & Font Handling | Trade-offs |
| :--- | :--- | :--- | :--- | :--- |
| **BookFlow** *(this app)* | Hardened offline **Blink/WebView** + **HarfBuzz** shaping + **FreeType** rasterization | Full EPUB2/EPUB3 CSS, tables, embedded fonts, footnotes & live DOM editing | Strips default shadow halos, preserves FreeType hinting/kerning, snaps `translateY` to physical pixels, snaps static font weights & compensates Blink `textZoom` | Depends on the device's Android System WebView version for shaping features |
| **Custom Canvas Readers** *(e.g., Moon+ Reader, FBReader)* | Custom Android `Canvas` / `StaticLayout` text renderer | Fast, but often ignores or simplifies complex EPUB3 CSS, nested tables, and author styling | Direct native pixel control, though ligatures, kerning, and script fallback vary by engine | Strong raw speed, weaker fidelity on modern CSS-styled books |
| **Print-Style C++ / Lua Engines** *(e.g., KOReader / MuPDF / CREngine)* | Dedicated C++ layout & typesetter engine | Strong reflowable & PDF/e-ink support; lighter support for modern web-era EPUB3 CSS | Excellent print-style hyphenation, justification, and e-ink contrast tuning | Steeper learning curve and non-native UI feel on phones |
| **Basic WebView Readers** | Uncustomized `loadDataWithBaseURL` WebView | Full HTML/CSS support | Often hit blurry `text-shadow`, synthetic faux-bolding, `textZoom` double-scaling, FOUT flashes, or broken `<sup/>`/`<small/>` HTML5 leaks | Easy to build, but inconsistent sharpness and sizing across EPUBs |

### What BookFlow tunes under the hood
- **Crisp Native Hinting & No Shadow Halos**: Applies `text-rendering: auto`, `font-kerning: normal`, and `font-optical-sizing: auto` while forcing `text-shadow: none !important` by default so FreeType renders clean, evenly weighted strokes without blur halos.
- **Physical-Pixel Alignment**: Snaps vertical controlled-page `translateY` offsets to `window.devicePixelRatio` physical pixel boundaries and preserves fractional column strides to prevent subpixel softening and cumulative drift on high-DPI Android displays.
- **True Font Weights & Zero-Flash Offline Loading**: Snaps bundled static fonts (`Roboto`, `Atkinson Hyperlegible`, `OpenDyslexic`) to real weights to prevent fuzzy synthetic emboldening, parses SFNT/WOFF and CamelCase weight/italic metadata on custom `.ttf`/`.otf`/`.woff`/`.woff2` imports, and loads fonts locally with `font-display: block`.
- **Accurate `1px = 1dp` Scale Parity**: Syncs WebView `textZoom` with Android's system font scale and applies a ratio fallback whenever Blink ignores `textZoom`, preventing unexpected shrinking or double-scaling.
- **Malformed XHTML & Footnote Protection**: Expands self-closing non-void XHTML tags (`<sup/>`, `<small/>`, `<span/>`, `<div/>`, `<a/>`, `<p/>`) before HTML5 parsing and unwraps leaked formatting runs so paragraphs never shrink after footnote markers — while footnote references open as an **anchored sticky-note speech bubble** attached directly to the tapped link.
- **Proportional Scaling & Live Non-Destructive Edits**: Keeps headings, body prose, and footnotes scaled proportionally (or overrides line spacing and paragraph gaps cleanly), and applies **Edit Term** and **Whole-Paragraph Editing** directly on the live DOM inside a strict zero-network CSP sandbox.

---

## Private by design

No `INTERNET` permission. No accounts, analytics, or trackers. Your books, reading calendar, highlights, study notes, edited paragraphs, and glossary rules stay strictly on your device — with portable local `.json` backups whenever you want them.

---

## Download & Upgrade from v1.6.0

*Free and open source (Apache 2.0) · Android 8.0+*

- **Latest Release**: **[BookFlow v2.0.24 on GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** (`BookFlow-v2.0.24-universal.apk`)
- **Package ID**: `app.bookflow.reader` · **Version Code**: `20024`

### Fresh Install
1. Download **`BookFlow-v2.0.24-universal.apk`** from **[Releases](https://github.com/RavenMask777/BookFlow/releases)**.
2. Allow **Install unknown apps** when Android prompts, then open BookFlow and import any `.epub` file.

### Updating from BookFlow v1.6.0
- **Install `BookFlow-v2.0.24-universal.apk` directly over v1.6.0 — do NOT uninstall first.**
- Because `v2.0.24` uses the same package ID (`app.bookflow.reader`) and permanent release signing key, it upgrades in-place and imports your existing library, progress, bookmarks, annotations, and glossary rules automatically. *(Optional: export a `.json` backup inside v1.6.0 first.)*

---

## Licenses & Disclaimer

| Document | Scope |
| :--- | :--- |
| **[`LICENSE`](LICENSE)** | **Apache License 2.0** — BookFlow Android app, EPUB parser/exporter, and GitHub Pages site |
| **[`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md)** | **SIL OFL-1.1** attributions for all 11 bundled reading fonts plus Android/Jetpack/Web dependencies |
| **[`DISCLAIMER.md`](DISCLAIMER.md)** | Offline zero-network guarantee, non-destructive EPUB exports, AS-IS warranty, and Android sideload notice |

> **Note on Google Play Protect**: Open-source licenses provide legal transparency, **but they do not disable Google Play Protect scanning** on APKs sideloaded outside Google Play. Because BookFlow uses zero network permissions and one consistent signing key, approved updates install cleanly in-place.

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
├── android/                  # Native Kotlin + Jetpack Compose app (v2.0.25)
├── src/                      # GitHub Pages showcase & release portal
├── docs/                     # Device test guide & architecture docs
├── LICENSE                   # Apache-2.0 License
├── THIRD_PARTY_LICENSES.md   # Bundled OFL-1.1 fonts & dependency notices
├── DISCLAIMER.md             # Privacy, EPUB export & sideload disclaimer
└── CHANGELOG.md              # Full version history
```

> **Note:** BookFlow v1.0.0–v1.6.0 (`old-bookflow/`) is archived at git tag [`v1-legacy`](https://github.com/RavenMask777/BookFlow/tree/v1-legacy/old-bookflow).
