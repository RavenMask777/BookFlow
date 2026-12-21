export interface PixelImageStats {
  isTextLikeLightBg: boolean;
  isTextLikeDarkBg: boolean;
  borderWhiteRatio: number;
  borderDarkRatio: number;
}

export interface ImageTransformOptions {
  transparentImageBackground: boolean;
  invertImageInDarkMode: boolean;
  isDarkTheme: boolean;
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
        if (luma >= 218 && (sat <= 0.16 || (maxC - minC) <= 16)) {
          borderWhite++;
        } else if (luma <= 36 && (sat <= 0.25 || (maxC - minC) <= 18)) {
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
 * Only white/light paper backgrounds should be stripped when "Transparent Image Background"
 * is enabled so dark illustrations, silhouettes, and shadows are never turned transparent.
 */
export function shouldTransparentizeForStats(stats: PixelImageStats): boolean {
  return stats.isTextLikeLightBg;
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
          const inkStrength = Math.min(1, Math.max(0, (235 - luma) / 215));
          const bright = Math.round(135 + inkStrength * 106);
          r = bright;
          g = bright + 2;
          b = Math.min(255, bright + 6);
        } else if (luma < 90) {
          const lift = 1.28;
          r = Math.min(255, Math.round(r * lift + 18));
          g = Math.min(255, Math.round(g * lift));
          b = Math.min(255, Math.round(b * lift));
        }
      }

