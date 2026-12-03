/**
 * Follow-along highlighting for TTS.
 *
 * The rendered chapter lives in the WebView as ordinary DOM. This module walks
 * that live DOM with exactly the same rules as `ttsSegments.ts` (same block
 * tags, same "own text only" rule, same hidden-element rules), so block index N
 * means the same paragraph in both places.
 *
 * Highlighting itself never edits the EPUB or its CSS:
 *  - Preferred: the CSS Custom Highlight API paints a Range without touching
 *    the DOM at all, so React, links, footnotes and text selection keep working.
 *  - Fallback: a class is added to the block element (paragraph-level), which is
 *    removed on clear.
 */

import { TTS_BLOCK_TAGS, normalizeProseText } from './ttsSegments';

const HIGHLIGHT_NAME = 'bf-tts-sentence';
const SKIP_SELECTOR =
  'script,style,nav,svg,math,noscript,template,iframe,object,audio,video,canvas,form,input,button,select,textarea,rt,rp';
const BLOCK_SELECTOR = Array.from(TTS_BLOCK_TAGS).join(',');
const ACTIVE_BLOCK_CLASS = 'bf-tts-block-active';

interface CharPosition {
  node: Text;
  offset: number;
}

export interface NormalizedTextMap {
  text: string;
  positions: CharPosition[];
}

function isHiddenElement(el: Element): boolean {
  if (el.hasAttribute('hidden')) return true;
  if (el.getAttribute('aria-hidden') === 'true') return true;
  const style = el.getAttribute('style') || '';
  if (/display\s*:\s*none|visibility\s*:\s*hidden/i.test(style)) return true;
  return false;
}

/** Text that belongs to `el` itself, excluding nested block elements. */
function ownTextNodes(el: Element): Text[] {
  const nodes: Text[] = [];
  const walk = (node: Node) => {
    node.childNodes.forEach((child) => {
      if (child.nodeType === Node.TEXT_NODE) {
        nodes.push(child as Text);
        return;
      }
      if (child.nodeType !== Node.ELEMENT_NODE) return;
      const element = child as Element;
      if (isHiddenElement(element)) return;
      if (SKIP_SELECTOR.split(',').includes(element.tagName.toLowerCase())) return;
      if (TTS_BLOCK_TAGS.has(element.tagName.toLowerCase())) return;
      walk(element);
    });
  };
  walk(el);
  return nodes;
}

function hasReadableChars(text: string): boolean {
  return /[\p{L}\p{N}]/u.test(text);
}

/**
 * Readable blocks of the rendered chapter, in document order.
 * Returns the elements themselves so callers can scroll to them.
 */
export function collectDomBlocks(container: HTMLElement | null): HTMLElement[] {
  if (!container) return [];
  const all = Array.from(container.querySelectorAll<HTMLElement>(BLOCK_SELECTOR));
  const out: HTMLElement[] = [];
  for (const el of all) {
    if (el.closest(SKIP_SELECTOR)) continue;
    if (el.closest('[hidden]') || el.closest('[aria-hidden="true"]')) continue;
    if (isHiddenElement(el)) continue;
    const text = ownTextNodes(el)
      .map((n) => n.data)
      .join(' ');
    if (!normalizeProseText(text) || !hasReadableChars(text)) continue;
    out.push(el);
  }
  return out;
}

/**
 * Normalised text of a block plus a per-character map back to DOM positions.
 * Mirrors `normalizeProseText`: whitespace runs collapse to one space and the
 * result is trimmed, so offsets line up with the spoken sentence offsets.
 */
export function buildNormalizedTextMap(el: Element): NormalizedTextMap {
  const raw: Array<{ ch: string; node: Text; offset: number }> = [];
  for (const node of ownTextNodes(el)) {
    const data = node.data;
    for (let i = 0; i < data.length; i += 1) {
      raw.push({ ch: data[i], node, offset: i });
    }
  }

  const positions: CharPosition[] = [];
  let text = '';
  let lastWasSpace = true; // also trims leading whitespace
  for (const item of raw) {
    const isSpace = /\s/.test(item.ch);
    if (isSpace) {
      if (lastWasSpace) continue;
      text += ' ';
      positions.push({ node: item.node, offset: item.offset });
      lastWasSpace = true;
      continue;
    }
    text += item.ch;
    positions.push({ node: item.node, offset: item.offset });
    lastWasSpace = false;
  }
  // Trim the single trailing space, if any.
  if (text.endsWith(' ')) {
    text = text.slice(0, -1);
    positions.pop();
  }
  return { text, positions };
}

