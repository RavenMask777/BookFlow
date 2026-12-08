# BookFlow — QA Defect Report

> Exhaustive defect registry covering automated suite failures, headless Chromium runtime checks, and visual/CSS verification.
> **Historical Notice (`v1.4.x`):** Records below reflect archival `v1.4.x` QA verification. References to TTS in `DEF-09` are preserved strictly as history; all TTS features were removed in `v1.5.0+`.
> **Historical Notice (`v1.4.x`):** Records below reflect archival `v1.4.x` QA verification. References to TTS in `DEF-09` are preserved strictly as history; all TTS features were removed in `v1.5.0+`.

---

## Defect Summary Matrix

| ID | Severity | Component | Summary | Status |
|---|---|---|---|---|
| DEF-01 | Medium | `src/utils/epubParser.ts` | Multiple `<dc:creator>` authors dropped (non-global match) | Verified Fixed |
| DEF-02 | High | `epubParser.ts`, `storageDb.ts`, `App.tsx` | Re-importing same EPUB creates duplicate card & loses progress/notes | Verified Fixed |
| DEF-03 | High | `src/components/NoteDialog.tsx` | `NoteDialog` opens behind `TocAndNotesDrawer` (`z-50` occlusion) | Verified Fixed |
| DEF-04 | High | `src/components/ReaderView.tsx` | Paged mode ignores bookmark/search ratio & loses position on mode switch | Verified Fixed |
| DEF-05 | Medium | `BookshelfView.tsx`, `App.tsx`, `epubParser.ts` | Light-theme alert unreadable, raw JSZip error, silent non-`.epub` drop | Verified Fixed |
| DEF-06 | Medium | `src/index.css` | Scoped EPUB CSS specificity `(0,3,1)` beats `.bf-align-override` `(0,2,1)` | Verified Fixed |
| DEF-07 | Medium | `readerFeatures.ts`, `ReaderSettingsSheet.tsx`, `BackgroundGalleryModal.tsx` | Corrupt font upload accepted (OTS error) & silent invalid image upload | Verified Fixed |
| DEF-08 | Low | `ReaderView.tsx`, `InteractivePagedReader.tsx` | Right-edge swipe font-size clamp `[11..34]` mismatches UI slider `[10..36]` | Verified Fixed |
| DEF-09 | Low | `storageDb.ts`, `ReaderView.tsx`, Modals/Drawers | Missing `Escape` close on modals, silent empty TTS, unflushed backup export | Verified Fixed |
| DEF-10 | Low | `src/utils/readerFeatures.ts` | `slate-mist` & `parchment-grain` non-seamless SVG gradients tiled (`isTiled: true`) | Verified Fixed |
| DEF-11 | Low | `src/components/BookshelfView.tsx` | `Finished` filter tab slightly clipped on `390px` mobile width | Verified Fixed |

---

## Detailed Defect Records

### DEF-01: Multiple `<dc:creator>` Authors Silently Dropped on EPUB Parse
- **Severity**: Medium
- **Component**: `src/utils/epubParser.ts` (`parseOpfDocument`)
- **Reproduction Steps**:
  1. Parse an EPUB whose `content.opf` defines two `<dc:creator>` tags (`Elena Vance` and `H. Takahashi`).
  2. Inspect `parsed.book.author`.
- **Expected Behavior**: Book metadata displays all unique authors (`Elena Vance, H. Takahashi`).
- **Actual Behavior**: Only the first `<dc:creator>` (`Elena Vance`) is captured.
- **Root Cause**: Single non-global `.match(...)` instead of `.matchAll(...)`.

### DEF-02: Re-Importing Identical EPUB Creates Duplicate Shelf Cards & Drops Progress/Notes
- **Severity**: High
- **Component**: `src/utils/epubParser.ts`, `src/utils/storageDb.ts`, `src/App.tsx`
- **Reproduction Steps**:
  1. Import `sample.epub`, advance reading progress, add a note/bookmark.
  2. Import the exact same `sample.epub` again.
- **Expected Behavior**: Existing book record updates deterministically in place while preserving `addedAt`, custom library category/series/tags, progress, stats, annotations, bookmarks, and glossary rules.
- **Actual Behavior**: Random `book_${Date.now()}_${Math.random()}` ID creates a duplicate shelf card with `0%` progress.

### DEF-03: `NoteDialog` Occluded Behind `TocAndNotesDrawer` When Editing Note from Drawer
- **Severity**: High
- **Component**: `src/components/NoteDialog.tsx`
- **Reproduction Steps**:
  1. Open `Contents` drawer (`TocAndNotesDrawer`) -> switch to `Notes` tab.
  2. Click `Edit` on an existing note.
- **Expected Behavior**: `NoteDialog` appears clearly above `TocAndNotesDrawer`.
- **Actual Behavior**: Both use `z-50`, and `TocAndNotesDrawer` is rendered later in JSX order, burying `NoteDialog` invisibly behind the drawer.

### DEF-04: Paged Mode Ignores Bookmark / Search Scroll Ratio & Resets Position on Mode Switch
- **Severity**: High
- **Component**: `src/components/ReaderView.tsx`
- **Reproduction Steps**:
  1. Switch to Horizontal `Paged` reading mode.
  2. Navigate via a bookmark at ~65% inside a multi-page chapter, or switch from Vertical (50% scrolled) to Paged mode.
- **Expected Behavior**: Paged reader lands near the proportional page matching `targetScrollRatio` / `scrollRatio`, and switching back to Vertical restores the proportional scroll position.
- **Actual Behavior**: `jumpToChapter` unconditionally resets `pagedPageIndex` to `0`, and `readingMode` toggles do not sync position.

