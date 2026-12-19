# BookFlow v2.0.16 — Streaming Archive Reads & State Holders (Public Release)

**BookFlow v2.0.16** (`versionCode 20016`, package `app.bookflow.reader`) lands Batch 3 of the post-v2.0.15 optimisation review succeeding `v1.6.0` and `v2.0.15` (**`BookFlow-v2.0.16-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.16-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20016`), and the same permanent release signing certificate. Upgrading directly from `v1.6.0` automatically runs the read-only IndexedDB migrator to move books, reading positions, bookmarks, highlights/notes, glossary rules, custom fonts, and preferences safely.

---

## What's New in v2.0.16

### Streaming Reads & Architecture Step 1 (Batch 3)
- **Finished Streaming Archive Reads (`P-2`)**: Added `EpubArchiveSession.openEntryStream(...)` returning a zip-bomb-guarded `FilterInputStream` that retains an archive lease and releases it idempotently on `close()`. `ReaderWebViewOwner` now streams non-XHTML, non-obfuscated resources directly into `WebResourceResponse`, and `BookFlowBitmapCache.decodeSampledStream(...)` decodes gallery/TOC thumbnails via two-pass `BitmapFactory.decodeStream` without buffering whole images into `ByteArray`. Large or obfuscated entries still fall back to bounded `readEntryBytes`.
- **Root State Holders (`A-1` step 1)**: Extracted all 63 root Compose state values and `ReaderUiRefs` (plus `NoteDraftState`, `FootnotePopupState`, and `ParagraphDraftState`) from `PrototypeActivity.kt` into `@Stable` `LibraryState`, `SettingsDraft`, and `ReaderUiState` classes in `ReaderStateHolders.kt` with zero behavior change. Optional initial parameters on saveable-friendly fields prepare `A-5` (`rememberSaveable`) without rewriting the holders.
- **Measurement Status (`N-7`)**: Device timing tables for `E-2` / `Z-5` / `J-2` / `P-2` remain pending until measured on hardware; no speedup figures are claimed here.

---

## Earlier Highlights (v2.0.10 – v2.0.15)

### v2.0.15 — Stage A/B Caching, Layout Keys, Stream Leases & Edit Parity
- **Timing Marks (`E-2`)**: Added chapter prepare (`totalMs`, `sanitizeMs`, `injectMs`, `cacheHit`) and `layoutCacheHit` instrumentation to `PerfRecorder` before enabling caching.
- **Stage A / Stage B Chapter Preparation Cache (`Z-5`)**: Split `XhtmlPreparedDocument` into cache-safe Stage A sanitization (no `sessionId`, `nonce`, base URL, or style inputs) and per-load Stage B envelope injection. `ReaderWebViewOwner` caches at most 4 Stage A entries keyed by archive SHA-256, safe path, and language, cleared on book switch, memory trim, and destroy. Every chapter load still receives a fresh `sessionId`, CSP `nonce`, and base href.
- **Layout-Only Controlled-Pagination Key (`J-2`)**: Cached `PROTO_B_CONTROLLED_LAYOUT` page breaks under a layout-only signature key excluding color/theme/shadow/smoothing inputs so visual-only changes skip re-walking `getClientRects()`.
- **Ref-Counted Archive Leases (`P-2` machinery)**: Added atomic `retain()` / `release()` / `useRetained()` lease tracking to `EpubArchiveSession` (streaming completed in `v2.0.16`).
- **Shared Single-Consume Paragraph Edit Spec (`D-1`)**: Updated both `EpubTermExportEngine` and runtime `findMatchingParagraphEdit` to follow one tested precedence spec (`elementPath` -> `occurrenceIndex` -> first unconsumed normalized text match), consuming each edit at most once so duplicate paragraphs in the same chapter are never clobbered.

### v2.0.14 — Margin-Scale Anchor Preservation & No-Op Skip
- **Preserves Reading Position Across Reflows**: Captures the reading anchor before layout-changing style updates (including `Scale Margins with Font Scale` and renderer-crash recovery) and replays it with top alignment instead of vertical centering—eliminating the upward ratchet toward the chapter heading in Vertical Scroll mode and keeping paged modes anchored on the same text.
- **Skips No-Op Re-Applies**: `hasWebViewStyleChangeFrom` now compares effective scaled margin pixels via a shared `scaleMarginPx` helper in `:core:model`. Toggling `Scale Margins with Font Scale` at `100%` scale or when rounded margins are unchanged now persists without bumping `styleVersion` or re-measuring the WebView.
- **Regression Tests**: Added unit tests for `scaleMarginPx` / no-op style diffing in `LibrarySafetyChainTest` and repeated margin-scale toggle anchor preservation on page 7 of a 19-page chapter in `paginationMath.test.ts`.

---

