import {
  buildDropCapCssRules,
  buildFontRoleOverrideCss,
  compileGlossaryMatcher,
  findMatchingParagraphEdit,
  isDropCapSpanCandidate,
  isFirstWordToken,
  LEAF_PROSE_DIV_SELECTOR,
  normalizeDropCapMode,
  normalizeParagraphDraftText,
  normalizeParagraphMatchKey,
  splitBionicToken,
  splitTextWithCompiledGlossary,
  type RuntimeGlossaryRule,
  type RuntimeParagraphEdit,
} from './textReplace';
import {
  buildPanelScaleCss,
  isPanelCandidateFromMetrics,
  normalizePanelScalePercent,
} from './panelScale';

export interface ParaOrigRecord {
  origHtml: string;
  origText: string;
  elementPath: string;
}

export interface AnnotationEntryLike {
  id: string;
  quoteExact: string;
  colorHex: string;
  style?: string;
  note?: string;
}

export interface ExtrasDomHelpers {
  unwrapSpans: (root: HTMLElement, attrName: string) => void;
  collectTextNodes: (root: HTMLElement, skipSelector: string) => Text[];
  collectLeafParagraphBlocks: (wrapper: HTMLElement) => HTMLElement[];
  extractParagraphText: (root: Element, useGlossaryOrig: boolean) => string;
  buildElementPath: (node: Node | null) => string;
}

export interface TtsHighlightPayload {
  active?: boolean;
  elementId?: string;
  elementPath?: string;
  text?: string;
  wordStart?: number;
  wordEnd?: number;
  followScroll?: boolean;
  chunkOffsetHint?: number;
  isSubChunk?: boolean;
}

export interface TtsHighlightState {
  activeParaEl: Element | null;
  activeAncEls: Element[];
}

export interface TtsHighlightContext {
  wrapper: HTMLElement;
  state: TtsHighlightState;
  unwrapSpans: (root: HTMLElement, attrName: string) => void;
  findFragmentTargetElement: (rawFrag: string) => Element | null;
  resolveElementByPath: (path: string) => Element | null;
  getExactViewport: () => { vw: number; vh: number };
  getStableElementRect: (el: Element) => DOMRect;
  clampPageIndex: (page: number, totalPages: number) => number;
  goToPage: (page: number) => void;
  sendToKotlin: (type: string, payload: Record<string, unknown>) => void;
  getMode: () => string;
  getCurrentPage: () => number;
  getPageCount: () => number;
  getLastMarginT: () => number;
  getLastMarginB: () => number;
  setLastVerticalProgrammaticY: (y: number) => void;
}

export interface BfExtrasApi {
  applyGlossaryRules: (wrapper: HTMLElement, rawJson: string | undefined, h: ExtrasDomHelpers) => void;
  restoreEditedParagraphs: (wrapper: HTMLElement, map: WeakMap<HTMLElement, ParaOrigRecord>) => void;
  applyParagraphEdits: (
    wrapper: HTMLElement,
    rawJson: string | undefined,
    map: WeakMap<HTMLElement, ParaOrigRecord>,
    h: ExtrasDomHelpers
  ) => void;
  applyAnnotations: (wrapper: HTMLElement, rawJson: string | undefined, h: ExtrasDomHelpers) => void;
  applyReadingTransformations: (
    wrapper: HTMLElement,
    bionicReading: boolean,
    highlightFirstWord: boolean,
    h: ExtrasDomHelpers
  ) => void;
  clearTtsHighlight: (
    wrapper: HTMLElement,
    state: TtsHighlightState,
    unwrapSpans: (root: HTMLElement, attrName: string) => void,
    keepDim?: boolean
  ) => void;
  applyTtsHighlight: (p: TtsHighlightPayload, ctx: TtsHighlightContext) => void;
  applyDropCapOverrides: (wrapper: HTMLElement, rawDropCapMode: string | undefined) => string;
  buildFontRoleOverrideCss: (
    rawJson: string | undefined,
    isEpubDefaultFont: boolean
  ) => string;
  syncTextCondenseTags: (rootEl: HTMLElement, columnWidthPx?: number, columnHeightPx?: number) => void;
  clearTextCondenseTags: (rootEl: HTMLElement) => void;
  syncPanelScale: (rootEl: HTMLElement, panelScalePercent: number, maxTableImgWidthPx: number, maxMediaHeightPx?: number) => void;
  clearPanelScale: (rootEl: HTMLElement) => void;
}

function applyGlossaryRules(wrapper: HTMLElement, rawJson: string | undefined, h: ExtrasDomHelpers) {
  h.unwrapSpans(wrapper, 'data-bf-glossary');
  if (!rawJson || rawJson === '[]') return;
  let rules: RuntimeGlossaryRule[] = [];
  try {
    const parsed = JSON.parse(rawJson);
    if (Array.isArray(parsed)) rules = parsed;
  } catch {
    return;
  }
  const compiled = compileGlossaryMatcher(rules);
  if (compiled.length === 0) return;

  const textNodes = h.collectTextNodes(wrapper, 'script, style, pre, code, [data-bf-glossary], [data-bf-ann]');
  for (const tn of textNodes) {
    const val = tn.nodeValue || '';
    const segments = splitTextWithCompiledGlossary(val, compiled);
    if (segments.length === 1 && segments[0].ruleId === null) continue;

    const parent = tn.parentNode;
    if (!parent) continue;
    const frag = document.createDocumentFragment();
    for (const seg of segments) {
      if (seg.ruleId === null) {
        if (seg.text) frag.appendChild(document.createTextNode(seg.text));
      } else {
        const span = document.createElement('span');
        span.setAttribute('data-bf-glossary', seg.ruleId);
        span.setAttribute('data-bf-orig', seg.originalText ?? '');
        span.className = 'bf-glossary-term';
        span.textContent = seg.text;
        frag.appendChild(span);
      }
    }
    parent.replaceChild(frag, tn);
  }
}

function restoreEditedParagraphs(wrapper: HTMLElement, paraOrigHtmlMap: WeakMap<HTMLElement, ParaOrigRecord>) {
  const edited = wrapper.querySelectorAll('[data-bf-para-edit]');
  edited.forEach((node) => {
    const el = node as HTMLElement;
    const saved = paraOrigHtmlMap.get(el);
    if (saved) {
      el.innerHTML = saved.origHtml;
    }
    el.removeAttribute('data-bf-para-edit');
    el.classList.remove('bf-para-edited');
  });
}

