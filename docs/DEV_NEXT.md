# BookFlow Pre-Release Notes (`v2.23.0-beta` Series)

This document tracks experimental work landing on `main` ahead of the next stable tag while the public stable showcase (`README.md`, `package.json`, `CHANGELOG.md`, `RELEASE_NOTES.md`, and `src/utils/releaseHelpers.ts`) stays locked to **`v2.22.0` (`versionCode 22200`)** per `docs/RELEASING.md` and `scripts/check-version-sync.mjs --prerelease`.

## Guardrails

- **Zero-network, zero-service core:** No `INTERNET` permission, cloud sync, telemetry, or background media services.
- **UI polish without feature sprawl:** Simplified chrome, sentence-case headings, and tonal surfaces without removing existing tools.
- **JS byte budget respected:** Core `reader_runtime.js` is **`64,619 / 65,536` bytes** (`917` bytes headroom under `64 KiB`), with optional lazy CSP-nonce chunks `reader_images.js` (`11,003 / 49,152` bytes) and `reader_extras.js` (`22,454 / 49,152` bytes).
- **Clean-room Kotlin:** All new classes and JUnit tests are original code.

## Release Pipeline Fix

- **Pre-release notes isolation (`release-apk.yml`):** Pre-release builds now attach `docs/DEV_NEXT.md` instead of the full historical stable `RELEASE_NOTES.md` (so pre-releases no longer dump old `v2.22.0`–`v2.4.2` entries inside the release card).

## Landed in `v2.23.0-beta.5` (`versionCode 2230035` — Final Hardening Beta)

Release gate: `v2.23.0-rc.1` (`2230061`) and stable `v2.23.0` (`2230099`) remain held pending green CI (Kotlin compilation, JUnit, Lint, EPUBCheck `5.4.0`, signed R8 APK), physical-device soak sign-off, and clean in-place upgrade over `v2.22.0` (`22200`). Public stable showcase files remain locked to `2.22.0 (22200)`.

- **R8 / Release safety (`R8-01`, `android/app/proguard-rules.pro`):** Added `-keep enum app.bookflow.migration.MigrationPhase { *; }` so `MigrationPhase.valueOf(...)` and persisted `.name` journal values survive R8 shrinking in release APKs.
- **XHTML preparation & URL handling (`S-01`, `XhtmlPreparedDocument.kt`, `ReaderWebViewOwner.kt`):** Allowed trailing whitespace inside closing `</script >` and `</iframe >` tags; hardened URI attribute scanning (`href`, `xlink:href`, `src`, `formaction`, `action`) anchored on whitespace/`/` boundaries to reject unquoted, whitespace/entity-obfuscated `javascript:`, `vbscript:`, `data:text/html`, and `data:application/xhtml` values without touching `data-*` attributes; HTML-attribute-escaped `chapterBaseUrl`, `sessionId`, and `nonce` in `injectRuntimeEnvelope`; and percent-encoded each directory segment in `ReaderWebViewOwner` before building `<base href>`.
- **Archive bounds & export resilience (`S-02`, `ArchivePathGuard.kt`, `EpubStreamingParser.kt`, `EpubTermExportEngine.kt`):** Added `ArchivePathGuard.MAX_ARCHIVE_ENTRIES = 20_000` and `ArchivePathGuard.copyBoundedStream(...)`, enforcing entry-count caps in `openSession` and `exportModifiedEpub` and bounded streaming decompression with ratio checks when copying non-prose entries.
- **FileProvider cache hygiene & input bounds (`S-03`, `S-04`, `S-05`, `ReaderExportAndShareDelegate.kt`, `AppStateModels.kt`, `BookProfileStore.kt`):** Stripped path prefixes and leading/trailing dots in `shareBytesViaFileProvider`, wrote via `.tmp` with atomic promote/cleanup, and reused `pruneSharedChapterCache` for `shared_assets`; introduced `sanitizeCssFontFamilyName` stripping `['";{}<>\\]` and control characters across both `resolveFontFamilyCssForId` and `toEngineSettings`; guarded `BookProfileStore.optFloatOrNull` with `.isFinite()`.
- **Migration resume & cleanup (`M-01`, `LegacyBookFlowMigrator.kt`, `MigrationJournalAndBuilder.kt`):** Resolved existing migrated cover files when resuming `alreadyBuilt` books, deleted orphaned `.tmp` EPUB/cover files in `finally` blocks, promoted migrated covers atomically, and capped decoded legacy custom font base64 payloads at `16 MiB`.
- **Bounded prefetch executor (`N-02`, `ReaderWebViewOwner.kt`):** Replaced unbounded daemon `Thread` spawning in `prefetchChapter` with a single-thread `MIN_PRIORITY` executor plus `ConcurrentHashMap` in-flight deduplication, shut down in `destroy()`.
- **Runtime JS build, safety & performance (`R-34`, `R-35`, `P-01`, `paginationMath.ts`, `paginationMath.test.ts`, `readerRuntime.ts`, `runtimeExtras.ts`):** Removed duplicate `buildCondenseCounterScaleCss` export in `paginationMath.ts` (which broke `esbuild`) and duplicate imports in `readerRuntime.ts` and `paginationMath.test.ts` (`R-34`); added strict `/^#[0-9a-fA-F]{6}$/` validation in `hexToRgba` / `createAnnotationSpan` so malformed hex falls back cleanly to `#FACC15` / `#F59E0B` (`R-35`); cached `buildNormalizedStream` per paragraph block in `applyAnnotations` with per-block invalidation after mutation (`P-01`).
- **Tests & audit harnesses:** Added `sanitizerBlocksObfuscatedUrisWhitespaceClosersAndEscapesBaseHref` and `copyBoundedStreamCopiesValidBytesAndRejectsCaps` in `EpubSecurityAndParserTest.kt` (executed in `.github/workflows/android-ci.yml`), plus `tools/epub-audit/bench_and_soak.sh` and `tools/epub-audit/roundtrip_check.py`.
- **Follow-up rendering & bookshelf fixes (`B5-01`, `B5-02`, `B5-03`, `B5-11`, `UI-01`, `UI-02`):**
  - **Cover & block-media centering (`B5-01`, `paginationMath.ts`, `readerRuntime.ts`):** Doubled `#bf-reader-content` specificity on `blockMedia` and `.bf-is-cover :is(img,svg)` so cover/figure rules beat `clampMedia`; broadened `isBodyCover` to detect single-`<img>` covers (`#cover`, `[id*="cover" i]`, `[class*="cover" i]`) with zero `<p>` and `< 40` chars text; added `${R}.bf-is-cover img` fit rules (`max-width:100%;max-height:${vh}px;width:auto;height:auto;object-fit:contain;margin:0 auto`).
  - **Text-only Condense (`paginationMath.ts`, `readerRuntime.ts`, `runtimeExtras.ts`, `paginationMath.test.ts`):** Removed `transform: scaleX(...)` and container widening from `#bf-reader-content` and deleted all image/SVG counter-scaling, `clampMedia`, and `data-bf-r-anc`/`data-bf-l-anc` rules. `buildTextOnlyCondenseCss` now scales only leaf text blocks (`data-bf-tc="1"`) containing no block or media descendants (`width: calc((100% - var(--bf-mx,0px)) * inv)`, `margin-left: var(--bf-ml,0px) !important`, and compensating `margin-right`), preventing stylesheet `margin-left: auto` from shoving centered boxes right. Moved `syncTextCondenseTags` / `clearTextCondenseTags` into lazy `reader_extras.js` so `Condense = 100%` stays zero-cost and core shrinks to `64,619 B`. Hardened tagging to run after `syncInlineTypographyOverrides` / `applyElementFontDelta` (with expanded `condenseTagKey`), skipping elements matching non-`bf-` stylesheet/inline rules for `margin: auto`, constrained `width` / `max-width` / `min-width`, borders, backgrounds, shadows, `flex`/`grid` parents, and mismatched parent widths.
  - **Chromium CSS Nesting & rendering audit fixes (`runtimeExtras.ts`, `readerRuntime.ts`, `textReplace.ts`):** Fixed both `applyDropCapOverrides` (`collectFl`) and `syncTextCondenseTags` (`scanRules`) where checking `if (nested)` skipped every `CSSStyleRule` in Chromium because CSS Nesting exposes an empty `cssRules` (`length === 0`); now reads `selectorText`/`style` first and only recurses when `nested.length > 0`. Also added `:not(.sys *):not(.card *):not(.box *):not(.chatlog *)` in `buildOverrideParagraphSpacingCss` to preserve inline author `line-height`/`letter-spacing` inside structured cards; expanded `isSingleImgCover` selectors, reset `column-width: auto`/`column-count: 1` on `#bf-reader-content.bf-is-cover` in Paged mode, and excluded `.bf-is-cover` from `!usePublisherStyles` `mediaSizeCss` and `syncInlineTypographyOverrides`; capped `tableImgCapCss` to fixed-px column width so giant `<table><td><img>` illustrations never overflow while shrink-wrapped `width: 1%` chibi cells stay full size; changed `figure` margin shorthand to `margin-top`/`margin-bottom` to preserve horizontal `auto` centering; expanded `markGradientBoxes` to `article,p,td,th,li`; preserved `margin-left`/`margin-right` `!important` priority when splitting inline `margin` shorthand; and removed dead `lastCondenseScale` / `computeScaledColumnScrollWidth` code.
  - **Compact 3-column phone bookshelf & bottom progress row (`UI-01`, `UI-02`, `BookshelfScreen.kt`):** Switched phone grid (`screenWidthDp < 600`) to `GridCells.Fixed(3)` (`Adaptive(128.dp)` on wider screens) with tighter spacing (`8.dp`/`10.dp`), `<= 10.dp` cover corner radius, 2-line `12.sp` title, single-line author row with inline favorite heart and compact `24.dp` menu button, and a slim `3.dp` bottom reading progress bar with right-aligned percentage label (removing the cover overlay progress bar).
