# BookFlow Pre-Release Notes (`v2.23.0-alpha` Series)

This document tracks experimental work landing on `main` ahead of the next stable tag while the public stable showcase (`README.md`, `package.json`, `CHANGELOG.md`, `RELEASE_NOTES.md`, and `src/utils/releaseHelpers.ts`) stays locked to **`v2.22.0` (`versionCode 22200`)** per `docs/RELEASING.md` and `scripts/check-version-sync.mjs --prerelease`.

## Guardrails

- **Zero-network, zero-service core:** No `INTERNET` permission, cloud sync, telemetry, or background media services.
- **UI identity preserved:** Only surgical additions to existing drawers, status bar, scrubber, and bookshelf sorting.
- **JS byte budget untouched:** `android/reader/webview/src/main/assets/runtime/reader_runtime.js` remains untouched at `80,367 / 81,920` bytes pending the `D.8` JS split.
- **Clean-room Kotlin:** All new classes and JUnit tests are original code.

## Release Pipeline Fix

- **Pre-release notes isolation (`release-apk.yml`):** Pre-release builds now attach `docs/DEV_NEXT.md` instead of the full historical stable `RELEASE_NOTES.md` (so pre-releases no longer dump old `v2.22.0`–`v2.4.2` entries inside the release card).

## Landed in `v2.23.0-alpha.2`

### R6-10 — EPUB 3 & EPUB 2 `page-list` (Print Pages)
- Added `PageListEntry` and defaulted `pageList` on `BookManifest` (`android/core/model/src/main/kotlin/app/bookflow/core/model/BookModels.kt`).
- Added safe XML parsing in `EpubStreamingParser.kt` for EPUB 3 `<nav epub:type="page-list">` / `<nav role="doc-pagelist">` and EPUB 2 NCX `<pageList><pageTarget>` entries (reusing `ArchivePathGuard.normalize`).
- Added a collapsible **Print Pages (N)** section at the top of the Contents tab (`BookDrawers.kt`) that stays hidden for books without a `page-list`.
- Added unit tests in `android/core/epub/src/test/kotlin/app/bookflow/core/epub/EpubPageListTest.kt`.

### R6-11 — Current-Chapter Progress % Toggle
- Added `showChapterProgress` (default `false`) to `StatusBarConfig` with JSON persistence (`AppStateModels.kt`) and pure helper `computeChapterPercentExact` (`AppStateHelpers.kt`).
- Added **Show Chapter Progress (%)** in **Settings → Status** with live preview (`SettingsStatusTab.kt`) and `Ch X%` readout in `MiniStatusBar` (`ReaderScreen.kt`).

### R6-12 — Scrubber Bookmark & Edit Tick Marks
- Added pure helper `computeScrubberMarkerFractions` (`AppStateHelpers.kt`) with deduplication, bounds filtering, and downsampling for long webnovels.
- Extended `BfCompactSlider` (`UiTheme.kt`) with optional primary (bookmark) and secondary (edited chapter) vertical tick marks and wired `bookmarkChapters` / `editedChapters` from `ReaderHostRegions.kt` → `ReaderScreen.kt`.
- Added unit tests in `android/app/src/test/kotlin/app/bookflow/reader/data/ReaderProgressAndMarkersTest.kt`.

## Landed in `v2.23.0-alpha.1`

### R3-4 — `NaturalOrderComparator` (Bookshelf & Series Sorting)
- Added `NaturalOrderComparator.kt` with two-pass strict weak ordering (overflow-safe magnitude comparison first, leading-zero length and code-unit tie-breaks second) and wired into `BookshelfSupport.kt`.
- Unit tests in `NaturalOrderComparatorTest.kt`.

### R3-1 — `EpubStructuralValidator` (Post-Export On-Device Sanity Check)
- Added pure-Kotlin `EpubStructuralValidator.kt` (duplicate ZIP entries, `mimetype`, `container.xml`, OPF metadata/manifest/spine, `nav`/NCX, XXE-hardened XML) and wired into `ReaderExportAndShareDelegate.kt`.
- Unit tests in `EpubStructuralValidatorTest.kt`.

### R3-3 — `SessionExportLog` (In-Memory Export History)
- Added bounded in-memory `SessionExportLog.kt` attached to `ReaderUiState` and wired across all five SAF export handlers.
- Unit tests in `SessionExportLogTest.kt`.

### R6-19 — Bookmark Sort Toggle (`Position` / `Date`)
- Added `BookmarkSortMode`, `sortBookmarksForDrawer`, and compact toggle row inside the Marks tab (`BookDrawers.kt`).
- Unit tests in `BookmarkSortHelperTest.kt`.

### R6-20 — Hardware Keyboard Reading Shortcuts
- Extended `InputPriorityEngine.kt` with `J`/`K` (page), `[`/`]` (chapter), `T` (TOC), `B` (bookmark), `O` (options), and `M` (menu).
- Unit tests in `ControllerInputTest.kt`.

## Already Implemented (Skipped to Avoid Duplication)

- **R2-1 Saved Custom Themes:** `CustomThemePreset` (`AppStateModels.kt`) and save/delete UI (`SettingsThemesTab.kt`) already exist.
- **R2-2 Footer-Corner Taps:** `StatusBarTapAction`, `tapLeftAction`, and `tapRightAction` (`AppStateModels.kt`, `SettingsGesturesTab.kt`, `ReaderScreen.kt`) already exist.
- **R6-22 Scroll-Mode Horizontal Swipe Lock:** `ReaderContainer.onFling` and `ReaderSessionController` already disable horizontal page/chapter flips when `paginationMode == PaginationMode.VERTICAL_SCROLL`.

## Next Queue

1. `R3-2` — Mutex-guarded SAF backup auto-mirroring
2. `R3-5` — Headless browser layout smoke tests
3. `D.8` JS split — unlock `R1` runtime-JS features (`SpeakAs`, UTF-16 offset map, CSS Custom Highlight API), `R6-1` Table Popup Viewer, and `R6-2` Two-Tap Cross-Page Highlighting

## Verification Note

In environments without JDK / Gradle / Android SDK, Kotlin compilation, JUnit execution, and APK assembly run via `android-ci.yml` (`main`) and `release-apk.yml` (pre-release tags or `workflow_dispatch`).
