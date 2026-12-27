# Changelog

All notable changes to **BookFlow** (`app.bookflow.reader`) are documented in this file.

## [2.22.0]

### Stability, Performance, Verification & Zero-Drift Hardening Pass
- **Accurate 7-Mode Benchmark & Frame Telemetry**:
  - Split `PerfRecorder.resetFrameMetrics()` from `reset()` so `lastMeasureMs`, `lastLayoutCacheHit`, and `lastChapterPrepareMs` recorded during `applyStyle()` survive into benchmark reports (and serialize explicit `JSONObject.NULL` instead of omitting keys).
  - Replaced the `0 <-> 1` page bounce in `runBenchmark()` / `runAllInOneBenchmark()` with a pure diverse forward/backward sweep (`chooseBenchmarkTurnDirection()`) and added 2 discarded warm-up turns per mode.
  - Upgraded `PrototypeActivity.startFrameMetricsCollector()` with a `DisplayManager.DisplayListener`-cached live refresh rate (zero per-frame binder cost), full `FrameMetrics` stage breakdown (`mainThread`, `sync`, `commandIssue`, `unknownDelay`, `firstDrawCount`), per-frame vsync budget jank evaluation for AdaptiveSync displays (30/50/60/90/120 Hz), `captureStats` (`p50`/`p90`/`p99`/`max`), steady-state animation-only frame percentiles excluding capture-overlapping frames, `supportedRefreshRatesHz`, `turnTimingKind` (`full_animation` vs `dispatch_only`), `javaHeapDeltaMb`, `nativeHeapAllocatedMb`, and `graphicsPssMb`.
  - Cancelled active benchmark coroutines cleanly on Activity `onPause()` so `finally` restores user prefs, chapter, reading anchor, and `FrameMetrics` listeners without leaking.
- **Zero-Relayout Transition Rendering & Bitmap Pool Safety (`COVER` P50 & PSS Fix)**:
  - Replaced `removeView`/`addView` in `setVeilAboveSnapshot()` and `bringToFront()` in `setIncomingOnTop()` with fixed static child ordering and RenderNode `translationZ` stacking (zero mid-animation `requestLayout()`).
  - Replaced `edgeShadowView.layoutParams.width` mutation with a fixed `60 px` view scaled via `scaleX` + `pivotX`.
  - Added a lightweight non-interactive `incomingBackingView` sibling in `ReaderContainer` so forward `COVER` keeps opaque paper backing without mutating Chromium's `WebView.setBackgroundColor(...)`.
  - Removed per-turn `snapshotImageView.setLayerType(LAYER_TYPE_HARDWARE, null)` / `LAYER_TYPE_NONE` FBO allocation churn.
  - Fixed `acquireBitmap()` dropping references to still-in-use displaced pool bitmaps by tracking them in `retiredBitmaps` and recycling promptly on animation end, `acquireBitmap()`, `cancel()`, and `releaseMemory()`.
  - Preserved `ANIM-1` (scroll-offset snapshot capture + textured `ARGB_8888`), `ANIM-2` (distinct `Slide`/`Cover`/`Shift`/`Fade`), `ANIM-3` (dark-paper `Curl` shading), `MODE-1`, `NEW-7`, and `NEW-2`.
- **Hardening, ART Profile & Config Cleanup**:
  - Fixed all 5 stale signatures in `android/app/src/main/baseline-prof.txt` (`BookFlowApplication$Companion;->recordBreadcrumb`, `captureAndAnimateTransition` params, `CurlGeometry`, `TransitionOverlayView$CurlCanvasView;->onDraw`, `TapDecision`).
  - Tightened `android/app/proguard-rules.pro` from blanket `androidx.webkit.**` / `core.model.**` / `core.epub.**` / `reader.data.**` keeps to targeted WebView/Chromium boundary and enum rules *(verify full R8 `assembleRelease` in CI)*.
  - Tightened `DiagnosticsHarness.checkBackupRecovery()` from `in 21..22` to exact `.bak` assertion `== 21`.
  - Tightened `OfflineTtsController` `onError`/`onDone` stale-callback guards to ignore `utteranceId == null` matching `onRangeStart`.
  - Closed `scripts/check-version-sync.mjs` blind spot to verify `src/utils/releaseHelpers.ts` (`CURRENT_RELEASE_VERSION`).
- **Runtime**: `reader_runtime.js` unchanged (`80,367 / 81,920` bytes, `1,553` bytes free); zero new permissions or network APIs.
- **Version**: `2.22.0` (`versionCode 22200`).

## [2.21.1]

### Paged-Mode Scroll Regression Fix & Animation Pipeline Hardening
- **Restored Programmatic Horizontal Scroll in Paged Mode (`MODE-1` Hotfix)**: Replaced `overflow-x:hidden!important` on root `<html>` with `overflow-x:auto!important;touch-action:pan-y!important;` (extracted into pure `buildRootHtmlLayoutCss()` in `paginationMath.ts`) so Android Chromium WebView allows `wv.scrollTo()` / `window.scrollTo()` across CSS columns while still blocking browser-native horizontal touch panning. Fixes the `v2.21.0` device regression where page counters advanced while the viewport stayed stuck on Page 1 across **Curl**, **Instant**, **Fade**, **Slide**, **Cover**, and **Shift**.
- **Stale JS Scroll Callback Guard**: Added pure `shouldAcceptLocationPageHint()` (`ReaderActivityHelpers.kt`) and tracked `lastNativePageTurnTarget`/`AtMs` in `ReaderUiRefs` plus `PageTransitionCoordinator.isTransitionActive` so delayed 120 ms debounced JS `scroll` callbacks cannot roll back `currentPage` during or immediately after a native page turn.
- **Animation & Touch Pipeline Hardening**: Cached `lastIncomingBgColor` in `TransitionOverlayView` to avoid redundant `WebView.setBackgroundColor(...)` invalidations on every Choreographer frame (60–120×/sec), extracted pure JVM-testable `PageCurlMath.computeCurlPaperLuminance()` / `isDarkPaperColor()` helpers, extracted overflow-safe `computeNativePageScrollOffsetX()` in `ReaderWebViewOwner`, and cleaned up lingering `horizontalDragActive` / `horizontalDragAbsorbed` state on `ACTION_UP`/`ACTION_CANCEL` if an overlay or selection changes mid-drag.
- **Regression Tests**: Added TS unit test for `buildRootHtmlLayoutCss` (`overflow-x:auto!important`, `touch-action:pan-y!important`, never `overflow-x:hidden`/`clip` on paged `html`) and JVM unit tests for `PageCurlMath.isDarkPaperColor` and `shouldAcceptLocationPageHint`.
- **Runtime**: Rebuilt `reader_runtime.js` (`80,367 / 81,920` bytes, `1,553` bytes free); zero new permissions or network APIs.
- **Version**: `2.21.1` (`versionCode 22101`).

## [2.21.0]

### Phase 0.5: Page-Turn Transition Fixes, Mode-Switch Polish & Whitespace/Consistency Cleanup
- **Scroll-Offset Snapshot Capture (`ANIM-1`)**: Translated `captureCanvas` by `(-contentView.scrollX, -contentView.scrollY)` inside `save()`/`restoreToCount()` in `PageTransitionCoordinator.captureBitmap()` so Page 2+ captures real rendered text instead of solid `#000000` on backward turns across all animated modes. Also selects `Bitmap.Config.ARGB_8888` when `backgroundTexture` is active (`currentHasBackgroundTexture()`).
- **Distinct Dual-View GPU Transitions (`ANIM-2`)**: Animated the incoming `WebView` alongside the outgoing snapshot in `TransitionOverlayView` (zero extra bitmap capture) with clean z-order and state restoration on `clear()`/`cancel()`:
  - **`SLIDE`**: True side-by-side push at `alpha = 1f` with no scaling and crisp seam shadow.
  - **`COVER`**: Forward keeps the outgoing page dimmed and scaled down (`1f → 0.94f`) underneath while the incoming card slides over it from the right with opaque paper backing and leading shadow; backward slides outgoing off right uncovering incoming (`0.94f → 1f`).
  - **`SHIFT`**: Depth parallax moving outgoing full width (`alpha 1f → 0.65f`) while incoming shifts in `28%` with `0.96f → 1f` scale.
  - **`FADE`**: Crisp cross-dissolve reducing mid-frame ghosting on dark themes.
- **Dark-Theme Curl Shading (`ANIM-3`)**: Added low-luminance detection (`luminance < 40`) in `CurlCanvasView.ensurePaperShades()` lifting near-black/OLED curl flaps to `#121216` / `#24242B` / `#3A3A44`, added a zero-allocation horizontally mirrored low-alpha slice of the outgoing page clipped to the flap, and drew subtle translucent light edge/fold seams on dark paper.
- **Paged Drag & Mode-Switch Fixes (`MODE-1`, `NEW-7`)**: Changed paged-mode `html` CSS from `overflow-x:auto!important` to `overflow-x:hidden!important` with `touch-action:pan-y` in `readerRuntime.ts`, decoupled bare `chromeVisible` from `isDragBlockedByOverlay()` so dragging with the bottom toolbar open triggers page-turn animations instead of native CSS column panning, reset `window.scrollTo({ left: 0, top: 0, behavior: 'auto' })` on mode change or `targetPage === 0`, skipped `preserveVerticalAnchor` when `targetPage === 0`, and cleared pending anchor restore when switching modes at chapter start (`currentPage == 0`).
- **Carry-Over Fixes (`NEW-2`, `V219-9`, `NEW-4`)**: Removed remaining `query.trim()` calls and `isNotBlank()` button gates in `BookReplaceDialog` (`EditingToolsDialogs.kt`) so whitespace searches and replacements (`"  "` → `" "`) work end-to-end; preserved leading/trailing whitespace in mixed queries (`" ."`) across `ReaderSearchPanel` and `ReaderSessionController`; removed dead `formatSearchSummaryLabel` helper and its test references; replaced `ConsistencyAnalyzer`'s flat `400` cap with per-initial-letter bucketing (`120` per letter, `1,200` total) for large webnovels.
- **Runtime**: Rebuilt `reader_runtime.js` (`80,299 / 81,920` bytes, `1,621` bytes free); zero new permissions or network APIs.
- **Version**: `2.21.0` (`versionCode 22100`).

## [2.20.0]

### GPL-3.0-or-later License Transition, Phase 0 Bug Fixes & Performance Alignment
- **License Transition (`LIC-1`–`LIC-5`)**: Switched BookFlow to **`GPL-3.0-or-later`** effective `v2.20.0` with canonical GNU GPL v3.0 text in `LICENSE`, added root `NOTICE` preserving irrevocable `Apache-2.0` terms for `<= v2.19.0`, updated `README.md`, `THIRD_PARTY_LICENSES.md`, `DISCLAIMER.md`, showcase legal notices, and the in-app **About BookFlow** modal. Verified `org.json:json` remains strictly `testImplementation`.
- **In-Book Search & Import Fixes (`V219-1`–`V219-9`)**:
  - Flattened navigable occurrences so `<` / `>` step through every hit in both **This Chapter** and **Whole Book** modes (`V219-1`).
  - Added `structuralPath` / `quoteExact` anchor fallbacks and `jumpToSearchHit` / `navigateChapter(anchorOverride)` so hits without HTML `id` attributes scroll directly to the exact block (`V219-2`).
  - Guaranteed exact `[matchStart, matchEnd)` highlighting and guarded secondary whole-word highlights against clipped ellipsis edges (`V219-3`).
  - Wrapped `probe` (`EpubArchiveSession`) in `try/finally { probe.close() }` during import (`V219-4`).
  - Upgraded word-boundary checks to Unicode code points + combining marks (`Mn`/`Mc`/`Me`) (`V219-5`).
  - Cleared stale search matches when manually backspacing the query to empty (`V219-6`).
  - Added `"Showing X of Y matches"` indicator when per-chapter occurrence lists are capped (`V219-7`).
  - Pre-indexed paragraph edits by `chapterIndex`, persisted option toggles regardless of open archive, added XML/BOM charset decoding, and throttled `searchProgressText` updates during large scans (`V219-8`).
- **Carry-Over & CSS Parity Fixes (`NEW-1`, `NEW-2`, `NEW-4`, `CSS-1`)**: Evaluated `wholeWord` on full `baseText` before slicing `BookReplaceEngine` preview windows (`NEW-1`); supported whitespace-only queries (`"  "`, `" ."`) across `BookReplaceEngine`, `BookSearchEngine`, `ReaderSearchPanel`, and `BookWideFindReplaceTab` (`NEW-2`); expanded `ConsistencyAnalyzer.WORD_TOKEN_REGEX` to Unicode letters (`NEW-4`); aligned `FontPreviewWebViewFactory` font-smoothing CSS with `textReplace.ts` (`CSS-1`).
- **Transition & Benchmark Performance (`PERF-H2`, `PERF-H3`, `PERF-H4`)**: Eliminated duplicate initial `fromProgress` and redundant final `toProgress` draws in `PageTransitionCoordinator`, tracked `captureMs` into `PerfRecorder` (default ring buffer expanded from `600` to `4096`), included `condensePercent`, `lastLayoutCacheHit`, `lastChapterPrepareMs`, `lastCaptureMs`, and `javaHeapUsedMb` in benchmark JSON reports, and awaited `onTransitionComplete` instead of blind fixed delays in `runBenchmark()`.
- **Docs Alignment (`DOC-DRIFT`)**: Synced `docs/ROADMAP.md`, `WEBVIEW_SETTINGS.md` (`LOAD_DEFAULT`), `BRIDGE_CONTRACT.md` (`ttsAnchorRect`, `ttsHighlight`), and `TECH_STACK.md` (`108` `.kt` files, `50` `.woff2` files).
- **Runtime**: Rebuilt `reader_runtime.js` (`80,229 / 81,920` bytes, `1,691` bytes free); zero new permissions or network APIs.
- **Version**: `2.20.0` (`versionCode 22000`).

## [2.19.0]