- **Local headless Chromium verification (`beta.5` + follow-ups):**
  - `npm run runtime:build && npm run runtime:test`: **72 / 72 passed**; `reader_runtime.js` `64,619 / 65,536` B, `reader_images.js` `11,003 / 49,152` B, `reader_extras.js` `22,454 / 49,152` B.
  - *Lord of the Mysteries* + Cover + Table/Figure + `::first-letter` drop-cap Chromium matrix (`vscroll_360_pubTypON/OFF`, `paged_360/800_pubTypON` x `100/75/80/95/105/125%` + Paged/Vertical covers, 24 runs): **0 failures** (`centerDiff = 0` on title, author, meta, volume box, inline-auto box, synopsis, and figure; drop-cap `::first-letter` tagged; `1200x1600` table image capped to `320 px` while `width: 1%` chibi stays `84x96 px`; cover `360x600`, `centerDiff = 0`).
  - Smoke suite (`android/reader/runtime-js/smoke/run-smoke.sh`): **0 errors**.
  - Render & `Condense` matrix (`tools/epub-audit/run_audit.sh`): across `125 / 105 / 100 / 95 / 90 / 75%`, every image/overlay stayed identical to `100%` (`BOX-01` `84x96 px`, `rightGap = 17 px`, `absRightGap = labsLeftGap = 7 px`, `cp-flex` / `cp-tbl-min` / `cp-tbl-h` / `cp-dtbl` `96x110 px`, `cp-wrap-illu` `328x375 px`, `wrapIlluOverflowPx = 0`); `errors = []`, `csp = []`, `afterRefs = 3`, `afterTraps = 0`. Two `pubOFF` checks reported static `160px` chibi (expected without publisher styles), and `light_pubON_360v` `q1` flagged author CSS quirk (`p { color: #111 }` overriding inherited `.legacy-panel { color: #f8fafc }` when `overridePublisherColors: false`).
  - Portrait + bordered `<table>` + card + prose probe (Paged & `VERTICAL_SCROLL` `360x800` at `100 / 75 / 80 / 125%`): zero horizontal overflow (`docScrollW = 360`), `0 px` delta on all images (`suhoDx = 0`, `portDw = 0`, `tblDw = 0`, `portOverflow = -1`, `tblOverflow = -1`), justified prose flush (`24..336 px`), `margin: 12px 24px` prose flush (`48..312 px`), and `proseTx` scaled exactly (`0.75 / 0.8 / 1.25`).
  - Cover bounds probe (`SVG` and single-`<img>` `<div id="cover">` across Paged `360x800`, `800x480` and Vertical Scroll `360x800` at `75 / 90 / 100 / 125%`): **24 / 24 passed** (`symDiff = 0`, no left/right overflow).
  - Benchmark & 50-cycle soak (`tools/epub-audit/bench_and_soak.sh`, `3,771` words / `519` spans / `50` annotations + glossary): normal cold `254 ms`, warm `131 ms`, stress annotations pass **`49 ms`**, 50-cycle mean **`78.26 ms`** (p95 `200 ms`, max `321 ms`); heap flat at **`9,766 KB`**, DOM flat at **`720` nodes**, `styleTags = 4`, `annSpans = 40`, `glossarySpans = 16`, `errors = 0`, `csp = 0` at cycles 1, 10, 25, and 50.
  - EPUB round-trip (`tools/epub-audit/roundtrip_check.py`): `epub3_torture` (`45` entries, `9` spine, nav+NCX), `epub2_quirks` (`6` entries, NCX-only), export→re-import (`16` prose replacements, byte-for-byte non-prose binaries), malformed truncated ZIP rejected.
- **`v2.23.0-beta.5` device benchmarks (`Xiaomi M2103K19I`, `90 Hz`, `Lord of the Mysteries`, `100%`):** `VERTICAL_SCROLL` p50 `16.0 ms`, `INSTANT` `16.1 ms`, `CURL` `22.4 ms`, `COVER` `31.2 ms`, `FADE` `28.5 ms`, `SHIFT` `17.0 ms`, `SLIDE` `16.0 ms` (`pixelCopyCount = 0` because `canUseWindowPixelCopy()` returns `false` during benchmark runs).

## Landed in `v2.23.0-beta.4` (UI Contrast, Shadow Bleed & Compiler Warning Fixes)

