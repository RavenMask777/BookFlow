#!/usr/bin/env bash
set -euo pipefail

PORT="${BF_BENCH_PORT:-4187}"
OUT_JSON="${BF_BENCH_OUT:-/tmp/bf-bench-soak.json}"
mkdir -p .playwright-cli

python3 tools/epub-audit/serve_audit.py "$PORT" >/tmp/bf-bench-server.log 2>&1 &
SERVER_PID=$!

cleanup() {
  playwright-cli close >/dev/null 2>&1 || true
  kill "$SERVER_PID" >/dev/null 2>&1 || true
  wait "$SERVER_PID" >/dev/null 2>&1 || true
}
trap cleanup EXIT

for _ in $(seq 1 40); do
  if grep -q "AUDIT_SERVER_READY" /tmp/bf-bench-server.log 2>/dev/null; then
    break
  fi
  sleep 0.1
done

playwright-cli open "http://127.0.0.1:${PORT}/book/epub3/OEBPS/Text/08_ornaments_tables_stress.xhtml" >/dev/null

RAW_OUT="$(playwright-cli run-code "async (page) => {
  const BASE = 'http://127.0.0.1:${PORT}';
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
      condensePercent: 100,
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
      overridePublisherColors: t.isDarkTheme,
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

  async function measureApply(style) {
    const t0 = Date.now();
    await page.evaluate((s) => {
      window.__bfSend('applyStyle', s);
    }, style);
    await page.evaluate(() => new Promise(r => requestAnimationFrame(() => requestAnimationFrame(r))));
    return Number((Date.now() - t0).toFixed(2));
  }

  await page.setViewportSize({ width: 390, height: 844 });

  // 1. Normal fixture chapter (02_boxes_panels.xhtml)
  await page.goto(BASE + '/book/epub3/OEBPS/Text/02_boxes_panels.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  const normalColdMs = await measureApply(makeStyle('dark', { styleVersion: 1 }));
  const normalWarmMs = await measureApply(makeStyle('light', { styleVersion: 2, condensePercent: 95 }));
  const normalPagedCondense = await page.evaluate(() => {
    const ch = document.querySelector('#BOX-01 img.sys-chibi');
    const r = ch ? ch.getBoundingClientRect() : { width: 0, height: 0 };
    return { w: Math.round(r.width), h: Math.round(r.height) };
  });

  // 2. Stress chapter (08_ornaments_tables_stress.xhtml) + 50 annotations (including malformed hex guard test)
  await page.goto(BASE + '/book/epub3/OEBPS/Text/08_ornaments_tables_stress.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  const stressBaseInfo = await page.evaluate(() => {
    const rc = document.getElementById('bf-reader-content');
    // Append 25 extra unique prose paragraphs so 50 annotations target real distinct blocks
    const extra = document.createElement('div');
    extra.id = 'bf-bench-extra';
    for (let i = 0; i < 40; i++) {
      const p = document.createElement('p');
      p.textContent = 'Paragraph marker benchtoken' + i + ' carries calm narrative prose for highlight indexing and pagination stress testing across chapters.';
      extra.appendChild(p);
    }
    rc.appendChild(extra);
    const words = (rc.textContent || '').trim().split(/\s+/).length;
    const spans = rc.querySelectorAll('span').length;
    return { words, spans };
  });

  const anns = [];
  for (let i = 0; i < 40; i++) {
    anns.push({
      id: 'b-ann-' + i,
      quoteExact: 'benchtoken' + i + ' carries calm narrative',
      colorHex: i === 0 ? 'bad-hex;color:red' : '#fbbf24',
      style: i % 3 === 0 ? 'fill' : (i % 3 === 1 ? 'underline' : 'strike'),
      note: i % 5 === 0 ? 'bench note' : '',
    });
  }
  for (let i = 0; i < 10; i++) {
    anns.push({
      id: 'b-miss-' + i,
      quoteExact: 'nonexistent quote phrase number ' + i + ' for worst case full scan',
      colorHex: '#60a5fa',
      style: 'fill',
      note: '',
    });
  }
  const glossary = [
    { id: 'gl-1', originalTerm: 'Aetherial', replacementTerm: 'Celestial', caseSensitive: true, enabled: true },
    { id: 'gl-2', originalTerm: 'chronometer', replacementTerm: 'astrolabe', caseSensitive: false, enabled: true },
  ];

  const stressColdMs = await measureApply(makeStyle('dark', { styleVersion: 1 }));
  const stressAnnMs = await measureApply(makeStyle('dark', {
    styleVersion: 2,
    annotationsJson: JSON.stringify(anns),
    glossaryJson: JSON.stringify(glossary),
  }));
  const annSanity = await page.evaluate(() => {
    const bad = document.querySelector('[data-bf-ann=\"b-ann-0\"]');
    const all = document.querySelectorAll('[data-bf-ann]').length;
    return {
      totalAnnSpans: all,
      badHexBg: bad ? getComputedStyle(bad).backgroundColor : '',
      hasNaN: bad ? String(bad.getAttribute('style') || '').includes('NaN') : true,
    };
  });

  // 3. 50-cycle soak test cycling themes, condense, fontScale, pagination mode, and publisher styles
  const themeOrder = ['light', 'sepia', 'dark', 'oled'];
  const condenseOrder = [100, 95, 105, 100, 90];
  const scaleOrder = [0.85, 1.0, 1.25, 1.5, 1.0];
  const modeOrder = ['PROTO_A_NATIVE_SCROLL', 'VERTICAL_SCROLL'];
  const checkpoints = [];
  const cycleTimes = [];

  for (let c = 1; c <= 50; c++) {
    const tName = themeOrder[c % themeOrder.length];
    const cond = condenseOrder[c % condenseOrder.length];
    const fScale = scaleOrder[c % scaleOrder.length];
    const mode = modeOrder[c % modeOrder.length];
    const ms = await measureApply(makeStyle(tName, {
      styleVersion: 10 + c,
      condensePercent: cond,
      fontScale: fScale,
      mode,
      annotationsJson: JSON.stringify(anns),
      glossaryJson: JSON.stringify(glossary),
    }));
    cycleTimes.push(ms);
    if (c === 1 || c === 10 || c === 25 || c === 50) {
      const snap = await page.evaluate(() => {
        const mem = performance.memory ? Math.round(performance.memory.usedJSHeapSize / 1024) : -1;
        return {
          heapKB: mem,
          domNodes: document.getElementsByTagName('*').length,
          styleTags: document.querySelectorAll('style').length,
          boundImgs: document.querySelectorAll('img[data-bf-load-bound]').length,
          annSpans: document.querySelectorAll('[data-bf-ann]').length,
          glossarySpans: document.querySelectorAll('[data-bf-glossary]').length,
          errors: window.__bfErrors.length,
          csp: window.__bfCsp.length,
        };
      });
      checkpoints.push(Object.assign({ cycle: c, lastMs: ms }, snap));
    }
  }

  // 4. Quick condense & table-cell panel sanity on 02_boxes_panels.xhtml
  await page.goto(BASE + '/book/epub3/OEBPS/Text/02_boxes_panels.xhtml', { waitUntil: 'load' });
  await page.waitForFunction(() => window.__bfEvents && window.__bfEvents.some(e => e.type === 'ready'), null, { timeout: 10000 });
  const condenseMatrix = [];
  for (const pct of [100, 95, 105, 75]) {
    const ms = await measureApply(makeStyle('dark', { styleVersion: 200 + pct, condensePercent: pct }));
    const info = await page.evaluate(() => {
      const ch = document.querySelector('#BOX-01 img.sys-chibi');
      const r = ch ? ch.getBoundingClientRect() : { width: 0, height: 0 };
      const errs = window.__bfErrors.length;
      return { w: Math.round(r.width), h: Math.round(r.height), errs };
    });
    condenseMatrix.push(Object.assign({ pct, ms }, info));
  }

  const avgCycleMs = Number((cycleTimes.reduce((a, b) => a + b, 0) / cycleTimes.length).toFixed(2));
  const sorted = [...cycleTimes].sort((a, b) => a - b);
  const p95CycleMs = sorted[Math.floor(sorted.length * 0.95)];
  const maxCycleMs = sorted[sorted.length - 1];

  return {
    normalColdMs,
    normalWarmMs,
    normalPagedCondense,
    stressBaseInfo,
    stressColdMs,
    stressAnnMs,
    annSanity,
    avgCycleMs,
    p95CycleMs,
    maxCycleMs,
    checkpoints,
    condenseMatrix,
  };
}")"

python3 - "$RAW_OUT" "$OUT_JSON" <<'PY'
import json, re, sys
raw = sys.argv[1]
out_path = sys.argv[2]
m = re.search(r'### Result\s*(.*?)(?:\n### |\Z)', raw, re.S)
payload = m.group(1).strip() if m else raw.strip()
try:
    data = json.loads(payload)
except Exception as e:
    idx = payload.find('{')
    end = payload.rfind('}')
    if idx < 0 or end <= idx:
        sys.stderr.write(raw + "\n")
        raise e
    data = json.loads(payload[idx:end+1])
with open(out_path, 'w') as f:
    json.dump(data, f, indent=2)
print(json.dumps(data, indent=2))
PY
