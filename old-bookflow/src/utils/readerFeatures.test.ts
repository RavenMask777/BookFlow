import test from 'node:test';
import assert from 'node:assert/strict';
import {
  BACKGROUND_TEXTURE_PRESETS,
  buildAnnualReadingSummary,
  buildReadingCalendarMonth,
  clampFontSizeInt,
  decideChromeTapAction,
  estimateRemainingReadingMinutes,
  fontSizeFromScrollTop,
  hexToRgb,
  hsvToRgb,
  isSafeImageUrl,
  isValidFontBinary,
  resolveTapZoneAction,
  rgbToHex,
  rgbToHsv,
  scrollTopForFontSize,
  toggleBackgroundPreset,
  toggleFontFamily,
  toggleShelfFilter,
  toggleTextAlign,
} from './readerFeatures';
import { BookRecord, BookStats, TapZoneAction } from '../types/bookflow';

function makeBook(id: string, title: string, lastReadAt: number): BookRecord {
  return {
    id,
    title,
    author: 'Author',
    description: '',
    coverUrl: `cover-${id}.png`,
    chapterCount: 5,
    totalWords: 10000,
    addedAt: lastReadAt,
    lastReadAt,
  };
}

test('buildReadingCalendarMonth populates book entries into matching date cells', () => {
  const b1 = makeBook('b1', 'Book One', new Date(2026, 10, 12, 10, 0).getTime());
  const b2 = makeBook('b2', 'Book Two', new Date(2026, 10, 20, 14, 0).getTime());

  const statsMap: Record<string, BookStats> = {
    b1: {
      bookId: 'b1',
      readingSeconds: 1800,
      lastWpm: 220,
      isFavorite: false,
      rating: 0,
      dailySeconds: { '2026-11-12': 1200, '2026-11-15': 600 },
    },
    b2: {
      bookId: 'b2',
      readingSeconds: 900,
      lastWpm: 200,
      isFavorite: true,
      rating: 5,
      dailySeconds: { '2026-11-12': 900 },
    },
  };

  const summary = buildReadingCalendarMonth(2026, 10, [b1, b2], statsMap);
  assert.equal(summary.year, 2026);
  assert.equal(summary.monthIndex, 10);
  assert.equal(summary.activeDaysCount, 3);
  assert.equal(summary.booksTouchedCount, 2);
  assert.equal(summary.totalSecondsInMonth, 2760); // 1200+900 + 600 + 60 fallback on Nov 20

  const nov12 = summary.cells.find((c) => c.dateKey === '2026-11-12');
  assert.ok(nov12);
  assert.equal(nov12.entries.length, 2);
  assert.equal(nov12.entries[0].book.id, 'b1');
});

test('buildAnnualReadingSummary aggregates monthly minutes cleanly', () => {
  const annual = buildAnnualReadingSummary(2026, {
    b1: {
      bookId: 'b1',
      readingSeconds: 3600,
      lastWpm: 220,
      isFavorite: false,
      rating: 0,
      dailySeconds: { '2026-01-05': 600, '2026-11-27': 3000, '2025-12-31': 900 },
    },
  });
  assert.equal(annual.monthMinutes[0], 10);
  assert.equal(annual.monthMinutes[10], 50);
  assert.equal(annual.totalMinutes, 60);
});

test('estimateRemainingReadingMinutes calculates chapter and book minutes accurately', () => {
  const res = estimateRemainingReadingMinutes({
    chapterWordCounts: [1000, 2000, 1000],
    chapterIndex: 0,
    chapterRatio: 0.5,
    wpm: 200,
  });
  assert.equal(res.minsLeftInChapter, 3); // 500 / 200 = 2.5 -> ceil 3
  assert.equal(res.minsLeftInBook, 18); // 3500 / 200 = 17.5 -> ceil 18
});

