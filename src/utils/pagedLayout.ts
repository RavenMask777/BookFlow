export interface PagedLayoutGeometry {
  width: number;
  height: number;
  marginLeft: number;
  marginRight: number;
  marginTop: number;
  marginBottom: number;
  isTwoColumn: boolean;
  columnWidth: number;
  columnGap: number;
  innerHeight: number;
}

export function computePagedLayoutGeometry(params: {
  containerWidth: number;
  containerHeight: number;
  marginLeft: number;
  marginRight: number;
  marginTop: number;
  marginBottom: number;
  twoColumnOnWide: boolean;
}): PagedLayoutGeometry {
  const width = Math.max(200, Math.floor(params.containerWidth));
  const height = Math.max(160, Math.floor(params.containerHeight));
  const maxSingleSide = Math.max(0, Math.floor(width / 4));
  const marginLeft = Math.min(maxSingleSide, Math.max(0, Math.round(params.marginLeft)));
  const marginRight = Math.min(maxSingleSide, Math.max(0, Math.round(params.marginRight)));
  const marginTop = Math.min(Math.floor(height / 3), Math.max(0, Math.round(params.marginTop)));
  const marginBottom = Math.min(Math.floor(height / 3), Math.max(0, Math.round(params.marginBottom)));

  const columnGap = Math.max(0, marginLeft + marginRight);
  const isTwoColumn = Boolean(params.twoColumnOnWide && width >= 900);

  // In single-column mode: innerW = width - (ml + mr), columnGap = ml + mr -> col stride = width.
  // In two-column spread mode: innerW = width - columnGap = 2 * usedColW + columnGap
  // -> page stride = 2 * (usedColW + columnGap) = width. Subtracting 1px ensures CSS multi-col
  // never drops from 2 columns down to 1 on odd container widths.
  const columnWidth = isTwoColumn
    ? Math.max(120, Math.floor((width - 2 * columnGap) / 2) - 1)
    : Math.max(120, width - columnGap);

  const innerHeight = Math.max(80, height - marginTop - marginBottom);

  return {
    width,
    height,
    marginLeft,
    marginRight,
    marginTop,
    marginBottom,
    isTwoColumn,
    columnWidth,
    columnGap,
    innerHeight,
  };
}

export function computePagedTotalPages(scrollWidth: number, pageWidth: number): number {
  if (!Number.isFinite(scrollWidth) || !Number.isFinite(pageWidth) || pageWidth <= 0 || scrollWidth <= 0) {
    return 1;
  }
  return Math.max(1, Math.ceil((scrollWidth - 2) / pageWidth));
}

export function computeFragmentPageIndex(params: {
  elementLeft: number;
  proseLeft: number;
  pageWidth: number;
  totalPages: number;
}): number {
  const { elementLeft, proseLeft, pageWidth, totalPages } = params;
  if (!Number.isFinite(pageWidth) || pageWidth <= 0) return 0;
  const offsetInProse = Math.max(0, elementLeft - proseLeft);
  const rawPage = Math.floor((offsetInProse + 2) / pageWidth);
  return Math.min(Math.max(0, totalPages - 1), Math.max(0, rawPage));
}
