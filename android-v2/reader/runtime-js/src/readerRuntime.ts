import {
  clampPageIndex,
  computeColumnPageCount,
  computeControlledPageBreaks,
  DurableAnchor,
  isStaleSession,
  PaginationMode,
} from './paginationMath';

interface StylePayload {
  styleVersion: number;
  mode: PaginationMode;
  fontFamilyCss: string;
  fontSizePx: number;
  fontWeight: number;
  lineHeight: number;
  paragraphSpacingEm: number;
  marginHorizontalPx: number;
  marginVerticalPx: number;
  textAlign: string;
  backgroundColor: string;
  textColor: string;
  linkColor: string;
  overridePublisherColors: boolean;
  hyphenation: boolean;
}

declare global {
  interface Window {
    BookFlowBridge?: {
      postMessage: (msg: string) => void;
    };
    __bookflowRuntimeReady?: boolean;
  }
}

(function initBookFlowRuntime() {
  if (typeof window === 'undefined' || window.__bookflowRuntimeReady) return;
  window.__bookflowRuntimeReady = true;

  const SCHEMA_VERSION = 1;
  const sessionId =
    document.documentElement.getAttribute('data-bf-session') ||
    document.querySelector('meta[name="bf-session-id"]')?.getAttribute('content') ||
    'unknown';

  let currentMode: PaginationMode = 'PROTO_A_NATIVE_SCROLL';
  let layoutVersion = 0;
  let currentPage = 0;
  let pageCount = 1;
  let pageBreaksY: number[] = [0];
  let styleEl: HTMLStyleElement | null = null;
  let contentWrapper: HTMLElement | null = null;
  let currentAnchorTarget: DurableAnchor | null = null;

  function sendToKotlin(type: string, payload: Record<string, unknown>) {
    try {
      const encoded = JSON.stringify({
        schema: SCHEMA_VERSION,
        sessionId,
        type,
        payload,
      });
      if (window.BookFlowBridge && typeof window.BookFlowBridge.postMessage === 'function') {
        window.BookFlowBridge.postMessage(encoded);
      }
    } catch {
      // Ignore bridge error in detached browser preview
    }
  }

  function ensureContentWrapper(): HTMLElement {
    if (contentWrapper && document.body.contains(contentWrapper)) return contentWrapper;
    const existing = document.getElementById('bf-reader-content');
    if (existing) {
      contentWrapper = existing;
      return existing;
    }
    const wrapper = document.createElement('div');
    wrapper.id = 'bf-reader-content';
    while (document.body.firstChild) {
      wrapper.appendChild(document.body.firstChild);
    }
    document.body.appendChild(wrapper);
    contentWrapper = wrapper;
    return wrapper;
  }

  function ensureStyleElement(): HTMLStyleElement {
    if (styleEl && styleEl.parentNode) return styleEl;
    const el = document.createElement('style');
    el.id = 'bf-runtime-style';
    (document.head || document.documentElement).appendChild(el);
    styleEl = el;
    return el;
  }

  function applyStyleVariables(style: Partial<StylePayload>) {
    if (style.mode) {
      currentMode = style.mode;
    }
    const root = document.documentElement;
    const wrapper = ensureContentWrapper();
    const s = ensureStyleElement();

    const vw = Math.max(240, window.innerWidth || root.clientWidth || 360);
    const vh = Math.max(240, window.innerHeight || root.clientHeight || 640);
    const marginH = Math.max(8, Number(style.marginHorizontalPx ?? 20));
    const marginV = Math.max(8, Number(style.marginVerticalPx ?? 20));
    const fontSizePx = Math.max(11, Number(style.fontSizePx ?? 18));
    const fontWeight = Math.max(300, Math.min(800, Number(style.fontWeight ?? 400)));
    const lineHeight = Math.max(1.1, Math.min(2.6, Number(style.lineHeight ?? 1.55)));
    const paraSpace = Math.max(0, Math.min(2.5, Number(style.paragraphSpacingEm ?? 0.65)));
    const textAlign = style.textAlign || 'left';
    const fontFamilyCss = style.fontFamilyCss || 'Literata, Georgia, serif';
    const bg = style.backgroundColor || '#F7F3EA';
    const fg = style.textColor || '#231F1A';
    const linkColor = style.linkColor || '#1D4ED8';
    const overrideColors = Boolean(style.overridePublisherColors ?? true);
    const hyphenation = Boolean(style.hyphenation ?? true);

    root.style.setProperty('--bf-bg', bg);
    root.style.setProperty('--bf-fg', fg);
    root.style.setProperty('--bf-link', linkColor);
    root.style.setProperty('--bf-font-family', fontFamilyCss);
    root.style.setProperty('--bf-font-size', `${fontSizePx}px`);
    root.style.setProperty('--bf-font-weight', String(fontWeight));
    root.style.setProperty('--bf-line-height', String(lineHeight));
    root.style.setProperty('--bf-para-gap', `${paraSpace}em`);
    root.style.setProperty('--bf-margin-h', `${marginH}px`);
    root.style.setProperty('--bf-margin-v', `${marginV}px`);
    root.style.setProperty('--bf-text-align', textAlign);

    const isColumnPaged =
      currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL';
    const isControlled = currentMode === 'PROTO_B_CONTROLLED_LAYOUT';

    // Reset transforms/scroll cleanly before setting mode CSS
    wrapper.style.transform = '';

    const colorRule = overrideColors
      ? `
      body, #bf-reader-content, #bf-reader-content p, #bf-reader-content div,
      #bf-reader-content span, #bf-reader-content li, #bf-reader-content blockquote,
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        color: var(--bf-fg) !important;
        background-color: transparent !important;
      }
      #bf-reader-content a {
        color: var(--bf-link) !important;
      }`
      : '';

    const layoutModeCss = isColumnPaged
      ? `
      html {
        margin: 0 !important;
        padding: 0 !important;
        width: ${vw}px !important;
        height: ${vh}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${vh}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${vh}px !important;
        padding: ${marginV}px ${marginH}px !important;
        column-width: ${Math.max(100, vw - marginH * 2)}px !important;
        column-gap: ${marginH * 2}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`
      : isControlled
        ? `
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${vw}px !important;
        height: ${vh}px !important;
        overflow: hidden !important;
      }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${marginV}px ${marginH}px !important;
        will-change: transform;
      }`
        : `
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: 100% !important;
        height: auto !important;
        overflow-y: auto !important;
        overflow-x: hidden !important;
      }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${marginV}px ${marginH}px !important;
      }`;

    s.textContent = `
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        font-family: var(--bf-font-family);
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        -webkit-text-size-adjust: 100%;
        ${hyphenation ? 'hyphens: auto; -webkit-hyphens: auto;' : 'hyphens: none; -webkit-hyphens: none;'}
      }
      ${layoutModeCss}
      #bf-reader-content p, #bf-reader-content li, #bf-reader-content blockquote {
        font-family: var(--bf-font-family);
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        text-align: var(--bf-text-align);
        margin-bottom: var(--bf-para-gap);
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${Math.max(160, vh - marginV * 2 - 24)}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace;
        white-space: pre-wrap;
        word-break: break-word;
      }
      #bf-reader-content table {
        max-width: 100% !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      ${colorRule}
    `;

    // Clear explicit horizontal scroll if switching out of column mode
    if (!isColumnPaged) {
      window.scrollTo(0, 0);
    }
  }

  function collectControlledLineBoxes(wrapper: HTMLElement): Array<{ top: number; bottom: number }> {
    const boxes: Array<{ top: number; bottom: number }> = [];
    const blocks = wrapper.querySelectorAll('p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure');
    const wrapperRect = wrapper.getBoundingClientRect();

    blocks.forEach((el) => {
      const tag = el.tagName.toLowerCase();
      if (tag === 'img' || tag === 'svg' || tag === 'table' || tag === 'figure' || tag === 'pre') {
        const r = el.getBoundingClientRect();
        if (r.height > 0) {
          boxes.push({
            top: r.top - wrapperRect.top,
            bottom: r.bottom - wrapperRect.top,
          });
        }
        return;
      }
      // For text blocks, inspect individual line rects via Range to avoid mid-line slicing
      try {
        const range = document.createRange();
        range.selectNodeContents(el);
        const rects = range.getClientRects();
        if (rects.length > 0) {
          for (let i = 0; i < rects.length; i++) {
            const r = rects[i];
            if (r.height > 0 && r.width > 0) {
              boxes.push({
                top: r.top - wrapperRect.top,
                bottom: r.bottom - wrapperRect.top,
              });
            }
          }
          return;
        }
      } catch {
        // Fallback to element box
      }
      const fallback = el.getBoundingClientRect();
      if (fallback.height > 0) {
        boxes.push({
          top: fallback.top - wrapperRect.top,
          bottom: fallback.bottom - wrapperRect.top,
        });
      }
    });
    return boxes;
  }

  function measureAndReportLayout(requestedPage?: number): void {
    const start = performance.now();
    const vw = Math.max(1, window.innerWidth || document.documentElement.clientWidth || 360);
    const vh = Math.max(1, window.innerHeight || document.documentElement.clientHeight || 640);
    const wrapper = ensureContentWrapper();
    layoutVersion += 1;

    if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
      const scrollW = Math.max(vw, document.documentElement.scrollWidth, wrapper.scrollWidth);
      pageCount = computeColumnPageCount(scrollW, vw);
      pageBreaksY = [];
      currentPage = clampPageIndex(requestedPage ?? currentPage, pageCount);
      if (currentMode === 'PROTO_A_JS_SCROLL') {
        window.scrollTo({ left: currentPage * vw, top: 0, behavior: 'auto' });
      }
    } else if (currentMode === 'PROTO_B_CONTROLLED_LAYOUT') {
      wrapper.style.transform = '';
      const totalH = Math.max(vh, wrapper.scrollHeight);
      const lineBoxes = collectControlledLineBoxes(wrapper);
      pageBreaksY = computeControlledPageBreaks(lineBoxes, vh, totalH);
      pageCount = Math.max(1, pageBreaksY.length);
      currentPage = clampPageIndex(requestedPage ?? currentPage, pageCount);
      const offsetY = pageBreaksY[currentPage] ?? 0;
      wrapper.style.transform = `translate3d(0, -${offsetY}px, 0)`;
    } else {
      // VERTICAL_SCROLL
      const totalH = Math.max(vh, document.documentElement.scrollHeight, wrapper.scrollHeight);
      pageBreaksY = [];
      pageCount = Math.max(1, Math.ceil(totalH / vh));
      currentPage = clampPageIndex(Math.floor((window.scrollY || 0) / vh), pageCount);
    }

    const measureMs = Math.round((performance.now() - start) * 100) / 100;
    sendToKotlin('layout', {
      mode: currentMode,
      layoutVersion,
      pageCount,
      currentPage,
      viewportWidth: vw,
      viewportHeight: vh,
      scrollWidth: document.documentElement.scrollWidth,
      scrollHeight: document.documentElement.scrollHeight,
      pageBreaksY,
      measureMs,
    });
    reportCurrentLocation();
  }

  function buildElementPath(node: Node | null): string {
    const parts: string[] = [];
    let cur: Node | null = node;
    const wrapper = ensureContentWrapper();
    while (cur && cur !== wrapper && cur !== document.body && cur !== document.documentElement) {
      if (cur.nodeType === Node.ELEMENT_NODE && cur.parentNode) {
        const el = cur as Element;
        const siblings = Array.from(el.parentNode!.children);
        const idx = siblings.indexOf(el);
        parts.unshift(`${el.tagName.toLowerCase()}[${Math.max(0, idx)}]`);
      }
      cur = cur.parentNode;
    }
    return parts.join('/') || 'root';
  }

  function findVisibleAnchor(): DurableAnchor {
    const wrapper = ensureContentWrapper();
    const vh = window.innerHeight || 640;
    const vw = window.innerWidth || 360;
    const targetX = Math.min(vw - 24, 48);
    const targetY = Math.min(vh - 24, 48);

    let text = '';
    let elementPath = 'root';
    let elementId: string | undefined;

    const hit = document.elementFromPoint(targetX, targetY);
    if (hit && wrapper.contains(hit)) {
      elementPath = buildElementPath(hit);
      if (hit.id) elementId = hit.id;
      text = (hit.textContent || '').trim();
    } else {
      const firstP = wrapper.querySelector('p, h1, h2, h3, li');
      if (firstP) {
        elementPath = buildElementPath(firstP);
        if ((firstP as HTMLElement).id) elementId = (firstP as HTMLElement).id;
        text = (firstP.textContent || '').trim();
      }
    }

    const normalized = text.replace(/\s+/g, ' ').trim();
    const quoteExact = normalized.slice(0, 64);
    const quoteSuffix = normalized.slice(64, 96);
    const progress = pageCount <= 1 ? 0 : Math.min(1, Math.max(0, currentPage / (pageCount - 1)));

    return {
      elementPath,
      elementId,
      textOffset: 0,
      quotePrefix: '',
      quoteExact,
      quoteSuffix,
      chapterProgress: progress,
    };
  }

  function reportCurrentLocation() {
    currentAnchorTarget = findVisibleAnchor();
    sendToKotlin('location', {
      anchor: currentAnchorTarget,
      progressInChapter: currentAnchorTarget.chapterProgress,
      pageHint: {
        index: currentPage,
        pageCount,
        layoutVersion,
        viewportWidth: window.innerWidth,
        viewportHeight: window.innerHeight,
      },
    });
  }

  function goToPage(index: number) {
    const vw = Math.max(1, window.innerWidth || 360);
    currentPage = clampPageIndex(index, pageCount);
    if (currentMode === 'PROTO_A_JS_SCROLL' || currentMode === 'PROTO_A_NATIVE_SCROLL') {
      window.scrollTo({ left: currentPage * vw, top: 0, behavior: 'auto' });
    } else if (currentMode === 'PROTO_B_CONTROLLED_LAYOUT') {
      const wrapper = ensureContentWrapper();
      const offsetY = pageBreaksY[currentPage] ?? 0;
      wrapper.style.transform = `translate3d(0, -${offsetY}px, 0)`;
    }
    reportCurrentLocation();
  }

  function resolveElementByPath(path: string): Element | null {
    if (!path || path === 'root') return null;
    let cur: Element = ensureContentWrapper();
    const segments = path.split('/').filter(Boolean);
    for (const seg of segments) {
      const match = seg.match(/^([a-z0-9_-]+)\[(\d+)\]$/i);
      if (!match) return null;
      const idx = Number.parseInt(match[2], 10);
      const child = cur.children[idx];
      if (!child) return null;
      cur = child;
    }
    return cur;
  }

  function goToAnchor(anchor: Partial<DurableAnchor> & { fragment?: string }) {
    const targetEl =
      (anchor.fragment ? document.getElementById(anchor.fragment) : null) ||
      (anchor.elementId ? document.getElementById(anchor.elementId) : null) ||
      (anchor.elementPath ? resolveElementByPath(anchor.elementPath) : null);

    if (!targetEl) {
      if (typeof anchor.chapterProgress === 'number' && pageCount > 1) {
        goToPage(Math.round(anchor.chapterProgress * (pageCount - 1)));
      }
      return;
    }

    const vw = Math.max(1, window.innerWidth || 360);
    if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
      const rect = targetEl.getBoundingClientRect();
      const absLeft = rect.left + (window.scrollX || 0);
      const targetPage = clampPageIndex(Math.floor(absLeft / vw), pageCount);
      goToPage(targetPage);
    } else if (currentMode === 'PROTO_B_CONTROLLED_LAYOUT') {
      const wrapper = ensureContentWrapper();
      wrapper.style.transform = '';
      const wrapperRect = wrapper.getBoundingClientRect();
      const relTop = targetEl.getBoundingClientRect().top - wrapperRect.top;
      let chosen = 0;
      for (let i = 0; i < pageBreaksY.length; i++) {
        if (pageBreaksY[i] <= relTop + 12) chosen = i;
        else break;
      }
      goToPage(chosen);
    } else {
      targetEl.scrollIntoView({ behavior: 'auto', block: 'start' });
    }
  }

  // Handle commands from Kotlin WebMessageListener
  window.addEventListener('message', (event: MessageEvent) => {
    try {
      const data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
      if (!data || typeof data !== 'object') return;
      if (isStaleSession(sessionId, data.sessionId)) return;

      switch (data.type) {
        case 'applyStyle':
          applyStyleVariables(data.payload || {});
          measureAndReportLayout(data.payload?.targetPage);
          break;
        case 'measure':
          measureAndReportLayout(data.payload?.targetPage);
          break;
        case 'goToPage':
          goToPage(Number(data.payload?.index ?? 0));
          break;
        case 'goToAnchor':
          goToAnchor(data.payload || {});
          break;
        default:
          break;
      }
    } catch {
      sendToKotlin('error', { code: 'BRIDGE_PARSE_ERROR' });
    }
  });

  // Selection reporting (debounced, never per-touch-move)
  let selectionTimer: number | null = null;
  document.addEventListener('selectionchange', () => {
    if (selectionTimer !== null) window.clearTimeout(selectionTimer);
    selectionTimer = window.setTimeout(() => {
      const sel = window.getSelection();
      const text = sel ? sel.toString().trim() : '';
      if (!text || !sel || sel.rangeCount === 0) {
        sendToKotlin('selection', { active: false, text: '' });
        return;
      }
      const rect = sel.getRangeAt(0).getBoundingClientRect();
      sendToKotlin('selection', {
        active: true,
        text: text.slice(0, 1200),
        rect: { left: rect.left, top: rect.top, right: rect.right, bottom: rect.bottom },
      });
    }, 90);
  });

  // Ensure layout settles after fonts load or DOM finishes
  function notifyReady() {
    ensureContentWrapper();
    sendToKotlin('ready', { schema: SCHEMA_VERSION });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', notifyReady, { once: true });
  } else {
    notifyReady();
  }
})();
