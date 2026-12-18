# BookFlow v2.0.3 — Crisp Text Rendering & Glyph Clarity (Public Release)

**BookFlow v2.0.3** (`versionCode 20003`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** reader succeeding `v1.6.0` and `v2.0.2` (**`BookFlow-v2.0.3-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.3-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20003`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.3

### Text Rendering Sharpness & Glyph Clarity
- **Crisper Native Glyph Rasterization**: Eliminated subtle halo/blur effects on chapter prose and configured WebView typography rules (`font-kerning: normal`, `font-optical-sizing: auto`) so Android's FreeType rasterizer produces clean, evenly weighted strokes at normal reading sizes.
- **Physical-Pixel Alignment & Static Font Snapping**: Snapped controlled page-turn transforms to exact physical device pixels and resolved exact font weights and compound CamelCase italic/weight filenames (`MediumItalic`, `SemiBold`, etc.) for imported custom fonts with `font-display: block` loading.

### Highlights Carried Forward from v2.0.2
- **Uniform Initial Typography & Proportional Font Scaling**: Relative heading/footnote scaling and clean line-spacing/paragraph-gap overrides across original and exported EPUBs.
- **Whole-Paragraph Editing & AI Chapter Sharing**: Long-press **Edit Para** side-by-side rewriting and **Share Ch** `.txt`/`.html` export to installed AI apps.
- **Adaptive Built-In Textures & Gallery Picker**: Cached light/dark reading textures and native Photo Picker backgrounds with immediate WebView transparency updates.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
