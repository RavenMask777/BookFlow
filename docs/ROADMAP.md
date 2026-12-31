# BookFlow Roadmap

**Baseline version:** `2.22.0 (22200)` · **Pre-release queue:** `v2.23.0-beta.5` (`2230035`) → `v2.23.0-rc.1` (`2230061`) → `v2.23.0` (`2230099`) (notes in [`docs/DEV_NEXT.md`](DEV_NEXT.md)) · **License:** `GPL-3.0-or-later` (`<= v2.19.0` remains `Apache-2.0`) · **Last updated:** 31 December 2026

Reference device: `Xiaomi M2103K19I` (Android 13 / API 33, 4 GB RAM, WebView `159.0.8154.107`) · Stress corpus: `Childhood Friend of the Zenith` (1,254 spine items, 36.06 MB XHTML).

---

## Guardrails

1. **Zero network, zero background services:** No `INTERNET`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, or `WAKE_LOCK` (`node scripts/check-android-security.mjs`).
2. **Core JS ceiling (`64 KiB`):** Keep `android/reader/webview/src/main/assets/runtime/reader_runtime.js` `<= 65,536` bytes (`64,560` B today, `976` B free). Lazy chunks `reader_images.js` (`11,003` B) and `reader_extras.js` (`19,730` B) stay `<= 49,152` B each.
3. **Showcase lock during pre-releases:** Keep `package.json`, `android/app/build.gradle.kts`, `README.md`, `CHANGELOG.md`, `RELEASE_NOTES.md`, and `src/utils/releaseHelpers.ts` locked to stable `2.22.0 (22200)` until public promotion (`node scripts/check-version-sync.mjs --prerelease`).
4. **Module & test hygiene:** Keep `org.json:json` in `testImplementation` only, avoid `material-icons-*`, preserve `OFL-1.1` / `Apache-2.0` (`<= v2.19.0`) notices, and run `node scripts/check-docs.mjs` after doc or module edits.

---

## Live Codebase Audit (31 December 2026)

| Metric | Current Value | Target |
| :--- | :--- | :--- |
| Kotlin `src/main` non-null assertions (`!!`) | **0** *(down from 21 -> 18 -> 0 across `src/main`)* | 0 unguarded in core paths |
| Kotlin `src/main` `@Suppress` / `@SuppressLint` | **23** *(19 `@Suppress` + 4 `@SuppressLint`, incl. `:migration`)* | Keep only SDK/API-level suppressions |
| `empty_catch` / `TODO` / `FIXME` / `HACK` | **0 / 0** | Keep at 0 |
| `ui/` `BorderStroke` calls | **90** *(down from 289 -> 259 -> 175 -> 90; active, semantic, swatch, battery, preview & floating pill outlines only)* | Tonal surfaces by default |
| `ui/` sub-`12sp` `fontSize` literals | **0** *(down from 288 -> 248 -> 148 -> 0; `0` `OutlinedButton` across all `ui/` files)* | `>= 12sp` labels, `>= 14sp` body |
| GitHub Actions `uses:` pins | **22 / 22** SHA-pinned across 3 workflows | **22 / 22** SHA-pinned |
| Kotlin unit test files | **38** | Growing with parity & TTS tests |
| Runtime JS tests (`npm run runtime:test`) | **72 / 72** *(incl. `D.1` parity, `BUG-IMG-1`, `I-05..I-07`, `R-30..R-33`)* | Keep 100% green |
| Runtime bundles (`reader_runtime` / `images` / `extras`) | **64,560 / 11,003 / 19,730 B** | Core `<= 65,536` B |

---

## Device Benchmark Baselines (`Xiaomi M2103K19I`)

All runs: `Childhood Friend of the Zenith`, `epub-default`, `20 px`, `condense 80%`, `animationSpeed 320 ms`, `warmupTurnsDiscarded = 2`, **`blockedRemoteRequests = 0`**.

