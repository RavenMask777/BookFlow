import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildAnnualReadingSummary,
  buildReadingCalendarMonth,
  estimateRemainingReadingMinutes,
  hexToRgb,
  hsvToRgb,
  resolveTapZoneAction,
  rgbToHex,
  rgbToHsv,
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
