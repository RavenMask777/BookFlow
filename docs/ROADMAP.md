# BookFlow Roadmap

**Baseline version:** `2.22.0 (22200)` · **Pre-release queue:** `v2.23.0-alpha` (tracked in [`docs/DEV_NEXT.md`](DEV_NEXT.md)) · **License:** `GPL-3.0-or-later` (`<= v2.19.0` remains `Apache-2.0`) · **Last updated:** 29 December 2026

## Guardrails

1. Verify referenced files before patching.
2. Zero network permissions, cloud sync, telemetry, or background media services (`node scripts/check-android-security.mjs`).
3. Keep core `reader_runtime.js` under `65,536` bytes (`64 KiB`): currently **`62,544 / 65,536` bytes** (`2,992` B free), with lazy `reader_images.js` (`6,249` B) and `reader_extras.js` (`17,571` B) capped at `49,152` B each.
4. Keep `org.json:json` in `testImplementation` only and preserve `OFL-1.1` and `Apache-2.0` (`<= v2.19.0`) notices.
5. Run `node scripts/check-docs.mjs` after changing docs, module names, or release baselines.

---

## Phase Tracker

| Phase | Name | Focus | Status | Completed In | Next Action |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **0** | **Stabilization & License Switch** | `GPL-3.0-or-later` switch, `V219-1`–`V219-8`, `NEW-1`, `NEW-6`, `CSS-1`, `BENCH-AUTO-1`–`4`, `PERF-H1`–`H4`, `M1`–`M2` | Done | `2.20.0` | Closed |
| **0.5** | **Transition & Mode-Switch Fixes** | `ANIM-1` (backward snapshot), `ANIM-2` (distinct `Slide`/`Cover`/`Shift`), `ANIM-3` (dark `Curl` flap), `MODE-1`, `NEW-7`, `NEW-2`, `V219-9`, `NEW-4` | Done | `2.21.1` | Closed |
| **0.6** | **Stability, Perf & Drift Hardening** | Benchmark telemetry accuracy, zero-relayout transitions, ART `baseline-prof.txt` fixes, `proguard-rules.pro` tightening, `OfflineTtsController` guards, `check-version-sync.mjs` lock | Done | `2.22.0` | Run Phase 1 & Phase 2 device checks |
| **1** | **Core Editing & Power Tools** | Consistency (`CON-1`–`7`), AI Share, Glossary Packs, Notes/TOC, Find & Replace, In-Book Search | Done | `2.14`–`2.22.0` | Keep verified on device |
| **2** | **Performance Gate (Target: 9.0/10)** | Paged turns `< 16.67 ms` P50 (60 Hz) / `< 11.1 ms` (90 Hz), PSS/heap telemetry, `BENCH-1` (`PixelCopy`, zero-FBO `FADE`/`SHIFT`, split curl paints, idle snapshot trim) | In progress | `alpha.7` (code) | Run `v2.23.0-alpha.7` device benchmark and compare against `alpha.6` (`4.5 ms` prep, `23.7 ms` Curl p50, `146.9–158.3 MB` gfx PSS) |
| **3** | **UI Polish & Accessibility** | Theme/borderless Bookshelf & modal cleanup (`UI-DESIGN-1`), 48 dp targets (`UI-2`), 200% font scale (`UI-3`), sheet/i18n polish (`UI-4`–`UI-6`) | In progress | `alpha.6` (partial) | Finish remaining modal border cleanup, 48 dp audit, `strings.xml` migration |
| **4** | **Proof, Corpus & CI Hardening** | `04-multi-font-roles.epub`, `androidTest` CI, SHA-pinned Actions, EPUBCheck SHA-256, Gradle wrapper | Not started | — | Pin Action SHAs, hash EPUBCheck, commit `gradlew` |
| **5** | **Architecture Foundation (`D`)** | Split JS (`D.8`), parity tests (`D.1`), remove JS edit/glossary engines (`D.2`), stable block IDs (`D.3`), split large `.kt` files (`D.6`) | Partial | `BookPipeline`, `D.8`, `D.1` (code) | Remove JS edit/glossary engines (`D.2`), stable block IDs (`D.3`) |
| **6** | **Read Aloud, Typography & RTL (`E`)** | TTS fixes (done in code), `REN-1` RTL wiring (`NEW-5`), `TYP-4` (`preservePubTypography`), `TYP-5` `font-synthesis` | Partial | TTS | Wire `pageProgressionDirection` (`REN-1`) & `TYP-4` after `D.8` |
| **7** | **Editing Power (`F`)** | Persistent Edit History (`NEW-3`), regex cleanup presets, pronunciation list, time left, private bug report, optional Edit Source | Not started | — | Start with Persistent Edit History (`NEW-3`) |
| **8** | **Long Novels & Library (`G`)** | Updated book carry-over, character notes, cross-library search, metadata editor, auto backup, `strings.xml` i18n | Not started | — | Start after Phases 5–7 |
| **9** | **Store Distribution (F-Droid & Play)** | Reproducible build check, F-Droid YAML (`GPL-3.0-or-later`), Play Store Data Safety | Not started | — | Gate behind Performance >= `9.0/10` and zero open bugs |

