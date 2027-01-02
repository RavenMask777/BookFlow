import test from 'node:test';
import assert from 'node:assert/strict';
import {
  applyGlossaryToPlainText,
  buildChapterEnterAnimationName,
  buildDropCapCssRules,
  buildFontRoleOverrideCss,
  buildFontSmoothingCssRules,
  buildHangingPunctuationCssRules,
  buildHyphenationCssRules,
  buildOverrideParagraphSpacingCss,
  buildProseFontOverrideCss,
  buildTextShadowCssRules,
  buildUnifiedInitialProseFontCss,
  classifyParagraphIndent,
  compileGlossaryMatcher,
  computeDominantEpubTypography,
  computeEffectiveFontSizePx,
  computeFontDeltaPx,
  computeFontScaleRatio,
  computeScaledFontSizePx,
  computeShiftedFontSizePx,
  detectBundledStaticWeights,
  detectShadowInCssText,
  extractSameChapterFragment,
  findMatchingParagraphEdit,
  isDropCapSpanCandidate,
  isFirstWordToken,
  findNonInlineAncestor,
  isInlineFootnoteWrapperTag,
  isLikelyFootnoteBacklink,
  isLikelyFootnoteReference,
  isSemanticNoteref,
  LEAF_PROSE_DIV_SELECTOR,
  normalizeDetectedAlign,
  normalizeDropCapMode,
  normalizeParagraphDraftText,
  normalizeParagraphMatchKey,
  shouldApplyHangingQuote,
  shouldTagAlignBody,
  shouldUnifyAsProseBlock,
  shouldUnwrapLeakedFormattingRun,
  snapStaticFontWeight,
  splitBionicToken,
  splitTextWithCompiledGlossary,
  splitTextWithGlossary,
  type RuntimeGlossaryRule,
  type RuntimeParagraphEdit,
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

test('computeEffectiveFontSizePx preserves exact 1px=1dp parity and compensates Blink textZoom mismatch', () => {
  assert.equal(computeEffectiveFontSizePx(18, 1.0), 18);
  assert.equal(computeEffectiveFontSizePx(18, 1.25), 22.5);
  assert.equal(computeEffectiveFontSizePx(24, 1.0), 24);
  assert.equal(computeEffectiveFontSizePx(4, 1.0), 10);
  assert.equal(computeEffectiveFontSizePx(100, 3.0), 72);
  // WebView applied textZoom=0.85 accurately -> no extra CSS zoom multiplier
  assert.equal(computeEffectiveFontSizePx(18, 1.0, 0.85, 0.85), 18);
  // Blink ignored textZoom (measuredZoomScale=1.0 vs systemFontScale=0.85) -> compensate by 0.85
  assert.equal(computeEffectiveFontSizePx(20, 1.0, 0.85, 1.0), 17);
});

test('buildTextShadowCssRules uses tight contrast shadow when enabled and suppresses all shadows when disabled', () => {
  const enabledDark = buildTextShadowCssRules(true, true);
  assert.ok(enabledDark.startsWith('#bf-reader-content { text-shadow: 0 1px 1px rgba(0, 0, 0, 0.36)'));
  assert.ok(!enabledDark.includes('!important'));
  assert.ok(!enabledDark.includes('#bf-reader-content p'));

  const enabledLight = buildTextShadowCssRules(true, false);
  assert.ok(enabledLight.startsWith('#bf-reader-content { text-shadow: 0 1px 1px rgba(0, 0, 0, 0.08)'));
  assert.ok(!enabledLight.includes('!important'));

  const disabled = buildTextShadowCssRules(false, true);
  assert.equal(disabled, '');
});

test('buildFontSmoothingCssRules preserves Android pixel-grid hinting and kerning while toggling ligatures', () => {
  const on = buildFontSmoothingCssRules(true);
  assert.ok(on.includes('text-rendering: auto'));
  assert.ok(on.includes('font-kerning: normal'));
  assert.ok(on.includes('font-variant-ligatures: common-ligatures contextual'));
  assert.ok(on.includes('font-optical-sizing: auto'));
  assert.ok(!on.includes('-webkit-font-smoothing'));

  const off = buildFontSmoothingCssRules(false);
  assert.ok(off.includes('text-rendering: auto'));
  assert.ok(off.includes('font-kerning: normal'));
  assert.ok(off.includes('font-variant-ligatures: none'));
  assert.ok(off.includes('font-optical-sizing: none'));

  // Decoupled control: smoothing on with ligatures off, and vice versa
  const smoothOnly = buildFontSmoothingCssRules(true, false);
  assert.ok(smoothOnly.includes('font-optical-sizing: auto'));
  assert.ok(smoothOnly.includes('font-variant-ligatures: none'));
  const ligaturesOnly = buildFontSmoothingCssRules(false, true);
  assert.ok(ligaturesOnly.includes('font-optical-sizing: none'));
  assert.ok(ligaturesOnly.includes('font-variant-ligatures: common-ligatures contextual'));
});

test('drop-cap modes and hanging punctuation optical fallback behave cleanly', () => {
  assert.equal(normalizeDropCapMode('CLAMP'), 'clamp');
  assert.equal(normalizeDropCapMode('off'), 'off');
  assert.equal(normalizeDropCapMode('bogus'), 'original');
  assert.equal(buildDropCapCssRules('original'), '');
  const clampCss = buildDropCapCssRules('clamp');
  assert.ok(clampCss.includes('clamp(1.8em,2.2em,44px)'));
  assert.ok(clampCss.includes('[data-bf-dropcap="1"]::first-letter'));
  assert.ok(clampCss.includes('[data-bf-dc-span="1"]'));
  assert.ok(clampCss.includes('padding:0!important'));
  assert.ok(clampCss.includes('width:auto!important'));
  assert.ok(clampCss.includes('p[data-bf-dropcap="1"]{text-indent:0!important}'));
  assert.ok(clampCss.includes('div[data-bf-dropcap="1"]{text-indent:0!important}'));
  assert.ok(clampCss.includes('div[data-bf-dropcap="1"]::first-letter'));
  assert.ok(!clampCss.includes('#bf-reader-content .dropcap,'));
  assert.ok(!clampCss.includes('#bf-reader-content p::first-letter'));
  const offCss = buildDropCapCssRules('off');
  assert.ok(offCss.includes('float:none!important'));
  assert.ok(offCss.includes('font-family:inherit!important'));
  assert.ok(offCss.includes('vertical-align:baseline!important'));
  assert.ok(offCss.includes('[data-bf-dc-span="1"]'));
  assert.ok(offCss.includes('::first-letter'));

  assert.equal(isDropCapSpanCandidate('A', 'dropcap', 'none', 18, 18), true);
  assert.equal(isDropCapSpanCandidate('“A', '', 'left', 18, 18), true);
  assert.equal(isDropCapSpanCandidate('A', '', 'none', 36, 18), true);
  assert.equal(isDropCapSpanCandidate('I', '', 'none', 18, 18), false);
  assert.equal(isDropCapSpanCandidate('After', 'dropcap', 'left', 36, 18), false);
  assert.equal(isDropCapSpanCandidate('1', 'fn-ref', 'none', 12, 18), false);

  assert.equal(shouldApplyHangingQuote('“Hello,” she said.'), true);
  assert.equal(shouldApplyHangingQuote('  "Wait!"'), true);
  assert.equal(shouldApplyHangingQuote('Ordinary prose line.'), false);
  assert.equal(buildHangingPunctuationCssRules(false, false, false), '');
  assert.ok(!buildHangingPunctuationCssRules(true, true, false).includes('text-indent: -0.44em'));
  assert.ok(!buildHangingPunctuationCssRules(true, false, true).includes('text-indent: -0.44em'));
  assert.ok(buildHangingPunctuationCssRules(true, false, false).includes('text-indent: -0.44em'));
});

test('classifyParagraphIndent indents prose only and skips ornaments, separators, headings, and footnotes', () => {
  assert.equal(classifyParagraphIndent('Ramin briefly glanced up at the parrot.', '', 'left', false), 'indent');
  assert.equal(classifyParagraphIndent('“Yes,” she whispered.', 'body-text', 'justify', false), 'indent');
  assert.equal(classifyParagraphIndent('“…”', '', 'left', false), 'indent');
  assert.equal(classifyParagraphIndent('“?!”', '', 'justify', false), 'indent');
  assert.equal(classifyParagraphIndent('“…”', '', 'center', false), 'no-indent');
  assert.equal(classifyParagraphIndent('◆ ❖ ◆', '', 'center', false), 'no-indent');
  assert.equal(classifyParagraphIndent('◆ ❖ ◆', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('◇', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('———', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('* * *', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('---', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('x x x', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('   ', '', 'left', false), 'no-indent');
  assert.equal(classifyParagraphIndent('Centered quote', '', 'center', false), 'no-indent');
  assert.equal(classifyParagraphIndent('Signed, Alice', '', 'right', false), 'no-indent');
  assert.equal(classifyParagraphIndent('1. Historical context for this term.', '', 'left', true), 'skip');
  assert.equal(classifyParagraphIndent('Chapter IV', 'chapter-heading', 'left', false), 'skip');
  assert.equal(classifyParagraphIndent('A note about the map.', 'footnote-body', 'left', false), 'skip');
  assert.equal(classifyParagraphIndent('Fig. 2: Harbor plan.', 'caption', 'left', false), 'skip');
});

test('detectBundledStaticWeights and snapStaticFontWeight avoid synthetic emboldening on static fonts', () => {
  assert.deepEqual(detectBundledStaticWeights("'Roboto', 'Noto Sans', sans-serif"), [400, 500, 700]);
  assert.deepEqual(detectBundledStaticWeights("'Atkinson Hyperlegible', sans-serif"), [400, 700]);
  assert.deepEqual(detectBundledStaticWeights("'OpenDyslexic', sans-serif"), [400, 700]);
  assert.equal(detectBundledStaticWeights("'Literata', 'Noto Serif', serif"), null);

  assert.equal(snapStaticFontWeight(500, [400, 700]), 400);
  assert.equal(snapStaticFontWeight(600, [400, 700]), 700);
  assert.equal(snapStaticFontWeight(550, [400, 700]), 400);
  assert.equal(snapStaticFontWeight(600, [400, 500, 700]), 500);
  assert.equal(snapStaticFontWeight(620, [400, 500, 700]), 700);
  assert.equal(snapStaticFontWeight(550, null), 550);
});

test('detectShadowInCssText and computeDominantEpubTypography inspect EPUB styles accurately', () => {
  assert.equal(detectShadowInCssText('h1 { text-shadow: 2px 0 0 #ff0000; }'), true);
  assert.equal(detectShadowInCssText('p { text-shadow: none; }'), false);
  assert.equal(normalizeDetectedAlign('start'), 'left');
  assert.equal(normalizeDetectedAlign('JUSTIFY'), 'justify');

  // Short cover-only page hasProse = false
  const coverOnly = computeDominantEpubTypography(
    [
      {
        chars: 12,
        fontSizePx: 28,
        fontWeight: 700,
        isItalic: false,
        isUnderline: false,
        lineHeightPx: 34,
        marginBottomPx: 10,
        letterSpacingPx: 0,
        textAlign: 'center',
        hyphenAuto: false,
      },
    ],
    1.0,
    true
  );
  assert.equal(coverOnly.hasProse, false);
  assert.equal(coverOnly.textShadow, true);

  // Prose chapter computes weighted dominant metrics compensating for zoomScale=0.85
  const prose = computeDominantEpubTypography(
    [
      {
        chars: 25,
        fontSizePx: 24 * 0.85,
        fontWeight: 700,
        isItalic: true,
        isUnderline: false,
        lineHeightPx: 32 * 0.85,
        marginBottomPx: 12 * 0.85,
        letterSpacingPx: 0,
        textAlign: 'center',
        hyphenAuto: false,
      },
      {
        chars: 240,
        fontSizePx: 16 * 0.85,
        fontWeight: 500,
        isItalic: false,
        isUnderline: false,
        lineHeightPx: 26.4 * 0.85,
        marginBottomPx: 14.4 * 0.85,
        letterSpacingPx: 0.32 * 0.85,
        textAlign: 'justify',
        hyphenAuto: true,
      },
    ],
    0.85,
    true
  );
  assert.equal(prose.hasProse, true);
  assert.equal(prose.fontSizePx, 16);
  assert.equal(prose.fontWeight, 500);
  assert.equal(prose.fontItalic, false);
  assert.equal(prose.fontUnderline, false);
  assert.equal(prose.textShadow, true);
  assert.equal(prose.lineHeight, 1.65);
  assert.equal(prose.paragraphSpacingEm, 0.9);
  assert.equal(prose.letterSpacingEm, 0.02);
  assert.equal(prose.textAlign, 'justify');
  assert.equal(prose.hyphenation, true);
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

test('compileGlossaryMatcher reuses compiled rules identically across many DOM chunks under stress', () => {
  const rules: RuntimeGlossaryRule[] = Array.from({ length: 25 }, (_, idx) => ({
    id: `dom-rule-${idx}`,
    originalTerm: idx === 0 ? 'Dark Lord' : `Hero${idx}`,
    replacementTerm: idx === 0 ? 'Sovereign' : `Champion${idx}`,
    wholeWord: true,
    caseSensitive: idx % 2 === 0,
  }));

  const matcher = compileGlossaryMatcher(rules);
  assert.ok(matcher !== null);

  const chunks: string[] = [];
  for (let i = 0; i < 500; i++) {
    chunks.push(
      `Paragraph ${i}: The Dark Lord met Hero${(i % 24) + 1} while hero${(i % 24) + 1} and ordinary words passed by without Heroic overlap.`
    );
  }

  // Verify exact equivalence against one-shot splitTextWithGlossary on diverse sample chunks
  for (const sample of [chunks[0], chunks[1], chunks[7]]) {
    assert.deepEqual(
      splitTextWithCompiledGlossary(sample, matcher!),
      splitTextWithGlossary(sample, rules)
    );
  }

  const t0 = performance.now();
  let matchedChunks = 0;
  for (const chunk of chunks) {
    const segments = splitTextWithCompiledGlossary(chunk, matcher!);
    if (segments.some((seg) => seg.ruleId !== null)) {
      matchedChunks++;
    }
  }
  const elapsedMs = performance.now() - t0;

  assert.equal(matchedChunks, 500);
  assert.ok(elapsedMs < 80, `Expected 500 compiled DOM-chunk scans < 80ms, took ${elapsedMs.toFixed(2)}ms`);
});

test('buildUnifiedInitialProseFontCss targets prose and leaf divs cleanly without flattening headings or inline spans', () => {
  assert.equal(buildUnifiedInitialProseFontCss(false), '');
  const css = buildUnifiedInitialProseFontCss(true);
  assert.ok(css.includes('font-size: var(--bf-font-size);'));
  assert.ok(css.includes(LEAF_PROSE_DIV_SELECTOR));
  assert.ok(!css.includes('font-size: var(--bf-font-size) !important;'));
  assert.ok(!css.includes('font-size: inherit !important;'));
  assert.ok(!css.includes('font-size: 0.78em !important;'));
  assert.ok(!css.includes('[class*="cover"]'));
});

test('buildOverrideParagraphSpacingCss resets margin-top and preserves inline custom font sizes', () => {
  const css = buildOverrideParagraphSpacingCss('font-family: var(--bf-font-family) !important;', '', false);
  assert.ok(css.includes('margin-top: 0 !important;'));
  assert.ok(css.includes('margin-bottom: var(--bf-para-gap) !important;'));
  assert.ok(css.includes(LEAF_PROSE_DIV_SELECTOR));
  assert.ok(css.includes('line-height: inherit !important;'));
  assert.ok(!css.includes('font-size: inherit !important;'));
});

test('computeFontDeltaPx and computeShiftedFontSizePx shift headings, display numbers, body, and footnotes by exact px delta', () => {
  // User scenario: heading 22px, body 18px, giant chapter number 48px, label 14px, footnote 13px
  // User lowers base font from 18px to 16px => deltaPx = -2px for every element
  const decDelta = computeFontDeltaPx(16, 18);
  assert.equal(decDelta, -2);
  assert.equal(computeShiftedFontSizePx(22, decDelta), 20);
  assert.equal(computeShiftedFontSizePx(18, decDelta), 16);
  assert.equal(computeShiftedFontSizePx(48, decDelta), 46);
  assert.equal(computeShiftedFontSizePx(14, decDelta), 12);
  assert.equal(computeShiftedFontSizePx(13, decDelta), 11);

  // User increases base font from 18px to 21px => deltaPx = +3px
  const incDelta = computeFontDeltaPx(21, 18);
  assert.equal(incDelta, 3);
  assert.equal(computeShiftedFontSizePx(22, incDelta), 25);
  assert.equal(computeShiftedFontSizePx(18, incDelta), 21);
  assert.equal(computeShiftedFontSizePx(48, incDelta), 51);
  assert.equal(computeShiftedFontSizePx(13, incDelta), 16);

  // WebView Blink textZoom mismatch: systemFontScale=0.85 ignored by WebView (zoomScale=1.0)
  const scaledTarget = computeEffectiveFontSizePx(16, 1.0, 0.85, 1.0);
  const scaledDelta = computeFontDeltaPx(scaledTarget, 18, 0.85, 1.0);
  assert.equal(scaledDelta, -1.7);
  assert.equal(computeShiftedFontSizePx(22, scaledDelta, 0.85, 1.0), 17);

  // Clamps floor safely (8px for footnotes, 9px for prose/headings)
  assert.equal(computeShiftedFontSizePx(10, -8, 1.0, 1.0, 8, 96), 8);
  assert.equal(computeShiftedFontSizePx(12, -8, 1.0, 1.0, 9, 96), 9);
});

test('shouldUnifyAsProseBlock unifies broken long prose while protecting headings, display blocks, and short notes', () => {
  const baseline = 18;
  // Headings and non-leaf wrapper divs must never be flattened
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'h2', origCssPx: 14, textLength: 7, hasExplicitInlineFontSize: false, semanticHints: '', isLeafBlock: true },
      baseline
    ),
    false
  );
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'div', origCssPx: 18, textLength: 400, hasExplicitInlineFontSize: false, semanticHints: '', isLeafBlock: false },
      baseline
    ),
    false
  );
  // Giant chapter display number or larger styled paragraph stays preserved
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'p', origCssPx: 44, textLength: 1, hasExplicitInlineFontSize: false, semanticHints: 'calibre3', isLeafBlock: true },
      baseline
    ),
    false
  );
  // Short EXTRAS / author footnote with generic calibre class stays preserved
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'p', origCssPx: 14, textLength: 56, hasExplicitInlineFontSize: false, semanticHints: 'calibre5', isLeafBlock: true },
      baseline
    ),
    false
  );
  // Semantic footnote/chapter hints stay protected even when longer
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'p', origCssPx: 15, textLength: 310, hasExplicitInlineFontSize: false, semanticHints: 'footnote-body', isLeafBlock: true },
      baseline
    ),
    false
  );
  // Long broken narrative paragraph (>= 240 chars, generic class, smaller size) unifies with chapter baseline
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'p', origCssPx: 13, textLength: 280, hasExplicitInlineFontSize: false, semanticHints: 'calibre9', isLeafBlock: true },
      baseline
    ),
    true
  );
  // Standard body leaf div and p unify cleanly
  assert.equal(
    shouldUnifyAsProseBlock(
      { tagName: 'div', origCssPx: 18, textLength: 120, hasExplicitInlineFontSize: false, semanticHints: 'calibre1', isLeafBlock: true },
      baseline
    ),
    true
  );
});

