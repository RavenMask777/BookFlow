import test from 'node:test';
import assert from 'node:assert/strict';
import {
  MAX_SINGLE_COLUMN_WIDTH_PX,
  TWO_COLUMN_MIN_COL_WIDTH_PX,
  TWO_COLUMN_MIN_VIEWPORT_PX,
  buildRootHtmlLayoutCss,
  clampPageIndex,
  computeAnchoredVerticalScrollY,
  computeColumnEndSpacerLeftPx,
  computeColumnLayoutSpec,
  computeColumnPageCount,
  buildCondenseCounterScaleCss,
  buildTextOnlyCondenseCss,
  computeCondenseLayoutSpec,
  computeControlledPageBreaks,
  computeRestoredVerticalScrollY,
  computeScaledColumnScrollWidth,
  escapeCssString,
  findPageIndexForBreakOffset,
  formatCrispTranslateY,
  isStaleSession,
  normalizeSelectionRect,
  resolveAsyncRemeasureParams,
  shouldPreserveEndOnReflow,
  snapCssOffsetToPhysicalPixel,
} from './paginationMath';

test('computeColumnPageCount respects sub-pixel tolerance', () => {
  assert.equal(computeColumnPageCount(360, 360), 1);
  assert.equal(computeColumnPageCount(361, 360), 1);
  assert.equal(computeColumnPageCount(720, 360), 2);
  assert.equal(computeColumnPageCount(1080, 360), 3);
});

test('computeControlledPageBreaks avoids slicing lines across viewport boundary', () => {
  const lines = [
    { top: 10, bottom: 30 },
    { top: 40, bottom: 60 },
    { top: 90, bottom: 115 }, // Crosses viewportHeight = 100
    { top: 120, bottom: 145 },
    { top: 180, bottom: 215 }, // Crosses 90 + 100 = 190
  ];
  const breaks = computeControlledPageBreaks(lines, 100, 240);
  assert.deepEqual(breaks, [0, 90, 180]);
});

test('computeControlledPageBreaks always advances on oversized block without infinite loop', () => {
  const lines = [
    { top: 2, bottom: 320 }, // Single oversized image/table taller than 100px viewport
  ];
  const breaks = computeControlledPageBreaks(lines, 100, 340);
  assert.deepEqual(breaks, [0, 100, 200, 300]);
});

test('isStaleSession rejects mismatched or empty session IDs', () => {
  assert.equal(isStaleSession('sess-1', 'sess-1'), false);
  assert.equal(isStaleSession('sess-1', 'sess-2'), true);
  assert.equal(isStaleSession('sess-1', ''), true);
  assert.equal(isStaleSession('', 'sess-1'), true);
});

test('clampPageIndex and escapeCssString stay within bounds', () => {
  assert.equal(clampPageIndex(-3, 5), 0);
  assert.equal(clampPageIndex(9, 5), 4);
  assert.equal(clampPageIndex(Number.NaN, 5), 0);
  assert.equal(escapeCssString("O'Reilly\\Mono"), "O\\'Reilly\\\\Mono");
});

test('computeControlledPageBreaks slices tall blocks mid-chapter without skipping pages', () => {
  const lines = [
    { top: 10, bottom: 30 },
    { top: 90, bottom: 350 }, // 260px image/table starting mid-page inside 100px viewport
    { top: 360, bottom: 380 },
  ];
  assert.deepEqual(computeControlledPageBreaks(lines, 100, 390), [0, 90, 190, 290]);
  assert.deepEqual(computeControlledPageBreaks(lines, 100, 450), [0, 90, 190, 290, 390]);
});

test('computeControlledPageBreaks fuzzer preserves monotonic invariants across 500 random layouts', () => {
  let seed = 0x9e3779b9;
  function nextRand(): number {
    seed = (seed * 1664525 + 1013904223) >>> 0;
    return seed / 0x100000000;
  }

  for (let trial = 0; trial < 500; trial++) {
    const vh = Math.floor(240 + nextRand() * 900);
    const blockCount = 1 + Math.floor(nextRand() * 180);
    const lines: Array<{ top: number; bottom: number }> = [];
    let y = 0;
    for (let i = 0; i < blockCount; i++) {
      y += Math.floor(nextRand() * 12);
      const h = nextRand() < 0.05 ? Math.floor(vh * (1.2 + nextRand() * 2.5)) : Math.floor(14 + nextRand() * 60);
      lines.push({ top: y, bottom: y + h });
      y += h;
    }
    const totalH = Math.max(vh, y + Math.floor(nextRand() * 40));
    // Mix in unsorted/edge noise occasionally
    if (trial % 7 === 0 && lines.length > 3) {
      const tmp = lines[1];
      lines[1] = lines[2];
      lines[2] = tmp;
    }
    const breaks = computeControlledPageBreaks(lines, vh, totalH);
    assert.equal(breaks[0], 0);
    for (let i = 1; i < breaks.length; i++) {
      assert.ok(breaks[i] > breaks[i - 1], `Non-monotonic break at trial ${trial}: ${breaks}`);
      assert.ok(breaks[i] < totalH, `Break past totalHeight at trial ${trial}`);
    }
    // Every normal line shorter than vh - 8 must fit completely inside some page [b_k, b_k + vh]
    for (const box of lines) {
      const boxH = box.bottom - box.top;
      if (boxH <= vh - 8 && box.bottom <= totalH) {
        const covered = breaks.some((b) => box.top >= b - 1 && box.bottom <= b + vh + 1);
        assert.ok(covered, `Line [${box.top}, ${box.bottom}] clipped in vh=${vh} at trial ${trial}`);
      }
    }
  }
});

