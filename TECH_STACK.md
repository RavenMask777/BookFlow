# BookFlow Tech Stack

BookFlow for Android (`app.bookflow.reader`) is a pure-DEX universal APK written in **Kotlin + Jetpack Compose** with a small bundled **TypeScript -> JavaScript** reader runtime running inside the local Android System WebView. There is no Rust, C/C++, or NDK code in the repository.

## Overview

| Layer | Language / Tooling | Directory |
| :--- | :--- | :--- |
| Native Android app & tests | Kotlin, Jetpack Compose, Gradle Kotlin DSL | `android/` |
| Reader WebView runtime | TypeScript bundled with esbuild to `reader_runtime.js` + lazy chunks | `android/reader/runtime-js/` |
| Showcase site | React, TypeScript, Tailwind CSS | `src/` |
| Resources & config | XML, TOML (`libs.versions.toml`), ProGuard, JSON Schema | `android/`, `schemas/` |
| CI & repo checks | GitHub Actions YAML, Node.js ESM | `.github/workflows/`, `scripts/` |

## Android Modules (`android/settings.gradle.kts`)

- **`:app` (`android/app/`)** — Activity lifecycle, Compose screens, session delegates, preferences, per-book profiles, offline TTS, and unit tests.
  - Entry & session: `BookFlowApplication.kt`, `PrototypeActivity.kt`, `ReaderActivityHelpers.kt`, `ReaderSessionController.kt`, `ReaderStateHolders.kt`, `ReaderHostRegions.kt`, `ReaderTtsAndProfileDelegate.kt`, `ReaderExportAndShareDelegate.kt`, `ReaderSelectionActionsDelegate.kt`, `OfflineTtsController.kt`, `OfflineTtsQueue.kt`, `OfflineImageWebpEncoder.kt`, `SessionExportLog.kt`, `DiagnosticsHarness.kt`.
  - `data/`: `AppStateModels.kt`, `AppStateHelpers.kt`, `LibraryRepository.kt`, `BookProfileStore.kt`, `ExternalShareTargets.kt`.
  - `ui/`: `BookshelfScreen.kt`, `BookshelfSupport.kt`, `ReaderScreen.kt`, `ReaderSettingsSheet.kt`, `SettingsVisualTab.kt`, `SettingsVisualFontPicker.kt`, `SettingsThemesTab.kt`, `SettingsStatusTab.kt`, `SettingsFocusTab.kt`, `SettingsGesturesTab.kt`, `SettingsMiscTab.kt`, `BookDrawers.kt`, `NotesAndTocToolbar.kt`, `ReaderSearchPanel.kt`, `EditingToolsDialogs.kt`, `ConsistencyFixPreviewDialog.kt`, `GlossaryToolbarSection.kt`, `AiSharePromptSection.kt`, `ModalsAndDrawers.kt`, `AppThemeAndInfoModals.kt`, `LibraryAndInfoModals.kt`, `ReadingCalendarModal.kt`, `ImageGalleryModal.kt`, `FontPreviewWebView.kt`, `BookFlowBitmapCache.kt`, `UiTheme.kt`, `IconsAndBrand.kt`.
  - `baseline-prof.txt` for ART startup/hot-path profiles; `res/` XML resources and `AndroidManifest.xml` (zero network permissions).