### In-Book Search Power Tools (Whole Word, Scope, Highlights, Stepping & Recent History)
- **Upgraded Pure Kotlin Search Engine (`BookSearchEngine`)**: Added Unicode-aware whole-word matching, case-sensitivity toggle support, per-chapter occurrence snippet lists with exact match offsets, snippet highlight range finder (`findSnippetHighlightRanges`), scope-aware summary formatting (`formatSearchScopeSummary`), session recent-search deduplication (`pushRecentSearch`), and raised the whole-book chapter cap from `40` to `200` with explicit truncation reporting (`+`).
- **Modular Search Panel (`ReaderSearchPanel`)**: Replaced the inline search markup inside `ReaderScreen` with a dedicated panel featuring keyboard `ImeAction.Search`, `Whole Book` / `This Chapter` scope chips, `Aa` (match case) and `Word` (whole word) toggles, recent search chips with one-tap clear, `<` / `>` match-stepping with active row highlighting, highlighted match text inside every snippet, expandable per-chapter occurrence previews (auto-expanded in `This Chapter` mode), and an explicit close button so readers can browse multiple hits cleanly.
- **Dictionary Lookup Launch Fix**: Tapping **Search in Book** inside `DictionaryLookupDialog` now opens the reader search panel immediately with the term populated via `ReaderSessionController.openSearchWithQuery`.
- **Unit Tests**: Expanded `BookSearchEngineTest` covering whole-word and Unicode word boundaries, case sensitivity, occurrence snippets and highlight offsets, scope summary formatting, and recent-search history deduplication.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.19.0` (`versionCode 21900`).

## [2.18.0]

### Book-Wide Find & Replace Power Tools (Live Diff Preview, Keep Case, Delete & Batch Undo)
- **Pure Kotlin Replace Engine (`BookReplaceEngine`)**: Added literal-safe regex matching (treats `$`/`\` in replacements literally), smart **Keep Case** adaptation (`UPPER`, `Title`, `lower` while preserving internal capitals like `iPhone`), exact occurrence counting, before/after context snippet previews, and apply summary formatting.
- **Live Preview, Stale-Edit Fix & Safe Delete (`BookWideFindReplaceTab`)**: Every matched row now resolves against active paragraph edits (hiding stale already-replaced hits and surfacing matches inside previously edited paragraphs), shows `N×` hit counts and live before/after previews, adds an explicit **Delete** mode toggle for removing stray notes/artifacts, and counts total selected hits across paragraphs.
- **Lossless Batch Undo (`BatchReplaceUndoSnapshot`)**: Applying a book-wide replace keeps the dialog open with an inline **Undo** bar that restores modified records and removes newly created records without touching unrelated edits.
- **Unit Tests**: Added `BookReplaceEngineTest` covering case preservation, literal `$` replacement, regex metacharacter escaping, delete mode, occurrence counts, previews, and summaries.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.18.0` (`versionCode 21800`).

## [2.17.0]

### Notes & TOC Power Tools (Highlights Search, Filters, Export & Chapter Filter)
- **Pure Kotlin Reading Notes Exporter (`ReadingNotesExporter`)**: Added zero-network export of highlights, notes, and bookmarks sorted in chapter order as **Markdown (`.md`)**, **Plain Text (`.txt`)**, or **HTML (`.html`)** with multi-line Markdown blockquotes, strict HTML escaping, hex color sanitization, Unicode-safe filenames, and filtering helpers.
- **Notes Search, Filters, Copy & Export (`NotesAndTocToolbar`)**: Upgraded the Notes tab in `TocAndBookmarksDrawer` with quote/note/chapter search, `All` / `With Notes` / `Fill` / `Underline` / `Wavy` / `Strike` filter chips, color dot filters (when 2+ colors are used), optional bookmark inclusion, one-tap **Copy MD**, and expandable SAF **Export Notes** (`.md` / `.txt` / `.html`).
- **Collapsible Chapter Filter (TOC)**: Added a toggleable search icon beside the reverse-order toggle in the Contents tab for fast filtering of long webnovels and multi-volume EPUBs.
- **Unit Tests**: Added `ReadingNotesExporterTest` covering Markdown/Text/HTML formatting, HTML escaping, unsafe color fallback, annotation filters, TOC search, and filename sanitization.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.17.0` (`versionCode 21700`).

## [2.16.0]

### Glossary Power Tools & Backup Merge Safety
- **Pure Kotlin Glossary Pack Engine (`GlossaryTransferEngine`)**: Added zero-network, RFC-8259 JSON and RFC-4180 CSV/TSV export & import (also reads the `glossary` array directly from BookFlow full backup JSON files and headerless two-column lists), bounded file/entry guards (`2 MB`, `5,000` rules, `200` chars/term), UTF-8 BOM stripping, Unicode-safe filenames, and content-aware merge (`Skip duplicates` / `Update existing`).
- **Glossary Search, Filters & Batch Actions (`GlossaryToolbarSection`)**: Added instant term search, `All` / `This Book` / `Global` / `Active` / `Off` filter chips, active/total counter, book-scoped `Enable All` / `Disable All`, 2-tap confirmed `Clear Off`, and expandable SAF `Export` / `Import` strips inside `GlossaryDrawer`.
- **Backup Restore Safety**: `LibraryRepository.importFullBackupJson` now deduplicates imported glossary rules by normalized content key in addition to `id`, skips malformed/blank entries cleanly, and `AppReaderPrefs.mergeDismissedConsistencyPairsFrom` unions local and backed-up dismissed consistency pairs instead of wiping local dismissals on restore.
- **Unit Tests**: Added `GlossaryTransferEngineTest` covering JSON/CSV/TSV round-trips, BookFlow backup compatibility, malformed input rejection, conflict strategies, filtering, and filename sanitization.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.16.0` (`versionCode 21600`).

## [2.15.1]

### CI Compilation & Unit Test Fixes
- **Visibility Fix (`:app:compileDebugKotlin`)**: Made `ChapterSharePreview` public in `ReaderExportAndShareDelegate.kt` so `ShareTextSheetDialog` can accept `suspend (ChapterShareFormat) -> ChapterSharePreview?` without exposing an `internal` type argument.
- **Markdown Blockquote Detection (`:core:book:testDebugUnitTest`)**: Updated `EditedBookDocument.formatMarkdown` to also detect nested EPUB blockquotes (`<blockquote><p>...</p></blockquote>`) via `structuralPath` ancestor segments, matching `BookDocumentParser`'s leaf-block extraction.
- **Version**: `2.15.1` (`versionCode 21501`).

## [2.15.0]

### Smarter AI & Chapter Sharing (Prompt Presets, Markdown & Pre-Share Preview)
- **Built-in Prompt Presets & Custom Prompt**: Added `AiSharePromptBuilder` with `None`, `Summarize`, `Retranslate`, `Fix Grammar`, `Explain`, `Glossary`, and `Custom` presets for both text selections and full chapter shares.
- **Prompt Attachment & Clipboard Fallback**: Chapter file shares now attach `Intent.EXTRA_TEXT` alongside `EXTRA_STREAM` and optionally copy the prompt to the clipboard so AI apps that ignore attachment text still let you paste in one tap.
- **Markdown Chapter Share (`.md`) & Inline Copy**: Added `ChapterShareFormat.MARKDOWN` (`EditedBookDocument.formatMarkdown`) preserving headings, blockquotes, lists, and code blocks with active edits and glossary rules applied, plus a one-tap **Copy + Prompt** / **Copy Chapter** button.
- **Pre-Share Chapter Stats**: Shows estimated file size, word count, approximate tokens, and active paragraph/glossary edit counts before sharing.
- **Async App Discovery, Icon Capping & Cache Hygiene**: Moved `PackageManager` target discovery onto `Dispatchers.IO`, normalized AI package priority ranks (`0..6`), capped/guarded icon bitmaps at `96×96`, added `<data android:mimeType="text/markdown" />` to `<queries>`, sanitized Unicode filenames safely, and pruned `shared_chapters/` cache entries older than 24 h (max 10 files).
- **Remembered Preferences**: Persists last prompt preset, custom prompt, and clipboard fallback preference in `AppReaderPrefs`.
- **Unit Tests**: Added `AiSharePromptBuilderTest` covering prompt assembly, chapter stats, Unicode filenames, and Markdown rendering.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.15.0` (`versionCode 21500`).

## [2.14.0]

### Smarter Consistency Checker (Phase 1A: CON-1–CON-7)
- **True Proper-Name Filtering (`CON-1`)**: Requires mid-sentence capitalization evidence (or repeated zero-lowercase proper noun usage) for canonical names while still catching rare zero-lowercase sentence-initial typo variants.
- **English Derivations & Stopwords (`CON-2`)**: Skips ordinary English words and morphological/derivational pairs (such as `Cultivating`/`Cultivation`, `Cultivator`/`Cultivation`, `Derivative`/`Derivation`, and plurals).
- **Pinyin Name Awareness (`CON-3`)**: Segments valid 1–3 syllable Mandarin pinyin names so distinct names like `Ling`/`Long`, `Zhang`/`Zheng`, `Qingyun`/`Qingyue`, and `Xiaofan`/`Xiaotian` are never marked `Likely`.
- **Co-Occurrence & Frequency Signals (`CON-4`)**: Demotes pairs that appear in the same paragraph or are both frequent (and drops pairs that are both frequent and co-occur).
- **Confidence Tiers & Default Filter (`CON-5`)**: Ranks findings as **Likely** or **Possible** with inline reason labels; **Possible** pairs are hidden by default behind a `Show Possible (N)` toggle chip.
- **Pre-Fix Preview & Swap (`CON-6`)**: Tapping **Fix** opens a preview dialog showing sample sentences for both spellings, exact replacement count, **Swap** direction toggle, **Cancel**, and **Apply Fix**.
- **Per-Book Dismiss & Undo (`CON-7`)**: Remembers **Not the same** pairs per book in `AppReaderPrefs` (with a one-tap `Reset N dismissed` link) and adds an inline **Undo** bar after every applied fix that cleanly restores any overwritten rule.
- **Unit Tests**: Added `ConsistencyAnalyzerTest` covering `CON-1` through `CON-7`.
- **Runtime**: Unchanged (`reader_runtime.js` stays at `80,021 / 81,920` bytes); zero new permissions or network APIs.
- **Version**: `2.14.0` (`versionCode 21400`).

## [2.13.0]

### Read Aloud Follow-Along Visual Upgrade (Amber Sweep, Focus Dimming & Centered Scroll)
- **Tight Warm Amber Inline Highlight**: Replaced the full-width cyan block highlight and left bar with a theme-aware inline amber/gold highlight ribbon (`box-decoration-break: clone`) that hugs the active paragraph text tightly. The spoken portion sweeps progressively left-to-right in bright golden-amber (`[data-bf-tts-seg="l"]`) behind crisp ink (`#fff` dark / `#1c1917` light) while the remaining active paragraph holds a softer warm amber tint (`[data-bf-tts-seg="r"]`).
- **Page Focus Dimming (Android 8+ Compatible)**: Dims non-active prose blocks (`.bf-tts-active`, opacity `.42` dark / `.46` light) while keeping the active paragraph and its ancestor chain (`.bf-tts-anc`, no `:has()` dependency) at full opacity without flickering between words.
- **Centered Vertical Follow-Along & Line-Level Ruler Sync**: Smoothly centers the active spoken line at ~42% viewport height in `VERTICAL_SCROLL` mode whenever it drifts by more than `32px` (or approaches top/bottom margins), and reports the exact wrapped line rect (`getClientRects()`) so `ReadingRulerOverlay` tracks line-by-line inside multi-line paragraphs.
- **Runtime**: Rebuilt `reader_runtime.js` (`80,021` bytes, under the `81,920`-byte CI hard cap).
- **Version**: `2.13.0` (`versionCode 21300`).

## [2.12.0]

### Top-Corner Tap Zones & Live Read Aloud Highlighting / Reading Ruler Sync
- **Top-Left & Top-Right Corner Gestures**: Replaced the non-interactive top status/cutout `Spacer` in `ReaderScreen` with a `Box` overlay that routes left-third and right-third taps (when chrome/drawers are closed) through a shared `ReaderSessionController.executeTapZoneCell(cellIndex)` helper for 9-grid cells `0` (Top-Left) and `2` (Top-Right). Clarified `SettingsGesturesTab` labels for `statusBar.tapLeftAction`/`tapRightAction` as bottom status bar corners so they aren't confused with the screen's top corners.
- **Live TTS Paragraph & Word Highlighting**: Extended `OfflineTtsQueue.SpokenChapterResult` with per-chunk `utteranceMeta` (`elementId`, `structuralPath`), added `UtteranceProgressListener.onRangeStart` word-range emission in `OfflineTtsController` (native on `minSdk = 26`), and wired schema-backed `ttsHighlight` (Kotlin -> JS) and `ttsAnchorRect` (JS -> Kotlin) bridge messages in `schemas/bridge-contract.schema.json`, `ReaderWebViewOwner.kt`, and `readerRuntime.ts`. Highlights the active spoken paragraph (`.bf-tts-para`) and live spoken word (`[data-bf-tts-word="1"]`), keeps the highlight visible while paused, and clears it on stop/release/book switch/chapter change away from the spoken chapter.
- **Auto-Scroll & Reading Ruler Sync**: Auto-scrolls smoothly in `VERTICAL_SCROLL` mode (clearing top margin and bottom Read Aloud pill) and auto-pages in paged modes while Read Aloud follows along. Smoothly animates `ReadingRulerOverlay` onto the reported spoken line (`ttsAnchorRect`) when Reading Ruler is enabled, and pauses the timer-based Auto-Scroll loop while Read Aloud is actively speaking so they never fight each other.
- **Runtime & Tests**: Rebuilt `reader_runtime.js` (`78,921` bytes, under the `81,920`-byte cap) and added `extractChapterForSpeechEmitsAlignedUtteranceMetaIncludingLongSplits` in `OfflineTtsQueueTest`.
- **Version**: `2.12.0` (`versionCode 21200`).

## [2.11.0]

