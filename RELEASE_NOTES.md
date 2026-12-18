# BookFlow v2.0.7 — Targeted Performance, Memory & Battery Optimizations (Public Release)

**BookFlow v2.0.7** (`versionCode 20007`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** reader succeeding `v1.6.0` and `v2.0.6` (**`BookFlow-v2.0.7-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.7-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20007`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.7

### Targeted Performance, Memory & Battery Optimizations
- **Lower Battery & Main-Thread Overhead**: Frame metrics instrumentation now runs only in debug builds or during the in-app benchmark instead of continuously in release builds, and slider preference writes are debounced (flushing immediately on pause) to avoid redundant disk writes.
- **Lower Peak Memory**: Opaque page-transition snapshots use `RGB_565` (halving snapshot bitmap memory safely), non-prose EPUB entries stream directly during export without buffering full images/fonts, `BookFlowBitmapCache.trimMemory` thresholds are fixed highest-first, and WebView HTTP cache is preserved across minor memory signals.
- **Snappier Reader & Runtime**: The status-bar clock is isolated so minute ticks only recompose one text label, regexes in the glossary matcher and font-metadata inspector are hoisted, dictionary word counting is zero-allocation, and WebView Safe Browsing is disabled (no `INTERNET` permission).
- **Faster Showcase Site & Gradle Builds**: The web showcase caches screenshots on first view instead of precaching 2.24 MB upfront, applies the saved theme before first paint without full-page transition repaints, builds share payloads only on the Share tab, and Gradle parallel execution + build caching are enabled.

### Highlights Carried Forward from v2.0.6
- **Reliable Footnote Backlinks & Anchored Notes**: Working `↩` return arrows with expanded invisible tap targets, post-footnote font-size leak fix, and anchored sticky-note speech-bubble popup.
- **Crisper Native Glyph Rasterization & Physical-Pixel Alignment**: FreeType-friendly typography styling, compound custom font weight/italic resolution, and pixel-snapped page transforms.
- **Whole-Paragraph Editing & AI Chapter Sharing**: Long-press **Edit Para** side-by-side rewriting and **Share Ch** `.txt`/`.html` export to installed AI apps.
- **Adaptive Built-In Textures & Gallery Picker**: Cached light/dark reading textures and native Photo Picker backgrounds with immediate WebView transparency updates.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
