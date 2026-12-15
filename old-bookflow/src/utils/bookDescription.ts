const NAMED_DESCRIPTION_ENTITIES: Record<string, string> = {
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
  eacute: 'é',
  egrave: 'è',
  ecirc: 'ê',
  aacute: 'á',
  agrave: 'à',
  acirc: 'â',
  ouml: 'ö',
  uuml: 'ü',
  ntilde: 'ñ',
  ccedil: 'ç',
  szlig: 'ß',
};

export const EMPTY_BOOK_DESCRIPTION = 'No description available';

export function decodeDescriptionEntitiesOnce(input: string): string {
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
    return NAMED_DESCRIPTION_ENTITIES[lower] ?? full;
  });
}

const ESCAPED_HTML_TAG_PATTERN =
  /&lt;\s*(?:!--|\/?\s*(?:p|div|span|br|hr|h[1-6]|ul|ol|li|blockquote|strong|em|b|i|u|s|a|section|article|header|footer|aside|main|nav|table|thead|tbody|tr|td|th|dl|dt|dd|figure|figcaption|pre|code|small|sub|sup|mark|cite|q|abbr|time|script|style|noscript|template)\b(?:\s[^&<>]*?|\/)?)\s*&gt;/i;

const LITERAL_HTML_TAG_PATTERN =
  /<(?:!--[\s\S]*?(?:-->|$)|\/?(?:p|div|span|br|hr|h[1-6]|ul|ol|li|blockquote|strong|em|b|i|u|s|a|section|article|header|footer|aside|main|nav|table|thead|tbody|tr|td|th|dl|dt|dd|figure|figcaption|pre|code|small|sub|sup|mark|cite|q|abbr|time|script|style|noscript|template|font|center|big|ins|del)\b(?:\s+[^<>]*?|\/)?>)/i;

const BLOCK_BOUNDARY_TAGS = new Set([
  'p',
  'div',
  'section',
  'article',
  'aside',
  'main',
  'header',
  'footer',
  'blockquote',
  'h1',
  'h2',
  'h3',
  'h4',
  'h5',
  'h6',
  'ul',
  'ol',
  'dl',
  'table',
  'pre',
  'figure',
  'figcaption',
  'hr',
]);

const LINE_BOUNDARY_TAGS = new Set(['br', 'tr', 'dt', 'dd']);

/**
 * Safely converts raw OPF `<dc:description>` values (plain text, HTML, or XML-escaped HTML)
 * into clean multi-paragraph plain text without mutating EPUB source files or injecting raw HTML.
 */
export function formatBookDescription(raw?: string | null): string {
  if (!raw || typeof raw !== 'string') return '';

  let working = raw.replace(/\r\n?/g, '\n').trim();
  if (!working) return '';

  // Unwrap XML CDATA blocks cleanly without stripping valid text around them
  working = working.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/gi, '$1');

  const hadEscapedHtml = ESCAPED_HTML_TAG_PATTERN.test(working);
  if (hadEscapedHtml) {
    working = decodeDescriptionEntitiesOnce(working);
  }

  const hasLiteralHtml = LITERAL_HTML_TAG_PATTERN.test(working);

  if (hasLiteralHtml) {
    // Remove invisible / executable markup blocks completely
    working = working
      .replace(/<!--[\s\S]*?-->/g, '')
      .replace(/<(script|style|noscript|template)\b[^>]*>[\s\S]*?<\/\1>/gi, '')
      .replace(/<(script|style|noscript|template)\b[^>]*\/?>/gi, '');

    // Convert known HTML tags into semantic breaks while leaving math comparisons (e.g. "5 < 10") untouched
    working = working.replace(
      /<(\/?)([a-zA-Z][a-zA-Z0-9:-]*)(?:\s+[^<>]*?)?\/?>/g,
      (full, slash: string, rawTagName: string) => {
        const tag = rawTagName.toLowerCase();
        const isClosing = slash === '/';

        if (tag === 'li') {
          return isClosing ? '\n' : '\n• ';
        }
        if (LINE_BOUNDARY_TAGS.has(tag)) {
          return '\n';
        }
        if (BLOCK_BOUNDARY_TAGS.has(tag)) {
          return '\n\n';
        }
        // Only strip known inline/formatting/structural HTML tags
        if (
          /^(span|strong|em|b|i|u|s|a|small|sub|sup|mark|cite|q|abbr|time|code|font|center|big|ins|del|thead|tbody|tfoot|td|th|nav|img|svg|body|html|head|meta|link)$/i.test(
            tag
          )
        ) {
          return tag === 'td' || tag === 'th' ? ' ' : '';
        }
        return full;
      }
    );

    // Strip any dangling unclosed HTML tag fragments at end of truncated descriptions
    working = working.replace(/<\/?[a-zA-Z][a-zA-Z0-9:-]*\b[^>]*$/g, '');
  }

  // Decode remaining typographic/character entities (handles single-encoded HTML and XML-escaped HTML cleanly)
  working = decodeDescriptionEntitiesOnce(working);

  // Normalize whitespace & paragraph boundaries
  const normalizedLines = working
    .replace(/\u00a0/g, ' ')
    .split('\n')
    .map((line) => line.replace(/[ \t\f\v]+/g, ' ').trim());

  const collapsed = normalizedLines
    .join('\n')
    .replace(/\n{3,}/g, '\n\n')
    .trim();

  return collapsed;
}

export function splitDescriptionParagraphs(raw?: string | null): string[] {
  const formatted = formatBookDescription(raw);
  if (!formatted) return [];
  return formatted
    .split(/\n{2,}/)
    .map((block) => block.trim())
    .filter(Boolean);
}
