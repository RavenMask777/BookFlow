import test from 'node:test';
import assert from 'node:assert/strict';
import JSZip from 'jszip';
import { parseEpubFile } from './epubParser';
import { sanitizeAndScopeEpubCss, sanitizeRuntimeEmbeddedCss } from './epubCss';
import {
  CURATED_READING_FONTS,
  HELVETICA_CSS_STACK,
  bookHasRealEmbeddedFonts,
  buildGoogleFontsUrlForPresets,
  cssContainsEmbeddedFontData,
  findCuratedReadingFont,
  resolveEffectiveBodyWeight,
  resolveEffectiveFontSelection,
} from './readingFonts';
import { resetTypographyToEpubOriginal } from './uiThemes';
import { DEFAULT_READER_SETTINGS } from './themes';

function makeValidSfntHeader(flavor: 'ttf' | 'otf' = 'ttf'): Uint8Array {
  const bytes = new Uint8Array(64);
  if (flavor === 'otf') {
    bytes[0] = 0x4f; // 'O'
    bytes[1] = 0x54; // 'T'
    bytes[2] = 0x54; // 'T'
    bytes[3] = 0x4f; // 'O'
  } else {
    bytes[0] = 0x00;
    bytes[1] = 0x01;
    bytes[2] = 0x00;
    bytes[3] = 0x00;
  }
  return bytes;
}

async function buildMockEpub(params: {
  fileName: string;
  title: string;
  language?: string;
  css?: string;
  chapterBodyHtml: string;
  fonts?: Array<{ path: string; mediaType: string; bytes: Uint8Array }>;
}): Promise<{ buffer: ArrayBuffer; fileName: string }> {
  const zip = new JSZip();
  zip.file('mimetype', 'application/epub+zip', { compression: 'STORE' });
  zip.file(
    'META-INF/container.xml',
    `<?xml version="1.0"?>
    <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
      <rootfiles>
        <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
      </rootfiles>
    </container>`
  );

  const fontItems = (params.fonts || [])
    .map(
      (f, idx) =>
        `<item id="font_${idx}" href="${f.path}" media-type="${f.mediaType}"/>`
    )
    .join('\n      ');

  const cssItem = params.css
    ? `<item id="main_css" href="styles/book.css" media-type="text/css"/>`
    : '';

  zip.file(
    'OEBPS/content.opf',
    `<?xml version="1.0" encoding="utf-8"?>
    <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="uid" xmlns:dc="http://purl.org/dc/elements/1.1/">
      <metadata>
        <dc:title>${params.title}</dc:title>
        <dc:creator>Test Author</dc:creator>
        <dc:language>${params.language || 'en'}</dc:language>
      </metadata>
      <manifest>
        ${cssItem}
        ${fontItems}
        <item id="ch1" href="text/ch1.xhtml" media-type="application/xhtml+xml"/>
        <item id="ch2" href="text/ch2.xhtml" media-type="application/xhtml+xml"/>
      </manifest>
      <spine>
        <itemref idref="ch1"/>
        <itemref idref="ch2"/>
      </spine>
    </package>`
  );

  if (params.css) {
    zip.file('OEBPS/styles/book.css', params.css);
  }
  for (const font of params.fonts || []) {
    zip.file(`OEBPS/${font.path}`, font.bytes);
  }

  zip.file(
    'OEBPS/text/ch1.xhtml',
    `<?xml version="1.0" encoding="utf-8"?>
    <html xmlns="http://www.w3.org/1999/xhtml">
      <head><title>Chapter I</title></head>
      <body>${params.chapterBodyHtml}</body>
    </html>`
  );
  zip.file(
    'OEBPS/text/ch2.xhtml',
    `<?xml version="1.0" encoding="utf-8"?>
    <html xmlns="http://www.w3.org/1999/xhtml">
      <head><title>Chapter II</title></head>
      <body><h1>Chapter II</h1><p>Second chapter verification paragraph with — em dash.</p></body>
    </html>`
  );

  const buffer = await zip.generateAsync({ type: 'arraybuffer' });
  return { buffer, fileName: params.fileName };
}