---

## Active Pre-Release Work (`v2.23.0-alpha`)

See [`docs/DEV_NEXT.md`](DEV_NEXT.md) for details of each alpha landing. Completed in code ahead of the next stable release:

- `alpha.1`–`alpha.2`: `NaturalOrderComparator`, `EpubStructuralValidator`, `SessionExportLog`, bookmark sort toggle, hardware keyboard shortcuts, EPUB `page-list`, chapter progress `%`, scrubber markers.
- `alpha.3` (`N1-A`): Highlight-only white dimmer curve, color/monochrome classifier, safe border flood-fill knockout, 4-mode image selector with per-image gallery override.
- `alpha.4`: Streaming low-heap Consistency & Find/Replace (`OOM-1`), About license card fix (`UI-ABOUT-1`), front-matter `MISSING_NAV_ENTRY` filter (`HEALTH-1`), direct Consistency & Health menu items (`UI-TOOLS-1`).
- `alpha.5`: Unified `EpubStructuralValidator` EPUB 3 checks & severity sorting (`HEALTH-2`).
- `alpha.6`: 2D perpendicular-bisector corner curl (`N1-B`), native theme/Bookshelf/modal polish (`UI-DESIGN-1`), idle snapshot pool trim (`BENCH-1` prep), and doc/CI alignment (`DOCS-1`).
- `alpha.7`: Async GPU `PixelCopy` capture with software fallback + `prepareToDraw()`, zero-FBO `FADE`/`SHIFT`, split `CurlCanvasView` paints, transparent benchmark overlay (`BENCH-1`), `BenchCaptureHelpersTest`, `reader_runtime.js` split under `64 KiB` with lazy CSP-nonce chunks (`N2-1` / `D.8`), scoped TTS `SpeakAsRule` engine with highlight offset mapping (`N2-2`), and shared JS/Kotlin parity fixtures (`D.1`).

---

## Verification Checklists

### Device checks (carry-over from `v2.22.0` + `v2.23.0-alpha`)
- [ ] Backward turns on Page 2+ in all 5 animated modes (`Curl`, `Slide`, `Cover`, `Shift`, `Fade`) capture real page text.
- [ ] 2D corner curl responds to vertical drag anchor, reflects cleanly across the angled crease, and stays matte on OLED dark themes.
- [ ] `Vertical <-> Paged` toggles cleanly at chapter start without clipping under the top bar or entering raw column pan.
- [ ] Find & Replace preserves whitespace queries (`"  "` -> `" "`, `" ."` -> `"."`).
- [ ] Run All-in-One Benchmark and compare capture latency, frame P50/P95, and graphics/idle PSS against `v2.22.0`.
- [ ] Check `Ink & Amber` / `Warm Paper` defaults, optional Android 12+ wallpaper colors, simplified Bookshelf chrome, and `BookshelfSortSheet`.

### Remaining major deliverables (Phases 3–9)
- **Phase 3:** Audit secondary modal files for remaining `BorderStroke` usage, busy indicators (`UI-1`), 48 dp targets (`UI-2`), 200% font scale (`UI-3`), TalkBack + `strings.xml` migration (`UI-6`).
- **Phase 4:** Commit `gradlew`, add `04-multi-font-roles.epub`, add `androidTest` CI job, pin GitHub Action SHAs, SHA-256 verify EPUBCheck.
- **Phase 5:** Remove JS edit/glossary engines (`D.2`), split large Kotlin files (`D.6`), bridge codegen (`D.7`). (`D.8` JS split `62,544 / 65,536` B and `D.1` shared parity fixtures done in code.)
- **Phases 6–9:** RTL `pageProgressionDirection`, typography rules, persistent edit history, updated-book carry-over, reproducible build, F-Droid metadata.