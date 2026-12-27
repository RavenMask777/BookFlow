# BookFlow v2.22.0 — Stability, Performance & Hardening Release

**BookFlow v2.22.0** (`versionCode 22200`, package `app.bookflow.reader`) is a strict stability, benchmark accuracy, transition GPU optimization, memory-leak cleanup, and zero-drift hardening pass—succeeding `v2.21.1` (**`BookFlow-v2.22.0-universal.apk`**).

> **Upgrading from v1.6.0 or v2.x:** Install **`BookFlow-v2.22.0-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`22200`), and the same permanent release signing certificate.

---

## What's New in v2.22.0
- **Smoother, Lighter `Cover` & Animated Page Turns**: Eliminated mid-animation layout passes (`removeView`/`addView`, `bringToFront`, and shadow `layoutParams.width` resizing), removed per-turn GPU `LAYER_TYPE_HARDWARE` churn, moved forward `Cover` opaque backing onto a lightweight sibling view instead of mutating the Chromium WebView background, and fixed displaced in-use snapshot bitmap recycling.
- **Accurate 7-Mode Benchmarks & AdaptiveSync Telemetry**: Preserved layout and chapter-prepare metrics across `applyStyle()`, added 2 discarded warm-up turns per mode, replaced the `0 <-> 1` page bounce with a diverse multi-page sweep, tracked live refresh rates per frame (30/50/60/90/120 Hz), separated capture-frame stalls from steady-state animation frames, and added native/graphics heap breakdowns plus clean benchmark cancellation on pause.
- **Hardening & Maintenance**: Fixed all 5 stale ART Baseline Profile signatures, tightened R8/ProGuard keep rules, tightened backup-recovery diagnostics and TTS null-ID guards, and closed the web showcase version-sync check gap.

## What's New in v2.21.1
- **Fixed Page Stuck on Page 1 in Paged Mode**: Restored `overflow-x:auto!important` alongside `touch-action:pan-y!important` on root `<html>` so Android WebView scrolls cleanly across CSS columns in **Curl**, **Instant**, **Fade**, **Slide**, **Cover**, and **Shift** while keeping native browser column panning disabled.
- **Smoother Transitions & Reliable Page Counter Sync**: Eliminated redundant per-frame `WebView.setBackgroundColor(...)` invalidations during animations, guarded `currentPage` against delayed 120 ms JS scroll callbacks during or right after native page turns, made native horizontal scroll offset math overflow-safe, and ensured lingering drag state always clears if an overlay or selection changes mid-drag.
- **Regression Tests**: Added unit tests locking down the paged-mode root CSS invariant, dark-theme curl luminance threshold, and stale scroll callback guard.

## What's New in v2.21.0
- **Fixed Page 2+ Black Snapshots (`ANIM-1`)**: Captured the actual scrolled WebView viewport offset so backward turns in **Curl**, **Slide**, **Cover**, **Shift**, and **Fade** show real Page 2+ text instead of a solid black box, using `ARGB_8888` snapshots on textured themes.
- **Distinct Slide, Cover, Shift & Fade (`ANIM-2`)**: Animated the incoming page alongside the outgoing snapshot so **Slide** pushes side-by-side, **Cover** slides the incoming card over a dimmed shrinking page (and reverses cleanly on backward turns), **Shift** runs depth parallax, and **Fade** cross-dissolves cleanly with less mid-frame ghosting.
- **Shaded Dark-Theme Page Curl (`ANIM-3`)**: Lifted near-black/OLED curl flaps to soft charcoal tones with subtle light seams and a faint mirrored slice of the outgoing page so curls read like real paper on `#000000` themes.
- **Smooth Paged Drag & Mode Toggle (`MODE-1`, `NEW-7`)**: Locked horizontal overflow in paged mode and allowed dragging even while the bottom toolbar is visible so drags always animate instead of panning raw CSS columns, and reset vertical scroll cleanly when toggling **Vertical ↔ Paged** at chapter start so headings never jump under the top bar.
- **Whitespace Cleanup & Large-Novel Consistency (`NEW-2`, `V219-9`, `NEW-4`)**: Preserved intentional spaces for queries like `"  "` → `" "` and `" ."` across Find & Replace and In-Book Search, removed dead search summary code, and bucketed proper-name consistency candidates by initial letter up to `1,200` total for long webnovels.

## What's New in v2.20.0
- **GPL-3.0-or-later License (`v2.20.0+`)**: Updated `LICENSE`, `NOTICE`, `README.md`, `THIRD_PARTY_LICENSES.md`, `DISCLAIMER.md`, and the in-app **About BookFlow** screen. Releases `v2.19.0` and earlier remain irrevocably under `Apache-2.0`.
- **Search, Replace & Import Fixes**: `<` / `>` stepping now works in both **This Chapter** and **Whole Book**, hits without HTML `id` attributes jump directly to the matching paragraph, snippets preserve guaranteed highlights safely near ellipses, Unicode combining marks are respected in whole-word checks, whitespace cleanup (`"  "` → `" "`, `" ."`) works across Find & Replace and Search, manual backspace clears stale results, large-book scans show progress and decode non-UTF-8 XML charsets, and import errors always close the archive handle.
- **Font Preview Parity & Performance Fixes**: Font-picker preview CSS now matches the reader engine, `ConsistencyAnalyzer` supports Unicode proper names, `PageTransitionCoordinator` removes two redundant full-frame draws per turn, `PerfRecorder` expands its ring buffer to `4096` samples with `captureMs` telemetry, and `runBenchmark()` awaits real transition completion instead of fixed delays.

## What's New in v2.19.0
- **Whole Word, Match Case & Chapter Scope**: Search either the **Whole Book** (up to 200 chapters with clear truncation notice) or just **This Chapter**, with Unicode-aware **Word** and **`Aa`** toggles and keyboard **Search** submission.
- **Highlighted Snippets, Stepping & Expanded Hits**: Every snippet highlights matched words directly in context, lets you step across matches with `<` / `>`, keeps the panel open while browsing until you close it, and expands multiple hits per chapter inline (auto-expanded in **This Chapter** mode).
- **Recent Searches & Dictionary Search Fix**: Reuse recent searches from the current session in one tap, and tapping **Search in Book** from the dictionary dialog now opens the search panel immediately with the term populated.

## What's New in v2.18.0
- **Live Before/After Previews & Hit Counts**: See exactly how each paragraph will change before applying, with per-paragraph `N×` badges and total hit counts across all selected paragraphs.
- **Keep Case & Safe Delete Mode**: Automatically match `UPPER`, `Title`, and `lower` casing when replacing terms, or toggle **Delete** to safely remove stray translator notes and repeated artifacts with a strikethrough preview.
- **Instant Batch Undo & Smarter Edit Sync**: Shows an inline **Undo** bar right after applying a book-wide change so you can revert the whole batch in one tap, and stays accurately in sync with paragraphs you have already edited.

