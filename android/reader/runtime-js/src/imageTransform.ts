export type ImageRenderMode = 'original' | 'dim_white' | 'knockout_edges' | 'mono_ink';

export interface PixelImageStats {
  isTextLikeLightBg: boolean;
  isTextLikeDarkBg: boolean;
  borderWhiteRatio: number;
  borderDarkRatio: number;
  isColorIllustration?: boolean;
  colorfulRatio?: number;
}

export interface ImageTransformOptions {
  transparentImageBackground: boolean;
  invertImageInDarkMode: boolean;
  isDarkTheme: boolean;
  imageRenderMode?: ImageRenderMode;
  imageWhiteDimPercent?: number;
}

const WHITE_DIM_STEPS = 16;

/**
 * Computes a 17-point highlight-only exposure curve (0..1) for SVG <feComponentTransfer>.
 * Shadows and midtones stay 1:1 while bright whites lower smoothly by dimPercent (0..60%).
 */
export function computeWhiteDimCurve(dimPercent: number): number[] {
  const dim = Math.max(0, Math.min(60, Number.isFinite(dimPercent) ? dimPercent : 0)) / 100;
  const ceiling = 1 - dim * 0.6;
  const knee = Math.min(0.78, ceiling - 0.08);
  const out: number[] = [];
  for (let i = 0; i <= WHITE_DIM_STEPS; i++) {
    const x = i / WHITE_DIM_STEPS;
    out.push(
      x <= knee || dim <= 0
        ? +x.toFixed(3)
        : +(knee + ((x - knee) / (1 - knee)) * (ceiling - knee)).toFixed(3)
    );
  }
  return out;
}

export function resolveEffectiveImageMode(options: ImageTransformOptions): ImageRenderMode {
  const explicit = options.imageRenderMode;
  if (
    explicit === 'original' ||
    explicit === 'dim_white' ||
    explicit === 'knockout_edges' ||
    explicit === 'mono_ink'
  ) {
    return explicit;
  }
  if (options.transparentImageBackground) return 'knockout_edges';
  if (options.isDarkTheme && options.invertImageInDarkMode) return 'mono_ink';
  return 'original';
}

const EMPTY_STATS: PixelImageStats = {
  isTextLikeLightBg: false,
  isTextLikeDarkBg: false,
  borderWhiteRatio: 0,
  borderDarkRatio: 0,
  isColorIllustration: false,
  colorfulRatio: 0,
};

/**
 * Classifies whether an RGBA buffer is a paper callout/B&W page or a colorful illustration.
 */
export function classifyTextLikeImagePixels(
  data: Uint8ClampedArray,
  width: number,
  height: number
): PixelImageStats {
  if (width < 4 || height < 4 || data.length < width * height * 4) return EMPTY_STATS;

  let bN = 0, bW = 0, bD = 0, midC = 0, anyC = 0, tot = 0;
  const sX = Math.max(1, (width / 64) | 0);
  const sY = Math.max(1, (height / 64) | 0);
  const pX = Math.max(2, (width * 0.04) | 0);
  const pY = Math.max(2, (height * 0.04) | 0);

  for (let y = 0; y < height; y += sY) {
    for (let x = 0; x < width; x += sX) {
      const i = (y * width + x) * 4;
      if (data[i + 3] < 20) continue;
      const r = data[i], g = data[i + 1], b = data[i + 2];
      const maxC = Math.max(r, g, b);
      const chroma = maxC - Math.min(r, g, b);
      const sat = maxC ? chroma / maxC : 0;
      const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;
      tot++;
      if (sat > 0.22 && luma > 45 && luma < 225) midC++;
      if (chroma >= 24 && sat >= 0.16 && luma > 25 && luma < 245) anyC++;
      if (x < pX || x >= width - pX || y < pY || y >= height - pY) {
        bN++;
        if (luma >= 218 && (sat <= 0.16 || chroma <= 16)) bW++;
        else if (luma <= 36 && (sat <= 0.25 || chroma <= 18)) bD++;
      }
    }
  }

  if (!bN || !tot) return EMPTY_STATS;
  const borderWhiteRatio = bW / bN;
  const borderDarkRatio = bD / bN;
  const colorfulAreaRatio = midC / tot;
  const colorfulRatio = anyC / tot;
  return {
    isTextLikeLightBg: borderWhiteRatio >= 0.78 && colorfulAreaRatio < 0.35,
    isTextLikeDarkBg: borderDarkRatio >= 0.78 && colorfulAreaRatio < 0.35,
    borderWhiteRatio,
    borderDarkRatio,
    isColorIllustration: colorfulRatio >= 0.08,
    colorfulRatio,
  };
}