### v2.0.13 — Safety-Chain Tests, Sanitizer & Performance Hygiene
- **Safety-Chain & Sanitizer Unit Tests (`N-3`, `N-5`)**: Added `LibrarySafetyChainTest` covering `.bak` generation, `.corrupt-<ts>` quarantine, fallback recovery, and missing-primary recovery, plus an adversarial table-driven sanitizer test covering quoted `>`, unclosed tags, comments, CDATA, `<pre>`/`<code>` samples, real `<script>` inside `<pre>`, processing instructions, and OPF `lang` validation.
- **Faster Sanitizer Pre-Check & Zero-Regex Lookup Count (`N-6`, `A-3`)**: Updated `hasInlineEventCandidate` to require `=` after the attribute name so ordinary English words (`one`, `only`, `once`) skip the tag scanner, and replaced the last dynamic `Regex` in `PrototypeActivity` with a zero-allocation `indexOf(..., ignoreCase = true)` loop.
- **Backwards-Compatible Margin Scaling Toggle (`N-2`)**: Added `scaleMarginsWithFont` (defaults `true` for fresh installs, `false` when absent in migrated prefs so existing readers' margins don't shift unexpectedly) with a toggle right under Font Scale in Visual settings.
- **Stable List Keys & Hoisted Grid Chunking (`A-4`)**: Added stable keys to TOC, spine, search results, font sizes, and image grids, and hoisted `chunked(2)` into `remember(...)`.
- **Showcase Meta & Config Cleanup (`S-7`, `S-8`)**: Added `og:image` and `twitter:image` to `index.html`, and removed the unused `@` path alias from both `vite.config.ts` and `tsconfig.json`.

---

### v2.0.12 — Reader UX & EPUB Conformance
- **True Page-Scale Font Scaling**: `fontScale` now scales page margins proportionally (clamped `0..120px`) when `fontScale != 1.0`, so adjusting Font Scale feels like a true page scale rather than shrinking glyphs inside fixed margins.
- **EPUB Spine `linear` & `page-progression-direction`**: Parses `itemref linear="no"` (default `true`) onto `SpineItem` and `<spine page-progression-direction="rtl|ltr">` (default `"ltr"`) onto `BookManifest` as additive metadata foundation without breaking existing chapter indices or saved anchors.

### v2.0.11 — Speed, Caching & Correctness
- **No Re-Hashing on Every Book Open**: Persists `fileSha256` on `LocalBookRecord` at import and reuses it in `EpubStreamingParser.openSession(...)` instead of streaming whole EPUB files on every open.
- **Crash-Safe Position Recovery**: Captures and restores `lastAnchor` when the Android WebView renderer crashes and recovers, instead of jumping back to the top of the chapter.
- **Working Hyphenation Language & Safer Code Samples**: Injects sanitized OPF `lang` onto `<html>` when missing so Chromium picks the right hyphenation dictionary, and scopes inline-event / `javascript:` stripping strictly to HTML opening tags so literal `onclick=` or `href="javascript:..."` examples inside `<code>`/`<pre>` text stay intact.
- **Lighter, Smoother Preset Background Textures**: Moves generated textures into a dedicated 2-entry `RGB_565` cache (no longer evicting bookshelf covers) and applies blur off the main thread instead of per-frame `Modifier.blur`.

### v2.0.10 — Safety, Backup, Export & Hygiene
- **Offline Privacy & Safer File Sharing**: Disables Android Auto Backup (`allowBackup="false"`), narrows `FileProvider` strictly to `cacheDir/shared_assets/` and `cacheDir/shared_chapters/`, and sets `ClipData` on `ACTION_SEND` content URI intents.
- **Atomic Exports & Recoverable Library JSON**: Writes modified EPUB exports to a temp file before copying into the SAF destination, guarantees `mimetype` as the first stored entry when missing, skips `<pre>`/`<code>` during term replacement export, maintains `.bak` recovery copies (quarantining corrupt files as `.corrupt-<ts>`), and limits write-dedupe string retention to small files (`prefs`, `glossary`).
- **Media MIME Types, Hoisted Regexes & CI/Site Hygiene**: Adds `.jp2`/`.tif`/`.tiff`/`.mp3`/`.m4a`/`.oga`/`.ogg`/`.mp4` MIME mappings, hoists inline regexes in `PrototypeActivity` and `LibraryRepository`, removes duplicate `docs/screenshots/` and `android/licenses/fonts/`, drops `--no-daemon` in CI, adds a runtime bundle drift check and `dist` size budget, fixes Vite `@` alias, adds a React `RootErrorBoundary`, and adds `og:url` + canonical `<link>`.

### Highlights Carried Forward from v2.0.7 – v2.0.9
- **Open EPUBs from File Managers & Share Sheet**: Appears in "Open with" & Share menus (preserving all three `ACTION_VIEW` filters including extension-only `.epub` URIs) with `singleTop` import-and-open.
- **Targeted Performance, Memory & Battery Optimizations**: Debug/benchmark-only frame metrics, debounced preference disk writes, `RGB_565` opaque page-turn snapshots, streaming non-prose EPUB export, isolated status-bar clock, and faster showcase caching.
- **Reliable Footnote Backlinks, Paragraph Editing & AI Sharing**: Working `↩` return arrows, anchored footnote popups, long-press **Edit Para**, and **Share Ch** `.txt`/`.html` export.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