test('computeControlledPageBreaks processes 100,000 lines under strict CPU budget', () => {
  const lines: Array<{ top: number; bottom: number }> = [];
  let y = 0;
  for (let i = 0; i < 100_000; i++) {
    lines.push({ top: y, bottom: y + 22 });
    y += 26;
  }
  const t0 = performance.now();
  const breaks = computeControlledPageBreaks(lines, 780, y + 100);
  const elapsedMs = performance.now() - t0;
  assert.ok(breaks.length > 3000, `Expected >3000 breaks, got ${breaks.length}`);
  assert.ok(elapsedMs < 250, `Expected <250ms for 100k lines, took ${elapsedMs.toFixed(2)}ms`);
});

test('computeColumnLayoutSpec forces single column on phones even when twoColumnOnWide is enabled', () => {
  const phone = computeColumnLayoutSpec({
    viewportWidthPx: 393,
    marginLeftPx: 16,
    marginRightPx: 32,
    twoColumnOnWide: true,
  });
  assert.equal(phone.columnsPerViewport, 1);
  assert.equal(phone.columnWidthPx, 345);
  assert.equal(phone.columnGapPx, 48);
  assert.equal(16 + phone.columnWidthPx + phone.columnGapPx, 393 + 16);

  const tablet = computeColumnLayoutSpec({
    viewportWidthPx: 800,
    marginLeftPx: 24,
    marginRightPx: 24,
    twoColumnOnWide: true,
  });
  assert.equal(tablet.columnsPerViewport, 2);
  assert.equal(tablet.columnWidthPx, 352);
  assert.equal(tablet.columnGapPx, 48);
  assert.equal(24 + tablet.columnWidthPx * 2 + tablet.columnGapPx + 24, 800);
});

test('computeColumnLayoutSpec preserves fractional viewport stride without cumulative column drift', () => {
  // 1080px display at 2.75x density => 392.72727 CSS px
  const vw = 1080 / 2.75;
  const spec = computeColumnLayoutSpec({
    viewportWidthPx: vw,
    marginLeftPx: 24,
    marginRightPx: 24,
    twoColumnOnWide: false,
  });
  const columnStride = spec.columnWidthPx + spec.columnGapPx;
  assert.ok(Math.abs(columnStride - vw) < 0.002, `Expected stride ${columnStride} ~= ${vw}`);
  // After 18 pages, cumulative drift must remain sub-pixel (< 0.05 CSS px)
  assert.ok(Math.abs(17 * columnStride - 17 * vw) < 0.05);
});

test('computeColumnEndSpacerLeftPx aligns scrollWidth to full page multiples and preserves end on reflow', () => {
  const vw = 392.727;
  const left = computeColumnEndSpacerLeftPx(18, vw);
  // Spacer is 1px wide positioned so left + 1 === 18 * vw
  assert.ok(Math.abs(left + 1 - 18 * vw) < 0.002);
  assert.equal(computeColumnEndSpacerLeftPx(1, 360), 359);

  assert.equal(shouldPreserveEndOnReflow(true, false), true);
  assert.equal(shouldPreserveEndOnReflow(true, true), false);
  assert.equal(shouldPreserveEndOnReflow(false, false), false);
});

