export type PaginationMode =
  | 'PROTO_A_NATIVE_SCROLL'
  | 'PROTO_A_JS_SCROLL'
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

export const MAX_SINGLE_COLUMN_WIDTH_PX = 720;
export const TWO_COLUMN_MIN_VIEWPORT_PX = 660;
export const TWO_COLUMN_MIN_COL_WIDTH_PX = 280;

export interface ColumnLayoutSpec {
  columnsPerViewport: number;
  columnWidthPx: number;
  columnGapPx: number;
  contentMaxWidthPx: number;
  effectiveMarginLeftPx: number;
  effectiveMarginRightPx: number;
}

export function computeColumnLayoutSpec(params: {
  viewportWidthPx: number;
  marginLeftPx: number;
  marginRightPx: number;
  twoColumnOnWide: boolean;
  allowTwoColumn?: boolean;
}): ColumnLayoutSpec {
  const rawVw = Number.isFinite(params.viewportWidthPx) ? params.viewportWidthPx : 360;
  const safeVw = Math.max(120, Math.round(rawVw * 1000) / 1000);
  const marginL = Math.max(0, Math.floor(params.marginLeftPx));
  const marginR = Math.max(0, Math.floor(params.marginRightPx));
  const allowTwo = params.allowTwoColumn !== false;
  if (allowTwo && params.twoColumnOnWide && safeVw >= TWO_COLUMN_MIN_VIEWPORT_PX) {
    const gap = Math.max(16, marginL + marginR);
    const colW = Math.round(((safeVw - marginL - marginR - gap) / 2) * 1000) / 1000;
    if (colW >= TWO_COLUMN_MIN_COL_WIDTH_PX) {
      return {
        columnsPerViewport: 2,
        columnWidthPx: colW,
        columnGapPx: gap,
        contentMaxWidthPx: colW,
        effectiveMarginLeftPx: marginL,
        effectiveMarginRightPx: marginR,
      };
    }
  }
  const availW = Math.max(120, Math.round((safeVw - marginL - marginR) * 1000) / 1000);
  if (availW > MAX_SINGLE_COLUMN_WIDTH_PX) {
    const extraTotal = Math.round((availW - MAX_SINGLE_COLUMN_WIDTH_PX) * 1000) / 1000;
    const extraLeft = Math.round((extraTotal / 2) * 1000) / 1000;
    const extraRight = Math.round((extraTotal - extraLeft) * 1000) / 1000;
    const effL = Math.round((marginL + extraLeft) * 1000) / 1000;
    const effR = Math.round((marginR + extraRight) * 1000) / 1000;
    return {
      columnsPerViewport: 1,
      columnWidthPx: MAX_SINGLE_COLUMN_WIDTH_PX,
      columnGapPx: Math.round((effL + effR) * 1000) / 1000,
      contentMaxWidthPx: MAX_SINGLE_COLUMN_WIDTH_PX,
      effectiveMarginLeftPx: effL,
      effectiveMarginRightPx: effR,
    };
  }
  return {
    columnsPerViewport: 1,
    columnWidthPx: availW,
    columnGapPx: marginL + marginR,
    contentMaxWidthPx: availW,
    effectiveMarginLeftPx: marginL,
    effectiveMarginRightPx: marginR,
  };
}

export interface CondenseLayoutSpec {
  active: boolean;
  condensePercent: number;
  scale: number;
  invScale: number;
  wrapperWidthPct: number;
  layoutContainerWidthPx: number;
  layoutPaddingLeftPx: number;
  layoutPaddingRightPx: number;
  layoutColumnWidthPx: number;
  layoutColumnGapPx: number;
  mediaMaxWidthCss: string;
}

/**
 * Two-step horizontal glyph-width scaling (G-6 Condense, matching Moon+ "Font Scale"):
 * widens layout boxes by 1/scale so more characters fit per line at unchanged glyph height
 * and line height, then compresses visually with scaleX(scale). Counter-scales media inside
 * the wrapper with percentage max-width so images keep natural aspect ratio and exact margins
 * even inside padded border boxes in both Vertical Scroll and Paged multi-column modes.
 */
