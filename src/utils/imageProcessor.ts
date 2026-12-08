export interface PixelImageStats {
  isTextLikeLightBg: boolean;
  isTextLikeDarkBg: boolean;
  borderWhiteRatio: number;
  borderDarkRatio: number;
}

/**
 * Classifies whether an RGBA pixel buffer looks like a text/callout/diagram card on
 * uniform paper (white or black) vs a full illustration or photograph.
 */
export function classifyTextLikeImagePixels(
  data: Uint8ClampedArray,
  width: number,
  height: number
): PixelImageStats {
  if (width < 4 || height < 4 || data.length < width * height * 4) {
    return {
      isTextLikeLightBg: false,
      isTextLikeDarkBg: false,
      borderWhiteRatio: 0,
      borderDarkRatio: 0,
    };
  }

  let borderSamples = 0;
  let borderWhite = 0;
  let borderDark = 0;
  let midtoneColorful = 0;
  let totalSamples = 0;

  const stepX = Math.max(1, Math.floor(width / 64));
  const stepY = Math.max(1, Math.floor(height / 64));
  const borderPadX = Math.max(2, Math.floor(width * 0.04));
  const borderPadY = Math.max(2, Math.floor(height * 0.04));

  for (let y = 0; y < height; y += stepY) {
    for (let x = 0; x < width; x += stepX) {
      const idx = (y * width + x) * 4;
      const r = data[idx];
      const g = data[idx + 1];
      const b = data[idx + 2];
      const a = data[idx + 3];
      if (a < 20) continue;

      const maxC = Math.max(r, g, b);
      const minC = Math.min(r, g, b);
      const sat = maxC === 0 ? 0 : (maxC - minC) / maxC;
      const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;

      totalSamples++;
      if (sat > 0.22 && luma > 45 && luma < 225) {
        midtoneColorful++;
      }

      const isBorder =
        x < borderPadX || x >= width - borderPadX || y < borderPadY || y >= height - borderPadY;
      if (isBorder) {
        borderSamples++;
        if (luma >= 218 && sat <= 0.16) {
          borderWhite++;
        } else if (luma <= 36 && sat <= 0.22) {
          borderDark++;
        }
      }
    }
  }

  if (borderSamples === 0 || totalSamples === 0) {
    return {
      isTextLikeLightBg: false,
      isTextLikeDarkBg: false,
      borderWhiteRatio: 0,
      borderDarkRatio: 0,
    };
  }

  const borderWhiteRatio = borderWhite / borderSamples;
  const borderDarkRatio = borderDark / borderSamples;
  const colorfulAreaRatio = midtoneColorful / totalSamples;

  // Text-like cards (e.g. black/red lettering on white sheet) have predominantly uniform white
  // borders (>=78%) and low continuous colorful photo coverage (<35%).
  const isTextLikeLightBg = borderWhiteRatio >= 0.78 && colorfulAreaRatio < 0.35;
  const isTextLikeDarkBg = borderDarkRatio >= 0.78 && colorfulAreaRatio < 0.35;

  return {
    isTextLikeLightBg,
    isTextLikeDarkBg,
    borderWhiteRatio,
    borderDarkRatio,
  };
}

/**
 * Removes uniform paper background (making it transparent) and adapts ink luminance for
 * dark/light reading themes while preserving chromatic hues (e.g. red horror callouts).
 */
