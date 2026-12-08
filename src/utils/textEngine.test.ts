import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyFocusAndTypesettingToHtml,
  applyGlossaryToHtml,
  buildExternalLookupUrls,
  calculateChapterAndOverallProgress,
  injectAnnotationsIntoHtml,
  searchChapters,
} from './textEngine';
import { AnnotationItem, ChapterData, GlossaryRule } from '../types/bookflow';

test('applyGlossaryToHtml replaces prose terms without mutating HTML tags, attributes, or entities', () => {
  const html = `<p class="Xu Qin" data-id="Xu">Xu Qin &amp; amp looked at <img src="Xu_Qin.jpg" alt="Xu Qin"/> and called Xu Qin&nbsp;now.</p>`;
  const rules: GlossaryRule[] = [
    {
      id: 'r1',
      bookId: 'b1',
      findText: 'Xu Qin',
      replaceText: 'Evelyn Cho',
      matchCase: true,
      wholeWord: true,
      enabled: true,
      createdAt: 1,
    },
    {
      id: 'r2',
      bookId: 'b1',
      findText: 'amp',
      replaceText: 'AMPED',
      matchCase: true,
      wholeWord: true,
      enabled: true,
      createdAt: 2,
    },
    {
      id: 'r3',
      bookId: 'b1',
      findText: 'called',
      replaceText: 'summoned',
      matchCase: false,
      wholeWord: true,
      enabled: false,
      createdAt: 3,
    },
  ];

  const output = applyGlossaryToHtml(html, rules);
  assert.equal(output.includes('<p class="Xu Qin" data-id="Xu">'), true);
  assert.equal(output.includes('<img src="Xu_Qin.jpg" alt="Xu Qin"/>'), true);
  assert.equal(output.includes('&amp; AMPED looked at'), true);
  assert.equal(output.includes('Evelyn Cho&nbsp;now.'), true);
  assert.equal(output.includes('and called Evelyn Cho'), true);

  const xssOut = applyGlossaryToHtml('<p>Hero arrived.</p>', [
    {
      id: 'r_xss',
      bookId: 'b1',
      findText: 'Hero',
      replaceText: '<img src=x onerror=alert(1)> $&',
      matchCase: true,
      wholeWord: true,
      enabled: true,
      createdAt: 3,
    },
  ]);
  assert.equal(xssOut.includes('<img'), false);
  assert.equal(xssOut.includes('&lt;img src=x onerror=alert(1)&gt; $&amp;'), true);
});

test('injectAnnotationsIntoHtml avoids nesting shorter annotations inside longer ones', () => {
  const html = `<p>Xu Qin opened the door. Later, Xu smiled and Xu Qin waved.</p>`;
  const annotations: AnnotationItem[] = [
    {
      id: 'a1',
      bookId: 'b1',
      chapterIndex: 0,
      quote: 'Xu Qin',
      noteText: 'Female Lead',
      style: 'fill',
      color: 'red; background:url(javascript:alert(1))',
      highlightAllTerm: true,
      createdAt: 1,
      updatedAt: 1,
    },
    {
      id: 'a2',
      bookId: 'b1',
      chapterIndex: 0,
      quote: 'Xu',
      noteText: 'Short surname',
      style: 'underline',
      color: '#10B981',
      highlightAllTerm: true,
      createdAt: 2,
      updatedAt: 2,
    },
  ];
  const out = injectAnnotationsIntoHtml(html, annotations, 2);
  const a1Matches = out.match(/data-anno-id="a1"/g) || [];
  const a2Matches = out.match(/data-anno-id="a2"/g) || [];
  assert.equal(a1Matches.length, 2);
  assert.equal(a2Matches.length, 1);
  assert.equal(out.includes('title="Female Lead"'), true);
  assert.equal(out.includes('javascript:'), false);
  assert.equal(out.includes('#38BDF8'), true);
});