## What's New in v2.17.0
- **Highlights & Notes Search + Filters**: Search across quotes, personal notes, and chapter titles right inside the Notes tab, and filter by **All**, **With Notes**, **Fill**, **Underline**, **Wavy**, **Strike**, or highlight color dots.
- **Copy & Export Notes (`.md`, `.txt`, `.html`)**: Copy filtered highlights, notes, and bookmarks as clean chapter-grouped Markdown, or save them to a file via Android's Storage Access Framework in Markdown, Plain Text, or styled HTML.
- **Quick Chapter Search (Contents Tab)**: Tap the new search icon in the Table of Contents drawer to jump straight to any chapter in long webnovels and multi-volume EPUBs.

## What's New in v2.16.0
- **Glossary Search & Filters**: Quickly search original or replacement terms and filter by **All**, **This Book**, **Global**, **Active**, or **Off** right inside the Term & Paragraph Edits drawer.
- **Batch Controls**: Toggle all rules for the current book on or off in one tap, or clean up disabled rules with a safe two-tap **Clear Off** confirmation.
- **Portable Glossary Import/Export (`.json`, `.csv`, `.tsv`)**: Export filtered or full glossary lists to share across books and devices, or import from JSON packs, BookFlow backup `.json` files, CSV, or TSV (including simple two-column lists) with **Skip duplicates** or **Update existing** conflict handling.
- **Safer Backup Restores**: Restoring a backup now avoids duplicate glossary rules and preserves your local **Not the same** consistency dismissals.

## What's New in v2.15.1
- **Nested Markdown Blockquotes**: Preserves `> ` prefixes in `.md` chapter exports even when EPUBs wrap quoted text inside `<blockquote><p>...</p></blockquote>`.
- **CI Compilation Fix**: Made `ChapterSharePreview` public so `ShareTextSheetDialog` compiles cleanly.

## What's New in v2.15.0
- **Ready-Made AI Prompt Presets**: Pick **Summarize**, **Retranslate**, **Fix Grammar**, **Explain**, **Glossary**, or write your own **Custom** prompt (remembered across sessions) when sending a selection or chapter to external AI apps.
- **Markdown (`.md`) & One-Tap Copy**: Share chapters as clean Markdown alongside `.txt` and `.html`, or tap **Copy + Prompt** to paste straight into any chat window. When attaching a file with a prompt, BookFlow also copies the prompt to your clipboard as a fallback.
- **Chapter Readiness Preview & Faster Sheet**: Displays exact word count, approximate tokens, file size, and active edit count before sending, loads installed share apps in the background so the sheet opens smoothly, and automatically cleans up old cached chapter files.

## What's New in v2.14.0
- **Much Cleaner Consistency Checks**: Focuses on genuine character/name typos by filtering out ordinary lowercase English words, related word forms (`Cultivating`/`Cultivation`, `Derivative`/`Derivation`), and valid Mandarin pinyin pairs (`Ling`/`Long`, `Zhang`/`Zheng`, `Qingyun`/`Qingyue`).
- **Likely vs. Possible Tiers**: Flags strong mismatches as **Likely** and tucks weaker or same-paragraph matches under a **Show Possible** toggle so the list stays quiet.
- **Preview, Swap, Dismiss & Undo**: Tapping **Fix** shows sample sentences for both spellings, replacement count, and a **Swap** button before applying. You can also mark pairs **Not the same** (remembered per book) or tap **Undo** immediately after any fix.

## What's New in v2.13.0
- **Warm Amber Progressive Follow-Along**: Replaces the blue sidebar box with a tight amber/gold inline text highlight—bright golden-amber sweeps progressively across the spoken words with crisp contrast ink while the rest of the active paragraph glows in soft translucent amber.
- **Focus Dimming**: Gently dims surrounding paragraphs while Read Aloud is speaking (and preserves your spot when paused) so your eyes stay locked on the active text.
- **Centered Auto-Scroll & Exact Line Ruler Tracking**: Smoothly glides the active spoken line to ~42% of the screen height in vertical scroll mode and tracks the exact wrapped line with the Reading Ruler.

## What's New in v2.12.0
- **Working Top-Left & Top-Right Corner Taps**: Tapping the top status/cutout strip now triggers your configured Top-Left and Top-Right 9-grid actions when menus are hidden. Gesture settings now clearly label the separate bottom mini status bar corner toggles.
- **Live Read Aloud Paragraph & Word Highlighting**: Highlights the paragraph being spoken and the current word in real time (via Android's on-device `onRangeStart`), keeping your spot highlighted when paused and clearing cleanly when stopped.
- **Auto-Scroll, Auto-Page & Reading Ruler Sync**: Read Aloud automatically scrolls or turns pages to keep the active spoken line in view, pauses timer-based Auto-Scroll while speaking so the two don't fight, and glides the Reading Ruler smoothly along with the active spoken line.

## What's New in v2.11.0
- **Starts Where You Are (`TTS-6`)**: Read Aloud now begins at the visible page's anchored paragraph (matching element ID, structural path, quote snippet, or page progress) instead of always restarting at paragraph 1.
- **Unicode Bionic Reading (`TYP-2`)**: Bionic Reading and Highlight First Word now support non-Latin scripts (Cyrillic, Greek, Arabic, Devanagari, Vietnamese, and accented Latin-Extended) without breaking combining accents.
- **Cleaner Page Breaks (`TYP-3`)**: Keeps headings attached to the text that follows (`break-after: avoid`) and prevents lonely single-line widows and orphans (`orphans: 2; widows: 2`) in paged mode.

## What's New in v2.10.1
- **CI Compilation Fix**: Updated `OfflineTtsQueue.extractChapterForSpeech` to read `editedDoc.source.language` from `EditedBookDocument`.

## What's New in v2.10.0
- **Skips Empty Chapters (`TTS-7`)**: Read Aloud now advances automatically past cover, title, or illustration-only chapters instead of stopping playback.
- **Independent Chapter Tracking (`TTS-8`)**: Browsing ahead or back while listening no longer hijacks auto-advance or yanks you off the page you're looking at.
- **Book-Language Offline Voices (`TTS-9`)**: Picks an installed offline voice matching the chapter's `xml:lang` (or the book's OPF language) before falling back to your device language.
- **Saved Speed & Pitch (`TTS-10`)**: Remembers your Read Aloud rate (`0.5x–2.0x`) and pitch (`0.7x–1.5x`) across restarts without re-applying WebView reading styles.

