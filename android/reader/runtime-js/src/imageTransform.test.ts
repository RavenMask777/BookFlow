import test from 'node:test';
import assert from 'node:assert/strict';
import {
  classifyTextLikeImagePixels,
  clearProcessedImageCache,
  computeImageCacheKey,
  getProcessedImageCacheStats,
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

test('classifyTextLikeImagePixels distinguishes paper callout cards from colorful illustrations', () => {
  // Light paper card with dark ink interior rectangle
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
  assert.equal(lightStats.isTextLikeDarkBg, false);
  assert.equal(shouldTransparentizeForStats(lightStats), true);

  // Dark paper card / dark shadow illustration must NOT be stripped transparent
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

  // Colorful photo / illustration (saturated midtones throughout)
  const photo = createSolidRgba(w, h, 42, 138, 210, 255);
  const photoStats = classifyTextLikeImagePixels(photo, w, h);
  assert.equal(photoStats.isTextLikeLightBg, false);
  assert.equal(photoStats.isTextLikeDarkBg, false);
  assert.equal(shouldTransparentizeForStats(photoStats), false);
});

test('transformTextImagePixels strips uniform background, adapts neutral ink, and keeps chromatic hues', () => {
  // 3 pixels: [white bg, black ink, crimson red accent]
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

  // White background becomes fully transparent
  assert.equal(out[3], 0);
  // Dark monochrome ink brightens above 180 on dark theme while opaque
  assert.ok(out[4] > 180 && out[5] > 180 && out[6] > 180);
  assert.equal(out[7], 255);
  // Crimson accent stays predominantly red instead of desaturating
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
  const stats = getProcessedImageCacheStats();
  assert.equal(stats.entries, 24);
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