### Phase E Completion & Typography Polish (`TTS-6`, `TYP-2`, `TYP-3`)
- **Start Read Aloud at Visible Anchor (`TTS-6`)**: Extended `OfflineTtsQueue.extractChapterForSpeech` with `startIndex` resolution across exact `elementId`, body-relative `elementPath` (skipping `"root"`), normalized `quoteExact` substring (`>= 6` chars), and proportional `chapterProgress` fallback. Updated `ReaderTtsAndProfileDelegate.startOrToggleTts` to snapshot `readerUiState.lastAnchor` on the caller thread so listening begins at the visible page instead of always restarting at paragraph `0`.
- **Unicode Bionic Reading & First-Word Highlight (`TYP-2`)**: Extracted pure `splitBionicToken` and `isFirstWordToken` helpers into `textReplace.ts` using Unicode property escapes (`\p{L}\p{M}*`, `/u`) so Latin-Extended, Cyrillic, Greek, Arabic, and Indic scripts bold cleanly without splitting combining marks.
- **Widow/Orphan Control & Heading Keep-With-Next (`TYP-3`)**: Added `break-after: avoid` on `#bf-reader-content h1..h6` and `orphans: 2; widows: 2` on `#bf-reader-content p, li, blockquote` for cleaner multi-column pagination. Rebuilt `reader_runtime.js` (`76,350` bytes).
- **Unit Tests**: Added `extractChapterForSpeechStartsAtVisibleAnchor` in `OfflineTtsQueueTest` and Unicode/combining-mark tests for `splitBionicToken` and `isFirstWordToken` in `textReplace.test.ts`.
- **Version**: `2.11.0` (`versionCode 21100`).

## [2.10.1]

### CI Fix — `:app:compileDebugKotlin`
- Fixed `OfflineTtsQueue.extractChapterForSpeech` reading `editedDoc.source.language` instead of `editedDoc.language` (`EditedBookDocument` exposes the parsed document on `source`).
- **Version**: `2.10.1` (`versionCode 21001`).

## [2.10.0]

### Phase E — Read Aloud Reliability & Preferences (`TTS-7`, `TTS-8`, `TTS-9`, `TTS-10`)
- **Skip Empty Chapters (`TTS-7`)**: Updated `OfflineTtsController` to call `handleChapterEnd()` instead of stopping on blank chapters, and updated `ReaderTtsAndProfileDelegate` with `advanceToNextReadableChapter` to scan forward through spine chapters until spoken text is found (skipping cover/title/illustration pages).
- **Decoupled TTS Chapter Tracking (`TTS-8`)**: Tracked `ttsChapterIdx` separately from the visible `readerUiState.currentChapterIdx` so browsing another chapter while listening never hijacks auto-advance or yanks the reader back to the spoken chapter (`followInUi` follows only when both match).
- **Book/Chapter-Aware Offline Voice Selection (`TTS-9`)**: Added `OfflineTtsQueue.extractChapterForSpeech` and pure `selectPreferredVoiceIndex` to prefer exact book/chapter locale (`xml:lang` / OPF `language`, normalizing tags like `pt_BR`), then base language, then device locale exact/base, then index `0`.
- **Persisted Speech Rate & Pitch (`TTS-10`)**: Added `ttsRate` (`0.5f–2.0f`) and `ttsPitch` (`0.7f–1.5f`) to `AppReaderPrefs` (`toJson`/`fromJson`), applied saved settings on TTS start, surfaced them when idle, and persisted slider changes via `onPersistPrefs` without triggering WebView `applyStyle`.
- **Unit Tests**: Added `selectsVoiceMatchingBookLanguageBeforeDeviceFallback` and `extractChapterForSpeechUsesChapterLangAndFallsBackToBookLang` in `OfflineTtsQueueTest`.
- **Version**: `2.10.0` (`versionCode 21000`).

## [2.9.0]

### Phase 9.5 — One Book, One Pipeline (Share Chapter TXT & Architecture Sync)
- **Migrated Share Chapter as TXT to `:core:book`**: Added `EditedBookDocument.formatPlainText(chapterTitle)` (prepends the chapter title only when the first non-empty block does not already match it) and routed `ChapterShareFormat.TXT` in `ReaderExportAndShareDelegate` through `BookPipeline.run` so shared plain text matches Read Aloud, Search, Lookup, and Book Tools. `ChapterShareFormat.HTML` stays on `EpubTermExportEngine.prepareChapterHtmlForShare` to keep original markup/CSS intact.
- **Docs Sync (`ARCHITECTURE.md`, `TECH_STACK.md`)**: Added `:core:book` (`org.jsoup:jsoup:1.24.1`, MIT) to the module topology diagram and tech stack breakdown, updated the `reader_runtime.js` budget doc to the `80 KiB (81,920 bytes)` CI hard limit, synced exact repo file counts (`93` `.kt`, `11` `.kts`, `15` `.md`), and documented all Phase 9 unified consumers.
- **Unit Tests**: Added `formatPlainTextPrependsMissingTitleAndSkipsDuplicateHeading` in `BookDocumentParserTest`.
- **Version**: `2.9.0` (`versionCode 20900`).

## [2.8.0]

### Phase 9.4 — One Book, One Pipeline (Book Tools & Exact-Path Bulk Replace on `:core:book`)
- **Added `BookSearchEngine.findReplaceCandidates` (`:core:book`)**: Returns `BlockReplaceCandidate` items with each matching block's exact body-relative `structuralPath` (replacing hardcoded `"root"` matches) and pre-term-rule `originalText` so bulk edits never fight glossary term rules.
- **Migrated `BookToolsModal` to `BookPipeline`**: Parses chapters once through `BookPipeline.run` on `Dispatchers.IO`. **Consistency** now scans the edited prose (so already-fixed glossary terms stop appearing as false variant clusters), and **Book-Wide Find & Replace** maps every match to its exact `structuralPath`.
- **Collision-Safe Bulk Edit Merging**: Updated `ReaderSelectionActionsDelegate.applyBookWideReplace` to match existing `ParagraphEditRecord`s by exact `elementPath` before falling back to `originalText`, preventing repeated short lines like `"Yes."` from overwriting each other.
- **Unit Tests**: Added `findsReplaceCandidatesWithExactStructuralPaths` in `BookSearchEngineTest`.
- **Version**: `2.8.0` (`versionCode 20800`).

## [2.7.0]

### Phase 9.3 — One Book, One Pipeline (Search & Lookup on `:core:book`)
- **Added `BookSearchEngine` (`:core:book`)**: Searches the canonical `EditedBookDocument` directly using index-safe `String.indexOf(..., ignoreCase)` matching (safe against length-changing Unicode case folds), skipping `<head>`, `<title>`, `<style>`, `<script>`, `<svg>`, and preserving `firstFragmentId` when a matching block has an `id`.
- **Migrated In-Book Search (`runInBookSearch`)**: Replaced regex tag-stripping + separate `EpubTermExportEngine` search path in `ReaderSessionController` with `BookPipeline.run` + `BookSearchEngine.searchChapter`, so search finds edited prose across inline tags (`<em>`, `<strong>`), decodes HTML entities, protects `<pre>` blocks from term rules, and jumps to the matching block `fragmentId`.
- **Migrated Dictionary Lookup Chapter Count**: Moved `DictionaryLookupDialog`'s occurrence count in `ReaderHostRegions` off main-thread regex stripping onto `BookPipeline.run` + `BookSearchEngine.countOccurrencesInChapter` executed asynchronously on `dispatchers.io`.
- **Removed Dead Regex Strippers**: Deleted `TAG_STRIPPER_REGEX` and `WS_COLLAPSE_REGEX` from `ReaderSessionController.kt`.
- **Unit Tests**: Added `BookSearchEngineTest` covering edited-book matching, inline tag joining, HTML entity decoding, `<pre>` protection, `<head>`/`<style>`/`<script>` exclusion, and `firstFragmentId` preservation.
- **Version**: `2.7.0` (`versionCode 20700`).

## [2.6.0]

### Phase 9.2 — One Book, One Pipeline (Read Aloud on `:core:book`)
- **Read Aloud Speaks the Edited Book**: Wired `:core:book` into `:app` and migrated `OfflineTtsQueue` + `ReaderTtsAndProfileDelegate` off the legacy regex HTML stripper onto `BookPipeline.run`. Active paragraph edits and glossary term rules (global and book-scoped) are now read aloud in the exact order shown on screen without touching original EPUB files.
- **Speech-Clean Extraction**: Inline tags (`<em>`, `<strong>`) now join cleanly without splitting words, ruby annotations (`<rt>`, `<rp>`) and semantic `noteref` markers are omitted, footnote/endnote containers (`epub:type="footnote"`, `role="doc-footnote"`) are skipped, and full HTML5 entities decode cleanly.
- **Two-Pass D-1 Paragraph Edit Matching in `BookPipeline`**: Added optional `originalText` to `BlockOverride` and two-pass matching (`blockId` / `elementPath` first, then single-consume normalized `originalText` fallback) so earlier identical short lines like `"Yes."` cannot steal an exact path edit later in the chapter.
- **Compose Thread Safety**: Snapshots `paragraphEdits` and `glossary` rules on the caller thread before hopping to `dispatchers.io` for chapter parsing.
- **Unit Tests**: Added `pipelineUsesTwoPassSingleConsumeMatching` (`BookDocumentParserTest`) and `speaksEditedProseAndFiltersRubyNoterefsAndFootnotes` (`OfflineTtsQueueTest`).
- **Version**: `2.6.0` (`versionCode 20600`).

## [2.5.1]

### Phase B — Carried-Over Safeguards & Version Sync
- **README Download Section Sync (`DOC-1`)**: Updated the stale `v2.0.27` (`20027`) download links, APK filenames, version code, and repository layout label in `README.md`, and extended `scripts/check-version-sync.mjs` to enforce README download latest version, APK filenames, and `versionCode` in CI.
- **Bounded TXT/FB2 Import Reads (`BUG-9`)**: Replaced unbounded `sourceFile.readBytes()` in `PlainTextAndFb2ToEpubConverter` with `readFileBytesBounded` enforcing a `50 MB` limit both before reading and during streaming, with a new unit test (`boundedReaderRejectsOversizedFile`).
- **Audited Existing Safeguards**: Verified `N-6` (`writeWithCleanupGuard` deletes only after writing begins, mode `"wt"`), `POPUP` (`SelectionContextMenuCard` uses opaque `palette.surface`), and `SPEED` (`ReaderWebViewOwner` checks `stageACache` before ZIP reads).
- **Version**: `2.5.1` (`versionCode 20501`).

## [2.5.0]

### Phase 9.1 — One Book, One Pipeline (`:core:book`)
- Added the pure-Kotlin `:core:book` module backed by `org.jsoup:jsoup:1.24.1` (MIT) with offline in-memory HTML5-tolerant and strict XML parsing and exact UTF-16 source-position tracking (`SourceSpan`).
- Added canonical `BookDocument`, `BlockNode`, `SpokenBlock`, and deterministic SHA-256 `blockId` generation aligned to BookFlow's body-relative `tag[childIndex]/...` paths.
- Built `BookPipeline.run` modeling `Original -> Source override -> Paragraph edits -> Term rules -> Edited document` without mutating original chapter source and protecting `<pre>` blocks from term rules.
- Added speech-ready text extraction joining inline formatting cleanly without splitting words, stripping `<rt>`/`<rp>` ruby annotations, dropping semantic `noteref` markers, and skipping nested footnote/endnote containers.
- Added `BookDocumentParserTest` covering source-span slicing, broken HTML recovery, ruby/noteref speech filtering, block ID stability, pipeline ordering, and strict XML mode.

### Bug Fixes & Reader Polish
- **Keep User Typography Across Chapter Changes**: Removed automatic `withDetectedEpubCss(detected)` overwrite in `ReaderSessionController.onEpubCssInspected` so font size, weight, condense, and spacing survive chapter changes and restarts without turning off `followEpubCss`. `detectedEpubCss` is still updated so **Reset to EPUB** restores book values.
- **Indent Quoted Silence**: Updated `classifyParagraphIndent` in `textReplace.ts` so quote-wrapped punctuation-only lines like `“…”` and `“?!”` indent as dialogue while separators (`* * *`, `◇`, `———`) and centered lines stay unindented. Rebuilt `reader_runtime.js` (`75,896` bytes).
- **Left-Side Contents Panel & Reading System Bars**: Aligned `TocAndBookmarksDrawer` to `CenterStart` with right-side rounded corners, cutout-safe `Start` insets, slide-in animation and swipe-left dismiss, `420 dp` tablet width cap, 2-line title + `Chapter X of Y` header (dropping the redundant count line), header sort button next to Close, equal-width 4-tab bar with counts, and `>= 48 dp` chapter rows. Added `keepReadingBars` to `SystemBarPolicy.computeVisibility` so opening Contents alone keeps the reading system bar state (other overlays/dialogs/library unchanged).
- **BUG-13 Confirmed**: Verified `resolveAsyncRemeasureParams` / `preserveVerticalAnchor` and `onRendererCrashed` anchor restoration are already in place with no changes to paged mode.
- **Version**: `2.5.0` (`versionCode 20500`).

## [2.4.2]

### CI Fix — EPUBCheck 5.3 Validation on Bundled Corpus EPUBs
- Added the required `<meta property="dcterms:modified">` metadata element to `OEBPS/content.opf` in all three bundled test EPUBs (`01-literary-latin-ext.epub`, `02-stress-long-chapter.epub`, and `03-rtl-cjk-ruby.epub`).
- Declared `properties="svg"` on `ch1.xhtml` in `01-literary-latin-ext.epub/OEBPS/content.opf` for its inline `<svg>` diagram.
- **Version**: `2.4.2` (`versionCode 20402`).

## [2.4.1]

### CI Fix — Android Lint (`lintDebug`)
- Suppressed AndroidX's `RestrictedApi` false-positive on `PrototypeActivity.dispatchKeyEvent` (standard `Activity` override used for volume-key page turns).
- Enabled full lint text output to stdout in `android/app/build.gradle.kts` so CI prints every lint error immediately.
- **Version**: `2.4.1` (`versionCode 20401`).

## [2.4.0]

