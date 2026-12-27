# BookFlow Master Roadmap (from v2.20.0+)

**Baseline version:** `2.19.0 (21900)` · **Target release:** `2.20.0 (22000)` · **License:** `GPL-3.0-or-later` (`<= v2.19.0` remains irrevocably `Apache-2.0`) · **Last updated:** 27 December 2026  
**Purpose:** Version-proof single source of truth for BookFlow development. Designed to stay valid as app versions advance—every phase records its **Status**, **Completed In Version**, and **Next Action** so any maintainer or AI agent can pick up exactly where work left off.

> **Rules for AI Agents & Maintainers:**
> 1. **Verify before editing.** Always open the cited file/line numbers in the current commit before patching.
> 2. **Zero-network rule:** No network permissions, cloud sync, or built-in AI APIs. Every change must pass `node scripts/check-android-security.mjs`.
> 3. **Zero JS bloat before D.8:** `reader_runtime.js` is at **`80,229 / 81,920` bytes** (`1,691` bytes free — **97.9% full**). Keep new features Kotlin/Android-side until Phase D.8 splits optional JS modules.
> 4. **GPL-3.0-or-later dependency hygiene:** Keep `org.json:json` strictly in `testImplementation` (never `implementation`). Preserve all `OFL-1.1` font notices and `Apache-2.0` attribution for `<= v2.19.0`.
> 5. **Update the Master Phase Tracker** after each release: check `[x]`, fill in `Completed In`, and advance **Next Action**.

---

## Master Phase Tracker (Version-Proof Ledger)

| Phase | Name | Focus | Status | Completed In | Next Action |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **0** | **v2.20.0 Stabilization, License Switch & Perf Alignment** | Switch to **`GPL-3.0-or-later`**, fix `V219-1`–`V219-9`, `NEW-1`–`NEW-4`, `NEW-6`, `NEW-7`, doc drift, `FontPreview` CSS parity, `BENCH-AUTO-1`–`4`, and `PERF-H1`–`H5` | 🟢 Code Complete | `2.20.0` | Run GitHub Actions CI + on-device Phase 1 verification & `BENCH-AUTO` |
| **1** | **Core Trust, AI Share & Power Tools** | Consistency (`CON-1`–`7`), AI Share (`v2.15`), Glossary Packs (`v2.16`), Notes/TOC (`v2.17`), Find & Replace (`v2.18`), In-Book Search (`v2.19`) | 🟢 Code Complete | `2.14`–`2.19` | Run on-device Phase A verification checklist on `v2.20.0` |
| **2** | **Performance Gate (Target: 9.0/10)** | Animated paged turns `< 16.67 ms` P50 (60 Hz) / `< 11.1 ms` (90 Hz), PSS/heap telemetry, `M0`–`M5` | 🟡 Baseline Captured (`2.13.0`) | — | Run `BENCH-AUTO` on `v2.20.0` and verify `PERF-H1`/`H2` fixes |
| **3** | **UI Polish & Accessibility** | Busy indicators (`UI-1`), 48 dp targets (`UI-2`), 200% font scale (`UI-3`), sheet standardization (`UI-4`–`UI-6`) | ⚪ Not Started | — | Start `UI-1`–`UI-3` quick wins after `v2.20.0` |
| **4** | **Proof, Corpus & CI Hardening** | `04-multi-font-roles.epub`, instrumented `androidTest` CI, SHA-pinned Actions, EPUBCheck SHA-256, Gradle wrapper | ⚪ Not Started | — | Pin Action SHAs, hash EPUBCheck, commit `gradlew` |
| **5** | **Architecture Foundation (`D`)** | Split JS (`D.8`), parity tests (`D.1`), unified `BookPipeline` (`D.2`), stable block IDs (`D.3`), split files `>1,000 L` (`D.6`) | 🟡 Partial (`BookPipeline` exists) | — | Run `D.8` first to free `reader_runtime.js` headroom |
| **6** | **Read Aloud, Typography & RTL (`E`)** | TTS fixes (`TTS-1`–`10` done in code), `REN-1` RTL wiring (`NEW-5`), `font-synthesis`, modern CSS typography | 🟡 Partial (`TTS` done in code) | — | Wire `pageProgressionDirection` (`REN-1`) after `D.8` |
| **7** | **Editing Power (`F`)** | Persistent Edit History, Regex cleanup presets, Pronunciation list, Time left, Private bug report, **Edit Source (HTML/CSS)** *(optional, post-Phase D)* | ⚪ Not Started | — | Quick win: Persistent Edit History (`NEW-3`) |
| **8** | **Long Novels & Library (`G`)** | Updated book carry-over, character notes, cross-library search, metadata editor, auto backup, `strings.xml` i18n | ⚪ Not Started | — | Start after Phases 5–7 stabilize |
| **9** | **Store Distribution (F-Droid & Play Store)** | Reproducible build check, F-Droid metadata YAML (`GPL-3.0-or-later`), Play Store Data Safety & internal test track | ⚪ Not Started | — | Gate behind Performance >= **9.0/10** & zero open bugs |

