import { LAZY_IMAGE_SENTINEL } from './imageAssetUrl';

export const EPUB_CSS_SCOPE_PREFIX = '.bookflow-reader-prose.bf-epub-css';

export function safeDecodeUriComponent(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

export function resolveRelativePath(baseDir: string, relativePath: string): string {
  const cleanRel = relativePath.split('#')[0].split('?')[0];
  if (!cleanRel) return '';
  if (cleanRel.startsWith('/')) return cleanRel.slice(1);
  const stack = baseDir ? baseDir.split('/').filter(Boolean) : [];
  const parts = cleanRel.split('/');
  for (const part of parts) {
    if (!part || part === '.') continue;
    if (part === '..') {
      stack.pop();
    } else {
      stack.push(part);
    }
  }
  return stack.join('/');
}

export function getParentDir(filePath: string): string {
  const idx = filePath.lastIndexOf('/');
  return idx === -1 ? '' : filePath.slice(0, idx);
}

export function splitTopLevelCssBlocks(css: string): Array<{ header: string; body: string }> {
  const blocks: Array<{ header: string; body: string }> = [];
  let i = 0;
  const len = css.length;

  while (i < len) {
    while (i < len && /[\s;]/.test(css[i])) i++;
    if (i >= len) break;

    const headerStart = i;
    while (i < len && css[i] !== '{' && css[i] !== ';') {
      i++;
    }
    if (i >= len) break;

    if (css[i] === ';') {
      i++;
      continue;
    }

    const header = css.slice(headerStart, i).trim();
    i++; // consume '{'
    const bodyStart = i;
    let depth = 1;
    let inQuote: string | null = null;
    while (i < len && depth > 0) {
      const ch = css[i];
      if (inQuote) {
        if (ch === '\\') {
          i += 2;
          continue;
        }
        if (ch === inQuote) inQuote = null;
      } else {
        if (ch === '"' || ch === "'") inQuote = ch;
        else if (ch === '{') depth++;
        else if (ch === '}') depth--;
      }
      i++;
    }
    const body = css.slice(bodyStart, Math.max(bodyStart, i - 1)).trim();
    if (header && body) {
      blocks.push({ header, body });
    }
  }
  return blocks;
}

function splitCssDeclarations(body: string): Array<{ prop: string; value: string; raw: string }> {
  const decls: Array<{ prop: string; value: string; raw: string }> = [];
  let start = 0;
  let inQuote: string | null = null;
  let parenDepth = 0;

  for (let i = 0; i <= body.length; i++) {
    const ch = i < body.length ? body[i] : ';';
    if (inQuote) {
      if (ch === '\\') {
        i++;
        continue;
      }
      if (ch === inQuote) inQuote = null;
    } else {
      if (ch === '"' || ch === "'") inQuote = ch;
      else if (ch === '(') parenDepth++;
      else if (ch === ')' && parenDepth > 0) parenDepth--;
      else if (ch === ';' && parenDepth === 0) {
        const segment = body.slice(start, i).trim();
        start = i + 1;
        if (!segment) continue;
        const colonIdx = segment.indexOf(':');
        if (colonIdx <= 0) continue;
        const prop = segment.slice(0, colonIdx).trim();
        const value = segment.slice(colonIdx + 1).trim();
        if (prop && value) {
          decls.push({ prop, value, raw: segment });
        }
      }
    }
  }
  return decls;
}

function isRootCssSelector(selector: string): boolean {
  const trimmed = selector.trim();
  return (
    /^(html|body|:root)$/i.test(trimmed) ||
    trimmed === EPUB_CSS_SCOPE_PREFIX ||
    trimmed === '.bookflow-reader-prose'
  );
}

function scopeSingleSelector(sel: string): string {
  const trimmed = sel.trim();
  if (!trimmed) return '';
  if (trimmed.startsWith(EPUB_CSS_SCOPE_PREFIX)) {
    return trimmed;
  }
  if (/^(html|body|:root)$/i.test(trimmed)) {
    return EPUB_CSS_SCOPE_PREFIX;
  }
  const rootReplaced = trimmed.replace(
    /^(?:html|body|:root)(?=[\s.:#\[>+~])/i,
    EPUB_CSS_SCOPE_PREFIX
  );
  if (rootReplaced.startsWith(EPUB_CSS_SCOPE_PREFIX)) {
    return rootReplaced;
  }
  return `${EPUB_CSS_SCOPE_PREFIX} ${trimmed}`;
}

const ROOT_STRIPPED_PROP_RE =
  /^(?:background(?:-color|-image|-position|-repeat|-size|-attachment|-clip|-origin)?|margin(?:-(?:top|right|bottom|left|inline(?:-start|-end)?|block(?:-start|-end)?))?|padding(?:-(?:top|right|bottom|left|inline(?:-start|-end)?|block(?:-start|-end)?))?|(?:min-|max-)?(?:width|height)|box-sizing|position|top|right|bottom|left|inset(?:-(?:inline|block))?|overflow(?:-[xy])?|transform(?:-origin)?|perspective|(?:-webkit-)?column(?:s|-width|-count|-gap|-rule(?:-.*)?|-fill|-span)?|display)$/i;

function stripImportantFlag(val: string): string {
  return val.replace(/\s*!important\s*$/i, '').trim();
}

function parseRgbFromCssColor(rawValue: string): { r: number; g: number; b: number } | null {
  const clean = stripImportantFlag(rawValue).toLowerCase();
  if (clean === 'black' || clean === 'windowtext' || clean === 'canvastext') {
    return { r: 0, g: 0, b: 0 };
  }
  if (clean === 'white') {
    return { r: 255, g: 255, b: 255 };
  }
  const hexMatch = clean.match(/^#([0-9a-f]{3}|[0-9a-f]{6}|[0-9a-f]{8})$/);
  if (hexMatch) {
    const h = hexMatch[1];
    if (h.length === 3) {
      return {
        r: parseInt(h[0] + h[0], 16),
        g: parseInt(h[1] + h[1], 16),
        b: parseInt(h[2] + h[2], 16),
      };
    }
    return {
      r: parseInt(h.slice(0, 2), 16),
      g: parseInt(h.slice(2, 4), 16),
      b: parseInt(h.slice(4, 6), 16),
    };
  }
  const rgbMatch = clean.match(
    /^rgba?\(\s*(\d{1,3})\s*[, ]\s*(\d{1,3})\s*[, ]\s*(\d{1,3})/
  );
  if (rgbMatch) {
    return {
      r: Math.min(255, Number(rgbMatch[1])),
      g: Math.min(255, Number(rgbMatch[2])),
      b: Math.min(255, Number(rgbMatch[3])),
    };
  }
  return null;
}

function isLowContrastDarkNeutralInk(rawValue: string): boolean {
  const rgb = parseRgbFromCssColor(rawValue);
  if (!rgb) return false;
  const max = Math.max(rgb.r, rgb.g, rgb.b);
  const min = Math.min(rgb.r, rgb.g, rgb.b);
  const chroma = (max - min) / 255;
  const lum = (0.299 * rgb.r + 0.587 * rgb.g + 0.114 * rgb.b) / 255;
  return lum < 0.34 && chroma < 0.25;
}

function isNearWhiteNeutralInk(rawValue: string): boolean {
  const rgb = parseRgbFromCssColor(rawValue);
  if (!rgb) return false;
  const max = Math.max(rgb.r, rgb.g, rgb.b);
  const min = Math.min(rgb.r, rgb.g, rgb.b);
  const chroma = (max - min) / 255;
  const lum = (0.299 * rgb.r + 0.587 * rgb.g + 0.114 * rgb.b) / 255;
  return lum > 0.82 && chroma < 0.18;
}

function sanitizeDeclarations(
  body: string,
  options: {
    isRoot: boolean;
    isParagraphOrBody?: boolean;
    stripDarkInk?: boolean;
    stripLightInk?: boolean;
  }
): string {
  const decls = splitCssDeclarations(body);
  const hasExplicitBackground =
    !options.isRoot &&
    decls.some(
      (d) =>
        /^background(?:-color)?$/i.test(d.prop) &&
        !/^(transparent|none|inherit|initial)$/i.test(stripImportantFlag(d.value))
    );

  const kept: string[] = [];
  for (const decl of decls) {
    if (options.isRoot && ROOT_STRIPPED_PROP_RE.test(decl.prop)) {
      continue;
    }
    let cleanVal = stripImportantFlag(decl.value);
    if (!cleanVal) continue;

    // Avoid automatically rendering main body/paragraph text in Thin (100), ExtraLight (200), or Light (300)
    if (/^font-weight$/i.test(decl.prop) && (options.isRoot || options.isParagraphOrBody)) {
      const lowerWeight = cleanVal.toLowerCase();
      const numericWeight = Number(lowerWeight);
      if (
        lowerWeight === 'lighter' ||
        (Number.isFinite(numericWeight) && numericWeight > 0 && numericWeight < 400)
      ) {
        cleanVal = '400';
      }
    }

    if (/^color$/i.test(decl.prop) && !hasExplicitBackground) {
      if (options.stripDarkInk && isLowContrastDarkNeutralInk(cleanVal)) {
        continue;
      }
      if (options.stripLightInk && isNearWhiteNeutralInk(cleanVal)) {
        continue;
      }
    }

    kept.push(`${decl.prop}: ${cleanVal};`);
  }
  return kept.join(' ');
}

export function sanitizeAndScopeEpubCss(
  rawCss: string,
  cssBaseDir: string,
  imageUrlByPath: Record<string, string>,
  fontUrlByPath: Record<string, string>
): { css: string; fontFamilies: string[]; hasEmbeddedFontFace: boolean } {
  if (!rawCss || !rawCss.trim()) return { css: '', fontFamilies: [], hasEmbeddedFontFace: false };

  let cleaned = rawCss
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .replace(/<\/?style\b[^>]*>/gi, '')
    .replace(/@import\b[^;]+;?/gi, '')
    .replace(/@namespace\b[^;]+;?/gi, '')
    .replace(/expression\s*\([^)]*\)/gi, 'none')
    .replace(/(?:javascript|vbscript):-?/gi, '')
    .replace(/-moz-binding\s*:[^;{}]+;?/gi, '');

  // Rewrite url(...) asset references to embedded offline data URLs
  cleaned = cleaned.replace(
    /url\(\s*(?:"([^"]*)"|'([^']*)'|([^)]*))\s*\)/gi,
    (_full, dq?: string, sq?: string, uq?: string) => {
      const rawUrl = (dq ?? sq ?? uq ?? '').trim();
      if (!rawUrl) return 'none';
      if (/^data:/i.test(rawUrl)) {
        return /data:(?:font\/|image\/|application\/(?:font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(
          rawUrl
        ) && !/["'()\\<>\r\n]/.test(rawUrl)
          ? `url("${rawUrl}")`
          : 'none';
      }
      if (/^(https?:|mailto:|javascript:)/i.test(rawUrl)) {
        return 'none';
      }
      const resolved = resolveRelativePath(cssBaseDir, safeDecodeUriComponent(rawUrl));
      const mapped =
        fontUrlByPath[resolved] ||
        imageUrlByPath[resolved] ||
        fontUrlByPath[rawUrl] ||
        imageUrlByPath[rawUrl];
      if (mapped && mapped !== LAZY_IMAGE_SENTINEL && !/["'()\\<>\r\n]/.test(mapped)) {
        return `url("${mapped}")`;
      }
      return 'none';
    }
  );

  const fontFamilies: string[] = [];
  let hasEmbeddedFontFace = false;

  const processBlocks = (cssText: string): string => {
    const blocks = splitTopLevelCssBlocks(cssText);
    const localOut: string[] = [];

    for (const block of blocks) {
      const lowerHeader = block.header.toLowerCase();
      if (lowerHeader.startsWith('@font-face')) {
        // Only register & emit @font-face if src actually resolved to real embedded font binary data URLs
        const hasRealEmbeddedSrc =
          /src\s*:[^;{}]*url\(\s*["']?data:(?:font\/|application\/(?:font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(
            block.body
          );
        if (hasRealEmbeddedSrc) {
          hasEmbeddedFontFace = true;
          const famMatch = block.body.match(
            /font-family\s*:\s*(?:"([^"]+)"|'([^']+)'|([^;{}]+))/i
          );
          if (famMatch) {
            const fam = (famMatch[1] ?? famMatch[2] ?? famMatch[3] ?? '').trim();
            if (fam && !fontFamilies.includes(fam)) {
              fontFamilies.push(fam);
            }
          }
          const withDisplaySwap = /font-display\s*:/i.test(block.body)
            ? block.body
            : `${block.body.trim().replace(/;?$/, ';')} font-display: swap;`;
          localOut.push(`@font-face {\n${withDisplaySwap}\n}`);
        }
      } else if (lowerHeader.startsWith('@media') || lowerHeader.startsWith('@supports')) {
        const inner = processBlocks(block.body);
        if (inner.trim()) {
          localOut.push(`${block.header} {\n${inner}\n}`);
        }
      } else if (
        lowerHeader.startsWith('@keyframes') ||
        lowerHeader.startsWith('@-webkit-keyframes')
      ) {
        localOut.push(`${block.header} {\n${block.body}\n}`);
      } else if (lowerHeader.startsWith('@page')) {
        continue;
      } else {
        const rawSelectors = block.header
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean);
        const rootSelectors = rawSelectors.filter(isRootCssSelector);
        const childSelectors = rawSelectors.filter((s) => !isRootCssSelector(s));

        if (rootSelectors.length > 0) {
          const rootDecls = sanitizeDeclarations(block.body, {
            isRoot: true,
            isParagraphOrBody: true,
          });
          const scopedRoot = Array.from(new Set(rootSelectors.map(scopeSingleSelector).filter(Boolean)));
          if (rootDecls && scopedRoot.length > 0) {
            localOut.push(`${scopedRoot.join(', ')} {\n${rootDecls}\n}`);
          }
        }

        if (childSelectors.length > 0) {
          const targetsBodyText = childSelectors.some((s) =>
            /^(?:\.bookflow-reader-prose\b.*\s)?(?:p|div|li|blockquote)(?:[.\s:#\[]|$)/i.test(s)
          );
          const childDecls = sanitizeDeclarations(block.body, {
            isRoot: false,
            isParagraphOrBody: targetsBodyText,
          });
          const scopedChild = childSelectors.map(scopeSingleSelector).filter(Boolean);
          if (childDecls && scopedChild.length > 0) {
            localOut.push(`${scopedChild.join(', ')} {\n${childDecls}\n}`);
          }
        }
      }
    }

    return localOut.join('\n');
  };

  return {
    css: processBlocks(cleaned),
    fontFamilies,
    hasEmbeddedFontFace,
  };
}

/**
 * Normalizes already-persisted `book.embeddedCss` at render time so older IndexedDB books
 * immediately benefit from root box-model stripping, `!important` removal, and dark/light ink guard.
 */
export function sanitizeRuntimeEmbeddedCss(
  embeddedCss: string | undefined,
  options: { isDarkTheme: boolean; overrideBookColor: boolean }
): string {
  if (!embeddedCss || !embeddedCss.trim()) return '';

  const processBlocks = (cssText: string): string => {
    const blocks = splitTopLevelCssBlocks(cssText);
    const localOut: string[] = [];

    for (const block of blocks) {
      const lowerHeader = block.header.toLowerCase();
      if (
        lowerHeader.startsWith('@font-face') ||
        lowerHeader.startsWith('@keyframes') ||
        lowerHeader.startsWith('@-webkit-keyframes')
      ) {
        localOut.push(`${block.header} {\n${block.body}\n}`);
      } else if (lowerHeader.startsWith('@media') || lowerHeader.startsWith('@supports')) {
        const inner = processBlocks(block.body);
        if (inner.trim()) {
          localOut.push(`${block.header} {\n${inner}\n}`);
        }
      } else if (lowerHeader.startsWith('@page')) {
        continue;
      } else {
        const rawSelectors = block.header
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean);
        const rootSelectors = rawSelectors.filter(isRootCssSelector);
        const childSelectors = rawSelectors.filter((s) => !isRootCssSelector(s));

        const stripDarkInk = options.isDarkTheme && !options.overrideBookColor;
        const stripLightInk = !options.isDarkTheme && !options.overrideBookColor;

        if (rootSelectors.length > 0) {
          const decls = sanitizeDeclarations(block.body, {
            isRoot: true,
            isParagraphOrBody: true,
            stripDarkInk,
            stripLightInk,
          });
          if (decls) {
            localOut.push(`${rootSelectors.join(', ')} {\n${decls}\n}`);
          }
        }

        if (childSelectors.length > 0) {
          const targetsBodyText = childSelectors.some((s) =>
            /^(?:\.bookflow-reader-prose(?:\.bf-epub-css)?\s+)?(?:p|div|li|blockquote)(?:[.\s:#\[]|$)/i.test(
              s
            )
          );
          const decls = sanitizeDeclarations(block.body, {
            isRoot: false,
            isParagraphOrBody: targetsBodyText,
            stripDarkInk,
            stripLightInk: false,
          });
          if (decls) {
            localOut.push(`${childSelectors.join(', ')} {\n${decls}\n}`);
          }
        }
      }
    }

    return localOut.join('\n');
  };

  return processBlocks(embeddedCss);
}