test('injectAnnotationsIntoHtml handles cross-tag markup, HTML entities, multiline source, and occurrenceIndex', () => {
  const html = `<p>Don&rsquo;t <em>forget</em> &mdash; she said.</p>
<p>Repeat phrase here. Later, repeat phrase here again.</p>
<p>Multiline\n   source   phrase</p>`;
  const annotations: AnnotationItem[] = [
    {
      id: 'ent',
      bookId: 'b1',
      chapterIndex: 0,
      quote: 'Don’t forget — she',
      noteText: '',
      style: 'wavy',
      color: '#F59E0B',
      highlightAllTerm: false,
      createdAt: 1,
      updatedAt: 1,
    },
    {
      id: 'dup2',
      bookId: 'b1',
      chapterIndex: 0,
      quote: 'repeat phrase here',
      noteText: '',
      style: 'strike',
      color: '#38BDF8',
      highlightAllTerm: false,
      occurrenceIndex: 1,
      createdAt: 2,
      updatedAt: 2,
    },
    {
      id: 'ml',
      bookId: 'b1',
      chapterIndex: 0,
      quote: 'Multiline source phrase',
      noteText: '',
      style: 'underline',
      color: '#A5C48D',
      highlightAllTerm: false,
      createdAt: 3,
      updatedAt: 3,
    },
  ];

  const out = injectAnnotationsIntoHtml(html, annotations, 0);
  // Cross-tag + entity highlight wraps each text run without breaking <em>
  assert.equal(out.includes('<em><span class="bf-anno-span" data-anno-id="ent"'), true);
  assert.equal(out.includes('text-decoration-style: wavy;'), true);
  assert.equal(out.includes('Don&rsquo;t '), true);
  // occurrenceIndex: 1 highlights the SECOND "repeat phrase here", leaving the first unhighlighted
  const firstParaIdx = out.indexOf('Repeat phrase here.');
  const secondHighlightIdx = out.indexOf('data-anno-id="dup2"');
  assert.ok(firstParaIdx !== -1 && secondHighlightIdx > firstParaIdx);
  assert.equal((out.match(/data-anno-id="dup2"/g) || []).length, 1);
  assert.equal(out.includes('text-decoration-line: line-through;'), true);
  // Multiline whitespace match
  assert.equal(out.includes('data-anno-id="ml"'), true);
  assert.equal(out.includes('border-bottom: 2px solid #A5C48D;'), true);
});

test('applyFocusAndTypesettingToHtml trims blank lines, handles quoted sentence starts, and applies bionic bolding cleanly', () => {
  const raw = `<p>   </p><p>“Midnight” lantern flickered. Next sentence starts here.</p><p>Mid <span class="bf-anno-span">sentence</span> word.</p>`;
  const out = applyFocusAndTypesettingToHtml(raw, {
    bionicReading: true,
    highlightFirstWord: true,
    trimBlankLines: true,
  });
  assert.equal(out.includes('<p>   </p>'), false);
  assert.equal(out.includes('“<span class="bf-first-word"><strong class="bf-bionic-head">Midn</strong>ight</span>”'), true);
  assert.equal(out.includes('<span class="bf-first-word"><strong class="bf-bionic-head">Ne</strong>xt</span>'), true);
  assert.equal(out.includes('<span class="bf-anno-span"><span class="bf-first-word">'), false);
});

test('calculateChapterAndOverallProgress computes chapter pages, total pages, and percentage accurately', () => {
  const progress = calculateChapterAndOverallProgress(1, 4, 0.5, [1000, 1000, 1000, 1000]);
  assert.equal(progress.totalChapterPages, 5);
  assert.equal(progress.chapterPage, 3);
  assert.equal(progress.overallPercent, 37.5);
  assert.equal(progress.estimatedTotalBookPages, 19);
});

test('buildExternalLookupUrls encodes selected terms for search, translate, and AI apps', () => {
  const urls = buildExternalLookupUrls('veblen effect');
  assert.equal(urls.googleDefine.includes('define%20veblen%20effect'), true);
  assert.equal(urls.googleTranslate.includes('veblen%20effect'), true);
  assert.equal(urls.gemini.includes('veblen%20effect'), true);
  assert.equal(urls.chatgpt.includes('veblen%20effect'), true);
});

