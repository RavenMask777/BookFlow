import {
  ReaderSettings,
  UiThemeColors,
  UiThemeConfig,
  UiThemeStyle,
} from '../types/bookflow';

export interface MaterialUiPreset {
  id: string;
  name: string;
  subtitle: string;
  isLight: boolean;
  colors: UiThemeColors;
}

export const UI_STYLE_OPTIONS: Array<{
  id: UiThemeStyle;
  label: string;
  description: string;
}> = [
  {
    id: 'material-you',
    label: 'Material You',
    description: 'Expressive rounded corners & soft elevation',
  },
  {
    id: 'tonal',
    label: 'Tonal M3',
    description: 'Balanced surfaces with gentle tonal depth',
  },
  {
    id: 'crisp',
    label: 'Crisp Compact',
    description: 'Sharp geometry & tight hairline dividers',
  },
];

export const MATERIAL_UI_PRESETS: MaterialUiPreset[] = [
  {
    id: 'm3-ocean-dark',
    name: 'Material Ocean',
    subtitle: 'Deep slate & sky cyan',
    isLight: false,
    colors: {
      primary: '#38BDF8',
      onPrimary: '#06131F',
      background: '#0B0C10',
      surface: '#14171F',
      surfaceCard: '#181C26',
      text: '#F1F5F9',
      textMuted: '#94A3B8',
      border: '#262B38',
    },
  },
  {
    id: 'm3-violet-dark',
    name: 'Dynamic Violet',
    subtitle: 'Material You lavender',
    isLight: false,
    colors: {
      primary: '#D0BCFF',
      onPrimary: '#381E72',
      background: '#141218',
      surface: '#1D1B20',
      surfaceCard: '#27242D',
      text: '#E6E0E9',
      textMuted: '#B8B0C2',
      border: '#3C3845',
    },
  },
  {
    id: 'm3-sage-dark',
    name: 'Botanical Sage',
    subtitle: 'Forest tonal green',
    isLight: false,
    colors: {
      primary: '#9DD696',
      onPrimary: '#0E3810',
      background: '#101410',
      surface: '#171D17',
      surfaceCard: '#202820',
      text: '#E4ECE2',
      textMuted: '#9EB39B',
      border: '#303C2F',
    },
  },
  {
    id: 'm3-terracotta-dark',
    name: 'Terracotta Clay',
    subtitle: 'Warm espresso & coral',
    isLight: false,
    colors: {
      primary: '#FFB59D',
      onPrimary: '#561F0D',
      background: '#181210',
      surface: '#221A17',
      surfaceCard: '#2D231F',
      text: '#F3E4DE',
      textMuted: '#C5ACA2',
      border: '#433530',
    },
  },
  {
    id: 'm3-sakura-dark',
    name: 'Rose Blossom',
    subtitle: 'Velvet plum & sakura',
    isLight: false,
    colors: {
      primary: '#F7B2D9',
      onPrimary: '#56163B',
      background: '#171115',
      surface: '#21191E',
      surfaceCard: '#2C2228',
      text: '#F4E4EE',
      textMuted: '#C8AEBD',
      border: '#42323C',
    },
  },
  {
    id: 'm3-indigo-light',
    name: 'Material Daylight',
    subtitle: 'Crisp white & indigo',
    isLight: true,
    colors: {
      primary: '#4F46E5',
      onPrimary: '#FFFFFF',
      background: '#F4F6FB',
      surface: '#FFFFFF',
      surfaceCard: '#ECEFF7',
      text: '#161822',
      textMuted: '#5A6174',
      border: '#D5DCE9',
    },
  },
  {
    id: 'm3-emerald-light',
    name: 'Mint Paper',
    subtitle: 'Clean teal & soft sage',
    isLight: true,
    colors: {
      primary: '#0F766E',
      onPrimary: '#FFFFFF',
      background: '#F2F7F5',
      surface: '#FFFFFF',
      surfaceCard: '#E5EFEA',
      text: '#13221E',
      textMuted: '#4C665F',
      border: '#C7DBD3',
    },
  },
  {
    id: 'm3-cream-light',
    name: 'Warm Sandstone',
    subtitle: 'M3 cream & sienna',
    isLight: true,
    colors: {
      primary: '#9A4522',
      onPrimary: '#FFFFFF',
      background: '#FAF5EE',
      surface: '#FFFDF9',
      surfaceCard: '#F2E8DC',
      text: '#271C15',
      textMuted: '#6D5C50',
      border: '#E1D2C2',
    },
  },
];

export const DEFAULT_UI_THEME: UiThemeConfig = {
  presetId: MATERIAL_UI_PRESETS[0].id,
  style: 'material-you',
  isLight: MATERIAL_UI_PRESETS[0].isLight,
  colors: { ...MATERIAL_UI_PRESETS[0].colors },
};

function parseHexRgb(hex: string): { r: number; g: number; b: number } {
  const clean = hex.replace('#', '').trim();
  const full =
    clean.length === 3
      ? clean
          .split('')
          .map((c) => c + c)
          .join('')
      : clean.padEnd(6, '0').slice(0, 6);
  const num = parseInt(full, 16);
  if (Number.isNaN(num)) return { r: 16, g: 20, b: 30 };
  return {
    r: (num >> 16) & 255,
    g: (num >> 8) & 255,
    b: num & 255,
  };
}

export function isLightHexColor(hex: string): boolean {
  const { r, g, b } = parseHexRgb(hex);
  const lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  return lum > 0.54;
}

