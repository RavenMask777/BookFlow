# BookFlow Dev Next (`v2.23.0-alpha.1` Experimental Batch)

This document tracks experimental work landing on `main` ahead of the next stable tag while the public stable showcase (`README.md`, `package.json`, `CHANGELOG.md`, `RELEASE_NOTES.md`, and `src/utils/releaseHelpers.ts`) stays locked to **`v2.22.0` (`versionCode 22200`)** per `docs/RELEASING.md` and `scripts/check-version-sync.mjs --prerelease`.

## Guardrails

- **Zero-network, zero-service core:** No `INTERNET` permission, cloud sync, telemetry, or background media services.
- **UI identity preserved:** Only surgical additions to existing drawers and bookshelf sorting.
- **JS byte budget untouched:** `android/reader/webview/src/main/assets/runtime/reader_runtime.js` remains untouched at `80,367 / 81,920` bytes pending the `D.8` JS split.
- **Clean-room Kotlin:** All new classes and JUnit tests are original code.

## Landed in This Batch

### R3-4 — `NaturalOrderComparator` (Bookshelf & Series Sorting)
- Added `android/core/common/src/main/kotlin/app/bookflow/core/common/NaturalOrderComparator.kt` with overflow-safe arbitrary-length digit-run comparison, leading-zero tie-breaks, case-insensitive letters, and a `comparing(selector)` helper.
- Added unit tests in `android/core/common/src/test/kotlin/app/bookflow/core/common/NaturalOrderComparatorTest.kt`.
- Wired into `sortShelfBooks` (`RECENT`, `TITLE`, `AUTHOR`, `PROGRESS`, `SERIES`) and `buildSeriesGroups` in `android/app/src/main/kotlin/app/bookflow/reader/ui/BookshelfSupport.kt`.

### R3-1 — `EpubStructuralValidator` (Post-Export On-Device Sanity Check)
- Added `android/core/epub/src/main/kotlin/app/bookflow/core/epub/EpubStructuralValidator.kt` (reusing `ZipFile`, `ArchivePathGuard.normalize`, `ArchivePathGuard.readBoundedStream`, and XXE-hardened `DocumentBuilderFactory`).
- Checks duplicate ZIP entries, `mimetype` presence/position/compression/value, `META-INF/container.xml`, rootfile path safety/existence, OPF XML well-formedness and `unique-identifier`, manifest `id`/`href`/duplicate/target integrity, spine `idref` resolution and non-empty spine, and EPUB 3 `nav` or EPUB 2 NCX presence.
- Added unit tests in `android/core/epub/src/test/kotlin/app/bookflow/core/epub/EpubStructuralValidatorTest.kt`.
- Wired into `handleExportModifiedEpubUri` in `android/app/src/main/kotlin/app/bookflow/reader/ReaderExportAndShareDelegate.kt` to validate `tempExport` before deleting it and append the validation summary line to status feedback.

### R3-3 — `SessionExportLog` (In-Memory Export History)
- Added pure-Kotlin bounded `android/app/src/main/kotlin/app/bookflow/reader/SessionExportLog.kt` tracking `MODIFIED_EPUB`, `BACKUP`, `IMAGES_ZIP`, `GLOSSARY`, and `NOTES` export outcomes (`DONE`, `FAILED`, `CANCELLED`), validation summaries, and retry candidates.
- Added unit tests in `android/app/src/test/kotlin/app/bookflow/reader/SessionExportLogTest.kt`.
- Attached `exportLog` and observable `exportLogRevision` to `ReaderUiState` (`ReaderStateHolders.kt`) and wired recording across all five SAF export handlers in `ReaderExportAndShareDelegate.kt`.

### R6-19 — Bookmark Sort Toggle (`Position` / `Date`)
- Added `BookmarkSortMode` and pure helper `sortBookmarksForDrawer` in `android/app/src/main/kotlin/app/bookflow/reader/ui/BookDrawers.kt`.
- Added a compact `Position` | `Date` toggle row inside the Marks tab when bookmarks are present.
- Added unit tests in `android/app/src/test/kotlin/app/bookflow/reader/ui/BookmarkSortHelperTest.kt`.

### R6-20 — Hardware Keyboard Reading Shortcuts
- Extended `InputPriorityEngine.AndroidKeyCodes` and `mapHardwareKeyToAction` in `android/reader/controller/src/main/kotlin/app/bookflow/reader/controller/InputPriorityEngine.kt`:
  - `J` → `NEXT_PAGE`, `K` → `PREV_PAGE`
  - `]` → `NEXT_CHAPTER`, `[` → `PREV_CHAPTER`
  - `T` → `TOC`, `B` → `BOOKMARK`, `O` → `OPTIONS`, `M` → `TOGGLE_MENU`
- All new keys automatically respect `isOverlayOpen`, `hasModifierKey`, and key-repeat throttling in `ReaderContainer.dispatchKeyEvent`.
- Added unit tests in `android/reader/controller/src/test/kotlin/app/bookflow/reader/controller/ControllerInputTest.kt`.

## Already Implemented (Skipped to Avoid Duplication)

- **R2-1 Saved Custom Themes:** `CustomThemePreset` (`AppStateModels.kt`) and save/delete UI (`SettingsThemesTab.kt`) already exist.
- **R2-2 Footer-Corner Taps:** `StatusBarTapAction`, `tapLeftAction`, and `tapRightAction` (`AppStateModels.kt`, `SettingsGesturesTab.kt`, `ReaderScreen.kt`) already exist.

## Next Queue

1. `R6-10` — EPUB `page-list` navigation support
2. `R6-11` — Chapter progress bar refinement
3. `R6-12` — Scrubber tick marks
4. `R6-22` — Scroll-mode horizontal swipe lock
5. `R3-2` — SAF auto-mirror backup folder
6. `R3-5` — Headless smoke tests
7. Post-`D.8` JS split — `R1` runtime-JS features

## Verification Note

In environments without JDK / Gradle / Android SDK, Kotlin compilation, JUnit execution, and APK assembly must be run via the `main` CI workflow (`android-ci.yml`) or a pre-release tag (`release-apk.yml`).