### Phase 8 — Safety, Cache Speed, Opaque Popups & CI Hardening
- **Opaque Reader Popups**: Made the selection menu, edge-swipe HUD toast, auto-scroll pill, and Read Aloud pill fully opaque (`palette.surface`) matching the opaque footnote popup and settings sheet.
- **Chapter Cache Lookup First**: `ReaderWebViewOwner` now checks `stageACache` **before** reading and decompressing HTML/XHTML bytes from the EPUB archive, eliminating redundant ZIP I/O on cache hits.
- **CI Hardening**: Added TypeScript typecheck (`bun run lint`) and Android lint (`lintDebug`) to `.github/workflows/android-ci.yml`, and made EPUBCheck validation errors fail the CI build instead of warning.
- **Docs Accuracy**: Synced file counts and version wording in `TECH_STACK.md` with the current repository.
- **Version**: `2.4.0` (`versionCode 20400`).

## [2.3.0]

### Phase 7.8 — Reliability & Storage Safeguards
- **Free-Space Checks Before Import & Export (`REL-2`)**: Added `requireSufficientFreeSpace` preflight checks before EPUB/TXT/FB2 import, custom font import, background texture import, modified EPUB export, backup export/restore, and image ZIP export. A low-storage phone now shows a clear plain-English message with required/available MB and changes nothing (never dumping a stack trace). Backups use a smaller `2 MB` cushion so users can still rescue their library when storage is tight.
- **Background Process-Death Panel Restore (`REL-1`)**: Fixed `openBookRecord` so startup auto-resume (`isStartupAutoResume = true`) preserves `rememberSaveable` states (`settingsSheetOpen`, `settingsTab`, `tocDrawerOpen`, `showGlossaryDrawer`, `lastSearchedQuery`) instead of wiping them out immediately after Android recreates the activity.
- **Previously Shipped in Phase 7.8**: `BUG-13` (vertical-mode anchor preservation across async remeasures and renderer kill) and `BUG-12` (resume breadcrumb logging + ordered state initialization before `activeBook`).
- **Version**: `2.3.0` (`versionCode 20300`).

## [2.2.0]

### Phase 7.7 — Tablets & Foldables
- **Centered Line Width Limit (`L-1`)**: Single-column reading width is now capped at `720px` and centered with balanced side gutters in both Vertical Scroll and Paged modes (including when horizontal text condense is active), keeping anchor hit-testing inside the text column and exact paged column stride.
- **Automatic Wide-Screen Two-Column Spread (`L-2`)**: `twoColumnOnWide` now defaults to `true` and activates automatically in paged mode on viewports `≥ 660px` whenever each column stays at least `280px` wide (tested across `600px`–`850px`). Narrower screens and large-margin configurations stay single-column automatically.
- **Adaptive Library Grid (`L-3`)**: Switched the bookshelf grid from fixed 2 columns to `GridCells.Adaptive(minSize = 152.dp)` so tablets and unfolded foldables display 3–6 columns while narrow phones keep 2 columns. Series section headers now span the full row (`maxLineSpan`).
- **Capped Reader Options Sheet (`L-4`)**: Capped the bottom **Reader Options** sheet width at `600.dp` centered on wide displays while remaining full-width on phones.
- **Version**: `2.2.0` (`versionCode 20200`).

## [2.1.0]

### Phase 7.6 — Backup Safety, Layout Control, Footnotes & Keep Screen On
- **Versioning**: Switched to `v2.x.y` (`x` increments for features/behavior changes, `y` for minor/CI fixes within a release).
- **Backup Last-Read Protection (`N-3`)**: Backup v3 now exports `lastReadAtMs` per book; restoring an older backup (or a legacy v2 backup missing timestamps) never overwrites a newer reading position while still merging additive stats and metadata (`dailySeconds`, `readingSeconds`, `category`, `series`, `tags`).
- **Keep Book's Layout Control (`F-9`)**: Changing font size, scale, weight, italic, underline, hyphenation, alignment, spacing, or importing a custom font no longer flips `followEpubCss` off — only the **Keep the book's layout** switch toggles it.
- **Safe Export Overwrites (`N-1`, `N-6`)**: `writeSafOutputStream` and MediaStore writes now open with `"wt"` truncate mode so overwriting a larger file cannot leave stale trailing bytes, and failure cleanup deletes the destination URI only after writing has actually started.
- **Footnote Reference Popups (`F-7`)**: Inline wrappers such as `<sup class="footnote-ref">` or `<span class="footnote-marker">` are now skipped when checking for an enclosing block note container so footnote popups and backlinks both fire reliably.
- **Keep Screen On (`AWAKE`)**: Added a **Keep Screen On** toggle in **Focus → Brightness & Reading Ruler** (`FLAG_KEEP_SCREEN_ON`), active only while reading a book and cleared automatically on the bookshelf.
- **Version**: `2.1.0` (`versionCode 20100`).

## [2.0.27]

### Font Screen Redesign, Editing Accuracy & Data-Safety Hardening
- **Two-Screen Font Picker (`Fonts in this book`)**:
  - Replaced the technical font-role table with a plain-English two-screen flow: **Fonts in this book** (showing `Keep the book's layout` defaulting to On, primary cards for `Story text`, `Chapter titles`, and `Chapter numbers` with real book-sample previews and `Original` / `Change` controls, a collapsible `Other text` section, and a `Use all original fonts` reset button that leaves size, spacing, and colors untouched) and a dedicated **font picker** sub-screen with a live `Original` / `New font` preview toggle, curated descriptions, and `More fonts and import`.
  - Never shows CSS selectors or class names (such as `.calibre`). Changing `Story text` writes a per-book role mapping without turning off `Keep the book's layout`.
  - Fixed body-role detection when books omit `body`/`p` CSS rules (via paragraph text coverage) and added chapter-title sample fallback text.
  - Fixed HTML-attribute escaping of double-quoted `font-family` names in `FontPreviewWebViewFactory`.
- **Inline Markup & Named HTML Entity Preservation (`BUG-1`, `BUG-2`)**:
  - Paragraph edits now diff and rewrite only changed text spans in both EPUB export (`EpubTermExportEngine`) and live WebView rendering (`readerRuntime.ts`), keeping `<em>`, `<strong>`, footnotes (`<a id="fn1" href="#n1">`), `<img/>`, and untouched entities intact.
  - Expanded named HTML entity decoding (`HtmlNamedEntities`) to ~170+ Latin-1, Latin-Ext, Greek, punctuation, arrow, and math entities so term matching works across entities like `&eacute;`.
- **Backup v3, Atomic Saves, Save Ordering & Stream Limits (`BUG-3`–`BUG-9`, `BUG-12`)**:
  - Upgraded backup format to **v3** (backward-compatible with v2): preserves `category`, `series`, `tags`, `fileSha256`, and per-book `bookProfiles`; saves unmatched book progress to `pending_backup_progress_v1.json`, reports restored/waiting counts, and applies waiting progress automatically when those books are imported later.
  - Hardened `LibraryRepository` and `BookProfileStore` atomic writes to `fd.sync()` and `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)` (with `REPLACE_EXISTING` fallback) without deleting the target file beforehand.
  - Added a serialized FIFO `ioWrite` dispatcher (`AppDispatchers.ioWrite`) so all repository and profile writes complete in exact order without blocking EPUB reads.
  - Bounded ZIP entry reads in `EpubEditingMoatEngine` via `ArchivePathGuard.readBoundedStream` and capped user-selected EPUB/TXT/FB2, backup restore, and custom texture stream reads.
  - Updated `openBookRecord` resume ordering so `chapterCount`, chapter/page indices, and breadcrumbs are set before switching the active book.
- **Vertical Scroll Anchor & Crash-Restore Fix (`BUG-13`)**:
  - Async remeasures after image transforms, font loading, and image load/error now preserve the visible text anchor in `VERTICAL_SCROLL` instead of passing `currentPage` (which scrolled to `currentPage * viewportHeight` and drifted downward across app switches and viewport height changes). Paged modes are unchanged.
  - Preserved vertical anchor state across `goToAnchor`, `applyStyle`, `resize`, and `scroll`; hardened `onRendererCrashed` to retain pending/saved anchors and ignore the single pre-restore `scrollY = 0` location event emitted before `goToAnchor` runs.
  - Raised the CI hard limit on `reader_runtime.js` from 72 KiB (`73,728` bytes) to 80 KiB (`81,920` bytes) per Phase 8 of the roadmap (keeping 64 KiB as the target).
- **UI Polish (`BUG-10`, `BUG-11`)**:
  - `ErrorDetailDialog` now shows a plain-English summary by default, moves raw technical details behind a toggle, and adds a **Copy details** button.
  - `SelectionContextMenuCard` now splits chips across two rows with editing actions (`Edit Para`, `Replace`, `Note`, `Copy`) on the top row so `Edit Para` is never clipped on narrow screens.
- **Version**: `2.0.27` (`versionCode 20027`).

## [2.0.26]

### Phases 2–6, Drop-Cap Overhaul, Bottom-Only Status Bar & Code Audit Fixes
- **Drop-Cap Overhaul**: Expanded detection across nested `@media`/`@supports` CSS `::first-letter` rules and inline span-based drop caps (`.dropcap`, `.drop-cap`, `.lettrine`, `.initial`, floated/oversized first child elements). Scoped CSS rules strictly to inline elements so `<p class="dropcap">` paragraphs are never scaled or broken. Normalized `padding`, `margin`, `width`, `min-width`, `text-indent`, and `letter-spacing` in **Clamp** mode, reset `font-family`/`vertical-align`/spacing cleanly in **Off** mode, and prevented first-line indentation on active drop-cap paragraphs.
- **Bottom-Only Status Bar**: Removed the Top Edge status bar placement option and camera-cutout top layout branch; `StatusBarConfig` now normalizes `positionTop = false` and keeps the centered mini status bar cleanly along the bottom edge.
- **Prose-Only First-Line Indentation**: Replaced blanket paragraph indent with `classifyParagraphIndent` (`data-bf-i="1"/"0"`), indenting body prose only while skipping ornaments/glyphs, scene separators, centered/right-aligned lines, headings, captions, blockquotes, and footnotes.
- **Code Audit Fixes**:
  - `OfflineTtsController`: Added active `utteranceId` guarding to ignore stale `onDone`/`onError` callbacks after `QUEUE_FLUSH` (prevents skipped paragraphs on Next/Prev/Speed/Pitch updates) and stopped permanently locking TTS if no offline voice was installed on first attempt.
  - `ReaderTtsAndProfileDelegate` & `ReaderSessionController`: Persisted merged global preferences (themes, status bar, gestures, shelf sort) alongside active per-book typography profiles using an isolated `Job` so debounced writes never cancel each other.
  - `readerRuntime.ts`: Scoped Condense counter-scale drop-cap selectors to inline elements so `<p class="dropcap">` is never shrunk or turned `inline-block`; compacted static CSS whitespace to stay comfortably under the 72 KiB runtime budget.
  - `OfflineImageWebpEncoder`: Ensured decoded source bitmaps are always recycled if `createScaledBitmap` throws.
- **Phase 6 — Major Features & Platform Upgrades**:
  - **Offline Read Aloud (TTS)**: In-process, zero-permission Android `TextToSpeech` restricted strictly to local offline voices, with play/pause/stop, prev/next paragraph, multi-chapter auto-advance, rate (`0.5x–2.0x`), pitch (`0.7x–1.5x`), sleep timer (`15/30/45/60 min` / `End of chapter`), audio focus, and headphone-disconnect pause.
  - **Per-Book Typography Profiles**: Atomic `.bak`-backed `BookProfileStore` keyed by normalized `fileSha256` with a **Per-Book Profile** card in **Visual**.
  - **TXT & FB2 → EPUB 3.3 Offline Import**: `PlainTextAndFb2ToEpubConverter` producing valid EPUB 3.3 ZIPs with FB2 `<binary>` image extraction and `OfflineImageWebpEncoder` WebP downscaling/re-encoding (`> 1600 px` / `> 128 KB`).
  - **Spine Chunking (Z-4) Planner & Docs**: Pure block-boundary `SpineChunkPlanner` with unit tests and `docs/architecture/SPINE_CHUNKING.md`.
  - **Android 16 (`targetSdk = 36`) & Predictive Back**: Updated `targetSdk = 36` and enabled `android:enableOnBackInvokedCallback="true"`.
- **Phases 2–5 Summary (bundled in v2.0.26)**:
  - **Phase 2**: Volume-key page turns, pinch-to-zoom font size, page-turn haptics, image long-press actions, offline Translate handoff, Hanging Punctuation, Word Spacing, Drop Caps, decoupled Ligatures, and 72 KiB runtime budget guard.
  - **Phase 3 (Editing Moat)**: Consistency Checker, pre-export Change Report, Provenance on tap, Book-Wide Find & Replace, Book Health Report, and offline Spell Check inside `ParagraphEditorDialog`.
  - **Phase 4 (Proof, Perf & Security)**: Replayable action log (`DiagnosticBreadcrumbs`), recovery & fuzz tests, 3-way schema-first bridge contract check, runtime DOM contract tests, golden EPUB export & EPUBCheck 5.3 CI gate, ART Baseline Profile, and CI security gate (`check-android-security.mjs`).
  - **Phase 5 (Architecture)**: Split `AppStateModels.kt`, `AppThemeAndInfoModals.kt`, and started `ReaderSessionController.kt` modularization (`ReaderTtsAndProfileDelegate.kt`), schema-first bridge contract, and architecture docs.
- **Version**: `2.0.26` (`versionCode 20026`).

## [2.0.25]

### Phase 1 Interface, Regression Fixes, SAF Safety & Archive Cleanup
- **Condense Control (`G-6`)**: Universal glyph-width scale (`75%–125%`, step `5%`) across bundled, imported custom, and publisher fonts, with counter-scaled media/ornaments and exact paged scroll-width math.
- **Five Regression Fixes**:
  - Restricted image background transparency to white backgrounds so dark shadows stay intact.
  - Restored horizontal page-margin obedience for inline images.
  - Fixed horizontal paged mode layout width breakage.
  - Centered the bottom reading status bar's middle label accurately.
  - Reduced vertical scroll choppiness/lag around inline images.