      out[i] = r;
      out[i + 1] = g;
      out[i + 2] = b;
      out[i + 3] = newAlpha;
    } else {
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

function revokeIfBlobUrl(value: string): void {
  if (
    value.startsWith('blob:') &&
    typeof URL !== 'undefined' &&
    typeof URL.revokeObjectURL === 'function'
  ) {
    try {
      URL.revokeObjectURL(value);
    } catch {
      // Ignore revoke errors
    }
  }
}

export function setProcessedImageCacheEntry(key: string, value: string): void {
  const existing = processedImageCache.get(key);
  if (existing !== undefined) {
    processedImageCacheChars = Math.max(0, processedImageCacheChars - existing.length);
    if (existing !== value) revokeIfBlobUrl(existing);
    processedImageCache.delete(key);
  }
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
  for (const val of processedImageCache.values()) {
    revokeIfBlobUrl(val);
  }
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

export function computeImageCacheKey(src: string, options: ImageTransformOptions): string {
  return `${options.isDarkTheme ? 'D' : 'L'}_${options.transparentImageBackground ? 'T' : '0'}_${options.invertImageInDarkMode ? 'I' : '0'}_${fnv1aHash(src)}_${src.length}`;
}

export function shouldSkipImageSrc(src: string): boolean {
  if (!src) return true;
  return /^data:image\/svg\+xml/i.test(src) || /\.svg(?:[?#].*)?$/i.test(src);
}

function canvasToPreferredUrl(canvas: HTMLCanvasElement): Promise<string> {
  if (
    typeof canvas.toBlob === 'function' &&
    typeof URL !== 'undefined' &&
    typeof URL.createObjectURL === 'function'
  ) {
    return new Promise<string>((resolve) => {
      canvas.toBlob((blob) => {
        if (blob) {
          resolve(URL.createObjectURL(blob));
        } else {
          resolve(canvas.toDataURL('image/png'));
        }
      }, 'image/png');
    });
  }
  return Promise.resolve(canvas.toDataURL('image/png'));
}

export async function processImageSrcForReader(
  src: string,
  options: ImageTransformOptions
): Promise<{ src: string; mode: 'original' | 'transparent-text' | 'css-invert' }> {
  if (!src || (!options.transparentImageBackground && !(options.isDarkTheme && options.invertImageInDarkMode))) {
    return { src, mode: 'original' };
  }
  if (shouldSkipImageSrc(src)) {
    return { src, mode: 'original' };
  }

  // Fast path: when only CSS dark-mode inversion is requested, skip loading into a canvas entirely.
  if (!options.transparentImageBackground) {
    return {
      src,
      mode: options.isDarkTheme && options.invertImageInDarkMode ? 'css-invert' : 'original',
    };
  }

  const cacheKey = computeImageCacheKey(src, options);
  const cached = processedImageCache.get(cacheKey);
  if (cached !== undefined) {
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

    // Cheap 64x64 probe canvas avoids reading back megabytes for photos/illustrations.
    const probeW = Math.min(w, 64);
    const probeH = Math.min(h, 64);
    const probeCanvas = document.createElement('canvas');
    probeCanvas.width = probeW;
    probeCanvas.height = probeH;
    const probeCtx = probeCanvas.getContext('2d', { willReadFrequently: true });
    if (!probeCtx) return { src, mode: 'original' };
    probeCtx.drawImage(img, 0, 0, probeW, probeH);
    const probeData = probeCtx.getImageData(0, 0, probeW, probeH);
    const stats = classifyTextLikeImagePixels(probeData.data, probeW, probeH);

    if (shouldTransparentizeForStats(stats)) {
      const canvas = document.createElement('canvas');
      canvas.width = w;
      canvas.height = h;
      const ctx = canvas.getContext('2d', { willReadFrequently: true });
      if (!ctx) return { src, mode: 'original' };
      ctx.drawImage(img, 0, 0);
      const imgData = ctx.getImageData(0, 0, w, h);
      const transformed = transformTextImagePixels(imgData.data, {
        targetDarkBg: options.isDarkTheme,
        transparentBg: true,
        sourceBgMode: 'light',
      });
      imgData.data.set(transformed);
      ctx.putImageData(imgData, 0, 0);
      const outUrl = await canvasToPreferredUrl(canvas);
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

let activeProcessGeneration = 0;

/**
 * Processes inline <img> elements in the WebView DOM non-destructively (preserving data-bf-orig-src
 * so toggling themes or options re-evaluates cleanly without re-processing data/blob URLs).
 */
export function processInlineImagesInContainer(
  wrapper: HTMLElement,
  options: ImageTransformOptions,
  onCompleted?: () => void
): void {
  activeProcessGeneration += 1;
  const gen = activeProcessGeneration;
  const imgs = Array.from(wrapper.querySelectorAll('img'));
  if (imgs.length === 0) return;

  const needsWork =
    options.transparentImageBackground ||
    (options.isDarkTheme && options.invertImageInDarkMode);

  let pending = 0;
  for (const imgEl of imgs) {
    if (!imgEl.hasAttribute('decoding')) {
      imgEl.decoding = 'async';
    }
    if (
      imgEl.getAttribute('data-bf-cover') === 'true' ||
      Boolean(imgEl.closest('.bf-cover-page'))
    ) {
      imgEl.removeAttribute('data-bf-invert');
      imgEl.removeAttribute('data-bf-processed');
      continue;
    }

    const origSrc = imgEl.getAttribute('data-bf-orig-src') || imgEl.getAttribute('src') || '';
    if (!origSrc) continue;
    if (!imgEl.hasAttribute('data-bf-orig-src')) {
      imgEl.setAttribute('data-bf-orig-src', origSrc);
    }

    if (!needsWork || shouldSkipImageSrc(origSrc)) {
      if (imgEl.getAttribute('src') !== origSrc) {
        imgEl.setAttribute('src', origSrc);
      }
      imgEl.removeAttribute('data-bf-invert');
      imgEl.removeAttribute('data-bf-processed');
      continue;
    }

    const resolvedSrc = imgEl.dataset.bfResolvedUrl || imgEl.currentSrc || imgEl.src || origSrc;
    if (resolvedSrc && !resolvedSrc.startsWith('data:image/png') && !resolvedSrc.startsWith('blob:')) {
      imgEl.dataset.bfResolvedUrl = resolvedSrc;
    }
    const fetchUrl = imgEl.dataset.bfResolvedUrl || origSrc;

    pending += 1;
    processImageSrcForReader(fetchUrl, options)
      .then((res) => {
        if (gen !== activeProcessGeneration || !wrapper.contains(imgEl)) return;
        if (res.mode === 'transparent-text') {
          imgEl.removeAttribute('data-bf-invert');
          imgEl.setAttribute('data-bf-processed', 'transparent');
          imgEl.setAttribute('src', res.src);
        } else if (res.mode === 'css-invert') {
          imgEl.removeAttribute('data-bf-processed');
          if (imgEl.getAttribute('src') !== origSrc) {
            imgEl.setAttribute('src', origSrc);
          }
          imgEl.setAttribute('data-bf-invert', 'true');
        } else {
          imgEl.removeAttribute('data-bf-invert');
          imgEl.removeAttribute('data-bf-processed');
          if (imgEl.getAttribute('src') !== origSrc) {
            imgEl.setAttribute('src', origSrc);
          }
        }
      })
      .finally(() => {
        pending -= 1;
        if (pending === 0 && gen === activeProcessGeneration && onCompleted) {
          onCompleted();
        }
      });
  }
}
