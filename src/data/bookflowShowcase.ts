import { PreviewTermRule } from '../utils/epubEditPreview';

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
  title: string;
  subtitle: string;
  caption: string;
  highlights: string[];
  fileName: string;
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
  legacyArchive: 'https://github.com/RavenMask777/BookFlow/tree/main/old-bookflow',
  nativeSource: 'https://github.com/RavenMask777/BookFlow/tree/main/android',
  changelog: 'https://github.com/RavenMask777/BookFlow/blob/main/CHANGELOG.md',
  license: 'https://github.com/RavenMask777/BookFlow/blob/main/LICENSE',
  thirdPartyLicenses: 'https://github.com/RavenMask777/BookFlow/blob/main/THIRD_PARTY_LICENSES.md',
  disclaimer: 'https://github.com/RavenMask777/BookFlow/blob/main/DISCLAIMER.md',
};

export const RELEASE_METRICS = [
  { label: 'Signature Tool', value: 'Edit & Export EPUB', detail: 'Non-destructive .epub copy' },
  { label: 'Offline Guarantee', value: '0 Permissions', detail: 'No internet or tracking' },
  { label: 'Bundled Typography', value: '11 OFL Fonts', detail: 'Plus custom .ttf / .woff2' },
  { label: 'Current Release', value: 'v2.0.2', detail: 'Updates in-place over v1.6.0' },
];

export const DEFAULT_EPUB_EDIT_PARAGRAPHS = [
  'At dawn, Captain Kaelen checked the brass compass beside the chart table and steered past the harbor shoals of Archenland.',
  'Every log entry from Archenland reminded Kaelen why careful readers annotate margins before the tide turns.',
];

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
    title: 'Edit & Export Modified EPUBs',
    tag: 'Flagship Feature',
    headline: 'Fix character names, translations, or typos across an entire book—then export a clean EPUB.',
    description:
      'Create per-book or global find-and-replace rules inside BookFlow while you read. Preview changes live on the page without touching your original file, or export a standalone edited .epub copy with covers, fonts, CSS, and artwork preserved.',
    highlights: [
      'Supports whole-word, case-sensitive, and multi-rule longest-match replacements across every chapter.',
      'Replaces prose text safely without breaking XML tags, chapter headings, stylesheets, or embedded illustrations.',
      'Exports a ready-to-share modified .epub file that opens cleanly in BookFlow or any standard e-reader.',
    ],
    badgeLabel: 'Export Mode',
    badgeValue: 'Non-Destructive Copy',
  },
  {
    id: 'typography-themes',
    number: '02',
    title: 'Typography, Themes & Textures',
    tag: 'Visual Studio',
    headline: 'Consistent chapter typography, 11 bundled OFL fonts, and crisp light/dark paper textures.',
    description:
      'BookFlow inspects your book’s CSS first so font size, line height, paragraph spacing, and margins behave predictably from the first page—even in edited EPUB exports—while letting you customize every visual detail.',
    highlights: [
      '11 bundled OFL-1.1 WOFF2 fonts (Literata, Source Serif 4, EB Garamond, Lora, OpenDyslexic, and more) plus custom .ttf/.otf/.woff2 imports.',
      '7 reader presets (Starry Night, Warm Sepia, Parchment, Crisp Daylight, Forest Sage) and custom color pickers.',
      'Adaptive Starry, Paper, Linen, Parchment, and Slate Mist backgrounds plus Gallery Photo Picker custom images.',
    ],
    badgeLabel: 'Bundled Fonts',
    badgeValue: '11 OFL-1.1 Families',
  },
  {
    id: 'page-turns',
    number: '03',
    title: 'Natural Page Turns & Controls',
    tag: 'Reading Comfort',
    headline: '3D page curls, bottom-to-top vertical chapter slides, and a customizable 9-zone tap grid.',
    description:
      'Switch smoothly between Horizontal Paged mode (3D Curl, Slide, Cover, Shift, Fade) and Vertical Scroll with bottom-to-top chapter transitions, keeping your exact paragraph position across rotations and font resizes.',
    highlights: [
      'Top-left opens Contents (auto-centered on your active chapter) and top-right toggles Bookmarks.',
      'Left-edge brightness swipe, right-edge font-size swipe, auto-scroll timer, and hardware volume-key turns.',
      'Separate custom 9-zone tap layouts for Paged and Vertical Scroll modes.',
    ],
    badgeLabel: 'Reading Modes',
    badgeValue: 'Paged + Vertical Scroll',
  },
  {
    id: 'notes-privacy',
    number: '04',
    title: 'Notes, Footnotes & Offline Privacy',
    tag: 'Study & Security',
    headline: 'Highlight passages, preview notes in popups, track daily reading streaks, and stay 100% offline.',
    description:
      'Select text to highlight in Fill, Underline, Strike, or Wavy styles, view study notes in clean preview popups like footnotes, look up terms in installed dictionary/AI/browser apps, and back up your library locally as JSON.',
    highlights: [
      'Full-chapter in-book search, embedded EPUB image gallery with zoom/save, and styled PNG quote cards.',
      'Reading Calendar tracking daily minutes and book covers read across each month.',
      'Zero INTERNET, analytics, or background permissions in AndroidManifest.xml.',
    ],
    badgeLabel: 'Network Access',
    badgeValue: '0 Permissions',
  },
];

