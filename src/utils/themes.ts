import { ReaderSettings, ReaderTheme, TtsSettings } from '../types/bookflow';
import { DEFAULT_UI_THEME, resolveUiTheme } from './uiThemes';

export const HIGHLIGHT_SWATCHES = [
  { id: 'sage', label: 'Sage Green', hex: '#A5C48D', textBg: 'rgba(165, 196, 141, 0.28)' },
  { id: 'amber', label: 'Amber', hex: '#F59E0B', textBg: 'rgba(245, 158, 11, 0.28)' },
  { id: 'rose', label: 'Soft Rose', hex: '#D8A2C5', textBg: 'rgba(216, 162, 197, 0.28)' },
  { id: 'slate', label: 'Slate Gray', hex: '#94A3B8', textBg: 'rgba(148, 163, 184, 0.26)' },
  { id: 'sky', label: 'Sky Blue', hex: '#38BDF8', textBg: 'rgba(56, 189, 248, 0.28)' },
] as const;

export const PRESET_THEMES: ReaderTheme[] = [
  {
    id: 'starry-night',
    name: 'Starry Night',
    isDark: true,
    bgColor: '#07080B',
    textColor: '#D6DAE2',
    accentColor: '#38BDF8',
    footerColor: '#7B8291',
    surfaceColor: '#13161E',
    borderColor: '#252A36',
    texture: 'starry',
    textureOpacity: 1,
  },
  {
    id: 'oled-black',
    name: 'OLED Pitch',
    isDark: true,
    bgColor: '#000000',
    textColor: '#C8CDD6',
    accentColor: '#60A5FA',
    footerColor: '#6B7280',
    surfaceColor: '#111114',
    borderColor: '#222228',
    texture: 'none',
    textureOpacity: 0,
  },
  {
    id: 'obsidian-slate',
    name: 'Obsidian',
    isDark: true,
    bgColor: '#161922',
    textColor: '#E2E6EE',
    accentColor: '#38BDF8',
    footerColor: '#8B95A8',
    surfaceColor: '#1E2330',
    borderColor: '#2D3446',
    texture: 'none',
    textureOpacity: 0,
  },
  {
    id: 'warm-sepia',
    name: 'Warm Sepia',
    isDark: false,
    bgColor: '#F3EAD7',
    textColor: '#3B2F23',
    accentColor: '#B45309',
    footerColor: '#7A6855',
    surfaceColor: '#FAF3E5',
    borderColor: '#DFD2BA',
    texture: 'paper',
    textureOpacity: 0.9,
  },
  {
    id: 'parchment',
    name: 'Parchment',
    isDark: false,
    bgColor: '#EAE1CE',
    textColor: '#2C241B',
    accentColor: '#0369A1',
    footerColor: '#6E6253',
    surfaceColor: '#F4EDE0',
    borderColor: '#D6CBB4',
    texture: 'paper',
    textureOpacity: 1,
  },
  {
    id: 'crisp-paper',
    name: 'Crisp Daylight',
    isDark: false,
    bgColor: '#FAFAFA',
    textColor: '#18181B',
    accentColor: '#2563EB',
    footerColor: '#71717A',
    surfaceColor: '#FFFFFF',
    borderColor: '#E4E4E7',
    texture: 'none',
    textureOpacity: 0,
  },
  {
    id: 'forest-sage',
    name: 'Forest Sage',
    isDark: false,
    bgColor: '#DCE6DC',
    textColor: '#1D2B20',
    accentColor: '#15803D',
    footerColor: '#526856',
    surfaceColor: '#E7EFE7',
    borderColor: '#C2D3C2',
    texture: 'paper',
    textureOpacity: 0.7,
  },
];

