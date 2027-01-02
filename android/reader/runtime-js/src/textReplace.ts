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

const WORD_CHAR_REGEX = /[\p{L}\p{N}_]/u;

function isWordChar(ch: string): boolean {
  return Boolean(ch) && WORD_CHAR_REGEX.test(ch);
}

export interface CompiledGlossaryEntry {
  rule: RuntimeGlossaryRule;
  wholeWord: boolean;
  startsWord: boolean;
  endsWord: boolean;
  regex: RegExp;
}

export type CompiledGlossaryMatcher = CompiledGlossaryEntry[];

export function compileGlossaryMatcher(rules: RuntimeGlossaryRule[]): CompiledGlossaryMatcher {
  if (!Array.isArray(rules) || rules.length === 0) return [];
  const active = rules
    .map((r, index) => ({ rule: r, index }))
    .filter(({ rule }) => Boolean(rule && rule.enabled !== false && rule.originalTerm && rule.originalTerm.length > 0))
    .sort((a, b) => {
      const lenDiff = b.rule.originalTerm.length - a.rule.originalTerm.length;
      return lenDiff !== 0 ? lenDiff : a.index - b.index;
    });

  return active.map(({ rule }) => ({
    rule,
    wholeWord: rule.wholeWord !== false,
    startsWord: isWordChar(rule.originalTerm[0]),
    endsWord: isWordChar(rule.originalTerm[rule.originalTerm.length - 1]),
    regex: new RegExp(escapeRegExp(rule.originalTerm), rule.caseSensitive ? 'g' : 'gi'),
  }));
}

interface CachedRuleHit {
  start: number; // -2 means exhausted for remainder of string
  end: number;
  matchedText: string;
}