test('resolveTapZoneAction maps 3x3 screen coordinates properly', () => {
  const zones: TapZoneAction[] = [
    'prevPage',
    'toggleChrome',
    'nextPage',
    'prevChapter',
    'default',
    'nextChapter',
    'bookmarks',
    'toc',
    'options',
  ];
  assert.equal(resolveTapZoneAction(0.1, 0.1, zones), 'prevPage');
  assert.equal(resolveTapZoneAction(0.5, 0.5, zones), 'default');
  assert.equal(resolveTapZoneAction(0.9, 0.9, zones), 'options');
  assert.equal(resolveTapZoneAction(0.95, 0.4, zones), 'nextChapter');
});

test('HSV <-> RGB <-> Hex roundtrip preserves primary and muted colors', () => {
  const rgb = hsvToRgb(210, 0.8, 0.9);
  const hex = rgbToHex(rgb.r, rgb.g, rgb.b);
  const parsed = hexToRgb(hex);
  assert.deepEqual(parsed, rgb);
  const hsv = rgbToHsv(parsed.r, parsed.g, parsed.b);
  assert.ok(Math.abs(hsv.h - 210) < 2);
});

test('All SVG texture presets pass isSafeImageUrl validation without raw parentheses', () => {
  for (const preset of BACKGROUND_TEXTURE_PRESETS) {
    if (preset.dataUrl) {
      assert.equal(isSafeImageUrl(preset.dataUrl), true, `Preset ${preset.id} URL failed safety check`);
    }
  }
});

test('isValidFontBinary validates TTF/OTF/WOFF/WOFF2 magic bytes and rejects invalid payloads', () => {
  assert.equal(isValidFontBinary(new Uint8Array([0x00, 0x01, 0x00, 0x00, 0, 0, 0, 0, 0, 0, 0, 0])), true);
  assert.equal(isValidFontBinary(new Uint8Array([0x4f, 0x54, 0x54, 0x4f, 0, 0, 0, 0, 0, 0, 0, 0])), true);
  assert.equal(isValidFontBinary(new Uint8Array([0x77, 0x4f, 0x46, 0x32, 0, 0, 0, 0, 0, 0, 0, 0])), true);
  assert.equal(isValidFontBinary(new TextEncoder().encode('not a real font binary')), false);
  assert.equal(isValidFontBinary(new Uint8Array([1, 2, 3])), false);

  const mist = BACKGROUND_TEXTURE_PRESETS.find((p) => p.id === 'slate-mist');
  const parchment = BACKGROUND_TEXTURE_PRESETS.find((p) => p.id === 'parchment-grain');
  assert.equal(Boolean(mist?.isTiled), false);
  assert.equal(Boolean(parchment?.isTiled), false);
});

test('toggle helpers unselect active options back to default on re-click', () => {
  assert.equal(toggleTextAlign('epub-default', 'left'), 'left');
  assert.equal(toggleTextAlign('left', 'left'), 'epub-default');
  assert.equal(toggleTextAlign('center', 'left'), 'left');
  assert.equal(toggleTextAlign('epub-default', 'epub-default'), 'epub-default');

  assert.equal(toggleFontFamily('epub-default', 'Georgia'), 'Georgia');
  assert.equal(toggleFontFamily('Georgia', 'Georgia'), 'epub-default');
  assert.equal(toggleFontFamily('Georgia', 'Inter'), 'Inter');

  const starry = BACKGROUND_TEXTURE_PRESETS.find((p) => p.id === 'starry')!;
  const applied = toggleBackgroundPreset({ texture: 'none', opacity: 0 }, starry);
  assert.equal(applied.texture, 'starry');
  assert.equal(applied.opacity, 0.85);
  const cleared = toggleBackgroundPreset(applied, starry);
  assert.equal(cleared.texture, 'none');
  assert.equal(cleared.customBgImage, undefined);
  assert.equal(cleared.opacity, 0);

  const linen = BACKGROUND_TEXTURE_PRESETS.find((p) => p.id === 'linen')!;
  const appliedLinen = toggleBackgroundPreset({ texture: 'none', opacity: 0 }, linen);
  assert.equal(appliedLinen.texture, 'custom');
  assert.equal(appliedLinen.customBgImage, linen.dataUrl);
  const clearedLinen = toggleBackgroundPreset(appliedLinen, linen);
  assert.equal(clearedLinen.texture, 'none');
  assert.equal(clearedLinen.customBgImage, undefined);
  assert.equal(clearedLinen.opacity, 0);

  assert.equal(toggleShelfFilter('all', 'reading'), 'reading');
  assert.equal(toggleShelfFilter('reading', 'reading'), 'all');
});

