import { ChapterData } from '../types/bookflow';
import { decodeXmlEntities } from './xmlEntities';

export interface ResolvedFootnotePopup {
  label: string;
  contentHtml: string;
  plainText: string;
  targetChapterIndex: number;
  fragmentId: string | null;
}

export type ResolvedEpubLink =
  | { kind: 'external'; url: string }
  | { kind: 'footnote'; footnote: ResolvedFootnotePopup }
  | { kind: 'chapter'; chapterIndex: number; fragmentId: string | null }
  | { kind: 'none' };

function stripHtmlTags(html: string): string {
  return decodeXmlEntities(html.replace(/<[^>]+>/g, ' '))
    .replace(/\s+/g, ' ')
    .trim();
}

function escapeRegExp(val: string): string {
  return val.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function normalizePath(path: string): string {
  return path.replace(/^\/+/, '').replace(/\/{2,}/g, '/').toLowerCase();
}

export function findChapterIndexByHref(
  chapters: ChapterData[],
  targetPath: string,
  currentChapterIndex: number
): number {
  const cleanPath = targetPath.split('#')[0].split('?')[0].trim();
  if (!cleanPath) return currentChapterIndex;

  const normTarget = normalizePath(cleanPath);
  const exactIdx = chapters.findIndex((c) => normalizePath(c.href) === normTarget);
  if (exactIdx !== -1) return exactIdx;

  // Fallback: match by trailing path / filename when relative paths differ slightly
  const targetFile = normTarget.split('/').pop() || normTarget;
  const suffixIdx = chapters.findIndex((c) => {
    const cNorm = normalizePath(c.href);
    return cNorm.endsWith(`/${normTarget}`) || cNorm.split('/').pop() === targetFile;
  });
  return suffixIdx;
}

/**
 * Extracts the inner or full block HTML of an element matching id="..." or name="..."
 * inside a chapter's HTML string using balanced tag scanning.
 */
export function extractElementHtmlById(html: string, fragmentId: string): string | null {
  if (!fragmentId || !html) return null;
  const escapedId = escapeRegExp(fragmentId);
  const startRegex = new RegExp(
    `<([a-zA-Z0-9:-]+)\\b[^>]*(?:\\bid|\\bname)\\s*=\\s*(?:"${escapedId}"|'${escapedId}')[^>]*>`,
    'i'
  );
  const match = startRegex.exec(html);
  if (!match) return null;

  const tagName = match[1].toLowerCase();
  const startIdx = match.index;
  const openTagEnd = startIdx + match[0].length;

  // Self-closing or void elements (e.g. <a id="fn1"/> followed by sibling text in same parent)
  const isSelfClosing = /\/>$/.test(match[0]);
  const isVoid =
    isSelfClosing || /^(br|hr|img|input|meta|link|area|base|col|embed|param|source|track|wbr)$/i.test(tagName);

  if (isVoid || tagName === 'a') {
    let scanStart = openTagEnd;
    if (tagName === 'a' && !isSelfClosing) {
      const closeRel = html.slice(openTagEnd).search(/<\/a\s*>/i);
      if (closeRel !== -1) {
        const inner = html.slice(openTagEnd, openTagEnd + closeRel).trim();
        const innerText = stripHtmlTags(inner);
        // If <a> itself wraps the full footnote explanation rather than a short marker like [1]
        if (innerText.length > 8 && !/^(?:\[\s*\d+\s*\]|\(\s*\d+\s*\)|\d{1,3}|[*†‡§]+)$/i.test(innerText)) {
          return inner;
        }
        const closeMatch = html.slice(openTagEnd + closeRel).match(/^<\/a\s*>/i);
        scanStart = openTagEnd + closeRel + (closeMatch ? closeMatch[0].length : 4);
      }
    }

    // Capture surrounding paragraph/block if anchor is a bookmark or marker inside a note paragraph
    const afterText = html.slice(scanStart);
    const nextBlockClose = afterText.search(/<\/(p|div|li|aside|dd|blockquote|section|td)\s*>/i);
    if (nextBlockClose !== -1) {
      const snippet = afterText.slice(0, nextBlockClose).trim();
      if (stripHtmlTags(snippet).length > 0) {
        return snippet;
      }
    }
    return null;
  }

  // Scan nested open/close tags of the same tagName
  const tagScanner = new RegExp(`<(\\/)?${escapeRegExp(tagName)}\\b[^>]*>`, 'gi');
  tagScanner.lastIndex = openTagEnd;
  let depth = 1;
  let scanMatch: RegExpExecArray | null;
  while ((scanMatch = tagScanner.exec(html)) !== null) {
    const isClosing = Boolean(scanMatch[1]);
    const isSelf = /\/>$/.test(scanMatch[0]);
    if (isClosing) {
      depth -= 1;
      if (depth === 0) {
        return html.slice(openTagEnd, scanMatch.index).trim();
      }
    } else if (!isSelf) {
      depth += 1;
    }
  }

  return html.slice(openTagEnd, openTagEnd + 600).trim() || null;
}

function cleanFootnoteContentHtml(rawHtml: string): string {
  // Remove common back-to-text links (↩, ↑, [back], etc.)
  return rawHtml
    .replace(/<a\b[^>]*>\s*(?:↩|↵|↑|\^|\[?\s*back\s*\]?|return)\s*<\/a>/gi, '')
    .trim();
}

export function looksLikeFootnoteReference(params: {
  linkText: string;
  href: string;
  epubType?: string;
  role?: string;
  className?: string;
  targetChapterHref?: string;
  fragmentId?: string | null;
  extractedTargetHtml?: string | null;
}): boolean {
  const {
    linkText,
    epubType = '',
    role = '',
    className = '',
    targetChapterHref = '',
    fragmentId = '',
    extractedTargetHtml = '',
  } = params;

  const lowerType = `${epubType} ${role} ${className}`.toLowerCase();
  if (lowerType.includes('noteref') || lowerType.includes('footnote') || lowerType.includes('endnote')) {
    return true;
  }

  const trimmedText = linkText.trim();
  const isBracketedOrShortMarker =
    /^(?:\[\s*\d+\s*\]|\(\s*\d+\s*\)|\d{1,3}|[*†‡§]+|note\s*\d+|fn\s*\d+)$/i.test(trimmedText);

  if (!fragmentId) return false;

  const lowerFrag = fragmentId.toLowerCase();
  const lowerTargetHref = targetChapterHref.toLowerCase();
  const hasNoteIdSignal =
    /(?:^|[-_])(fn|ftn|note|endnote|footnote|rearnote|comment)\d*/i.test(lowerFrag) ||
    /(?:footnote|endnote|notes)/i.test(lowerTargetHref);

  if (hasNoteIdSignal) return true;

  if (isBracketedOrShortMarker && extractedTargetHtml) {
    const plain = stripHtmlTags(extractedTargetHtml);
    if (plain.length > 0 && plain.length <= 1600) {
      return true;
    }
  }

  return false;
}

export function resolveEpubInternalLink(params: {
  rawHref: string;
  epubHref?: string | null;
  linkText: string;
  epubType?: string;
  role?: string;
  className?: string;
  chapters: ChapterData[];
  currentChapterIndex: number;
}): ResolvedEpubLink {
  const effectiveHref = (params.epubHref || params.rawHref || '').trim();
  if (!effectiveHref || effectiveHref === '#') {
    return { kind: 'none' };
  }

  if (/^(https?:\/\/|mailto:|tel:)/i.test(effectiveHref)) {
    return { kind: 'external', url: effectiveHref };
  }

  const hashIdx = effectiveHref.indexOf('#');
  const pathPart = hashIdx === -1 ? effectiveHref : effectiveHref.slice(0, hashIdx);
  const fragmentId = hashIdx === -1 ? null : effectiveHref.slice(hashIdx + 1) || null;

  const targetChapterIndex = findChapterIndexByHref(
    params.chapters,
    pathPart,
    params.currentChapterIndex
  );

  if (targetChapterIndex < 0 || targetChapterIndex >= params.chapters.length) {
    return { kind: 'none' };
  }

  const targetChapter = params.chapters[targetChapterIndex];

  if (fragmentId) {
    const rawTargetHtml = extractElementHtmlById(targetChapter.htmlContent, fragmentId);
    if (
      rawTargetHtml &&
      looksLikeFootnoteReference({
        linkText: params.linkText,
        href: effectiveHref,
        epubType: params.epubType,
        role: params.role,
        className: params.className,
        targetChapterHref: targetChapter.href,
        fragmentId,
        extractedTargetHtml: rawTargetHtml,
      })
    ) {
      const cleanedHtml = cleanFootnoteContentHtml(rawTargetHtml);
      const plainText = stripHtmlTags(cleanedHtml);
      if (plainText) {
        const cleanLabel = params.linkText.replace(/[\[\]()]/g, '').trim() || 'Note';
        return {
          kind: 'footnote',
          footnote: {
            label: cleanLabel,
            contentHtml: cleanedHtml,
            plainText,
            targetChapterIndex,
            fragmentId,
          },
        };
      }
    }
  }

  return {
    kind: 'chapter',
    chapterIndex: targetChapterIndex,
    fragmentId,
  };
}