**Legend:** `🟢 Done` · `🟡 In Progress / Partial` · `⚪ Not Started` · `⏸ Parked`

---

## Licensing (`GPL-3.0-or-later`), F-Droid & Google Play Readiness

### 1. License Transition Policy (Effective `v2.20.0`)
- **SPDX Identifier:** `GPL-3.0-or-later`
- **Historical Split:** Releases `v2.19.0` and earlier remain irrevocably under **Apache License 2.0**. All new code and releases from `v2.20.0` onward are licensed under **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`).
- **Why this protects future work:** All upcoming engines (Phase D refactors, Edit History, regex cleanup presets, updated-book carry-over, and optional Edit Source) are copyleft from day one—any distributed modified version must share its complete modified source under `GPL-3.0-or-later`.
- **Dependency Compliance Check:**
  - **Runtime (shipped in APK) — compatible:** Kotlin stdlib/coroutines (`Apache-2.0`), AndroidX/Compose/WebKit (`Apache-2.0`), `org.jsoup:jsoup` (`MIT`).
  - **Bundled Fonts — compatible:** 11 font families in `android/reader/style/src/main/assets/fonts/` remain under `OFL-1.1` as separate font assets. Keep all license files in `assets/licenses/fonts/` intact.
  - **Test-only (`DO NOT` promote to `implementation`):** `org.json:json` (JSON License, GPL-incompatible) and `junit` (`EPL-1.0`).
- **Maintenance Note:** Solo author ownership means zero obligation to answer source-request emails (GitHub hosts the source) and zero legal obligation to police third-party violators.

### 2. F-Droid & Google Play Gate (Do Not Submit Until)
- [ ] **Performance rated `9.0 / 10`:** Animated paged turns (`CURL`, `COVER`, `FADE`, `SHIFT`, `SLIDE`) clear `16.67 ms` P50 at 60 Hz and `11.1 ms` at 90 Hz on `BENCH-AUTO`.
- [ ] **Zero open medium/high bugs:** `V219-1`–`V219-4`, `NEW-1`, `NEW-2`, `NEW-5`, `NEW-6`, `NEW-7`, and `BUG-12` resolved and verified on device.
- [ ] **F-Droid readiness:** Metadata YAML uses `License: GPL-3.0-or-later`; commit `gradlew` / `gradle-wrapper.jar`; pin GitHub Actions & EPUBCheck checksum; verify reproducible APK build; confirm zero proprietary GMS/Firebase blobs (already clean).
- [ ] **Google Play readiness:** Release keystore + Play App Signing configured; `targetSdk 36` verified; Data Safety form filled (*no data collected, zero network permissions*); privacy policy + source code URL hosted on GitHub; use a dedicated support email alias for the public Play listing; `UI-2` (48 dp targets) and `UI-6` (TalkBack) passing Accessibility Scanner.

---

## Scorecard (v2.19.0 Snapshot -> v2.20.0 Target)

| Criterion | v2.19.0 | v2.20.0 Target | Notes |
| :--- | :---: | :---: | :--- |
| Security | 9.1 | **9.3** | Zero-network enforced; pin Actions + hash EPUBCheck |
| Documentation | 7.5 | **9.0** | Fix `docs/ROADMAP.md`, `TECH_STACK.md`, `WEBVIEW_SETTINGS.md`, `BRIDGE_CONTRACT.md`, license docs |
| Robustness | 8.4 | **8.8** | Fix `V219-4` archive leak + TXT/FB2 heap streaming |
| Architecture | 7.0 | **7.2** | `ReaderSearchPanel` extracted; 12 files still `>1,000 L` |
| Performance | 6.0 | **9.0** *(after Phase 2)* | Animated paged turns currently miss 60 Hz budget (`2.13` baseline) |
| Interface | 8.2 | **8.6** | Search/Notes/Glossary/Replace power tools complete; fix `V219-1`/`V219-6`/`V219-7`/`NEW-6`/`NEW-7` |
| Reliability | 7.4 | **8.5** | Fix `V219-2`/`V219-3`/`NEW-1`/`NEW-2` + Phase A device verification |
| Tests | 8.0 | **8.4** | 31 unit test files; add `04-multi-font-roles.epub` + regression tests |
| **Average** | **7.7** | **8.6+** | |

---

## Phase 0: v2.20.0 Stabilization, License Switch & Perf Alignment

**Goal:** Complete the `GPL-3.0-or-later` transition, resolve every code-level bug/oversight discovered in the `v2.18.0` and `v2.19.0` audits (plus `NEW-6` and `NEW-7` from on-device recordings), align documentation with code, and ship the automated benchmark suite + animated turn performance fixes.

### 0A. `GPL-3.0-or-later` License Switch Checklist (`LIC-1`–`LIC-5`)
| Done | ID | File(s) | Action |
| :---: | :--- | :--- | :--- |
| [x] | **LIC-1** | `LICENSE` | Replace root `LICENSE` with canonical GNU General Public License v3.0 text. |
| [x] | **LIC-2** | `NOTICE` *(new)* or `README.md` | State that `v2.19.0` and earlier were released under `Apache-2.0`, `v2.20.0+` is `GPL-3.0-or-later`, and retain third-party/Apache attribution notices. |
| [x] | **LIC-3** | `README.md`, `THIRD_PARTY_LICENSES.md`, `DISCLAIMER.md` | Update license badge, license summary, opening license line, and warranty disclaimer section to `GPL-3.0-or-later`. |
| [x] | **LIC-4** | `AppThemeAndInfoModals.kt` / About screen | Update any in-app **About BookFlow** license string that mentions `Apache-2.0` to `GPL-3.0-or-later` (noting historical `<= v2.19.0` Apache-2.0). |
| [x] | **LIC-5** | `android/app/build.gradle.kts` | Verify `org.json:json` remains in `testImplementation` only (never `implementation`). No per-file headers needed across the 108 `.kt` files. |

### 0B. v2.19.0 In-Book Search & Resource Bugs (`V219-1`–`V219-9`)
| Done | ID | Severity | Location | Fix |
| :---: | :--- | :---: | :--- | :--- |
| [x] | **V219-1** | Med–High | `ReaderSearchPanel.kt:313-352`, `ReaderSessionController.kt:1824` | Flatten navigable targets into `(chapterIndex, fragmentId/blockId)` occurrence entries so `<` / `>` match stepping works in **`This Chapter`** mode and steps every hit in **`Whole Book`** mode. |
| [x] | **V219-2** | Medium | `BookSearchEngine.kt:64`, `ReaderSessionController.kt:951-992` | Carry `structuralPath` / `blockId` (plus short text anchor) on `SearchMatchSnippet` so tapping hits without HTML `id` attributes scrolls to the exact block instead of reloading page `0`. |
| [x] | **V219-3** | Medium | `BookSearchEngine.kt:134-157`, `ReaderSearchPanel.kt:379,461` | Always style exact `[matchStart, matchEnd)` as the guaranteed match; guard secondary highlights in `findSnippetHighlightRanges` against clipped leading/trailing `'…'` edges. |
| [x] | **V219-4** | Medium | `ReaderSessionController.kt:1447-1493` | **Resource leak:** wrap `probe` (`EpubArchiveSession`) in `probe.use { ... }` (or `try/finally { probe.close() }`) so import exceptions cannot leak open archive handles. |
| [x] | **V219-5** | Low–Med | `BookSearchEngine.kt:266` | Update `isWordChar` to inspect Unicode code points (`codePointBefore`/`codePointAt`) and treat combining marks (`Mn`/`Mc`/`Me`) as word characters. |
| [x] | **V219-6** | Low–Med | `ReaderSearchPanel.kt:196,211,226,236,243` | Clear stale search matches when the user manually backspaces the query to empty, so `Recent:` chips never mix with stale results. |
| [x] | **V219-7** | Low–Med | `ReaderSessionController.kt:1782`, `ReaderSearchPanel.kt:440` | Show `"Showing ${hit.occurrences.size} of ${hit.matchCount}"` when `occurrences.size < hit.matchCount`. |
| [x] | **V219-8** | Low | `ReaderSessionController.kt:1745,1793-1812` | Pre-index `bookParaEdits` with `groupBy { it.chapterIndex }`, respect non-UTF-8 chapter charsets, throttle `"Searching X / Y..."` progress updates, and save option toggles even if `getActiveArchive()` is null. |
| [x] | **V219-9** | Low | `AppStateHelpers.kt:490`, `ReaderSessionController.kt:1179,1295` | Remove superseded `formatSearchSummaryLabel` (after checking tests); confirm whether `recentSearches` should persist per-book or remain session-only. *(Kept helper for `UiAndLibraryModelTest`.)* |

### 0C. Carried-Over v2.18.0 Bugs, Video-Reported UI Bugs & Doc Drift
| Done | ID | Location | Fix |
| :---: | :--- | :--- | :--- |
| [x] | **NEW-1** | `BookReplaceEngine.kt:115-123` | Match `wholeWord` against full `baseText` *before* slicing ±34 chars in `buildBeforeAfterPreview`. |
| [x] | **NEW-2** | `BookReplaceEngine.kt:30`, `BookSearchEngine.kt:49,140,169,194,222`, `ReaderSearchPanel.kt:80` | Replace `.trim()` with `isEmpty()` check (or add a *Preserve spaces* toggle) so whitespace cleanup (`"  "` → `" "`, `" ."` → `"."`) works. |
| [x] | **NEW-4** | `ConsistencyAnalyzer.kt:24-25` | Expand `WORD_TOKEN_REGEX` to Unicode letters (`[\p{Lu}][\p{Ll}]{2,23}`) and raise/bucket `MAX_PROPER_NAME_CANDIDATES = 400` for huge webnovels. |
| [x] | **NEW-6** | `ReaderScreen.kt:434-439`, `ReaderHostRegions.kt:474-476`, `ReaderSessionController.kt:277`, `ModalsAndDrawers.kt:639-735` | **Footnote popup 1-frame position jump:** Suppress draw/shadow (`alpha = 0`) until popup dimensions are measured and reset measurement on `(label, bodyText, anchorBounds)`. *(Kotlin/Compose-only — zero JS bloat.)* |
| [x] | **NEW-7** | `readerRuntime.ts:1318-1319` | **`Paged` ↔ `Vertical` toggle layout shift:** Removed `scrollbar-gutter:stable` and aligned `html`/`body` resets + `display:flow-root` BFC on `#bf-reader-content` with paged mode (`reader_runtime.js`: `80,229 / 81,920` B). |
| [x] | **CSS-1** | `FontPreviewWebViewFactory.kt:162-165` | Align font-picker preview CSS with `textReplace.ts:199-208` (`text-rendering: auto`, `font-kerning: normal`, `font-variant-ligatures`, `font-optical-sizing`) — remove `optimizeLegibility`/`optimizeSpeed` mismatch. |
| [x] | **DOC-DRIFT** | `docs/ROADMAP.md`, `WEBVIEW_SETTINGS.md:13`, `BRIDGE_CONTRACT.md`, `TECH_STACK.md:15,67` | Replace `docs/ROADMAP.md` with this file; fix `LOAD_NO_CACHE` -> `LOAD_DEFAULT`; add `ttsAnchorRect` + `ttsHighlight` to `BRIDGE_CONTRACT.md`; update `TECH_STACK.md` counts to **`108` `.kt` files** and **`50` `.woff2` files**. |

