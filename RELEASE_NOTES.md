# BookFlow v2.0.2 — Reading Typography, Gestures & Theme Polish (Public Release)

**BookFlow v2.0.2** (`versionCode 20002`, package `app.bookflow.reader`) refines the native **Kotlin + Jetpack Compose** rewrite succeeding `v1.6.0` (**`BookFlow-v2.0.2-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.0:** Install **`BookFlow-v2.0.2-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20002`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.2

### Typography & Modified EPUB Spacing Fixes
- **Uniform Initial Chapter Font Size**: Normalized initial prose sizing on first render so paragraphs never split into mismatched upper/lower font sizes before touching font controls.
- **Line Spacing & Paragraph Margin Overrides**: Enforced clean vertical spacing (`margin-top: 0`, `margin-bottom: var(--bf-para-gap)`) across prose paragraphs and leaf prose containers while clearing hardcoded inline `font-size`, `line-height`, and `margin` attributes when publisher typography override is enabled—fixing spacing sliders on exported term-replaced EPUBs too.

### Reader Navigation, Drawer, Gestures & Notes
- **Bottom-to-Top Vertical Chapter Transitions**: Switching chapters in Vertical Scroll mode now animates smoothly bottom-to-top (`next`) / top-to-bottom (`prev`) for natural scrolling continuity.
- **Auto-Centered Contents Drawer**: Opening the **Contents** tab now automatically scrolls to your currently reading chapter instead of starting at the top.
- **Swapped Top Corner Defaults**: Top-left tap opens **Contents** and top-right tap triggers **Bookmark**.
- **Control Tab Auto-Scroll**: Selecting any 9-grid zone automatically scrolls down to reveal the action picker options.
- **Highlight & Note Preview Popup**: Tapping a highlighted passage now shows a preview popup first (matching Footnotes) with quick **Delete**, **Close**, and **Edit Note** actions.

### Background Textures & Gallery Picker
- **Crisp Built-In Theme Textures (Light & Dark)**: Replaced faint built-in canvas presets with cached, adaptive procedural textures (**Starry Cosmos**, **Fine Paper**, **Woven Linen**, **Warm Parchment**, **Slate Mist**) clearly visible in both Light and Dark reading modes and on the Bookshelf.
- **Gallery Photo Picker for Custom Backgrounds**: Custom background selection now opens Android's Gallery / Photo Picker and immediately updates WebView transparency.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