- **Opaque `primarySoft` & `primaryBorder` (`UiTheme.kt`, `ReaderScreen.kt`):** Added pure WCAG 2.1 helpers (`relativeLuminanceArgb`, `contrastRatioArgb`, `blendOpaqueArgb`, `ensureReadableAccentArgb`, `ensureReadableOnPrimaryArgb`) and derived `primarySoft`, `primaryBorder`, `dangerContainer`, and `favoriteContainer` as opaque ARGB composites (`alpha = 0xFF`). Removes the inner dark shadow rectangle rendered behind translucent selected cards/chips when `shadowElevation > 0.dp` (seen on UI style cards, filter pills, and drawer sort chips).
- **Accent contrast auto-lift on `AMOLED Float` & dark themes (`UiTheme.kt`):** Lifts low-contrast light preset accents (such as `Warm Paper` `#854316`) when forced onto dark `AMOLED Float` panels (`>= 6.5:1` against `surfaceCard`), and recomputes `onPrimary` (`>= 5.0:1`). Unit-tested across all 10 presets in `UiAndLibraryModelTest.kt`.
- **Dark & `AMOLED Float` surface/control separation (`UiTheme.kt`, `AppStateModels.kt`, `SettingsVisualTab.kt`, `SettingsVisualFontPicker.kt`, `SettingsThemesTab.kt`, `ReaderSettingsSheet.kt`, `AppThemeAndInfoModals.kt`, `BookshelfScreen.kt`, `BookshelfSupport.kt`, `EditingToolsDialogs.kt`, `ModalsAndDrawers.kt`, `BookDrawers.kt`, `LibraryAndInfoModals.kt`, `GlossaryToolbarSection.kt`):**
  - Stepped `AMOLED Float` panels to `#000000` / `#101016` / `#1D1D28` / `#313144` with opaque borders (`#4B4B63` / `#5D5D78`), brighter muted text (`#C5C7D8`), and hue-preserving brightened borders on standard dark themes.
  - Raised unchecked `AppToggleSwitch` thumb contrast, thickened `BfCompactSlider` track (`4.dp`) with card-matched thumb halo, enlarged `SmallStepButton` (`32x28.dp`, `15.sp` bold `-`/`+`), and passed `containerColor = palette.surfaceCard` inside `CompactMarginCell` so stepper buttons pop above the margin well.
  - Added `palette.controlBorder` and `palette.text` foregrounds on unselected option chips, tabs, inputs, dialogs, and swatch dot rings (`AppThemeModal`, `BookshelfDrawer`, `ThemeColorSlotButton`); shortened `Ink & Amber` subtitle to `"Charcoal & amber"` to avoid truncation.
  - Replaced hardcoded translucent/pastel `0xFFF87171` / `0xFFF43F5E` colors with theme-adaptive opaque `palette.dangerContainer` / `palette.dangerText` and `palette.favoriteContainer` / `palette.favoriteText`.
- **Compiler warnings (`ReaderSessionController.kt`):** Aligned `onLayoutMeasured` (`currentPage`) and `onSelectionChanged` (`selectedText`) parameter names with `ReaderWebViewCallbacks` and removed the redundant `container != null` check in `navigateChapterWithTransition`.
- **Rendering engine, inline card images & Back navigation (`N-01`, `I-01`, `I-02`, `R-01`–`R-28`):**
  - **System-panel overlay images (`I-01`, `I-02`, `imageTransform.ts`, `readerRuntime.ts`):** Removed bare `filter: url(#bf-wd)` and `#bf-wd-svg` injection (broken by `<base href>` inside EPUB WebViews, which hid filtered PNG overlays). `img[data-bf-img="dim"]` now uses pure CSS `filter: brightness(...)`. Added `isUiOverlayImage(...)` to skip `position: absolute`/`fixed` and `pointer-events: none` overlays from destructive pixel transforms. Under `usePublisherStyles = true`, default media caps use low-specificity `:where(...)` so publisher heights (e.g., card mascots) remain intact instead of being forced to `height: auto !important`.
  - **Note on `I-03`:** Verified BookFlow has no `↗` expand icon or `sys-chibi` lightbox overlay in `android/`; that comparison screenshot belongs to Moon+ Reader.
  - **Back button trap (`N-01`, `PrototypeActivity.kt`, `ReaderHostRegions.kt`):** Removed the `chromeVisible -> chromeVisible = false` swallow inside `BackHandler` and cleared `chromeVisible` when dismissing the TOC drawer or settings sheet. External `ACTION_VIEW`/`ACTION_SEND` launches persist `openedFromExternalIntent` across state restoration and call `finish()` when backing out of the reader root; opening a book or returning to the bookshelf clears the flag.
  - **Publisher cards, typography, tables & annotations (`readerRuntime.ts`, `textReplace.ts`, `runtimeExtras.ts`):** Preserved dark gradient boxes (`data-bf-bg-box="1"`), dark inline colors, and `position: absolute` under color override (`R-01`); stopped forcing `font-weight`/`font-style` on semantic blocks (`R-02`); excluded structured boxes/mono containers from leaf-div prose selectors, margin resets, alignment tagging, and inline typography overrides (`R-03`, `R-16`, `R-19`); wrapped `<table>` in `.bf-table-scroll` (`R-04`); split `pre` from inline `code` (`R-05`); switched font-size shifting to multiplicative ratios with strided CSS sampling (`R-06`); raised hyphenation reset specificity and excluded non-prose containers (`R-07`, `R-08`); stopped emitting wildcard `text-shadow: none !important` when disabled (`R-09`); mapped normalized offsets for inline-formatted paragraph edits and multi-span annotations (`R-10`, `R-11`); skipped `<style>` inside `<svg>` and detected single-SVG cover pages (`R-12`); improved footnote circled numerals, `☜` backlinks, `sup`-gated bare digits, and popup truncation ellipsis (`R-13`); narrowed drop-cap `try/catch` and LitRPG rank-badge guard (`R-14`); expanded reading-transform skip selectors (`R-15`); relaxed forced figure/image centering (`R-17`); allowed `dim_white` on `<img>` SVGs (`R-18`); included leaf `div` anchors (`R-20`); kept fractional viewport sizes and vertical `min-height` (`R-21`, `R-22`); trimmed only consecutive blank paragraphs (`R-23`); raised leaked `<small>` unwrap threshold and skipped legal/notice containers (`R-24`); fixed `NOTE_CONTAINER_SELECTOR` initialization order (`R-25`); snapped italic `Roboto` away from static weight `500` (`R-27`); invalidated `cachedZoomScale` on `sysFontScale` changes (`R-28`).
  - **EPUB preparation & font catalog (`XhtmlPreparedDocument.kt`, `BundledFontCatalog.kt`):** Added `media-src 'self' data: blob:;` to CSP and skipped HTML comments during Stage A regex stripping (`R-26`, `R-29`). Synced 23 stale `.woff2` byte-size metadata entries in `BundledFontCatalog.kt` with actual bundled asset sizes.
  - **Condense panel-image collapse & media/SVG/spoiler fixes (`I-04`–`I-07`, `R-30`–`R-33`, `paginationMath.ts`, `readerRuntime.ts`, `imageTransform.ts`, `runtimeExtras.ts`):**
    - **`I-05` / `I-06` (`Condense != 100%` panel images disappearing):** Extracted `buildCondenseCounterScaleCss` in `paginationMath.ts` (compact `:is(...)` selectors saving ~1 KiB), removed `min-width: 0 !important` (which collapsed `img`/`svg` inside flex cards to `0px` and shrink-wrapped `<table>` cards to `1px` whenever `Condense` moved off `100%`), switched counter-scaling to CSS individual `scale` when supported (preserving author `transform` values such as `translateY(-50%)` on overlaid mascots, falling back to `transform: scaleX(...)` on older WebViews), and scoped condensed `max-width` clamping to standalone media with `transform-origin: left center` so panel, table, flex, and grid media keep full size while wide standalone illustrations stay bounded.
    - **`I-07` (`mediaSizeCss` table-cell images):** Added zero-specificity `:where(...) :is(td,th,[style*="table-cell"]) img{max-width:none}` under `usePublisherStyles = true` so default `max-width: 100%` does not collapse shrink-wrapped `width: 1%` table-cell images to `1–3px` even at `Condense = 100%`.
    - **`I-04` & `R-30`–`R-33`:** Added `loadImageEl` + `isMonochromeDarkSvgImg` for dark-mode external monochrome SVGs (`I-04`), forced computed `position: fixed` boxes static (`R-30`), disabled `bf-runtime-style` while inspecting true publisher colors so Dark/OLED themes keep opaque/transparent spoilers hidden (`R-31`), adapted hard-coded monochrome black inline SVGs to `currentColor` in dark mode (`R-32`), and skipped `rt`/`rp` inside annotation offset mapping across `<ruby>` (`R-33`).

## Landed in `v2.23.0-beta.1` (Feature Freeze, CI Hardening & Touch-Target Pass)

