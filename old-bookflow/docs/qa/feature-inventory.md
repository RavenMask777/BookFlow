# BookFlow — Complete Feature & Option Inventory

**Application**: BookFlow (`app.bookflow.reader`)  
**Stack**: React 19 + TypeScript + Vite 8 + Tailwind CSS v4 + IndexedDB (`bookflow_offline_db`, v2, with `localStorage` fallback) + Capacitor Android wrapper (`capacitor.config.json`) + `vite-plugin-pwa`  
**Audit Scope**: Every screen, modal, drawer, tab, toggle, slider, button, gesture, parser rule, persistence store, and external/native boundary discovered in `src/`.

---

## 1. Navigation & Screens

| ID | Screen / Destination | Trigger / Entry Point | File(s) |
|---|---|---|---|
| SCR-01 | Offline Bookshelf (Home Library) | Initial app load (`activeBook === null`), `Back to library` from Reader | `src/components/BookshelfView.tsx`, `src/App.tsx` |
| SCR-02 | Reader View (Vertical Scroll & Horizontal Paged) | Book cover/title tap, List row tap, Continue Reading FAB, Random Book, Drawer Recent Book, Calendar Book entry, `?autostart=1` URL param, after EPUB import | `src/components/ReaderView.tsx`, `src/components/InteractivePagedReader.tsx` |
| SCR-03 | Library Slide-Out Navigation Drawer | Bookshelf top-left Hamburger button | `src/components/BookshelfView.tsx` |
| SCR-04 | Reader Contents & Notes Drawer (4 tabs) | Reader bottom bar `Contents`, Status bar center tap, Tap Zone `toc`, More Operations `Contents` | `src/components/TocAndNotesDrawer.tsx` |
| SCR-05 | Reader Settings Bottom Sheet (5 tabs) | Reader bottom bar `Options`, Overflow menu (`Visual Options` / `Control Options` / `Themes Studio`), TOC Drawer settings icon, Tap Zone `options`, More Operations | `src/components/ReaderSettingsSheet.tsx` |
| SCR-06 | Term & Name Replacement Glossary Drawer | Reader bottom bar `Glossary`, Overflow menu `Names replacement`, Selection menu `Replace Term`, Term Popover `Replace`, More Operations | `src/components/GlossaryDrawer.tsx` |

---

## 2. Modals, Dialogs & Floating Popups

| ID | Overlay / Modal | Trigger | File |
|---|---|---|---|
| MOD-01 | App Theme & Material UI Colors Modal | Library Drawer `App Theme & UI Colors` button, Bookshelf Overflow menu | `src/components/AppThemeModal.tsx` |
| MOD-02 | Book Information & Statistics Modal | Bookshelf card Info/More buttons, Reader Overflow menu, Status bar tap action (`bookInfo`), More Operations | `src/components/BookInfoModal.tsx` |
| MOD-03 | Monthly Reading Calendar & Annual Summary Modal | Bookshelf header Calendar icon, Library Drawer `Reading Calendar & Stats` | `src/components/ReadingCalendarModal.tsx` |
| MOD-04 | Background Image & Texture Gallery Modal | Settings > Themes `Full Gallery...`, Settings > Visual `Bg Texture` quick box | `src/components/BackgroundGalleryModal.tsx` |
| MOD-05 | HSV Color Wheel & RGB Picker Modal | Settings > Visual quick color boxes, Settings > Themes 4 color boxes, AppThemeModal 8 UI color slots | `src/components/ColorPickerModal.tsx` |
| MOD-06 | Selection Context Menu & Start/End Handles | Drag/long-press text selection in prose | `src/components/SelectionContextMenu.tsx` |
| MOD-07 | Note & Image Attachment Dialog | Selection Menu `Note`, Term Popover `Edit`, TOC > Notes `Edit` | `src/components/NoteDialog.tsx` |
| MOD-08 | Term Note Popover Card | Tap any highlighted `[data-anno-id]` term | `src/components/TermPopoverCard.tsx` |
| MOD-09 | Interactive Footnote Popup Card | Tap footnote/endnote `<a data-epub-href>` reference | `src/components/FootnotePopupCard.tsx` |
| MOD-10 | EPUB Image Gallery Modal & Lightbox Zoom | Reader top bar Images button, TOC > Images thumbnail/`Open Fullscreen Image Gallery`, More Operations | `src/components/ImageGalleryModal.tsx` |
| MOD-11 | Share Quote Card PNG Generator Modal | Reader Overflow menu `Share Quote Card...`, Selection Menu `Share`, More Operations | `src/components/QuoteShareModal.tsx` |
| MOD-12 | More Operations Quick Launcher Modal | Reader Overflow menu `More Operations...` | `src/components/MoreOperationsModal.tsx` |
| MOD-13 | In-Book Search Overlay | Reader top bar Search button, TOC Drawer Search icon, More Operations `Search` | `src/components/ReaderView.tsx` |
| MOD-14 | Reader Chrome (Top Header + Bottom Bar + Chapter Scrubber) | Double-tap on prose, Middle Tap Zone (`toggleChrome` / `default`), `Menu Bar` tap zone | `src/components/ReaderView.tsx` |