export const SCREENSHOT_ENTRIES: ScreenshotEntry[] = [
  {
    id: 'reader-view',
    title: 'Distraction-Free Reader',
    subtitle: 'Clean typography & status bar',
    caption: 'Crisp serif text, uniform paragraph spacing, and a balanced bottom bar with battery, time, chapter, and progress.',
    highlights: [
      'Reads publisher CSS cleanly with live term replacements',
      'Customizable bottom or top status bar with quick corner taps',
      'Supports 3D Curl, Slide, and bottom-to-top Vertical Scroll',
    ],
    fileName: 'screenshots/reader-view.png',
  },
  {
    id: 'visual-options',
    title: 'Typography & Edit Studio',
    subtitle: 'Instant live page preview',
    caption: 'Fine-tune font size, weight, line height, paragraph gap, themes, and textures while watching prose update above the sheet.',
    highlights: [
      'Consistent initial chapter sizing plus one-tap EPUB Default reset',
      'Visual, Themes, Status, Focus, and 9-Zone Control tabs',
      'Auto-scrolls directly to zone actions when customizing taps',
    ],
    fileName: 'screenshots/visual-options.png',
  },
  {
    id: 'library-dark',
    title: 'Offline Library (Dark)',
    subtitle: 'Fast local bookshelf',
    caption: 'Browse imported EPUBs in Grid or List view with instant title/author search, progress bars, and reading calendar history.',
    highlights: [
      'Filter by All, Reading, Favorites, or Finished books',
      'Automatically resumes your last chapter and exact scroll anchor',
      'Includes built-in sample books and portable JSON backups',
    ],
    fileName: 'screenshots/library-dark.png',
  },
  {
    id: 'library-light',
    title: 'Adaptive Daylight UI',
    subtitle: 'Material light & dark themes',
    caption: 'Switch effortlessly between dark and daylight app themes or customize 8 accent, background, and surface color tokens.',
    highlights: [
      'Adaptive origami boat emblem and crisp light/dark contrast',
      'Custom gallery background images and built-in paper textures',
      'Zero ads, zero sign-in walls, and zero background services',
    ],
    fileName: 'screenshots/library-light.png',
  },
];

export const LEGAL_NOTICES: LegalNoticeItem[] = [
  {
    title: 'Apache License 2.0 (App & Source)',
    summary:
      'Covers BookFlow’s native Kotlin/Compose Android app, EPUB engine, and Pages source code for transparent open-source use and auditing.',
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
