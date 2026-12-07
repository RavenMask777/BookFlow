import { TtsResumeAfterCallPolicy, TtsSettings, TtsSleepTimerMode } from '../types/bookflow';

export interface TtsSegment {
  id: string;
  chapterIndex: number;
  paragraphIndex: number;
  sentenceIndex: number;
  text: string;
  isHeading: boolean;
  granularity: 'sentence' | 'paragraph';
}

export interface PreparedChapterTts {
  segments: TtsSegment[];
  markedHtml: string;
  granularity: 'sentence' | 'paragraph';
}

export type TtsEngineStatus =
  | 'disabled'
  | 'idle'
  | 'initializing'
  | 'speaking'
  | 'paused'
  | 'interrupted'
  | 'stopped'
  | 'unavailable';

export type TtsPauseReason =
  | 'none'
  | 'disabled'
  | 'user'
  | 'call'
  | 'audio_focus'
  | 'sleep_timer'
  | 'idle_timeout'
  | 'end_of_book'
  | 'error';

export interface TtsSessionPolicy {
  ttsEnabled: boolean;
  hasActiveSession: boolean;
  shouldPublishNotification: boolean;
  shouldActivateMediaSession: boolean;
  shouldRunForegroundService: boolean;
  shouldKeepScreenAwake: boolean;
}

export function isTtsPlaybackActiveStatus(status: TtsEngineStatus): boolean {
  return (
    status === 'speaking' ||
    status === 'paused' ||
    status === 'interrupted' ||
    status === 'initializing'
  );
}

export function resolveTtsSessionPolicy(
  tts: Pick<
    TtsSettings,
    'enabled' | 'showNotification' | 'lockScreenControls' | 'allowBackgroundPlayback'
  >,
  status: TtsEngineStatus,
  hasExplicitSession: boolean,
  isPreview = false
): TtsSessionPolicy {
  const active = Boolean(
    tts.enabled && hasExplicitSession && !isPreview && isTtsPlaybackActiveStatus(status)
  );
  if (!active) {
    return {
      ttsEnabled: Boolean(tts.enabled),
      hasActiveSession: false,
      shouldPublishNotification: false,
      shouldActivateMediaSession: false,
      shouldRunForegroundService: false,
      shouldKeepScreenAwake: false,
    };
  }
  const shouldRunForegroundService = Boolean(tts.allowBackgroundPlayback);
  const shouldPublishNotification = Boolean(
    tts.allowBackgroundPlayback || tts.showNotification
  );
  const shouldActivateMediaSession = Boolean(tts.lockScreenControls);
  return {
    ttsEnabled: true,
    hasActiveSession: true,
    shouldPublishNotification,
    shouldActivateMediaSession,
    shouldRunForegroundService,
    shouldKeepScreenAwake: status === 'speaking',
  };
}

export interface TtsEngineDescriptor {
  id: string;
  label: string;
  isDefault?: boolean;
  isNative?: boolean;
}

export interface TtsVoiceDescriptor {
  id: string;
  rawId?: string;
  name: string;
  lang: string;
  engineId: string;
  localService: boolean;
  isDefault?: boolean;
  requiresNetwork?: boolean;
}

export interface TtsCapabilities {
  platform: 'android-native' | 'web-speech' | 'unavailable';
  available: boolean;
  canSelectEngine: boolean;
  canOpenDeviceTtsSettings: boolean;
  reason?: string;
}

export interface TtsSleepTimerState {
  bookId: string;
  mode: TtsSleepTimerMode;
  durationMinutes: number;
  endsAtEpochMs: number | null;
}

export interface NativeTtsPlaybackEvent {
  type:
    | 'utteranceStart'
    | 'utteranceDone'
    | 'utteranceError'
    | 'actionPlay'
    | 'actionPause'
    | 'actionNext'
    | 'actionPrev'
    | 'actionStop'
    | 'callInterrupted'
    | 'callEnded'
    | 'audioFocusLost'
    | 'audioFocusGained'
    | 'voicesChanged';
  utteranceId?: string;
  bookId?: string;
  reason?: string;
  shouldAutoResume?: boolean;
  error?: string;
}

export const SUPPORTED_TTS_LANGUAGES: Array<{ code: string; label: string }> = [
  { code: 'auto', label: 'Auto (EPUB Metadata)' },
  { code: 'en-US', label: 'English (US)' },
  { code: 'en-GB', label: 'English (UK)' },
  { code: 'es-ES', label: 'Spanish' },
  { code: 'fr-FR', label: 'French' },
  { code: 'de-DE', label: 'German' },
  { code: 'it-IT', label: 'Italian' },
  { code: 'pt-BR', label: 'Portuguese (Brazil)' },
  { code: 'ja-JP', label: 'Japanese' },
  { code: 'zh-CN', label: 'Chinese (Simplified)' },
  { code: 'ko-KR', label: 'Korean' },
  { code: 'ru-RU', label: 'Russian' },
  { code: 'ar-SA', label: 'Arabic' },
  { code: 'hi-IN', label: 'Hindi' },
];