---

## 3. Bookshelf & Library Management Features (`BookshelfView.tsx` + `App.tsx`)

- **EPUB Importing**:
  - Header `Import EPUB` button (`<input accept=".epub,application/epub+zip">`).
  - Empty shelf `Import .EPUB File` CTA button.
  - Library drawer `Import EPUB File` menu item.
  - Drag-and-drop `.epub` onto bookshelf container (with fullscreen drop indicator).
  - *Re-import expectation*: Must detect matching imported book rather than creating unintended duplicates or wiping progress/stats/annotations.
  - *Error handling*: Invalid/corrupted ZIP, missing `META-INF/container.xml`, missing OPF, empty spine, non-`.epub` drop must show readable error alert (`role="alert"`) and allow dismissal without crashing.
- **Shelf Search & Filters**:
  - Instant search (`title`, `author`, `category`, `series`, `tags`).
  - Filter tabs: `All (N)`, `Reading` (`0 < overallPercent < 99.5`), `Favorites` (`stats.isFavorite === true`), `Finished` (`overallPercent >= 99.5`).
  - Desktop nav quick links: `All Books`, `In Progress`, `Favorites`, `Random Book`.
  - View mode switcher: `Grid` (cover cards) vs `List` (compact rows).
- **Book Card Actions**:
  - Open book (tap cover/title/row), Favorite heart toggle, Info modal trigger, Inline Delete confirmation (`Delete` / `Cancel`, cascades deletion of book, chapters, images, progress, stats, annotations, bookmarks, glossary).
  - Floating Continue Reading FAB (`mostRecentBook` by `lastReadAt`).
- **Backup & Restore (`storageDb.ts`)**:
  - `Export Backup JSON`: Downloads `bookflow-backup-YYYY-MM-DD.json` containing `version: 1`, `exportedAt`, `progress`, `annotations`, `bookmarks`, `glossary`, `stats`, `settings`.
  - `Restore Backup JSON`: Validates `version === 1`, strips prototype-pollution keys (`__proto__`, `constructor`, `prototype`), sanitizes hex colors, custom font data URLs, custom theme background URLs, settings bounds, and restores IndexedDB + UI state.
- **PWA Install (`PWAInstallButton.tsx`, `usePWAInstall.ts`)**:
  - `beforeinstallprompt` capture + iOS Safari instruction banner when standalone unavailable + Online/Offline status toast (`Offline Mode — Reading from local storage`).
- **Reading Calendar (`ReadingCalendarModal.tsx`)**:
  - Month grid (Sunday-first), Previous/Next Month navigation, reading time/active days/books count summary, daily book cover cells (tap opens day details & click book to open), `By Year` annual bar chart toggle + Prev/Next Year navigation.
- **Book Info Modal (`BookInfoModal.tsx`)**:
  - 1–5 star rating (tap active star clears to 0), Favorite toggle, progress bar + estimated page count, `Clear Statistics` reset, word/char/file-size/reading-time/WPM/time-left stats, recent 5 days breakdown, `MORE...` metadata editor (Title, Author, Category, Series, Tags, Description + Cover Image upload <= 8 MB), external search links (Google, Wikipedia, Goodreads), `Read Book` button.
- **App Theme & UI Colors (`AppThemeModal.tsx`, `uiThemes.ts`)**:
  - 3 Material UI Geometry Styles: `Material You` (`18px` cards, expressive shadows), `Tonal M3` (`14px` cards), `Crisp Compact` (`9px` cards, hairline dividers).
  - 8 Material Presets: Dark (`Material Ocean`, `Dynamic Violet`, `Botanical Sage`, `Terracotta Clay`, `Rose Blossom`), Light (`Material Daylight`, `Mint Paper`, `Warm Sandstone`).
  - 8 Individual Color Slots via HSV Color Picker: `primary` (auto-picks contrasting `onPrimary`), `onPrimary`, `background`, `surface`, `surfaceCard`, `border`, `text`, `textMuted`.
  - Live interactive preview card (Active/Inactive switches, Action button, Preview slider) & `Reset to Default` (`DEFAULT_UI_THEME`).

