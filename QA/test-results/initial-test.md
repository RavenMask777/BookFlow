# BookFlow — Initial Baseline QA Test Report (Pre-Fix)

- **Cycle**: Initial Exhaustive Pass (Automated Suite + Chromium Rounds A–C)
- **Target URL**: `http://localhost:3000`
- **Verdict**: **FAIL — 10 Defects Logged (`DEF-01`..`DEF-10`)**

---

## 1. Automated Unit & Synthetic EPUB Suite (`tsx --test`)
- Existing unit suites (`src/utils/*.test.ts`): **PASS** (all existing parser, pageCurlMath, pullPhysics, readerFeatures, textEngine, footnoteEngine, imageProcessor, uiThemes tests green).
- Exhaustive synthetic EPUB & edge-case suite (`QA/scripts/qa-exhaustive.test.ts`):
  - **FAIL**: `QA-EPUB-02` failed (`DEF-01`): multi-author `<dc:creator>` tags only captured the first author (`'Elena Vance'`) instead of `'Elena Vance, H. Takahashi'`.
  - Large 60-chapter EPUB (`~136k` words): parse latency `~180ms`, full-book search latency `< 35ms` — **PASS**.
  - Invalid/corrupted ZIP, zero-byte file, missing `container.xml`, missing OPF, footnote resolution, sanitization clamping, UI theme presets, image pixel transparency transform, backup security & calendar/progress math: **PASS** (`DEF-02` deterministic re-import check pending ID stabilization).

---

## 2. Headless Chromium Verification (`playwright-cli`)
### Round A — Bookshelf, Import, Re-import, Error Handling, Calendar, Info, Backup
- **PASS**: Sample shelf load, search, filters (`All`, `Reading`, `Favorites`, `Finished`), `Grid`/`List` switcher, inline card delete & confirmation, Reading Calendar month & annual chart, Book Info metadata edit & star/favorite, Backup JSON export/import round-trip.
- **FAIL (`DEF-02`)**: Importing the same `.epub` file twice generated a second random `book_<timestamp>_<rand>` shelf entry instead of updating in place, causing duplicate shelf cards and isolated progress/annotations.
- **FAIL (`DEF-05`)**:
  1. Switching to a Light UI theme (`Material Daylight`) rendered `role="alert"` error text (`text-rose-200`) with poor contrast on light surfaces.
  2. Importing a corrupted/non-ZIP `.epub` leaked raw `JSZip` internal error string (`Can't find end of central directory...`) instead of a user-friendly archive message.
  3. Dropping a non-`.epub` file (`.txt`) onto the Bookshelf was silently ignored without an error alert.

### Round B — Navigation, Cover, TOC, Footnotes, Typography & Custom Fonts
- **PASS**: Cover page synthesized at Chapter index `0`, TOC Drawer chapters + reverse sort, internal TOC `<a data-epub-href>` link jumping to chapter + `#fragment`, Footnote popup card (`Note` + `Open`), Scrubber slider, Vertical Pull-to-Load, Horizontal Paged Curl/Slide/Cover/Shift/Fade/Instant + keyboard arrows, Font Size `-`/`+` & Dual Drum Wheel, Spacing & Margins sliders + reset, `Load Book CSS` toggle, `Use EPUB Original` typography reset.
- **FAIL (`DEF-04`)**: Opening a bookmark with non-zero scroll ratio while in `Paged` mode reset `pagedPageIndex` to `0`, and switching `Vertical <-> Paged` modes failed to preserve approximate proportional position.
- **FAIL (`DEF-06`)**: Scoped EPUB rules (`.bookflow-reader-prose.bf-epub-css p.qa-center`, specificity `(0,3,1)`) overrode `.bookflow-reader-prose.bf-align-override p` `(0,2,1)`, preventing `Left`/`Center`/`Justify` alignment overrides from taking effect on styled EPUB paragraphs.
- **FAIL (`DEF-07`)**: Uploading a corrupt/fake `.ttf` font accepted the invalid file into `customFonts` and triggered browser OTS console errors (`Failed to decode downloaded font` / `OTS parsing error`); invalid background image selections failed silently without inline feedback.
- **FAIL (`DEF-08`)**: Right-edge swipe font-size gesture clamped at `[11..34]`, disagreeing with the Settings slider bounds `[10..36]`.

### Round C — Themes, Background Images, Material UI, Annotations, Status Bar, Focus, Controls & Viewports
- **PASS**: All 7 reader theme presets, Quick Day/Night toggle, custom HSV `ColorPickerModal` + saving/deleting custom presets, `Override Book Color`, `Invert Image In Dark Mode`, `Transparent Image Background`, `AppThemeModal` (`Material You` / `Tonal M3` / `Crisp Compact`, light & dark presets, individual color slots, reset), Text Selection handles & menu (`Highlight`, `Note`, `Term Popover`, `Glossary`, `Quote Share` PNG export), In-book Search overlay, Status Bar toggles & layout, Focus modes (`Bionic Reading`, 4 `Reading Ruler` styles, `Highlight First Word`, `Indent First Line`, `Trim Blank Lines`, `Two Columns on Wide Screens`, `Bluelight Filter`, `Screen Dimmer`, `Auto-Scroll`, `Web Speech TTS`), 9-Grid Tap Zones across `1440x900`, `390x844`, and `844x390`.
- **FAIL (`DEF-03`)**: Clicking `Edit` on a note inside `TocAndNotesDrawer` opened `NoteDialog` (`z-50`) behind `TocAndNotesDrawer` (`z-50` later in DOM order), occluding the dialog completely.
- **FAIL (`DEF-09`)**:
  1. Modals and drawers ignored `Escape` key dismissal.
  2. Calling `exportPortableBackup()` within 180ms of a settings change could omit unflushed debounced settings.
  3. Triggering TTS on an empty/image-only chapter (such as Cover) failed silently without user feedback.
- **FAIL (`DEF-10`)**: `Midnight Mist` (`slate-mist`) and `Aged Parchment` (`parchment-grain`) texture presets used `isTiled: true` on non-seamless 240x240 gradient SVGs, producing visible rectangular checkerboard seams across large reader screens.
