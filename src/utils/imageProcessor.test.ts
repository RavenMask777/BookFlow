import test from 'node:test';
import assert from 'node:assert/strict';
import {
  classifyTextLikeImagePixels,
  computeImageCacheKey,
  transformTextImagePixels,
} from './imageProcessor';

function makeSolidBuffer(width: number, height: number, r: number, g: number, b: number, a = 255): Uint8ClampedArray {
  const buf = new Uint8ClampedArray(width * height * 4);
  for (let i = 0; i < buf.length; i += 4) {
    buf[i] = r;
    buf[i + 1] = g;
    buf[i + 2] = b;
    buf[i + 3] = a;
  }
  return buf;
}

test('classifyTextLikeImagePixels identifies text-on-white card vs colorful illustration', () => {
  const w = 80;
  const h = 40;
  // White card with centered crimson horror headline pixels
  const textCard = makeSolidBuffer(w, h, 255, 255, 255);
  for (let y = 14; y <= 24; y++) {
    for (let x = 18; x <= 62; x++) {
      const idx = (y * w + x) * 4;
      textCard[idx] = 185;
      textCard[idx + 1] = 24;
      textCard[idx + 2] = 28;
    }
  }
  const cardStats = classifyTextLikeImagePixels(textCard, w, h);
  assert.equal(cardStats.isTextLikeLightBg, true);
  assert.equal(cardStats.isTextLikeDarkBg, false);

  // Full colorful painting (saturated sky/emerald pixels everywhere including borders)
  const photo = makeSolidBuffer(w, h, 42, 130, 195);
  const photoStats = classifyTextLikeImagePixels(photo, w, h);
  assert.equal(photoStats.isTextLikeLightBg, false);
  assert.equal(photoStats.isTextLikeDarkBg, false);
});

test('transformTextImagePixels strips paper white background and adapts dark ink while preserving crimson color', () => {
  // 4 pixels: pure white paper, black ink, crimson red ink, transparent pixel
  const pixels = new Uint8ClampedArray([
    255, 255, 255, 255,
    18, 18, 20, 255,
    190, 22, 26, 255,
    0, 0, 0, 0,
  ]);

  const darkResult = transformTextImagePixels(pixels, {
    targetDarkBg: true,
    transparentBg: true,
    sourceBgMode: 'light',
  });

  // Pixel 0 (paper white) becomes transparent
  assert.equal(darkResult[3], 0);
  // Pixel 1 (black ink) lightens above 180 luminance so it is legible on OLED/Starry Night
  assert.ok(darkResult[4] > 180 && darkResult[7] === 255);
  // Pixel 2 (crimson red) remains predominantly red (R >> G & B) and opaque
  assert.ok(darkResult[8] > 180 && darkResult[8] > darkResult[9] * 3 && darkResult[11] === 255);
  // Pixel 3 remains transparent
  assert.equal(darkResult[15], 0);
});

test('computeImageCacheKey differentiates same-length data URLs with identical prefix/suffix', () => {
  const prefix = 'data:image/png;base64,' + 'A'.repeat(130);
  const srcA = prefix + 'XYZ12345' + 'B'.repeat(40);
  const srcB = prefix + 'QRS98765' + 'B'.repeat(40);
  assert.equal(srcA.length, srcB.length);
  const keyA = computeImageCacheKey(srcA, {
    transparentImageBackground: true,
    invertImageInDarkMode: false,
    isDarkTheme: true,
  });
  const keyB = computeImageCacheKey(srcB, {
    transparentImageBackground: true,
    invertImageInDarkMode: false,
    isDarkTheme: true,
  });
  assert.notEqual(keyA, keyB);
});

test('runWithConcurrency caps simultaneous active tasks and preserves output order', async () => {
  const { runWithConcurrency } = await import('./imageProcessor');
  let active = 0;
  let maxActive = 0;
  const items = [10, 20, 30, 40, 50, 60, 70];

  const out = await runWithConcurrency(items, 2, async (val, idx) => {
    active++;
    maxActive = Math.max(maxActive, active);
    await new Promise((resolve) => setTimeout(resolve, 4));
    active--;
    return `${idx}:${val * 2}`;
  });

  assert.equal(maxActive <= 2, true);
  assert.equal(maxActive, 2);
  assert.deepEqual(out, ['0:20', '1:40', '2:60', '3:80', '4:100', '5:120', '6:140']);
});