export function computeCondenseLayoutSpec(params: {
  condensePercent?: number;
  viewportWidthPx?: number;
  marginLeftPx: number;
  marginRightPx: number;
  columnWidthPx: number;
  columnGapPx: number;
  isColumnPaged: boolean;
}): CondenseLayoutSpec {
  const raw = Number.isFinite(params.condensePercent) ? Number(params.condensePercent) : 100;
  const clamped = Math.min(125, Math.max(75, Math.round(raw / 5) * 5));
  const scale = clamped / 100;
  const invScale = 1 / scale;
  const active = clamped !== 100;
  const fallbackVw = params.columnWidthPx + params.marginLeftPx + params.marginRightPx;
  const safeVw = Number.isFinite(params.viewportWidthPx) && Number(params.viewportWidthPx) > 0
    ? Number(params.viewportWidthPx)
    : fallbackVw;
  const layoutColumnWidthPx = active
    ? Math.round(params.columnWidthPx * invScale * 1000) / 1000
    : params.columnWidthPx;
  const layoutColumnGapPx = active
    ? Math.round(params.columnGapPx * invScale * 1000) / 1000
    : params.columnGapPx;
  const layoutContainerWidthPx = active
    ? Math.round(safeVw * invScale * 1000) / 1000
    : safeVw;
  // Use scale*100% in both modes when condensing so media inside padded borders never exceeds its container.
  const mediaMaxWidthCss = active && scale < 1
    ? `${(scale * 100).toFixed(4)}%`
    : '100%';
  return {
    active,
    condensePercent: clamped,
    scale,
    invScale,
    wrapperWidthPct: active ? Math.round((100 / scale) * 10000) / 10000 : 100,
    layoutContainerWidthPx,
    layoutPaddingLeftPx: active ? Math.round(params.marginLeftPx * invScale * 1000) / 1000 : params.marginLeftPx,
    layoutPaddingRightPx: active ? Math.round(params.marginRightPx * invScale * 1000) / 1000 : params.marginRightPx,
    layoutColumnWidthPx,
    layoutColumnGapPx,
    mediaMaxWidthCss,
  };
}

/**
 * Builds compact counter-scale CSS for media, drop-caps, and ornaments when Condense != 100%.
 * Omits `min-width: 0 !important` (which collapses flex/table-cell panel images to 0-1px) and
 * prefers individual `scale` over `transform` so author transforms (e.g. translateY(-50%)) stay intact.
 * Uses doubled `#bf-reader-content#bf-reader-content` specificity so cover/block media and
 * right-/left-anchored overlays override `clampMedia`, and clamps wrapped media to avoid column bleed.
 */
export function buildCondenseCounterScaleCss(
  spec: CondenseLayoutSpec,
  useIndividualScale: boolean
): string {
  if (!spec.active) return '';
  const inv = spec.invScale.toFixed(4);
  const scaleDecl = useIndividualScale
    ? `scale:${inv} 1!important;`
    : `transform:scaleX(${inv})!important;`;
  const R = '#bf-reader-content';
  const RR = `${R}${R}`;
  const baseExcl = 'picture,svg,.dropcap,.drop-cap,.first-letter,.ornament,.asterism,.dinkus,.scene-break';
  const media = `${R} :is(img,svg,picture,video,canvas):not(:is(${baseExcl}) *)`;
  const blockMedia = `${RR}>:is(img,svg,picture),${RR} figure :is(img,svg,picture):not(:is(picture,svg) *),${RR}.bf-is-cover :is(img,svg)`;
  const rAnc = `${RR} [data-bf-r-anc]`;
  const lAnc = `${RR} [data-bf-l-anc]`;
  const dc = `${R} :is([data-bf-dc-span="1"],span.dropcap,span.drop-cap,span.first-letter)`;
  const orn = `${R} :is(.ornament,.asterism,.dinkus,.scene-break)`;
  const maxW = spec.scale < 1 ? `max-width:${spec.mediaMaxWidthCss}!important;` : '';
  const clampMedia = spec.scale < 1
    ? `${R} :is(img,svg,picture,video,canvas):not(:is(td,th,[style*="table-cell"],${baseExcl}) *){${maxW}transform-origin:left center!important}`
    : '';
  return (
    `${media}{${scaleDecl}transform-origin:center center!important}` +
    clampMedia +
    `${blockMedia}{display:block!important;margin-left:auto!important;margin-right:auto!important;transform-origin:center center!important;${maxW}}` +
    `${rAnc}{transform-origin:right center!important}` +
    `${lAnc}{transform-origin:left center!important}` +
    `${dc},${orn}{${scaleDecl}transform-origin:center center!important;${maxW}}` +
    `${orn}{margin-left:auto!important;margin-right:auto!important}` +
    `${dc}{display:inline-block}`
  );
}