test('buildChapterEnterAnimationName uses vertical bottom-to-top in VERTICAL_SCROLL mode', () => {
  assert.equal(buildChapterEnterAnimationName('VERTICAL_SCROLL', true), 'bfChapterEnterVerticalNext');
  assert.equal(buildChapterEnterAnimationName('VERTICAL_SCROLL', false), 'bfChapterEnterVerticalPrev');
  assert.equal(buildChapterEnterAnimationName('PROTO_A_NATIVE_SCROLL', true), 'bfChapterEnterNext');
  assert.equal(buildChapterEnterAnimationName('PROTO_A_JS_SCROLL', false), 'bfChapterEnterPrev');
});

test('paragraph edit match key normalizes EPUB whitespace and prefers structural path before text fallback', () => {
  assert.equal(
    normalizeParagraphMatchKey('  The   knight\n    entered   the hall.  '),
    'The knight entered the hall.'
  );
  assert.equal(
    normalizeParagraphDraftText('Line one  \r\nLine two\r\n  '),
    'Line one\nLine two'
  );

  const edits: RuntimeParagraphEdit[] = [
    {
      id: 'pe-1',
      elementPath: 'div[0]/p[2]',
      originalText: 'Repeated line.',
      editedText: 'Second occurrence fixed.',
      enabled: true,
    },
    {
      id: 'pe-2',
      elementPath: 'div[0]/p[4]',
      originalText: 'Repeated line.',
      editedText: 'Fourth occurrence fixed.',
      enabled: true,
    },
    {
      id: 'pe-disabled',
      elementPath: 'div[0]/p[5]',
      originalText: 'Disabled para.',
      editedText: 'Should be skipped.',
      enabled: false,
    },
  ];

  const exactHit = findMatchingParagraphEdit(edits, 'div[0]/p[4]', '  Repeated   line. ');
  assert.equal(exactHit?.id, 'pe-2');

  const consumed = new Set(['pe-2']);
  const fallbackHit = findMatchingParagraphEdit(edits, 'div[0]/p[9]', 'Repeated line.', consumed);
  assert.equal(fallbackHit?.id, 'pe-1');

  assert.equal(findMatchingParagraphEdit(edits, 'div[0]/p[5]', 'Disabled para.'), null);
});

