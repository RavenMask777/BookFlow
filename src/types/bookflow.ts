export type ReadingMode = 'vertical' | 'paged';
export type PageAnimation = 'curl' | 'slide' | 'cover' | 'fade' | 'shift' | 'instant';
export type TextAlignMode = 'epub-default' | 'left' | 'center' | 'right' | 'justify';
export type UiThemeStyle = 'material-you' | 'tonal' | 'crisp';
export type HighlightStyle = 'fill' | 'underline' | 'strike' | 'wavy';
export type TextureMode = 'none' | 'starry' | 'paper' | 'custom';
export type PreferredLookupApp = 'share' | 'google' | 'gemini' | 'chatgpt' | 'claude' | 'grok';
export type StatusBarTapAction = 'none' | 'bookInfo' | 'bookmarks' | 'toc';
export type ReadingRulerStyle = 'band' | 'underline' | 'spotlight' | 'classic';
export type TapZoneAction =
  | 'default'
  | 'none'
  | 'nextPage'
  | 'prevPage'
  | 'toggleChrome'
  | 'nextChapter'
  | 'prevChapter'
  | 'bookmarks'
  | 'toc'
  | 'options'
  | 'tts';

export type ContextMenuActionId =
  | 'copy'
  | 'highlight'
  | 'note'
  | 'dict'
  | 'translate'
  | 'google'
  | 'wikipedia'
  | 'replace'
  | 'claude'
  | 'chatgpt'
  | 'gemini'
  | 'grok'
  | 'share';

export interface CustomFontAsset {
  id: string;
  name: string;
  dataUrl: string;
}

export interface ReaderTheme {
  id: string;
  name: string;
  isDark: boolean;
  bgColor: string;
  textColor: string;
  accentColor: string;
  footerColor: string;
  surfaceColor: string;
  borderColor: string;
  texture: TextureMode;
  textureOpacity: number;
  customBgImage?: string;
  isCustom?: boolean;
}

export interface BookRecord {
  id: string;
  title: string;
  author: string;
  description: string;
  coverUrl: string;
  chapterCount: number;
  totalWords: number;
  totalChars?: number;
  fileSizeBytes?: number;
  addedAt: number;
  lastReadAt: number;
  isSample?: boolean;
  category?: string;
  series?: string;
  tags?: string[];
  language?: string;
  embeddedCss?: string;
  epubFontFamilies?: string[];
}

export interface BookStats {
  bookId: string;
  readingSeconds: number;
  lastWpm: number;
  isFavorite: boolean;
  rating: number; // 0..5
  dailySeconds: Record<string, number>; // YYYY-MM-DD -> seconds
}

export interface ChapterData {
  id: string; // `${bookId}::${index}`
  bookId: string;
  index: number;
  href: string;
  title: string;
  htmlContent: string;
  plainText: string;
  wordCount: number;
}

export interface BookImageAsset {
  id: string;
  bookId: string;
  chapterIndex: number;
  chapterTitle: string;
  href: string;
  fileName: string;
  mimeType: string;
  dataUrl: string;
  blob?: Blob;
  byteSize?: number;
  width?: number;
  height?: number;
}

export interface ReadingProgress {
  bookId: string;
  chapterIndex: number;
  scrollRatio: number;
  pageIndex: number;
  totalPagesInChapter: number;
  overallPercent: number;
  updatedAt: number;
}

export interface AnnotationItem {
  id: string;
  bookId: string;
  chapterIndex: number;
  quote: string;
  noteText: string;
  style: HighlightStyle;
  color: string;
  highlightAllTerm: boolean;
  attachedImageId?: string;
  attachedImageDataUrl?: string;
  createdAt: number;
  updatedAt: number;
}

export interface BookmarkItem {
  id: string;
  bookId: string;
  chapterIndex: number;
  chapterTitle: string;
  snippet: string;
  scrollRatio: number;
  createdAt: number;
}

export interface GlossaryRule {
  id: string;
  bookId: string;
  findText: string;
  replaceText: string;
  matchCase: boolean;
  wholeWord: boolean;
  enabled: boolean;
  createdAt: number;
}

export interface StatusBarSettings {
  visible: boolean;
  position: 'top' | 'bottom';
  showBatteryTime: boolean;
  use12Hour: boolean;
  showProgress: boolean;
  showChapterPages: boolean;
  showTotalPages: boolean;
  showChapterName: boolean;
  align: 'left' | 'center' | 'right';
  fontSize: number;
  margin: number;
  tapLeftAction: StatusBarTapAction;
  tapRightAction: StatusBarTapAction;
}

