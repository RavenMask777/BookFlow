import { BookRecord, BookStats, TapZoneAction, TextAlignMode, TextureMode } from '../types/bookflow';

export interface CalendarDayBookEntry {
  book: BookRecord;
  seconds: number;
}

export interface CalendarDayCell {
  dateKey: string; // YYYY-MM-DD
  dayOfMonth: number;
  isCurrentMonth: boolean;
  totalSeconds: number;
  entries: CalendarDayBookEntry[];
}

export interface ReadingCalendarMonthSummary {
  year: number;
  monthIndex: number; // 0..11
  cells: CalendarDayCell[];
  totalSecondsInMonth: number;
  activeDaysCount: number;
  booksTouchedCount: number;
}

function toDateKey(year: number, monthIndex: number, day: number): string {
  return `${year}-${String(monthIndex + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
}

export function formatLocalDateKey(timestampMs: number): string {
  const d = new Date(timestampMs);
  return toDateKey(d.getFullYear(), d.getMonth(), d.getDate());
}

/**
 * Builds a Sunday-first 7-column calendar matrix for the given year & month,
 * populating each day cell with book cover entries read on that date.
 */
export function buildReadingCalendarMonth(
  year: number,
  monthIndex: number,
  books: BookRecord[],
  statsMap: Record<string, BookStats>
): ReadingCalendarMonthSummary {
  const bookById = new Map<string, BookRecord>();
  for (const b of books) bookById.set(b.id, b);

  const dayEntriesMap = new Map<string, Map<string, number>>();
  const addEntry = (dateKey: string, bookId: string, seconds: number) => {
    if (!bookById.has(bookId)) return;
    let map = dayEntriesMap.get(dateKey);
    if (!map) {
      map = new Map<string, number>();
      dayEntriesMap.set(dateKey, map);
    }
    map.set(bookId, Math.max(map.get(bookId) || 0, seconds));
  };

  for (const [bookId, st] of Object.entries(statsMap)) {
    for (const [dateKey, secs] of Object.entries(st.dailySeconds || {})) {
      if (secs > 0) {
        addEntry(dateKey, bookId, secs);
      }
    }
  }

  // Fallback: ensure recently opened books appear on their lastReadAt day even if < 15s elapsed
  for (const book of books) {
    if (book.lastReadAt > 0) {
      const dateKey = formatLocalDateKey(book.lastReadAt);
      const existing = dayEntriesMap.get(dateKey)?.get(book.id);
      if (existing === undefined) {
        addEntry(dateKey, book.id, 60);
      }
    }
  }

  const firstDay = new Date(year, monthIndex, 1);
  const startWeekday = firstDay.getDay(); // 0=Sun..6=Sat
  const daysInMonth = new Date(year, monthIndex + 1, 0).getDate();
  const prevMonthDays = new Date(year, monthIndex, 0).getDate();

  const totalSlots = Math.ceil((startWeekday + daysInMonth) / 7) * 7;
  const cells: CalendarDayCell[] = [];

  let totalSecondsInMonth = 0;
  let activeDaysCount = 0;
  const booksTouched = new Set<string>();

  for (let slot = 0; slot < totalSlots; slot++) {
    let cellYear = year;
    let cellMonth = monthIndex;
    let dayNum = slot - startWeekday + 1;
    let isCurrentMonth = true;

    if (dayNum <= 0) {
      isCurrentMonth = false;
      cellMonth = monthIndex - 1;
      if (cellMonth < 0) {
        cellMonth = 11;
        cellYear -= 1;
      }
      dayNum = prevMonthDays + dayNum;
    } else if (dayNum > daysInMonth) {
      isCurrentMonth = false;
      cellMonth = monthIndex + 1;
      if (cellMonth > 11) {
        cellMonth = 0;
        cellYear += 1;
      }
      dayNum = dayNum - daysInMonth;
    }

    const dateKey = toDateKey(cellYear, cellMonth, dayNum);
    const rawMap = dayEntriesMap.get(dateKey);
    const entries: CalendarDayBookEntry[] = rawMap
      ? Array.from(rawMap.entries())
          .map(([bookId, seconds]) => ({ book: bookById.get(bookId)!, seconds }))
          .sort((a, b) => b.seconds - a.seconds)
      : [];

    const totalSeconds = entries.reduce((sum, e) => sum + e.seconds, 0);
    if (isCurrentMonth && entries.length > 0) {
      activeDaysCount += 1;
      totalSecondsInMonth += totalSeconds;
      for (const e of entries) booksTouched.add(e.book.id);
    }

    cells.push({
      dateKey,
      dayOfMonth: dayNum,
      isCurrentMonth,
      totalSeconds,
      entries,
    });
  }

  return {
    year,
    monthIndex,
    cells,
    totalSecondsInMonth,
    activeDaysCount,
    booksTouchedCount: booksTouched.size,
  };
}

/**
 * Aggregates reading minutes across all 12 months of a given year.
 */
export function buildAnnualReadingSummary(
  year: number,
  statsMap: Record<string, BookStats>
): { monthMinutes: number[]; totalMinutes: number } {
  const monthMinutes = Array.from({ length: 12 }, () => 0);
  const prefix = `${year}-`;
  for (const st of Object.values(statsMap)) {
    for (const [dateKey, secs] of Object.entries(st.dailySeconds || {})) {
      if (!dateKey.startsWith(prefix) || secs <= 0) continue;
      const monthPart = parseInt(dateKey.slice(5, 7), 10);
      if (monthPart >= 1 && monthPart <= 12) {
        monthMinutes[monthPart - 1] += Math.round(secs / 60);
      }
    }
  }
  const totalMinutes = monthMinutes.reduce((a, b) => a + b, 0);
  return { monthMinutes, totalMinutes };
}

/**
 * Estimates remaining reading minutes in the current chapter and entire book.
 */
export function estimateRemainingReadingMinutes(params: {
  chapterWordCounts: number[];
  chapterIndex: number;
  chapterRatio: number;
  wpm: number;
}): { minsLeftInChapter: number; minsLeftInBook: number } {
  const safeWpm = Math.max(80, params.wpm || 220);
  const clampedRatio = Math.min(1, Math.max(0, params.chapterRatio));
  const curWords = Math.max(0, params.chapterWordCounts[params.chapterIndex] ?? 0);
  const remChapterWords = curWords * (1 - clampedRatio);

  let remLaterWords = 0;
  for (let i = params.chapterIndex + 1; i < params.chapterWordCounts.length; i++) {
    remLaterWords += Math.max(0, params.chapterWordCounts[i] ?? 0);
  }

  const minsLeftInChapter = Math.max(0, Math.ceil(remChapterWords / safeWpm));
  const minsLeftInBook = Math.max(0, Math.ceil((remChapterWords + remLaterWords) / safeWpm));
  return { minsLeftInChapter, minsLeftInBook };
}

/**
 * Maps normalized viewport coordinates (0..1, 0..1) into a 3x3 tap-zone index (0..8)
 * and resolves the configured action.
 */
export function resolveTapZoneAction(
  xRatio: number,
  yRatio: number,
  tapZones: TapZoneAction[]
): TapZoneAction {
  const col = Math.min(2, Math.max(0, Math.floor(xRatio * 3)));
  const row = Math.min(2, Math.max(0, Math.floor(yRatio * 3)));
  const idx = row * 3 + col;
  return tapZones[idx] ?? 'default';
}

export function clampByte(n: number): number {
  return Math.max(0, Math.min(255, Math.round(n)));
}

export function rgbToHex(r: number, g: number, b: number): string {
  const toHex = (v: number) => clampByte(v).toString(16).padStart(2, '0').toUpperCase();
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`;
}

