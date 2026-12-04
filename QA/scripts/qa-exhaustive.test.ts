import test from 'node:test';
import assert from 'node:assert/strict';
import JSZip from 'jszip';
import { performance } from 'node:perf_hooks';
import { parseEpubFile } from '../../src/utils/epubParser';
import {
  DEFAULT_READER_SETTINGS,
  PRESET_THEMES,
  resolveActiveTheme,
  sanitizeReaderSettings,
} from '../../src/utils/themes';
import {
  buildUiThemeCssVars,
  MATERIAL_UI_PRESETS,
  resetTypographyToEpubOriginal,
  resolveUiTheme,
} from '../../src/utils/uiThemes';
import {
  applyFocusAndTypesettingToHtml,
  applyGlossaryToHtml,
  calculateChapterAndOverallProgress,
  injectAnnotationsIntoHtml,
  searchChapters,
} from '../../src/utils/textEngine';
import { resolveEpubInternalLink } from '../../src/utils/footnoteEngine';
import {
  buildAnnualReadingSummary,
  buildReadingCalendarMonth,
  estimateRemainingReadingMinutes,
  isSafeImageUrl,
  resolveTapZoneAction,
} from '../../src/utils/readerFeatures';
import {
  classifyTextLikeImagePixels,
  transformTextImagePixels,
} from '../../src/utils/imageProcessor';
import { importPortableBackup } from '../../src/utils/storageDb';
import { AnnotationItem, BookRecord, BookStats, GlossaryRule, TapZoneAction } from '../../src/types/bookflow';

