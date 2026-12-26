import { PreviewTermRule } from '../utils/epubEditPreview';

export type ScreenshotCategory = 'workflow' | 'settings' | 'reader';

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
  license: 'https://github.com/RavenMask777/BookFlow/blob/main/LICENSE',
  thirdPartyLicenses: 'https://github.com/RavenMask777/BookFlow/blob/main/THIRD_PARTY_LICENSES.md',
  disclaimer: 'https://github.com/RavenMask777/BookFlow/blob/main/DISCLAIMER.md',
};

export const RELEASE_METRICS = [
  { label: 'Glossary & Export', value: 'Edit & Export EPUB', detail: 'Non-destructive .epub copy' },
  { label: 'Line-by-Line Fixes', value: 'Whole Paragraph Edit', detail: 'Original kept untouched' },
  { label: 'AI Translation Helper', value: 'Share Chapter .txt/.html', detail: 'ChatGPT, Gemini, Claude & Grok' },
  { label: 'Offline Guarantee', value: '0 Network Permissions', detail: 'Updates over v1.6.0' },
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
    title: 'Edit Term & Export EPUB',
    tag: 'Find & Replace',
    headline: 'Fix drifting names, awkward translated terms, or typos—then export a new EPUB copy.',
    description:
      'Add Find & Replace rules for a single book or your whole library without unpacking ZIP files on a PC. BookFlow previews edits right on the page and exports a standalone copy with covers, fonts, and artwork intact while leaving your original file untouched.',
    highlights: [
      'Rules for This Book or All Books (Global library glossary)',
      'Whole-word and case matching, longest-match first so multi-word rules never clash',
      'Updates prose and in-book search results safely without breaking XML or illustrations',
      'Export EPUB Copy preserves formatting, spacing, covers, and embedded fonts',
    ],
    badgeLabel: 'Original File',
    badgeValue: 'Always Untouched',
  },
  {
    id: 'paragraph-editing',
    number: '02',
    title: 'Edit Whole Paragraph',
    tag: 'Line-by-Line Rewrite',
    headline: 'Rewrite poorly translated sentences or paste polished prose directly over any paragraph.',
    description:
      'Long-press any passage and tap Edit Para to open the dedicated paragraph editor. Your original text remains safely preserved right above the editor, with one-tap Copy Original, Paste, Reset, and automatic inclusion when exporting.',
    highlights: [
      'Displays Original Paragraph (Untouched) directly above the Modified Text editor',
      'One-tap Copy Original, Paste cleaned prose, or Reset back to the source line anytime',
      'Saved paragraph rewrites work alongside glossary rules inside reading view and search',
      'Exported EPUB copies permanently bake in your modified paragraphs',
    ],
    badgeLabel: 'Rollback',
    badgeValue: 'One-Tap Reset',
  },
  {
    id: 'share-chapter-ai',
    number: '03',
    title: 'Share Chapter to AI',
    tag: '.txt & .html Export',
    headline: 'Send any chapter to installed AI apps for retranslation, then paste edits back in seconds.',
    description:
      'Tap Share Ch in the selection menu or toolbar to package the full current chapter—complete with your saved term and paragraph edits—as a Plain Text (.txt) or Chapter HTML (.html) file via Android share sheet or direct app launch.',
    highlights: [
      'Three export scopes in one sheet: Selection, Chapter .txt, or Chapter .html',
      'One-tap direct shortcuts to installed ChatGPT, Gemini, Claude, Indus, and Grok apps',
      'Includes active glossary rules and saved paragraph edits in the shared file',
      'Zero background network access in BookFlow itself—only explicit user-initiated Android share intents',
    ],
    badgeLabel: 'AI Apps Supported',
    badgeValue: 'ChatGPT · Gemini · Claude · Grok',
  },
  {
    id: 'ui-settings',
    number: '04',
    title: '5-Tab Reader Options Studio',
    tag: '5 UI Setting Panels',
    headline: 'Tune typography, Gallery backgrounds, Mini Status Bar, Auto Brightness, and 9-Zone taps.',
    description:
      'Every reading preference sits in five focused bottom-sheet panels while keeping chapter prose visible above for instant live feedback.',
    highlights: [
      'Visual: Paged (Curl, Slide, Cover, Shift, Fade, Instant) & bottom-to-top Vertical Scroll, relative font wheel, 11 OFL + custom fonts',
      'Themes: 7 palettes, 4 HSV color pickers, paper textures, Gallery Photo Picker backgrounds (40% default opacity)',
      'Status & Focus: Live preview bar, Bionic Reading, Reading Ruler, system-obeying Auto Brightness & Bluelight filter',
      'Control: Independent 3x3 tap maps for Paged vs Vertical plus edge brightness & font-size swipes',
    ],
    badgeLabel: 'Settings Tabs',
    badgeValue: '5 Live Panels',
  },
  {
    id: 'notes-privacy',
    number: '05',
    title: 'Notes, calendar & offline privacy',
    tag: 'Private by design',
    headline: 'No internet permission. Your books, notes, and edits never leave your device.',
    description:
      'Highlight passages, open study notes in footnote-style popups, browse books read by cover on your reading calendar, and keep portable local JSON backups.',
    highlights: [
      'Five highlight colors, four underline/fill styles, study note popups, and book search counts',
      'Top-left Contents centers directly on your active chapter; top-right toggles Bookmarks',
      'Zero INTERNET, analytics, or tracking permissions—plus direct upgrade over v1.6.0',
    ],
    badgeLabel: 'Network Access',
    badgeValue: '0 Permissions',
  },
];