export function hexToRgb(hex: string): { r: number; g: number; b: number } {
  const clean = hex.replace('#', '').trim();
  const body = clean.length === 8 ? clean.slice(2) : clean;
  if (body.length === 3) {
    return {
      r: parseInt(body[0] + body[0], 16) || 0,
      g: parseInt(body[1] + body[1], 16) || 0,
      b: parseInt(body[2] + body[2], 16) || 0,
    };
  }
  return {
    r: parseInt(body.slice(0, 2), 16) || 0,
    g: parseInt(body.slice(2, 4), 16) || 0,
    b: parseInt(body.slice(4, 6), 16) || 0,
  };
}

/**
 * Converts HSV (h: 0..360, s: 0..1, v: 0..1) to RGB (0..255).
 */
export function hsvToRgb(h: number, s: number, v: number): { r: number; g: number; b: number } {
  const hue = ((h % 360) + 360) % 360;
  const c = v * s;
  const x = c * (1 - Math.abs(((hue / 60) % 2) - 1));
  const m = v - c;
  let r1 = 0,
    g1 = 0,
    b1 = 0;

  if (hue < 60) [r1, g1, b1] = [c, x, 0];
  else if (hue < 120) [r1, g1, b1] = [x, c, 0];
  else if (hue < 180) [r1, g1, b1] = [0, c, x];
  else if (hue < 240) [r1, g1, b1] = [0, x, c];
  else if (hue < 300) [r1, g1, b1] = [x, 0, c];
  else [r1, g1, b1] = [c, 0, x];

  return {
    r: clampByte((r1 + m) * 255),
    g: clampByte((g1 + m) * 255),
    b: clampByte((b1 + m) * 255),
  };
}