## What's New in v2.9.0
- **Consistent Shared Chapter Text**: Sharing a chapter as `.txt` now runs through `:core:book` (`BookPipeline.run(...).formatPlainText(chapterTitle)`), matching Read Aloud, Search, Lookup, and Book Tools while avoiding duplicate chapter title headers.
- **Updated Architecture & Tech Stack Docs**: Adds `:core:book` (`jsoup 1.24.1`) to `ARCHITECTURE.md` and `TECH_STACK.md`, syncs exact file counts (`93` Kotlin files, `11` Gradle `.kts` files), and documents the `80 KiB` runtime hard cap.

## What's New in v2.8.0
- **Edited-Book Consistency Checker**: Scans chapters through `:core:book` (`BookPipeline`), so terms already fixed by glossary rules stop showing up as inconsistent spelling variants.
- **Exact-Path Book-Wide Find & Replace**: Preserves every match's exact paragraph path (`p[0]`, `div[2]/p[0]`) instead of falling back to `"root"`, and merges existing paragraph edits by exact path first so identical short lines like `"Yes."` never overwrite each other.
- **Pre-Term-Rule Source Matching**: Bulk replace matches against each block's pre-glossary text so committed edits stay aligned with both live reading and EPUB export.

## What's New in v2.7.0
- **Edited-Book Search**: In-book search now runs through `:core:book` (`BookPipeline` + `BookSearchEngine`), finding paragraph edits and glossary replacements while skipping `<head>`, `<style>`, and `<script>` tags, joining inline formatting cleanly, decoding HTML entities, and jumping directly to matching block IDs when available.
- **Off-Main-Thread Lookup Counts**: Dictionary lookup now counts matching occurrences in the edited chapter asynchronously on an I/O thread instead of stripping tags with regex on the UI thread.
- **Removed Dead Regex Strippers**: Eliminated `TAG_STRIPPER_REGEX` and `WS_COLLAPSE_REGEX` from `ReaderSessionController.kt`.

## What's New in v2.6.0
- **Read Aloud Speaks Your Edits**: Offline TTS now runs through `:core:book` / `BookPipeline`, reading paragraph edits and glossary term replacements aloud to match what you see on screen.
- **Cleaner Speech Output**: Joins inline formatting (`<em>`, `<strong>`) without splitting words, strips ruby annotations (`<rt>`, `<rp>`) and footnote reference markers, skips footnote containers, and decodes full HTML5 entities.
- **Accurate Edit Matching**: Adds two-pass D-1 single-consume matching in `BookPipeline` so an earlier short line like `"Yes."` cannot steal an edit belonging to a later paragraph.

## What's New in v2.5.1
- **Download Section & CI Sync (`DOC-1`)**: Syncs README's Download & Upgrade section (previously stuck on `v2.0.27`) and extends CI's version-sync check to cover the latest release label, APK filenames, and `versionCode`.
- **Bounded TXT/FB2 Reads (`BUG-9`)**: Adds a `50 MB` streaming size cap to `PlainTextAndFb2ToEpubConverter` so oversized `.txt`/`.fb2` files fail cleanly instead of loading whole files into memory.
- **Confirmed Existing Protections**: Re-verified `N-6` safe export cleanup, opaque selection menu (`POPUP`), and cache-first chapter loading (`SPEED`).

## What's New in v2.5.0
- **New `:core:book` Module (Phase 9.1)**: Pure-Kotlin document parser backed by `org.jsoup:jsoup:1.24.1` with exact source-offset tracking (`SourceSpan`), tolerant recovery for messy/unclosed HTML, and strict XML mode.
- **Canonical Document Model & Pipeline**: Adds `BookDocument`, `BlockNode`, deterministic `blockId`s, and `BookPipeline` (`Original -> Source override -> Paragraph edits -> Term rules -> Edited document`) without changing existing reading or export flows yet.
- **Clean Speech-Ready Text**: Extracts unbroken words across inline tags (`<em>`, `<strong>`), omits ruby annotations (`<rt>`/`<rp>`), omits semantic footnote markers, and skips nested footnote containers.
- **Typography Survives Chapter Changes**: Stops auto-overwriting user font size, weight, and condense with detected book CSS on chapter switch while keeping **Reset to EPUB** working.
- **Quoted Silence Indented**: Lines like `“…”` and `“?!”` now indent like dialogue while separators (`* * *`, `◇`, `———`) and centered lines stay unindented.
- **Left-Side Contents Panel**: Opens from the left with right-side rounded corners, cutout-safe insets, slide-in and swipe-left dismiss, `420 dp` max width, cleaner header and tabs, `>= 48 dp` chapter rows, and no forced Android system bars over the panel.

## What's New in v2.4.2
- **EPUBCheck 5.3 Fixture Compliance**: Added the required `dcterms:modified` metadata element to all three bundled corpus EPUBs and declared `properties="svg"` on `ch1.xhtml` in `01-literary-latin-ext.epub`.

## What's New in v2.4.1
- **Android Lint CI Fix**: Suppresses the AndroidX `RestrictedApi` false-positive on `PrototypeActivity.dispatchKeyEvent` (volume-key page turns) and prints full lint reports to stdout in CI.

## What's New in v2.4.0
- **Fully Opaque Reader Popups**: Selection menu, edge HUD toast, auto-scroll pill, and Read Aloud pill now render on solid `palette.surface` with no bleed-through.
- **Faster Cached Chapter Loads**: Checks the in-memory `stageACache` **before** reading and decompressing chapter bytes from the EPUB file.
- **Stricter Android CI**: Adds `bun run lint` (TypeScript typecheck) and `lintDebug` (Android lint), and fails CI when EPUBCheck reports validation errors on bundled EPUBs.
- **Synced Tech Stack Docs**: Updates `TECH_STACK.md` file counts and version references to match the repository.

---

## Earlier Release: v2.3.0

**BookFlow v2.3.0** (`versionCode 20300`, package `app.bookflow.reader`) ships **Phase 7.8**: preflight free-space checks before every import and export, reliable open-panel preservation after Android kills the app in the background, and the existing vertical-mode resume fix (`BUG-13`) and resume breadcrumb log (`BUG-12`), succeeding `v2.2.0` (**`BookFlow-v2.3.0-universal.apk`**).

---