test('computeRestoredVerticalScrollY preserves anchor delta and scroll ratio without jumping to top', () => {
  // Never jumps back to 0 when scrolled down
  assert.equal(
    computeRestoredVerticalScrollY({
      oldScrollY: 2400,
      oldMaxScroll: 5000,
      newMaxScroll: 4800,
      anchorDeltaPx: 36,
    }),
    2436
  );

  // Ratio fallback when anchorDeltaPx is unavailable
  assert.equal(
    computeRestoredVerticalScrollY({
      oldScrollY: 2500,
      oldMaxScroll: 5000,
      newMaxScroll: 6000,
    }),
    3000
  );

  // Clamps to valid range cleanly
  assert.equal(
    computeRestoredVerticalScrollY({
      oldScrollY: 0,
      oldMaxScroll: 5000,
      newMaxScroll: 4500,
      anchorDeltaPx: 20,
    }),
    0
  );
  assert.equal(
    computeRestoredVerticalScrollY({
      oldScrollY: 4950,
      oldMaxScroll: 5000,
      newMaxScroll: 4200,
      anchorDeltaPx: 50,
    }),
    4200
  );
});

test('normalizeSelectionRect clamps coordinates into [0, 1] viewport ratios', () => {
  const norm = normalizeSelectionRect(
    { left: 72, top: 320, right: 288, bottom: 384 },
    360,
    800
  );
  assert.equal(norm.left, 0.2);
  assert.equal(norm.top, 0.4);
  assert.equal(norm.right, 0.8);
  assert.equal(norm.bottom, 0.48);

  const clamped = normalizeSelectionRect(
    { left: -40, top: 900, right: 500, bottom: 950 },
    360,
    800
  );
  assert.deepEqual(clamped, { left: 0, top: 1, right: 1, bottom: 1 });
});

test('snapCssOffsetToPhysicalPixel and formatCrispTranslateY align offsets to physical device pixels', () => {
  assert.equal(snapCssOffsetToPhysicalPixel(0, 2.75), 0);
  assert.equal(snapCssOffsetToPhysicalPixel(Number.NaN, 2.75), 0);
  assert.equal(snapCssOffsetToPhysicalPixel(120.4, 1), 120);
  assert.equal(snapCssOffsetToPhysicalPixel(120.26, 2), 120.5);

  // At 2.75x Android DPR, 100.1px snaps to exact multiple of 1/2.75 (275/2.75=100 vs 276/2.75=100.3636)
  const snapped275 = snapCssOffsetToPhysicalPixel(100.35, 2.75);
  assert.ok(Math.abs(snapped275 * 2.75 - Math.round(snapped275 * 2.75)) < 0.002);

  assert.equal(formatCrispTranslateY(0, 2.75), 'none');
  assert.equal(formatCrispTranslateY(-12, 2.75), 'none');
  const transform2625 = formatCrispTranslateY(540.3, 2.625);
  assert.ok(transform2625.startsWith('translateY(-'));
  const extracted = Number.parseFloat(transform2625.slice('translateY(-'.length, -3));
  assert.ok(Math.abs(extracted * 2.625 - Math.round(extracted * 2.625)) < 0.002);
});

