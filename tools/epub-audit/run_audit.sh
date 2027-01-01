#!/usr/bin/env bash
set -euo pipefail

PORT="${BF_AUDIT_PORT:-4185}"
mkdir -p .playwright-cli

python3 tools/epub-audit/serve_audit.py "$PORT" >/tmp/bf-audit-server.log 2>&1 &
SERVER_PID=$!

cleanup() {
  playwright-cli close >/dev/null 2>&1 || true
  kill "$SERVER_PID" >/dev/null 2>&1 || true
  wait "$SERVER_PID" >/dev/null 2>&1 || true
}
trap cleanup EXIT

for _ in $(seq 1 40); do
  if grep -q "AUDIT_SERVER_READY" /tmp/bf-audit-server.log 2>/dev/null; then
    break
  fi
  sleep 0.1
done

playwright-cli open "http://127.0.0.1:${PORT}/book/epub3/OEBPS/Text/01_css_cascade.xhtml" >/dev/null

# Run comprehensive automated audit matrix across all chapters, themes, pubStyles, scales, viewports, and modes
playwright-cli run-code "async (page) => {
  const BASE = 'http://127.0.0.1:${PORT}';
  const chapters = [
    { key: 'c1', url: BASE + '/book/epub3/OEBPS/Text/01_css_cascade.xhtml' },
    { key: 'c2', url: BASE + '/book/epub3/OEBPS/Text/02_boxes_panels.xhtml' },
    { key: 'c3', url: BASE + '/book/epub3/OEBPS/Text/03_images_media.xhtml' },
    { key: 'c4', url: BASE + '/book/epub3/OEBPS/Text/04_toc_links_fn.xhtml' },
    { key: 'c5', url: BASE + '/book/epub3/OEBPS/Text/05_paragraphs_flow.xhtml' },
    { key: 'c6', url: BASE + '/book/epub3/OEBPS/Text/06_typography_scripts.xhtml' },
    { key: 'c7', url: BASE + '/book/epub3/OEBPS/Text/07_censored_spoilers.xhtml' },
    { key: 'c8', url: BASE + '/book/epub3/OEBPS/Text/08_ornaments_tables_stress.xhtml' },
    { key: 'c9', url: BASE + '/book/epub3/OEBPS/Text/09_linear_no_appendix.xhtml' },
    { key: 'q1', url: BASE + '/book/quirks/OEBPS/ch1.xhtml' },
  ];

  const themes = {
    light: { backgroundColor: '#f8f5ef', textColor: '#1b1d22', linkColor: '#1d4ed8', isDarkTheme: false },
    sepia: { backgroundColor: '#f3ebd8', textColor: '#3a2f22', linkColor: '#92400e', isDarkTheme: false },
    dark:  { backgroundColor: '#14171f', textColor: '#e8e6e1', linkColor: '#93c5fd', isDarkTheme: true },
    oled:  { backgroundColor: '#000000', textColor: '#e5e7eb', linkColor: '#60a5fa', isDarkTheme: true },
  };

  function makeStyle(themeName, overrides) {
    const t = themes[themeName];
    return Object.assign({
      styleVersion: 1,
      mode: 'PROTO_A_NATIVE_SCROLL',
      animationSpeedMs: 250,
      isEpubDefault: false,
      usePublisherStyles: true,
      fontFamilyCss: 'Georgia, serif',
      fontSizePx: 17,
      fontScale: 1.0,
      fontWeight: 400,
      fontItalic: false,
      fontUnderline: false,
      textShadow: false,
      lineHeight: 1.55,
      paragraphSpacingEm: 0.7,
      letterSpacingEm: 0,
      marginHorizontalPx: 16,
      marginVerticalPx: 20,
      marginLeftPx: 16,
      marginRightPx: 16,
      marginTopPx: 20,
      marginBottomPx: 20,
      textAlign: 'left',
      backgroundColor: t.backgroundColor,
      textColor: t.textColor,
      linkColor: t.linkColor,
      isDarkTheme: t.isDarkTheme,
      overridePublisherColors: !t.isDarkTheme ? false : true,
      hyphenation: false,
      trimBlankLines: false,
      twoColumnOnWide: false,
      bionicReading: false,
      highlightFirstWord: false,
      invertImageInDarkMode: false,
      transparentImageBackground: false,
      imageRenderMode: t.isDarkTheme ? 'dim_white' : 'original',
      imageWhiteDimPercent: 35,
      hasBackgroundTexture: false,
    }, overrides || {});
  }

  const findings = [];
  const shots = [];
  const matrix = [
    // Primary full-chapter sweep: dark + pubStyles ON + portrait paginated
    { name: 'dark_pubON_360p',   vw: 360, vh: 800, theme: 'dark',  mode: 'PROTO_A_NATIVE_SCROLL', pub: true,  ovCol: true,  scale: 1.0, hyph: false, epubDef: true,  chs: chapters.map(c => c.key) },
    // OLED + pubStyles OFF + portrait vertical scroll
    { name: 'oled_pubOFF_360v',  vw: 360, vh: 800, theme: 'oled',  mode: 'VERTICAL_SCROLL',       pub: false, ovCol: true,  scale: 1.0, hyph: true,  epubDef: false, chs: ['c1','c2','c3','c4','c5','c6','c7','c8','q1'] },
    // Light + pubStyles ON + portrait vertical scroll
    { name: 'light_pubON_360v',  vw: 360, vh: 800, theme: 'light', mode: 'VERTICAL_SCROLL',       pub: true,  ovCol: false, scale: 1.0, hyph: false, epubDef: true,  chs: ['c2','c3','c6','c7','c8','q1'] },
    // Sepia + pubStyles OFF + fontScale 1.8x + landscape paginated
    { name: 'sepia_18x_800p',    vw: 800, vh: 480, theme: 'sepia', mode: 'PROTO_A_NATIVE_SCROLL', pub: false, ovCol: true,  scale: 1.8, hyph: true,  epubDef: false, chs: ['c2','c3','c5','c6','c8'] },
    // Dark + pubStyles ON + fontScale 0.85x + landscape vertical
    { name: 'dark_085x_800v',    vw: 800, vh: 480, theme: 'dark',  mode: 'VERTICAL_SCROLL',       pub: true,  ovCol: true,  scale: 0.85, hyph: false, epubDef: false, chs: ['c2','c3','c5','c6','c8'] },
  ];

  // Key screenshots to inspect visually
  const wantShots = new Set([
    'dark_pubON_360p:c2',
    'oled_pubOFF_360v:c2',
    'dark_pubON_360p:c3',
    'dark_pubON_360p:c7',
    'light_pubON_360v:c7',
    'oled_pubOFF_360v:c6',
    'dark_pubON_360p:c8',
    'dark_pubON_360p:q1',
  ]);

  for (const cfg of matrix) {
    await page.setViewportSize({ width: cfg.vw, height: cfg.vh });
    for (const chKey of cfg.chs) {
      const ch = chapters.find(c => c.key === chKey);
      const t0 = Date.now();
      await page.goto(ch.url, { waitUntil: 'load' });
      try {
        await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 6000 });
      } catch (e) {
        findings.push({ cfg: cfg.name, ch: chKey, pageCount: 0, elapsedMs: Date.now() - t0, issues: [{ id: 'RUNTIME-READY-TIMEOUT', msg: 'ready event never fired (check comment-hijacked </body> or JS error)' }] });
        continue;
      }
      const style = makeStyle(cfg.theme, {
        mode: cfg.mode,
        usePublisherStyles: cfg.pub,
        overridePublisherColors: cfg.ovCol,
        fontScale: cfg.scale,
        hyphenation: cfg.hyph,
        isEpubDefault: cfg.epubDef,
        textAlign: cfg.epubDef ? 'start' : 'justify',
        imageRenderMode: cfg.theme === 'oled' ? 'knockout_edges' : (cfg.theme === 'dark' ? 'dim_white' : 'original'),
      });
      await page.evaluate((s) => window.__bfSend('applyStyle', s), style);
      await page.waitForTimeout(450);
      await page.evaluate(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))));
      const elapsedMs = Date.now() - t0;

      const report = await page.evaluate(async (meta) => {
        function parseRgb(str) {
          const m = String(str || '').match(/rgba?\((\d+),\s*(\d+),\s*(\d+)(?:,\s*([\d.]+))?\)/);
          if (!m) return null;
          return { r: +m[1], g: +m[2], b: +m[3], a: m[4] === undefined ? 1 : +m[4] };
        }
        function lum(rgb) {
          const f = v => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); };
          return 0.2126 * f(rgb.r) + 0.7152 * f(rgb.g) + 0.0722 * f(rgb.b);
        }
        function contrast(a, b) {
          const l1 = lum(a), l2 = lum(b);
          return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
        }
        function effBg(el) {
          let cur = el;
          while (cur && cur.nodeType === 1) {
            const cs = getComputedStyle(cur);
            const bgImg = cs.backgroundImage || '';
            if (bgImg && bgImg !== 'none') return { gradient: bgImg, isDarkGrad: /#0|#1|#2|rgb\(\s*[0-5]?\d,\s*[0-5]?\d,\s*[0-5]?\d/i.test(bgImg) };
            const p = parseRgb(cs.backgroundColor);
            if (p && p.a > 0.7) return p;
            cur = cur.parentElement;
          }
          return parseRgb(getComputedStyle(document.body).backgroundColor) || { r: 20, g: 23, b: 31, a: 1 };
        }

        const issues = [];
        const body = document.getElementById('bf-reader-content') || document.body;
        const vw = window.innerWidth;
        const vh = window.innerHeight;
        const isPaged = meta.mode === 'PROTO_A_NATIVE_SCROLL';

        // 1. Runtime & CSP errors
        if (window.__bfErrors.length) issues.push({ id: 'ERR', msg: window.__bfErrors.join('; ') });
        if (window.__bfCsp.length) issues.push({ id: 'CSP', msg: window.__bfCsp.join('; ') });

        // 2. Check images
        const imgs = Array.from(body.querySelectorAll('img'));
        for (const img of imgs) {
          if (img.getAttribute('data-expect-broken') === 'true') continue;
          const r = img.getBoundingClientRect();
          const cs = getComputedStyle(img);
          if (!img.complete || img.naturalWidth === 0) {
            issues.push({ id: 'IMG-LOAD', msg: img.alt || img.getAttribute('src') });
          } else if (r.width === 0 || r.height === 0) {
            issues.push({ id: 'IMG-ZERO', msg: (img.alt || img.src) + ' ' + r.width + 'x' + r.height });
          }
          if (img.classList.contains('inline-icon-16') || img.classList.contains('inline-icon-24')) {
            if (r.width > 48 || r.height > 48) {
              issues.push({ id: 'IMG-ICON-BLOWN', msg: (img.alt || img.id) + ' rendered ' + Math.round(r.width) + 'x' + Math.round(r.height) });
            }
          }
          if (img.classList.contains('sys-chibi')) {
            if (r.height > 140 || r.height < 60) {
              issues.push({ id: 'IMG-CHIBI-SIZE', msg: 'chibi height=' + Math.round(r.height) + ' (expected ~96px), pos=' + cs.position });
            }
            if (meta.pub && cs.position !== 'absolute') {
              issues.push({ id: 'IMG-CHIBI-POS', msg: 'chibi position=' + cs.position });
            }
            if ((cs.filter || '').includes('url(')) {
              issues.push({ id: 'IMG-SVG-URL-FILTER', msg: 'chibi still uses url() filter: ' + cs.filter });
            }
          }
          if ((cs.filter || '').includes('url(')) {
            issues.push({ id: 'CSS-URL-FILTER', msg: (img.alt || img.id) + ' filter=' + cs.filter });
          }
        }

        // 3. Check SVG filter probe visibility (I-01 regression)
        const probe = document.getElementById('svg-filter-probe');
        if (probe) {
          const pr = probe.getBoundingClientRect();
          const pcs = getComputedStyle(probe);
          if (pr.height === 0 || pr.width === 0 || parseFloat(pcs.opacity) === 0) {
            issues.push({ id: 'CSS-SVG-FILTER-HIDDEN', msg: 'svg-filter-probe collapsed/hidden' });
          }
        }

        // 4. Check system panel bg preservation & contrast
        const panels = Array.from(body.querySelectorAll('.sys'));
        for (const p of panels) {
          const cs = getComputedStyle(p);
          if (meta.pub && (cs.backgroundImage === 'none' || !cs.backgroundImage) && p.classList.contains('sys-dark')) {
            issues.push({ id: 'BOX-GRAD-LOST', msg: 'sys-dark lost gradient: bg=' + cs.backgroundColor + ', attr=' + p.getAttribute('data-bf-bg-box') });
          }
          const fg = parseRgb(cs.color);
          const bg = effBg(p);
          if (fg && !bg.gradient) {
            const cr = contrast(fg, bg);
            if (cr < 3.0) {
              issues.push({ id: 'BOX-CONTRAST', msg: p.className + ' contrast=' + cr.toFixed(2) + ' fg=' + cs.color + ' bg=' + cs.backgroundColor });
            }
          }
        }

        // 5. Check intentional spoilers (CEN-02/03)
        if (meta.pub) {
          for (const sp of body.querySelectorAll('[data-expect-hidden=\"true\"]')) {
            const cs = getComputedStyle(sp);
            if (sp.classList.contains('spoiler-black')) {
              const fg = parseRgb(cs.color), bg = parseRgb(cs.backgroundColor);
              if (!bg || bg.a < 0.5 || (fg && fg.a > 0.5 && contrast(fg, bg) > 1.5)) {
                issues.push({ id: 'CEN-SPOILER-LEAK', msg: 'spoiler-black leaked: fg=' + cs.color + ' bg=' + cs.backgroundColor });
              }
            }
            if (sp.classList.contains('spoiler-trans')) {
              const fg = parseRgb(cs.color);
              if (fg && fg.a > 0.25) {
                issues.push({ id: 'CEN-TRANS-LEAK', msg: 'spoiler-trans leaked: fg=' + cs.color });
              }
            }
            if (sp.classList.contains('spoiler-blur')) {
              if (!cs.filter || !cs.filter.includes('blur')) {
                issues.push({ id: 'CEN-BLUR-LOST', msg: 'spoiler-blur filter=' + cs.filter });
              }
            }
          }
        }

        // 5b. External currentColor SVG flourish check in dark mode (I-04)
        const flSvg = body.querySelector('img[src*=\"flourish.svg\"]');
        if (flSvg && meta.isDark) {
          if (flSvg.getAttribute('data-bf-img') !== 'mono-dark') {
            issues.push({ id: 'IMG-SVG-DARK-INVIS', msg: 'flourish.svg attr=' + flSvg.getAttribute('data-bf-img') });
          }
        }

        // 6. Check readability / contrast on normal test paragraphs & blocks
        const readableChecks = Array.from(body.querySelectorAll('.test-block > p, .callout, .legacy-panel > p, .legal-notice p, .sys-light'));
        for (const el of readableChecks) {
          if (el.closest('[data-expect-hidden=\"true\"]')) continue;
          const r = el.getBoundingClientRect();
          const cs = getComputedStyle(el);
          if (parseFloat(cs.opacity) === 0 || r.height === 0 || r.width === 0) {
            issues.push({ id: 'TEXT-HIDDEN', msg: (el.id || el.className) + ' opacity=' + cs.opacity + ' h=' + r.height });
            continue;
          }
          const fg = parseRgb(cs.color);
          const bg = effBg(el);
          if (fg && !bg.gradient) {
            const cr = contrast(fg, bg);
            if (cr < 2.6) {
              issues.push({ id: 'TEXT-CONTRAST', msg: (el.id || el.className) + ' contrast=' + cr.toFixed(2) + ' fg=' + cs.color + ' bg=' + JSON.stringify(bg) + ' text=' + (el.textContent || '').slice(0, 32) });
            }
          }
        }

        // 7. Check wide table wrapper & pre overflow
        const wideTbl = document.getElementById('wide-table');
        if (wideTbl) {
          const wrap = wideTbl.closest('.bf-table-scroll');
          if (!wrap) {
            issues.push({ id: 'TBL-UNWRAPPED', msg: 'wide-table missing .bf-table-scroll wrapper' });
          } else {
            const wcs = getComputedStyle(wrap);
            if (wcs.overflowX !== 'auto' && wcs.overflowX !== 'scroll') {
              issues.push({ id: 'TBL-NO-SCROLL', msg: '.bf-table-scroll overflowX=' + wcs.overflowX });
            }
          }
        }
        const widePre = document.getElementById('wide-pre');
        if (widePre) {
          const pcs = getComputedStyle(widePre);
          if (pcs.whiteSpace !== 'pre' && pcs.whiteSpace !== 'pre-wrap') {
            issues.push({ id: 'PRE-WS', msg: 'wide-pre whiteSpace=' + pcs.whiteSpace });
          }
          if (pcs.overflowX !== 'auto' && pcs.overflowX !== 'scroll' && pcs.whiteSpace === 'pre') {
            issues.push({ id: 'PRE-NO-SCROLL', msg: 'wide-pre overflowX=' + pcs.overflowX });
          }
        }

        // 8. Vertical scroll horizontal overflow check
        if (!isPaged) {
          const docOverflow = document.documentElement.scrollWidth - vw;
          if (docOverflow > 6) {
            issues.push({ id: 'DOC-H-OVERFLOW', msg: 'scrollWidth=' + document.documentElement.scrollWidth + ' vw=' + vw });
          }
        }

        // 9. Paged mode sanity check
        const layouts = window.__bfEvents.filter(e => e.type === 'layout');
        const lastLayout = layouts[layouts.length - 1]?.payload || null;
        if (isPaged) {
          if (!lastLayout || lastLayout.pageCount < 1 || lastLayout.pageCount > 200 || !Number.isFinite(lastLayout.pageCount)) {
            issues.push({ id: 'PAG-COUNT', msg: 'bad pageCount=' + JSON.stringify(lastLayout) });
          }
        }

        // 10. Tall break-inside:avoid box must not vanish
        const tallBox = document.getElementById('tall-avoid-box');
        if (tallBox) {
          const tr = tallBox.getBoundingClientRect();
          if (tr.height < 100 || tr.width < 50) {
            issues.push({ id: 'PAG-TALL-AVOID-LOST', msg: 'tall-avoid-box ' + tr.width + 'x' + tr.height });
          }
        }

        // 11. QRK-04 small legal notice preserved (R-24)
        if (meta.chKey === 'q1') {
          const smallCount = body.querySelectorAll('.legal-notice small').length;
          if (smallCount < 3) {
            issues.push({ id: 'QRK-SMALL-UNWRAPPED', msg: 'expected 3 <small>, found ' + smallCount });
          }
          const supNode = body.querySelector('p > sup');
          if (supNode && (supNode.textContent || '').length > 80) {
            issues.push({ id: 'QRK-SUP-NOT-UNWRAPPED', msg: 'leaked long <sup> remained wrapped' });
          }
        }

        // 12. Fixed probe check (BOX-06)
        const fixedEl = body.querySelector('.fixed-probe');
        if (fixedEl) {
          const fcs = getComputedStyle(fixedEl);
          if (fcs.position === 'fixed') {
            issues.push({ id: 'BOX-FIXED-ACTIVE', msg: 'position:fixed element remained fixed!' });
          }
        }

        // 13. Nested em scaling blowup check (TYP-02)
        const emWrap = document.querySelector('#TYP-02 p');
        if (emWrap) {
          const bodyPx = parseFloat(getComputedStyle(body).fontSize) || 17;
          const wrapPx = parseFloat(getComputedStyle(emWrap).fontSize) || 17;
          if (wrapPx > bodyPx * 2.5 || wrapPx < 8) {
            issues.push({ id: 'TYP-SCALE-BLOWUP', msg: 'nested em font=' + wrapPx + 'px vs body=' + bodyPx + 'px' });
          }
        }

        // 14. CurrentColor SVG check in dark/oled & hardcoded black SVG
        const hardSvgText = document.querySelector('#svg-hardblack text');
        if (hardSvgText && meta.isDark) {
          const fill = getComputedStyle(hardSvgText).fill;
          const fRgb = parseRgb(fill);
          const bRgb = effBg(hardSvgText);
          if (fRgb && !bRgb.gradient && contrast(fRgb, bRgb) < 2.0) {
            issues.push({ id: 'SVG-HARDCODED-DARK', msg: 'svg-hardblack text unreadable in dark: fill=' + fill });
          }
        }

        return {
          pageCount: lastLayout?.pageCount ?? 0,
          imgCount: imgs.length,
          issues,
        };
      }, { mode: cfg.mode, pub: cfg.pub, isDark: themes[cfg.theme].isDarkTheme, chKey });

      if (elapsedMs > 2500) {
        report.issues.push({ id: 'PERF-SLOW', msg: elapsedMs + 'ms load+style' });
      }

      if (report.issues.length > 0) {
        findings.push({ cfg: cfg.name, ch: chKey, pageCount: report.pageCount, elapsedMs, issues: report.issues });
      }

      const shotKey = cfg.name + ':' + chKey;
      if (wantShots.has(shotKey)) {
        const fname = '.playwright-cli/audit-r3-' + cfg.name + '-' + chKey + '.png';
        await page.screenshot({ path: fname });
        shots.push(fname);
      }
    }
  }

  // Interactive checks on Chapter 8: multi-span highlight via reader_extras.js & footnote check on Chapter 4
  await page.setViewportSize({ width: 360, height: 800 });
  await page.goto(BASE + '/book/epub3/OEBPS/Text/08_ornaments_tables_stress.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  await page.evaluate((s) => window.__bfSend('applyStyle', s), makeStyle('dark', {
    usePublisherStyles: true,
    overridePublisherColors: true,
    annotationsJson: JSON.stringify([{
      id: 'ann-1',
      quoteExact: 'bravo charlie delta echo 漢 foxtrot',
      colorHex: '#fbbf24',
      style: 'highlight',
      note: 'multi-span test',
    }]),
    glossaryJson: JSON.stringify([{
      id: 'gl-1',
      originalTerm: 'Aetherial',
      replacementTerm: 'Celestial',
      caseSensitive: true,
      enabled: true,
    }]),
  }));
  await page.waitForTimeout(700);
  const interactive = await page.evaluate(() => {
    const annNodes = Array.from(document.querySelectorAll('[data-bf-ann=\"ann-1\"]'));
    const glossNodes = document.querySelectorAll('[data-bf-glossary]');
    const wordCount = (document.getElementById('stress-long')?.textContent || '').trim().split(/\s+/).length;
    return {
      annSpans: annNodes.length,
      annJoined: annNodes.map(n => n.textContent).join(''),
      glossSpans: glossNodes.length,
      wordCount,
      spanStressCount: document.querySelectorAll('#stress-spans > span').length,
      errors: window.__bfErrors,
      csp: window.__bfCsp,
    };
  });

  // Check Chapter 4 footnote detection traps (no accidental popup click hijack on traps)
  await page.goto(BASE + '/book/epub3/OEBPS/Text/04_toc_links_fn.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  await page.evaluate((s) => window.__bfSend('applyStyle', s), makeStyle('dark'));
  await page.waitForTimeout(300);
  const fnCheck = await page.evaluate(() => {
    const evBefore = window.__bfEvents.filter(e => e.type === 'footnoteTapped').length;
    document.getElementById('fnref-sem')?.click();
    document.getElementById('fnref-num')?.click();
    document.getElementById('fnref-circ')?.click();
    const afterRefs = window.__bfEvents.filter(e => e.type === 'footnoteTapped').length - evBefore;
    const trapClickBefore = window.__bfEvents.filter(e => e.type === 'footnoteTapped').length;
    document.querySelectorAll('#fn-traps sup, #fn-traps sub').forEach(el => el.click());
    const afterTraps = window.__bfEvents.filter(e => e.type === 'footnoteTapped').length - trapClickBefore;
    return { afterRefs, afterTraps };
  });

  // Condense != 100% panel-image regression check (I-05 / I-06 / I-07)
  await page.goto(BASE + '/book/epub3/OEBPS/Text/02_boxes_panels.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  await page.evaluate(() => {
    const rc = document.getElementById('bf-reader-content');
    const wrap = document.createElement('div');
    wrap.id = 'bf-condense-probes';
    wrap.innerHTML = [
      '<div id=\"cp-flex\" class=\"sys sys-dark\" style=\"display:flex;align-items:center;padding:12px;\"><div style=\"flex:1 0 100%;\">flex</div><img src=\"../Images/chibi.png\" style=\"height:110px;width:auto;min-width:96px;\" /></div>',
      '<div id=\"cp-tbl-min\" class=\"sys sys-dark\" style=\"padding:12px;\"><table style=\"width:100%;\"><tr><td>tbl</td><td style=\"width:1%;\"><img src=\"../Images/chibi.png\" style=\"max-height:110px;width:auto;min-width:96px;\" /></td></tr></table></div>',
      '<div id=\"cp-tbl-h\" class=\"sys sys-dark\" style=\"padding:12px;\"><table style=\"width:100%;\"><tr><td>tblh</td><td style=\"width:1%;\"><img src=\"../Images/chibi.png\" style=\"height:110px;width:auto;\" /></td></tr></table></div>',
      '<div id=\"cp-dtbl\" class=\"sys sys-dark\" style=\"display:table;width:100%;padding:12px;\"><div style=\"display:table-cell;\">dtbl</div><div style=\"display:table-cell;width:1%;\"><img src=\"../Images/chibi.png\" style=\"width:96px;height:auto;\" /></div></div>',
      '<div id=\"cp-abs\" class=\"sys sys-dark\" style=\"position:relative;padding:14px 104px 14px 14px;min-height:110px;overflow:hidden;\"><div>abs</div><img data-bf-r-anc=\"1\" src=\"../Images/chibi.png\" style=\"position:absolute;right:6px;top:50%;transform:translateY(-50%);height:96px;width:auto;\" /></div>',
      '<div id=\"cp-labs\" class=\"sys sys-dark\" style=\"position:relative;padding:14px 14px 14px 104px;min-height:110px;overflow:hidden;\"><div>labs</div><img data-bf-l-anc=\"1\" src=\"../Images/chibi.png\" style=\"position:absolute;left:6px;top:50%;transform:translateY(-50%);height:96px;width:auto;\" /></div>',
      '<div id=\"cp-wrap-illu\" class=\"card\" style=\"padding:0;margin:8px 0;\"><img src=\"../Images/chibi.png\" style=\"width:100%;height:auto;display:block;\" /></div>',
    ].join('');
    rc.appendChild(wrap);
  });
  const condenseCheck = [];
  for (const pct of [125, 105, 100, 95, 90, 75]) {
    await page.evaluate((s) => window.__bfSend('applyStyle', s), makeStyle('dark', { condensePercent: pct }));
    await page.waitForTimeout(250);
    if (pct === 95 || pct === 75 || pct === 125) {
      const fname = '.playwright-cli/audit-condense-' + pct + '.png';
      await page.screenshot({ path: fname });
      shots.push(fname);
    }
    const row = await page.evaluate((pct) => {
      const box01 = document.getElementById('BOX-01');
      const ch = box01 ? box01.querySelector('img.sys-chibi') : null;
      const chr = ch ? ch.getBoundingClientRect() : { width: 0, height: 0, right: 0 };
      const b01r = box01 ? box01.getBoundingClientRect() : { right: 0 };
      const absBox = document.getElementById('cp-abs');
      const absImg = absBox.querySelector('img');
      const absRightGap = Math.round((absBox.getBoundingClientRect().right - absImg.getBoundingClientRect().right) * 10) / 10;
      const labsBox = document.getElementById('cp-labs');
      const labsImg = labsBox.querySelector('img');
      const labsLeftGap = Math.round((labsImg.getBoundingClientRect().left - labsBox.getBoundingClientRect().left) * 10) / 10;
      const absOffsetY = Math.round(absImg.getBoundingClientRect().top - absBox.getBoundingClientRect().top);
      const illu = document.getElementById('cp-wrap-illu').querySelector('img');
      const illuR = illu.getBoundingClientRect();
      const wrapCardR = document.getElementById('cp-wrap-illu').getBoundingClientRect();
      const dims = ['cp-flex', 'cp-tbl-min', 'cp-tbl-h', 'cp-dtbl', 'cp-abs', 'cp-labs', 'cp-wrap-illu'].map(id => {
        const ir = document.getElementById(id).querySelector('img').getBoundingClientRect();
        return { id, w: Math.round(ir.width), h: Math.round(ir.height) };
      });
      return {
        pct,
        box01: { w: Math.round(chr.width), h: Math.round(chr.height), rightGap: Math.round((b01r.right - chr.right) * 10) / 10 },
        absRightGap,
        labsLeftGap,
        absOffsetY,
        wrapIlluOverflowPx: Math.round((illuR.right - wrapCardR.right) * 10) / 10,
        dims,
      };
    }, pct);
    condenseCheck.push(row);
  }

  return { findings, interactive, fnCheck, condenseCheck, shots };
}"