## What's New in v2.3.0
- **Free-Space Preflight Checks (`REL-2`)**: Checks available storage before importing EPUB/TXT/FB2 books, fonts, or textures, and before exporting EPUBs, image ZIPs, or backups. Low storage shows a clear message with required vs. available MB and leaves existing files untouched. Backups keep a smaller `2 MB` buffer so you can rescue your library even when storage is tight.
- **Process-Death Panel Restore (`REL-1`)**: Preserves saved reader options, contents/bookmarks drawer, glossary drawer, and last search query when Android restarts the app after reclaiming memory in the background.
- **Already Included (`BUG-13`, `BUG-12`)**: Vertical-mode async remeasures preserve the visible text anchor instead of jumping to `currentPage * viewportHeight`, and resume breadcrumbs log chapter/page restoration cleanly.

---

## Earlier Release: v2.2.0

**BookFlow v2.2.0** (`versionCode 20200`, package `app.bookflow.reader`) ships **Phase 7.7**: centered single-column reading width on wide screens, automatic two-column spreads on tablets and foldables (`≥ 660px`), an adaptive bookshelf grid, and a width-capped **Reader Options** panel, succeeding `v2.1.0` (**`BookFlow-v2.2.0-universal.apk`**).

---

## What's New in v2.2.0
- **Centered Single-Column Line Width (`L-1`)**: Caps single-column text at `720px` and centers it on tablets and foldables across both Vertical Scroll and Paged modes.
- **Automatic Two-Column Spread (`L-2`)**: Enables two-column mode by default on wide screens (`≥ 660px`) in paged mode whenever each column stays at least `280px` wide; narrower screens and large margins stay comfortably single-column.
- **Adaptive Library Grid (`L-3`)**: Uses `GridCells.Adaptive(minSize = 152.dp)` so tablets and foldables automatically scale to more columns, with series headers spanning the full width.
- **Width-Capped Reader Options (`L-4`)**: Caps **Reader Options** at `600.dp` centered on wide displays while staying full-width on phones.

---

## Earlier Release: v2.1.0

**BookFlow v2.1.0** (`versionCode 20100`, package `app.bookflow.reader`) adopts `v2.x.y` versioning and ships **Phase 7.6**: smarter backup restoration using `lastReadAtMs`, clean **Keep the book's layout** switch semantics, truncate-safe export writes, inline-wrapper-safe footnote popups, and a reader-only **Keep Screen On** toggle, succeeding `v2.0.27` (**`BookFlow-v2.1.0-universal.apk`**).

---

## What's New in v2.1.0
- **Backup Last-Read Preservation (`N-3`)**: Exports `lastReadAtMs` per book and keeps the newer reading position when restoring an older or legacy v2 backup.
- **Keep the Book's Layout Switch (`F-9`)**: Adjusting font size, scale, weight, spacing, alignment, italic, underline, or hyphenation no longer turns off **Keep the book's layout** — only that switch changes it.
- **Truncate-Safe Exports (`N-1`, `N-6`)**: Opens SAF/MediaStore exports with `"wt"` mode and deletes partial files only after writing has started.
- **Footnote Popup Wrapper Fix (`F-7`)**: Ignores inline wrappers like `<sup class="footnote-ref">` when checking whether a link sits inside a footnote container.
- **Keep Screen On (`AWAKE`)**: Added a **Keep Screen On** switch under **Focus → Brightness & Reading Ruler**, active only while reading a book.

---

## Earlier Release: v2.0.27

**BookFlow v2.0.27** (`versionCode 20027`, package `app.bookflow.reader`) introduces a plain-English two-screen **Fonts in this book** redesign, preserves inline tags and named HTML entities during editing and export, upgrades backups to **v3** (including shelves/tags, per-book profiles, and waiting progress), hardens atomic saves and stream bounds, and polishes the error dialog and text selection menu, succeeding `v2.0.26` (**`BookFlow-v2.0.27-universal.apk`**).

> **Upgrading from v1.6.0 or v2.0.x:** Install **`BookFlow-v2.0.27-universal.apk`** directly over your existing BookFlow installation—do **not** uninstall first. It preserves the `app.bookflow.reader` package ID, higher monotonic `versionCode` (`20027`), and the same permanent release signing certificate.

---

## What's New in v2.0.27

### Redesigned Font Picker (`Fonts in this book`)
- **Two Simple Screens**: **Fonts in this book** defaults `Keep the book's layout` to On and presents plain-English cards for `Story text`, `Chapter titles`, and `Chapter numbers` with real book-sample previews (no CSS selectors or `.calibre` labels), collapsible `Other text`, and `Use all original fonts`.
- **Dedicated Picker Sub-Screen**: Toggle **Original / New font** in a larger preview box, pick from curated plain-English descriptions, or expand **More fonts and import**.
- **Preview Escaping & Role Detection**: Fixed double-quoted `font-family` escaping in `FontPreviewWebViewFactory`, added paragraph-coverage detection for Story text, and added chapter-title sample fallbacks.

### Editing Accuracy & Data Safety
- **Inline Markup Preservation**: Paragraph edits now patch only changed text spans in both exported EPUBs and the live reader, keeping italics, bold, footnotes, images, and untouched entities intact.
- **Named HTML Entities**: Added ~170+ HTML named entities (such as `&eacute;`) so term rules match accented text accurately.
- **Backup v3 & Waiting Progress**: Preserves `category`, `series`, `tags`, `fileSha256`, and per-book profiles (`bookProfiles`). Unmatched entries wait safely until those books are imported later, restoring progress automatically.
- **Atomic Saves & Ordering**: Switched repository and profile saves to `fd.sync()` + `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)` without deleting targets first, serialized onto a FIFO `ioWrite` dispatcher.
- **Vertical Scroll Position Stability (`BUG-13`)**: Fixed vertical mode jumping downward after switching apps or returning from a killed WebView renderer by keeping the visible text anchor through font loads, image loads, image transforms, and viewport height changes instead of scrolling to `currentPage * viewportHeight`. Paged mode is unchanged.
- **Stream Caps & UI Polish**: Bounded ZIP reads in `EpubEditingMoatEngine` and user-selected book/backup/texture imports; added plain-English summaries, expandable details, and **Copy details** to `ErrorDetailDialog`; split the text selection menu into two rows so **Edit Para** is never clipped.

---

## Earlier Release: v2.0.26

**BookFlow v2.0.26** (`versionCode 20026`, package `app.bookflow.reader`) rolls up **Phases 2–6** alongside major reader fixes: **Offline Read Aloud (TTS)**, **Per-Book Typography Profiles**, **TXT & FB2 → EPUB 3.3 offline import** (with WebP image optimization), the **Phase 3 Editing Moat**, **Android 16 (`targetSdk = 36`) + predictive back**, a **Drop-Cap overhaul**, **bottom-only centered status bar**, **prose-only indentation**, and **code-audit bug fixes**, succeeding `v2.0.25` (**`BookFlow-v2.0.26-universal.apk`**).