test('toggling scaleMarginsWithFont on page 7 of a 19-page chapter keeps page index and first visible text unchanged', () => {
  const vh = 800;
  const pageCount = 19;
  const blockH = 40;
  const blocksPerPage = vh / blockH; // 20 blocks/page -> 380 blocks total
  const makeBlocks = (marginPx: number) =>
    Array.from({ length: pageCount * blocksPerPage }, (_, idx) => ({
      text: idx === 6 * blocksPerPage ? 'Should... I open it...?' : `Paragraph ${idx + 1}`,
      docTop: marginPx + idx * blockH,
      docBottom: marginPx + (idx + 1) * blockH,
    }));

  const firstVisibleTextAt = (blocks: ReturnType<typeof makeBlocks>, scrollY: number, minY: number) =>
    blocks.find((b) => b.docBottom - scrollY > minY && b.docTop - scrollY < vh - 4)?.text ?? '';

  // Start on page 7 of 19 (0-based index 6) with scaleMarginsWithFont = true (19px margin at 0.8x)
  let scaleOn = true;
  let marginPx = 19;
  let blocks = makeBlocks(marginPx);
  let scrollY = 6 * vh;
  const initialPage = clampPageIndex(Math.round(scrollY / vh), pageCount);
  const initialFirstText = firstVisibleTextAt(blocks, scrollY, marginPx + 4);
  assert.equal(initialPage, 6);
  assert.equal(initialFirstText, 'Should... I open it...?');

  // Toggle repeatedly 10 times between 19px (ON) and 24px (OFF)
  for (let i = 0; i < 10; i++) {
    const preAnchor = blocks.find((b) => b.docBottom - scrollY > marginPx + 4)!;
    const preAnchorTop = preAnchor.docTop - scrollY;
    const preMaxScroll = blocks.length * blockH + marginPx * 2 - vh;

    // Apply margin change
    scaleOn = !scaleOn;
    marginPx = scaleOn ? 19 : 24;
    blocks = makeBlocks(marginPx);
    const postAnchor = blocks.find((b) => b.text === preAnchor.text)!;
    const postMaxScroll = blocks.length * blockH + marginPx * 2 - vh;

    // Step 1: applyStyle restores exact pre-style anchor delta
    const anchorDeltaPx = postAnchor.docTop - scrollY - preAnchorTop;
    scrollY = computeRestoredVerticalScrollY({
      oldScrollY: scrollY,
      oldMaxScroll: preMaxScroll,
      newMaxScroll: postMaxScroll,
      anchorDeltaPx,
    });

    // Step 2: onLayoutMeasured replays goToAnchor(..., align: 'start') with preserved top
    scrollY = computeAnchoredVerticalScrollY({
      currentScrollY: scrollY,
      elementTopPx: postAnchor.docTop - scrollY,
      desiredTopPx: preAnchorTop,
      maxScrollY: postMaxScroll,
    });

    const pageAfter = clampPageIndex(Math.round(scrollY / vh), pageCount);
    const firstTextAfter = firstVisibleTextAt(blocks, scrollY, marginPx + 4);
    assert.equal(pageAfter, 6, `toggle #${i + 1} shifted page index`);
    assert.equal(firstTextAfter, initialFirstText, `toggle #${i + 1} shifted first visible text`);
  }

  // Also verify controlled paged mode (19-page break list) keeps page 7 (index 6) across margin changes
  const breaksScaledOn = Array.from({ length: pageCount }, (_, i) => i * (vh - 19 * 2));
  const breaksScaledOff = Array.from({ length: pageCount }, (_, i) => i * (vh - 24 * 2));
  const anchorOffsetOn = breaksScaledOn[6] + 10;
  assert.equal(findPageIndexForBreakOffset(breaksScaledOn, anchorOffsetOn), 6);
  // Shift proportional offset as margins grow from 19px -> 24px (line break shifts into page 6)
  const anchorOffsetOff = breaksScaledOff[6] + 10;
  assert.equal(findPageIndexForBreakOffset(breaksScaledOff, anchorOffsetOff), 6);
});

test('computeCondenseLayoutSpec widens layout box, preserves visual margins, clamps range, and counter-scales media', () => {
  const neutral = computeCondenseLayoutSpec({
    condensePercent: 100,
    viewportWidthPx: 400,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 352,
    columnGapPx: 48,
    isColumnPaged: true,
  });
  assert.equal(neutral.active, false);
  assert.equal(neutral.scale, 1);
  assert.equal(neutral.wrapperWidthPct, 100);
  assert.equal(neutral.layoutContainerWidthPx, 400);
  assert.equal(neutral.layoutColumnWidthPx, 352);
  assert.equal(neutral.layoutColumnGapPx, 48);
  assert.equal(neutral.mediaMaxWidthCss, '100%');

  // 90% condense => container width expands to vw/0.9 so Chromium never shrinks column-width to auto!
  const condensed = computeCondenseLayoutSpec({
    condensePercent: 90,
    viewportWidthPx: 400,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 352,
    columnGapPx: 48,
    isColumnPaged: true,
  });
  assert.equal(condensed.active, true);
  assert.equal(condensed.scale, 0.9);
  assert.ok(Math.abs(condensed.wrapperWidthPct - 111.1111) < 0.01);
  assert.ok(Math.abs(condensed.layoutContainerWidthPx * condensed.scale - 400) < 0.05);
  assert.ok(Math.abs(
    (condensed.layoutContainerWidthPx - condensed.layoutPaddingLeftPx - condensed.layoutPaddingRightPx)
    - condensed.layoutColumnWidthPx
  ) < 0.05);
  assert.ok(Math.abs(condensed.layoutPaddingLeftPx * condensed.scale - 24) < 0.05);
  assert.ok(Math.abs(condensed.layoutPaddingRightPx * condensed.scale - 24) < 0.05);
  assert.ok(Math.abs((condensed.layoutColumnWidthPx + condensed.layoutColumnGapPx) * condensed.scale - 400) < 0.05);
  assert.equal(condensed.mediaMaxWidthCss, '90.0000%');

  // Vertical scroll clamps media max-width to scale*100% when condensing so counter-scaled images never overflow
  const verticalCondensed = computeCondenseLayoutSpec({
    condensePercent: 80,
    viewportWidthPx: 400,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 352,
    columnGapPx: 48,
    isColumnPaged: false,
  });
  assert.equal(verticalCondensed.mediaMaxWidthCss, '80.0000%');

  // Expand (>100%) shrinks layout column and keeps media max-width at 100% of the smaller layout column
  const expanded = computeCondenseLayoutSpec({
    condensePercent: 120,
    viewportWidthPx: 400,
    marginLeftPx: 24,
    marginRightPx: 24,
    columnWidthPx: 352,
    columnGapPx: 48,
    isColumnPaged: true,
  });
  assert.equal(expanded.condensePercent, 120);
  assert.equal(expanded.scale, 1.2);
  assert.ok(expanded.layoutColumnWidthPx < 352);
  assert.ok(Math.abs(expanded.layoutContainerWidthPx * expanded.scale - 400) < 0.05);
  assert.equal(expanded.mediaMaxWidthCss, '100%');

  // Clamping & 5% rounding
  assert.equal(computeCondenseLayoutSpec({ condensePercent: 50, marginLeftPx: 24, marginRightPx: 24, columnWidthPx: 352, columnGapPx: 48, isColumnPaged: false }).condensePercent, 75);
  assert.equal(computeCondenseLayoutSpec({ condensePercent: 180, marginLeftPx: 24, marginRightPx: 24, columnWidthPx: 352, columnGapPx: 48, isColumnPaged: false }).condensePercent, 125);
  assert.equal(computeCondenseLayoutSpec({ condensePercent: 88, marginLeftPx: 24, marginRightPx: 24, columnWidthPx: 352, columnGapPx: 48, isColumnPaged: false }).condensePercent, 90);
});