test('paragraph edit matching follows shared D-1 single-consume and occurrenceIndex spec', () => {
  // 1. Single text-only edit consumes once
  const singleEdit: RuntimeParagraphEdit[] = [
    { id: 'only-first', originalText: 'Yes.', editedText: 'Indeed.', enabled: true },
  ];
  const consumed1 = new Set<string>();
  const firstMatch = findMatchingParagraphEdit(singleEdit, 'p[0]', 'Yes.', consumed1, 0);
  assert.equal(firstMatch?.id, 'only-first');
  consumed1.add(firstMatch!.id);
  const secondMatch = findMatchingParagraphEdit(singleEdit, 'p[2]', 'Yes.', consumed1, 1);
  assert.equal(secondMatch, null);

  // 2. occurrenceIndex = 1 matches ONLY the second occurrence
  const occEdit: RuntimeParagraphEdit[] = [
    { id: 'second-only', originalText: 'Yes.', editedText: 'Agreed.', occurrenceIndex: 1, enabled: true },
  ];
  assert.equal(findMatchingParagraphEdit(occEdit, 'p[0]', 'Yes.', new Set(), 0), null);
  assert.equal(findMatchingParagraphEdit(occEdit, 'p[2]', 'Yes.', new Set(), 1)?.id, 'second-only');

  // 3. Exact elementPath still takes precedence over fallback order
  const pathEdits: RuntimeParagraphEdit[] = [
    { id: 'first-path', elementPath: 'p[0]', originalText: 'Yes.', editedText: 'First edit.', enabled: true },
    { id: 'third-path', elementPath: 'p[2]', originalText: 'Yes.', editedText: 'Second edit.', enabled: true },
  ];
  const consumed3 = new Set<string>();
  const m0 = findMatchingParagraphEdit(pathEdits, 'p[0]', 'Yes.', consumed3, 0);
  assert.equal(m0?.id, 'first-path');
  consumed3.add(m0!.id);
  const m2 = findMatchingParagraphEdit(pathEdits, 'p[2]', 'Yes.', consumed3, 1);
  assert.equal(m2?.id, 'third-path');
});