- **Phase 1 — Interface & Library Overhaul**:
  - Split and regrouped settings into six focused tabs (`Visual`, `Themes`, `Status`, `Focus`, `Gestures`, `Misc`), extracting `SettingsVisualFontPicker.kt` and decomposing `ThemeSettingsTab` so every settings file stays under 800 lines.
  - Added a sticky Status Bar Preview on the `Status` tab and unified the canonical `Font Weight` control (`400`/`500`/`700` quick presets, removing the duplicate bold toggle).
  - Upgraded the library with sorting (`Recent`, `Title`, `Author`, `Progress`, `Series`), optional `Group by Series`, multi-select batch export/removal, total storage readout, upgraded navigation drawer, Quick Help, `BuildConfig.VERSION_NAME` in About, and accessibility labels on icon-only buttons.
- **Footnote Popup (`F-7`), Paged Resize (`F-8`) & Dead Branch (`F-1`)**:
  - Added `isSemanticNoteref` and started `NOTE_CONTAINER_SELECTOR` lookup from `link.parentElement?.closest(...)` so `class="footnote-btn"` / `id="footnote-ref-..."` links open popups instead of scrolling.
  - Preserved visible leaf-block anchors during debounced viewport resizes in paged modes.
  - Removed the unreachable `'dark'` pixel-erasure branch from `transformTextImagePixels`.
- **SAF & MediaStore Write Safety (`V-2`)**:
  - Added `writeSafOutputStream` in `ReaderActivityHelpers.kt` (cleaning up failed documents via `DocumentsContract.deleteDocument`) across all four SAF export call sites in `ReaderSessionController.kt`, and deleted stranded `IS_PENDING = 1` MediaStore rows on failure.
- **Archive & CI Hygiene (`R-4`)**:
  - Deleted `old-bookflow/` (preserved at git tag `v1-legacy`) and repointed `bookflowShowcase.ts` and `README.md` references.
  - Restricted `.github/workflows/release-apk.yml` `push.tags` to `v[0-9]*.[0-9]*.[0-9]*`.
- **Version**: `2.0.25` (`versionCode 20025`).

## [2.0.24]

### G-6 Condense (Glyph-Width Scale) & V-1 Dead Code Removal
- **Condense Control (`G-6`)** (`BookModels.kt`, `AppStateModels.kt`, `BundledFontCatalog.kt`, `FontPreviewWebViewFactory.kt`, `ReaderSettingsSheet.kt`, `paginationMath.ts`, `readerRuntime.ts`, `reader_runtime.js`):
  - Added `condensePercent: Int = 100` (`75..125`, step `5`) and shared `normalizeCondensePercent(value: Int)` helper.
  - Implemented the universal two-step CSS transform (widen layout box by `1 / scale`, visually compress via `transform: scaleX(scale)` with `transform-origin: left top`) so Condense works on **all** fonts (bundled static, variable, imported custom, and publisher fonts).
  - Counter-scaled images, SVGs, media, drop caps, and decorative ornaments with clamped `max-width` to prevent squashing or clipping.
  - Scaled `column-width`, `column-gap`, and horizontal margins by `1 / scale` in paged multi-column mode and adjusted `measureAndReportLayout` (`computeScaledColumnScrollWidth`) so page counts stay exact.
  - Added `condensePercent` to `hasWebViewStyleChangeFrom` for anchor preservation and to `FontPreviewWebViewFactory` for live preview fidelity.
- **Dead Code Removal (`V-1`)** (`paginationMath.ts`, `paginationMath.test.ts`):
  - Deleted unused `ControlledLayoutKeyInput` and `buildControlledLayoutSignature` left behind from retiring `PROTO_B_CONTROLLED_LAYOUT`, replacing the dead test with unit tests for `computeCondenseLayoutSpec` and `computeScaledColumnScrollWidth`.
- **Runtime Bundle & Tests**:
  - Rebuilt `reader_runtime.js` (`65,671` bytes) and added unit tests in `paginationMath.test.ts` and `UiAndLibraryModelTest.kt`.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.24` (`versionCode 20024`).

## [2.0.23]

### Retire Controlled Layout Engine, Config-Cache Fix & v2.0.22 Benchmarks
- **Retired `PROTO_B_CONTROLLED_LAYOUT`** (`BookModels.kt`, `AppStateModels.kt`, `ReaderWebViewOwner.kt`, `ReaderSessionController.kt`, `paginationMath.ts`, `readerRuntime.ts`, `reader_runtime.js`, `PHASE1_DEVICE_PROTOCOL.md`, tests):
  - Removed the enum case, Kotlin switch arms, UI/benchmark selector entry (via `PaginationMode.entries`), TypeScript CSS path, `collectControlledLineBoxes`, `applyControlledPageSlice`, `bfChapterEnterOpacity`, and layout-signature plumbing.
  - Added `PaginationMode.fromWireName(...)` to silently migrate any saved `"PROTO_B_CONTROLLED_LAYOUT"` preference to `PROTO_A_NATIVE_SCROLL` on load (plus runtime fallback), with regression tests in `UiAndLibraryModelTest.kt`.
  - Rebuilt bundled `reader_runtime.js` (`63,427` bytes).
- **Gradle Configuration Cache Signing Guard** (`android/app/build.gradle.kts`):
  - Replaced the script-capturing `doFirst` closure with `VerifyReleaseSigningTask` wired via `dependsOn` using plain `String`/`Boolean` inputs and `doNotTrackState`.
- **Committed `v2.0.22` Benchmark Report** (`docs/testing/BENCHMARKS_v2.0.22.md`):
  - Recorded all 7 Xiaomi M2103K19I runs (`CURL`, `COVER`, `VERTICAL_SCROLL`) and the `v2.0.21 → v2.0.22` delta.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.23` (`versionCode 20023`).

## [2.0.22]

### Transition Frame-Loop Fix, Batch 6 Gaps & Benchmarks
- **Zero-Allocation Transition Draw Loop** (`PageTransitionCoordinator.kt`):
  - Removed `LAYER_TYPE_HARDWARE` from `TransitionOverlayView`, eliminating redundant per-frame offscreen GPU FBO copies on full-screen invalidation.
  - Replaced per-frame `LinearGradient` allocations in `SLIDE`, `COVER`, and `CURL` with reusable unit-width shaders transformed via `Matrix`, and switched the second snapshot slot to lazy allocation only when slot 0 is actively in use.
- **Gradle Configuration Cache (`C-1`)** (`android/gradle.properties`, `android/app/build.gradle.kts`):
  - Enabled `android.nonFinalResIds=true` and `org.gradle.configuration-cache=true`.
  - Switched `BOOKFLOW_VERSION_*` and signing lookups to `providers.environmentVariable(...)` and replaced `gradle.taskGraph.whenReady` with configuration-cache-safe `tasks.configureEach { doFirst { ... } }`.
- **Edge-to-Edge IME Insets (`Y-4`)** (`PrototypeActivity.kt`):
  - Wrapped `BookFlowAppRoot()` in `Box(modifier = Modifier.fillMaxSize().imePadding())` so text inputs stay visible above the soft keyboard under edge-to-edge rendering.
- **Responsive WebP Screenshots (`S-1`)** (`public/screenshots/webp/`, `src/data/bookflowShowcase.ts`, `src/components/ScreenshotGallery.tsx`):
  - Generated 28 responsive WebP files (`811.7 KB` total across all widths vs `2,132.7 KB` originals), wired `srcSet`/`sizes`, explicit dimensions, and `decoding="async"` with original PNG/JPG fallback.
- **Bundled Font Pruning (`R-3`)** (`android/reader/style/src/main/assets/fonts/`, `font-manifest.json`, `BundledFontCatalog.kt`):
  - Removed `noto-sans-latin-ext-wght-normal.woff2`, `noto-sans-latin-ext-wght-italic.woff2`, `opendyslexic-latin-400-italic.woff2`, and `opendyslexic-latin-700-italic.woff2` (**585,684 bytes / ~572 KB saved**); kept all 11 families and all serif `latin-ext` subsets (`50` files, `1,956,312` bytes total).
- **Committed Benchmark Report** (`docs/testing/BENCHMARKS_v2.0.21.md`):
  - Added all 6 Xiaomi M2103K19I runs (`CURL` and `COVER` across `PROTO_A_NATIVE_SCROLL`, `PROTO_A_JS_SCROLL`, and `PROTO_B_CONTROLLED_LAYOUT`) with root-cause analysis and engine recommendation.
- **Still Blocked / Deferred**:
  - `R-4` (`old-bookflow/` removal requires tagging `v1-legacy` in git first) and `Z-4` (oversized spine chunking deferred).
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.22` (`versionCode 20022`).

## [2.0.21]

### Batch 6 Under-the-Hood Hardening (No Visual Changes)
- **Single-Pass Chapter Sanitizer Pre-Scan (`E-3`)** (`XhtmlPreparedDocument.kt`, `EpubSecurityAndParserTest.kt`):
  - Replaced repeated full-document `contains(..., ignoreCase = true)` checks in `sanitizeStageA` with a single linear-time `scanStageACandidates` pass and skipped redundant `HEAD_SELF_CLOSING_REGEX` when no `/>` token exists. CSP, nonce, session binding, and sanitization semantics are unchanged.
- **Cached Config & Font Metadata (`C-1`)** (`ReaderActivityHelpers.kt`, `BundledFontCatalog.kt`):
  - Cached `config_screenBrightnessSettingMaximum`, parsed `licenses/fonts/font-manifest.json`, bundled OFL license texts, and the default `ReaderStyleEngine.buildFontFaceCss()` output.
- **Dual Page-Turn Snapshot Surfaces (`E-1`)** (`PageTransitionCoordinator.kt`):
  - Replaced the single `reusableBitmap` with a pre-allocated 2-slot `snapshotPool` and a single reusable `captureCanvas`, tracking active animation/drag/pending-chapter bitmaps so overlapping transitions do not overwrite or reallocate live surfaces.
- **Keyboard & IME Behaviour (`Y-4`)** (`AndroidManifest.xml`, `InputPriorityEngine.kt`, `ReaderContainer.kt`, `ControllerInputTest.kt`):
  - Added `android:windowSoftInputMode="adjustResize"` and `keyboard` to `android:configChanges` on `PrototypeActivity`.
  - Added `InputPriorityEngine.shouldInterceptHardwareKey` so hardware keys pass through when overlays/dialogs are open or `Ctrl`/`Alt`/`Meta` modifiers are held, while still consuming matching `ACTION_UP` events when `ACTION_DOWN` triggered a reader action.
- **Deferred / Blocked Batch 6 Items**:
  - `S-1` (site screenshots), `R-3` (font subsetting — missing `fonttools`/`pyftsubset`), `R-4` (`v1-legacy` git tag + `old-bookflow/` removal — no `.git` available in workspace), and `Z-4` (oversized spine chunking — deferred as it impacts spine indices, anchors, and pagination slicing).
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.21` (`versionCode 20021`).

## [2.0.20]

### Font Panel Polish & Numeric First-Line Indent (Pre-Batch-5)
- **Book Font Roles Above Catalogue (`U-1`)** (`ReaderSettingsSheet.kt`):
  - Reordered the expanded Font Family panel so **Book Font Roles** render above the eleven-font catalogue and custom fonts.
- **Clearer Role Actions & Instant Previews (`U-2`, `U-3`)** (`AppStateModels.kt`, `ReaderSettingsSheet.kt`):
  - Renamed role action buttons to **Book's font**, **Use body font**, and **Change…**.
  - Added pending role mapping state in the panel so previews update immediately from the pending action, with a reliable body-font fallback.
- **Decorative Role Grouping & Exclusion (`U-4`)** (`EpubFontRoles.kt`, `AppStateModels.kt`, `ReaderSettingsSheet.kt`, `EpubSecurityAndParserTest.kt`, `UiAndLibraryModelTest.kt`):
  - Added `isDecorative` on `EpubFontRole`, renamed the label from `Ornament` to `Decorative`, sorted decorative roles last, and excluded them from body mapping both in the UI and in `buildFontRoleOverridesJson`.
- **Numeric First-Line Indent (`D-5`)** (`BookModels.kt`, `AppStateModels.kt`, `BundledFontCatalog.kt`, `MigrationJournalAndBuilder.kt`, `ReaderSettingsSheet.kt`, `paginationMath.ts`, `readerRuntime.ts`, tests):
  - Replaced boolean `indentFirstLine` with float `indentFirstLineEm` and **0 / 1 / 2 / 3 em** chips (`0` = off), migrating legacy `true` → `1.5 em` and `false` → `0`.
  - Updated `ControlledLayoutKeyInput` so indent changes invalidate memoized page breaks cleanly.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.20` (`versionCode 20020`).

## [2.0.19]

### G-3 Build-Review Fixes (Per-Role Font Mapping & Preview)
- **Offline Font Preview Virtual Origin (`D-2`)** (`FontPreviewWebViewFactory.kt`, `FontPreviewWebView.kt`, `UiAndLibraryModelTest.kt`):
  - Replaced `loadDataWithBaseURL` with virtual-origin `loadUrl` interception (`/_app/preview/<version>`) returning an HTTP `Content-Security-Policy` header and `204` for `/favicon.ico`, matching `ReaderWebViewOwner` and fixing broken-resource placeholders.
  - Served bundled, custom, and publisher `@font-face` CSS via same-origin stylesheet endpoints (`/_app/preview-*-fonts.css`) with `font-display: swap;` so previews paint immediately without hitting `data:` URL size limits.
- **Role Precedence, Heading Protection & Labels (`D-4`)** (`EpubFontRoles.kt`, `textReplace.ts`, `readerRuntime.ts`, `textReplace.test.ts`, `EpubSecurityAndParserTest.kt`):
  - Stopped forcing `--bf-font-family` on `h1`–`h6` when publisher styles remain enabled and emitted `fontRoleOverrideCss` after prose and heading rules in both typography branches.
  - Updated `buildFontRoleOverrideCss` to emit body roles before specific roles and drop selectors claimed by specific non-body roles; fixed `scopeRoleSelector` for qualified `html.<class>` and `body.<class>` selectors.
  - Tightened `inferRoleLabel` so `body.titlepage` is not mislabeled `Headings` and ornament/chapter-end selectors label as `Ornament`.
- **Scrollbar Gutter Stability (`D-3`)** (`readerRuntime.ts`):
  - Added `scrollbar-width: none`, `scrollbar-gutter: stable`, and hidden WebKit scrollbars on Vertical Scroll so toggling between Vertical Scroll and Horizontal Paged keeps the content box width identical.
- **Version Bump (`D-1`)** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.19` (`versionCode 20019`).

