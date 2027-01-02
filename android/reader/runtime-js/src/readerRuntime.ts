import {
  buildRootHtmlLayoutCss,
  buildTextOnlyCondenseCss,
  clampPageIndex,
  computeAnchoredVerticalScrollY,
  computeColumnEndSpacerLeftPx,
  computeColumnLayoutSpec,
  computeColumnPageCount,
  computeCondenseLayoutSpec,
  computeRestoredVerticalScrollY,
  DurableAnchor,
  isStaleSession,
  normalizeSelectionRect,
  PaginationMode,
  resolveAsyncRemeasureParams,
} from './paginationMath';
import type { ImageRenderMode } from './imageTransform';
import type { BfImagesApi } from './runtimeImages';
import type { BfExtrasApi, ParaOrigRecord, TtsHighlightPayload, TtsHighlightState } from './runtimeExtras';
import {
  buildChapterEnterAnimationName,
  buildFontSmoothingCssRules,
  buildHangingPunctuationCssRules,
  buildHyphenationCssRules,
  buildOverrideParagraphSpacingCss,
  buildProseFontOverrideCss,
  buildTextShadowCssRules,
  buildUnifiedInitialProseFontCss,
  classifyParagraphIndent,
  computeDominantEpubTypography,
  computeEffectiveFontSizePx,
  computeFontScaleRatio,
  computeScaledFontSizePx,
  detectBundledStaticWeights,
  detectShadowInCssText,
  EpubCssSampleInput,
  extractSameChapterFragment,
  findNonInlineAncestor,
  isLikelyFootnoteBacklink,
  isLikelyFootnoteReference,
  isSemanticNoteref,
  LEAF_PROSE_DIV_SELECTOR,
  SAFE_COVER_NOT_SELECTOR,
  shouldApplyHangingQuote,
  shouldTagAlignBody,
  shouldUnifyAsProseBlock,
  shouldUnwrapLeakedFormattingRun,
  snapStaticFontWeight,
} from './textReplace';

interface StylePayload {
  styleVersion: number;
  mode: PaginationMode;
  animationSpeedMs: number;
  isEpubDefault: boolean;
  usePublisherStyles: boolean;
  preservePublisherTypography?: boolean;
  systemFontScale?: number;
  fontFamilyCss: string;
  customFontsCss?: string;
  fontRoleOverridesJson?: string;
  fontSizePx: number;
  fontScale: number;
  fontWeight: number;
  fontItalic: boolean;
  fontUnderline: boolean;
  textShadow: boolean;
  fontSmoothing?: boolean;
  fontLigatures?: boolean;
  lineHeight: number;
  paragraphSpacingEm: number;
  letterSpacingEm: number;
  wordSpacingEm?: number;
  condensePercent?: number;
  panelScalePercent?: number;
  hangingPunctuation?: boolean;
  dropCapMode?: string;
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
  isDarkTheme: boolean;
  overridePublisherColors: boolean;
  hyphenation: boolean;
  indentFirstLine?: boolean;
  indentFirstLineEm?: number;
  trimBlankLines: boolean;
  twoColumnOnWide: boolean;
  bionicReading: boolean;
  highlightFirstWord: boolean;
  invertImageInDarkMode: boolean;
  transparentImageBackground: boolean;
  imageRenderMode?: ImageRenderMode;
  imageWhiteDimPercent?: number;
  hasBackgroundTexture?: boolean;
  annotationsJson?: string;
  glossaryJson?: string;
  paragraphEditsJson?: string;
  targetPage?: number;
  scrollToEnd?: boolean;
}

interface AnnotationEntry {
  id: string;
  chapterIndex?: number;
  quoteExact: string;
  quotePrefix?: string;
  colorHex: string;
  style: string; // 'fill' | 'underline' | 'strike' | 'wavy'
  note?: string;
}

interface GlossaryEntry {
  id: string;
  originalTerm: string;
  replacementTerm: string;
  caseSensitive?: boolean;
  enabled?: boolean;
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