test('buildCondenseCounterScaleCss emits text-only Condense CSS without touching images, SVGs, or wrapper', () => {
  const neutral = computeCondenseLayoutSpec({
    condensePercent: 100,
    viewportWidthPx: 360,
    marginLeftPx: 20,
    marginRightPx: 20,
    columnWidthPx: 320,
    columnGapPx: 40,
    isColumnPaged: true,
  });
  assert.equal(buildCondenseCounterScaleCss(neutral, true), '');

  const condensed = computeCondenseLayoutSpec({
    condensePercent: 80,
    viewportWidthPx: 360,
    marginLeftPx: 20,
    marginRightPx: 20,
    columnWidthPx: 320,
    columnGapPx: 40,
    isColumnPaged: true,
  });
  const css = buildCondenseCounterScaleCss(condensed, true);
  assert.ok(css.includes('#bf-reader-content [data-bf-tc]{'), 'targets leaf text blocks only');
  assert.ok(css.includes('transform:scaleX(0.8000)!important'), 'applies condense scaleX directly to text blocks');
  assert.ok(css.includes('transform-origin:left top!important'), 'scales from left top to keep margins exact');
  assert.ok(css.includes('width:calc((100% - var(--bf-mx,0px)) * 1.2500)!important'), 'widens text block pre-scale width');
  assert.ok(css.includes('margin-left:var(--bf-ml,0px)!important'), 'locks left margin so stylesheet margin-left:auto cannot shove blocks right');
  assert.ok(css.includes('margin-right:calc(var(--bf-mr,0px) - (100% - var(--bf-mx,0px)) * 0.2500)!important'), 'compensates right margin so layout width stays 100%');
  for (const forbidden of ['img', 'svg', 'picture', 'table', 'min-width:0', 'bf-is-cover', 'data-bf-r-anc', 'data-bf-l-anc']) {
    assert.ok(!css.includes(forbidden), `text-only condense CSS must not touch ${forbidden}`);
  }

  const expanded = computeCondenseLayoutSpec({
    condensePercent: 125,
    viewportWidthPx: 360,
    marginLeftPx: 20,
    marginRightPx: 20,
    columnWidthPx: 320,
    columnGapPx: 40,
    isColumnPaged: true,
  });
  const cssExp = buildCondenseCounterScaleCss(expanded, true);
  assert.ok(cssExp.includes('transform:scaleX(1.2500)!important'), 'expands leaf text blocks cleanly');
  assert.ok(cssExp.includes('width:calc((100% - var(--bf-mx,0px)) * 0.8000)!important'), 'narrows pre-scale width for expansion');
  assert.ok(cssExp.includes('-0.2000'), 'compensates positive right margin for expansion');
  assert.ok(!cssExp.includes('break-inside:avoid'), 'vertical/default mode does not force break-inside:avoid');

  const pagedCss = buildTextOnlyCondenseCss(condensed, true);
  assert.ok(pagedCss.includes('break-inside:avoid;-webkit-column-break-inside:avoid;'), 'paged mode keeps condensed blocks intact to prevent Blink column-2 transform shift');
});

