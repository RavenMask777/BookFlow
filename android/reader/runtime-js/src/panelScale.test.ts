import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildPanelScaleCss,
  isExplicitPanelToken,
  isPanelCandidateFromMetrics,
  normalizePanelScalePercent,
  type PanelCandidateMetrics,
} from './panelScale';

function baseMetrics(overrides: Partial<PanelCandidateMetrics> = {}): PanelCandidateMetrics {
  return {
    tagName: 'DIV',
    classAndId: '',
    display: 'block',
    position: 'static',
    inCover: false,
    isGradientOrBgBox: false,
    borderTopPx: 0,
    borderRightPx: 0,
    borderBottomPx: 0,
    borderLeftPx: 0,
    hasDistinctBg: false,
    paddingMaxPx: 0,
    textLen: 120,
    rootTextLen: 2000,
    paragraphCount: 2,
    isDirectRootChild: true,
    hasMediaOnly: false,
    ...overrides,
  };
}

test('normalizePanelScalePercent clamps and snaps to 5% steps', () => {
  assert.equal(normalizePanelScalePercent(undefined), 100);
  assert.equal(normalizePanelScalePercent(Number.NaN), 100);
  assert.equal(normalizePanelScalePercent(100), 100);
  assert.equal(normalizePanelScalePercent(40), 60);
  assert.equal(normalizePanelScalePercent(180), 140);
  assert.equal(normalizePanelScalePercent(82), 80);
  assert.equal(normalizePanelScalePercent(83), 85);
  assert.equal(normalizePanelScalePercent(117), 115);
  assert.equal(normalizePanelScalePercent(118), 120);
});

test('buildPanelScaleCss returns empty string at 100% and caps zoomed media/pre/figure', () => {
  assert.equal(buildPanelScaleCss(100, 312, 700), '');
  assert.equal(buildPanelScaleCss(99, 312, 700), '');
  const shrink = buildPanelScaleCss(80, 312, 700);
  assert.match(shrink, /\[data-bf-panel="1"\]\{zoom:0\.8;max-width:-webkit-fill-available!important\}/);
  assert.match(shrink, /:is\(pre,figure\)\{max-width:-webkit-fill-available!important\}/);
  assert.match(shrink, /max-height:875px!important/);
  assert.match(shrink, /:is\(img,svg\):not\(td img,th img,td svg,th svg\)\{max-width:-webkit-fill-available!important\}/);
  const grow = buildPanelScaleCss(140, 312, 700);
  assert.match(grow, /zoom:1\.4/);
  assert.match(grow, /max-height:500px!important/);
  assert.match(grow, /max-width:-webkit-fill-available!important/);
});

test('isExplicitPanelToken matches panel classes without false positives', () => {
  assert.equal(isExplicitPanelToken('sys sys-dark'), true);
  assert.equal(isExplicitPanelToken('card-nested'), true);
  assert.equal(isExplicitPanelToken('status_window'), true);
  assert.equal(isExplicitPanelToken('legacy-panel'), true);
  assert.equal(isExplicitPanelToken('mailbox'), false);
  assert.equal(isExplicitPanelToken('sandbox'), false);
  assert.equal(isExplicitPanelToken('test-block'), false);
  assert.equal(isExplicitPanelToken('cover-panel'), false);
});

test('isPanelCandidateFromMetrics accepts real panels and rejects prose/wrappers', () => {
  // System gradient panel
  assert.equal(
    isPanelCandidateFromMetrics(baseMetrics({ classAndId: 'sys sys-dark', isGradientOrBgBox: true })),
    true
  );
  // Bordered box with obfuscated class name
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        classAndId: 'calibre14',
        borderTopPx: 2,
        borderRightPx: 2,
        borderBottomPx: 2,
        borderLeftPx: 2,
      })
    ),
    true
  );
  // Bordered stat table
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        tagName: 'TABLE',
        borderTopPx: 1,
        borderRightPx: 1,
        borderBottomPx: 1,
        borderLeftPx: 1,
      })
    ),
    true
  );
  // Explicit panel with distinct bg and no border
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        classAndId: 'chatlog',
        hasDistinctBg: true,
        paddingMaxPx: 10,
      })
    ),
    true
  );
  // Left-border-only blockquote rejected
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        tagName: 'BLOCKQUOTE',
        borderLeftPx: 3,
      })
    ),
    false
  );
  // Full-chapter bordered wrapper rejected
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        borderTopPx: 1,
        borderRightPx: 1,
        borderBottomPx: 1,
        borderLeftPx: 1,
        textLen: 1900,
        rootTextLen: 2000,
        paragraphCount: 12,
        isDirectRootChild: true,
      })
    ),
    false
  );
  // Inline badge/spoiler rejected
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        tagName: 'SPAN',
        isGradientOrBgBox: true,
      })
    ),
    false
  );
  // Cover element rejected
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        inCover: true,
        isGradientOrBgBox: true,
      })
    ),
    false
  );
  // Image-only bordered figure rejected
  assert.equal(
    isPanelCandidateFromMetrics(
      baseMetrics({
        borderTopPx: 1,
        borderRightPx: 1,
        borderBottomPx: 1,
        borderLeftPx: 1,
        hasMediaOnly: true,
      })
    ),
    false
  );
});
