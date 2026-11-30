# BookFlow — Regression Test Round 1 (`regression-test-01.md`)

**Execution Timestamp**: 2026-11-30  
**Target Build**: BookFlow `v1.1.0` (`package.json` + `.github/workflows/release-apk.yml`)  
**Environments**:
- Automated Logic/Parser/Sanitization Suite: `npx --yes tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts`
- Production Bundle Build: `npm run build` (`tsc --noEmit` + `vite build` + `vite-plugin-pwa`)
- Real Browser Verification: Headless Chromium via `playwright-cli` (`1440x900`, `390x844`, `844x390`)

---

## 1. Automated Unit & Exhaustive QA Suite Results
- **Command**: `npx --yes tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts`
- **Result**: **55 / 55 PASS** (0 failures, 0 skipped)
- **Covered Suites**:
  - `src/utils/epubParser.test.ts` (OPF metadata, multi-author extraction, cover synthesis, EPUB2/EPUB3 TOC, malformed ZIP error handling, deterministic dual-FNV-1a ID, scoped CSS rewrite, script/XSS stripping)
  - `src/utils/footnoteEngine.test.ts` (Footnote reference detection vs regular chapter link resolution, cross-chapter endnote extraction)
  - `src/utils/imageProcessor.test.ts` (Text-like paper scan detection, transparent luminance alpha extraction, dark-mode inversion guard)
  - `src/utils/readerFeatures.test.ts` (Font magic-byte validator `isValidFontBinary`, custom URL guards, status bar formatting, texture class resolution)
  - `src/utils/textEngine.test.ts` (Glossary term replacement rules, bionic reading formatting, first-word emphasis, blank-line trimming)
  - `src/utils/uiThemes.test.ts` (M3 preset resolution, contrasting `onPrimary` calculation, CSS custom properties)
  - `QA/scripts/qa-exhaustive.test.ts` (`QA-EPUB-01`..`QA-SEC-01`: full EPUB package generation, backup prototype-pollution sanitization, settings clamping bounds)

---

## 2. Headless Chromium Regression Execution (`playwright-cli`)

| Check ID | Defect / Requirement | Verification Steps | Outcome |
|---|---|---|---|
| REG-01 | `DEF-05` Light Alert, `.txt` Drop, Invalid EPUB | Switched to `Material Daylight`, pressed `Escape` on `AppThemeModal`, dropped `notes.txt`, uploaded corrupt `qa-invalid.epub` | **PASS** — High-contrast banner shown; no raw JSZip exception |
| REG-02 | `DEF-01` Multi-Author + Cover Synthesis | Imported `qa-sample.epub`, verified Cover chapter at index 0, jumped to Chapter 1, checked `BookInfoModal` | **PASS** — `Elena Vance, H. Takahashi` displayed; `Escape` closed modal |
| REG-03 | User Req #8 (`Justify` placement + 14 `Reset to Default` buttons) + `DEF-06` + `DEF-07` | Checked `typography-style-toggles` contains `Justify`, `text-alignment-section` contains 3 buttons (`Original`, `Left`, `Center`); verified all 14 section reset buttons across 5 tabs; uploaded corrupt `.ttf`; tested computed `textAlign` on `.qa-center` (`justify` -> `left` -> `center` after reset) | **PASS** — Zero OTS console errors; `!important` alignment override & typography reset verified |
| REG-04 | `DEF-04` Paged Bookmark & Mode Switch Sync | Turned 2 pages in Horizontal Paged mode, added bookmark, jumped to Cover, jumped back via `Marks` tab | **PASS** — `[data-testid="active-paged-prose"]` resumed at negative horizontal translate offset (`m41 < 0`) |
| REG-05 | Footnotes (`Note`), `DEF-03` Z-Index, `Escape` | Clicked `[1]` footnote in Vertical mode -> verified `Note` popup -> selected text -> saved Note -> clicked `Edit` inside `TocAndNotesDrawer` | **PASS** — `NoteDialog` `zIndex` (`60`) > `TocAndNotesDrawer` (`50`); visually confirmed in screenshot |
| REG-06 | `DEF-09` Empty Cover TTS, `DEF-02` Re-import Dedup, Backup Flush | Navigated to `Cover`, triggered `Speak (TTS)`, re-imported identical `qa-sample.epub`, reloaded page, downloaded Backup JSON | **PASS** — `Nothing readable` toast appeared; library book count stayed identical; reload & JSON theme matched |
| REG-07 | Responsive Viewports & `DEF-11` Mobile Filter Bar | Tested `390x844` portrait & `844x390` landscape viewports; caught & fixed slight `Finished` filter tab clipping at `390px` | **PASS** — `docOverflow: false`, `filterOverflow: false`, 0 console errors, 0 page errors |