const NAMED_HTML_ENTITIES: Record<string, string> = {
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

function decodeHtmlEntities(input: string): string {
  return input.replace(/&(#x[0-9a-f]+|#[0-9]+|[a-z][a-z0-9]*);/gi, (full, entity: string) => {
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
    return NAMED_HTML_ENTITIES[lower] ?? full;
  });
}

function escapeHtmlAttr(value: string): string {
  return value.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

const SKIP_SUBTREE_TAGS = new Set([
  'script',
  'style',
  'noscript',
  'template',
  'svg',
  'head',
  'title',
  'audio',
  'video',
  'button',
  'input',
  'select',
  'textarea',
]);

const LEAF_BLOCK_TAGS = new Set([
  'p',
  'h1',
  'h2',
  'h3',
  'h4',
  'h5',
  'h6',
  'li',
  'dt',
  'dd',
  'figcaption',
  'caption',
  'pre',
  'td',
  'th',
]);

const CONTAINER_BLOCK_TAGS = new Set([
  'div',
  'section',
  'article',
  'aside',
  'main',
  'blockquote',
  'figure',
  'header',
  'footer',
  'ul',
  'ol',
  'dl',
  'table',
  'thead',
  'tbody',
  'tfoot',
  'tr',
  'body',
]);

const HEADING_TAGS = new Set(['h1', 'h2', 'h3', 'h4', 'h5', 'h6']);

const VOID_TAGS = new Set([
  'area',
  'base',
  'br',
  'col',
  'embed',
  'hr',
  'img',
  'image',
  'input',
  'link',
  'meta',
  'param',
  'source',
  'track',
  'wbr',
]);

function isTagHiddenOrNonReadable(tagName: string, rawAttrs: string): boolean {
  if (SKIP_SUBTREE_TAGS.has(tagName)) return true;
  if (!rawAttrs) return false;
  if (/\bhidden(?:\s*=|\s|$)/i.test(rawAttrs)) return true;
  if (/\baria-hidden\s*=\s*(?:"true"|'true'|true)\b/i.test(rawAttrs)) return true;
  if (/\bepub:type\s*=\s*(?:"[^"]*pagebreak[^"]*"|'[^']*pagebreak[^']*')/i.test(rawAttrs)) return true;
  if (/\brole\s*=\s*(?:"doc-pagebreak"|'doc-pagebreak'|"navigation"|'navigation')/i.test(rawAttrs)) {
    return true;
  }
  if (tagName === 'nav' && /\bepub:type\s*=\s*(?:"[^"]*(?:toc|page-list|landmarks)[^"]*"|'[^']*(?:toc|page-list|landmarks)[^']*')/i.test(rawAttrs)) {
    return true;
  }
  if (/\bstyle\s*=\s*(?:"[^"]*(?:display\s*:\s*none|visibility\s*:\s*hidden)[^"]*"|'[^']*(?:display\s*:\s*none|visibility\s*:\s*hidden)[^']*')/i.test(rawAttrs)) {
    return true;
  }
  return false;
}

const ABBREVIATIONS_REGEX =
  /(?:^|\s)(?:Mr|Mrs|Ms|Dr|Prof|Sr|Jr|St|Mt|Rev|Gen|Col|Lt|Capt|Sgt|vs|etc|e\.g|i\.e|Fig|No|Vol|Ch|pp|Inc|Ltd|Co)\.\s*$/i;

interface RawSentenceSlice {
  start: number;
  end: number;
  text: string;
}

/**
 * Splits a paragraph's speakable text into sentence ranges [start, end) without losing alignment.
 */
export function splitParagraphIntoSentencesWithOffsets(rawText: string): RawSentenceSlice[] {
  const sentences: RawSentenceSlice[] = [];
  const len = rawText.length;
  let segStart = 0;

  const pushSlice = (start: number, end: number) => {
    let s = start;
    let e = end;
    while (s < e && /\s/.test(rawText[s])) s++;
    while (e > s && /\s/.test(rawText[e - 1])) e--;
    if (e > s) {
      const normalized = rawText.slice(s, e).replace(/\s+/g, ' ').trim();
      if (normalized && /[a-zA-Z0-9\u00C0-\uFFFF]/.test(normalized)) {
        sentences.push({ start: s, end: e, text: normalized });
      }
    }
  };

  for (let i = 0; i < len; i++) {
    const ch = rawText[i];
    if (ch !== '.' && ch !== '!' && ch !== '?' && ch !== '。' && ch !== '！' && ch !== '？') {
      continue;
    }

    // Consume trailing closing quotes, parentheses, brackets, and repeated punctuation (... / ?!)
    let boundaryEnd = i + 1;
    while (boundaryEnd < len && /[.!?。！？"”'’)\]]/.test(rawText[boundaryEnd])) {
      boundaryEnd++;
    }

    const atEnd = boundaryEnd >= len;
    const followedByWhitespace = !atEnd && /\s/.test(rawText[boundaryEnd]);

    if (!atEnd && !followedByWhitespace) {
      // e.g. decimal "3.14" or URL
      if (ch === '.' && /\d/.test(rawText[i - 1] || '') && /\d/.test(rawText[i + 1] || '')) {
        continue;
      }
      if (ch !== '。' && ch !== '！' && ch !== '？') {
        continue;
      }
    }

    // Check common abbreviation before period
    if (ch === '.' && !atEnd) {
      const prefix = rawText.slice(segStart, i + 1);
      if (ABBREVIATIONS_REGEX.test(prefix)) {
        continue;
      }
      // Single-letter middle initial like "J. K. Rowling"
      if (/(?:^|\s)[A-Z]\.$/.test(prefix) && /^\s+[A-Z]\b/.test(rawText.slice(i + 1))) {
        continue;
      }
    }

    pushSlice(segStart, boundaryEnd);
    segStart = boundaryEnd;
    i = boundaryEnd - 1;
  }

  if (segStart < len) {
    pushSlice(segStart, len);
  }

  return sentences;
}

interface HtmlToken {
  kind: 'tag' | 'text';
  raw: string;
  tagName?: string;
  isClosing?: boolean;
  isSelfClosing?: boolean;
  attrs?: string;
}

function tokenizeHtml(html: string): HtmlToken[] {
  const tokens: HtmlToken[] = [];
  const tagRegex = /<!--[\s\S]*?-->|<\/?([a-zA-Z][a-zA-Z0-9:-]*)([^>]*)>/g;
  let lastIdx = 0;
  let match: RegExpExecArray | null;

  while ((match = tagRegex.exec(html)) !== null) {
    if (match.index > lastIdx) {
      tokens.push({ kind: 'text', raw: html.slice(lastIdx, match.index) });
    }
    const fullTag = match[0];
    if (fullTag.startsWith('<!--')) {
      tokens.push({ kind: 'tag', raw: fullTag, tagName: '!--', isSelfClosing: true });
    } else {
      const rawName = match[1].toLowerCase();
      const attrs = match[2] || '';
      const isClosing = fullTag.startsWith('</');
      const isSelfClosing = isClosing || fullTag.endsWith('/>') || VOID_TAGS.has(rawName);
      tokens.push({
        kind: 'tag',
        raw: fullTag,
        tagName: rawName,
        isClosing,
        isSelfClosing,
        attrs,
      });
    }
    lastIdx = tagRegex.lastIndex;
  }

  if (lastIdx < html.length) {
    tokens.push({ kind: 'text', raw: html.slice(lastIdx) });
  }

  return tokens;
}

interface ParagraphTokenRun {
  tokenIndex: number;
  rawText: string;
  decodedText: string;
  decodedStart: number;
  decodedEnd: number;
}

interface ParagraphCollector {
  paraId: number;
  isHeading: boolean;
  runs: ParagraphTokenRun[];
  combinedDecoded: string;
}

/**
 * Deterministic EPUB 2 & EPUB 3 HTML reader-order segmenter and DOM marker injector.
 * Preserves all existing HTML tags, `.bf-anno-span`, links, images, and custom CSS while
 * wrapping contiguous text runs with reversible `<span class="bf-tts-seg" data-tts-seg="...">`.
 */
export function prepareChapterTtsData(
  chapterHtml: string,
  chapterIndex: number
): PreparedChapterTts {
  if (!chapterHtml || !chapterHtml.trim()) {
    return { segments: [], markedHtml: chapterHtml || '', granularity: 'sentence' };
  }

  const tokens = tokenizeHtml(chapterHtml);

  type StackEntry = { tag: string; skipped: boolean; leafParaId: number | null };
  const stack: StackEntry[] = [];
  let skipDepth = 0;
  let nextParaId = 0;
  let activeSyntheticContainerParaId: number | null = null;
  const paragraphsById = new Map<number, ParagraphCollector>();

  const ensurePara = (paraId: number, isHeading: boolean): ParagraphCollector => {
    let existing = paragraphsById.get(paraId);
    if (!existing) {
      existing = { paraId, isHeading, runs: [], combinedDecoded: '' };
      paragraphsById.set(paraId, existing);
    }
    return existing;
  };

  const findNearestLeafPara = (): { paraId: number; isHeading: boolean } | null => {
    for (let i = stack.length - 1; i >= 0; i--) {
      if (stack[i].leafParaId !== null) {
        return {
          paraId: stack[i].leafParaId!,
          isHeading: HEADING_TAGS.has(stack[i].tag),
        };
      }
    }
    return null;
  };

  for (let i = 0; i < tokens.length; i++) {
    const tok = tokens[i];
    if (tok.kind === 'tag') {
      const tag = tok.tagName || '';
      if (tag === '!--') continue;

      if (tok.isClosing) {
        for (let s = stack.length - 1; s >= 0; s--) {
          if (stack[s].tag === tag) {
            const removed = stack.splice(s);
            for (const item of removed) {
              if (item.skipped) skipDepth = Math.max(0, skipDepth - 1);
            }
            break;
          }
        }
        if (CONTAINER_BLOCK_TAGS.has(tag) || LEAF_BLOCK_TAGS.has(tag)) {
          activeSyntheticContainerParaId = null;
        }
        continue;
      }

      const hidden = isTagHiddenOrNonReadable(tag, tok.attrs || '');
      if (tok.isSelfClosing) {
        // Insert a virtual space in current paragraph on <br> so words don't join across lines
        if (skipDepth === 0 && tag === 'br') {
          const leaf = findNearestLeafPara();
          const pid = leaf ? leaf.paraId : activeSyntheticContainerParaId;
          if (pid !== null && paragraphsById.has(pid)) {
            const col = paragraphsById.get(pid)!;
            if (col.combinedDecoded.length > 0 && !/\s$/.test(col.combinedDecoded)) {
              col.combinedDecoded += ' ';
            }
          }
        }
        continue;
      }

      let leafParaId: number | null = null;
      if (skipDepth === 0 && !hidden && LEAF_BLOCK_TAGS.has(tag)) {
        leafParaId = nextParaId++;
        activeSyntheticContainerParaId = null;
        ensurePara(leafParaId, HEADING_TAGS.has(tag));
      } else if (CONTAINER_BLOCK_TAGS.has(tag)) {
        activeSyntheticContainerParaId = null;
      }

      if (hidden) skipDepth++;
      stack.push({ tag, skipped: hidden, leafParaId });
      continue;
    }

    // Text token
    if (skipDepth > 0) continue;
    const decoded = decodeHtmlEntities(tok.raw);
    if (!decoded) continue;

    // Ignore pure formatting indentation outside any readable block
    const nearestLeaf = findNearestLeafPara();
    const isMeaningful = /\S/.test(decoded);
    if (!nearestLeaf && !isMeaningful && activeSyntheticContainerParaId === null) {
      continue;
    }

    let pid: number;
    let isHeading = false;
    if (nearestLeaf) {
      pid = nearestLeaf.paraId;
      isHeading = nearestLeaf.isHeading;
    } else {
      if (activeSyntheticContainerParaId === null) {
        activeSyntheticContainerParaId = nextParaId++;
      }
      pid = activeSyntheticContainerParaId;
    }

    const col = ensurePara(pid, isHeading);
    const startOffset = col.combinedDecoded.length;
    col.combinedDecoded += decoded;
    const endOffset = col.combinedDecoded.length;
    col.runs.push({
      tokenIndex: i,
      rawText: tok.raw,
      decodedText: decoded,
      decodedStart: startOffset,
      decodedEnd: endOffset,
    });
  }

  // Build segments & token rewrite slices
  const orderedParas = Array.from(paragraphsById.values()).sort((a, b) => a.paraId - b.paraId);
  const segments: TtsSegment[] = [];
  const tokenReplacements = new Map<number, string>();
  let usedParagraphFallback = false;
  let logicalParagraphIdx = 0;

  for (const para of orderedParas) {
    const cleanWhole = para.combinedDecoded.replace(/\s+/g, ' ').trim();
    if (!cleanWhole || !/[a-zA-Z0-9\u00C0-\uFFFF]/.test(cleanWhole)) {
      continue;
    }

    const pIdx = logicalParagraphIdx++;
    const sentenceSlices = splitParagraphIntoSentencesWithOffsets(para.combinedDecoded);

    // Verify slices map cleanly to valid non-overlapping decoded spans; otherwise fall back to paragraph-level
    const canUseSentenceLevel =
      sentenceSlices.length > 0 &&
      sentenceSlices.every((s, idx) => s.end > s.start && (idx === 0 || s.start >= sentenceSlices[idx - 1].end));

    const effectiveSlices: Array<{ start: number; end: number; text: string; granularity: 'sentence' | 'paragraph' }> =
      canUseSentenceLevel
        ? sentenceSlices.map((s) => ({ ...s, granularity: 'sentence' as const }))
        : [{ start: 0, end: para.combinedDecoded.length, text: cleanWhole, granularity: 'paragraph' as const }];

    if (!canUseSentenceLevel) {
      usedParagraphFallback = true;
    }

    const segAssignments: Array<{ id: string; start: number; end: number }> = [];
    effectiveSlices.forEach((slice, sIdx) => {
      const segId = `seg_c${chapterIndex}_p${pIdx}_${slice.granularity === 'sentence' ? `s${sIdx}` : 'p0'}`;
      segments.push({
        id: segId,
        chapterIndex,
        paragraphIndex: pIdx,
        sentenceIndex: sIdx,
        text: slice.text,
        isHeading: para.isHeading,
        granularity: slice.granularity,
      });
      segAssignments.push({ id: segId, start: slice.start, end: slice.end });
    });

    // Map each decoded text slice back to raw HTML text slices cleanly (splitting raw text respecting entities!)
    for (const run of para.runs) {
      const rebuilt = wrapRawTokenWithSegments(run, segAssignments, pIdx);
      tokenReplacements.set(run.tokenIndex, rebuilt);
    }
  }

  const markedHtml = tokens
    .map((tok, idx) => (tok.kind === 'text' && tokenReplacements.has(idx) ? tokenReplacements.get(idx)! : tok.raw))
    .join('');

  return {
    segments,
    markedHtml,
    granularity: usedParagraphFallback ? 'paragraph' : 'sentence',
  };
}

/**
 * Splits a raw HTML text token by decoded character boundaries without ever splitting inside
 * an HTML entity like `&ldquo;` or `&#8217;`, wrapping matched segments cleanly in `<span class="bf-tts-seg">`.
 */
function wrapRawTokenWithSegments(
  run: ParagraphTokenRun,
  segAssignments: Array<{ id: string; start: number; end: number }>,
  paragraphIndex: number
): string {
  const overlapping = segAssignments.filter(
    (seg) => seg.end > run.decodedStart && seg.start < run.decodedEnd
  );
  if (overlapping.length === 0) return run.rawText;

  const out: string[] = [];
  let cursorDec = run.decodedStart;
  let curSegId: string | null = null;
  let curRawParts: string[] = [];
  let segIdx = 0;

  const flush = () => {
    if (curRawParts.length === 0) return;
    const chunk = curRawParts.length === 1 ? curRawParts[0] : curRawParts.join('');
    if (curSegId) {
      out.push(
        `<span class="bf-tts-seg" data-tts-seg="${escapeHtmlAttr(curSegId)}" data-tts-para="${paragraphIndex}">${chunk}</span>`
      );
    } else {
      out.push(chunk);
    }
    curRawParts = [];
  };

  const appendRawChunk = (segId: string | null, rawSlice: string) => {
    if (!rawSlice) return;
    if (segId !== curSegId) {
      flush();
      curSegId = segId;
    }
    curRawParts.push(rawSlice);
  };

  const appendPlainRange = (rawStart: number, rawEnd: number) => {
    let pos = rawStart;
    while (pos < rawEnd) {
      while (segIdx < overlapping.length && overlapping[segIdx].end <= cursorDec) {
        segIdx++;
      }
      const remaining = rawEnd - pos;
      if (segIdx >= overlapping.length) {
        appendRawChunk(null, run.rawText.slice(pos, rawEnd));
        cursorDec += remaining;
        pos = rawEnd;
        break;
      }
      const seg = overlapping[segIdx];
      if (cursorDec < seg.start) {
        const take = Math.min(remaining, seg.start - cursorDec);
        appendRawChunk(null, run.rawText.slice(pos, pos + take));
        pos += take;
        cursorDec += take;
      } else {
        const take = Math.min(remaining, seg.end - cursorDec);
        appendRawChunk(seg.id, run.rawText.slice(pos, pos + take));
        pos += take;
        cursorDec += take;
      }
    }
  };

  const entityRegex = /&(?:#x[0-9a-f]+|#[0-9]+|[a-z][a-z0-9]*);/gi;
  let lastRaw = 0;
  let m: RegExpExecArray | null;
  while ((m = entityRegex.exec(run.rawText)) !== null) {
    if (m.index > lastRaw) {
      appendPlainRange(lastRaw, m.index);
    }
    const rawEntity = m[0];
    const decLen = decodeHtmlEntities(rawEntity).length;
    const mid = cursorDec + decLen * 0.5;
    while (segIdx < overlapping.length && overlapping[segIdx].end <= mid) {
      segIdx++;
    }
    const matched =
      segIdx < overlapping.length && mid >= overlapping[segIdx].start && mid < overlapping[segIdx].end
        ? overlapping[segIdx]
        : null;
    appendRawChunk(matched ? matched.id : null, rawEntity);
    cursorDec += decLen;
    lastRaw = entityRegex.lastIndex;
  }

  if (lastRaw < run.rawText.length) {
    appendPlainRange(lastRaw, run.rawText.length);
  }

  flush();
  return out.join('');
}

/**
 * Splits long speakable segments at clause/word boundaries so Android TextToSpeech
 * and Chromium Web Speech never hit engine utterance length caps or stall mid-word.
 */
export function splitSpeakableChunks(text: string, maxChars = 360): string[] {
  const clean = text.replace(/\s+/g, ' ').trim();
  if (!clean) return [];
  if (clean.length <= maxChars) return [clean];

  const chunks: string[] = [];
  let remaining = clean;

  while (remaining.length > maxChars) {
    const windowSlice = remaining.slice(0, maxChars + 1);
    let splitAt = -1;

    // 1. Prefer natural clause pause punctuation
    for (const sep of ['; ', ': ', '—', '–', ', ']) {
      const idx = windowSlice.lastIndexOf(sep);
      if (idx >= Math.floor(maxChars * 0.45)) {
        splitAt = idx + sep.length;
        break;
      }
    }

    // 2. Otherwise fall back cleanly to last whitespace before maxChars
    if (splitAt === -1) {
      const spaceIdx = windowSlice.lastIndexOf(' ');
      if (spaceIdx >= Math.floor(maxChars * 0.35)) {
        splitAt = spaceIdx + 1;
      } else {
        // Unbroken token without spaces (e.g. CJK or URL): split safely at maxChars
        splitAt = maxChars;
      }
    }

    const chunk = remaining.slice(0, splitAt).trim();
    if (chunk) chunks.push(chunk);
    remaining = remaining.slice(splitAt).trim();
  }

  if (remaining) chunks.push(remaining);
  return chunks;
}

export function normalizeLangTag(raw?: string | null): string {
  if (!raw || typeof raw !== 'string') return 'en-US';
  const trimmed = raw.trim().replace(/_/g, '-');
  if (!trimmed || trimmed.toLowerCase() === 'auto') return 'en-US';
  return trimmed;
}

export function resolveEffectiveTtsLanguage(
  configuredLang: string,
  bookLanguage?: string
): {
  effectiveLang: string;
  source: 'book-metadata' | 'manual' | 'fallback';
} {
  if (configuredLang && configuredLang !== 'auto') {
    return { effectiveLang: normalizeLangTag(configuredLang), source: 'manual' };
  }
  if (bookLanguage && bookLanguage.trim()) {
    return { effectiveLang: normalizeLangTag(bookLanguage), source: 'book-metadata' };
  }
  return { effectiveLang: 'en-US', source: 'fallback' };
}

export function normalizeTtsVoices(rawVoices: TtsVoiceDescriptor[]): TtsVoiceDescriptor[] {
  if (!Array.isArray(rawVoices) || rawVoices.length === 0) return [];

  const dedupedBySignature = new Map<string, TtsVoiceDescriptor>();
  for (const voice of rawVoices) {
    if (!voice) continue;
    const baseId = (voice.rawId || voice.id || voice.name || voice.lang || 'voice').trim() || 'voice';
    const normLang = normalizeLangTag(voice.lang);
    const sig = [
      baseId,
      (voice.name || '').trim(),
      normLang.toLowerCase(),
      voice.engineId || 'system',
      voice.localService ? '1' : '0',
    ].join('\u0000');

    const existing = dedupedBySignature.get(sig);
    if (existing) {
      if (voice.isDefault && !existing.isDefault) {
        dedupedBySignature.set(sig, { ...existing, isDefault: true });
      }
      continue;
    }

    dedupedBySignature.set(sig, {
      ...voice,
      id: baseId,
      lang: normLang,
    });
  }

  const usedIds = new Set<string>();
  const result: TtsVoiceDescriptor[] = [];

  for (const voice of dedupedBySignature.values()) {
    const baseId = voice.id;
    let uniqueId = baseId;
    if (usedIds.has(uniqueId)) {
      const locality = voice.localService ? 'offline' : 'network';
      const langCandidate = `${baseId}::${voice.lang}::${locality}`;
      uniqueId = langCandidate;
      let suffix = 2;
      while (usedIds.has(uniqueId)) {
        uniqueId = `${langCandidate}#${suffix++}`;
      }
    }
    usedIds.add(uniqueId);
    result.push(
      uniqueId === baseId
        ? voice
        : {
            ...voice,
            id: uniqueId,
            rawId: voice.rawId || baseId,
          }
    );
  }

  return result;
}

export function pickBestVoiceForLanguage(
  voices: TtsVoiceDescriptor[],
  targetLang: string,
  preferredVoiceId?: string
): {
  voice: TtsVoiceDescriptor | null;
  matchQuality: 'preferred' | 'exact' | 'base' | 'fallback' | 'none';
} {
  if (voices.length === 0) return { voice: null, matchQuality: 'none' };

  if (preferredVoiceId) {
    const exactId = voices.find((v) => v.id === preferredVoiceId);
    if (exactId) return { voice: exactId, matchQuality: 'preferred' };
  }

  const normTarget = normalizeLangTag(targetLang).toLowerCase();
  const baseTarget = normTarget.split('-')[0];

  const exactLang = voices.find((v) => normalizeLangTag(v.lang).toLowerCase() === normTarget);
  if (exactLang) return { voice: exactLang, matchQuality: 'exact' };

  const baseLang = voices.find(
    (v) => normalizeLangTag(v.lang).toLowerCase().split('-')[0] === baseTarget
  );
  if (baseLang) return { voice: baseLang, matchQuality: 'base' };

  const defaultVoice = voices.find((v) => v.isDefault) || voices[0];
  return { voice: defaultVoice, matchQuality: 'fallback' };
}

export interface CallInterruptionDecision {
  nextStatus: 'disabled' | 'idle' | 'paused' | 'speaking' | 'stopped';
  nextPauseReason: TtsPauseReason;
  shouldAutoResume: boolean;
  wasPlayingBeforeCall: boolean;
}

/**
 * Pure state machine for phone-call and audio interruption safe-resume handling.
 */
export function resolveCallInterruptionTransition(params: {
  event: 'call_started' | 'call_ended' | 'manual_pause' | 'manual_stop';
  currentStatus: TtsEngineStatus;
  wasPlayingBeforeInterruption: boolean;
  resumePolicy: TtsResumeAfterCallPolicy;
  hasAudioFocus: boolean;
  sessionValid: boolean;
}): CallInterruptionDecision {
  const {
    event,
    currentStatus,
    wasPlayingBeforeInterruption,
    resumePolicy,
    hasAudioFocus,
    sessionValid,
  } = params;

  if (currentStatus === 'disabled') {
    return {
      nextStatus: 'disabled',
      nextPauseReason: 'disabled',
      shouldAutoResume: false,
      wasPlayingBeforeCall: false,
    };
  }

  if (event === 'manual_stop') {
    return {
      nextStatus: 'stopped',
      nextPauseReason: 'user',
      shouldAutoResume: false,
      wasPlayingBeforeCall: false,
    };
  }

  if (event === 'manual_pause') {
    return {
      nextStatus: 'paused',
      nextPauseReason: 'user',
      shouldAutoResume: false,
      wasPlayingBeforeCall: false,
    };
  }

  if (event === 'call_started') {
    const wasPlaying = currentStatus === 'speaking' || wasPlayingBeforeInterruption;
    const isInactive = currentStatus === 'stopped' || currentStatus === 'idle';
    return {
      nextStatus: isInactive ? currentStatus : 'paused',
      nextPauseReason: isInactive ? 'none' : 'call',
      shouldAutoResume: false,
      wasPlayingBeforeCall: wasPlaying,
    };
  }

  // event === 'call_ended'
  const canResume =
    sessionValid &&
    wasPlayingBeforeInterruption &&
    resumePolicy === 'auto' &&
    hasAudioFocus &&
    currentStatus !== 'stopped' &&
    currentStatus !== 'idle';

  if (canResume) {
    return {
      nextStatus: 'speaking',
      nextPauseReason: 'none',
      shouldAutoResume: true,
      wasPlayingBeforeCall: false,
    };
  }

  const isInactive = currentStatus === 'stopped' || currentStatus === 'idle';
  return {
    nextStatus: isInactive ? currentStatus : 'paused',
    nextPauseReason: isInactive ? 'none' : 'call',
    shouldAutoResume: false,
    wasPlayingBeforeCall: false,
  };
}

// Persistent lifecycle-safe Sleep Timer helpers (anchored on wall-clock epoch ms)
export function getSleepTimerStorageKey(bookId: string): string {
  return `bf_tts_sleep_timer_${bookId}`;
}

export function createSleepTimerState(
  bookId: string,
  mode: TtsSleepTimerMode,
  durationMinutes: number,
  nowMs = Date.now()
): TtsSleepTimerState {
  if (mode === 'duration' && durationMinutes > 0) {
    return {
      bookId,
      mode: 'duration',
      durationMinutes,
      endsAtEpochMs: nowMs + durationMinutes * 60_000,
    };
  }
  if (mode === 'end-of-chapter') {
    return {
      bookId,
      mode: 'end-of-chapter',
      durationMinutes: 0,
      endsAtEpochMs: null,
    };
  }
  return {
    bookId,
    mode: 'off',
    durationMinutes: 0,
    endsAtEpochMs: null,
  };
}

export function computeSleepTimerRemainingMs(
  state: TtsSleepTimerState,
  nowMs = Date.now()
): number {
  if (state.mode !== 'duration' || !state.endsAtEpochMs) return 0;
  return Math.max(0, state.endsAtEpochMs - nowMs);
}

export function readPersistedSleepTimer(bookId: string): TtsSleepTimerState {
  if (typeof localStorage === 'undefined') {
    return createSleepTimerState(bookId, 'off', 0);
  }
  try {
    const raw = localStorage.getItem(getSleepTimerStorageKey(bookId));
    if (!raw) return createSleepTimerState(bookId, 'off', 0);
    const parsed = JSON.parse(raw) as Partial<TtsSleepTimerState>;
    if (parsed.mode === 'end-of-chapter') {
      return createSleepTimerState(bookId, 'end-of-chapter', 0);
    }
    if (
      parsed.mode === 'duration' &&
      typeof parsed.endsAtEpochMs === 'number' &&
      parsed.endsAtEpochMs > Date.now()
    ) {
      return {
        bookId,
        mode: 'duration',
        durationMinutes: typeof parsed.durationMinutes === 'number' ? parsed.durationMinutes : 15,
        endsAtEpochMs: parsed.endsAtEpochMs,
      };
    }
  } catch {
    // Ignore storage corruption
  }
  return createSleepTimerState(bookId, 'off', 0);
}

export function persistSleepTimer(state: TtsSleepTimerState): void {
  if (typeof localStorage === 'undefined') return;
  try {
    if (state.mode === 'off') {
      localStorage.removeItem(getSleepTimerStorageKey(state.bookId));
    } else {
      localStorage.setItem(getSleepTimerStorageKey(state.bookId), JSON.stringify(state));
    }
  } catch {
    // Ignore
  }
}

export function formatRemainingTimer(ms: number): string {
  const totalSec = Math.max(0, Math.ceil(ms / 1000));
  const mins = Math.floor(totalSec / 60);
  const secs = totalSec % 60;
  return `${mins}:${secs.toString().padStart(2, '0')}`;
}

// =========================================================================
// Unified Web Speech API + Capacitor Native BookFlowTts Plugin Bridge
// =========================================================================

interface CapacitorBookFlowTtsPlugin {
  getEngines?: () => Promise<{ engines: TtsEngineDescriptor[] }>;
  getVoices?: (opts?: { engineId?: string }) => Promise<{ voices: TtsVoiceDescriptor[] }>;
  speakSegment?: (opts: {
    utteranceId: string;
    text: string;
    engineId: string;
    voiceId?: string;
    language: string;
    rate: number;
    pitch: number;
    bookId: string;
    bookTitle: string;
    chapterTitle: string;
    progressPercent: number;
    resumeAfterCallPolicy: TtsResumeAfterCallPolicy;
    ttsEnabled: boolean;
    showNotification: boolean;
    lockScreenControls: boolean;
    allowBackgroundPlayback: boolean;
    isPreview?: boolean;
  }) => Promise<{ started: boolean; reason?: string }>;
  pause?: (opts?: { reason?: string }) => Promise<void>;
  resume?: () => Promise<void>;
  stop?: () => Promise<void>;
  setRate?: (opts: { rate: number }) => Promise<void>;
  setPitch?: (opts: { pitch: number }) => Promise<void>;
  updateMetadata?: (opts: {
    bookId: string;
    bookTitle: string;
    chapterTitle: string;
    segmentLabel?: string;
    progressPercent: number;
    isPlaying: boolean;
    ttsEnabled: boolean;
    showNotification: boolean;
    lockScreenControls: boolean;
    allowBackgroundPlayback: boolean;
  }) => Promise<void>;
  syncPolicy?: (opts: {
    ttsEnabled: boolean;
    showNotification: boolean;
    lockScreenControls: boolean;
    allowBackgroundPlayback: boolean;
  }) => Promise<void>;
  openTtsSettings?: () => Promise<{ opened: boolean }>;
  getPendingLaunchBookId?: () => Promise<{ bookId?: string | null; openTtsSettings?: boolean }>;
  addListener?: (
    eventName: string,
    listenerFunc: (event: NativeTtsPlaybackEvent) => void
  ) => Promise<CapacitorListenerHandle> | CapacitorListenerHandle;
}

interface CapacitorListenerHandle {
  remove?: () => Promise<void> | void;
}

function removeListenerHandle(handle: CapacitorListenerHandle | null | undefined): void {
  if (!handle || typeof handle.remove !== 'function') return;
  try {
    void Promise.resolve(handle.remove()).catch(() => {});
  } catch {
    // Ignore synchronous remove errors
  }
}

function getNativeTtsPlugin(): CapacitorBookFlowTtsPlugin | null {
  if (typeof window === 'undefined') return null;
  const cap = (window as unknown as { Capacitor?: { isNativePlatform?: () => boolean; Plugins?: Record<string, unknown> } }).Capacitor;
  const plugin = cap?.Plugins?.BookFlowTts as CapacitorBookFlowTtsPlugin | undefined;
  return plugin || null;
}

class BookFlowTtsBridge {
  private activeWebUtteranceId: string | null = null;
  private webSpeaking = false;
  private nativeSessionActive = false;
  private pendingNativeCallbacks = new Map<
    string,
    { onStart?: () => void; onDone?: () => void; onError?: (err: string) => void }
  >();
  private nativeUtteranceListenerRegistered = false;

  private ensureNativeUtteranceListener() {
    if (this.nativeUtteranceListenerRegistered) return;
    const native = getNativeTtsPlugin();
    if (!native || typeof native.addListener !== 'function') return;
    this.nativeUtteranceListenerRegistered = true;
    try {
      Promise.resolve(
        native.addListener('ttsEvent', (ev) => {
          if (!ev?.utteranceId) return;
          const cb = this.pendingNativeCallbacks.get(ev.utteranceId);
          if (!cb) return;
          if (ev.type === 'utteranceStart') {
            cb.onStart?.();
          } else if (ev.type === 'utteranceDone') {
            this.pendingNativeCallbacks.delete(ev.utteranceId);
            cb.onDone?.();
          } else if (ev.type === 'utteranceError') {
            this.pendingNativeCallbacks.delete(ev.utteranceId);
            cb.onError?.(ev.error || 'Native speech synthesis error');
          }
        })
      ).catch(() => {
        this.nativeUtteranceListenerRegistered = false;
      });
    } catch {
      this.nativeUtteranceListenerRegistered = false;
    }
  }

  getCapabilities(): TtsCapabilities {
    const native = getNativeTtsPlugin();
    if (native) {
      return {
        platform: 'android-native',
        available: true,
        canSelectEngine: typeof native.getEngines === 'function',
        canOpenDeviceTtsSettings: typeof native.openTtsSettings === 'function',
      };
    }
    if (typeof window !== 'undefined' && 'speechSynthesis' in window && typeof SpeechSynthesisUtterance !== 'undefined') {
      return {
        platform: 'web-speech',
        available: true,
        canSelectEngine: false,
        canOpenDeviceTtsSettings: false,
      };
    }
    return {
      platform: 'unavailable',
      available: false,
      canSelectEngine: false,
      canOpenDeviceTtsSettings: false,
      reason: 'Speech synthesis is not available in this browser environment.',
    };
  }

  async listEngines(): Promise<TtsEngineDescriptor[]> {
    const native = getNativeTtsPlugin();
    if (native?.getEngines) {
      try {
        const res = await native.getEngines();
        if (Array.isArray(res?.engines) && res.engines.length > 0) {
          return res.engines;
        }
      } catch {
        // Fallback below
      }
    }
    return [
      {
        id: 'system',
        label: native ? 'Android System Speech Engine' : 'Browser System Speech',
        isDefault: true,
        isNative: Boolean(native),
      },
    ];
  }

  async listVoices(engineId?: string): Promise<TtsVoiceDescriptor[]> {
    const native = getNativeTtsPlugin();
    if (native?.getVoices) {
      try {
        const res = await native.getVoices({ engineId });
        if (Array.isArray(res?.voices)) {
          return normalizeTtsVoices(res.voices);
        }
      } catch {
        // Fallback
      }
    }

    if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
      return [];
    }

    const readVoices = (): TtsVoiceDescriptor[] =>
      normalizeTtsVoices(
        (window.speechSynthesis.getVoices() || []).map((v) => ({
          id: v.voiceURI || v.name,
          name: v.name,
          lang: v.lang || 'en-US',
          engineId: 'system',
          localService: Boolean(v.localService),
          isDefault: Boolean(v.default),
          requiresNetwork: !v.localService,
        }))
      );

    let list = readVoices();
    if (list.length === 0) {
      // Chromium often populates voices asynchronously after first getVoices() call
      list = await new Promise<TtsVoiceDescriptor[]>((resolve) => {
        let settled = false;
        const done = () => {
          if (settled) return;
          settled = true;
          resolve(readVoices());
        };
        const timer = window.setTimeout(done, 450);
        const onVoices = () => {
          window.clearTimeout(timer);
          window.speechSynthesis.removeEventListener?.('voiceschanged', onVoices);
          done();
        };
        window.speechSynthesis.addEventListener?.('voiceschanged', onVoices);
      });
    }
    return list;
  }

  async speakUtterance(params: {
    utteranceId: string;
    text: string;
    engineId: string;
    voiceId: string;
    language: string;
    rate: number;
    pitch: number;
    bookId: string;
    bookTitle: string;
    chapterTitle: string;
    progressPercent: number;
    resumeAfterCallPolicy: TtsResumeAfterCallPolicy;
    ttsEnabled?: boolean;
    showNotification?: boolean;
    lockScreenControls?: boolean;
    allowBackgroundPlayback?: boolean;
    isPreview?: boolean;
    onStart?: () => void;
    onDone?: () => void;
    onError?: (err: string) => void;
  }): Promise<void> {
    if (params.ttsEnabled === false) {
      params.onError?.('Text-to-Speech is turned off.');
      return;
    }

    const native = getNativeTtsPlugin();
    if (native?.speakSegment) {
      this.ensureNativeUtteranceListener();
      this.pendingNativeCallbacks.clear();
      this.pendingNativeCallbacks.set(params.utteranceId, {
        onStart: params.onStart,
        onDone: params.onDone,
        onError: params.onError,
      });
      try {
        const res = await native.speakSegment({
          utteranceId: params.utteranceId,
          text: params.text,
          engineId: params.engineId,
          voiceId: params.voiceId || undefined,
          language: params.language,
          rate: params.rate,
          pitch: params.pitch,
          bookId: params.bookId,
          bookTitle: params.bookTitle,
          chapterTitle: params.chapterTitle,
          progressPercent: params.progressPercent,
          resumeAfterCallPolicy: params.resumeAfterCallPolicy,
          ttsEnabled: true,
          showNotification: Boolean(params.showNotification),
          lockScreenControls: Boolean(params.lockScreenControls),
          allowBackgroundPlayback: Boolean(params.allowBackgroundPlayback),
          isPreview: Boolean(params.isPreview),
        });
        if (res && res.started === false) {
          this.pendingNativeCallbacks.delete(params.utteranceId);
          params.onError?.(res.reason || 'Unable to start Android Text-to-Speech engine.');
        } else if (!params.isPreview) {
          this.nativeSessionActive = true;
        }
      } catch (err) {
        this.pendingNativeCallbacks.delete(params.utteranceId);
        params.onError?.(err instanceof Error ? err.message : 'Native TTS failed to start');
      }
      return;
    }

    if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
      params.onError?.('Speech synthesis is unavailable in this browser.');
      return;
    }

    window.speechSynthesis.cancel();
    this.activeWebUtteranceId = params.utteranceId;

    const utter = new SpeechSynthesisUtterance(params.text);
    utter.lang = normalizeLangTag(params.language);
    utter.rate = Math.min(2.5, Math.max(0.5, params.rate));
    utter.pitch = Math.min(2.0, Math.max(0.5, params.pitch));

    const voices = window.speechSynthesis.getVoices() || [];
    const chosenVoice = params.voiceId
      ? (() => {
          const direct = voices.find((v) => v.voiceURI === params.voiceId || v.name === params.voiceId);
          if (direct) return direct;
          const normalized = normalizeTtsVoices(
            voices.map((v) => ({
              id: v.voiceURI || v.name,
              name: v.name,
              lang: v.lang || 'en-US',
              engineId: 'system',
              localService: Boolean(v.localService),
              isDefault: Boolean(v.default),
              requiresNetwork: !v.localService,
            }))
          );
          const matchedDesc = normalized.find((d) => d.id === params.voiceId);
          if (!matchedDesc) return undefined;
          const baseId = matchedDesc.rawId || matchedDesc.id;
          return (
            voices.find(
              (v) =>
                (v.voiceURI === baseId || v.name === baseId) &&
                normalizeLangTag(v.lang).toLowerCase() === matchedDesc.lang.toLowerCase() &&
                Boolean(v.localService) === matchedDesc.localService
            ) || voices.find((v) => v.voiceURI === baseId || v.name === baseId)
          );
        })()
      : (() => {
          if (voices.length === 0) return undefined;
          const norm = utter.lang.toLowerCase();
          const base = norm.split('-')[0];
          return (
            voices.find((v) => v.lang.toLowerCase() === norm) ||
            voices.find((v) => v.lang.toLowerCase().split('-')[0] === base)
          );
        })();
    if (chosenVoice) {
      try {
        utter.voice = chosenVoice;
      } catch {
        // Fallback cleanly to normalized utter.lang when voice object isn't a native SpeechSynthesisVoice
      }
    }

    let settled = false;
    utter.onstart = () => {
      if (this.activeWebUtteranceId !== params.utteranceId) return;
      this.webSpeaking = true;
      params.onStart?.();
    };
    utter.onend = () => {
      if (settled || this.activeWebUtteranceId !== params.utteranceId) return;
      settled = true;
      this.webSpeaking = false;
      params.onDone?.();
    };
    utter.onerror = (ev) => {
      if (settled || this.activeWebUtteranceId !== params.utteranceId) return;
      settled = true;
      this.webSpeaking = false;
      const errCode = (ev as SpeechSynthesisErrorEvent)?.error || 'speech_error';
      if (errCode === 'canceled' || errCode === 'interrupted') {
        return;
      }
      params.onError?.(`Speech engine error (${errCode})`);
    };

    window.speechSynthesis.speak(utter);
  }

  async pause(): Promise<void> {
    this.pendingNativeCallbacks.clear();
    const native = getNativeTtsPlugin();
    if (native?.pause) {
      if (!this.nativeSessionActive) return;
      try {
        await native.pause({ reason: 'user' });
      } catch {
        // Ignore
      }
      return;
    }
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      if (!this.webSpeaking && !this.activeWebUtteranceId) return;
      this.activeWebUtteranceId = null;
      this.webSpeaking = false;
      window.speechSynthesis.cancel();
    }
  }

  async stop(force = false): Promise<void> {
    this.pendingNativeCallbacks.clear();
    const native = getNativeTtsPlugin();
    if (native?.stop) {
      if (!force && !this.nativeSessionActive) return;
      this.nativeSessionActive = false;
      try {
        await native.stop();
      } catch {
        // Ignore
      }
      return;
    }
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      if (!force && !this.webSpeaking && !this.activeWebUtteranceId) return;
      this.activeWebUtteranceId = null;
      this.webSpeaking = false;
      window.speechSynthesis.cancel();
    }
  }

  async setRate(rate: number): Promise<void> {
    const native = getNativeTtsPlugin();
    if (native?.setRate && this.nativeSessionActive) {
      try {
        await native.setRate({ rate });
      } catch {
        // Ignore
      }
    }
  }

  async setPitch(pitch: number): Promise<void> {
    const native = getNativeTtsPlugin();
    if (native?.setPitch && this.nativeSessionActive) {
      try {
        await native.setPitch({ pitch });
      } catch {
        // Ignore
      }
    }
  }

  async syncPolicy(opts: {
    ttsEnabled: boolean;
    showNotification: boolean;
    lockScreenControls: boolean;
    allowBackgroundPlayback: boolean;
  }): Promise<void> {
    const native = getNativeTtsPlugin();
    if (native?.syncPolicy) {
      try {
        await native.syncPolicy(opts);
      } catch {
        // Ignore
      }
    }
  }

  async updateNowPlaying(meta: {
    bookId: string;
    bookTitle: string;
    chapterTitle: string;
    segmentLabel?: string;
    progressPercent: number;
    isPlaying: boolean;
    ttsEnabled: boolean;
    showNotification: boolean;
    lockScreenControls: boolean;
    allowBackgroundPlayback: boolean;
  }): Promise<void> {
    if (!meta.ttsEnabled || !this.nativeSessionActive) return;
    const native = getNativeTtsPlugin();
    if (native?.updateMetadata) {
      try {
        await native.updateMetadata(meta);
      } catch {
        // Ignore
      }
    }
  }

  async openDeviceTtsSettings(): Promise<boolean> {
    const native = getNativeTtsPlugin();
    if (native?.openTtsSettings) {
      try {
        const res = await native.openTtsSettings();
        return Boolean(res?.opened);
      } catch {
        return false;
      }
    }
    return false;
  }

  async getPendingLaunchTarget(): Promise<{ bookId: string | null; openTtsSettings: boolean }> {
    const native = getNativeTtsPlugin();
    if (native?.getPendingLaunchBookId) {
      try {
        const res = await native.getPendingLaunchBookId();
        return {
          bookId: res?.bookId || null,
          openTtsSettings: Boolean(res?.openTtsSettings),
        };
      } catch {
        return { bookId: null, openTtsSettings: false };
      }
    }
    return { bookId: null, openTtsSettings: false };
  }

  async getPendingLaunchBookId(): Promise<string | null> {
    const target = await this.getPendingLaunchTarget();
    return target.bookId;
  }

  subscribeNativeEvents(handler: (event: NativeTtsPlaybackEvent) => void): () => void {
    const native = getNativeTtsPlugin();
    if (!native || typeof native.addListener !== 'function') return () => {};
    let handle: CapacitorListenerHandle | null = null;
    let disposed = false;
    try {
      Promise.resolve(
        native.addListener('ttsEvent', (ev) => {
          if (!disposed && ev) handler(ev);
        })
      )
        .then((h) => {
          if (disposed) {
            removeListenerHandle(h);
          } else {
            handle = h || null;
          }
        })
        .catch(() => {});
    } catch {
      return () => {};
    }

    return () => {
      disposed = true;
      removeListenerHandle(handle);
      handle = null;
    };
  }
}

export const ttsBridge = new BookFlowTtsBridge();
