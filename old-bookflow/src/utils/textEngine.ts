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

interface CompiledGlossaryRule {
  regex: RegExp;
  replaceText: string;
}

export function compileGlossaryRules(
  rules: GlossaryRule[],
  escapeForHtml = false
): CompiledGlossaryRule[] {
  const compiled: CompiledGlossaryRule[] = [];
  for (const rule of rules) {
    if (!rule.enabled || !rule.findText.trim()) continue;
    const escaped = escapeRegExp(rule.findText);
    const pattern = rule.wholeWord ? `\\b${escaped}\\b` : escaped;
    const flags = rule.matchCase ? 'g' : 'gi';
    compiled.push({
      regex: new RegExp(pattern, flags),
      replaceText: escapeForHtml ? escapeHtmlText(rule.replaceText) : rule.replaceText,
    });
  }
  return compiled;
}

function applyCompiledGlossaryToText(text: string, compiled: CompiledGlossaryRule[]): string {
  if (compiled.length === 0 || !text) return text;
  let result = text;
  for (let i = 0; i < compiled.length; i++) {
    const rule = compiled[i];
    rule.regex.lastIndex = 0;
    result = result.replace(rule.regex, () => rule.replaceText);
  }
  return result;
}

export function applyGlossaryToText(text: string, rules: GlossaryRule[]): string {
  return applyCompiledGlossaryToText(text, compileGlossaryRules(rules, false));
}

/**
 * Applies term/name replacement rules strictly to visible prose text segments
 * without altering HTML tags, attributes, entities, or image URLs.
 */
export function applyGlossaryToHtml(html: string, rules: GlossaryRule[]): string {
  const compiled = compileGlossaryRules(rules, true);
  if (compiled.length === 0) return html;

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
            : applyCompiledGlossaryToText(token, compiled)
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
      return `text-decoration-line: line-through; text-decoration-color: ${hex}; text-decoration-thickness: 2px;`;
    case 'wavy':
      return `text-decoration-line: underline; text-decoration-style: wavy; text-decoration-color: ${hex}; text-decoration-thickness: 1.5px; text-underline-offset: 3px; text-decoration-skip-ink: none;`;
    case 'fill':
    default:
      return `background-color: ${hex}45; border-bottom: 1.5px solid ${hex}99; padding: 0 2px; border-radius: 3px; box-decoration-break: clone; -webkit-box-decoration-break: clone;`;
  }
}

const NAMED_HTML_ENTITIES: Record<string, string> = {
  amp: '&',
  lt: '<',
  gt: '>',
  quot: '"',
  apos: "'",
  nbsp: ' ',
  rsquo: '\u2019',
  lsquo: '\u2018',
  ldquo: '\u201C',
  rdquo: '\u201D',
  mdash: '\u2014',
  ndash: '\u2013',
  hellip: '\u2026',
  copy: '\u00A9',
  reg: '\u00AE',
  trade: '\u2122',
  middot: '\u00B7',
  bull: '\u2022',
  deg: '\u00B0',
  eacute: '\u00E9',
  egrave: '\u00E8',
  aacute: '\u00E1',
  oacute: '\u00F3',
  uuml: '\u00FC',
  ntilde: '\u00F1',
};

function decodeSingleEntity(entity: string): string {
  const inner = entity.slice(1, -1);
  if (inner.startsWith('#x') || inner.startsWith('#X')) {
    const code = parseInt(inner.slice(2), 16);
    if (!Number.isNaN(code) && code > 0 && code <= 0x10ffff) {
      return code === 0xa0 ? ' ' : String.fromCodePoint(code);
    }
    return entity;
  }
  if (inner.startsWith('#')) {
    const code = parseInt(inner.slice(1), 10);
    if (!Number.isNaN(code) && code > 0 && code <= 0x10ffff) {
      return code === 0xa0 ? ' ' : String.fromCodePoint(code);
    }
    return entity;
  }
  return NAMED_HTML_ENTITIES[inner.toLowerCase()] ?? entity;
}