- **GitHub Actions supply-chain pinning (22/22 `uses:`):** Pinned all 11 unique actions across `.github/workflows/android-ci.yml`, `deploy-pages.yml`, and `release-apk.yml` to immutable 40-character commit SHAs verified via `git ls-remote` (`actions/checkout` `v6.1.0`, `actions/setup-node` `v6.5.0`, `oven-sh/setup-bun` `v2.2.0`, `actions/setup-java` `v5.7.0`, `android-actions/setup-android` `v4.0.4`, `gradle/actions/setup-gradle` `v5.0.2`, `actions/upload-artifact` `v7.0.2`, `actions/configure-pages` `v5.0.0`, `actions/upload-pages-artifact` `v4.0.0`, `actions/deploy-pages` `v5.0.1`, `softprops/action-gh-release` `v3.1.1`).
- **EPUBCheck `5.4.0` + SHA-256 verification (`android-ci.yml`):** Upgraded from unverified `5.3.0` to `5.4.0` and enforced `sha256sum -c` (`33350c61038e71dfb3d45a76aed04bf5481e6d5500cb780f6e98db8bbd15a28c`) before extracting.
- **Gradle distribution checksum (`android/gradle/wrapper/gradle-wrapper.properties`):** Added `distributionSha256Sum=f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6` for `gradle-8.11.1-bin.zip`.
- **Touch-target pass:** Raised sub-`40dp` icon/close/delete targets across `BookDrawers.kt` (`28 -> 48.dp`), `BookshelfScreen.kt` (`36 -> 48.dp`), `LibraryAndInfoModals.kt` (`32 -> 48.dp`), `SettingsThemesTab.kt` (`24 -> 48.dp`), `AppThemeAndInfoModals.kt` rating stars (`28 -> 40.dp`), `EditingToolsDialogs.kt` (`20 -> 36.dp`), `GlossaryToolbarSection.kt` (`20 -> 36.dp`), `ReaderSearchPanel.kt` (`24 -> 36.dp`), and `NotesAndTocToolbar.kt` (`20 -> 34.dp`).
- **`strings.xml` groundwork (`android/app/src/main/res/values/strings.xml`):** Seeded shared action, tab, bookshelf, and common string resources without altering existing Compose call sites.
- **`BUG-CURL-BG-1` (Curled page background texture capture):** Wired `ReaderControllerListener.currentReaderBgTextureBitmap()` / `currentReaderBgTextureAlpha()` to `PageTransitionCoordinator.backgroundTextureProvider` so software captures (`captureBitmap`) composite the cached `PresetTextureCache` or `BookFlowBitmapCache` texture bitmap with `ContentScale.Crop` semantics (`computeCenterCropSrcRect`, unit-tested in `BenchCaptureHelpersTest.kt`) before `WebView.draw(...)`. Prevents transparent-WebView textured themes from turning black during curls/drags/cross-chapter turns and allows `RGB_565` snapshots when `paperBgColor` is opaque.
- **`UI-STYLE-2` & `UI-SHADOW-1` (`AppStateModels.kt`, `UiTheme.kt`, `AppThemeAndInfoModals.kt`, `BookshelfScreen.kt`, `BookshelfSupport.kt`, `BookDrawers.kt`):** Added `UiStyleMode.AMOLED_FLOAT` (`AMOLED Float`, pure `#000000` ground with stepped elevated dark panels `#101015`/`#1D1D26`/`#282834` and crisp white hairline rims) in a balanced 2x2 style grid (`Material You`, `Tonal M3`, `Crisp Compact`, `AMOLED Float`; removed translucent `GLASS` because Compose surfaces without platform backdrop blur let unblurred text bleed through, and legacy `"glass"` values fall back safely to `MATERIAL_YOU`). Upgraded contrast and `background -> surface -> surfaceCard -> surfaceInput -> border` stepping across all 10 `MATERIAL_UI_PRESETS` (`text/card >= 12:1`, `muted/card >= 5.5:1`, recessed light / raised dark `surfaceInput`), kept subtle `shadowElevation` and hairline rims across cards/drawers/controls (`.clip(...)` inside `Surface` content so shadows are not clipped), and tightened `BookshelfDrawer` spacing.
- **Pre-release auto-bump (`release-apk.yml`):** Leaving `release_tag` blank on `workflow_dispatch` now inspects existing GitHub releases and git tags and auto-increments the latest pre-release (e.g., `v2.23.0-beta.1` -> `v2.23.0-beta.2`, `versionCode 2230032`).
- **`v2.23.0-beta.1` device benchmarks (`Xiaomi M2103K19I`, Android 13, `Lord of the Mysteries`, `2026-12-30`):**
  - Run 1 (`17:37:01`, `30–60 Hz`, PSS `283.1–331.5 MB`): `VERTICAL_SCROLL` p50 `16.63 ms`, `INSTANT` `19.18 ms`, `CURL` `25.13 ms` (steady `23.17 ms`, capture p50 `83.9 ms`, max `1032.8 ms`), `COVER` `30.22 ms`, `FADE` `26.55 ms`, `SHIFT` `22.16 ms`, `SLIDE` `22.27 ms`.
  - Run 2 (`17:37:59`, `50–90 Hz`, PSS `234.4–304.7 MB`): `VERTICAL_SCROLL` p50 `15.34 ms`, `INSTANT` `19.36 ms`, `CURL` `24.59 ms` (steady `23.76 ms`, capture p50 `90.1 ms`, max `897.6 ms`), `COVER` `26.15 ms`, `FADE` `20.65 ms`, `SHIFT` `19.40 ms`, `SLIDE` `18.85 ms`.
  - Both runs: `lastColdChapterPrepareMs = 2.71 ms`, `lastWarmChapterPrepareMs = 1.65 ms`, `blockedRemoteRequests = 0`, `pixelCopyCount = 0 / softwareFallbackCount = 10` (expected during benchmark runs while the Cancel bar sits over the viewport).

## Landed in `v2.23.0-alpha.9` (`UI-IMG-1`, `BUG-IMG-3`, `R3-2`, `@Suppress` Audit & Gallery/Themes Polish)

