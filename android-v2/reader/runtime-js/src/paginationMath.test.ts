import test from 'node:test';
import assert from 'node:assert/strict';
import {
  clampPageIndex,
  computeColumnPageCount,
  computeControlledPageBreaks,
  escapeCssString,
  isStaleSession,
} from './paginationMath';

test('computeColumnPageCount respects sub-pixel tolerance', () => {
  assert.equal(computeColumnPageCount(360, 360), 1);
  assert.equal(computeColumnPageCount(361, 360), 1);
  assert.equal(computeColumnPageCount(720, 360), 2);
  assert.equal(computeColumnPageCount(1080, 360), 3);
});

test('computeControlledPageBreaks avoids slicing lines across viewport boundary', () => {
  const lines = [
    { top: 10, bottom: 30 },
    { top: 40, bottom: 60 },
    { top: 90, bottom: 115 }, // Crosses viewportHeight = 100
    { top: 120, bottom: 145 },
    { top: 180, bottom: 215 }, // Crosses 90 + 100 = 190
  ];
  const breaks = computeControlledPageBreaks(lines, 100, 240);
  assert.deepEqual(breaks, [0, 90, 180]);
});

test('computeControlledPageBreaks always advances on oversized block without infinite loop', () => {
  const lines = [
    { top: 2, bottom: 320 }, // Single oversized image/table taller than 100px viewport
  ];
  const breaks = computeControlledPageBreaks(lines, 100, 340);
  assert.deepEqual(breaks, [0, 100, 200, 300]);
});

test('isStaleSession rejects mismatched or empty session IDs', () => {
  assert.equal(isStaleSession('sess-1', 'sess-1'), false);
  assert.equal(isStaleSession('sess-1', 'sess-2'), true);
  assert.equal(isStaleSession('sess-1', ''), true);
  assert.equal(isStaleSession('', 'sess-1'), true);
});

test('clampPageIndex and escapeCssString stay within bounds', () => {
  assert.equal(clampPageIndex(-3, 5), 0);
  assert.equal(clampPageIndex(9, 5), 4);
  assert.equal(clampPageIndex(Number.NaN, 5), 0);
  assert.equal(escapeCssString("O'Reilly\\Mono"), "O\\'Reilly\\\\Mono");
});
