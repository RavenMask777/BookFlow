# BookFlow v2.0.9 — Open EPUBs Directly from File Managers (Public Release)

**BookFlow v2.0.9** (`versionCode 20009`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** reader succeeding `v1.6.0` and `v2.0.8` (**`BookFlow-v2.0.9-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.9-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20009`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.9

### Open EPUBs from Outside BookFlow
- **Appears in "Open with" & Share Menus**: Registered Android `ACTION_VIEW` filters for explicit EPUB MIME types (`application/epub+zip`, `application/epub`, `application/x-epub`), `.epub`/`.EPUB` files reported with generic MIME types (`octet-stream`, `zip`, `*/*`), and extension-only URIs—plus `ACTION_SEND` support so you can share EPUBs directly into BookFlow from file managers, downloads, and messaging apps.
- **Direct Import & Open (`singleTop`)**: Tapping an EPUB from outside imports a local offline copy into BookFlow's library and opens it immediately (both on cold launch and when BookFlow is already running) without spawning duplicate windows or re-importing when reopened from Recents.

### Highlights Carried Forward from v2.0.7
- **Targeted Performance, Memory & Battery Optimizations**: Debug/benchmark-only frame metrics, debounced preference disk writes, `RGB_565` opaque page-turn snapshots, streaming non-prose EPUB export, isolated status-bar clock, and faster showcase caching.
- **Reliable Footnote Backlinks & Anchored Notes**: Working `↩` return arrows with expanded invisible tap targets, post-footnote font-size leak fix, and anchored sticky-note speech-bubble popup.
- **Crisper Native Glyph Rasterization & Physical-Pixel Alignment**: FreeType-friendly typography styling, compound custom font weight/italic resolution, and pixel-snapped page transforms.
- **Whole-Paragraph Editing & AI Chapter Sharing**: Long-press **Edit Para** side-by-side rewriting and **Share Ch** `.txt`/`.html` export to installed AI apps.
- **Adaptive Built-In Textures & Gallery Picker**: Cached light/dark reading textures and native Photo Picker backgrounds with immediate WebView transparency updates.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
