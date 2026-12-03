/**
 * Text-to-Speech segmentation engine.
 *
 * Turns a chapter's XHTML into an ordered list of readable blocks and, inside
 * each block, sentences. The same rules are used at runtime to walk the live
 * WebView DOM (see `ttsHighlight.ts`), so block indices always line up between
 * the text that is spoken and the text that is highlighted.
 *
 * Design rules:
 *  - No global character offsets across a book: a position is
 *    (chapterIndex, blockIndex, sentenceIndex).
 *  - A block owns only the text directly inside it, never the text of nested
 *    blocks, so `<blockquote><p>x</p></blockquote>` yields one block (`p`).
 *  - Non-reading content (scripts, styles, nav, svg, hidden nodes) is dropped.
 *  - The EPUB file itself is never modified; this module is pure.
 */

export interface TtsBlock {
  /** Index among readable blocks of the chapter, in document order. */
  index: number;
  tag: string;
  text: string;
  wordCount: number;
}

export interface TtsSentence {
  blockIndex: number;
  sentenceIndex: number;
  text: string;
  /** Offsets into the normalised block text. */
  charStart: number;
  charEnd: number;
}

export interface TtsChapterSegments {
  blocks: TtsBlock[];
  sentences: TtsSentence[];
  totalChars: number;
}

/** Block-level elements that carry readable prose. */
export const TTS_BLOCK_TAGS: ReadonlySet<string> = new Set([
  'p',
  'h1',
  'h2',
  'h3',
  'h4',
  'h5',
  'h6',
  'li',
  'blockquote',
  'dd',
  'dt',
  'figcaption',
  'pre',
  'td',
  'th',
  'caption',
  'address',
  'summary',
]);

/** Elements whose entire subtree is never spoken. */
const SKIP_TAGS: ReadonlySet<string> = new Set([
  'script',
  'style',
  'head',
  'title',
  'nav',
  'svg',
  'math',
  'noscript',
  'template',
  'iframe',
  'object',
  'audio',
  'video',
  'canvas',
  'map',
  'form',
  'input',
  'button',
  'select',
  'textarea',
  'rt',
  'rp',
]);

const VOID_TAGS: ReadonlySet<string> = new Set([
  'area',
  'base',
  'br',
  'col',
  'embed',
  'hr',
  'img',
  'input',
  'link',
  'meta',
  'param',
  'source',
  'track',
  'wbr',
]);

/** Maximum characters handed to a single engine utterance. */
export const TTS_MAX_UTTERANCE_CHARS = 280;

export function normalizeProseText(raw: string): string {
  return raw
    .replace(/\u00ad/g, '')
    .replace(/[\u200b-\u200d\ufeff]/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

function decodeEntities(raw: string): string {
  return raw
    .replace(/&#x([0-9a-fA-F]+);/g, (_m, hex) => {
      const code = parseInt(hex, 16);
      return Number.isFinite(code) && code > 0 ? String.fromCodePoint(code) : ' ';
    })
    .replace(/&#(\d+);/g, (_m, dec) => {
      const code = parseInt(dec, 10);
      return Number.isFinite(code) && code > 0 ? String.fromCodePoint(code) : ' ';
    })
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&apos;/g, "'")
    .replace(/&mdash;/g, '\u2014')
    .replace(/&ndash;/g, '\u2013')
    .replace(/&hellip;/g, '\u2026')
    .replace(/&lsquo;/g, '\u2018')
    .replace(/&rsquo;/g, '\u2019')
    .replace(/&ldquo;/g, '\u201c')
    .replace(/&rdquo;/g, '\u201d');
}

function hasReadableChars(text: string): boolean {
  return /[\p{L}\p{N}]/u.test(text);
}

/** True when an opening tag marks the element as hidden from readers. */
export function isHiddenAttributeString(attrs: string): boolean {
  if (/\shidden(?=[\s=/>]|$)/i.test(attrs)) return true;
  if (/aria-hidden\s*=\s*["']?true/i.test(attrs)) return true;
  if (/style\s*=\s*["'][^"']*(display\s*:\s*none|visibility\s*:\s*hidden|opacity\s*:\s*0(?:[;"']|$))/i.test(attrs)) {
    return true;
  }
  return false;
}