- **`UI-IMG-1` (`SettingsThemesTab.kt`):** Replaced the shared `"Color Fallback Dimmer"` label with mode-specific labels (`"White Dimmer Strength"`, `"Non-White / Photo Fallback Dimmer"`, `"Color Illustration Dimmer"`), updated `KNOCKOUT_EDGES`/`MONO_INK` descriptions to match `alpha.8`, replaced unselected `BorderStroke` outlines/buttons with tonal surfaces, and raised sub-`12sp` labels to `12sp`.
- **`BUG-IMG-3` (`readerRuntime.ts`):** Added soft `border-radius:6px` framing to `img[data-bf-img="dim"]` only when `hasTexture && isDarkTheme` so protected color fallback rectangles blend more cleanly over dark starry backgrounds (`reader_runtime.js` `62,636 / 65,536` B). Transparent cutouts keep `border-radius:0!important` and `Original` remains untouched.
- **`UI-DESIGN-2` (full `ui/` sweep):** Replaced all `OutlinedButton` chrome (`24 -> 0`) with tonal `Button` controls, removed redundant `BorderStroke` outlines on shells/cards/inputs/unselected chips (`289 -> 90`, keeping only active/selected, semantic warning/error, swatch, battery pill, preview frame, and floating pill/menu outlines), and raised all static sub-`12sp` `fontSize` literals to `12sp` (`288 -> 0`) across `android/app/src/main/kotlin/app/bookflow/reader/ui/` (including `AppThemeAndInfoModals.kt`, `SettingsVisualFontPicker.kt`, `SettingsVisualTab.kt`, `SettingsFocusTab.kt`, `SettingsGesturesTab.kt`, `NotesAndTocToolbar.kt`, `ReaderSearchPanel.kt`, `LibraryAndInfoModals.kt`, `GlossaryToolbarSection.kt`, `ReadingCalendarModal.kt`, `ConsistencyFixPreviewDialog.kt`, `SettingsMiscTab.kt`, `AiSharePromptSection.kt`, `SettingsStatusTab.kt`, `ReaderSettingsSheet.kt`, and `ReaderScreen.kt`).
- **`UI-SHELF-1` (`BookshelfScreen.kt`, from 5-screenshot device review):** Added a solid `WindowInsets.navigationBars` backdrop strip so 3-button Android nav no longer overlaps book titles/authors, removed floating heart/overflow circles from book covers (moving the overflow button to the card footer and the favorite indicator inline beside the author), equalized grid card heights (`minLines = 2`), hid `0%` progress tracks, softened the top bar (no divider, balanced icon sizing), rounded the search bar (`22.dp`) and `Resume` FAB (`16.dp`, `6.dp` elevation), used `CircleShape` filter pills, and merged Grid/List into one toggle button.
- **`R3-2` (`ReaderExportAndShareDelegate.kt`):** Added `backupMutex = Mutex()` with non-blocking `tryLock()` / `finally { unlock() }` around both `handleExportBackupUri` and `handleImportBackupUri` to prevent overlapping SAF backup reads/writes.
- **`@Suppress` audit (`33 -> 23` incl. `:migration`):** Replaced untyped `listOf(...)` hydration bundles in `ReaderSessionController.kt` with private `StartupHydrationBundle` and `MigratedHydrationBundle` data classes (eliminating 11 `@Suppress("UNCHECKED_CAST")`), removed unused `rememberCoroutineScope()` and `@Suppress("UNUSED_EXPRESSION")` in `EditingToolsDialogs.kt`, and renamed `fam` to `activeFam` in `ModalsAndDrawers.kt` (`FontLicensesDialog`) to eliminate parameter shadowing. Remaining 23 annotations across `src/main` (19 `@Suppress` + 4 `@SuppressLint`) are Android SDK/API-level compatibility suppressions plus 1 `UNUSED_PARAMETER` on `PullToLoadIndicator`.
- **`R3-5` headless Chromium smoke tests (`android/reader/runtime-js/smoke/`):** Added `fixture.html` (CSP matching `XhtmlPreparedDocument.kt`), `serve.py` (localhost-only server mapping `/_app/runtime/*` to `android/reader/webview/src/main/assets/runtime/*`), and `run-smoke.sh` (invokes global `playwright-cli`, zero `package.json` additions). Verified `ready`/`layout`/`location` events, `390x844` paged column layout (`3` pages, `maxBottomOnPage0 = 678.55 <= 844`), `goToPage(1)` (`scrollLeft = 390`), `goToEnd` (`pageHint.index = 2`), `BUG-IMG-1` enclosed-counter transparency (`cornerAlpha = 0`, `enclosedCenterAlpha = 0`, red seal preserved), `BUG-IMG-2` `mono-dark` filter, `BUG-IMG-3` `dim` `border-radius: 6px` under `hasBackgroundTexture: true` with transparent WebView backdrop, lazy `reader_extras.js` glossary replacement (`3` hits), and `ttsHighlight` with 0 console errors.
- **`BUG-TTS-1` (`readerRuntime.ts`):** Found by `R3-5`: `colorRule` under `overridePublisherColors: true` forced `background-color:transparent!important` and `color:var(--bf-fg)!important` on `[data-bf-tts-seg]` spans, hiding active read-along highlights. Added `:not([data-bf-tts-seg])`, rebuilt `reader_runtime.js` (`62,659 / 65,536` B; `68/68` unit tests pass), and confirmed amber highlight rendering (`rgba(217, 132, 14, 0.74)`) in Chromium.
- **`04-multi-font-roles.epub` (`android/app/src/main/assets/corpus/`):** Added the 4th bundled EPUB 3.0 fixture (`4,252` B, `7` entries) covering headings, drop-cap prose with Latin-ext, epigraph blockquote, monospace code listing, table, definition list, `<ruby>` gloss, and footnote backlink. Archive structure and XML/OPF/manifest/spine validated locally; EPUBCheck runs in `.github/workflows/android-ci.yml`.
- **`baseline-prof.txt` signature audit (`android/app/src/main/baseline-prof.txt`):** Fixed stale JVM descriptors for `PageTransitionCoordinator.updateInteractiveDrag` (`(FFI)V` -> `(FFIF)V`) and `captureAndAnimateTransition` (added missing `allowPixelCopy` `Z`), and added `PageCurlMath;->computeCornerCurl2D(FFZFFFFLapp/bookflow/reader/controller/Curl2DBuffer;)V`.

## Landed in `v2.23.0-alpha.8` (Visual QA Fixes, `BENCH-1b` Telemetry & `!!` Cleanup)

- **`BUG-IMG-1` (`Knockout` enclosed letter counters):** Added `knockoutTextLikeLightBgPixels` in `android/reader/runtime-js/src/imageTransform.ts` (and matching Kotlin preview in `ImageGalleryModal.kt`) so non-color text-like images (`isTextLikeLightBg && !isColorIllustration`) clear enclosed neutral-white counters, feather neutral anti-alias fringes, and keep saturated red accents opaque while color LN illustrations continue using edge-seeded `floodFillBorderWhiteKnockout`. Added unit test in `imageTransform.test.ts` (`68/68` runtime JS tests green).
- **`BUG-IMG-2` (`Mono Ink` OLED charcoal box):** Updated `img[data-bf-img="mono-dark"]` in `readerRuntime.ts` from `invert(0.9) hue-rotate(180deg)` to `invert(1) hue-rotate(180deg) contrast(1.08) brightness(0.90)` so pure `#FFFFFF` and near-white JPEG noise map to `#000000` before `screen` blending; mirrored in `ImageGalleryModal.kt`.
- **`BUG-READER-1` (Viewport clipping behind `MiniStatusBar`):** Floored `getExactViewport()` dimensions in `readerRuntime.ts`, added `.clipToBounds()` to the Compose reading viewport `Box` in `ReaderScreen.kt`, and explicitly enabled `clipChildren`/`clipToPadding` in `ReaderContainer.kt`.
- **`BENCH-1b` (Capture-path & cold/warm prepare telemetry):** Added `CapturePath` (`pixel_copy` / `software`) counts and `lastCapturePath` plus separate `lastColdChapterPrepareMs` / `lastWarmChapterPrepareMs` / `lastChapterPrepareKind` metrics across `PerfRecorder.kt`, `PageTransitionCoordinator.kt`, `ReaderHostRegions.kt`, and `ReaderActivityHelpers.kt`.
- **`UI-HYGIENE` (Zero `!!` in Kotlin `src/main`):** Removed all remaining non-null assertions across `ReaderScreen.kt`, `ReaderContainer.kt`, `ModalsAndDrawers.kt`, `UiTheme.kt`, `ReadingCalendarModal.kt`, `BookshelfScreen.kt`, `SettingsVisualFontPicker.kt`, `AppStateModels.kt`, `ReaderActivityHelpers.kt`, `ReaderSessionController.kt`, `ReaderWebViewOwner.kt`, `BookPipeline.kt`, and `EpubTermExportEngine.kt` (`21 -> 18 -> 0`).

## Landed in `v2.23.0-alpha.7` (Track BENCH-1 — Capture Pipeline & Offscreen FBO Reduction)

