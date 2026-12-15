# BookFlow — Regression Test Suite & Shared Component Matrix

Whenever code is edited in BookFlow, identify the modified shared module and execute all mapped regression checks below before marking a fix complete.

---

## 1. Shared Component Impact Map

| Modified File / Area | Mandatory Regression Scenarios |
|---|---|
| `src/utils/epubParser.ts` / `src/App.tsx` (Import) | 1. Run `src/utils/epubParser.test.ts` & `QA/scripts/qa-exhaustive.test.ts`<br>2. Re-import same EPUB twice -> verify 0 duplicate cards & preserved progress/notes<br>3. Import corrupt ZIP / non-EPUB -> verify graceful error banner in dark & light UI themes<br>4. Verify Cover page at index 0 & internal TOC `#fragment` links |
| `src/utils/themes.ts` / `src/utils/uiThemes.ts` | 1. Verify `sanitizeReaderSettings` boundary clamping & `resetTypographyToEpubOriginal`<br>2. Verify Light & Dark Material UI preset contrast across alerts, drawers, toggles<br>3. Reload browser & confirm theme + custom preset persistence |
| `src/components/ReaderView.tsx` / `InteractivePagedReader.tsx` | 1. Test both Vertical Scroll and Horizontal Paged modes<br>2. Jump via TOC drawer, internal `<a data-epub-href>`, Footnote `Open`, Bookmark tap, Search result tap, and Reading Mode switch (verify non-zero scrollRatio / pageIndex synchronization)<br>3. Edit Note from TOC > Notes drawer, Term Popover, and Selection Menu (verify modal z-index & live update)<br>4. Test `Escape` dismissal across modals/drawers and 9-grid tap zones |
| `src/components/ReaderSettingsSheet.tsx` / `BackgroundGalleryModal.tsx` | 1. Test valid & invalid font/image uploads (verify error messages + fallback safety)<br>2. Test font size `-`/`+`, drum wheel, alignments, CSS toggle, background presets, opacity/blur sliders<br>3. Confirm live prose updates & reload persistence |
| `src/utils/storageDb.ts` | 1. Rapid setting edit followed immediately (<50ms) by `exportPortableBackup()` -> verify flushed latest settings<br>2. Corrupt/malicious backup JSON import -> verify prototype-pollution keys stripped & validation preserved |

---

## 2. Core Regression Execution Checklist

1. **Automated Suite**:
   `npx --yes tsx --test src/utils/*.test.ts QA/scripts/qa-exhaustive.test.ts`
2. **TypeScript & Bundle Gate**:
   `npm run lint` and `npm run build`
3. **Interactive Smoke + Defect Regression (Chromium)**:
   - Open app cleanly (`desktop 1440x900` + `mobile 390x844`), zero console/page errors.
   - Verify previously failing scenarios reproduce as **PASS**.
   - Verify unrelated core paths (Bookshelf filters, Cover index 0, TOC link, Footnote card, Highlight/Note/Glossary, Backup export/restore, Paged Curl + Vertical Pull-to-Load, Light + Dark App UI themes) remain **PASS**.
