# BookFlow v2.0.5 — Anchored Footnote Notes & Uniform Prose Sizing (Public Release)

**BookFlow v2.0.5** (`versionCode 20005`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** reader succeeding `v1.6.0` and `v2.0.3` (**`BookFlow-v2.0.5-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.5-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20005`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.5

### Footnote Rendering & Anchored Note Popups
- **Uniform Text Size After Footnotes**: Fixed an XHTML self-closing tag parsing bug (`<sup/>`, `<small/>`, `<span/>`) that caused HTML5 active-formatting reconstruction to shrink every paragraph following a footnote reference link.
- **Anchored Speech-Bubble Footnotes**: Tapping a footnote reference now attaches a compact warm sticky-note speech bubble directly above or below the tapped link with a triangular pointer, **OPEN** jump-to-source link, and tap-outside dismissal instead of a separate centered modal dialog.

### Highlights Carried Forward from v2.0.3
- **Crisper Native Glyph Rasterization & Physical-Pixel Alignment**: FreeType-friendly typography styling, compound custom font weight/italic resolution, and pixel-snapped page transforms.
- **Whole-Paragraph Editing & AI Chapter Sharing**: Long-press **Edit Para** side-by-side rewriting and **Share Ch** `.txt`/`.html` export to installed AI apps.
- **Adaptive Built-In Textures & Gallery Picker**: Cached light/dark reading textures and native Photo Picker backgrounds with immediate WebView transparency updates.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
