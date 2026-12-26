# BookFlow Languages & Tech Stack

## Have we used Rust anywhere?

**No — Rust is not used anywhere in BookFlow.**

There are zero `.rs` files, no `Cargo.toml`, no JNI/NDK bindings, and no C/C++ native libraries (`CMakeLists.txt`, `.c`, `.cpp`) anywhere in the repository. BookFlow's Android release (`app.bookflow.reader`) ships as a **pure-DEX universal APK** built from **Kotlin + Jetpack Compose** plus a bundled **JavaScript** runtime executed inside the Android System WebView.

---

## Language Overview

| Language | Active File Count | Where It's Used |
| :--- | :---: | :--- |
| **Kotlin** (`.kt`) | 108 files | Entire native Android app, UI (Jetpack Compose), `:core:book` pipeline, EPUB parser/exporter/editing moat, offline TTS, per-book profiles, gestures, page-curl transitions, WebView host, v1.6 migration, and JVM unit tests (`android/`) |
| **TypeScript / TSX** (`.ts`, `.tsx`) | 8 in `android/`; 14 in `src/` | Reader WebView runtime & tests (`android/reader/runtime-js/`) and the GitHub Pages showcase site (`src/`) |
| **JavaScript / ESM** (`.js`, `.mjs`) | 1 bundle + 5 scripts | Compiled `reader_runtime.js` injected into WebView chapters, runtime bundler (`build.mjs`), and repo CI guard/tooling scripts (`scripts/`) |
| **Kotlin DSL** (`.kts`) | 11 files in `android/` | Gradle build configuration (`settings.gradle.kts`, `build.gradle.kts`, module build scripts) |
| **XML** (`.xml`) | 11 files | `AndroidManifest.xml`, launcher icons, styles, strings, and `FileProvider` paths (`android/app/src/main/`) |
| **HTML / CSS** (`.html`, `.css`) | 3 HTML, 1 CSS | Showcase entry point (`index.html`, `src/index.css`) and bundled HTML assets |
| **YAML** (`.yml`) | 3 files | GitHub Actions CI, APK release signing/publishing, and GitHub Pages deployment (`.github/workflows/`) |
| **TOML / Properties / ProGuard** | 1 `.toml`, 2 `.properties`, 1 `.pro` | Gradle version catalog (`libs.versions.toml`), Gradle config, and R8 shrinking rules |
| **JSON / Schema** (`.json`) | 5 files | Package manifests, config, and Kotlin ↔ JS bridge contract (`schemas/bridge-contract.schema.json`) |
| **Markdown** (`.md`) | 15 files | Documentation, changelog, release notes, roadmaps, licenses, and disclaimer |
| **Java** (`.java`) | **0 files** | Not used |
| **Rust / C / C++ / Go / Python** | **0 files** | Not used |

---

## Where Each Language Lives

### 1. Native Android App (`android/`) — Primarily **Kotlin**

BookFlow v2.x is a multi-module native Kotlin + Jetpack Compose project:

- **`:app` (`android/app/`) — Kotlin + Jetpack Compose + XML**
  - `PrototypeActivity.kt`, `ReaderActivityHelpers.kt`, `ReaderSessionController.kt` — Activity lifecycle, chapter navigation, brightness, benchmarks, and bridge orchestration.
  - Session delegates — `ReaderTtsAndProfileDelegate.kt`, `ReaderExportAndShareDelegate.kt`, `ReaderSelectionActionsDelegate.kt`, plus `OfflineTtsController.kt`.
  - `data/` — `AppStateModels.kt`, `LibraryRepository.kt`, `BookProfileStore.kt`, `ExternalShareTargets.kt` (preferences, per-book typography profiles, bookmarks, annotations, paragraph edits, glossary rules, AI app share targets).
  - `ui/` — `BookshelfScreen.kt`, `ReaderScreen.kt`, `ReaderSettingsSheet.kt`, `Settings*Tab.kt` (6-tab split), `BookDrawers.kt`, `ModalsAndDrawers.kt`, `AppThemeAndInfoModals.kt`, `ImageGalleryModal.kt`, `BookFlowBitmapCache.kt`, `UiTheme.kt`, `IconsAndBrand.kt`.
  - `baseline-prof.txt` — Android ART baseline profile for startup and hot-path compilation.
  - `res/` — XML resources (adaptive icon vectors, styles, strings, `file_paths.xml`) and `AndroidManifest.xml` (zero network permissions).
  - `src/test/` — Kotlin JUnit tests (`PrototypeConfigTest.kt`, `UiAndLibraryModelTest.kt`, and Phase 3–6 unit/contract tests).

- **`:core:common` (`android/core/common/`) — Kotlin**
  - `AppDispatchers.kt`, `PerfRecorder.kt`, and stress tests.

- **`:core:model` (`android/core/model/`) — Kotlin**
  - `BookModels.kt` — shared domain models, pagination/transition enums, anchors, and fonts.

- **`:core:book` (`android/core/book/`) — Kotlin (+ `org.jsoup:jsoup:1.24.1`, MIT)**
  - `SourceSpan.kt`, `BookDocument.kt`, `BookDocumentParser.kt`, `BookPipeline.kt`, `BookSearchEngine.kt` — canonical single-pipeline document parser, exact source-span tracking, two-pass D-1 paragraph-edit matching, speech-clean extraction, edited-book search, and exact-path replace discovery powering Read Aloud, Search, Dictionary Lookup, Book Tools, and Share Chapter as TXT.
  - `src/test/` — `BookDocumentParserTest.kt`, `BookSearchEngineTest.kt`.