### BENCH-1 — Async GPU `PixelCopy`, Zero-FBO `FADE`/`SHIFT`, and Split `CurlCanvasView` Paints
- `alpha.6` benchmark (`Xiaomi M2103K19I`, `Childhood Friend of the Zenith`) confirmed chapter prep improved **~15x** (`67.0–69.2 ms` -> `4.5 ms`), `VERTICAL_SCROLL` reached `16.0 ms` p50 at 90 Hz, and `CURL` dropped from `31.1 ms` to `23.7 ms` p50 at 90 Hz. Remaining stalls traced to synchronous `WebView.draw()` software captures (`27.6–58.0 ms` p50, `69.8–85.2 ms` max), `alpha < 1f` offscreen FBO layers on `FADE`/`SHIFT`, and unfiltered/filtered double bitmap sampling in `CurlCanvasView`.
- Added async GPU `PixelCopy.request(window, ...)` capture for clean tap turns in `PageTransitionCoordinator.kt` with window-rect clipping (`computePixelCopySourceRect`), monotonic `activeCaptureToken` cancellation, race-free `pendingCaptureBitmap` lifetime tracking, and automatic fallback to software `WebView.draw()` + `prepareToDraw()`.
- Wired `canUseWindowPixelCopy()` in `ReaderContainer.kt` / `ReaderSessionController.kt` so `PixelCopy` only runs when no chrome, modal overlay, benchmark scrim, reading ruler, pull indicator, or bluelight filter overlaps the viewport.
- Removed offscreen alpha FBO layers on `FADE` and `SHIFT` by keeping `incomingView.alpha = 1f` and calling `snapshotImageView.forceHasOverlappingRendering(false)`.
- Split `CurlCanvasView` `bitmapPaint` into unfiltered `frontBitmapPaint = Paint(0)` for 1:1 unscaled front draws and `flapBitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)` for the rotated reflected underside slice.
- Added unit tests in `android/reader/controller/src/test/kotlin/app/bookflow/reader/controller/BenchCaptureHelpersTest.kt`.
- Replaced the full-screen `Color(0x99000000)` dark benchmark scrim in `ReaderScreen.kt` with a transparent touch-blocking layer and compact bottom progress/Cancel bar so live page-turn animations stay visible and GPU load matches real reading.
- Note: `canUseWindowPixelCopy()` still returns `false` while the benchmark Cancel bar sits over the bottom viewport (`!readerUiState.isBenchmarkRunning`), so benchmark runs exercise the software fallback (`prepareToDraw()` + zero-FBO + split paints) while clean reading turns exercise `PixelCopy`.
- **Verified `alpha.7` device results (`Xiaomi M2103K19I`, `16:12` @ 90 Hz vs `alpha.6` `14:05` @ 90 Hz):** `VERTICAL_SCROLL` p50 `16.0 -> 13.9 ms` / PSS `212.5 -> 181.3 MB` (`-31.2 MB`), `SLIDE` p50 `28.9 -> 16.4 ms` (`-43%`) / PSS `227.1 -> 197.2 MB` (`-29.9 MB`), `FADE` p50 `29.8 -> 17.7 ms` (`-40%`), `CURL` PSS `267.4 -> 250.1 MB` (`-17.3 MB`, p50 `26.8 ms`), `SHIFT` p99 `128.4 -> 97.3 ms`, `COVER` p99 `130.3 -> 102.5 ms`, `blockedRemoteRequests = 0`. Full table and cold-vs-warm `lastChapterPrepareMs` analysis in [`docs/ROADMAP.md`](ROADMAP.md).
- **Early `alpha.8` hygiene (`BENCH-1b` prep):** Removed 3 `!!` non-null assertions in `DiagnosticsHarness.kt` (`21 -> 18` across `src/main`) and ensured `PageTransitionCoordinator.kt` recycles unused `ARGB_8888` `PixelCopy` buffers if capture fails or falls back to `captureBitmap(...)`.
- **`alpha.7` device visual QA (`Xiaomi M2103K19I`, 18 screenshots):** `Knockout` cleanly cuts out color LN illustrations (`Ch 6`) and `Mono Ink` protects color art via fallback. Queued fixes from visual inspection (`BUG-IMG-1` enclosed letter counters, `BUG-IMG-2` `invert(0.9)` charcoal box, `BUG-READER-1` `MiniStatusBar`/top-edge line clipping, `BUG-IMG-3` dark-texture grey fallback frame, `UI-IMG-1` `Color Fallback Dimmer` label & borders) are tracked in [`docs/ROADMAP.md`](ROADMAP.md).

### N2-1 — Split `reader_runtime.js` Under `64 KiB` with Lazy CSP-Nonce Chunks
- Split `android/reader/runtime-js/src/readerRuntime.ts` into a **`62,544`-byte** core bundle (`reader_runtime.js`, down `19,346` bytes from `81,890` B) plus two lazy IIFE chunks served by `ReaderWebViewOwner.kt` at `/_app/runtime/reader_images.js` (**`6,249` B**) and `/_app/runtime/reader_extras.js` (**`17,571` B**).
- `runtimeImages.ts` holds `computeWhiteDimCurve`, `resolveEffectiveImageMode`, and `processInlineImagesInContainer`, loaded only when inline images need non-original rendering.
- `runtimeExtras.ts` holds glossary rules, paragraph edits, annotations, bionic/first-word transforms, TTS highlight, drop-cap DOM/CSS overrides, and per-role font override CSS (`#bf-extras-style`).
- Added CSP-nonce-preserving `loadRuntimeChunk(...)` (propagating `currentScript.nonce` → `script[src]` nonce → `<meta>` CSP regex fallback) with `appliedStyleEpoch` guards so no `unsafe-eval` or CSP policy loosening is required.
- Lowered the CI core budget in `android/reader/runtime-js/build.mjs` and `.github/workflows/android-ci.yml` from `81,920` B (`80 KiB`) to **`65,536` B (`64 KiB`)**, added `49,152` B (`48 KiB`) caps per lazy chunk, and updated `scripts/check-android-security.mjs` and CI diff checks to inspect all `.js` bundles under `android/reader/webview/src/main/assets/runtime/`.
- Removed unused `OutlinedButton` import and added missing `PaddingValues`/`TextButton` imports in `ReaderScreen.kt`.

### N2-2 — Scoped Offline TTS Pronunciation Engine (`SpeakAsRule`)
- Added pure-Kotlin `OfflineTtsPronunciation.kt` (`SpeakAsRuleScope` `GLOBAL`/`BOOK`, `SpeakAsRule`, `SpokenSegmentMapping`, `SpokenTextTransform`, `TtsPronunciationEngine`) using literal longest-match-first single-pass scanning (no regex backtracking) with book SHA-256 scoping (book rules win ties over global rules).
- Added exact `mapSpokenRangeToDisplay(spokenStart, spokenEnd)` projection so Android `UtteranceProgressListener.onRangeStart` word highlights stay locked onto the displayed paragraph even when rules expand or shorten text (e.g. `"Dr."` -> `"Doctor"`, `"Saint Petersburg"` -> `"SPB"`).
- Wired optional `pronunciationRules` / `bookSha256` parameters into `OfflineTtsQueue.extractChapterForSpeech(...)` (filtering rules once per chapter) and `OfflineTtsController.kt` (sending `meta.spokenText ?: displayText` to `TextToSpeech.speak(...)` while mapping highlight offsets back to displayed prose). Display text, anchors, and exported EPUBs remain unchanged.
- Added unit tests in `android/app/src/test/kotlin/app/bookflow/reader/OfflineTtsPronunciationTest.kt`. Persistence/editor UI for pronunciation rules remains queued for Phase 7.

### D.1 — Shared JS/Kotlin Parity Fixtures (`schemas/parity/`)
- Added `schemas/parity/white-dim-curve.json` (17-point SVG exposure curve vs. 256-entry LUT across `-5..100%`) and `schemas/parity/glossary-and-edits.json` (longest-match, Unicode word boundaries, disabled/no-op rules, CJK, single-pass non-chained replacement, and whitespace key normalization).
- Added TS runner `android/reader/runtime-js/src/parityFixtures.test.ts` (passing in `bun run runtime:test`, `67/67`) and Kotlin JUnit runner `android/app/src/test/kotlin/app/bookflow/reader/ParityFixturesTest.kt`.

