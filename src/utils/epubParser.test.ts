import test from 'node:test';
import assert from 'node:assert/strict';
import JSZip from 'jszip';
import {
  parseContainerXml,
  parseOpfDocument,
  parseTocDocument,
  resolveRelativePath,
  sanitizeChapterHtml,
  parseEpubFile,
  decodeXmlEntities,
} from './epubParser';
import {
  LAZY_IMAGE_PLACEHOLDER_SRC,
  hydrateChapterHtmlWithImageUrls,
  stripInlineEpubImagesFromHtml,
} from './imageAssetUrl';

test('decodeXmlEntities decodes named, decimal, and hex entities accurately', () => {
  assert.equal(decodeXmlEntities('Tom &amp; Jerry&#8217;s &mdash; &ldquo;hi&rdquo;&#x2026;'), 'Tom & Jerry’s — “hi”…');
  assert.equal(decodeXmlEntities('A&nbsp;B &copy; 2026 &ndash; &lt;tag&gt;'), 'A B © 2026 – <tag>');
});

test('resolveRelativePath handles nested OEBPS and parent directory traversal', () => {
  assert.equal(resolveRelativePath('OEBPS/Text', '../Images/cover.jpg'), 'OEBPS/Images/cover.jpg');
  assert.equal(resolveRelativePath('OEBPS', 'chapter1.xhtml#section2'), 'OEBPS/chapter1.xhtml');
  assert.equal(resolveRelativePath('', 'META-INF/container.xml'), 'META-INF/container.xml');
});

test('parseContainerXml extracts OPF rootfile path', () => {
  const xml = `<?xml version="1.0"?>
  <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
    <rootfiles>
      <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
    </rootfiles>
  </container>`;
  assert.equal(parseContainerXml(xml), 'OEBPS/content.opf');
});

test('parseOpfDocument extracts metadata, spine, cover, and TOC href', () => {
  const opf = `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
    <metadata>
      <dc:title>Starlight Archive</dc:title>
      <dc:creator>Elena Vance</dc:creator>
      <meta name="cover" content="cover-img"/>
    </metadata>
    <manifest>
      <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
      <item id="cover-img" href="images/cover.png" media-type="image/png"/>
      <item id="ch1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
    </manifest>
    <spine toc="ncx">
      <itemref idref="ch1"/>
    </spine>
  </package>`;

  const parsed = parseOpfDocument(opf, 'OEBPS');
  assert.equal(parsed.title, 'Starlight Archive');
  assert.equal(parsed.author, 'Elena Vance');
  assert.equal(parsed.coverHref, 'OEBPS/images/cover.png');
  assert.equal(parsed.tocHref, 'OEBPS/toc.ncx');
  assert.deepEqual(parsed.spineIds, ['ch1']);
});

test('parseTocDocument maps NCX navPoints to resolved hrefs', () => {
  const ncx = `<ncx><navMap>
    <navPoint id="n1"><navLabel><text>Chapter 1: Dawn</text></navLabel><content src="text/ch1.xhtml#top"/></navPoint>
  </navMap></ncx>`;
  const map = parseTocDocument(ncx, false, 'OEBPS');
  assert.equal(map['OEBPS/text/ch1.xhtml'], 'Chapter 1: Dawn');
});

test('sanitizeChapterHtml strips scripts and rewrites image src paths', () => {
  const raw = `<html><body><h1>Chapter One</h1><script>alert(1)</script><iframe src="https://evil.example"></iframe><p onclick="evil()">Hello</p><a href="javascript:alert(1)">Bad Link</a><img/onload=alert(1) src="../images/plate.jpg" alt="Plate"/></body></html>`;
  const result = sanitizeChapterHtml(raw, 'OEBPS/text', {
    'OEBPS/images/plate.jpg': 'data:image/jpeg;base64,AAAA',
  });
  assert.equal(result.extractedTitle, 'Chapter One');
  assert.equal(result.html.includes('<script'), false);
  assert.equal(result.html.includes('<iframe'), false);
  assert.equal(result.html.includes('onclick'), false);
  assert.equal(result.html.includes('onload'), false);
  assert.equal(result.html.includes('javascript:'), false);
  assert.equal(result.html.includes('data:image/jpeg;base64,AAAA'), true);
});


