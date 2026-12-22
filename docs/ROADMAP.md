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

1. **Volume-key page turn** (`Gestures`) — intercept `KEYCODE_VOLUME_UP/DOWN` with optional invert and toast hint.
2. **Pinch-to-zoom font size** (`Gestures`) — two-finger gesture mapped to `fontSizePx` with live HUD readout and anchor preservation.
3. **Haptics on page turn** (`Gestures`) — subtle `HapticFeedbackConstants.CLOCK_TICK` toggle.
4. **Long-press actions** (`Gestures`) — save image, copy caption, quick-lookup, or translate selection.
5. **Hanging punctuation** (`Visual`) — `hanging-punctuation: first` + optical fallback for dialogue-heavy novels.
6. **Word spacing** (`Visual`) — companion `StepperSliderRow` to Letter Spacing (`word-spacing` in `em`).
7. **Drop-cap control** (`Visual`) — disable or clamp oversized chapter drop caps on narrow columns.
8. **Decouple ligatures from Smooth** (`Visual`) — separate `font-variant-ligatures` from anti-aliasing in `textReplace.ts`.
9. **Quick-fix bundle hygiene** — **F-1** resolved (removed dead `dark` branch and narrowed `sourceBgMode` to `'light'` in `imageTransform.ts`); **F-7** resolved (footnote self-match + `isSemanticNoteref`); **F-8** resolved (paged resize leaf-block anchor preservation); **V-1** already removed. Remaining: **F-2** (verify/tidy redundant `max-width` rule on device) and **F-3** (decide & enforce runtime bundle size budget in CI).

---

## Phase 3 — The Editing Moat (Capabilities No Mobile Reader Offers)

Every item ends in an **action**, not a passive report:

1. **Consistency checker** — surface near-duplicate proper names (*Kaelen / Kaelin / Kaelan*) across chapters with one-tap replace.
2. **Export change report** — pre-export receipt (*"12 chapters differ: 43 term replacements, 6 paragraph rewrites"*).
3. **Provenance on tap** — long-press any edited word to see which glossary rule or paragraph edit changed it.
4. **Book-wide find & replace** — checkboxed match list across all chapters before committing edits.
5. **Book health report** — oversized images, unmanifested files, missing nav entries, declared-but-missing fonts, each row jumping straight to its source.
6. **Spell check feeding paragraph edits** — on-device spell suggestions that save directly into the non-destructive edit pipeline.

---

## Phase 4 — Proof, Performance & Robustness (Pushing Security/Robustness/Tests to 9.5–10)

1. **V-2 SAF partial-write safety** — resolved (`writeSafOutputStream` cleans up failed SAF writes across all 4 call sites in `ReaderSessionController.kt`, and `saveImageBytesToMediaStoreOrPrivate` deletes stranded pending MediaStore rows on failure).
2. **Replayable action log** — ring-buffer of structured user actions attached to local crash reports (zero network).
3. **End-to-end recovery tests** — corrupt ZIP, truncated prefs JSON, interrupted export, mid-open crash anchor recovery.
4. **Property & fuzz tests** — random/adversarial XHTML and malformed ZIP inputs against the sanitiser and parser.
5. **Kotlin↔JS bridge contract tests** — verify every payload field emitted by Kotlin is consumed by TypeScript and vice versa.
6. **DOM test suite (`happy-dom`)** — glossary segmentation, font role overrides, image counter-scaling under Condense, and anchor restoration.
7. **Golden-file export & EPUBCheck 5.3 CI gate** — prove exported EPUBs pass the official validator.
8. **Performance sprint** — clock-driven transition loop, single scrim instead of dual-layer fade, baseline profile, and **F-4** 100-turn 120 Hz A/B (`Condense 100%` vs `90%`, with & without images).
9. **CI security gate** — assert zero `INTERNET` permission, CSP nonce/directives, and `targetSdk` in merged manifest.

---

## Phase 5 — Architecture Simplification

1. **Split the remaining three large files:**
   - `AppStateModels.kt` → model / serialization / migration
   - `ReaderSessionController.kt` → four focused controllers by responsibility
   - `AppThemeAndInfoModals.kt` → theme editor / modals / info & diagnostics
2. **Per-book profiles (`BookProfile`)** keyed by `fileSha256` (typography overrides, font roles, theme, position, defaulting to global prefs).
3. **Schema-first bridge** — single JSON Schema generating Kotlin data classes and TypeScript interfaces.
4. **Build-time runtime bundle** — generate `reader_runtime.js` at Gradle/CI assemble time instead of committing generated JS.
5. **Engine decision** — once the transition loop is clock-driven, retire the second paged engine if Native Scroll beats JS Scroll across every measured metric.
6. **Documentation sync** — architecture diagram and bridge contract doc (`old-bookflow/` archived at `v1-legacy` and removed).

---

## Phase 6 — Major Weak-Spot Features & Platform Upgrades

Each requires a dedicated design decision or migration plan before writing code:

1. **Offline Text-to-Speech (TTS)** — **largest reader-facing gap vs Moon+.**
   - Built strictly on Android's offline `android.speech.tts.TextToSpeech` (zero network permission, prefers local voices via `KEY_FEATURE_NETWORK_SYNTHESIS` filter).
   - Dedicated foreground media-playback notification (play/pause, prev/next paragraph, stop, lockscreen controls), sleep timer (15/30/45/60 min / end of chapter), speech rate & pitch steppers, sentence/paragraph auto-scroll & highlight synced over the bridge, and Bluetooth headset resume/pause.
   - UI entry point in **Focus** tab + quick toggle button in reader bottom bar.
2. **On-device selection translation** — explicit user choice of offline model engine with clear one-time model download disclosure (or external intent fallback preserving zero-network promise).
3. **Per-book typography profiles UI** — built directly on Phase 5's `BookProfile` store.
4. **Spine chunking (Z-4)** — standalone project with index/anchor/TOC/search/slicing migration.
5. **Import conversion (TXT & FB2 → EPUB 3.3)** — Kotlin importer reusing `core:epub` writer, WebP re-encoding, EPUBCheck in CI.
6. **`targetSdk = 36`** — manifest update + predictive-back and edge-to-edge verification.

---

## Four Rules That Apply to Every Phase

1. **One version per user-visible release, and a tag to match it.**
2. **A phase is a release, not a branch.** Finish, version, verify on device, then start the next.
3. **Every named trap gets an acceptance test** written before or alongside the feature.
4. **Do not touch pagination slicing, anchors, or the WebView security surface** outside Phase 4 (where proving/hardening them is the goal).
