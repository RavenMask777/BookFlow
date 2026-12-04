import { ContextMenuActionId } from '../types/bookflow';

export type ContextMenuPlacement = 'above' | 'below';

export interface SelectionRectInput {
  top: number;
  bottom: number;
  left: number;
  right: number;
  width: number;
}

export interface HandlePoint {
  x: number;
  y: number;
}

export interface ViewportMetrics {
  offsetLeft: number;
  offsetTop: number;
  width: number;
  height: number;
}

export interface ComputedMenuPosition {
  left: number;
  top: number;
  placement: ContextMenuPlacement;
  arrowLeft: number;
  maxMenuHeight: number;
}

export interface SecondaryActionDescriptor {
  id: ContextMenuActionId | 'speak' | 'quoteCard';
  label: string;
  group: 'reading' | 'lookup' | 'ai';
  alwaysVisible?: boolean;
}

/**
 * Organized by reader usage frequency based on modern e-reader patterns
 * (Kindle, Apple Books, Readwise Reader, KOReader, Google Play Books):
 * Primary bar handles the top 5 universal actions; secondary More drawer groups
 * Reading Tools first, Reference/Language second, and AI Assistants third.
 */
export const SECONDARY_READER_ACTIONS: SecondaryActionDescriptor[] = [
  { id: 'speak', label: 'Read Aloud', group: 'reading', alwaysVisible: true },
  { id: 'quoteCard', label: 'Quote Card', group: 'reading', alwaysVisible: true },
  { id: 'replace', label: 'Replace Term', group: 'reading' },
  { id: 'share', label: 'Share Text', group: 'reading' },
  { id: 'translate', label: 'Translate', group: 'lookup' },
  { id: 'google', label: 'Web Search', group: 'lookup' },
  { id: 'wikipedia', label: 'Wikipedia', group: 'lookup' },
  { id: 'gemini', label: 'Gemini', group: 'ai' },
  { id: 'chatgpt', label: 'ChatGPT', group: 'ai' },
  { id: 'claude', label: 'Claude', group: 'ai' },
  { id: 'grok', label: 'Grok', group: 'ai' },
];

export const CUSTOMIZABLE_SECONDARY_ITEMS: Array<{ id: ContextMenuActionId; label: string }> = [
  { id: 'replace', label: 'Replace Term' },
  { id: 'share', label: 'Share Text' },
  { id: 'translate', label: 'Translate' },
  { id: 'google', label: 'Web Search' },
  { id: 'wikipedia', label: 'Wikipedia' },
  { id: 'gemini', label: 'Ask Gemini' },
  { id: 'chatgpt', label: 'Ask ChatGPT' },
  { id: 'claude', label: 'Ask Claude' },
  { id: 'grok', label: 'Ask Grok' },
];

export function filterVisibleSecondaryActions(
  enabledActions: ContextMenuActionId[],
  hasSpeakHandler: boolean
): {
  reading: SecondaryActionDescriptor[];
  lookup: SecondaryActionDescriptor[];
  ai: SecondaryActionDescriptor[];
} {
  const enabledSet = new Set<ContextMenuActionId>(enabledActions);
  const reading: SecondaryActionDescriptor[] = [];
  const lookup: SecondaryActionDescriptor[] = [];
  const ai: SecondaryActionDescriptor[] = [];

  for (const item of SECONDARY_READER_ACTIONS) {
    if (item.id === 'speak' && !hasSpeakHandler) continue;
    const isShown =
      item.alwaysVisible || enabledSet.has(item.id as ContextMenuActionId);
    if (!isShown) continue;
    if (item.group === 'reading') reading.push(item);
    else if (item.group === 'lookup') lookup.push(item);
    else ai.push(item);
  }

  return { reading, lookup, ai };
}

/**
 * Computes floating context menu coordinates clamped strictly within visualViewport,
 * preferring placement ABOVE the selected text so continuation lines and bottom
 * selection handles never get occluded; flips smoothly below only when clipped top.
 */
export function computeContextMenuPosition(params: {
  anchorRect: SelectionRectInput;
  startHandle?: HandlePoint;
  endHandle?: HandlePoint;
  menuWidth: number;
  menuHeight: number;
  viewport: ViewportMetrics;
  edgePadding?: number;
}): ComputedMenuPosition {
  const edgePad = params.edgePadding ?? 10;
  const { anchorRect, startHandle, endHandle, menuWidth, menuHeight, viewport } = params;

  const safeW = Math.max(240, viewport.width);
  const safeH = Math.max(200, viewport.height);
  const clampedMenuW = Math.min(Math.max(200, menuWidth), safeW - edgePad * 2);

  const selectionCenterX = anchorRect.left + anchorRect.width / 2;
  const minLeft = viewport.offsetLeft + edgePad;
  const maxLeft = Math.max(minLeft, viewport.offsetLeft + safeW - clampedMenuW - edgePad);
  const left = Math.max(minLeft, Math.min(maxLeft, selectionCenterX - clampedMenuW / 2));

  const safeTop = viewport.offsetTop + edgePad;
  const safeBottom = viewport.offsetTop + safeH - edgePad;

  const aboveGap = 10;
  const handleClearanceY = Math.max(
    anchorRect.bottom,
    startHandle ? startHandle.y + 28 : 0,
    endHandle ? endHandle.y + 28 : 0
  );
  const belowTop = handleClearanceY + 10;

  const maxAboveHeight = Math.max(92, anchorRect.top - aboveGap - safeTop);
  const maxBelowHeight = Math.max(92, safeBottom - belowTop);

  let top: number;
  let placement: ContextMenuPlacement;
  let maxMenuHeight: number;

  if (menuHeight <= maxAboveHeight) {
    placement = 'above';
    maxMenuHeight = maxAboveHeight;
    top = anchorRect.top - aboveGap - menuHeight;
  } else if (menuHeight <= maxBelowHeight) {
    placement = 'below';
    maxMenuHeight = maxBelowHeight;
    top = belowTop;
  } else if (maxAboveHeight >= maxBelowHeight) {
    placement = 'above';
    maxMenuHeight = maxAboveHeight;
    top = safeTop;
  } else {
    placement = 'below';
    maxMenuHeight = maxBelowHeight;
    top = Math.min(belowTop, Math.max(safeTop, safeBottom - maxBelowHeight));
  }

  const rawArrow = selectionCenterX - left;
  const arrowLeft = Math.max(18, Math.min(clampedMenuW - 18, rawArrow));

  return {
    left: Math.round(left),
    top: Math.round(top),
    placement,
    arrowLeft: Math.round(arrowLeft),
    maxMenuHeight: Math.round(maxMenuHeight),
  };
}