/**
 * Converts wrapper.scrollWidth from widened pre-transform layout space back into visual
 * viewport pixels so CSS multi-column page counts stay exact when Condense != 100%.
 */
export function computeScaledColumnScrollWidth(
  rawWrapperScrollWidth: number,
  viewportWidth: number,
  condenseScale: number
): number {
  const safeVw = Math.max(1, Number.isFinite(viewportWidth) ? viewportWidth : 1);
  const safeScale = Number.isFinite(condenseScale) && condenseScale > 0 ? condenseScale : 1;
  const safeRaw = Number.isFinite(rawWrapperScrollWidth) ? rawWrapperScrollWidth : safeVw;
  return Math.max(safeVw, Math.ceil(safeRaw * safeScale));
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

/**
 * Root <html> layout rule. Paged modes MUST keep overflow-x:auto!important so Android
 * WebView allows programmatic scrollTo() across CSS columns (overflow-x:hidden clamps
 * scrollX to 0), while touch-action:pan-y!important disables native horizontal panning.
 */
export function buildRootHtmlLayoutCss(
  isColumnPaged: boolean,
  vw: number,
  vh: number
): string {
  return isColumnPaged
    ? `html{margin:0!important;padding:0!important;border:0!important;width:${vw}px!important;height:${vh}px!important;overflow-y:hidden!important;overflow-x:auto!important;touch-action:pan-y!important;scrollbar-width:none}`
    : `html{margin:0!important;padding:0!important;border:0!important;width:100%!important;min-height:100%!important;height:auto!important;overflow-y:visible!important;overflow-x:clip!important;scrollbar-width:none}`;
}

export function shouldPreserveEndOnReflow(
  pendingScrollToEnd: boolean,
  userMovedSinceLoad: boolean
): boolean {
  return Boolean(pendingScrollToEnd && !userMovedSinceLoad);
}

export interface AsyncRemeasureParams {
  requestedPage: number | undefined;
  scrollToEnd: boolean;
  preserveVerticalAnchor: boolean;
}

/**
 * Resolves measureAndReportLayout arguments for async remeasures (font ready,
 * image load, image transform). In VERTICAL_SCROLL, never passes currentPage
 * (which would scroll to currentPage * viewportHeight and drift down); instead
 * keeps the visible text anchor. Paged modes remain unchanged.
 */
export function resolveAsyncRemeasureParams(params: {
  mode: PaginationMode;
  currentPage: number;
  pendingScrollToEnd: boolean;
  userMovedSinceLoad: boolean;
}): AsyncRemeasureParams {
  const keepAtEnd = shouldPreserveEndOnReflow(
    params.pendingScrollToEnd,
    params.userMovedSinceLoad
  );
  if (keepAtEnd) {
    return {
      requestedPage: Number.MAX_SAFE_INTEGER,
      scrollToEnd: true,
      preserveVerticalAnchor: false,
    };
  }
  if (params.mode === 'VERTICAL_SCROLL') {
    return {
      requestedPage: undefined,
      scrollToEnd: false,
      preserveVerticalAnchor: true,
    };
  }
  return {
    requestedPage: params.currentPage,
    scrollToEnd: false,
    preserveVerticalAnchor: false,
  };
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