interface OpenBlock {
  tag: string;
  text: string;
}

/**
 * Extract the readable blocks of a chapter document, in reading order.
 * Blocks that end up with no letters or digits are dropped, then the survivors
 * are re-indexed so indices are dense and match the live DOM traversal.
 */
export function extractReadableBlocks(html: string): TtsBlock[] {
  const source = html
    .replace(/<!--[\s\S]*?-->/g, ' ')
    .replace(/<!\[CDATA\[[\s\S]*?\]\]>/g, ' ');

  const tagRe = /<\/?([a-zA-Z][a-zA-Z0-9:-]*)((?:"[^"]*"|'[^']*'|[^>"'])*)>/g;
  const raw: Array<{ tag: string; text: string }> = [];

  const stack: OpenBlock[] = [];
  let skipDepth = 0;
  let skipTag = '';
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  const pushText = (chunk: string) => {
    if (!chunk) return;
    const text = decodeEntities(chunk);
    if (stack.length > 0) {
      stack[stack.length - 1].text += text;
    }
  };

  const closeBlock = (tag: string) => {
    // Close the innermost matching block; unbalanced markup must not throw.
    for (let i = stack.length - 1; i >= 0; i -= 1) {
      if (stack[i].tag === tag) {
        const [closed] = stack.splice(i, 1);
        raw.push({ tag: closed.tag, text: closed.text });
        return;
      }
    }
  };

  while ((match = tagRe.exec(source)) !== null) {
    pushText(source.slice(lastIndex, match.index));
    lastIndex = tagRe.lastIndex;

    const rawTag = match[1] || '';
    const tag = rawTag.toLowerCase();
    const attrs = match[2] || '';
    const isClosing = match[0].charAt(1) === '/';

    if (skipDepth > 0) {
      if (isClosing && tag === skipTag) skipDepth -= 1;
      else if (!isClosing && tag === skipTag) skipDepth += 1;
      continue;
    }

    if (isClosing) {
      if (tag === 'br') continue;
      if (TTS_BLOCK_TAGS.has(tag)) closeBlock(tag);
      continue;
    }

    if (SKIP_TAGS.has(tag)) {
      const selfClosing = /\/\s*$/.test(match[0]) || VOID_TAGS.has(tag);
      if (!selfClosing) {
        skipTag = tag;
        skipDepth = 1;
      }
      continue;
    }

    if (tag === 'br') {
      pushText(' ');
      continue;
    }

    if (VOID_TAGS.has(tag)) continue;

    if (isHiddenAttributeString(attrs)) {
      // Skip a hidden subtree by pretending it is a skipped tag.
      skipTag = tag;
      skipDepth = 1;
      continue;
    }

    if (TTS_BLOCK_TAGS.has(tag)) {
      stack.push({ tag, text: '' });
    }
  }
  pushText(source.slice(lastIndex));

  // Flush anything left open by malformed markup.
  while (stack.length > 0) {
    const open = stack.pop() as OpenBlock;
    raw.push({ tag: open.tag, text: open.text });
  }

  const blocks: TtsBlock[] = [];
  for (const item of raw) {
    const text = normalizeProseText(item.text);
    if (!text || !hasReadableChars(text)) continue;
    blocks.push({
      index: blocks.length,
      tag: item.tag,
      text,
      wordCount: text.split(/\s+/).filter(Boolean).length,
    });
  }
  return blocks;
}

let segmenter: Intl.Segmenter | null | undefined;

function getSentenceSegmenter(): Intl.Segmenter | null {
  if (segmenter !== undefined) return segmenter;
  try {
    if (typeof Intl !== 'undefined' && typeof Intl.Segmenter === 'function') {
      segmenter = new Intl.Segmenter(undefined, { granularity: 'sentence' });
    } else {
      segmenter = null;
    }
  } catch {
    segmenter = null;
  }
  return segmenter;
}

/**
 * Split block text into sentences with character offsets.
 * Falls back to punctuation-based splitting where Intl.Segmenter is missing.
 */
export function splitIntoSentences(text: string): Array<{ text: string; start: number; end: number }> {
  const out: Array<{ text: string; start: number; end: number }> = [];
  if (!text) return out;

  const seg = getSentenceSegmenter();
  if (seg) {
    for (const part of seg.segment(text)) {
      const value = part.segment;
      if (!value.trim()) continue;
      const start = part.index;
      out.push({ text: value, start, end: start + value.length });
    }
    return out;
  }

  const boundary = /[.!?\u2026]+["'\u201d\u2019)\]]*\s+/g;
  let cursor = 0;
  let m: RegExpExecArray | null;
  while ((m = boundary.exec(text)) !== null) {
    const end = m.index + m[0].length;
    if (end <= cursor) continue;
    const value = text.slice(cursor, end);
    if (value.trim()) out.push({ text: value, start: cursor, end });
    cursor = end;
  }
  if (cursor < text.length) {
    const value = text.slice(cursor);
    if (value.trim()) out.push({ text: value, start: cursor, end: text.length });
  }
  return out;
}

/** Build the full sentence list of a chapter from its blocks. */
export function buildChapterSegments(html: string): TtsChapterSegments {
  const blocks = extractReadableBlocks(html);
  const sentences: TtsSentence[] = [];
  for (const block of blocks) {
    const parts = splitIntoSentences(block.text);
    parts.forEach((part, sentenceIndex) => {
      const text = normalizeProseText(part.text);
      if (!text || !hasReadableChars(text)) return;
      sentences.push({
        blockIndex: block.index,
        sentenceIndex,
        text,
        charStart: part.start,
        charEnd: part.end,
      });
    });
  }
  return {
    blocks,
    sentences,
    totalChars: blocks.reduce((sum, b) => sum + b.text.length, 0),
  };
}

/**
 * Split one sentence into engine-safe chunks without cutting words.
 * Every chunk keeps the sentence's identity so highlighting stays stable.
 */
export function chunkForSpeech(
  text: string,
  maxChars: number = TTS_MAX_UTTERANCE_CHARS
): string[] {
  const clean = normalizeProseText(text);
  if (!clean) return [];
  if (clean.length <= maxChars) return [clean];

  const chunks: string[] = [];
  let remaining = clean;

  while (remaining.length > maxChars) {
    const window = remaining.slice(0, maxChars);
    let cut = -1;
    // Prefer a clause boundary, then a sentence boundary, then any space.
    for (const pattern of [/[,;:\u2014\u2013]\s/g, /[.!?\u2026]\s/g]) {
      let m: RegExpExecArray | null;
      let best = -1;
      while ((m = pattern.exec(window)) !== null) {
        best = m.index + 1;
      }
      if (best > maxChars * 0.4) {
        cut = best;
        break;
      }
    }
    if (cut < 0) {
      const space = window.lastIndexOf(' ');
      cut = space > maxChars * 0.4 ? space : maxChars;
    }
    const piece = remaining.slice(0, cut).trim();
    if (piece) chunks.push(piece);
    remaining = remaining.slice(cut).trim();
  }
  if (remaining) chunks.push(remaining);
  return chunks;
}

/**
 * Locate the sentence that should be spoken from a saved narration position.
 * Returns a flat index into `segments.sentences`, or -1 when not found.
 */
export function findSentenceIndex(
  segments: TtsChapterSegments,
  blockIndex: number,
  sentenceIndex: number
): number {
  if (segments.sentences.length === 0) return -1;
  const exact = segments.sentences.findIndex(
    (s) => s.blockIndex === blockIndex && s.sentenceIndex === sentenceIndex
  );
  if (exact >= 0) return exact;
  // Fall back to the first sentence of that block, then to the next block.
  const inBlock = segments.sentences.findIndex((s) => s.blockIndex >= blockIndex);
  return inBlock >= 0 ? inBlock : segments.sentences.length - 1;
}

/** Fraction of a chapter completed at a given block, 0..1. */
export function chapterFraction(segments: TtsChapterSegments, blockIndex: number): number {
  const total = segments.blocks.length;
  if (total === 0) return 0;
  return Math.min(1, Math.max(0, blockIndex / total));
}