## Landed in `v2.23.0-alpha.6` (Track N1-B, UI-DESIGN-1, BENCH-1 Prep, DOCS-1)

### UI-DESIGN-1 — Native Android Polish & Default Palette Refresh
- Added `ink-amber-dark` (`#D9A05B` on neutral charcoal `#121210`) and `warm-paper-light` (`#8C4A1C` on `#F5F1E8`) at the top of `MATERIAL_UI_PRESETS` (10 presets, balanced 5x2 grid) and switched the default preset to `ink-amber-dark` (`m3-violet-dark` remains optional) in `AppStateModels.kt` and `UiAndLibraryModelTest.kt`.
- Defaulted `UiThemeConfig.style` to `UiStyleMode.TONAL` and added persisted `useDynamicColor` for optional Android 12+ wallpaper colors in `UiTheme.kt`, `PrototypeActivity.kt`, and `AppThemeAndInfoModals.kt`.
- Removed default `BorderStroke` outlines from `OpaqueSectionCard` (wrapping content in a `Column`), `SmallStepButton`, unselected theme preset/style cards, Bookshelf search/filter chips, and unselected book cards/rows. Secondary modal/tab files still contain `BorderStroke` calls for a follow-up pass.
- Switched `SectionLabelText` to sentence case (`12sp`, `FontWeight.SemiBold`, `0sp` tracking), removed `Modifier.scale(0.80f)` on `AppToggleSwitch`, and raised cramped `10.5–11.5sp` / `13.5sp` text in `LibraryAndInfoModals.kt` and `BookshelfScreen.kt` to `12sp` / `14sp`.
- Simplified `BookshelfScreen.kt` chrome: borderless header icons, circular `+` import button (`BfPlusIcon` / `BfSortIcon` in `IconsAndBrand.kt`), single filter/sort row opening `BookshelfSortSheet`, removed the `%` cover badge pill, tightened `BookOverflowMenu` padding, and shortened the FAB label to `Resume`.

### BENCH-1 (Prep) — Idle Snapshot Pool Trim
- Added `trimIdleSnapshotPool()` in `PageTransitionCoordinator.kt` and called it on animation completion and `cancel()` so idle memory retains at most one warm snapshot bitmap slot instead of two.

### DOCS-1 — Doc-to-Code Alignment & Automated CI Guard
- Added repo-root `AGENTS.md` with module names, zero-network boundaries, UI/doc tone guidelines, and local verification commands.
- Added `scripts/check-docs.mjs` and wired it into `.github/workflows/android-ci.yml` (plus `docs/**`, `TECH_STACK.md`, and `AGENTS.md` path triggers) to verify backticked Gradle module names against `android/settings.gradle.kts`, check relative Markdown links, and check `docs/ROADMAP.md` baseline against `android/app/build.gradle.kts`.
- Fixed `docs/architecture/ARCHITECTURE.md` (`BookProfileStore` is in `:app`, not a nonexistent `reader:data` module), removed stale file/line counts in `TECH_STACK.md` and `ARCHITECTURE.md`, synced `docs/ROADMAP.md` to baseline `2.22.0 (22200)` with `81,890 / 81,920` JS bytes and plain text statuses, and tightened `README.md` intro copy while preserving all `v2.22.0` / `22200` locks.

### N1-6 — 2D Perpendicular-Bisector Corner Fold & Spine Clamping
- Added reusable zero-allocation `Curl2DBuffer`, `resolveCurlAnchorY(...)`, `clipRectAgainstCrease(...)`, and `computeCornerCurl2D(...)` in `PageCurlMath.kt` while keeping the legacy `computePageCurlGeometry(...)` API intact for backward compatibility.
- Forwarded full 2D drag coordinates (`initialDeltaX`, `initialDeltaY`, `downY`, and continuous `deltaY`) from `ReaderContainer.kt` through `PageTransitionCoordinator.kt` and `TransitionOverlayView.updateFrame(...)`, with physical spine-radius clamping against both spine endpoints and zero-allocation Sutherland-Hodgman clipping (`<= 5` vertices).

### N1-7 — True 2D Line-Reflection Mirror Matrix
- Replaced the horizontal-only `setScale(-1f, 1f)` flip inside `CurlCanvasView` (`PageTransitionCoordinator.kt`) with an exact 2D line-reflection `Matrix` across `(P - M) · n̂ = 0` (`reflectM0..reflectM5`) so reflected text and illustrations meet their uncurled halves right on the angled seam.

### N1-8 — Crease-Rotated Contact Shadows & Flap Shading
- Replaced horizontal `shadowForwardShader`/`shadowBackwardShader` gradients with a unified crease-rotated `contactShadowShader` aligned perpendicular to the crease (`atan2(ny, nx)`), casting a tight contact shadow over the revealed page plus a rotated underside depth gradient spanning the folded flap.

### N1-9 — Matte OLED Paper Underside & Seam Cleanup
- Deepened dark-theme flap underside shades to matte charcoal (`#141417` → `#28282E` → `#202025` → `#141417`), reduced reflected bleed-through alpha from `44` to `26` on OLED dark (`30` on light paper), and replaced bright lavender-white borders with a subtle hairline (`strokeWidth = 1f`, dark alpha `<= 24`).

### N1-10 — Natural Tap-Turn Corner Arc & Verification
- Seeded tap turns, chapter-hold turns, and mid-band short horizontal drags with `anchorY = 0.85 * height` and smooth drag-release interpolation back to `0` (revert) or `1` (commit) with zero per-frame allocations in `CurlCanvasView.onDraw(...)`.
- Added unit tests in `android/reader/controller/src/test/kotlin/app/bookflow/reader/controller/PageCurl2DMathTest.kt`.
- Deferred next: **BENCH-1** (capture latency / graphics PSS across `CURL`/`COVER`/`FADE`/`SHIFT`/`SLIDE`), on-device 60/90 Hz curl frame-time check, and Track **N2** (`reader_runtime.js` split below `64 KiB` + scoped TTS `SpeakAsRule`).

## Landed in `v2.23.0-alpha.5` (HEALTH-2 — Unified EPUB 3 Validator & Health Report)

### HEALTH-2 — Unified `EpubStructuralValidator` & EPUB 3 Error Detection
- Upgraded `EpubStructuralValidator.kt` with a `checkCancelled` hook, safe bare `<!DOCTYPE html>` stripping (keeping XXE / entity-expansion strictly disabled), and EPUB 3 / Apple Books checks:
  - `FOREIGN_MEDIA_TYPE` (`ERROR`) for non-core spine MIME types (e.g. `text/plain`) without a core-media fallback.
  - `INVALID_LANDMARKS` (`ERROR`) for missing/duplicate `epub:type` or empty `href` inside `<nav epub:type="landmarks">`.
  - `MALFORMED_XHTML` (`ERROR`) for unclosed/invalid XHTML documents.
  - `INVALID_FONT` (`ERROR`) validating TTF/OTF/WOFF/WOFF2 magic bytes against declared MIME types (skipping `META-INF/encryption.xml` obfuscated fonts).
  - `INVALID_OPF_METADATA`, `INVALID_RESOURCE_URI`, `MISSING_ITEM_PROPERTY` (`mathml`/`scripted`), and header-only `IMAGE_COMPATIBILITY` (`WARNING`: progressive/CMYK JPEG, >5.6 MP, RGBA cover PNG).