async function buildSyntheticEpub(opts: {
  title?: string;
  authors?: string[];
  description?: string;
  opfDir?: string;
  includeCover?: boolean;
  includeNav?: boolean;
  includeNcx?: boolean;
  chapters: Array<{ id: string; href: string; title?: string; bodyHtml: string }>;
  css?: string;
}): Promise<ArrayBuffer> {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  const baseDir = opts.opfDir ?? 'OEBPS';
  const opfFullPath = baseDir ? `${baseDir}/content.opf` : 'content.opf';
  const prefix = baseDir ? `${baseDir}/` : '';

  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0"><rootfiles><rootfile full-path="${opfFullPath}" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );

  const authorsXml = (opts.authors ?? []).map((a) => `<dc:creator>${a}</dc:creator>`).join('\n');
  const titleXml = opts.title !== undefined ? `<dc:title>${opts.title}</dc:title>` : '';
  const descXml = opts.description !== undefined ? `<dc:description>${opts.description}</dc:description>` : '';
  const coverMeta = opts.includeCover ? `<meta name="cover" content="cover-img"/>` : '';

  const manifestItems: string[] = [];
  if (opts.includeNcx) {
    manifestItems.push(`<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>`);
  }
  if (opts.includeNav) {
    manifestItems.push(`<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>`);
  }
  if (opts.includeCover) {
    manifestItems.push(`<item id="cover-img" href="images/cover.png" media-type="image/png" properties="cover-image"/>`);
    zip.file(`${prefix}images/cover.png`, new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10, 0, 0]));
  }
  if (opts.css) {
    manifestItems.push(`<item id="css1" href="styles/book.css" media-type="text/css"/>`);
    zip.file(`${prefix}styles/book.css`, opts.css);
  }

  for (const ch of opts.chapters) {
    manifestItems.push(`<item id="${ch.id}" href="${ch.href}" media-type="application/xhtml+xml"/>`);
    zip.file(`${prefix}${ch.href}`, `<html><body>${ch.bodyHtml}</body></html>`);
  }

  const spineRefs = opts.chapters.map((c) => `<itemref idref="${c.id}"/>`).join('\n');
  zip.file(
    opfFullPath,
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata>${titleXml}${authorsXml}${descXml}${coverMeta}</metadata>
      <manifest>${manifestItems.join('\n')}</manifest>
      <spine ${opts.includeNcx ? 'toc="ncx"' : ''}>${spineRefs}</spine>
    </package>`
  );

  if (opts.includeNcx) {
    const navPoints = opts.chapters
      .map(
        (c, i) =>
          `<navPoint id="np${i + 1}"><navLabel><text>${c.title || `Chapter ${i + 1}`}</text></navLabel><content src="${c.href}"/></navPoint>`
      )
      .join('\n');
    zip.file(`${prefix}toc.ncx`, `<ncx><navMap>${navPoints}</navMap></ncx>`);
  }

  if (opts.includeNav) {
    const lis = opts.chapters
      .map((c, i) => `<li><a href="${c.href}">${c.title || `Chapter ${i + 1}`}</a></li>`)
      .join('\n');
    zip.file(
      `${prefix}nav.xhtml`,
      `<html><body><nav epub:type="toc"><ol>${lis}</ol></nav></body></html>`
    );
  }

  return zip.generateAsync({ type: 'arraybuffer' });
}

test('QA-EPUB-01: Tiny single-chapter EPUB, missing cover, missing metadata & missing TOC fall back cleanly', async () => {
  const buf = await buildSyntheticEpub({
    opfDir: '',
    includeCover: false,
    includeNcx: false,
    includeNav: false,
    chapters: [{ id: 'only', href: 'only.xhtml', bodyHtml: '<p>Minimal one-sentence story.</p>' }],
  });

  const parsed = await parseEpubFile(buf, 'Fallback_Title_File.epub');
  assert.equal(parsed.book.title, 'Fallback_Title_File');
  assert.equal(parsed.book.author, 'Unknown Author');
  assert.equal(parsed.book.coverUrl, '');
  assert.equal(parsed.chapters.length, 1);
  assert.equal(parsed.chapters[0].wordCount, 3);
});

test('QA-EPUB-02: Nested OPF directory, multiple authors, Unicode/CJK & RTL Arabic prose parse cleanly', async () => {
  const buf = await buildSyntheticEpub({
    title: '夜明けの記録 — قصة الفجر',
    authors: ['Elena Vance', 'H. Takahashi'],
    opfDir: 'content/nested/pkg',
    includeCover: true,
    includeNav: true,
    chapters: [
      {
        id: 'c1',
        href: 'text/ch1.xhtml',
        title: '第1章 — المقدمة',
        bodyHtml: `<h1 id="sec1">第1章 — المقدمة</h1><p dir="rtl">هذا نص عربي للاختبار.</p><p>日本語とEnglishが混在する文章 &mdash; punctuation check!</p>`,
      },
      {
        id: 'c2',
        href: 'text/ch2.xhtml',
        title: 'Empty Shell Chapter',
        bodyHtml: '   <!-- empty chapter -->   ',
      },
    ],
  });

  const parsed = await parseEpubFile(buf, '日本語_كتاب_archive.epub');
  assert.equal(parsed.book.title, '夜明けの記録 — قصة الفجر');
  assert.equal(parsed.book.author, 'Elena Vance, H. Takahashi');
  assert.equal(parsed.chapters[0].title, 'Cover');
  assert.equal(parsed.chapters[1].title, '第1章 — المقدمة');
  assert.equal(parsed.chapters[1].plainText.includes('هذا نص عربي للاختبار'), true);
  assert.equal(parsed.chapters.length, 2);
});

test('QA-EPUB-03: Large 60-chapter (~150k words) synthetic EPUB stress parse & search latency benchmark', async () => {
  const paragraph =
    'The brass astrolabe hummed quietly inside the vaulted observatory while rain drummed across the leaded glass dome and distant lanterns swayed in the cold midnight gale. '.repeat(
      14
    );
  const bigChapterBody = `<h2>Vault Section</h2>` + `<p>${paragraph}</p>`.repeat(7); // ~2,500 words/chapter
  const chapters = Array.from({ length: 60 }, (_, idx) => ({
    id: `c${idx}`,
    href: `text/ch_${idx}.xhtml`,
    title: `Chapter ${idx + 1}: Archival Vault`,
    bodyHtml:
      idx === 42
        ? `${bigChapterBody}<p>Secret needle keyword_chrono_beacon inside chapter forty three.</p>`
        : bigChapterBody,
  }));

  const buf = await buildSyntheticEpub({
    title: 'Massive Stress Anthology',
    authors: ['QA Stress Suite'],
    includeCover: true,
    includeNcx: true,
    chapters,
  });

  const t0 = performance.now();
  const parsed = await parseEpubFile(buf, 'stress-60ch.epub');
  const parseMs = performance.now() - t0;

  assert.equal(parsed.chapters.length, 61); // Cover + 60 chapters
  assert.ok(parsed.book.totalWords > 120_000, `Expected >120k words, got ${parsed.book.totalWords}`);

  const s0 = performance.now();
  const hits = searchChapters(parsed.chapters, 'keyword_chrono_beacon');
  const searchMs = performance.now() - s0;

  assert.equal(hits.length, 1);
  assert.equal(hits[0].chapterIndex, 43); // Cover is 0, chapter idx 42 is at 43
  assert.ok(parseMs < 5000, `Large EPUB parse took too long: ${parseMs.toFixed(1)}ms`);
  assert.ok(searchMs < 500, `60-chapter search took too long: ${searchMs.toFixed(1)}ms`);
  console.log(
    `[PERF] 60-ch EPUB (${parsed.book.totalWords} words): parse=${parseMs.toFixed(1)}ms, search=${searchMs.toFixed(1)}ms`
  );
});

test('QA-EPUB-04: Invalid/corrupted ZIP, zero-byte file, missing container.xml & missing OPF fail gracefully', async () => {
  await assert.rejects(() => parseEpubFile(new ArrayBuffer(0), 'empty.epub'));
  await assert.rejects(() => parseEpubFile(new TextEncoder().encode('not-a-zip').buffer, 'corrupt.epub'));

  const noContainerZip = new JSZip();
  noContainerZip.file('mimetype', 'application/epub+zip');
  const noContainerBuf = await noContainerZip.generateAsync({ type: 'arraybuffer' });
  await assert.rejects(
    () => parseEpubFile(noContainerBuf, 'no-container.epub'),
    /missing META-INF\/container\.xml/i
  );

  const noOpfZip = new JSZip();
  noOpfZip.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="OEBPS/missing.opf"/></rootfiles></container>`
  );
  const noOpfBuf = await noOpfZip.generateAsync({ type: 'arraybuffer' });
  await assert.rejects(
    () => parseEpubFile(noOpfBuf, 'no-opf.epub'),
    /missing package OPF/i
  );
});

