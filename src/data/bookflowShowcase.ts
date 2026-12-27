import { PreviewTermRule } from '../utils/epubEditPreview';

export type ScreenshotCategory = 'workflow' | 'tools' | 'settings' | 'reader';

export interface ReaderFeatureItem {
  id: string;
  number: string;
  title: string;
  tag: string;
  headline: string;
  description: string;
  highlights: string[];
  badgeLabel: string;
  badgeValue: string;
}

export interface ScreenshotEntry {
  id: string;
  category: ScreenshotCategory;
  tabLabel: string;
  title: string;
  subtitle: string;
  caption: string;
  highlights: string[];
  fileName: string;
  webpStem: string;
  width: number;
  height: number;
  webpWidths: number[];
}

export interface LegalNoticeItem {
  title: string;
  summary: string;
  href: string;
  linkLabel: string;
}

export const GITHUB_URLS = {
  repo: 'https://github.com/RavenMask777/BookFlow',
  releases: 'https://github.com/RavenMask777/BookFlow/releases',
  latestReleaseApk: 'https://github.com/RavenMask777/BookFlow/releases/latest',
  issues: 'https://github.com/RavenMask777/BookFlow/issues',
  legacyArchive: 'https://github.com/RavenMask777/BookFlow/tree/v1-legacy/old-bookflow',
  nativeSource: 'https://github.com/RavenMask777/BookFlow/tree/main/android',
  changelog: 'https://github.com/RavenMask777/BookFlow/blob/main/CHANGELOG.md',
  releasing: 'https://github.com/RavenMask777/BookFlow/blob/main/docs/RELEASING.md',
  license: 'https://github.com/RavenMask777/BookFlow/blob/main/LICENSE',
  thirdPartyLicenses: 'https://github.com/RavenMask777/BookFlow/blob/main/THIRD_PARTY_LICENSES.md',
  disclaimer: 'https://github.com/RavenMask777/BookFlow/blob/main/DISCLAIMER.md',
};

export const RELEASE_METRICS = [
  { label: 'Editing Moat', value: 'Edit & Export EPUB', detail: 'Non-destructive .epub copy' },
  { label: 'Webnovel Tools', value: 'Consistency & Glossary', detail: 'JSON / CSV / TSV packs' },
  { label: 'AI & Search', value: 'Share Ch .txt/.html', detail: 'Plus full-book search & TTS' },
  { label: 'Offline Guarantee', value: '0 Network Permissions', detail: 'GPL-3.0-or-later · Backup safe' },
];

export const DEFAULT_EPUB_EDIT_PARAGRAPHS = [
  'At dawn, Captain Kaelen checked the brass compass beside the chart table and steered past the harbor shoals of Archenland.',
  'Every log entry from Archenland reminded Kaelen why careful readers rewrite clunky lines before exporting a clean EPUB copy.',
];

export const DEFAULT_PARAGRAPH_SUGGESTION =
  'Every log entry from Archenland reminded Kaelen why careful readers refine awkward translations right on the page before exporting a clean EPUB.';

export const DEFAULT_EPUB_EDIT_RULES: PreviewTermRule[] = [
  {
    id: 'rule-place',
    original: 'Archenland',
    replacement: 'Solisvale',
    wholeWord: true,
    caseSensitive: false,
    enabled: true,
  },
  {
    id: 'rule-name',
    original: 'Kaelen',
    replacement: 'Rowan',
    wholeWord: true,
    caseSensitive: false,
    enabled: true,
  },
];