export function rgbToHsv(r: number, g: number, b: number): { h: number; s: number; v: number } {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const d = max - min;
  let h = 0;
  if (d !== 0) {
    if (max === rn) h = 60 * (((gn - bn) / d) % 6);
    else if (max === gn) h = 60 * ((bn - rn) / d + 2);
    else h = 60 * ((rn - gn) / d + 4);
  }
  if (h < 0) h += 360;
  const s = max === 0 ? 0 : d / max;
  return { h, s, v: max };
}

function makeSvgPatternDataUrl(svgBody: string, width: number, height: number): string {
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${width}" height="${height}" viewBox="0 0 ${width} ${height}">${svgBody}</svg>`;
  const encoded = encodeURIComponent(svg)
    .replace(/\(/g, '%28')
    .replace(/\)/g, '%29')
    .replace(/'/g, '%27')
    .replace(/!/g, '%21')
    .replace(/\*/g, '%2A');
  return `data:image/svg+xml;utf8,${encoded}`;
}

export interface BackgroundTexturePreset {
  id: string;
  label: string;
  textureMode: 'none' | 'starry' | 'paper' | 'custom';
  previewBg: string;
  dataUrl?: string;
  isTiled?: boolean;
}

export const BACKGROUND_TEXTURE_PRESETS: BackgroundTexturePreset[] = [
  {
    id: 'solid',
    label: 'Solid Flat',
    textureMode: 'none',
    previewBg: '#1E2430',
  },
  {
    id: 'starry',
    label: 'Starry Night',
    textureMode: 'starry',
    previewBg: '#090B10',
  },
  {
    id: 'paper',
    label: 'Fine Paper',
    textureMode: 'paper',
    previewBg: '#EAE1CE',
  },
  {
    id: 'linen',
    label: 'Woven Linen',
    textureMode: 'custom',
    previewBg: '#DED7C8',
    isTiled: true,
    dataUrl: makeSvgPatternDataUrl(
      '<rect width="120" height="120" fill="#DDD5C3"/><path d="M0 10H120M0 30H120M0 50H120M0 70H120M0 90H120M0 110H120" stroke="#B7AD96" stroke-width="0.8" opacity="0.35"/><path d="M10 0V120M30 0V120M50 0V120M70 0V120M90 0V120M110 0V120" stroke="#9F947E" stroke-width="0.7" opacity="0.28"/>',
      120,
      120
    ),
  },
  {
    id: 'parchment-grain',
    label: 'Aged Parchment',
    textureMode: 'custom',
    previewBg: '#E6D8B8',
    dataUrl: makeSvgPatternDataUrl(
      '<defs><radialGradient id="g" cx="50%" cy="45%" r="70%"><stop offset="0%" stop-color="#F6ECD5"/><stop offset="100%" stop-color="#CDB991"/></radialGradient></defs><rect width="240" height="240" fill="url(#g)"/><circle cx="42" cy="60" r="1.4" fill="#8C734B" opacity="0.2"/><circle cx="170" cy="145" r="1.8" fill="#8C734B" opacity="0.16"/><circle cx="95" cy="200" r="1.1" fill="#8C734B" opacity="0.22"/>',
      240,
      240
    ),
  },
  {
    id: 'slate-mist',
    label: 'Midnight Mist',
    textureMode: 'custom',
    previewBg: '#121824',
    dataUrl: makeSvgPatternDataUrl(
      '<defs><linearGradient id="m" x1="0%" y1="0%" x2="100%" y2="100%"><stop offset="0%" stop-color="#0E131D"/><stop offset="50%" stop-color="#192334"/><stop offset="100%" stop-color="#0B0F17"/></linearGradient></defs><rect width="240" height="240" fill="url(#m)"/><circle cx="65" cy="75" r="55" fill="#38BDF8" opacity="0.06"/><circle cx="185" cy="175" r="65" fill="#6366F1" opacity="0.07"/>',
      240,
      240
    ),
  },
];

export function isTiledTexturePreset(url?: string): boolean {
  if (!url) return false;
  return BACKGROUND_TEXTURE_PRESETS.some((p) => p.isTiled && p.dataUrl === url);
}

export function sanitizeHexColor(hex?: string, fallback = '#38BDF8'): string {
  if (typeof hex !== 'string') return fallback;
  const trimmed = hex.trim();
  return /^#[0-9a-fA-F]{3,8}$/.test(trimmed) ? trimmed : fallback;
}

export function isSafeImageUrl(url?: string): boolean {
  if (typeof url !== 'string') return false;
  const trimmed = url.trim();
  if (!trimmed || /["'()\\<>\r\n]/.test(trimmed)) return false;
  if (/^data:image\/(png|jpeg|jpg|webp|gif|svg\+xml);(base64|utf8),/i.test(trimmed)) {
    const payload = trimmed.slice(trimmed.indexOf(',') + 1);
    return payload.length > 0 && !/;/.test(payload);
  }
  if (/;/.test(trimmed)) return false;
  if (/^(\/|\.\/|https:\/\/|http:\/\/)/i.test(trimmed)) {
    return true;
  }
  return false;
}

export function isValidFontBinary(bytes: Uint8Array): boolean {
  if (bytes.length < 12) return false;
  const tag = String.fromCharCode(bytes[0], bytes[1], bytes[2], bytes[3]);
  // TTF sfnt (00 01 00 00, 'true', 'typ1'), OTF ('OTTO'), WOFF ('wOFF'), WOFF2 ('wOF2'), TTC ('ttcf')
  if (
    (bytes[0] === 0x00 && bytes[1] === 0x01 && bytes[2] === 0x00 && bytes[3] === 0x00) ||
    tag === 'true' ||
    tag === 'typ1' ||
    tag === 'OTTO' ||
    tag === 'wOFF' ||
    tag === 'wOF2' ||
    tag === 'ttcf'
  ) {
    return true;
  }
  // EOT magic bytes 0x50 0x4C ('LP') at offset 34
  if (bytes.length > 36 && bytes[34] === 0x50 && bytes[35] === 0x4c) {
    return true;
  }
  return false;
}

export function toggleTextAlign(current: TextAlignMode, target: TextAlignMode): TextAlignMode {
  if (target !== 'epub-default' && current === target) {
    return 'epub-default';
  }
  return target;
}

export function toggleFontFamily(current: string | undefined, target: string): string {
  if (target !== 'epub-default' && current === target) {
    return 'epub-default';
  }
  return target;
}

export function toggleBackgroundPreset(
  current: { texture: TextureMode; customBgImage?: string; opacity: number },
  preset: BackgroundTexturePreset
): { texture: TextureMode; customBgImage?: string; opacity: number } {
  const isAlreadyActive =
    preset.textureMode === 'custom'
      ? current.texture === 'custom' && current.customBgImage === preset.dataUrl
      : current.texture === preset.textureMode && !isSafeImageUrl(current.customBgImage);

  if (isAlreadyActive && preset.textureMode !== 'none') {
    return {
      texture: 'none',
      customBgImage: undefined,
      opacity: 0,
    };
  }

  return {
    texture: preset.textureMode,
    customBgImage: preset.dataUrl,
    opacity:
      preset.textureMode === 'none'
        ? 0
        : current.opacity <= 0.05
          ? 0.85
          : current.opacity,
  };
}

export type ShelfFilter = 'all' | 'reading' | 'favorites' | 'finished';

export function toggleShelfFilter(current: ShelfFilter, target: ShelfFilter): ShelfFilter {
  if (target !== 'all' && current === target) {
    return 'all';
  }
  return target;
}

export interface ChromeTapDecision {
  action: 'dismiss' | 'open' | 'absorb' | 'none';
  nextLastTapAt: number;
  nextDismissedAt: number;
}

/**
 * Coordinates center tap / double-tap transitions for the reader chrome menu & system bars.
 * Guarantees that double-clicking/tapping to dismiss an open menu never re-opens it on click #2.
 */
export function decideChromeTapAction(params: {
  showChrome: boolean;
  isDoubleTap: boolean;
  now: number;
  lastTapAt: number;
  lastDismissedAt: number;
  doubleTapWindowMs?: number;
  dismissCooldownMs?: number;
}): ChromeTapDecision {
  const doubleWindow = params.doubleTapWindowMs ?? 320;
  const dismissCooldown = params.dismissCooldownMs ?? 380;

  if (params.showChrome) {
    return {
      action: 'dismiss',
      nextLastTapAt: 0,
      nextDismissedAt: params.now,
    };
  }

  if (params.lastDismissedAt > 0 && params.now - params.lastDismissedAt < dismissCooldown) {
    return {
      action: 'absorb',
      nextLastTapAt: 0,
      nextDismissedAt: params.lastDismissedAt,
    };
  }

  const rapidRepeat =
    params.isDoubleTap ||
    (params.lastTapAt > 0 && params.now - params.lastTapAt < doubleWindow);

  if (rapidRepeat) {
    return {
      action: 'open',
      nextLastTapAt: 0,
      nextDismissedAt: params.lastDismissedAt,
    };
  }

  return {
    action: 'none',
    nextLastTapAt: params.now,
    nextDismissedAt: params.lastDismissedAt,
  };
}

export function clampFontSizeInt(val: number, min = 10, max = 36): number {
  if (!Number.isFinite(val)) return 18;
  return Math.min(max, Math.max(min, Math.round(val)));
}

export function computeEdgeSwipeAdjustment(
  side: 'left' | 'right',
  startValue: number,
  deltaY: number
): { value: number; hudLabel: string } {
  if (side === 'left') {
    const screenDimmer = Math.max(0, Math.min(70, Math.round(startValue - deltaY * 0.25)));
    return { value: screenDimmer, hudLabel: `Brightness: ${100 - screenDimmer}%` };
  }
  const fontSize = clampFontSizeInt(startValue + deltaY * 0.04, 10, 36);
  return { value: fontSize, hudLabel: `Font Size: ${fontSize}` };
}

export function computeEdgeSwipeAdjustment(
  side: 'left' | 'right',
  startValue: number,
  deltaY: number
): { value: number; hudLabel: string } {
  if (side === 'left') {
    const screenDimmer = Math.max(0, Math.min(70, Math.round(startValue - deltaY * 0.25)));
    return { value: screenDimmer, hudLabel: `Brightness: ${100 - screenDimmer}%` };
  }
  const fontSize = clampFontSizeInt(startValue + deltaY * 0.04, 10, 36);
  return { value: fontSize, hudLabel: `Font Size: ${fontSize}` };
}

export function fontSizeFromScrollTop(
  scrollTop: number,
  itemHeight: number,
  min = 10,
  max = 36
): number {
  const safeHeight = Math.max(1, itemHeight);
  const offsetIndex = Math.round((Number.isFinite(scrollTop) ? scrollTop : 0) / safeHeight);
  return Math.min(max, Math.max(min, min + offsetIndex));
}

export function scrollTopForFontSize(
  value: number,
  itemHeight: number,
  min = 10,
  max = 36
): number {
  const clamped = clampFontSizeInt(value, min, max);
  return (clamped - min) * Math.max(1, itemHeight);
}

export const PENDING_OPEN_BOOK_STORAGE_KEY = 'bf_pending_open_book_id';

export function markPendingBookOpen(
  bookId: string,
  storage?: Pick<Storage, 'setItem'> | null
): void {
  const target = storage ?? (typeof localStorage !== 'undefined' ? localStorage : null);
  if (!target || !bookId) return;
  try {
    target.setItem(PENDING_OPEN_BOOK_STORAGE_KEY, bookId);
  } catch {
    // Ignore storage unavailability
  }
}

export function clearPendingBookOpen(
  expectedBookId?: string,
  storage?: Pick<Storage, 'getItem' | 'removeItem'> | null
): void {
  const target = storage ?? (typeof localStorage !== 'undefined' ? localStorage : null);
  if (!target) return;
  try {
    if (expectedBookId) {
      const current = target.getItem(PENDING_OPEN_BOOK_STORAGE_KEY);
      if (current && current !== expectedBookId) return;
    }
    target.removeItem(PENDING_OPEN_BOOK_STORAGE_KEY);
  } catch {
    // Ignore storage unavailability
  }
}

export function consumePendingBookCrashId(
  storage?: Pick<Storage, 'getItem' | 'removeItem'> | null
): string | null {
  const target = storage ?? (typeof localStorage !== 'undefined' ? localStorage : null);
  if (!target) return null;
  try {
    const val = target.getItem(PENDING_OPEN_BOOK_STORAGE_KEY);
    if (val) {
      target.removeItem(PENDING_OPEN_BOOK_STORAGE_KEY);
      return val;
    }
    return null;
  } catch {
    return null;
  }
}

/**
 * Resolves which book (if any) BookFlow should open immediately at startup:
 * - Honors explicit launch targets (?openBookId= or native pending intent) even if library view wasn't requested
 * - Respects ?view=library escape hatch when no explicit book ID was targeted
 * - Skips `skipBookId` when recovering from a previous mid-open crash
 * - Otherwise picks the most recently read book (`lastReadAt` descending), or null if library is empty
 */
export function resolveStartupBookTarget(params: {
  books: BookRecord[];
  queryOpenBookId?: string | null;
  nativeOpenBookId?: string | null;
  openLibraryOnly?: boolean;
  skipBookId?: string | null;
}): BookRecord | null {
  const { books, queryOpenBookId, nativeOpenBookId, openLibraryOnly, skipBookId } = params;
  if (!Array.isArray(books) || books.length === 0) return null;

  const explicitId = queryOpenBookId || nativeOpenBookId || null;
  if (explicitId) {
    const matched = books.find((b) => b.id === explicitId);
    if (matched) return matched;
  }

  if (openLibraryOnly) return null;

  const candidates = skipBookId ? books.filter((b) => b.id !== skipBookId) : books;
  if (candidates.length === 0) return null;

  let best = candidates[0];
  for (let i = 1; i < candidates.length; i++) {
    if ((candidates[i].lastReadAt || 0) > (best.lastReadAt || 0)) {
      best = candidates[i];
    }
  }
  return best;
}