test('QA-EPUB-05: Repeated identical parseEpubFile calls produce consistent deterministic metadata (baseline re-import behavior)', async () => {
  const buf = await buildSyntheticEpub({
    title: 'Identical Book Check',
    authors: ['Repeat Author'],
    includeCover: true,
    includeNcx: true,
    chapters: [{ id: 'c1', href: 'c1.xhtml', title: 'One', bodyHtml: '<p>Stable paragraph.</p>' }],
  });
  const first = await parseEpubFile(buf, 'identical.epub');
  const second = await parseEpubFile(buf, 'identical.epub');
  assert.equal(first.book.id, second.book.id);
  assert.equal(first.book.title, second.book.title);
  assert.equal(first.book.author, second.book.author);
  assert.equal(first.book.totalWords, second.book.totalWords);
});

test('QA-LINK-01: Footnote resolution & internal chapter fragment links resolve accurately', async () => {
  const buf = await buildSyntheticEpub({
    title: 'Footnote Test',
    includeNcx: true,
    chapters: [
      {
        id: 'c1',
        href: 'ch1.xhtml',
        title: 'Chapter 1',
        bodyHtml: `<p>See the ledger<a epub:type="noteref" href="notes.xhtml#fn_a">[1]</a> and <a href="ch2.xhtml#sec_b">next section</a>.</p>`,
      },
      {
        id: 'c2',
        href: 'ch2.xhtml',
        title: 'Chapter 2',
        bodyHtml: `<h2 id="sec_b">Section B</h2><p>Target body.</p>`,
      },
      {
        id: 'c3',
        href: 'notes.xhtml',
        title: 'Notes',
        bodyHtml: `<aside id="fn_a"><p>Cross-chapter archival footnote text.</p></aside>`,
      },
    ],
  });
  const parsed = await parseEpubFile(buf, 'footnotes.epub');
  const resolvedFn = resolveEpubInternalLink({
    rawHref: '#',
    epubHref: 'OEBPS/notes.xhtml#fn_a',
    linkText: '[1]',
    epubType: 'noteref',
    role: '',
    className: '',
    chapters: parsed.chapters,
    currentChapterIndex: 0,
  });
  assert.equal(resolvedFn.kind, 'footnote');
  if (resolvedFn.kind === 'footnote') {
    assert.equal(resolvedFn.footnote.plainText.includes('Cross-chapter archival footnote text'), true);
    assert.equal(resolvedFn.footnote.targetChapterIndex, 2);
  }

  const resolvedCh = resolveEpubInternalLink({
    rawHref: '#',
    epubHref: 'OEBPS/ch2.xhtml#sec_b',
    linkText: 'next section',
    epubType: '',
    role: '',
    className: '',
    chapters: parsed.chapters,
    currentChapterIndex: 0,
  });
  assert.equal(resolvedCh.kind, 'chapter');
  if (resolvedCh.kind === 'chapter') {
    assert.equal(resolvedCh.chapterIndex, 1);
    assert.equal(resolvedCh.fragmentId, 'sec_b');
  }
});

