export interface CapabilityModule {
  id: string;
  number: string;
  title: string;
  modulePath: string;
  headline: string;
  description: string;
  details: string[];
  metricLabel: string;
  metricValue: string;
}

export interface ScreenshotEntry {
  id: string;
  title: string;
  caption: string;
  fileName: string;
}

export interface ReleaseChannelRow {
  label: string;
  value: string;
  note: string;
}

export const GITHUB_URLS = {
  repo: 'https://github.com/RavenMask777/BookFlow',
  releases: 'https://github.com/RavenMask777/BookFlow/releases',
  latestReleaseApk: 'https://github.com/RavenMask777/BookFlow/releases/latest',
  issues: 'https://github.com/RavenMask777/BookFlow/issues',
  legacyArchive: 'https://github.com/RavenMask777/BookFlow/tree/main/old-bookflow',
  nativeSource: 'https://github.com/RavenMask777/BookFlow/tree/main/android',
  changelog: 'https://github.com/RavenMask777/BookFlow/blob/main/CHANGELOG.md',
};

export const RELEASE_METRICS = [
  { label: 'Public Release', value: 'v2.0.0', detail: 'versionCode 20000' },
  { label: 'Package Identity', value: 'app.bookflow.reader', detail: 'Same cert as v1.6.0' },
  { label: 'Network Permissions', value: '0', detail: 'Verified by aapt2 CI' },
  { label: 'Bundled Typefaces', value: '11 OFL', detail: 'Embedded WOFF2 fonts' },
];

export const CAPABILITY_MODULES: CapabilityModule[] = [
  {
    id: 'epub-core',
    number: '01',
    title: 'Streaming EPUB Core',
    modulePath: 'android/core/epub',
    headline: 'Direct streaming archive parser with zero heap bloat.',
    description:
      'Streams chapters, stylesheets, fonts, and high-resolution images directly from ZIP entries on disk without unpacking entire multi-hundred-megabyte books into WebView memory.',
    details: [
      'Guards archive paths against directory traversal and strips publisher scripts plus hidden CSS layout traps.',
      'Supports Adobe & IDPF font deobfuscation, XML namespace prefixes, and Windows backslash normalization.',
      'Precompiles term-replacement rules for millisecond multi-chapter search and modified EPUB export.',
    ],
    metricLabel: 'Heap Strategy',
    metricValue: 'On-Demand Disk Stream',
  },
  {
    id: 'typography',
    number: '02',
    title: 'Typography & CSS Alignment',
    modulePath: 'android/reader/style',
    headline: 'Respects book CSS defaults while giving exact manual override control.',
    description:
      'Inspects chapter prose CSS before applying overrides so font size, stroke weight, italic, underline, text shadow, smooth anti-aliasing, and margins match what renders on screen.',
    details: [
      '11 bundled OFL-1.1 WOFF2 reading families (Serif, Sans-Serif, Monospace) packaged offline with zero web fonts.',
      'Custom .ttf, .otf, .woff, and .woff2 font importer with memoized Base64 stylesheet caching.',
      'Independent sliders and switches for line height, paragraph spacing, letter spacing, margins, and justification.',
    ],
    metricLabel: 'Bundled Fonts',
    metricValue: '11 OFL-1.1 WOFF2',
  },
  {
    id: 'transitions',
    number: '03',
    title: 'Hardware Page Transitions',
    modulePath: 'android/reader/controller',
    headline: 'Canvas-accelerated page curls and durable anchors at 60/90 Hz.',
    description:
      'Separates smooth finger-following Canvas transitions from an isolated WebView document sandbox, preserving exact paragraph anchors across rotations, font resizes, and mode switches.',
    details: [
      'Supports Paged mode (3D Curl, Slide, Cover, Shift, Fade, Instant) and Vertical Scroll with pull-to-load boundaries.',
      '9-zone customizable tap grid, left-edge screen brightness, right-edge font scale gestures, and hardware key turns.',
      'Pre-allocated transition buffers and sampled LRU bitmap cache wired to Android onTrimMemory.',
    ],
    metricLabel: 'Min Android SDK',
    metricValue: 'API 26 (Android 8.0+)',
  },
  {
    id: 'migration',
    number: '04',
    title: 'Read-Only v1.6.0 Migration',
    modulePath: 'android/migration',
    headline: 'Upgrades directly over v1.6.0 without losing a single highlight.',
    description:
      'When installed over BookFlow v1.6.0, a read-only IndexedDB streamer reads bookflow_offline_db on https://localhost, reconstructs valid EPUB 3.0 files, and imports your entire history.',
    details: [
      'Migrates imported books, exact chapter/scroll positions, reading calendar stats, bookmarks, notes, and glossaries.',
      'Never modifies or deletes the underlying v1.6.0 IndexedDB store and rolls back cleanly on any interruption.',
      'Legally preserves the legacy React + Capacitor codebase inside old-bookflow/ for reference.',
    ],
    metricLabel: 'Upgrade Safety',
    metricValue: 'Atomic & Read-Only',
  },
];

export const SCREENSHOT_ENTRIES: ScreenshotEntry[] = [
  {
    id: 'reader-view',
    title: 'Immersive Reader & Bottom Bar',
    caption: 'Distraction-free EPUB canvas with balanced chapter title, page counter, and book percentage.',
    fileName: 'screenshots/reader-view.png',
  },
  {
    id: 'visual-options',
    title: 'Visual Typography Studio',
    caption: 'EPUB CSS alignment, smooth anti-aliasing, text shadow, weight scale, and offline font picker.',
    fileName: 'screenshots/visual-options.png',
  },
  {
    id: 'library-dark',
    title: 'Offline Library (Ocean Dark)',
    caption: 'Sampled cover cache, progress bars, favorites filter, and adaptive origami boat emblem.',
    fileName: 'screenshots/library-dark.png',
  },
  {
    id: 'library-light',
    title: 'Adaptive Material Daylight UI',
    caption: 'Dynamic Material light & dark UI presets with 8 customizable theme color tokens.',
    fileName: 'screenshots/library-light.png',
  },
];

export const CHANNEL_TABLE: ReleaseChannelRow[] = [
  {
    label: 'Public Release APK',
    value: 'app.bookflow.reader · v2.0.0 (20000)',
    note: 'R8-minified universal APK signed with the permanent release certificate; upgrades directly over v1.6.0.',
  },
  {
    label: 'Debug CI Build',
    value: 'app.bookflow.reader.debug',
    note: 'Side-by-side developer build compiled on Android CI pushes without touching your public library.',
  },
  {
    label: 'Legacy v1.x Archive',
    value: 'old-bookflow/ · v1.6.0 (10600)',
    note: 'Previous React 19 + Capacitor Android codebase preserved cleanly inside the repository archive folder.',
  },
];
