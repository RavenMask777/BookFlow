# Changelog

All notable changes to **BookFlow** (`app.bookflow.reader`) are documented in this file.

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