test('isLikelyFootnoteReference recognizes digits, daggers, asterisks, and semantic attributes', () => {
  assert.equal(isLikelyFootnoteReference('noteref', 'see', 'x1'), true);
  assert.equal(isLikelyFootnoteReference('', '†', 'id104'), true);
  assert.equal(isLikelyFootnoteReference('', '[1]', 'ref_1'), true);
  assert.equal(isLikelyFootnoteReference('', '1', 'fn1'), true);
  assert.equal(isLikelyFootnoteReference('', '1', 'footnote-1'), true);
  assert.equal(isLikelyFootnoteReference('', 'Chapter Two', 'ch2'), false);
});

test('isSemanticNoteref matches epub:type=noteref and role=doc-noteref without matching backlinks', () => {
  assert.equal(isSemanticNoteref('noteref'), true);
  assert.equal(isSemanticNoteref('doc-noteref'), true);
  assert.equal(isSemanticNoteref('noteref doc-noteref'), true);
  assert.equal(isSemanticNoteref('NOTEREF'), true);
  assert.equal(isSemanticNoteref('backlink'), false);
  assert.equal(isSemanticNoteref('noteref backlink'), false);
  assert.equal(isSemanticNoteref('doc-backlink'), false);
  assert.equal(isSemanticNoteref(''), false);
  // Regression check: a footnote-btn link whose parent is NOT a note container
  // still resolves as a reference (not a backlink) once parentElement?.closest(...) is used.
  assert.equal(isLikelyFootnoteBacklink('', '1', 'footnote-1', false, false), false);
  assert.equal(isLikelyFootnoteReference('', '1', 'footnote-1'), true);
  // Backlink id on the footnote body link still routes as a backlink.
  assert.equal(isLikelyFootnoteBacklink('', '1', 'footnote-ref-1', true, true), true);
});

