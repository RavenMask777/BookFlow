# BookFlow — Exhaustive QA Test Plan

> **Historical Notice (`v1.4.x`):** Archival QA batch plan preserved from `v1.4.x`. The TTS reference in Round C reflects historical testing before TTS was removed in `v1.5.0+` (BookFlow is now reader-only).

## 1. Architecture Summary & Test Strategy
BookFlow is an offline-first EPUB reader organized around:
- **Persistence Layer (`src/utils/storageDb.ts`)**: IndexedDB (`bookflow_offline_db`, 9 object stores: `books`, `chapters`, `images`, `progress`, `annotations`, `bookmarks`, `glossary`, `stats`, `settings`) with automatic `localStorage` fallback and debounced settings flush on `pagehide`/`visibilitychange`.
- **Pure Processing Engines (`src/utils/*.ts`)**:
  - `epubParser.ts`: Binary ZIP unpacking (`JSZip`), OPF/NCX/Nav3 resolution, CSS scoping & `@font-face` extraction, Cover synthesis, script/XSS sanitization.
  - `footnoteEngine.ts`: Link classification & footnote/endnote popup extraction.
  - `textEngine.ts`: Non-destructive glossary replacement, annotation injection, bionic/first-word/trim formatting, chapter search, word-weighted progress.
  - `imageProcessor.ts`: Luminance/chroma classifier & transparent-background/dark-inversion canvas pass.
  - `themes.ts` / `uiThemes.ts` / `readerFeatures.ts` / `pageCurlMath.ts` / `pullPhysics.ts`.
- **UI Presentation (`src/components/*.tsx`)**: Bookshelf library hub + dual-engine Reader (`vertical` Pull-to-Load scroll + `paged` finger-following curl/slide/cover/shift/fade/instant) + drawers/modals.

**Settings Scope Truth**: `ReaderSettings` (typography, themes, status bar, focus tools, tap zones, Material UI palette) are **global across books**; progress, bookmarks, annotations, glossary rules, and stats are **per-book**.

---

## 2. Test Execution Batches

1. **Batch 1 — Inspection & Suite Bootstrap**:
   - Inspect all source files, configs, workflows, and utilities.
   - Generate `docs/qa/feature-inventory.md`, `docs/qa/test-plan.md`, `docs/qa/regression-suite.md`, and `docs/qa/test-matrix.csv`.
2. **Batch 2 — Executable Automated Unit, Synthetic EPUB, Boundary & Combination Suite (`tsx --test`)**:
   - Existing unit suites (`src/utils/*.test.ts`) + new exhaustive QA suite (`QA/scripts/qa-exhaustive.test.ts`).
   - Generates real disposable binary EPUB archives in memory using `JSZip` covering:
     - Tiny 1-chapter EPUB, Large 60-chapter (~150k word) EPUB (timing parse & multi-chapter search).
     - Nested OPF directory (`sub/pkg/content.opf`), missing cover, missing metadata/TOC, multiple authors, URL-encoded/Unicode filenames & CJK + RTL Arabic text.
     - Complex EPUB3 Nav + NCX TOC, internal `#fragment` links, footnotes (`<aside>`, `<a>`, sibling notes).
     - Invalid/corrupted ZIP, non-EPUB binary, zero-byte buffer, missing `container.xml`, missing OPF, empty chapter HTML.
     - Repeated re-import checks, numeric boundary sanitization, pairwise text/theme/UI combinations, 9-grid tap zones, image pixel classifier + transform, backup export/import sanitization & prototype-pollution resistance.
3. **Batch 3 — Multi-Path Headless Chromium Verification (`playwright-cli` on `http://localhost:3000`)**:
   - **Round A (Bookshelf, EPUB Import, Re-import, Error Handling, Calendar, Info, Backup)**: Real binary `.epub` & invalid file imports, search, 4 shelf filters, grid/list toggle, book delete & empty state, calendar month/year views, metadata editor + star/favorite, backup JSON export/restore round-trip.
   - **Round B (Chapter Navigation, Cover, TOC Links, Footnotes, Typography & Custom Fonts)**: Index 0 Cover, TOC drawer (`Chapters`, reverse sort, internal TOC `<a data-epub-href>`), Footnote popup + jump, Next/Prev/Scrubber, Vertical Pull-to-Load wheel/touch, Horizontal Paged (`curl`/`slide`/`cover`/`shift`/`fade`/`instant` + keyboard), Font Size min/default/max/drum-wheel/rapid changes, Font Scale, decorations, alignments (`Original`/`Left`/`Justify`/`Center`), 4 margins + spacing reset, `Load Book CSS` ON/OFF, valid & invalid font upload, Device Font filter, `Use EPUB Original` reset.
   - **Round C (Themes, Background Images, Material UI Colors, Interactions & Viewports)**: All 7 presets, Day/Night toggle, custom live + HSV ColorPickerModal + save/delete custom preset, `Override Book Color`, `Invert Image In Dark Mode`, `Transparent Image Background`, Background Gallery (`Solid Flat`, `Starry Night`, `Fine Paper`, `Woven Linen`, `Aged Parchment`, `Midnight Mist`, opacity/blur sliders, `Library`/`Reader` scope, upload/clear), AppThemeModal (`material-you`/`tonal`/`crisp`, light/dark presets, individual color slots, reset), Text Selection -> Highlight/Note/Term Popover/Glossary/Quote Share, Search overlay, Status Bar options, Reading Ruler (4 styles), Bluelight/Dimmer/Auto-Scroll/TTS, 9-Grid Tap Zones across `1440x900`, `390x844`, and `844x390`.
   - **Round D (Persistence, Multi-Book Isolation, Performance & Heap Stability)**: Cross-book switching, full page reload persistence, 20x rapid chapter switches, 15x rapid font/theme toggles, `performance.memory` & latency capture, zero console/page errors.
4. **Batch 4 — Defect Logging, Fixes & Regression Verification**:
   - Log all defects in `docs/qa/bug-report.md` and `QA/test-results/initial-test.md`.
   - Apply minimal surgical fixes preserving existing architecture & validation.
   - Rebuild (`compile_applet`), restart dev server, run unit tests + targeted Playwright regression round (`QA/test-results/regression-test-01.md`).
5. **Batch 5 — Final Verification & Cleanup**:
   - Run `compile_applet` + `lint_applet` + `npm run build` + full `tsx --test` after last edit.
   - Final Playwright verification (`QA/test-results/final-test.md`), finalize `docs/qa/test-matrix.csv` and clean temporary `.playwright-cli/` scratch artifacts.

---

## 3. Repeatable Commands

```bash
# Run all unit & synthetic EPUB stress tests
npx --yes tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts

# TypeScript lint & production bundle
npm run lint
npm run build

# Headless Chromium browser checks (container pre-installed playwright-cli)
playwright-cli open --browser=chromium http://localhost:3000
playwright-cli console
playwright-cli close
```
