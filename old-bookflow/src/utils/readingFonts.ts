import { BookRecord, CustomFontAsset } from '../types/bookflow';

export type ReadingFontCategory = 'sans' | 'serif' | 'rounded';

export interface ReadingFontPreset {
  family: string;
  category: ReadingFontCategory;
  categoryLabel: 'Sans-serif' | 'Serif' | 'Rounded';
  description: string;
  cssStack: string;
  supportedWeights: number[];
  preferredWeight: 400 | 500;
  googleFontsQuery?: string;
}

export const DEFAULT_FALLBACK_FONT_FAMILY = 'Helvetica';

export const HELVETICA_CSS_STACK =
  "'Helvetica Neue', Helvetica, 'Liberation Sans', 'Nimbus Sans', Arial, 'Noto Sans', sans-serif";

const MULTILINGUAL_SANS_FALLBACK =
  "'Helvetica Neue', Helvetica, 'Noto Sans', 'Noto Sans CJK SC', 'Noto Sans CJK JP', 'Noto Sans CJK KR', sans-serif";

const MULTILINGUAL_SERIF_FALLBACK =
  "'Noto Serif', Georgia, 'Noto Serif CJK SC', 'Noto Serif CJK JP', serif";

export const READING_FONT_SAMPLE_PARAGRAPH =
  'Quiet light fell across the open page as sentences flowed smoothly, balancing crisp proportions and calm rhythm for hours of comfortable reading.';

export const READING_FONT_CARD_SNIPPET =
  'Balanced letterforms for long reading — Aa Bb Gg 123';