---

## 4. EPUB Parser & Rendering Pipelines (`epubParser.ts`, `footnoteEngine.ts`, `textEngine.ts`, `imageProcessor.ts`)

- **EPUB Unpacking (`parseEpubFile`)**:
  - Case-insensitive & URL-decoded ZIP entry lookup (`findZipEntry`).
  - `META-INF/container.xml` -> `<rootfile full-path>` OPF resolution.
  - EPUB2 (`toc.ncx` `<navMap>/<navPoint>`) and EPUB3 (`nav.xhtml` `epub:type="toc"`) TOC parsing; metadata fallback (`dc:title`, global multi-author `<dc:creator>` joined with `', '`, `dc:description`); deterministic dual-FNV-1a hash ID (`epub_<16hex>_<len36>`); manifest `cover-image` / `<meta name="cover">` resolution; friendly error message when ZIP is corrupt.
  - Cover Page Synthesis: Always ensures index 0 is a `Cover` (`__cover__.xhtml`, `data-bf-cover="true"`) when cover image exists and spine lacks a cover chapter.
  - Scoped Publisher CSS & Fonts: Extracts manifest CSS + inline `<style>` tags; rewrites `@font-face src: url(...)` to base64 data URLs and registers `epubFontFamilies`; strips `@import`/unsafe `url()`/`behavior`/`expression`; strips `body` background/font overrides so reader themes stay respected while keeping book typography classes scoped under `.bookflow-reader-prose.bf-epub-css`.
  - Script & XSS Sanitization (`sanitizeChapterHtml`): Strips `<script>`, `<iframe>`, `<object>`, `<embed>`, `<style>`, `on*=` attributes, `javascript:` URLs; sanitizes SVGs (`sanitizeSvgBuffer`).
  - Internal Links: External `http/https` marked `data-epub-external="true"`; internal links rewritten to `href="#" data-epub-href="<resolved>#<fragment>"`.
- **Footnotes & Internal Link Engine (`resolveEpubInternalLink`)**:
  - Classifies links as footnote when `epub:type`/`role` includes `noteref`/`footnote`, class includes `footnote`/`noteref`/`endnote`, link text matches `[1]` / `(1)` / `*` / `note 1`, or target ID matches `#fn`/`#footnote`/`#note`/`#endnote`.
  - Extracts footnote prose from same chapter or cross-chapter `<aside>`/`<li>`/`<p>`/`<div>` or sibling blocks, presenting `FootnotePopupCard` ("Note") with `Open` chapter-jump button.
- **Image Pixel Processing (`imageProcessor.ts`)**:
  - Classifies non-illustration black-text-on-white/cream-paper images (`classifyTextLikeImagePixels`: luminance > 200 light ratio + dark ratio + chroma check).
  - Applies `transparentImageBackground` (soft luminance alpha threshold `214..242` -> transparent canvas PNG + optional contrast/dark inversion when `invertImageInDarkMode && isDarkTheme`) with LRU cache (max 40).

---

## 5. Reader Settings, Controls & Exact Ranges (`themes.ts`, `ReaderSettingsSheet.tsx`)

> Every section across all 5 Reader Settings tabs (`Visual`: 5, `Themes`: 3, `Status`: 2, `Focus`: 3, `Control`: 1) and `AppThemeModal` exposes a dedicated `Reset to Default` button reverting that section back to EPUB/app defaults.