export const DEFAULT_READER_SETTINGS: ReaderSettings = {
  readingMode: 'vertical',
  pageAnimation: 'curl',
  animationSpeedMs: 320,
  fontFamily: 'epub-default',
  fontSize: 18,
  fontScale: 1,
  fontWeight: 400,
  fontWeightBold: false,
  fontItalic: false,
  fontUnderline: false,
  textShadow: false,
  hyphenation: false,
  lineHeight: 1.7,
  paragraphSpacing: 1.15,
  letterSpacing: 0,
  textAlign: 'epub-default',
  marginX: 26,
  marginY: 36,
  marginLeft: 26,
  marginRight: 26,
  marginTop: 36,
  marginBottom: 36,
  twoColumnOnWide: false,
  fullScreenOnRead: true,
  hideNotificationPanel: true,
  themeId: 'starry-night',
  customThemes: [],
  customFonts: [],
  backgroundTextureOpacity: 0.85,
  backgroundTextureBlur: 0,
  applyBgToLibrary: false,
  usePublisherStyles: true,
  overrideBookColor: false,
  invertImageInDarkMode: false,
  transparentImageBackground: true,
  defaultHighlightStyle: 'fill',
  defaultHighlightColor: '#38BDF8',
  preferredLookupApp: 'google',
  indentFirstLine: false,
  trimBlankLines: false,
  readingRuler: false,
  readingRulerStyle: 'band',
  readingRulerHeight: 62,
  readingRulerOpacity: 0.25,
  bionicReading: false,
  highlightFirstWord: false,
  bluelightFilter: 0,
  screenDimmer: 0,
  leftEdgeBrightness: true,
  rightEdgeFontSize: true,
  autoScrollEnabled: false,
  autoScrollSpeed: 3,
  tapZones: [
    'default',
    'default',
    'default',
    'default',
    'default',
    'default',
    'default',
    'default',
    'default',
  ],
  contextMenuActions: [
    'copy',
    'highlight',
    'note',
    'dict',
    'translate',
    'google',
    'wikipedia',
    'replace',
    'claude',
    'chatgpt',
    'gemini',
    'grok',
    'share',
  ],
  tts: {
    engineId: 'browser-default',
    voiceId: '',
    language: 'auto',
    rate: 1,
    pitch: 1,
    volume: 1,
    highlightEnabled: true,
    highlightMode: 'sentence',
    autoScroll: true,
    resumeBehavior: 'resume',
    sleepTimerMinutes: 0,
    sleepMode: 'off',
    useBookPreferences: true,
  },
  statusBar: {
    visible: true,
    position: 'bottom',
    showBatteryTime: true,
    use12Hour: true,
    showProgress: true,
    showChapterPages: true,
    showTotalPages: false,
    showChapterName: true,
    align: 'center',
    fontSize: 11,
    margin: 12,
    tapLeftAction: 'bookInfo',
    tapRightAction: 'bookmarks',
  },
  uiTheme: DEFAULT_UI_THEME,
};

export function resolveActiveTheme(settings: ReaderSettings): ReaderTheme {
  const allThemes = [...PRESET_THEMES, ...settings.customThemes];
  return allThemes.find((t) => t.id === settings.themeId) || PRESET_THEMES[0];
}

function clampNumber(val: unknown, min: number, max: number, fallback: number): number {
  if (typeof val !== 'number' || !Number.isFinite(val)) return fallback;
  return Math.min(max, Math.max(min, val));
}