## What's New in v2.0.26

### Reader Fixes & Polish
- **Drop-Cap Overhaul**: Works across both CSS `::first-letter` rules (including `@media` blocks) and inline span-based drop caps (`.dropcap`, `.drop-cap`, `.lettrine`, `.initial`, floated/oversized opening letters). Fixes awkward horizontal gaps in **Clamp** mode, resets font/baseline/spacing cleanly in **Off** mode, scopes rules so `<p class="dropcap">` paragraphs are never scaled, and stops first-line indentation from shifting drop-cap paragraphs.
- **Bottom-Only Status Bar**: Removed Top Edge placement to avoid camera-cutout overlap; the centered mini status bar now lives cleanly along the bottom edge with a simplified Sizing tab.
- **Prose-Only First-Line Indentation**: Indents body paragraphs only — ornaments/glyphs, scene separators, centered/right-aligned lines, headings, captions, blockquotes, and footnotes stay unindented.
- **Code Audit Fixes**: Fixed stale TTS `onDone`/`onError` callbacks after `QUEUE_FLUSH` (prevents skipped paragraphs on Next/Prev/Speed/Pitch), allowed retrying TTS after installing an offline voice, kept global non-typography settings persisting while a per-book profile is active (isolated persist `Job`), scoped Condense counter-scale drop-cap selectors to inline elements, and hardened bitmap recycling in `OfflineImageWebpEncoder`.

### Major New Features (Phases 2–6)
- **Offline Read Aloud (TTS)**: Zero-permission in-process Android `TextToSpeech` restricted strictly to local offline voices — play/pause/stop, prev/next paragraph, chapter auto-advance, rate (`0.5x–2.0x`), pitch (`0.7x–1.5x`), sleep timer (`15/30/45/60 min` / `End of chapter`), audio focus, and headphone-disconnect pause.
- **Per-Book Typography Profiles**: Customize font, size, weight, spacing, margins, condense, drop caps, hanging punctuation, ligatures, and pagination mode per book (`fileSha256`) with atomic `.bak`-backed persistence.
- **TXT & FB2 → EPUB 3.3 Import**: Offline conversion of `.txt`/`.text`/`.fb2` into valid EPUB 3.3 archives, including FB2 `<binary>` image extraction and WebP optimization (`> 1600 px` / `> 128 KB`).
- **Editing Moat (Phase 3)**: Consistency Checker (near-duplicate proper names), pre-export Change Report, Provenance on tap for edited text, Book-Wide Find & Replace, Book Health Report, and offline Spell Check inside `ParagraphEditorDialog`.
- **Reading Controls & Typography (Phase 2)**: Volume-key page turns, pinch-to-zoom font size, page-turn haptics, image long-press actions (`Save`, `Copy Caption`, `Gallery`), offline Translate intent handoff, Hanging Punctuation, Word Spacing, Drop Caps, and decoupled Ligatures.
- **Platform, Security & CI Gates (Phases 4–6)**: `targetSdk = 36` with predictive back, ART Baseline Profile, replayable action log, fuzz/recovery/contract test suites, schema-first 3-way bridge contract, EPUBCheck 5.3 validation, and zero-permission CI security gate.

---

## Earlier Highlights (v2.0.10 – v2.0.25)

### v2.0.25 — Phase 1 Interface, Regression Fixes & SAF Safety
- **Six-Tab Settings Regroup**: Organized options into `Visual`, `Themes`, `Status`, `Focus`, `Gestures`, and `Misc`, with a sticky Status Bar Preview and a single canonical `Font Weight` control (`400`/`500`/`700` presets).
- **Library & Drawer Upgrade**: Added sorting (`Recent`, `Title`, `Author`, `Progress`, `Series`), `Group by Series`, multi-select batch export & removal, storage summary, Quick Help, accessibility labels, and `BuildConfig.VERSION_NAME` in About.
- **SAF & MediaStore Write Safety (`V-2`)**: Wrapped all four SAF export streams with `writeSafOutputStream` to delete partial files on failure and cleaned up stranded `IS_PENDING = 1` MediaStore rows.

## Earlier Highlights (v2.0.10 – v2.0.24)

### v2.0.24 — Condense (Glyph Width Scale) & Runtime Cleanup
- **Condense Control (`G-6`)**: Added a `Condense` stepper/slider (`75%–125%`, step `5%`, default `100%`) directly below **Letter Spacing** in Visual settings. Because 9 of the 11 bundled font families lack a `wdth` variable axis and Chromium does not synthesize horizontal condensation for static fonts, Condense uses a universal two-step CSS transform: widening the layout box by `1 / scale` and visually compressing with `transform: scaleX(scale)` (`transform-origin: left top`).
- **Media, Drop Caps & Exact Pagination**: Counter-scales images, SVGs, media, drop caps, and decorative ornaments with clamped `max-width` so nothing squashes or clips, scales `column-width`, `column-gap`, and horizontal margins by `1 / scale` in paged multi-column mode, and adjusts `measureAndReportLayout` (`scrollWidth * scale`) so page counts remain exact.
- **Anchor Preservation & Live Preview**: Wired `condensePercent` into `AppReaderPrefs`, `hasWebViewStyleChangeFrom` (keeping readers on the same sentence when condensing), `BundledFontCatalog.buildApplyStylePayload`, and `FontPreviewWebViewFactory`.
- **Dead Code Removal (`V-1`)**: Deleted the unused `ControlledLayoutKeyInput` type, `buildControlledLayoutSignature` helper, and its stale test from `runtime-js`, replacing it with unit tests for `computeCondenseLayoutSpec` and `computeScaledColumnScrollWidth`.

### v2.0.23 — Retire Controlled Layout Engine & v2.0.22 Benchmarks
- **Retired `PROTO_B_CONTROLLED_LAYOUT`**: Removed the enum value, Kotlin transition branches, benchmark/UI option, TypeScript runtime CSS/slicing/line-box collector/transition path, and rebuilt `reader_runtime.js` (`63,427` bytes).
- **Silent Prefs Migration**: Added `PaginationMode.fromWireName(...)` mapping `"PROTO_B_CONTROLLED_LAYOUT"` to `PROTO_A_NATIVE_SCROLL` across `AppReaderPrefs.fromJson` and `ReaderWebViewOwner`, with unit-test coverage and runtime fallback.
- **Configuration-Cache-Safe Signing Guard**: Replaced the script-capturing `doFirst` closure in `android/app/build.gradle.kts` with `VerifyReleaseSigningTask` wired via `dependsOn` (`doNotTrackState`), fixing the CI configuration-cache failure.
- **Committed `v2.0.22` Benchmarks**: Added `docs/testing/BENCHMARKS_v2.0.22.md` recording all seven Xiaomi M2103K19I runs and confirming `v2.0.22` reduced `PROTO_A_NATIVE_SCROLL` COVER P99 by `32.6 ms` and Turn P99 by `42.2 ms`.