  let currentMode: PaginationMode = 'VERTICAL_SCROLL';
  let layoutVersion = 0;
  let appliedStyleEpoch = 0;
  let currentPage = 0;
  let pageCount = 1;
  let styleEl: HTMLStyleElement | null = null;
  let customFontStyleEl: HTMLStyleElement | null = null;
  let pageFrame: HTMLElement | null = null;
  let contentWrapper: HTMLElement | null = null;
  let endSpacerEl: HTMLElement | null = null;
  let currentAnchorTarget: DurableAnchor | null = null;
  let lastPreservedAnchorEl: Element | null = null;
  let lastPreservedAnchorTopPx: number | null = null;
  let verticalAnchorEl: Element | null = null;
  let verticalAnchorTopPx: number | null = null;
  let lastVerticalProgrammaticY: number | null = null;
  let lastReportedSignature = '';
  let lastMarginV = 24;
  let lastMarginL = 24;
  let lastMarginT = 24;
  let lastMarginB = 24;
  let lastCondenseTagKey = '';
  let lastPanelScaleKey = '';
  let lastStylePayload: Partial<StylePayload> | null = null;
  let pendingScrollToEnd = false;
  let userMovedSinceLoad = false;
  let lastCustomFontsCss = '';
  let lastUsePublisherStyles: boolean | null = null;
  let cachedZoomScale: number | null = null;
  let lastSysFontScale: number | null = null;
  let lastSanitizeKey = '';
  const NOTE_CONTAINER_SELECTOR =
    'aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [epub\\:type~="footnotes"], [epub\\:type~="rearnotes"], [role="doc-endnotes"], [role="doc-footnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], section.notes, div.notes';
  let lastGlossaryJson = '[]';
  let lastParagraphEditsJson = '[]';
  let lastAnnotationsJson = '[]';
  let lastReadingTransformKey = 'false:false';
  let lastImageTransformKey = 'false:false:false';
  let hasAppliedImageTransforms = false;
  let chapterHasProse = true;
  let chapterBaselineBaseFontPx = 18;
  let baselineCapturedForUsePub: boolean | null = null;
  let lastPreservePubTypography: boolean | null = null;
  const paraOrigHtmlMap = new WeakMap<HTMLElement, ParaOrigRecord>();
  const ttsState: TtsHighlightState = { activeParaEl: null, activeAncEls: [] };
  const scriptNonce =
    (document.currentScript as HTMLScriptElement | null)?.nonce ||
    (document.querySelector('script[src="/_app/runtime/reader_runtime.js"]') as HTMLScriptElement | null)?.nonce ||
    document.querySelector('meta[http-equiv="Content-Security-Policy"]')?.getAttribute('content')?.match(/'nonce-([^']+)'/)?.[1] ||
    '';
  const win = window as unknown as { __bfImages?: BfImagesApi; __bfExtras?: BfExtrasApi };
  const chunkLoading = new Map<string, Array<() => void>>();

  function loadRuntimeChunk<T>(src: string, getApi: () => T | undefined, onReady: (api: T) => void) {
    const existing = getApi();
    if (existing) {
      onReady(existing);
      return;
    }
    const queue = chunkLoading.get(src);
    if (queue) {
      queue.push(() => {
        const api = getApi();
        if (api) onReady(api);
      });
      return;
    }
    const nextQueue: Array<() => void> = [
      () => {
        const api = getApi();
        if (api) onReady(api);
      },
    ];
    chunkLoading.set(src, nextQueue);
    const el = document.createElement('script');
    el.src = src;
    el.defer = true;
    if (scriptNonce) {
      el.nonce = scriptNonce;
      el.setAttribute('nonce', scriptNonce);
    }
    const flush = () => {
      const pending = chunkLoading.get(src) || [];
      chunkLoading.delete(src);
      for (const cb of pending) cb();
    };
    el.onload = flush;
    el.onerror = flush;
    (document.head || document.documentElement).appendChild(el);
  }

  function resolveImageModeInline(
    explicit: ImageRenderMode | undefined,
    transparentBg: boolean,
    invertDark: boolean,
    isDark: boolean
  ): ImageRenderMode {
    if (
      explicit === 'original' ||
      explicit === 'dim_white' ||
      explicit === 'knockout_edges' ||
      explicit === 'mono_ink'
    ) {
      return explicit;
    }
    if (transparentBg) return 'knockout_edges';
    if (isDark && invertDark) return 'mono_ink';
    return 'original';
  }
  interface BaselineFontRecord {
    el: HTMLElement;
    tagName: string;
    origCssPx: number;
    origInlineFontSize: string;
    origInlinePriority: string;
    isUnifiedProse: boolean;
    minPx: number;
  }
  let baselineFontRecords: BaselineFontRecord[] = [];
  type SavedProp = [string, string];
  const savedInlineTypography = new WeakMap<HTMLElement, Record<string, SavedProp>>();
  const savedInlineColors = new WeakMap<HTMLElement, Record<string, SavedProp>>();
  const publisherStyleBackup: Array<{ el: HTMLElement; text: string }> = [];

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

  function snapshotPublisherStyles() {
    if (publisherStyleBackup.length > 0) return;
    const els = document.querySelectorAll('style:not(#bf-bundled-fonts):not(#bf-pre-reset):not(#bf-runtime-style):not(#bf-custom-fonts), link[rel="stylesheet"]');
    els.forEach((node) => {
      const el = node as HTMLElement;
      if (el.tagName.toLowerCase() === 'style' && !el.closest('svg')) {
        publisherStyleBackup.push({ el, text: el.textContent || '' });
      }
    });
  }

  function measureCssZoomScale(): number {
    try {
      const host = document.body || document.documentElement;
      if (!host) return 1.0;
      const probe = document.createElement('span');
      probe.setAttribute(
        'style',
        'font-size:100px !important;position:fixed;visibility:hidden;pointer-events:none;left:-9999px;top:-9999px;line-height:1;'
      );
      probe.textContent = 'M';
      host.appendChild(probe);
      const measured = Number.parseFloat(window.getComputedStyle(probe).fontSize || '100');
      host.removeChild(probe);
      const ratio = Number.isFinite(measured) && measured > 0 ? measured / 100 : 1.0;
      return Math.max(0.5, Math.min(2.0, ratio));
    } catch {
      return 1.0;
    }
  }

  const FONT_BASELINE_SELECTOR =
    'h1, h2, h3, h4, h5, h6, p, div, li, dd, dt, td, th, blockquote, aside, figcaption, pre, code, label, caption, summary, legend, cite, abbr, small, sub, sup, span, em, strong, i, b, u, s, a, font';
  const BLOCK_FONT_TAGS = new Set([
    'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'p', 'div', 'li', 'dd', 'dt', 'td', 'th',
    'blockquote', 'aside', 'figcaption', 'pre', 'label', 'caption', 'summary', 'legend',
  ]);
  const INLINE_PRESERVED_SEMANTIC_REGEX =
    /(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|dropcap|smallcaps)/i;

  function collectSemanticHints(el: HTMLElement, wrapper: HTMLElement): string {
    const parts: string[] = [];
    let cur: HTMLElement | null = el;
    let depth = 0;
    while (cur && cur !== wrapper && depth < 3) {
      if (typeof cur.className === 'string' && cur.className) parts.push(cur.className);
      if (cur.id) parts.push(cur.id);
      const role = cur.getAttribute('role');
      if (role) parts.push(role);
      const epubType = cur.getAttribute('epub:type');
      if (epubType) parts.push(epubType);
      cur = cur.parentElement;
      depth += 1;
    }
    return parts.join(' ');
  }

  function restoreBaselineFontSizes() {
    for (const rec of baselineFontRecords) {
      if (!rec.el.isConnected) continue;
      if (rec.origInlineFontSize) {
        rec.el.style.setProperty('font-size', rec.origInlineFontSize, rec.origInlinePriority || '');
      } else {
        rec.el.style.removeProperty('font-size');
      }
      rec.el.removeAttribute('data-bf-fs-shifted');
    }
  }

  function captureOriginalElementFontSizes(
    wrapper: HTMLElement,
    zoomScale: number,
    baselineBasePx: number,
    usePublisherStyles: boolean
  ) {
    const safeZoom = Math.max(0.5, Math.min(2.0, Number.isFinite(zoomScale) ? zoomScale : 1.0));
    const records: BaselineFontRecord[] = [];
    const capturedOrigMap = new WeakMap<HTMLElement, number>();
    const els = wrapper.querySelectorAll(FONT_BASELINE_SELECTOR);
    const bodyAlign = document.body ? (window.getComputedStyle(document.body).textAlign || '') : '';

    for (let i = 0; i < els.length; i++) {
      const hEl = els[i] as HTMLElement;
      if (
        hEl.hasAttribute('data-bf-glossary') ||
        hEl.hasAttribute('data-bf-ann') ||
        hEl.hasAttribute('data-bf-bionic') ||
        hEl.hasAttribute('data-bf-firstword')
      ) {
        continue;
      }
      if (hEl.closest('.bf-cover-page, .bf-cover, [class^="cover"], [class*=" cover"], [id^="cover"], svg, script, style')) {
        continue;
      }

      const tag = hEl.tagName.toLowerCase();
      const cs = window.getComputedStyle(hEl);
      const measuredPx = Number.parseFloat(cs.fontSize || '');
      if (!Number.isFinite(measuredPx) || measuredPx < 1) continue;
      const origCssPx = Math.round((measuredPx / safeZoom) * 100) / 100;
      const origInlineFontSize = hEl.style.getPropertyValue('font-size');
      const origInlinePriority = hEl.style.getPropertyPriority('font-size');
      const hasExplicitInlineFontSize = Boolean(origInlineFontSize);

      if (BLOCK_FONT_TAGS.has(tag)) {
        const isLeafBlock = !hEl.querySelector('p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table, figure, img');
        if (
          !hEl.closest('h1,h2,h3,h4,h5,h6,pre,code,.mono,.bx-terminal,.pl-mono,.chatlog,.sys,.card,.box,.callout,.poetry,.verse,.poem,.epigraph,aside,figcaption') &&
          (tag === 'p' || tag === 'li' || tag === 'dd' || tag === 'blockquote' || (tag === 'div' && isLeafBlock))
        ) {
          if (shouldTagAlignBody(cs.textAlign, bodyAlign, false)) {
            hEl.setAttribute('data-bf-align-body', '1');
          } else {
            hEl.removeAttribute('data-bf-align-body');
          }
        } else {
          hEl.removeAttribute('data-bf-align-body');
        }
        const textLength = (hEl.textContent || '').replace(/\s+/g, ' ').trim().length;
        const semanticHints = collectSemanticHints(hEl, wrapper);
        const isUnifiedProse = shouldUnifyAsProseBlock(
          {
            tagName: tag,
            origCssPx,
            textLength,
            hasExplicitInlineFontSize,
            semanticHints,
            isLeafBlock,
          },
          baselineBasePx
        );
        const minPx = !isUnifiedProse && origCssPx < baselineBasePx ? 8 : 9;
        capturedOrigMap.set(hEl, origCssPx);
        records.push({
          el: hEl,
          tagName: tag,
          origCssPx,
          origInlineFontSize,
          origInlinePriority,
          isUnifiedProse,
          minPx,
        });
      } else {
        // Only capture inline elements that intentionally differ from their captured ancestor
        let parentOrigPx = baselineBasePx;
        let cur: HTMLElement | null = hEl.parentElement;
        while (cur && cur !== wrapper) {
          const found = capturedOrigMap.get(cur);
          if (found !== undefined) {
            parentOrigPx = found;
            break;
          }
          cur = cur.parentElement;
        }
        const ownHints = `${typeof hEl.className === 'string' ? hEl.className : ''} ${hEl.id || ''} ${hEl.getAttribute('role') || ''} ${hEl.getAttribute('epub:type') || ''}`;
        const hasSemanticOffset = INLINE_PRESERVED_SEMANTIC_REGEX.test(ownHints);
        const isSpecialInline = tag === 'small' || tag === 'sub' || tag === 'sup';
        if (
          !isSpecialInline &&
          !hasExplicitInlineFontSize &&
          !hasSemanticOffset &&
          Math.abs(origCssPx - parentOrigPx) < 0.75
        ) {
          continue;
        }
        const minPx = origCssPx < baselineBasePx || isSpecialInline ? 8 : 9;
        capturedOrigMap.set(hEl, origCssPx);
        records.push({
          el: hEl,
          tagName: tag,
          origCssPx,
          origInlineFontSize,
          origInlinePriority,
          isUnifiedProse: false,
          minPx,
        });
      }
    }

    baselineFontRecords = records;
    baselineCapturedForUsePub = usePublisherStyles;
  }

  function applyElementFontDelta(
    targetEffectiveFontPx: number,
    sysFontScale: number,
    zoomScale: number,
    preservePubTypography: boolean
  ) {
    const ratio = computeFontScaleRatio(
      targetEffectiveFontPx,
      chapterBaselineBaseFontPx,
      sysFontScale,
      zoomScale
    );
    const keepExactPublisher = preservePubTypography && Math.abs(ratio - 1) < 0.01;

    for (const rec of baselineFontRecords) {
      if (!rec.el.isConnected) continue;
      if (keepExactPublisher) {
        if (rec.isUnifiedProse && Math.abs(rec.origCssPx - chapterBaselineBaseFontPx) >= 0.4) {
          const unifiedPx = computeScaledFontSizePx(
            chapterBaselineBaseFontPx,
            1,
            sysFontScale,
            zoomScale,
            rec.minPx,
            96
          );
          rec.el.style.setProperty('font-size', `${unifiedPx}px`, 'important');
          rec.el.setAttribute('data-bf-fs-shifted', '1');
        } else if (
          !rec.isUnifiedProse &&
          chapterHasProse &&
          (rec.tagName === 'p' || rec.tagName === 'li' || rec.tagName === 'dd' || rec.tagName === 'dt' || rec.tagName === 'td' || rec.tagName === 'blockquote' || rec.tagName === 'div') &&
          Math.abs(rec.origCssPx - chapterBaselineBaseFontPx) >= 0.5
        ) {
          const preservedPx = computeScaledFontSizePx(rec.origCssPx, 1, sysFontScale, zoomScale, rec.minPx, 96);
          rec.el.style.setProperty('font-size', `${preservedPx}px`, 'important');
          rec.el.setAttribute('data-bf-fs-shifted', '1');
        } else if (rec.el.hasAttribute('data-bf-fs-shifted')) {
          if (rec.origInlineFontSize) {
            rec.el.style.setProperty('font-size', rec.origInlineFontSize, rec.origInlinePriority || '');
          } else {
            rec.el.style.removeProperty('font-size');
          }
          rec.el.removeAttribute('data-bf-fs-shifted');
        }
        continue;
      }

      const srcPx = rec.isUnifiedProse ? chapterBaselineBaseFontPx : rec.origCssPx;
      const shiftedPx = computeScaledFontSizePx(srcPx, ratio, sysFontScale, zoomScale, rec.minPx, 96);
      rec.el.style.setProperty('font-size', `${shiftedPx}px`, 'important');
      rec.el.setAttribute('data-bf-fs-shifted', '1');
    }
  }

  function inspectEpubCssDefaults(emitToKotlin = true, usePublisherStyles = true) {
    const wrapper = ensureContentWrapper();
    snapshotPublisherStyles();
    const zoomScale = measureCssZoomScale();

    let hasCssShadow = publisherStyleBackup.some((item) => detectShadowInCssText(item.text));
    if (!hasCssShadow) {
      const shadowCandidates = wrapper.querySelectorAll('p, h1, h2, h3, h4, h5, h6, span, div, blockquote, li');
      const limit = Math.min(40, shadowCandidates.length);
      for (let i = 0; i < limit; i++) {
        const sh = window.getComputedStyle(shadowCandidates[i]).textShadow;
        if (sh && sh !== 'none') {
          hasCssShadow = true;
          break;
        }
      }
    }

    const sampledEls: Element[] = [];
    const primaryCandidates = wrapper.querySelectorAll('p, li, blockquote, dd');
    const pStride = Math.max(1, Math.floor(primaryCandidates.length / 48));
    for (let i = 0; i < primaryCandidates.length && sampledEls.length < 48; i += pStride) {
      const el = primaryCandidates[i];
      if ((el.textContent || '').replace(/\s+/g, ' ').trim().length >= 16) sampledEls.push(el);
    }

    if (sampledEls.length < 24) {
      const divCandidates = wrapper.querySelectorAll(`div${SAFE_COVER_NOT_SELECTOR}`);
      const dStride = Math.max(1, Math.floor(divCandidates.length / 48));
      for (let i = 0; i < divCandidates.length && sampledEls.length < 48; i += dStride) {
        const el = divCandidates[i];
        if (el.querySelector('p, div, h1, h2, h3, h4, h5, h6, ul, ol, blockquote, table')) continue;
        if ((el.textContent || '').replace(/\s+/g, ' ').trim().length >= 16) sampledEls.push(el);
      }
    }

    const samples: EpubCssSampleInput[] = sampledEls.map((el) => {
      const cs = window.getComputedStyle(el);
      const chars = (el.textContent || '').replace(/\s+/g, ' ').trim().length;
      const fontSizePx = Number.parseFloat(cs.fontSize || '18') || 18;
      const fontWeight = Number.parseInt(cs.fontWeight || '400', 10) || 400;
      const isItalic = cs.fontStyle === 'italic' || cs.fontStyle === 'oblique';
      const textDec = (cs.textDecorationLine || cs.textDecoration || '').toLowerCase();
      const isUnderline = textDec.includes('underline');
      const lhParsed = Number.parseFloat(cs.lineHeight || '');
      const lineHeightPx = Number.isFinite(lhParsed) && lhParsed > 0 ? lhParsed : null;
      const marginBottomPx = Number.parseFloat(cs.marginBottom || '0') || 0;
      const lsParsed = Number.parseFloat(cs.letterSpacing || '0');
      const letterSpacingPx = Number.isFinite(lsParsed) ? lsParsed : 0;
      const hyp = (cs.hyphens || (cs as unknown as { webkitHyphens?: string }).webkitHyphens || '').toLowerCase();
      return {
        chars,
        fontSizePx,
        fontWeight,
        isItalic,
        isUnderline,
        lineHeightPx,
        marginBottomPx,
        letterSpacingPx,
        textAlign: cs.textAlign || 'start',
        hyphenAuto: hyp === 'auto',
      };
    });

    const inspected = computeDominantEpubTypography(samples, zoomScale, hasCssShadow);
    chapterHasProse = inspected.hasProse;
    chapterBaselineBaseFontPx = inspected.fontSizePx;
    captureOriginalElementFontSizes(wrapper, zoomScale, chapterBaselineBaseFontPx, usePublisherStyles);

    if (emitToKotlin) {
      sendToKotlin('epubCss', {
        hasProse: inspected.hasProse,
        fontSizePx: inspected.fontSizePx,
        fontWeight: inspected.fontWeight,
        fontItalic: inspected.fontItalic,
        fontUnderline: inspected.fontUnderline,
        textShadow: inspected.textShadow,
        lineHeight: inspected.lineHeight,
        paragraphSpacingEm: inspected.paragraphSpacingEm,
        letterSpacingEm: inspected.letterSpacingEm,
        textAlign: inspected.textAlign,
        hyphenation: inspected.hyphenation,
        zoomScale,
      });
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
      existing.classList.add('bookflow-reader-prose');
      pageFrame = document.getElementById('bf-page-frame');
      return existing;
    }
    const frame = document.createElement('div');
    frame.id = 'bf-page-frame';
    const wrapper = document.createElement('div');
    wrapper.id = 'bf-reader-content';
    wrapper.className = 'bookflow-reader-prose';
    while (document.body.firstChild) {
      wrapper.appendChild(document.body.firstChild);
    }
    frame.appendChild(wrapper);
    document.body.appendChild(frame);
    pageFrame = frame;
    contentWrapper = wrapper;
    wrapper.querySelectorAll('table').forEach((tbl) => {
      if (tbl.parentElement?.classList.contains('bf-table-scroll')) return;
      const sc = document.createElement('div');
      sc.className = 'bf-table-scroll';
      tbl.parentNode?.insertBefore(sc, tbl);
      sc.appendChild(tbl);
    });
    const imgs = wrapper.querySelectorAll('img');
    const isSingleImgCover =
      imgs.length === 1 &&
      wrapper.querySelectorAll('p').length === 0 &&
      (wrapper.textContent || '').trim().length < 40 &&
      !!wrapper.querySelector('#cover,[id*="cover" i],[class*="cover" i],[epub\\:type~="cover" i],img[alt*="cover" i],img[src*="cover" i]');
    const isBodyCover =
      (document.body.getAttribute('epub:type') || '').includes('cover') ||
      (wrapper.querySelectorAll('svg').length === 1 && wrapper.querySelectorAll('p').length === 0 && (wrapper.textContent || '').trim().length < 80) ||
      isSingleImgCover;
    if (isBodyCover) wrapper.classList.add('bf-is-cover');
    sanitizeLeakedFormattingWrappers(wrapper);
    snapshotPublisherStyles();
    return wrapper;
  }

  function sanitizeLeakedFormattingWrappers(wrapper: HTMLElement) {
    const blocks = wrapper.querySelectorAll('p, li, dd, dt, blockquote');
    type Candidate = { el: HTMLElement; tag: string; len: number };
    const candidates: Candidate[] = [];
    for (let i = 0; i < blocks.length; i++) {
      const block = blocks[i] as HTMLElement;
      if (block.closest('aside, footer, [epub\\:type~="footnote"], [epub\\:type~="endnote"], [class*="footnote"], [class*="endnote"], [id*="footnote"], [id*="endnote"], [class*="copyright"], [class*="colophon"], [class*="dedication"], [class*="afterword"], [class*="legal"], [class*="notice"]')) {
        continue;
      }
      const blockTextLen = (block.textContent || '').replace(/\s+/g, ' ').trim().length;
      if (blockTextLen < 12) continue;
      if (block.children.length !== 1) continue;
      const onlyChild = block.children[0] as HTMLElement;
      const childTag = onlyChild.tagName.toLowerCase();
      if (childTag !== 'small' && childTag !== 'sup' && childTag !== 'sub' && childTag !== 'font') {
        continue;
      }
      const childTextLen = (onlyChild.textContent || '').replace(/\s+/g, ' ').trim().length;
      if (childTextLen < Math.floor(blockTextLen * 0.92)) continue;
      candidates.push({ el: onlyChild, tag: childTag, len: childTextLen });
    }
    let idx = 0;
    while (idx < candidates.length) {
      const runTag = candidates[idx].tag;
      let end = idx + 1;
      let maxLen = candidates[idx].len;
      while (end < candidates.length && candidates[end].tag === runTag) {
        if (candidates[end].len > maxLen) maxLen = candidates[end].len;
        end++;
      }
      if (shouldUnwrapLeakedFormattingRun(runTag, end - idx, maxLen, false)) {
        for (let k = idx; k < end; k++) {
          const el = candidates[k].el;
          const parent = el.parentNode;
          if (!parent) continue;
          while (el.firstChild) {
            parent.insertBefore(el.firstChild, el);
          }
          parent.removeChild(el);
        }
      }
      idx = end;
    }
  }

  function ensureEndSpacer(): HTMLElement {
    if (endSpacerEl && endSpacerEl.parentNode === document.body) {
      return endSpacerEl;
    }
    const existing = document.getElementById('bf-end-spacer');
    if (existing) {
      endSpacerEl = existing;
      return existing;
    }
    const el = document.createElement('div');
    el.id = 'bf-end-spacer';
    el.setAttribute('aria-hidden', 'true');
    el.setAttribute(
      'style',
      'position:absolute;top:0;left:0;width:1px;height:1px;pointer-events:none;visibility:hidden;display:none;'
    );
    document.body.appendChild(el);
    endSpacerEl = el;
    return el;
  }

  function ensureStyleElement(): HTMLStyleElement {
    if (styleEl && styleEl.parentNode) return styleEl;
    const el = document.createElement('style');
    el.id = 'bf-runtime-style';
    (document.head || document.documentElement).appendChild(el);
    styleEl = el;
    return el;
  }

  function ensureCustomFontStyleElement(): HTMLStyleElement {
    if (customFontStyleEl && customFontStyleEl.parentNode) return customFontStyleEl;
    const el = document.createElement('style');
    el.id = 'bf-custom-fonts';
    (document.head || document.documentElement).appendChild(el);
    customFontStyleEl = el;
    return el;
  }

  function unwrapSpans(root: HTMLElement, attrName: string) {
    const spans = root.querySelectorAll(`span[${attrName}]`);
    if (spans.length === 0) return;
    spans.forEach((span) => {
      const parent = span.parentNode;
      if (!parent) return;
      if (attrName === 'data-bf-glossary') {
        const orig = span.getAttribute('data-bf-orig');
        if (orig !== null) {
          parent.replaceChild(document.createTextNode(orig), span);
          return;
        }
      }
      while (span.firstChild) {
        parent.insertBefore(span.firstChild, span);
      }
      parent.removeChild(span);
    });
    root.normalize();
  }

  function collectTextNodes(root: HTMLElement, skipSelector: string): Text[] {
    const out: Text[] = [];
    const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
    let node: Node | null = walker.nextNode();
    while (node) {
      const parentEl = node.parentElement;
      if (
        parentEl &&
        node.nodeValue &&
        node.nodeValue.trim().length > 0 &&
        !parentEl.closest(skipSelector)
      ) {
        out.push(node as Text);
      }
      node = walker.nextNode();
    }
    return out;
  }

  const PARA_BLOCK_SELECTOR = 'p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div';
  const NESTED_PARA_CHILD_SELECTOR = 'p, blockquote, li, dd, dt, h1, h2, h3, h4, h5, h6, div, ul, ol, table, figure';

  function extractParagraphText(root: Element, useGlossaryOrig: boolean): string {
    const walk = (node: Node): string => {
      if (node.nodeType === Node.TEXT_NODE) {
        return (node.nodeValue || '').replace(/\s+/g, ' ');
      }
      if (node.nodeType !== Node.ELEMENT_NODE) return '';
      const el = node as Element;
      const tag = el.tagName.toLowerCase();
      if (tag === 'script' || tag === 'style') return '';
      if (tag === 'br') return '\n';
      if (useGlossaryOrig && el.hasAttribute('data-bf-glossary')) {
        return el.getAttribute('data-bf-orig') ?? (el.textContent || '');
      }
      let buf = '';
      for (let i = 0; i < el.childNodes.length; i++) {
        buf += walk(el.childNodes[i]);
      }
      return buf;
    };
    return walk(root)
      .split('\n')
      .map((line) => line.replace(/[ \t]+/g, ' ').trim())
      .join('\n')
      .trim();
  }

  function collectLeafParagraphBlocks(wrapper: HTMLElement): HTMLElement[] {
    const out: HTMLElement[] = [];
    const candidates = wrapper.querySelectorAll(PARA_BLOCK_SELECTOR);
    for (let i = 0; i < candidates.length; i++) {
      const el = candidates[i] as HTMLElement;
      if (el === wrapper || el.closest('script, style, svg')) continue;
      if (el.querySelector(NESTED_PARA_CHILD_SELECTOR)) continue;
      out.push(el);
    }
    return out;
  }

  function findSelectionParagraphBlock(wrapper: HTMLElement, node: Node | null): HTMLElement | null {
    let cur: Node | null = node;
    while (cur && cur !== wrapper && cur !== document.body && cur !== document.documentElement) {
      if (cur.nodeType === Node.ELEMENT_NODE) {
        const el = cur as HTMLElement;
        const tag = el.tagName.toLowerCase();
        if (tag === 'p' || tag === 'blockquote' || tag === 'li' || tag === 'dd' || tag === 'dt' || /^h[1-6]$/.test(tag)) {
          if (!el.querySelector(NESTED_PARA_CHILD_SELECTOR)) {
            return el;
          }
        }
        if (tag === 'div' && !el.querySelector(NESTED_PARA_CHILD_SELECTOR)) {
          return el;
        }
      }
      cur = cur.parentNode;
    }
    return null;
  }

  const extrasDomHelpers = {
    unwrapSpans,
    collectTextNodes,
    collectLeafParagraphBlocks,
    extractParagraphText,
    buildElementPath,
  };

  function applyPublisherStyleToggle(usePublisherStyles: boolean) {
    snapshotPublisherStyles();
    for (const item of publisherStyleBackup) {
      item.el.textContent = usePublisherStyles ? item.text : '';
    }
    const links = document.querySelectorAll('link[rel="stylesheet"]');
    links.forEach((lnk) => {
      (lnk as HTMLLinkElement).disabled = !usePublisherStyles;
    });
  }

  function isDarkInlineColor(c: string): boolean {
    const s = c.trim().toLowerCase();
    if (!s) return false;
    if (s === 'black' || /^#(?:000|111|222|333|0{6}|1{6}|2{6}|3{6})$/.test(s)) return true;
    const m = s.match(/^rgba?\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)/);
    if (m) return 0.2126 * +m[1] + 0.7152 * +m[2] + 0.0722 * +m[3] < 60;
    const h = s.match(/^#([0-9a-f]{2})([0-9a-f]{2})([0-9a-f]{2})$/);
    if (h) return 0.2126 * parseInt(h[1], 16) + 0.7152 * parseInt(h[2], 16) + 0.0722 * parseInt(h[3], 16) < 60;
    return false;
  }

  function markGradientBoxes(wrapper: HTMLElement) {
    const parseRgba = (s: string): [number, number, number, number] | null => {
      const m = s.match(/rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)/);
      return m ? [+m[1], +m[2], +m[3], m[4] === undefined ? 1 : +m[4]] : null;
    };
    wrapper.querySelectorAll('div,section,article,aside,blockquote,pre,p,td,th,li,span').forEach((node) => {
      const el = node as HTMLElement;
      if (el.id === 'bf-reader-content' || el.hasAttribute('data-bf-ann') || el.hasAttribute('data-bf-tts-seg')) return;
      try {
        const cs = getComputedStyle(el);
        if (cs.position === 'fixed') el.style.setProperty('position', 'static', 'important');
        const bgImg = cs.backgroundImage || '';
        const isGrad = Boolean(bgImg && bgImg !== 'none' && /gradient\(/i.test(bgImg));
        let isSpoiler = false;
        if (!isGrad) {
          const fg = parseRgba(cs.color);
          const bg = parseRgba(cs.backgroundColor);
          if (fg && bg && bg[3] > 0.7) {
            const strokeW = parseFloat(cs.getPropertyValue('-webkit-text-stroke-width') || '0');
            if (fg[3] === 0 && strokeW === 0 && !/text/i.test(cs.getPropertyValue('background-clip'))) isSpoiler = true;
            else if (fg[3] > 0.7 && Math.abs(fg[0] - bg[0]) + Math.abs(fg[1] - bg[1]) + Math.abs(fg[2] - bg[2]) < 24) isSpoiler = true;
          }
        }
        if (isGrad || isSpoiler) el.setAttribute('data-bf-bg-box', '1');
        else el.removeAttribute('data-bf-bg-box');
      } catch {
        // ignore
      }
    });
  }

  function sanitizeInlineColorsForTheme(
    wrapper: HTMLElement,
    isDark: boolean,
    overrideColors: boolean
  ) {
    markGradientBoxes(wrapper);
    wrapper.querySelectorAll('[style]').forEach((el) => {
      const hEl = el as HTMLElement;
      if (hEl.hasAttribute('data-bf-ann') || hEl.hasAttribute('data-bf-bionic') || hEl.hasAttribute('data-bf-firstword')) {
        return;
      }
      if (!savedInlineColors.has(hEl)) {
        savedInlineColors.set(hEl, {
          color: [hEl.style.getPropertyValue('color'), hEl.style.getPropertyPriority('color')],
          'background-color': [hEl.style.getPropertyValue('background-color'), hEl.style.getPropertyPriority('background-color')],
          position: [hEl.style.getPropertyValue('position'), hEl.style.getPropertyPriority('position')],
        });
      }
      const saved = savedInlineColors.get(hEl)!;
      const restore = (p: string) => {
        const [v, pr] = saved[p];
        if (v) hEl.style.setProperty(p, v, pr);
        else hEl.style.removeProperty(p);
      };
      if (overrideColors && !hEl.closest('[data-bf-bg-box]')) {
        hEl.style.removeProperty('color');
        hEl.style.removeProperty('background-color');
      } else {
        restore('background-color');
        if (isDark && isDarkInlineColor(saved.color[0])) hEl.style.removeProperty('color');
        else restore('color');
      }
      const fs = (hEl.style.fontSize || '').trim().toLowerCase();
      if (fs === '0' || fs === '0px' || fs === '0pt' || fs === '0em') {
        hEl.style.removeProperty('font-size');
      }
      if (hEl.style.position === 'fixed') {
        hEl.style.position = 'static';
      }
    });
  }

  const TYPO_PROPS = ['line-height', 'margin', 'margin-top', 'margin-bottom', 'margin-left', 'margin-right'];
  function syncInlineTypographyOverrides(wrapper: HTMLElement, preservePubTypography: boolean) {
    wrapper.querySelectorAll(
      'p[style],div[style],li[style],dd[style],dt[style],blockquote[style],span[style],em[style],strong[style],i[style],b[style],u[style],s[style],a[style],font[style]'
    ).forEach((node) => {
      const hEl = node as HTMLElement;
      if (
        hEl.hasAttribute('data-bf-ann') ||
        hEl.hasAttribute('data-bf-bionic') ||
        hEl.hasAttribute('data-bf-firstword') ||
        hEl.closest('.bf-is-cover,.bf-cover-page,.bf-cover,[class^="cover"],[class*=" cover"],[id^="cover"],pre,code,.sys,.card,.box,.callout,.note,.mono,.bx-terminal,.pl-mono,.chatlog,aside,figcaption')
      ) {
        return;
      }
      if (!preservePubTypography) {
        if (!savedInlineTypography.has(hEl)) {
          const rec: Record<string, SavedProp> = {};
          for (const p of TYPO_PROPS) rec[p] = [hEl.style.getPropertyValue(p), hEl.style.getPropertyPriority(p)];
          savedInlineTypography.set(hEl, rec);
        }
        hEl.style.removeProperty('line-height');
        if (hEl.style.getPropertyValue('margin')) {
          const ml = hEl.style.getPropertyValue('margin-left');
          const mlp = hEl.style.getPropertyPriority('margin-left');
          const mr = hEl.style.getPropertyValue('margin-right');
          const mrp = hEl.style.getPropertyPriority('margin-right');
          hEl.style.removeProperty('margin');
          if (ml) hEl.style.setProperty('margin-left', ml, mlp);
          if (mr) hEl.style.setProperty('margin-right', mr, mrp);
        }
        hEl.style.removeProperty('margin-top');
        hEl.style.removeProperty('margin-bottom');
      } else {
        const saved = savedInlineTypography.get(hEl);
        if (saved) {
          for (const p of TYPO_PROPS) {
            const [v, pr] = saved[p];
            if (v) hEl.style.setProperty(p, v, pr);
            else hEl.style.removeProperty(p);
          }
          savedInlineTypography.delete(hEl);
        }
      }
    });
  }

  function applyStyleVariables(style: Partial<StylePayload>) {
    const savedPayload: Partial<StylePayload> = { ...style };
    delete savedPayload.targetPage;
    delete savedPayload.scrollToEnd;
    lastStylePayload = savedPayload;
    appliedStyleEpoch += 1;
    const prevMode = currentMode;
    if (style.mode) {
      currentMode = (style.mode as string) === 'PROTO_B_CONTROLLED_LAYOUT'
        ? 'PROTO_A_NATIVE_SCROLL'
        : style.mode;
    }
    const root = document.documentElement;
    const wrapper = ensureContentWrapper();
    const s = ensureStyleElement();
    const customFontsEl = ensureCustomFontStyleElement();
    const nextCustomCss = style.customFontsCss || '';
    if (nextCustomCss !== lastCustomFontsCss) {
      customFontsEl.textContent = nextCustomCss;
      lastCustomFontsCss = nextCustomCss;
    }

    const usePublisherStyles = Boolean(style.usePublisherStyles ?? true);
    if (lastUsePublisherStyles !== usePublisherStyles) {
      applyPublisherStyleToggle(usePublisherStyles);
      lastUsePublisherStyles = usePublisherStyles;
      cachedZoomScale = null;
    }
    if (baselineCapturedForUsePub !== usePublisherStyles) {
      restoreBaselineFontSizes();
      s.textContent = '';
      cachedZoomScale = null;
      inspectEpubCssDefaults(false, usePublisherStyles);
    }

    const { vw, vh } = getExactViewport();
    const marginH = Math.max(4, Number(style.marginHorizontalPx ?? 24));
    const marginV = Math.max(4, Number(style.marginVerticalPx ?? 24));
    const marginL = Math.max(4, Number(style.marginLeftPx ?? marginH));
    const marginR = Math.max(4, Number(style.marginRightPx ?? marginH));
    const marginT = Math.max(4, Number(style.marginTopPx ?? marginV));
    const marginB = Math.max(4, Number(style.marginBottomPx ?? marginV));
    lastMarginV = Math.round((marginT + marginB) / 2);
    lastMarginL = marginL;
    lastMarginT = marginT;
    lastMarginB = marginB;

    const baseFontPx = Math.max(10, Math.min(36, Number(style.fontSizePx ?? 18)));
    const fontScale = Math.max(0.7, Math.min(2.0, Number(style.fontScale ?? 1.0)));
    const sysFontScale = Math.max(0.75, Math.min(1.35, Number(style.systemFontScale ?? 1.0)));
    if (lastSysFontScale !== sysFontScale) {
      cachedZoomScale = null;
      lastSysFontScale = sysFontScale;
    }
    const zoomScale = cachedZoomScale ?? (cachedZoomScale = measureCssZoomScale());
    const effectiveFontPx = computeEffectiveFontSizePx(baseFontPx, fontScale, sysFontScale, zoomScale);
    const fontFamilyCss = style.fontFamilyCss || "'Literata', 'Noto Serif', Georgia, serif";
    const isEpubDefaultFont = Boolean(style.isEpubDefault);
    const fontItalic = Boolean(style.fontItalic ?? false);
    const rawWeight = Math.max(300, Math.min(800, Number(style.fontWeight ?? 400)));
    const staticWeights = isEpubDefaultFont ? null : detectBundledStaticWeights(fontFamilyCss);
    const fontWeight = snapStaticFontWeight(rawWeight, staticWeights, fontItalic, fontFamilyCss);
    const fontUnderline = Boolean(style.fontUnderline ?? false);
    const textShadow = Boolean(style.textShadow ?? false);
    const fontSmoothing = Boolean(style.fontSmoothing ?? true);
    const fontLigatures = Boolean(style.fontLigatures ?? true);
    const lineHeight = Math.max(1.0, Math.min(3.0, Number(style.lineHeight ?? 1.7)));
    const paraSpace = Math.max(0, Math.min(3.0, Number(style.paragraphSpacingEm ?? 1.15)));
    const letterSpacingEm = Math.max(-0.05, Math.min(0.5, Number(style.letterSpacingEm ?? 0)));
    const wordSpacingEm = Math.max(-0.05, Math.min(0.6, Number(style.wordSpacingEm ?? 0)));
    const condensePercent = Number(style.condensePercent ?? 100);
    const rawPs = Number(style.panelScalePercent ?? 100);
    const panelScalePercent = Number.isFinite(rawPs) ? Math.max(60, Math.min(140, Math.round(rawPs / 5) * 5)) : 100;
    const hangingPunctuation = Boolean(style.hangingPunctuation ?? false);
    const rawDropCapMode = String(style.dropCapMode || 'original').trim().toLowerCase();
    const dropCapNeedsExtras = rawDropCapMode === 'clamp' || rawDropCapMode === 'off';
    const fontRolesJson = style.fontRoleOverridesJson || '[]';
    const fontRolesNeedExtras = fontRolesJson !== '[]' && fontRolesJson.length > 2;
    const rawAlign = style.textAlign || 'epub-default';
    const hasAlignOverride = rawAlign !== 'epub-default';
    const preservePubTypography = Boolean(
      style.preservePublisherTypography ?? (isEpubDefaultFont && usePublisherStyles)
    );
    const bg = style.backgroundColor || '#F7F3EA';
    const fg = style.textColor || '#231F1A';
    const linkColor = style.linkColor || '#1D4ED8';
    const isDarkTheme = Boolean(style.isDarkTheme ?? false);
    const overrideColors = Boolean(style.overridePublisherColors ?? true);
    const hyphenation = Boolean(style.hyphenation ?? false);
    const indentFirstLineEm = (() => {
      if (typeof style.indentFirstLineEm === 'number' && Number.isFinite(style.indentFirstLineEm)) {
        return Math.max(0, Math.min(3, style.indentFirstLineEm));
      }
      return style.indentFirstLine ? 1.5 : 0;
    })();
    const trimBlankLines = Boolean(style.trimBlankLines ?? false);
    const twoColumnOnWide = Boolean(style.twoColumnOnWide ?? true);
    const invertImages = Boolean(style.invertImageInDarkMode ?? false);
    const transparentImgBg = Boolean(style.transparentImageBackground ?? false);
    const imageWhiteDimPercent = Math.max(0, Math.min(60, Math.round(Number(style.imageWhiteDimPercent ?? 35))));
    const imageRenderMode = resolveImageModeInline(
      style.imageRenderMode,
      transparentImgBg,
      invertImages,
      isDarkTheme
    );
    const hasTexture = Boolean(style.hasBackgroundTexture ?? false);

    const isColumnPaged =
      currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL';
    const colSpec = computeColumnLayoutSpec({
      viewportWidthPx: vw,
      marginLeftPx: marginL,
      marginRightPx: marginR,
      twoColumnOnWide,
      allowTwoColumn: isColumnPaged,
    });
    lastMarginL = colSpec.effectiveMarginLeftPx;

    root.style.setProperty('--bf-bg', bg);
    root.style.setProperty('--bf-fg', fg);
    root.style.setProperty('--bf-link', linkColor);
    root.style.setProperty('--bf-font-family', fontFamilyCss);
    root.style.setProperty('--bf-font-size', `${effectiveFontPx}px`);
    root.style.setProperty('--bf-font-weight', String(fontWeight));
    root.style.setProperty('--bf-line-height', String(lineHeight));
    root.style.setProperty('--bf-para-gap', `${paraSpace}em`);
    root.style.setProperty('--bf-letter-spacing', `${letterSpacingEm}em`);
    root.style.setProperty('--bf-word-spacing', `${wordSpacingEm}em`);
    root.style.setProperty('--bf-margin-h', `${marginH}px`);
    root.style.setProperty('--bf-margin-v', `${marginV}px`);
    root.style.setProperty('--bf-text-align', hasAlignOverride ? rawAlign : 'start');

    const condenseSpec = computeCondenseLayoutSpec({
      condensePercent,
      viewportWidthPx: vw,
      marginLeftPx: colSpec.effectiveMarginLeftPx,
      marginRightPx: colSpec.effectiveMarginRightPx,
      columnWidthPx: colSpec.columnWidthPx,
      columnGapPx: colSpec.columnGapPx,
      isColumnPaged,
    });
    const condenseTextCss = buildTextOnlyCondenseCss(condenseSpec);
    const condenseTagKey = condenseSpec.active
      ? `${usePublisherStyles}:${preservePubTypography}:${effectiveFontPx}:${vw}:${marginL}:${marginR}:${lineHeight}:${letterSpacingEm}:${wordSpacingEm}:${isColumnPaged}:${panelScalePercent}`
      : '';

    // Reset transforms & frame height cleanly before applying mode CSS
    wrapper.style.transform = '';
    if (pageFrame) {
      pageFrame.style.height = '';
    }
    lastReportedSignature = '';

    const colorRule = overrideColors
      ? `body,#bf-reader-content,#bf-reader-content :is(p,div,span:not([data-bf-ann]):not([data-bf-firstword]):not([data-bf-tts-seg]),li,dd,dt,blockquote,td,th,h1,h2,h3,h4,h5,h6):not([data-bf-bg-box]):not([data-bf-bg-box] *){color:var(--bf-fg)!important;background-color:transparent!important}#bf-reader-content a:not([data-bf-bg-box] *){color:var(--bf-link)!important}`
      : '';

    const layoutModeCss = isColumnPaged
      ? `${buildRootHtmlLayoutCss(true, vw, vh)}body{margin:0!important;padding:0!important;border:0!important;position:relative!important;transform:none!important;max-width:none!important;min-width:0!important;width:auto!important;height:${vh}px!important;overflow:visible!important}html::-webkit-scrollbar,body::-webkit-scrollbar{display:none}#bf-page-frame{display:contents!important}#bf-reader-content{box-sizing:border-box!important;height:${vh}px!important;padding:${marginT}px ${colSpec.effectiveMarginRightPx}px ${marginB}px ${colSpec.effectiveMarginLeftPx}px!important;column-width:${colSpec.columnWidthPx}px!important;column-gap:${colSpec.columnGapPx}px!important;column-fill:auto!important;width:auto!important;max-width:none!important;min-width:0!important;margin:0!important}`
      : `${buildRootHtmlLayoutCss(false, vw, vh)}body{margin:0!important;padding:0!important;border:0!important;position:relative!important;transform:none!important;max-width:none!important;min-width:0!important;width:100%!important;min-height:100%!important;height:auto!important;overflow:visible!important}html::-webkit-scrollbar,body::-webkit-scrollbar{display:none}#bf-page-frame{display:contents!important}#bf-reader-content{box-sizing:border-box!important;display:flow-root!important;width:100%!important;min-height:${vh}px;max-width:none!important;min-width:0!important;margin:0!important;padding:${marginT}px ${colSpec.effectiveMarginRightPx}px ${marginB}px ${colSpec.effectiveMarginLeftPx}px!important;overflow-x:hidden}`;

    const maxMediaH = Math.max(64, Math.floor(vh) - marginT - marginB - 16);
    const maxMediaW = isColumnPaged ? `${colSpec.columnWidthPx}px` : '100%';
    const rootBgRule = hasTexture
      ? 'background-color: transparent !important;'
      : 'background-color: var(--bf-bg) !important;';
    const fontFamilyRule = isEpubDefaultFont ? '' : 'font-family: var(--bf-font-family) !important;';
    const proseFontOverrideCss = buildProseFontOverrideCss(isEpubDefaultFont);
    const fontRoleOverrideCss = '';
    const alignOverrideCss = hasAlignOverride
      ? '#bf-reader-content [data-bf-align-body="1"] { text-align: var(--bf-text-align) !important; }'
      : '';
    const hyphenationCss = buildHyphenationCssRules(hyphenation);
    const italicBlockRule = fontItalic ? 'font-style: italic !important;' : '';
    const italicInlineRule = fontItalic ? 'font-style: italic !important;' : '';
    const underlineRule = fontUnderline ? 'text-decoration: underline !important;' : 'text-decoration: none;';
    const shadowCssBlock = buildTextShadowCssRules(textShadow, isDarkTheme);
    const smoothingDecls = buildFontSmoothingCssRules(fontSmoothing, fontLigatures);
    const supportsNativeHanging =
      typeof CSS !== 'undefined' &&
      typeof CSS.supports === 'function' &&
      CSS.supports('hanging-punctuation', 'first');
    const hangingCss = buildHangingPunctuationCssRules(
      hangingPunctuation,
      supportsNativeHanging,
      indentFirstLineEm > 0.001
    );
    const dropCapCss = '';
    let extrasStyleEl = document.getElementById('bf-extras-style') as HTMLStyleElement | null;
    if (!dropCapNeedsExtras && !fontRolesNeedExtras) {
      if (extrasStyleEl) extrasStyleEl.textContent = '';
      wrapper.querySelectorAll('[data-bf-dropcap]').forEach((el) => el.removeAttribute('data-bf-dropcap'));
      wrapper.querySelectorAll('[data-bf-dc-span]').forEach((el) => el.removeAttribute('data-bf-dc-span'));
    } else {
      const epochForCssExtras = appliedStyleEpoch;
      const applyCssExtras = (api: BfExtrasApi) => {
        if (epochForCssExtras !== appliedStyleEpoch) return;
        const dcCss = dropCapNeedsExtras ? api.applyDropCapOverrides(wrapper, rawDropCapMode) : '';
        const roleCss = fontRolesNeedExtras ? api.buildFontRoleOverrideCss(fontRolesJson, isEpubDefaultFont) : '';
        if (!dropCapNeedsExtras) {
          wrapper.querySelectorAll('[data-bf-dropcap]').forEach((el) => el.removeAttribute('data-bf-dropcap'));
          wrapper.querySelectorAll('[data-bf-dc-span]').forEach((el) => el.removeAttribute('data-bf-dc-span'));
        }
        const combined = `${dcCss}\n${roleCss}`.trim();
        if (!extrasStyleEl) {
          extrasStyleEl = document.createElement('style');
          extrasStyleEl.id = 'bf-extras-style';
          (document.head || document.documentElement).appendChild(extrasStyleEl);
        }
        extrasStyleEl.textContent = combined;
      };
      if (win.__bfExtras) {
        applyCssExtras(win.__bfExtras);
      } else {
        loadRuntimeChunk('/_app/runtime/reader_extras.js', () => win.__bfExtras, (api) => {
          applyCssExtras(api);
          if (epochForCssExtras !== appliedStyleEpoch) return;
          const remeasure = resolveAsyncRemeasureParams({
            mode: currentMode,
            currentPage,
            pendingScrollToEnd,
            userMovedSinceLoad,
          });
          measureAndReportLayout(
            remeasure.requestedPage,
            false,
            remeasure.scrollToEnd,
            null,
            remeasure.preserveVerticalAnchor
          );
        });
      }
    }
    if (hangingPunctuation && !supportsNativeHanging && indentFirstLineEm <= 0.001) {
      wrapper.querySelectorAll('p, blockquote').forEach((el) => {
        const excluded = Boolean(el.closest('.sys,.card,.box,.callout,.poetry,.verse,.poem,.epigraph,aside,figcaption,pre,code,.mono,.chatlog'));
        const ta = !excluded ? (() => { try { return getComputedStyle(el).textAlign; } catch { return ''; } })() : '';
        if (!excluded && ta !== 'center' && ta !== 'right' && ta !== 'end' && shouldApplyHangingQuote(el.textContent || '')) {
          el.setAttribute('data-bf-hang-quote', '1');
        } else {
          el.removeAttribute('data-bf-hang-quote');
        }
      });
    } else {
      wrapper.querySelectorAll('[data-bf-hang-quote]').forEach((el) => {
        el.removeAttribute('data-bf-hang-quote');
      });
    }
    wrapper.querySelectorAll('[data-bf-i]').forEach((el) => el.removeAttribute('data-bf-i'));
    if (indentFirstLineEm > 0) {
      const exclAnc = NOTE_CONTAINER_SELECTOR + ',h1,h2,h3,h4,h5,h6,header,nav,figcaption,blockquote,li,dt,dd,td,th,pre,code';
      wrapper.querySelectorAll('p').forEach((pEl) => {
        if (pEl.querySelector('img,svg,picture,canvas,video')) {
          pEl.setAttribute('data-bf-i', '0');
          return;
        }
        if (
          rawDropCapMode !== 'off' &&
          (pEl.hasAttribute('data-bf-dropcap') ||
            /drop[-_]?cap|first[-_]?letter|initial[-_]?cap|lettrine/i.test(String(pEl.className || '')))
        ) {
          pEl.setAttribute('data-bf-i', '0');
          return;
        }
        const h = `${pEl.className || ''} ${pEl.id || ''} ${pEl.getAttribute('role') || ''} ${pEl.getAttribute('epub:type') || ''}`;
        let a = pEl.getAttribute('align') || '';
        if (!a) try { a = getComputedStyle(pEl).textAlign || ''; } catch { a = ''; }
        const c = classifyParagraphIndent(pEl.textContent || '', h, a, !!pEl.closest(exclAnc));
        if (c !== 'skip') pEl.setAttribute('data-bf-i', c === 'indent' ? '1' : '0');
      });
    }
    const indentRule = indentFirstLineEm > 0
      ? `#bf-reader-content p[data-bf-i="1"]{text-indent:${Number(indentFirstLineEm.toFixed(2))}em!important}#bf-reader-content p[data-bf-i="0"]{text-indent:0!important}`
      : '';
    const trimRule = trimBlankLines
      ? '#bf-reader-content :is(p:empty,p:has(>br:only-child))+:is(p:empty,p:has(>br:only-child)){display:none!important}'
      : '';
    const zoomFallbackRule = Math.abs(sysFontScale - zoomScale) > 0.03
      ? `font-size: ${(sysFontScale / zoomScale * 100).toFixed(2)}%;`
      : '';

    const unifiedInitialProseCss = buildUnifiedInitialProseFontCss(chapterHasProse);
    const overrideSpacingCss = buildOverrideParagraphSpacingCss(
      fontFamilyRule,
      italicInlineRule,
      fontUnderline
    );

    const weightOverrideCss = fontWeight !== 400
      ? `#bf-reader-content :is(p,li,dd,td,blockquote),${LEAF_PROSE_DIV_SELECTOR}{font-weight:var(--bf-font-weight)!important}`
      : '';
    const typographyCssBlock = preservePubTypography
      ? `
      html {
        ${zoomFallbackRule}
      }
      html, body {
        ${rootBgRule}
        color: var(--bf-fg);
        ${smoothingDecls}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${layoutModeCss}
      #bf-reader-content {
        ${smoothingDecls}
      }
      ${unifiedInitialProseCss}
      ${proseFontOverrideCss}
      ${weightOverrideCss}
      ${alignOverrideCss}
      ${hyphenationCss}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        text-wrap: balance;
      }
      ${shadowCssBlock}
      ${fontRoleOverrideCss}
      `
      : `
      html, body {
        ${rootBgRule}
        color: var(--bf-fg);
        ${fontFamilyRule}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        word-spacing: var(--bf-word-spacing);
        ${smoothingDecls}
        -webkit-text-size-adjust: 100% !important;
        text-size-adjust: 100% !important;
      }
      ${layoutModeCss}
      #bf-reader-content {
        ${fontFamilyRule}
        font-size: var(--bf-font-size);
        font-weight: var(--bf-font-weight);
        line-height: var(--bf-line-height);
        letter-spacing: var(--bf-letter-spacing);
        word-spacing: var(--bf-word-spacing);
        ${smoothingDecls}
        ${underlineRule}
      }
      #bf-reader-content p,
      ${LEAF_PROSE_DIV_SELECTOR},
      #bf-reader-content li,
      #bf-reader-content dd,
      #bf-reader-content td {
        ${fontFamilyRule}
        font-weight: var(--bf-font-weight) !important;
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        word-spacing: var(--bf-word-spacing) !important;
        ${smoothingDecls}
        ${italicBlockRule}
        ${underlineRule}
      }
      #bf-reader-content dt, #bf-reader-content th, #bf-reader-content blockquote {
        ${fontFamilyRule}
        line-height: var(--bf-line-height) !important;
        letter-spacing: var(--bf-letter-spacing) !important;
        word-spacing: var(--bf-word-spacing) !important;
        ${smoothingDecls}
        ${italicBlockRule}
        ${underlineRule}
      }
      ${overrideSpacingCss}
      ${proseFontOverrideCss}
      ${alignOverrideCss}
      ${hyphenationCss}
      #bf-reader-content h1, #bf-reader-content h2, #bf-reader-content h3,
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 {
        ${!usePublisherStyles ? fontFamilyRule : ''}
        ${italicInlineRule}
        text-wrap: balance;
        break-after: avoid;
      }
      #bf-reader-content p, #bf-reader-content li, #bf-reader-content blockquote {
        orphans: 2;
        widows: 2;
      }
      ${!usePublisherStyles ? `
      #bf-reader-content h1 { line-height: 1.24; font-weight: 700; margin: 0.55em 0 0.35em; }
      #bf-reader-content h2 { line-height: 1.28; font-weight: 700; margin: 0.5em 0 0.32em; }
      #bf-reader-content h3 { line-height: 1.32; font-weight: 600; margin: 0.42em 0 0.28em; }
      #bf-reader-content h4, #bf-reader-content h5, #bf-reader-content h6 { line-height: 1.36; font-weight: 600; margin: 0.32em 0 0.22em; }
      ` : ''}
      #bf-reader-content small, #bf-reader-content sub, #bf-reader-content sup {
        line-height: 1;
      }
      ${shadowCssBlock}
      ${fontRoleOverrideCss}
      `;

    const blParts = 'a[epub\\:type~="backlink"],a[role="doc-backlink"],a[href*="#fnref"],a[href*="#fn_ref"],a[href*="#fn-ref"],a[href*="#ftnref"],a[href*="#note_ref"],a[href*="#note-ref"],a[href*="#noteref"],a[href*="#back"],a[class*="backlink"],a[class*="footnote-back"]';
    const backlinkSel = `#bf-reader-content :is(${blParts})`;
    const ttsBaseBg = isDarkTheme ? 'rgba(180,104,12,.30)' : 'rgba(245,158,11,.20)';
    const ttsLitBg = isDarkTheme ? 'rgba(217,132,14,.74)' : 'rgba(245,158,11,.54)';
    const ttsLitFg = isDarkTheme ? '#fff' : '#1c1917';
    const ttsDimOp = isDarkTheme ? '.42' : '.46';
    const ttsCss = `#bf-reader-content.bf-tts-active :is(p,h1,h2,h3,h4,h5,h6,li,blockquote,dd,dt,figcaption,td,th):not(.bf-tts-para):not(.bf-tts-anc){opacity:${ttsDimOp};transition:opacity .18s ease}.bf-tts-para{opacity:1!important}[data-bf-tts-seg]{padding:1px 0;border-radius:3px;-webkit-box-decoration-break:clone;box-decoration-break:clone}[data-bf-tts-seg="r"]{background:${ttsBaseBg}}[data-bf-tts-seg="l"]{background:${ttsLitBg};color:${ttsLitFg}}`;
    const dimFrame = hasTexture && isDarkTheme ? ';border-radius:6px' : '';
    const dimBright = Math.max(0.62, Math.min(1, 1 - (imageWhiteDimPercent / 100) * 0.42)).toFixed(3);
    const R = '#bf-reader-content';
    const maxTableImgWNum = isColumnPaged ? colSpec.columnWidthPx : Math.max(120, Math.floor(vw - colSpec.effectiveMarginLeftPx - colSpec.effectiveMarginRightPx));
    const maxTableImgW = `${maxTableImgWNum}px`;
    const tableImgCapCss = `:where(${R}:not(.bf-is-cover)) :is(td,th,[style*="table-cell"]) img{max-width:${maxTableImgW}}`;
    const mediaHardCapCss = `${R}:not(.bf-is-cover) :is(img,svg){max-width:${maxTableImgW}!important;max-height:${maxMediaH}px!important}`;
    const mediaSizeCss = usePublisherStyles
      ? `:where(${R}:not(.bf-is-cover)) :is(img,svg){max-width:100%;max-height:${maxMediaH}px;height:auto;object-fit:contain;break-inside:avoid}${tableImgCapCss}${mediaHardCapCss}`
      : `${R}:not(.bf-is-cover) img,${R}:not(.bf-is-cover) svg{max-width:100%!important;max-height:${maxMediaH}px!important;height:auto!important;object-fit:contain;break-inside:avoid}`;

    // Inspect true publisher styles BEFORE bf-runtime-style colorRule hides spoilers/gradients
    const sanitizeKey = `${isDarkTheme}:${overrideColors}`;
    if (sanitizeKey !== lastSanitizeKey) {
      if (s.sheet) s.sheet.disabled = true;
      sanitizeInlineColorsForTheme(wrapper, isDarkTheme, overrideColors);
      if (s.sheet) s.sheet.disabled = false;
      lastSanitizeKey = sanitizeKey;
    }

    const marginContainCss = `${R}:not(.bf-is-cover) :is(div,blockquote,hr,section,article,aside,figure,pre):not([data-bf-tc]){max-width:-webkit-fill-available!important}${R} :is(p,li,dd,dt,blockquote,td,th,h1,h2,h3,h4,h5,h6){overflow-wrap:break-word}`;
    const baseStyleCss = `*,*::before,*::after{box-sizing:border-box}${typographyCssBlock}${indentRule}${trimRule}${hangingCss}${dropCapCss}${backlinkSel}{position:relative}${backlinkSel}::after{content:"";position:absolute;inset:-10px -12px}${R}.bf-is-cover{padding:0!important;column-width:auto!important;column-count:1!important}${R}.bf-is-cover svg{width:100%;height:${vh}px;display:block}${R}.bf-is-cover img{max-width:100%;max-height:${vh}px;width:auto;height:auto;object-fit:contain;display:block;margin:0 auto}${marginContainCss}${R} figure{margin:12px 0;break-inside:avoid}${R} .sys,${R} .card{break-inside:avoid}${mediaSizeCss}${R} img[data-bf-invert="true"]{filter:invert(0.88) hue-rotate(180deg)}${R} img[data-bf-processed="transparent"]{background:transparent!important;border-radius:0!important}${R} img[data-bf-img="dim"]{filter:brightness(${dimBright})${dimFrame}}${R} img[data-bf-img="mono-dark"]{mix-blend-mode:screen;filter:invert(1) hue-rotate(180deg) contrast(1.08) brightness(0.90)}${R} img[data-bf-img="mono-light"]{mix-blend-mode:multiply}${R} pre{font-family:'JetBrains Mono',monospace!important;${!usePublisherStyles ? 'font-size:0.88em;' : ''}white-space:pre!important;overflow-x:auto!important;word-break:normal!important}${R} code{font-family:'JetBrains Mono',monospace!important;${!usePublisherStyles ? 'font-size:0.88em;' : ''}overflow-wrap:break-word!important}.bf-table-scroll{overflow-x:auto;max-width:100%;-webkit-overflow-scrolling:touch}${R} table{border-collapse:collapse}.bf-glossary-term{border-bottom:1px dashed var(--bf-link)}.bf-para-edited{border-left:2px solid var(--bf-link);padding-left:8px}${ttsCss}@keyframes bfChapterEnterNext{from{opacity:0;transform:translate3d(20px,0,0)}to{opacity:1;transform:translate3d(0,0,0)}}@keyframes bfChapterEnterPrev{from{opacity:0;transform:translate3d(-20px,0,0)}to{opacity:1;transform:translate3d(0,0,0)}}@keyframes bfChapterEnterVerticalNext{from{opacity:0.25;transform:translate3d(0,44px,0)}to{opacity:1;transform:translate3d(0,0,0)}}@keyframes bfChapterEnterVerticalPrev{from{opacity:0.25;transform:translate3d(0,-44px,0)}to{opacity:1;transform:translate3d(0,0,0)}}${colorRule}`;
    const panelScaleKey = panelScalePercent !== 100 ? `${panelScalePercent}:${maxTableImgWNum}:${maxMediaH}:${isDarkTheme}:${overrideColors}:${usePublisherStyles}` : '';
    const resyncPanel = panelScalePercent !== 100 && panelScaleKey !== lastPanelScaleKey;
    const resyncCondense = condenseSpec.active && condenseTagKey !== lastCondenseTagKey;
    s.textContent = !condenseSpec.active || resyncCondense ? baseStyleCss : `${baseStyleCss}${condenseTextCss}`;
    if (lastPreservePubTypography !== preservePubTypography) {
      syncInlineTypographyOverrides(wrapper, preservePubTypography);
      lastPreservePubTypography = preservePubTypography;
    }
    applyElementFontDelta(effectiveFontPx, sysFontScale, zoomScale, preservePubTypography);
    if (panelScalePercent === 100 && lastPanelScaleKey) {
      win.__bfExtras?.clearPanelScale(wrapper);
      lastPanelScaleKey = '';
    }
    if (!condenseSpec.active && lastCondenseTagKey) {
      win.__bfExtras?.clearTextCondenseTags(wrapper);
      lastCondenseTagKey = '';
    }
    if (resyncPanel || resyncCondense) {
      const epochForLayoutExtras = appliedStyleEpoch;
      const runLayoutExtras = (api: BfExtrasApi) => {
        if (epochForLayoutExtras !== appliedStyleEpoch) return;
        if (resyncPanel) {
          api.syncPanelScale(wrapper, panelScalePercent, maxTableImgWNum, maxMediaH);
          lastPanelScaleKey = panelScaleKey;
        }
        if (resyncCondense) {
          api.syncTextCondenseTags(wrapper);
          lastCondenseTagKey = condenseTagKey;
          s.textContent = `${baseStyleCss}${condenseTextCss}`;
        }
      };
      if (win.__bfExtras) {
        runLayoutExtras(win.__bfExtras);
      } else {
        loadRuntimeChunk('/_app/runtime/reader_extras.js', () => win.__bfExtras, (api) => {
          runLayoutExtras(api);
          if (epochForLayoutExtras !== appliedStyleEpoch) return;
          const remeasure = resolveAsyncRemeasureParams({ mode: currentMode, currentPage, pendingScrollToEnd, userMovedSinceLoad });
          measureAndReportLayout(remeasure.requestedPage, false, remeasure.scrollToEnd, null, remeasure.preserveVerticalAnchor);
        });
      }
    }

    const nextParagraphEditsJson = style.paragraphEditsJson || '[]';
    const nextGlossaryJson = style.glossaryJson || '[]';
    const nextAnnotationsJson = style.annotationsJson || '[]';
    const nextBionic = Boolean(style.bionicReading);
    const nextFirstWord = Boolean(style.highlightFirstWord);
    const nextTransformKey = `${nextBionic}:${nextFirstWord}`;
    const paraEditsChanged = nextParagraphEditsJson !== lastParagraphEditsJson;
    const glossaryChanged = paraEditsChanged || nextGlossaryJson !== lastGlossaryJson;
    const annotationsChanged = glossaryChanged || nextAnnotationsJson !== lastAnnotationsJson;
    const transformChanged = annotationsChanged || nextTransformKey !== lastReadingTransformKey;
    const needsExtras =
      (paraEditsChanged && (nextParagraphEditsJson !== '[]' || lastParagraphEditsJson !== '[]')) ||
      (glossaryChanged && (nextGlossaryJson !== '[]' || lastGlossaryJson !== '[]')) ||
      (annotationsChanged && (nextAnnotationsJson !== '[]' || lastAnnotationsJson !== '[]')) ||
      (transformChanged && (nextBionic || nextFirstWord || lastReadingTransformKey !== 'false:false'));
    if (needsExtras) {
      const epochForExtras = appliedStyleEpoch;
      const runExtras = (api: BfExtrasApi) => {
        if (epochForExtras !== appliedStyleEpoch) return;
        if (paraEditsChanged) {
          unwrapSpans(wrapper, 'data-bf-bionic');
          unwrapSpans(wrapper, 'data-bf-firstword');
          unwrapSpans(wrapper, 'data-bf-ann');
          unwrapSpans(wrapper, 'data-bf-glossary');
          api.applyParagraphEdits(wrapper, nextParagraphEditsJson, paraOrigHtmlMap, extrasDomHelpers);
          lastParagraphEditsJson = nextParagraphEditsJson;
        }
        if (glossaryChanged) {
          api.applyGlossaryRules(wrapper, nextGlossaryJson, extrasDomHelpers);
          lastGlossaryJson = nextGlossaryJson;
        }
        if (annotationsChanged) {
          api.applyAnnotations(wrapper, nextAnnotationsJson, extrasDomHelpers);
          lastAnnotationsJson = nextAnnotationsJson;
        }
        if (transformChanged) {
          api.applyReadingTransformations(wrapper, nextBionic, nextFirstWord, extrasDomHelpers);
          lastReadingTransformKey = nextTransformKey;
        }
      };
      if (win.__bfExtras) {
        runExtras(win.__bfExtras);
      } else {
        loadRuntimeChunk('/_app/runtime/reader_extras.js', () => win.__bfExtras, (api) => {
          runExtras(api);
          if (epochForExtras !== appliedStyleEpoch) return;
          const remeasure = resolveAsyncRemeasureParams({
            mode: currentMode,
            currentPage,
            pendingScrollToEnd,
            userMovedSinceLoad,
          });
          measureAndReportLayout(
            remeasure.requestedPage,
            false,
            remeasure.scrollToEnd,
            null,
            remeasure.preserveVerticalAnchor
          );
        });
      }
    }

    const nextImageKey = `${isDarkTheme}:${imageRenderMode}:${imageWhiteDimPercent}`;
    const hasInlineImgs = wrapper.querySelector('img,svg') !== null;
    const needsImageWork = (imageRenderMode !== 'original' || isDarkTheme) && hasInlineImgs;
    if (nextImageKey !== lastImageTransformKey && (needsImageWork || hasAppliedImageTransforms)) {
      lastImageTransformKey = nextImageKey;
      hasAppliedImageTransforms = needsImageWork;
      const epochAtTransform = appliedStyleEpoch;
      loadRuntimeChunk('/_app/runtime/reader_images.js', () => win.__bfImages, (imgApi) => {
        if (epochAtTransform !== appliedStyleEpoch) return;
        imgApi.processInlineImagesInContainer(
          wrapper,
          {
            transparentImageBackground: transparentImgBg,
            invertImageInDarkMode: invertImages,
            isDarkTheme,
            imageRenderMode,
            imageWhiteDimPercent,
          },
          () => {
            if (epochAtTransform !== appliedStyleEpoch) return;
            const remeasure = resolveAsyncRemeasureParams({
              mode: currentMode,
              currentPage,
              pendingScrollToEnd,
              userMovedSinceLoad,
            });
            measureAndReportLayout(
              remeasure.requestedPage,
              false,
              remeasure.scrollToEnd,
              null,
              remeasure.preserveVerticalAnchor
            );
          }
        );
      });
    } else {
      lastImageTransformKey = nextImageKey;
    }

    if (!style.scrollToEnd && (prevMode !== currentMode || style.targetPage === 0)) {
      verticalAnchorEl = null;
      verticalAnchorTopPx = null;
      lastVerticalProgrammaticY = 0;
      window.scrollTo({ left: 0, top: 0, behavior: 'auto' });
    }

    const docFonts = (document as unknown as {
      fonts?: { load?: (descriptor: string) => Promise<unknown> };
    }).fonts;
    if (!isEpubDefaultFont && docFonts && typeof docFonts.load === 'function') {
      const primaryFam = fontFamilyCss.split(',')[0]?.trim() || 'Literata';
      const styleKw = fontItalic ? 'italic ' : '';
      docFonts.load(`${styleKw}${fontWeight} ${effectiveFontPx}px ${primaryFam}`).catch(() => {});
    }

    scheduleFontReadyRemeasure(appliedStyleEpoch);
    scheduleImageLoadRemeasure(wrapper, appliedStyleEpoch);
  }

  function scheduleFontReadyRemeasure(epoch: number) {
    const fonts = (document as unknown as { fonts?: { status?: string; ready?: Promise<unknown> } }).fonts;
    if (!fonts || !fonts.ready || fonts.status === 'loaded') return;
    fonts.ready.then(() => {
      if (epoch !== appliedStyleEpoch) return;
      const remeasure = resolveAsyncRemeasureParams({
        mode: currentMode,
        currentPage,
        pendingScrollToEnd,
        userMovedSinceLoad,
      });
      measureAndReportLayout(
        remeasure.requestedPage,
        !remeasure.scrollToEnd,
        remeasure.scrollToEnd,
        null,
        remeasure.preserveVerticalAnchor
      );
      sendToKotlin('fontsSettled', { epoch });
    }).catch(() => {});
  }

  function scheduleImageLoadRemeasure(wrapper: HTMLElement, epoch: number) {
    const imgs = wrapper.querySelectorAll('img');
    imgs.forEach((imgEl) => {
      const img = imgEl as HTMLImageElement;
      if (!img.hasAttribute('decoding')) {
        img.decoding = 'async';
      }
      if (img.complete || img.dataset.bfLoadBound === '1') return;
      img.dataset.bfLoadBound = '1';
      const onSettled = () => {
        if (epoch !== appliedStyleEpoch) return;
        const remeasure = resolveAsyncRemeasureParams({
          mode: currentMode,
          currentPage,
          pendingScrollToEnd,
          userMovedSinceLoad,
        });
        measureAndReportLayout(
          remeasure.requestedPage,
          false,
          remeasure.scrollToEnd,
          null,
          remeasure.preserveVerticalAnchor
        );
      };
      img.addEventListener('load', onSettled, { once: true });
      img.addEventListener('error', onSettled, { once: true });
    });
  }

  function measureAndReportLayout(
    requestedPage?: number,
    skipIfUnchanged = false,
    scrollToEnd = false,
    preserveAnchorEl?: Element | null,
    preserveVerticalAnchor = false
  ): void {
    const start = performance.now();
    const { vw, vh } = getExactViewport();
    const wrapper = ensureContentWrapper();
    const endSpacer = ensureEndSpacer();
    endSpacer.style.display = 'none';

    let nextPageCount = 1;
    let nextPage = 0;
    let nextBreaks: number[] = [];
    let layoutCacheHit = false;

    if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
      const scrollW = Math.max(vw, document.documentElement.scrollWidth, wrapper.scrollWidth);
      nextPageCount = computeColumnPageCount(scrollW, vw);
      nextBreaks = [];
      let effectiveReq = scrollToEnd ? Math.max(0, nextPageCount - 1) : (requestedPage ?? currentPage);
      if (requestedPage === undefined && !scrollToEnd && preserveAnchorEl && preserveAnchorEl.isConnected) {
        const anchorRect = getStableElementRect(preserveAnchorEl);
        const absLeft = Math.max(0, anchorRect.left + (window.scrollX || 0));
        effectiveReq = Math.floor((absLeft + 2) / vw);
      }
      nextPage = clampPageIndex(effectiveReq, nextPageCount);
      endSpacer.style.display = 'block';
      endSpacer.style.left = `${computeColumnEndSpacerLeftPx(nextPageCount, vw)}px`;
      window.scrollTo({ left: nextPage * vw, top: 0, behavior: 'auto' });
    } else {
      const totalH = Math.max(vh, document.documentElement.scrollHeight, wrapper.scrollHeight);
      nextBreaks = [];
      nextPageCount = Math.max(1, Math.ceil(totalH / vh));
      if (scrollToEnd) {
        const bottomY = Math.max(0, totalH - vh);
        lastVerticalProgrammaticY = bottomY;
        window.scrollTo({ top: bottomY, left: 0, behavior: 'auto' });
        nextPage = Math.max(0, nextPageCount - 1);
      } else if (typeof requestedPage === 'number' && requestedPage > 0) {
        const clampedReq = clampPageIndex(requestedPage, nextPageCount);
        const maxScrollY = Math.max(0, totalH - vh);
        const targetY = clampedReq >= nextPageCount - 1 ? maxScrollY : clampedReq * vh;
        lastVerticalProgrammaticY = targetY;
        window.scrollTo({ top: targetY, left: 0, behavior: 'auto' });
        nextPage = clampedReq;
      } else {
        if (
          preserveVerticalAnchor &&
          verticalAnchorEl &&
          verticalAnchorEl.isConnected &&
          typeof verticalAnchorTopPx === 'number' &&
          Number.isFinite(verticalAnchorTopPx)
        ) {
          const curY = window.scrollY || 0;
          const maxScrollY = Math.max(0, totalH - vh);
          const nextY = computeAnchoredVerticalScrollY({
            currentScrollY: curY,
            elementTopPx: verticalAnchorEl.getBoundingClientRect().top,
            desiredTopPx: verticalAnchorTopPx,
            maxScrollY,
          });
          if (Math.abs(nextY - curY) >= 1) {
            lastVerticalProgrammaticY = nextY;
            window.scrollTo({ top: nextY, left: 0, behavior: 'auto' });
            lastReportedScrollY = nextY;
          }
        }
        nextPage = clampPageIndex(Math.round((window.scrollY || 0) / vh), nextPageCount);
      }
    }

    const sig = `${currentMode}:${nextPageCount}:${Math.round(vw * 100)}x${Math.round(vh * 100)}:${nextBreaks.length}:${nextBreaks[nextBreaks.length - 1] ?? 0}`;
    if (skipIfUnchanged && sig === lastReportedSignature && !scrollToEnd) {
      return;
    }
    lastReportedSignature = sig;
    layoutVersion += 1;
    pageCount = nextPageCount;
    currentPage = nextPage;

    const measureMs = Math.round((performance.now() - start) * 100) / 100;
    const sampleEl = wrapper.querySelector('p') || wrapper;
    const cs = window.getComputedStyle(sampleEl);
    sendToKotlin('layout', {
      mode: currentMode,
      layoutVersion,
      pageCount,
      currentPage,
      viewportWidth: Math.round(vw),
      viewportHeight: Math.round(vh),
      scrollWidth: document.documentElement.scrollWidth,
      scrollHeight: document.documentElement.scrollHeight,
      pageBreaksY: nextBreaks,
      measureMs,
      layoutCacheHit,
      computedSample: {
        fontSizePx: Number.parseFloat(cs.fontSize || '18') || 18,
        lineHeightPx: Number.parseFloat(cs.lineHeight || '27') || 27,
        fontWeight: Number.parseInt(cs.fontWeight || '400', 10) || 400,
      },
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

  const LEAF_ANCHOR_SELECTOR = 'p, div, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure, img';
  const NESTED_BLOCK_CHECK = 'p, div, h1, h2, h3, h4, h5, h6, li, blockquote, pre, table, figure';

  function findFirstVisibleLeafBlock(wrapper: HTMLElement, vw: number, vh: number): Element | null {
    const blocks = wrapper.querySelectorAll(LEAF_ANCHOR_SELECTOR);
    const isColumn = currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL';
    const minY = Math.max(4, Math.min(vh * 0.4, lastMarginT + 4));
    const minX = Math.max(4, Math.min(vw * 0.4, lastMarginL + 4));

    for (let i = 0; i < blocks.length; i++) {
      const el = blocks[i];
      const tag = el.tagName.toLowerCase();
      if ((tag === 'div' || tag === 'blockquote' || tag === 'li') && el.querySelector(NESTED_BLOCK_CHECK)) {
        continue;
      }
      const rect = el.getBoundingClientRect();
      if (rect.width <= 0 || rect.height <= 0) continue;
      if (isColumn) {
        if (rect.right > minX && rect.left < vw - 4 && rect.bottom > 0 && rect.top < vh) {
          return el;
        }
      } else {
        if (rect.bottom > minY && rect.top < vh - 4) {
          return el;
        }
      }
    }
    return null;
  }

  function findVisibleAnchor(): DurableAnchor {
    const wrapper = ensureContentWrapper();
    const { vw, vh } = getExactViewport();
    const targetX = Math.min(vw - 24, Math.max(48, lastMarginL + 16));
    const targetY = Math.min(vh - 24, lastMarginT + 28);

    let text = '';
    let elementPath = 'root';
    let elementId: string | undefined;

    const leaf = findFirstVisibleLeafBlock(wrapper, vw, vh);
    if (leaf) {
      elementPath = buildElementPath(leaf);
      if ((leaf as HTMLElement).id) elementId = (leaf as HTMLElement).id;
      text = (leaf.textContent || '').trim();
    } else {
      const hit = document.elementFromPoint(targetX, targetY);
      if (hit && hit !== wrapper && wrapper.contains(hit)) {
        elementPath = buildElementPath(hit);
        if (hit.id) elementId = hit.id;
        text = (hit.textContent || '').trim();
      }
    }

    const normalized = text.replace(/\s+/g, ' ').trim();
    const quoteExact = normalized.slice(0, 64);
    const quoteSuffix = normalized.slice(64, 96);
    let progress = pageCount <= 1 ? 0 : Math.min(1, Math.max(0, currentPage / (pageCount - 1)));
    if (currentMode === 'VERTICAL_SCROLL') {
      const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
      progress = maxScroll <= 0 ? 0 : Math.min(1, Math.max(0, (window.scrollY || 0) / maxScroll));
    }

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
    } else {
      const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
      const targetY = currentPage >= pageCount - 1 ? maxScroll : currentPage * vh;
      lastVerticalProgrammaticY = targetY;
      verticalAnchorEl = null;
      verticalAnchorTopPx = null;
      window.scrollTo({ top: targetY, left: 0, behavior: 'auto' });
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

  function findFragmentTargetElement(rawFrag: string): Element | null {
    const frag = (rawFrag || '').trim();
    if (!frag) return null;
    const direct = document.getElementById(frag);
    if (direct) return direct;
    let decoded = frag;
    try {
      decoded = decodeURIComponent(frag);
    } catch {
      decoded = frag;
    }
    if (decoded !== frag) {
      const decEl = document.getElementById(decoded);
      if (decEl) return decEl;
    }
    const byName = document.getElementsByName(frag)[0]
      || (decoded !== frag ? document.getElementsByName(decoded)[0] : undefined);
    if (byName) return byName;

    const lower = decoded.toLowerCase();
    const candidates = document.querySelectorAll('[id], a[name]');
    for (let i = 0; i < candidates.length; i++) {
      const el = candidates[i];
      const idAttr = el.getAttribute('id');
      if (idAttr && idAttr.toLowerCase() === lower) return el;
      const nameAttr = el.getAttribute('name');
      if (nameAttr && nameAttr.toLowerCase() === lower) return el;
    }
    return null;
  }

  function getStableElementRect(el: Element): DOMRect {
    const rect = el.getBoundingClientRect();
    if (rect.width > 0 || rect.height > 0) return rect;
    const firstClient = el.getClientRects()[0];
    if (firstClient && (firstClient.width > 0 || firstClient.height > 0)) return firstClient;
    let cur: Element | null = el.parentElement;
    while (cur && cur !== document.body) {
      const pr = cur.getBoundingClientRect();
      if (pr.width > 0 || pr.height > 0) return pr;
      cur = cur.parentElement;
    }
    return rect;
  }

  function scrollToTargetElement(
    targetEl: Element,
    align: 'start' | 'center' = 'center',
    desiredTopPx?: number
  ) {
    const { vw, vh } = getExactViewport();
    if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
      const rect = getStableElementRect(targetEl);
      const absLeft = Math.max(0, rect.left + (window.scrollX || 0));
      const targetPage = clampPageIndex(Math.floor((absLeft + 2) / vw), pageCount);
      goToPage(targetPage);
    } else if (align === 'start') {
      const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
      const preScrollY = window.scrollY || 0;
      const targetTop = getStableElementRect(targetEl).top;
      const targetDesiredTop =
        typeof desiredTopPx === 'number' && Number.isFinite(desiredTopPx)
          ? desiredTopPx
          : Math.max(0, lastMarginT);
      const nextY = computeAnchoredVerticalScrollY({
        currentScrollY: preScrollY,
        elementTopPx: targetTop,
        desiredTopPx: targetDesiredTop,
        maxScrollY: maxScroll,
      });
      lastVerticalProgrammaticY = nextY;
      verticalAnchorEl = targetEl;
      verticalAnchorTopPx = targetTop - (nextY - preScrollY);
      window.scrollTo({ top: nextY, left: 0, behavior: 'auto' });
      reportCurrentLocation();
    } else {
      verticalAnchorEl = targetEl;
      verticalAnchorTopPx = null;
      targetEl.scrollIntoView({ behavior: 'auto', block: 'center' });
      if (Math.abs(targetEl.getBoundingClientRect().top) < vh) {
        verticalAnchorTopPx = targetEl.getBoundingClientRect().top;
      }
      reportCurrentLocation();
    }
  }

  function goToAnchor(anchor: Partial<DurableAnchor> & { fragment?: string; align?: 'start' | 'center' }) {
    const align: 'start' | 'center' = anchor.align === 'start' ? 'start' : 'center';
    const targetEl =
      (anchor.fragment ? findFragmentTargetElement(anchor.fragment) : null) ||
      (anchor.elementId ? findFragmentTargetElement(anchor.elementId) : null) ||
      (anchor.elementPath ? resolveElementByPath(anchor.elementPath) : null);

    if (!targetEl) {
      lastPreservedAnchorEl = null;
      lastPreservedAnchorTopPx = null;
      if (typeof anchor.chapterProgress === 'number') {
        if (currentMode === 'VERTICAL_SCROLL') {
          const { vw, vh } = getExactViewport();
          const maxScroll = Math.max(0, document.documentElement.scrollHeight - vh);
          const targetY = Math.round(anchor.chapterProgress * maxScroll);
          lastVerticalProgrammaticY = targetY;
          window.scrollTo({ top: targetY, left: 0, behavior: 'auto' });
          if (targetY > 0 && Math.abs((window.scrollY || 0) - targetY) <= 2) {
            const leaf = findFirstVisibleLeafBlock(ensureContentWrapper(), vw, vh);
            verticalAnchorEl = leaf;
            verticalAnchorTopPx = leaf ? leaf.getBoundingClientRect().top : null;
          } else {
            verticalAnchorEl = null;
            verticalAnchorTopPx = null;
          }
          reportCurrentLocation();
        } else if (pageCount > 1) {
          goToPage(Math.round(anchor.chapterProgress * (pageCount - 1)));
        }
      }
      return;
    }

    const desiredTopPx =
      align === 'start' &&
      lastPreservedAnchorEl &&
      lastPreservedAnchorEl === targetEl &&
      typeof lastPreservedAnchorTopPx === 'number' &&
      Number.isFinite(lastPreservedAnchorTopPx)
        ? lastPreservedAnchorTopPx
        : undefined;
    lastPreservedAnchorEl = null;
    lastPreservedAnchorTopPx = null;
    scrollToTargetElement(targetEl, align, desiredTopPx);
  }

  function handleIncomingCommand(event: MessageEvent) {
    try {
      const data = typeof event.data === 'string' ? JSON.parse(event.data) : event.data;
      if (!data || typeof data !== 'object') return;
      if (isStaleSession(sessionId, data.sessionId)) return;

      switch (data.type) {
        case 'applyStyle': {
          pendingScrollToEnd = Boolean(data.payload?.scrollToEnd);
          userMovedSinceLoad = false;
          const shouldPreserveAnchor =
            data.payload?.targetPage == null && !pendingScrollToEnd;
          const { vw: preVw, vh: preVh } = getExactViewport();
          const preWrapper = ensureContentWrapper();
          const preIsVertical = currentMode === 'VERTICAL_SCROLL';
          const preScrollY = preIsVertical ? window.scrollY || 0 : 0;
          const preMaxScroll = preIsVertical
            ? Math.max(0, document.documentElement.scrollHeight - preVh)
            : 0;
          const preAnchorEl = shouldPreserveAnchor
            ? findFirstVisibleLeafBlock(preWrapper, preVw, preVh)
            : null;
          const preAnchorTop =
            preAnchorEl && preIsVertical && preScrollY > 0
              ? preAnchorEl.getBoundingClientRect().top
              : undefined;

          applyStyleVariables(data.payload || {});

          const postIsVertical = currentMode === 'VERTICAL_SCROLL';
          if (
            shouldPreserveAnchor &&
            preAnchorEl &&
            preAnchorEl.isConnected &&
            postIsVertical &&
            preIsVertical &&
            preScrollY > 0
          ) {
            const { vh: postVh } = getExactViewport();
            const postMaxScroll = Math.max(0, document.documentElement.scrollHeight - postVh);
            const anchorDeltaPx =
              preAnchorTop !== undefined
                ? preAnchorEl.getBoundingClientRect().top - preAnchorTop
                : undefined;
            const restoredY = computeRestoredVerticalScrollY({
              oldScrollY: preScrollY,
              oldMaxScroll: preMaxScroll,
              newMaxScroll: postMaxScroll,
              anchorDeltaPx,
            });
            lastVerticalProgrammaticY = restoredY;
            window.scrollTo({ top: restoredY, left: 0, behavior: 'auto' });
            lastPreservedAnchorEl = preAnchorEl;
            lastPreservedAnchorTopPx = preAnchorTop ?? null;
            verticalAnchorEl = preAnchorEl;
            verticalAnchorTopPx = preAnchorTop ?? null;
          } else if (shouldPreserveAnchor && preAnchorEl && preAnchorEl.isConnected) {
            lastPreservedAnchorEl = preAnchorEl;
            lastPreservedAnchorTopPx = null;
          } else {
            lastPreservedAnchorEl = null;
            lastPreservedAnchorTopPx = null;
          }

          measureAndReportLayout(
            data.payload?.targetPage,
            false,
            pendingScrollToEnd,
            shouldPreserveAnchor ? preAnchorEl : null,
            shouldPreserveAnchor && postIsVertical && data.payload?.targetPage !== 0
          );
          break;
        }
        case 'measure': {
          const reqPage = data.payload?.targetPage;
          measureAndReportLayout(
            reqPage,
            false,
            false,
            null,
            currentMode === 'VERTICAL_SCROLL' && reqPage == null
          );
          break;
        }
        case 'goToPage':
          pendingScrollToEnd = false;
          goToPage(Number(data.payload?.index ?? 0));
          break;
        case 'goToEnd': {
          pendingScrollToEnd = true;
          userMovedSinceLoad = false;
          const { vh } = getExactViewport();
          const maxY = Math.max(0, document.documentElement.scrollHeight - vh);
          lastVerticalProgrammaticY = maxY;
          verticalAnchorEl = null;
          verticalAnchorTopPx = null;
          window.scrollTo({ top: maxY, left: 0, behavior: 'auto' });
          currentPage = Math.max(0, pageCount - 1);
          reportCurrentLocation();
          break;
        }
        case 'goToAnchor':
          goToAnchor(data.payload || {});
          break;
        case 'clearSelection': {
          const sel = window.getSelection();
          sel?.removeAllRanges();
          sendToKotlin('selection', { active: false, text: '' });
          break;
        }
        case 'chapterEnter': {
          const wrapper = ensureContentWrapper();
          const dur = Math.max(150, Math.min(1200, Number(data.payload?.durationMs ?? 320)));
          const anim = buildChapterEnterAnimationName(currentMode, data.payload?.forward !== false);
          wrapper.style.animation = 'none';
          void wrapper.offsetWidth;
          wrapper.style.animation = `${anim} ${dur}ms cubic-bezier(0.22, 1, 0.36, 1)`;
          break;
        }
        case 'ttsHighlight': {
          applyTtsHighlight(data.payload || {});
          break;
        }
        default:
          break;
      }
    } catch {
      sendToKotlin('error', { code: 'BRIDGE_PARSE_ERROR' });
    }
  }

  function clearTtsHighlight(keepDim = false) {
    if (win.__bfExtras) {
      win.__bfExtras.clearTtsHighlight(ensureContentWrapper(), ttsState, unwrapSpans, keepDim);
    }
  }

  function applyTtsHighlight(p: TtsHighlightPayload) {
    if (!p.active) {
      clearTtsHighlight(false);
      return;
    }
    loadRuntimeChunk('/_app/runtime/reader_extras.js', () => win.__bfExtras, (api) => {
      api.applyTtsHighlight(p, {
        wrapper: ensureContentWrapper(),
        state: ttsState,
        unwrapSpans,
        findFragmentTargetElement,
        resolveElementByPath,
        getExactViewport,
        getStableElementRect,
        clampPageIndex,
        goToPage,
        sendToKotlin,
        getMode: () => currentMode,
        getCurrentPage: () => currentPage,
        getPageCount: () => pageCount,
        getLastMarginT: () => lastMarginT,
        getLastMarginB: () => lastMarginB,
        setLastVerticalProgrammaticY: (y: number) => {
          lastVerticalProgrammaticY = y;
        },
      });
    });
  }

  window.addEventListener('message', handleIncomingCommand);
  if (window.BookFlowBridge) {
    if (typeof window.BookFlowBridge.addEventListener === 'function') {
      window.BookFlowBridge.addEventListener('message', handleIncomingCommand);
    } else {
      window.BookFlowBridge.onmessage = handleIncomingCommand;
    }
  }

  let lastFootnoteRefEl: Element | null = null;

  // Click interception for Annotation taps, Inline Footnote Popups, and Backlink / Same-Chapter Anchor Jumps
  document.addEventListener('click', (ev) => {
    const target = ev.target as HTMLElement | null;
    if (!target) return;

    const annSpan = target.closest('[data-bf-ann]') as HTMLElement | null;
    if (annSpan) {
      const annId = annSpan.getAttribute('data-bf-ann');
      if (annId) {
        sendToKotlin('annotationTapped', { id: annId });
        return;
      }
    }

    const link = target.closest('a[href]') as HTMLAnchorElement | null;
    if (!link) return;
    const rawHref = link.getAttribute('href') || '';
    const fragId = extractSameChapterFragment(rawHref, window.location.pathname || '');
    if (!fragId) return;

    const epubType = `${link.getAttribute('epub:type') || ''} ${link.getAttribute('role') || ''}`;
    const linkText = (link.textContent || '').trim();
    const targetEl = findFragmentTargetElement(fragId);
    const explicitNoteref = isSemanticNoteref(epubType);
    const linkContainerEl = findNonInlineAncestor(link.parentElement);
    const insideNoteContainer = !explicitNoteref && Boolean(linkContainerEl?.closest(NOTE_CONTAINER_SELECTOR));
    const targetBlockEl = findNonInlineAncestor(targetEl);
    const targetOutsideNote = Boolean(targetEl && (!targetBlockEl || !targetBlockEl.closest(NOTE_CONTAINER_SELECTOR)));
    const isBacklink = isLikelyFootnoteBacklink(
      epubType,
      linkText,
      fragId,
      insideNoteContainer,
      targetOutsideNote
    );

    if (isBacklink) {
      ev.preventDefault();
      ev.stopPropagation();
      if (targetEl) {
        scrollToTargetElement(targetEl);
      } else if (lastFootnoteRefEl && lastFootnoteRefEl.isConnected) {
        scrollToTargetElement(lastFootnoteRefEl);
      }
      return;
    }

    const looksLikeFootnote = isLikelyFootnoteReference(epubType, linkText, fragId, Boolean(link.closest('sup')));
    if (looksLikeFootnote && targetEl && !insideNoteContainer) {
      ev.preventDefault();
      ev.stopPropagation();
      lastFootnoteRefEl = link;
      const noteContainer = targetEl.closest('aside, li, p, div') || targetEl;
      const rawNote = extractParagraphText(noteContainer, false) || (noteContainer.textContent || '').trim();
      const cleanText = rawNote.length > 1600 ? `${rawNote.slice(0, 1599)}…` : rawNote;
      const { vw, vh } = getExactViewport();
      const normRect = normalizeSelectionRect(link.getBoundingClientRect(), vw, vh);
      sendToKotlin('footnoteTapped', {
        href: rawHref,
        label: linkText || 'Footnote',
        inlineHtml: cleanText,
        bounds: normRect,
      });
      return;
    }

    if (targetEl) {
      ev.preventDefault();
      ev.stopPropagation();
      scrollToTargetElement(targetEl);
    } else if (insideNoteContainer && lastFootnoteRefEl && lastFootnoteRefEl.isConnected) {
      ev.preventDefault();
      ev.stopPropagation();
      scrollToTargetElement(lastFootnoteRefEl);
    }
  });

  document.addEventListener('contextmenu', (ev) => {
    const sel = window.getSelection();
    if (sel && sel.toString().trim().length > 0) return;
    const target = ev.target as HTMLElement | null;
    const gloss = target?.closest('[data-bf-glossary]') as HTMLElement | null;
    if (gloss && gloss.closest('#bf-reader-content')) {
      ev.preventDefault();
      ev.stopPropagation();
      sendToKotlin('editProvenance', {
        kind: 'glossary',
        id: gloss.getAttribute('data-bf-glossary') || '',
        original: (gloss.getAttribute('data-bf-orig') || '').slice(0, 320),
        current: (gloss.textContent || '').slice(0, 320),
      });
      return;
    }
    const editedPara = target?.closest('[data-bf-para-edit]') as HTMLElement | null;
    if (editedPara && editedPara.closest('#bf-reader-content')) {
      ev.preventDefault();
      ev.stopPropagation();
      const cached = paraOrigHtmlMap.get(editedPara);
      sendToKotlin('editProvenance', {
        kind: 'paragraph',
        id: editedPara.getAttribute('data-bf-para-edit') || '',
        original: (cached?.origText || '').slice(0, 640),
        current: (editedPara.textContent || '').slice(0, 640),
      });
      return;
    }
    const img = target?.closest('img') as HTMLImageElement | null;
    if (!img || !img.closest('#bf-reader-content')) return;
    const rawSrc = img.getAttribute('data-bf-orig-src') || img.currentSrc || img.getAttribute('src') || '';
    if (!rawSrc) return;
    ev.preventDefault();
    ev.stopPropagation();
    const fig = img.closest('figure');
    const figcaption = fig?.querySelector('figcaption')?.textContent?.trim() || '';
    const alt = (img.getAttribute('alt') || '').trim();
    sendToKotlin('imageLongPressed', {
      src: rawSrc.slice(0, 1024),
      alt: alt.slice(0, 320),
      caption: figcaption.slice(0, 640),
    });
  });

  window.addEventListener(
    'touchstart',
    () => {
      userMovedSinceLoad = true;
      pendingScrollToEnd = false;
      lastPreservedAnchorEl = null;
      lastPreservedAnchorTopPx = null;
      lastVerticalProgrammaticY = null;
    },
    { passive: true }
  );

  // Debounced scroll location sync (keeps native scroll / vertical scroll page counters & anchor fresh)
  let scrollSyncTimer: number | null = null;
  let lastReportedScrollY = -1;
  window.addEventListener(
    'scroll',
    () => {
      if (currentMode === 'VERTICAL_SCROLL') {
        const curYNow = Math.round(window.scrollY || 0);
        const isProgrammaticNow =
          lastVerticalProgrammaticY !== null && Math.abs(curYNow - lastVerticalProgrammaticY) <= 2;
        if (!isProgrammaticNow) {
          lastVerticalProgrammaticY = null;
          verticalAnchorEl = null;
          verticalAnchorTopPx = null;
        }
      }
      if (scrollSyncTimer !== null) window.clearTimeout(scrollSyncTimer);
      const delayMs = currentMode === 'VERTICAL_SCROLL' ? 200 : 120;
      scrollSyncTimer = window.setTimeout(() => {
        scrollSyncTimer = null;
        const { vw, vh } = getExactViewport();
        if (currentMode === 'PROTO_A_NATIVE_SCROLL' || currentMode === 'PROTO_A_JS_SCROLL') {
          const next = clampPageIndex(Math.round((window.scrollX || 0) / vw), pageCount);
          const expectedLeft = next * vw;
          if (Math.abs((window.scrollX || 0) - expectedLeft) > 2) {
            window.scrollTo({ left: expectedLeft, top: 0, behavior: 'auto' });
          }
          if (next !== currentPage) {
            currentPage = next;
            reportCurrentLocation();
          }
        } else if (currentMode === 'VERTICAL_SCROLL') {
          const curY = Math.round(window.scrollY || 0);
          const isProgrammatic =
            lastVerticalProgrammaticY !== null && Math.abs(curY - lastVerticalProgrammaticY) <= 2;
          if (isProgrammatic) {
            lastVerticalProgrammaticY = null;
          }
          if (!isProgrammatic || !verticalAnchorEl || !verticalAnchorEl.isConnected) {
            const leaf = curY > 0 ? findFirstVisibleLeafBlock(ensureContentWrapper(), vw, vh) : null;
            verticalAnchorEl = leaf;
            verticalAnchorTopPx = leaf ? leaf.getBoundingClientRect().top : null;
          }
          const next = clampPageIndex(Math.round(curY / vh), pageCount);
          const pageChanged = next !== currentPage;
          if (pageChanged) {
            currentPage = next;
          }
          if (pageChanged || Math.abs(curY - lastReportedScrollY) >= 8) {
            lastReportedScrollY = curY;
            reportCurrentLocation();
          }
        }
      }, delayMs);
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
        cachedZoomScale = null;
        const { vw: preVw, vh: preVh } = getExactViewport();
        const wrapper = ensureContentWrapper();
        const isVertical = currentMode === 'VERTICAL_SCROLL';
        const preScrollY = isVertical ? window.scrollY || 0 : 0;
        const preMaxScroll = isVertical
          ? Math.max(0, document.documentElement.scrollHeight - preVh)
          : 0;
        const preAnchorEl = (isVertical && preScrollY > 0) || (!isVertical && currentPage > 0)
          ? findFirstVisibleLeafBlock(wrapper, preVw, preVh)
          : null;
        const preAnchorTop = isVertical && preAnchorEl ? preAnchorEl.getBoundingClientRect().top : undefined;

        if (lastStylePayload) {
          applyStyleVariables(lastStylePayload);
        }

        if (isVertical && preScrollY > 0) {
          const { vh: postVh } = getExactViewport();
          const postMaxScroll = Math.max(0, document.documentElement.scrollHeight - postVh);
          const anchorDeltaPx =
            preAnchorEl && preAnchorEl.isConnected && preAnchorTop !== undefined
              ? preAnchorEl.getBoundingClientRect().top - preAnchorTop
              : undefined;
          const restoredY = computeRestoredVerticalScrollY({
            oldScrollY: preScrollY,
            oldMaxScroll: preMaxScroll,
            newMaxScroll: postMaxScroll,
            anchorDeltaPx,
          });
          lastVerticalProgrammaticY = restoredY;
          window.scrollTo({ top: restoredY, left: 0, behavior: 'auto' });
          if (preAnchorEl && preAnchorEl.isConnected) {
            verticalAnchorEl = preAnchorEl;
            verticalAnchorTopPx = preAnchorTop ?? preAnchorEl.getBoundingClientRect().top;
          }
        }

        measureAndReportLayout(
          isVertical ? undefined : (preAnchorEl ? undefined : currentPage),
          !preAnchorEl,
          false,
          preAnchorEl,
          isVertical && preScrollY > 0
        );
      }, 80);
    },
    { passive: true }
  );

  // Selection reporting (debounced, normalized [0..1] viewport bounds)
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
      const range = sel.getRangeAt(0);
      const rawRect = range.getBoundingClientRect();
      const { vw, vh } = getExactViewport();
      const normRect = normalizeSelectionRect(rawRect, vw, vh);
      const wrapper = ensureContentWrapper();
      const paraBlock = findSelectionParagraphBlock(wrapper, range.commonAncestorContainer);
      let paragraphPayload: { elementPath: string; originalText: string; currentText: string } | null = null;
      if (paraBlock) {
        const cachedOrig = paraOrigHtmlMap.get(paraBlock);
        const origText = cachedOrig
          ? cachedOrig.origText
          : extractParagraphText(paraBlock, true);
        const curText = extractParagraphText(paraBlock, false);
        const elPath = cachedOrig ? cachedOrig.elementPath : buildElementPath(paraBlock);
        if (origText || curText) {
          paragraphPayload = {
            elementPath: elPath,
            originalText: origText.slice(0, 16000),
            currentText: curText.slice(0, 16000),
          };
        }
      }
      sendToKotlin('selection', {
        active: true,
        text: text.slice(0, 1200),
        rect: normRect,
        paragraph: paragraphPayload,
      });
    }, 90);
  });

  async function notifyReady() {
    ensureContentWrapper();
    const fonts = (document as unknown as { fonts?: { status?: string; ready?: Promise<unknown> } }).fonts;
    if (fonts && fonts.ready && fonts.status === 'loading') {
      await Promise.race([
        fonts.ready.catch(() => undefined),
        new Promise<void>((resolve) => window.setTimeout(resolve, 160)),
      ]);
    }
    inspectEpubCssDefaults();
    sendToKotlin('ready', { schema: SCHEMA_VERSION });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => {
      void notifyReady();
    }, { once: true });
  } else {
    void notifyReady();
  }
})();
