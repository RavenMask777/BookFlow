# BookFlow — Master Roadmap (v2.0.25+)

Six phases ordered to close the largest reader-facing gaps first, keep every change measurable, and reach **10/10 across all seven axes** without sacrificing BookFlow's zero-network privacy guarantee.

## Seven-Axis Baseline & Path to 10/10

| Axis | v2.0.24 Verified | Primary Gaps Closing the Path to 10/10 |
| :--- | :---: | :--- |
| **Security** | 9.0 | Fuzz/property tests (sanitiser + ZIP), CI assertion on merged permissions/CSP/`targetSdk`, reproducible-build & signed-checksum guide |
| **Documentation** | 9.0 | Sync drifted version pages, architecture diagram, Kotlin↔JS bridge contract (`old-bookflow/` retired to `v1-legacy`) |
| **Robustness** | 9.0 | SAF partial-write safety at all 4 call sites (**V-2**), end-to-end recovery tests, replayable action log |
| **Architecture** | 8.7 | Split the four large files (`ReaderSettingsSheet`, `AppStateModels`, `ReaderSessionController`, `AppThemeAndInfoModals`), `rememberSaveable` audit, evaluate retiring second paged engine |
| **Performance** | 8.2 | Clock-driven transition loop, scrim instead of dual-layer fade (~9 ms/frame), baseline profile, 100-turn 120 Hz runs (incl. Condense 100% vs 90% A/B — **F-4**) |
| **Tests** | 7.3 | `happy-dom` DOM runtime suite, Kotlin↔JS bridge contract tests, `04-multi-font-roles.epub` fixture, golden exports, EPUBCheck 5.3 CI gate |
| **Interface** | 7.3 | Six-tab regroup + split (**Phase 1**), sticky status preview, unified control patterns, library sorting/series/batch/storage/drawer, small label/a11y fixes |

---

## Pre-Phase Gate (Release Hygiene)

- **F-5 (Version discipline):** Tag `v2.0.24` pointed at the commit before the five Condense regression fixes. Version is **`2.0.25` (`versionCode 20025`)** — tag `v2.0.25` after pushing these pre-Phase-2 fixes. Release workflow now triggers only on `v[0-9]*.[0-9]*.[0-9]*` tags so non-release tags like `v1-legacy` do not fail version checks.
- **R-4 (`old-bookflow/`):** Resolved — `v1-legacy` tag pushed, `old-bookflow/` removed from main tree, and showcase/README links repointed to `v1-legacy`.

---

## Phase 1 — Interface (Lowest-scoring axis, zero reader-engine risk)

**Goal:** Every Options tab owns one clear job, no tab file exceeds 800 lines, no composable exceeds 300 lines, and the library can be sorted, grouped, batch-managed, and inspected from the drawer.

- [x] **Six-tab regroup & split:** `Visual`, `Themes`, `Status`, `Focus`, `Gestures` (renamed from `Control`), and new `Misc` (backups, import/export, diagnostics, benchmark, About, licenses).
  - Moved *First-Line Indent*, *Trim Extra Blank Lines*, and *Two-Column on Wide Tablets* → **Visual**
  - Moved *Bluelight Warm Filter* and *Screen Extra Dimmer* → **Themes**
  - Moved *Hide Phone Notification Panel* and *Corner Tap Actions* → **Gestures**
  - Moved *Developer Engine & Benchmark Tools* out of Focus → **Misc**
- [x] **Sticky Status Bar Preview:** Pinned above the scroll area on the `Status` tab so it remains visible at every scroll position.
- [x] **Unified control patterns:** Removed duplicate `Bold Text` switch (canonical `Font Weight` `StepperSliderRow` + quick presets `400`/`500`/`700`), consistent units (`px` for font/margins, `em` for spacing/indent, `sp`/`dp` for status bar, `%` for filters/scale/condense).
- [x] **Library & drawer upgrade:** Sort (`Recent`, `Title`, `Author`, `Progress`, `Series`), optional `Group by Series`, multi-select batch `Export` (scoped `.json` backup) & batch `Remove`, total storage figure, and upgraded drawer (`Shelves`, `Sort`, `Stats`, `Storage`, `Theme`, `Fonts`, `Settings`, `Help`, `Import`, `About`).
- [x] **Small repairs:** Replaced hardcoded `Version 2.0.24` in About modal with `BuildConfig.VERSION_NAME`, verified all theme preset labels resolve through `MATERIAL_UI_PRESETS`, and added accessibility `contentDescription` labels on icon-only shelf buttons.

