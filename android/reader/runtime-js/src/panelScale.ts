export const PANEL_SCALE_MIN = 60;
export const PANEL_SCALE_MAX = 140;
export const PANEL_SCALE_STEP = 5;

const EXPLICIT_PANEL_TOKEN_RE =
  /(?:^|[\s_-])(?:sys|system|status|stat|panel|card|box|callout|chatlog|chatbox|quest|skill|window|notification|notice|volbox|statbox|statusbox|sysbox|legacy-panel)(?:$|[\s_-])/i;

const EXCLUDED_CLASS_RE =
  /(?:^|[\s_-])(?:cover|test-block|chapter|bf-table-scroll|bf-is-cover|footnote|endnote|noteref|toc|nav)(?:$|[\s_-])/i;

const BLOCK_PANEL_DISPLAY_RE = /^(?:block|flow-root|flex|grid|table|list-item)$/i;

export function normalizePanelScalePercent(raw: number | undefined | null): number {
  if (typeof raw !== 'number' || !Number.isFinite(raw)) return 100;
  const clamped = Math.max(PANEL_SCALE_MIN, Math.min(PANEL_SCALE_MAX, raw));
  return Math.round(clamped / PANEL_SCALE_STEP) * PANEL_SCALE_STEP;
}

export function isExplicitPanelToken(classAndId: string): boolean {
  const s = (classAndId || '').trim();
  if (!s) return false;
  if (EXCLUDED_CLASS_RE.test(s)) return false;
  return EXPLICIT_PANEL_TOKEN_RE.test(s);
}

export function buildPanelScaleCss(
  rawPanelScalePercent: number,
  _maxTableImgWidthPx: number,
  maxMediaHeightPx?: number
): string {
  const norm = normalizePanelScalePercent(rawPanelScalePercent);
  if (norm === 100) return '';
  const z = Number((norm / 100).toFixed(2));
  const maxHCss =
    typeof maxMediaHeightPx === 'number' && Number.isFinite(maxMediaHeightPx) && maxMediaHeightPx > 0
      ? `#bf-reader-content [data-bf-panel="1"] :is(img,svg){max-height:${Math.max(48, Math.round(maxMediaHeightPx / z))}px!important}`
      : '';
  return (
    `#bf-reader-content [data-bf-panel="1"]{zoom:${z};max-width:-webkit-fill-available!important}` +
    `#bf-reader-content [data-bf-panel="1"] :is(pre,figure){max-width:-webkit-fill-available!important}` +
    maxHCss +
    `#bf-reader-content [data-bf-panel="1"] :is(img,svg):not(td img,th img,td svg,th svg){max-width:-webkit-fill-available!important}`
  );
}

export interface PanelCandidateMetrics {
  tagName: string;
  classAndId: string;
  display: string;
  position: string;
  inCover: boolean;
  isGradientOrBgBox: boolean;
  borderTopPx: number;
  borderRightPx: number;
  borderBottomPx: number;
  borderLeftPx: number;
  hasDistinctBg: boolean;
  paddingMaxPx: number;
  textLen: number;
  rootTextLen: number;
  paragraphCount: number;
  isDirectRootChild: boolean;
  hasMediaOnly: boolean;
}

export function isPanelCandidateFromMetrics(m: PanelCandidateMetrics): boolean {
  const tag = (m.tagName || '').toUpperCase();
  if (!tag || m.inCover) return false;
  if (
    tag === 'HTML' ||
    tag === 'BODY' ||
    tag === 'IMG' ||
    tag === 'SVG' ||
    tag === 'PICTURE' ||
    tag === 'FIGURE' ||
    tag === 'PRE' ||
    tag === 'CODE' ||
    tag === 'HR' ||
    tag === 'LI' ||
    tag === 'SPAN' ||
    tag === 'A'
  ) {
    return false;
  }
  if (!BLOCK_PANEL_DISPLAY_RE.test(m.display || '')) return false;
  if (m.position === 'fixed') return false;
  if (m.hasMediaOnly || m.textLen <= 0) return false;
  if (EXCLUDED_CLASS_RE.test(m.classAndId || '')) return false;

  const hasFourSidedBorder =
    m.borderTopPx > 0.5 &&
    m.borderRightPx > 0.5 &&
    m.borderBottomPx > 0.5 &&
    m.borderLeftPx > 0.5;
  const isExplicit = isExplicitPanelToken(m.classAndId);

  // Never zoom a wrapper enclosing almost the entire chapter.
  if (m.rootTextLen > 0) {
    const share = m.textLen / m.rootTextLen;
    if (m.isDirectRootChild && m.paragraphCount >= 4 && share >= 0.8) {
      return false;
    }
    if (!isExplicit && m.paragraphCount > 15 && share >= 0.7) {
      return false;
    }
  }

  // Require clear visual box framing or explicit panel class + visual box trait.
  if (m.isGradientOrBgBox) return true;
  if (hasFourSidedBorder) {
    // Skip unpadded <table> layouts only if they are plain prose containers with many paragraphs.
    if (tag === 'TABLE') return true;
    return true;
  }
  if (isExplicit && (m.hasDistinctBg || m.paddingMaxPx >= 4)) return true;
  return false;
}
