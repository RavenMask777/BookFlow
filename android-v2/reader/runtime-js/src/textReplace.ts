export interface RuntimeGlossaryRule {
  id: string;
  originalTerm: string;
  replacementTerm: string;
  caseSensitive?: boolean;
  wholeWord?: boolean;
  enabled?: boolean;
}

export interface ReplacementSegment {
  text: string;
  ruleId: string | null;
  originalText: string | null;
}

function escapeRegExp(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function isWordChar(ch: string): boolean {
  return Boolean(ch) && /[\p{L}\p{N}_]/u.test(ch);
}

/**
 * Longest-match-first, global non-overlapping glossary replacement splitter.
 * Respects `wholeWord` (default true) and `caseSensitive` (default false) per rule.
 */
export function splitTextWithGlossary(
  text: string,
  rules: RuntimeGlossaryRule[]
): ReplacementSegment[] {
  if (!text || !Array.isArray(rules) || rules.length === 0) {
    return [{ text, ruleId: null, originalText: null }];
  }

  const active = rules
    .map((r, index) => ({ rule: r, index }))
    .filter(({ rule }) => Boolean(rule && rule.enabled !== false && rule.originalTerm && rule.originalTerm.length > 0))
    .sort((a, b) => {
      const lenDiff = b.rule.originalTerm.length - a.rule.originalTerm.length;
      return lenDiff !== 0 ? lenDiff : a.index - b.index;
    });

  if (active.length === 0) {
    return [{ text, ruleId: null, originalText: null }];
  }

  const compiled = active.map(({ rule }) => ({
    rule,
    wholeWord: rule.wholeWord !== false,
    startsWord: isWordChar(rule.originalTerm[0]),
    endsWord: isWordChar(rule.originalTerm[rule.originalTerm.length - 1]),
    regex: new RegExp(escapeRegExp(rule.originalTerm), rule.caseSensitive ? 'g' : 'gi'),
  }));

  const segments: ReplacementSegment[] = [];
  let cursor = 0;

  while (cursor < text.length) {
    let bestStart = -1;
    let bestEnd = -1;
    let bestRule: RuntimeGlossaryRule | null = null;
    let bestMatchedText = '';

    for (const entry of compiled) {
      entry.regex.lastIndex = cursor;
      let match = entry.regex.exec(text);
      while (match) {
        const start = match.index;
        const end = start + match[0].length;
        if (entry.wholeWord) {
          const prevOk = !entry.startsWord || start === 0 || !isWordChar(text[start - 1]);
          const nextOk = !entry.endsWord || end >= text.length || !isWordChar(text[end]);
          if (!prevOk || !nextOk) {
            entry.regex.lastIndex = start + 1;
            match = entry.regex.exec(text);
            continue;
          }
        }
        if (
          bestStart === -1 ||
          start < bestStart ||
          (start === bestStart && end - start > bestEnd - bestStart)
        ) {
          bestStart = start;
          bestEnd = end;
          bestRule = entry.rule;
          bestMatchedText = match[0];
        }
        break;
      }
    }

    if (bestRule === null || bestStart === -1) {
      segments.push({ text: text.slice(cursor), ruleId: null, originalText: null });
      break;
    }

    if (bestStart > cursor) {
      segments.push({ text: text.slice(cursor, bestStart), ruleId: null, originalText: null });
    }
    segments.push({
      text: bestRule.replacementTerm ?? '',
      ruleId: bestRule.id,
      originalText: bestMatchedText,
    });
    cursor = Math.max(bestEnd, bestStart + 1);
  }

  return segments.length > 0 ? segments : [{ text, ruleId: null, originalText: null }];
}

export function applyGlossaryToPlainText(
  text: string,
  rules: RuntimeGlossaryRule[]
): string {
  return splitTextWithGlossary(text, rules)
    .map((seg) => seg.text)
    .join('');
}

export function computeEffectiveFontSizePx(
  baseFontSizePx: number,
  fontScale: number
): number {
  const safeBase = Math.max(10, Math.min(36, Number.isFinite(baseFontSizePx) ? baseFontSizePx : 18));
  const safeScale = Math.max(0.7, Math.min(2.0, Number.isFinite(fontScale) ? fontScale : 1.0));
  return Math.round(safeBase * safeScale * 10) / 10;
}