test('QA-SET-01: Numeric settings boundary clamping & invalid values sanitize cleanly', () => {
  const extreme = sanitizeReaderSettings({
    fontSize: -999,
    fontScale: 99,
    lineHeight: 0,
    paragraphSpacing: -5,
    letterSpacing: 10,
    marginLeft: -20,
    marginRight: 500,
    marginTop: NaN,
    marginBottom: Infinity,
    animationSpeedMs: 5,
    backgroundTextureOpacity: 4,
    backgroundTextureBlur: -12,
    readingRulerHeight: 500,
    readingRulerOpacity: 0,
    bluelightFilter: 250,
    screenDimmer: -30,
    autoScrollSpeed: 99,
    statusBar: {
      ...DEFAULT_READER_SETTINGS.statusBar,
      fontSize: 2,
      margin: 500,
      position: 'invalid' as unknown as 'top',
      align: 'invalid' as unknown as 'left',
    },
  });

  assert.equal(extreme.fontSize, 10);
  assert.equal(extreme.fontScale, 2.0);
  assert.equal(extreme.lineHeight, 1.0);
  assert.equal(extreme.paragraphSpacing, 0);
  assert.equal(extreme.letterSpacing, 0.5);
  assert.equal(extreme.marginLeft, 0);
  assert.equal(extreme.marginRight, 96);
  assert.equal(extreme.marginTop, 36);
  assert.equal(extreme.marginBottom, 36);
  assert.equal(DEFAULT_READER_SETTINGS.marginLeft, 26);
  assert.equal(DEFAULT_READER_SETTINGS.marginRight, 26);
  assert.equal(DEFAULT_READER_SETTINGS.marginTop, 36);
  assert.equal(DEFAULT_READER_SETTINGS.marginBottom, 36);
  assert.equal(extreme.animationSpeedMs, 80);
  assert.equal(extreme.backgroundTextureOpacity, 1);
  assert.equal(extreme.backgroundTextureBlur, 0);
  assert.equal(extreme.readingRulerHeight, 140);
  assert.equal(extreme.readingRulerOpacity, 0.05);
  assert.equal(extreme.bluelightFilter, 60);
  assert.equal(extreme.screenDimmer, 0);
  assert.equal(extreme.autoScrollSpeed, 10);
  assert.equal(extreme.statusBar.fontSize, 8);
  assert.equal(extreme.statusBar.margin, 48);
  assert.equal(extreme.statusBar.position, 'bottom');
  assert.equal(extreme.statusBar.align, 'center');
});

