import JSZip from 'jszip';
import { BookImageAsset, BookRecord, ChapterData } from '../types/bookflow';
import {
  downscaleImageBlobToDataUrl,
  LAZY_IMAGE_PLACEHOLDER_SRC,
  LAZY_IMAGE_SENTINEL,
} from './imageAssetUrl';

export interface ParseEpubOptions {
  inlineChapterImages?: boolean;
  /**
   * Called with every image the moment it is extracted, so the caller can persist it
   * immediately. When supplied, the parser drops each image's bytes after the callback
   * resolves and keeps only its metadata, which keeps a 150 MB illustrated EPUB to
   * roughly one image in memory at a time instead of the whole library.
   */
  onImageAsset?: (asset: BookImageAsset) => Promise<void> | void;
}

export interface ParsedOpfManifestItem {
  id: string;
  href: string;
  mediaType: string;
  properties: string;
}

export interface ParsedOpfResult {
  title: string;
  author: string;
  description: string;
  coverHref: string | null;
  tocHref: string | null;
  tocIsNav: boolean;
  manifestById: Record<string, ParsedOpfManifestItem>;
  spineIds: string[];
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

const NAMED_XML_HTML_ENTITIES: Record<string, string> = {
  amp: '&',
  lt: '<',
  gt: '>',
  quot: '"',
  apos: "'",
  nbsp: ' ',
  ndash: '–',
  mdash: '—',
  lsquo: '‘',
  rsquo: '’',
  ldquo: '“',
  rdquo: '”',
  hellip: '…',
  copy: '©',
  reg: '®',
  trade: '™',
  bull: '•',
  middot: '·',
  sect: '§',
  deg: '°',
  times: '×',
};

export function decodeXmlEntities(text: string): string {
  return text.replace(/&(#x[0-9a-f]+|#[0-9]+|[a-z][a-z0-9]*);/gi, (full, entity: string) => {
    const lower = entity.toLowerCase();
    if (lower.startsWith('#x')) {
      const code = parseInt(lower.slice(2), 16);
      return Number.isFinite(code) && code > 0 && code <= 0x10ffff
        ? String.fromCodePoint(code)
        : full;
    }
    if (lower.startsWith('#')) {
      const code = parseInt(lower.slice(1), 10);
      return Number.isFinite(code) && code > 0 && code <= 0x10ffff
        ? String.fromCodePoint(code)
        : full;
    }
    return NAMED_XML_HTML_ENTITIES[lower] ?? full;
  });
}

function safeDecodeUriComponent(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

function findZipEntry(zip: JSZip, targetPath: string): JSZip.JSZipObject | null {
  if (!targetPath) return null;
  const normalized = targetPath.replace(/^\/+/, '').replace(/^\.\//, '');
  const decoded = safeDecodeUriComponent(normalized);

  const direct = zip.file(targetPath) || zip.file(normalized) || zip.file(decoded);
  if (direct) return direct;

  const lowerTarget = decoded.toLowerCase();
  for (const [entryKey, entryObj] of Object.entries(zip.files)) {
    if (entryObj.dir) continue;
    const normEntry = entryKey.replace(/^\/+/, '').replace(/^\.\//, '').toLowerCase();
    if (normEntry === lowerTarget || safeDecodeUriComponent(normEntry) === lowerTarget) {
      return entryObj;
    }
  }
  return null;
}

function escapeAttrValue(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function getAttr(tag: string, attrName: string): string | null {
  const regex = new RegExp(`(?:^|[\\s/])${attrName}\\s*=\\s*(?:"([^"]*)"|'([^']*)')`, 'i');
  const match = tag.match(regex);
  if (!match) return null;
  return decodeXmlEntities(match[1] ?? match[2] ?? '');
}

export function parseContainerXml(xml: string): string | null {
  const rootfileMatch = xml.match(/<rootfile\b[^>]*>/i);
  if (!rootfileMatch) return null;
  return getAttr(rootfileMatch[0], 'full-path');
}

export function parseOpfDocument(opfXml: string, opfBaseDir: string): ParsedOpfResult {
  const titleMatch = opfXml.match(/<dc:title\b[^>]*>([\s\S]*?)<\/dc:title>/i);
  const creatorMatches = Array.from(opfXml.matchAll(/<dc:creator\b[^>]*>([\s\S]*?)<\/dc:creator>/gi));
  const descMatch = opfXml.match(/<dc:description\b[^>]*>([\s\S]*?)<\/dc:description>/i);

  const title = titleMatch ? decodeXmlEntities(titleMatch[1].replace(/<[^>]+>/g, '').trim()) : 'Untitled Book';
  const authors = Array.from(
    new Set(
      creatorMatches
        .map((m) => decodeXmlEntities((m[1] || '').replace(/<[^>]+>/g, '').trim()))
        .filter(Boolean)
    )
  );
  const author = authors.length > 0 ? authors.join(', ') : 'Unknown Author';
  const description = descMatch ? decodeXmlEntities(descMatch[1].replace(/<[^>]+>/g, '').trim()) : '';

  const manifestById: Record<string, ParsedOpfManifestItem> = {};
  const itemRegex = /<item\b[^>]*\/?>/gi;
  let itemMatch: RegExpExecArray | null;
  while ((itemMatch = itemRegex.exec(opfXml)) !== null) {
    const tag = itemMatch[0];
    const id = getAttr(tag, 'id');
    const href = getAttr(tag, 'href');
    const mediaType = getAttr(tag, 'media-type') || '';
    const properties = getAttr(tag, 'properties') || '';
    if (id && href) {
      manifestById[id] = {
        id,
        href: resolveRelativePath(opfBaseDir, safeDecodeUriComponent(href)),
        mediaType,
        properties,
      };
    }
  }

  let coverId: string | null = null;
  const metaRegex = /<meta\b[^>]*\/?>/gi;
  let metaMatch: RegExpExecArray | null;
  while ((metaMatch = metaRegex.exec(opfXml)) !== null) {
    if (getAttr(metaMatch[0], 'name') === 'cover') {
      coverId = getAttr(metaMatch[0], 'content');
      break;
    }
  }

  let coverHref: string | null = null;
  if (coverId && manifestById[coverId]) {
    coverHref = manifestById[coverId].href;
  } else {
    const propCover = Object.values(manifestById).find((item) =>
      item.properties.split(/\s+/).includes('cover-image')
    );
    if (propCover) coverHref = propCover.href;
  }

  const spineMatch = opfXml.match(/<spine\b([^>]*)>([\s\S]*?)<\/spine>/i);
  const spineIds: string[] = [];
  let tocId: string | null = null;
  if (spineMatch) {
    tocId = getAttr(spineMatch[1], 'toc');
    const itemrefRegex = /<itemref\b[^>]*\/?>/gi;
    let refMatch: RegExpExecArray | null;
    while ((refMatch = itemrefRegex.exec(spineMatch[2])) !== null) {
      const idref = getAttr(refMatch[0], 'idref');
      if (idref) spineIds.push(idref);
    }
  }

  let tocHref: string | null = null;
  let tocIsNav = false;
  const navItem = Object.values(manifestById).find((item) =>
    item.properties.split(/\s+/).includes('nav')
  );
  if (navItem) {
    tocHref = navItem.href;
    tocIsNav = true;
  } else if (tocId && manifestById[tocId]) {
    tocHref = manifestById[tocId].href;
  } else {
    const ncxItem = Object.values(manifestById).find(
      (item) => item.mediaType === 'application/x-dtbncx+xml'
    );
    if (ncxItem) tocHref = ncxItem.href;
  }

  return {
    title: title || 'Untitled Book',
    author: author || 'Unknown Author',
    description,
    coverHref,
    tocHref,
    tocIsNav,
    manifestById,
    spineIds,
  };
}

export function parseTocDocument(
  tocXml: string,
  isNavHtml: boolean,
  tocBaseDir: string
): Record<string, string> {
  const titleByHref: Record<string, string> = {};
  if (isNavHtml) {
    const linkRegex = /<a\b([^>]*)>([\s\S]*?)<\/a>/gi;
    let match: RegExpExecArray | null;
    while ((match = linkRegex.exec(tocXml)) !== null) {
      const href = getAttr(match[1], 'href');
      const label = decodeXmlEntities(match[2].replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim());
      if (href && label) {
        const resolved = resolveRelativePath(tocBaseDir, safeDecodeUriComponent(href));
        if (resolved && !titleByHref[resolved]) {
          titleByHref[resolved] = label;
        }
      }
    }
  } else {
    const navPointRegex = /<navPoint\b[^>]*>([\s\S]*?)<\/navPoint>/gi;
    let match: RegExpExecArray | null;
    while ((match = navPointRegex.exec(tocXml)) !== null) {
      const block = match[1];
      const textMatch = block.match(/<text\b[^>]*>([\s\S]*?)<\/text>/i);
      const contentMatch = block.match(/<content\b[^>]*\/?>/i);
      if (textMatch && contentMatch) {
        const label = decodeXmlEntities(textMatch[1].replace(/<[^>]+>/g, '').trim());
        const src = getAttr(contentMatch[0], 'src');
        if (label && src) {
          const resolved = resolveRelativePath(tocBaseDir, safeDecodeUriComponent(src));
          if (resolved && !titleByHref[resolved]) {
            titleByHref[resolved] = label;
          }
        }
      }
    }
  }
  return titleByHref;
}

const SCOPE_PREFIX = '.bookflow-reader-prose.bf-epub-css';

function splitTopLevelCssBlocks(css: string): Array<{ header: string; body: string }> {
  const blocks: Array<{ header: string; body: string }> = [];
  let i = 0;
  const len = css.length;

  while (i < len) {
    // Skip whitespace & stray semicolons
    while (i < len && /[\s;]/.test(css[i])) i++;
    if (i >= len) break;

    const headerStart = i;
    while (i < len && css[i] !== '{' && css[i] !== ';') {
      i++;
    }
    if (i >= len) break;

    // Top-level at-rule statement like @charset "...";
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

function scopeSingleSelector(sel: string): string {
  const trimmed = sel.trim();
  if (!trimmed) return '';
  if (/^(html|body|:root)$/i.test(trimmed)) {
    return SCOPE_PREFIX;
  }
  const rootReplaced = trimmed.replace(/^(?:html|body|:root)(?=[\s.:#\[>+~])/i, SCOPE_PREFIX);
  if (rootReplaced.startsWith(SCOPE_PREFIX)) {
    return rootReplaced;
  }
  return `${SCOPE_PREFIX} ${trimmed}`;
}

function stripRootPageBackgrounds(declarations: string): string {
  return declarations
    .replace(/\bbackground(?:-color|-image)?\s*:[^;{}]+;?/gi, '')
    .trim();
}

export function sanitizeAndScopeEpubCss(
  rawCss: string,
  cssBaseDir: string,
  imageUrlByPath: Record<string, string>,
  fontUrlByPath: Record<string, string>
): { css: string; fontFamilies: string[] } {
  if (!rawCss || !rawCss.trim()) return { css: '', fontFamilies: [] };

  let cleaned = rawCss
    .replace(/\/\*[\s\S]*?\*\//g, '')
    .replace(/<\/?style\b[^>]*>/gi, '')
    .replace(/@import\b[^;]+;?/gi, '')
    .replace(/@namespace\b[^;]+;?/gi, '')
    .replace(/expression\s*\([^)]*\)/gi, 'none')
    .replace(/(?:javascript|vbscript):-?/gi, '')
    .replace(/-moz-binding\s*:[^;{}]+;?/gi, '');

  // Rewrite url(...) asset references to embedded offline data URLs
  cleaned = cleaned.replace(/url\(\s*(?:"([^"]*)"|'([^']*)'|([^)]*))\s*\)/gi, (full, dq?: string, sq?: string, uq?: string) => {
    const rawUrl = (dq ?? sq ?? uq ?? '').trim();
    if (!rawUrl) return 'none';
    if (/^data:/i.test(rawUrl)) {
      return /data:(?:font\/|image\/|application\/(?:font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(rawUrl) &&
        !/["'()\\<>\r\n]/.test(rawUrl)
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
  });

  const fontFamilies: string[] = [];
  const outBlocks: string[] = [];

  const processBlocks = (cssText: string): string => {
    const blocks = splitTopLevelCssBlocks(cssText);
    const localOut: string[] = [];

    for (const block of blocks) {
      const lowerHeader = block.header.toLowerCase();
      if (lowerHeader.startsWith('@font-face')) {
        const famMatch = block.body.match(/font-family\s*:\s*(?:"([^"]+)"|'([^']+)'|([^;{}]+))/i);
        if (famMatch) {
          const fam = (famMatch[1] ?? famMatch[2] ?? famMatch[3] ?? '').trim();
          if (fam && !fontFamilies.includes(fam)) {
            fontFamilies.push(fam);
          }
        }
        // Only emit @font-face if src resolved cleanly to data URL or local
        if (block.body.includes('src:') || block.body.includes('src :')) {
          localOut.push(`@font-face {\n${block.body}\n}`);
        }
      } else if (lowerHeader.startsWith('@media') || lowerHeader.startsWith('@supports')) {
        const inner = processBlocks(block.body);
        if (inner.trim()) {
          localOut.push(`${block.header} {\n${inner}\n}`);
        }
      } else if (lowerHeader.startsWith('@keyframes') || lowerHeader.startsWith('@-webkit-keyframes')) {
        localOut.push(`${block.header} {\n${block.body}\n}`);
      } else if (lowerHeader.startsWith('@page')) {
        // Ignore @page print rules in digital viewport
        continue;
      } else {
        const rawSelectors = block.header.split(',').map((s) => s.trim()).filter(Boolean);
        const scopedSelectors = rawSelectors.map(scopeSingleSelector).filter(Boolean);
        if (scopedSelectors.length === 0) continue;

        const targetsRootOnly = rawSelectors.every((s) => /^(html|body|:root)$/i.test(s));
        const decls = targetsRootOnly ? stripRootPageBackgrounds(block.body) : block.body;
        if (decls) {
          localOut.push(`${scopedSelectors.join(', ')} {\n${decls}\n}`);
        }
      }
    }

    return localOut.join('\n');
  };

  const scoped = processBlocks(cleaned);
  if (scoped) outBlocks.push(scoped);

  return {
    css: outBlocks.join('\n'),
    fontFamilies,
  };
}

export function sanitizeChapterHtml(
  rawHtml: string,
  chapterBaseDir: string,
  imageUrlByPath: Record<string, string>,
  currentChapterHref = ''
): { html: string; plainText: string; extractedTitle: string | null; extractedStyleCss: string } {
  // Collect inline <style> blocks before stripping
  const inlineStyles: string[] = [];
  const styleRegex = /<style\b[^>]*>([\s\S]*?)<\/style>/gi;
  let styleMatch: RegExpExecArray | null;
  while ((styleMatch = styleRegex.exec(rawHtml)) !== null) {
    if (styleMatch[1]?.trim()) {
      inlineStyles.push(styleMatch[1]);
    }
  }

  const bodyMatch = rawHtml.match(/<body\b[^>]*>([\s\S]*?)<\/body>/i);
  let html = bodyMatch ? bodyMatch[1] : rawHtml;

  // Strip dangerous block/void elements completely
  html = html
    .replace(/<(script|style|iframe|object|embed|applet|form|textarea|select|noscript|template)\b[^>]*>[\s\S]*?<\/\1>/gi, '')
    .replace(/<(script|style|link|iframe|object|embed|applet|meta|base|input|button)\b[^>]*\/?>/gi, '');

  // Strip inline event handlers (including slash-separated e.g. <img/onload=...>) and unsafe URI schemes
  html = html.replace(/<([a-zA-Z0-9:-]+)([^>]*)>/g, (full, tagName: string, attrs: string) => {
    if (!attrs) return full;
    const cleaned = attrs
      .replace(/(?:^|[\s/])on[a-z0-9_-]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, ' ')
      .replace(
        /\b(href|src|xlink:href|action|formaction|poster)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))/gi,
        (attrFull, attrName: string, dq?: string, sq?: string, uq?: string) => {
          const val = (dq ?? sq ?? uq ?? '').replace(/[\u0000-\u0020]+/g, '').toLowerCase();
          if (
            val.startsWith('javascript:') ||
            val.startsWith('vbscript:') ||
            (val.startsWith('data:') && !val.startsWith('data:image/'))
          ) {
            return `${attrName}="#"`;
          }
          return attrFull;
        }
      );
    return `<${tagName}${cleaned}>`;
  });

  // Rewrite <img src="..."> to extracted safe offline data URLs or lazy asset placeholders
  html = html.replace(/<img\b([^>]*)>/gi, (full, attrs: string) => {
    const src = getAttr(attrs, 'src');
    if (!src) return full;
    const resolved = resolveRelativePath(chapterBaseDir, safeDecodeUriComponent(src));
    const matchedKey = imageUrlByPath[resolved] ? resolved : imageUrlByPath[src] ? src : null;
    const mapped = matchedKey ? imageUrlByPath[matchedKey] : undefined;
    if (mapped) {
      const cleanedAttrs = attrs
        .replace(/\bsrc\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/i, '')
        .trim();
      const emitSrc = mapped === LAZY_IMAGE_SENTINEL ? LAZY_IMAGE_PLACEHOLDER_SRC : mapped;
      return `<img ${cleanedAttrs} src="${escapeAttrValue(emitSrc)}" data-epub-path="${escapeAttrValue(matchedKey!)}" loading="lazy" />`.replace(/\s+/g, ' ');
    }
    return full;
  });

  // Rewrite <svg><image xlink:href="..." / href="..."> to extracted offline data URLs or lazy placeholders
  html = html.replace(/<image\b([^>]*)>/gi, (full, attrs: string) => {
    const xlinkHref = getAttr(attrs, 'xlink:href');
    const plainHref = getAttr(attrs, 'href');
    const rawRef = xlinkHref || plainHref;
    if (!rawRef) return full;
    const resolved = resolveRelativePath(chapterBaseDir, safeDecodeUriComponent(rawRef));
    const matchedKey = imageUrlByPath[resolved] ? resolved : imageUrlByPath[rawRef] ? rawRef : null;
    const mapped = matchedKey ? imageUrlByPath[matchedKey] : undefined;
    if (mapped) {
      const stripped = attrs
        .replace(/\bxlink:href\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
        .replace(/\bhref\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
        .trim();
      const emitSrc = mapped === LAZY_IMAGE_SENTINEL ? LAZY_IMAGE_PLACEHOLDER_SRC : mapped;
      return `<image ${stripped} href="${escapeAttrValue(emitSrc)}" xlink:href="${escapeAttrValue(emitSrc)}" data-epub-path="${escapeAttrValue(matchedKey!)}" />`.replace(/\s+/g, ' ');
    }
    return full;
  });

  // Rewrite internal EPUB <a href="..."> into SPA-safe data-epub-href attributes so navigation never crashes/reloads
  html = html.replace(/<a\b([^>]*)>/gi, (full, attrs: string) => {
    const rawHref = getAttr(attrs, 'href');
    if (!rawHref) return full;
    const trimmed = rawHref.trim();

    if (/^(https?:\/\/|mailto:|tel:)/i.test(trimmed)) {
      const cleanedAttrs = attrs
        .replace(/\btarget\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
        .replace(/\brel\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
        .trim();
      return `<a ${cleanedAttrs} target="_blank" rel="noopener noreferrer" data-epub-external="true">`.replace(/\s+/g, ' ');
    }

    if (trimmed === '#') {
      return `<a ${attrs.trim()}>`;
    }

    const hashIdx = trimmed.indexOf('#');
    const pathPart = hashIdx === -1 ? trimmed : trimmed.slice(0, hashIdx);
    const fragment = hashIdx === -1 ? '' : trimmed.slice(hashIdx + 1);

    let epubHref: string;
    if (!pathPart) {
      // Fragment within same file
      epubHref = currentChapterHref ? `${currentChapterHref}#${fragment}` : `#${fragment}`;
    } else {
      const resolvedPath = resolveRelativePath(chapterBaseDir, safeDecodeUriComponent(pathPart));
      epubHref = fragment ? `${resolvedPath}#${fragment}` : resolvedPath;
    }

    const cleanedAttrs = attrs
      .replace(/\bhref\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .replace(/\bdata-epub-href\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .trim();

    return `<a ${cleanedAttrs} href="#" data-epub-href="${escapeAttrValue(epubHref)}">`.replace(/\s+/g, ' ');
  });

  const headingMatch = html.match(/<h[1-3]\b[^>]*>([\s\S]*?)<\/h[1-3]>/i);
  const extractedTitle = headingMatch
    ? decodeXmlEntities(headingMatch[1].replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim())
    : null;

  const plainText = decodeXmlEntities(
    html
      .replace(/<\/(p|div|h[1-6]|li|blockquote|br)\s*>/gi, '\n')
      .replace(/<[^>]+>/g, '')
  )
    .replace(/\n{3,}/g, '\n\n')
    .trim();

  return {
    html: html.trim(),
    plainText,
    extractedTitle,
    extractedStyleCss: inlineStyles.join('\n'),
  };
}

function sanitizeSvgBuffer(buffer: ArrayBuffer): ArrayBuffer {
  const decoder = new TextDecoder('utf-8', { fatal: false });
  const raw = decoder.decode(buffer);
  const cleaned = raw
    .replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, '')
    .replace(/(?:^|[\s/])on[a-z0-9_-]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, ' ')
    .replace(/javascript:/gi, '#');
  return new TextEncoder().encode(cleaned).buffer;
}

function arrayBufferToDataUrl(buffer: ArrayBuffer, mimeType: string): string {
  const safeBuf = mimeType === 'image/svg+xml' ? sanitizeSvgBuffer(buffer) : buffer;
  const bytes = new Uint8Array(safeBuf);
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunkSize));
  }
  return `data:${mimeType};base64,${btoa(binary)}`;
}

function inferMimeType(path: string): string {
  const lower = path.toLowerCase();
  if (lower.endsWith('.png')) return 'image/png';
  if (lower.endsWith('.webp')) return 'image/webp';
  if (lower.endsWith('.gif')) return 'image/gif';
  if (lower.endsWith('.svg')) return 'image/svg+xml';
  return 'image/jpeg';
}

function inferFontMimeType(path: string): string {
  const lower = path.toLowerCase();
  if (lower.endsWith('.woff2')) return 'font/woff2';
  if (lower.endsWith('.woff')) return 'font/woff';
  if (lower.endsWith('.otf')) return 'font/otf';
  return 'font/ttf';
}

function computeEpubContentId(buffer: ArrayBuffer): string {
  const bytes = new Uint8Array(buffer);
  let h1 = 0x811c9dc5;
  let h2 = 0x01000193;
  // Exact byte hashing up to 512KB; strided uniform sampling above 512KB keeps 150MB EPUB IDs <2ms
  const step = bytes.length > 512 * 1024 ? Math.max(1, Math.floor(bytes.length / 262144)) : 1;
  for (let i = 0; i < bytes.length; i += step) {
    const b = bytes[i];
    h1 ^= b;
    h1 = Math.imul(h1, 0x01000193) >>> 0;
    h2 ^= b ^ (i & 0xff);
    h2 = Math.imul(h2, 0x85ebca6b) >>> 0;
  }
  return `epub_${h1.toString(16).padStart(8, '0')}${h2.toString(16).padStart(8, '0')}_${bytes.length.toString(36)}`;
}

async function resolveCssSmallImageUrls(
  rawCss: string,
  cssBaseDir: string,
  imageAssetsMap: Record<string, BookImageAsset>,
  baseMap: Record<string, string>,
  cache: Record<string, string>
): Promise<Record<string, string>> {
  if (!rawCss || !/url\(/i.test(rawCss)) return baseMap;
  const urlMatches = rawCss.matchAll(/url\(\s*(?:"([^"]*)"|'([^']*)'|([^)]*))\s*\)/gi);
  for (const m of urlMatches) {
    const rawUrl = (m[1] ?? m[2] ?? m[3] ?? '').trim();
    if (!rawUrl || /^(data:|https?:|mailto:|javascript:)/i.test(rawUrl)) continue;
    const resolved = resolveRelativePath(cssBaseDir, safeDecodeUriComponent(rawUrl));
    if (!resolved || cache[resolved]) continue;
    const asset = imageAssetsMap[resolved] || imageAssetsMap[rawUrl];
    if (asset && asset.blob && asset.blob.size <= 256 * 1024) {
      const buf = await asset.blob.arrayBuffer();
      cache[resolved] = arrayBufferToDataUrl(buf, asset.mimeType || inferMimeType(resolved));
    }
  }
  return Object.keys(cache).length > 0 ? { ...baseMap, ...cache } : baseMap;
}

export async function parseEpubFile(
  buffer: ArrayBuffer,
  fileName: string,
  options?: ParseEpubOptions
): Promise<{
  book: BookRecord;
  chapters: ChapterData[];
  images: BookImageAsset[];
}> {
  const inlineChapterImages = options?.inlineChapterImages ?? true;

  let zip: JSZip;
  try {
    zip = await JSZip.loadAsync(buffer);
  } catch {
    throw new Error('Unable to open file: it does not appear to be a valid EPUB archive.');
  }
  const containerEntry = findZipEntry(zip, 'META-INF/container.xml');
  if (!containerEntry) {
    throw new Error('Invalid EPUB: missing META-INF/container.xml');
  }

  const containerXml = await containerEntry.async('text');
  const opfPath = parseContainerXml(containerXml);
  const opfEntry = opfPath ? findZipEntry(zip, opfPath) : null;
  if (!opfPath || !opfEntry) {
    throw new Error('Invalid EPUB: missing package OPF file');
  }

  const opfXml = await opfEntry.async('text');
  const opfBaseDir = getParentDir(opfPath);
  const opf = parseOpfDocument(opfXml, opfBaseDir);

  let tocMap: Record<string, string> = {};
  const tocEntry = opf.tocHref ? findZipEntry(zip, opf.tocHref) : null;
  if (opf.tocHref && tocEntry) {
    const tocXml = await tocEntry.async('text');
    tocMap = parseTocDocument(tocXml, opf.tocIsNav, getParentDir(opf.tocHref));
  }

  const bookId = computeEpubContentId(buffer);

  // 1. Extract all image resources referenced in manifest
  const imageUrlByPath: Record<string, string> = {};
  const imageAssetsMap: Record<string, BookImageAsset> = {};
  const cssImageCache: Record<string, string> = {};
  let extractedImgCount = 0;

  for (const item of Object.values(opf.manifestById)) {
    if (item.mediaType.startsWith('image/') || /\.(png|jpe?g|webp|gif|svg)$/i.test(item.href)) {
      const zipFile = findZipEntry(zip, item.href);
      if (zipFile) {
        const imgBuf = await zipFile.async('arraybuffer');
        const mime = item.mediaType || inferMimeType(item.href);
        const safeBuf = mime === 'image/svg+xml' ? sanitizeSvgBuffer(imgBuf) : imgBuf;
        const shortName = item.href.split('/').pop() || 'illustration';
        const canUseBlob = !inlineChapterImages && typeof Blob !== 'undefined';

        if (canUseBlob) {
          const blob = new Blob([safeBuf], { type: mime });
          imageUrlByPath[item.href] = LAZY_IMAGE_SENTINEL;
          const asset: BookImageAsset = {
            id: `img_${bookId}_${extractedImgCount}`,
            bookId,
            chapterIndex: 0,
            chapterTitle: 'Book Asset',
            href: item.href,
            fileName: shortName,
            mimeType: mime,
            dataUrl: '',
            blob,
            byteSize: safeBuf.byteLength,
          };
          imageAssetsMap[item.href] = asset;
          if (options?.onImageAsset) {
            await options.onImageAsset(asset);
            // Bytes are safely stored by now; keep only metadata. The cover artwork is
            // retained because the shelf thumbnail is generated from it below.
            const keepBlob =
              extractedImgCount === 0 ||
              (opf.coverHref ? item.href === opf.coverHref : false) ||
              /cover/i.test(item.href);
            if (!keepBlob) delete asset.blob;
          }
        } else {
          const dataUrl = arrayBufferToDataUrl(safeBuf, mime);
          imageUrlByPath[item.href] = dataUrl;
          imageAssetsMap[item.href] = {
            id: `img_${bookId}_${extractedImgCount}`,
            bookId,
            chapterIndex: 0,
            chapterTitle: 'Book Asset',
            href: item.href,
            fileName: shortName,
            mimeType: mime,
            dataUrl,
            byteSize: safeBuf.byteLength,
          };
        }

        extractedImgCount++;
        if (extractedImgCount % 15 === 0) {
          await new Promise((resolve) => setTimeout(resolve, 0));
        }
      }
    }
  }

  // 2. Extract embedded EPUB font resources (.ttf, .otf, .woff, .woff2)
  const fontUrlByPath: Record<string, string> = {};
  for (const item of Object.values(opf.manifestById)) {
    if (
      item.mediaType.startsWith('font/') ||
      item.mediaType.includes('font') ||
      /\.(ttf|otf|woff2?|eot)$/i.test(item.href)
    ) {
      const zipFile = findZipEntry(zip, item.href);
      if (zipFile) {
        const fontBuf = await zipFile.async('arraybuffer');
        const mime = item.mediaType.includes('font')
          ? item.mediaType
          : inferFontMimeType(item.href);
        fontUrlByPath[item.href] = arrayBufferToDataUrl(fontBuf, mime);
      }
    }
  }

  // 3. Extract and scope all EPUB CSS stylesheets referenced in manifest
  const cssSegments: string[] = [];
  const epubFontSet = new Set<string>();
  for (const item of Object.values(opf.manifestById)) {
    if (item.mediaType === 'text/css' || /\.css$/i.test(item.href)) {
      const zipFile = findZipEntry(zip, item.href);
      if (zipFile) {
        const rawCss = await zipFile.async('text');
        const cssBaseDir = getParentDir(item.href);
        const cssImgMap = inlineChapterImages
          ? imageUrlByPath
          : await resolveCssSmallImageUrls(
              rawCss,
              cssBaseDir,
              imageAssetsMap,
              imageUrlByPath,
              cssImageCache
            );
        const { css, fontFamilies } = sanitizeAndScopeEpubCss(
          rawCss,
          cssBaseDir,
          cssImgMap,
          fontUrlByPath
        );
        if (css) cssSegments.push(css);
        for (const fam of fontFamilies) epubFontSet.add(fam);
      }
    }
  }

  const chapters: ChapterData[] = [];
  let totalWords = 0;
  let totalChars = 0;

  for (let i = 0; i < opf.spineIds.length; i++) {
    const spineId = opf.spineIds[i];
    const manifestItem = opf.manifestById[spineId];
    if (!manifestItem) continue;
    const chapterFile = findZipEntry(zip, manifestItem.href);
    if (!chapterFile) continue;

    const rawHtml = await chapterFile.async('text');
    const chapterBaseDir = getParentDir(manifestItem.href);
    const { html, plainText, extractedTitle, extractedStyleCss } = sanitizeChapterHtml(
      rawHtml,
      chapterBaseDir,
      imageUrlByPath,
      manifestItem.href
    );

    if (extractedStyleCss) {
      const cssImgMap = inlineChapterImages
        ? imageUrlByPath
        : await resolveCssSmallImageUrls(
            extractedStyleCss,
            chapterBaseDir,
            imageAssetsMap,
            imageUrlByPath,
            cssImageCache
          );
      const { css, fontFamilies } = sanitizeAndScopeEpubCss(
        extractedStyleCss,
        chapterBaseDir,
        cssImgMap,
        fontUrlByPath
      );
      if (css) cssSegments.push(css);
      for (const fam of fontFamilies) epubFontSet.add(fam);
    }

    if (!plainText && !/<img\b|<image\b|<svg\b/i.test(html)) continue;

    const chapterIndex = chapters.length;
    const looksLikeCoverPage =
      chapterIndex === 0 &&
      (/cover/i.test(manifestItem.href) ||
        (/<img\b|<image\b/i.test(html) && plainText.length <= 24));

    const chapterTitle =
      tocMap[manifestItem.href] ||
      extractedTitle ||
      (looksLikeCoverPage ? 'Cover' : `Chapter ${chapterIndex + 1}`);
    const wordCount = plainText ? plainText.split(/\s+/).filter(Boolean).length : 0;
    totalWords += wordCount;
    totalChars += plainText.length;

    // Tag cover images on cover pages so image-background stripper preserves rich cover artwork
    const finalHtml = looksLikeCoverPage
      ? html.replace(/<(img|image)\b/gi, '<$1 data-bf-cover="true"')
      : html;

    // Tag images discovered inside this chapter with their chapter index & title
    const imgPathMatches = finalHtml.matchAll(/data-epub-path="([^"]+)"/g);
    for (const m of imgPathMatches) {
      const pathKey = decodeXmlEntities(m[1]);
      if (imageAssetsMap[pathKey]) {
        imageAssetsMap[pathKey].chapterIndex = chapterIndex;
        imageAssetsMap[pathKey].chapterTitle = chapterTitle;
      }
    }

    chapters.push({
      id: `${bookId}::${chapterIndex}`,
      bookId,
      index: chapterIndex,
      href: manifestItem.href,
      title: chapterTitle,
      htmlContent: finalHtml,
      plainText,
      wordCount,
    });

    if (i > 0 && i % 15 === 0) {
      await new Promise((resolve) => setTimeout(resolve, 0));
    }
  }

  if (chapters.length === 0) {
    throw new Error('No readable chapters found inside EPUB archive.');
  }

  // Ensure a Cover Page chapter starts the book when cover image exists in OPF
  const coverImagePath =
    (opf.coverHref && imageAssetsMap[opf.coverHref] ? opf.coverHref : null) ||
    Object.keys(imageAssetsMap).find((k) => /cover/i.test(k)) ||
    null;
  const coverAsset =
    (coverImagePath && imageAssetsMap[coverImagePath]) ||
    Object.values(imageAssetsMap)[0] ||
    null;

  let coverUrl = coverAsset?.dataUrl || '';
  if (!coverUrl && coverAsset?.blob) {
    coverUrl = await downscaleImageBlobToDataUrl(coverAsset.blob, 420, 620, 0.82);
  }

  const firstChapterHasCover =
    Boolean(coverImagePath && chapters[0].htmlContent.includes(coverImagePath)) ||
    /^cover$/i.test(chapters[0].title.trim());

  if (coverImagePath && coverAsset && !firstChapterHasCover) {
    const cleanTitleAttr = escapeAttrValue(
      opf.title !== 'Untitled Book' ? opf.title : fileName.replace(/\.epub$/i, '')
    );
    const coverPathAttr = coverImagePath ? ` data-epub-path="${escapeAttrValue(coverImagePath)}"` : '';
    const coverChapterImgSrc =
      !inlineChapterImages && coverAsset.blob ? LAZY_IMAGE_PLACEHOLDER_SRC : coverUrl;
    const coverChapter: ChapterData = {
      id: `${bookId}::0`,
      bookId,
      index: 0,
      href: '__cover__.xhtml',
      title: 'Cover',
      htmlContent: `<div class="bf-cover-page"><img src="${escapeAttrValue(coverChapterImgSrc)}"${coverPathAttr} data-bf-cover="true" alt="${cleanTitleAttr} Cover" /></div>`,
      plainText: '',
      wordCount: 0,
    };

    const shifted = [coverChapter, ...chapters].map((ch, idx) => ({
      ...ch,
      index: idx,
      id: `${bookId}::${idx}`,
    }));
    chapters.splice(0, chapters.length, ...shifted);

    for (const img of Object.values(imageAssetsMap)) {
      if (coverImagePath && img.href === coverImagePath) {
        img.chapterIndex = 0;
        img.chapterTitle = 'Cover';
      } else {
        img.chapterIndex += 1;
      }
    }
  }

  const cleanTitle =
    opf.title !== 'Untitled Book' ? opf.title : fileName.replace(/\.epub$/i, '');

  const embeddedCss = cssSegments.join('\n').trim();
  const epubFontFamilies = Array.from(epubFontSet);

  const now = Date.now();
  const book: BookRecord = {
    id: bookId,
    title: cleanTitle,
    author: opf.author,
    description: opf.description,
    coverUrl,
    chapterCount: chapters.length,
    totalWords,
    totalChars,
    fileSizeBytes: buffer.byteLength,
    addedAt: now,
    lastReadAt: now,
    isSample: false,
    embeddedCss: embeddedCss || undefined,
    epubFontFamilies: epubFontFamilies.length > 0 ? epubFontFamilies : undefined,
  };

  return {
    book,
    chapters,
    images: Object.values(imageAssetsMap),
  };
}