function applyParagraphEdits(
  wrapper: HTMLElement,
  rawJson: string | undefined,
  paraOrigHtmlMap: WeakMap<HTMLElement, ParaOrigRecord>,
  h: ExtrasDomHelpers
) {
  restoreEditedParagraphs(wrapper, paraOrigHtmlMap);
  if (!rawJson || rawJson === '[]') return;
  let edits: RuntimeParagraphEdit[] = [];
  try {
    const parsed = JSON.parse(rawJson);
    if (Array.isArray(parsed)) edits = parsed;
  } catch {
    return;
  }
  const activeEdits = edits.filter((e) => Boolean(e && e.enabled !== false && e.originalText));
  if (activeEdits.length === 0) return;

  const blocks = h.collectLeafParagraphBlocks(wrapper);
  const consumedIds = new Set<string>();
  const seenOccurrences = new Map<string, number>();
  for (const block of blocks) {
    let cached = paraOrigHtmlMap.get(block);
    if (!cached) {
      cached = {
        origHtml: block.innerHTML,
        origText: h.extractParagraphText(block, true),
        elementPath: h.buildElementPath(block),
      };
      if (!cached.origText) continue;
      paraOrigHtmlMap.set(block, cached);
    }
    const normKey = normalizeParagraphMatchKey(cached.origText);
    const occIdx = seenOccurrences.get(normKey) ?? 0;
    seenOccurrences.set(normKey, occIdx + 1);
    const match = findMatchingParagraphEdit(activeEdits, cached.elementPath, cached.origText, consumedIds, occIdx);
    if (!match) continue;
    consumedIds.add(match.id);

    const nextText = normalizeParagraphDraftText(match.editedText);
    const origText = cached.origText;
    let p = 0;
    const mLen = Math.min(origText.length, nextText.length);
    while (p < mLen && origText[p] === nextText[p]) p++;
    let oEnd = origText.length;
    let nEnd = nextText.length;
    while (oEnd > p && nEnd > p && origText[oEnd - 1] === nextText[nEnd - 1]) {
      oEnd--;
      nEnd--;
    }
    const repl = nextText.slice(p, nEnd);
    const mapped: Array<{ tn: Text; rawIdx: number; normCh: string }> = [];
    const walkMap = (node: Node) => {
      if (node.nodeType === Node.TEXT_NODE) {
        const tn = node as Text;
        const val = tn.nodeValue || '';
        for (let k = 0; k < val.length; k++) {
          const ch = val[k];
          if (/\s/.test(ch)) {
            const prev = mapped[mapped.length - 1];
            if (!prev || (prev.normCh !== ' ' && prev.normCh !== '\n')) {
              mapped.push({ tn, rawIdx: k, normCh: ' ' });
            }
          } else {
            mapped.push({ tn, rawIdx: k, normCh: ch });
          }
        }
        return;
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return;
      const el = node as Element;
      const tag = el.tagName.toLowerCase();
      if (tag === 'script' || tag === 'style') return;
      if (tag === 'br') {
        if (mapped.length > 0 && mapped[mapped.length - 1].normCh === ' ') mapped.pop();
        mapped.push({ tn: document.createTextNode(''), rawIdx: 0, normCh: '\n' });
        return;
      }
      for (let k = 0; k < el.childNodes.length; k++) walkMap(el.childNodes[k]);
    };
    if (block.querySelector('em,i,strong,b,a,img,sup,sub,span')) {
      walkMap(block);
      while (mapped.length > 0 && mapped[0].normCh === ' ') mapped.shift();
      while (mapped.length > 0 && mapped[mapped.length - 1].normCh === ' ') mapped.pop();
      const validNodes = mapped.filter((m) => m.tn.isConnected);
      if (validNodes.length > 0 && p <= mapped.length && oEnd <= mapped.length) {
        const startSlot = mapped[Math.min(p, mapped.length - 1)];
        const endSlot = oEnd > p ? mapped[Math.min(oEnd - 1, mapped.length - 1)] : startSlot;
        const orderedTextNodes: Text[] = [];
        const seenTn = new Set<Text>();
        for (const m of mapped) {
          if (m.tn.isConnected && !seenTn.has(m.tn)) {
            seenTn.add(m.tn);
            orderedTextNodes.push(m.tn);
          }
        }
        const sTnIdx = startSlot?.tn.isConnected ? orderedTextNodes.indexOf(startSlot.tn) : -1;
        const eTnIdx = endSlot?.tn.isConnected ? orderedTextNodes.indexOf(endSlot.tn) : -1;
        if (sTnIdx >= 0 && eTnIdx >= sTnIdx) {
          if (sTnIdx === eTnIdx) {
            const tn = orderedTextNodes[sTnIdx];
            const val = tn.nodeValue || '';
            const cutS = startSlot.rawIdx;
            const cutE = oEnd > p ? endSlot.rawIdx + 1 : cutS;
            tn.nodeValue = val.slice(0, cutS) + repl + val.slice(Math.min(val.length, cutE));
          } else {
            const firstTn = orderedTextNodes[sTnIdx];
            const lastTn = orderedTextNodes[eTnIdx];
            firstTn.nodeValue = (firstTn.nodeValue || '').slice(0, startSlot.rawIdx) + repl;
            for (let mid = sTnIdx + 1; mid < eTnIdx; mid++) orderedTextNodes[mid].nodeValue = '';
            const lastVal = lastTn.nodeValue || '';
            lastTn.nodeValue = lastVal.slice(Math.min(lastVal.length, endSlot.rawIdx + 1));
          }
        } else {
          orderedTextNodes[orderedTextNodes.length - 1].nodeValue =
            (orderedTextNodes[orderedTextNodes.length - 1].nodeValue || '') + repl;
        }
      } else {
        const frag = document.createDocumentFragment();
        nextText.split('\n').forEach((line, idx) => {
          if (idx > 0) frag.appendChild(document.createElement('br'));
          if (line.length > 0) frag.appendChild(document.createTextNode(line));
        });
        block.textContent = '';
        block.appendChild(frag);
      }
    } else {
      const frag = document.createDocumentFragment();
      nextText.split('\n').forEach((line, idx) => {
        if (idx > 0) frag.appendChild(document.createElement('br'));
        if (line.length > 0) frag.appendChild(document.createTextNode(line));
      });
      block.textContent = '';
      block.appendChild(frag);
    }
    block.setAttribute('data-bf-para-edit', match.id);
    block.classList.add('bf-para-edited');
  }
}

const HEX_COLOR_RE = /^#[0-9a-fA-F]{6}$/;

function safeAnnotationColor(raw: string | undefined, fallback: string): string {
  return raw && HEX_COLOR_RE.test(raw) ? raw : fallback;
}

function hexToRgba(hex: string, alpha: number): string {
  const valid = safeAnnotationColor(hex, '#FACC15').slice(1);
  const r = parseInt(valid.slice(0, 2), 16);
  const g = parseInt(valid.slice(2, 4), 16);
  const b = parseInt(valid.slice(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function createAnnotationSpan(ann: AnnotationEntryLike): HTMLSpanElement {
  const span = document.createElement('span');
  span.setAttribute('data-bf-ann', ann.id);
  span.className = `bf-ann bf-ann-${ann.style || 'fill'}`;
  const accent = safeAnnotationColor(ann.colorHex, '#F59E0B');
  if (ann.style === 'underline') {
    span.style.borderBottom = `2px solid ${accent}`;
    span.style.paddingBottom = '1px';
  } else if (ann.style === 'strike') {
    span.style.textDecoration = 'line-through';
    span.style.textDecorationColor = accent;
    span.style.textDecorationThickness = '2px';
  } else if (ann.style === 'wavy') {
    span.style.textDecoration = 'underline wavy';
    span.style.textDecorationColor = accent;
  } else {
    span.style.backgroundColor = hexToRgba(safeAnnotationColor(ann.colorHex, '#FACC15'), 0.34);
    span.style.borderRadius = '3px';
    span.style.padding = '0 1px';
  }
  if (ann.note && ann.note.trim().length > 0) {
    span.setAttribute('data-bf-has-note', '1');
  }
  return span;
}

function buildNormalizedStream(root: HTMLElement): { norm: string; map: Array<{ tn: Text; rawOff: number }> } {
  let norm = '';
  const map: Array<{ tn: Text; rawOff: number }> = [];
  const tw = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
  let cur: Node | null;
  let lastSpace = true;
  while ((cur = tw.nextNode())) {
    const pEl = cur.parentElement;
    if (!pEl || pEl.closest('script, style, rt, rp, [data-bf-ann]')) continue;
    const tn = cur as Text;
    const val = tn.nodeValue || '';
    for (let i = 0; i < val.length; i++) {
      const ch = val[i];
      if (/\s/.test(ch)) {
        if (!lastSpace) {
          norm += ' ';
          map.push({ tn, rawOff: i });
          lastSpace = true;
        }
      } else {
        norm += ch;
        map.push({ tn, rawOff: i });
        lastSpace = false;
      }
    }
  }
  return { norm, map };
}

function applyAnnotations(wrapper: HTMLElement, rawJson: string | undefined, h: ExtrasDomHelpers) {
  h.unwrapSpans(wrapper, 'data-bf-ann');
  if (!rawJson || rawJson === '[]') return;
  let items: AnnotationEntryLike[] = [];
  try {
    const parsed = JSON.parse(rawJson);
    if (Array.isArray(parsed)) items = parsed;
  } catch {
    return;
  }
  if (items.length === 0) return;

  const blocks = h.collectLeafParagraphBlocks(wrapper);
  const containers: HTMLElement[] = blocks.length > 0 ? blocks : [wrapper];
  const streamCache = new Map<HTMLElement, { norm: string; map: Array<{ tn: Text; rawOff: number }> }>();

  for (const ann of items) {
    const targetQuote = (ann.quoteExact || '').replace(/\s+/g, ' ').trim();
    if (!targetQuote) continue;
    for (const container of containers) {
      let cached = streamCache.get(container);
      if (!cached) {
        cached = buildNormalizedStream(container);
        streamCache.set(container, cached);
      }
      const { norm, map } = cached;
      const hitIdx = norm.indexOf(targetQuote);
      if (hitIdx < 0) continue;
      const endIdx = hitIdx + targetQuote.length - 1;
      if (endIdx >= map.length) continue;

      // Group covered raw offsets per Text node so multi-span quotes (em/strong/glossary) wrap cleanly
      const slices = new Map<Text, { start: number; end: number }>();
      for (let i = hitIdx; i <= endIdx; i++) {
        const entry = map[i];
        const prev = slices.get(entry.tn);
        if (!prev) {
          slices.set(entry.tn, { start: entry.rawOff, end: entry.rawOff + 1 });
        } else {
          prev.end = Math.max(prev.end, entry.rawOff + 1);
        }
      }
      // Replace slices in reverse DOM order to keep references valid
      const ordered = Array.from(slices.entries()).reverse();
      for (const [tn, range] of ordered) {
        const parent = tn.parentNode;
        const val = tn.nodeValue || '';
        if (!parent || range.start >= val.length) continue;
        const s = Math.max(0, range.start);
        const e = Math.min(val.length, range.end);
        if (e <= s) continue;
        const frag = document.createDocumentFragment();
        if (s > 0) frag.appendChild(document.createTextNode(val.slice(0, s)));
        const span = createAnnotationSpan(ann);
        span.textContent = val.slice(s, e);
        frag.appendChild(span);
        if (e < val.length) frag.appendChild(document.createTextNode(val.slice(e)));
        parent.replaceChild(frag, tn);
      }
      streamCache.delete(container);
      break;
    }
  }
}

function applyReadingTransformations(
  wrapper: HTMLElement,
  bionicReading: boolean,
  highlightFirstWord: boolean,
  h: ExtrasDomHelpers
) {
  h.unwrapSpans(wrapper, 'data-bf-bionic');
  h.unwrapSpans(wrapper, 'data-bf-firstword');
  if ((!bionicReading && !highlightFirstWord) || wrapper.classList.contains('bf-is-cover')) return;

  const blocks = wrapper.querySelectorAll('p, li, blockquote, dd, td, ' + LEAF_PROSE_DIV_SELECTOR);
  blocks.forEach((block) => {
    const walker = document.createTreeWalker(block, NodeFilter.SHOW_TEXT);
    const nodes: Text[] = [];
    let cur = walker.nextNode();
    while (cur) {
      const pEl = cur.parentElement;
      if (
        pEl &&
        cur.nodeValue &&
        cur.nodeValue.trim() &&
        !pEl.closest('pre, code, script, style, a[role="doc-noteref"], a[epub\\:type~="noteref"], sup, sub, rt, rp, .fnref, .fnnum, .mono, .bx-terminal, .pl-mono, .chatlog, aside, figcaption')
      ) {
        nodes.push(cur as Text);
      }
      cur = walker.nextNode();
    }
    let didFirstWord = false;
    for (const tn of nodes) {
      const raw = tn.nodeValue || '';
      const parent = tn.parentNode;
      if (!parent) continue;

      const tokens = raw.split(/(\s+)/);
      const frag = document.createDocumentFragment();
      let touched = false;

      for (const tok of tokens) {
        if (!tok || /^\s+$/.test(tok)) {
          frag.appendChild(document.createTextNode(tok));
          continue;
        }
        if (!didFirstWord && highlightFirstWord && isFirstWordToken(tok)) {
          didFirstWord = true;
          touched = true;
          const fw = document.createElement('span');
          fw.setAttribute('data-bf-firstword', '1');
          fw.style.fontWeight = '700';
          fw.style.color = 'var(--bf-link)';
          fw.textContent = tok;
          frag.appendChild(fw);
          continue;
        }
        const bionicParts = bionicReading ? splitBionicToken(tok) : null;
        if (bionicParts) {
          touched = true;
          if (bionicParts.lead) frag.appendChild(document.createTextNode(bionicParts.lead));
          const b = document.createElement('span');
          b.setAttribute('data-bf-bionic', '1');
          b.style.fontWeight = '700';
          b.textContent = bionicParts.bold;
          frag.appendChild(b);
          frag.appendChild(document.createTextNode(bionicParts.rest));
          continue;
        }
        frag.appendChild(document.createTextNode(tok));
      }

      if (touched) {
        parent.replaceChild(frag, tn);
      }
    }
  });
}

function clearTtsHighlight(
  wrapper: HTMLElement,
  state: TtsHighlightState,
  unwrapSpans: (root: HTMLElement, attrName: string) => void,
  keepDim = false
) {
  if (state.activeParaEl) {
    unwrapSpans(state.activeParaEl as HTMLElement, 'data-bf-tts-seg');
    state.activeParaEl.normalize();
    state.activeParaEl.classList.remove('bf-tts-para');
    state.activeParaEl = null;
  } else {
    unwrapSpans(wrapper, 'data-bf-tts-seg');
  }
  for (let i = 0; i < state.activeAncEls.length; i++) state.activeAncEls[i].classList.remove('bf-tts-anc');
  state.activeAncEls = [];
  if (!keepDim) wrapper.classList.remove('bf-tts-active');
}

function wrapRangeText(node: Text, from: number, to: number, kind: 'l' | 'r'): HTMLSpanElement | null {
  if (to <= from) return null;
  const range = document.createRange();
  range.setStart(node, from);
  range.setEnd(node, to);
  const span = document.createElement('span');
  span.setAttribute('data-bf-tts-seg', kind);
  try {
    range.surroundContents(span);
    return span;
  } catch {
    return null;
  }
}

interface TtsPaintResult {
  focusEl: Element | null;
  isPartial: boolean;
}

function buildNormalizedTextIndex(nodes: Array<{ node: Text; start: number; end: number }>): {
  norm: string;
  normToRaw: number[];
} {
  let norm = '';
  const normToRaw: number[] = [];
  let prevWs = true;
  for (let i = 0; i < nodes.length; i++) {
    const val = nodes[i].node.nodeValue || '';
    const base = nodes[i].start;
    for (let j = 0; j < val.length; j++) {
      const ch = val[j];
      if (/\s/.test(ch)) {
        if (!prevWs) {
          norm += ' ';
          normToRaw.push(base + j);
          prevWs = true;
        }
      } else {
        norm += ch.toLowerCase();
        normToRaw.push(base + j);
        prevWs = false;
      }
    }
  }
  while (norm.endsWith(' ')) {
    norm = norm.slice(0, -1);
    normToRaw.pop();
  }
  return { norm, normToRaw };
}

function findChunkRangeInBlock(
  nodes: Array<{ node: Text; start: number; end: number }>,
  totalLen: number,
  chunkText: string,
  offsetHint: number,
  forceSubChunk: boolean
): { start: number; end: number; isPartial: boolean } {
  const normChunk = chunkText.replace(/\s+/g, ' ').trim().toLowerCase();
  if (!normChunk) return { start: 0, end: totalLen, isPartial: false };
  const { norm, normToRaw } = buildNormalizedTextIndex(nodes);
  if (!norm) return { start: 0, end: totalLen, isPartial: false };
  if (!forceSubChunk && normChunk.length >= norm.length - 8) {
    return { start: 0, end: totalLen, isPartial: false };
  }
  if (norm.length <= normChunk.length + 2) {
    return { start: 0, end: totalLen, isPartial: false };
  }

  // Try full match first, then leading probe + optional tail refinement for minor inline differences.
  const pickClosest = (needle: string): number => {
    if (!needle) return -1;
    let best = -1;
    let bestDist = Infinity;
    let pos = 0;
    while (pos <= norm.length - needle.length) {
      const hit = norm.indexOf(needle, pos);
      if (hit < 0) break;
      if (offsetHint < 0) return hit;
      const dist = Math.abs(hit - offsetHint);
      if (dist < bestDist) {
        bestDist = dist;
        best = hit;
      }
      pos = hit + 1;
    }
    return best;
  };

  let matchStart = pickClosest(normChunk);
  let matchLen = normChunk.length;
  if (matchStart < 0) {
    const probeLen = Math.min(normChunk.length, 48);
    const headProbe = normChunk.slice(0, probeLen);
    matchStart = pickClosest(headProbe);
    if (matchStart < 0 && probeLen > 18) {
      const shortProbe = normChunk.slice(0, 18);
      matchStart = pickClosest(shortProbe);
    }
    if (matchStart >= 0 && normChunk.length > 24) {
      const tailProbe = normChunk.slice(-24);
      const searchFrom = Math.min(norm.length, matchStart + Math.max(0, normChunk.length - 80));
      const tailHit = norm.indexOf(tailProbe, searchFrom);
      if (tailHit >= matchStart && tailHit - matchStart <= normChunk.length + 120) {
        matchLen = tailHit + tailProbe.length - matchStart;
      }
    }
  }

  if (matchStart < 0) {
    if (forceSubChunk && offsetHint >= 0 && norm.length > 0) {
      const clampedStart = Math.max(0, Math.min(norm.length - 1, offsetHint));
      const clampedEnd = Math.min(norm.length, clampedStart + normChunk.length);
      const rStart = normToRaw[clampedStart] ?? 0;
      const rEnd = clampedEnd < normToRaw.length ? normToRaw[clampedEnd] : totalLen;
      return { start: rStart, end: Math.max(rStart, rEnd), isPartial: rStart > 0 || rEnd < totalLen };
    }
    return { start: 0, end: totalLen, isPartial: false };
  }

  const endNormIdx = Math.min(norm.length, matchStart + matchLen);
  const rawStart = normToRaw[matchStart] ?? 0;
  let rawEnd = endNormIdx < normToRaw.length ? normToRaw[endNormIdx] : totalLen;
  if (endNormIdx < normToRaw.length && norm[endNormIdx - 1] === ' ') {
    rawEnd = Math.max(rawStart, rawEnd - 1);
  }
  const safeStart = Math.max(0, Math.min(totalLen, rawStart));
  const safeEnd = Math.max(safeStart, Math.min(totalLen, rawEnd));
  const isPartial = safeStart > 2 || safeEnd < totalLen - 2;
  return { start: safeStart, end: safeEnd, isPartial };
}

function paintTtsProgressInBlock(
  block: Element,
  text: string,
  wordStart: number,
  wordEnd: number,
  chunkOffsetHint = -1,
  isSubChunk = false
): TtsPaintResult {
  const nodes: Array<{ node: Text; start: number; end: number }> = [];
  const walker = document.createTreeWalker(block, NodeFilter.SHOW_TEXT);
  let cur = walker.nextNode() as Text | null;
  let totalLen = 0;
  while (cur) {
    const pEl = cur.parentElement;
    const val = cur.nodeValue || '';
    if (val.length > 0 && pEl && !pEl.closest('script,style,rt,rp,a[role="doc-noteref"],sup[epub\\:type~="noteref"]')) {
      nodes.push({ node: cur, start: totalLen, end: totalLen + val.length });
      totalLen += val.length;
    }
    cur = walker.nextNode() as Text | null;
  }
  if (nodes.length === 0) return { focusEl: null, isPartial: false };

  const chunkRange = findChunkRangeInBlock(nodes, totalLen, text || '', chunkOffsetHint, isSubChunk);
  const cStart = chunkRange.start;
  const cEnd = chunkRange.end;
  const chunkSpanLen = Math.max(1, cEnd - cStart);

  let litEnd = cStart;
  if (text && wordStart >= 0 && wordEnd > wordStart) {
    const word = text.slice(wordStart, wordEnd).trim();
    let matchedEnd = -1;
    if (word) {
      let occ = 0;
      let at = 0;
      while (at < wordStart) {
        const hit = text.indexOf(word, at);
        if (hit < 0 || hit >= wordStart) break;
        occ++;
        at = hit + Math.max(1, word.length);
      }
      let seen = 0;
      let fallbackEnd = -1;
      for (let i = 0; i < nodes.length && matchedEnd < 0; i++) {
        const nStart = nodes[i].start;
        const nEnd = nodes[i].end;
        if (nEnd <= cStart) continue;
        if (nStart >= cEnd) break;
        const val = nodes[i].node.nodeValue || '';
        const localMin = Math.max(0, cStart - nStart);
        const localMax = Math.min(val.length, cEnd - nStart);
        let pos = localMin;
        while (pos < localMax) {
          const hit = val.indexOf(word, pos);
          if (hit < 0 || hit + word.length > localMax) break;
          const absEnd = nStart + hit + word.length;
          if (fallbackEnd < 0) fallbackEnd = absEnd;
          if (seen === occ) {
            matchedEnd = absEnd;
            break;
          }
          seen++;
          pos = hit + Math.max(1, word.length);
        }
      }
      if (matchedEnd < 0) matchedEnd = fallbackEnd;
    }
    litEnd = matchedEnd >= 0
      ? matchedEnd
      : cStart + Math.round((wordEnd / Math.max(1, text.length)) * chunkSpanLen);
    litEnd = Math.max(cStart, Math.min(cEnd, litEnd));
  }

  let focusLitSpan: Element | null = null;
  let focusRemSpan: Element | null = null;
  const hasWord = wordStart >= 0 && litEnd > cStart;
  for (let i = nodes.length - 1; i >= 0; i--) {
    const { node, start, end } = nodes[i];
    const len = end - start;
    // Slice node in reverse order so earlier offsets inside the same Text node stay valid.
    const pieces: Array<{ from: number; to: number; kind: 'd' | 'r' | 'l' }> = [];
    if (chunkRange.isPartial && end > cEnd) {
      const from = Math.max(0, cEnd - start);
      pieces.push({ from, to: len, kind: 'd' });
    }
    const rFrom = Math.max(0, litEnd - start);
    const rTo = Math.min(len, cEnd - start);
    if (rTo > rFrom) {
      pieces.push({ from: rFrom, to: rTo, kind: 'r' });
    }
    const lFrom = Math.max(0, cStart - start);
    const lTo = Math.min(len, litEnd - start);
    if (lTo > lFrom) {
      pieces.push({ from: lFrom, to: lTo, kind: 'l' });
    }
    if (chunkRange.isPartial && start < cStart) {
      const to = Math.min(len, cStart - start);
      if (to > 0) pieces.push({ from: 0, to, kind: 'd' });
    }
    for (let p = 0; p < pieces.length; p++) {
      const piece = pieces[p];
      if (piece.to <= piece.from) continue;
      const s = wrapRangeText(node, piece.from, piece.to, piece.kind as 'l' | 'r');
      if (!s) continue;
      if (piece.kind === 'l' && !focusLitSpan) focusLitSpan = s;
      if (piece.kind === 'r') focusRemSpan = s;
    }
  }
  return {
    focusEl: hasWord ? (focusLitSpan || focusRemSpan) : (focusRemSpan || focusLitSpan),
    isPartial: chunkRange.isPartial,
  };
}

function applyTtsHighlight(p: TtsHighlightPayload, ctx: TtsHighlightContext) {
  if (!p.active) {
    clearTtsHighlight(ctx.wrapper, ctx.state, ctx.unwrapSpans, false);
    return;
  }
  clearTtsHighlight(ctx.wrapper, ctx.state, ctx.unwrapSpans, true);
  let targetEl: Element | null =
    (p.elementId ? ctx.findFragmentTargetElement(p.elementId) : null) ||
    (p.elementPath && p.elementPath !== 'root' ? ctx.resolveElementByPath(p.elementPath) : null);
  if (!targetEl && p.text) {
    const needle = p.text.replace(/\s+/g, ' ').trim().slice(0, 48).toLowerCase();
    if (needle.length >= 6) {
      const blocks = ctx.wrapper.querySelectorAll('p,h1,h2,h3,h4,h5,h6,li,blockquote,dd,dt,figcaption,td,th,' + LEAF_PROSE_DIV_SELECTOR);
      for (let i = 0; i < blocks.length; i++) {
        const t = (blocks[i].textContent || '').replace(/\s+/g, ' ').trim().toLowerCase();
        if (t.includes(needle)) {
          targetEl = blocks[i];
          break;
        }
      }
    }
  }
  if (!targetEl) {
    ctx.wrapper.classList.remove('bf-tts-active');
    return;
  }
  ctx.wrapper.classList.add('bf-tts-active');
  targetEl.classList.add('bf-tts-para');
  ctx.state.activeParaEl = targetEl;
  let anc = targetEl.parentElement;
  while (anc && anc !== ctx.wrapper) {
    anc.classList.add('bf-tts-anc');
    ctx.state.activeAncEls.push(anc);
    anc = anc.parentElement;
  }

  const ws = Number(p.wordStart ?? -1);
  const we = Number(p.wordEnd ?? -1);
  const offsetHint = typeof p.chunkOffsetHint === 'number' && Number.isFinite(p.chunkOffsetHint) ? p.chunkOffsetHint : -1;
  const paintRes = paintTtsProgressInBlock(
    targetEl,
    p.text || '',
    ws,
    we,
    offsetHint,
    Boolean(p.isSubChunk)
  );
  const focusEl = paintRes.focusEl || targetEl;
  const { vw, vh } = ctx.getExactViewport();
  const pickActiveEndRect = (el: Element): DOMRect => {
    const rects = el.getClientRects();
    for (let i = rects.length - 1; i >= 0; i--) {
      if (rects[i].height > 0 && rects[i].width > 0) return rects[i];
    }
    return ctx.getStableElementRect(el);
  };
  const pickActiveStartRect = (el: Element): DOMRect => {
    const rects = el.getClientRects();
    for (let i = 0; i < rects.length; i++) {
      if (rects[i].height > 0 && rects[i].width > 0) return rects[i];
    }
    return ctx.getStableElementRect(el);
  };
  const computeFocusRect = (): DOMRect => {
    if (ws >= 0 && focusEl !== targetEl) return pickActiveEndRect(focusEl);
    if (paintRes.isPartial && focusEl !== targetEl) return pickActiveStartRect(focusEl);
    return ctx.getStableElementRect(targetEl);
  };
  let rect = computeFocusRect();
  if (p.followScroll !== false && vh > 0 && vw > 0) {
    if (ctx.getMode() === 'VERTICAL_SCROLL') {
      const targetCenter = vh * 0.42;
      const curCenter = rect.top + rect.height * 0.5;
      if (
        Math.abs(curCenter - targetCenter) > 32 ||
        rect.top < ctx.getLastMarginT() + 12 ||
        rect.bottom > vh - ctx.getLastMarginB() - 92
      ) {
        const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
        const curY = window.scrollY || 0;
        const nextY = Math.max(0, Math.min(maxScroll, curY + curCenter - targetCenter));
        ctx.setLastVerticalProgrammaticY(nextY);
        window.scrollTo({ top: nextY, left: 0, behavior: 'smooth' });
        const shiftedTop = rect.top - (nextY - curY);
        ctx.sendToKotlin('ttsAnchorRect', {
          top: Math.max(0, Math.min(1, shiftedTop / vh)),
          bottom: Math.max(0, Math.min(1, (shiftedTop + rect.height) / vh)),
        });
        return;
      }
    } else {
      const absLeft = Math.max(0, rect.left + (window.scrollX || 0));
      const targetPage = ctx.clampPageIndex(Math.floor((absLeft + 4) / vw), ctx.getPageCount());
      if (targetPage !== ctx.getCurrentPage()) {
        ctx.goToPage(targetPage);
        rect = computeFocusRect();
      }
    }
  }
  if (vh > 0) {
    ctx.sendToKotlin('ttsAnchorRect', {
      top: Math.max(0, Math.min(1, rect.top / vh)),
      bottom: Math.max(0, Math.min(1, rect.bottom / vh)),
    });
  }
}

const savedDcSpanFs = new WeakMap<HTMLElement, [string, string]>();

function applyDropCapOverrides(wrapper: HTMLElement, rawDropCapMode: string | undefined): string {
  const dropCapMode = normalizeDropCapMode(rawDropCapMode);
  const dropCapCss = buildDropCapCssRules(dropCapMode);
  wrapper.querySelectorAll('[data-bf-dropcap]').forEach((el) => el.removeAttribute('data-bf-dropcap'));
  wrapper.querySelectorAll('[data-bf-dc-span]').forEach((el) => {
    const hEl = el as HTMLElement;
    const saved = savedDcSpanFs.get(hEl);
    if (saved) {
      if (saved[0]) hEl.style.setProperty('font-size', saved[0], saved[1]);
      else hEl.style.removeProperty('font-size');
      savedDcSpanFs.delete(hEl);
    }
    hEl.removeAttribute('data-bf-dc-span');
  });
  if (!dropCapCss) return '';

  const flSels: string[] = [];
  const collectFl = (rules: CSSRuleList | null | undefined) => {
    if (!rules) return;
    for (let j = 0; j < rules.length; j++) {
      const r = rules[j];
      const st = (r as CSSStyleRule).selectorText;
      if (st && /first-letter/i.test(st)) {
        st.split(',').forEach((part) => {
          if (!/first-letter/i.test(part)) return;
          const cleaned = part.replace(/::?first-letter/gi, '').trim();
          if (cleaned && cleaned.toLowerCase() !== 'p' && cleaned !== '*') flSels.push(cleaned);
        });
      }
      const nested = (r as CSSGroupingRule).cssRules;
      if (nested && nested.length) collectFl(nested);
    }
  };
  for (let i = 0; i < document.styleSheets.length; i++) {
    const sheet = document.styleSheets[i];
    if (((sheet.ownerNode as Element | null)?.id || '').startsWith('bf-')) continue;
    try {
      collectFl(sheet.cssRules);
    } catch {
      // Cross-origin or unreadable sheet: skip only this sheet, continue scanning the rest.
    }
  }
  if (flSels.length > 0) {
    for (const sel of flSels) {
      try {
        document.querySelectorAll(sel).forEach((el) => {
          if (
            wrapper.contains(el) &&
            (el.tagName === 'P' || (el.tagName === 'DIV' && el.matches(LEAF_PROSE_DIV_SELECTOR)))
          ) {
            el.setAttribute('data-bf-dropcap', '1');
          }
        });
      } catch {
        // Malformed selector in publisher CSS: skip only this selector.
      }
    }
  }
  const dcInlineTags = new Set(['SPAN', 'B', 'STRONG', 'I', 'EM', 'FONT']);
  wrapper.querySelectorAll('p,' + LEAF_PROSE_DIV_SELECTOR).forEach((pEl) => {
    if (/drop[-_]?cap|first[-_]?letter|initial[-_]?cap|lettrine/i.test(String(pEl.className || ''))) {
      pEl.setAttribute('data-bf-dropcap', '1');
    }
    const firstEl = pEl.firstElementChild as HTMLElement | null;
    if (!firstEl || !dcInlineTags.has(firstEl.tagName)) return;
    const before = firstEl.previousSibling;
    if (before && (before.textContent || '').trim().length > 0) return;
    // Skip LitRPG rank badges such as <b>S</b>-Rank or <b>A</b>/S
    const afterText = (firstEl.nextSibling?.nodeValue || '').trimStart();
    if (/^[-–—/]/.test(afterText)) return;
    let fFloat = '';
    let fPx = 0;
    let pPx = 0;
    try {
      const csF = getComputedStyle(firstEl);
      fFloat = csF.float || '';
      fPx = parseFloat(csF.fontSize || '0') || 0;
      pPx = parseFloat(getComputedStyle(pEl).fontSize || '0') || 0;
    } catch {
      // ignore
    }
    if (isDropCapSpanCandidate(firstEl.textContent || '', String(firstEl.className || ''), fFloat, fPx, pPx)) {
      if (!savedDcSpanFs.has(firstEl) && !firstEl.hasAttribute('data-bf-fs-shifted')) {
        savedDcSpanFs.set(firstEl, [
          firstEl.style.getPropertyValue('font-size'),
          firstEl.style.getPropertyPriority('font-size'),
        ]);
      }
      firstEl.style.removeProperty('font-size');
      firstEl.removeAttribute('data-bf-fs-shifted');
      firstEl.setAttribute('data-bf-dc-span', '1');
      pEl.setAttribute('data-bf-dropcap', '1');
    }
  });
  return dropCapCss;
}

function buildFontRoleOverrideCssFromJson(
  rawJson: string | undefined,
  isEpubDefaultFont: boolean
): string {
  if (!rawJson || rawJson === '[]') return '';
  try {
    const parsedRoles = JSON.parse(rawJson);
    if (!Array.isArray(parsedRoles)) return '';
    const bodyFallback =
      typeof parsedRoles[0]?.bodyFontFamilyCss === 'string'
        ? parsedRoles[0].bodyFontFamilyCss
        : '';
    return buildFontRoleOverrideCss(parsedRoles, isEpubDefaultFont, bodyFallback);
  } catch {
    return '';
  }
}

function clearTextCondenseTags(rootEl: HTMLElement): void {
  const touchedParents = new Set<Node>();
  rootEl.querySelectorAll('[data-bf-tc]').forEach((n) => {
    n.removeAttribute('data-bf-tc');
    const h = n as HTMLElement;
    h.style.removeProperty('--bf-ml');
    h.style.removeProperty('--bf-mx');
    h.style.removeProperty('--bf-mr');
  });
  rootEl.querySelectorAll('[data-bf-tc-br]').forEach((n) => {
    const h = n as HTMLElement;
    const prevDisp = h.getAttribute('data-bf-tc-br-d') || '';
    const prevPri = h.getAttribute('data-bf-tc-br-p') || '';
    if (prevDisp) h.style.setProperty('display', prevDisp, prevPri);
    else h.style.removeProperty('display');
    h.removeAttribute('data-bf-tc-br');
    h.removeAttribute('data-bf-tc-br-d');
    h.removeAttribute('data-bf-tc-br-p');
  });
  rootEl.querySelectorAll('[data-bf-tc-seg]').forEach((span) => {
    const parent = span.parentNode;
    if (!parent) return;
    touchedParents.add(parent);
    while (span.firstChild) {
      parent.insertBefore(span.firstChild, span);
    }
    parent.removeChild(span);
  });
  touchedParents.forEach((p) => p.normalize());
}

function segmentBrBlockForPagedCondense(el: HTMLElement, minBrCount: number): HTMLElement[] {
  const children = Array.from(el.childNodes);
  const runs: Array<{ start: number; end: number; brNodes: HTMLElement[] }> = [];
  let i = 0;
  while (i < children.length) {
    const node = children[i];
    if (node.nodeType === Node.ELEMENT_NODE && (node as Element).tagName === 'BR') {
      const brNodes: HTMLElement[] = [node as HTMLElement];
      let j = i + 1;
      while (j < children.length) {
        const next = children[j];
        if (next.nodeType === Node.TEXT_NODE && !(next.nodeValue || '').trim()) {
          j++;
          continue;
        }
        if (next.nodeType === Node.ELEMENT_NODE && (next as Element).tagName === 'BR') {
          brNodes.push(next as HTMLElement);
          j++;
          continue;
        }
        break;
      }
      if (brNodes.length >= minBrCount) {
        runs.push({ start: i, end: j, brNodes });
      }
      i = j;
      continue;
    }
    i++;
  }
  if (runs.length === 0) return [];

  const created: HTMLElement[] = [];
  const doc = el.ownerDocument;
  const wrapSlice = (slice: Node[]) => {
    const hasContent = slice.some((n) =>
      n.nodeType === Node.TEXT_NODE ? Boolean((n.nodeValue || '').trim()) : Boolean((n.textContent || '').trim())
    );
    if (!hasContent) return;
    const span = doc.createElement('span');
    span.setAttribute('data-bf-tc-seg', '1');
    span.style.display = 'block';
    el.insertBefore(span, slice[0]);
    for (let k = 0; k < slice.length; k++) span.appendChild(slice[k]);
    created.push(span);
  };

  // Walk in forward order against the snapshotted childNodes array.
  let cursor = 0;
  for (let r = 0; r < runs.length; r++) {
    const run = runs[r];
    if (run.start > cursor) {
      wrapSlice(children.slice(cursor, run.start));
    }
    // Hide the first <br> in each run because display:block already creates one line break.
    const firstBr = run.brNodes[0];
    if (!firstBr.hasAttribute('data-bf-tc-br')) {
      firstBr.setAttribute('data-bf-tc-br', '1');
      firstBr.setAttribute('data-bf-tc-br-d', firstBr.style.getPropertyValue('display'));
      firstBr.setAttribute('data-bf-tc-br-p', firstBr.style.getPropertyPriority('display'));
      firstBr.style.setProperty('display', 'none', 'important');
    }
    cursor = run.end;
  }
  if (cursor < children.length) {
    wrapSlice(children.slice(cursor));
  }
  return created;
}

function measureTotalFragHeight(el: Element): number {
  const rects = el.getClientRects();
  let total = 0;
  for (let r = 0; r < rects.length; r++) total += rects[r].height;
  return total;
}

function syncTextCondenseTags(rootEl: HTMLElement, columnWidthPx = 0, columnHeightPx = 0): void {
  clearTextCondenseTags(rootEl);
  const skipSels: string[] = [];
  const scanRules = (rules: CSSRuleList | null | undefined) => {
    if (!rules) return;
    for (let i = 0; i < rules.length; i++) {
      const r = rules[i];
      const st = (r as CSSStyleRule).style;
      const sel = (r as CSSStyleRule).selectorText;
      if (st && sel && (
        st.marginLeft === 'auto' ||
        st.marginRight === 'auto' ||
        st.marginInlineStart === 'auto' ||
        st.marginInlineEnd === 'auto' ||
        /\bauto\b/i.test(st.margin || '') ||
        (st.width && !/^(auto|100%)$/i.test(st.width)) ||
        (st.maxWidth && !/^(none|100%)$/i.test(st.maxWidth)) ||
        (st.minWidth && !/^(0|0px|auto|none)$/i.test(st.minWidth))
      )) {
        sel.split(',').forEach((part) => {
          const p = part.trim();
          if (!p) return;
          try {
            rootEl.querySelector(p);
            skipSels.push(p);
          } catch {
            // Skip invalid/unsupported publisher selector
          }
        });
      }
      const nested = (r as CSSGroupingRule).cssRules;
      if (nested && nested.length) scanRules(nested);
    }
  };
  for (let i = 0; i < document.styleSheets.length; i++) {
    const sh = document.styleSheets[i];
    if (((sh.ownerNode as Element | null)?.id || '').startsWith('bf-')) continue;
    try {
      scanRules(sh.cssRules);
    } catch {
      // Cross-origin or unreadable sheet
    }
  }
  const skipSet = new Set<Element>();
  if (skipSels.length) {
    try {
      rootEl.querySelectorAll(skipSels.join(',')).forEach((n) => skipSet.add(n));
    } catch {
      // Fallback safely if combined selector fails
    }
  }
  const BLOCK_SEL = 'p,div,h1,h2,h3,h4,h5,h6,ul,ol,li,blockquote,pre,table,figure,hr,section,article,header,footer,aside,nav,dl,dd,dt';
  const MEDIA_SEL = 'img,svg,picture,video,canvas,iframe,object,embed';
  const els = rootEl.querySelectorAll('p,h1,h2,h3,h4,h5,h6,li,dd,dt,blockquote,figcaption,div');
  const pending: Array<{ el: HTMLElement; mL: number; mR: number }> = [];
  for (let i = 0; i < els.length; i++) {
    const el = els[i] as HTMLElement;
    if (skipSet.has(el) || !(el.textContent || '').trim()) continue;
    if (el.querySelector(BLOCK_SEL) || el.querySelector(MEDIA_SEL)) continue;
    if (el.closest('.bf-is-cover, [data-bf-panel="1"]')) continue;
    const s = el.style;
    if (
      (s.width && !/^(auto|100%)$/i.test(s.width)) ||
      (s.maxWidth && !/^(none|100%)$/i.test(s.maxWidth)) ||
      (s.minWidth && !/^(0|0px|auto|none)$/i.test(s.minWidth)) ||
      s.marginLeft === 'auto' ||
      s.marginRight === 'auto'
    ) continue;
    const cs = getComputedStyle(el);
    if (cs.position === 'absolute' || cs.position === 'fixed') continue;
    if (cs.float !== 'none' || cs.transform !== 'none') continue;
    if (cs.display !== 'block' && cs.display !== 'list-item' && cs.display !== 'flow-root') continue;
    if (
      (parseFloat(cs.borderTopWidth) || 0) > 0.5 ||
      (parseFloat(cs.borderRightWidth) || 0) > 0.5 ||
      (parseFloat(cs.borderBottomWidth) || 0) > 0.5 ||
      (parseFloat(cs.borderLeftWidth) || 0) > 0.5 ||
      cs.backgroundImage !== 'none' ||
      cs.boxShadow !== 'none' ||
      (cs.backgroundColor && !/^(transparent|rgba\([^)]*,\s*0\))$/i.test(cs.backgroundColor))
    ) continue;
    const elRects = el.getClientRects();
    const isOversizedPaged =
      columnWidthPx > 0 && columnHeightPx > 0 && elRects.length > 1 && measureTotalFragHeight(el) > columnHeightPx - 4;
    const elW = columnWidthPx > 0 && elRects.length > 0
      ? elRects[0].width
      : (el.getBoundingClientRect().width || (elRects[0]?.width ?? 0));
    const mL = parseFloat(cs.marginLeft) || 0;
    const mR = parseFloat(cs.marginRight) || 0;
    const pEl = el.parentElement;
    if (pEl) {
      const pcs = getComputedStyle(pEl);
      if (/flex|grid/.test(pcs.display)) continue;
      let pIn = 0;
      if (pEl === rootEl && columnWidthPx > 0) {
        pIn = columnWidthPx;
      } else {
        const padX = (parseFloat(pcs.paddingLeft) || 0) + (parseFloat(pcs.paddingRight) || 0);
        if (pEl.clientWidth > 0) {
          pIn = pEl.clientWidth - padX;
        } else {
          const pRects = pEl.getClientRects();
          if (pRects.length > 0) {
            const bdrX = (parseFloat(pcs.borderLeftWidth) || 0) + (parseFloat(pcs.borderRightWidth) || 0);
            pIn = pRects[0].width - padX - bdrX;
          }
        }
      }
      if (pIn > 0 && Math.abs(elW + mL + mR - pIn) > 3) continue;
    }
    if (isOversizedPaged) {
      // Split giant <br><br>-delimited prose blocks into single-column block spans so Blink never
      // shifts column-2 fragments left when applying transform: scaleX().
      let segs = segmentBrBlockForPagedCondense(el, 2);
      if (segs.length === 0) segs = segmentBrBlockForPagedCondense(el, 1);
      for (let k = 0; k < segs.length; k++) {
        const seg = segs[k];
        if (measureTotalFragHeight(seg) <= columnHeightPx - 4) {
          pending.push({ el: seg, mL: 0, mR: 0 });
        } else {
          const innerSegs = segmentBrBlockForPagedCondense(seg, 1);
          for (let j = 0; j < innerSegs.length; j++) {
            if (measureTotalFragHeight(innerSegs[j]) <= columnHeightPx - 4) {
              pending.push({ el: innerSegs[j], mL: 0, mR: 0 });
            }
          }
        }
      }
      continue;
    }
    pending.push({ el, mL, mR });
  }
  for (let i = 0; i < pending.length; i++) {
    const { el, mL, mR } = pending[i];
    if (mL > 0.5) el.style.setProperty('--bf-ml', `${mL.toFixed(2)}px`);
    if (mR > 0.5) el.style.setProperty('--bf-mr', `${mR.toFixed(2)}px`);
    if (mL > 0.5 || mR > 0.5) el.style.setProperty('--bf-mx', `${(mL + mR).toFixed(2)}px`);
    el.setAttribute('data-bf-tc', '1');
  }
}

function getOrCreatePanelStyleEl(): HTMLStyleElement {
  let el = document.getElementById('bf-panel-style') as HTMLStyleElement | null;
  if (!el) {
    el = document.createElement('style');
    el.id = 'bf-panel-style';
    (document.head || document.documentElement).appendChild(el);
  }
  return el;
}

function restorePanelTableImages(rootEl: HTMLElement): void {
  rootEl.querySelectorAll('img[data-bf-pmw-set]').forEach((node) => {
    const img = node as HTMLElement;
    const prevMw = img.getAttribute('data-bf-pmw') || '';
    const prevMwp = img.getAttribute('data-bf-pmwp') || '';
    const prevH = img.getAttribute('data-bf-ph') || '';
    const prevHp = img.getAttribute('data-bf-php') || '';
    if (prevMw) img.style.setProperty('max-width', prevMw, prevMwp);
    else img.style.removeProperty('max-width');
    if (prevH) img.style.setProperty('height', prevH, prevHp);
    else img.style.removeProperty('height');
    img.removeAttribute('data-bf-pmw-set');
    img.removeAttribute('data-bf-pmw');
    img.removeAttribute('data-bf-pmwp');
    img.removeAttribute('data-bf-ph');
    img.removeAttribute('data-bf-php');
  });
}

function clampPanelTableImages(
  rootEl: HTMLElement,
  zoomFactor: number,
  maxTableImgWidthPx: number
): void {
  const safeMaxW = maxTableImgWidthPx > 0 ? maxTableImgWidthPx : 320;
  const tables = rootEl.querySelectorAll('table[data-bf-panel="1"], [data-bf-panel="1"] table');
  for (let i = 0; i < tables.length; i++) {
    const tbl = tables[i] as HTMLElement;
    let ancChromeVisual = 0;
    let anc = tbl.parentElement;
    while (anc && anc !== rootEl) {
      if (!anc.classList.contains('bf-table-scroll')) {
        try {
          const acs = getComputedStyle(anc);
          const padB =
            (parseFloat(acs.paddingLeft) || 0) +
            (parseFloat(acs.paddingRight) || 0) +
            (parseFloat(acs.borderLeftWidth) || 0) +
            (parseFloat(acs.borderRightWidth) || 0);
          const inZoomed = anc.hasAttribute('data-bf-panel') || Boolean(anc.closest('[data-bf-panel="1"]'));
          ancChromeVisual += inZoomed ? padB * zoomFactor : padB;
        } catch {
          // ignore
        }
      }
      anc = anc.parentElement;
    }
    const maxVisualW = Math.max(80, safeMaxW - ancChromeVisual);
    const tblW = tbl.getBoundingClientRect().width;
    if (tblW <= maxVisualW + 0.5) continue;

    let tblBorderUnzoomed = 0;
    try {
      const tcs = getComputedStyle(tbl);
      tblBorderUnzoomed = (parseFloat(tcs.borderLeftWidth) || 0) + (parseFloat(tcs.borderRightWidth) || 0);
    } catch {
      tblBorderUnzoomed = 0;
    }
    const imgs = tbl.querySelectorAll('td img, th img, td svg, th svg');
    for (let j = 0; j < imgs.length; j++) {
      const img = imgs[j] as HTMLElement;
      const cell = img.closest('td, th') as HTMLElement | null;
      let cellChromeUnzoomed = tblBorderUnzoomed;
      if (cell) {
        try {
          const ccs = getComputedStyle(cell);
          cellChromeUnzoomed +=
            (parseFloat(ccs.paddingLeft) || 0) +
            (parseFloat(ccs.paddingRight) || 0) +
            (parseFloat(ccs.borderLeftWidth) || 0) +
            (parseFloat(ccs.borderRightWidth) || 0);
        } catch {
          // ignore
        }
      }
      // Account for table border + cell padding/border so all 4 table borders fit inside the app margins.
      const availUnzoomed = Math.max(40, Math.floor(maxVisualW / zoomFactor - cellChromeUnzoomed - 1));
      const imgUnzoomedW = img.getBoundingClientRect().width / zoomFactor;
      if (imgUnzoomedW > availUnzoomed + 0.5) {
        if (!img.hasAttribute('data-bf-pmw-set')) {
          img.setAttribute('data-bf-pmw-set', '1');
          img.setAttribute('data-bf-pmw', img.style.getPropertyValue('max-width'));
          img.setAttribute('data-bf-pmwp', img.style.getPropertyPriority('max-width'));
          img.setAttribute('data-bf-ph', img.style.getPropertyValue('height'));
          img.setAttribute('data-bf-php', img.style.getPropertyPriority('height'));
        }
        img.style.setProperty('max-width', `${availUnzoomed}px`, 'important');
        img.style.setProperty('height', 'auto', 'important');
      }
    }
  }
}

function clearPanelScale(rootEl: HTMLElement): void {
  const st = document.getElementById('bf-panel-style');
  if (st) st.textContent = '';
  restorePanelTableImages(rootEl);
  rootEl.querySelectorAll('[data-bf-panel]').forEach((n) => n.removeAttribute('data-bf-panel'));
}

function isTransparentBg(bg: string): boolean {
  return !bg || bg === 'transparent' || /^rgba\([^)]*,\s*0(?:\.0+)?\)$/i.test(bg.trim());
}

function syncPanelScale(
  rootEl: HTMLElement,
  rawPanelScalePercent: number,
  maxTableImgWidthPx: number,
  maxMediaHeightPx?: number
): void {
  const norm = normalizePanelScalePercent(rawPanelScalePercent);
  if (norm === 100) {
    clearPanelScale(rootEl);
    return;
  }
  // Clear prior style and image clamps before measuring true borders/backgrounds/text widths.
  const panelStyleEl = getOrCreatePanelStyleEl();
  panelStyleEl.textContent = '';
  restorePanelTableImages(rootEl);
  rootEl.querySelectorAll('[data-bf-panel]').forEach((n) => n.removeAttribute('data-bf-panel'));

  const rootBg = (() => {
    try {
      return getComputedStyle(rootEl).backgroundColor || '';
    } catch {
      return '';
    }
  })();
  const rootTextLen = (rootEl.textContent || '').trim().length;
  const nodes = rootEl.querySelectorAll(
    'div,section,article,aside,blockquote,table,p,fieldset,details,header,footer'
  );
  const tagged = new Set<Element>();
  for (let i = 0; i < nodes.length; i++) {
    const el = nodes[i] as HTMLElement;
    let insideTagged = false;
    let anc = el.parentElement;
    while (anc && anc !== rootEl) {
      if (tagged.has(anc)) {
        insideTagged = true;
        break;
      }
      anc = anc.parentElement;
    }
    if (insideTagged) continue;
    const textLen = (el.textContent || '').trim().length;
    if (textLen === 0) continue;
    let cs: CSSStyleDeclaration;
    try {
      cs = getComputedStyle(el);
    } catch {
      continue;
    }
    const bgColor = cs.backgroundColor || '';
    const hasDistinctBg = !isTransparentBg(bgColor) && bgColor !== rootBg;
    const borderWidth = (w: string, style: string) =>
      style === 'none' || style === 'hidden' ? 0 : parseFloat(w) || 0;
    const padMax = Math.max(
      parseFloat(cs.paddingTop) || 0,
      parseFloat(cs.paddingRight) || 0,
      parseFloat(cs.paddingBottom) || 0,
      parseFloat(cs.paddingLeft) || 0
    );
    const isGradientOrBgBox =
      el.hasAttribute('data-bf-bg-box') || /gradient\(/i.test(cs.backgroundImage || '');
    const classAndId = `${el.className && typeof el.className === 'string' ? el.className : ''} ${el.id || ''}`;
    const candidate = isPanelCandidateFromMetrics({
      tagName: el.tagName,
      classAndId,
      display: cs.display || '',
      position: cs.position || '',
      inCover: Boolean(el.closest('.bf-is-cover')),
      isGradientOrBgBox,
      borderTopPx: borderWidth(cs.borderTopWidth, cs.borderTopStyle),
      borderRightPx: borderWidth(cs.borderRightWidth, cs.borderRightStyle),
      borderBottomPx: borderWidth(cs.borderBottomWidth, cs.borderBottomStyle),
      borderLeftPx: borderWidth(cs.borderLeftWidth, cs.borderLeftStyle),
      hasDistinctBg,
      paddingMaxPx: padMax,
      textLen,
      rootTextLen,
      paragraphCount: el.getElementsByTagName('p').length,
      isDirectRootChild: el.parentElement === rootEl,
      hasMediaOnly: false,
    });
    if (candidate) {
      tagged.add(el);
    }
  }
  tagged.forEach((el) => el.setAttribute('data-bf-panel', '1'));
  panelStyleEl.textContent = buildPanelScaleCss(norm, maxTableImgWidthPx, maxMediaHeightPx);
  const z = Number((norm / 100).toFixed(2));
  clampPanelTableImages(rootEl, z, maxTableImgWidthPx);
}

(window as unknown as { __bfExtras?: BfExtrasApi }).__bfExtras = {
  applyGlossaryRules,
  restoreEditedParagraphs,
  applyParagraphEdits,
  applyAnnotations,
  applyReadingTransformations,
  clearTtsHighlight,
  applyTtsHighlight,
  applyDropCapOverrides,
  buildFontRoleOverrideCss: buildFontRoleOverrideCssFromJson,
  syncTextCondenseTags,
  clearTextCondenseTags,
  syncPanelScale,
  clearPanelScale,
};