test('Curated reading font library includes all 27 recommended fonts across Sans-serif, Serif, and Rounded', () => {
  assert.equal(CURATED_READING_FONTS.length, 27);
  const sans = CURATED_READING_FONTS.filter((f) => f.category === 'sans');
  const serif = CURATED_READING_FONTS.filter((f) => f.category === 'serif');
  const rounded = CURATED_READING_FONTS.filter((f) => f.category === 'rounded');

  assert.equal(sans.length, 12);
  assert.equal(serif.length, 10);
  assert.equal(rounded.length, 5);

  const expectedFamilies = [
    'Helvetica',
    'Inter',
    'Roboto',
    'Noto Sans',
    'Open Sans',
    'Lato',
    'Source Sans 3',
    'Nunito Sans',
    'Atkinson Hyperlegible',
    'IBM Plex Sans',
    'Work Sans',
    'Manrope',
    'Literata',
    'Source Serif 4',
    'Lora',
    'Merriweather',
    'Noto Serif',
    'Libre Baskerville',
    'Crimson Pro',
    'Charter',
    'Bitter',
    'EB Garamond',
    'Nunito',
    'Quicksand',
    'Rubik',
    'Varela Round',
    'Comfortaa',
  ];

  for (const name of expectedFamilies) {
    const found = findCuratedReadingFont(name);
    assert.ok(found, `Missing curated reading font preset: ${name}`);
    assert.ok(found.supportedWeights.includes(400), `${name} must support Regular 400`);
  }

  const googleUrl = buildGoogleFontsUrlForPresets([
    findCuratedReadingFont('Literata')!,
    findCuratedReadingFont('Varela Round')!,
  ]);
  assert.ok(googleUrl);
  assert.match(googleUrl, /Literata/);
  assert.match(googleUrl, /Varela\+Round:wght@400/);
  assert.match(googleUrl, /display=swap/);
});

test('Scenario 1: EPUB with NO embedded fonts defaults automatically to Helvetica', async () => {
  const { buffer, fileName } = await buildMockEpub({
    fileName: 'plain-no-fonts.epub',
    title: 'Plain Text Book',
    chapterBodyHtml: '<h1>Chapter I</h1><p>No font CSS or font binaries included.</p>',
  });

  const parsed = await parseEpubFile(buffer, fileName);
  assert.equal(parsed.book.hasEmbeddedFonts, false);
  assert.equal(parsed.book.epubFontFamilies, undefined);
  assert.equal(bookHasRealEmbeddedFonts(parsed.book), false);

  const resolved = resolveEffectiveFontSelection({
    fontFamily: DEFAULT_READER_SETTINGS.fontFamily,
    usePublisherStyles: true,
    bookHasEmbeddedFonts: bookHasRealEmbeddedFonts(parsed.book),
    customFonts: [],
  });
  assert.equal(resolved.appliedDefaultHelvetica, true);
  assert.equal(resolved.displayLabel, 'Helvetica (Default)');
  assert.equal(resolved.activeFontStack, HELVETICA_CSS_STACK);
});

test('Scenario 2: EPUB WITH embedded font file preserves original EPUB typography by default', async () => {
  const { buffer, fileName } = await buildMockEpub({
    fileName: 'embedded-single.epub',
    title: 'Embedded Typography Book',
    css: `
      @font-face {
        font-family: "CustomBookSerif";
        src: url("../fonts/CustomBookSerif.ttf") format("truetype");
        font-weight: 400;
      }
      body { font-family: "CustomBookSerif", serif; }
    `,
    fonts: [
      {
        path: 'fonts/CustomBookSerif.ttf',
        mediaType: 'font/ttf',
        bytes: makeValidSfntHeader('ttf'),
      },
    ],
    chapterBodyHtml: '<h1>Chapter I</h1><p>Styled with real embedded TrueType font bytes.</p>',
  });

  const parsed = await parseEpubFile(buffer, fileName);
  assert.equal(parsed.book.hasEmbeddedFonts, true);
  assert.deepEqual(parsed.book.epubFontFamilies, ['CustomBookSerif']);
  assert.equal(cssContainsEmbeddedFontData(parsed.book.embeddedCss), true);
  assert.equal(bookHasRealEmbeddedFonts(parsed.book), true);

  const resolved = resolveEffectiveFontSelection({
    fontFamily: 'epub-default',
    usePublisherStyles: true,
    bookHasEmbeddedFonts: true,
    customFonts: [],
  });
  assert.equal(resolved.activeFontStack, null);
  assert.equal(resolved.appliedDefaultHelvetica, false);
  assert.equal(resolved.displayLabel, 'EPUB Original');
});

