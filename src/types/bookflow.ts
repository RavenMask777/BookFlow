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
  hasEmbeddedFonts?: boolean;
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
  occurrenceIndex?: number;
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

export type TtsSleepTimerMode = 'off' | 'duration' | 'end-of-chapter';
export type TtsResumeAfterCallPolicy = 'auto' | 'manual';

export interface TtsSettings {
  enabled: boolean;
  showNotification: boolean;
  lockScreenControls: boolean;
  allowBackgroundPlayback: boolean;
  engineId: string;
  voiceUri: string;
  language: string;
  rate: number;
  pitch: number;
  highlightSpokenText: boolean;
  autoScrollFollow: boolean;
  resumeAfterCallPolicy: TtsResumeAfterCallPolicy;
  defaultSleepTimerMinutes: number;
  usePerBookOverrides: boolean;
}

export interface TtsBookPreferences {
  bookId: string;
  useBookOverride: boolean;
  engineId?: string;
  voiceUri?: string;
  language?: string;
  rate?: number;
  pitch?: number;
  updatedAt: number;
}

export interface TtsBookProgress {
  bookId: string;
  chapterIndex: number;
  segmentIndex: number;
  segmentId: string;
  chapterHref: string;
  snippet: string;
  updatedAt: number;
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
  ttsProgress?: TtsBookProgress[];
  ttsPrefs?: TtsBookPreferences[];
  settings: ReaderSettings;
}