test('searchChapters counts multi-matches and respects glossary replacements', () => {
  const chapters: ChapterData[] = [
    {
      id: 'c0',
      bookId: 'b1',
      index: 0,
      title: 'Intro',
      href: 'c0.xhtml',
      htmlContent: '<p>Xu Qin stood still.</p>',
      plainText: 'Xu Qin stood still. Later Xu Qin ran.',
      wordCount: 9,
    },
    {
      id: 'c1',
      bookId: 'b1',
      index: 1,
      title: 'Two',
      href: 'c1.xhtml',
      htmlContent: '<p>Nothing here.</p>',
      plainText: 'Nothing here.',
      wordCount: 2,
    },
  ];
  const rules: GlossaryRule[] = [
    {
      id: 'g1',
      bookId: 'b1',
      findText: 'Xu Qin',
      replaceText: 'Evelyn Cho',
      matchCase: true,
      wholeWord: true,
      enabled: true,
      createdAt: 1,
    },
  ];

  const hits = searchChapters(chapters, 'Evelyn Cho', rules);
  assert.equal(hits.length, 1);
  assert.equal(hits[0].chapterIndex, 0);
  assert.equal(hits[0].matchCount, 2);
  assert.equal(hits[0].snippet.includes('Evelyn Cho'), true);
  assert.deepEqual(searchChapters(chapters, 'x', rules), []);
});

test('injectAnnotationsIntoHtml scales across >10KB prose (typed-array growth) and preserves exact offsets', () => {
  const filler = '<p>Quiet rain tapped against the observatory glass while distant bells rang. </p>'.repeat(160);
  const html = `${filler}<p>Special <em>cross-tag</em> lantern &mdash; signal here.</p>${filler}`;
  const out = injectAnnotationsIntoHtml(
    html,
    [
      {
        id: 'large_hit',
        bookId: 'b1',
        chapterIndex: 0,
        quote: 'Special cross-tag lantern — signal',
        noteText: 'Anchor',
        style: 'fill',
        color: '#38BDF8',
        highlightAllTerm: false,
        createdAt: 1,
        updatedAt: 1,
      },
      {
        id: 'repeat_glass',
        bookId: 'b1',
        chapterIndex: 0,
        quote: 'observatory glass',
        noteText: '',
        style: 'underline',
        color: '#10B981',
        highlightAllTerm: true,
        createdAt: 2,
        updatedAt: 2,
      },
    ],
    0
  );
  assert.equal((out.match(/data-anno-id="repeat_glass"/g) || []).length, 320);
  assert.equal(out.includes('<em><span class="bf-anno-span" data-anno-id="large_hit"'), true);
});

test('sanitizeRuntimeEmbeddedCss LRU cache preserves exact outputs across dark/light/override mode switches', async () => {
  const { sanitizeRuntimeEmbeddedCss } = await import('./epubCss');
  const css = `.bookflow-reader-prose.bf-epub-css p.lead { color: #111111; font-style: italic; }
.bookflow-reader-prose.bf-epub-css p.white { color: #ffffff; }`;

  const dark1 = sanitizeRuntimeEmbeddedCss(css, { isDarkTheme: true, overrideBookColor: false });
  const light1 = sanitizeRuntimeEmbeddedCss(css, { isDarkTheme: false, overrideBookColor: false });
  const override1 = sanitizeRuntimeEmbeddedCss(css, { isDarkTheme: true, overrideBookColor: true });
  const dark2 = sanitizeRuntimeEmbeddedCss(css, { isDarkTheme: true, overrideBookColor: false });

  assert.equal(dark1, dark2);
  assert.equal(dark1.includes('#111111'), false);
  assert.equal(light1.includes('#ffffff'), false);
  assert.equal(override1.includes('#111111'), true);
});