export interface UiThemeColors {
  primary: string;
  onPrimary: string;
  background: string;
  surface: string;
  surfaceCard: string;
  text: string;
  textMuted: string;
  border: string;
}

export interface UiThemeConfig {
  presetId: string;
  style: UiThemeStyle;
  isLight: boolean;
  colors: UiThemeColors;
}

export interface ReaderSettings {
  readingMode: ReadingMode;
  pageAnimation: PageAnimation;
  animationSpeedMs: number;
  fontFamily: string;
  fontSize: number;
  fontScale: number;
  fontWeight: number;
  fontWeightBold: boolean;
  fontItalic: boolean;
  fontUnderline: boolean;
  textShadow: boolean;
  hyphenation: boolean;
  lineHeight: number;
  paragraphSpacing: number;
  letterSpacing: number;
  textAlign: TextAlignMode;
  marginX: number;
  marginY: number;
  marginLeft: number;
  marginRight: number;
  marginTop: number;
  marginBottom: number;
  twoColumnOnWide: boolean;
  fullScreenOnRead: boolean;
  hideNotificationPanel: boolean;
  themeId: string;
  customThemes: ReaderTheme[];
  customFonts: CustomFontAsset[];
  backgroundTextureOpacity: number;
  backgroundTextureBlur: number;
  applyBgToLibrary: boolean;
  usePublisherStyles: boolean;
  overrideBookColor: boolean;
  invertImageInDarkMode: boolean;
  transparentImageBackground: boolean;
  defaultHighlightStyle: HighlightStyle;
  defaultHighlightColor: string;
  preferredLookupApp: PreferredLookupApp;
  indentFirstLine: boolean;
  trimBlankLines: boolean;
  readingRuler: boolean;
  readingRulerStyle: ReadingRulerStyle;
  readingRulerHeight: number;
  readingRulerOpacity: number;
  bionicReading: boolean;
  highlightFirstWord: boolean;
  bluelightFilter: number; // 0..60
  screenDimmer: number; // 0..70
  leftEdgeBrightness: boolean;
  rightEdgeFontSize: boolean;
  autoScrollEnabled: boolean;
  autoScrollSpeed: number; // 1..10
  tapZones: TapZoneAction[]; // 9-grid (3x3 row-major)
  contextMenuActions: ContextMenuActionId[];
  statusBar: StatusBarSettings;
  uiTheme: UiThemeConfig;
  tts: TtsSettings;
}

export interface BookBackupPayload {
  version: number;
  exportedAt: number;
  progress: ReadingProgress[];
  annotations: AnnotationItem[];
  bookmarks: BookmarkItem[];
  glossary: GlossaryRule[];
  stats?: BookStats[];
  settings: ReaderSettings;
  ttsPrefs?: TtsBookPreferences[];
  ttsProgress?: TtsProgress[];
}

/* ------------------------------------------------------------------ */
/* Text-to-Speech                                                      */
/* ------------------------------------------------------------------ */

export type TtsHighlightMode = 'sentence' | 'paragraph';
export type TtsResumeBehavior = 'resume' | 'chapter-start';
export type TtsSleepMode = 'off' | 'duration' | 'chapter-end';

/** Global TTS defaults, stored inside ReaderSettings and edited only from the TTS tab. */
export interface TtsSettings {
  /** Engine id: a native Android TTS engine package, or 'browser-default'. */
  engineId: string;
  /** Voice id within the engine; '' means "engine default voice". */
  voiceId: string;
  /** 'auto' follows the EPUB declared language, otherwise a BCP-47 tag. */
  language: string;
  rate: number;
  pitch: number;
  volume: number;
  highlightEnabled: boolean;
  highlightMode: TtsHighlightMode;
  autoScroll: boolean;
  resumeBehavior: TtsResumeBehavior;
  sleepTimerMinutes: number;
  sleepMode: TtsSleepMode;
  /** When true the book uses its own saved preferences instead of these defaults. */
  useBookPreferences: boolean;
}

/** Per-book narration preferences (separate from visual reading progress). */
export interface TtsBookPreferences {
  bookId: string;
  engineId: string;
  voiceId: string;
  language: string;
  rate: number;
  pitch: number;
  updatedAt: number;
}

/** Per-book narration position. Block/sentence indices, never a global char offset. */
export interface TtsProgress {
  bookId: string;
  chapterIndex: number;
  blockIndex: number;
  sentenceIndex: number;
  totalBlocks: number;
  updatedAt: number;
}
