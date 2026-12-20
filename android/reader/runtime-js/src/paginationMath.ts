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

  let isSorted = true;
  const filtered: LineBox[] = [];
  let prevTop = -Infinity;
  let prevBottom = -Infinity;
  for (let i = 0; i < lines.length; i++) {
    const b = lines[i];
    if (!Number.isFinite(b.top) || !Number.isFinite(b.bottom)) continue;
    const top = b.top < 0 ? 0 : b.top;
    const bottom = b.bottom;
    if (bottom <= top) continue;
    if (top < prevTop || (top === prevTop && bottom < prevBottom)) {
      isSorted = false;
    }
    prevTop = top;
    prevBottom = bottom;
    filtered.push(top === b.top ? b : { top, bottom });
  }
  if (!isSorted) {
    filtered.sort((a, b) => a.top - b.top || a.bottom - b.bottom);
  }

  const breaks: number[] = [0];
  let pageStart = 0;

  for (let i = 0; i < filtered.length; i++) {
    const box = filtered[i];
    // Ignore boxes completely above current page
    if (box.bottom <= pageStart) continue;

    // Advance across one or more pages until the entire box fits or reaches safeTotal.
    while (box.bottom > pageStart + safeHeight) {
      const nextBreak = box.top > pageStart + 4 ? Math.floor(box.top) : pageStart + safeHeight;
      if (nextBreak <= pageStart || nextBreak >= safeTotal) {
        break;
      }
      breaks.push(nextBreak);
      pageStart = nextBreak;
    }
  }

  // Ensure tail content beyond the last break + viewportHeight gets trailing pages
  while (breaks[breaks.length - 1] + safeHeight < safeTotal - 2) {
    breaks.push(breaks[breaks.length - 1] + safeHeight);
  }

  return breaks;
}

export interface ColumnLayoutSpec {
  columnsPerViewport: number;
  columnWidthPx: number;
  columnGapPx: number;
  contentMaxWidthPx: number;
}

export function computeColumnLayoutSpec(params: {
  viewportWidthPx: number;
  marginLeftPx: number;
  marginRightPx: number;
  twoColumnOnWide: boolean;
}): ColumnLayoutSpec {
  const rawVw = Number.isFinite(params.viewportWidthPx) ? params.viewportWidthPx : 360;
  const safeVw = Math.max(120, Math.round(rawVw * 1000) / 1000);
  const marginL = Math.max(0, Math.floor(params.marginLeftPx));
  const marginR = Math.max(0, Math.floor(params.marginRightPx));
  if (params.twoColumnOnWide && safeVw >= 700) {
    const gap = Math.max(16, marginL + marginR);
    const colW = Math.max(120, Math.round(((safeVw - marginL - marginR - gap) / 2) * 1000) / 1000);
    return {
      columnsPerViewport: 2,
      columnWidthPx: colW,
      columnGapPx: gap,
      contentMaxWidthPx: colW,
    };
  }
  const colW = Math.max(120, Math.round((safeVw - marginL - marginR) * 1000) / 1000);
  return {
    columnsPerViewport: 1,
    columnWidthPx: colW,
    columnGapPx: marginL + marginR,
    contentMaxWidthPx: colW,
  };
}

export function computeColumnPageCount(scrollWidth: number, viewportWidth: number): number {
  const safeViewport = Math.max(1, viewportWidth);
  const safeScroll = Math.max(safeViewport, scrollWidth);
  // Tolerate sub-pixel rounding (<= 2px) so a 1-page chapter does not become 2 blank pages
  const raw = (safeScroll - 2) / safeViewport;
  return Math.max(1, Math.ceil(raw));
}

export function computeColumnEndSpacerLeftPx(pageCount: number, viewportWidth: number): number {
  const safePages = Math.max(1, Math.floor(Number.isFinite(pageCount) ? pageCount : 1));
  const safeVw = Math.max(1, Number.isFinite(viewportWidth) ? viewportWidth : 360);
  return Math.max(0, Math.round((safePages * safeVw - 1) * 1000) / 1000);
}

