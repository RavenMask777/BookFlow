import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyGlossaryToPlainText,
  computeEffectiveFontSizePx,
  splitTextWithGlossary,
  type RuntimeGlossaryRule,
} from './textReplace';

test('splitTextWithGlossary uses longest-match-first and non-overlapping replacement', () => {
  const rules: RuntimeGlossaryRule[] = [
    { id: 'r1', originalTerm: 'Dark', replacementTerm: 'Shadow', wholeWord: true },
    { id: 'r2', originalTerm: 'Dark Lord', replacementTerm: 'Sovereign of Night', wholeWord: true },
    { id: 'r3', originalTerm: 'Sovereign', replacementTerm: 'King', wholeWord: true },
  ];

  const out = applyGlossaryToPlainText(
    'The Dark Lord met the Dark knight.',
    rules
  );
  // 1) "Dark Lord" wins over "Dark".
  // 2) "Sovereign of Night" is NOT re-matched by rule r3 ("Sovereign" -> "King").
  assert.equal(out, 'The Sovereign of Night met the Shadow knight.');
});

test('splitTextWithGlossary respects wholeWord Unicode boundaries and caseSensitive flags', () => {
  const rules: RuntimeGlossaryRule[] = [
    { id: 'r1', originalTerm: 'Hero', replacementTerm: 'Champion', wholeWord: true, caseSensitive: true },
    { id: 'r2', originalTerm: 'Café', replacementTerm: 'Bistro', wholeWord: true, caseSensitive: false },
    { id: 'r3', originalTerm: 'art', replacementTerm: 'craft', wholeWord: false, caseSensitive: false },
  ];

  const input = 'Heroic Hero entered the CAFÉ with artistic hero.';
  const segments = splitTextWithGlossary(input, rules);
  const rendered = segments.map((s) => s.text).join('');

  // "Heroic" is not matched by whole-word "Hero", nor substring "art" (doesn't appear),
  // lowercase "hero" does NOT match case-sensitive "Hero",
  // "CAFÉ" matches case-insensitive Unicode "Café",
  // "artistic" matches substring "art" -> "craftistic".
  assert.equal(rendered, 'Heroic Champion entered the Bistro with craftistic hero.');
  assert.deepEqual(
    segments.filter((s) => s.ruleId !== null).map((s) => s.ruleId),
    ['r1', 'r2', 'r3']
  );
});

test('splitTextWithGlossary skips disabled or empty rules without mutating text', () => {
  const rules: RuntimeGlossaryRule[] = [
    { id: 'disabled', originalTerm: 'Alice', replacementTerm: 'Bob', enabled: false },
    { id: 'empty', originalTerm: '', replacementTerm: 'X', enabled: true },
  ];
  const original = 'Alice looked down the rabbit hole.';
  assert.equal(applyGlossaryToPlainText(original, rules), original);
});

test('computeEffectiveFontSizePx preserves exact 1px=1dp parity without drift', () => {
  assert.equal(computeEffectiveFontSizePx(18, 1.0), 18);
  assert.equal(computeEffectiveFontSizePx(18, 1.25), 22.5);
  assert.equal(computeEffectiveFontSizePx(24, 1.0), 24);
  assert.equal(computeEffectiveFontSizePx(4, 1.0), 10);
  assert.equal(computeEffectiveFontSizePx(100, 3.0), 72);
});

test('glossary replacement benchmark processes 10,000-word chapter within strict CPU budget', () => {
  const rules: RuntimeGlossaryRule[] = Array.from({ length: 20 }, (_, idx) => ({
    id: `bench-${idx}`,
    originalTerm: `Term${idx}`,
    replacementTerm: `Replacement${idx}`,
    wholeWord: true,
    caseSensitive: idx % 2 === 0,
  }));

  const sentences: string[] = [];
  for (let i = 0; i < 1250; i++) {
    sentences.push(`Chapter ${i} introduces Term${i % 20} and ordinary prose words without overlap.`);
  }
  const bigText = sentences.join(' ');
  assert.ok(bigText.split(/\s+/).length >= 10_000);

  const t0 = performance.now();
  const result = applyGlossaryToPlainText(bigText, rules);
  const elapsedMs = performance.now() - t0;

  assert.ok(result.includes('Replacement0'));
  assert.ok(elapsedMs < 150, `Expected 10k-word replacement < 150ms, took ${elapsedMs.toFixed(2)}ms`);
});
