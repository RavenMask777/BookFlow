export interface PreviewTermRule {
  id: string;
  original: string;
  replacement: string;
  wholeWord: boolean;
  caseSensitive: boolean;
  enabled: boolean;
}

export interface PreviewSegment {
  text: string;
  replacedFrom?: string;
}

export interface PreviewExportSummary {
  replacementCount: number;
  editedParagraphCount: number;
  updatedParagraphs: number;
  activeRuleCount: number;
  exportedFileName: string;
}

function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function isWordChar(ch: string | undefined): boolean {
  if (!ch) return false;
  return /[\p{L}\p{N}_]/u.test(ch);
}

export function applyPreviewTermRules(
  text: string,
  rules: PreviewTermRule[]
): { segments: PreviewSegment[]; count: number } {
  const active = rules
    .filter((r) => r.enabled && r.original.trim().length > 0)
    .slice()
    .sort((a, b) => b.original.length - a.original.length);

  if (active.length === 0 || text.length === 0) {
    return { segments: [{ text }], count: 0 };
  }

  interface MatchSpan {
    start: number;
    end: number;
    originalText: string;
    replacement: string;
  }

  const matches: MatchSpan[] = [];

  for (const rule of active) {
    const pattern = escapeRegExp(rule.original);
    const flags = rule.caseSensitive ? 'g' : 'gi';
    const regex = new RegExp(pattern, flags);
    let hit: RegExpExecArray | null;
    while ((hit = regex.exec(text)) !== null) {
      const start = hit.index;
      const end = start + hit[0].length;
      if (hit[0].length === 0) {
        regex.lastIndex += 1;
        continue;
      }
      if (rule.wholeWord) {
        if (isWordChar(text[start - 1]) || isWordChar(text[end])) {
          continue;
        }
      }
      const overlaps = matches.some((m) => !(end <= m.start || start >= m.end));
      if (!overlaps) {
        matches.push({
          start,
          end,
          originalText: hit[0],
          replacement: rule.replacement,
        });
      }
    }
  }

  if (matches.length === 0) {
    return { segments: [{ text }], count: 0 };
  }

  matches.sort((a, b) => a.start - b.start);

  const segments: PreviewSegment[] = [];
  let cursor = 0;

  for (const match of matches) {
    if (match.start > cursor) {
      segments.push({ text: text.slice(cursor, match.start) });
    }
    segments.push({
      text: match.replacement,
      replacedFrom: match.originalText,
    });
    cursor = match.end;
  }

  if (cursor < text.length) {
    segments.push({ text: text.slice(cursor) });
  }

  return { segments, count: matches.length };
}

export function resolveEffectiveParagraphs(
  originalParagraphs: string[],
  paragraphOverrides: Record<number, string> = {}
): string[] {
  return originalParagraphs.map((orig, index) => {
    const custom = paragraphOverrides[index];
    return typeof custom === 'string' && custom.trim().length > 0 && custom !== orig ? custom : orig;
  });
}

export function summarizeModifiedExport(
  bookTitle: string,
  originalParagraphs: string[],
  rules: PreviewTermRule[],
  paragraphOverrides: Record<number, string> = {}
): PreviewExportSummary {
  const activeRuleCount = rules.filter((r) => r.enabled && r.original.trim().length > 0).length;
  let replacementCount = 0;
  let editedParagraphCount = 0;
  let updatedParagraphs = 0;

  const resolved = resolveEffectiveParagraphs(originalParagraphs, paragraphOverrides);

  resolved.forEach((paragraph, index) => {
    const wasParagraphEdited = paragraph !== originalParagraphs[index];
    if (wasParagraphEdited) editedParagraphCount += 1;
    const { count } = applyPreviewTermRules(paragraph, rules);
    if (count > 0) replacementCount += count;
    if (count > 0 || wasParagraphEdited) {
      updatedParagraphs += 1;
    }
  });

  const safeSlug =
    bookTitle
      .trim()
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '') || 'bookflow-book';

  return {
    replacementCount,
    editedParagraphCount,
    updatedParagraphs,
    activeRuleCount,
    exportedFileName: `${safeSlug}-edited.epub`,
  };
}

export function buildChapterSharePreview(
  chapterTitle: string,
  paragraphs: string[],
  rules: PreviewTermRule[],
  format: 'txt' | 'html',
  paragraphOverrides: Record<number, string> = {}
): { fileName: string; content: string } {
  const resolved = resolveEffectiveParagraphs(paragraphs, paragraphOverrides).map((p) =>
    applyPreviewTermRules(p, rules)
      .segments.map((s) => s.text)
      .join('')
  );
  const safeSlug =
    chapterTitle
      .trim()
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '') || 'chapter';

  if (format === 'html') {
    const body = resolved.map((p) => `  <p>${p.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')}</p>`).join('\n');
    return {
      fileName: `${safeSlug}.html`,
      content: `<article>\n  <h1>${chapterTitle}</h1>\n${body}\n</article>`,
    };
  }

  return {
    fileName: `${safeSlug}.txt`,
    content: `${chapterTitle}\n\n${resolved.join('\n\n')}`,
  };
}