### 0D. Performance Automation & Animated Turn Fixes (v2.20.0 Alignment)
| Done | ID | Work | Done When |
| :---: | :--- | :--- | :--- |
| [x] | **BENCH-AUTO-1** | One-tap **"Run All-in-One Benchmark"** button in Diagnostics menu queueing `VERTICAL_SCROLL`, `INSTANT`, `CURL`, `COVER`, `FADE`, `SHIFT`, `SLIDE` sequentially (awaiting `onTransitionComplete`, resetting `PerfRecorder` between modes). | One tap runs all 7 modes with non-overlapping metrics. |
| [x] | **BENCH-AUTO-2** | Touch-blocking progress overlay (`"Benchmark in progress — do not touch screen"`, step `X / 7`, **Cancel** button) + `FLAG_KEEP_SCREEN_ON`. | Accidental touches cannot corrupt runs. |
| [x] | **BENCH-AUTO-3** | Export combined JSON report to `Downloads/BookFlow_Benchmark_<version>_<yyyyMMdd_HHmm>.json` via `MediaStore.Downloads` with `captureMs`, `condensePercent`, PSS/heap memory, and `lastChapterPrepareMs`. | Report saves automatically with full telemetry. |
| [x] | **BENCH-AUTO-4** | Restore user pagination mode, transition mode, animation speed, and reading position inside `finally`. | Cancel or completion restores exact prior state. |
| [x] | **PERF-H1** | Replace software/full-screen `TransitionOverlayView.onDraw()` `RGB_565` bitmap + translucent overdraw on `FADE`/`COVER`/`SHIFT`/`SLIDE` with hardware-layered `ImageView`/`View` RenderNode properties (`CURL` kept on `CurlCanvasView`). | Verify P50 **< 16.67 ms** (60 Hz) on device via `BENCH-AUTO`. |
| [x] | **PERF-H2** | Eliminate `+39–63 ms` turn overhead in `PageTransitionCoordinator.kt` (`captureBitmap()`, duplicate `fromProgress` draw on first `Choreographer` tick, redundant `toProgress` draw before `clear()`). | Verify overhead < **15 ms** on device. |
| [x] | **PERF-H3** | Replace fixed `delay(animationSpeedMs + 60L)` in `ReaderSessionController.kt` benchmark loop with `onTransitionComplete`. | Zero overlapping-turn P99 spikes. |
| [x] | **PERF-H4** | Expand `PerfRecorder` ring buffer beyond 600 samples for `1200 ms` stress runs and log `captureMs` / `lastMeasureMs` / `lastLayoutCacheHit`. | Zero overwritten early frames on stress runs. |
| [x] | **PERF-H5** | Added low-memory-safe next-chapter `stageACache` prefetch (`M1`) and 2-min idle stopped `OfflineTtsController` unbind (`M2`). *(Shared `FontPreviewWebView` `M3` & `profileinstaller` remain in Phase 5.)* | Verified & tracked in `M0`–`M5`. |