interface HighlightLike {
  add(range: Range): void;
  clear(): void;
}

interface HighlightRegistryLike {
  set(name: string, highlight: unknown): void;
  delete(name: string): void;
}

function getHighlightRegistry(): HighlightRegistryLike | null {
  const css = (globalThis as { CSS?: { highlights?: HighlightRegistryLike } }).CSS;
  return css && css.highlights ? css.highlights : null;
}

function createHighlight(ranges: Range[]): HighlightLike | null {
  const ctor = (globalThis as { Highlight?: new (...r: Range[]) => HighlightLike }).Highlight;
  if (!ctor) return null;
  try {
    return new ctor(...ranges);
  } catch {
    return null;
  }
}

function clearActiveBlockClasses(container: HTMLElement | null) {
  if (!container) return;
  container.querySelectorAll(`.${ACTIVE_BLOCK_CLASS}`).forEach((el) => {
    el.classList.remove(ACTIVE_BLOCK_CLASS);
  });
}

/** Remove any TTS highlight from the rendered chapter. */
export function clearTtsHighlight(container: HTMLElement | null): void {
  const registry = getHighlightRegistry();
  if (registry) {
    try {
      registry.delete(HIGHLIGHT_NAME);
    } catch {
      // Registry may be unavailable in older WebViews.
    }
  }
  clearActiveBlockClasses(container);
}

function buildRange(
  positions: CharPosition[],
  start: number,
  end: number
): Range | null {
  if (positions.length === 0) return null;
  const from = positions[Math.max(0, Math.min(start, positions.length - 1))];
  const toChar = positions[Math.max(0, Math.min(end - 1, positions.length - 1))];
  if (!from || !toChar) return null;
  try {
    const range = document.createRange();
    range.setStart(from.node, Math.min(from.offset, from.node.data.length));
    range.setEnd(toChar.node, Math.min(toChar.offset + 1, toChar.node.data.length));
    return range;
  } catch {
    return null;
  }
}

export interface HighlightRequest {
  container: HTMLElement | null;
  blockIndex: number;
  /** Offsets into the normalised block text. Omit for paragraph-level. */
  charStart?: number;
  charEnd?: number;
  /** Spoken text, used to verify the DOM still matches before highlighting. */
  expectedText?: string;
  /** Force paragraph-level highlighting. */
  paragraphOnly?: boolean;
}

export interface HighlightResult {
  applied: 'sentence' | 'paragraph' | 'none';
  element: HTMLElement | null;
}

/**
 * Highlight the sentence (or paragraph) currently being spoken.
 * Falls back to paragraph-level, then to nothing, rather than highlighting the
 * wrong text — which is worse than no highlight at all.
 */
export function highlightSpokenSegment(request: HighlightRequest): HighlightResult {
  const { container, blockIndex, charStart, charEnd, expectedText, paragraphOnly } = request;
  clearTtsHighlight(container);
  if (!container) return { applied: 'none', element: null };

  const blocks = collectDomBlocks(container);
  const el = blocks[blockIndex] || null;
  if (!el) return { applied: 'none', element: null };

  const applyParagraph = (): HighlightResult => {
    el.classList.add(ACTIVE_BLOCK_CLASS);
    const registry = getHighlightRegistry();
    if (registry) {
      const range = document.createRange();
      try {
        range.selectNodeContents(el);
        const highlight = createHighlight([range]);
        if (highlight) {
          registry.set(HIGHLIGHT_NAME, highlight);
          return { applied: 'paragraph', element: el };
        }
      } catch {
        // Keep the class-only fallback below.
      }
    }
    return { applied: 'paragraph', element: el };
  };

  if (paragraphOnly || typeof charStart !== 'number' || typeof charEnd !== 'number') {
    return applyParagraph();
  }

  const map = buildNormalizedTextMap(el);
  if (charStart < 0 || charEnd > map.text.length || charEnd <= charStart) {
    return applyParagraph();
  }

  // Guard against stale offsets after glossary replacement or re-rendering.
  if (expectedText) {
    const slice = normalizeProseText(map.text.slice(charStart, charEnd));
    const wanted = normalizeProseText(expectedText);
    if (slice && wanted && slice !== wanted) {
      return applyParagraph();
    }
  }

  const registry = getHighlightRegistry();
  const range = buildRange(map.positions, charStart, charEnd);
  if (registry && range) {
    const highlight = createHighlight([range]);
    if (highlight) {
      registry.set(HIGHLIGHT_NAME, highlight);
      return { applied: 'sentence', element: el };
    }
  }
  return applyParagraph();
}