- Extended `EpubEditingMoatEngine.kt` with `HealthIssueSeverity.ERROR`, matching `HealthIssueKind` entries, `CSS_OVERRIDE_BLOAT` (`!important` count > 20), hoisted `ATTR_REF_REGEX`, optional `structuralReport` merging, and severity-first sorting (`ERROR` → `WARNING` → `INFO`).
- Wired `EpubStructuralValidator.validate(epubFile, checkCancelled)` into `BookHealthReportTab` (`EditingToolsDialogs.kt`) on `Dispatchers.IO`, with red/amber/neutral styling, summary counts, and Cancel support. Passed `epubFile` from both Reader and Bookshelf `BookToolsModal` call sites (`ReaderHostRegions.kt`).
- Added unit tests in `android/core/epub/src/test/kotlin/app/bookflow/core/epub/EpubHealthUnifiedTest.kt`.
- Deferred next: **N1-B** (2D Corner-Curl overhaul) and **BENCH-1** (capture latency / graphics PSS).

## Landed in `v2.23.0-alpha.4` (Stability, Memory & Discoverability Fixes)

### OOM-1 — Streaming Low-Heap Consistency & Find/Replace (`OutOfMemoryError` Fix)
- Refactored `ConsistencyAnalyzer` with `findClustersStreaming(...)`, replacing retained `HashSet<String>` paragraph word sets with dense integer token IDs and a single flat `-1`-delimited `IntArray` buffer. Exact paragraph co-occurrence counts are computed in one linear pass over candidate pairs only — **zero accuracy loss, zero sampling, zero artificial limits**.
- Added `EpubEditingMoatEngine.extractPlainTextFromXhtml(...)` and `findProperNameClustersStreaming(...)` so scanning never parses full DOM ASTs for Consistency.
- Removed the eager all-chapter `chaptersCache` preload from `BookToolsModal` (`EditingToolsDialogs.kt`). Consistency now runs asynchronously on `Dispatchers.Default` with live `done / total` progress bar, instant Back/Cancel support (`ensureActive()`), and safe `OutOfMemoryError` reporting.
- Converted **Book-Wide Find & Replace** to stream one chapter at a time on **Find** (stopping at `200` matches, pre-filtering raw XHTML when safe, zero retained ASTs) with **Stop** cancellation and progress feedback.

### UI-ABOUT-1 — About BookFlow License Card Overlap
- Wrapped the rows and divider inside **Typography & Open Licenses** (`LibraryAndInfoModals.kt`) in a vertical `Column(Modifier.fillMaxWidth())` so `OpaqueSectionCard` no longer stacks both rows on top of each other.

### HEALTH-1 — Front-Matter `MISSING_NAV_ENTRY` False Positives
- Added `EpubEditingMoatEngine.isFrontMatterSpineItem(...)` so standard front-matter spine items (`cover`, `titlepage`, `synopsis`, `inline_toc`, `copyright`, `colophon`, `dedication`, `epigraph`, etc., with optional leading index prefixes like `01_titlepage`) are no longer flagged as missing TOC entries while unlinked body chapters continue to be reported.

### UI-TOOLS-1 — Direct Consistency & EPUB Health Menu Entries
- Added **Check Name Consistency** and **Check EPUB Health** directly to both the Reader overflow menu (`ReaderScreen.kt`) and the Bookshelf per-book 3-dot overflow menu (`BookshelfScreen.kt`), launching `BookToolsModal` straight to the relevant tab using a lifecycle-managed ephemeral `EpubArchiveSession` on the shelf (`ReaderHostRegions.kt`, `ReaderStateHolders.kt`, `PrototypeActivity.kt`).

### Tests & Deferred Queue
- Added `android/core/epub/src/test/kotlin/app/bookflow/core/epub/ConsistencyStreamingAndHealthTest.kt` (streaming parity + exact co-occurrence, early cancellation, XHTML text stripping, and front-matter health filtering).
- Deferred to subsequent pre-releases: **N1-B** (2D Corner-Curl overhaul), **HEALTH-2** (unified `EpubStructuralValidator` + EPUB 3 errors), and **BENCH-1** (capture latency / graphics PSS).

## Landed in `v2.23.0-alpha.3` (Track N1 — Image Rendering & OLED White-Dimmer Overhaul)

### N1-1 — Highlight-Only White Background Dimmer (`0%–60%`)
- Added `computeWhiteDimCurve` (`android/reader/runtime-js/src/imageTransform.ts`) and matching 256-entry `computeWhiteDimCurveLut` (`android/core/model/src/main/kotlin/app/bookflow/core/model/BookModels.kt`) with an adaptive monotonic knee (`ceiling = 1 - dim * 0.6`, `knee = min(0.78, ceiling - 0.08)`). Shadows and midtones stay 1:1 while bright white paper glare softens cleanly.
- Wired inline `<svg id="bf-wd-svg"><filter id="bf-wd" color-interpolation-filters="sRGB">...</filter></svg>` inside `readerRuntime.ts` and non-mutating off-main LUT rendering inside `ImageGalleryModal.kt`.

### N1-2 — Auto Color vs. Monochrome Classifier
- Extended `classifyTextLikeImagePixels` with saturation/chroma histogram checks (`isColorIllustration`, `colorfulRatio >= 0.08`) cached by compact bitmask (`statsCache`, max 128 entries) so color light-novel illustrations are automatically protected from destructive B&W inversion/ink-lift.

### N1-3 — Safe Border Flood-Fill Knockout
- Added edge-seeded `Int32Array` flood-fill (`floodFillBorderWhiteKnockout` in JS, matching `IntArray` flood-fill in `ImageGalleryModal.kt`) with 1 px edge feathering. Removes only border-connected white background pixels, keeping interior whites (eyes, shirts, teeth) and dark hair/linework opaque and unbleached.

### N1-4 — 4-Mode Image Selector & Per-Image Gallery Override
- Added `ImageRenderMode` (`Original` · `Dim White` · `Knockout` · `Mono Ink`), `imageRenderMode`, and `imageWhiteDimPercent` (default `35`, clamped `0..60`) across `BookModels.kt`, `BundledFontCatalog.kt`, and `AppStateModels.kt` (with automatic JSON migration from legacy booleans).
- Replaced the two legacy switches in `SettingsThemesTab.kt` with a 4-mode selector (`Dim White ★` recommended) and dimmer strength slider.
- Added tap-to-cycle and a 4-chip **per-image override** row inside `ImageGalleryModal.kt` lightbox without altering global prefs.
- Added tests in `android/reader/runtime-js/src/imageTransform.test.ts` and `android/app/src/test/kotlin/app/bookflow/reader/data/ImageRenderModeTest.kt`.

### N1-5 — Manual Device Regression Note
- On-device OLED visual check (4-image matrix: B&W manga, white-border color LN illustration, transparent icon/callout, dark-bg plate on `Xiaomi M2103K19I`) remains a manual verification step after CI builds `v2.23.0-alpha.3`.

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

1. Verify `v2.23.0-beta.1` (`2230031`) in GitHub Actions (`android-ci.yml` EPUBCheck `5.4.0` + unit tests + `lintDebug` + debug APK; `release-apk.yml` signed R8 release APK via tag or `workflow_dispatch`)
2. Complete `Xiaomi M2103K19I` beta soak & device re-checks (`MEM-1`, `N1-5`, `BUG-IMG-1/2/3`, `BUG-READER-1`, `BUG-TTS-1`, `UI-IMG-1`, `UI-SHELF-1`, 200% font scale pass)
3. Commit `gradlew` + `gradle-wrapper.jar` from a local Gradle environment and add initial `androidTest` CI job ahead of `beta.2` / `rc.1`

## Verification Note

In environments without JDK / Gradle / Android SDK, Kotlin compilation, JUnit execution, and APK assembly run via `android-ci.yml` (`main`) and `release-apk.yml` (pre-release tags or `workflow_dispatch`).
