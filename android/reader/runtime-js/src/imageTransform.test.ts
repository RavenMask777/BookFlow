import test from 'node:test';
import assert from 'node:assert/strict';
import {
  classifyTextLikeImagePixels,
  clearProcessedImageCache,
  computeImageCacheKey,
  computeWhiteDimCurve,
  floodFillBorderWhiteKnockout,
  getProcessedImageCacheStats,
  isDarkMonochromeColorStr,
  isUiOverlayImage,
  knockoutTextLikeLightBgPixels,
  resolveEffectiveImageMode,
  setProcessedImageCacheEntry,
  shouldSkipImageSrc,
  shouldTransparentizeForStats,
  transformTextImagePixels,
} from './imageTransform';

function createSolidRgba(width: number, height: number, r: number, g: number, b: number, a = 255): Uint8ClampedArray {
  const data = new Uint8ClampedArray(width * height * 4);
  for (let i = 0; i < data.length; i += 4) {
    data[i] = r;
    data[i + 1] = g;
    data[i + 2] = b;
    data[i + 3] = a;
  }
  return data;
}

test('computeWhiteDimCurve preserves shadows/midtones and lowers only bright white ceiling', () => {
  const off = computeWhiteDimCurve(0);
  const d20 = computeWhiteDimCurve(20);
  const d40 = computeWhiteDimCurve(40);
  const d60 = computeWhiteDimCurve(60);
  assert.equal(off[0], 0);
  assert.equal(off[off.length - 1], 1);

  // Shadows & normal midtones (<= 0.5) stay untouched 1:1
  assert.equal(d40[0], 0);
  assert.equal(d40[4], 0.25);
  assert.equal(d40[8], 0.5);
  // Strictly monotonic across all steps (no flat highlight clipping)
  for (let i = 1; i < d40.length; i++) {
    assert.ok(d40[i] > d40[i - 1], `Expected monotonic increase at ${i}: ${d40[i - 1]} -> ${d40[i]}`);
  }
  // White ceiling drops smoothly with dimPercent
  const last = off.length - 1;
  assert.ok(d60[last] < d40[last] && d40[last] < d20[last] && d20[last] < off[last]);
  assert.ok(d40[last] >= 0.72 && d40[last] <= 0.80);
});

test('classifyTextLikeImagePixels distinguishes paper callout cards from colorful illustrations', () => {
  const w = 100;
  const h = 100;
  const lightCard = createSolidRgba(w, h, 252, 252, 250, 255);
  for (let y = 30; y < 70; y++) {
    for (let x = 25; x < 75; x++) {
      const idx = (y * w + x) * 4;
      lightCard[idx] = 24;
      lightCard[idx + 1] = 24;
      lightCard[idx + 2] = 28;
    }
  }
  const lightStats = classifyTextLikeImagePixels(lightCard, w, h);
  assert.equal(lightStats.isTextLikeLightBg, true);
  assert.equal(lightStats.isColorIllustration, false);
  assert.equal(shouldTransparentizeForStats(lightStats), true);

  // Dark paper card must NOT be stripped transparent
  const darkCard = createSolidRgba(w, h, 14, 15, 18, 255);
  for (let y = 30; y < 70; y++) {
    for (let x = 25; x < 75; x++) {
      const idx = (y * w + x) * 4;
      darkCard[idx] = 230;
      darkCard[idx + 1] = 230;
      darkCard[idx + 2] = 235;
    }
  }
  const darkStats = classifyTextLikeImagePixels(darkCard, w, h);
  assert.equal(darkStats.isTextLikeDarkBg, true);
  assert.equal(darkStats.isTextLikeLightBg, false);
  assert.equal(shouldTransparentizeForStats(darkStats), false);

  // Color light-novel illustration with white border must be flagged as color!
  const colorLn = createSolidRgba(w, h, 255, 255, 255, 255);
  for (let y = 15; y < 85; y++) {
    for (let x = 15; x < 85; x++) {
      const idx = (y * w + x) * 4;
      colorLn[idx] = 220;
      colorLn[idx + 1] = 165;
      colorLn[idx + 2] = 120;
    }
  }
  const lnStats = classifyTextLikeImagePixels(colorLn, w, h);
  assert.equal(lnStats.isColorIllustration, true);
});