### v2.0.22 — Transition Frame-Loop Optimization & Real Batch 6 Gaps
- **Zero-Allocation Transition Draw Loop (`PageTransitionCoordinator.kt`)**: Removed `LAYER_TYPE_HARDWARE` from the full-screen `TransitionOverlayView` (avoiding redundant offscreen GPU FBO copies on every invalidated frame), replaced per-frame `LinearGradient` allocations in `SLIDE`, `COVER`, and `CURL` with reusable unit-width shaders transformed via `Matrix`, and switched the second snapshot slot to lazy allocation only when slot 0 is actively in use.
- **Gradle Configuration Cache (`C-1`)**: Enabled `org.gradle.configuration-cache=true` and `android.nonFinalResIds=true` in `android/gradle.properties`, converted `BOOKFLOW_VERSION_*` and signing lookups to `providers.environmentVariable(...)`, and moved the release signing check out of `gradle.taskGraph.whenReady` into `tasks.configureEach { doFirst { ... } }`.
- **Edge-to-Edge IME Insets (`Y-4`)**: Applied `Modifier.imePadding()` around `BookFlowAppRoot()` in `PrototypeActivity.kt` so text inputs stay above the soft keyboard under `setDecorFitsSystemWindows(window, false)`.
- **Responsive WebP Site Screenshots (`S-1`)**: Generated responsive WebP assets in `public/screenshots/webp/` (`811.7 KB` total across all widths vs `2,132.7 KB` originals), wired `srcSet`/`sizes`, explicit `width`/`height`, and `decoding="async"` in `ScreenshotGallery.tsx` with PNG/JPG fallback.
- **Bundled Font Pruning (`R-3`)**: Removed `noto-sans-latin-ext` (normal/italic) and `opendyslexic` (400/700 italic), saving **585,684 bytes (~572 KB)** while keeping all 11 families and all serif `latin-ext` subsets intact.
- **Committed `v2.0.21` Benchmarks**: Added `docs/testing/BENCHMARKS_v2.0.21.md` capturing all six Xiaomi M2103K19I runs (`CURL` and `COVER` across `PROTO_A_NATIVE_SCROLL`, `PROTO_A_JS_SCROLL`, and `PROTO_B_CONTROLLED_LAYOUT`) plus engine recommendations.

---

## Earlier Highlights (v2.0.10 – v2.0.21)

### v2.0.21 — Batch 6 Under-the-Hood Hardening
- **Single-Pass Chapter Sanitizer Pre-Scan (`E-3`)**: Replaced repeated full-document `contains(..., ignoreCase = true)` and precheck scans in `XhtmlPreparedDocument.sanitizeStageA` with one linear-time character scan and skipped the redundant `<head/>` regex when no `/>` token exists. Sanitization output, CSP, and WebView security rules are unchanged.
- **Cached Config & Asset Lookups (`C-1` runtime)**: Cached `config_screenBrightnessSettingMaximum` (`ReaderActivityHelpers.kt`), parsed `licenses/fonts/font-manifest.json`, bundled OFL license texts, and the default `@font-face` CSS string (`BundledFontCatalog.kt` / `ReaderStyleEngine`).
- **Dual Page-Turn Snapshot Surfaces (`E-1`)**: Replaced the single reusable bitmap in `PageTransitionCoordinator` with a pre-allocated 2-slot bitmap pool and a single reusable `Canvas`, avoiding mid-transition allocations and preventing overlapping drag/hold/animation snapshots from overwriting one another.
- **Keyboard & IME Handling (`Y-4` manifest & keys)**: Added `android:windowSoftInputMode="adjustResize"` and `keyboard` configChange handling on `PrototypeActivity`. Updated `ReaderContainer.dispatchKeyEvent` (via pure helper `InputPriorityEngine.shouldInterceptHardwareKey`) to pass keys through when overlays/dialogs are open or `Ctrl`/`Alt`/`Meta` modifiers are held, while still consuming matched `ACTION_UP` events.

### v2.0.20 — Font Panel Polish & Numeric First-Line Indent
- **Roles Above the Catalogue (`U-1`)**: Placed **Book Font Roles** directly below the live font preview and above the eleven-font catalogue so per-role controls lead the panel.
- **Clearer Action Labels (`U-2`)**: Renamed the three role actions to **Book's font**, **Use body font**, and **Change…** so each row reads as a plain sentence.
- **Instant Action Previews (`U-3`)**: Computed each role card's preview font family directly from the pending action (with a reliable body-font fallback) so all three actions update the preview immediately.
- **Decorative Glyph Protection (`U-4`)**: Labeled ornament/chapter-end/asterism families **Decorative**, grouped them at the end of the role list, and excluded them from body mapping both in the UI and in `buildFontRoleOverridesJson`.
- **Numeric First-Line Indent (`D-5`)**: Replaced the boolean toggle with **0 / 1 / 2 / 3 em** chips (`0` = off) backed by `indentFirstLineEm` across Kotlin, migration, and the reader runtime, migrating legacy `true` to **`1.5 em`** and `false` to **`0`**.

### v2.0.19 — Per-Role Font Mapping & Preview Fixes
- **Offline Font Preview Virtual Origin (`D-2`)**: Served preview HTML and font-face CSS stylesheets (`/_app/preview/...`, `/_app/preview-bundled-fonts.css`, `/_app/preview-custom-fonts.css`, `/_app/preview-pub-fonts.css`) directly via `shouldInterceptRequest` with an HTTP `Content-Security-Policy` header and `/favicon.ico` `204` response, replacing `loadDataWithBaseURL` so bundled WOFF2, imported custom fonts, and publisher fonts render cleanly without broken-resource placeholders or `data:` URL size limits. Switched preview CSS `font-display` to `swap` so sample text paints immediately.
- **Role Precedence, Heading Protection & Labels (`D-4`)**: Kept publisher fonts on `h1`–`h6` when **"Use the book's styles"** is enabled, emitted `fontRoleOverrideCss` after prose and heading rules, partitioned body roles first with selectors claimed by specific roles removed, fixed `scopeRoleSelector` for qualified `html.<class>` / `body.<class>` selectors, and tightened `inferRoleLabel` so `body.titlepage` is not mislabeled as `Headings` and ornament/chapter-end selectors label as `Ornament`.
- **Consistent Scrollbar Gutter (`D-3`)**: Added `scrollbar-width: none`, `scrollbar-gutter: stable`, and hidden WebKit scrollbars in Vertical Scroll mode so toggling between Vertical Scroll and Horizontal Paged keeps the exact same horizontal content width.
- **Release Versioning (`D-1`)**: Incremented app version to **`2.0.19`** (`versionCode 20019`).