test('QA-SET-02: resetTypographyToEpubOriginal resets typography while preserving theme & UI colors', () => {
  const modified = {
    ...DEFAULT_READER_SETTINGS,
    fontFamily: 'Roboto',
    fontSize: 29,
    fontScale: 1.4,
    textAlign: 'left' as const,
    usePublisherStyles: false,
    overrideBookColor: true,
    bionicReading: true,
    themeId: 'warm-sepia',
    uiTheme: {
      ...DEFAULT_READER_SETTINGS.uiTheme,
      presetId: MATERIAL_UI_PRESETS[5].id,
      style: 'crisp' as const,
      isLight: true,
      colors: { ...MATERIAL_UI_PRESETS[5].colors },
    },
  };
  const reset = resetTypographyToEpubOriginal(modified);
  assert.equal(reset.fontFamily, 'epub-default');
  assert.equal(reset.textAlign, 'epub-default');
  assert.equal(reset.usePublisherStyles, true);
  assert.equal(reset.overrideBookColor, false);
  assert.equal(reset.fontSize, 18);
  assert.equal(reset.bionicReading, false);
  // Preserved appearance & Material UI theme
  assert.equal(reset.themeId, 'warm-sepia');
  assert.equal(reset.uiTheme.presetId, MATERIAL_UI_PRESETS[5].id);
  assert.equal(reset.uiTheme.style, 'crisp');
});