test('computeScaledColumnScrollWidth keeps paged column count exact under condense scaling', () => {
  // 10-page chapter on 400px viewport condensed to 80%: raw wrapper.scrollWidth is 10 * (400 / 0.8) = 5000px
  const scaled = computeScaledColumnScrollWidth(5000, 400, 0.8);
  assert.equal(scaled, 4000);
  assert.equal(computeColumnPageCount(scaled, 400), 10);

  // 10-page chapter expanded to 125%: raw wrapper.scrollWidth is 10 * (400 / 1.25) = 3200px
  const scaledExp = computeScaledColumnScrollWidth(3200, 400, 1.25);
  assert.equal(scaledExp, 4000);
  assert.equal(computeColumnPageCount(scaledExp, 400), 10);
});

test('computeColumnLayoutSpec caps oversized margins so content stays inside viewport', () => {
  const spec = computeColumnLayoutSpec({
    viewportWidthPx: 320,
    marginLeftPx: 120,
    marginRightPx: 120,
    twoColumnOnWide: false,
    allowTwoColumn: true,
  });
  assert.equal(spec.columnWidthPx, 120);
  assert.equal(spec.effectiveMarginLeftPx + spec.effectiveMarginRightPx + spec.columnWidthPx, 320);
  assert.equal(spec.columnGapPx, spec.effectiveMarginLeftPx + spec.effectiveMarginRightPx);

  const asym = computeColumnLayoutSpec({
    viewportWidthPx: 300,
    marginLeftPx: 150,
    marginRightPx: 50,
    twoColumnOnWide: false,
    allowTwoColumn: true,
  });
  assert.equal(asym.columnWidthPx, 120);
  assert.equal(asym.effectiveMarginLeftPx + asym.effectiveMarginRightPx + asym.columnWidthPx, 300);
  assert.ok(asym.effectiveMarginLeftPx > asym.effectiveMarginRightPx);
});

test('BUG-13: resolveAsyncRemeasureParams omits currentPage in vertical mode and keeps paged modes unchanged', () => {
  assert.deepEqual(
    resolveAsyncRemeasureParams({
      mode: 'VERTICAL_SCROLL',
      currentPage: 5,
      pendingScrollToEnd: false,
      userMovedSinceLoad: false,
    }),
    {
      requestedPage: undefined,
      scrollToEnd: false,
      preserveVerticalAnchor: true,
    }
  );

  // End-of-chapter reflow preservation still works when user has not moved
  assert.deepEqual(
    resolveAsyncRemeasureParams({
      mode: 'VERTICAL_SCROLL',
      currentPage: 5,
      pendingScrollToEnd: true,
      userMovedSinceLoad: false,
    }),
    {
      requestedPage: Number.MAX_SAFE_INTEGER,
      scrollToEnd: true,
      preserveVerticalAnchor: false,
    }
  );

  // Once user scrolls/touches, end-of-chapter flag does not pull back to end
  assert.deepEqual(
    resolveAsyncRemeasureParams({
      mode: 'VERTICAL_SCROLL',
      currentPage: 5,
      pendingScrollToEnd: true,
      userMovedSinceLoad: true,
    }),
    {
      requestedPage: undefined,
      scrollToEnd: false,
      preserveVerticalAnchor: true,
    }
  );

  // Paged modes remain completely unchanged (still pass currentPage)
  assert.deepEqual(
    resolveAsyncRemeasureParams({
      mode: 'PROTO_A_NATIVE_SCROLL',
      currentPage: 7,
      pendingScrollToEnd: false,
      userMovedSinceLoad: false,
    }),
    {
      requestedPage: 7,
      scrollToEnd: false,
      preserveVerticalAnchor: false,
    }
  );
  assert.deepEqual(
    resolveAsyncRemeasureParams({
      mode: 'PROTO_A_JS_SCROLL',
      currentPage: 3,
      pendingScrollToEnd: false,
      userMovedSinceLoad: true,
    }),
    {
      requestedPage: 3,
      scrollToEnd: false,
      preserveVerticalAnchor: false,
    }
  );
});