export function transformTextImagePixels(
  src: Uint8ClampedArray,
  options: {
    targetDarkBg: boolean;
    transparentBg: boolean;
    sourceBgMode: 'light' | 'dark';
  }
): Uint8ClampedArray {
  const out = new Uint8ClampedArray(src.length);

  for (let i = 0; i < src.length; i += 4) {
    let r = src[i];
    let g = src[i + 1];
    let b = src[i + 2];
    const a = src[i + 3];

    if (a === 0) {
      out[i] = 0;
      out[i + 1] = 0;
      out[i + 2] = 0;
      out[i + 3] = 0;
      continue;
    }

    const maxC = Math.max(r, g, b);
    const minC = Math.min(r, g, b);
    const chroma = maxC - minC;
    const luma = 0.2126 * r + 0.7152 * g + 0.0722 * b;

    if (options.sourceBgMode === 'light') {
      // Distance from paper white (255,255,255)
      const distFromWhite = Math.max(255 - r, 255 - g, 255 - b);
      let newAlpha = a;

      if (options.transparentBg) {
        if (distFromWhite <= 22 && chroma <= 22) {
          newAlpha = 0;
        } else if (distFromWhite < 85 && chroma < 40) {
          const t = (distFromWhite - 22) / (85 - 22);
          newAlpha = Math.round(a * Math.min(1, Math.max(0, t)));
        }
      }

      if (options.targetDarkBg && newAlpha > 0) {
        if (chroma < 32) {
          // Neutral dark ink (black / gray) -> crisp soft light ink (#E6EAF2)
          const inkStrength = Math.min(1, Math.max(0, (235 - luma) / 215));
          const bright = Math.round(135 + inkStrength * 106);
          r = bright;
          g = bright + 2;
          b = Math.min(255, bright + 6);
        } else {
          // Colored ink (e.g., crimson red) -> preserve hue & boost visibility slightly if very dark
          if (luma < 90) {
            const lift = 1.28;
            r = Math.min(255, Math.round(r * lift + 18));
            g = Math.min(255, Math.round(g * lift));
            b = Math.min(255, Math.round(b * lift));
          }
        }
      }

      out[i] = r;
      out[i + 1] = g;
      out[i + 2] = b;
      out[i + 3] = newAlpha;
    } else {
      // Source has dark black paper background
      const distFromBlack = Math.max(r, g, b);
      let newAlpha = a;
      if (options.transparentBg) {
        if (distFromBlack <= 24 && chroma <= 22) {
          newAlpha = 0;
        } else if (distFromBlack < 80 && chroma < 38) {
          const t = (distFromBlack - 24) / (80 - 24);
          newAlpha = Math.round(a * Math.min(1, Math.max(0, t)));
        }
      }

      if (!options.targetDarkBg && newAlpha > 0 && chroma < 32) {
        // White ink on dark sheet -> crisp dark charcoal ink on light paper
        const inkStrength = Math.min(1, Math.max(0, (luma - 20) / 215));
        const dark = Math.round(110 - inkStrength * 88);
        r = dark;
        g = dark;
        b = dark;
      }

      out[i] = r;
      out[i + 1] = g;
      out[i + 2] = b;
      out[i + 3] = newAlpha;
    }
  }

  return out;
}

const MAX_PROCESSED_CACHE_ENTRIES = 24;
const MAX_PROCESSED_CACHE_CHARS = 12 * 1024 * 1024;
const processedImageCache = new Map<string, string>();
let processedImageCacheChars = 0;

export function setProcessedImageCacheEntry(key: string, value: string): void {
  const existing = processedImageCache.get(key);
  if (existing !== undefined) {
    processedImageCacheChars = Math.max(0, processedImageCacheChars - existing.length);
    processedImageCache.delete(key);
  }

  // Do not pin an abnormally huge single data URL above the total budget
  if (value.length > MAX_PROCESSED_CACHE_CHARS) {
    return;
  }

  while (
    processedImageCache.size >= MAX_PROCESSED_CACHE_ENTRIES ||
    (processedImageCacheChars + value.length > MAX_PROCESSED_CACHE_CHARS && processedImageCache.size > 0)
  ) {
    const oldestKey = processedImageCache.keys().next().value;
    if (oldestKey === undefined) break;
    const oldestVal = processedImageCache.get(oldestKey) || '';
    processedImageCache.delete(oldestKey);
    processedImageCacheChars = Math.max(0, processedImageCacheChars - oldestVal.length);
  }

  processedImageCache.set(key, value);
  processedImageCacheChars += value.length;
}

export function getProcessedImageCacheStats(): { entries: number; totalChars: number } {
  return { entries: processedImageCache.size, totalChars: processedImageCacheChars };
}

export function clearProcessedImageCache(): void {
  processedImageCache.clear();
  processedImageCacheChars = 0;
}

function fnv1aHash(str: string): string {
  let hash = 0x811c9dc5;
  for (let i = 0; i < str.length; i++) {
    hash ^= str.charCodeAt(i);
    hash = Math.imul(hash, 0x01000193);
  }
  return (hash >>> 0).toString(36);
}

export function computeImageCacheKey(
  src: string,
  options: {
    transparentImageBackground: boolean;
    invertImageInDarkMode: boolean;
    isDarkTheme: boolean;
  }
): string {
  return `${options.isDarkTheme ? 'D' : 'L'}_${options.transparentImageBackground ? 'T' : '0'}_${options.invertImageInDarkMode ? 'I' : '0'}_${fnv1aHash(src)}_${src.length}`;
}

/**
 * Processes an EPUB inline <img> on an offscreen canvas when transparent background
 * or dark-mode text-image adaptation applies. Full-color illustrations and book covers
 * are left completely untouched.
 */