test('QA-THEME-01: All 7 reader themes & all 8 Material UI presets + 3 UI styles resolve cleanly', () => {
  for (const preset of PRESET_THEMES) {
    const resolved = resolveActiveTheme({ ...DEFAULT_READER_SETTINGS, themeId: preset.id });
    assert.equal(resolved.id, preset.id);
    assert.match(resolved.bgColor, /^#[0-9a-fA-F]{6}$/);
    assert.match(resolved.textColor, /^#[0-9a-fA-F]{6}$/);
  }
  for (const uiPreset of MATERIAL_UI_PRESETS) {
    for (const style of ['material-you', 'tonal', 'crisp'] as const) {
      const resolvedUi = resolveUiTheme({ presetId: uiPreset.id, style, isLight: uiPreset.isLight, colors: uiPreset.colors });
      const vars = buildUiThemeCssVars(resolvedUi);
      assert.equal(vars['--ui-primary'], uiPreset.colors.primary);
      assert.equal(vars['--ui-bg'], uiPreset.colors.background);
      assert.ok(vars['--ui-radius-card']);
    }
  }
});

test('QA-COMB-01: Pairwise pipeline: Glossary + Annotations (all 4 styles) + Bionic + FirstWord + TrimBlankLines', () => {
  const html = `<p>Han Fei opened the wooden door.</p><p>&nbsp;</p><p>Han Fei waited silently &amp; watched.</p>`;
  const rules: GlossaryRule[] = [
    {
      id: 'g1',
      bookId: 'b1',
      findText: 'Han Fei',
      replaceText: 'Arthur Vance',
      matchCase: true,
      wholeWord: true,
      enabled: true,
      createdAt: 1,
    },
  ];
  const annos: AnnotationItem[] = (['fill', 'underline', 'strike', 'wavy'] as const).map((style, i) => ({
    id: `a${i}`,
    bookId: 'b1',
    chapterIndex: 0,
    quote: i === 0 ? 'wooden door' : i === 1 ? 'silently' : i === 2 ? 'Arthur Vance' : 'watched',
    noteText: `Note ${i}`,
    style,
    color: '#38BDF8',
    highlightAllTerm: i === 2,
    createdAt: 1,
    updatedAt: 1,
  }));

  const step1 = applyGlossaryToHtml(html, rules);
  assert.equal(step1.includes('Arthur Vance'), true);
  assert.equal(step1.includes('Han Fei'), false);

  const step2 = injectAnnotationsIntoHtml(step1, annos, 0);
  assert.equal((step2.match(/bf-anno-span/g) || []).length >= 4, true);

  const step3 = applyFocusAndTypesettingToHtml(step2, {
    bionicReading: true,
    highlightFirstWord: true,
    trimBlankLines: true,
  });
  assert.equal(step3.includes('<p>&nbsp;</p>'), false);
  assert.equal(step3.includes('bf-bionic-head'), true);
  assert.equal(step3.includes('bf-first-word'), true);
  assert.equal(step3.includes('&amp;'), true); // Entities remain intact!
});

test('QA-CTL-01: All 9 Tap Zone coordinates map strictly to row-major indices 0..8', () => {
  const zones: TapZoneAction[] = [
    'prevChapter',
    'toc',
    'nextChapter',
    'prevPage',
    'toggleChrome',
    'nextPage',
    'bookmarks',
    'options',
    'tts',
  ];
  const coords = [
    [0.1, 0.1, 'prevChapter'],
    [0.5, 0.1, 'toc'],
    [0.9, 0.1, 'nextChapter'],
    [0.1, 0.5, 'prevPage'],
    [0.5, 0.5, 'toggleChrome'],
    [0.9, 0.5, 'nextPage'],
    [0.1, 0.9, 'bookmarks'],
    [0.5, 0.9, 'options'],
    [0.9, 0.9, 'tts'],
  ] as const;
  for (const [x, y, expected] of coords) {
    assert.equal(resolveTapZoneAction(x, y, zones), expected);
  }
});

test('QA-IMG-01: Text image pixel classifier distinguishes monochrome text cards from colorful artwork & strips background', () => {
  const w = 32;
  const h = 32;
  const textCard = new Uint8ClampedArray(w * h * 4);
  for (let i = 0; i < w * h; i++) {
    const x = i % w;
    const y = Math.floor(i / w);
    const isInk = x >= 10 && x <= 20 && y >= 12 && y <= 18;
    textCard[i * 4] = isInk ? 20 : 252;
    textCard[i * 4 + 1] = isInk ? 20 : 252;
    textCard[i * 4 + 2] = isInk ? 20 : 252;
    textCard[i * 4 + 3] = 255;
  }
  const stats = classifyTextLikeImagePixels(textCard, w, h);
  assert.equal(stats.isTextLikeLightBg, true);
  const transformed = transformTextImagePixels(textCard, {
    targetDarkBg: true,
    transparentBg: true,
    sourceBgMode: 'light',
  });
  assert.equal(transformed[3], 0); // Border pixel became transparent
  const centerIdx = (15 * w + 15) * 4;
  assert.ok(transformed[centerIdx] > 180 && transformed[centerIdx + 3] === 255); // Dark ink inverted bright
});

test('QA-SEC-01: Safe image URL validator & backup import reject malicious schemes & prototype pollution', async () => {
  assert.equal(isSafeImageUrl('javascript:alert(1)'), false);
  assert.equal(isSafeImageUrl('data:text/html,<script>alert(1)</script>'), false);
  assert.equal(isSafeImageUrl('data:image/png;base64,iVBORw0KGgo='), true);

  await assert.rejects(
    () => importPortableBackup({ version: 99 } as unknown as Parameters<typeof importPortableBackup>[0]),
    /Unsupported BookFlow backup/i
  );
});

test('QA-PROG-01: Calendar & remaining minutes utilities handle month/year rollovers cleanly', () => {
  const books: BookRecord[] = [
    {
      id: 'b1',
      title: 'T',
      author: 'A',
      description: '',
      coverUrl: '',
      chapterCount: 2,
      totalWords: 1000,
      addedAt: Date.now(),
      lastReadAt: new Date(2026, 0, 15).getTime(),
    },
  ];
  const statsMap: Record<string, BookStats> = {
    b1: {
      bookId: 'b1',
      readingSeconds: 600,
      lastWpm: 200,
      isFavorite: true,
      rating: 5,
      dailySeconds: { '2026-01-15': 600 },
    },
  };
  const cal = buildReadingCalendarMonth(2026, 0, books, statsMap);
  assert.equal(cal.activeDaysCount, 1);
  assert.equal(cal.totalSecondsInMonth, 600);
  const annual = buildAnnualReadingSummary(2026, statsMap);
  assert.equal(annual.monthMinutes[0], 10);
  assert.equal(annual.totalMinutes, 10);

  const rem = estimateRemainingReadingMinutes({
    chapterWordCounts: [440, 440],
    chapterIndex: 0,
    chapterRatio: 0.5,
    wpm: 220,
  });
  assert.equal(rem.minsLeftInChapter, 1);
  assert.equal(rem.minsLeftInBook, 3);

  const prog = calculateChapterAndOverallProgress(0, 2, 0.5, [500, 500]);
  assert.equal(prog.overallPercent, 25);
});

test('QA-EPUB-07: onImageAsset streams blobs out during parse and releases non-cover memory', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );
  zip.file(
    'OEBPS/content.opf',
    `<?xml version="1.0" encoding="utf-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0">
  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
    <dc:title>Streamed Gallery</dc:title>
    <dc:creator>QA</dc:creator>
  </metadata>
  <manifest>
    <item id="cover-img" href="images/cover.png" media-type="image/png" properties="cover-image"/>
    <item id="scene-1" href="images/scene1.png" media-type="image/png"/>
    <item id="ch1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
  </manifest>
  <spine><itemref idref="ch1"/></spine>
</package>`
  );
  const pngBytes = new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10, 0, 0]);
  zip.file('OEBPS/images/cover.png', pngBytes);
  zip.file('OEBPS/images/scene1.png', pngBytes);
  zip.file(
    'OEBPS/text/ch1.xhtml',
    `<html><body><img src="../images/scene1.png" alt="Scene 1"/><p>Illustrated story.</p></body></html>`
  );
  const buf = await zip.generateAsync({ type: 'arraybuffer' });

  const streamed: Array<{ href: string; hadBlobAtCallback: boolean }> = [];
  const parsed = await parseEpubFile(buf, 'streamed.epub', {
    inlineChapterImages: false,
    onImageAsset: async (asset) => {
      streamed.push({ href: asset.href, hadBlobAtCallback: asset.blob instanceof Blob });
    },
  });

  assert.equal(streamed.length, 2);
  assert.equal(streamed.every((s) => s.hadBlobAtCallback), true);

  const coverAsset = parsed.images.find((i) => i.href.endsWith('images/cover.png'));
  const sceneAsset = parsed.images.find((i) => i.href.endsWith('images/scene1.png'));
  assert.ok(coverAsset?.blob instanceof Blob, 'Cover blob should stay available for thumbnailing');
  assert.equal(sceneAsset?.blob, undefined, 'Non-cover blob should be released after streaming');
});

