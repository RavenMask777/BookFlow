import JSZip from 'jszip';
import { BookImageAsset, BookRecord, ChapterData } from '../types/bookflow';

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

function decodeXmlEntities(text: string): string {
  return text
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;/g, "'")
    .replace(/&apos;/g, "'");
}

function safeDecodeUriComponent(value: string): string {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}

function escapeAttrValue(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function getAttr(tag: string, attrName: string): string | null {
  const regex = new RegExp(`\\b${attrName}\\s*=\\s*(?:"([^"]*)"|'([^']*)')`, 'i');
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
  const creatorMatch = opfXml.match(/<dc:creator\b[^>]*>([\s\S]*?)<\/dc:creator>/i);
  const descMatch = opfXml.match(/<dc:description\b[^>]*>([\s\S]*?)<\/dc:description>/i);

  const title = titleMatch ? decodeXmlEntities(titleMatch[1].replace(/<[^>]+>/g, '').trim()) : 'Untitled Book';
  const author = creatorMatch ? decodeXmlEntities(creatorMatch[1].replace(/<[^>]+>/g, '').trim()) : 'Unknown Author';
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

export function sanitizeChapterHtml(
  rawHtml: string,
  chapterBaseDir: string,
  imageUrlByPath: Record<string, string>
): { html: string; plainText: string; extractedTitle: string | null } {
  const bodyMatch = rawHtml.match(/<body\b[^>]*>([\s\S]*?)<\/body>/i);
  let html = bodyMatch ? bodyMatch[1] : rawHtml;

  // Strip dangerous block/void elements completely
  html = html
    .replace(/<(script|style|iframe|object|embed|applet|form|textarea|select|noscript|template)\b[^>]*>[\s\S]*?<\/\1>/gi, '')
    .replace(/<(script|style|link|iframe|object|embed|applet|meta|base|input|button)\b[^>]*\/?>/gi, '');

  // Strip inline event handlers (including slash-separated e.g. <img/onload=...>) and unsafe URI schemes
  html = html.replace(/<([a-zA-Z0-9:-]+)([^>]*)>/g, (full, tagName: string, attrs: string) => {
    if (!attrs) return full;
    let cleaned = attrs
      .replace(/(?:^|[\s/])on[a-z0-9_-]+\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, ' ')
      .replace(/\b(href|src|xlink:href|action|formaction|poster)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))/gi, (attrFull, attrName: string, dq?: string, sq?: string, uq?: string) => {
        const val = (dq ?? sq ?? uq ?? '').replace(/[\u0000-\u0020]+/g, '').toLowerCase();
        if (
          val.startsWith('javascript:') ||
          val.startsWith('vbscript:') ||
          (val.startsWith('data:') && !val.startsWith('data:image/'))
        ) {
          return `${attrName}="#"`;
        }
        return attrFull;
      });
    return `<${tagName}${cleaned}>`;
  });

  // Rewrite <img src="..."> to extracted safe offline data URLs
  html = html.replace(/<img\b([^>]*)>/gi, (full, attrs: string) => {
    const src = getAttr(attrs, 'src');
    if (!src) return full;
    const resolved = resolveRelativePath(chapterBaseDir, safeDecodeUriComponent(src));
    const mapped = imageUrlByPath[resolved] || imageUrlByPath[src];
    if (mapped) {
      const cleanedAttrs = attrs.replace(
        /\bsrc\s*=\s*(?:"[^"]*"|'[^']*')/i,
        `src="${escapeAttrValue(mapped)}" data-epub-path="${escapeAttrValue(resolved)}"`
      );
      return `<img ${cleanedAttrs.trim()} loading="lazy" />`;
    }
    return full;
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

  return { html: html.trim(), plainText, extractedTitle };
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

export async function parseEpubFile(
  buffer: ArrayBuffer,
  fileName: string
): Promise<{
  book: BookRecord;
  chapters: ChapterData[];
  images: BookImageAsset[];
}> {
  const zip = await JSZip.loadAsync(buffer);
  const containerEntry = zip.file('META-INF/container.xml');
  if (!containerEntry) {
    throw new Error('Invalid EPUB: missing META-INF/container.xml');
  }

  const containerXml = await containerEntry.async('text');
  const opfPath = parseContainerXml(containerXml);
  if (!opfPath || !zip.file(opfPath)) {
    throw new Error('Invalid EPUB: missing package OPF file');
  }

  const opfXml = await zip.file(opfPath)!.async('text');
  const opfBaseDir = getParentDir(opfPath);
  const opf = parseOpfDocument(opfXml, opfBaseDir);

  let tocMap: Record<string, string> = {};
  if (opf.tocHref && zip.file(opf.tocHref)) {
    const tocXml = await zip.file(opf.tocHref)!.async('text');
    tocMap = parseTocDocument(tocXml, opf.tocIsNav, getParentDir(opf.tocHref));
  }

  const bookId = `book_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;

  // Extract all image resources referenced in manifest
  const imageUrlByPath: Record<string, string> = {};
  const imageAssetsMap: Record<string, BookImageAsset> = {};

  for (const item of Object.values(opf.manifestById)) {
    if (item.mediaType.startsWith('image/') || /\.(png|jpe?g|webp|gif|svg)$/i.test(item.href)) {
      const zipFile = zip.file(item.href);
      if (zipFile) {
        const imgBuf = await zipFile.async('arraybuffer');
        const mime = item.mediaType || inferMimeType(item.href);
        const dataUrl = arrayBufferToDataUrl(imgBuf, mime);
        imageUrlByPath[item.href] = dataUrl;
        const shortName = item.href.split('/').pop() || 'illustration';
        imageAssetsMap[item.href] = {
          id: `img_${bookId}_${Object.keys(imageAssetsMap).length}`,
          bookId,
          chapterIndex: 0,
          chapterTitle: 'Book Asset',
          href: item.href,
          fileName: shortName,
          mimeType: mime,
          dataUrl,
        };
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
    const chapterFile = zip.file(manifestItem.href);
    if (!chapterFile) continue;

    const rawHtml = await chapterFile.async('text');
    const chapterBaseDir = getParentDir(manifestItem.href);
    const { html, plainText, extractedTitle } = sanitizeChapterHtml(
      rawHtml,
      chapterBaseDir,
      imageUrlByPath
    );

    if (!plainText && !html.includes('<img')) continue;

    const chapterIndex = chapters.length;
    const chapterTitle =
      tocMap[manifestItem.href] ||
      extractedTitle ||
      `Chapter ${chapterIndex + 1}`;
    const wordCount = plainText ? plainText.split(/\s+/).filter(Boolean).length : 0;
    totalWords += wordCount;
    totalChars += plainText.length;

    // Tag images discovered inside this chapter with their chapter index & title
    const imgPathMatches = html.matchAll(/data-epub-path="([^"]+)"/g);
    for (const m of imgPathMatches) {
      const pathKey = m[1];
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
      htmlContent: html,
      plainText,
      wordCount,
    });
  }

  if (chapters.length === 0) {
    throw new Error('No readable chapters found inside EPUB archive.');
  }

  const coverUrl =
    (opf.coverHref && imageUrlByPath[opf.coverHref]) ||
    Object.values(imageAssetsMap)[0]?.dataUrl ||
    '';

  const cleanTitle =
    opf.title !== 'Untitled Book' ? opf.title : fileName.replace(/\.epub$/i, '');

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
  };

  return {
    book,
    chapters,
    images: Object.values(imageAssetsMap),
  };
}