test('parseEpubFile unpacks a complete EPUB binary archive end-to-end', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );
  zip.file(
    'OEBPS/content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata><dc:title>Test Novel</dc:title><dc:creator>Test Author</dc:creator></metadata>
      <manifest>
        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
        <item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/>
        <item id="img1" href="plate.png" media-type="image/png"/>
      </manifest>
      <spine toc="ncx"><itemref idref="c1"/></spine>
    </package>`
  );
  zip.file(
    'OEBPS/toc.ncx',
    `<ncx><navMap><navPoint id="1"><navLabel><text>Prologue</text></navLabel><content src="ch1.xhtml"/></navPoint></navMap></ncx>`
  );
  zip.file(
    'OEBPS/ch1.xhtml',
    `<html><body><h2>Prologue</h2><p>The lantern flickered in the mist.</p><img src="plate.png" alt="Mist"/></body></html>`
  );
  zip.file('OEBPS/plate.png', new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10]));

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'test.epub');
  assert.equal(parsed.book.title, 'Test Novel');
  assert.equal(parsed.book.author, 'Test Author');
  assert.equal(parsed.chapters.length, 1);
  assert.equal(parsed.chapters[0].title, 'Prologue');
  assert.equal(parsed.images.length, 1);
  assert.equal(parsed.images[0].chapterTitle, 'Prologue');
});

test('parseEpubFile resolves case-mismatched and URL-encoded ZIP entries safely', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0"><rootfiles><rootfile full-path="OEBPS/Content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );
  zip.file(
    'oebps/content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata><dc:title>Encoded Archive</dc:title><dc:creator>L. Poe</dc:creator></metadata>
      <manifest>
        <item id="c1" href="Chapter%20One.xhtml" media-type="application/xhtml+xml"/>
      </manifest>
      <spine><itemref idref="c1"/></spine>
    </package>`
  );
  zip.file('OEBPS/Chapter One.xhtml', `<html><body><h1>Start</h1><p>Content here.</p></body></html>`);

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'encoded.epub');
  assert.equal(parsed.book.title, 'Encoded Archive');
  assert.equal(parsed.chapters.length, 1);
  assert.equal(parsed.chapters[0].title, 'Start');
});

test('parseEpubFile synthesizes Cover at index 0 when missing from spine and extracts scoped CSS + fonts', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );
  zip.file(
    'OEBPS/content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata>
        <dc:title>Crimson Rules</dc:title>
        <dc:creator>N. Author</dc:creator>
        <meta name="cover" content="cover-img"/>
      </metadata>
      <manifest>
        <item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>
        <item id="cover-img" href="images/cover.png" media-type="image/png" properties="cover-image"/>
        <item id="style1" href="styles/main.css" media-type="text/css"/>
        <item id="font1" href="fonts/CustomBook.woff2" media-type="font/woff2"/>
        <item id="tocpage" href="text/toc.xhtml" media-type="application/xhtml+xml"/>
        <item id="c1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
      </manifest>
      <spine toc="ncx">
        <itemref idref="tocpage"/>
        <itemref idref="c1"/>
      </spine>
    </package>`
  );
  zip.file(
    'OEBPS/styles/main.css',
    `@font-face { font-family: "BookCustomSerif"; src: url("../fonts/CustomBook.woff2") format("woff2"); }
     body { background-color: #ffffff; font-family: "BookCustomSerif", serif; }
     p.callout { color: #b91c1c; }`
  );
  zip.file('OEBPS/fonts/CustomBook.woff2', new Uint8Array([119, 79, 70, 50, 0, 1, 0, 0, 0, 0, 0, 16, 0, 0, 0, 0]));
  zip.file('OEBPS/images/cover.png', new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10]));
  zip.file(
    'OEBPS/toc.ncx',
    `<ncx><navMap><navPoint id="1"><navLabel><text>Chapter 1</text></navLabel><content src="text/ch1.xhtml"/></navPoint></navMap></ncx>`
  );
  zip.file(
    'OEBPS/text/toc.xhtml',
    `<html><head><link rel="stylesheet" href="../styles/main.css"/></head><body><h1>Contents</h1><p><a href="ch1.xhtml#start">Chapter 1</a></p></body></html>`
  );
  zip.file(
    'OEBPS/text/ch1.xhtml',
    `<html><body><h2 id="start">Chapter 1</h2><p class="callout">Note<a href="#fn1">[1]</a></p><aside id="fn1"><p>Footnote body</p></aside></body></html>`
  );

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'crimson.epub');

  // Index 0 must be synthesized Cover
  assert.equal(parsed.chapters[0].title, 'Cover');
  assert.equal(parsed.chapters[0].htmlContent.includes('data-bf-cover="true"'), true);
  // TOC link is rewritten safely to data-epub-href (no broken relative navigation)
  assert.equal(parsed.chapters[1].htmlContent.includes('data-epub-href="OEBPS/text/ch1.xhtml#start"'), true);
  assert.equal(parsed.chapters[1].htmlContent.includes('href="#"'), true);
  // CSS scoped cleanly without leaking body background, while preserving @font-face
  assert.ok(parsed.book.embeddedCss);
  assert.equal(parsed.book.embeddedCss!.includes('.bookflow-reader-prose.bf-epub-css'), true);
  assert.equal(parsed.book.embeddedCss!.includes('@font-face'), true);
  assert.equal(parsed.book.embeddedCss!.includes('background-color: #ffffff'), false);
  assert.deepEqual(parsed.book.epubFontFamilies, ['BookCustomSerif']);
});