| Group | Setting Key | Options / Range | Scope |
|---|---|---|---|
| **EPUB Original Typography (`Visual`)** | `reset-epub-typography-btn` (`Reset to Default`) | Restores publisher font, title alignment, book CSS, typography toggles, spacing & margins while preserving visual theme & UI colors | Global |
| **Fonts (`Visual`)** | `usePublisherStyles`, `fontFamily`, `customFonts` | `'epub-default'` \| device/EPUB font \| validated custom font (`.ttf`, `.otf`, `.woff`, `.woff2` <= 10 MB magic-byte + `FontFace` decode verified); `Reset to Default` | Global |
| **Typography (`Visual`)** | `fontSize` (`10..36`, step `0.5`, edge swipe `[10..36]`), `fontScale` (`0.8..1.5`), toggles (`fontWeightBold`, `fontItalic`, `fontUnderline`, `textShadow`, `hyphenation`, **`Justify` toggle**) | Style toggles row contains `Bold`, `Italic`, `Underline`, `Shadow`, `Hyphenation`, and **`Justify`** (`textAlign === 'justify'`); `Reset to Default` | Global |
| **Text Alignment (`Visual`)** | `textAlign` (3-button grid) | `'epub-default'` (`Original`), `'left'` (`Left`), `'center'` (`Center`) (`!important` override vs scoped book CSS); reverted by Typography `Reset to Default` | Global |
| **Spacing & Margins (`Visual`)** | `lineHeight` (`1.1..2.4`), `paragraphSpacing` (`0.4..2.2em`), `letterSpacing` (`-0.04..0.15em`), `marginLeft`/`Right` (`8..64px`), `marginTop`/`Bottom` (`8..72px`) | Individual sliders & `Reset to Default` | Global |
| **Mode & Page Turn (`Visual`)** | `readingMode` (`vertical` \| `paged`), `pageAnimation` (`curl`, `slide`, `cover`, `shift`, `fade`, `instant`), `animationSpeedMs` (`120..650ms`) | Proportional position preserved across mode switches & `Reset to Default` | Global |
| **Themes & Backgrounds (`Themes`)** | `themeId`, `invertImageInDarkMode`, `transparentImageBackground`, `overrideBookColor`, `applyBgToLibrary`, `ColorPickerModal`, `BackgroundGalleryModal`, `backgroundTextureOpacity`, `backgroundTextureBlur` | 3 section `Reset to Default` buttons (Presets, Image & Color Behavior, Custom Background Image) | Global |
| **Mini Status Bar (`Status`)** | `visible`, `showBatteryTime`, `use12Hour`, `showChapterName`, `showChapterPages`, `showTotalPages`, `showProgress`, `position`, `align`, `fontSize` (`9..15px`), `margin` (`4..36px`), `tapLeftAction`, `tapRightAction` | 2 section `Reset to Default` buttons (Elements, Layout & Touch Shortcuts) | Global |
| **Focus & Eye Care (`Focus`)** | `bionicReading`, `readingRuler` (4 styles, height `32..110px`, opacity `10..85%`), `highlightFirstWord`, `indentFirstLine`, `trimBlankLines`, `twoColumnOnWide`, `bluelightFilter` (`0..60%`), `screenDimmer` (`0..70%`), `leftEdgeBrightness`, `rightEdgeFontSize`, `autoScrollEnabled`/`Speed`, `preferredLookupApp` | 3 section `Reset to Default` buttons (Focus Helpers, Eye Care & Reading Aids, Edge Gestures & AI Lookup) | Global |
| **Control (`Control`)** | `tapZones` | 9-grid (3x3 row-major) with 11 actions & `Reset to Default` | Global |
| **Per-Book Reader Data** | Progress, Bookmarks, Annotations, Glossary Rules, Stats | Stored per deterministic `bookId` in IndexedDB | Per-Book |

---

## 6. External Dependencies & Native Android Environment Boundaries

- **Libraries (`package.json`)**: `react`, `react-dom`, `jszip`, `lucide-react`, `vite-plugin-pwa`, `@tailwindcss/vite`.
- **Web APIs**: IndexedDB + `localStorage` fallback, DOMParser, Selection/Range API, Canvas 2D (`imageProcessor`, `QuoteShareModal`, `ColorPickerModal`, `deviceFonts`), Fullscreen API, `navigator.clipboard`, `navigator.share` / `navigator.getBattery()`, `window.queryLocalFonts()` (Local Font Access API). (All TTS / `speechSynthesis` features were removed in `v1.5.0+` — BookFlow is strictly reader-only.)
- **Environment Boundary (Blocked in Container)**:
  - Android SDK, ADB, and Android Emulator are **not installed** in this container (`release-apk.yml` compiles APK on GitHub Actions `ubuntu-latest`).
  - Therefore: Android SAF native intents, APK installation/upgrade, hardware Back/Volume key bindings, and OS-level native BatteryManager intents are explicitly marked **Blocked (Android environment unavailable)**. All web/PWA/Capacitor-WebView features, JS logic, EPUB parser, persistence, and responsive viewports (`390x844`, `844x390`, `1440x900`) are verified directly.