---

## Phase 1: On-Device Verification (`v2.14`–`v2.20` Features)

- [ ] **Font size & condense (`BUG-14`):** Set 18px and condense 80%, change 3 chapters, restart app. Both persist.
- [ ] **Vertical position (`BUG-13`):** 10 app switches keep the exact same line.
- [ ] **Consistency Checker (`v2.14`):** `Cultivating/Cultivation`, `Wild/Wind`, `Qingyue/Qingyun`, `Xiaofan/Xiaotian` do not appear as `Likely`; real typo (`Kaelen/Kaelin`) caught; Undo works.
- [ ] **AI Share (`v2.15`):** `.md` share prompt preset + clipboard fallback + `shared_chapters/` pruning.
- [ ] **Glossary Packs (`v2.16`):** `.json`/`.csv` export & import round-trip + dismissed pairs survive backup restore.
- [ ] **Notes & TOC (`v2.17`):** `.md`/`.txt`/`.html` export + collapsible TOC search on 1,000+ chapters.
- [ ] **Find & Replace (`v2.18`):** Live preview, Keep Case, Delete mode, inline Undo, whitespace cleanup (`NEW-2`).
- [ ] **In-Book Search (`v2.19`):** `<` / `>` stepping in `This Chapter` (`V219-1`), jumping to paragraphs without HTML `id` (`V219-2`), clean backspace reset (`V219-6`).
- [ ] **Footnote popup (`NEW-6`):** Tap & re-tap footnote marker `1` rapidly 5× — opens directly at final position with zero 1-frame vertical jump and clears the reference marker line.
- [ ] **Paged ↔ Vertical switch (`NEW-7`):** Toggle modes repeatedly on an illustrated chapter opening — header, image, and opening body lines hold exact position without a 2–3 px horizontal/vertical snap.
- [ ] **License & Upgrade safety:** About screen shows `GPL-3.0-or-later`; install `v2.20.0` directly over `v2.19.0`; all data survives.