export function shouldTransparentizeForStats(stats: PixelImageStats): boolean {
  return stats.isTextLikeLightBg;
}

/**
 * Legacy global transform kept for contract tests & monochrome text cards.
 */
export function transformTextImagePixels(
  src: Uint8ClampedArray,
  options: { targetDarkBg: boolean; transparentBg: boolean; sourceBgMode: 'light' }
): Uint8ClampedArray {
  const out = new Uint8ClampedArray(src.length);
  for (let i = 0; i < src.length; i += 4) {
    let r = src[i];
    let g = src[i + 1];
    let b = src[i + 2];
    const a = src[i + 3];
    if (a === 0) continue;

    const maxC = Math.max(r, g, b);
    const minC = Math.min(r, g, b);
    const chroma = maxC - minC;
    const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;
    const distFromWhite = Math.max(255 - r, 255 - g, 255 - b);
    let newAlpha = a;

    if (options.transparentBg) {
      if (distFromWhite <= 22 && chroma <= 22) newAlpha = 0;
      else if (distFromWhite < 85 && chroma < 40) {
        newAlpha = Math.round(a * Math.min(1, Math.max(0, (distFromWhite - 22) / 63)));
      }
    }
    if (options.targetDarkBg && newAlpha > 0) {
      if (chroma < 32) {
        const bright = Math.round(135 + Math.min(1, Math.max(0, (235 - luma) / 215)) * 106);
        r = bright;
        g = bright + 2;
        b = Math.min(255, bright + 6);
      } else if (luma < 90) {
        r = Math.min(255, Math.round(r * 1.28 + 18));
        g = Math.min(255, Math.round(g * 1.28));
        b = Math.min(255, Math.round(b * 1.28));
      }
    }
    out[i] = r;
    out[i + 1] = g;
    out[i + 2] = b;
    out[i + 3] = newAlpha;
  }
  return out;
}

/**
 * Border-seeded flood-fill white knockout (N1-3).
 * Removes only near-white background pixels connected to the 4 outer edges, so interior
 * whites (eyes, shirts, teeth) and dark hair/linework remain 100% opaque and untouched.
 */
export function floodFillBorderWhiteKnockout(
  src: Uint8ClampedArray,
  width: number,
  height: number,
  options: { targetDarkBg: boolean; liftMonochromeInk: boolean }
): Uint8ClampedArray {
  const out = new Uint8ClampedArray(src);
  const total = width * height;
  if (width < 2 || height < 2 || src.length < total * 4) return out;

  const isBg = (p: number): boolean => {
    const i = p * 4;
    const a = src[i + 3];
    if (a < 20) return true;
    const r = src[i];
    const g = src[i + 1];
    const b = src[i + 2];
    const maxC = Math.max(r, g, b);
    const minC = Math.min(r, g, b);
    return 255 - minC <= 32 && maxC - minC <= 24;
  };

  const visited = new Uint8Array(total);
  const stack = new Int32Array(total);
  let sp = 0;
  const push = (p: number) => {
    if (!visited[p] && isBg(p)) {
      visited[p] = 1;
      stack[sp++] = p;
    }
  };

  for (let x = 0; x < width; x++) {
    push(x);
    push((height - 1) * width + x);
  }
  for (let y = 1; y < height - 1; y++) {
    push(y * width);
    push(y * width + width - 1);
  }

  while (sp > 0) {
    const p = stack[--sp];
    out[p * 4 + 3] = 0;
    const x = p % width;
    if (x > 0) push(p - 1);
    if (x + 1 < width) push(p + 1);
    if (p >= width) push(p - width);
    if (p + width < total) push(p + width);
  }

  // Soft 1px feather on pixels bordering knocked-out area + optional ink lift for B&W only
  for (let p = 0; p < total; p++) {
    const i = p * 4;
    const a = out[i + 3];
    if (a === 0) continue;
    const r = out[i];
    const g = out[i + 1];
    const b = out[i + 2];
    const chroma = Math.max(r, g, b) - Math.min(r, g, b);
    const distW = 255 - Math.min(r, g, b);
    if (distW < 70 && chroma < 32) {
      const x = p % width;
      const touchesBg =
        (x > 0 && visited[p - 1]) ||
        (x + 1 < width && visited[p + 1]) ||
        (p >= width && visited[p - width]) ||
        (p + width < total && visited[p + width]);
      if (touchesBg) {
        out[i + 3] = Math.round(a * Math.min(1, Math.max(0.15, distW / 70)));
      }
    }
    if (options.targetDarkBg && options.liftMonochromeInk && chroma < 28) {
      const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;
      const bright = Math.round(135 + Math.min(1, Math.max(0, (235 - luma) / 215)) * 106);
      out[i] = bright;
      out[i + 1] = bright + 2;
      out[i + 2] = Math.min(255, bright + 6);
    }
  }
  return out;
}

