import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyPreviewTermRules,
  PreviewTermRule,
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

test('summarizeModifiedExport calculates counts and normalized exported EPUB filename', () => {
  const summary = summarizeModifiedExport(
    'The Paper Mariner',
    [
      'Kaelen checked the charts.',
      'Quiet water along the shore.',
      'Kaelen Vance adjusted the compass.',
    ],
    SAMPLE_RULES
  );

  assert.equal(summary.activeRuleCount, 2);
  assert.equal(summary.updatedParagraphs, 2);
  assert.equal(summary.replacementCount, 2);
  assert.equal(summary.exportedFileName, 'the-paper-mariner-edited.epub');
});
