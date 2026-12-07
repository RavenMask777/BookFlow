# Changelog

All notable changes to **BookFlow** (`app.bookflow.reader`) are documented in this file.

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
