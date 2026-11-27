import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyFocusAndTypesettingToHtml,
  applyGlossaryToHtml,
  buildExternalLookupUrls,
  calculateChapterAndOverallProgress,
  injectAnnotationsIntoHtml,
} from './textEngine';
import { AnnotationItem, GlossaryRule } from '../types/bookflow';

test('applyGlossaryToHtml replaces prose terms without mutating HTML tags or attributes', () => {
  const html = `<p class="Xu Qin" data-id="Xu">Xu Qin looked at <img src="Xu_Qin.jpg" alt="Xu Qin"/> and called Xu Qin.</p>`;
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
      findText: 'called',
      replaceText: 'summoned',
      matchCase: false,
      wholeWord: true,
      enabled: false,
      createdAt: 2,
    },
  ];

  const output = applyGlossaryToHtml(html, rules);
  assert.equal(output.includes('<p class="Xu Qin" data-id="Xu">'), true);
  assert.equal(output.includes('<img src="Xu_Qin.jpg" alt="Xu Qin"/>'), true);
  assert.equal(output.includes('Evelyn Cho looked at'), true);
  assert.equal(output.includes('and called Evelyn Cho.'), true);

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

test('injectAnnotationsIntoHtml highlights all occurrences when highlightAllTerm is true', () => {
  const html = `<p>Xu Qin opened the door. Later, Xu Qin smiled.</p>`;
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
  ];
  const out = injectAnnotationsIntoHtml(html, annotations, 2);
  const matches = out.match(/data-anno-id="a1"/g) || [];
  assert.equal(matches.length, 2);
  assert.equal(out.includes('title="Female Lead"'), true);
  assert.equal(out.includes('javascript:'), false);
  assert.equal(out.includes('#38BDF8'), true);
});

test('applyFocusAndTypesettingToHtml trims blank lines and applies bionic bolding cleanly', () => {
  const raw = `<p>   </p><p>Midnight lantern</p>`;
  const out = applyFocusAndTypesettingToHtml(raw, {
    bionicReading: true,
    highlightFirstWord: false,
    trimBlankLines: true,
  });
  assert.equal(out.includes('<p>   </p>'), false);
  assert.equal(out.includes('<strong class="bf-bionic-head">Midn</strong>ight'), true);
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
