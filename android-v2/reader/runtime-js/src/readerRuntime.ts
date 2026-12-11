import {
  clampPageIndex,
  computeColumnLayoutSpec,
  computeColumnPageCount,
  computeControlledPageBreaks,
  DurableAnchor,
  isStaleSession,
  PaginationMode,
} from './paginationMath';

interface StylePayload {
  styleVersion: number;
  mode: PaginationMode;
  isEpubDefault: boolean;
  usePublisherStyles: boolean;
  fontFamilyCss: string;
  fontSizePx: number;
  fontScale: number;
  fontWeight: number;
  fontItalic: boolean;
  fontUnderline: boolean;
  textShadow: boolean;
  lineHeight: number;
  paragraphSpacingEm: number;
  letterSpacingEm: number;
  marginHorizontalPx: number;
  marginVerticalPx: number;
  marginLeftPx: number;
  marginRightPx: number;
  marginTopPx: number;
  marginBottomPx: number;
  textAlign: string;
  backgroundColor: string;
  textColor: string;
  linkColor: string;
  overridePublisherColors: boolean;
  hyphenation: boolean;
  indentFirstLine: boolean;
  trimBlankLines: boolean;
  twoColumnOnWide: boolean;
}

interface BridgeTarget {
  postMessage: (msg: string) => void;
  addEventListener?: (type: string, listener: (ev: MessageEvent) => void) => void;
  onmessage?: ((ev: MessageEvent) => void) | null;
}

