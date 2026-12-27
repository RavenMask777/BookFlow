# BookFlow Master Roadmap (from v2.22.0+)

**Baseline version:** `2.21.1 (22101)` · **Target release:** `2.22.0 (22200)` · **License:** `GPL-3.0-or-later` (`<= v2.19.0` remains irrevocably `Apache-2.0`) · **Last updated:** 27 December 2026  
**Companion file:** `BookFlow_Future_Features_Roadmap.md` *(tracks R1–R6 post-stabilization R&D)*

> **Rules for AI Agents & Maintainers:**
> 1. **Verify before editing.** Always open the cited file/line numbers in the current commit before patching.
> 2. **Zero-network rule:** No `INTERNET`, cloud sync, built-in AI APIs, or MP3/M4B audiobook studio / background media services. Every change must pass `node scripts/check-android-security.mjs`.
> 3. **Zero JS bloat before D.8:** `reader_runtime.js` is at **`80,367 / 81,920` bytes** (`1,553` bytes free — **98.1% full**). Keep new features Kotlin/Android-side until Phase D.8 splits optional JS modules.
> 4. **GPL-3.0-or-later dependency hygiene:** Keep `org.json:json` strictly in `testImplementation` (never `implementation`). Preserve all `OFL-1.1` font notices and `Apache-2.0` attribution for `<= v2.19.0`.
> 5. **Update the Master Phase Tracker** after each release: check `[x]`, fill in `Completed In`, and advance **Next Action**.

---

## Master Phase Tracker (Version-Proof Ledger)

| Phase | Name | Focus | Status | Completed In | Next Action |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **0** | **v2.20.0 Stabilization, License Switch & Perf Wiring** | `GPL-3.0-or-later` switch, `V219-1`–`V219-8`, `NEW-1`, `NEW-6` (verified fixed on device), `CSS-1`, `DOC-DRIFT`, `BENCH-AUTO-1`–`4`, `PERF-H1`–`H4`, `M1`–`M2` | 🟢 Done | `2.20.0` | Closed; leftovers finished in **Phase 0.5 (`v2.21.0`)** |
| **0.5** | **v2.21.x Critical Bug Fixes & Transition Polish** | Fix `ANIM-1` (black backward snapshot), `ANIM-2` (distinct `Slide`/`Cover`/`Shift`), `ANIM-3` (dark `Curl` flap), `MODE-1` (column panning + `v2.21.1` `overflow-x:auto!important` hotfix), `NEW-7` (Vertical↔Paged jump), stale scroll guard, `WebView.setBackgroundColor` cache, `NEW-2` trim bugs, `V219-9`, `NEW-4` cap, `CHANGELOG` JS byte count | 🟢 Done | `2.21.1` | Closed; hardened in **Phase 0.6 (`v2.22.0`)** |
| **0.6** | **v2.22.0 Stability, Perf & Zero-Drift Hardening** | Benchmark telemetry accuracy (`resetFrameMetrics`, per-frame vsync budget jank, `captureStats`, steady-state frames, `frameBreakdown`, `graphicsPssMb`, `javaHeapDeltaMb`, 2 warm-up turns + diverse page sweep, `onPause()` cancel), zero-relayout transition rendering (`translationZ` stacking, `scaleX` shadow, `incomingBackingView`, retired bitmap recycling, no per-turn FBO churn), ART `baseline-prof.txt` 5 signature fixes, `proguard-rules.pro` tightening, `DiagnosticsHarness` exact `.bak` assert, `OfflineTtsController` null-id guards, `check-version-sync.mjs` `releaseHelpers.ts` gate | 🟢 Code Complete | `2.22.0` | Run Phase 1 & Phase 2 on-device verification on `v2.22.0` |
| **1** | **Core Trust, AI Share & Power Tools** | Consistency (`CON-1`–`7`), AI Share (`v2.15`), Glossary Packs (`v2.16`), Notes/TOC (`v2.17`), Find & Replace (`v2.18`), In-Book Search (`v2.19`) | 🟢 Code Complete | `2.14`–`2.22.0` | Run on-device Phase 1 verification checklist on `v2.22.0` |
| **2** | **Performance Gate (Target: 9.0/10)** | Animated paged turns `< 16.67 ms` P50 (60 Hz) / `< 11.1 ms` (90 Hz), PSS/heap telemetry, `M0`–`M5` | 🟡 Baseline Captured (`2.21.1`) | — | Run `BENCH-AUTO` on `v2.22.0` and compare against `v2.21.1` baseline |
| **3** | **UI Polish & Accessibility** | Busy indicators (`UI-1`), 48 dp targets (`UI-2`), 200% font scale (`UI-3`), sheet standardization (`UI-4`–`UI-6`) | ⚪ Not Started | — | Start `UI-1`–`UI-3` quick wins after `v2.22.0` |
| **4** | **Proof, Corpus & CI Hardening** | `04-multi-font-roles.epub`, instrumented `androidTest` CI, SHA-pinned Actions, EPUBCheck SHA-256, Gradle wrapper | ⚪ Not Started | — | Pin Action SHAs, hash EPUBCheck, commit `gradlew` |
| **5** | **Architecture Foundation (`D`)** | Split JS (`D.8`), parity tests (`D.1`), unified `BookPipeline` (`D.2`), stable block IDs (`D.3`), split 11 files `>1,000 L` (`D.6`) | 🟡 Partial (`BookPipeline`, `M1`, `M2`) | — | Run `D.8` first to free `reader_runtime.js` headroom |
| **6** | **Read Aloud, Typography & RTL (`E`)** | TTS fixes (`TTS-1`–`10` done in code), `REN-1` RTL wiring (`NEW-5`), `TYP-4` (`preservePubTypography`), `TYP-5` `font-synthesis` | 🟡 Partial (`TTS` done in code) | — | Wire `pageProgressionDirection` (`REN-1`) & `TYP-4` after `D.8` |
| **7** | **Editing Power (`F`)** | Persistent Edit History (`NEW-3`), Regex cleanup presets, Pronunciation list, Time left, Private bug report, **Edit Source (HTML/CSS)** *(optional, post-Phase D)* | ⚪ Not Started | — | Quick win: Persistent Edit History (`NEW-3`) |
| **8** | **Long Novels & Library (`G`)** | Updated book carry-over, character notes, cross-library search, metadata editor, auto backup, `strings.xml` i18n | ⚪ Not Started | — | Start after Phases 5–7 stabilize |
| **9** | **Store Distribution (F-Droid & Play Store)** | Reproducible build check, F-Droid metadata YAML (`GPL-3.0-or-later`), Play Store Data Safety & internal test track | ⚪ Not Started | — | Gate behind Performance >= **9.0/10** & zero open bugs |

