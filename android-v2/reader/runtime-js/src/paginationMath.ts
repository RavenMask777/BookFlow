export type PaginationMode =
  | 'PROTO_A_NATIVE_SCROLL'
  | 'PROTO_A_JS_SCROLL'
  | 'PROTO_B_CONTROLLED_LAYOUT'
  | 'VERTICAL_SCROLL';

export interface ReaderBridgeMessage {
  type: string;
  sessionId: string;
  payload?: Record<string, unknown>;
}

export interface DurableAnchor {
  elementPath: string;
  elementId?: string;
  textOffset: number;
  quotePrefix: string;
  quoteExact: string;
  quoteSuffix: string;
  chapterProgress: number;
}

export interface PageLayoutResult {
  mode: PaginationMode;
  layoutVersion: number;
  pageCount: number;
  currentPage: number;
  viewportWidth: number;
  viewportHeight: number;
  scrollWidth: number;
  scrollHeight: number;
  pageBreaksY: number[];
  measureMs: number;
}

/**
 * Pure helper: computes non-clipping vertical page break Y offsets for Prototype B
 * given element bottom/top line rects inside a single spine chapter document.
 */
export interface LineBox {
  top: number;
  bottom: number;
}

export function computeControlledPageBreaks(
  lines: ReadonlyArray<LineBox>,
  viewportHeight: number,
  totalHeight: number
): number[] {
  const safeHeight = Math.max(1, Math.floor(viewportHeight));
  const safeTotal = Math.max(safeHeight, Math.ceil(totalHeight));
  if (lines.length === 0) {
    const breaks: number[] = [0];
    for (let y = safeHeight; y < safeTotal; y += safeHeight) {
      breaks.push(y);
    }
    return breaks;
  }

  const sorted = [...lines]
    .filter((b) => Number.isFinite(b.top) && Number.isFinite(b.bottom) && b.bottom > b.top)
    .sort((a, b) => a.top - b.top || a.bottom - b.bottom);

  const breaks: number[] = [0];
  let pageStart = 0;

  for (const box of sorted) {
    // Ignore boxes completely above current page
    if (box.bottom <= pageStart) continue;
    const pageLimit = pageStart + safeHeight;
    if (box.bottom <= pageLimit) continue;

    // Box crosses the bottom of the current page.
    // If starting the box cleanly on a new page makes sense (box began below pageStart + 4px),
    // break cleanly at box.top; otherwise if a single oversized image/table exceeds viewportHeight,
    // advance by at least safeHeight so progress never stalls.
    const nextBreak = box.top > pageStart + 4 ? Math.floor(box.top) : pageStart + safeHeight;
    if (nextBreak > pageStart && nextBreak < safeTotal) {
      breaks.push(nextBreak);
      pageStart = nextBreak;
    } else if (nextBreak >= safeTotal) {
      break;
    }
  }

  // Ensure tail content beyond the last break + viewportHeight gets trailing pages
  while (breaks[breaks.length - 1] + safeHeight < safeTotal - 2) {
    breaks.push(breaks[breaks.length - 1] + safeHeight);
  }

  return breaks;
}

export function computeColumnPageCount(scrollWidth: number, viewportWidth: number): number {
  const safeViewport = Math.max(1, viewportWidth);
  const safeScroll = Math.max(safeViewport, scrollWidth);
  // Tolerate sub-pixel rounding (<= 2px) so a 1-page chapter does not become 2 blank pages
  const raw = (safeScroll - 2) / safeViewport;
  return Math.max(1, Math.ceil(raw));
}

export function clampPageIndex(index: number, pageCount: number): number {
  if (!Number.isFinite(index)) return 0;
  const maxIndex = Math.max(0, pageCount - 1);
  return Math.min(maxIndex, Math.max(0, Math.round(index)));
}

export function isStaleSession(activeSessionId: string, incomingSessionId?: string): boolean {
  if (!activeSessionId || !incomingSessionId) return true;
  return activeSessionId !== incomingSessionId;
}

export function escapeCssString(value: string): string {
  return value.replace(/\\/g, '\\\\').replace(/'/g, "\\'");
}