---

## Phase 2 — High-Impact Perception Gaps (Moon+ Parity & Polish)

Small, isolated commits that do not touch pagination slicing or the WebView security surface:

- [x] **1. Volume-key page turn** (`Gestures`) — intercepts `KEYCODE_VOLUME_UP/DOWN` (forwarded from `PrototypeActivity.dispatchKeyEvent`) with enable toggle, optional invert, and one-time HUD hint.
- [x] **2. Pinch-to-zoom font size** (`Gestures`) — two-finger `ScaleGestureDetector` in `ReaderContainer` mapped to `fontSizePx` (10–36 px) with live Choreographer-throttled HUD readout and anchor preservation.
- [x] **3. Haptics on page turn** (`Gestures`) — subtle `HapticFeedbackConstants.CLOCK_TICK` toggle fired on paged turns, chapter turns, and drag commits.
- [x] **4. Long-press actions** (`Gestures`) — image `contextmenu` long-press dialog (`Save Image`, `Copy Caption`, `Open in Gallery`) plus `Translate` chip next to `Lookup` in the selection menu via offline-respecting Android intents (zero `INTERNET` permission).
- [x] **5. Hanging punctuation** (`Visual`) — `hanging-punctuation: first allow-end last` with optical fallback (`text-indent: -0.44em; padding-left: 0.44em;`) on opening-quote paragraphs when native support is missing and `indentFirstLineEm == 0`.
- [x] **6. Word spacing** (`Visual`) — companion `StepperSliderRow` to Letter Spacing (`word-spacing` in `em`, `-0.05..0.40 em`, step `0.02 em`).
- [x] **7. Drop-cap control** (`Visual`) — `Original / Clamp / Off` selector (`dropCapMode`) capping oversized initial letters on narrow columns.
- [x] **8. Decouple ligatures from Smooth** (`Visual`) — independent `fontLigatures` toggle controlling `font-variant-ligatures` separately from anti-aliasing / `font-optical-sizing` in `textReplace.ts`.
- [x] **9. Quick-fix bundle hygiene** — **F-1** resolved (removed dead `dark` branch in `imageTransform.ts`); **F-7** resolved (footnote self-match + `isSemanticNoteref`); **F-8** resolved (paged resize leaf-block anchor preservation); **V-1** already removed; **F-2** kept safe `100%` rule as-is; **F-3** enforced **72 KiB (`73,728` bytes)** budget on `reader_runtime.js` in CI (actual: `71,006` bytes).
- [x] **10. Version sync & CI guard** — synced `README.md` badge, `CHANGELOG.md` top `## [2.0.25]` entry, and `RELEASE_NOTES.md` title/notes to published `v2.0.25`; added `scripts/check-version-sync.mjs` (`npm run check:versions`) and wired it into `android-ci.yml` to assert `build.gradle.kts`, `package.json`, README badge, CHANGELOG newest heading, `RELEASE_NOTES` title, and latest semver git tag agree.

---

## Phase 3 — The Editing Moat (Capabilities No Mobile Reader Offers)

Every item ends in an **action**, not a passive report:

- [x] **1. Consistency checker** — `EpubEditingMoatEngine.findProperNameClusters` (bounded Levenshtein clusters) inside `BookToolsModal` (`Consistency` tab) surfacing near-duplicate proper names (*Kaelen / Kaelin / Kaelan*) across chapters with one-tap book-scoped glossary replacement.
- [x] **2. Export change report** — read-only pre-export receipt (`EpubEditingMoatEngine.buildExportChangeReport` + `ExportChangeReportDialog`) showing modified chapters, term replacements, and paragraph rewrites before launching the SAF destination picker from both `GlossaryDrawer` and `BookInfoModal`.
- [x] **3. Provenance on tap** — long-press any glossary-replaced word or edited paragraph (`editProvenance` runtime hook + `EditProvenanceDialog`) to inspect original vs shown text, scope, and trigger Edit / Disable / Revert / All Edits.
- [x] **4. Book-wide find & replace** — checkboxed match list across all chapters (`BookToolsModal` `Find & Replace` tab) with case-sensitive and whole-word options committing non-destructive `ParagraphEditRecord`s.
- [x] **5. Book health report** — `EpubEditingMoatEngine.analyzeBookHealth` (`BookToolsModal` `Health` tab) flagging oversized images, unmanifested archive files, missing nav entries, broken TOC links, and declared-but-missing `@font-face` fonts, each jumping straight to its chapter or gallery image.
- [x] **6. Spell check feeding paragraph edits** — offline `TextServicesManager` spell suggestions paired with deterministic repeated-word checks inside `ParagraphEditorDialog`, applying fixes directly into the non-destructive edit draft.