test('BUG-13: vertical restore keeps visible text anchor when images load and viewport height changes', () => {
  // Initial layout after restore (e.g. reopen or WebView renderer kill)
  let vh = 800;
  let totalH = 9600;
  const anchorDesiredTop = 40;
  let anchorDocTop = 3640; // Restored paragraph sits 40px below viewport top at scrollY = 3600
  let scrollY = computeAnchoredVerticalScrollY({
    currentScrollY: 0,
    elementTopPx: anchorDocTop,
    desiredTopPx: anchorDesiredTop,
    maxScrollY: totalH - vh,
  });
  let currentPage = clampPageIndex(Math.round(scrollY / vh), Math.max(1, Math.ceil(totalH / vh)));
  assert.equal(scrollY, 3600);
  assert.equal(currentPage, 5); // Rounding 3600 / 800 = 4.5 -> page 5

  // Simulate returning from app switch: images above the anchor finish loading,
  // viewport height changes, and font/transform remeasures fire in sequence.
  const events = [
    { label: 'image 1 loads (+380px) while vh shrinks to 660', imageDeltaPx: 380, nextVh: 660 },
    { label: 'image 2 loads (+260px) while vh grows to 920', imageDeltaPx: 260, nextVh: 920 },
    { label: 'image transform remeasure with vh at 840', imageDeltaPx: 40, nextVh: 840 },
    { label: 'fonts ready remeasure (+120px) with vh at 780', imageDeltaPx: 120, nextVh: 780 },
  ];

  // Contrast: old buggy behavior using currentPage * vh would drift wildly off the anchor
  let buggyScrollY = scrollY;
  let buggyPage = currentPage;
  let buggyAnchorDocTop = anchorDocTop;
  for (const ev of events) {
    buggyAnchorDocTop += ev.imageDeltaPx;
    const buggyTotalH = totalH + (buggyAnchorDocTop - anchorDocTop);
    const buggyPageCount = Math.max(1, Math.ceil(buggyTotalH / ev.nextVh));
    const clampedReq = clampPageIndex(buggyPage, buggyPageCount);
    buggyScrollY = clampedReq * ev.nextVh;
    buggyPage = clampedReq;
  }
  const buggyAnchorViewportTop = buggyAnchorDocTop - buggyScrollY;
  assert.ok(
    Math.abs(buggyAnchorViewportTop - anchorDesiredTop) > 400,
    `Expected legacy currentPage*vh behavior to drift far from anchor, got delta ${buggyAnchorViewportTop - anchorDesiredTop}`
  );

  // Fixed behavior: every async remeasure uses resolveAsyncRemeasureParams and keeps the anchor pinned
  for (const ev of events) {
    anchorDocTop += ev.imageDeltaPx;
    totalH += ev.imageDeltaPx;
    vh = ev.nextVh;

    const params = resolveAsyncRemeasureParams({
      mode: 'VERTICAL_SCROLL',
      currentPage,
      pendingScrollToEnd: false,
      userMovedSinceLoad: false,
    });
    assert.equal(params.requestedPage, undefined, `${ev.label} must not pass requestedPage`);
    assert.equal(params.preserveVerticalAnchor, true, `${ev.label} must preserve vertical anchor`);

    const elementTopBeforeAdjust = anchorDocTop - scrollY;
    scrollY = computeAnchoredVerticalScrollY({
      currentScrollY: scrollY,
      elementTopPx: elementTopBeforeAdjust,
      desiredTopPx: anchorDesiredTop,
      maxScrollY: Math.max(0, totalH - vh),
    });
    currentPage = clampPageIndex(Math.round(scrollY / vh), Math.max(1, Math.ceil(totalH / vh)));

    const anchorViewportTopAfter = anchorDocTop - scrollY;
    assert.equal(
      anchorViewportTopAfter,
      anchorDesiredTop,
      `${ev.label} shifted visible text anchor`
    );
  }
});

