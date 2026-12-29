import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { computeWhiteDimCurve } from './imageTransform';
import {
  applyGlossaryToPlainText,
  normalizeParagraphMatchKey,
  type RuntimeGlossaryRule,
} from './textReplace';

const parityDir = path.resolve(process.cwd(), 'schemas/parity');

test('D.1 parity: white-dim-curve.json matches JS computeWhiteDimCurve()', () => {
  const fixture = JSON.parse(fs.readFileSync(path.join(parityDir, 'white-dim-curve.json'), 'utf8')) as {
    steps: number;
    maxLutDelta: number;
    cases: Array<{ dimPercent: number; expectedCeiling: number; expectedLut255: number }>;
  };

  for (const tc of fixture.cases) {
    const curve = computeWhiteDimCurve(tc.dimPercent);
    assert.equal(curve.length, fixture.steps + 1, `dimPercent=${tc.dimPercent} length`);
    assert.equal(curve[0], 0, `dimPercent=${tc.dimPercent} origin`);
    assert.equal(curve[fixture.steps], tc.expectedCeiling, `dimPercent=${tc.dimPercent} ceiling`);
    assert.equal(
      Math.round(curve[fixture.steps] * 255),
      tc.expectedLut255,
      `dimPercent=${tc.dimPercent} lut[255]`
    );
    // Curve must remain monotonically non-decreasing.
    for (let i = 1; i < curve.length; i++) {
      assert.ok(curve[i] >= curve[i - 1], `dimPercent=${tc.dimPercent} monotonic at ${i}`);
    }
  }
});

test('D.1 parity: glossary-and-edits.json matches JS glossary engine and match key normalization', () => {
  const fixture = JSON.parse(fs.readFileSync(path.join(parityDir, 'glossary-and-edits.json'), 'utf8')) as {
    glossaryCases: Array<{
      name: string;
      input: string;
      rules: Array<{
        id: string;
        original: string;
        replacement: string;
        wholeWord: boolean;
        caseSensitive: boolean;
        enabled: boolean;
      }>;
      expected: string;
    }>;
    normalizeKeyCases: Array<{ input: string; expected: string }>;
  };

  for (const tc of fixture.glossaryCases) {
    const runtimeRules: RuntimeGlossaryRule[] = tc.rules.map((r) => ({
      id: r.id,
      originalTerm: r.original,
      replacementTerm: r.replacement,
      wholeWord: r.wholeWord,
      caseSensitive: r.caseSensitive,
      enabled: r.enabled,
    }));
    const actual = applyGlossaryToPlainText(tc.input, runtimeRules);
    assert.equal(actual, tc.expected, `glossary case: ${tc.name}`);
  }

  for (const tc of fixture.normalizeKeyCases) {
    assert.equal(normalizeParagraphMatchKey(tc.input), tc.expected, `normalize: ${JSON.stringify(tc.input)}`);
  }
});
