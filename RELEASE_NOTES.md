# BookFlow v2.0.6 — Reliable Footnote Backlinks & Anchored Notes (Public Release)

**BookFlow v2.0.6** (`versionCode 20006`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** reader succeeding `v1.6.0` and `v2.0.5` (**`BookFlow-v2.0.6-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.6-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20006`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.6

### Footnote Backlink Navigation Fix
- **Working Return (`↩`) Arrows**: Footnote backlinks now jump directly back to the exact reference line across Paged, Controlled Layout, and Vertical modes (including `#fnref` links, `<a name="...">` anchors, URL-encoded paths, and broken-ID fallback to the last tapped reference).
- **Larger Invisible Tap Targets**: Expanded invisible hit areas around tiny backlink arrow glyphs without changing layout or spacing.
- **Anchored Notes & Uniform Sizing**: Carries forward the post-footnote font-size leak fix and anchored sticky-note speech-bubble popup from `v2.0.4`/`v2.0.5`.

### Highlights Carried Forward from v2.0.3
- **Crisper Native Glyph Rasterization & Physical-Pixel Alignment**: FreeType-friendly typography styling, compound custom font weight/italic resolution, and pixel-snapped page transforms.
- **Whole-Paragraph Editing & AI Chapter Sharing**: Long-press **Edit Para** side-by-side rewriting and **Share Ch** `.txt`/`.html` export to installed AI apps.
- **Adaptive Built-In Textures & Gallery Picker**: Cached light/dark reading textures and native Photo Picker backgrounds with immediate WebView transparency updates.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