export const CURATED_READING_FONTS: ReadingFontPreset[] = [
  // A. Sans-serif fonts (12)
  {
    family: 'Helvetica',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Clean, familiar, balanced, and highly readable default',
    cssStack: HELVETICA_CSS_STACK,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
  },
  {
    family: 'Inter',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Excellent screen readability with balanced letterforms',
    cssStack: `'Inter', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Inter:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Roboto',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Comfortable, familiar Android-style typography',
    cssStack: `'Roboto', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Roboto:ital,wght@0,400;0,500;0,700;1,400;1,700',
  },
  {
    family: 'Noto Sans',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Well-balanced with broad multilingual coverage',
    cssStack: `'Noto Sans', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Noto+Sans:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Open Sans',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Friendly letterforms and comfortable spacing',
    cssStack: `'Open Sans', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Open+Sans:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Lato',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Soft, approachable appearance with good readability',
    cssStack: `'Lato', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Lato:ital,wght@0,400;0,700;1,400;1,700',
  },
  {
    family: 'Source Sans 3',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Designed for clear reading across screen sizes',
    cssStack: `'Source Sans 3', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Source+Sans+3:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Nunito Sans',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Slightly rounded appearance with comfortable proportions',
    cssStack: `'Nunito Sans', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Nunito+Sans:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Atkinson Hyperlegible',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'High character distinction for effortless legibility',
    cssStack: `'Atkinson Hyperlegible', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Atkinson+Hyperlegible:ital,wght@0,400;0,700;1,400;1,700',
  },
  {
    family: 'IBM Plex Sans',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Clear, structured, and crisp editorial proportions',
    cssStack: `'IBM Plex Sans', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'IBM+Plex+Sans:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Work Sans',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Clean and comfortable for long digital sessions',
    cssStack: `'Work Sans', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Work+Sans:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Manrope',
    category: 'sans',
    categoryLabel: 'Sans-serif',
    description: 'Modern, smooth, and moderately rounded stems',
    cssStack: `'Manrope', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Manrope:wght@400;500;600;700',
  },

  // B. Serif fonts (10)
  {
    family: 'Literata',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Crafted specifically for comfortable digital e-book reading',
    cssStack: `'Literata', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Literata:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Source Serif 4',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Excellent screen legibility with balanced serif details',
    cssStack: `'Source Serif 4', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Source+Serif+4:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Lora',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Soft, brushed curves built for long-form prose',
    cssStack: `'Lora', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Lora:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Merriweather',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Sturdy strokes and open letterforms for mobile displays',
    cssStack: `'Merriweather', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Merriweather:ital,wght@0,400;0,700;1,400;1,700',
  },
  {
    family: 'Noto Serif',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Balanced book proportions with wide script support',
    cssStack: `'Noto Serif', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Noto+Serif:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Libre Baskerville',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Traditional print-inspired book appearance',
    cssStack: `'Libre Baskerville', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Libre+Baskerville:ital,wght@0,400;0,700;1,400',
  },
  {
    family: 'Crimson Pro',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Warm, literary serif with smooth stroke rhythm',
    cssStack: `'Crimson Pro', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Crimson+Pro:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Charter',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Comfortable proportions & classic book typography',
    cssStack: `Charter, 'Bitstream Charter', 'Sitka Text', 'Source Serif 4', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 700],
    preferredWeight: 400,
  },
  {
    family: 'Bitter',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Sturdy slab-serif strokes with strong screen presence',
    cssStack: `'Bitter', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Bitter:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'EB Garamond',
    category: 'serif',
    categoryLabel: 'Serif',
    description: 'Classic literary book face with refined proportions',
    cssStack: `'EB Garamond', ${MULTILINGUAL_SERIF_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 500,
    googleFontsQuery: 'EB+Garamond:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },

  // C. Rounded and soft fonts (5)
  {
    family: 'Nunito',
    category: 'rounded',
    categoryLabel: 'Rounded',
    description: 'Rounded terminals and friendly open letterforms',
    cssStack: `'Nunito', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Nunito:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Quicksand',
    category: 'rounded',
    categoryLabel: 'Rounded',
    description: 'Soft geometric curves for a lighter visual feel',
    cssStack: `'Quicksand', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 500,
    googleFontsQuery: 'Quicksand:wght@400;500;600;700',
  },
  {
    family: 'Rubik',
    category: 'rounded',
    categoryLabel: 'Rounded',
    description: 'Slightly rounded corners with sturdy readable strokes',
    cssStack: `'Rubik', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Rubik:ital,wght@0,400;0,500;0,600;0,700;1,400;1,700',
  },
  {
    family: 'Varela Round',
    category: 'rounded',
    categoryLabel: 'Rounded',
    description: 'Smooth, even-stroke rounded typography',
    cssStack: `'Varela Round', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400],
    preferredWeight: 400,
    googleFontsQuery: 'Varela+Round:wght@400',
  },
  {
    family: 'Comfortaa',
    category: 'rounded',
    categoryLabel: 'Rounded',
    description: 'Soft rounded geometry for gentle reading rhythm',
    cssStack: `'Comfortaa', ${MULTILINGUAL_SANS_FALLBACK}`,
    supportedWeights: [400, 500, 600, 700],
    preferredWeight: 400,
    googleFontsQuery: 'Comfortaa:wght@400;500;600;700',
  },
];

const PRESET_BY_KEY = new Map<string, ReadingFontPreset>(
  CURATED_READING_FONTS.map((preset) => [preset.family.toLowerCase(), preset])
);

export function findCuratedReadingFont(family?: string | null): ReadingFontPreset | undefined {
  if (!family) return undefined;
  return PRESET_BY_KEY.get(family.trim().toLowerCase());
}

/**
 * Checks whether a CSS blob actually embeds real binary font data (@font-face with url("data:..."))
 * rather than merely declaring generic CSS `font-family` properties or missing font paths.
 */
export function cssContainsEmbeddedFontData(embeddedCss?: string): boolean {
  if (!embeddedCss || !embeddedCss.trim()) return false;
  return /@font-face\s*\{[^}]*src\s*:[^}]*url\(\s*["']?data:(?:font\/|application\/(?:font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(
    embeddedCss
  );
}

/**
 * Distinguishes EPUBs with genuine embedded font files from EPUBs that only declare
 * CSS `font-family` rules without bundling any real font binary.
 */
export function bookHasRealEmbeddedFonts(
  book?: Pick<BookRecord, 'hasEmbeddedFonts' | 'embeddedCss' | 'epubFontFamilies'> | null
): boolean {
  if (!book) return false;
  if (typeof book.hasEmbeddedFonts === 'boolean') {
    return book.hasEmbeddedFonts;
  }
  // Legacy IndexedDB books imported before `hasEmbeddedFonts` was persisted:
  return cssContainsEmbeddedFontData(book.embeddedCss);
}

export interface ResolvedFontSelection {
  activeFontStack: string | null;
  isForced: boolean;
  appliedDefaultHelvetica: boolean;
  displayLabel: string;
  preset?: ReadingFontPreset;
  familyToLoad: string | null;
}

/**
 * Resolves the effective CSS font-family stack for a book & user settings:
 * - Preserves EPUB embedded fonts when `fontFamily === 'epub-default'`, publisher CSS is enabled,
 *   and the EPUB genuinely embeds font files.
 * - Automatically falls back to Helvetica (with crisp sans-serif fallback) whenever an EPUB
 *   has no real embedded font files (even if its CSS declares generic `font-family` rules).
 * - Applies explicit user-chosen curated, custom, or device fonts seamlessly across chapters.
 */
export function resolveEffectiveFontSelection(params: {
  fontFamily?: string | null;
  usePublisherStyles: boolean;
  bookHasEmbeddedFonts: boolean;
  customFonts: CustomFontAsset[];
}): ResolvedFontSelection {
  const rawFamily = (params.fontFamily || 'epub-default').trim();

  if (!rawFamily || rawFamily === 'epub-default') {
    if (params.bookHasEmbeddedFonts && params.usePublisherStyles) {
      return {
        activeFontStack: null,
        isForced: false,
        appliedDefaultHelvetica: false,
        displayLabel: 'EPUB Original',
        familyToLoad: null,
      };
    }
    const helveticaPreset = findCuratedReadingFont(DEFAULT_FALLBACK_FONT_FAMILY);
    return {
      activeFontStack: HELVETICA_CSS_STACK,
      isForced: true,
      appliedDefaultHelvetica: true,
      displayLabel: 'Helvetica (Default)',
      preset: helveticaPreset,
      familyToLoad: null,
    };
  }

  const customMatch = params.customFonts.find((cf) => cf.id === rawFamily);
  if (customMatch) {
    return {
      activeFontStack: `"BF_${customMatch.id}", ${MULTILINGUAL_SANS_FALLBACK}`,
      isForced: true,
      appliedDefaultHelvetica: false,
      displayLabel: customMatch.name,
      familyToLoad: null,
    };
  }

  const preset = findCuratedReadingFont(rawFamily);
  if (preset) {
    return {
      activeFontStack: preset.cssStack,
      isForced: true,
      appliedDefaultHelvetica: preset.family === DEFAULT_FALLBACK_FONT_FAMILY,
      displayLabel: preset.family,
      preset,
      familyToLoad: preset.googleFontsQuery ? preset.family : null,
    };
  }

  const cleanFamily = rawFamily.replace(/["\\]/g, '').trim();
  return {
    activeFontStack: `"${cleanFamily}", ${MULTILINGUAL_SANS_FALLBACK}`,
    isForced: true,
    appliedDefaultHelvetica: cleanFamily.toLowerCase() === 'helvetica',
    displayLabel: cleanFamily,
    familyToLoad: null,
  };
}

/**
 * Resolves the safest non-synthesized body font weight for the active typeface.
 * - Never auto-picks Thin (100), ExtraLight (200), or Light (300) as a default.
 * - Avoids synthetic faux-weights when a curated font ships discrete weight files.
 */
export function resolveEffectiveBodyWeight(params: {
  requestedWeight?: number;
  fontWeightBold?: boolean;
  preset?: ReadingFontPreset;
}): {
  effectiveWeight: number;
  hasCustomWeight: boolean;
  isNativeWeight: boolean;
} {
  const raw =
    typeof params.requestedWeight === 'number' && Number.isFinite(params.requestedWeight)
      ? Math.round(params.requestedWeight / 100) * 100
      : params.fontWeightBold
        ? 700
        : 400;

  // Guard main reading text against ultra-thin automatic weights (< 300 -> 400)
  const clamped = Math.min(800, Math.max(300, raw));
  const supported = params.preset?.supportedWeights;

  if (!supported || supported.length === 0) {
    return {
      effectiveWeight: clamped,
      hasCustomWeight: clamped !== 400,
      isNativeWeight: false,
    };
  }

  // If the font natively has this exact weight, use it directly with zero synthesis
  if (supported.includes(clamped)) {
    return {
      effectiveWeight: clamped,
      hasCustomWeight: clamped !== 400,
      isNativeWeight: true,
    };
  }

  // Avoid faux-medium/faux-light/over-heavy synthesis: pick nearest native weight without going below 400
  if (clamped < 600) {
    const nativeComfort = supported.includes(400) ? 400 : supported[0];
    return {
      effectiveWeight: nativeComfort,
      hasCustomWeight: nativeComfort !== 400,
      isNativeWeight: true,
    };
  }

  // User explicitly requested Bold (>= 600): pick highest native bold weight if available (e.g. 700),
  // falling back to 700 only for single-weight faces when user specifically turns Bold on.
  const boldCandidates = supported.filter((w) => w >= 600);
  if (boldCandidates.length > 0) {
    const exactOrClosestBold = boldCandidates.reduce((best, cur) =>
      Math.abs(cur - clamped) < Math.abs(best - clamped) ? cur : best
    );
    return {
      effectiveWeight: exactOrClosestBold,
      hasCustomWeight: true,
      isNativeWeight: true,
    };
  }

  return {
    effectiveWeight: clamped,
    hasCustomWeight: true,
    isNativeWeight: false,
  };
}

// Persistent singleton font loader cache across chapter turns (zero redundant reloads / flicker)
const injectedStylesheetKeys = new Set<string>();
const fontLoadPromiseCache = new Map<string, Promise<void>>();

export function buildGoogleFontsUrlForPresets(presets: ReadingFontPreset[]): string | null {
  const queries = presets
    .map((p) => p.googleFontsQuery)
    .filter((q): q is string => Boolean(q));
  if (queries.length === 0) return null;
  const familyParams = queries.map((q) => `family=${q}`).join('&');
  return `https://fonts.googleapis.com/css2?${familyParams}&display=swap`;
}

function injectFontStylesheetOnce(key: string, href: string): void {
  if (typeof document === 'undefined' || !document.head) return;
  if (injectedStylesheetKeys.has(key)) return;
  const existing = document.getElementById(`bf-gfont-${key}`);
  if (existing) {
    injectedStylesheetKeys.add(key);
    return;
  }
  injectedStylesheetKeys.add(key);
  const link = document.createElement('link');
  link.id = `bf-gfont-${key}`;
  link.rel = 'stylesheet';
  link.href = href;
  document.head.appendChild(link);
}

/**
 * Loads a single curated reading font CSS + FontFace glyphs once and caches forever across chapters.
 */
export async function ensureReadingFontLoaded(family?: string | null): Promise<void> {
  if (typeof document === 'undefined' || !family) return;
  const preset = findCuratedReadingFont(family);
  if (!preset || !preset.googleFontsQuery) return;

  const cacheKey = preset.family.toLowerCase();
  const cached = fontLoadPromiseCache.get(cacheKey);
  if (cached) return cached;

  const p = (async () => {
    const url = buildGoogleFontsUrlForPresets([preset]);
    if (url) {
      injectFontStylesheetOnce(cacheKey.replace(/[^a-z0-9]+/g, '-'), url);
    }
    if (document.fonts && typeof document.fonts.load === 'function') {
      const loadWeights = preset.supportedWeights.includes(500) ? ['400', '500'] : ['400'];
      await Promise.allSettled(
        loadWeights.map((w) => document.fonts.load(`${w} 18px "${preset.family}"`))
      );
    }
  })();

  fontLoadPromiseCache.set(cacheKey, p);
  return p;
}

/**
 * Batch-injects the compact CSS2 stylesheet for a font category (`sans`, `serif`, `rounded`) once
 * so font picker comparison cards display every font in its actual typeface without redundant requests.
 */
export function ensureCategoryFontsStylesheetLoaded(category: ReadingFontCategory | 'all'): void {
  if (typeof document === 'undefined') return;
  const categories: ReadingFontCategory[] =
    category === 'all' ? ['sans', 'serif', 'rounded'] : [category];

  for (const cat of categories) {
    const presets = CURATED_READING_FONTS.filter((f) => f.category === cat && f.googleFontsQuery);
    const url = buildGoogleFontsUrlForPresets(presets);
    if (url) {
      injectFontStylesheetOnce(`cat-${cat}`, url);
    }
  }
}