## [2.0.18]

### Ordered Gallery, Font Overrides & Polish (Pre-Batch-5)
- **Position-Based Image Gallery (`G-1`)** (`EpubStreamingParser.kt`, `BookDrawers.kt`, `ImageGalleryModal.kt`, `ReaderStateHolders.kt`, `PrototypeActivity.kt`, `EpubSecurityAndParserTest.kt`):
  - Added `EpubImageRef` and lazily cached `EpubArchiveSession.buildImageGalleryIndex()` (zero work added to book open), percent-decoding and resolving paths in spine reading order with first-occurrence-wins deduplication, TOC chapter labels (fallback `Section N`), and a trailing **"Not in the text"** group for unreferenced images.
  - Wired **"Go to chapter"** actions across both the drawer grid and lightbox modal, plus unit tests covering duplicates, unreferenced images, percent-encoding, and subdirectories.
- **Font Selection Preserves Book Styles (`G-2`)** (`ReaderSettingsSheet.kt`, `PrototypeActivity.kt`, `textReplace.ts`, `readerRuntime.ts`):
  - Removed `usePublisherStyles = false` mutations from bundled/custom font pickers and font import; renamed the explicit toggle to **"Use the book's styles"**.
  - Added `buildProseFontOverrideCss` targeting `p, li, dd, blockquote` with `!important` even when publisher styles remain enabled.
- **Typography Overrides on Publisher-Declared Books (`G-5`)** (`textReplace.ts`, `textReplace.test.ts`, `readerRuntime.ts`):
  - Added `shouldTagAlignBody` tagging prose blocks that match `body`'s computed alignment (`data-bf-align-body="1"`) while preserving headings, centered, and right-aligned blocks.
  - Added `buildHyphenationCssRules` emitting `!important` on prose while excluding `pre`, `code`, `.mono`, `.bx-terminal`, `.pl-mono`, and `.chatlog`, and applied font smoothing declarations inside the `!preservePubTypography` prose rule.
- **Font Import Hardening & Library Fonts Modal (`G-4`)** (`PrototypeActivity.kt`, `BookshelfScreen.kt`, `AppThemeAndInfoModals.kt`, `ReaderStateHolders.kt`):
  - Switched font picker launch to font MIME types + `application/octet-stream`, validated extensions (`.ttf`, `.otf`, `.woff`, `.woff2`), enforced a 30 MB cap before reading bytes (keeping `isValidFontBinary`), and added a library-level **Fonts** drawer entry opening `CustomFontsModal`.
- **Diagnostics, Debug Gate & UI Polish (`N-9`, `V-3`, `N-7`)** (`DiagnosticReports.kt`, `DiagnosticReportsTest.kt`, `BookFlowApplication.kt`, `AppThemeAndInfoModals.kt`, `BookshelfScreen.kt`, `docs/testing/BENCHMARKS_v2.0.17.md`):
  - Split `REASON_LOW_MEMORY` into `LOW_MEM_PREFIX = "lowmem-"` with a quieter low-memory exit line in `AboutBookFlowModal` and real display refresh rate in `buildReportHeader`.
  - Gated **Developer Benchmark HUD** in `LibrarySettingsModal` behind `BuildConfig.DEBUG`.
  - Replaced hardcoded `"v2.0 Native Reader"` with `BuildConfig.VERSION_NAME`, displayed the readable theme preset name in the drawer, and committed the v2.0.17 transition benchmark results.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.18` (`versionCode 20018`).

## [2.0.17]

### Observability, Self-Checks & Crash Reports (Batch 4)
- **Shared Report Writer & Breadcrumbs** (`DiagnosticReports.kt`):
  - Added pure-Kotlin `DiagnosticBreadcrumbs` (30-entry ring buffer) and `DiagnosticReportWriter` (schema v1 JSON + Markdown summaries, atomic writes, retains newest 5 reports per kind, never deletes on read).
- **Application-Level Crash Capture & Exit Info (`8.7`)** (`BookFlowApplication.kt`, `AndroidManifest.xml`, `PrototypeActivity.kt`):
  - Installed uncaught exception handler before any activity runs, recorded API 30+ `ApplicationExitInfo` exits (ANR, native crash, low-memory kill, crash), and added breadcrumbs for `style_apply`, `chapter_open`, `export_start`, and `renderer_crash`.
  - Stopped deleting `last_crash.txt` on startup read (tracked via `last_crash_seen_ts.txt`).
- **Self-Checks & Guarded Harness (`8.1`–`8.4`)** (`DiagnosticsHarness.kt`, `AppThemeAndInfoModals.kt`, `PrototypeActivity.kt`):
  - Added read-only self-checks (`backup_recovery`, `sanitized_output`, `anchor_round_trip`, `export_validity`, `page_count_stability`) and guarded benchmark runner with warm-up pass, scenario timeout, abort-on-touch flag, and `J-2` theme-toggle assertion.
  - Added debug-gated **Run Self-Checks (Debug)** trigger, retained crash-report list with `FileProvider` share actions (`shared_assets/diagnostics/`), and the zero-network privacy notice in `AboutBookFlowModal`.
- **Tests** (`DiagnosticReportsTest.kt`):
  - Added JUnit tests for ring buffer capacity/order, JSON/Markdown escaping, retention pruning, and non-destructive reads.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.17` (`versionCode 20017`).

## [2.0.16]

### Streaming Reads & State Holders (Batch 3)
- **Finished Streaming Archive Reads (`P-2`)** (`EpubStreamingParser.kt`, `ReaderWebViewOwner.kt`, `BookFlowBitmapCache.kt`, `BookDrawers.kt`, `ImageGalleryModal.kt`, `PrototypeActivity.kt`):
  - Added `EpubArchiveSession.openEntryStream(...)` returning a zip-bomb-guarded `FilterInputStream` that retains a session lease and releases it idempotently on `close()`, falling back to `readEntryBytes` for obfuscated, oversized, missing, or closed entries.
  - Streamed non-XHTML, non-obfuscated resources directly into `WebResourceResponse` in `ReaderWebViewOwner`.
  - Added two-pass `BookFlowBitmapCache.decodeSampledStream(...)` using `BitmapFactory.decodeStream` and wired `openImageStream` into `TocAndBookmarksDrawer`, `ImageGalleryModal`, and `EpubLazyThumbnail`.
- **State Holders Extraction (`A-1` step 1)** (`ReaderStateHolders.kt`, `PrototypeActivity.kt`):
  - Moved the 63 root Compose state properties, `ReaderUiRefs`, and `NoteDraftState` / `FootnotePopupState` / `ParagraphDraftState` into `@Stable` `LibraryState`, `SettingsDraft`, and `ReaderUiState` classes with zero behavior change and optional initial parameters ready for `A-5` (`rememberSaveable`).
- **Tests** (`EpubSecurityAndParserTest.kt`):
  - Added `openEntryStreamStreamsAndReleasesLeaseIdempotently` covering exact streamed bytes after owner close, oversized cap fallback (`null`), double-close idempotency, and closed-session rejection.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.16` (`versionCode 20016`).

## [2.0.15]

### Performance, Safety & Export Parity (Batch 2)
- **Timing Marks (`E-2`)** (`PerfRecorder.kt`, `ReaderWebViewOwner.kt`, `readerRuntime.ts`):
  - Added `lastChapterPrepareMs`, `lastChapterSanitizeMs`, `lastChapterInjectMs`, `lastChapterCacheHit`, and `lastLayoutCacheHit` to `PerfRecorder` and `FrameLatencySnapshot` with reset handling.
- **Stage A / Stage B Chapter Preparation Split & LRU Cache (`Z-5`)** (`XhtmlPreparedDocument.kt`, `ReaderWebViewOwner.kt`):
  - Split `sanitizeAndPrepare` into cache-safe `sanitizeStageA` (no sessionId/nonce/base/style inputs) and per-load `injectRuntimeEnvelope` (fresh sessionId, CSP nonce, base href, and bundled font CSS).
  - Added a bounded 4-entry LRU cache for Stage A keyed by archive SHA-256, safe path, and language; cleared on `bindArchiveSession`, `onTrimMemory`, and `destroy`.
- **Layout-Only Signature Key (`J-2`)** (`paginationMath.ts`, `readerRuntime.ts`):
  - Added `buildControlledLayoutSignature` excluding visual-only fields (colors, theme, shadow, smoothing) so unchanged `PROTO_B_CONTROLLED_LAYOUT` style updates reuse cached page breaks without re-walking `getClientRects()`.
  - Invalidates automatically on layout input changes, content/edit/annotation/glossary updates, font load, and image settle.
- **Ref-Counted Archive Leases (`P-2`)** (`EpubStreamingParser.kt`, `ReaderWebViewOwner.kt`, `EpubTermExportEngine.kt`, `PrototypeActivity.kt`):
  - Added atomic `retain()`, `release()`, `useRetained()`, `activeLeaseCount()`, and idempotent `close()` to `EpubArchiveSession` so closing/switching books defers closing `ZipFile` until active readers finish.
- **Shared Single-Consume Paragraph Edit Spec (`D-1`)** (`EpubTermExportEngine.kt`, `textReplace.ts`, `readerRuntime.ts`):
  - Unified exporter and runtime matching under one tested precedence order: exact `elementPath` -> `occurrenceIndex` -> first unconsumed normalized text match, consuming each edit at most once.
  - Hoisted `BODY_OPEN_REGEX` constant in `EpubTermExportEngine`.
- **Tests**: Added unit tests across `PerfRecorderStressTest.kt`, `EpubSecurityAndParserTest.kt`, `EpubTermExportTest.kt`, `textReplace.test.ts`, and `paginationMath.test.ts`.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.15` (`versionCode 20015`).

## [2.0.14]

### Bug Fixes (`N-2` Margin-Scale Toggle)
- **Preserve Reading Anchor Across Reflows** (`PrototypeActivity.kt`, `ReaderWebViewOwner.kt`, `readerRuntime.ts`, `paginationMath.ts`):
  - Snapshotted `lastAnchor` into `uiRefs.pendingAnchorRestoreTarget` at the moment of layout-changing `updateAndApplyPrefs` updates (and renderer crashes), and replayed it in `onLayoutMeasured` ahead of `PROTO_A_NATIVE_SCROLL`.
  - Added ephemeral `align: "start"` handling on `goToAnchor` so Vertical Scroll anchor restores preserve the block's top offset instead of calling `scrollIntoView({ block: 'center' })` (which previously ratcheted reading position upward on repeated toggles).
  - Captured pre-style visible anchor offset inside `applyStyle` in `readerRuntime.ts` for both Vertical Scroll (delta restoration) and paged modes (`findPageIndexForBreakOffset` / column left offset).
- **Skip No-Op Style Re-Applies** (`BookModels.kt`, `BundledFontCatalog.kt`, `AppStateModels.kt`):
  - Extracted shared `scaleMarginPx(...)` helper into `:core:model`.
  - Updated `AppReaderPrefs.hasWebViewStyleChangeFrom` to compare effective scaled margins so toggling `scaleMarginsWithFont` at `100%` scale or when rounded margins match persists without bumping `styleVersion` or triggering a re-measure.
- **Regression Tests** (`LibrarySafetyChainTest.kt`, `paginationMath.test.ts`):
  - Added Kotlin tests for no-op `scaleMarginsWithFont` toggles and `scaleMarginPx` clamping.
  - Added JS runtime test covering 10 consecutive toggles on page 7 of a 19-page chapter asserting unchanged page index and first visible text.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.14` (`versionCode 20014`).

## [2.0.13]

### Tests, Hardening & Polish (Batch 1)
- **Safety-Chain Unit Tests (`N-3`)** (`LibrarySafetyChainTest.kt`):
  - Added tests for `.bak` generation, `.corrupt-<timestamp>` quarantine, corrupt-primary fallback to `.bak` (prefs & library), corrupt-without-backup quarantine, missing-primary recovery from `.bak`, and `scaleMarginsWithFont` migration defaults.
- **Adversarial Sanitizer Test Table (`N-5`)** (`EpubSecurityAndParserTest.kt`):
  - Added table-driven coverage for `title="a>b"` with `onclick=`, unclosed tags at EOF, HTML comments containing markup, CDATA sections, literal `<pre>`/`<code>` samples, real `onclick` on `<pre>`, unescaped `<script>` inside `<pre>`, processing instructions, and OPF `lang` injection/validation.
- **Social Share Preview Image (`S-7`)** (`index.html`):
  - Added `og:image`, `og:image:width`, `og:image:height`, and `twitter:image` pointing to `pwa-512x512.png` (`og:url` and canonical link were already present).
- **Remove Unused `@` Alias (`S-8`)** (`vite.config.ts`, `tsconfig.json`):
  - Removed the unused `@` alias from `vite.config.ts` (along with unused `path`/`fileURLToPath`/`ROOT_DIR`) and removed the matching unused `paths` entry from `tsconfig.json`.
- **Zero-Regex Term Occurrence Counter (`A-3`)** (`PrototypeActivity.kt`):
  - Replaced the single remaining dynamic inline `Regex` in `DictionaryLookupDialog` lookup counting with an `indexOf(term, fromIdx, ignoreCase = true)` loop.
- **Eliminate False-Positive Inline-Event Pre-Checks (`N-6`)** (`XhtmlPreparedDocument.kt`):
  - Required `=` after the attribute name in `hasInlineEventCandidate` (and marked it `internal` for direct unit testing) so ordinary English prose (`one`, `only`, `once`) skips the tag scanner.
- **Non-Breaking `scaleMarginsWithFont` Flag (`N-2`)** (`AppStateModels.kt`, `BookModels.kt`, `BundledFontCatalog.kt`, `ReaderSettingsSheet.kt`):
  - Added `scaleMarginsWithFont: Boolean` defaulting `true` for fresh installs and `false` when absent in migrated JSON so existing readers' margins do not shift silently; exposed as a toggle under **Font Scale** in Visual settings.
- **Stable Lazy List Keys & Hoisted Grid Chunking (`A-4`)** (`BookDrawers.kt`, `ReaderSettingsSheet.kt`, `ReaderScreen.kt`, `ImageGalleryModal.kt`):
  - Added stable keys to `displayToc`, `displaySpine`, `imagePathPairs`, `sizes`, `searchMatches`, and `visiblePathPairs`, and hoisted `.indices.toList().chunked(2)` into `remember(...)`.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.13` (`versionCode 20013`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.12]