test('compileGlossaryRules pre-compiles active rules once for searchChapters and HTML escaping', async () => {
  const { compileGlossaryRules } = await import('./textEngine');
  const rules: GlossaryRule[] = [
    {
      id: 'g1',
      bookId: 'b1',
      findText: 'Lord Alpha',
      replaceText: 'Master <Beta>',
      matchCase: false,
      wholeWord: true,
      enabled: true,
      createdAt: 1,
    },
    {
      id: 'g2',
      bookId: 'b1',
      findText: 'Silver Keep',
      replaceText: 'Iron Citadel',
      matchCase: true,
      wholeWord: false,
      enabled: true,
      createdAt: 2,
    },
    {
      id: 'g_disabled',
      bookId: 'b1',
      findText: 'Untouched',
      replaceText: 'Modified',
      matchCase: false,
      wholeWord: true,
      enabled: false,
      createdAt: 3,
    },
  ];

  const htmlCompiled = compileGlossaryRules(rules, true);
  assert.equal(htmlCompiled.length, 2);
  assert.equal(htmlCompiled[0].replaceText, 'Master &lt;Beta&gt;');

  const chapters: ChapterData[] = [
    {
      id: 'c0',
      bookId: 'b1',
      index: 0,
      title: 'Chapter 1',
      href: 'c0.xhtml',
      htmlContent: '<p>lord alpha marched toward Silver Keep.</p>',
      plainText: 'lord alpha marched toward Silver Keep. Untouched relic.',
      wordCount: 8,
    },
    {
      id: 'c1',
      bookId: 'b1',
      index: 1,
      title: 'Chapter 2',
      href: 'c1.xhtml',
      htmlContent: '<p>Inside Silver Keep, Lord Alpha spoke.</p>',
      plainText: 'Inside Silver Keep, Lord Alpha spoke.',
      wordCount: 6,
    },
  ];

  const citadelHits = searchChapters(chapters, 'Iron Citadel', rules);
  assert.equal(citadelHits.length, 2);
  assert.equal(citadelHits[0].matchCount, 1);
  assert.equal(citadelHits[1].matchCount, 1);

  const betaHits = searchChapters(chapters, 'Master <Beta>', rules);
  assert.equal(betaHits.length, 2);

  // Disabled rule should not transform text
  assert.equal(searchChapters(chapters, 'Modified', rules).length, 0);

  // HTML escaping equivalence
  const renderedHtml = applyGlossaryToHtml('<p>Lord Alpha entered Silver Keep.</p>', rules);
  assert.equal(renderedHtml, '<p>Master &lt;Beta&gt; entered Iron Citadel.</p>');
});


test('compileGlossaryRules pre-compiles active rules once for searchChapters and HTML escaping', async () => {
  const { compileGlossaryRules } = await import('./textEngine');
  const rules: GlossaryRule[] = [
    {
      id: 'g1',
      bookId: 'b1',
      findText: 'Lord Alpha',
      replaceText: 'Master <Beta>',
      matchCase: false,
      wholeWord: true,
      enabled: true,
      createdAt: 1,
    },
    {
      id: 'g2',
      bookId: 'b1',
      findText: 'Silver Keep',
      replaceText: 'Iron Citadel',
      matchCase: true,
      wholeWord: false,
      enabled: true,
      createdAt: 2,
    },
    {
      id: 'g_disabled',
      bookId: 'b1',
      findText: 'Untouched',
      replaceText: 'Modified',
      matchCase: false,
      wholeWord: true,
      enabled: false,
      createdAt: 3,
    },
  ];

  const htmlCompiled = compileGlossaryRules(rules, true);
  assert.equal(htmlCompiled.length, 2);
  assert.equal(htmlCompiled[0].replaceText, 'Master &lt;Beta&gt;');

  const chapters: ChapterData[] = [
    {
      id: 'c0',
      bookId: 'b1',
      index: 0,
      title: 'Chapter 1',
      href: 'c0.xhtml',
      htmlContent: '<p>lord alpha marched toward Silver Keep.</p>',
      plainText: 'lord alpha marched toward Silver Keep. Untouched relic.',
      wordCount: 8,
    },
    {
      id: 'c1',
      bookId: 'b1',
      index: 1,
      title: 'Chapter 2',
      href: 'c1.xhtml',
      htmlContent: '<p>Inside Silver Keep, Lord Alpha spoke.</p>',
      plainText: 'Inside Silver Keep, Lord Alpha spoke.',
      wordCount: 6,
    },
  ];

  const citadelHits = searchChapters(chapters, 'Iron Citadel', rules);
  assert.equal(citadelHits.length, 2);
  assert.equal(citadelHits[0].matchCount, 1);
  assert.equal(citadelHits[1].matchCount, 1);

  const betaHits = searchChapters(chapters, 'Master <Beta>', rules);
  assert.equal(betaHits.length, 2);

  // Disabled rule should not transform text
  assert.equal(searchChapters(chapters, 'Modified', rules).length, 0);

  // HTML escaping equivalence
  const renderedHtml = applyGlossaryToHtml('<p>Lord Alpha entered Silver Keep.</p>', rules);
  assert.equal(renderedHtml, '<p>Master &lt;Beta&gt; entered Iron Citadel.</p>');
});