const SKIP_ANNO_TAGS = new Set(['style', 'script', 'svg', 'head', 'title', 'noscript']);
const BLOCK_BREAK_TAGS = new Set([
  'p',
  'div',
  'li',
  'h1',
  'h2',
  'h3',
  'h4',
  'h5',
  'h6',
  'blockquote',
  'dd',
  'dt',
  'td',
  'th',
  'pre',
  'figcaption',
  'article',
  'section',
  'aside',
  'header',
  'footer',
  'br',
  'hr',
]);

/**
 * Injects interactive annotation spans into chapter HTML prose.
 * Handles inline HTML tags (<em>, <strong>, <a>), HTML entities (&rsquo;, &mdash;, &amp;),
 * source newlines/whitespace, multi-paragraph selections, and exact duplicate occurrences.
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
  const tokens = html.split(/(<[^>]+>)/g);

  let cap = Math.max(256, Math.min(html.length, 4096));
  let len = 0;
  let lowerCodes = new Uint16Array(cap);
  let tokIdxs = new Int32Array(cap);
  let rawStarts = new Int32Array(cap);
  let rawEnds = new Int32Array(cap);

  const ensureCapacity = () => {
    if (len < cap) return;
    const nextCap = cap * 2;
    const nextLower = new Uint16Array(nextCap);
    nextLower.set(lowerCodes);
    lowerCodes = nextLower;
    const nextTok = new Int32Array(nextCap);
    nextTok.set(tokIdxs);
    tokIdxs = nextTok;
    const nextStart = new Int32Array(nextCap);
    nextStart.set(rawStarts);
    rawStarts = nextStart;
    const nextEnd = new Int32Array(nextCap);
    nextEnd.set(rawEnds);
    rawEnds = nextEnd;
    cap = nextCap;
  };

  const pushEntry = (lowerCode: number, tokIdx: number, rawStart: number, rawEnd: number) => {
    ensureCapacity();
    lowerCodes[len] = lowerCode;
    tokIdxs[len] = tokIdx;
    rawStarts[len] = rawStart;
    rawEnds[len] = rawEnd;
    len++;
  };

  let skipDepth = 0;
  let existingAnnoDepth = 0;

  const pushSeparatorSpace = () => {
    if (len > 0 && lowerCodes[len - 1] !== 32) {
      pushEntry(32, -1, 0, 0);
    }
  };

  for (let tokIdx = 0; tokIdx < tokens.length; tokIdx++) {
    const seg = tokens[tokIdx];
    if (!seg) continue;

    if (seg.startsWith('<') && seg.endsWith('>')) {
      const m = /^<\/?\s*([a-zA-Z0-9:-]+)/.exec(seg);
      if (!m) continue;
      const tag = m[1].toLowerCase();
      const isClosing = seg.startsWith('</');
      const isSelfClosing = seg.endsWith('/>') || tag === 'br' || tag === 'hr' || tag === 'img';

      if (SKIP_ANNO_TAGS.has(tag)) {
        if (isClosing) skipDepth = Math.max(0, skipDepth - 1);
        else if (!isSelfClosing) skipDepth++;
        continue;
      }

      if (!isClosing && /^<span\b[^>]*\bbf-anno-span\b/i.test(seg)) {
        existingAnnoDepth++;
      } else if (isClosing && tag === 'span' && existingAnnoDepth > 0) {
        existingAnnoDepth--;
      }

      if (skipDepth === 0 && BLOCK_BREAK_TAGS.has(tag)) {
        pushSeparatorSpace();
      }
      continue;
    }

    if (skipDepth > 0 || existingAnnoDepth > 0) continue;

    let i = 0;
    while (i < seg.length) {
      let unitRawEnd = i + 1;
      let decoded = seg[i];
      if (seg[i] === '&') {
        const semi = seg.indexOf(';', i + 1);
        if (semi !== -1 && semi - i <= 12) {
          const candidate = seg.slice(i, semi + 1);
          if (/^&[a-zA-Z0-9#]+;$/.test(candidate)) {
            decoded = decodeSingleEntity(candidate);
            unitRawEnd = semi + 1;
          }
        }
      }

      if (/^[\s\u00A0]+$/.test(decoded)) {
        // Collapse consecutive whitespace units in this text token into a single space
        let wsEnd = unitRawEnd;
        while (wsEnd < seg.length) {
          if (/^[\s\u00A0]$/.test(seg[wsEnd])) {
            wsEnd++;
            continue;
          }
          if (seg.startsWith('&nbsp;', wsEnd) || seg.startsWith('&#160;', wsEnd)) {
            wsEnd += 6;
            continue;
          }
          break;
        }
        if (len > 0 && lowerCodes[len - 1] !== 32) {
          pushEntry(32, tokIdx, i, wsEnd);
        }
        i = wsEnd;
        continue;
      }

      for (let k = 0; k < decoded.length; k++) {
        const rawCode = decoded.charCodeAt(k);
        if (rawCode === 160 || rawCode === 32) {
          if (len > 0 && lowerCodes[len - 1] !== 32) {
            pushEntry(32, tokIdx, i, unitRawEnd);
          }
        } else {
          const chLower = decoded[k].toLowerCase();
          const lowerCode = chLower.length === 1 ? chLower.charCodeAt(0) : rawCode;
          pushEntry(lowerCode, tokIdx, i, unitRawEnd);
        }
      }
      i = unitRawEnd;
    }
  }

  if (len === 0) return html;

  const CHUNK = 4096;
  const lowerParts: string[] = [];
  for (let offset = 0; offset < len; offset += CHUNK) {
    const slice = lowerCodes.subarray(offset, Math.min(len, offset + CHUNK));
    lowerParts.push(String.fromCharCode(...slice));
  }
  const fullLower = lowerParts.length === 1 ? lowerParts[0] : lowerParts.join('');
  const claimed = new Uint8Array(len);
  const wrapsByToken = new Map<number, Array<{ start: number; end: number; anno: AnnotationItem }>>();

  const isRangeFree = (start: number, end: number): boolean => {
    let hasTextChar = false;
    for (let idx = start; idx < end; idx++) {
      if (claimed[idx]) return false;
      if (tokIdxs[idx] !== -1) hasTextChar = true;
    }
    return hasTextChar;
  };

  const claimMatch = (start: number, end: number, anno: AnnotationItem) => {
    let activeTok = -1;
    let tokMin = 0;
    let tokMax = 0;

    const flushTok = () => {
      if (activeTok !== -1 && tokMax > tokMin) {
        const list = wrapsByToken.get(activeTok) || [];
        list.push({ start: tokMin, end: tokMax, anno });
        wrapsByToken.set(activeTok, list);
      }
      activeTok = -1;
    };

    for (let idx = start; idx < end; idx++) {
      claimed[idx] = 1;
      const tIdx = tokIdxs[idx];
      if (tIdx === -1) {
        flushTok();
        continue;
      }
      const rStart = rawStarts[idx];
      const rEnd = rawEnds[idx];
      if (tIdx !== activeTok) {
        flushTok();
        activeTok = tIdx;
        tokMin = rStart;
        tokMax = rEnd;
      } else {
        if (rStart < tokMin) tokMin = rStart;
        if (rEnd > tokMax) tokMax = rEnd;
      }
    }
    flushTok();
  };

  for (const anno of sorted) {
    const normQuote = anno.quote.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
    if (!normQuote) continue;

    // Collect all occurrences of normQuote in the normalized stream
    const candidateStarts: number[] = [];
    let searchFrom = 0;
    while (searchFrom <= fullLower.length - normQuote.length) {
      const hit = fullLower.indexOf(normQuote, searchFrom);
      if (hit === -1) break;
      candidateStarts.push(hit);
      searchFrom = hit + Math.max(1, normQuote.length);
    }
    if (candidateStarts.length === 0) continue;

    if (anno.highlightAllTerm) {
      for (const hit of candidateStarts) {
        const end = hit + normQuote.length;
        if (isRangeFree(hit, end)) {
          claimMatch(hit, end, anno);
        }
      }
      continue;
    }

    // Single occurrence mode: prefer exact occurrenceIndex if specified and available
    let chosenHit: number | null = null;
    if (
      typeof anno.occurrenceIndex === 'number' &&
      anno.occurrenceIndex >= 0 &&
      anno.occurrenceIndex < candidateStarts.length
    ) {
      const targetHit = candidateStarts[anno.occurrenceIndex];
      if (isRangeFree(targetHit, targetHit + normQuote.length)) {
        chosenHit = targetHit;
      }
    }
    if (chosenHit === null) {
      for (const hit of candidateStarts) {
        if (isRangeFree(hit, hit + normQuote.length)) {
          chosenHit = hit;
          break;
        }
      }
    }
    if (chosenHit !== null) {
      claimMatch(chosenHit, chosenHit + normQuote.length, anno);
    }
  }

  if (wrapsByToken.size === 0) return html;

  return tokens
    .map((seg, tokIdx) => {
      const wraps = wrapsByToken.get(tokIdx);
      if (!wraps || wraps.length === 0) return seg;
      const ordered = [...wraps].sort((a, b) => a.start - b.start);
      let out = '';
      let cursor = 0;
      for (const w of ordered) {
        if (w.start < cursor) continue;
        out += seg.slice(cursor, w.start);
        const styleAttr = buildAnnotationStyleAttr(w.anno);
        const titleAttr = w.anno.noteText ? ` title="${escapeHtmlAttr(w.anno.noteText)}"` : '';
        out += `<span class="bf-anno-span" data-anno-id="${escapeHtmlAttr(w.anno.id)}" style="${styleAttr}"${titleAttr}>${seg.slice(w.start, w.end)}</span>`;
        cursor = w.end;
      }
      out += seg.slice(cursor);
      return out;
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
  let canStartSentence = true;

  return segments
    .map((segment) => {
      if (segment.startsWith('<') && segment.endsWith('>')) {
        if (/^<h[1-6]\b/i.test(segment)) insideHeading = true;
        if (/^<\/h[1-6]>/i.test(segment)) insideHeading = false;
        const m = /^<\/?\s*([a-zA-Z0-9:-]+)/.exec(segment);
        if (m && BLOCK_BREAK_TAGS.has(m[1].toLowerCase())) {
          canStartSentence = true;
        }
        return segment;
      }
      if (insideHeading || !segment.trim()) return segment;

      // Avoid breaking HTML entities like &amp; or &nbsp;
      const tokens = segment.split(/(&[a-z0-9#]+;)/gi);
      return tokens
        .map((token) => {
          if (token.startsWith('&') && token.endsWith(';')) {
            const decoded = decodeSingleEntity(token);
            if (/[.!?]$/.test(decoded)) canStartSentence = true;
            else if (decoded.trim().length > 0 && !/^["'“‘(\[]+$/.test(decoded)) {
              canStartSentence = false;
            }
            return token;
          }

          let out = token;
          if (options.highlightFirstWord) {
            if (canStartSentence) {
              out = out.replace(
                /(^|[.!?]\s+)(["'“‘(\[]*)([A-Za-z][A-Za-z'’-]*)/g,
                '$1$2<span class="bf-first-word">$3</span>'
              );
            } else {
              out = out.replace(
                /([.!?]\s+)(["'“‘(\[]*)([A-Za-z][A-Za-z'’-]*)/g,
                '$1$2<span class="bf-first-word">$3</span>'
              );
            }
          }
          if (options.bionicReading) {
            out = out.replace(/(<[^>]+>)|\b([A-Za-z]{2,})\b/g, (_full, tag?: string, word?: string) => {
              if (tag || !word) return _full;
              const splitAt = word.length <= 3 ? 1 : Math.ceil(word.length * 0.45);
              return `<strong class="bf-bionic-head">${word.slice(0, splitAt)}</strong>${word.slice(splitAt)}`;
            });
          }

          const trimmed = token.trimEnd();
          if (trimmed.length > 0) {
            canStartSentence = /[.!?]["'”’)\]]*$/.test(trimmed);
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
  const compiledGlossary = compileGlossaryRules(glossaryRules, false);
  const results: ChapterSearchHit[] = [];

  for (const ch of chapters) {
    const searchable =
      compiledGlossary.length > 0
        ? applyCompiledGlossaryToText(ch.plainText, compiledGlossary)
        : ch.plainText;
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
