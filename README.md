<div align="center">

<img src="public/pwa-512x512.png" width="112" alt="BookFlow minimalist origami boat line-art icon" />

# BookFlow

**Read it. Fix it. Keep it.**

BookFlow is a **zero-network, offline-first EPUB / TXT / FB2 reader for Android** built for readers who want full control over both **the prose** and **the page**. Edit recurring names or typos live with **Edit Term**, rewrite clunky translations with **Whole-Paragraph Editing**, catch drifting proper names with the **Consistency Analyzer**, share **Glossary Packs**, send chapters to external AI apps with **Share Chapter to AI**, listen with **Offline Read Aloud (TTS)**, and **export a clean edited EPUB copy** while your original file stays untouched.

[![Version](https://img.shields.io/badge/version-v2.22.0-8b5cf6?style=flat-square)](#download-stable-vs-pre-release)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later-14b8a6?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(SDK%2026+)-6366f1?style=flat-square)](#download-stable-vs-pre-release)
[![Privacy](https://img.shields.io/badge/privacy-Zero%20Network%20Permissions-334155?style=flat-square)](#private-by-design)
[![Channel](https://img.shields.io/badge/releases-Stable%20%2B%20Pre--releases-0ea5e9?style=flat-square)](docs/RELEASING.md)

[Live Site & Interactive Demo](https://ravenmask777.github.io/BookFlow/) · [Why BookFlow?](#why-bookflow) · [Editing & AI Workflow](#flagship-editing--ai-workflow) · [Feature Highlights](#feature-highlights) · [UI Setting Panels](#ui-setting-panels--options) · [Download APK](#download-stable-vs-pre-release) · [Releasing](docs/RELEASING.md)

</div>

---

## Why BookFlow?

Most mobile EPUB readers treat books as read-only files and add cloud accounts, analytics, or network permissions. BookFlow combines full EPUB fidelity with non-destructive on-device editing and strict offline privacy.

| Capability | **BookFlow** | Typical Android EPUB Readers |
| :--- | :--- | :--- |
| **Live In-Book EPUB Editing** | Edit terms & whole paragraphs directly over the page with untouched originals & one-tap undo/reset | Rarely supported (read-only) |
| **Book-Wide Find & Replace** | Whitespace-preserving queries, Keep Case, Delete mode, live Before/After preview & batch Undo | Unavailable or desktop-only |
| **Non-Destructive EPUB Export** | Round-trip standalone `.epub` copy preserving styles, fonts, covers, NCX/NAV & artwork | Requires unpacking ZIP on PC |
| **Consistency Analyzer** | Unicode-aware proper-name drift detector across long webnovels with one-tap fix preview | Not built in |
| **Portable Glossary Packs** | Import/export JSON, CSV & TSV glossary packs with search, filters & conflict merge | Not built in |
| **Offline AI Share Workflow** | Exports `.txt` / `.html` chapter (with edits) to installed AI apps — zero built-in API keys or network calls | Either absent or cloud-tied |
| **Network Permissions** | **Zero** (`INTERNET` omitted from manifest, strict nonce CSP sandbox) | Often include sync, ads, or trackers |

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
      <a href="public/screenshots/webp/term-edits-810.webp">
        <img src="public/screenshots/webp/term-edits-810.webp" alt="BookFlow v2.22.0 Term and Paragraph Edits sheet with Consistency, Find and Replace, Health, Import JSON/CSV/TSV and Export EPUB Copy" width="205" />
      </a>
      <br />
      <sub><strong>2. Edit Term &amp; Export</strong><br /><code>Consistency</code>, <code>Find &amp; Replace</code>, <code>Health</code>, <code>Import</code> packs &amp; <code>Export EPUB Copy</code></sub>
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

### Webnovel & EPUB Power Tools

Real-device `v2.22.0` captures on 338- to 1,464-chapter EPUBs — zero cloud APIs, zero PC tools required.

<table>
  <tr>
    <td align="center" width="25%">
      <a href="public/screenshots/webp/consistency-analyzer-810.webp">
        <img src="public/screenshots/webp/consistency-analyzer-810.webp" alt="BookFlow Consistency Analyzer catching 35 likely and 41 possible proper-name spelling drifts across a novel" width="205" />
      </a>
      <br />
      <sub><strong>Consistency Analyzer</strong><br />Catches <code>Sang → Sung</code>, <code>Larkrak → Lakrak</code> &amp; <code>Orazan → Orazen</code> with one-tap <code>Fix</code></sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/webp/find-replace-health-810.webp">
        <img src="public/screenshots/webp/find-replace-health-810.webp" alt="BookFlow Find and Replace dialog stacked above EPUB Book Health Report showing oversized images and missing TOC entries" width="205" />
      </a>
      <br />
      <sub><strong>Find &amp; Replace + Health</strong><br /><code>Keep Case</code> / <code>Delete</code> mode &amp; EPUB health checks across 1,464 chapters</sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/webp/font-roles-810.webp">
        <img src="public/screenshots/webp/font-roles-810.webp" alt="BookFlow Fonts in this book per-book font role mapper overriding body text and chapter heading fonts independently" width="205" />
      </a>
      <br />
      <sub><strong>Per-Book Font Roles</strong><br />Remap story text, headings &amp; chapter numbers while keeping the book's layout</sub>
    </td>
    <td align="center" width="25%">
      <a href="public/screenshots/webp/illustration-gallery-810.webp">
        <img src="public/screenshots/webp/illustration-gallery-810.webp" alt="BookFlow EPUB Illustration Gallery showing 171 extracted visual assets with Export All and Go to chapter links" width="205" />
      </a>
      <br />
      <sub><strong>Illustration Gallery</strong><br />Browse 171 extracted visual assets with <code>Export All</code> &amp; <code>Go to chapter</code></sub>
    </td>
  </tr>
</table>

---

## Feature Highlights

### Reading Experience
- **Dual Modes & 5 Distinct Animations:** Switch between **Vertical Scroll** (subtle bottom-to-top chapter transitions) and **Horizontal Paged** with **`Curl`** (shaded OLED/dark paper flap + mirrored page slice), **`Slide`** (side-by-side push), **`Cover`** (incoming card over dimmed outgoing page), **`Shift`** (depth parallax), **`Fade`**, or **`Instant`** — adjustable duration (`150–1200 ms`) with interactive finger drag-to-turn.
- **Typography & Bundled Fonts:** **11 bundled OFL-1.1 WOFF2 fonts** (`50` files) plus custom `.ttf/.otf/.woff/.woff2` imports, **Per-Book Typography Profiles** (`fileSha256`), Font Weight (`300–800`), proportional size wheel (`10–36 px`), **Condense** (`75%–125%`), Word & Letter Spacing, **Hanging Punctuation**, **Drop Caps** (`Original / Clamp / Off`), **Hyphenation**, decoupled **Ligatures**, anti-aliasing/smoothing, Italic/Underline/Shadow controls, 4-edge margins, two-column tablet layout, and publisher EPUB CSS sync.
- **Themes & OLED Comfort:** 7 built-in dark & daylight presets, custom themes with 4 HSV color slots, paper/linen/parchment/starry OLED textures or Android **Gallery Photo Picker** backgrounds (up to `20 MB`, `40%` default opacity, daylight `10–20%` cap, blur), **Bluelight Warm Filter**, **Screen Extra Dimmer**, customizable bottom **Mini Status Bar** with live preview, **Bionic Reading**, **Auto-Scroll** (`1–10`), **Auto Brightness**, and draggable **Reading Ruler**.
- **Image Gallery & Footnote Popups:** Long-press illustrations for `Save`, `Copy Caption`, or in-book **Gallery** view. Footnote references open cleanly as an anchored, non-jumping sticky-note speech bubble right next to the tapped link.

### Editing & Webnovel Power Tools
- **Edit Term (Persistent Glossary):** Book-scoped or Global rules with **Whole Word**, **Match Case**, and longest-match-first replacement — updates reading view and search live without touching HTML tags, CSS, or artwork.
- **Whole-Paragraph Editing (`Edit Para`):** Side-by-side **Original Paragraph (Untouched)** and **Modified Text** box with Copy Original, Paste, Reset, and offline `TextServicesManager` spell suggestions.
- **Book-Wide Find & Replace:** Preserves leading/trailing and whitespace-only queries (`"  "` → `" "`, `" ."` → `"."`), **Keep Case**, **Delete** mode, checkbox selection, live **Before/After** preview, and lossless inline **Batch Undo**.
- **Consistency Analyzer:** Unicode-aware proper-name drift detector (per-initial-letter bucketing up to `1,200` candidates) catching spelling variants (*Kaelen / Kaelin / Kaelan*) across long webnovels with one-tap book-scoped fix preview.
- **Glossary Packs:** Export and import **RFC-8259 JSON** or **RFC-4180 CSV/TSV** glossary packs (`2 MB` / `5,000` rules max) across books and devices with search, scope/status filters, batch enable/disable, and `Skip duplicates` / `Update existing` merge strategies.
- **AI Share Workflow (`Share Ch`):** Package the current chapter — already including your saved term and paragraph edits — as **`.txt`** or **`.html`** and hand it off via Android Share Sheet or direct launchers (**ChatGPT**, **Gemini**, **Claude**, **Indus**, **Grok**) with zero built-in API keys or background networking.
- **Round-Trip EPUB Export & Book Health:** Review the pre-export change report, long-press any edited word/paragraph to inspect **Provenance** (original vs. shown), export a standalone `.epub` copy preserving styles/NCX/NAV/covers, and run the **Book Health Report** to spot oversized images, missing nav entries, broken TOC links, or missing `@font-face` files.

### Notes, Search, TTS & Stats
- **In-Book Full Search:** Fast pure-Kotlin search across **This Chapter** or **Whole Book** (up to `200` chapters) with Unicode whole-word & Match Case toggles, highlighted context snippets, `<` / `>` occurrence stepping, recent-search history, and Dictionary **"Search in Book"** handoff.
- **Notes, Highlights & TOC Tools:** 5 highlight colors, 4 styles (`Fill`, `Underline`, `Strike`, `Wavy`), quote/note search & filter chips, **Export Reading Notes** as **Markdown (`.md`)**, **Plain Text (`.txt`)**, or **HTML (`.html`)**, plus a collapsible chapter filter in the Contents drawer.
- **Offline Read Aloud (TTS):** Strictly local in-process Android `TextToSpeech` (offline voices only) — play/pause/stop, prev/next paragraph, multi-chapter auto-advance, speed (`0.5x–2.0x`), pitch (`0.7x–1.5x`), sleep timer (`15/30/45/60 min` / `End of chapter`), audio focus, and automatic pause on headphone/Bluetooth disconnect.
- **Reading Calendar & Stats:** Offline reading history, session streaks, annual summary, and cover-based monthly calendar.

### Privacy & Formats
- **Zero-Network Guarantee:** No `INTERNET`, analytics, ads, or accounts. Strict nonce CSP inside the sandboxed WebView.
- **Multi-Format Offline Import:** **EPUB** (up to `100 MB`) plus **TXT / TEXT / FB2** on-device conversion to valid EPUB 3.3 (up to `32 MB`, with FB2 `<binary>` image extraction & automatic WebP downscaling).
- **Local Backups & `.bak` Recovery:** Portable `.json` library/notes/edits/glossary/prefs backups (up to `25 MB`) with atomic `.bak`-backed storage and replayable diagnostics.

---

## UI Setting Panels & Options

Refreshed real-device `v2.22.0` captures — click any panel to view full size, or open the **[interactive panel explorer](https://ravenmask777.github.io/BookFlow/#gallery)** on the web showcase.

<table>
  <tr>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/visual-options-540.webp">
        <img src="public/screenshots/webp/visual-options-540.webp" alt="BookFlow Visual UI Settings Panel" width="215" />
      </a>
      <br />
      <sub><strong>Visual Tab</strong><br />Paged / Vertical, per-book profiles, EPUB CSS sync &amp; font-role mapper</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/themes-options-540.webp">
        <img src="public/screenshots/webp/themes-options-540.webp" alt="BookFlow Themes UI Settings Panel" width="215" />
      </a>
      <br />
      <sub><strong>Themes Tab</strong><br />7 built-in presets, custom themes, HSV pickers &amp; textures</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/status-options-540.webp">
        <img src="public/screenshots/webp/status-options-540.webp" alt="BookFlow Status Bar UI Settings Panel" width="215" />
      </a>
      <br />
      <sub><strong>Status Tab</strong><br />Live preview mini bar, progress, battery, clock &amp; corner taps</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/focus-options-540.webp">
        <img src="public/screenshots/webp/focus-options-540.webp" alt="BookFlow Focus & Offline TTS Settings Panel" width="215" />
      </a>
      <br />
      <sub><strong>Focus Tab (Offline TTS)</strong><br />Local voices, speed, pitch, sleep timer, Bionic Reading &amp; eye care</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/control-options-540.webp">
        <img src="public/screenshots/webp/control-options-540.webp" alt="BookFlow Gestures, Edge Swipes and Hardware Keys Panel" width="215" />
      </a>
      <br />
      <sub><strong>Gestures Tab</strong><br />Edge swipes, volume-key turns, pinch-to-zoom, haptics &amp; 9-zone taps</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/app-theme-studio-540.webp">
        <img src="public/screenshots/webp/app-theme-studio-540.webp" alt="BookFlow App Theme and UI Colors Studio" width="215" />
      </a>
      <br />
      <sub><strong>App Theme Studio</strong><br />Material You, Tonal M3, Crisp Compact &amp; 8 color palettes</sub>
    </td>
  </tr>
</table>

### Reader, Animations, Library & Calendar

<table>
  <tr>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/oled-page-curl-810.webp">
        <img src="public/screenshots/webp/oled-page-curl-810.webp" alt="BookFlow OLED Starry Night realistic mid-curl page turn with shaded dark paper flap" width="210" />
      </a>
      <br />
      <sub><strong>OLED Starry Night Curl</strong><br />Shaded translucent flap &amp; mirrored page slice mid-turn</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/reader-themes-duo-960.webp">
        <img src="public/screenshots/webp/reader-themes-duo-960.webp" alt="Side-by-side comparison of BookFlow Starry Night and Warm Parchment reading themes with highlights" width="240" />
      </a>
      <br />
      <sub><strong>Starry Night &amp; Warm Parchment</strong><br />Same chapter with 4 highlight colors, footnote marker &amp; system box</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/library-dark-810.webp">
        <img src="public/screenshots/webp/library-dark-810.webp" alt="BookFlow v2.22.0 Offline Library Grid in Dynamic Violet dark mode" width="210" />
      </a>
      <br />
      <sub><strong>Offline Library (Dynamic Violet)</strong><br />Search, shelf filters, sort pills &amp; one-tap resume</sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/reading-calendar-810.webp">
        <img src="public/screenshots/webp/reading-calendar-810.webp" alt="BookFlow Reading Stats and Calendar with December 2026 book covers and daily breakdown" width="210" />
      </a>
      <br />
      <sub><strong>Reading Stats &amp; Calendar</strong><br />Cover-based monthly calendar &amp; daily breakdown (local only)</sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/webp/notes-and-toc-960.webp">
        <img src="public/screenshots/webp/notes-and-toc-960.webp" alt="BookFlow 1464-chapter Contents drawer alongside Notes and Highlights drawer with Copy MD and Export Notes" width="240" />
      </a>
      <br />
      <sub><strong>Contents &amp; Notes Export</strong><br />1,464-chapter TOC + searchable notes with <code>Copy MD</code> &amp; <code>Export Notes</code></sub>
    </td>
    <td align="center" width="33%">
      <a href="public/screenshots/library-light.png">
        <img src="public/screenshots/library-light.png" alt="BookFlow Adaptive Daylight UI" width="210" />
      </a>
      <br />
      <sub><strong>Adaptive Daylight UI</strong><br />Clean Material light &amp; dark palettes across bookshelf and sheets</sub>
    </td>
  </tr>
</table>

---

## How BookFlow Renders Text

BookFlow pairs a **sandboxed Android System WebView (Chromium/Blink)** reading engine with native **Kotlin + Jetpack Compose** UI and zero-relayout RenderNode/Canvas transitions (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`).

| Approach | Rendering Engine | EPUB / CSS Fidelity | Text Sharpness & Font Handling | Trade-offs |
| :--- | :--- | :--- | :--- | :--- |
| **BookFlow** *(this app)* | Hardened offline **Blink/WebView** + **HarfBuzz** + **FreeType** | Full EPUB2/EPUB3 CSS, tables, embedded fonts, footnotes & live DOM editing | Removes shadow halos, snaps `translateY` to physical pixels, snaps static font weights & compensates Blink `textZoom` | Depends on device Android System WebView version |
| **Custom Canvas Readers** | Custom Android `Canvas` / `StaticLayout` | Fast, often simplifies complex EPUB3 CSS & nested tables | Direct native pixel control; shaping/ligatures vary | Weaker fidelity on CSS-heavy EPUBs |
| **C++ / Lua Typesetters** | Dedicated C++ layout engine | Strong reflowable & PDF/e-ink support | Excellent print-style hyphenation & e-ink contrast | Non-native phone UI, steeper learning curve |
| **Basic WebView Readers** | Uncustomized `loadDataWithBaseURL` | Full HTML/CSS support | Often blurry shadows, faux-bolding, `textZoom` bugs & `<sup/>` leaks | Inconsistent sizing/sharpness across books |

---

## Private by design

No `INTERNET` permission. No accounts, analytics, or trackers. Your books, reading calendar, highlights, study notes, edited paragraphs, and glossary rules stay strictly on your device — with portable local `.json` backups and atomic `.bak` recovery.

---

## Download (Stable vs Pre-release)

*Free and open source (`GPL-3.0-or-later`; `<= v2.19.0` remains `Apache-2.0`) · Android 8.0+*

### Recommended: Latest Stable Release
- **Latest Stable**: **[BookFlow v2.22.0 on GitHub Releases](https://github.com/RavenMask777/BookFlow/releases)** (`BookFlow-v2.22.0-universal.apk`)
- **Package ID**: `app.bookflow.reader` · **Version Code**: `22200` · **Target SDK**: `36` (Android 16)
- **Upgrade in-place**: Install `BookFlow-v2.22.0-universal.apk` **directly over v1.6.0 or any v2.x release — do NOT uninstall first.** Same package ID and permanent release signing key preserve your library, progress, profiles, notes, and glossary rules automatically.

### For Testers: Pre-releases & Daily Debug CI Builds
BookFlow uses a **`main`-only tag-based pre-release pipeline** (see [`docs/RELEASING.md`](docs/RELEASING.md)):
1. **Side-by-side daily builds (`main` CI):** Download **`BookFlow-debug-ci-apk`** from passing [`Android CI & Runtime Tests`](https://github.com/RavenMask777/BookFlow/actions/workflows/android-ci.yml) runs. Uses `app.bookflow.reader.debug` so it installs safely **alongside** your stable app.
2. **Signed Pre-releases (`-alpha.N`, `-beta.N`, `-rc.N`):** Tagged directly on `main` and published on GitHub Releases with the **Pre-release** badge (never marked *Latest* and never changing the live website).

> **Pre-release downgrade warning:** Signed pre-release APKs share the real `app.bookflow.reader` package ID. Android forbids downgrading back to stable without uninstalling (which clears local app data). Export a `.json` backup before testing a pre-release, or use the side-by-side `BookFlow-debug-ci-apk` build instead.

---

## Licenses & Disclaimer

| Document | Scope |
| :--- | :--- |
| **[`LICENSE`](LICENSE)** | **GNU GPL v3.0 or later (`GPL-3.0-or-later`)** — BookFlow `v2.20.0+` Android app, EPUB parser/exporter, and GitHub Pages site (`<= v2.19.0` remains irrevocably `Apache-2.0`) |
| **[`NOTICE`](NOTICE)** | License transition record (`Apache-2.0` → `GPL-3.0-or-later` effective `v2.20.0`) and attribution notices |
| **[`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md)** | **SIL OFL-1.1** attributions for all 11 bundled reading fonts plus Android/Jetpack/Web dependencies |
| **[`DISCLAIMER.md`](DISCLAIMER.md)** | Offline zero-network guarantee, non-destructive EPUB exports, AS-IS warranty, and Android sideload notice |

> **Note on Google Play Protect**: Open-source licenses provide legal transparency, **but they do not disable Google Play Protect scanning** on APKs sideloaded outside Google Play. Because BookFlow uses zero network permissions and one consistent signing key, approved updates install cleanly in-place.

---

## Build Locally & Repository Layout

```bash
bun install                               # Install web & reader runtime dependencies
bun run runtime:test                      # Test the TypeScript reader runtime
bun run runtime:build                     # Bundle reader_runtime.js into Android assets
node scripts/check-version-sync.mjs       # Verify version sync across all 8 sources
node scripts/check-android-security.mjs   # Verify zero-network manifest & CSP rules
gradle -p android testDebugUnitTest       # Run Kotlin unit, EPUB parser & export tests
gradle -p android assembleDebug           # Build side-by-side debug APK
bun run dev                               # Preview the GitHub Pages site at http://localhost:3000
```

```text
├── android/                  # Native Kotlin + Jetpack Compose app (v2.22.0)
├── src/                      # GitHub Pages showcase & release portal (stable main only)
├── docs/                     # Releasing guide, roadmap, architecture & test docs
├── scripts/                  # Version sync, bridge contract & security gates
├── LICENSE                   # GPL-3.0-or-later License (v2.20.0+)
├── NOTICE                    # Apache-2.0 (<= v2.19.0) & 3P transition notice
├── THIRD_PARTY_LICENSES.md   # Bundled OFL-1.1 fonts & dependency notices
├── DISCLAIMER.md             # Privacy, EPUB export & sideload disclaimer
└── CHANGELOG.md              # Full version history
```

> **Note:** BookFlow v1.0.0–v1.6.0 (`old-bookflow/`) is archived at git tag [`v1-legacy`](https://github.com/RavenMask777/BookFlow/tree/v1-legacy/old-bookflow).