| Mode | `v2.22.0` (`22:42`, 90 Hz) | `alpha.6` (`14:05`, 90 Hz) | `alpha.7` (`16:11`, 60 Hz) | `alpha.7` (`16:12`, 90 Hz) | `alpha.6 -> alpha.7` (90 Hz) |
| :--- | :---: | :---: | :---: | :---: | :--- |
| **VERTICAL_SCROLL** | 21.0 ms / 174.8 MB | 16.0 ms / 212.5 MB | 17.5 ms / 219.5 MB | **13.9 ms / 181.3 MB** | `-2.1 ms` p50, **`-31.2 MB` PSS** |
| **INSTANT** | 24.6 ms / 226.4 MB | 21.8 ms / 240.7 MB | 23.5 ms / 261.7 MB | **19.2 ms / 224.7 MB** | `-2.6 ms` p50, `-16.0 MB` PSS |
| **CURL** | 31.1 ms / 248.0 MB | 23.7 ms / 267.4 MB | 25.0 ms / 268.0 MB | 26.8 ms / **250.1 MB** | `+3.1 ms` p50, **`-17.3 MB` PSS** |
| **COVER** | 37.7 ms / 216.2 MB | 37.9 ms / 227.4 MB | 31.1 ms / 219.0 MB | **35.5 ms / 218.6 MB** | `-2.4 ms` p50, p99 `130 -> 102 ms` |
| **FADE** | 28.8 ms / 234.8 MB | 29.8 ms / 249.2 MB | 23.8 ms / 243.0 MB | **17.7 ms / 241.8 MB** | **`-12.1 ms` p50 (-40%)**, `-7.4 MB` |
| **SHIFT** | 30.0 ms / 267.0 MB | 30.1 ms / 267.9 MB | 22.8 ms / 265.3 MB | **25.6 ms / 263.2 MB** | `-4.5 ms` p50, p99 `128 -> 97 ms` |
| **SLIDE** | 28.8 ms / 225.6 MB | 28.9 ms / 227.1 MB | 22.1 ms / 210.3 MB | **16.4 ms / 197.2 MB** | **`-12.5 ms` p50 (-43%)**, **`-29.9 MB`** |

*(Format: `frameP50Ms / totalPssMb`.)*

### Root-Cause Analysis from `alpha.7` Telemetry
1. **Zero-FBO & split paints worked immediately:** `VERTICAL_SCROLL` beat `16.67 ms` (`13.9 ms` p50), `SLIDE` hit `16.4 ms` (-43%), `FADE` hit `17.7 ms` (-40%), and Total PSS dropped **16–31 MB** across modes (`nativeHeapAllocatedMb` fell from `65.6–78.6 MB` back to `54.5–65.4 MB`).
2. **Remaining p99 spikes are software capture (`WebView.draw()`):** `mainThreadP50Ms` is only `0.79–2.11 ms` and `syncP50Ms` is `0.09–0.19 ms`, while `captureStats.p50Ms` stayed `28.1–54.4 ms` (`max 65–70 ms`) because `canUseWindowPixelCopy()` returns `false` while `isBenchmarkRunning == true` (the bottom Cancel pill sits over the capture rect). `BENCH-1b` must measure true `PixelCopy` latency on device and recycle failed `PixelCopy` buffers.
3. **`lastChapterPrepareMs` note (`44.9 ms` vs `4.5 ms`):** The `alpha.7` benchmark snapshot reported a single cold uncached Stage-A chapter prepare (`lastLayoutCacheHit: false`) captured before the run (repeated across all 7 modes because the suite stays on one chapter), whereas `alpha.6` opened on a warm cached chapter (`4.5 ms`). Track cold vs warm prepare separately in `BENCH-1b`.

---

## `alpha.7` Device Visual & Image QA (`Xiaomi M2103K19I`, 18 Screenshots)

Tested on the OLED starry textured background across `Ch 6` (color anime LN illustration) and `Ch 64` (B&W + red text posters).