test('Scenario 3: EPUB declaring CSS font-family & broken @font-face WITHOUT font files is treated as unembedded -> Helvetica + weight >= 400', async () => {
  const { buffer, fileName } = await buildMockEpub({
    fileName: 'css-only-no-binaries.epub',
    title: 'CSS Font Declaration Only',
    css: `
      @font-face {
        font-family: "PhantomSerif";
        src: url("../fonts/missing-file.ttf") format("truetype");
      }
      body { font-family: "PhantomSerif", "Georgia", serif; font-weight: 200; }
      p { font-weight: 300; font-family: "Times New Roman", serif; }
      h1 { font-weight: 700; }
    `,
    chapterBodyHtml: '<h1>Chapter I</h1><p>Declares PhantomSerif and thin 200/300 weights with zero real font files.</p>',
  });

  const parsed = await parseEpubFile(buffer, fileName);
  assert.equal(parsed.book.hasEmbeddedFonts, false);
  assert.equal(parsed.book.epubFontFamilies, undefined);
  assert.equal(cssContainsEmbeddedFontData(parsed.book.embeddedCss), false);
  assert.doesNotMatch(parsed.book.embeddedCss || '', /@font-face/i);
  assert.doesNotMatch(parsed.book.embeddedCss || '', /font-weight:\s*(?:200|300)\b/);
  assert.match(parsed.book.embeddedCss || '', /font-weight:\s*400;/);

  const runtimeNormalized = sanitizeRuntimeEmbeddedCss(
    '.bookflow-reader-prose p { font-weight: 100; } .bookflow-reader-prose strong { font-weight: 700; }',
    { isDarkTheme: false, overrideBookColor: false }
  );
  assert.match(runtimeNormalized, /p\s*\{\s*font-weight:\s*400;\s*\}/);
  assert.match(runtimeNormalized, /strong\s*\{\s*font-weight:\s*700;\s*\}/);

  const resolved = resolveEffectiveFontSelection({
    fontFamily: 'epub-default',
    usePublisherStyles: true,
    bookHasEmbeddedFonts: bookHasRealEmbeddedFonts(parsed.book),
    customFonts: [],
  });
  assert.equal(resolved.appliedDefaultHelvetica, true);
  assert.equal(resolved.activeFontStack, HELVETICA_CSS_STACK);
});

test('Scenario 4: EPUB with MULTIPLE embedded font families preserves all families and supports override & restore', async () => {
  const { buffer, fileName } = await buildMockEpub({
    fileName: 'multi-embedded.epub',
    title: 'Dual Font Book',
    css: `
      @font-face {
        font-family: "BookHeadingDisplay";
        src: url("../fonts/HeadingDisplay.otf") format("opentype");
        font-weight: 600;
      }
      @font-face {
        font-family: "BookProseText";
        src: url("../fonts/BookProseText.ttf") format("truetype");
        font-weight: 400;
      }
      h1 { font-family: "BookHeadingDisplay", serif; }
      p { font-family: "BookProseText", serif; }
    `,
    fonts: [
      { path: 'fonts/HeadingDisplay.otf', mediaType: 'font/otf', bytes: makeValidSfntHeader('otf') },
      { path: 'fonts/BookProseText.ttf', mediaType: 'font/ttf', bytes: makeValidSfntHeader('ttf') },
    ],
    chapterBodyHtml: '<h1>Heading In Display Font</h1><p>Body in BookProseText.</p>',
  });

  const parsed = await parseEpubFile(buffer, fileName);
  assert.equal(parsed.book.hasEmbeddedFonts, true);
  assert.deepEqual(parsed.book.epubFontFamilies, ['BookHeadingDisplay', 'BookProseText']);

  const override = resolveEffectiveFontSelection({
    fontFamily: 'Literata',
    usePublisherStyles: true,
    bookHasEmbeddedFonts: true,
    customFonts: [],
  });
  assert.equal(override.isForced, true);
  assert.equal(override.displayLabel, 'Literata');
  assert.ok(override.activeFontStack?.startsWith("'Literata'"));
  assert.equal(override.familyToLoad, 'Literata');

  const restoredSettings = resetTypographyToEpubOriginal({
    ...DEFAULT_READER_SETTINGS,
    fontFamily: 'Literata',
    fontWeight: 500,
    fontWeightBold: true,
  });
  assert.equal(restoredSettings.fontFamily, 'epub-default');
  assert.equal(restoredSettings.fontWeight, 400);
  assert.equal(restoredSettings.fontWeightBold, false);

  const afterRestore = resolveEffectiveFontSelection({
    fontFamily: restoredSettings.fontFamily,
    usePublisherStyles: restoredSettings.usePublisherStyles,
    bookHasEmbeddedFonts: true,
    customFonts: [],
  });
  assert.equal(afterRestore.activeFontStack, null);
  assert.equal(afterRestore.displayLabel, 'EPUB Original');
});