### Added & Improved
- **True Page-Scale Font Scaling (`V-1`)** (`BundledFontCatalog.kt`):
  - Scaled `marginHorizontalPx`, `marginVerticalPx`, `marginLeftPx`, `marginRightPx`, `marginTopPx`, and `marginBottomPx` by `settings.fontScale` (clamped `0..120px`) when `fontScale != 1.0f`.
- **EPUB 3.4 Spine Conformance Metadata (`P-5`, `P-6`)** (`BookModels.kt`, `EpubStreamingParser.kt`):
  - Added `linear: Boolean = true` to `SpineItem` parsed from `<itemref linear="no">`.
  - Added `pageProgressionDirection: String = "ltr"` to `BookManifest` parsed from `<spine page-progression-direction="rtl|ltr">`.
  - Intentionally additive only — chapter indices and saved anchors remain unchanged.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.12` (`versionCode 20012`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.11]

### Optimized & Fixed
- **Skip Redundant EPUB Re-Hashing on Open (`P-1`)** (`AppStateModels.kt`, `EpubStreamingParser.kt`, `PrototypeActivity.kt`):
  - Persisted `fileSha256` on `LocalBookRecord` (optional default `""`, backward-compatible JSON) and added `knownSha256: String? = null` to `EpubStreamingParser.openSession(...)` to skip full-file SHA-256 reads on subsequent opens.
- **Restore Reading Anchor on Renderer Crash (`W-1`)** (`PrototypeActivity.kt`):
  - Set `pendingTargetPage = null` and `uiRefs.pendingAnchorRestoreOnLayout = lastAnchor != null` inside `onRendererCrashed` so recovery restores the reader's last position instead of jumping to the chapter start.
- **OPF Language Injection & Tag-Scoped HTML Sanitization (`Z-1`, `W-2`)** (`XhtmlPreparedDocument.kt`, `ReaderWebViewOwner.kt`):
  - Passed `archive.manifest.language` into `XhtmlPreparedDocument.sanitizeAndPrepare(...)` and injected a validated `lang="..."` attribute onto `<html>` when absent so Chromium hyphenation selects the right dictionary.
  - Scoped inline-event (`on*=`) and `javascript:`/`vbscript:` stripping strictly to HTML opening tags so literal code examples inside `<code>`/`<pre>` text content are preserved while real malicious attributes remain blocked.
- **Dedicated `RGB_565` Preset Texture Cache & Off-Main-Thread Blur (`M-2`, `B-3`)** (`UiTheme.kt`):
  - Replaced shared `ARGB_8888` cover-cache storage for procedural textures with a dedicated 2-entry `RGB_565` `LruCache`, and baked a 2-pass separable box blur off the main thread (`Dispatchers.Default`) instead of applying runtime `Modifier.blur` on preset textures.

## [2.0.10]

### Security, Safety & Hygiene
- **Offline Backup & FileProvider Hardening (`Y-1`, `Y-5`, `Y-6`)** (`AndroidManifest.xml`, `file_paths.xml`, `PrototypeActivity.kt`):
  - Set `android:allowBackup="false"` so private books and edits are not auto-uploaded to cloud backup.
  - Narrowed `file_paths.xml` strictly to `cacheDir/shared_assets/` and `cacheDir/shared_chapters/`.
  - Added `clipData = ClipData.newRawUri(null, uri)` to `shareBytesViaFileProvider`.
  - Kept all three external-EPUB `ACTION_VIEW` intent filters intact (Filter 3 matches `type == null` extension-only `.epub` URIs in AOSP).
- **Atomic Exports & Recoverable JSON Storage (`D-3`, `D-4`, `D-6`, `D-7`, `M-6`)** (`PrototypeActivity.kt`, `EpubTermExportEngine.kt`, `LibraryRepository.kt`):
  - Streamed modified EPUB exports to a temp file in `cacheDir` before copying to the SAF destination, deleting the temp file in `finally`.
  - Unconditionally wrote stored `mimetype` (`application/epub+zip`) first when exporting EPUBs whose source archive lacked one, and added `pre`/`code` to `SKIP_TAGS`.
  - Added `.bak` backup copies in `writeAtomic`, fallback reads + `.corrupt-<timestamp>` quarantine in `readJsonWithBackup`, and scoped `lastWrittenContent` dedupe retention strictly to `prefsFile` and `glossaryFile`.
- **Media MIME Types & Hoisted Regexes (`W-3`, `A-3`)** (`VirtualOriginConfig.kt`, `LibraryRepository.kt`, `PrototypeActivity.kt`):
  - Added `.jp2`, `.tif`/`.tiff`, `.mp3`, `.m4a`, `.oga`/`.ogg`, and `.mp4` MIME mappings.
  - Hoisted remaining inline regex allocations into companion constants.
- **Repository, CI & Showcase Hygiene (`R-1`, `R-2`, `J-4`, `C-2`, `C-4`, `S-7`, `S-8`)** (`README.md`, `.github/workflows/*.yml`, `vite.config.ts`, `src/main.tsx`, `index.html`):
  - Removed unused duplicate `docs/screenshots/` and `android/licenses/fonts/` (keeping `latin-ext` fonts and `old-bookflow/` intact).
  - Removed `--no-daemon` from CI Gradle commands, added runtime bundle freshness verification (`git diff --exit-code`), and added a `4096 KB` `dist` size budget check to Pages deploy.
  - Fixed Vite `@` alias to `src/`, wrapped `<App />` in `RootErrorBoundary`, and added `og:url` + canonical `<link>`.

## [2.0.9]

### Fixed
- **Kotlin Nullability Fix in External EPUB Intent Handler** (`PrototypeActivity.kt`):
  - Changed `val candidate: Uri?` to `val candidate: Uri` in `extractIncomingEpubUri` so the non-null type holds after `?: return null`.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.9` (`versionCode 20009`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.8]

### Fixed & Added
- **Open EPUBs from External File Managers & Share Sheet** (`AndroidManifest.xml`, `PrototypeActivity.kt`):
  - Registered `android:launchMode="singleTop"` and `ACTION_VIEW` intent filters for explicit EPUB MIME types (`application/epub+zip`, `application/epub`, `application/x-epub`), `.epub`/`.EPUB`/`.Epub` paths with generic/misreported MIME types (`application/octet-stream`, `application/zip`, `application/x-zip-compressed`, `*/*`), and extension-only `.epub` URIs, plus `ACTION_SEND` for explicit EPUB MIME types.
  - Added `extractIncomingEpubUri`, `onNewIntent`, and `pendingExternalEpubUri` handling (ignoring `FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY`) to import and open external EPUBs cleanly via the shared `importAndOpenEpubUri` helper on both cold start (skipping auto-resume of the previous book) and warm relaunch, deleting temp files on failure.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.8` (`versionCode 20008`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.7]

### Optimized
- **Reader Runtime & Native Android Stability-First Optimizations** (`textReplace.ts`, `reader_runtime.js`, `PrototypeActivity.kt`, `PageTransitionCoordinator.kt`, `BookFlowBitmapCache.kt`, `EpubTermExportEngine.kt`, `ReaderWebViewOwner.kt`, `ReaderScreen.kt`, `ModalsAndDrawers.kt`, `AppStateModels.kt`, `gradle.properties`):
  - Hoisted `WORD_CHAR_REGEX` in the glossary matcher and hoisted font-face metadata regexes in `AppStateModels.kt`; replaced `Regex.split` word counting in `DictionaryLookupDialog` with a zero-allocation whitespace scan.
  - Gated frame metrics collector (`HandlerThread` + per-frame listener) to debug builds and active benchmark runs with idempotent start/stop cleanup.
  - Debounced preference disk persistence during slider drags while keeping in-memory updates immediate and flushing pending prefs on `onPause`.
  - Used `Bitmap.Config.RGB_565` for opaque page-transition snapshots (verifying matching config on reuse) to halve snapshot memory safely.
  - Fixed unreachable `trimMemory` branch in `BookFlowBitmapCache` (highest-first ordering), narrowed `activeWebViewOwner?.onTrimMemory()` to `TRIM_MEMORY_BACKGROUND`, and kept `transitionCoordinator.releaseMemory()` at `TRIM_MEMORY_RUNNING_LOW`.
  - Streamed non-prose EPUB entries directly via `copyTo(zos)` during `exportModifiedEpub` instead of buffering entire images/fonts in memory.
  - Disabled WebView `safeBrowsingEnabled` since BookFlow has zero `INTERNET` permission.
  - Isolated status-bar clock state into `ReaderClockText` so minute ticks no longer recompose the full `ReaderScreen`.
  - Enabled `org.gradle.parallel=true` and `org.gradle.caching=true` (kept configuration cache disabled due to `gradle.taskGraph.whenReady`).
- **Showcase Site Optimizations** (`vite.config.ts`, `index.html`, `src/App.tsx`, `src/components/HeroSection.tsx`):
  - Removed 2.24 MB of screenshots from service worker precaching and added `CacheFirst` runtime caching for `/screenshots/`.
  - Applied saved `bf-theme` (fallback `prefers-color-scheme: dark`) before first paint, persisted theme choice, dropped root `transition-colors`, and built `sharePayload` only when the Share tab is active.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.7` (`versionCode 20007`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.6]

### Fixed
- **Footnote Return (`↩`) Backlink Navigation** (`textReplace.ts`, `readerRuntime.ts`, `reader_runtime.js`, `PrototypeActivity.kt`):
  - Separated backlink detection (`isLikelyFootnoteBacklink`) from forward footnote references so `#fnref`, `role="doc-backlink"`, `epub:type="backlink"`, and `↩`/`↑` arrows jump straight back to the referenced prose line instead of mis-triggering a note popup or being dropped.
  - Handled same-chapter `#fragment` and encoded `chapter.xhtml#fragment` links directly in the reader runtime with URL-decoded `<a name="...">`/ID lookup, empty inline anchor rect fallback, fallback to the last tapped footnote reference, and expanded invisible tap targets (`::after`) around tiny backlink glyphs with zero layout shift.
  - Hardened `onInternalLinkTapped` URL decoding, empty-path fragment jumps, and filename fallback matching.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.6` (`versionCode 20006`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.5]

### Fixed
- **Unit Test Import & Release Build** (`UiAndLibraryModelTest.kt`):
  - Added the missing `computeAnchoredBubblePlacement` import in `UiAndLibraryModelTest` so `:app:compileDebugUnitTestKotlin` compiles cleanly alongside all runtime and module suites.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.5` (`versionCode 20005`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.4]

### Fixed & Improved
- **Post-Footnote Text Size Preservation** (`XhtmlPreparedDocument.kt`, `textReplace.ts`, `readerRuntime.ts`, `reader_runtime.js`):
  - Expanded XML self-closing non-void tags (`<sup/>`, `<small/>`, `<span/>`, `<div/>`, `<a/>`, `<p/>`) cleanly before HTML5 WebView parsing while keeping HTML5 void elements and `<svg>`/`<math>` tags untouched, preventing HTML5 Active Formatting Element leaks from shrinking subsequent story paragraphs after footnote links.
  - Added a runtime guard (`sanitizeLeakedFormattingWrappers`) to unwrap any HTML5-reconstructed `<small>`/`<sup>`/`<sub>`/`<font>` formatting runs wrapping full prose blocks without touching inline superscript reference markers.