declare global {
  interface Window {
    BookFlowBridge?: BridgeTarget;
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
  let appliedStyleEpoch = 0;
  let currentPage = 0;
  let pageCount = 1;
  let pageBreaksY: number[] = [0];
  let styleEl: HTMLStyleElement | null = null;
  let pageFrame: HTMLElement | null = null;
  let contentWrapper: HTMLElement | null = null;
  let currentAnchorTarget: DurableAnchor | null = null;
  let sharedMeasureRange: Range | null = null;
  let lastReportedSignature = '';
  let lastMarginV = 20;
  let lastStylePayload: Partial<StylePayload> | null = null;

  function getExactViewport(): { vw: number; vh: number } {
    const vv = window.visualViewport;
    const unzoomed = Boolean(vv && Math.abs((vv.scale || 1) - 1) < 0.01 && vv.width > 1 && vv.height > 1);
    const vw = (unzoomed ? vv!.width : 0) || window.innerWidth || document.documentElement.clientWidth || 360;
    const vh = (unzoomed ? vv!.height : 0) || window.innerHeight || document.documentElement.clientHeight || 640;
    return { vw: Math.max(1, vw), vh: Math.max(1, vh) };
  }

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
    if (contentWrapper && document.body.contains(contentWrapper)) {
      pageFrame = document.getElementById('bf-page-frame');
      return contentWrapper;
    }
    const existing = document.getElementById('bf-reader-content');
    if (existing) {
      contentWrapper = existing;
      pageFrame = document.getElementById('bf-page-frame');
      return existing;
    }
    const frame = document.createElement('div');
    frame.id = 'bf-page-frame';
    const wrapper = document.createElement('div');
    wrapper.id = 'bf-reader-content';
    while (document.body.firstChild) {
      wrapper.appendChild(document.body.firstChild);
    }
    frame.appendChild(wrapper);
    document.body.appendChild(frame);
    pageFrame = frame;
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

  let lastMarginT = 20;
  let lastMarginB = 20;

  function applyStyleVariables(style: Partial<StylePayload>) {
    lastStylePayload = { ...style };
    appliedStyleEpoch += 1;
    if (style.mode) {
      currentMode = style.mode;
    }
    const root = document.documentElement;
    const wrapper = ensureContentWrapper();
    const s = ensureStyleElement();

    const { vw, vh } = getExactViewport();
    const marginH = Math.max(8, Number(style.marginHorizontalPx ?? 20));
    const marginV = Math.max(8, Number(style.marginVerticalPx ?? 20));
    const marginL = Math.max(4, Number(style.marginLeftPx ?? marginH));
    const marginR = Math.max(4, Number(style.marginRightPx ?? marginH));
    const marginT = Math.max(4, Number(style.marginTopPx ?? marginV));
    const marginB = Math.max(4, Number(style.marginBottomPx ?? marginV));
    lastMarginV = Math.round((marginT + marginB) / 2);
    lastMarginT = marginT;
    lastMarginB = marginB;

    const baseFontPx = Math.max(10, Number(style.fontSizePx ?? 18));
    const fontScale = Math.max(0.7, Math.min(2.0, Number(style.fontScale ?? 1.0)));
    const effectiveFontPx = Math.round(baseFontPx * fontScale * 10) / 10;
    const fontWeight = Math.max(300, Math.min(800, Number(style.fontWeight ?? 400)));
    const fontItalic = Boolean(style.fontItalic ?? false);
    const fontUnderline = Boolean(style.fontUnderline ?? false);
    const textShadow = Boolean(style.textShadow ?? false);
    const lineHeight = Math.max(1.0, Math.min(3.0, Number(style.lineHeight ?? 1.55)));
    const paraSpace = Math.max(0, Math.min(3.0, Number(style.paragraphSpacingEm ?? 0.65)));
    const letterSpacingEm = Math.max(-0.05, Math.min(0.5, Number(style.letterSpacingEm ?? 0)));
    const rawAlign = style.textAlign || 'left';
    const hasAlignOverride = rawAlign !== 'epub-default';
    const isEpubDefaultFont = Boolean(style.isEpubDefault) && Boolean(style.usePublisherStyles ?? true);
    const fontFamilyCss = style.fontFamilyCss || 'Literata, Georgia, serif';
    const bg = style.backgroundColor || '#F7F3EA';
    const fg = style.textColor || '#231F1A';
    const linkColor = style.linkColor || '#1D4ED8';
    const overrideColors = Boolean(style.overridePublisherColors ?? true);
    const hyphenation = Boolean(style.hyphenation ?? true);
    const indentFirstLine = Boolean(style.indentFirstLine ?? false);
    const trimBlankLines = Boolean(style.trimBlankLines ?? false);
    const twoColumnOnWide = Boolean(style.twoColumnOnWide ?? false);

    const colSpec = computeColumnLayoutSpec({
      viewportWidthPx: vw,
      marginLeftPx: marginL,
      marginRightPx: marginR,
      twoColumnOnWide,
    });

    root.style.setProperty('--bf-bg', bg);
    root.style.setProperty('--bf-fg', fg);
    root.style.setProperty('--bf-link', linkColor);
    root.style.setProperty('--bf-font-family', fontFamilyCss);
    root.style.setProperty('--bf-font-size', `${effectiveFontPx}px`);
    root.style.setProperty('--bf-font-weight', String(fontWeight));
    root.style.setProperty('--bf-line-height', String(lineHeight));
    root.style.setProperty('--bf-para-gap', `${paraSpace}em`);
    root.style.setProperty('--bf-letter-spacing', `${letterSpacingEm}em`);
    root.style.setProperty('--bf-margin-h', `${marginH}px`);
    root.style.setProperty('--bf-margin-v', `${marginV}px`);
    root.style.setProperty('--bf-text-align', hasAlignOverride ? rawAlign : 'start');

    const isColumnPaged =
      currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL';
    const isControlled = currentMode === 'PROTO_B_CONTROLLED_LAYOUT';

    // Reset transforms & frame height cleanly before applying mode CSS
    wrapper.style.transform = '';
    if (pageFrame) {
      pageFrame.style.height = '';
    }
    lastReportedSignature = '';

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
        width: ${Math.round(vw)}px !important;
        height: ${Math.round(vh)}px !important;
        overflow-y: hidden !important;
        overflow-x: auto !important;
        scrollbar-width: none;
      }
      body {
        margin: 0 !important;
        padding: 0 !important;
        width: auto !important;
        height: ${Math.round(vh)}px !important;
        overflow: visible !important;
      }
      html::-webkit-scrollbar, body::-webkit-scrollbar { display: none; }
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        height: ${Math.round(vh)}px !important;
        padding: ${marginT}px ${marginR}px ${marginB}px ${marginL}px !important;
        column-width: ${colSpec.columnWidthPx}px !important;
        column-gap: ${colSpec.columnGapPx}px !important;
        column-fill: auto !important;
        width: auto !important;
        margin: 0 !important;
      }`
      : isControlled
        ? `
      html, body {
        margin: 0 !important;
        padding: 0 !important;
        width: ${Math.round(vw)}px !important;
        height: ${Math.round(vh)}px !important;
        overflow: hidden !important;
      }
      #bf-page-frame {
        position: fixed !important;
        top: ${marginT}px !important;
        left: 0 !important;
        right: 0 !important;
        height: ${Math.max(120, Math.floor(vh) - marginT - marginB)}px;
        overflow: hidden !important;
      }
      #bf-reader-content {
        display: flow-root !important;
        box-sizing: border-box !important;
        width: 100% !important;
        padding: 0 ${marginR}px 0 ${marginL}px !important;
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
      #bf-page-frame { display: contents !important; }
      #bf-reader-content {
        box-sizing: border-box !important;
        width: 100% !important;
        padding: ${marginT}px ${marginR}px ${marginB}px ${marginL}px !important;
      }`;

    const maxMediaH = Math.max(160, Math.floor(vh) - marginT - marginB - 24);
    const maxMediaW = isColumnPaged ? `${colSpec.contentMaxWidthPx}px` : '100%';
    const fontFamilyRule = isEpubDefaultFont ? '' : 'font-family: var(--bf-font-family);';
    const alignRule = hasAlignOverride ? 'text-align: var(--bf-text-align);' : '';
    const italicRule = fontItalic ? 'font-style: italic;' : '';
    const underlineRule = fontUnderline ? 'text-decoration: underline;' : '';
    const shadowRule = textShadow ? 'text-shadow: 0 1px 2px rgba(0, 0, 0, 0.35);' : '';
    const indentRule = indentFirstLine ? '#bf-reader-content p { text-indent: 1.6em; }' : '';
    const trimRule = trimBlankLines
      ? '#bf-reader-content p:empty, #bf-reader-content p:has(> br:only-child) { display: none; }'
      : '';

    s.textContent = `
      *, *::before, *::after { box-sizing: border-box; }
      html, body {
        background-color: var(--bf-bg) !important;
        color: var(--bf-fg);
        ${fontFamilyRule}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        -webkit-text-size-adjust: 100%;
        ${hyphenation ? 'hyphens: auto; -webkit-hyphens: auto;' : 'hyphens: none; -webkit-hyphens: none;'}
      }
      ${layoutModeCss}
      #bf-reader-content p, #bf-reader-content li, #bf-reader-content blockquote {
        ${fontFamilyRule}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        ${alignRule}
        ${italicRule}
        ${underlineRule}
        ${shadowRule}
        margin-bottom: var(--bf-para-gap);
      }
      ${indentRule}
      ${trimRule}
      #bf-reader-content figure {
        max-width: ${maxMediaW} !important;
        margin: 12px 0 !important;
        break-inside: avoid;
      }
      #bf-reader-content img, #bf-reader-content svg {
        max-width: 100% !important;
        max-height: ${maxMediaH}px !important;
        height: auto !important;
        object-fit: contain;
        break-inside: avoid;
      }
      #bf-reader-content pre, #bf-reader-content code {
        font-family: 'JetBrains Mono', monospace;
        max-width: ${maxMediaW} !important;
        white-space: pre-wrap !important;
        overflow-wrap: anywhere !important;
        word-break: break-word !important;
      }
      #bf-reader-content table {
        max-width: ${maxMediaW} !important;
        border-collapse: collapse;
        overflow-x: auto;
      }
      ${colorRule}
    `;

    // Clear explicit horizontal scroll if switching out of column mode
    if (!isColumnPaged) {
      window.scrollTo(0, 0);
    }

    scheduleFontReadyRemeasure(appliedStyleEpoch);
  }

  function scheduleFontReadyRemeasure(epoch: number) {
    const fonts = (document as unknown as { fonts?: { status?: string; ready?: Promise<unknown> } }).fonts;
    if (!fonts || !fonts.ready || fonts.status === 'loaded') return;
    fonts.ready.then(() => {
      if (epoch !== appliedStyleEpoch) return;
      measureAndReportLayout(currentPage, true);
    }).catch(() => {});
  }

  const ATOMIC_BLOCK_TAGS = new Set(['img', 'svg', 'table', 'figure', 'pre']);
  const BLOCK_SELECTOR = 'p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, img, svg, figure';

  function collectControlledLineBoxes(wrapper: HTMLElement): Array<{ top: number; bottom: number }> {
    const boxes: Array<{ top: number; bottom: number }> = [];
    const blocks = wrapper.querySelectorAll(BLOCK_SELECTOR);
    const wrapperRect = wrapper.getBoundingClientRect();
    const range = sharedMeasureRange ?? (sharedMeasureRange = document.createRange());

    for (let bIdx = 0; bIdx < blocks.length; bIdx++) {
      const el = blocks[bIdx];
      const tag = el.tagName.toLowerCase();
      if (ATOMIC_BLOCK_TAGS.has(tag)) {
        const r = el.getBoundingClientRect();
        if (r.height > 0) {
          boxes.push({
            top: r.top - wrapperRect.top,
            bottom: r.bottom - wrapperRect.top,
          });
        }
        continue;
      }
      // Avoid double-measuring outer containers (e.g. blockquote/li) that wrap child blocks
      if ((tag === 'blockquote' || tag === 'li') && el.querySelector(BLOCK_SELECTOR)) {
        continue;
      }
      try {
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
          continue;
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
    }
    try {
      range.collapse(true);
    } catch {
      // Ignore detached range errors
    }
    return boxes;
  }

  function applyControlledPageSlice(pageIdx: number, breaks: number[], vh: number) {
    const wrapper = ensureContentWrapper();
    const usableH = Math.max(120, Math.floor(vh) - lastMarginT - lastMarginB);
    const offsetY = breaks[pageIdx] ?? 0;
    const nextBreak = pageIdx + 1 < breaks.length ? breaks[pageIdx + 1] : offsetY + usableH;
    const sliceH = Math.max(1, Math.min(usableH, nextBreak - offsetY));
    if (pageFrame) {
      pageFrame.style.setProperty('height', `${sliceH}px`, 'important');
    }
    wrapper.style.transform = `translate3d(0, -${offsetY}px, 0)`;
  }

  function measureAndReportLayout(requestedPage?: number, skipIfUnchanged = false): void {
    const start = performance.now();
    const { vw, vh } = getExactViewport();
    const wrapper = ensureContentWrapper();

    let nextPageCount = 1;
    let nextPage = 0;
    let nextBreaks: number[] = [];

    if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
      const scrollW = Math.max(vw, document.documentElement.scrollWidth, wrapper.scrollWidth);
      nextPageCount = computeColumnPageCount(scrollW, vw);
      nextBreaks = [];
      nextPage = clampPageIndex(requestedPage ?? currentPage, nextPageCount);
      if (currentMode === 'PROTO_A_JS_SCROLL') {
        window.scrollTo({ left: nextPage * vw, top: 0, behavior: 'auto' });
      }
    } else if (currentMode === 'PROTO_B_CONTROLLED_LAYOUT') {
      const usableH = Math.max(120, Math.floor(vh) - lastMarginT - lastMarginB);
      wrapper.style.transform = '';
      const totalH = Math.max(usableH, wrapper.scrollHeight);
      const lineBoxes = collectControlledLineBoxes(wrapper);
      nextBreaks = computeControlledPageBreaks(lineBoxes, usableH, totalH);
      nextPageCount = Math.max(1, nextBreaks.length);
      nextPage = clampPageIndex(requestedPage ?? currentPage, nextPageCount);
      applyControlledPageSlice(nextPage, nextBreaks, vh);
    } else {
      const totalH = Math.max(vh, document.documentElement.scrollHeight, wrapper.scrollHeight);
      nextBreaks = [];
      nextPageCount = Math.max(1, Math.ceil(totalH / vh));
      nextPage = clampPageIndex(Math.floor((window.scrollY || 0) / vh), nextPageCount);
    }

    const sig = `${currentMode}:${nextPageCount}:${Math.round(vw)}x${Math.round(vh)}:${nextBreaks.length}:${nextBreaks[nextBreaks.length - 1] ?? 0}`;
    if (skipIfUnchanged && sig === lastReportedSignature) {
      return;
    }
    lastReportedSignature = sig;
    layoutVersion += 1;
    pageCount = nextPageCount;
    currentPage = nextPage;
    pageBreaksY = nextBreaks;

    const measureMs = Math.round((performance.now() - start) * 100) / 100;
    sendToKotlin('layout', {
      mode: currentMode,
      layoutVersion,
      pageCount,
      currentPage,
      viewportWidth: Math.round(vw),
      viewportHeight: Math.round(vh),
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
        const children = el.parentNode!.children;
        let idx = 0;
        for (let i = 0; i < children.length; i++) {
          if (children[i] === el) {
            idx = i;
            break;
          }
        }
        parts.unshift(`${el.tagName.toLowerCase()}[${idx}]`);
      }
      cur = cur.parentNode;
    }
    return parts.join('/') || 'root';
  }

  function findVisibleAnchor(): DurableAnchor {
    const wrapper = ensureContentWrapper();
    const { vw, vh } = getExactViewport();
    const targetX = Math.min(vw - 24, 48);
    const targetY = Math.min(vh - 24, lastMarginV + 28);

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
    const { vw, vh } = getExactViewport();
    sendToKotlin('location', {
      anchor: currentAnchorTarget,
      progressInChapter: currentAnchorTarget.chapterProgress,
      pageHint: {
        index: currentPage,
        pageCount,
        layoutVersion,
        viewportWidth: Math.round(vw),
        viewportHeight: Math.round(vh),
      },
    });
  }

  function goToPage(index: number) {
    const { vw, vh } = getExactViewport();
    currentPage = clampPageIndex(index, pageCount);
    if (currentMode === 'PROTO_A_JS_SCROLL' || currentMode === 'PROTO_A_NATIVE_SCROLL') {
      window.scrollTo({ left: currentPage * vw, top: 0, behavior: 'auto' });
    } else if (currentMode === 'PROTO_B_CONTROLLED_LAYOUT') {
      applyControlledPageSlice(currentPage, pageBreaksY, vh);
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

    const { vw } = getExactViewport();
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

  function handleIncomingCommand(event: MessageEvent) {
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
  }

  // Listen on BOTH window (evaluateJavascript fallback) and BookFlowBridge (WebMessageListener JavaScriptReplyProxy)
  window.addEventListener('message', handleIncomingCommand);
  if (window.BookFlowBridge) {
    if (typeof window.BookFlowBridge.addEventListener === 'function') {
      window.BookFlowBridge.addEventListener('message', handleIncomingCommand);
    } else {
      window.BookFlowBridge.onmessage = handleIncomingCommand;
    }
  }

  // Debounced scroll location sync (keeps native scroll / vertical scroll page counters & anchor fresh)
  let scrollSyncTimer: number | null = null;
  window.addEventListener(
    'scroll',
    () => {
      if (scrollSyncTimer !== null) window.clearTimeout(scrollSyncTimer);
      scrollSyncTimer = window.setTimeout(() => {
        scrollSyncTimer = null;
        const { vw, vh } = getExactViewport();
        if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
          const next = clampPageIndex(Math.round((window.scrollX || 0) / vw), pageCount);
          if (next !== currentPage) {
            currentPage = next;
            reportCurrentLocation();
          }
        } else if (currentMode === 'VERTICAL_SCROLL') {
          const next = clampPageIndex(Math.floor((window.scrollY || 0) / vh), pageCount);
          if (next !== currentPage) {
            currentPage = next;
            reportCurrentLocation();
          }
        }
      }, 150);
    },
    { passive: true }
  );

  // Debounced viewport resize handler (rotation / split-screen / inset toggles)
  let resizeTimer: number | null = null;
  window.addEventListener(
    'resize',
    () => {
      if (resizeTimer !== null) window.clearTimeout(resizeTimer);
      resizeTimer = window.setTimeout(() => {
        resizeTimer = null;
        if (lastStylePayload) {
          applyStyleVariables(lastStylePayload);
        }
        measureAndReportLayout(currentPage, true);
      }, 80);
    },
    { passive: true }
  );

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
