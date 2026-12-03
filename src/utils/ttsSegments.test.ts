import test from 'node:test';
import assert from 'node:assert/strict';
import {
  TTS_MAX_UTTERANCE_CHARS,
  buildChapterSegments,
  chapterFraction,
  chunkForSpeech,
  extractReadableBlocks,
  findSentenceIndex,
  normalizeProseText,
  splitIntoSentences,
} from './ttsSegments';

test('extractReadableBlocks keeps document order across headings, paragraphs and lists', () => {
  const html = `<div><h1>Chapter One</h1><p>First para.</p><ul><li>Item A</li><li>Item B</li></ul></div>`;
  const blocks = extractReadableBlocks(html);
  assert.deepEqual(
    blocks.map((b) => [b.tag, b.text]),
    [
      ['h1', 'Chapter One'],
      ['p', 'First para.'],
      ['li', 'Item A'],
      ['li', 'Item B'],
    ]
  );
  assert.deepEqual(
    blocks.map((b) => b.index),
    [0, 1, 2, 3]
  );
});

test('extractReadableBlocks drops scripts, styles, nav and svg content', () => {
  const html = `
    <style>.x{color:red}</style>
    <script>var secret = "never spoken";</script>
    <nav><a href="#1">Table of contents</a></nav>
    <svg><text>decorative</text></svg>
    <p>Real prose only.</p>`;
  const blocks = extractReadableBlocks(html);
  assert.equal(blocks.length, 1);
  assert.equal(blocks[0].text, 'Real prose only.');
});

test('extractReadableBlocks skips hidden nodes but keeps visible siblings', () => {
  const html = `
    <p hidden>Hidden one</p>
    <p aria-hidden="true">Hidden two</p>
    <p style="display: none">Hidden three</p>
    <p style="visibility:hidden">Hidden four</p>
    <p>Visible.</p>`;
  const blocks = extractReadableBlocks(html);
  assert.deepEqual(
    blocks.map((b) => b.text),
    ['Visible.']
  );
});

test('nested blocks never duplicate text into their parent', () => {
  const html = `<blockquote><p>Quoted line.</p></blockquote><p>Reply.</p>`;
  const blocks = extractReadableBlocks(html);
  assert.deepEqual(
    blocks.map((b) => b.text),
    ['Quoted line.', 'Reply.']
  );
});

test('entities and inline emphasis are flattened without losing words', () => {
  const html = `<p>Tom &amp; Jerry&#8217;s <em>big</em> <a href="#n1">day</a>&nbsp;out.</p>`;
  const blocks = extractReadableBlocks(html);
  assert.equal(blocks.length, 1);
  assert.equal(blocks[0].text, 'Tom & Jerry\u2019s big day out.');
});

test('tables and definition lists keep cell order', () => {
  const html = `<table><tr><th>Name</th><th>Role</th></tr><tr><td>Ada</td><td>Engineer</td></tr></table><dl><dt>Term</dt><dd>Meaning</dd></dl>`;
  const blocks = extractReadableBlocks(html);
  assert.deepEqual(
    blocks.map((b) => b.text),
    ['Name', 'Role', 'Ada', 'Engineer', 'Term', 'Meaning']
  );
});

test('empty and image-only chapters produce no blocks and no sentences', () => {
  assert.deepEqual(extractReadableBlocks(''), []);
  assert.deepEqual(extractReadableBlocks('<div><img src="cover.jpg" alt=""/></div>'), []);
  assert.deepEqual(extractReadableBlocks('<p>   </p><p>&nbsp;</p>'), []);
  const seg = buildChapterSegments('<div><img src="a.png"/></div>');
  assert.equal(seg.blocks.length, 0);
  assert.equal(seg.sentences.length, 0);
  assert.equal(findSentenceIndex(seg, 0, 0), -1);
  assert.equal(chapterFraction(seg, 0), 0);
});

test('malformed XHTML does not throw and still yields text', () => {
  const html = `<p>Unclosed one<p>Second <b>bold</p><div><p>Third</div>`;
  const blocks = extractReadableBlocks(html);
  assert.ok(blocks.length >= 2);
  assert.ok(blocks.some((b) => b.text.includes('Unclosed one')));
  assert.ok(blocks.some((b) => b.text.includes('Third')));
});

test('sentences carry offsets that slice back to their own text', () => {
  const text = 'First sentence. Second one! Third? Done.';
  const parts = splitIntoSentences(text);
  assert.equal(parts.length, 4);
  for (const part of parts) {
    assert.equal(text.slice(part.start, part.end), part.text);
  }
  assert.equal(parts[0].text, 'First sentence. ');
});

test('buildChapterSegments maps every sentence back to its block', () => {
  const html = `<h2>Title</h2><p>One. Two.</p><p>Three.</p>`;
  const seg = buildChapterSegments(html);
  assert.equal(seg.blocks.length, 3);
  assert.deepEqual(
    seg.sentences.map((s) => [s.blockIndex, s.sentenceIndex, s.text]),
    [
      [0, 0, 'Title'],
      [1, 0, 'One.'],
      [1, 1, 'Two.'],
      [2, 0, 'Three.'],
    ]
  );
});

test('chunkForSpeech respects the engine limit and never splits a word', () => {
  const long = Array.from({ length: 120 }, (_, i) => `word${i}`).join(' ');
  const chunks = chunkForSpeech(long, 120);
  assert.ok(chunks.length > 1);
  for (const chunk of chunks) {
    assert.ok(chunk.length <= 120, `chunk too long: ${chunk.length}`);
  }
  assert.equal(chunks.join(' '), long);
  assert.deepEqual(chunkForSpeech('Short line.'), ['Short line.']);
  assert.deepEqual(chunkForSpeech('   '), []);
});

test('chunkForSpeech prefers clause boundaries on long prose', () => {
  const text = `${'a'.repeat(60)}, ${'b'.repeat(60)}, ${'c'.repeat(60)}.`;
  const chunks = chunkForSpeech(text, 140);
  assert.ok(chunks.length >= 2);
  assert.ok(chunks[0].endsWith(','));
});

test('findSentenceIndex falls back safely when a saved position is stale', () => {
  const seg = buildChapterSegments('<p>Alpha. Beta.</p><p>Gamma. Delta.</p><p>Epsilon.</p>');
  // Exact match: block 1, second sentence.
  assert.equal(findSentenceIndex(seg, 1, 1), 3);
  // Stale block index beyond the chapter clamps to the last sentence.
  assert.equal(findSentenceIndex(seg, 99, 0), seg.sentences.length - 1);
  // Sentence index beyond the block falls back to that block's first sentence.
  assert.equal(findSentenceIndex(seg, 1, 7), 2);
  assert.equal(seg.sentences[findSentenceIndex(seg, 1, 7)].blockIndex, 1);
});

test('chapterFraction reports progress through the block list', () => {
  const seg = buildChapterSegments('<p>A</p><p>B</p><p>C</p><p>D</p>');
  assert.equal(chapterFraction(seg, 0), 0);
  assert.equal(chapterFraction(seg, 2), 0.5);
  assert.equal(chapterFraction(seg, 4), 1);
  assert.equal(chapterFraction(seg, 99), 1);
});

test('normalizeProseText collapses whitespace and strips soft hyphens', () => {
  assert.equal(normalizeProseText('  a\n\t b\u00adc  '), 'abc'.length === 3 ? 'a bc' : '');
  assert.equal(normalizeProseText('multi\u200bword'), 'multiword');
  assert.equal(TTS_MAX_UTTERANCE_CHARS, 280);
});