- **Anchored Footnote Speech-Bubble Note** (`readerRuntime.ts`, `ReaderWebViewOwner.kt`, `AppStateModels.kt`, `ModalsAndDrawers.kt`, `ReaderScreen.kt`, `PrototypeActivity.kt`):
  - Replaced the separate centered footnote modal dialog with an inline speech-bubble note anchored directly to the tapped footnote reference link via viewport coordinates and a directional triangular caret pointer, featuring warm sticky-note styling, **OPEN** jump-to-source action, and tap-outside dismissal without system-bar flicker.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.4` (`versionCode 20004`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.3]

### Optimized & Fixed
- **Text Rendering Sharpness & Glyph Clarity** (`style/`, `readerRuntime.ts`, `reader_runtime.js`, `PrototypeActivity.kt`):
  - Removed unintended text-shadow blur halos on default reading prose and switched CSS font smoothing rules to preserve native Android FreeType glyph hinting, normal kerning, and optical sizing.
  - Snapped static bundled font weights, parsed SFNT/WOFF and compound CamelCase weight/italic metadata on custom imported fonts (`AppStateModels.kt`), and switched offline `@font-face` rules to `font-display: block` with bounded `document.fonts.ready` readiness.
  - Snapped controlled-layout vertical page `translateY` offsets to physical device pixels to eliminate subpixel blur on high-DPI Android screens.
- **Version Bump** (`package.json`, `android/app/build.gradle.kts`, Android/Web UI, docs):
  - Incremented public app version to `2.0.3` (`versionCode 20003`) across Android build configuration, About UI, web showcase, and release metadata.

## [2.0.2]

### Fixed & Improved
- **Uniform Initial Font Sizing & Paragraph Spacing** (`textReplace.ts`, `readerRuntime.ts`, `reader_runtime.js`):
  - Enforced uniform prose font sizing on first chapter load and unified paragraph spacing (`margin-top: 0`, `margin-bottom: var(--bf-para-gap)`) across `<p>`, `<blockquote>`, and leaf prose `<div>` containers.
  - Cleared/restored overriding inline typography styles (`font-size`, `line-height`, `margin`, `margin-top`, `margin-bottom`) and inherited inline tag sizing when overriding EPUB defaults, fixing Line Spacing and Paragraph Gap responsiveness on edited/exported EPUBs too.
- **Vertical Chapter Transition Animation** (`textReplace.ts`, `readerRuntime.ts`, `PrototypeActivity.kt`):
  - Switched `VERTICAL_SCROLL` chapter entry transitions to bottom-to-top (`bfChapterEnterVerticalNext`) and top-to-bottom (`bfChapterEnterVerticalPrev`), active even when paged transitions are set to Instant.
- **Navigation, Drawer, Controls & Notes UX** (`AppStateModels.kt`, `BookDrawers.kt`, `ReaderSettingsSheet.kt`, `ModalsAndDrawers.kt`, `PrototypeActivity.kt`):
  - Auto-scrolled the **Contents** drawer tab to the active chapter on open.
  - Swapped top corner defaults so top-left opens **Contents** and top-right triggers **Bookmark**.
  - Added automatic smooth scroll down to the zone action picker when selecting a cell in **Reader Options -> Control**.
  - Added `NotePopupModal` preview on highlighted note tap (matching Footnotes) with **Delete**, **Close**, and **Edit Note** actions.
- **Adaptive Built-In Textures & Gallery Background Picker** (`BookFlowBitmapCache.kt`, `UiTheme.kt`, `ReaderScreen.kt`, `BookshelfScreen.kt`, `PrototypeActivity.kt`):
  - Replaced faint canvas texture overlays with cached procedural offscreen bitmaps clearly visible in both Light and Dark modes.
  - Switched custom background selection to Android's Gallery / Photo Picker (`PickVisualMedia`) and immediately updated WebView transparency via `updateAndApplyPrefs`.

## [2.0.0]

### Changed & Migrated (Major Native Rewrite — Successor to v1.6.0)
- **Promoted BookFlow 2.0 to Primary Public Release Channel** (`android/`, `package.json`, `.github/workflows/release-apk.yml`, `.github/workflows/android-ci.yml`):
  - Promoted the native Kotlin + Jetpack Compose implementation (`android-v2/` -> `android/`) as BookFlow's main codebase (`app.bookflow.reader`, `versionName = "2.0.0"`, `versionCode = 20000`).
  - Retired the beta prototype pre-release workflow (`build-beta-prototype.yml`) and switched `Build & Release Android APK` (`release-apk.yml`) to build, R8-minify, sign with the permanent release keystore, verify via `apksigner` + `aapt2`, and publish universal v2.x APKs on the public GitHub Releases channel.
  - Archived the legacy v1.0.0–v1.6.0 React + Capacitor Android codebase into `old-bookflow/` and updated GitHub Pages (`src/`, `deploy-pages.yml`) to showcase BookFlow 2.0.

### Added
- **Native Multi-Module Kotlin/Compose Engine** (`android/`):
  - `:core:common`, `:core:model`, `:core:epub` (streaming EPUB parser, archive path guard, font deobfuscation, precompiled term search & modified EPUB export).
  - `:reader:style`, `:reader:webview`, `:reader:runtime-js`, `:reader:controller` (11 bundled OFL-1.1 WOFF2 fonts, virtual-origin CSP sandbox, Canvas 3D Curl / Slide / Cover / Shift / Fade transitions, 9-zone tap grid, edge gestures).
  - `:migration` (`LegacyBookFlowMigrator`): read-only IndexedDB streaming migration from v1.6.0 (`https://localhost` `bookflow_offline_db`) preserving imported books, progress, bookmarks, annotations, glossaries, custom fonts, and settings on in-place upgrades.

### Optimized & Hardened
- **Memory, IO & Rendering Optimization** (`LibraryRepository.kt`, `BookFlowBitmapCache.kt`, `PageTransitionCoordinator.kt`, `readerRuntime.ts`, `proguard-rules.pro`):
  - Per-file locks, unchanged-write skipping, off-main-thread startup hydration, memoized custom font Base64 CSS, bounded LRU sampled bitmap cache with `onTrimMemory`, single-pass annotation/glossary DOM updates, and release R8/resource shrinking.

## [1.6.0]

### Fixed
- **Open-Book Deletion & Unmount Write Guard** (`src/App.tsx`, `src/components/ReaderView.tsx`):
  - Tracked deleted book IDs (`deletedBookIdsRef`) and `skipSaveOnUnmountRef` when removing an active book from `BookInfoModal` -> `RemoveBookModal` so unmount flushes and trailing timers cannot recreate orphaned IndexedDB records (`0` remaining rows verified across all stores).
- **Concurrent Book Open Ordering & Import Rollback** (`src/App.tsx`):
  - Added monotonic `openRequestSeqRef` request tracking so rapid consecutive book clicks always settle on the latest user selection, and cleaned up partial book/image writes via `deleteBookAndAssets` when a brand-new import fails mid-persist.
- **Un-Manifested Font Path Normalization & Image Cache CORS Guard** (`src/utils/epubParser.ts`, `src/utils/imageProcessor.ts`):
  - Normalized Windows backslash (`\`) archive paths during un-manifested font scans and scoped `crossOrigin = 'anonymous'` strictly to `http:` / `https:` URLs so inline data URLs are never tainted.
- **Unhandled Rejection Guard on Async Image Processing** (`src/components/ReaderView.tsx`):
  - Attached `.catch(() => {})` fallbacks on `processChapterHtmlImages` promises and cleared stale adjacent chapter image buffers when inactive.

### Changed & Optimized
- **Pre-Compiled Glossary Rules & Bounded LRU Image Cache** (`src/utils/textEngine.ts`, `src/utils/imageProcessor.ts`):
  - Pre-compiled active glossary `RegExp` patterns once per search/HTML pass (`compileGlossaryRules`), cutting 220-chapter Node search latency by **32%–63%**, and bounded processed image cache capacity (`24` entries / `12 MB` character cap) with true LRU recency refresh-on-hit.
- **Eliminated Duplicate Idle DOM Copies & Coalesced Edge Gestures** (`src/components/InteractivePagedReader.tsx`, `src/components/ReaderView.tsx`, `src/utils/readerFeatures.ts`):
  - Removed the duplicate idle `measureProseRef` hidden chapter copy in favor of direct `activeProseRef` pagination measurement and gated `prevChapterMeasureRef` strictly to chapter page `0`, cutting large-EPUB JS heap usage by **46.2%** (`18.88 MB -> 10.16 MB` in headless Chromium); extracted shared `computeEdgeSwipeAdjustment` helper and coalesced vertical-mode edge swipes with `requestAnimationFrame`.
- **Dependency, Documentation & Universal APK Workflow Cleanup** (`package.json`, `bun.lock`, `.github/workflows/release-apk.yml`, `README.md`, `RELEASE_NOTES.md`, `docs/qa/*`):
  - Removed 5 unused packages (`@google/genai`, `dotenv`, `express`, `motion`, `@types/express`), updated `.github/workflows/release-apk.yml` to trigger APK releases strictly on `v*` tags (matching `package.json`) and manual `workflow_dispatch`, emit and publish a single universal APK (`BookFlow-v1.6.0-universal.apk`) with manifest permission/component and ABI checks, and archived historical `v1.4.x` TTS references in `docs/qa/`.

## [1.5.0]

### Changed & Optimized
- **Reader-Only Architecture & Native Cleanup** (`src/App.tsx`, `src/components/ReaderView.tsx`, `src/components/ReaderSettingsSheet.tsx`, `src/components/SelectionContextMenu.tsx`, `native-android/`):
  - Removed all Text-to-Speech modules, settings tab, playback panel, context menu entry, Android foreground service, playback notifications, lock-screen controls, and home-screen widgets to keep BookFlow focused strictly on offline EPUB reading.
- **Bundle Splitting & Lazy Module Loading** (`vite.config.ts`, `src/App.tsx`, `src/components/ReaderView.tsx`):
  - Split vendor chunks (`vendor-react`, `vendor-epub`, `vendor-icons`) and lazy-loaded `ReaderView`, `epubParser`, and secondary reader drawers/modals (`ReaderSettingsSheet`, `TocAndNotesDrawer`, `GlossaryDrawer`, `ImageGalleryModal`, `QuoteShareModal`, `BookInfoModal`), reducing initial entry JS by over **80%** with zero Vite build warnings.
- **EPUB Parsing & Runtime CSS Caching** (`src/utils/epubParser.ts`, `src/utils/epubCss.ts`):
  - Indexed EPUB ZIP entries in `Map` (`buildZipLookupIndex`) to eliminate repeated linear archive scans during manifest/CSS/image lookups, shared bounded CSS inline-image state (`32` entries / `2 MB` cap) across chapters, and added an LRU cache in `sanitizeRuntimeEmbeddedCss`.
- **Text Annotation & Reader Responsiveness** (`src/utils/textEngine.ts`, `src/components/ReaderView.tsx`, `src/components/InteractivePagedReader.tsx`):
  - Replaced per-character object arrays in `injectAnnotationsIntoHtml` with typed arrays (`Uint16Array`/`Int32Array`), coalesced scroll and edge-swipe HUD updates via `requestAnimationFrame`, debounced in-book chapter search (`120 ms`), sanitized override theme color injection, and wrapped `InteractivePagedReader` with `React.memo`.
- **O(1) Keyed Storage Lookups & Resilience** (`src/utils/storageDb.ts`, `src/App.tsx`):
  - Replaced full-store scans with direct primary-key IndexedDB `.get()` lookups for book touch timestamps and reader settings; hardened startup bootstrap and corrupt `localStorage` JSON recovery.

### Fixed
- **Reading Position & Rapid Paged Turn Reliability** (`src/components/ReaderView.tsx`, `src/components/InteractivePagedReader.tsx`):
  - Flushed live reading progress immediately on Back to Library, `pagehide`, `visibilitychange`, and unmount; synced `latestScrollRatioRef` when switching between Paged and Vertical modes; cleaned up nested `requestAnimationFrame` restoration callbacks; and committed in-flight paged turn animations synchronously before starting subsequent keyboard/tap turns so rapid page turns never drop intermediate pages.

## [1.4.1]

### Fixed
- **EPUB Blank-Screen Parsing & CSS Visibility Bugs** (`src/utils/epubParser.ts`, `src/utils/epubCss.ts`, `src/components/ReaderView.tsx`):
  - Fixed XHTML self-closing `<script .../>`, `<style .../>`, and similar tags being stripped in the wrong order before paired tags, which previously deleted chapter body content between a self-closing tag and a later closing tag.
  - Added XML namespace-prefix matching (`<opf:...>`, `<xhtml:...>`, `<c:...>`) across container, OPF, NCX/Nav TOC, and chapter body parsing, plus Windows backslash (`\`) normalization in ZIP entry lookups and relative asset paths.
  - Stripped off-screen/hidden child and inline CSS layout traps (`position: fixed|absolute` offsets, extreme `text-indent`, `opacity: 0`, `font-size: 0`, `visibility: hidden`, transparent `-webkit-text-fill-color`, clip traps) while keeping normal formatting intact.
  - Adapted inline chapter text colors (`adaptChapterInlineColorsForTheme`) so dark `#000`/near-black inline styles remain readable on dark reader themes and light text stays readable on light themes.
- **Strict Opt-In Text-to-Speech & Notification Prevention** (`src/types/bookflow.ts`, `src/utils/themes.ts`, `src/utils/ttsEngine.ts`, `src/hooks/useTtsSession.ts`, `src/components/TtsSettingsTab.tsx`, `src/components/ReaderView.tsx`, `native-android/java/app/bookflow/reader/tts/*`):
  - Disabled automatic TTS initialization, voice enumeration on launch, and service wake-ups when TTS has not been explicitly enabled.
  - Added four opt-in TTS toggles (`enabled`, `showNotification`, `lockScreenControls`, `allowBackgroundPlayback`), all defaulting to `false` on fresh installs and `v1.4.0 -> v1.4.1` upgrades while preserving saved voice, language, speed, pitch, and per-book preferences.
  - Added an opt-in confirmation prompt when triggering Read Aloud while TTS is turned off, a 5-minute pause idle cleanup timer, passive home-screen widget behavior when disabled/idle, and gated Android `Notification` / `MediaSession` / foreground service startup strictly behind active user-started playback and opted-in settings.
- **UiToggleSwitch Disabled State** (`src/components/UiToggleSwitch.tsx`):
  - Forwarded the `disabled` prop to the underlying checkbox input so sub-toggles cannot be interacted with while the master TTS switch is turned off.

### Changed
- **Direct Resume of Last Read EPUB & Saved Position** (`src/utils/readerFeatures.ts`, `src/App.tsx`, `src/components/ReaderView.tsx`):
  - Launching BookFlow now opens directly into the most recently read EPUB (`lastReadAt`) at its saved chapter, vertical scroll offset, or paged page index, while still honoring explicit book launch targets and `?view=library` / Back to Library navigation.
- **Repository Organization & Documentation**:
  - Removed superseded `patches/04-fix-android-system-bars-crash.patch`, `.github/workflows/apply-patches.yml`, and `.github/workflows/clean-patches.yml`.
  - Organized historical QA documentation into `docs/qa/` while keeping `QA/scripts/qa-exhaustive.test.ts` in place for CI and local testing.
  - Updated `.gitignore` for `.gradle/`, `.idea/`, and `*.iml`, updated `README.md` and `RELEASE_NOTES.md`, and added `CHANGELOG.md`.

## [1.4.0]

### Added
- **Read Aloud (Text-to-Speech)** across Web Speech API and native Android (`BookFlowTtsPlugin`, `BookFlowTtsService`, `BookFlowTtsWidgetProvider`), including floating playback panel, live sentence highlighting, sleep timer, call-interruption policy, per-book voice overrides, and home-screen widget.
- **Zero-Delay Selection Context Menu & Highlight Redesign** with 1-tap color swatches, 4 highlight styles, draggable handles with magnifying loupe, frequency-ordered bar, and customizable More drawer.
- **27 Curated Reading Fonts & Typography Studio** with Helvetica default fallback for fontless EPUBs, interactive font size scroll wheel, Font Weight & Scale card, and separated Margins/Spacing controls.
- **Material You UI Theming & Adaptive Iconography** with 3 UI geometries, 8 presets, 8 customizable color tokens, and Capacitor `SystemBars` synchronization.