test('parseEpubFile extracts multiple dc:creator authors and produces deterministic content IDs', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="content.opf"/></rootfiles></container>`
  );
  zip.file(
    'content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata>
        <dc:title>Co-Authored Book</dc:title>
        <dc:creator>Ada Lovelace</dc:creator>
        <dc:creator>Charles Babbage</dc:creator>
      </metadata>
      <manifest><item id="c1" href="ch1.xhtml" media-type="application/xhtml+xml"/></manifest>
      <spine><itemref idref="c1"/></spine>
    </package>`
  );
  zip.file('ch1.xhtml', '<html><body><p>Analytical Engine</p></body></html>');
  const buf = await zip.generateAsync({ type: 'arraybuffer' });

  const first = await parseEpubFile(buf, 'a.epub');
  const second = await parseEpubFile(buf, 'b.epub');
  assert.equal(first.book.author, 'Ada Lovelace, Charles Babbage');
  assert.equal(first.book.id, second.book.id);
  assert.match(first.book.id, /^epub_[0-9a-f]{16}_/);

  await assert.rejects(
    () => parseEpubFile(new TextEncoder().encode('garbage').buffer, 'bad.epub'),
    /valid EPUB archive/i
  );
});

test('parseEpubFile with inlineChapterImages: false stores binary Blobs and lazily hydrates chapter images', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>`
  );
  zip.file(
    'OEBPS/content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata>
        <dc:title>Illustrated Archive</dc:title>
        <dc:creator>G. Doré</dc:creator>
        <meta name="cover" content="cover-img"/>
      </metadata>
      <manifest>
        <item id="cover-img" href="images/cover.png" media-type="image/png" properties="cover-image"/>
        <item id="c1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
        <item id="plate1" href="images/plate1.png" media-type="image/png"/>
      </manifest>
      <spine><itemref idref="c1"/></spine>
    </package>`
  );
  const fakePng = new Uint8Array(256);
  fakePng.set([137, 80, 78, 71, 13, 10, 26, 10]);
  zip.file('OEBPS/images/cover.png', fakePng);
  zip.file('OEBPS/images/plate1.png', fakePng);
  zip.file(
    'OEBPS/text/ch1.xhtml',
    `<html><body><h1>Plate Gallery</h1><p><img src="../images/plate1.png" alt="Plate 1"/></p></body></html>`
  );

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'illustrated.epub', { inlineChapterImages: false });

  // Cover & plate stored as binary Blobs with empty dataUrl to avoid 1.33x base64 duplication
  assert.ok(parsed.images.length >= 2);
  for (const img of parsed.images) {
    assert.equal(img.dataUrl, '');
    assert.ok(img.blob instanceof Blob);
    assert.equal(img.blob.size, 256);
    assert.equal(img.byteSize, 256);
  }

  // Chapter HTML must carry placeholder src + data-epub-path (not bloated inline base64)
  const plateChapter = parsed.chapters.find((c) => c.title === 'Plate Gallery');
  assert.ok(plateChapter);
  assert.equal(plateChapter.htmlContent.includes(LAZY_IMAGE_PLACEHOLDER_SRC), true);
  assert.equal(plateChapter.htmlContent.includes('data-epub-path="OEBPS/images/plate1.png"'), true);

  // Hydrate with an active blob: URL
  const hydrated = hydrateChapterHtmlWithImageUrls(plateChapter.htmlContent, {
    'OEBPS/images/plate1.png': 'blob:https://reader.local/plate1',
  });
  assert.equal(hydrated.includes('src="blob:https://reader.local/plate1"'), true);
  assert.equal(hydrated.includes(LAZY_IMAGE_PLACEHOLDER_SRC), false);

  // Strip oversized legacy inline data:image/... URIs from chapter HTML cleanly
  const oversized = 'A'.repeat(2600);
  const legacyHtml = `<p><img src="data:image/png;base64,${oversized}" data-epub-path="OEBPS/images/plate1.png" alt="Legacy"/></p>`;
  const stripped = stripInlineEpubImagesFromHtml(legacyHtml);
  assert.equal(stripped.changed, true);
  assert.equal(stripped.html.includes(LAZY_IMAGE_PLACEHOLDER_SRC), true);
  assert.equal(stripped.html.includes(oversized), false);
});