- **`:core:common` (`android/core/common/`)** — `AppDispatchers.kt`, `DiagnosticReports.kt`, `NaturalOrderComparator.kt`, `PerfRecorder.kt`.
- **`:core:model` (`android/core/model/`)** — `BookModels.kt`, `BookProfile.kt`.
- **`:core:book` (`android/core/book/`)** — Offline `org.jsoup:jsoup:1.24.1` parser and unified text pipeline: `SourceSpan.kt`, `BookDocument.kt`, `BookDocumentParser.kt`, `BookPipeline.kt`, `BookSearchEngine.kt`, `BookReplaceEngine.kt`, `GlossaryTransferEngine.kt`, `ReadingNotesExporter.kt`, `AiSharePromptBuilder.kt`.
- **`:core:epub` (`android/core/epub/`)** — `ArchivePathGuard.kt`, `EpubStreamingParser.kt`, `EpubStructuralValidator.kt`, `EpubFontRoles.kt`, `FontDeobfuscator.kt`, `HtmlNamedEntities.kt`, `XhtmlPreparedDocument.kt`, `EpubTermExportEngine.kt`, `EpubEditingMoatEngine.kt`, `ConsistencyAnalyzer.kt`, `PlainTextAndFb2ToEpubConverter.kt`, `SpineChunkPlanner.kt`.
- **`:reader:style` (`android/reader/style/`)** — `BundledFontCatalog.kt` and bundled OFL-1.1 WOFF2 reading fonts.
- **`:reader:webview` (`android/reader/webview/`)** — `ReaderWebViewOwner.kt`, `VirtualOriginConfig.kt`, `FontPreviewWebViewFactory.kt`, and compiled `src/main/assets/runtime/` bundles (`reader_runtime.js`, `reader_images.js`, `reader_extras.js`).
- **`:reader:controller` (`android/reader/controller/`)** — `ReaderContainer.kt`, `InputPriorityEngine.kt`, `PageCurlMath.kt`, `PageTransitionCoordinator.kt`, `SystemBarPolicy.kt`, `VerticalPullPhysics.kt`.
- **`:migration` (`android/migration/`)** — `LegacyBookFlowMigrator.kt`, `LegacyExporterSpike.kt`, `MigrationJournalAndBuilder.kt` for read-only v1.6.0 migration.

## WebView Reader Runtime (`android/reader/runtime-js/`)

Compiled by `build.mjs` (esbuild) into `android/reader/webview/src/main/assets/runtime/` (CI limits: `reader_runtime.js` `<= 65,536` bytes; lazy chunks `<= 49,152` bytes each):

- `readerRuntime.ts` — core DOM layout, typography overrides, footnotes, selection handling, CSP-nonce lazy loader, and bridge calls (`reader_runtime.js`).
- `runtimeImages.ts` — lazy chunk exposing `window.__bfImages` for white dimming and border flood-fill knockout (`reader_images.js`).
- `runtimeExtras.ts` — lazy chunk exposing `window.__bfExtras` for glossary rules, paragraph edits, annotations, bionic/first-word transforms, TTS highlight, drop-cap overrides, and per-role font override CSS (`reader_extras.js`).
- `textReplace.ts` — glossary matching and prose classification helpers.
- `paginationMath.ts` — CSS multi-column math, pixel snapping, and scroll restoration.
- `imageTransform.ts` — highlight-only white dimmer curve, color/monochrome classifier, and border flood-fill knockout.
- `*.test.ts` — Node test runner unit tests executed via `tsx`.

## Tooling & CI

- `.github/workflows/android-ci.yml` — doc, version, bridge, security, JS runtime, Kotlin unit test, Android lint, debug APK, and EPUBCheck gates.
- `.github/workflows/release-apk.yml` — signed universal release APK workflow.
- `.github/workflows/deploy-pages.yml` — GitHub Pages showcase deployment.
- `scripts/check-docs.mjs` — verifies Gradle module names, relative Markdown links, and `docs/ROADMAP.md` baseline version.
- `scripts/check-version-sync.mjs` — checks version alignment across Gradle, `package.json`, `README.md`, `src/utils/releaseHelpers.ts`, and tags.
- `scripts/check-bridge-contract.mjs` — validates Kotlin <-> JS bridge parity against `schemas/bridge-contract.schema.json`.
- `scripts/check-android-security.mjs` — blocks forbidden network/background permissions in Android manifests.
- `scripts/init-release-keystore.mjs` — local keystore helper.

*(Legacy v1.0.0–v1.6.0 code lives at git tag `v1-legacy`.)*