test('F-7: findNonInlineAncestor skips inline footnote wrappers without skipping block note containers', () => {
  type FakeNode = { tagName: string; cls: string; parentElement: FakeNode | null };
  const bodyP: FakeNode = { tagName: 'P', cls: '', parentElement: null };
  const supRef: FakeNode = { tagName: 'SUP', cls: 'footnote-ref', parentElement: bodyP };
  const spanWrap: FakeNode = { tagName: 'SPAN', cls: 'footnote-marker', parentElement: supRef };
  assert.equal(isInlineFootnoteWrapperTag('SUP'), true);
  assert.equal(isInlineFootnoteWrapperTag('span'), true);
  assert.equal(isInlineFootnoteWrapperTag('aside'), false);
  assert.equal(isInlineFootnoteWrapperTag('P'), false);
  assert.equal(findNonInlineAncestor(supRef), bodyP);
  assert.equal(findNonInlineAncestor(spanWrap), bodyP);

  const asideNote: FakeNode = { tagName: 'ASIDE', cls: 'footnote', parentElement: null };
  const noteP: FakeNode = { tagName: 'P', cls: '', parentElement: asideNote };
  const noteSpan: FakeNode = { tagName: 'SPAN', cls: '', parentElement: noteP };
  assert.equal(findNonInlineAncestor(noteSpan), noteP);
  assert.equal(findNonInlineAncestor(asideNote), asideNote);
});