### v2.0.18 — Ordered Gallery, Non-Destructive Font Overrides & Polish
- **Position-Based Image Gallery (`G-1`)**: Lazily scans spine XHTML on first gallery open (zero cost on book open), caches reading-order positions with TOC chapter labels (falling back to `Section N`), puts unreferenced archive images in a trailing **"Not in the text"** group, and adds **"Go to chapter"** actions across both the drawer grid and lightbox.
- **Font Selection Preserves Book Styles (`G-2`)**: Selecting a bundled or imported font no longer disables publisher stylesheets; a targeted prose-only rule (`p, li, dd, blockquote`) overrides the reading face while headings, dividers, captions, and images keep the book's design. **"Use the book's styles"** remains an explicit toggle.
- **Stronger Typography Overrides (`G-5`)**: Auto-hyphenation applies `!important` on prose while excluding `pre`, `code`, `.mono`, `.bx-terminal`, `.pl-mono`, and `.chatlog`. Alignment tags only prose matching `body`'s default alignment (`data-bf-align-body="1"`), so centered titles and right-aligned blocks stay untouched.
- **Font Import Hardening & Library Manager (`G-4`)**: Launches the document picker with font MIME filters, validates extensions (`.ttf`, `.otf`, `.woff`, `.woff2`), enforces a **30 MB cap before reading bytes** alongside magic-byte verification, and adds a library-level **Fonts** entry to inspect, import, and delete custom fonts.
- **Diagnostics & UI Fixes (`N-9`, `V-3`, `N-7`)**: Splits `REASON_LOW_MEMORY` out of crash reports (`lowmem-`), passes the real display refresh rate into report headers, gates the **Developer Benchmark HUD** behind `BuildConfig.DEBUG`, displays `BuildConfig.VERSION_NAME` and readable theme preset labels in the library drawer, and commits the Xiaomi M2103K19I transition benchmark tables (`docs/testing/BENCHMARKS_v2.0.17.md`).

---

## Earlier Highlights (v2.0.10 – v2.0.17)

### v2.0.17 — Diagnostics Harness & Retained Crash Reports (Batch 4)
- **Shared Report Writer & Breadcrumbs (`core:common`)**: Added pure-Kotlin `DiagnosticBreadcrumbs` (30-entry ring buffer of non-sensitive action tags) and `DiagnosticReportWriter` producing schema-versioned JSON + Markdown reports for both diagnostics runs and crash reports. Retained reports are written atomically (last 5 kept per kind) and **never deleted on read**.
- **Earlier Crash Capture & Process Exits (`8.7`)**: Added `BookFlowApplication` (registered in `AndroidManifest.xml`) to install the uncaught exception handler before any activity runs, capture API 30+ `ApplicationExitInfo` records, and attach WebView package version, free RAM, thermal status, and recent breadcrumbs. Startup crash notices no longer delete `last_crash.txt`.
- **Self-Check & Guarded Benchmark Harness (`8.1`–`8.4`)**: Added `DiagnosticsHarness` with read-only self-checks (`backup_recovery`, `sanitized_output`, `anchor_round_trip`, `export_validity`, `page_count_stability`) and a guarded suite with warm-up pass, per-scenario timeouts, abort-on-touch flag, and `J-2` theme-toggle cache assertion.

### v2.0.16 — Streaming Archive Reads & State Holders
- **Streaming Archive Reads (`P-2`)**: Added zip-bomb-guarded `EpubArchiveSession.openEntryStream(...)` with idempotent lease release, wired directly into `WebResourceResponse` and two-pass `BitmapFactory.decodeStream` thumbnails.
- **Root State Holders (`A-1` step 1)**: Moved all 63 root Compose state values, `ReaderUiRefs`, and draft data classes into `@Stable` `LibraryState`, `SettingsDraft`, and `ReaderUiState` in `ReaderStateHolders.kt`.

### v2.0.15 — Stage A/B Caching, Layout Keys, Stream Leases & Edit Parity
- **Timing Marks (`E-2`)**: Added chapter prepare (`totalMs`, `sanitizeMs`, `injectMs`, `cacheHit`) and `layoutCacheHit` instrumentation to `PerfRecorder` before enabling caching.
- **Stage A / Stage B Chapter Preparation Cache (`Z-5`)**: Split `XhtmlPreparedDocument` into cache-safe Stage A sanitization (no `sessionId`, `nonce`, base URL, or style inputs) and per-load Stage B envelope injection. `ReaderWebViewOwner` caches at most 4 Stage A entries keyed by archive SHA-256, safe path, and language, cleared on book switch, memory trim, and destroy. Every chapter load still receives a fresh `sessionId`, CSP `nonce`, and base href.
- **Layout-Only Controlled-Pagination Key (`J-2`)**: Cached `PROTO_B_CONTROLLED_LAYOUT` page breaks under a layout-only signature key excluding color/theme/shadow/smoothing inputs so visual-only changes skip re-walking `getClientRects()`.
- **Ref-Counted Archive Leases (`P-2` machinery)**: Added atomic `retain()` / `release()` / `useRetained()` lease tracking to `EpubArchiveSession` (streaming completed in `v2.0.16`).
- **Shared Single-Consume Paragraph Edit Spec (`D-1`)**: Updated both `EpubTermExportEngine` and runtime `findMatchingParagraphEdit` to follow one tested precedence spec (`elementPath` -> `occurrenceIndex` -> first unconsumed normalized text match), consuming each edit at most once so duplicate paragraphs in the same chapter are never clobbered.

### v2.0.14 — Margin-Scale Anchor Preservation & No-Op Skip
- **Preserves Reading Position Across Reflows**: Captures the reading anchor before layout-changing style updates (including `Scale Margins with Font Scale` and renderer-crash recovery) and replays it with top alignment instead of vertical centering—eliminating the upward ratchet toward the chapter heading in Vertical Scroll mode and keeping paged modes anchored on the same text.
- **Skips No-Op Re-Applies**: `hasWebViewStyleChangeFrom` now compares effective scaled margin pixels via a shared `scaleMarginPx` helper in `:core:model`. Toggling `Scale Margins with Font Scale` at `100%` scale or when rounded margins are unchanged now persists without bumping `styleVersion` or re-measuring the WebView.
- **Regression Tests**: Added unit tests for `scaleMarginPx` / no-op style diffing in `LibrarySafetyChainTest` and repeated margin-scale toggle anchor preservation on page 7 of a 19-page chapter in `paginationMath.test.ts`.