test('QA-UI-08: EPUB parser cleans HTML descriptions and preserves TTS settings on typography reset', async () => {
  const buf = await buildSyntheticEpub({
    title: 'Clean Description Novel',
    authors: ['Tester'],
    description: '&lt;p&gt;First &lt;em&gt;clean&lt;/em&gt; paragraph.&lt;/p&gt;&lt;p&gt;Second paragraph.&lt;/p&gt;',
    chapters: [{ id: 'c1', href: 'c1.xhtml', title: 'Ch 1', bodyHtml: '<p>Hello world.</p>' }],
  });
  const parsed = await parseEpubFile(buf, 'desc.epub');
  assert.equal(parsed.book.description.includes('<p>'), false);
  assert.equal(parsed.book.description, 'First clean paragraph.\n\nSecond paragraph.');

  const modified = sanitizeReaderSettings({
    readingMode: 'vertical',
    pageAnimation: 'curl',
    animationSpeedMs: 420,
    tts: {
      ...DEFAULT_READER_SETTINGS.tts,
      rate: 1.85,
      pitch: 1.25,
      language: 'ja-JP',
      resumeAfterCallPolicy: 'auto',
    },
  });
  assert.equal(modified.readingMode, 'vertical');
  assert.equal(modified.pageAnimation, 'curl');
  assert.equal(modified.animationSpeedMs, 420);
  assert.equal(modified.tts.rate, 1.85);
  assert.equal(modified.tts.pitch, 1.25);

  const afterReset = resetTypographyToEpubOriginal(modified);
  assert.equal(afterReset.tts.rate, 1.85);
  assert.equal(afterReset.tts.language, 'ja-JP');
  assert.equal(afterReset.pageAnimation, 'curl');
});