test('parseEpubFile preserves content when XHTML uses self-closing <script/>, XML namespaces, and Windows backslashes', async () => {
  const { adaptChapterInlineColorsForTheme, sanitizeAndScopeEpubCss } = await import('./epubCss');
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><c:container version="1.0" xmlns:c="urn:oasis:names:tc:opendocument:xmlns:container"><c:rootfiles><c:rootfile full-path="OEBPS\\content.opf" media-type="application/oebps-package+xml"/></c:rootfiles></c:container>`
  );
  zip.file(
    'OEBPS/content.opf',
    `<opf:package xmlns:opf="http://www.idpf.org/2007/opf" xmlns:dc="http://purl.org/dc/elements/1.1/">
      <opf:metadata><dc:title>XHTML Quirks</dc:title><dc:creator>J. Verne</dc:creator></opf:metadata>
      <opf:manifest>
        <opf:item id="c1" href="text\\ch1.xhtml" media-type="application/xhtml+xml"/>
        <opf:item id="css" href="styles\\trap.css" media-type="text/css"/>
      </opf:manifest>
      <opf:spine><opf:itemref idref="c1"/></opf:spine>
    </opf:package>`
  );
  zip.file(
    'OEBPS/styles/trap.css',
    `.hidden-trap { position: absolute; left: 2500px; opacity: 0; font-size: 0px; text-indent: -9999px; visibility: hidden; color: #111111; }
     p.readable { margin-bottom: 12px; color: #000000; }`
  );
  zip.file(
    'OEBPS/text/ch1.xhtml',
    `<xhtml:html xmlns:xhtml="http://www.w3.org/1999/xhtml">
      <xhtml:head><script src="a.js"/><link rel="stylesheet" href="..\\styles\\trap.css"/></xhtml:head>
      <xhtml:body>
        <xhtml:h1>Self Closing Survival</xhtml:h1>
        <xhtml:p class="hidden-trap" style="position: fixed; left: -3000px; opacity: 0; color: #000000; text-align: left;">Visible paragraph text after self-closing script.</xhtml:p>
        <xhtml:script>console.log("trailing script")</xhtml:script>
      </xhtml:body>
    </xhtml:html>`
  );

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'quirks.epub');
  assert.equal(parsed.book.title, 'XHTML Quirks');
  assert.equal(parsed.chapters.length, 1);
  assert.equal(parsed.chapters[0].title, 'Self Closing Survival');
  assert.equal(parsed.chapters[0].htmlContent.includes('Visible paragraph text after self-closing script.'), true);
  assert.equal(parsed.chapters[0].htmlContent.includes('trailing script'), false);

  // Child trap CSS & inline trap styles must be neutralized
  assert.equal(parsed.book.embeddedCss?.includes('2500px'), false);
  assert.equal(parsed.book.embeddedCss?.includes('-9999px'), false);
  assert.equal(parsed.book.embeddedCss?.includes('visibility: hidden'), false);
  assert.equal(parsed.chapters[0].htmlContent.includes('-3000px'), false);
  assert.equal(parsed.chapters[0].htmlContent.includes('text-align: left'), true);

  // Dark theme adaptation strips inline black ink while preserving readable layout styles
  const darkHtml = adaptChapterInlineColorsForTheme(parsed.chapters[0].htmlContent, {
    isDarkTheme: true,
    overrideBookColor: false,
  });
  assert.equal(darkHtml.includes('#000000'), false);
  assert.equal(darkHtml.includes('text-align: left'), true);

  // sanitizeAndScopeEpubCss strips dark ink cleanly on dark theme without destroying classes
  const scoped = sanitizeAndScopeEpubCss(
    'p.note { color: #111111; font-style: italic; }',
    'OEBPS/styles',
    {},
    {}
  );
  assert.equal(scoped.css.includes('font-style: italic'), true);
});

