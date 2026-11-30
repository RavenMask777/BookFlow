import { AnnotationItem, ChapterData, GlossaryRule } from '../types/bookflow';
import { sanitizeHexColor } from './readerFeatures';

export function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function escapeHtmlAttr(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

function escapeHtmlText(value: string): string {
  return value
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function applyGlossaryToText(text: string, rules: GlossaryRule[]): string {
  let result = text;
  for (const rule of rules) {
    if (!rule.enabled || !rule.findText.trim()) continue;
    const escaped = escapeRegExp(rule.findText);
    const pattern = rule.wholeWord ? `\\b${escaped}\\b` : escaped;
    const flags = rule.matchCase ? 'g' : 'gi';
    const regex = new RegExp(pattern, flags);
    result = result.replace(regex, () => rule.replaceText);
  }
  return result;
}

/**
 * Applies term/name replacement rules strictly to visible prose text segments
 * without altering HTML tags, attributes, entities, or image URLs.
 */
export function applyGlossaryToHtml(html: string, rules: GlossaryRule[]): string {
  const activeRules = rules.filter((r) => r.enabled && r.findText.trim().length > 0);
  if (activeRules.length === 0) return html;

  const escapedRules = activeRules.map((r) => ({
    ...r,
    replaceText: escapeHtmlText(r.replaceText),
  }));

  const segments = html.split(/(<[^>]+>)/g);
  return segments
    .map((segment) => {
      if (segment.startsWith('<') && segment.endsWith('>')) {
        return segment;
      }
      const tokens = segment.split(/(&[a-z0-9#]+;)/gi);
      return tokens
        .map((token) =>
          token.startsWith('&') && token.endsWith(';')
            ? token
            : applyGlossaryToText(token, escapedRules)
        )
        .join('');
    })
    .join('');
}

function buildAnnotationStyleAttr(anno: AnnotationItem): string {
  const hex = sanitizeHexColor(anno.color, '#38BDF8');
  switch (anno.style) {
    case 'underline':
      return `border-bottom: 2px solid ${hex}; padding-bottom: 1px;`;
    case 'strike':
      return `text-decoration: line-through; text-decoration-color: ${hex}; text-decoration-thickness: 2px;`;
    case 'wavy':
      return `text-decoration: underline wavy ${hex}; text-underline-offset: 4px;`;
    case 'fill':
    default:
      return `background-color: ${hex}3D; border-bottom: 1px solid ${hex}88; padding: 0 2px; border-radius: 3px;`;
  }
}

/**
 * Injects interactive annotation spans into chapter HTML prose.
 */
export function injectAnnotationsIntoHtml(
  html: string,
  annotations: AnnotationItem[],
  chapterIndex: number
): string {
  const relevant = annotations.filter(
    (a) => a.quote.trim().length > 0 && (a.highlightAllTerm || a.chapterIndex === chapterIndex)
  );
  if (relevant.length === 0) return html;

  const sorted = [...relevant].sort((a, b) => b.quote.length - a.quote.length);
  const matchedSingleIds = new Set<string>();

  const segments = html.split(/(<[^>]+>)/g);
  let insideAnnoDepth = 0;

  return segments
    .map((segment) => {
      if (segment.startsWith('<') && segment.endsWith('>')) {
        if (/^<span\b[^>]*bf-anno-span/i.test(segment)) {
          insideAnnoDepth++;
        } else if (insideAnnoDepth > 0 && /^<\/span>/i.test(segment)) {
          insideAnnoDepth--;
        }
        return segment;
      }

      if (insideAnnoDepth > 0 || !segment.trim()) {
        return segment;
      }

      let current = segment;
      for (const anno of sorted) {
        if (!anno.highlightAllTerm && matchedSingleIds.has(anno.id)) {
          continue;
        }
        const escaped = escapeRegExp(anno.quote);
        const styleAttr = buildAnnotationStyleAttr(anno);
        const titleAttr = anno.noteText ? ` title="${escapeHtmlAttr(anno.noteText)}"` : '';
        const makeReplacement = (matched: string) =>
          `<span class="bf-anno-span" data-anno-id="${escapeHtmlAttr(anno.id)}" style="${styleAttr}"${titleAttr}>${matched}</span>`;

        // Skip any span already wrapped by an earlier (longer/higher-priority) annotation
        const parts = current.split(/(<span\b[^>]*\bbf-anno-span\b[^>]*>[\s\S]*?<\/span>)/gi);
        let didMatch = false;
        current = parts
          .map((part) => {
            if (part.startsWith('<span') && /\bbf-anno-span\b/i.test(part)) {
              return part;
            }
            if (!anno.highlightAllTerm && didMatch) {
              return part;
            }
            const tokens = part.split(/(&[a-z0-9#]+;)/gi);
            return tokens
              .map((token) => {
                if (token.startsWith('&') && token.endsWith(';')) return token;
                if (!anno.highlightAllTerm && didMatch) return token;
                const re = new RegExp(
                  `(${escaped})`,
                  anno.highlightAllTerm ? 'gi' : 'i'
                );
                if (!re.test(token)) return token;
                didMatch = true;
                return token.replace(
                  new RegExp(`(${escaped})`, anno.highlightAllTerm ? 'gi' : 'i'),
                  makeReplacement
                );
              })
              .join('');
          })
          .join('');

        if (didMatch && !anno.highlightAllTerm) {
          matchedSingleIds.add(anno.id);
        }
      }
      return current;
    })
    .join('');
}

/**
 * Applies Bionic Reading (bold initial letters of words), highlight first word of sentences,
 * and blank-paragraph trimming safely across HTML prose without breaking tags or entities.
 */
export function applyFocusAndTypesettingToHtml(
  html: string,
  options: {
    bionicReading: boolean;
    highlightFirstWord: boolean;
    trimBlankLines: boolean;
  }
): string {
  let processed = html;
  if (options.trimBlankLines) {
    processed = processed.replace(/<p\b[^>]*>(?:\s|&nbsp;|<br\s*\/?>)*<\/p>/gi, '');
  }

  if (!options.bionicReading && !options.highlightFirstWord) {
    return processed;
  }

  const segments = processed.split(/(<[^>]+>)/g);
  let insideHeading = false;

  return segments
    .map((segment) => {
      if (segment.startsWith('<') && segment.endsWith('>')) {
        if (/^<h[1-6]\b/i.test(segment)) insideHeading = true;
        if (/^<\/h[1-6]>/i.test(segment)) insideHeading = false;
        return segment;
      }
      if (insideHeading || !segment.trim()) return segment;

      // Avoid breaking HTML entities like &amp; or &nbsp;
      const tokens = segment.split(/(&[a-z0-9#]+;)/gi);
      return tokens
        .map((token) => {
          if (token.startsWith('&') && token.endsWith(';')) return token;

          let out = token;
          if (options.highlightFirstWord) {
            out = out.replace(
              /(^|[.!?]\s+)(["'“‘(\[]*)([A-Za-z][A-Za-z'’-]*)/g,
              '$1$2<span class="bf-first-word">$3</span>'
            );
          }
          if (options.bionicReading) {
            out = out.replace(/(?![^<]*>)\b([A-Za-z]{2,})\b/g, (word) => {
              const splitAt = word.length <= 3 ? 1 : Math.ceil(word.length * 0.45);
              return `<strong class="bf-bionic-head">${word.slice(0, splitAt)}</strong>${word.slice(splitAt)}`;
            });
          }
          return out;
        })
        .join('');
    })
    .join('');
}

export function calculateChapterAndOverallProgress(
  chapterIndex: number,
  totalChapters: number,
  scrollRatio: number,
  chapterWordCounts: number[]
): {
  chapterPage: number;
  totalChapterPages: number;
  overallPercent: number;
  estimatedBookPage: number;
  estimatedTotalBookPages: number;
} {
  const clampedRatio = Math.min(1, Math.max(0, scrollRatio));
  const words = chapterWordCounts[chapterIndex] ?? 1200;
  const totalChapterPages = Math.max(1, Math.ceil(words / 220));
  const chapterPage = Math.min(
    totalChapterPages,
    Math.max(1, Math.floor(clampedRatio * (totalChapterPages - 1)) + 1)
  );

  const totalWords = chapterWordCounts.reduce((acc, w) => acc + Math.max(1, w), 0);
  const estimatedTotalBookPages = Math.max(1, Math.ceil(totalWords / 220));

  if (totalWords <= 0 || totalChapters <= 0) {
    return {
      chapterPage,
      totalChapterPages,
      overallPercent: 0,
      estimatedBookPage: 1,
      estimatedTotalBookPages: 1,
    };
  }

  let wordsBefore = 0;
  for (let i = 0; i < chapterIndex; i++) {
    wordsBefore += Math.max(1, chapterWordCounts[i] ?? 1);
  }
  const currentChapterWords = Math.max(1, chapterWordCounts[chapterIndex] ?? 1);
  const readWords = wordsBefore + currentChapterWords * clampedRatio;
  const overallPercent = Math.min(100, Math.max(0, Number(((readWords / totalWords) * 100).toFixed(1))));
  const estimatedBookPage = Math.min(
    estimatedTotalBookPages,
    Math.max(1, Math.round((readWords / totalWords) * estimatedTotalBookPages))
  );

  return {
    chapterPage,
    totalChapterPages,
    overallPercent,
    estimatedBookPage,
    estimatedTotalBookPages,
  };
}

export function buildExternalLookupUrls(selectedText: string) {
  const clean = selectedText.trim();
  const q = encodeURIComponent(clean);
  const prompt = encodeURIComponent(`Explain, define, or translate: "${clean}"`);
  return {
    googleDefine: `https://www.google.com/search?q=${encodeURIComponent(`define ${clean}`)}`,
    googleSearch: `https://www.google.com/search?q=${q}`,
    googleTranslate: `https://translate.google.com/?sl=auto&tl=en&text=${q}&op=translate`,
    gemini: `https://gemini.google.com/app?q=${prompt}`,
    chatgpt: `https://chatgpt.com/?q=${prompt}`,
    claude: `https://claude.ai/new?q=${prompt}`,
    grok: `https://grok.com/?q=${prompt}`,
    wikipedia: `https://en.wikipedia.org/w/index.php?search=${q}`,
  };
}

export interface ChapterSearchHit {
  chapterIndex: number;
  title: string;
  snippet: string;
  matchCount: number;
  ratioHint: number;
}

export function searchChapters(
  chapters: ChapterData[],
  rawQuery: string,
  glossaryRules: GlossaryRule[] = []
): ChapterSearchHit[] {
  const q = rawQuery.trim();
  if (q.length < 2) return [];
  const escaped = escapeRegExp(q);
  const matcher = new RegExp(escaped, 'gi');
  const results: ChapterSearchHit[] = [];

  for (const ch of chapters) {
    const searchable =
      glossaryRules.length > 0 ? applyGlossaryToText(ch.plainText, glossaryRules) : ch.plainText;
    if (!searchable) continue;

    matcher.lastIndex = 0;
    let firstIdx = -1;
    let count = 0;
    let m: RegExpExecArray | null;
    while ((m = matcher.exec(searchable)) !== null) {
      if (firstIdx === -1) firstIdx = m.index;
      count += 1;
      if (count >= 999) break;
    }

    if (firstIdx !== -1 && count > 0) {
      const start = Math.max(0, firstIdx - 32);
      const end = Math.min(searchable.length, firstIdx + q.length + 64);
      const ratioHint =
        searchable.length > 0
          ? Math.min(0.96, Math.max(0, firstIdx / searchable.length))
          : 0;
      results.push({
        chapterIndex: ch.index,
        title: ch.title,
        snippet: searchable.slice(start, end),
        matchCount: count,
        ratioHint,
      });
    }
  }
  return results;
}
