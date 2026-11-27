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
} from './epubParser';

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