export const READER_FEATURES: ReaderFeatureItem[] = [
  {
    id: 'edit-export',
    number: '01',
    title: 'Edit Term, Find & Replace & Export',
    tag: 'Round-Trip EPUB',
    headline: 'Fix drifting names, whitespace typos, or clunky terms—then export a clean EPUB copy.',
    description:
      'Add persistent Find & Replace rules for one book or your whole library without unpacking ZIP files on a PC. BookFlow previews edits live with Before/After diffs, preserves leading/trailing whitespace, keeps original files untouched, and exports a standalone EPUB with styles, fonts, NCX/NAV, and covers intact.',
    highlights: [
      'This Book or Global glossary rules with Whole Word, Match Case & longest-match-first safety',
      'Book-Wide Find & Replace with whitespace preservation, Keep Case, Delete mode & batch Undo',
      'Long-press any replaced word or edited paragraph to inspect Provenance & revert in place',
      'Pre-export change report & Book Health Report (oversized images, broken TOC, missing fonts)',
    ],
    badgeLabel: 'Original File',
    badgeValue: 'Always Untouched',
  },
  {
    id: 'paragraph-editing',
    number: '02',
    title: 'Whole-Paragraph Editing',
    tag: 'Line-by-Line Rewrite',
    headline: 'Rewrite poorly translated sentences or paste polished prose directly over any paragraph.',
    description:
      'Long-press any passage and tap Edit Para to open the dedicated editor. Your untouched original remains preserved right above your modified text with Copy Original, Paste, Reset, offline TextServicesManager spell suggestions, and permanent baking into exported EPUB copies.',
    highlights: [
      'Displays Original Paragraph (Untouched) directly above the Modified Text editor',
      'Offline Android spell check suggestions right inside Edit Para without internet access',
      'Saved paragraph rewrites display immediately in reading view and full-book search',
      'One-tap Reset restores the original EPUB sentence anytime',
    ],
    badgeLabel: 'Rollback',
    badgeValue: 'One-Tap Reset',
  },
  {
    id: 'consistency-glossary',
    number: '03',
    title: 'Consistency Analyzer & Glossary Packs',
    tag: 'Webnovel Power Tools',
    headline: 'Catch spelling drift across massive novels and trade glossary packs between devices.',
    description:
      'Stop losing track of shifting character and faction spellings across 1,000+ chapters. BookFlow’s Unicode-aware Consistency Analyzer flags near-duplicate proper names with one-tap fix previews, while Glossary Packs export and import clean JSON, CSV, or TSV rule lists.',
    highlights: [
      'Unicode-aware proper-name drift detection (per-initial-letter bucketing up to 1,200 candidates)',
      'One-tap preview turns flagged variants into book-scoped glossary rules cleanly',
      'RFC-8259 JSON & RFC-4180 CSV/TSV glossary pack import/export (2 MB / 5,000 rules max)',
      'Search, scope/active filters, batch Enable/Disable All, and Skip/Update conflict merge',
    ],
    badgeLabel: 'Pack Formats',
    badgeValue: 'JSON · CSV · TSV',
  },
  {
    id: 'share-search',
    number: '04',
    title: 'AI Share & Full-Book Search',
    tag: '.txt/.html & 200-Ch Search',
    headline: 'Hand chapters off to installed AI apps offline, and jump straight to any match in seconds.',
    description:
      'Tap Share Ch to package the active chapter—including your saved edits and glossary rules—as .txt or .html via Android Share Sheet or direct launchers, with zero built-in API keys. Pair it with fast pure-Kotlin full-book search featuring snippet highlights and stepping.',
    highlights: [
      'Direct Share Ch handoff to ChatGPT, Gemini, Claude, Indus, and Grok with zero network permissions',
      'Search This Chapter or Whole Book (up to 200 chapters) with Unicode Whole Word & Match Case',
      'Highlighted context snippets, < / > match stepping, recent searches & Dictionary “Search in Book”',
      'Export reading highlights, notes, and bookmarks as Markdown (.md), .txt, or .html',
    ],
    badgeLabel: 'AI Privacy',
    badgeValue: '0 Built-In API Keys',
  },
  {
    id: 'ui-settings',
    number: '05',
    title: '5-Tab Studio, 5 Animations & Fonts',
    tag: 'Per-Book Typography',
    headline: 'Tune OLED curl shading, 11 OFL fonts, per-book profiles, and separate 9-zone tap maps.',
    description:
      'Keep prose visible while dialing in layout across five focused sheets. BookFlow ships crisp Chromium/Blink shaping tuned for zero shadow halos, 5 distinct page-turn animations plus Instant, per-book typography profiles, and independent Paged vs. Vertical tap grids.',
    highlights: [
      'Paged animations: Curl (shaded OLED/dark paper flap), Slide, Cover, Shift, Fade & Instant (150–1200 ms)',
      '11 bundled OFL-1.1 WOFF2 fonts (50 files) + custom .ttf/.otf/.woff/.woff2 imports & per-book profiles',
      'Weight (300–800), Condense (75–125%), drop caps, hanging punctuation, hyphenation, ligatures & CSS sync',
      '7 themes, HSV pickers, Gallery Photo Picker (20 MB), Bluelight filter, Bionic, Reading Ruler & Auto Brightness',
    ],
    badgeLabel: 'Bundled Fonts',
    badgeValue: '11 OFL-1.1 Families',
  },
  {
    id: 'tts-formats-privacy',
    number: '06',
    title: 'Offline TTS, Formats & Privacy',
    tag: 'Private by Design',
    headline: 'Listen offline, import TXT/FB2/EPUB, track reading streaks, and keep every byte local.',
    description:
      'BookFlow runs strictly in-process with zero INTERNET permission, atomic .bak-backed storage, and GPL-3.0-or-later source transparency. Listen with local Android voices, view images and anchored footnotes cleanly, and convert TXT/FB2 books into EPUB 3.3 offline.',
    highlights: [
      'Offline Read Aloud (TTS): local voices only, 0.5x–2.0x speed, pitch, sleep timer & auto chapter advance',
      'Anchored non-jumping footnote popups & in-book image viewer (Save, Copy Caption, Gallery)',
      'Monthly Reading Calendar, streaks & annual stats stored strictly on-device',
      'EPUB (up to 100 MB) + TXT/FB2 conversion to EPUB 3.3 (up to 32 MB) & .json backup (up to 25 MB)',
    ],
    badgeLabel: 'Network Access',
    badgeValue: '0 Permissions',
  },
];