export function sanitizeReaderSettings(
  raw?: Partial<ReaderSettings> | null
): ReaderSettings {
  if (!raw || typeof raw !== 'object') {
    return {
      ...DEFAULT_READER_SETTINGS,
      statusBar: { ...DEFAULT_READER_SETTINGS.statusBar },
      uiTheme: resolveUiTheme(DEFAULT_READER_SETTINGS.uiTheme),
    };
  }

  const d = DEFAULT_READER_SETTINGS;
  const rawTapZones = raw.tapZones;
  const tapZones =
    Array.isArray(rawTapZones) && rawTapZones.length === 9 ? rawTapZones : d.tapZones;

  const rawActions = raw.contextMenuActions;
  const contextMenuActions =
    Array.isArray(rawActions) && rawActions.length > 0
      ? rawActions
      : d.contextMenuActions;

  const isLegacyUnmigrated = typeof raw.usePublisherStyles !== 'boolean';
  const fontFamily =
    !raw.fontFamily ||
    typeof raw.fontFamily !== 'string' ||
    (isLegacyUnmigrated && raw.fontFamily === 'Plus Jakarta Sans')
      ? d.fontFamily
      : raw.fontFamily;

  const rawStatus =
    raw.statusBar && typeof raw.statusBar === 'object' ? raw.statusBar : undefined;

  return {
    ...d,
    ...raw,
    hideNotificationPanel:
      typeof raw.hideNotificationPanel === 'boolean'
        ? raw.hideNotificationPanel
        : d.hideNotificationPanel,
    readingMode: raw.readingMode === 'paged' ? 'paged' : 'vertical',
    pageAnimation:
      raw.pageAnimation === 'curl' ||
      raw.pageAnimation === 'slide' ||
      raw.pageAnimation === 'cover' ||
      raw.pageAnimation === 'fade' ||
      raw.pageAnimation === 'shift' ||
      raw.pageAnimation === 'instant'
        ? raw.pageAnimation
        : d.pageAnimation,
    textAlign:
      raw.textAlign === 'epub-default' ||
      raw.textAlign === 'left' ||
      raw.textAlign === 'center' ||
      raw.textAlign === 'right' ||
      raw.textAlign === 'justify'
        ? raw.textAlign
        : d.textAlign,
    fontFamily,
    fontSize: Math.round(clampNumber(raw.fontSize, 10, 36, d.fontSize)),
    fontScale: clampNumber(raw.fontScale, 0.7, 2.0, d.fontScale),
    ...(() => {
      const legacyFallbackWeight = raw.fontWeightBold === true ? 700 : d.fontWeight;
      const sanitizedWeight =
        Math.round(clampNumber(raw.fontWeight, 300, 800, legacyFallbackWeight) / 100) * 100;
      return {
        fontWeight: sanitizedWeight,
        fontWeightBold:
          typeof raw.fontWeight === 'number' && Number.isFinite(raw.fontWeight)
            ? sanitizedWeight >= 600
            : Boolean(raw.fontWeightBold ?? sanitizedWeight >= 600),
      };
    })(),
    lineHeight: clampNumber(raw.lineHeight, 1.0, 3.0, d.lineHeight),
    paragraphSpacing: clampNumber(raw.paragraphSpacing, 0, 3.0, d.paragraphSpacing),
    letterSpacing: clampNumber(raw.letterSpacing, -0.05, 0.5, d.letterSpacing),
    marginX: clampNumber(raw.marginX, 0, 96, d.marginX),
    marginY: clampNumber(raw.marginY, 0, 96, d.marginY),
    marginLeft: clampNumber(raw.marginLeft, 0, 96, d.marginLeft),
    marginRight: clampNumber(raw.marginRight, 0, 96, d.marginRight),
    marginTop: clampNumber(raw.marginTop, 0, 96, d.marginTop),
    marginBottom: clampNumber(raw.marginBottom, 0, 96, d.marginBottom),
    animationSpeedMs: Math.round(clampNumber(raw.animationSpeedMs, 80, 1000, d.animationSpeedMs)),
    backgroundTextureOpacity: clampNumber(
      raw.backgroundTextureOpacity,
      0,
      1,
      d.backgroundTextureOpacity
    ),
    backgroundTextureBlur: clampNumber(raw.backgroundTextureBlur, 0, 24, d.backgroundTextureBlur),
    readingRulerHeight: clampNumber(raw.readingRulerHeight, 20, 140, d.readingRulerHeight),
    readingRulerOpacity: clampNumber(raw.readingRulerOpacity, 0.05, 0.95, d.readingRulerOpacity),
    bluelightFilter: clampNumber(raw.bluelightFilter, 0, 60, d.bluelightFilter),
    screenDimmer: clampNumber(raw.screenDimmer, 0, 70, d.screenDimmer),
    autoScrollSpeed: Math.round(clampNumber(raw.autoScrollSpeed, 1, 10, d.autoScrollSpeed)),
    tapZones,
    contextMenuActions,
    customFonts: Array.isArray(raw.customFonts) ? raw.customFonts : d.customFonts,
    customThemes: Array.isArray(raw.customThemes) ? raw.customThemes : d.customThemes,
    statusBar: {
      ...d.statusBar,
      ...(rawStatus || {}),
      position: rawStatus?.position === 'top' ? 'top' : 'bottom',
      align:
        rawStatus?.align === 'left' ||
        rawStatus?.align === 'right' ||
        rawStatus?.align === 'center'
          ? rawStatus.align
          : d.statusBar.align,
      fontSize: Math.round(clampNumber(rawStatus?.fontSize, 8, 18, d.statusBar.fontSize)),
      margin: Math.round(clampNumber(rawStatus?.margin, 0, 48, d.statusBar.margin)),
    },
    tts: sanitizeTtsSettings(raw.tts),
    uiTheme: resolveUiTheme(raw.uiTheme),
  };
}

export function sanitizeTtsSettings(raw?: Partial<TtsSettings> | null): TtsSettings {
  const d = DEFAULT_READER_SETTINGS.tts;
  if (!raw || typeof raw !== 'object') {
    return { ...d };
  }
  const rate = clampNumber(raw.rate, 0.5, 3, d.rate);
  const pitch = clampNumber(raw.pitch, 0.5, 2, d.pitch);
  const volume = clampNumber(raw.volume, 0, 1, d.volume);
  const sleepTimerMinutes = Math.round(clampNumber(raw.sleepTimerMinutes, 0, 240, d.sleepTimerMinutes));
  return {
    engineId:
      typeof raw.engineId === 'string' && raw.engineId.trim() ? raw.engineId.trim() : d.engineId,
    voiceId: typeof raw.voiceId === 'string' ? raw.voiceId : d.voiceId,
    language:
      typeof raw.language === 'string' && raw.language.trim() ? raw.language.trim() : d.language,
    rate: Number(rate.toFixed(2)),
    pitch: Number(pitch.toFixed(2)),
    volume: Number(volume.toFixed(2)),
    highlightEnabled:
      typeof raw.highlightEnabled === 'boolean' ? raw.highlightEnabled : d.highlightEnabled,
    highlightMode: raw.highlightMode === 'paragraph' ? 'paragraph' : 'sentence',
    autoScroll: typeof raw.autoScroll === 'boolean' ? raw.autoScroll : d.autoScroll,
    resumeBehavior: raw.resumeBehavior === 'chapter-start' ? 'chapter-start' : 'resume',
    sleepTimerMinutes,
    sleepMode:
      raw.sleepMode === 'duration' || raw.sleepMode === 'chapter-end' ? raw.sleepMode : 'off',
    useBookPreferences:
      typeof raw.useBookPreferences === 'boolean' ? raw.useBookPreferences : d.useBookPreferences,
  };
}