/**
 * Luminance/chroma-to-alpha knockout for monochrome & accent text-like cards (BUG-IMG-1).
 * Clears enclosed neutral-white counters (e.g. inside O/D/P/R/A/B) that border flood-fill
 * cannot reach, feathers neutral anti-aliased fringes, and preserves saturated accent hues.
 */
export function knockoutTextLikeLightBgPixels(
  src: Uint8ClampedArray,
  width: number,
  height: number,
  options: { targetDarkBg: boolean }
): Uint8ClampedArray {
  const out = new Uint8ClampedArray(src.length);
  const total = width * height;
  if (width < 1 || height < 1 || src.length < total * 4) {
    out.set(src);
    return out;
  }

  for (let i = 0; i < total * 4; i += 4) {
    const a = src[i + 3];
    if (a < 20) continue;

    let r = src[i];
    let g = src[i + 1];
    let b = src[i + 2];
    const maxC = Math.max(r, g, b);
    const minC = Math.min(r, g, b);
    const chroma = maxC - minC;
    const distW = 255 - minC;
    const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;

    let newA = a;
    if (distW <= 32 && chroma <= 24) {
      newA = 0;
    } else if (distW < 92 && chroma < 36) {
      const t = Math.min(1, Math.max(0, (distW - 32) / 60));
      newA = Math.round(a * t);
    }

    if (newA === 0) continue;

    if (options.targetDarkBg) {
      if (chroma < 28) {
        const inkT = Math.min(1, Math.max(0, (225 - luma) / 215));
        const bright = Math.round(145 + inkT * 90);
        r = bright;
        g = bright + 1;
        b = Math.min(238, bright + 3);
      } else if (luma < 85) {
        r = Math.min(255, Math.round(r * 1.24 + 16));
        g = Math.min(255, Math.round(g * 1.24));
        b = Math.min(255, Math.round(b * 1.24));
      }
    }

    out[i] = r;
    out[i + 1] = g;
    out[i + 2] = b;
    out[i + 3] = newA;
  }
  return out;
}

const MAX_CACHE_ENTRIES = 24;
const MAX_CACHE_CHARS = 12 * 1024 * 1024;
const processedImageCache = new Map<string, string>();
const statsCache = new Map<string, number>();
let processedImageCacheChars = 0;

function revokeIfBlobUrl(val: string): void {
  if (val.startsWith('blob:') && typeof URL !== 'undefined' && typeof URL.revokeObjectURL === 'function') {
    try { URL.revokeObjectURL(val); } catch { /* ignore */ }
  }
}

export function setProcessedImageCacheEntry(key: string, value: string): void {
  const existing = processedImageCache.get(key);
  if (existing !== undefined) {
    processedImageCacheChars = Math.max(0, processedImageCacheChars - existing.length);
    if (existing !== value) revokeIfBlobUrl(existing);
    processedImageCache.delete(key);
  }
  if (value.length > MAX_CACHE_CHARS) return;
  while (
    processedImageCache.size >= MAX_CACHE_ENTRIES ||
    (processedImageCacheChars + value.length > MAX_CACHE_CHARS && processedImageCache.size > 0)
  ) {
    const oldestKey = processedImageCache.keys().next().value;
    if (oldestKey === undefined) break;
    const oldestVal = processedImageCache.get(oldestKey) || '';
    processedImageCache.delete(oldestKey);
    revokeIfBlobUrl(oldestVal);
    processedImageCacheChars = Math.max(0, processedImageCacheChars - oldestVal.length);
  }
  processedImageCache.set(key, value);
  processedImageCacheChars += value.length;
}

