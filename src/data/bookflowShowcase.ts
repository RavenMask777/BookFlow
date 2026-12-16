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
    title: 'Edit as you read',
    tag: 'Find & Replace + Export',
    headline: 'Fix drifting names, awkward translations, or typos—then export a new EPUB copy.',
    description:
      'Add rules for a single book or your whole library without unpacking ZIP files on a PC. BookFlow previews edits right on the page and exports a standalone copy with covers, fonts, and artwork intact while leaving your original file untouched.',
    highlights: [
      'Rules for a single book or your whole library',
      'Whole-word and case matching, longest-match first so multi-word rules never clash',
      'Replaces visible prose safely without touching XML tags, stylesheets, or illustrations',
      'Export a clean standalone .epub copy ready to read anywhere',
    ],
    badgeLabel: 'Original File',
    badgeValue: 'Always Untouched',
  },
  {
    id: 'typography-themes',
    number: '02',
    title: 'Fonts, themes & textures',
    tag: 'Read your way',
    headline: 'Consistent chapter typography, 11 bundled fonts, and custom backgrounds.',
    description:
      'BookFlow respects your book’s styling while keeping font size, line height, and paragraph spacing predictable from chapter one—even inside exported edited EPUBs.',
    highlights: [
      '11 bundled OFL-1.1 fonts (Literata, Source Serif 4, EB Garamond, Lora, OpenDyslexic, and more) plus your own .ttf/.otf/.woff2 imports',
      'Themes, adaptive paper textures, and Gallery Photo Picker custom backgrounds',
      'Uniform initial font sizing across chapters plus one-tap EPUB Default reset',
    ],
    badgeLabel: 'Bundled Fonts',
    badgeValue: '11 OFL-1.1 Families',
  },
  {
    id: 'page-turns',
    number: '03',
    title: 'Page turns & 9-zone controls',
    tag: 'Comfort',
    headline: 'Paged animations or vertical scroll, tuned for how you hold your phone.',
    description:
      'Read horizontally with 3D Curl, Slide, Cover, Shift, and Fade transitions, or switch to Vertical Scroll with bottom-to-top chapter transitions that pick up at your exact line.',
    highlights: [
      'Customizable 9-zone tap controls (top-left opens Contents at your active chapter; top-right toggles Bookmarks)',
      'Left-edge brightness swipe, right-edge font-size swipe, auto-scroll, and volume-key turns',
      'Instant chapter and scroll restore across rotations and font resizes',
    ],
    badgeLabel: 'Reading Modes',
    badgeValue: 'Paged + Vertical Scroll',
  },
  {
    id: 'notes-privacy',
    number: '04',
    title: 'Notes, calendar & offline privacy',
    tag: 'Private by design',
    headline: 'No internet permission. Your books, notes, and glossary stay on your device.',
    description:
      'Highlight passages, open study notes in popups just like footnotes, browse books read by cover on your reading calendar, and keep 100% of your library offline.',
    highlights: [
      'Highlights, study note popups, bookmarks, and a cover-based reading calendar',
      'Share or look up selected terms directly in installed AI, browser, or dictionary apps',
      'Zero INTERNET, analytics, or background permissions—plus local JSON library backups',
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
