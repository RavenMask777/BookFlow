# BookFlow v2.0.0 — Native Kotlin & Jetpack Compose Rewrite (Public Release)

**BookFlow v2.0.0** (`versionCode 20000`, package `app.bookflow.reader`) is the next major update succeeding `v1.6.0`, migrating BookFlow from a Capacitor web wrapper to a 100% native **Kotlin + Jetpack Compose** Android application with a hardened offline WebView EPUB sandbox (**`BookFlow-v2.0.0-universal.apk`**).

> **Upgrading from v1.6.0:** Install **`BookFlow-v2.0.0-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20000 > 10600`), and the same permanent release signing certificate. On first launch, BookFlow automatically runs a read-only IndexedDB migrator to move your books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences into v2.0.0 safely.

---

## What's New in v2.0.0

### Native Kotlin & Jetpack Compose Architecture
- **100% Native Android UI & Storage (`android/`)**: Rebuilt Bookshelf, Reader Chrome, Typography Settings Studio, Selection Toolbar, Reading Calendar, App Theme Picker, and JSON Backup/Restore in native Kotlin + Material 3 Jetpack Compose backed by thread-safe atomic file persistence (`LibraryRepository`).
- **Streaming EPUB Engine (`:core:epub`)**: Streams large EPUB 2/3 archives directly from disk without loading entire ZIP archives into JS heap, with path-traversal protection (`ArchivePathGuard`), font deobfuscation (`FontDeobfuscator`), and fast precompiled chapter search & modified EPUB export (`EpubTermExportEngine`).
- **Virtual-Origin WebView Sandbox (`:reader:webview` + `:reader:runtime-js`)**: Serves chapters locally from `https://reader.bookflow.invalid/` under a strict nonce-verified CSP with zero network permissions (`INTERNET` absent from `AndroidManifest.xml`).

### Performance, Responsiveness & Memory Engineering
- **Bounded LRU Bitmap & Cover Cache (`BookFlowBitmapCache`)**: Subsampled cover and gallery decoding (`RGB_565` for opaque JPEG art, dynamic 4–24 MiB budget) wired to Android `onTrimMemory`.
- **Single-Pass Runtime DOM & Style Diffing**: Memoizes Base64 custom font CSS, skips unchanged style/glossary/annotation pushes, compiles cursor-cached glossary matchers, and renders page-turn transitions (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`) in pure Canvas/View coordinators without layout reallocations.
- **R8 Shrinking & Resource Optimization**: Release APKs ship with R8 code shrinking (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`).

### Typography, EPUB CSS Alignment & Reading Bar Polish
- **Accurate EPUB CSS Inspection & Smooth Anti-Aliasing**: Aligns visual option toggles (font size, weight, shadow, italic, underline, smooth anti-aliasing) with each chapter's detected publisher CSS and supports 11 bundled OFL-1.1 WOFF2 fonts plus custom `.ttf`/`.otf`/`.woff`/`.woff2` imports.
- **Refined Bottom Reading Bar**: Displays accurate chapter titles alongside balanced left/center/right chapter/book progress indicators.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code has been preserved in `old-bookflow/`.
