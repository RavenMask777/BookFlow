import test from 'node:test';
import assert from 'node:assert/strict';
import {
  extractElementHtmlById,
  findChapterIndexByHref,
  looksLikeFootnoteReference,
  resolveEpubInternalLink,
} from './footnoteEngine';
import { ChapterData } from '../types/bookflow';

function makeChapter(index: number, href: string, htmlContent: string): ChapterData {
  return {
    id: `ch_${index}`,
    bookId: 'book_test',
    index,
    title: `Chapter ${index + 1}`,
    href,
    htmlContent,
    plainText: htmlContent.replace(/<[^>]+>/g, ' ').trim(),
    wordCount: 50,
  };
}

test('findChapterIndexByHref resolves exact paths and fallback filenames', () => {
  const chapters = [
    makeChapter(0, 'OEBPS/cover.xhtml', '<p>Cover</p>'),
    makeChapter(1, 'OEBPS/Text/chapter01.xhtml', '<p>One</p>'),
    makeChapter(2, 'OEBPS/Text/notes.xhtml', '<p>Notes</p>'),
  ];
  assert.equal(findChapterIndexByHref(chapters, 'OEBPS/Text/chapter01.xhtml#top', 0), 1);
  assert.equal(findChapterIndexByHref(chapters, 'chapter01.xhtml', 0), 1);
  assert.equal(findChapterIndexByHref(chapters, '', 2), 2);
});

test('extractElementHtmlById extracts aside, nested div, and anchor bookmark blocks cleanly', () => {
  const html = `
    <p>Prose with ref <a id="ref1" href="#fn1">[1]</a>.</p>
    <aside id="fn1" epub:type="footnote"><p>Translated note <strong>here</strong>. <a href="#ref1">↩</a></p></aside>
    <p><a id="fn2"></a>Second inline note explanation.</p>
    <p><a id="fn3">[3]</a> Third marker followed by sibling text.</p>
    <p><a id="fn4">Full inline explanation inside anchor</a></p>
  `;
  const fn1 = extractElementHtmlById(html, 'fn1');
  assert.ok(fn1 && fn1.includes('Translated note <strong>here</strong>'));
  const fn2 = extractElementHtmlById(html, 'fn2');
  assert.ok(fn2 && fn2.includes('Second inline note explanation.'));
  const fn3 = extractElementHtmlById(html, 'fn3');
  assert.ok(fn3 && fn3.includes('Third marker followed by sibling text.'));
  assert.equal(fn3?.includes('</a>'), false);
  const fn4 = extractElementHtmlById(html, 'fn4');
  assert.equal(fn4, 'Full inline explanation inside anchor');
});

test('resolveEpubInternalLink separates TOC chapter links from Footnote Note popups', () => {
  const chapters = [
    makeChapter(0, 'OEBPS/cover.xhtml', '<img data-bf-cover="true" src="c.png"/>'),
    makeChapter(
      1,
      'OEBPS/toc.xhtml',
      '<nav><a data-epub-href="OEBPS/ch1.xhtml#start" href="#">Chapter 1: Into the Woods</a></nav>'
    ),
    makeChapter(
      2,
      'OEBPS/ch1.xhtml',
      '<h1 id="start">Chapter 1</h1><p>Rule one<a epub:type="noteref" data-epub-href="OEBPS/ch1.xhtml#fn1" href="#">[1]</a> applies.</p><aside id="fn1" epub:type="footnote"><p>Original translator commentary on rule one. <a href="#top">↩</a></p></aside>'
    ),
  ];

  // Clicking TOC link resolves to chapter navigation, not footnote popup
  const tocRes = resolveEpubInternalLink({
    rawHref: '#',
    epubHref: 'OEBPS/ch1.xhtml#start',
    linkText: 'Chapter 1: Into the Woods',
    chapters,
    currentChapterIndex: 1,
  });
  assert.equal(tocRes.kind, 'chapter');
  if (tocRes.kind === 'chapter') {
    assert.equal(tocRes.chapterIndex, 2);
    assert.equal(tocRes.fragmentId, 'start');
  }

  // Clicking [1] noteref resolves to cleaned footnote Note popup
  const noteRes = resolveEpubInternalLink({
    rawHref: '#',
    epubHref: 'OEBPS/ch1.xhtml#fn1',
    linkText: '[1]',
    epubType: 'noteref',
    chapters,
    currentChapterIndex: 2,
  });
  assert.equal(noteRes.kind, 'footnote');
  if (noteRes.kind === 'footnote') {
    assert.equal(noteRes.footnote.label, '1');
    assert.equal(noteRes.footnote.targetChapterIndex, 2);
    assert.equal(noteRes.footnote.fragmentId, 'fn1');
    assert.equal(noteRes.footnote.plainText.includes('Original translator commentary'), true);
    assert.equal(noteRes.footnote.plainText.includes('↩'), false);
  }
});

test('looksLikeFootnoteReference rejects ordinary long prose anchor headings', () => {
  assert.equal(
    looksLikeFootnoteReference({
      linkText: 'Part Two — The Banquet Hall',
      href: 'OEBPS/ch2.xhtml',
      fragmentId: null,
    }),
    false
  );
});