export async function processImageSrcForReader(
  src: string,
  options: {
    transparentImageBackground: boolean;
    invertImageInDarkMode: boolean;
    isDarkTheme: boolean;
  }
): Promise<{ src: string; mode: 'original' | 'transparent-text' | 'css-invert' }> {
  if (!src || (!options.transparentImageBackground && !options.invertImageInDarkMode)) {
    return { src, mode: 'original' };
  }

  if (/^data:image\/svg\+xml/i.test(src)) {
    return { src, mode: 'original' };
  }

  const cacheKey = computeImageCacheKey(src, options);
  const cached = processedImageCache.get(cacheKey);
  if (cached !== undefined) {
    // Refresh recency for true LRU behavior
    processedImageCache.delete(cacheKey);
    processedImageCache.set(cacheKey, cached);
    return { src: cached, mode: 'transparent-text' };
  }

  if (typeof document === 'undefined' || typeof Image === 'undefined') {
    return { src, mode: 'original' };
  }

  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      if (/^https?:/i.test(src)) {
        el.crossOrigin = 'anonymous';
      }
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('Image load error'));
      el.src = src;
    });

    const w = img.naturalWidth;
    const h = img.naturalHeight;
    if (w < 8 || h < 8 || w > 2400 || h > 2400 || w * h > 4_000_000) {
      return { src, mode: 'original' };
    }

    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    if (!ctx) return { src, mode: 'original' };

    ctx.drawImage(img, 0, 0);
    const imgData = ctx.getImageData(0, 0, w, h);
    const stats = classifyTextLikeImagePixels(imgData.data, w, h);

    if (
      options.transparentImageBackground &&
      (stats.isTextLikeLightBg || stats.isTextLikeDarkBg)
    ) {
      const transformed = transformTextImagePixels(imgData.data, {
        targetDarkBg: options.isDarkTheme,
        transparentBg: true,
        sourceBgMode: stats.isTextLikeLightBg ? 'light' : 'dark',
      });
      imgData.data.set(transformed);
      ctx.putImageData(imgData, 0, 0);
      const outUrl = canvas.toDataURL('image/png');
      setProcessedImageCacheEntry(cacheKey, outUrl);
      return { src: outUrl, mode: 'transparent-text' };
    }

    if (options.isDarkTheme && options.invertImageInDarkMode) {
      return { src, mode: 'css-invert' };
    }

    return { src, mode: 'original' };
  } catch {
    return { src, mode: 'original' };
  }
}

export async function runWithConcurrency<T, R>(
  items: T[],
  concurrency: number,
  workerFn: (item: T, index: number) => Promise<R>
): Promise<R[]> {
  if (items.length === 0) return [];
  const limit = Math.max(1, Math.floor(concurrency));
  const results = new Array<R>(items.length);
  let nextIdx = 0;

  const worker = async () => {
    while (nextIdx < items.length) {
      const idx = nextIdx++;
      results[idx] = await workerFn(items[idx], idx);
    }
  };

  const count = Math.min(limit, items.length);
  await Promise.all(Array.from({ length: count }, () => worker()));
  return results;
}

/**
 * Transforms all non-cover inline <img> elements in a chapter HTML fragment asynchronously.
 * Book covers tagged with data-bf-cover="true" are never altered.
 */
export async function processChapterHtmlImages(
  html: string,
  options: {
    transparentImageBackground: boolean;
    invertImageInDarkMode: boolean;
    isDarkTheme: boolean;
  }
): Promise<string> {
  if (!html) return html;
  const needsWork =
    options.transparentImageBackground ||
    (options.isDarkTheme && options.invertImageInDarkMode);
  if (!needsWork || !/<img\b/i.test(html)) {
    return html;
  }

  const matches = Array.from(html.matchAll(/<img\b([^>]*)>/gi));
  if (matches.length === 0) return html;

  const replacements = await runWithConcurrency(matches, 2, async (m) => {
    const fullTag = m[0];
    const attrs = m[1] || '';
    if (/\bdata-bf-cover\s*=\s*(?:"true"|'true')/i.test(attrs)) {
      return fullTag;
    }
    const srcMatch = attrs.match(/\bsrc\s*=\s*(?:"([^"]*)"|'([^']*)')/i);
    const rawSrc = srcMatch ? (srcMatch[1] ?? srcMatch[2] ?? '') : '';
    if (!rawSrc) return fullTag;

    const decodedSrc = rawSrc
      .replace(/&amp;/g, '&')
      .replace(/&quot;/g, '"')
      .replace(/&lt;/g, '<')
      .replace(/&gt;/g, '>');

    const res = await processImageSrcForReader(decodedSrc, options);
    if (res.mode === 'transparent-text') {
      const cleanAttrs = attrs
        .replace(/\bsrc\s*=\s*(?:"[^"]*"|'[^']*')/i, '')
        .replace(/\bdata-bf-processed\s*=\s*(?:"[^"]*"|'[^']*')/i, '')
        .trim();
      return `<img ${cleanAttrs} src="${res.src}" data-bf-processed="transparent" />`.replace(/\s+/g, ' ');
    }
    if (res.mode === 'css-invert') {
      if (/\bdata-bf-invert\s*=/i.test(attrs)) return fullTag;
      return `<img ${attrs.trim()} data-bf-invert="true" />`.replace(/\s+/g, ' ');
    }
    return fullTag;
  });

  let idx = 0;
  return html.replace(/<img\b([^>]*)>/gi, () => replacements[idx++] || '');
}

