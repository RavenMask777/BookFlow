#!/usr/bin/env bash
set -euo pipefail

PORT="${BF_SMOKE_PORT:-4179}"
BASE_URL="http://127.0.0.1:${PORT}/smoke/fixture.html"
mkdir -p .playwright-cli

python3 android/reader/runtime-js/smoke/serve.py "$PORT" >/tmp/bf-smoke-server.log 2>&1 &
SERVER_PID=$!

cleanup() {
  playwright-cli close >/dev/null 2>&1 || true
  kill "$SERVER_PID" >/dev/null 2>&1 || true
  wait "$SERVER_PID" >/dev/null 2>&1 || true
}
trap cleanup EXIT

for _ in $(seq 1 30); do
  if grep -q "SMOKE_SERVER_READY" /tmp/bf-smoke-server.log 2>/dev/null; then
    break
  fi
  sleep 0.1
done

playwright-cli open "$BASE_URL" >/dev/null
playwright-cli resize 390 844 >/dev/null

# Wait for runtime ready event & run paged + image + extras smoke assertions
playwright-cli run-code "async (page) => {
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some((e) => e.type === 'ready'), null, { timeout: 10000 });

  const baseStyle = {
    styleVersion: 1,
    mode: 'PROTO_A_NATIVE_SCROLL',
    animationSpeedMs: 250,
    isEpubDefault: false,
    usePublisherStyles: false,
    fontFamilyCss: 'Georgia, serif',
    fontSizePx: 18,
    fontScale: 1,
    fontWeight: 400,
    fontItalic: false,
    fontUnderline: false,
    textShadow: false,
    lineHeight: 1.55,
    paragraphSpacingEm: 0.9,
    letterSpacingEm: 0,
    marginHorizontalPx: 20,
    marginVerticalPx: 24,
    marginLeftPx: 20,
    marginRightPx: 20,
    marginTopPx: 24,
    marginBottomPx: 24,
    textAlign: 'left',
    backgroundColor: '#14171f',
    textColor: '#e8e6e1',
    linkColor: '#93c5fd',
    isDarkTheme: true,
    overridePublisherColors: true,
    hyphenation: false,
    trimBlankLines: false,
    twoColumnOnWide: false,
    bionicReading: false,
    highlightFirstWord: false,
    invertImageInDarkMode: false,
    transparentImageBackground: false,
    imageRenderMode: 'knockout_edges',
    imageWhiteDimPercent: 40,
    hasBackgroundTexture: true,
    glossaryJson: JSON.stringify([{ id: 'g1', originalTerm: 'Aetherial', replacementTerm: 'Celestial', caseSensitive: true, enabled: true }])
  };

  // 1. Apply paged dark style with knockout_edges + glossary
  await page.evaluate((s) => window.__bfSend('applyStyle', s), baseStyle);

  // Wait for lazy reader_images.js + reader_extras.js + layout event
  await page.waitForFunction(() => Boolean(window.__bfImages && window.__bfExtras), null, { timeout: 10000 });
  await page.waitForFunction(() => {
    const p = document.getElementById('poster-img');
    const d = document.getElementById('diagram-img');
    return p && d && p.getAttribute('data-bf-processed') === 'transparent' && d.getAttribute('data-bf-processed') === 'transparent';
  }, null, { timeout: 10000 });

  // Wait one frame for layout settle
  await page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))));

  const knockoutResult = await page.evaluate(async () => {
    const layouts = window.__bfEvents.filter((e) => e.type === 'layout');
    const lastLayout = layouts[layouts.length - 1]?.payload || null;
    const poster = document.getElementById('poster-img');
    const diag = document.getElementById('diagram-img');
    const glossNodes = Array.from(document.querySelectorAll('[data-bf-glossary]'));

    // Measure actual pixel alpha of processed poster PNG
    const img = new Image();
    await new Promise((res, rej) => { img.onload = res; img.onerror = rej; img.src = poster.src; });
    const c = document.createElement('canvas');
    c.width = img.width;
    c.height = img.height;
    const ctx = c.getContext('2d');
    ctx.drawImage(img, 0, 0);
    const cornerAlpha = ctx.getImageData(4, 4, 1, 1).data[3];
    const enclosedCenterAlpha = ctx.getImageData(80, 70, 1, 1).data[3];
    const redSeal = ctx.getImageData(170, 70, 1, 1).data;

    // Check BUG-READER-1 bottom line overflow on page 0
    const pRects = Array.from(document.querySelectorAll('#bf-reader-content p'))
      .map((el) => el.getBoundingClientRect())
      .filter((r) => r.left >= 0 && r.left < window.innerWidth && r.height > 0);
    const maxBottomOnPage0 = pRects.reduce((m, r) => Math.max(m, r.bottom), 0);

    return {
      readySeen: window.__bfEvents.some((e) => e.type === 'ready'),
      pageCount: lastLayout?.pageCount ?? 0,
      viewportWidth: lastLayout?.viewportWidth ?? 0,
      viewportHeight: lastLayout?.viewportHeight ?? 0,
      cornerAlpha,
      enclosedCenterAlpha,
      redSealRgba: [redSeal[0], redSeal[1], redSeal[2], redSeal[3]],
      posterProcessed: poster.getAttribute('data-bf-processed'),
      diagramImgAttr: diag.getAttribute('data-bf-img'),
      glossaryCount: glossNodes.length,
      glossaryFirstText: glossNodes[0]?.textContent || '',
      maxBottomOnPage0,
      innerHeight: window.innerHeight,
      errors: window.__bfErrors
    };
  });

  // Capture knockout dark screenshot
  await page.screenshot({ path: '.playwright-cli/smoke-knockout-p0.png' });

  // 2. Test goToPage(1) and goToEnd
  await page.evaluate(() => window.__bfSend('goToPage', { index: 1 }));
  await page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))));
  const page1State = await page.evaluate(() => {
    const locs = window.__bfEvents.filter((e) => e.type === 'location');
    return {
      lastLoc: locs[locs.length - 1]?.payload || null,
      scrollLeft: document.documentElement.scrollLeft || window.scrollX
    };
  });

  await page.evaluate(() => window.__bfSend('goToEnd', {}));
  await page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))));
  const endState = await page.evaluate(() => {
    const locs = window.__bfEvents.filter((e) => e.type === 'location');
    return locs[locs.length - 1]?.payload || null;
  });

  // 3. Test mono_ink filter (BUG-IMG-2)
  await page.evaluate((s) => window.__bfSend('applyStyle', Object.assign({}, s, { styleVersion: 2, imageRenderMode: 'mono_ink', targetPage: 0 })), baseStyle);
  await page.waitForFunction(() => {
    const d = document.getElementById('diagram-img');
    return d && d.getAttribute('data-bf-img') === 'mono-dark';
  }, null, { timeout: 10000 });
  const monoState = await page.evaluate(() => {
    const d = document.getElementById('diagram-img');
    return {
      attr: d.getAttribute('data-bf-img'),
      filter: getComputedStyle(d).filter,
      mixBlendMode: getComputedStyle(d).mixBlendMode
    };
  });

  // 4. Test dim_white + hasBackgroundTexture + isDarkTheme border-radius (BUG-IMG-3)
  await page.evaluate((s) => window.__bfSend('applyStyle', Object.assign({}, s, { styleVersion: 3, imageRenderMode: 'dim_white', hasBackgroundTexture: true, isDarkTheme: true, targetPage: 0 })), baseStyle);
  await page.waitForFunction(() => {
    const p = document.getElementById('poster-img');
    return p && p.getAttribute('data-bf-img') === 'dim';
  }, null, { timeout: 10000 });
  const dimState = await page.evaluate(() => {
    const p = document.getElementById('poster-img');
    return {
      attr: p.getAttribute('data-bf-img'),
      borderRadius: getComputedStyle(p).borderRadius,
      filter: getComputedStyle(p).filter
    };
  });

  // 5. Test ttsHighlight via reader_extras.js using real TtsHighlightPayload contract
  await page.evaluate(() => window.__bfSend('ttsHighlight', {
    active: true,
    elementId: 'p-lead',
    text: 'In the quiet observatory above the bay, the Celestial chronometer kept steady pace with the tide.',
    wordStart: 13,
    wordEnd: 24,
    followScroll: false
  }));
  await page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))));
  const ttsState = await page.evaluate(() => {
    const w = document.getElementById('bf-reader-content');
    const litEl = document.querySelector('[data-bf-tts-seg="l"]');
    const htmlBg = getComputedStyle(document.documentElement).backgroundColor;
    const bodyBg = getComputedStyle(document.body).backgroundColor;
    return {
      activeClass: Boolean(w && w.classList.contains('bf-tts-active')),
      segCount: document.querySelectorAll('[data-bf-tts-seg]').length,
      litText: litEl?.textContent || '',
      litBg: litEl ? getComputedStyle(litEl).backgroundColor : '',
      htmlBg,
      bodyBg
    };
  });
  await page.screenshot({ path: '.playwright-cli/smoke-dim-tts-textured-p0.png' });

  // Capture solid non-textured dark view so human review sees true contrast
  await page.evaluate((s) => window.__bfSend('applyStyle', Object.assign({}, s, { styleVersion: 4, imageRenderMode: 'knockout_edges', hasBackgroundTexture: false, isDarkTheme: true, targetPage: 0 })), baseStyle);
  await page.waitForFunction(() => {
    const p = document.getElementById('poster-img');
    return p && p.getAttribute('data-bf-processed') === 'transparent';
  }, null, { timeout: 10000 });
  await page.evaluate(() => new Promise((r) => requestAnimationFrame(() => requestAnimationFrame(r))));
  await page.screenshot({ path: '.playwright-cli/smoke-dark-tts-p0.png' });

  const results = { knockoutResult, page1State, endState, monoState, dimState, ttsState };

  const failures = [];
  if (!knockoutResult.readySeen) failures.push('missing ready event');
  if (knockoutResult.pageCount < 2) failures.push('expected >= 2 pages, got ' + knockoutResult.pageCount);
  if (knockoutResult.viewportWidth !== 390 || knockoutResult.viewportHeight !== 844) {
    failures.push('unexpected viewport ' + knockoutResult.viewportWidth + 'x' + knockoutResult.viewportHeight);
  }
  if (knockoutResult.cornerAlpha !== 0) failures.push('knockout cornerAlpha=' + knockoutResult.cornerAlpha);
  if (knockoutResult.enclosedCenterAlpha !== 0) failures.push('knockout enclosedCenterAlpha=' + knockoutResult.enclosedCenterAlpha);
  if (knockoutResult.redSealRgba[3] < 240 || knockoutResult.redSealRgba[0] < 180) {
    failures.push('knockout red seal degraded: ' + JSON.stringify(knockoutResult.redSealRgba));
  }
  if (knockoutResult.glossaryCount < 2 || knockoutResult.glossaryFirstText !== 'Celestial') {
    failures.push('glossary mismatch: count=' + knockoutResult.glossaryCount + ' text=' + knockoutResult.glossaryFirstText);
  }
  if (knockoutResult.maxBottomOnPage0 > knockoutResult.innerHeight + 1) {
    failures.push('bottom overflow: ' + knockoutResult.maxBottomOnPage0 + ' > ' + knockoutResult.innerHeight);
  }
  if (knockoutResult.errors.length > 0) failures.push('page errors: ' + knockoutResult.errors.join('; '));
  if (monoState.attr !== 'mono-dark' || !monoState.filter.includes('invert(1)')) {
    failures.push('mono-dark mismatch: ' + JSON.stringify(monoState));
  }
  if (dimState.attr !== 'dim' || dimState.borderRadius !== '6px') {
    failures.push('dim border-radius mismatch: ' + JSON.stringify(dimState));
  }
  if (!ttsState.activeClass || ttsState.segCount < 1 || !ttsState.litBg || ttsState.litBg === 'rgba(0, 0, 0, 0)') {
    failures.push('ttsHighlight mismatch: ' + JSON.stringify(ttsState));
  }
  if (endState?.pageHint?.index !== knockoutResult.pageCount - 1) {
    failures.push('goToEnd mismatch: ' + JSON.stringify(endState));
  }

  if (failures.length > 0) {
    throw new Error('SMOKE_FAILED: ' + failures.join(' | '));
  }
  return results;
}"
playwright-cli console error