test('decideChromeTapAction toggles option menu cleanly without bouncing back open on double-tap dismiss', () => {
  // Single tap while closed: waits for second tap
  const tap1 = decideChromeTapAction({
    showChrome: false,
    isDoubleTap: false,
    now: 1000,
    lastTapAt: 0,
    lastDismissedAt: 0,
  });
  assert.equal(tap1.action, 'none');
  assert.equal(tap1.nextLastTapAt, 1000);

  // Second tap within 320ms: opens menu
  const tap2 = decideChromeTapAction({
    showChrome: false,
    isDoubleTap: false,
    now: 1180,
    lastTapAt: tap1.nextLastTapAt,
    lastDismissedAt: tap1.nextDismissedAt,
  });
  assert.equal(tap2.action, 'open');
  assert.equal(tap2.nextLastTapAt, 0);

  // First click of double-tap while menu is open: dismisses menu and records dismissedAt
  const dismiss1 = decideChromeTapAction({
    showChrome: true,
    isDoubleTap: false,
    now: 2000,
    lastTapAt: 0,
    lastDismissedAt: 0,
  });
  assert.equal(dismiss1.action, 'dismiss');
  assert.equal(dismiss1.nextDismissedAt, 2000);

  // Second click of that double-tap arriving 140ms later while showChrome is now false: absorbed, never bounces open
  const dismiss2 = decideChromeTapAction({
    showChrome: false,
    isDoubleTap: true,
    now: 2140,
    lastTapAt: dismiss1.nextLastTapAt,
    lastDismissedAt: dismiss1.nextDismissedAt,
  });
  assert.equal(dismiss2.action, 'absorb');

  // After cooldown (>380ms), a new double-tap opens the menu again
  const reopen = decideChromeTapAction({
    showChrome: false,
    isDoubleTap: true,
    now: 2600,
    lastTapAt: 0,
    lastDismissedAt: dismiss2.nextDismissedAt,
  });
  assert.equal(reopen.action, 'open');
});

test('integer font size wheel helpers clamp and map scroll offsets accurately', () => {
  assert.equal(clampFontSizeInt(18.5), 19);
  assert.equal(clampFontSizeInt(18.2), 18);
  assert.equal(clampFontSizeInt(5), 10);
  assert.equal(clampFontSizeInt(99), 36);
  assert.equal(clampFontSizeInt(Number.NaN), 18);

  assert.equal(scrollTopForFontSize(10, 32), 0);
  assert.equal(scrollTopForFontSize(18, 32), 256);
  assert.equal(scrollTopForFontSize(36, 32), 832);

  assert.equal(fontSizeFromScrollTop(0, 32), 10);
  assert.equal(fontSizeFromScrollTop(256, 32), 18);
  assert.equal(fontSizeFromScrollTop(270, 32), 18);
  assert.equal(fontSizeFromScrollTop(275, 32), 19);
  assert.equal(fontSizeFromScrollTop(9999, 32), 36);
});

test('toggleTextAlign supports left, center, right, and resetting to epub-default', () => {
  assert.equal(toggleTextAlign('epub-default', 'right'), 'right');
  assert.equal(toggleTextAlign('right', 'right'), 'epub-default');
  assert.equal(toggleTextAlign('left', 'right'), 'right');
  assert.equal(toggleTextAlign('center', 'epub-default'), 'epub-default');
});

