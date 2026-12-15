import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeFragmentPageIndex,
  computePagedLayoutGeometry,
  computePagedTotalPages,
} from './pagedLayout';
import { sanitizeAndScopeEpubCss, sanitizeRuntimeEmbeddedCss } from './epubCss';

test('pagedLayout single-column geometry keeps stride equal to containerWidth for arbitrary margins', () => {
  for (const width of [360, 393, 411, 412, 768]) {
    for (const [ml, mr] of [
      [8, 8],
      [24, 24],
      [56, 16],
      [64, 64],
    ]) {
      const geo = computePagedLayoutGeometry({
        containerWidth: width,
        containerHeight: 820,
        marginLeft: ml,
        marginRight: mr,
        marginTop: 32,
        marginBottom: 32,
        twoColumnOnWide: false,
      });
      assert.equal(geo.isTwoColumn, false);
      assert.equal(geo.columnWidth + geo.columnGap, width);
    }
  }
});

test('pagedLayout two-column spread fits exactly 2 columns per page without stride drift on odd/even widths', () => {
  for (const width of [900, 1024, 1280, 1440, 1441]) {
    const geo = computePagedLayoutGeometry({
      containerWidth: width,
      containerHeight: 860,
      marginLeft: 32,
      marginRight: 24,
      marginTop: 32,
      marginBottom: 32,
      twoColumnOnWide: true,
    });
    assert.equal(geo.isTwoColumn, true);
    const innerWidth = width - (geo.marginLeft + geo.marginRight);
    const colsPerSpread = Math.floor((innerWidth + geo.columnGap) / (geo.columnWidth + geo.columnGap));
    assert.equal(colsPerSpread, 2, `Expected 2 columns at width=${width}, got ${colsPerSpread}`);
    const usedColWidth = (innerWidth - geo.columnGap) / 2;
    assert.ok(Math.abs(2 * (usedColWidth + geo.columnGap) - width) < 0.01);
  }
});

test('computePagedTotalPages handles 1 page, multi-page minus trailing right margin, and 3-column spread half-page', () => {
  assert.equal(computePagedTotalPages(412, 412), 1);
  // 2 pages where Blink omits trailing right margin (64px) on overflow: 2*412 - 64 = 760
  assert.equal(computePagedTotalPages(760, 412), 2);
  // 2-column spread at 1440px with 3 columns (1.48 spreads) must return 2 spreads, NOT round down to 1!
  assert.equal(computePagedTotalPages(2128, 1440), 2);
  // Page 6/12 geometry without drift
  assert.equal(computePagedTotalPages(12 * 412 - 24, 412), 12);
});

test('computeFragmentPageIndex locates elements inside scrolled multi-column canvas accurately', () => {
  // Suppose we are currently on page 2 (prose shifted left by 2 * 412 = 824 -> proseLeft = -824)
  // An element inside page 5 (x in prose = 2100) is at screen x = 2100 - 824 = 1276
  assert.equal(
    computeFragmentPageIndex({
      elementLeft: 1276,
      proseLeft: -824,
      pageWidth: 412,
      totalPages: 12,
    }),
    5
  );
});

test('epubCss strips root box-model, margins, padding, background, !important & protects dark-mode contrast', () => {
  const raw = `
    html, body {
      margin: 5% !important;
      padding: 0 !important;
      width: 100%;
      max-width: 600px;
      background-color: #ffffff;
      color: #222222;
      font-family: Georgia, serif;
    }
    html, body, div.lead { margin: 12px; color: #333333; }
    p.body-p { font-size: 16px !important; text-indent: 1.5em; text-align: justify; color: #1f2937; }
    p.callout { color: #b91c1c; background-color: #fef2f2; }
  `;

  const scoped = sanitizeAndScopeEpubCss(raw, '', {}, {});
  assert.equal(scoped.css.includes('margin: 5%'), false);
  assert.equal(scoped.css.includes('padding: 0'), false);
  assert.equal(scoped.css.includes('max-width:'), false);
  assert.equal(scoped.css.includes('width:'), false);
  assert.equal(scoped.css.includes('!important'), false);
  assert.equal(scoped.css.includes('Georgia'), true);

  // Runtime dark mode guard removes low-luminance gray/black ink on prose while keeping saturated #b91c1c
  const runtimeDark = sanitizeRuntimeEmbeddedCss(scoped.css, {
    isDarkTheme: true,
    overrideBookColor: false,
  });
  assert.equal(runtimeDark.includes('#222222'), false);
  assert.equal(runtimeDark.includes('#1f2937'), false);
  assert.equal(runtimeDark.includes('#b91c1c'), true);
});