**Legend:** `🟢 Done` · `🟡 In Progress / Partial` · `⚪ Not Started` · `⏸ Parked`

---

## Phase 0.5: v2.21.0 Critical Bug Fixes & Transition Polish (Completed in Code)

Every bug below was reproduced directly on `v2.20.0` (source audit + on-device screen recordings).

### 0.5A. Animation & Page-Turn Engine Bugs (`ANIM-1`–`ANIM-3`)

| Done | ID | Severity | Location | Root Cause & Applied Fix |
| :---: | :--- | :---: | :--- | :--- |
| [x] | **ANIM-1** | **High** | `PageTransitionCoordinator.kt` (`captureBitmap`), `ReaderContainer.kt`, `ReaderSessionController.kt` | **Solid `#000000` outgoing snapshot on Page 2+ (backward turns) across ALL 5 animated modes (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`).** Translated `captureCanvas` by `(-contentView.scrollX.toFloat(), -contentView.scrollY.toFloat())` inside `save()`/`restoreToCount()` around `contentView.draw(captureCanvas)`. Added `currentHasBackgroundTexture()` so textured themes use `Bitmap.Config.ARGB_8888` instead of `RGB_565`. |
| [x] | **ANIM-2** | **High** | `PageTransitionCoordinator.kt` (`TransitionOverlayView.updateFrame`), `ReaderContainer.kt` | **`Slide`, `Cover`, and `Shift` looked nearly identical.** Animated incoming `WebView` alongside `snapshotImageView` (zero extra bitmap capture): `SLIDE` side-by-side push (`alpha = 1f`, no scale); `COVER` forward keeps outgoing dimmed (`0.42f * p`) and scaled down (`1f → 0.94f`) underneath while incoming card slides over it with opaque paper backing and leading shadow, backward slides outgoing off right uncovering incoming (`0.94f → 1f`); `SHIFT` depth parallax (`outTx = ±p*w`, `alpha 1f → 0.65f`, `inTx = ∓(1-p)*w*0.28f`, `scale 0.96f → 1f`); `FADE` clean cross-dissolve. Always resets `translationX`, `scaleX`, `scaleY`, `alpha`, `pivotX`/`Y`, background, and z-order on `clear()`. |
| [x] | **ANIM-3** | **Medium** | `PageTransitionCoordinator.kt` (`CurlCanvasView.ensurePaperShades`, `onDraw`) | **`Curl` rendered as a flat black pillar on near-black/OLED themes.** Added low-luminance detection (`luminance < 40`) lifting gradient to `#121216` / `#24242B` / `#3A3A44`, added zero-allocation horizontally mirrored low-alpha slice of `bmp` clipped to `flapPath` (`flapMirrorMatrix`), and drew subtle translucent light edge/fold seams on dark paper. |

### 0.5B. `Vertical ↔ Paged` Mode-Switch Bugs (`MODE-1`, `NEW-7`)

| Done | ID | Severity | Location | Root Cause & Applied Fix |
| :---: | :--- | :---: | :--- | :--- |
| [x] | **MODE-1** | **High** | `paginationMath.ts`, `readerRuntime.ts`, `ReaderStateHolders.kt`, `ReaderContainer.kt`, `ReaderSessionController.kt`, `PageTransitionCoordinator.kt`, `ReaderWebViewOwner.kt` | **After `v2.21.0` set `overflow-x:hidden!important` on `html`, Android WebView clamped `wv.scrollTo()` to `0` so every animation repeated Page 1.** Restored `overflow-x:auto!important;touch-action:pan-y!important;` via pure `buildRootHtmlLayoutCss()`, kept `isDragBlockedByOverlay()` decoupled from bare `chromeVisible`, guarded `onLocationUpdated` against stale 120 ms JS scroll callbacks, cached `lastIncomingBgColor`, made native scroll offset overflow-safe, and cleared stuck mid-drag state on `ACTION_UP`/`ACTION_CANCEL` (`v2.21.1`). |
| [x] | **NEW-7** | **Medium** | `ReaderSessionController.kt`, `readerRuntime.ts` | **Toggling `Vertical ↔ Paged` shifted `CHAPTER 229` vertically.** In `updateAndApplyPrefs()`, switching `paginationMode` when `currentPage == 0` now sets `effectivePreserveAnchor = false`, `targetPage = 0`, and clears `pendingAnchorRestoreOnLayout`. In `readerRuntime.ts`, mode change or `targetPage === 0` always calls `window.scrollTo({ left: 0, top: 0, behavior: 'auto' })` and skips `preserveVerticalAnchor` when `targetPage === 0`. |

### 0.5C. Carried-Over `v2.20.0` Code & Doc Leftovers

| Done | ID | Severity | Location | Applied Fix |
| :---: | :--- | :---: | :--- | :--- |
| [x] | **NEW-2** | **Medium** | `EditingToolsDialogs.kt`, `ReaderSearchPanel.kt`, `ReaderSessionController.kt` | Removed remaining `query.trim()` calls at `matchedText` and `onApplySelected`, changed Find/Apply gates from `isNotBlank()` to `isNotEmpty()`, and preserved leading/trailing whitespace in mixed queries (e.g., `" ."`) across `ReaderSearchPanel` and `ReaderSessionController`. |
| [x] | **V219-9** | Low | `AppStateHelpers.kt`, `UiAndLibraryModelTest.kt` | Removed dead helper `formatSearchSummaryLabel` and updated `UiAndLibraryModelTest`. |
| [x] | **NEW-4** | Low | `ConsistencyAnalyzer.kt` | Replaced flat `400` cap with per-initial-letter bucketing (`MAX_CANDIDATES_PER_INITIAL = 120`, `MAX_PROPER_NAME_CANDIDATES = 1200`) for large webnovels. |
| [x] | **DOC-JS** | Low | `CHANGELOG.md` (`[2.20.0]`) | Updated stale `reader_runtime.js` byte count from `80,021 / 81,920` B to `80,229 / 81,920` B (now `80,367 / 81,920` B in `v2.22.0`). |

### 0.5D. Verified Fixed in `v2.20.0` (Keep Closed)
- **`LIC-1`–`LIC-5`:** `GPL-3.0-or-later` root `LICENSE`, `NOTICE`, docs, About screen, and `testImplementation`-only `org.json:json`.
- **`V219-1`–`V219-8`**, **`NEW-1`**, **`CSS-1`**, **`DOC-DRIFT`:** All verified in source code.
- **`NEW-6` (Footnote popup 1-frame vertical jump):** **Verified fixed on device.**
- **`M1` (`prefetchChapter`), `M2` (`idleReleaseRunnable`), `BENCH-AUTO-1`–`4`, `PERF-H1`–`H4`:** Wired in code; run on-device benchmark in Phase 2.

---

## Phase 1: On-Device Verification (`v2.22.0` Release Gate)

- [ ] **`ANIM-1`:** On Page 2+ in **all 5 animated modes** (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`), backward turns capture actual Page 2 text (never a black box).
- [ ] **`ANIM-2`:** Visually confirm `Slide` (side-by-side push), `Cover` (incoming card over dimmed outgoing), and `Shift` (depth parallax) are unmistakably distinct.
- [ ] **`ANIM-3`:** On `#000000` starry theme, `Curl` shows a distinct shaded paper flap instead of a flat black pillar.
- [ ] **`MODE-1`:** Toggle `Vertical → Paged` while toolbar stays open; dragging horizontally runs `Curl` (never raw column panning).
- [ ] **`NEW-7`:** Toggle `Vertical ↔ Paged` at chapter start 8×; `CHAPTER 229` stays stationary without clipping under the top bar.
- [ ] **`NEW-2`:** Find & Replace `"  "` → `" "` and `" ."` → `"."` apply cleanly without trimming.
- [ ] **Carry-over spot-checks:** `BUG-13` (vertical position across 10 app switches), `BUG-14` (font size & condense persistence), `V219-1`/`2`/`6` (In-Book Search), rapid cross-chapter drag, upgrade install directly over `v2.21.1`.

---

## Phase 2: Performance Gate (Target: `9.0 / 10`)
- [ ] Run **All-in-One Benchmark** (`BENCH-AUTO`) on `v2.22.0` for both *The Nebula’s Civilization* and *Lord of the Mysteries* (and verify `lastMeasureMs`, `captureStats`, `steadyStateFrame*`, `frameBreakdown`, `graphicsPssMb`, `javaHeapDeltaMb`, and `min/median/maxRefreshRateHz` populate cleanly).
- [ ] Confirm `FADE`/`COVER`/`SHIFT`/`SLIDE` P50 **< 16.67 ms** (60 Hz) and **< 11.1 ms** (90 Hz), and check RAM/PSS stability across 3 back-to-back runs.
- [ ] Remaining `PERF-H5` items: **`M3`** (shared `FontPreviewWebView` reuse), async `PixelCopy` evaluation on hardware, and **`androidx.profileinstaller`**.

---

## Phases 3–9: Remaining Roadmap Summary (Unchanged Targets)

| Phase | Remaining Key Deliverables |
| :---: | :--- |
| **3 — UI Polish & Accessibility (`UI-1`–`UI-6`)** | Busy modal (`UI-1`), `minimumInteractiveComponentSize()` 48 dp targets (`UI-2`), 200% font scale (`UI-3`), sheet drag-to-dismiss & predictive back (`UI-4`–`UI-5`), TalkBack + migrate `strings.xml` from `71` B (`UI-6`). |
| **4 — Proof, Corpus & CI Hardening** | Add `04-multi-font-roles.epub`, commit `gradlew`, add `androidTest` CI journey, pin GitHub Actions to commit SHAs, SHA-256 verify EPUBCheck `v5.3.0` in `android-ci.yml`. |
| **5 — Architecture (`D.1`–`D.8`)** | **`D.8` (do first before any new JS/CSS):** split optional JS modules so core `reader_runtime.js` is `<= 64 KiB` (currently `80,367 / 81,920` B). Then `D.1` parity tests, `D.2` remove JS edit/glossary engines, `D.3` stable block IDs, `D.6` split **11 `.kt` files `>1,000 L`** (`ReaderSessionController.kt` `2,447 L`, `ReaderHostRegions.kt` `2,124 L`, `PageTransitionCoordinator.kt` `1,305 L`), `D.7` bridge codegen. |
| **6 — Read Aloud, Typography & RTL (`E`)** | `REN-1`/`NEW-5` wire OPF `pageProgressionDirection="rtl"`, `TYP-4` `orphans`/`widows`/`break-after` in `preservePubTypography` (`readerRuntime.ts:1470–1496`), `TYP-5` `font-synthesis` policy, `TYP-6` modern CSS props. |
| **7 — Editing Power (`F`)** | Persistent Edit History (`NEW-3`), regex cleanup presets, extended book health report, private bug report, time left, pronunciation list, optional Edit Source (HTML/CSS). |
| **8 — Long Novels & Library (`G`)** | Updated book carry-over, spoiler-safe character notes, cross-library search, metadata & cover editor, TOC repair, auto local backup, full `strings.xml` i18n. |
| **9 — F-Droid & Play Store** | Gate behind Performance >= `9.0/10`, zero open bugs, reproducible APK build, F-Droid YAML (`GPL-3.0-or-later`), Play Store Data Safety (*zero data collected / zero network permissions*). |