test('processedImageCache enforces entry count cap (24), 12MB char cap, and LRU eviction', async () => {
  const {
    clearProcessedImageCache,
    getProcessedImageCacheStats,
    setProcessedImageCacheEntry,
  } = await import('./imageProcessor');

  clearProcessedImageCache();
  assert.deepEqual(getProcessedImageCacheStats(), { entries: 0, totalChars: 0 });

  // 1) Entry cap: inserting 30 entries retains at most 24
  for (let i = 0; i < 30; i++) {
    setProcessedImageCacheEntry(`k_${i}`, `val_${i}`);
  }
  assert.equal(getProcessedImageCacheStats().entries, 24);

  // 2) Char budget cap (12 * 1024 * 1024 chars): 5 entries of 3M chars cannot all fit
  clearProcessedImageCache();
  const threeM = 'X'.repeat(3 * 1024 * 1024);
  for (let i = 0; i < 5; i++) {
    setProcessedImageCacheEntry(`big_${i}`, threeM);
  }
  const bigStats = getProcessedImageCacheStats();
  assert.equal(bigStats.entries <= 4, true);
  assert.equal(bigStats.totalChars <= 12 * 1024 * 1024, true);

  // 3) Single value exceeding total 12MB budget is skipped without wiping cache or throwing
  setProcessedImageCacheEntry('too_huge', 'Y'.repeat(13 * 1024 * 1024));
  assert.equal(getProcessedImageCacheStats().entries, bigStats.entries);
  assert.equal(getProcessedImageCacheStats().totalChars, bigStats.totalChars);

  // 4) Updating existing key refreshes its recency and updates char budget accurately
  clearProcessedImageCache();
  for (let i = 0; i < 24; i++) {
    setProcessedImageCacheEntry(`rec_${i}`, 'ABCD');
  }
  // Refresh rec_0 so rec_1 becomes oldest
  setProcessedImageCacheEntry('rec_0', 'ABCDE');
  assert.equal(getProcessedImageCacheStats().entries, 24);
  assert.equal(getProcessedImageCacheStats().totalChars, 23 * 4 + 5);

  clearProcessedImageCache();
  assert.deepEqual(getProcessedImageCacheStats(), { entries: 0, totalChars: 0 });
});

test('processedImageCache enforces entry count cap (24), 12MB char cap, and LRU eviction', async () => {
  const {
    clearProcessedImageCache,
    getProcessedImageCacheStats,
    setProcessedImageCacheEntry,
  } = await import('./imageProcessor');

  clearProcessedImageCache();
  assert.deepEqual(getProcessedImageCacheStats(), { entries: 0, totalChars: 0 });

  // 1) Entry cap: inserting 30 entries retains at most 24
  for (let i = 0; i < 30; i++) {
    setProcessedImageCacheEntry(`k_${i}`, `val_${i}`);
  }
  assert.equal(getProcessedImageCacheStats().entries, 24);

  // 2) Char budget cap (12 * 1024 * 1024 chars): 5 entries of 3M chars cannot all fit
  clearProcessedImageCache();
  const threeM = 'X'.repeat(3 * 1024 * 1024);
  for (let i = 0; i < 5; i++) {
    setProcessedImageCacheEntry(`big_${i}`, threeM);
  }
  const bigStats = getProcessedImageCacheStats();
  assert.equal(bigStats.entries <= 4, true);
  assert.equal(bigStats.totalChars <= 12 * 1024 * 1024, true);

  // 3) Single value exceeding total 12MB budget is skipped without wiping cache or throwing
  setProcessedImageCacheEntry('too_huge', 'Y'.repeat(13 * 1024 * 1024));
  assert.equal(getProcessedImageCacheStats().entries, bigStats.entries);
  assert.equal(getProcessedImageCacheStats().totalChars, bigStats.totalChars);

  // 4) Updating existing key refreshes its recency and updates char budget accurately
  clearProcessedImageCache();
  for (let i = 0; i < 24; i++) {
    setProcessedImageCacheEntry(`rec_${i}`, 'ABCD');
  }
  // Refresh rec_0 so rec_1 becomes oldest
  setProcessedImageCacheEntry('rec_0', 'ABCDE');
  assert.equal(getProcessedImageCacheStats().entries, 24);
  assert.equal(getProcessedImageCacheStats().totalChars, 23 * 4 + 5);

  clearProcessedImageCache();
  assert.deepEqual(getProcessedImageCacheStats(), { entries: 0, totalChars: 0 });
});