test('floodFillBorderWhiteKnockout removes edge white while preserving interior whites and dark ink', () => {
  const w = 10;
  const h = 10;
  // White outer background
  const buf = createSolidRgba(w, h, 254, 254, 254, 255);
  // Closed dark ink outline box (x: 2..7, y: 2..7)
  for (let y = 2; y <= 7; y++) {
    for (let x = 2; x <= 7; x++) {
      const isEdge = x === 2 || x === 7 || y === 2 || y === 7;
      if (isEdge) {
        const idx = (y * w + x) * 4;
        buf[idx] = 20;
        buf[idx + 1] = 20;
        buf[idx + 2] = 22;
      }
    }
  }
  // Center (4,4) is pure white inside the outline (e.g. eye/shirt)
  const out = floodFillBorderWhiteKnockout(buf, w, h, {
    targetDarkBg: true,
    liftMonochromeInk: false,
  });

  // Outer corner knocked out
  assert.equal(out[3], 0);
  // Dark outline stays opaque AND original dark ink (no hair bleaching)
  const outlineIdx = (2 * w + 2) * 4;
  assert.equal(out[outlineIdx + 3], 255);
  assert.equal(out[outlineIdx], 20);
  // Interior white stays completely opaque!
  const interiorIdx = (4 * w + 4) * 4;
  assert.equal(out[interiorIdx + 3], 255);
});

test('knockoutTextLikeLightBgPixels clears enclosed letter counters while keeping red accents crisp', () => {
  const w = 10;
  const h = 10;
  const buf = createSolidRgba(w, h, 254, 254, 254, 255);
  // Closed black outline loop (simulating letter O/D/R counter)
  for (let y = 2; y <= 7; y++) {
    for (let x = 2; x <= 7; x++) {
      if (x === 2 || x === 7 || y === 2 || y === 7) {
        const idx = (y * w + x) * 4;
        buf[idx] = 16;
        buf[idx + 1] = 16;
        buf[idx + 2] = 18;
      }
    }
  }
  // Red accent stroke inside bottom-right
  const redIdx = (8 * w + 8) * 4;
  buf[redIdx] = 210;
  buf[redIdx + 1] = 28;
  buf[redIdx + 2] = 32;
  // Soft light-grey anti-alias fringe pixel (distW = 60, chroma = 0)
  const fringeIdx = (1 * w + 2) * 4;
  buf[fringeIdx] = 195;
  buf[fringeIdx + 1] = 195;
  buf[fringeIdx + 2] = 195;

  const out = knockoutTextLikeLightBgPixels(buf, w, h, { targetDarkBg: true });
  // Outer corner knocked out
  assert.equal(out[3], 0);
  // Enclosed counter (4,4) knocked out cleanly (no trapped grey dot!)
  assert.equal(out[(4 * w + 4) * 4 + 3], 0);
  // Black letter stroke lifted cleanly to legible soft off-white
  const strokeIdx = (2 * w + 2) * 4;
  assert.equal(out[strokeIdx + 3], 255);
  assert.ok(out[strokeIdx] >= 220 && out[strokeIdx] <= 238);
  // Neutral fringe feathers smoothly rather than becoming solid grey
  assert.ok(out[fringeIdx + 3] > 0 && out[fringeIdx + 3] < 200);
  // Red accent stroke keeps hue and stays opaque
  assert.equal(out[redIdx + 3], 255);
  assert.ok(out[redIdx] > out[redIdx + 1] + 120);
});

test('resolveEffectiveImageMode honors explicit mode and migrates legacy booleans', () => {
  assert.equal(
    resolveEffectiveImageMode({ isDarkTheme: true, transparentImageBackground: false, invertImageInDarkMode: false, imageRenderMode: 'dim_white' }),
    'dim_white'
  );
  assert.equal(
    resolveEffectiveImageMode({ isDarkTheme: true, transparentImageBackground: true, invertImageInDarkMode: false }),
    'knockout_edges'
  );
  assert.equal(
    resolveEffectiveImageMode({ isDarkTheme: true, transparentImageBackground: false, invertImageInDarkMode: true }),
    'mono_ink'
  );
  assert.equal(
    resolveEffectiveImageMode({ isDarkTheme: false, transparentImageBackground: false, invertImageInDarkMode: true }),
    'original'
  );
});

test('transformTextImagePixels strips uniform background, adapts neutral ink, and keeps chromatic hues', () => {
  const src = new Uint8ClampedArray([
    254, 254, 254, 255,
    18, 18, 20, 255,
    190, 24, 28, 255,
  ]);
  const out = transformTextImagePixels(src, {
    targetDarkBg: true,
    transparentBg: true,
    sourceBgMode: 'light',
  });
  assert.equal(out[3], 0);
  assert.ok(out[4] > 180 && out[5] > 180 && out[6] > 180);
  assert.equal(out[7], 255);
  assert.ok(out[8] > out[9] + 100 && out[8] > out[10] + 100);
  assert.equal(out[11], 255);
});