export function pickContrastTextColor(bgHex: string): string {
  return isLightHexColor(bgHex) ? '#0B0F17' : '#FFFFFF';
}

function mixHex(hexA: string, hexB: string, weightB: number): string {
  const a = parseHexRgb(hexA);
  const b = parseHexRgb(hexB);
  const t = Math.max(0, Math.min(1, weightB));
  const r = Math.round(a.r * (1 - t) + b.r * t);
  const g = Math.round(a.g * (1 - t) + b.g * t);
  const bl = Math.round(a.b * (1 - t) + b.b * t);
  return `#${[r, g, bl].map((v) => v.toString(16).padStart(2, '0')).join('').toUpperCase()}`;
}

export function rgbaFromHex(hex: string, alpha: number): string {
  const { r, g, b } = parseHexRgb(hex);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

export function resolveUiTheme(raw?: Partial<UiThemeConfig> | null): UiThemeConfig {
  if (!raw) {
    return {
      ...DEFAULT_UI_THEME,
      colors: { ...DEFAULT_UI_THEME.colors },
    };
  }
  const style: UiThemeStyle =
    raw.style === 'tonal' || raw.style === 'crisp' || raw.style === 'material-you'
      ? raw.style
      : DEFAULT_UI_THEME.style;
  const preset =
    MATERIAL_UI_PRESETS.find((p) => p.id === raw.presetId) || MATERIAL_UI_PRESETS[0];
  const baseColors = raw.presetId === 'custom' ? DEFAULT_UI_THEME.colors : preset.colors;
  const colors: UiThemeColors = {
    primary: raw.colors?.primary || baseColors.primary,
    onPrimary: raw.colors?.onPrimary || baseColors.onPrimary,
    background: raw.colors?.background || baseColors.background,
    surface: raw.colors?.surface || baseColors.surface,
    surfaceCard: raw.colors?.surfaceCard || baseColors.surfaceCard,
    text: raw.colors?.text || baseColors.text,
    textMuted: raw.colors?.textMuted || baseColors.textMuted,
    border: raw.colors?.border || baseColors.border,
  };
  const isLight = isLightHexColor(colors.background);
  return {
    presetId: raw.presetId || preset.id,
    style,
    isLight,
    colors,
  };
}

export function buildUiThemeCssVars(theme: UiThemeConfig): Record<string, string> {
  const { colors, style, isLight } = resolveUiTheme(theme);
  const primarySoft = rgbaFromHex(colors.primary, isLight ? 0.13 : 0.16);
  const primaryBorder = rgbaFromHex(colors.primary, isLight ? 0.45 : 0.65);
  const surfaceInput = isLight
    ? mixHex(colors.surfaceCard, colors.background, 0.45)
    : mixHex(colors.surface, colors.background, 0.45);
  const hoverBg = isLight
    ? mixHex(colors.surfaceCard, colors.text, 0.06)
    : mixHex(colors.surfaceCard, '#FFFFFF', 0.08);
  const headerGlass = rgbaFromHex(colors.background, 0.88);
  const sheetGlass = rgbaFromHex(colors.surface, 0.96);

  const radiusCard =
    style === 'material-you' ? '18px' : style === 'tonal' ? '14px' : '9px';
  const radiusBtn =
    style === 'material-you' ? '14px' : style === 'tonal' ? '11px' : '7px';
  const radiusPill =
    style === 'material-you' ? '9999px' : style === 'tonal' ? '12px' : '6px';
  const elevation =
    style === 'material-you'
      ? isLight
        ? '0 10px 30px -10px rgba(15, 23, 42, 0.14)'
        : '0 14px 36px -12px rgba(0, 0, 0, 0.62)'
      : style === 'tonal'
        ? isLight
          ? '0 4px 16px -4px rgba(15, 23, 42, 0.1)'
          : '0 8px 24px -8px rgba(0, 0, 0, 0.48)'
        : 'none';

  return {
    '--ui-primary': colors.primary,
    '--ui-on-primary': colors.onPrimary,
    '--ui-primary-soft': primarySoft,
    '--ui-primary-border': primaryBorder,
    '--ui-bg': colors.background,
    '--ui-header-bg': headerGlass,
    '--ui-surface': colors.surface,
    '--ui-sheet-bg': sheetGlass,
    '--ui-surface-card': colors.surfaceCard,
    '--ui-surface-input': surfaceInput,
    '--ui-text': colors.text,
    '--ui-text-muted': colors.textMuted,
    '--ui-border': colors.border,
    '--ui-hover': hoverBg,
    '--ui-radius-card': radiusCard,
    '--ui-radius-btn': radiusBtn,
    '--ui-radius-pill': radiusPill,
    '--ui-elevation': elevation,
    // Keep Tailwind sky utility classes harmonized with the user's primary UI accent
    '--color-sky-300': mixHex(colors.primary, '#FFFFFF', 0.2),
    '--color-sky-400': colors.primary,
    '--color-sky-500': colors.primary,
    '--color-sky-600': mixHex(colors.primary, '#000000', 0.15),
  };
}

/**
 * Restores all typography overrides back to the EPUB's intended original styling
 * (centered title pages, embedded fonts, publisher CSS, neutral weights & spacing).
 */
export function resetTypographyToEpubOriginal(settings: ReaderSettings): ReaderSettings {
  return {
    ...settings,
    fontFamily: 'epub-default',
    usePublisherStyles: true,
    overrideBookColor: false,
    textAlign: 'epub-default',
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
    indentFirstLine: false,
    trimBlankLines: false,
    bionicReading: false,
    highlightFirstWord: false,
  };
}