/* ------------------------------------------------------------------ */
/* Auto-scroll                                                         */
/* ------------------------------------------------------------------ */

const lastUserInteraction = { at: 0 };
let interactionTrackingInstalled = false;

/** Record manual scrolling so auto-scroll can back off for a moment. */
export function installInteractionTracking(): void {
  if (interactionTrackingInstalled || typeof window === 'undefined') return;
  interactionTrackingInstalled = true;
  const note = () => {
    lastUserInteraction.at = Date.now();
  };
  window.addEventListener('touchstart', note, { passive: true });
  window.addEventListener('wheel', note, { passive: true });
  window.addEventListener('keydown', note, { passive: true });
  window.addEventListener('pointerdown', note, { passive: true });
}

export function userInteractedRecently(windowMs = 1200): boolean {
  return Date.now() - lastUserInteraction.at < windowMs;
}

/**
 * Where the container must scroll so `elementTop` sits at `anchor` of the
 * viewport. Pure so the maths can be tested without a browser.
 */
export function computeFollowScrollTop(params: {
  elementTop: number;
  containerTop: number;
  containerScrollTop: number;
  containerHeight: number;
  anchor?: number;
  maxScroll?: number;
}): number {
  const { elementTop, containerTop, containerScrollTop, containerHeight } = params;
  const anchor = params.anchor ?? 0.32;
  const offset = elementTop - containerTop;
  const target = containerScrollTop + offset - containerHeight * anchor;
  const max = params.maxScroll ?? Number.POSITIVE_INFINITY;
  return Math.max(0, Math.min(max, Math.round(target)));
}

function findScrollParent(el: HTMLElement): HTMLElement | null {
  let node: HTMLElement | null = el.parentElement;
  while (node) {
    const style = window.getComputedStyle(node);
    const scrollable = /(auto|scroll|overlay)/.test(style.overflowY || '');
    if (scrollable && node.scrollHeight > node.clientHeight + 4) return node;
    node = node.parentElement;
  }
  return null;
}

let lastScrolledBlock: HTMLElement | null = null;

/**
 * Keep the spoken paragraph visible.
 *
 * Scrolls the reader's own scroll container by setting scrollTop, rather than
 * relying on scrollIntoView, which does nothing when an ancestor is a transform
 * or overflow container. A new paragraph always scrolls; the same paragraph
 * backs off for ~1.2 s after a manual touch so narration never fights the user.
 */
export function scrollSegmentIntoView(
  el: HTMLElement | null,
  options: {
    behavior?: ScrollBehavior;
    respectUser?: boolean;
    /** The reader's scroll container, when the caller knows it. */
    scroller?: HTMLElement | null;
  } = {}
): boolean {
  if (!el || typeof window === 'undefined') return false;
  const { behavior = 'smooth', respectUser = true } = options;

  const isNewBlock = el !== lastScrolledBlock;
  if (respectUser && !isNewBlock && userInteractedRecently()) return false;

  // Prefer the container the reader actually scrolls; walking up from the
  // element can land on the wrong box when the prose is wrapped or transformed.
  const explicit = options.scroller;
  const scroller =
    explicit && explicit.scrollHeight > explicit.clientHeight + 4
      ? explicit
      : findScrollParent(el);
  if (!scroller) {
    try {
      el.scrollIntoView({ block: 'center', behavior });
      lastScrolledBlock = el;
      return true;
    } catch {
      return false;
    }
  }

  const elRect = el.getBoundingClientRect();
  const scRect = scroller.getBoundingClientRect();
  const target = computeFollowScrollTop({
    elementTop: elRect.top,
    containerTop: scRect.top,
    containerScrollTop: scroller.scrollTop,
    containerHeight: scroller.clientHeight,
    maxScroll: Math.max(0, scroller.scrollHeight - scroller.clientHeight),
  });

  try {
    scroller.scrollTo({ top: target, behavior });
  } catch {
    scroller.scrollTop = target;
  }
  lastScrolledBlock = el;
  return true;
}