---

## Phase 4 — Proof, Performance & Robustness (Pushing Security/Robustness/Tests to 9.5–10)

- [x] **1. V-2 SAF partial-write safety** — resolved (`writeSafOutputStream` cleans up failed SAF writes across all 4 call sites in `ReaderSessionController.kt`, and `saveImageBytesToMediaStoreOrPrivate` deletes stranded pending MediaStore rows on failure).
- [x] **2. Replayable action log** — upgraded `DiagnosticBreadcrumbs` (60-entry capacity, monotonic `seq` numbers, relative `deltaMs`, `formatReplayableActionLogJson`, `replayMarkdown`) with breadcrumbs recorded for exports, quick glossary rules, and book-wide replacements.
- [x] **3. End-to-end recovery tests** — added `RecoveryPipelineTest.kt` covering corrupt ZIP rejection, truncated prefs fallback without `.bak`, interrupted export cleanup, and anchor/progress persistence across repository reload.
- [x] **4. Property & fuzz tests** — added `EpubFuzzAndPropertyTest.kt` (200 seeded adversarial XHTML cases, path-traversal/control-char fuzzing, malformed ZIP & traversal entry tests).
- [x] **5. Kotlin↔JS bridge contract tests** — added `scripts/check-bridge-contract.mjs` (`npm run check:bridge`) wired into CI; caught and resolved the missing explicit `fontsSettled` handler in `ReaderWebViewOwner.kt`.
- [x] **6. Runtime DOM contract test suite** — added zero-dependency `runtimeContract.test.ts` verifying glossary provenance attributes, white-only transparency shadow preservation, Condense 100% vs 90% visual margin/media bounds, and font-role ordering + anchor restoration.
- [x] **7. Golden-file export & EPUBCheck 5.3 CI gate** — added `goldenExportRoundTripsValidEpub3Structure` in `EpubTermExportTest.kt` and wired EPUBCheck `v5.3.0` validation into `.github/workflows/android-ci.yml`.
- [x] **8. Performance baseline profile** — `PageTransitionCoordinator` is Choreographer clock-driven with single-pass overlay draws; added ART Baseline Profile (`android/app/src/main/baseline-prof.txt`). *(F-4 100-turn 120 Hz on-device A/B remains to be recorded on physical hardware.)*
- [x] **9. CI security gate** — added `scripts/check-android-security.mjs` (`npm run check:security`) wired into CI asserting zero forbidden permissions across all manifests, strict CSP directives (`default-src 'none'`, nonce-gated `script-src`, no `unsafe-eval`), SDK floors (`>= 35`), and zero network APIs in `reader_runtime.js`.

---

## Phase 5 — Architecture Simplification

- [x] **1. Split large files:**
   - `AppStateModels.kt` → extracted pure calendar, color/HSV, font-binary, search, and bubble helpers into `AppStateHelpers.kt` (574 lines)
   - `AppThemeAndInfoModals.kt` → split into `AppThemeAndInfoModals.kt` (734 lines), `ReadingCalendarModal.kt` (615 lines), and `LibraryAndInfoModals.kt` (549 lines)
   - *In progress:* Extracted TTS & per-book profile orchestration into `ReaderTtsAndProfileDelegate.kt` (~205 lines); remaining `ReaderSessionController.kt` split is left for a local Gradle/JDK session to avoid unverified cross-file refactor risk.
- [x] **2. Per-book profiles (`BookProfile`)** — added `BookProfile` (`core:model`) and atomic `.bak`-backed `BookProfileStore` (`reader:data`) keyed by normalized `fileSha256`, plus JUnit tests (`BookProfileStoreTest.kt`).
- [x] **3. Schema-first bridge** — added `schemas/bridge-contract.schema.json` and upgraded `scripts/check-bridge-contract.mjs` to enforce 3-way agreement across the JSON Schema, `ReaderWebViewOwner.kt`, and `readerRuntime.ts`.
- [x] **4. Build-time runtime bundle** — added opt-in Gradle task `buildReaderRuntimeJs` (`-Pbookflow.buildRuntime=true`) in `android/reader/webview/build.gradle.kts` while keeping offline builds safe with the CI-verified JS asset.
- [x] **5. Engine decision** — documented in `docs/architecture/ARCHITECTURE.md`: keep the single Choreographer clock-driven transition loop + native scroll / single paged engine to preserve the 72 KiB runtime budget and unified anchor semantics.
- [x] **6. Documentation sync** — added `docs/architecture/ARCHITECTURE.md` (with Mermaid topology diagram) and `docs/architecture/BRIDGE_CONTRACT.md` synced to `schemas/bridge-contract.schema.json`.