export const SCREENSHOT_CATEGORY_TABS: Array<{ id: ScreenshotCategory; label: string; count: number }> = [
  { id: 'workflow', label: 'Editing & AI Workflow', count: 4 },
  { id: 'settings', label: 'UI Setting Panels', count: 5 },
  { id: 'reader', label: 'Reader & Library', count: 3 },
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
    subtitle: 'Glossary rules & EPUB export',
    caption:
      'Manage both Terms and Paragraphs from one sheet. Match whole words or exact case for a single book or globally, then export a standalone EPUB copy.',
    highlights: [
      'Dedicated Terms and Paragraphs counters in one unified modal',
      'Whole Word, Match Case, and This Book / Global toggles per rule',
      'Export EPUB Copy creates a modified book while keeping your original untouched',
    ],
    fileName: 'screenshots/term-edits.jpg',
    webpStem: 'screenshots/webp/term-edits',
    width: 1080,
    height: 2400,
    webpWidths: [240, 540, 1080],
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
    id: 'visual-options',
    category: 'settings',
    tabLabel: 'Visual',
    title: 'Visual Panel — Layout & Fonts',
    subtitle: 'Mode · 6 Animations · Proportional Sizing',
    caption:
      'Switch between Vertical Scroll and Horizontal Paged (Curl, Slide, Cover, Shift, Fade, Instant), pick from 11 bundled OFL fonts or custom imports, and adjust font size proportionally so headings stay balanced.',
    highlights: [
      'Proportional font size wheel adjusts headings and footnotes relative to body text',
      'Reads publisher EPUB CSS cleanly with one-tap EPUB Default resync',
      'Customize weight (300–800), line spacing, paragraph gap, alignment, and 4 margins',
    ],
    fileName: 'screenshots/visual-options.png',
    webpStem: 'screenshots/webp/visual-options',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'themes-options',
    category: 'settings',
    tabLabel: 'Themes',
    title: 'Themes Panel — Colors & Gallery Backgrounds',
    subtitle: '7 Presets · HSV Pickers · Photo Picker',
    caption:
      'Choose from 7 dark and daylight palettes, save custom themes, tune background and link colors, or pick any image from Android’s Gallery Photo Picker at 40% default opacity.',
    highlights: [
      '7 built-in presets (Starry Night, Obsidian, Warm Sepia, Crisp Daylight, Forest Sage, and more)',
      'Native Gallery Photo Picker for custom background images + blur & opacity sliders',
      'Supports inverting dark-mode diagrams and blending white illustration paper',
    ],
    fileName: 'screenshots/themes-options.png',
    webpStem: 'screenshots/webp/themes-options',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'status-options',
    category: 'settings',
    tabLabel: 'Status',
    title: 'Status Panel — Mini Edge Bar',
    subtitle: 'Live Preview · Progress · Corner Taps',
    caption:
      'Preview your Mini Status Bar live while toggling chapter title, chapter page count, total book pages, overall %, battery, and 12h/24h clock along the top or bottom edge.',
    highlights: [
      'Dedicated edge container that never overlaps chapter prose',
      'Configure Left, Center, or Right alignment plus status font size & side margin',
      'Assign Tap Left Corner (Contents) and Tap Right Corner (Bookmarks) actions',
    ],
    fileName: 'screenshots/status-options.png',
    webpStem: 'screenshots/webp/status-options',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'focus-options',
    category: 'settings',
    tabLabel: 'Focus',
    title: 'Focus Panel — Reading Aids & Auto Brightness',
    subtitle: 'Bionic · Auto-Scroll · Reading Ruler · Eye Care',
    caption:
      'Boost reading speed and comfort with Bionic Reading, continuous Auto-Scroll, Highlight First Word, Android-synced Auto Brightness, Reading Ruler overlay, and Bluelight warm filter.',
    highlights: [
      'Auto Brightness obeys your Android notification panel slider cleanly',
      'Default Highlight Style (Fill, Underline, Strike, Wavy) & Preferred Dictionary selector',
      'Draggable Reading Ruler band/underline plus Extra Dimmer & First-Line Indent',
    ],
    fileName: 'screenshots/focus-options.png',
    webpStem: 'screenshots/webp/focus-options',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'control-options',
    category: 'settings',
    tabLabel: 'Control',
    title: 'Control Panel — 9-Zone Taps & Edge Swipes',
    subtitle: 'Per-Screen Maps · Swap L/R · Swipes',
    caption:
      'Customize every cell of the 3x3 tap grid independently for Horizontal Paged and Vertical Scroll modes. Clicking any zone automatically scrolls down to the action picker.',
    highlights: [
      'Default corners: Top-Left = Contents (at active chapter), Top-Right = Bookmarks',
      'Separate tap profiles for Horizontal Paged and Vertical Scroll plus one-tap Swap L/R',
      'Left-edge vertical brightness swipe & right-edge vertical font-size swipe',
    ],
    fileName: 'screenshots/control-options.png',
    webpStem: 'screenshots/webp/control-options',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'reader-view',
    category: 'reader',
    tabLabel: 'Reader View',
    title: 'Distraction-Free Reader',
    subtitle: 'Clean typography & status bar',
    caption:
      'Crisp serif text, uniform paragraph spacing, footnote & note popups, and a balanced bottom status bar with battery, time, chapter, and progress.',
    highlights: [
      'Smooth Curl, Slide, Cover, Shift, and Fade turns including backward across chapters',
      'Vertical Scroll uses subtle bottom-to-top transitions between chapters',
      'Book search displays per-chapter match counts with instant jump links',
    ],
    fileName: 'screenshots/reader-view.png',
    webpStem: 'screenshots/webp/reader-view',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'library-dark',
    category: 'reader',
    tabLabel: 'Library (Violet)',
    title: 'Offline Library (Dynamic Violet)',
    subtitle: 'Fast local bookshelf',
    caption:
      'Dynamic Violet UI default with Grid or List shelf layouts, instant search, progress indicators, and a cover-based Reading Calendar.',
    highlights: [
      'Filter by All, Reading, Favorites, or Finished books',
      'Automatically resumes your last chapter and exact scroll anchor',
      'Includes built-in sample books and portable JSON backups',
    ],
    fileName: 'screenshots/library-dark.png',
    webpStem: 'screenshots/webp/library-dark',
    width: 412,
    height: 892,
    webpWidths: [240, 412],
  },
  {
    id: 'library-light',
    category: 'reader',
    tabLabel: 'Daylight UI',
    title: 'Adaptive Daylight UI',
    subtitle: 'Material light & dark themes',
    caption:
      'Switch effortlessly between Dynamic Violet dark mode and clean daylight palettes across your bookshelf and reader sheets.',
    highlights: [
      'Adaptive origami boat emblem and crisp light/dark contrast',
      'Zero ads, zero sign-in walls, and zero background services',
      'Seamless in-place migration for existing BookFlow v1.6.0 libraries',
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