---

## Phase 3: UI Polish & Accessibility (`UI-1`–`UI-6`)

| Done | ID | Work | Done When |
| :---: | :--- | :--- | :--- |
| [ ] | **UI-1** | Shared progress/busy modal for EPUB import, EPUB export, and backup import/export | Live phase label + disabled double-tap |
| [ ] | **UI-2** | 48×48 dp touch-target floor (`minimumInteractiveComponentSize()`) | Zero small-target Accessibility Scanner warnings |
| [ ] | **UI-3** | Raise micro-text `< 12.sp` floors and audit `maxLines = 1` at 200% font scale | No clipped controls at 200% font scale |
| [ ] | **UI-4** | Standardize sheets/dialogs, real drag-to-dismiss on `ReaderSettingsSheet`, predictive back | Consistent chrome & dismissal |
| [ ] | **UI-5** | Progressive disclosure in settings tabs (group advanced typography toggles) | Uncluttered on compact screens |
| [ ] | **UI-6** | TalkBack `mergeDescendants`/`heading()`/`stateDescription`, interactive border contrast, migrate hardcoded strings to `strings.xml` | Clean TalkBack walkthrough |

---

## Phase 4: Proof, Corpus & CI Hardening

- [ ] **C2:** Post-export round-trip verification (reopen exported EPUB and check spine, links, images, fonts, edits).
- [ ] **C3:** Add missing **`04-multi-font-roles.epub`** corpus file + hostile archive fixtures.
- [ ] **C4:** First instrumented `androidTest` journey in CI (`import -> read -> edit -> export -> reopen`).
- [ ] **C5:** Lifecycle chaos tests (process kill during import/edit/export, WebView crash, full storage).
- [ ] **SEC-CI:** Pin GitHub Actions to commit SHAs, SHA-256 verify EPUBCheck `v5.3.0`, commit `gradlew` / `gradle-wrapper.jar`.