export function getProcessedImageCacheStats(): { entries: number; totalChars: number } {
  return { entries: processedImageCache.size, totalChars: processedImageCacheChars };
}

export function clearProcessedImageCache(): void {
  for (const val of processedImageCache.values()) revokeIfBlobUrl(val);
  processedImageCache.clear();
  statsCache.clear();
  processedImageCacheChars = 0;
}

function fnv1aHash(str: string): string {
  let h = 0x811c9dc5;
  for (let i = 0; i < str.length; i++) h = Math.imul(h ^ str.charCodeAt(i), 0x01000193);
  return (h >>> 0).toString(36);
}

export function computeImageCacheKey(src: string, options: ImageTransformOptions): string {
  return `${options.isDarkTheme ? 'D' : 'L'}_${resolveEffectiveImageMode(options)}_${options.imageWhiteDimPercent ?? 0}_${fnv1aHash(src)}_${src.length}`;
}

export function shouldSkipImageSrc(src: string): boolean {
  return !src || /^data:image\/svg\+xml/i.test(src) || /\.svg(?:[?#].*)?$/i.test(src);
}

function canvasToPreferredUrl(canvas: HTMLCanvasElement): Promise<string> {
  if (typeof canvas.toBlob === 'function' && typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function') {
    return new Promise((r) => canvas.toBlob((b) => r(b ? URL.createObjectURL(b) : canvas.toDataURL('image/png')), 'image/png'));
  }
  return Promise.resolve(canvas.toDataURL('image/png'));
}

export async function processImageSrcForReader(
  src: string,
  options: ImageTransformOptions
): Promise<{ src: string; mode: 'original' | 'transparent-text' | 'css-invert' | 'dim-white' | 'mono-blend' }> {
  const mode = resolveEffectiveImageMode(options);
  const fallback = () => ({ src, mode: (options.isDarkTheme && (options.imageWhiteDimPercent ?? 0) > 0 ? 'dim-white' : 'original') as 'dim-white' | 'original' });
  if (!src || mode === 'original' || shouldSkipImageSrc(src)) return { src, mode: 'original' };
  if (mode === 'dim_white') return { src, mode: (options.imageWhiteDimPercent ?? 35) > 0 ? 'dim-white' : 'original' };

  const cacheKey = computeImageCacheKey(src, options);
  if (mode === 'knockout_edges') {
    const cached = processedImageCache.get(cacheKey);
    if (cached !== undefined) {
      processedImageCache.delete(cacheKey);
      processedImageCache.set(cacheKey, cached);
      return { src: cached, mode: 'transparent-text' };
    }
  }
  if (typeof document === 'undefined' || typeof Image === 'undefined') return { src, mode: 'original' };

  try {
    const img = await loadImageEl(src);
    const w = img.naturalWidth, h = img.naturalHeight;
    if (w < 8 || h < 8 || w > 2400 || h > 2400 || w * h > 4_000_000) return fallback();

    const sKey = `${fnv1aHash(src)}_${w}x${h}`;
    let flags = statsCache.get(sKey);
    if (flags === undefined) {
      const pw = Math.min(w, 64), ph = Math.min(h, 64);
      const pc = document.createElement('canvas');
      pc.width = pw; pc.height = ph;
      const pctx = pc.getContext('2d', { willReadFrequently: true });
      if (!pctx) return { src, mode: 'original' };
      pctx.drawImage(img, 0, 0, pw, ph);
      const st = classifyTextLikeImagePixels(pctx.getImageData(0, 0, pw, ph).data, pw, ph);
      flags = (st.isTextLikeLightBg ? 1 : 0) | (st.isColorIllustration ? 2 : 0);
      if (statsCache.size >= 128) statsCache.clear();
      statsCache.set(sKey, flags);
    }

    const isColor = (flags & 2) !== 0;
    if (mode === 'mono_ink') return isColor ? fallback() : { src, mode: 'mono-blend' };
    if ((flags & 1) === 0) return fallback();

    const canvas = document.createElement('canvas');
    canvas.width = w; canvas.height = h;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    if (!ctx) return { src, mode: 'original' };
    ctx.drawImage(img, 0, 0);
    const imgData = ctx.getImageData(0, 0, w, h);
    const transformed = isColor
      ? floodFillBorderWhiteKnockout(imgData.data, w, h, { targetDarkBg: options.isDarkTheme, liftMonochromeInk: false })
      : knockoutTextLikeLightBgPixels(imgData.data, w, h, { targetDarkBg: options.isDarkTheme });
    imgData.data.set(transformed);
    ctx.putImageData(imgData, 0, 0);
    const outUrl = await canvasToPreferredUrl(canvas);
    setProcessedImageCacheEntry(cacheKey, outUrl);
    return { src: outUrl, mode: 'transparent-text' };
  } catch {
    return { src, mode: 'original' };
  }
}

export function isUiOverlayImage(el: HTMLImageElement): boolean {
  try {
    const cs = window.getComputedStyle(el);
    if (cs.position === 'absolute' || cs.position === 'fixed' || cs.pointerEvents === 'none') {
      return true;
    }
  } catch {
    // Ignore style lookup errors in non-DOM test stubs
  }
  return false;
}

export function isDarkMonochromeColorStr(raw: string): boolean {
  const s = (raw || '').trim().toLowerCase();
  if (!s || s === 'none' || s === 'transparent' || s === 'currentcolor' || s.startsWith('url(')) return false;
  if (s === 'black') return true;
  const h3 = s.match(/^#([0-9a-f])([0-9a-f])([0-9a-f])$/);
  if (h3) {
    const r = parseInt(h3[1] + h3[1], 16);
    const g = parseInt(h3[2] + h3[2], 16);
    const b = parseInt(h3[3] + h3[3], 16);
    return Math.max(r, g, b) - Math.min(r, g, b) <= 18 && 0.2126 * r + 0.7152 * g + 0.0722 * b < 48;
  }
  const h6 = s.match(/^#([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})?$/);
  if (h6) {
    const r = parseInt(h6[1], 16);
    const g = parseInt(h6[2], 16);
    const b = parseInt(h6[3], 16);
    const a = h6[4] ? parseInt(h6[4], 16) : 255;
    return a >= 180 && Math.max(r, g, b) - Math.min(r, g, b) <= 18 && 0.2126 * r + 0.7152 * g + 0.0722 * b < 48;
  }
  const rgb = s.match(/^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)(?:\s*,\s*([\d.]+))?\s*\)$/);
  if (rgb) {
    const r = +rgb[1];
    const g = +rgb[2];
    const b = +rgb[3];
    const a = rgb[4] === undefined ? 1 : +rgb[4];
    return a >= 0.7 && Math.max(r, g, b) - Math.min(r, g, b) <= 18 && 0.2126 * r + 0.7152 * g + 0.0722 * b < 48;
  }
  return false;
}

function isNonNeutralColorStr(raw: string): boolean {
  const s = (raw || '').trim().toLowerCase();
  if (!s || s === 'none' || s === 'transparent' || s === 'currentcolor' || s.startsWith('url(')) return false;
  if (s === 'black' || s === 'white') return false;
  const h3 = s.match(/^#([0-9a-f])([0-9a-f])([0-9a-f])$/);
  if (h3) {
    const r = parseInt(h3[1] + h3[1], 16);
    const g = parseInt(h3[2] + h3[2], 16);
    const b = parseInt(h3[3] + h3[3], 16);
    return Math.max(r, g, b) - Math.min(r, g, b) > 22;
  }
  const h6 = s.match(/^#([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})/);
  if (h6) {
    const r = parseInt(h6[1], 16);
    const g = parseInt(h6[2], 16);
    const b = parseInt(h6[3], 16);
    return Math.max(r, g, b) - Math.min(r, g, b) > 22;
  }
  const rgb = s.match(/^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/);
  if (rgb) {
    return Math.max(+rgb[1], +rgb[2], +rgb[3]) - Math.min(+rgb[1], +rgb[2], +rgb[3]) > 22;
  }
  return true;
}

function adaptInlineSvgsForTheme(wrapper: HTMLElement, isDark: boolean): void {
  wrapper.querySelectorAll('svg').forEach((svg) => {
    if (svg.closest('.bf-is-cover, .bf-cover-page')) return;
    // Restore original fill/stroke attributes first so Light/Sepia always recover exact publisher ink
    svg.querySelectorAll('[data-bf-orig-fill],[data-bf-orig-stroke]').forEach((el) => {
      const of = el.getAttribute('data-bf-orig-fill');
      const os = el.getAttribute('data-bf-orig-stroke');
      if (of !== null) { el.setAttribute('fill', of); el.removeAttribute('data-bf-orig-fill'); }
      if (os !== null) { el.setAttribute('stroke', os); el.removeAttribute('data-bf-orig-stroke'); }
    });
    if (!isDark) return;
    // Skip SVGs with embedded raster images, gradients, currentColor usage, or any colorful shapes
    if (svg.querySelector('image, linearGradient, radialGradient')) return;
    const shapes = svg.querySelectorAll('path, circle, ellipse, rect, polygon, polyline, line, text');
    if (!shapes.length) return;
    let hasDarkPaint = false;
    let hasCurrentColor = false;
    let hasColor = false;
    let hasLargeRectBackdrop = false;
    const vb = (svg.getAttribute('viewBox') || '').trim().split(/[\s,]+/).map(Number);
    const vbW = vb.length === 4 && vb[2] > 0 ? vb[2] : 0;
    const vbH = vb.length === 4 && vb[3] > 0 ? vb[3] : 0;
    shapes.forEach((el) => {
      const f = (el.getAttribute('fill') || '').trim();
      const st = (el.getAttribute('stroke') || '').trim();
      if (f.toLowerCase() === 'currentcolor' || st.toLowerCase() === 'currentcolor') hasCurrentColor = true;
      if (isNonNeutralColorStr(f) || isNonNeutralColorStr(st)) hasColor = true;
      if (isDarkMonochromeColorStr(f) || isDarkMonochromeColorStr(st)) hasDarkPaint = true;
      if (el.tagName.toLowerCase() === 'rect' && f && f.toLowerCase() !== 'none' && vbW > 0 && vbH > 0) {
        const rw = parseFloat(el.getAttribute('width') || '0');
        const rh = parseFloat(el.getAttribute('height') || '0');
        if (rw >= vbW * 0.6 && rh >= vbH * 0.6) hasLargeRectBackdrop = true;
      }
    });
    if (!hasDarkPaint || hasCurrentColor || hasColor || hasLargeRectBackdrop) return;
    shapes.forEach((el) => {
      const f = el.getAttribute('fill');
      if (f && isDarkMonochromeColorStr(f)) {
        el.setAttribute('data-bf-orig-fill', f);
        el.setAttribute('fill', 'currentColor');
      }
      const st = el.getAttribute('stroke');
      if (st && isDarkMonochromeColorStr(st)) {
        el.setAttribute('data-bf-orig-stroke', st);
        el.setAttribute('stroke', 'currentColor');
      }
    });
  });
}

function loadImageEl(src: string): Promise<HTMLImageElement> {
  return new Promise<HTMLImageElement>((res, rej) => {
    const el = new Image();
    if (/^https?:/i.test(src)) el.crossOrigin = 'anonymous';
    el.onload = () => res(el);
    el.onerror = rej;
    el.src = src;
  });
}

async function isMonochromeDarkSvgImg(url: string): Promise<boolean> {
  if (typeof document === 'undefined' || typeof Image === 'undefined') return false;
  try {
    const img = await loadImageEl(url);
    const nw = img.naturalWidth || img.width || 128;
    const nh = img.naturalHeight || img.height || 128;
    if (nw <= 0 || nh <= 0) return false;
    const scale = Math.min(1, 128 / Math.max(nw, nh));
    const w = Math.max(1, Math.round(nw * scale));
    const h = Math.max(1, Math.round(nh * scale));
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) return false;
    ctx.drawImage(img, 0, 0, w, h);
    const data = ctx.getImageData(0, 0, w, h).data;
    let visible = 0;
    let darkNeutral = 0;
    let colorful = 0;
    for (let i = 0; i < data.length; i += 4) {
      const a = data[i + 3];
      if (a < 32) continue;
      visible++;
      const r = data[i];
      const g = data[i + 1];
      const b = data[i + 2];
      const chroma = Math.max(r, g, b) - Math.min(r, g, b);
      const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;
      if (chroma > 28) colorful++;
      else if (luma < 96) darkNeutral++;
    }
    return visible > 0 && colorful / visible < 0.05 && darkNeutral / visible > 0.70;
  } catch {
    return false;
  }
}

let activeProcessGeneration = 0;

export function processInlineImagesInContainer(
  wrapper: HTMLElement,
  options: ImageTransformOptions,
  onCompleted?: () => void
): void {
  const gen = ++activeProcessGeneration;
  adaptInlineSvgsForTheme(wrapper, Boolean(options.isDarkTheme));
  const imgs = wrapper.querySelectorAll('img');
  if (!imgs.length) return;
  const mode = resolveEffectiveImageMode(options);
  const needsWork = mode !== 'original';
  let pending = 0;
  const clearAttrs = (el: HTMLImageElement) => ['invert', 'processed', 'img'].forEach((k) => el.removeAttribute(`data-bf-${k}`));

  imgs.forEach((imgEl) => {
    if (!imgEl.hasAttribute('decoding')) imgEl.decoding = 'async';
    if (imgEl.getAttribute('data-bf-cover') === 'true' || imgEl.closest('.bf-cover-page')) return clearAttrs(imgEl);
    const origSrc = imgEl.getAttribute('data-bf-orig-src') || imgEl.getAttribute('src') || '';
    if (!origSrc) return;
    if (!imgEl.hasAttribute('data-bf-orig-src')) imgEl.setAttribute('data-bf-orig-src', origSrc);
    const reset = () => { if (imgEl.getAttribute('src') !== origSrc) imgEl.setAttribute('src', origSrc); clearAttrs(imgEl); };
    // Never dim, blend, or knock out absolutely positioned / pointer-events:none UI mascots (preserves drop-shadow & alpha)
    if (!needsWork || isUiOverlayImage(imgEl)) return reset();
    const isSvg = shouldSkipImageSrc(origSrc);
    const rSrc = imgEl.dataset.bfResolvedUrl || imgEl.currentSrc || imgEl.src || origSrc;
    if (rSrc && !rSrc.startsWith('data:image/png') && !rSrc.startsWith('blob:')) imgEl.dataset.bfResolvedUrl = rSrc;
    if (isSvg) {
      reset();
      if (options.isDarkTheme) {
        pending++;
        isMonochromeDarkSvgImg(imgEl.dataset.bfResolvedUrl || origSrc)
          .then((isMonoDark) => {
            if (gen !== activeProcessGeneration || !wrapper.contains(imgEl)) return;
            if (isMonoDark) imgEl.setAttribute('data-bf-img', 'mono-dark');
            else if (mode === 'dim_white' && (options.imageWhiteDimPercent ?? 35) > 0) imgEl.setAttribute('data-bf-img', 'dim');
          })
          .finally(() => {
            if (--pending === 0 && gen === activeProcessGeneration && onCompleted) onCompleted();
          });
      }
      return;
    }
    if (mode === 'dim_white') {
      reset();
      if ((options.imageWhiteDimPercent ?? 35) > 0) imgEl.setAttribute('data-bf-img', 'dim');
      return;
    }
    pending++;
    processImageSrcForReader(imgEl.dataset.bfResolvedUrl || origSrc, options)
      .then((res) => {
        if (gen !== activeProcessGeneration || !wrapper.contains(imgEl)) return;
        clearAttrs(imgEl);
        if (res.mode === 'transparent-text') {
          imgEl.setAttribute('data-bf-processed', 'transparent');
          imgEl.setAttribute('src', res.src);
        } else {
          if (imgEl.getAttribute('src') !== origSrc) imgEl.setAttribute('src', origSrc);
          if (res.mode === 'dim-white') imgEl.setAttribute('data-bf-img', 'dim');
          else if (res.mode === 'mono-blend') imgEl.setAttribute('data-bf-img', options.isDarkTheme ? 'mono-dark' : 'mono-light');
          else if (res.mode === 'css-invert') imgEl.setAttribute('data-bf-invert', 'true');
        }
      })
      .finally(() => {
        if (--pending === 0 && gen === activeProcessGeneration && onCompleted) onCompleted();
      });
  });
}