test('shouldUnwrapLeakedFormattingRun catches unclosed sup/small runs wrapping story prose while preserving footnotes', () => {
  assert.equal(shouldUnwrapLeakedFormattingRun('sup', 1, 95, false), true);
  assert.equal(shouldUnwrapLeakedFormattingRun('small', 4, 140, false), true);
  assert.equal(shouldUnwrapLeakedFormattingRun('small', 2, 42, true), false);
  assert.equal(shouldUnwrapLeakedFormattingRun('sup', 1, 3, false), false);
});

test('isLikelyFootnoteBacklink distinguishes return arrows from forward footnote markers', () => {
  assert.equal(isLikelyFootnoteBacklink('', '↩', 'fnref1', true, true), true);
  assert.equal(isLikelyFootnoteBacklink('doc-backlink', '↑', 'p_42', true, true), true);
  assert.equal(isLikelyFootnoteBacklink('', '↩', 'ch98_note_1', true, false), true);
  assert.equal(isLikelyFootnoteBacklink('', '1', 'fnref1', true, true), true);
  assert.equal(isLikelyFootnoteBacklink('', '1', 'fn1', false, false), false);
  assert.equal(isLikelyFootnoteReference('', '↩', 'fnref1'), false);
  assert.equal(isLikelyFootnoteReference('backlink', '1', 'p12'), false);
  assert.equal(isLikelyFootnoteReference('', '1', 'note_ref_2'), false);
});

test('extractSameChapterFragment handles bare hashes, encoded filenames, and rejects external/other chapters', () => {
  const cur = '/book/s-1/OEBPS/Text/Chapter 98.xhtml';
  assert.equal(extractSameChapterFragment('#fnref1', cur), 'fnref1');
  assert.equal(extractSameChapterFragment('Chapter%2098.xhtml#fnref2', cur), 'fnref2');
  assert.equal(extractSameChapterFragment('./OEBPS/Text/Chapter 98.xhtml#ref_3', cur), 'ref_3');
  assert.equal(extractSameChapterFragment('Chapter99.xhtml#fnref1', cur), null);
  assert.equal(extractSameChapterFragment('https://example.com/page#fn1', cur), null);
  assert.equal(extractSameChapterFragment('#', cur), null);
});

test('shouldTagAlignBody preserves centered, right-aligned, and heading blocks while tagging body-matching prose', () => {
  assert.equal(shouldTagAlignBody('left', 'left', false), true);
  assert.equal(shouldTagAlignBody('start', 'left', false), true);
  assert.equal(shouldTagAlignBody('justify', 'justify', false), true);
  assert.equal(shouldTagAlignBody('center', 'left', false), false);
  assert.equal(shouldTagAlignBody('right', 'left', false), false);
  assert.equal(shouldTagAlignBody('end', 'justify', false), false);
  assert.equal(shouldTagAlignBody('left', 'left', true), false);
  assert.equal(shouldTagAlignBody('', 'left', false), true);
  assert.equal(shouldTagAlignBody('left', '', false), true);
  assert.equal(shouldTagAlignBody('center', '', false), false);
});

