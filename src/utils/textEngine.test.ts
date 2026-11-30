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

test('applyFocusAndTypesettingToHtml trims blank lines, handles quoted sentence starts, and applies bionic bolding cleanly', () => {
  const raw = `<p>   </p><p>“Midnight” lantern flickered. Next sentence starts here.</p>`;
  const out = applyFocusAndTypesettingToHtml(raw, {
    bionicReading: true,
    highlightFirstWord: true,
    trimBlankLines: true,
  });
  assert.equal(out.includes('<p>   </p>'), false);
  assert.equal(out.includes('“<span class="bf-first-word"><strong class="bf-bionic-head">Midn</strong>ight</span>”'), true);
  assert.equal(out.includes('<span class="bf-first-word"><strong class="bf-bionic-head">Ne</strong>xt</span>'), true);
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
