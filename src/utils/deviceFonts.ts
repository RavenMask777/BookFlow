export interface DeviceFontEntry {
  family: string;
  source: 'local-api' | 'system-probe' | 'epub' | 'custom';
}

const COMMON_DEVICE_FONT_CANDIDATES = [
  'Roboto',
  'Roboto Serif',
  'Roboto Slab',
  'Roboto Mono',
  'Noto Sans',
  'Noto Serif',
  'Noto Sans CJK KR',
  'Noto Sans CJK JP',
  'Noto Sans CJK SC',
  'Droid Sans',
  'Droid Serif',
  'Droid Sans Mono',
  'Georgia',
  'Palatino',
  'Palatino Linotype',
  'Book Antiqua',
  'Garamond',
  'Bookerly',
  'Literata',
  'Times New Roman',
  'Baskerville',
  'Cambria',
  'Charter',
  'Iowan Old Style',
  'Helvetica Neue',
  'Helvetica',
  'Arial',
  'Verdana',
  'Trebuchet MS',
  'Segoe UI',
  'SF Pro Text',
  'New York',
  'Inter',
  'Ubuntu',
  'Liberation Serif',
  'Liberation Sans',
  'Liberation Mono',
  'DejaVu Serif',
  'DejaVu Sans',
  'DejaVu Sans Mono',
  'Courier New',
  'Cutive Mono',
  'Malgun Gothic',
  'NanumGothic',
  'NanumMyeongjo',
  'Apple SD Gothic Neo',
  'PingFang SC',
  'Hiragino Mincho ProN',
];

/**
 * Probes which common OS/device fonts actually exist in the current browser/WebView
 * by comparing rendered text widths against monospace/sans-serif/serif fallbacks.
 */
export function probeInstalledDeviceFonts(): DeviceFontEntry[] {
  if (typeof document === 'undefined') return [];

  const canvas = document.createElement('canvas');
  const ctx = canvas.getContext('2d');
  if (!ctx) return [];

  const testString = 'mmmmmmmmmmlli12345WW@@';
  const testSize = '48px';
  const baseFonts = ['monospace', 'sans-serif', 'serif'] as const;
  const baseWidths = baseFonts.map((base) => {
    ctx.font = `${testSize} ${base}`;
    return ctx.measureText(testString).width;
  });

  const detected: DeviceFontEntry[] = [];
  for (const candidate of COMMON_DEVICE_FONT_CANDIDATES) {
    let matches = false;
    for (let i = 0; i < baseFonts.length; i++) {
      ctx.font = `${testSize} "${candidate}", ${baseFonts[i]}`;
      if (Math.abs(ctx.measureText(testString).width - baseWidths[i]) > 0.25) {
        matches = true;
        break;
      }
    }
    if (matches) {
      detected.push({ family: candidate, source: 'system-probe' });
    }
  }

  return detected;
}

export function supportsLocalFontAccessApi(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof (window as Window & { queryLocalFonts?: () => Promise<Array<{ family: string }>> })
      .queryLocalFonts === 'function'
  );
}

/**
 * Uses the Chromium Local Font Access API (`window.queryLocalFonts()`) when available,
 * falling back cleanly to Canvas system font metric probing.
 */
export async function enumerateDeviceFonts(
  epubFontFamilies: string[] = []
): Promise<DeviceFontEntry[]> {
  const seen = new Set<string>();
  const entries: DeviceFontEntry[] = [];

  for (const fam of epubFontFamilies) {
    const clean = fam.trim();
    if (clean && !seen.has(clean.toLowerCase())) {
      seen.add(clean.toLowerCase());
      entries.push({ family: clean, source: 'epub' });
    }
  }

  if (supportsLocalFontAccessApi()) {
    try {
      const api = (
        window as unknown as { queryLocalFonts: () => Promise<Array<{ family: string }>> }
      ).queryLocalFonts;
      const fonts = await api();
      for (const f of fonts) {
        const clean = (f.family || '').trim();
        if (clean && !seen.has(clean.toLowerCase())) {
          seen.add(clean.toLowerCase());
          entries.push({ family: clean, source: 'local-api' });
        }
      }
    } catch {
      // User hasn't granted permission or running in WebView; fall back to system probe
    }
  }

  for (const probed of probeInstalledDeviceFonts()) {
    if (!seen.has(probed.family.toLowerCase())) {
      seen.add(probed.family.toLowerCase());
      entries.push(probed);
    }
  }

  return entries;
}