test('shouldSkipImageSrc excludes vector SVGs cleanly', () => {
  assert.equal(shouldSkipImageSrc(''), true);
  assert.equal(shouldSkipImageSrc('OEBPS/Images/diagram.svg'), true);
  assert.equal(shouldSkipImageSrc('OEBPS/Images/logo.SVG?v=2#layer'), true);
  assert.equal(shouldSkipImageSrc('data:image/svg+xml;utf8,<svg></svg>'), true);
  assert.equal(shouldSkipImageSrc('OEBPS/Images/plate1.png'), false);
});

test('processed image cache enforces entry limit and distinct option keys', () => {
  clearProcessedImageCache();
  const kLight = computeImageCacheKey('img/1.png', {
    isDarkTheme: false,
    transparentImageBackground: true,
    invertImageInDarkMode: false,
  });
  const kDark = computeImageCacheKey('img/1.png', {
    isDarkTheme: true,
    transparentImageBackground: true,
    invertImageInDarkMode: false,
  });
  assert.notEqual(kLight, kDark);
  for (let i = 0; i < 30; i++) {
    setProcessedImageCacheEntry(`k-${i}`, `val-${i}`);
  }
  assert.equal(getProcessedImageCacheStats().entries, 24);
  clearProcessedImageCache();
});

test('transformTextImagePixels 1MP RGBA micro-benchmark meets interactive frame budget', () => {
  const pixelCount = 1000 * 1000;
  const buf = new Uint8ClampedArray(pixelCount * 4);
  for (let i = 0; i < buf.length; i += 4) {
    const isInk = ((i >> 2) % 17) === 0;
    buf[i] = isInk ? 25 : 250;
    buf[i + 1] = isInk ? 25 : 250;
    buf[i + 2] = isInk ? 25 : 250;
    buf[i + 3] = 255;
  }
  const t0 = performance.now();
  const out = transformTextImagePixels(buf, {
    targetDarkBg: true,
    transparentBg: true,
    sourceBgMode: 'light',
  });
  const elapsedMs = performance.now() - t0;
  assert.equal(out.length, buf.length);
  assert.ok(elapsedMs < 350, `Expected 1MP transform < 350ms, took ${elapsedMs.toFixed(2)}ms`);
});

test('isUiOverlayImage skips absolute/fixed and pointer-events:none overlay images', () => {
  const prevWindow = (globalThis as { window?: unknown }).window;
  const styles = new WeakMap<object, { position: string; pointerEvents: string }>();
  (globalThis as { window?: unknown }).window = {
    getComputedStyle: (el: object) => styles.get(el) ?? { position: 'static', pointerEvents: 'auto' },
  };
  try {
    const absEl = {} as HTMLImageElement;
    const fixedEl = {} as HTMLImageElement;
    const inertEl = {} as HTMLImageElement;
    const inlineEl = {} as HTMLImageElement;
    styles.set(absEl, { position: 'absolute', pointerEvents: 'auto' });
    styles.set(fixedEl, { position: 'fixed', pointerEvents: 'auto' });
    styles.set(inertEl, { position: 'static', pointerEvents: 'none' });
    styles.set(inlineEl, { position: 'static', pointerEvents: 'auto' });
    assert.equal(isUiOverlayImage(absEl), true);
    assert.equal(isUiOverlayImage(fixedEl), true);
    assert.equal(isUiOverlayImage(inertEl), true);
    assert.equal(isUiOverlayImage(inlineEl), false);
  } finally {
    (globalThis as { window?: unknown }).window = prevWindow;
  }
});

test('isDarkMonochromeColorStr matches dark neutral paint only and skips currentColor/chromatic/transparent', () => {
  assert.equal(isDarkMonochromeColorStr('#000'), true);
  assert.equal(isDarkMonochromeColorStr('#111111'), true);
  assert.equal(isDarkMonochromeColorStr('black'), true);
  assert.equal(isDarkMonochromeColorStr('rgb(15, 15, 18)'), true);
  assert.equal(isDarkMonochromeColorStr('rgba(0, 0, 0, 0.9)'), true);
  assert.equal(isDarkMonochromeColorStr('rgba(0, 0, 0, 0.2)'), false);
  assert.equal(isDarkMonochromeColorStr('currentColor'), false);
  assert.equal(isDarkMonochromeColorStr('none'), false);
  assert.equal(isDarkMonochromeColorStr('#0ea5e9'), false);
  assert.equal(isDarkMonochromeColorStr('#ffffff'), false);
  assert.equal(isDarkMonochromeColorStr('url(#grad)'), false);
});