export function shouldPreserveEndOnReflow(
  pendingScrollToEnd: boolean,
  userMovedSinceLoad: boolean
): boolean {
  return Boolean(pendingScrollToEnd && !userMovedSinceLoad);
}

export function clampPageIndex(index: number, pageCount: number): number {
  if (!Number.isFinite(index)) return 0;
  const maxIndex = Math.max(0, pageCount - 1);
  return Math.min(maxIndex, Math.max(0, Math.round(index)));
}

/**
 * Snaps a non-zero container CSS pixel offset (e.g. Proto B vertical slice or scroll offset)
 * to the nearest physical device pixel boundary so glyphs do not land on fractional subpixels
 * on non-integer DPR panels (e.g. 2.625x / 2.75x) without modifying requested font sizes.
 */
export function snapCssOffsetToPhysicalPixel(offsetCssPx: number, devicePixelRatio = 1): number {
  if (!Number.isFinite(offsetCssPx) || offsetCssPx === 0) return 0;
  const safeDpr = Number.isFinite(devicePixelRatio) && devicePixelRatio > 0 ? Math.min(8, Math.max(0.5, devicePixelRatio)) : 1;
  return Math.round(Math.round(offsetCssPx * safeDpr) / safeDpr * 10000) / 10000;
}

export function formatCrispTranslateY(offsetYPx: number, devicePixelRatio = 1): string {
  if (!Number.isFinite(offsetYPx) || offsetYPx <= 0) return 'none';
  const snapped = snapCssOffsetToPhysicalPixel(offsetYPx, devicePixelRatio);
  return snapped <= 0 ? 'none' : `translateY(-${snapped}px)`;
}

export function isStaleSession(activeSessionId: string, incomingSessionId?: string): boolean {
  if (!activeSessionId || !incomingSessionId) return true;
  return activeSessionId !== incomingSessionId;
}