test('Scenario 5: Multilingual Unicode preservation, fallback stacks, and non-synthesized font weights', async () => {
  const multilingualSample =
    'English prose, Français été, 日本語の小説, 한국어 문장, Ελληνικά, Кириллица — “Quotes” & ½.';
  const { buffer, fileName } = await buildMockEpub({
    fileName: 'multilingual.epub',
    title: 'Multilingual Anthology',
    language: 'ja',
    chapterBodyHtml: `<h1>Multilingual</h1><p>${multilingualSample}</p>`,
  });

  const parsed = await parseEpubFile(buffer, fileName);
  assert.equal(parsed.book.hasEmbeddedFonts, false);
  assert.ok(parsed.chapters[0].plainText.includes('日本語の小説'));
  assert.ok(parsed.chapters[0].plainText.includes('한국어 문장'));
  assert.ok(parsed.chapters[0].plainText.includes('Ελληνικά'));
  assert.ok(parsed.chapters[0].plainText.includes('Кириллица'));

  const varela = findCuratedReadingFont('Varela Round')!;
  const noto = findCuratedReadingFont('Noto Sans')!;
  const literata = findCuratedReadingFont('Literata')!;
  assert.match(noto.cssStack, /Noto Sans CJK/);
  assert.match(literata.cssStack, /Noto Serif CJK/);

  // Requesting 500 on a single-weight font like Varela Round avoids faux synthesis
  const varelaWeight500 = resolveEffectiveBodyWeight({
    requestedWeight: 500,
    fontWeightBold: false,
    preset: varela,
  });
  assert.equal(varelaWeight500.effectiveWeight, 400);
  assert.equal(varelaWeight500.isNativeWeight, true);

  // Requesting 500 on Literata applies native 500 cleanly without synthesis
  const literataWeight500 = resolveEffectiveBodyWeight({
    requestedWeight: 500,
    fontWeightBold: false,
    preset: literata,
  });
  assert.equal(literataWeight500.effectiveWeight, 500);
  assert.equal(literataWeight500.hasCustomWeight, true);
  assert.equal(literataWeight500.isNativeWeight, true);

  // Guard against ultra-thin automatic weights (< 300 -> 300/400 comfort zone)
  const lato = findCuratedReadingFont('Lato')!; // [400, 700]
  const latoWeight300 = resolveEffectiveBodyWeight({
    requestedWeight: 300,
    fontWeightBold: false,
    preset: lato,
  });
  assert.equal(latoWeight300.effectiveWeight, 400);
  assert.equal(latoWeight300.isNativeWeight, true);

  // sanitizeAndScopeEpubCss strips external http font URLs cleanly
  const cssCheck = sanitizeAndScopeEpubCss(
    '@font-face { font-family: "Remote"; src: url("https://example.com/x.woff2"); }',
    'OEBPS',
    {},
    {}
  );
  assert.equal(cssCheck.hasEmbeddedFontFace, false);
  assert.equal(cssCheck.fontFamilies.length, 0);
});