### DEF-05: Light-Theme Import Alert Unreadable, Raw JSZip Error Exposed, & Non-EPUB Drop Ignored
- **Severity**: Medium
- **Component**: `src/components/BookshelfView.tsx`, `src/App.tsx`, `src/utils/epubParser.ts`
- **Reproduction Steps**:
  1. Switch App Theme to `Material Daylight` (light surface).
  2. Drop a `.txt` file onto the shelf, or import a malformed `.epub` file.
- **Expected Behavior**: Non-`.epub` drop displays an actionable error banner; corrupt ZIP throws a clean friendly message; alert uses high-contrast colors in light mode.
- **Actual Behavior**: Dropping `.txt` fails silently; invalid ZIP surfaces raw JSZip message; `text-rose-200` alert text has poor contrast on light mode backgrounds.

### DEF-06: Scoped EPUB CSS Specificity Overrides Alignment Override (`Left` / `Center` / `Justify`)
- **Severity**: Medium
- **Component**: `src/index.css`
- **Reproduction Steps**:
  1. Open an EPUB with centered paragraph CSS (e.g., `.bookflow-reader-prose.bf-epub-css p.qa-center { text-align: center; }`).
  2. Enable `Left` alignment in Reader Settings -> Visual.
- **Expected Behavior**: Reader text alignment override (`Left`, `Center`, `Justify`) takes precedence over scoped book CSS; `Original` (`epub-default`) removes `.bf-align-override` to restore original EPUB layout.
- **Actual Behavior**: `(0,3,1)` beats `(0,2,1)` so alignment appears unresponsive on styled paragraphs.

### DEF-07: Corrupt Font Upload Accepted into `customFonts` & Invalid BG Image Rejection Silent
- **Severity**: Medium
- **Component**: `src/utils/readerFeatures.ts`, `src/components/ReaderSettingsSheet.tsx`, `src/components/BackgroundGalleryModal.tsx`
- **Reproduction Steps**:
  1. Upload an arbitrary text/garbage file renamed to `bad.ttf` in Device & Custom Fonts.
  2. Upload a non-image file in Background Gallery.
- **Expected Behavior**: Magic-byte + `FontFace` decode check rejects invalid font files before saving, with inline error text; invalid image files surface inline feedback.
- **Actual Behavior**: Invalid font saves into `customFonts`, triggering browser OTS console errors; invalid background images silently no-op.

### DEF-08: Edge Swipe Font Size Bounds (`11..34`) Mismatch Settings Slider (`10..36`)
- **Severity**: Low
- **Component**: `src/components/ReaderView.tsx`, `src/components/InteractivePagedReader.tsx`
- **Reproduction Steps**: Swipe vertically along right edge to minimum/maximum font size and compare against `Font Size` slider bounds in `Options`.
- **Expected Behavior**: Unified bounds `[10..36]`.

### DEF-09: Missing `Escape` Key Dismissal, Unflushed Backup Export, & Silent Empty-Chapter TTS
- **Severity**: Low
- **Component**: `src/utils/storageDb.ts`, `src/components/ReaderView.tsx`, Modals/Drawers
- **Reproduction Steps**:
  1. Open modal/drawer and press `Escape`.
  2. Trigger `Export Backup JSON` immediately (<180ms) after changing a setting.
  3. Trigger Read Aloud (`TTS`) while viewing an image-only Cover chapter.
- **Expected Behavior**: `Escape` closes active modal/drawer cleanly; backup flushes pending debounced settings first; empty chapter TTS shows a clear toast notice.

### DEF-10: Visible Rectangular Tiling Seams on `Midnight Mist` & `Aged Parchment` Presets
- **Severity**: Low (Visual)
- **Component**: `src/utils/readerFeatures.ts`
- **Reproduction Steps**: Select `Midnight Mist` or `Aged Parchment` in Themes -> Background Image gallery on a wide viewport.
- **Expected Behavior**: Smooth continuous gradient background without sharp checkerboard seams.
- **Actual Behavior**: Non-seamless diagonal/radial gradients inside `240x240` SVG patterns had `isTiled: true`, creating visible 240px grid seams.

### DEF-12: Clicked/Deselected Option Buttons Remaining Visually "Lit" (Sticky Hover/Focus & Non-Toggleable Presets) — FIXED
- **Severity**: Medium (UX)
- **Component**: `src/index.css`, `src/utils/readerFeatures.ts`, `src/components/ReaderSettingsSheet.tsx`, `src/components/BackgroundGalleryModal.tsx`, `src/components/BookshelfView.tsx`
- **Root Cause**: Unconditional `.bf-ui-option:hover` filled deselected buttons with `--ui-hover` + bright `--ui-text` (sticking on touch/Android WebView and remaining visually lit under desktop mouse hover after re-clicking to deselect), and alignment/font/background preset/filter options did not toggle back to default when clicked a second time.
- **Fix**: Gated `.bf-ui-option:hover`, `.bf-ui-hover:hover`, and `.bf-ui-primary-btn:hover` inside `@media (hover: hover) and (pointer: fine)` with subtle border-only hover tint, removed tap-highlight/focus outlines on pointer clicks (`blur()` + `:focus:not(:focus-visible)`), strengthened `.bf-ui-option-active` inset border highlight, and wired `toggleTextAlign`, `toggleFontFamily`, `toggleBackgroundPreset`, and `toggleShelfFilter` so re-clicking active options cleanly unselects them back to default.