---

## Phase 6 — Major Weak-Spot Features & Platform Upgrades

Each requires a dedicated design decision or migration plan before writing code:

- [x] **1. Offline Text-to-Speech (TTS)** — **largest reader-facing gap vs Moon+.**
  - Added pure `OfflineTtsQueue` (`OfflineTtsQueueTest.kt`) and strictly in-process `OfflineTtsController` using Android's `TextToSpeech` filtered exclusively to offline local voices (`!isNetworkConnectionRequired` and no `KEY_FEATURE_NETWORK_SYNTHESIS` flag).
  - Supports play/pause/stop, prev/next paragraph, multi-chapter auto-advance, speech rate (`0.5x–2.0x`) & pitch (`0.7x–1.5x`) steppers, sleep timer (`15/30/45/60 min` / `End of chapter`), `AudioFocusRequest`, and runtime `ACTION_AUDIO_BECOMING_NOISY` pause on headphone/Bluetooth disconnect.
  - UI wired into **Focus** tab, floating `ReadAloudFloatingPill`, reader overflow menu, and reader bottom bar (`Listen`).
  - *Trade-off / caveat:* Intentionally omits a foreground `<service>` / lockscreen notification (`FOREGROUND_SERVICE`, `POST_NOTIFICATIONS`, `WAKE_LOCK`) so BookFlow preserves its zero-permission CI security gate (`scripts/check-android-security.mjs`). On-device voice/audio testing pending hardware.
- [x] **2. On-device selection translation** — keeps zero-network external intent handoff (`ACTION_TRANSLATE` → `ACTION_PROCESS_TEXT` → `ACTION_SEND`) with explicit offline disclosure when no local translator app is installed (no network permission, no in-app model downloads).
- [x] **3. Per-book typography profiles UI** — wired Phase 5's atomic `BookProfileStore` into `ReaderSessionController` and added the **Per-Book Profile** card in **Visual** (enable custom overrides per book SHA-256, restore global defaults).
- [x] **4. Spine chunking (Z-4) planner & migration design** — added pure block-boundary `SpineChunkPlanner` (`SpineChunkPlannerTest.kt`) and `docs/architecture/SPINE_CHUNKING.md`. *Live virtualized spine indexing remains deferred until 1 MB+ omnibus device benchmarks validate anchor continuity.*
- [x] **5. Import conversion (TXT & FB2 → EPUB 3.3)** — added offline `PlainTextAndFb2ToEpubConverter` (`PlainTextAndFb2ConverterTest.kt`) writing valid EPUB 3.3 ZIPs (uncompressed `mimetype` first, EPUB 3.0 OPF, `nav.xhtml`, XML-escaped chapter XHTML), FB2 `<binary>` image extraction with Android `OfflineImageWebpEncoder` WebP re-encoding/downscaling (>1600 px / >128 KB), and `.txt`/`.text`/`.fb2` Bookshelf import wiring.
- [x] **6. `targetSdk = 36` & predictive back** — bumped `targetSdk = 36` in `android/app/build.gradle.kts` and enabled `android:enableOnBackInvokedCallback="true"` in `AndroidManifest.xml`. *(On-device predictive-back & edge-to-edge verification pending hardware.)*
- [x] **7. Post-Phase-6 fix: paragraph-only first-line indentation** — replaced blanket `#bf-reader-content p` indent rule with `classifyParagraphIndent` (`data-bf-i="1"/"0"`), indenting prose paragraphs only while keeping ornaments/glyphs, scene separators, centered/right-aligned lines, headings, captions, blockquotes, and footnotes unindented.

---

## Four Rules That Apply to Every Phase

1. **One version per user-visible release, and a tag to match it.**
2. **A phase is a release, not a branch.** Finish, version, verify on device, then start the next.
3. **Every named trap gets an acceptance test** written before or alongside the feature.
4. **Do not touch pagination slicing, anchors, or the WebView security surface** outside Phase 4 (where proving/hardening them is the goal).