test('parseEpubFile deduplicates identical inline <style> blocks across chapters', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?><container version="1.0"><rootfiles><rootfile full-path="content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>`
  );

  const sharedStyle = 'p.notice { font-style: italic; margin-left: 1em; }';
  const manifestItems: string[] = [];
  const spineItems: string[] = [];
  for (let i = 1; i <= 20; i++) {
    manifestItems.push(`<item id="c${i}" href="ch${i}.xhtml" media-type="application/xhtml+xml"/>`);
    spineItems.push(`<itemref idref="c${i}"/>`);
    zip.file(
      `ch${i}.xhtml`,
      `<html><head><style>${sharedStyle}</style></head><body><p class="notice">Chapter ${i}</p></body></html>`
    );
  }
  zip.file(
    'content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/"><metadata><dc:title>Dedup CSS</dc:title><dc:creator>Author</dc:creator></metadata><manifest>${manifestItems.join('')}</manifest><spine>${spineItems.join('')}</spine></package>`
  );

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'dedup.epub');
  const css = parsed.book.embeddedCss || '';
  const occurrences = css.match(/p\.notice/g)?.length || 0;
  assert.equal(occurrences, 1);
});

test('parseEpubFile rejects EPUBs missing container.xml, OPF file, or readable chapters with clear errors', async () => {
  const noContainer = new JSZip();
  noContainer.file('mimetype', 'application/epub+zip');
  const noContainerBuf = await noContainer.generateAsync({ type: 'arraybuffer' });
  await assert.rejects(
    () => parseEpubFile(noContainerBuf, 'no-container.epub'),
    /missing META-INF\/container\.xml/i
  );

  const noOpf = new JSZip();
  noOpf.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="OEBPS/missing.opf"/></rootfiles></container>`
  );
  const noOpfBuf = await noOpf.generateAsync({ type: 'arraybuffer' });
  await assert.rejects(
    () => parseEpubFile(noOpfBuf, 'no-opf.epub'),
    /missing package OPF file/i
  );

  const emptySpine = new JSZip();
  emptySpine.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="content.opf"/></rootfiles></container>`
  );
  emptySpine.file(
    'content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/"><metadata><dc:title>Empty</dc:title></metadata><manifest></manifest><spine></spine></package>`
  );
  const emptySpineBuf = await emptySpine.generateAsync({ type: 'arraybuffer' });
  await assert.rejects(
    () => parseEpubFile(emptySpineBuf, 'empty.epub'),
    /No readable chapters found/i
  );
});

test('parseEpubFile stress-parses 220 chapters and bounds CSS inline image expansion', async () => {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip');
  zip.file(
    'META-INF/container.xml',
    `<container><rootfiles><rootfile full-path="OEBPS/content.opf"/></rootfiles></container>`
  );

  const tinyPng = new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 13]);
  const manifestItems: string[] = [
    `<item id="css" href="styles/main.css" media-type="text/css"/>`,
  ];
  const spineItems: string[] = [];
  let css = '';
  for (let i = 0; i < 40; i++) {
    zip.file(`OEBPS/images/bg${i}.png`, tinyPng);
    manifestItems.push(`<item id="bg${i}" href="images/bg${i}.png" media-type="image/png"/>`);
    css += `.ornament-${i} { background-image: url("../images/bg${i}.png"); }\n`;
  }
  zip.file('OEBPS/styles/main.css', css);

  for (let c = 0; c < 220; c++) {
    zip.file(
      `OEBPS/text/ch${c}.xhtml`,
      `<html><head><link rel="stylesheet" href="../styles/main.css"/></head><body><h1>Chapter ${c + 1}</h1><p>Long shelf stress chapter ${c + 1} content.</p></body></html>`
    );
    manifestItems.push(`<item id="ch${c}" href="text/ch${c}.xhtml" media-type="application/xhtml+xml"/>`);
    spineItems.push(`<itemref idref="ch${c}"/>`);
  }

  zip.file(
    'OEBPS/content.opf',
    `<package xmlns:dc="http://purl.org/dc/elements/1.1/"><metadata><dc:title>220 Chapter Stress</dc:title><dc:creator>Bench</dc:creator></metadata><manifest>${manifestItems.join('')}</manifest><spine>${spineItems.join('')}</spine></package>`
  );

  const buf = await zip.generateAsync({ type: 'arraybuffer' });
  const parsed = await parseEpubFile(buf, 'stress220.epub', { inlineChapterImages: false });
  assert.equal(parsed.chapters.length, 220);
  assert.equal(parsed.images.length, 40);
  const embeddedDataUrlCount = (parsed.book.embeddedCss?.match(/data:image\/png;base64,/g) || []).length;
  assert.ok(embeddedDataUrlCount <= 32);
});