test('buildProseFontOverrideCss targets prose only and preserves headings when a non-default font is chosen', () => {
  assert.equal(buildProseFontOverrideCss(true), '');
  const css = buildProseFontOverrideCss(false);
  assert.ok(css.includes('html body #bf-reader-content p'));
  assert.ok(css.includes('html body #bf-reader-content li'));
  assert.ok(css.includes('html body #bf-reader-content dd'));
  assert.ok(css.includes('html body #bf-reader-content dt'));
  assert.ok(css.includes('html body #bf-reader-content td'));
  assert.ok(css.includes('html body #bf-reader-content blockquote'));
  assert.ok(css.includes(LEAF_PROSE_DIV_SELECTOR));
  assert.ok(css.includes('font-family: var(--bf-font-family) !important;'));
  const withoutNegatedHas = css.replace(/:not\(:has\([^)]*\)\)/g, '');
  assert.ok(!withoutNegatedHas.includes('h1'));
  assert.ok(!withoutNegatedHas.includes('h2'));
});

test('buildHyphenationCssRules forces prose hyphenation with !important while protecting code and terminal classes', () => {
  const on = buildHyphenationCssRules(true);
  assert.ok(on.includes('hyphens: auto !important;'));
  assert.ok(on.includes('-webkit-hyphens: auto !important;'));
  assert.ok(on.includes(':not(pre):not(code):not(.mono):not(.bx-terminal):not(.pl-mono):not(.chatlog)'));
  assert.ok(on.includes(':is(pre, code, .mono, .bx-terminal, .pl-mono, .chatlog)'));
  assert.ok(on.includes('hyphens: none !important;'));

  const off = buildHyphenationCssRules(false);
  assert.ok(off.includes('hyphens: none !important;'));
  assert.ok(off.includes('-webkit-hyphens: none !important;'));
});

test('buildFontRoleOverrideCss emits one scoped rule per role for replace, body, and keep modes', () => {
  // With EPUB Default body, keep emits nothing
  assert.equal(
    buildFontRoleOverrideCss(
      [
        {
          familyKey: 'jetbrains mono',
          selectors: ['.mono', '.bx-terminal'],
          mode: 'keep',
          originalFontFamilyCss: "'JetBrains Mono', monospace",
        },
      ],
      true,
      "'Open Sans', sans-serif"
    ),
    ''
  );

  // With chosen body font, keep preserves non-body roles while skipping body role
  const keptCss = buildFontRoleOverrideCss(
    [
      {
        familyKey: 'open sans',
        selectors: ['body', 'p'],
        mode: 'keep',
        originalFontFamilyCss: "'Open Sans', sans-serif",
        isBodyRole: true,
      },
      {
        familyKey: 'jetbrains mono',
        selectors: ['.mono', '.bx-terminal'],
        mode: 'keep',
        originalFontFamilyCss: "'JetBrains Mono', monospace",
      },
    ],
    false
  );
  assert.ok(!keptCss.includes("'Open Sans'"));
  assert.ok(keptCss.includes('html body #bf-reader-content .mono,'));
  assert.ok(keptCss.includes('html body #bf-reader-content .bx-terminal {'));
  assert.ok(keptCss.includes("font-family: 'JetBrains Mono', monospace !important;"));

  // Replace and map-to-body work cleanly and sanitize unsafe selectors/values
  const mappedCss = buildFontRoleOverrideCss(
    [
      {
        familyKey: 'patrick hand',
        selectors: ['.scrawl', ':root', 'html', '.bad}body{color:red'],
        mode: 'replace',
        fontFamilyCss: "'Literata', serif;</style>",
      },
      {
        familyKey: 'gothic a1',
        selectors: ['.ko', '.dossier'],
        mode: 'body',
      },
    ],
    false
  );
  assert.ok(mappedCss.includes("font-family: 'Literata', serif !important;"));
  assert.ok(!mappedCss.includes(':root'));
  assert.ok(!mappedCss.includes('</style'));
  assert.ok(!mappedCss.includes('color:red'));
  assert.ok(mappedCss.includes('html body #bf-reader-content .ko,'));
  assert.ok(mappedCss.includes('font-family: var(--bf-font-family) !important;'));

  // Map-to-body under EPUB Default uses detected publisher body font fallback
  const bodyFallbackCss = buildFontRoleOverrideCss(
    [{ familyKey: 'patrick hand', selectors: ['.scrawl'], mode: 'body' }],
    true,
    "'Open Sans', sans-serif"
  );
  assert.ok(bodyFallbackCss.includes("font-family: 'Open Sans', sans-serif !important;"));
});

