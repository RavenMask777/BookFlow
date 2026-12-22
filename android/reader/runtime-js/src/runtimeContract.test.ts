import assert from 'node:assert/strict';
import test from 'node:test';
import { transformTextImagePixels } from './imageTransform.ts';
import {
  computeCondenseLayoutSpec,
  computeRestoredVerticalScrollY,
} from './paginationMath.ts';
import {
  buildFontRoleOverrideCss,
  splitTextWithGlossary,
} from './textReplace.ts';

test('glossary replacement attaches provenance ruleId and originalText on every hit', () => {
  const segments = splitTextWithGlossary('Kaelin greeted Kaelan and Mara.', [
    { id: 'gl-1', originalTerm: 'Kaelin', replacementTerm: 'Kaelen', caseSensitive: true, wholeWord: true },
    { id: 'gl-2', originalTerm: 'Kaelan', replacementTerm: 'Kaelen', caseSensitive: true, wholeWord: true },
  ]);
  const replaced = segments.filter((s) => s.ruleId !== null);
  assert.equal(replaced.length, 2);
  assert.equal(replaced[0].ruleId, 'gl-1');
  assert.equal(replaced[0].originalText, 'Kaelin');
  assert.equal(replaced[0].text, 'Kaelen');
  assert.equal(replaced[1].ruleId, 'gl-2');
  assert.equal(replaced[1].originalText, 'Kaelan');
  assert.equal(replaced[1].text, 'Kaelen');
  const unchanged = segments.filter((s) => s.ruleId === null).map((s) => s.text).join('');
  assert.equal(unchanged, ' greeted  and Mara.');
});

test('white-only transparency keeps dark shadow pixels opaque while clearing white paper', () => {
  const w = 12;
  const h = 12;
  const rgba = new Uint8ClampedArray(w * h * 4);
  for (let i = 0; i < w * h; i++) {
    rgba[i * 4] = 255;
    rgba[i * 4 + 1] = 255;
    rgba[i * 4 + 2] = 255;
    rgba[i * 4 + 3] = 255;
  }
  const centerIdx = (6 * w + 6) * 4;
  rgba[centerIdx] = 24;
  rgba[centerIdx + 1] = 24;
  rgba[centerIdx + 2] = 24;
  rgba[centerIdx + 3] = 255;

  const out = transformTextImagePixels(rgba, {
    targetDarkBg: false,
    transparentBg: true,
    sourceBgMode: 'light',
  });
  // Corner white pixel becomes transparent
  assert.equal(out[3], 0);
  // Dark shadow pixel stays completely opaque (regression guard for dark shadow transparency bug)
  assert.equal(out[centerIdx + 3], 255);
});

test('condense 100% vs 90% preserves visual margins and mediaMaxWidthCss', () => {
  const normal = computeCondenseLayoutSpec({
    condensePercent: 100,
    viewportWidthPx: 412,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 364,
    columnGapPx: 48,
    isColumnPaged: false,
  });
  const condensed = computeCondenseLayoutSpec({
    condensePercent: 90,
    viewportWidthPx: 412,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 364,
    columnGapPx: 48,
    isColumnPaged: false,
  });
  assert.equal(normal.active, false);
  assert.equal(condensed.active, true);
  assert.equal(normal.mediaMaxWidthCss, '100%');
  assert.equal(condensed.mediaMaxWidthCss, '90.0000%');
  assert.ok(condensed.layoutContainerWidthPx > normal.layoutContainerWidthPx);
  // Transformed visual margin remains exact 24px
  assert.ok(Math.abs(condensed.layoutPaddingLeftPx * condensed.scale - 24) < 0.05);
  assert.ok(Math.abs(condensed.layoutPaddingRightPx * condensed.scale - 24) < 0.05);
});

test('font role overrides stay ordered and scoped alongside anchor restoration under reflow', () => {
  const css = buildFontRoleOverrideCss(
    [
      { familyKey: 'heading', mode: 'replace', fontFamilyCss: 'Cinzel, serif', selectors: ['h1', 'h2'], isBodyRole: false },
      { familyKey: 'body', mode: 'replace', fontFamilyCss: 'Literata, serif', selectors: ['body', 'p'], isBodyRole: true },
    ],
    false,
    'Georgia, serif'
  );
  const bodyIdx = css.indexOf('Literata');
  const headingIdx = css.indexOf('Cinzel');
  assert.ok(bodyIdx >= 0 && headingIdx >= 0 && bodyIdx < headingIdx);

  const restored = computeRestoredVerticalScrollY({
    oldScrollY: 1200,
    oldMaxScroll: 4000,
    newMaxScroll: 4600,
    anchorDeltaPx: 35,
  });
  assert.equal(restored, 1235);
});