test('L-1: single-column reading width is capped and centered on wide tablets and foldables', () => {
  const wideSingle = computeColumnLayoutSpec({
    viewportWidthPx: 1200,
    marginLeftPx: 24,
    marginRightPx: 24,
    twoColumnOnWide: false,
  });
  assert.equal(wideSingle.columnsPerViewport, 1);
  assert.equal(wideSingle.columnWidthPx, MAX_SINGLE_COLUMN_WIDTH_PX);
  assert.equal(wideSingle.effectiveMarginLeftPx, 240);
  assert.equal(wideSingle.effectiveMarginRightPx, 240);
  assert.equal(wideSingle.columnGapPx, 480);
  assert.equal(
    wideSingle.effectiveMarginLeftPx + wideSingle.columnWidthPx + wideSingle.effectiveMarginRightPx,
    1200
  );
  assert.equal(wideSingle.columnWidthPx + wideSingle.columnGapPx, 1200);

  // Vertical scroll disables two-column spread so it stays capped and centered even when twoColumnOnWide is true
  const verticalWide = computeColumnLayoutSpec({
    viewportWidthPx: 1024,
    marginLeftPx: 24,
    marginRightPx: 24,
    twoColumnOnWide: true,
    allowTwoColumn: false,
  });
  assert.equal(verticalWide.columnsPerViewport, 1);
  assert.equal(verticalWide.columnWidthPx, MAX_SINGLE_COLUMN_WIDTH_PX);
  assert.equal(verticalWide.effectiveMarginLeftPx, verticalWide.effectiveMarginRightPx);
  assert.equal(verticalWide.effectiveMarginLeftPx, 152);

  // Asymmetric user margins preserve relative bias while adding equal centering gutters
  const asymmetric = computeColumnLayoutSpec({
    viewportWidthPx: 1000,
    marginLeftPx: 16,
    marginRightPx: 32,
    twoColumnOnWide: false,
  });
  assert.equal(asymmetric.columnWidthPx, MAX_SINGLE_COLUMN_WIDTH_PX);
  assert.equal(asymmetric.effectiveMarginLeftPx, 132);
  assert.equal(asymmetric.effectiveMarginRightPx, 148);
  assert.equal(asymmetric.columnWidthPx + asymmetric.columnGapPx, 1000);

  // Condense scaling preserves centered visual column width and gutters on wide screens
  const condensed = computeCondenseLayoutSpec({
    condensePercent: 80,
    viewportWidthPx: 1200,
    marginLeftPx: wideSingle.effectiveMarginLeftPx,
    marginRightPx: wideSingle.effectiveMarginRightPx,
    columnWidthPx: wideSingle.columnWidthPx,
    columnGapPx: wideSingle.columnGapPx,
    isColumnPaged: true,
  });
  assert.ok(Math.abs(condensed.layoutPaddingLeftPx * condensed.scale - 240) < 0.05);
  assert.ok(Math.abs(condensed.layoutColumnWidthPx * condensed.scale - MAX_SINGLE_COLUMN_WIDTH_PX) < 0.05);
  assert.ok(Math.abs((condensed.layoutColumnWidthPx + condensed.layoutColumnGapPx) * condensed.scale - 1200) < 0.05);
});

test('L-2: two-column spread sweeps 600px to 850px cleanly without cramped columns', () => {
  const widths = [600, 620, 640, 650, 660, 680, 700, 720, 760, 800, 840, 850];
  for (const vw of widths) {
    const spec = computeColumnLayoutSpec({
      viewportWidthPx: vw,
      marginLeftPx: 24,
      marginRightPx: 24,
      twoColumnOnWide: true,
      allowTwoColumn: true,
    });
    if (vw < TWO_COLUMN_MIN_VIEWPORT_PX) {
      assert.equal(spec.columnsPerViewport, 1, `Expected 1 column at vw=${vw}`);
      assert.equal(
        spec.effectiveMarginLeftPx + spec.columnWidthPx + spec.effectiveMarginRightPx,
        vw
      );
      assert.equal(spec.columnWidthPx + spec.columnGapPx, vw);
    } else {
      assert.equal(spec.columnsPerViewport, 2, `Expected 2 columns at vw=${vw}`);
      assert.ok(
        spec.columnWidthPx >= TWO_COLUMN_MIN_COL_WIDTH_PX,
        `Column width ${spec.columnWidthPx} too narrow at vw=${vw}`
      );
      assert.equal(
        spec.effectiveMarginLeftPx + spec.columnWidthPx * 2 + spec.columnGapPx + spec.effectiveMarginRightPx,
        vw
      );
    }
  }

  // Large user margins on a 700px screen fall back cleanly to 1 column instead of skinny spreads
  const crampedMargins = computeColumnLayoutSpec({
    viewportWidthPx: 700,
    marginLeftPx: 64,
    marginRightPx: 64,
    twoColumnOnWide: true,
    allowTwoColumn: true,
  });
  assert.equal(crampedMargins.columnsPerViewport, 1);
  assert.equal(crampedMargins.columnWidthPx, 572);
});

test('v2.21.1 regression: paged root HTML keeps overflow-x:auto!important and touch-action:pan-y!important', () => {
  const pagedPhone = buildRootHtmlLayoutCss(true, 392.727, 872);
  assert.match(pagedPhone, /overflow-x:auto!important/);
  assert.match(pagedPhone, /overflow-y:hidden!important/);
  assert.match(pagedPhone, /touch-action:pan-y!important/);
  assert.doesNotMatch(pagedPhone, /overflow-x:\s*hidden/);
  assert.doesNotMatch(pagedPhone, /overflow-x:\s*clip/);
  assert.match(pagedPhone, /width:392\.727px!important/);
  assert.match(pagedPhone, /height:872px!important/);

  const vertical = buildRootHtmlLayoutCss(false, 412, 915);
  assert.match(vertical, /overflow-y:visible!important/);
  assert.match(vertical, /overflow-x:clip!important/);
  assert.match(vertical, /height:auto!important/);
});