- **`:core:epub` (`android/core/epub/`) — Kotlin**
  - `ArchivePathGuard.kt` — ZIP path traversal and decompression bomb protection.
  - `EpubStreamingParser.kt` — streaming EPUB metadata/TOC/spine reader.
  - `FontDeobfuscator.kt` — IDPF and Adobe EPUB font deobfuscation.
  - `XhtmlPreparedDocument.kt` — XHTML sanitizer, self-closing non-void tag expansion, and CSP injection.
  - `EpubTermExportEngine.kt` — non-destructive Find & Replace + paragraph-edit EPUB exporter.
  - `EpubEditingMoatEngine.kt` — change report builder, book-wide replace, consistency/health checks.
  - `PlainTextAndFb2ToEpubConverter.kt` — offline TXT and FB2 → EPUB conversion pipeline.
  - `SpineChunkPlanner.kt` — large-chapter spine chunking planner.
  - `src/test/` — `EpubSecurityAndParserTest.kt`, `EpubTermExportTest.kt`, and fuzz/editing tests.

- **`:reader:style` (`android/reader/style/`) — Kotlin (+ WOFF2 assets)**
  - `BundledFontCatalog.kt` — metadata and CSS generation for the 11 bundled OFL-1.1 fonts (50 `.woff2` files).

- **`:reader:webview` (`android/reader/webview/`) — Kotlin + bundled JS**
  - `ReaderWebViewOwner.kt`, `VirtualOriginConfig.kt` — hardened virtual-origin `WebView` host, CSP sandbox, and JS bridge.
  - `src/main/assets/runtime/reader_runtime.js` — compiled bundle built from `android/reader/runtime-js/`.

- **`:reader:controller` (`android/reader/controller/`) — Kotlin**
  - `ReaderContainer.kt`, `InputPriorityEngine.kt`, `PageCurlMath.kt`, `PageTransitionCoordinator.kt`, `SystemBarPolicy.kt`, `VerticalPullPhysics.kt` — 9-zone tap routing, edge swipes, and Canvas page-turn animations.

- **`:migration` (`android/migration/`) — Kotlin**
  - `LegacyBookFlowMigrator.kt`, `LegacyExporterSpike.kt`, `MigrationJournalAndBuilder.kt` — read-only migrator from legacy v1.6.0 IndexedDB storage.

### 2. In-Chapter Reader Runtime (`android/reader/runtime-js/`) — **TypeScript** -> **JavaScript**

Runs locally inside the sandboxed Android WebView for every open chapter:

- `readerRuntime.ts` — DOM layout, typography overrides, font smoothing/hinting, footnote detection & backlink jumps, paragraph editing hooks, selection rects, and Kotlin bridge messaging.
- `textReplace.ts` — glossary matcher, unified prose sizing helpers, footnote/backlink classifiers, and formatting leak guards.
- `paginationMath.ts` — column layout, controlled page breaks, pixel snapping, and scroll restoration math.
- `imageTransform.ts` — inline image handling and dark-mode inversion logic.
- `*.test.ts` — Node test runner unit tests (run via `tsx`).
- `build.mjs` — **Node.js ESM** script (esbuild) that compiles the TypeScript runtime into `android/reader/webview/src/main/assets/runtime/reader_runtime.js`.

### 3. GitHub Pages Showcase Site (`src/`) — **React + TypeScript + Tailwind CSS**

- `src/*.tsx`, `src/components/*.tsx`, `src/data/*.ts`, `src/utils/*.ts` — public showcase site, screenshot explorer, and release metadata helpers.
- `src/index.css` — Tailwind CSS v4 styling.

### 4. Tooling & CI (`.github/workflows/`, `scripts/`) — **YAML + Node.js ESM**

- `.github/workflows/android-ci.yml` — runs JS runtime tests, Kotlin unit tests, and debug APK checks.
- `.github/workflows/release-apk.yml` — builds, R8-minifies, signs, verifies, and publishes universal release APKs.
- `.github/workflows/deploy-pages.yml` — deploys the showcase site to GitHub Pages.
- `scripts/init-release-keystore.mjs` — local helper for generating a release keystore.
- `scripts/check-version-sync.mjs` — verifies version consistency across Gradle, `package.json`, docs, and git tags (`--allow-ahead` floor mode for CI, strict exact tag match for releases).
- `scripts/check-bridge-contract.mjs` — validates Kotlin ↔ JS bridge parity against `schemas/bridge-contract.schema.json`.
- `scripts/check-android-security.mjs` — enforces zero forbidden network/background permissions in Android manifests.

*(Legacy v1.0.0–v1.6.0 history is preserved in git at tag `v1-legacy` and is no longer checked into the working tree.)*

---

## Why Kotlin + TypeScript Instead of Rust?

- **Smaller, simpler APK**: No ABI-specific `.so` binaries (`arm64-v8a`, `armeabi-v7a`, `x86_64`) or NDK toolchain needed — BookFlow ships as one universal pure-DEX APK.
- **Native UI & Android integration**: Kotlin + Jetpack Compose talks directly to Android storage, `PickVisualMedia`, brightness settings, and `Canvas` transitions with zero FFI overhead.
- **Direct DOM control**: TypeScript compiled to a single local JS bundle interacts natively with Chromium/Blink for EPUB3 CSS, font shaping (HarfBuzz/FreeType), live term/paragraph edits, and footnotes.
