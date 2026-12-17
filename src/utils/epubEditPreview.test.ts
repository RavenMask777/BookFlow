import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyPreviewTermRules,
  buildChapterSharePreview,
  PreviewTermRule,
  resolveEffectiveParagraphs,
  summarizeModifiedExport,
} from './epubEditPreview';

const SAMPLE_RULES: PreviewTermRule[] = [
  {
    id: 'r1',
    original: 'Kaelen',
    replacement: 'Caelen',
    wholeWord: true,
    caseSensitive: false,
    enabled: true,
  },
  {
    id: 'r2',
    original: 'Kaelen Vance',
    replacement: 'Captain Caelen',
    wholeWord: true,
    caseSensitive: false,
    enabled: true,
  },
  {
    id: 'r3',
    original: 'skip',
    replacement: 'kept',
    wholeWord: true,
    caseSensitive: false,
    enabled: false,
  },
];

test('applyPreviewTermRules applies longest match first without overlapping edits', () => {
  const result = applyPreviewTermRules(
    'Kaelen Vance greeted Kaelen before skipping.',
    SAMPLE_RULES
  );

  assert.equal(result.count, 2);
  const rendered = result.segments.map((s) => s.text).join('');
  assert.equal(rendered, 'Captain Caelen greeted Caelen before skipping.');
  assert.equal(result.segments.find((s) => s.replacedFrom === 'Kaelen Vance')?.text, 'Captain Caelen');
});

test('applyPreviewTermRules respects wholeWord and caseSensitive flags', () => {
  const caseRule: PreviewTermRule[] = [
    {
      id: 'case',
      original: 'Harbor',
      replacement: 'Port',
      wholeWord: true,
      caseSensitive: true,
      enabled: true,
    },
  ];
  const result = applyPreviewTermRules('Harbor lights and harbor master.', caseRule);
  assert.equal(result.count, 1);
  assert.equal(result.segments.map((s) => s.text).join(''), 'Port lights and harbor master.');
});

test('summarizeModifiedExport counts both term replacements and whole-paragraph edits', () => {
  const summary = summarizeModifiedExport(
    'The Paper Mariner',
    [
      'Kaelen checked the charts.',
      'Quiet water along the shore.',
      'Kaelen Vance adjusted the compass.',
    ],
    SAMPLE_RULES,
    { 1: 'Calm moonlight lingered along the northern cove.' }
  );

  assert.equal(summary.activeRuleCount, 2);
  assert.equal(summary.editedParagraphCount, 1);
  assert.equal(summary.updatedParagraphs, 3);
  assert.equal(summary.replacementCount, 2);
  assert.equal(summary.exportedFileName, 'the-paper-mariner-edited.epub');
});

test('resolveEffectiveParagraphs and buildChapterSharePreview include saved edits in txt and html output', () => {
  const originals = ['Kaelen opened the door.', 'Cold sweat dripped down.'];
  const overrides = { 1: 'Icy beads of sweat ran down his temple.' };
  const resolved = resolveEffectiveParagraphs(originals, overrides);
  assert.equal(resolved[1], 'Icy beads of sweat ran down his temple.');

  const txt = buildChapterSharePreview('Chapter 7', originals, SAMPLE_RULES, 'txt', overrides);
  assert.equal(txt.fileName, 'chapter-7.txt');
  assert.match(txt.content, /Caelen opened the door/);
  assert.match(txt.content, /Icy beads of sweat ran down his temple/);

  const html = buildChapterSharePreview('Chapter 7', originals, SAMPLE_RULES, 'html', overrides);
  assert.equal(html.fileName, 'chapter-7.html');
  assert.match(html.content, /<article>/);
  assert.match(html.content, /<p>Caelen opened the door\.<\/p>/);
});