test('buildFontRoleOverrideCss emits body rules before specific roles, excludes claimed selectors, and scopes qualified html/body prefixes', () => {
  // Specific heading and ornament roles appear AFTER the body role even when listed first in stylesheet order.
  const css = buildFontRoleOverrideCss(
    [
      {
        familyKey: 'foglihtenno07',
        selectors: ['h1.chapter-heading', '.chapter-number'],
        mode: 'keep',
        originalFontFamilyCss: "'FoglihtenNo07', serif",
      },
      {
        familyKey: 'lotm ornament',
        selectors: ['h1.chapter-heading .ornament', 'p.chapter-end'],
        mode: 'keep',
        originalFontFamilyCss: "'LOTM Ornament', serif",
      },
      {
        familyKey: 'lotm cinzel',
        selectors: ['body.titlepage p.byline', 'html.calibre body.calibre1'],
        mode: 'replace',
        fontFamilyCss: "'Lora', serif",
      },
      {
        familyKey: 'body prose',
        selectors: ['body', 'p.chapter-end', '.calibre'],
        mode: 'replace',
        fontFamilyCss: "'Literata', serif",
        isBodyRole: true,
      },
    ],
    false
  );

  // Body role emits first and drops p.chapter-end because it is claimed by LOTM Ornament.
  const bodyIdx = css.indexOf("'Literata'");
  const headingIdx = css.indexOf("'FoglihtenNo07'");
  const ornamentIdx = css.indexOf("'LOTM Ornament'");
  const cinzelIdx = css.indexOf("'Lora'");
  assert.ok(bodyIdx >= 0 && headingIdx > bodyIdx && ornamentIdx > bodyIdx && cinzelIdx > bodyIdx);

  const bodyBlock = css.slice(0, headingIdx);
  assert.ok(!bodyBlock.includes('p.chapter-end'));
  assert.ok(bodyBlock.includes('html body #bf-reader-content .calibre'));

  // Qualified root selectors keep #bf-reader-content inside <body> rather than nesting body inside #bf-reader-content.
  assert.ok(css.includes('html body.titlepage #bf-reader-content p.byline'));
  assert.ok(css.includes('html.calibre body.calibre1 #bf-reader-content'));
  assert.ok(!css.includes('#bf-reader-content body.titlepage'));
  assert.ok(!css.includes('#bf-reader-content html.calibre'));
});

test('TYP-2: splitBionicToken and isFirstWordToken support Unicode scripts and combining marks', () => {
  // Latin with leading quote & punctuation
  assert.deepEqual(splitBionicToken('“Reading,”'), { lead: '“', bold: 'Read', rest: 'ing,”' });
  // Cyrillic
  assert.deepEqual(splitBionicToken('«Привет»'), { lead: '«', bold: 'При', rest: 'вет»' });
  // Greek
  assert.deepEqual(splitBionicToken('αλήθεια'), { lead: '', bold: 'αλήθ', rest: 'εια' });
  // NFD combining acute accent must stay attached to its base letter
  const nfd = 'e\u0301cole'; // 5 grapheme clusters (é, c, o, l, e)
  assert.deepEqual(splitBionicToken(nfd), { lead: '', bold: 'e\u0301co', rest: 'le' });
  // Single letter or punctuation-only skipped
  assert.equal(splitBionicToken('I'), null);
  assert.equal(splitBionicToken('—'), null);
  // First-word detection across scripts
  assert.equal(isFirstWordToken('Привет'), true);
  assert.equal(isFirstWordToken('αλήθεια'), true);
  assert.equal(isFirstWordToken('日本語'), true);
  assert.equal(isFirstWordToken('42'), true);
  assert.equal(isFirstWordToken('“…”'), false);
});

test('R-03/R-06/R-13/R-24/R-27 regressions: excludes, multiplicative scaling, footnotes, small notices, and Roboto italic weight', () => {
  // R-03: structured containers excluded from leaf prose div selector
  for (const token of ['.sys', '.note', '.box', '.card', '.epigraph', '.caption', '.chatlog', '.mono', '.bx-terminal', '.pl-mono']) {
    assert.ok(LEAF_PROSE_DIV_SELECTOR.includes(token), `Missing ${token} in LEAF_PROSE_DIV_SELECTOR`);
  }

  // R-06: multiplicative scaling keeps heading-to-body ratio intact
  const ratio = computeFontScaleRatio(24, 16, 1.0, 1.0);
  assert.equal(ratio, 1.5);
  assert.equal(computeScaledFontSizePx(16, ratio, 1.0, 1.0), 24);
  assert.equal(computeScaledFontSizePx(24, ratio, 1.0, 1.0), 36);

  // R-13: circled numerals, pointing-left backlink, and bare-digit TOC rejection without sup
  assert.equal(isLikelyFootnoteReference('', '①', 'n1'), true);
  assert.equal(isLikelyFootnoteReference('', '❶', 'n1'), true);
  assert.equal(isLikelyFootnoteBacklink('', '☜', 'fn1', true, true), true);
  assert.equal(isLikelyFootnoteReference('', '1', 'sec_1', false), false);
  assert.equal(isLikelyFootnoteReference('', '1', 'sec_1', true), true);

  // R-24: 3-paragraph <small> legal notice is preserved; >= 4-paragraph leaked run is unwrapped
  assert.equal(shouldUnwrapLeakedFormattingRun('small', 3, 180, false), false);
  assert.equal(shouldUnwrapLeakedFormattingRun('small', 4, 120, false), true);

  // R-27: Roboto italic avoids static weight 500
  assert.equal(snapStaticFontWeight(500, [400, 500, 700], true, "'Roboto', sans-serif"), 400);
  assert.equal(snapStaticFontWeight(500, [400, 500, 700], false, "'Roboto', sans-serif"), 500);
  assert.equal(snapStaticFontWeight(500, [400, 500, 700], true, "'Literata', serif"), 500);
});