export function splitTextWithCompiledGlossary(
  text: string,
  compiled: CompiledGlossaryMatcher
): ReplacementSegment[] {
  if (!text || compiled.length === 0) {
    return [{ text, ruleId: null, originalText: null }];
  }

  const hits: CachedRuleHit[] = new Array(compiled.length);
  for (let i = 0; i < compiled.length; i++) {
    hits[i] = { start: -1, end: -1, matchedText: '' };
  }

  const segments: ReplacementSegment[] = [];
  let cursor = 0;

  while (cursor < text.length) {
    let bestStart = -1;
    let bestEnd = -1;
    let bestRule: RuntimeGlossaryRule | null = null;
    let bestMatchedText = '';

    for (let i = 0; i < compiled.length; i++) {
      const hit = hits[i];
      if (hit.start === -2) continue;

      const entry = compiled[i];
      if (hit.start < cursor) {
        entry.regex.lastIndex = cursor;
        let match = entry.regex.exec(text);
        let found = false;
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
          hit.start = start;
          hit.end = end;
          hit.matchedText = match[0];
          found = true;
          break;
        }
        if (!found) {
          hit.start = -2;
          continue;
        }
      }

      if (
        bestStart === -1 ||
        hit.start < bestStart ||
        (hit.start === bestStart && hit.end - hit.start > bestEnd - bestStart)
      ) {
        bestStart = hit.start;
        bestEnd = hit.end;
        bestRule = entry.rule;
        bestMatchedText = hit.matchedText;
      }
    }

    if (bestRule === null || bestStart === -1) {
      if (cursor === 0) {
        return [{ text, ruleId: null, originalText: null }];
      }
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
  const compiled = compileGlossaryMatcher(rules);
  if (compiled.length === 0) {
    return [{ text, ruleId: null, originalText: null }];
  }
  return splitTextWithCompiledGlossary(text, compiled);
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
  fontScale: number,
  systemFontScale = 1.0,
  measuredZoomScale = 1.0
): number {
  const safeBase = Math.max(10, Math.min(36, Number.isFinite(baseFontSizePx) ? baseFontSizePx : 18));
  const safeScale = Math.max(0.7, Math.min(2.0, Number.isFinite(fontScale) ? fontScale : 1.0));
  const safeSys = Math.max(0.75, Math.min(1.35, Number.isFinite(systemFontScale) ? systemFontScale : 1.0));
  const safeZoom = Math.max(0.5, Math.min(2.0, Number.isFinite(measuredZoomScale) ? measuredZoomScale : 1.0));
  const sysCorrection = Math.abs(safeSys - safeZoom) > 0.03 ? safeSys / safeZoom : 1.0;
  return Math.round(safeBase * safeScale * sysCorrection * 10) / 10;
}

export function buildTextShadowCssRules(enabled: boolean, isDarkTheme: boolean): string {
  if (enabled) {
    const tone = isDarkTheme ? '0 1px 1px rgba(0, 0, 0, 0.36)' : '0 1px 1px rgba(0, 0, 0, 0.08)';
    return `#bf-reader-content { text-shadow: ${tone}; }`;
  }
  return '';
}

export function buildFontSmoothingCssRules(
  enabled: boolean,
  ligaturesEnabled: boolean = enabled
): string {
  const ligatures = ligaturesEnabled
    ? 'font-variant-ligatures: common-ligatures contextual;'
    : 'font-variant-ligatures: none;';
  const optical = enabled ? 'font-optical-sizing: auto;' : 'font-optical-sizing: none;';
  return `text-rendering: auto; font-kerning: normal; ${ligatures} ${optical}`;
}

export type DropCapMode = 'original' | 'clamp' | 'off';

export function normalizeDropCapMode(raw?: string | null): DropCapMode {
  const clean = (raw || '').trim().toLowerCase();
  if (clean === 'clamp') return 'clamp';
  if (clean === 'off') return 'off';
  return 'original';
}

const DROP_CAP_CLASS_REGEX =
  /(?:drop[-_]?cap|first[-_]?(?:letter|char)|initial[-_]?cap|lettrine|big[-_]?letter|opening[-_]?cap|drop[-_]?letter|\binitial\b)/i;
const DROP_CAP_SPAN_TEXT_REGEX = /^[“"‘'«„]?\p{L}$|^\p{N}$/u;

export function isDropCapSpanCandidate(
  text: string,
  className: string,
  computedFloat: string,
  computedFontSizePx: number,
  parentFontSizePx: number
): boolean {
  const t = (text || '').trim();
  if (!t || t.length > 2 || !DROP_CAP_SPAN_TEXT_REGEX.test(t)) return false;
  if (DROP_CAP_CLASS_REGEX.test(className || '')) return true;
  const f = (computedFloat || '').toLowerCase();
  if (f === 'left' || f === 'right') return true;
  return parentFontSizePx > 0 && computedFontSizePx >= parentFontSizePx * 1.45;
}

const DC_SPAN_SEL =
  '#bf-reader-content [data-bf-dc-span="1"],#bf-reader-content span.dropcap,#bf-reader-content span.drop-cap,#bf-reader-content span.drop_cap,#bf-reader-content span.first-letter,#bf-reader-content span.initial-cap,#bf-reader-content span.lettrine';
const DC_FL_SEL =
  '#bf-reader-content p[data-bf-dropcap="1"]::first-letter,#bf-reader-content div[data-bf-dropcap="1"]::first-letter,#bf-reader-content p.dropcap::first-letter,#bf-reader-content p.drop-cap::first-letter,#bf-reader-content p.drop_cap::first-letter,#bf-reader-content p.first-letter::first-letter,#bf-reader-content p.initial-cap::first-letter,#bf-reader-content p.has-dropcap::first-letter,#bf-reader-content p.lettrine::first-letter,#bf-reader-content div.dropcap::first-letter,#bf-reader-content div.drop-cap::first-letter,#bf-reader-content div.drop_cap::first-letter,#bf-reader-content div.first-letter::first-letter,#bf-reader-content div.initial-cap::first-letter,#bf-reader-content div.has-dropcap::first-letter,#bf-reader-content div.lettrine::first-letter';

export function buildDropCapCssRules(mode: DropCapMode): string {
  if (mode === 'off') {
    return `${DC_SPAN_SEL},${DC_FL_SEL},#bf-reader-content p::first-letter,${LEAF_PROSE_DIV_SELECTOR}::first-letter{float:none!important;display:inline!important;position:static!important;font-family:inherit!important;font-size:inherit!important;font-weight:inherit!important;font-style:inherit!important;line-height:inherit!important;letter-spacing:inherit!important;text-indent:0!important;width:auto!important;min-width:0!important;height:auto!important;max-height:none!important;margin:0!important;padding:0!important;border:0!important;background:none!important;vertical-align:baseline!important}`;
  }
  if (mode === 'clamp') {
    return `#bf-reader-content p[data-bf-dropcap="1"]{text-indent:0!important}#bf-reader-content div[data-bf-dropcap="1"]{text-indent:0!important}${DC_SPAN_SEL},${DC_FL_SEL}{float:left!important;font-size:clamp(1.8em,2.2em,44px)!important;line-height:0.86!important;max-height:2.4em!important;width:auto!important;min-width:0!important;height:auto!important;margin:0.04em 0.1em 0 0!important;padding:0!important;text-indent:0!important;letter-spacing:0!important;vertical-align:top!important}`;
  }
  return '';
}

const OPENING_QUOTE_REGEX = /^[\s]*[“"‘'「『«„]/;
const SEPARATOR_GLYPH_RUN_REGEX = /^(?:[xXoO*•·.\-–—~_=+]\s*){2,9}$/;
const INDENT_EXCLUDED_HINT_REGEX =
  /(?:footnote|endnote|noteref|note|aside|title|heading|header|footer|subhead|subtitle|caption|dropcap|smallcaps|ornament|asterism|dinkus|scene[-_]?break|scenebreak|divider|separator|flourish|glyph|epigraph|dedication|copyright|titlepage|center|right)/i;

export function classifyParagraphIndent(
  text: string,
  ownHints: string,
  textAlign: string,
  inExcludedContainer: boolean
): 'indent' | 'no-indent' | 'skip' {
  const t = (text || '').trim();
  const quoted = /^[“"‘'「『«„].*[”"’'」』»“]$/u.test(t);
  if (!t || (!quoted && (!/[\p{L}\p{N}]/u.test(t) || SEPARATOR_GLYPH_RUN_REGEX.test(t)))) return 'no-indent';
  const a = (textAlign || '').toLowerCase();
  if (a === 'center' || a === 'right' || a === 'end') return 'no-indent';
  if (inExcludedContainer || INDENT_EXCLUDED_HINT_REGEX.test(ownHints || '')) return 'skip';
  return 'indent';
}

export function shouldApplyHangingQuote(text: string): boolean {
  if (!text) return false;
  return OPENING_QUOTE_REGEX.test(text);
}

export function buildHangingPunctuationCssRules(
  enabled: boolean,
  supportsNative: boolean,
  hasFirstLineIndent: boolean
): string {
  if (!enabled) return '';
  if (supportsNative) {
    return '#bf-reader-content p, #bf-reader-content blockquote { hanging-punctuation: first allow-end last; }';
  }
  if (hasFirstLineIndent) {
    return '#bf-reader-content p, #bf-reader-content blockquote { hanging-punctuation: first allow-end last; }';
  }
  return `
    #bf-reader-content p, #bf-reader-content blockquote {
      hanging-punctuation: first allow-end last;
    }
    #bf-reader-content p[data-bf-hang-quote="1"],
    #bf-reader-content blockquote[data-bf-hang-quote="1"] {
      text-indent: -0.44em !important;
      padding-left: 0.44em !important;
    }`;
}

const BUNDLED_STATIC_WEIGHTS: ReadonlyArray<{ pattern: RegExp; weights: ReadonlyArray<number> }> = [
  { pattern: /\broboto\b/i, weights: [400, 500, 700] },
  { pattern: /\batkinson\s+hyperlegible\b/i, weights: [400, 700] },
  { pattern: /\bopendyslexic\b/i, weights: [400, 700] },
];

export function detectBundledStaticWeights(fontFamilyCss: string): ReadonlyArray<number> | null {
  if (!fontFamilyCss) return null;
  const primary = fontFamilyCss.split(',')[0]?.trim().replace(/^['"]|['"]$/g, '') || '';
  for (const entry of BUNDLED_STATIC_WEIGHTS) {
    if (entry.pattern.test(primary)) return entry.weights;
  }
  return null;
}

export function snapStaticFontWeight(
  requestedWeight: number,
  availableWeights: ReadonlyArray<number> | null,
  fontItalic = false,
  fontFamilyCss = ''
): number {
  const clamped = Math.max(300, Math.min(800, Number.isFinite(requestedWeight) ? requestedWeight : 400));
  if (!availableWeights || availableWeights.length === 0) return clamped;
  const effective = fontItalic && /\broboto\b/i.test((fontFamilyCss.split(',')[0] || ''))
    ? availableWeights.filter((w) => w !== 500)
    : availableWeights;
  const pool = effective.length > 0 ? effective : availableWeights;
  let best = pool[0];
  let bestDiff = Math.abs(clamped - best);
  for (let i = 1; i < pool.length; i++) {
    const candidate = pool[i];
    const diff = Math.abs(clamped - candidate);
    if (diff < bestDiff || (diff === bestDiff && candidate < best)) {
      best = candidate;
      bestDiff = diff;
    }
  }
  return best;
}

export function detectShadowInCssText(cssText: string): boolean {
  if (!cssText) return false;
  const regex = /text-shadow\s*:\s*([^;!}]+)/gi;
  let match: RegExpExecArray | null = regex.exec(cssText);
  while (match) {
    const val = match[1].trim().toLowerCase();
    if (val && val !== 'none' && val !== 'initial' && val !== 'inherit' && val !== 'unset') {
      return true;
    }
    match = regex.exec(cssText);
  }
  return false;
}

export function normalizeDetectedAlign(rawAlign: string | null | undefined): string {
  const clean = (rawAlign || '').trim().toLowerCase();
  switch (clean) {
    case 'justify':
      return 'justify';
    case 'center':
      return 'center';
    case 'right':
    case 'end':
      return 'right';
    case 'left':
    case 'start':
      return 'left';
    default:
      return 'epub-default';
  }
}

export const NON_HYPHENATED_PROSE_EXCLUDE =
  ':not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)';

/**
 * Returns true when an element inherits/matches the book's body default alignment
 * and is therefore safe to override without flattening semantic center/right blocks
 * or headings.
 */
export function shouldTagAlignBody(
  elementAlign: string | null | undefined,
  bodyAlign: string | null | undefined,
  isHeading: boolean
): boolean {
  if (isHeading) return false;
  const normEl = normalizeDetectedAlign(elementAlign);
  const normBody = normalizeDetectedAlign(bodyAlign);
  if (normEl === 'epub-default') return true;
  if (normBody === 'epub-default') return normEl === 'left';
  return normEl === normBody;
}

/**
 * Builds a prose-only font-family override rule that wins over publisher declarations
 * without disabling the book's stylesheets or flattening headings, dividers, and captions.
 */
export function buildProseFontOverrideCss(isEpubDefaultFont: boolean): string {
  if (isEpubDefaultFont) return '';
  const excl = NON_HYPHENATED_PROSE_EXCLUDE;
  return `html body #bf-reader-content p${excl},html body #bf-reader-content li${excl},html body #bf-reader-content dd${excl},html body #bf-reader-content dt${excl},html body #bf-reader-content td${excl},html body #bf-reader-content blockquote${excl},${LEAF_PROSE_DIV_SELECTOR}{font-family: var(--bf-font-family) !important;}`;
}

export type FontRoleMappingMode = 'keep' | 'body' | 'replace';

export interface FontRoleMappingRule {
  familyKey?: string;
  selectors: string[];
  mode: FontRoleMappingMode;
  fontFamilyCss?: string;
  originalFontFamilyCss?: string;
  isBodyRole?: boolean;
}

function sanitizeRoleCssValue(raw: string | null | undefined): string {
  if (!raw) return '';
  return String(raw)
    .replace(/\s*!important\s*$/i, '')
    .replace(/<\/style/gi, '')
    .replace(/[;{}<>]/g, '')
    .trim();
}

function scopeRoleSelector(raw: string): string | null {
  const clean = String(raw || '').replace(/\s+/g, ' ').trim();
  if (!clean) return null;
  if (/[{};<>]/.test(clean) || clean.startsWith('@')) return null;
  const lower = clean.toLowerCase();
  if (lower === 'html' || lower === ':root') return null;
  if (lower === 'body' || lower === 'html body') {
    return 'html body #bf-reader-content';
  }
  if (clean.includes('#bf-reader-content')) return clean;

  // Handle qualified root selectors such as `html.calibre`, `body.calibre1`,
  // and `body.titlepage p.byline` so #bf-reader-content sits inside <body> rather
  // than creating impossible `... #bf-reader-content body.titlepage` selectors.
  const htmlBodyMatch = clean.match(/^(html(?:[.#:\[][^\s>+~]*)?)\s+(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);
  if (htmlBodyMatch) {
    const [, htmlPart, bodyPart, rest] = htmlBodyMatch;
    return rest
      ? `${htmlPart} ${bodyPart} #bf-reader-content ${rest.trim()}`
      : `${htmlPart} ${bodyPart} #bf-reader-content`;
  }
  const bodyMatch = clean.match(/^(body(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);
  if (bodyMatch) {
    const [, bodyPart, rest] = bodyMatch;
    return rest
      ? `html ${bodyPart} #bf-reader-content ${rest.trim()}`
      : `html ${bodyPart} #bf-reader-content`;
  }
  const htmlMatch = clean.match(/^(html(?:[.#:\[][^\s>+~]*)?)(?:\s+(.+))?$/i);
  if (htmlMatch) {
    const [, htmlPart, rest] = htmlMatch;
    return rest
      ? `${htmlPart} body #bf-reader-content ${rest.trim()}`
      : `${htmlPart} body #bf-reader-content`;
  }
  return `html body #bf-reader-content ${clean}`;
}

/**
 * Emits one scoped CSS rule per mapped font role using the parsed selectors from the book's
 * stylesheet (G-3), following the same specificity pattern as buildProseFontOverrideCss and
 * touching nothing else.
 *
 * Body roles are emitted first with any selector claimed by a specific non-body role
 * excluded, and specific non-body roles are emitted last so headings, ornaments, and
 * semantic blocks never lose a source-order tie to the body font.
 */
export function buildFontRoleOverrideCss(
  rules: ReadonlyArray<FontRoleMappingRule> | null | undefined,
  isEpubDefaultBodyFont: boolean,
  publisherBodyFontFamilyCss?: string | null
): string {
  if (!Array.isArray(rules) || rules.length === 0) return '';
  const safeBodyFallback = sanitizeRoleCssValue(publisherBodyFontFamilyCss);

  const orderedRules: Array<{ rule: FontRoleMappingRule; scoped: string[]; targetValue: string }> = [];
  const claimedBySpecific = new Set<string>();

  // First pass: resolve each rule and collect selectors claimed by non-body roles.
  for (const rule of rules) {
    if (!rule || !Array.isArray(rule.selectors) || rule.selectors.length === 0) continue;
    let targetValue = '';
    if (rule.mode === 'keep') {
      // With EPUB Default body, leaving the role untouched preserves the publisher CSS.
      // With a chosen body font, preserve non-body roles explicitly so prose overrides do not flatten them.
      if (isEpubDefaultBodyFont || rule.isBodyRole) continue;
      targetValue = sanitizeRoleCssValue(rule.originalFontFamilyCss);
    } else if (rule.mode === 'body') {
      targetValue = isEpubDefaultBodyFont ? safeBodyFallback : 'var(--bf-font-family)';
    } else if (rule.mode === 'replace') {
      targetValue = sanitizeRoleCssValue(rule.fontFamilyCss);
    }
    if (!targetValue) continue;

    const seen = new Set<string>();
    const scoped: string[] = [];
    for (const sel of rule.selectors) {
      const next = scopeRoleSelector(sel);
      if (next && !seen.has(next)) {
        seen.add(next);
        scoped.push(next);
        if (!rule.isBodyRole) {
          claimedBySpecific.add(next.toLowerCase());
        }
      }
    }
    if (scoped.length === 0) continue;
    orderedRules.push({ rule, scoped, targetValue });
  }

  // Emit body rules first (excluding selectors claimed by specific roles), then specific rules.
  const bodyBlocks: string[] = [];
  const specificBlocks: string[] = [];
  for (const entry of orderedRules) {
    const selectors = entry.rule.isBodyRole
      ? entry.scoped.filter((s) => !claimedBySpecific.has(s.toLowerCase()))
      : entry.scoped;
    if (selectors.length === 0) continue;
    const block = `${selectors.join(',\n      ')} {\n        font-family: ${entry.targetValue} !important;\n      }`;
    if (entry.rule.isBodyRole) {
      bodyBlocks.push(block);
    } else {
      specificBlocks.push(block);
    }
  }
  const blocks = [...bodyBlocks, ...specificBlocks];
  return blocks.length === 0 ? '' : `\n      ${blocks.join('\n      ')}`;
}

/**
 * Builds targeted hyphenation override CSS on prose elements while protecting
 * preformatted, code, monospace, terminal, and chatlog blocks from hyphenation.
 */
export function buildHyphenationCssRules(enabled: boolean): string {
  const value = enabled ? 'auto' : 'none';
  const excl = NON_HYPHENATED_PROSE_EXCLUDE;
  return `
      html body #bf-reader-content p${excl},
      html body #bf-reader-content li${excl},
      html body #bf-reader-content dd${excl},
      html body #bf-reader-content blockquote${excl},
      html body #bf-reader-content [data-bf-align-body="1"]${excl} {
        hyphens: ${value} !important;
        -webkit-hyphens: ${value} !important;
      }
      html body #bf-reader-content :is(pre, code, .mono, .bx-terminal, .pl-mono, .chatlog),
      html body #bf-reader-content :is(pre, code, .mono, .bx-terminal, .pl-mono, .chatlog) * {
        hyphens: none !important;
        -webkit-hyphens: none !important;
      }`;
}

export interface EpubCssSampleInput {
  chars: number;
  fontSizePx: number;
  fontWeight: number;
  isItalic: boolean;
  isUnderline: boolean;
  lineHeightPx: number | null;
  marginBottomPx: number;
  letterSpacingPx: number;
  textAlign: string;
  hyphenAuto: boolean;
}

export interface InspectedEpubCssResult {
  hasProse: boolean;
  fontSizePx: number;
  fontWeight: number;
  fontItalic: boolean;
  fontUnderline: boolean;
  textShadow: boolean;
  lineHeight: number;
  paragraphSpacingEm: number;
  letterSpacingEm: number;
  textAlign: string;
  hyphenation: boolean;
}

function weightedMedian(items: Array<{ value: number; weight: number }>): number {
  if (items.length === 0) return 0;
  const sorted = [...items].sort((a, b) => a.value - b.value);
  const totalWeight = sorted.reduce((acc, it) => acc + Math.max(1, it.weight), 0);
  let cumulative = 0;
  for (const item of sorted) {
    cumulative += Math.max(1, item.weight);
    if (cumulative >= totalWeight / 2) return item.value;
  }
  return sorted[sorted.length - 1].value;
}

export function computeDominantEpubTypography(
  samples: EpubCssSampleInput[],
  zoomScale = 1.0,
  hasCssShadow = false
): InspectedEpubCssResult {
  const safeZoom = Math.max(0.5, Math.min(2.0, Number.isFinite(zoomScale) ? zoomScale : 1.0));
  const totalChars = samples.reduce((sum, s) => sum + Math.max(0, s.chars), 0);
  if (samples.length === 0 || totalChars < 40) {
    return {
      hasProse: false,
      fontSizePx: 18,
      fontWeight: 400,
      fontItalic: false,
      fontUnderline: false,
      textShadow: hasCssShadow,
      lineHeight: 1.7,
      paragraphSpacingEm: 1.15,
      letterSpacingEm: 0,
      textAlign: 'epub-default',
      hyphenation: false,
    };
  }

  const sizeEntries = samples
    .filter((s) => Number.isFinite(s.fontSizePx) && s.fontSizePx > 0)
    .map((s) => ({ value: s.fontSizePx / safeZoom, weight: Math.max(1, s.chars) }));
  const rawSize = sizeEntries.length > 0 ? weightedMedian(sizeEntries) : 18;
  const fontSizePx = Math.max(10, Math.min(36, Math.round(rawSize)));

  const weightEntries = samples
    .filter((s) => Number.isFinite(s.fontWeight) && s.fontWeight > 0)
    .map((s) => ({ value: s.fontWeight, weight: Math.max(1, s.chars) }));
  const rawWeight = weightEntries.length > 0 ? weightedMedian(weightEntries) : 400;
  const fontWeight = Math.max(300, Math.min(800, Math.round(rawWeight / 100) * 100));

  let italicChars = 0;
  let underlineChars = 0;
  let hyphenChars = 0;
  const alignWeights: Record<string, number> = {};
  const lhEntries: Array<{ value: number; weight: number }> = [];
  const gapEntries: Array<{ value: number; weight: number }> = [];
  const lsEntries: Array<{ value: number; weight: number }> = [];

  for (const s of samples) {
    const w = Math.max(1, s.chars);
    if (s.isItalic) italicChars += w;
    if (s.isUnderline) underlineChars += w;
    if (s.hyphenAuto) hyphenChars += w;
    const alignKey = normalizeDetectedAlign(s.textAlign);
    alignWeights[alignKey] = (alignWeights[alignKey] ?? 0) + w;

    const unitPx = Math.max(8, s.fontSizePx);
    if (s.lineHeightPx !== null && Number.isFinite(s.lineHeightPx) && s.lineHeightPx > 0) {
      lhEntries.push({ value: s.lineHeightPx / unitPx, weight: w });
    } else {
      lhEntries.push({ value: 1.5, weight: w });
    }
    if (Number.isFinite(s.marginBottomPx) && s.marginBottomPx >= 0) {
      gapEntries.push({ value: s.marginBottomPx / unitPx, weight: w });
    }
    if (Number.isFinite(s.letterSpacingPx)) {
      lsEntries.push({ value: s.letterSpacingPx / unitPx, weight: w });
    }
  }

  const rawLh = lhEntries.length > 0 ? weightedMedian(lhEntries) : 1.7;
  const lineHeight = Math.max(1.1, Math.min(2.6, Math.round(rawLh * 20) / 20));
  const rawGap = gapEntries.length > 0 ? weightedMedian(gapEntries) : 1.15;
  const paragraphSpacingEm = Math.max(0, Math.min(2.2, Math.round(rawGap * 20) / 20));
  const rawLs = lsEntries.length > 0 ? weightedMedian(lsEntries) : 0;
  const letterSpacingEm = Math.max(-0.04, Math.min(0.24, Math.round(rawLs * 100) / 100));

  let bestAlign = 'epub-default';
  let bestAlignW = 0;
  for (const [k, v] of Object.entries(alignWeights)) {
    if (v > bestAlignW) {
      bestAlign = k;
      bestAlignW = v;
    }
  }

  return {
    hasProse: true,
    fontSizePx,
    fontWeight,
    fontItalic: italicChars > totalChars * 0.6,
    fontUnderline: underlineChars > totalChars * 0.6,
    textShadow: hasCssShadow,
    lineHeight,
    paragraphSpacingEm,
    letterSpacingEm,
    textAlign: bestAlign,
    hyphenation: hyphenChars > totalChars * 0.5,
  };
}

export const SAFE_COVER_NOT_SELECTOR =
  ':not(.bf-cover-page):not(.bf-cover):not([class^="cover"]):not([class*=" cover"]):not([id^="cover"])';

export const LEAF_PROSE_DIV_SELECTOR =
  `:root #bf-page-frame #bf-reader-content div${SAFE_COVER_NOT_SELECTOR}:not(.sys):not(.note):not(.box):not(.card):not(.epigraph):not(.caption):not(.chatlog):not(.mono):not(.bx-terminal):not(.pl-mono):not(:has(p,div,h1,h2,h3,h4,h5,h6,ul,ol,blockquote,table,figure,img,svg,pre,hr,canvas,video,audio))`;

const PROTECTED_FONT_SEMANTIC_REGEX =
  /(?:footnote|endnote|noteref|note|aside|chapter|title|heading|header|footer|subhead|subtitle|caption|extra|epigraph|dedication|dropcap|smallcaps|cover)/i;

const PROSE_BLOCK_TAGS = new Set(['p', 'li', 'dd', 'dt', 'td', 'blockquote', 'div']);

export interface ElementFontProfile {
  tagName: string;
  origCssPx: number;
  textLength: number;
  hasExplicitInlineFontSize: boolean;
  semanticHints: string;
  isLeafBlock: boolean;
}

export function computeFontDeltaPx(
  targetEffectiveFontPx: number,
  baselineBodyCssPx: number,
  sysFontScale = 1.0,
  zoomScale = 1.0
): number {
  const safeBase = Math.max(10, Math.min(36, Number.isFinite(baselineBodyCssPx) ? baselineBodyCssPx : 18));
  const baselineEffectivePx = computeEffectiveFontSizePx(safeBase, 1.0, sysFontScale, zoomScale);
  const safeTarget = Number.isFinite(targetEffectiveFontPx) ? targetEffectiveFontPx : baselineEffectivePx;
  return Math.round((safeTarget - baselineEffectivePx) * 10) / 10;
}

export function computeShiftedFontSizePx(
  origCssPx: number,
  deltaPx: number,
  sysFontScale = 1.0,
  zoomScale = 1.0,
  minPx = 8,
  maxPx = 96
): number {
  const safeOrig = Math.max(4, Math.min(120, Number.isFinite(origCssPx) ? origCssPx : 18));
  const safeSys = Math.max(0.75, Math.min(1.35, Number.isFinite(sysFontScale) ? sysFontScale : 1.0));
  const safeZoom = Math.max(0.5, Math.min(2.0, Number.isFinite(zoomScale) ? zoomScale : 1.0));
  const sysCorrection = Math.abs(safeSys - safeZoom) > 0.03 ? safeSys / safeZoom : 1.0;
  const safeDelta = Number.isFinite(deltaPx) ? deltaPx : 0;
  const shifted = Math.max(minPx, Math.min(maxPx, safeOrig * sysCorrection + safeDelta));
  return Math.round(shifted * 10) / 10;
}

export function computeFontScaleRatio(
  targetEffectiveFontPx: number,
  baselineBodyCssPx: number,
  sysFontScale = 1.0,
  zoomScale = 1.0
): number {
  const safeBase = Math.max(10, Math.min(36, Number.isFinite(baselineBodyCssPx) ? baselineBodyCssPx : 18));
  const baseEff = computeEffectiveFontSizePx(safeBase, 1.0, sysFontScale, zoomScale);
  const safeTarget = Number.isFinite(targetEffectiveFontPx) && targetEffectiveFontPx > 0 ? targetEffectiveFontPx : baseEff;
  return Math.max(0.5, Math.min(3.0, safeTarget / Math.max(1, baseEff)));
}

export function computeScaledFontSizePx(
  origCssPx: number,
  ratio: number,
  sysFontScale = 1.0,
  zoomScale = 1.0,
  minPx = 8,
  maxPx = 96
): number {
  const safeOrig = Math.max(4, Math.min(120, Number.isFinite(origCssPx) ? origCssPx : 18));
  const safeSys = Math.max(0.75, Math.min(1.35, Number.isFinite(sysFontScale) ? sysFontScale : 1.0));
  const safeZoom = Math.max(0.5, Math.min(2.0, Number.isFinite(zoomScale) ? zoomScale : 1.0));
  const sysCorrection = Math.abs(safeSys - safeZoom) > 0.03 ? safeSys / safeZoom : 1.0;
  const safeRatio = Number.isFinite(ratio) && ratio > 0 ? ratio : 1;
  return Math.round(Math.max(minPx, Math.min(maxPx, safeOrig * sysCorrection * safeRatio)) * 10) / 10;
}

export function shouldUnifyAsProseBlock(
  profile: ElementFontProfile,
  baselineBodyCssPx: number
): boolean {
  const tag = (profile.tagName || '').toLowerCase();
  if (!PROSE_BLOCK_TAGS.has(tag)) return false;
  if (tag === 'div' && !profile.isLeafBlock) return false;
  if (profile.hasExplicitInlineFontSize) return false;
  if (profile.semanticHints && PROTECTED_FONT_SEMANTIC_REGEX.test(profile.semanticHints)) {
    return false;
  }
  const safeBase = Math.max(10, Math.min(36, Number.isFinite(baselineBodyCssPx) ? baselineBodyCssPx : 18));
  // Preserve larger headings/display paragraphs regardless of tag
  if (profile.origCssPx >= safeBase + 1.25) return false;
  // Preserve short footnotes, labels, captions, or author notes styled smaller than prose
  if (profile.origCssPx <= safeBase - 1.25 && profile.textLength < 240) return false;
  return true;
}

export function buildUnifiedInitialProseFontCss(hasProse: boolean): string {
  if (!hasProse) return '';
  return `
      :root #bf-page-frame #bf-reader-content p,
      ${LEAF_PROSE_DIV_SELECTOR},
      :root #bf-page-frame #bf-reader-content li,
      :root #bf-page-frame #bf-reader-content dd,
      :root #bf-page-frame #bf-reader-content dt,
      :root #bf-page-frame #bf-reader-content td,
      :root #bf-page-frame #bf-reader-content blockquote {
        font-size: var(--bf-font-size);
      }
      :root #bf-page-frame #bf-reader-content small,
      :root #bf-page-frame #bf-reader-content sub,
      :root #bf-page-frame #bf-reader-content sup {
        line-height: 1 !important;
      }`;
}

export function buildOverrideParagraphSpacingCss(
  fontFamilyRule: string,
  italicInlineRule: string,
  fontUnderline: boolean
): string {
  return `
      :root #bf-page-frame #bf-reader-content :is(p, blockquote):not(.sys *):not(.card *):not(.box *):not(.chatlog *):not(.mono *) {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      ${LEAF_PROSE_DIV_SELECTOR} {
        margin-top: 0 !important;
        margin-bottom: var(--bf-para-gap) !important;
      }
      :root #bf-page-frame #bf-reader-content :is(span:not([data-bf-ann]):not([data-bf-bionic]):not([data-bf-firstword]):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog), em, strong, i, b, u, s, a, font):not(pre *):not(code *):not(.mono *):not(.bx-terminal *):not(.pl-mono *):not(.sys *):not(.card *):not(.box *):not(.chatlog *) {
        ${fontFamilyRule}
        line-height: inherit !important;
        letter-spacing: inherit !important;
        ${italicInlineRule}
        ${fontUnderline ? 'text-decoration: underline !important;' : ''}
      }`;
}

export function buildChapterEnterAnimationName(mode: string, forward: boolean): string {
  if (mode === 'VERTICAL_SCROLL') {
    return forward ? 'bfChapterEnterVerticalNext' : 'bfChapterEnterVerticalPrev';
  }
  return forward ? 'bfChapterEnterNext' : 'bfChapterEnterPrev';
}

export interface RuntimeParagraphEdit {
  id: string;
  elementPath?: string;
  occurrenceIndex?: number;
  originalText: string;
  editedText: string;
  enabled?: boolean;
}

/**
 * Collapses all whitespace runs into single spaces so EPUB XML pretty-printing
 * and HTML newlines match rendered paragraph text deterministically.
 */
export function normalizeParagraphMatchKey(text: string): string {
  return (text || '').replace(/\s+/g, ' ').trim();
}

/**
 * Normalizes line endings in edited paragraph drafts while preserving intentional line breaks.
 */
export function normalizeParagraphDraftText(text: string): string {
  return (text || '')
    .replace(/\r\n?/g, '\n')
    .replace(/[ \t]+\n/g, '\n')
    .trim();
}

/**
 * Shared D-1 matching spec for paragraph edits (mirrored by EpubTermExportEngine):
 * 1. Exact `(elementPath + originalText)` hit (when elementPath != 'root').
 * 2. Exact `(occurrenceIndex + originalText)` hit (when occurrenceIndex is provided).
 * 3. First unconsumed normalized `originalText` fallback.
 * Each edit is consumed at most once via `consumedIds`.
 */
export function findMatchingParagraphEdit(
  edits: RuntimeParagraphEdit[],
  elementPath: string,
  candidateOriginalText: string,
  consumedIds?: Set<string>,
  occurrenceIndex?: number
): RuntimeParagraphEdit | null {
  const key = normalizeParagraphMatchKey(candidateOriginalText);
  if (!key || !Array.isArray(edits) || edits.length === 0) return null;

  let occurrenceFallback: RuntimeParagraphEdit | null = null;
  let textFallback: RuntimeParagraphEdit | null = null;
  for (const edit of edits) {
    if (!edit || edit.enabled === false) continue;
    if (consumedIds && consumedIds.has(edit.id)) continue;
    if (normalizeParagraphMatchKey(edit.originalText) !== key) continue;
    if (
      edit.elementPath &&
      edit.elementPath !== 'root' &&
      elementPath &&
      edit.elementPath === elementPath
    ) {
      return edit;
    }
    if (
      !occurrenceFallback &&
      typeof occurrenceIndex === 'number' &&
      typeof edit.occurrenceIndex === 'number' &&
      edit.occurrenceIndex === occurrenceIndex
    ) {
      occurrenceFallback = edit;
    } else if (!textFallback && typeof edit.occurrenceIndex !== 'number') {
      textFallback = edit;
    }
  }
  return occurrenceFallback || textFallback;
}

const FOOTNOTE_MARKER_TEXT_REGEX = /^(?:[\[(](?:\d{1,4}|[a-zA-Z])[\])]|[*†‡§※\u2460-\u2473\u2776-\u277F\u278A-\u2793]+)$/;
const FOOTNOTE_DIGIT_TEXT_REGEX = /^(?:\d{1,4}|[a-zA-Z])$/;
const FOOTNOTE_BACKLINK_TEXT_REGEX = /^(?:[↩↵⮐↶↑⤴▲▴←☜🔙↩︎↩️\s]+|back|return|return\s+to\s+text)$/i;
const FOOTNOTE_BACKLINK_FRAG_REGEX = /(?:^|[_-])(?:fn[_-]?ref|ftn[_-]?ref|note[_-]?ref|back[_-]?ref|back[_-]?link)(?:\d|[_-]|$)|(?:fn|ftn|note)[_-]?ref|back[_-]?(?:ref|link)/i;
const FOOTNOTE_FRAG_ID_REGEX = /(?:^|[_-])(?:fn|ftn|note|footnote|endnote)\d*|fn\d+|note\d+|footnote|endnote/i;

export function isLikelyFootnoteBacklink(
  epubTypeOrRole: string,
  linkText: string,
  fragId: string,
  insideNoteContainer: boolean,
  targetOutsideNote: boolean
): boolean {
  const meta = (epubTypeOrRole || '').toLowerCase();
  if (meta.includes('backlink')) return true;
  const trimmed = (linkText || '').trim();
  if (trimmed.length > 0 && FOOTNOTE_BACKLINK_TEXT_REGEX.test(trimmed)) return true;
  if (fragId && FOOTNOTE_BACKLINK_FRAG_REGEX.test(fragId)) return true;
  return Boolean(insideNoteContainer && targetOutsideNote);
}

export function isLikelyFootnoteReference(
  epubTypeOrRole: string,
  linkText: string,
  fragId: string,
  insideSup = false
): boolean {
  const meta = (epubTypeOrRole || '').toLowerCase();
  if (meta.includes('backlink')) return false;
  const trimmed = (linkText || '').trim();
  if (trimmed.length > 0 && FOOTNOTE_BACKLINK_TEXT_REGEX.test(trimmed)) return false;
  if (fragId && FOOTNOTE_BACKLINK_FRAG_REGEX.test(fragId)) return false;
  if (meta.includes('noteref') || meta.includes('footnote')) return true;
  if (trimmed.length > 0 && trimmed.length <= 6 && FOOTNOTE_MARKER_TEXT_REGEX.test(trimmed)) {
    return true;
  }
  const hasFnFrag = FOOTNOTE_FRAG_ID_REGEX.test(fragId || '');
  if (hasFnFrag) return true;
  return insideSup && trimmed.length > 0 && trimmed.length <= 4 && FOOTNOTE_DIGIT_TEXT_REGEX.test(trimmed);
}

export function isSemanticNoteref(epubTypeOrRole: string): boolean {
  const meta = (epubTypeOrRole || '').toLowerCase();
  if (!meta || meta.includes('backlink')) return false;
  return /(?:^|\s)(?:noteref|doc-noteref)(?:\s|$)/.test(meta);
}

const INLINE_NOTE_WRAPPER_TAGS = new Set([
  'sup',
  'sub',
  'span',
  'em',
  'strong',
  'i',
  'b',
  'small',
  'a',
  'abbr',
  'cite',
  'code',
  'mark',
]);

export function isInlineFootnoteWrapperTag(tagName: string): boolean {
  return INLINE_NOTE_WRAPPER_TAGS.has((tagName || '').toLowerCase());
}

/**
 * Skips inline formatting wrappers (e.g. `<sup class="footnote-ref">`, `<span class="footnote">`)
 * when looking for an enclosing block note container so footnote reference popups are not blocked.
 */
export function findNonInlineAncestor<T extends { tagName: string; parentElement: T | null }>(
  start: T | null
): T | null {
  let cur: T | null = start;
  while (cur && isInlineFootnoteWrapperTag(cur.tagName)) {
    cur = cur.parentElement;
  }
  return cur;
}

export function extractSameChapterFragment(rawHref: string, currentPathname = ''): string | null {
  const href = (rawHref || '').trim();
  if (!href) return null;
  const hashIdx = href.indexOf('#');
  if (hashIdx < 0) return null;
  const frag = href.slice(hashIdx + 1).trim();
  if (!frag) return null;
  const pathPart = href.slice(0, hashIdx).trim();
  if (!pathPart) return frag;
  if (/^[a-z][a-z0-9+.-]*:/i.test(pathPart)) return null;
  const decodeSafe = (s: string) => {
    try {
      return decodeURIComponent(s);
    } catch {
      return s;
    }
  };
  const normPath = decodeSafe(pathPart).replace(/\\/g, '/').replace(/^\.\//, '');
  const normCur = decodeSafe(currentPathname).replace(/\\/g, '/');
  if (!normCur) return null;
  if (normCur.toLowerCase().endsWith('/' + normPath.toLowerCase()) || normCur.toLowerCase() === normPath.toLowerCase()) {
    return frag;
  }
  if (!normPath.includes('/')) {
    const curFile = normCur.split('/').pop() || '';
    if (curFile && curFile.toLowerCase() === normPath.toLowerCase()) {
      return frag;
    }
  }
  return null;
}

const LEAKED_SHRINK_TAGS = new Set(['small', 'sup', 'sub', 'font']);

export function shouldUnwrapLeakedFormattingRun(
  tagName: string,
  runBlockCount: number,
  maxWrapperTextLen: number,
  insideProtectedNote: boolean
): boolean {
  const tag = (tagName || '').toLowerCase();
  if (!LEAKED_SHRINK_TAGS.has(tag)) return false;
  if (insideProtectedNote) return false;
  if (tag === 'sup' || tag === 'sub') {
    return maxWrapperTextLen >= 60 || (runBlockCount >= 2 && maxWrapperTextLen >= 25);
  }
  return runBlockCount >= 4 && maxWrapperTextLen >= 100;
}

const BIONIC_TOKEN_REGEX = /^([("'“‘«„\[—–]*)((?:\p{L}\p{M}*){2,})(.*)$/u;
const BIONIC_CLUSTER_REGEX = /\p{L}\p{M}*/gu;
const FIRST_WORD_REGEX = /[\p{L}\p{N}]/u;

export interface BionicTokenParts {
  lead: string;
  bold: string;
  rest: string;
}

export function isFirstWordToken(tok: string): boolean {
  return Boolean(tok) && FIRST_WORD_REGEX.test(tok);
}

/**
 * Splits a token into leading punctuation, Unicode-safe bold prefix, and trailing remainder
 * without breaking combining marks across Latin-Extended, Cyrillic, Greek, Arabic, or Indic text.
 */
export function splitBionicToken(tok: string): BionicTokenParts | null {
  if (!tok) return null;
  const match = tok.match(BIONIC_TOKEN_REGEX);
  if (!match) return null;
  const lead = match[1];
  const word = match[2];
  const tail = match[3];
  const clusters = word.match(BIONIC_CLUSTER_REGEX);
  if (!clusters || clusters.length < 2) return null;
  const splitAt = clusters.length <= 3 ? 1 : Math.ceil(clusters.length * 0.48);
  return {
    lead,
    bold: clusters.slice(0, splitAt).join(''),
    rest: clusters.slice(splitAt).join('') + tail,
  };
}