- **Verified working:**
  - `Knockout` cuts out white borders cleanly on color LN illustrations (`Ch 6`) while keeping interior whites (shirt highlights, eyes, skin) and dark linework intact.
  - `Mono Ink` auto-protects color illustrations (`Ch 6`) by falling back to `Dim White` instead of inverting artwork.
  - Bottom `MiniStatusBar` (`43%`, clock, chapter title, `%`) is legible and well-spaced on the starry theme.

| ID | Severity | Target | Finding & Fix Direction |
| :--- | :---: | :---: | :--- |
| **`BUG-IMG-1`** | High | `alpha.8` *(code on `main`)* | **`Knockout` traps opaque grey blobs inside enclosed letter counters on text-like images.** Fixed in code via `knockoutTextLikeLightBgPixels` (`imageTransform.ts`) and matching Kotlin preview (`ImageGalleryModal.kt`) for `isTextLikeLightBg && !isColorIllustration`: clears enclosed neutral-white counters, feathers neutral fringes, and keeps saturated red accents opaque while preserving `floodFillBorderWhiteKnockout` for color LN art. *Pending device re-check (`N1-5`).* |
| **`BUG-IMG-2`** | High | `alpha.8` *(code on `main`)* | **`Mono Ink` leaves a visible charcoal rectangle on OLED black / starry themes.** Fixed in code: `readerRuntime.ts` now uses `filter:invert(1) hue-rotate(180deg) contrast(1.08) brightness(0.90)` (mapping `#FFFFFF` and near-white JPEG noise to `#000000` before `screen` blending), mirrored in `ImageGalleryModal.kt`. *Pending device re-check (`N1-5`).* |
| **`BUG-READER-1`** | High | `alpha.8` *(code on `main`)* | **Bottom line clipped behind `MiniStatusBar` and top-edge sliced glyphs in `Ch 6`.** Fixed in code: floored `getExactViewport()` `vw`/`vh` (`readerRuntime.ts`), added `.clipToBounds()` on the reading viewport `Box` (`ReaderScreen.kt`), and explicitly enabled `clipChildren`/`clipToPadding` (`ReaderContainer.kt`). *Pending device re-check.* |
| **`BUG-IMG-3`** | Medium | `alpha.9` *(code on `main`)* | **`Dim White 60%` / `Mono Ink` protected fallback renders a flat grey frame on dark starry themes.** Added subtle `border-radius:6px` framing on `img[data-bf-img="dim"]` only when `hasTexture && isDarkTheme` in `readerRuntime.ts` (keeps `data-bf-processed="transparent"` at `border-radius:0!important` and `Original` untouched). *Pending device re-check.* |
| **`UI-IMG-1`** | Low | `alpha.9` *(code on `main`)* | **`Themes` tab image controls clarity & remaining borders.** Replaced identical `"Color Fallback Dimmer"` with mode-specific labels (`"White Dimmer Strength"`, `"Non-White / Photo Fallback Dimmer"`, `"Color Illustration Dimmer"`), updated `KNOCKOUT_EDGES`/`MONO_INK` descriptions for `alpha.8`, moved unselected chips/buttons/input to tonal surfaces, and raised sub-`12sp` labels to `12sp`. *(Note: violet accents in the device screenshot reflect the user's persisted `m3-violet-dark` preset; migration preserves user-chosen presets.)* |
| **`BUG-TTS-1`** | High | `alpha.9` *(code on `main`)* | **TTS read-along highlight spans hidden when `overridePublisherColors` is enabled.** Caught by `R3-5` headless Chromium smoke test: `colorRule` forced `background-color:transparent!important` and `color:var(--bf-fg)!important` on every `span` except annotations/firstword. Added `:not([data-bf-tts-seg])` in `readerRuntime.ts` (`reader_runtime.js` `62,659 / 65,536` B) and verified visible amber highlight (`rgba(217, 132, 14, 0.74)`) in Chromium. |

---

## Completed Foundation (`v2.20.0` – `v2.23.0-alpha.7`)

- **Stable foundation (`v2.20.0` – `v2.22.0`):** `GPL-3.0-or-later` switch, `V219-1`–`9`, `ANIM-1`–`3`, `MODE-1`, `NEW-1`/`2`/`4`/`6`/`7`, `CSS-1`, `BENCH-AUTO-1`–`4`, `PERF-H1`–`H4`, `M1`–`M2`, Consistency (`CON-1`–`7`), AI Share, Glossary Packs, Find & Replace, In-Book Search, `OfflineTtsController` guards, `proguard-rules.pro`, `baseline-prof.txt`, and `check-version-sync.mjs`.
- **Skipped (already implemented):** `R2-1` / `N5-6` (saved custom palettes), `R2-2` / `N5-6` (footer-corner taps), `R6-22` (scroll-mode swipe lock).
- **`v2.23.0-alpha.1` – `alpha.2`:** `R3-4` (`NaturalOrderComparator`), `R3-1` (`EpubStructuralValidator`), `R3-3` (`SessionExportLog`), `R6-19` (bookmark sort toggle), `R6-20` (keyboard shortcuts), `R6-10` (EPUB `page-list`), `R6-11` (chapter progress `%`), `R6-12` / `N5-7` (scrubber markers).
- **`v2.23.0-alpha.3` (`N1-A`):** `N1-1`–`N1-4` (highlight-only white dimmer, color/mono classifier, border flood-fill knockout, 4-mode selector + per-image override). *(`N1-5` partial pass on `Xiaomi M2103K19I`: `Knockout` color LN cutout and `Mono Ink` color protection confirmed; text-poster & OLED checks gated on `BUG-IMG-1`, `BUG-IMG-2`, and Light/Sepia pass.)*
- **`v2.23.0-alpha.4`:** `OOM-1` (streaming low-heap Consistency & Find/Replace), `UI-ABOUT-1` (license card overlap fix), `HEALTH-1` (front-matter filter), `UI-TOOLS-1` (direct menu entries).
- **`v2.23.0-alpha.5`:** `HEALTH-2` (unified EPUB 3 validator, severity sorting).
- **`v2.23.0-alpha.6`:** `N1-6`–`N1-10` (2D perpendicular-bisector corner curl, line-reflection matrix, crease-rotated shadows, matte OLED underside), `UI-DESIGN-1` (Ink & Amber / Warm Paper defaults, borderless shelf/theme/about cards, `BookshelfSortSheet`), `trimIdleSnapshotPool()`, and `DOCS-1` (`AGENTS.md`, `check-docs.mjs`).
- **`v2.23.0-alpha.7` (code on `main`):**
  - `BENCH-1`: Async GPU `PixelCopy` capture with software fallback + `prepareToDraw()`, zero-FBO `FADE`/`SHIFT`, split `CurlCanvasView` paints, transparent benchmark overlay, `BenchCaptureHelpersTest`.
  - `N2-1` / `D.8`: Split `reader_runtime.js` from `81,890` B to **`62,544 / 65,536` B** (`64 KiB` CI ceiling) with lazy CSP-nonce `reader_images.js` (`6,249` B) and `reader_extras.js` (`17,571` B), updated security/bridge/CI checks.
  - `N2-2`: Scoped pure-Kotlin TTS `SpeakAsRule` pronunciation engine with exact spoken-to-display highlight offset mapping (`OfflineTtsPronunciation.kt`, `OfflineTtsPronunciationTest.kt`).
  - `D.1`: Shared JS/Kotlin parity fixtures under `schemas/parity/` (`white-dim-curve.json`, `glossary-and-edits.json`), verified by `parityFixtures.test.ts` and `ParityFixturesTest.kt`.
- **`v2.23.0-alpha.8` (code on `main`, pending device verification):**
  - `BUG-IMG-1` & `BUG-IMG-2`: Added `knockoutTextLikeLightBgPixels` for non-color text-like images (`imageTransform.ts` + `ImageGalleryModal.kt` + unit test) and updated `mono-dark` filter to `invert(1) hue-rotate(180deg) contrast(1.08) brightness(0.90)` for true `#000000` OLED blending.
  - `BUG-READER-1`: Floored `getExactViewport()` dimensions in `readerRuntime.ts`, added `.clipToBounds()` on the Compose reading viewport `Box`, and set `clipChildren`/`clipToPadding` in `ReaderContainer.kt`.
  - `BENCH-1b`: Added `CapturePath` (`pixel_copy`/`software`) counters & `lastCapturePath` plus separate `lastColdChapterPrepareMs` / `lastWarmChapterPrepareMs` / `lastChapterPrepareKind` telemetry across `PerfRecorder.kt`, `PageTransitionCoordinator.kt`, `ReaderHostRegions.kt`, and `ReaderActivityHelpers.kt`.
  - `UI-HYGIENE`: Removed all remaining **18** Kotlin `src/main` `!!` assertions (`21 -> 0`).
- **`v2.23.0-alpha.9` (code on `main`, pending device verification):**
  - `UI-IMG-1` & `BUG-IMG-3`: Clarified `SettingsThemesTab.kt` mode-specific dimmer labels and `alpha.8` descriptions, moved unselected controls to tonal surfaces, raised labels to `>= 12sp`, and added `border-radius:6px` framing for `img[data-bf-img="dim"]` when `hasTexture && isDarkTheme` (`readerRuntime.ts`).
  - `UI-DESIGN-2` (full `ui/` sweep complete): Cleaned all Kotlin UI files under `android/app/src/main/kotlin/app/bookflow/reader/ui/` (`BorderStroke` `289 -> 90`, sub-`12sp` `fontSize` `288 -> 0`, `OutlinedButton` `24 -> 0`), keeping borders only on active/selected states, semantic warnings/errors, color swatches, battery pill icon, live status preview frame, and floating pills/menus.
  - `UI-SHELF-1` (from 5-screenshot device review): Added solid `WindowInsets.navigationBars` backdrop strip so 3-button Android nav never overlaps book titles/authors, removed floating heart/overflow circles from book covers (moving menu into card footer and favorite heart inline beside author), equalized grid card heights (`minLines = 2`), hid `0%` progress tracks, rounded the search bar (`22.dp`) and `Resume` FAB (`16.dp`, `6.dp` elevation), unified Grid/List into one toggle icon, and dropped the harsh header divider.
  - `R3-2`: Added non-blocking `Mutex` (`backupMutex.tryLock()`) around SAF backup export and import in `ReaderExportAndShareDelegate.kt`.
  - `@Suppress` audit (`33 -> 23` incl. `:migration`): Replaced untyped `listOf(...)` hydration bundles in `ReaderSessionController.kt` with `StartupHydrationBundle` / `MigratedHydrationBundle` (removing 11 `@Suppress("UNCHECKED_CAST")`), removed obsolete `@Suppress("UNUSED_EXPRESSION")` + unused `rememberCoroutineScope()` in `EditingToolsDialogs.kt`, and fixed `fam` shadowing in `ModalsAndDrawers.kt`.
  - `R3-5` & `BUG-TTS-1`: Added CSP-hardened headless Chromium smoke suite under `android/reader/runtime-js/smoke/` (`fixture.html`, `serve.py`, `run-smoke.sh`, run via global `playwright-cli`) verifying paged layout, `BUG-READER-1`, `BUG-IMG-1/2/3`, lazy `reader_images.js`/`reader_extras.js`, glossary replacement, `goToPage`/`goToEnd`, and `ttsHighlight` with 0 console errors. The smoke test caught and fixed `BUG-TTS-1` (`:not([data-bf-tts-seg])` in `readerRuntime.ts`).
  - `04-multi-font-roles.epub`: Added 4th bundled EPUB 3.0 corpus fixture under `android/app/src/main/assets/corpus/` exercising headings, prose/drop-cap, epigraph blockquote, monospace code, table, definition list, ruby gloss, and footnote backlinks (structurally validated locally; EPUBCheck runs in CI).
  - `baseline-prof.txt`: Fixed stale JVM descriptors for `updateInteractiveDrag(FFIF)V` and `captureAndAnimateTransition(...ZJIZZL...)V`, and added hot `PageCurlMath;->computeCornerCurl2D(FFZFFFFLapp/bookflow/reader/controller/Curl2DBuffer;)V`.

---

## `v2.23.0` Promotion Train (Monotonic `versionCode`)

Formula from `.github/workflows/release-apk.yml`: `major*1_000_000 + minor*10_000 + patch*100 + stage` (`alpha.N` = `N`, `beta.N` = `30+N`, `rc.N` = `60+N`, stable = `99`).

| Step | Tag (`versionCode`) | Primary Focus | Exit Gate |
| :---: | :--- | :--- | :--- |
| **1** | `v2.23.0-alpha.8` (`2230008`) | **Code on `main`:** `BENCH-1b` (failed `PixelCopy` recycle + capture-path/cold-warm prepare telemetry), `BUG-IMG-1`, `BUG-IMG-2`, `BUG-READER-1`, `UI-HYGIENE` (`0` `!!` in `src/main`). **Device gates:** `MEM-1` (verify `alpha.7` PSS savings across repeated turns) & `N1-5` (4-image OLED + Light/Sepia re-check). | Clean `PixelCopy` p50/p99 measured on device; no PSS leak trend; zero trapped letter counters or charcoal `mono-dark` boxes; `Ch 6` lines unclipped; `N1-5` passed. |
| **2** | `v2.23.0-alpha.9` (`2230009`) | **Completed in code:** **`UI-IMG-1`**, **`BUG-IMG-3`**, **`BUG-TTS-1`**, **`UI-SHELF-1`**, **`R3-2`** (SAF backup mutex), **`R3-5`** (headless Chromium smoke suite), **`04-multi-font-roles.epub`**, **`baseline-prof.txt`** descriptor fixes, **`@Suppress` audit** (`33 -> 23` incl. `:migration`), **`UI-DESIGN-2`** sweep (`BorderStroke` `289 -> 90`, sub-`12sp` `fontSize` `288 -> 0`, `OutlinedButton` `24 -> 0`), touch-target pass, and `strings.xml` seed resources. | Clean `lintDebug`, `0` `!!` across `src/main`, ready for beta freeze. |
| **3** | `v2.23.0-beta.1` (`2230031`) | **Completed:** SHA-pinned **22 / 22** GitHub Action `uses:`, EPUBCheck `5.4.0` + SHA-256, Gradle wrapper checksum, `UI-STYLE-2` (`AMOLED Float`, `GLASS` removed), `BUG-CURL-BG-1`, touch-target pass, `strings.xml` seed. | CI & device benchmarks recorded (`DEV_NEXT.md`). |
| **4** | `v2.23.0-beta.4` (`2230034`) | **Completed:** UI contrast/shadow bleed fixes, `I-01`/`I-02`, `R-01`–`R-29`, `N-01` Back handling, `I-04`–`I-07` (`Condense != 100%` panel images), `R-30`–`R-33` (spoilers, inline SVGs, `<ruby>`). | Verified locally in headless Chromium + `72/72` JS tests. |
| **5** | `v2.23.0-beta.5` (`2230035`) | **Active — final hardening beta:** `R8-01` (`MigrationPhase` keep rule), `S-01`–`S-05` (XHTML/URI escaping, zip-entry & stream copy caps, `FileProvider` atomic write & pruning, CSS font-family & finite-float guards), `M-01` (migration resume/cleanup/16 MiB font cap), `N-02` (bounded prefetch executor), `R-34` (duplicate export fix), `R-35`/`P-01` (hex guard & cached annotation stream), 50-cycle soak test & round-trip script. | Green CI (unit tests, Lint, EPUBCheck `5.4.0`, signed R8 APK) + physical-device soak sign-off. |
| **6** | `v2.23.0-rc.1` (`2230061`) | Clean in-place upgrade dry run over `v2.22.0 (22200)`, `apksigner`/permission check, staged `README.md`/screenshots (`rc.2` `2230062` only if blocker found). | Upgrade preserves all data/migrations; zero open blockers. |
| **7** | **`v2.23.0` (`2230099`)** | Sync all stable version sources (`check-version-sync.mjs`), update `docs/ROADMAP.md` baseline to `2.23.0`, tag `v2.23.0` (`make_latest: true`), deploy Pages, reset `DEV_NEXT.md` for `v2.24.0-alpha.1`. | Live APK checksum verified, fresh + upgrade install tested. |

---

## Post-`v2.23.0` Tracks

### `v2.24.0` — Architecture (`D`), TTS Precision (`N2`), Typography & RTL (`E`)
- **Architecture:** `D.2` remove duplicate JS edit/glossary engines (gated on `D.1`), `D.3` stable block IDs, `D.6` split large Kotlin files (`ReaderSessionController.kt`, `ReaderHostRegions.kt`, `AppStateModels.kt`, `ModalsAndDrawers.kt`), `D.7` bridge contract codegen. *(Done in code: `D.8`, `D.1`.)*
- **TTS Precision:** `N2-3` UTF-16 offset map hardening *(core mapping done in `N2-2`)*, `N2-4` CSS Custom Highlight API (`CSS.highlights`), `N2-5` WPM word-pacing fallback + paged Follow pill.
- **RTL & Typography:** `REN-1` / `NEW-5` wire `BookManifest.pageProgressionDirection` end-to-end, `TYP-4` (`preservePubTypography`), `TYP-5` (`font-synthesis`).

### `v2.25.0` — Editing Power, Lore & Safe AI Round-Trips (`N3`, `N4`, `F`)
- `N3-1` Spoiler-safe Lore / Character Codex & inline X-Ray (`firstSeenChapter <= currentChapter`).
- `N3-2` Updated-book carry-over (re-import paragraph diffing).
- `N3-3` / `NEW-3` Persistent append-only edit history & selective rollback.
- `N3-4` Regex cleanup presets with dry-run diff preview & ReDoS guard.
- `N3-5` Cross-library instant search (`SQLite FTS5`).
- `N4-1` LitRPG / system-panel non-speech cue classifier for TTS.
- `N4-2` Hash-checked AI verification packs (`chapterContentHash` + stale-hash rejection + grouped diff preview).
- `N4-3` Offline dialogue & speaker hints.
- Phase 7 extras: pronunciation rule persistence/editor UI for `N2-2`, time-left estimates, private bug report, optional Edit Source.

### `v2.26.0` — Power-Reader, Library & Localization (`N5`, `G`)
- `N5-1` Interactive pinch-zoom table popup viewer.
- `N5-2` Two-tap cross-page highlighting.
- `N5-3` Offline StarDict / `dictd` dictionary lookup + Anki CSV vocab export.
- `N5-4` W3C Web Annotation JSON-LD export/import.
- `N5-5` Parallel Read (synced split-screen for tablets/foldables).
- Full `strings.xml` i18n, metadata editor, auto local backup.

### On-Demand R&D (`N6`) & Distribution (`DIST`)
- `N6-1` CJK vertical text (`vertical-rl`), `N6-2` read-only EPUB 3 Media Overlays (SMIL), `N6-3` bundled TeX/Liang hyphenation dictionaries, `N6-4` local converters (Markdown, RTF, DOCX, MOBI/AZW3, CBZ).
- `DIST-1`–`DIST-3`: Reproducible build verification, F-Droid YAML (`GPL-3.0-or-later`), Play Store Data Safety sheet *(gated behind stable `v2.23.0+` and zero open P0/P1 bugs)*.

---

## Explicitly Out of Scope

- Cloud/network sync, OPDS catalogs, WebDAV, online translation/AI APIs, or any `INTERNET` permission.
- MP3/M4B audiobook studio or background media services (`FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `WAKE_LOCK`).
- Readium LCP DRM or proprietary store lock-in.
- Cloning external reader UI chrome.