export function escapeCssString(value: string): string {
  return value.replace(/\\/g, '\\\\').replace(/'/g, "\\'");
}

export interface SelectionBoundsRatio {
  left: number;
  top: number;
  right: number;
  bottom: number;
}

export function normalizeSelectionRect(
  rect: { left: number; top: number; right: number; bottom: number },
  viewportWidth: number,
  viewportHeight: number
): SelectionBoundsRatio {
  const safeW = Math.max(1, viewportWidth);
  const safeH = Math.max(1, viewportHeight);
  const clamp01 = (v: number): number => (Number.isFinite(v) ? Math.min(1, Math.max(0, v)) : 0);
  const left = clamp01(rect.left / safeW);
  const right = Math.max(left, clamp01(rect.right / safeW));
  const top = clamp01(rect.top / safeH);
  const bottom = Math.max(top, clamp01(rect.bottom / safeH));
  return { left, top, right, bottom };
}

export function computeRestoredVerticalScrollY(params: {
  oldScrollY: number;
  oldMaxScroll: number;
  newMaxScroll: number;
  anchorDeltaPx?: number;
}): number {
  const safeNewMax = Math.max(0, Number.isFinite(params.newMaxScroll) ? params.newMaxScroll : 0);
  if (safeNewMax === 0) return 0;
  const safeOldY = Math.max(0, Number.isFinite(params.oldScrollY) ? params.oldScrollY : 0);
  if (safeOldY === 0) return 0;
  if (typeof params.anchorDeltaPx === 'number' && Number.isFinite(params.anchorDeltaPx)) {
    const adjusted = safeOldY + params.anchorDeltaPx;
    return Math.min(safeNewMax, Math.max(0, Math.round(adjusted)));
  }
  const safeOldMax = Math.max(1, Number.isFinite(params.oldMaxScroll) ? params.oldMaxScroll : 1);
  const ratio = Math.min(1, Math.max(0, safeOldY / safeOldMax));
  return Math.min(safeNewMax, Math.max(0, Math.round(ratio * safeNewMax)));
}

/**
 * Aligns a target element's viewport top to desiredTopPx without centering
 * (preventing repeated anchor restores in vertical scroll mode from ratcheting upward).
 */
export function computeAnchoredVerticalScrollY(params: {
  currentScrollY: number;
  elementTopPx: number;
  desiredTopPx: number;
  maxScrollY: number;
}): number {
  const safeMax = Math.max(0, Number.isFinite(params.maxScrollY) ? params.maxScrollY : 0);
  if (safeMax === 0) return 0;
  const safeCur = Number.isFinite(params.currentScrollY) ? params.currentScrollY : 0;
  const safeElTop = Number.isFinite(params.elementTopPx) ? params.elementTopPx : 0;
  const safeDesired = Number.isFinite(params.desiredTopPx) ? params.desiredTopPx : 0;
  return Math.min(safeMax, Math.max(0, Math.round(safeCur + (safeElTop - safeDesired))));
}

/**
 * Finds the 0-based page index containing a block whose top offset relative to the
 * content wrapper is elementTopPx, given sorted pageBreaksY offsets.
 */
export function findPageIndexForBreakOffset(
  pageBreaksY: number[],
  elementTopPx: number,
  tolerancePx = 12
): number {
  if (!Array.isArray(pageBreaksY) || pageBreaksY.length === 0) return 0;
  const safeTop = Number.isFinite(elementTopPx) ? elementTopPx : 0;
  const safeTol = Number.isFinite(tolerancePx) ? tolerancePx : 12;
  let chosen = 0;
  for (let i = 0; i < pageBreaksY.length; i++) {
    if (pageBreaksY[i] <= safeTop + safeTol) chosen = i;
    else break;
  }
  return clampPageIndex(chosen, pageBreaksY.length);
}

export interface ControlledLayoutKeyInput {
  mode: PaginationMode;
  viewportWidthPx: number;
  viewportHeightPx: number;
  marginLeftPx: number;
  marginRightPx: number;
  marginTopPx: number;
  marginBottomPx: number;
  fontFamilyCss: string;
  effectiveFontPx: number;
  fontWeight: number;
  fontItalic: boolean;
  lineHeight: number;
  paragraphSpacingEm: number;
  letterSpacingEm: number;
  textAlign: string;
  hyphenation: boolean;
  indentFirstLineEm: number;
  trimBlankLines: boolean;
  twoColumnOnWide: boolean;
  usePublisherStyles: boolean;
  preservePublisherTypography: boolean;
  contentEpoch: number;
}

/**
 * Builds a layout-only signature key excluding color/theme/shadow/smoothing inputs so
 * purely visual style changes skip re-walking getClientRects() for unchanged page breaks.
 */
export function buildControlledLayoutSignature(input: ControlledLayoutKeyInput): string {
  return [
    input.mode,
    Math.round(input.viewportWidthPx * 100),
    Math.round(input.viewportHeightPx * 100),
    input.marginLeftPx,
    input.marginRightPx,
    input.marginTopPx,
    input.marginBottomPx,
    input.fontFamilyCss,
    Math.round(input.effectiveFontPx * 100),
    input.fontWeight,
    input.fontItalic ? 1 : 0,
    Math.round(input.lineHeight * 1000),
    Math.round(input.paragraphSpacingEm * 1000),
    Math.round(input.letterSpacingEm * 1000),
    input.textAlign,
    input.hyphenation ? 1 : 0,
    Math.round(input.indentFirstLineEm * 100),
    input.trimBlankLines ? 1 : 0,
    input.twoColumnOnWide ? 1 : 0,
    input.usePublisherStyles ? 1 : 0,
    input.preservePublisherTypography ? 1 : 0,
    input.contentEpoch,
  ].join('|');
}