---

### v2.0.13 — Safety-Chain Tests, Sanitizer & Performance Hygiene
- **Safety-Chain & Sanitizer Unit Tests (`N-3`, `N-5`)**: Added `LibrarySafetyChainTest` covering `.bak` generation, `.corrupt-<ts>` quarantine, fallback recovery, and missing-primary recovery, plus an adversarial table-driven sanitizer test covering quoted `>`, unclosed tags, comments, CDATA, `<pre>`/`<code>` samples, real `<script>` inside `<pre>`, processing instructions, and OPF `lang` validation.
- **Faster Sanitizer Pre-Check & Zero-Regex Lookup Count (`N-6`, `A-3`)**: Updated `hasInlineEventCandidate` to require `=` after the attribute name so ordinary English words (`one`, `only`, `once`) skip the tag scanner, and replaced the last dynamic `Regex` in `PrototypeActivity` with a zero-allocation `indexOf(..., ignoreCase = true)` loop.
- **Backwards-Compatible Margin Scaling Toggle (`N-2`)**: Added `scaleMarginsWithFont` (defaults `true` for fresh installs, `false` when absent in migrated prefs so existing readers' margins don't shift unexpectedly) with a toggle right under Font Scale in Visual settings.
- **Stable List Keys & Hoisted Grid Chunking (`A-4`)**: Added stable keys to TOC, spine, search results, font sizes, and image grids, and hoisted `chunked(2)` into `remember(...)`.
- **Showcase Meta & Config Cleanup (`S-7`, `S-8`)**: Added `og:image` and `twitter:image` to `index.html`, and removed the unused `@` path alias from both `vite.config.ts` and `tsconfig.json`.

---

### v2.0.12 — Reader UX & EPUB Conformance
- **True Page-Scale Font Scaling**: `fontScale` now scales page margins proportionally (clamped `0..120px`) when `fontScale != 1.0`, so adjusting Font Scale feels like a true page scale rather than shrinking glyphs inside fixed margins.
- **EPUB Spine `linear` & `page-progression-direction`**: Parses `itemref linear="no"` (default `true`) onto `SpineItem` and `<spine page-progression-direction="rtl|ltr">` (default `"ltr"`) onto `BookManifest` as additive metadata foundation without breaking existing chapter indices or saved anchors.

### v2.0.11 — Speed, Caching & Correctness
- **No Re-Hashing on Every Book Open**: Persists `fileSha256` on `LocalBookRecord` at import and reuses it in `EpubStreamingParser.openSession(...)` instead of streaming whole EPUB files on every open.
- **Crash-Safe Position Recovery**: Captures and restores `lastAnchor` when the Android WebView renderer crashes and recovers, instead of jumping back to the top of the chapter.
- **Working Hyphenation Language & Safer Code Samples**: Injects sanitized OPF `lang` onto `<html>` when missing so Chromium picks the right hyphenation dictionary, and scopes inline-event / `javascript:` stripping strictly to HTML opening tags so literal `onclick=` or `href="javascript:..."` examples inside `<code>`/`<pre>` text stay intact.
- **Lighter, Smoother Preset Background Textures**: Moves generated textures into a dedicated 2-entry `RGB_565` cache (no longer evicting bookshelf covers) and applies blur off the main thread instead of per-frame `Modifier.blur`.

### v2.0.10 — Safety, Backup, Export & Hygiene
- **Offline Privacy & Safer File Sharing**: Disables Android Auto Backup (`allowBackup="false"`), narrows `FileProvider` strictly to `cacheDir/shared_assets/` and `cacheDir/shared_chapters/`, and sets `ClipData` on `ACTION_SEND` content URI intents.
- **Atomic Exports & Recoverable Library JSON**: Writes modified EPUB exports to a temp file before copying into the SAF destination, guarantees `mimetype` as the first stored entry when missing, skips `<pre>`/`<code>` during term replacement export, maintains `.bak` recovery copies (quarantining corrupt files as `.corrupt-<ts>`), and limits write-dedupe string retention to small files (`prefs`, `glossary`).
- **Media MIME Types, Hoisted Regexes & CI/Site Hygiene**: Adds `.jp2`/`.tif`/`.tiff`/`.mp3`/`.m4a`/`.oga`/`.ogg`/`.mp4` MIME mappings, hoists inline regexes in `PrototypeActivity` and `LibraryRepository`, removes duplicate `docs/screenshots/` and `android/licenses/fonts/`, drops `--no-daemon` in CI, adds a runtime bundle drift check and `dist` size budget, fixes Vite `@` alias, adds a React `RootErrorBoundary`, and adds `og:url` + canonical `<link>`.

### Highlights Carried Forward from v2.0.7 – v2.0.9
- **Open EPUBs from File Managers & Share Sheet**: Appears in "Open with" & Share menus (preserving all three `ACTION_VIEW` filters including extension-only `.epub` URIs) with `singleTop` import-and-open.
- **Targeted Performance, Memory & Battery Optimizations**: Debug/benchmark-only frame metrics, debounced preference disk writes, `RGB_565` opaque page-turn snapshots, streaming non-prose EPUB export, isolated status-bar clock, and faster showcase caching.
- **Reliable Footnote Backlinks, Paragraph Editing & AI Sharing**: Working `↩` return arrows, anchored footnote popups, long-press **Edit Para**, and **Share Ch** `.txt`/`.html` export.

---

## Core v2.0 Native Highlights
- **100% Native Android UI & Streaming EPUB Engine (`android/`)**: Bookshelf, Reader Chrome, Typography Studio, Selection Toolbar, Reading Calendar, App Theme Picker, JSON Backup/Restore, path-guarded ZIP streaming (`:core:epub`), and strict offline CSP sandbox (`INTERNET` absent from `AndroidManifest.xml`).
- **Bounded LRU Bitmap Cache & R8 Shrinking**: Subsampled cover/gallery cache wired to `onTrimMemory`, memoized custom font CSS, Canvas page turns (`3D Curl`, `Slide`, `Cover`, `Shift`, `Fade`), and release R8 code/resource shrinking.
- **Legacy v1.x Archived**: Historical v1.0.0–v1.6.0 React + Capacitor code remains preserved in `old-bookflow/`.