---

## Phase 5: Architecture Foundation (`D.1`–`D.8`) & Memory (`M1`–`M4`)

- [ ] **D.8 / M4 *(do first before any JS/CSS change)*:** Split optional JS modules (TTS highlight, Bionic Reading, footnotes, images) under same CSP; core `reader_runtime.js` `<= 64 KiB` (currently `80,021 / 81,920` B).
- [ ] **D.1:** Parity tests comparing screen, speech, search, and export output on hard chapters.
- [ ] **D.2:** Render edited/glossary-applied blocks from `BookPipeline`; remove `applyParagraphEdits` / `applyGlossaryRules` from JS.
- [ ] **D.3:** Stable block IDs shared across highlights, bookmarks, edits, speech, and position.
- [ ] **D.4:** Single position owner + single settings owner (`:core:data`).
- [ ] **D.5:** Separate **book value**, **user value**, and **effective value**.
- [ ] **D.6:** Split largest files (`>1,000` lines: `ReaderSessionController.kt` 2,107 L, `ReaderHostRegions.kt` 2,101 L, `AppStateModels.kt` 1,873 L, `ModalsAndDrawers.kt` 1,891 L, `ReaderScreen.kt` 1,595 L, `BookDrawers.kt` 1,570 L, `EditingToolsDialogs.kt` 1,450 L).
- [ ] **D.7:** Generate Kotlin & TS bridge types directly from `schemas/bridge-contract.schema.json`.
- [ ] **M1:** Prefetch next chapter text near end of current chapter (skip on low memory).
- [ ] **M2:** Unbind `OfflineTtsController` after 2 min idle stopped (never while paused).
- [ ] **M3:** Reuse one shared `FontPreviewWebView` per font-picker sheet lifecycle.

---

## Phase 6: Read Aloud, Typography & RTL (`E`)

- **Done in code:** `TTS-1`–`TTS-10` (BookPipeline feeding, ruby/noteref stripping, amber sweep, rate/pitch persistence), `TYP-1`–`TYP-3` (override branch).
- [ ] **REN-1 (`NEW-5`):** Wire OPF `page-progression-direction="rtl"` (`EpubStreamingParser.kt:479,710-715`) into `ReaderContainer`, tap-zone inversion, swipe direction, and CSS `dir`.
- [ ] **TYP-4:** Apply `orphans: 2; widows: 2; break-after: avoid;` inside `preservePubTypography` (`readerRuntime.ts:1470-1496`).
- [ ] **TYP-5:** Explicit `font-synthesis` policy (noting `OpenDyslexic` lacks italics/`latin-ext`, `Roboto` lacks 500 italic) + trim whitespace/NBSP-only paragraphs in `trimBlankLines`.
- [ ] **TYP-6 *(post-D.8)*:** Evaluate `text-underline-offset`, `hyphenate-limit-chars`, `text-autospace`, `text-spacing-trim`, and benchmark `text-wrap: pretty`.

---

## Phase 7 & 8: Editing Power (`F`) & Long Novels (`G`)

- **Phase F Remaining:** Persistent **Edit History** (`NEW-3`), Regex cleanup presets (with ReDoS timeout), Extended book health report, Private bug report (no book text), Time left, Pronunciation list, **Edit Source (HTML/CSS)** *(optional, post-Phase D — per-block override with Revert & XML diff guard)*.
- **Phase G:** Updated book carry-over, Spoiler-safe character/term notes, Cross-library search, Metadata & cover editor, TOC repair, Automatic local backup, Full `strings.xml` localisation.