test('resolveStartupBookTarget opens most recently read book by default and respects escape hatches', async () => {
  const { resolveStartupBookTarget } = await import('./readerFeatures');
  assert.equal(resolveStartupBookTarget({ books: [] }), null);

  const older = makeBook('b-old', 'Older Book', 1000);
  const recent = makeBook('b-new', 'Recent Book', 5000);
  const mid = makeBook('b-mid', 'Mid Book', 2500);
  const books = [older, mid, recent];

  // Auto-picks most recently read book on startup
  assert.equal(resolveStartupBookTarget({ books })?.id, 'b-new');

  // Honors ?view=library when no explicit book is targeted
  assert.equal(resolveStartupBookTarget({ books, openLibraryOnly: true }), null);

  // Explicit query or native intent wins over lastReadAt and openLibraryOnly
  assert.equal(
    resolveStartupBookTarget({ books, queryOpenBookId: 'b-old', openLibraryOnly: true })?.id,
    'b-old'
  );
  assert.equal(
    resolveStartupBookTarget({ books, nativeOpenBookId: 'b-mid' })?.id,
    'b-mid'
  );
  // Unknown explicit ID falls back to most recent unless openLibraryOnly is set
  assert.equal(
    resolveStartupBookTarget({ books, queryOpenBookId: 'missing' })?.id,
    'b-new'
  );

  // skipBookId skips crashed book and returns null if no other books exist
  assert.equal(resolveStartupBookTarget({ books, skipBookId: 'b-new' })?.id, 'b-mid');
  assert.equal(resolveStartupBookTarget({ books: [recent], skipBookId: 'b-new' }), null);
  // Explicit target still overrides skipBookId
  assert.equal(
    resolveStartupBookTarget({ books, queryOpenBookId: 'b-new', skipBookId: 'b-new' })?.id,
    'b-new'
  );
});

test('crash-loop guard marks, clears, and consumes pending open book ID safely', async () => {
  const {
    clearPendingBookOpen,
    consumePendingBookCrashId,
    markPendingBookOpen,
    PENDING_OPEN_BOOK_STORAGE_KEY,
  } = await import('./readerFeatures');

  const store = new Map<string, string>();
  const mockStorage = {
    getItem: (k: string) => store.get(k) ?? null,
    setItem: (k: string, v: string) => {
      store.set(k, v);
    },
    removeItem: (k: string) => {
      store.delete(k);
    },
  };

  assert.equal(consumePendingBookCrashId(mockStorage), null);

  markPendingBookOpen('book-1', mockStorage);
  assert.equal(store.get(PENDING_OPEN_BOOK_STORAGE_KEY), 'book-1');

  // clearPendingBookOpen with mismatched expected ID leaves marker intact
  clearPendingBookOpen('other-book', mockStorage);
  assert.equal(store.get(PENDING_OPEN_BOOK_STORAGE_KEY), 'book-1');

  // Simulated crash/reload consumes and clears marker
  assert.equal(consumePendingBookCrashId(mockStorage), 'book-1');
  assert.equal(consumePendingBookCrashId(mockStorage), null);

  // Clean mount clears matching marker
  markPendingBookOpen('book-2', mockStorage);
  clearPendingBookOpen('book-2', mockStorage);
  assert.equal(consumePendingBookCrashId(mockStorage), null);
});

test('computeEdgeSwipeAdjustment clamps left brightness dimmer [0..70] and right fontSize [10..36]', async () => {
  const { computeEdgeSwipeAdjustment } = await import('./readerFeatures');

  // Left swipe down (negative deltaY) increases dimmer up to 70% cap; swipe up reduces dimmer to 0%
  assert.deepEqual(computeEdgeSwipeAdjustment('left', 10, -300), {
    value: 70,
    hudLabel: 'Brightness: 30%',
  });
  assert.deepEqual(computeEdgeSwipeAdjustment('left', 10, 200), {
    value: 0,
    hudLabel: 'Brightness: 100%',
  });
  assert.deepEqual(computeEdgeSwipeAdjustment('left', 20, -40), {
    value: 30,
    hudLabel: 'Brightness: 70%',
  });

  // Right swipe fontSize unified [10..36]
  assert.deepEqual(computeEdgeSwipeAdjustment('right', 18, -500), {
    value: 10,
    hudLabel: 'Font Size: 10',
  });
  assert.deepEqual(computeEdgeSwipeAdjustment('right', 18, 800), {
    value: 36,
    hudLabel: 'Font Size: 36',
  });
  assert.deepEqual(computeEdgeSwipeAdjustment('right', 18, 100), {
    value: 22,
    hudLabel: 'Font Size: 22',
  });
});