export const SCREENSHOT_CATEGORY_TABS: Array<{ id: ScreenshotCategory; label: string; count: number }> = [
  { id: 'workflow', label: 'Editing & AI', count: 4 },
  { id: 'tools', label: 'Power Tools', count: 4 },
  { id: 'settings', label: 'UI Settings', count: 6 },
  { id: 'reader', label: 'Reader & Library', count: 6 },
];

export const SCREENSHOT_ENTRIES: ScreenshotEntry[] = [
  {
    id: 'selection-menu',
    category: 'workflow',
    tabLabel: 'Context Menu',
    title: 'Long-Press Context Menu',
    subtitle: 'Edit Para · Replace · Share Ch · Lookup',
    caption:
      'Highlight any word or sentence to unlock one-tap passage editing, Find & Replace glossary rules, full-chapter AI sharing, color highlights, dictionary lookup, and notes.',
    highlights: [
      'Direct Edit Para, Replace, Share, Share Ch, Lookup, and Quote buttons',
      'Five instant highlight colors right above the action bar',
      'Keeps the compact Mini Status Bar anchored cleanly at the bottom edge',
    ],
    fileName: 'screenshots/selection-menu.jpg',
    webpStem: 'screenshots/webp/selection-menu',
    width: 1080,
    height: 2400,
    webpWidths: [240, 540, 1080],
  },
  {
    id: 'term-edits',
    category: 'workflow',
    tabLabel: 'Edit Term',
    title: 'Term & Paragraph Edits Sheet',
    subtitle: 'Glossary Packs · Consistency · Health · Export',
    caption:
      'Manage Terms, Paragraphs, Consistency checks, Find & Replace, and EPUB Health from one v2.22.0 sheet. Import or export JSON/CSV/TSV glossary packs, then export a standalone EPUB copy.',
    highlights: [
      'Quick tabs for Terms, Paragraphs, Consistency, Find & Replace & Health',
      'Whole Word, Match Case, This Book / Global filters & rule search bar',
      'Import JSON/CSV/TSV glossary packs & Export EPUB Copy non-destructively',
    ],
    fileName: 'screenshots/webp/term-edits-810.webp',
    webpStem: 'screenshots/webp/term-edits',
    width: 1056,
    height: 1704,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'edit-paragraph',
    category: 'workflow',
    tabLabel: 'Edit Paragraph',
    title: 'Edit Whole Paragraph Dialog',
    subtitle: 'Side-by-side original & rewrite',
    caption:
      'Fix machine-translated sentences effortlessly. Keep Original Paragraph (Untouched) visible above your Modified Text box with one-tap Copy Original, Paste, and Reset.',
    highlights: [
      'Original Paragraph (Untouched) stays saved for instant comparison or rollback',
      'Copy Original or Paste directly from your favorite AI assistant',
      'Saved paragraph edits render immediately in the reader and exported EPUBs',
    ],
    fileName: 'screenshots/edit-paragraph.jpg',
    webpStem: 'screenshots/webp/edit-paragraph',
    width: 1080,
    height: 2400,
    webpWidths: [240, 540, 1080],
  },
  {
    id: 'share-chapter-ai',
    category: 'workflow',
    tabLabel: 'Share Ch AI',
    title: 'Share Chapter File to AI',
    subtitle: 'Send .txt or .html to ChatGPT, Gemini & more',
    caption:
      'Export the entire current chapter—including your saved paragraph edits and glossary replacements—via Android share sheet or directly into installed AI apps.',
    highlights: [
      'Switch between Selection, Chapter .txt, and Chapter .html payloads',
      'Built-in direct launchers for ChatGPT, Gemini, Ask Claude, Indus, and Grok',
      'Ideal workflow: send chapter to AI, polish grammar/translation, paste into Edit Para',
    ],
    fileName: 'screenshots/share-chapter-ai.jpg',
    webpStem: 'screenshots/webp/share-chapter-ai',
    width: 1080,
    height: 2400,
    webpWidths: [240, 540, 1080],
  },
  {
    id: 'consistency-analyzer',
    category: 'tools',
    tabLabel: 'Consistency',
    title: 'Consistency Analyzer',
    subtitle: '35 Likely · 41 Possible real-novel catches',
    caption:
      'Unicode-aware proper-name drift detection catches inconsistent character and place spellings across massive webnovels—such as Sang → Sung, Larkrak → Lakrak, and Orazan → Orazen—with one-tap Fix or ignore.',
    highlights: [
      'Flags occurrence counts and chapter origin (e.g., 17 vs 3,047 occurrences)',
      'One-tap Fix turns any variant into a book-scoped glossary rule cleanly',
      'Tap Not the same to suppress false positives strictly on-device',
    ],
    fileName: 'screenshots/webp/consistency-analyzer-810.webp',
    webpStem: 'screenshots/webp/consistency-analyzer',
    width: 1056,
    height: 1651,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'find-replace-health',
    category: 'tools',
    tabLabel: 'F&R + Health',
    title: 'Find & Replace + Book Health Report',
    subtitle: 'Keep Case · Delete · 1,464-ch EPUB audit',
    caption:
      'Pair book-wide whitespace-preserving Find & Replace (Whole Word, Match Case, Keep Case, Delete mode) with Book Health diagnostics that inspect oversized images and missing TOC entries before export.',
    highlights: [
      'Live Before/After Find & Replace previews with lossless inline Batch Undo',
      'Spots uncompressed oversized images (e.g., 1.49 MB–2.33 MB) inside EPUBs',
      'Flags missing nav entries & jumps straight to any affected chapter with Open',
    ],
    fileName: 'screenshots/webp/find-replace-health-810.webp',
    webpStem: 'screenshots/webp/find-replace-health',
    width: 1064,
    height: 2326,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'font-roles',
    category: 'tools',
    tabLabel: 'Font Roles',
    title: 'Fonts in This Book (Role Mapper)',
    subtitle: 'Story text · Chapter numbers · Keep layout',
    caption:
      'Override individual font roles inside any EPUB without breaking publisher spacing or alignment. Swap story body text to Helvetica or a bundled OFL font while keeping ornate chapter titles intact.',
    highlights: [
      'Keep the book’s layout toggle preserves published spacing & alignment',
      'Shows live preview samples and original font family for every role',
      'Saves overrides per-book by SHA-256 alongside your typography profile',
    ],
    fileName: 'screenshots/webp/font-roles-810.webp',
    webpStem: 'screenshots/webp/font-roles',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'illustration-gallery',
    category: 'tools',
    tabLabel: 'Art Gallery',
    title: 'EPUB Illustration Gallery',
    subtitle: '171 extracted visual assets · Export All',
    caption:
      'Browse every embedded illustration inside large illustrated novels in one paginated grid. Save individual plates, export the full gallery offline, or jump straight to the matching chapter.',
    highlights: [
      'Paginated grid extracts artwork with chapter labels & quick download buttons',
      'One-tap Export All saves every embedded illustration to local storage',
      'Go to chapter jumps directly to the illustration’s exact reading spot',
    ],
    fileName: 'screenshots/webp/illustration-gallery-810.webp',
    webpStem: 'screenshots/webp/illustration-gallery',
    width: 1056,
    height: 1868,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'visual-options',
    category: 'settings',
    tabLabel: 'Visual',
    title: 'Visual Panel — Layout & Profiles',
    subtitle: 'Mode · Per-Book Profile · CSS Sync',
    caption:
      'Switch between Vertical Scroll and Horizontal Paged (Curl, Slide, Cover, Shift, Fade, Instant), enable per-book typography profiles, tune proportional font sizes, and open Fonts in this book.',
    highlights: [
      'Reads publisher EPUB CSS (e.g., 16px · W400 · Line 1.65) with Synced badge',
      'Custom Typography for This Book keeps global defaults clean across titles',
      'Direct link to Fonts in this book showing active per-role overrides',
    ],
    fileName: 'screenshots/webp/visual-options-540.webp',
    webpStem: 'screenshots/webp/visual-options',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540],
  },
  {
    id: 'themes-options',
    category: 'settings',
    tabLabel: 'Themes',
    title: 'Themes Panel — Presets & Colors',
    subtitle: '7 Presets · Custom Themes · Override CSS',
    caption:
      'Choose from 7 dark and daylight presets—Starry Night, OLED Pitch, Obsidian, Warm Sepia, Parchment, Crisp Daylight, and Forest Sage—or save custom themes with Gallery Photo Picker backgrounds.',
    highlights: [
      '7 built-in reading themes with instant live preview behind the sheet',
      'Save Current stores custom palettes across all books',
      'Separate toggles for Override Book Colors and Use the book’s styles',
    ],
    fileName: 'screenshots/webp/themes-options-540.webp',
    webpStem: 'screenshots/webp/themes-options',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540],
  },
  {
    id: 'status-options',
    category: 'settings',
    tabLabel: 'Status',
    title: 'Status Panel — Mini Edge Bar',
    subtitle: 'Live Preview · Progress · Battery & Clock',
    caption:
      'Preview your Mini Status Bar live while toggling chapter title, chapter page count, total book pages, overall %, battery, and 12h/24h clock along the bottom edge.',
    highlights: [
      'Dedicated edge container that never overlaps chapter prose',
      'Live preview updates instantly as each pill or metric is toggled',
      'Configurable status font size, side margin & left/right corner tap actions',
    ],
    fileName: 'screenshots/webp/status-options-540.webp',
    webpStem: 'screenshots/webp/status-options',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540],
  },
  {
    id: 'focus-options',
    category: 'settings',
    tabLabel: 'Focus & TTS',
    title: 'Focus Panel — Offline TTS & Reading Aids',
    subtitle: 'Local Read Aloud · Sleep Timer · Bionic',
    caption:
      'Listen offline with Android local Text-to-Speech (speed, pitch, sleep timer, auto-pause on unplug & focus loss), plus Bionic Reading, Auto-Scroll, Auto Brightness, Reading Ruler, and Bluelight filter.',
    highlights: [
      'Strictly offline device voices with 0.5x–2.0x rate & 0.7x–1.5x pitch sliders',
      'Built-in sleep timer: 15m, 30m, 45m, 60m, or End Ch',
      'Pairs with Bionic Reading, Highlight First Word & Auto-Scroll reader',
    ],
    fileName: 'screenshots/webp/focus-options-540.webp',
    webpStem: 'screenshots/webp/focus-options',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540],
  },
  {
    id: 'control-options',
    category: 'settings',
    tabLabel: 'Gestures',
    title: 'Gestures Panel — Swipes & Hardware Keys',
    subtitle: 'Edge Swipes · Volume Keys · Pinch-to-Zoom',
    caption:
      'Control brightness on the left edge and font size on the right edge, turn pages with volume keys, pinch-to-zoom font size live, and toggle subtle page-turn haptics or immersive fullscreen.',
    highlights: [
      'Left-edge vertical brightness swipe & right-edge vertical font-size swipe',
      'Volume-Key Page Turn, Pinch-to-Zoom Font Size & Haptics toggles',
      'Immersive Hide Phone Notification Panel + independent 9-zone tap maps',
    ],
    fileName: 'screenshots/webp/control-options-540.webp',
    webpStem: 'screenshots/webp/control-options',
    width: 1080,
    height: 1666,
    webpWidths: [240, 540],
  },
  {
    id: 'app-theme-studio',
    category: 'settings',
    tabLabel: 'App Theme',
    title: 'App Theme & UI Colors Studio',
    subtitle: 'Material You · Tonal M3 · Crisp Compact',
    caption:
      'Customize BookFlow’s native bookshelf and dialog chrome independently of your reading page theme. Pick a UI corner style, choose from 8 Material palettes, or fine-tune custom color tokens.',
    highlights: [
      'Three UI styles: Material You, Tonal M3, and Crisp Compact',
      'Eight curated Material palettes including Dynamic Violet, Botanical Sage & Terracotta Clay',
      'Live preview card shows corner radius, typography & accent contrast before applying',
    ],
    fileName: 'screenshots/webp/app-theme-studio-540.webp',
    webpStem: 'screenshots/webp/app-theme-studio',
    width: 1080,
    height: 2170,
    webpWidths: [240, 540],
  },
  {
    id: 'oled-page-curl',
    category: 'reader',
    tabLabel: 'OLED Curl',
    title: 'OLED Starry Night Page Curl',
    subtitle: 'Shaded translucent flap & mirrored slice',
    caption:
      'Real-device mid-turn capture of BookFlow’s zero-relayout RenderNode/Canvas Curl animation on OLED Starry Night, complete with dark-paper specular shading and mirrored back-page text.',
    highlights: [
      'Translucent shaded flap keeps night reading glare-free without bright white flashes',
      'Mirrored back-page text tracks finger drag smoothly in real time',
      'All four highlight colors & inline footnote markers curl cleanly with the page',
    ],
    fileName: 'screenshots/webp/oled-page-curl-810.webp',
    webpStem: 'screenshots/webp/oled-page-curl',
    width: 1080,
    height: 2300,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'reader-themes-duo',
    category: 'reader',
    tabLabel: 'Theme Duo',
    title: 'Starry Night & Warm Parchment Reader',
    subtitle: 'Side-by-side dark & daylight contrast',
    caption:
      'Compare the exact same chapter rendered in OLED Starry Night and Warm Parchment. Publisher system boxes, inline footnote superscripts, four highlight colors, and the bottom Mini Status Bar adapt cleanly.',
    highlights: [
      'Crisp serif typography with balanced margins and uniform paragraph spacing',
      'Four instant highlight colors maintain readable contrast across dark and warm surfaces',
      'System message boxes & footnote links preserve exact publisher styling',
    ],
    fileName: 'screenshots/webp/reader-themes-duo-960.webp',
    webpStem: 'screenshots/webp/reader-themes-duo',
    width: 1204,
    height: 1228,
    webpWidths: [240, 540, 960],
  },
  {
    id: 'library-dark',
    category: 'reader',
    tabLabel: 'Library (Dark)',
    title: 'Offline Library (Dynamic Violet)',
    subtitle: 'Grid & List shelf · Filters · One-tap resume',
    caption:
      'Native v2.22.0 bookshelf in Dynamic Violet with Grid/List toggle, instant search across title/author/series, reading status filters, sort pills, total disk usage indicator, and floating Continue action.',
    highlights: [
      'Filter by All, Reading, Favorites, or Finished; sort by Recent, Title, Author, Progress, or Series',
      'Floating Continue bar resumes your exact chapter & scroll anchor in one tap',
      'Supports EPUB (100 MB), TXT/FB2 conversion (32 MB) & portable .json backups (25 MB)',
    ],
    fileName: 'screenshots/webp/library-dark-810.webp',
    webpStem: 'screenshots/webp/library-dark',
    width: 1080,
    height: 2170,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'reading-calendar',
    category: 'reader',
    tabLabel: 'Calendar',
    title: 'Reading Stats & Cover Calendar',
    subtitle: 'December 2026 · 9 days · 3h 52m · 3 books',
    caption:
      'Track daily sessions, streaks, and annual reading totals strictly on-device. Every active day stamps the cover of the book you read—tap any date for the per-book time breakdown below.',
    highlights: [
      'Monthly cover calendar plus By Year overview stored locally with zero cloud sync',
      'Daily breakdown card lists exact minutes per book on the selected date',
      'Included automatically in portable .json library backups',
    ],
    fileName: 'screenshots/webp/reading-calendar-810.webp',
    webpStem: 'screenshots/webp/reading-calendar',
    width: 1056,
    height: 1868,
    webpWidths: [240, 540, 810],
  },
  {
    id: 'notes-and-toc',
    category: 'reader',
    tabLabel: 'TOC & Notes',
    title: '1,464-Chapter Contents & Notes Export',
    subtitle: 'Fast TOC search · Copy MD · Export Notes',
    caption:
      'Navigate massive 1,464-chapter novels instantaneously with searchable volume/chapter lists alongside searchable Notes & Highlights featuring style filter chips, Copy MD, and Export Notes.',
    highlights: [
      'Dedicated Contents, Marks, Notes, and Images tabs in one fast slide-over drawer',
      'Filter highlights by All, With Notes, Fill, Underline, Wavy, or Strike',
      'One-tap Copy MD or Export Notes (.md, .txt, .html) strictly offline',
    ],
    fileName: 'screenshots/webp/notes-and-toc-960.webp',
    webpStem: 'screenshots/webp/notes-and-toc',
    width: 1124,
    height: 1350,
    webpWidths: [240, 540, 960],
  },
  {
    id: 'library-light',
    category: 'reader',
    tabLabel: 'Daylight UI',
    title: 'Adaptive Daylight UI',
    subtitle: 'Clean Material light & dark palettes',
    caption:
      'Switch effortlessly between Dynamic Violet dark mode and clean daylight palettes across your bookshelf and reader sheets.',
    highlights: [
      'Adaptive origami boat emblem and crisp light/dark contrast',
      'Zero ads, zero sign-in walls, and zero background services',
      'Seamless in-place upgrade over BookFlow v1.6.0 & earlier v2.x releases',
    ],
    fileName: 'screenshots/library-light.png',
    webpStem: 'screenshots/webp/library-light',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
];

export const LEGAL_NOTICES: LegalNoticeItem[] = [
  {
    title: 'GPL-3.0-or-later (App & Source)',
    summary:
      'Covers BookFlow v2.20.0+ (Kotlin/Compose Android app, EPUB engine, and Pages source code). Releases v2.19.0 and earlier remain irrevocably under Apache-2.0.',
    href: GITHUB_URLS.license,
    linkLabel: 'LICENSE',
  },
  {
    title: 'Third-Party & 11 OFL-1.1 Fonts',
    summary:
      'Full attribution for all 11 bundled SIL Open Font License 1.1 reading fonts, AndroidX/Jetpack libraries, and web build tools.',
    href: GITHUB_URLS.thirdPartyLicenses,
    linkLabel: 'Font & 3P Notice',
  },
  {
    title: 'Privacy, Export & Sideload Disclaimer',
    summary:
      'Explains BookFlow’s zero-network design, user responsibility for imported/exported books, AS-IS warranty, and Google Play Protect behavior.',
    href: GITHUB_URLS.disclaimer,
    linkLabel: 'DISCLAIMER.md',
  },
];
