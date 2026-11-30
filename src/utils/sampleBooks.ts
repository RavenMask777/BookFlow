import {
  AnnotationItem,
  BookImageAsset,
  BookRecord,
  ChapterData,
  GlossaryRule,
  ReadingProgress,
} from '../types/bookflow';
import {
  getBookChapters,
  listBooks,
  saveAnnotation,
  saveBookProgress,
  saveGlossaryRule,
  saveImportedBook,
} from './storageDb';

const SAMPLE_BOOK_1_ID = 'sample_midnight_lane';
const SAMPLE_BOOK_2_ID = 'sample_glass_observatory';

function assetUrl(relativePath: string): string {
  const base =
    typeof import.meta !== 'undefined' && import.meta.env?.BASE_URL
      ? import.meta.env.BASE_URL
      : '/';
  const normalizedBase = base.endsWith('/') ? base : `${base}/`;
  return `${normalizedBase}${relativePath.replace(/^\//, '')}`;
}

const SAMPLE_1_EMBEDDED_CSS = `
.bookflow-reader-prose.bf-epub-css .bf-toc-card {
  border-left: 2px solid currentColor;
  padding-left: 1rem;
  margin: 1.25rem 0;
}
.bookflow-reader-prose.bf-epub-css a[data-epub-href] {
  text-decoration: underline;
  text-underline-offset: 3px;
  cursor: pointer;
}
.bookflow-reader-prose.bf-epub-css sup a[data-epub-href] {
  font-weight: 700;
  padding: 0 2px;
}
.bookflow-reader-prose.bf-epub-css aside[epub\\:type="footnote"] {
  margin-top: 2rem;
  padding-top: 0.75rem;
  border-top: 1px solid rgba(128, 128, 128, 0.25);
  font-size: 0.9em;
  opacity: 0.85;
}
`;

export async function ensureSampleLibrarySeeded(): Promise<void> {
  const existing = await listBooks();
  const hasBook1 = existing.some((b) => b.id === SAMPLE_BOOK_1_ID);

  // If sample book 1 already exists from an earlier version without Cover chapter, upgrade sample data cleanly
  if (existing.length > 0 && !hasBook1) {
    return;
  }
  if (hasBook1) {
    const existingChaps = await getBookChapters(SAMPLE_BOOK_1_ID);
    if (existingChaps[0]?.title === 'Cover' && existing.find((b) => b.id === SAMPLE_BOOK_1_ID)?.embeddedCss) {
      return;
    }
  }

  const now = Date.now();

  const book1: BookRecord = {
    id: SAMPLE_BOOK_1_ID,
    title: 'Records of Midnight Lane',
    author: 'Lin Mo',
    description:
      'A nocturnal psychological mystery following Han Fei and Xu Qin through rain-slicked courtyards and forgotten urban legends.',
    coverUrl: assetUrl('src/assets/images/cover_midnight_chronicle_1795794809012.jpg'),
    chapterCount: 5,
    totalWords: 910,
    totalChars: 5480,
    fileSizeBytes: 248_000,
    addedAt: now - 3600_000,
    lastReadAt: now,
    isSample: true,
    embeddedCss: SAMPLE_1_EMBEDDED_CSS,
    epubFontFamilies: ['Source Serif 4'],
  };

  const book1Chapters: ChapterData[] = [
    {
      id: `${SAMPLE_BOOK_1_ID}::0`,
      bookId: SAMPLE_BOOK_1_ID,
      index: 0,
      href: '__cover__.xhtml',
      title: 'Cover',
      wordCount: 0,
      plainText: '',
      htmlContent: `<div class="bf-cover-page"><img src="${assetUrl('src/assets/images/cover_midnight_chronicle_1795794809012.jpg')}" data-bf-cover="true" alt="Records of Midnight Lane Cover" /></div>`,
    },
    {
      id: `${SAMPLE_BOOK_1_ID}::1`,
      bookId: SAMPLE_BOOK_1_ID,
      index: 1,
      href: 'contents.xhtml',
      title: 'Contents',
      wordCount: 32,
      plainText: 'Table of Contents Chapter 1 Chapter 2 Chapter 3',
      htmlContent: `
        <h2>Contents</h2>
        <div class="bf-toc-card">
          <p><a href="#" data-epub-href="ch1.xhtml">Chapter 1: A Name Given by the Dead</a></p>
          <p><a href="#" data-epub-href="ch2.xhtml">Chapter 2: The Alien Shop</a></p>
          <p><a href="#" data-epub-href="ch3.xhtml">Chapter 3: Lanterns on the Threshold</a></p>
        </div>
      `,
    },
    {
      id: `${SAMPLE_BOOK_1_ID}::2`,
      bookId: SAMPLE_BOOK_1_ID,
      index: 2,
      href: 'ch1.xhtml',
      title: 'Chapter 1: A Name Given by the Dead',
      wordCount: 320,
      plainText:
        'A person who lost their phone in Death Lane and desperately tried to return to reality.',
      htmlContent: `
        <h2>Chapter 1: A Name Given by the Dead</h2>
        <p>A person who lost their phone in Death Lane and desperately tried to return to reality.</p>
        <p>I can say with certainty—I am not the first. The &lt;Dark Exploration Records&gt; documented a variety of tragic and eerie ends met by such individuals.</p>
        <p><em>For example, the three explorers who went missing last winter in the eastern corridor.</em></p>
        <p>"Great," Han Fei murmured as he stepped beneath the iron archway. It was past midnight, and the mist clung to the cobblestones like cold smoke.</p>
        <img src="${assetUrl('src/assets/images/illus_ancient_alley_1795794811224.jpg')}" alt="Rain-slicked courtyard and wrought-iron gate" />
        <p>At the end of the corridor stood Xu Qin, holding a porcelain bowl still warm from the hearth. Even in the faint lantern glow, Xu Qin's presence felt sharper than the winter wind.</p>
        <blockquote>"Based on Xu Qin's passion in cooking, if I can provide her with finer ingredients, she might prepare something even stranger," Han Fei thought, offering Xu Qin another measured compliment.</blockquote>
        <p>Ultimately, every failed attempt ended with the same note: the app's navigation could not be shared. Whoever fell behind simply vanished from the ledger.</p>
        <p>Continue to <a href="#" data-epub-href="ch2.xhtml">Chapter 2: The Alien Shop</a> or pull upward at the bottom boundary in vertical mode.</p>
      `,
    },
    {
      id: `${SAMPLE_BOOK_1_ID}::3`,
      bookId: SAMPLE_BOOK_1_ID,
      index: 3,
      href: 'ch2.xhtml',
      title: 'Chapter 2: The Alien Shop',
      wordCount: 295,
      plainText:
        'It was the weekend, so it looked like Baek Saheon was not around. It was time to log into the Alien Shop.',
      htmlContent: `
        <h2>Chapter 2: The Alien Shop</h2>
        <p>"......!"</p>
        <p>I couldn't see their expression, but they seemed taken aback. "Sure, this looks like some kind of random test, but..."</p>
        <p>After a brief bow, I showed the final page, nodded respectfully, took the warm cup, and stepped outside into the rain.</p>
        <hr />
        <p>"Great."</p>
        <p>Once home, I locked the brass latch immediately. It was the weekend, so it looked like Baek Saheon wasn't around. Judging by his comings and goings, he probably went back to his family's estate.</p>
        <p>"It's time to log into the Alien Shop."</p>
        <p>I pulled up the encrypted link. On the screen, rare curiosities carried prices far higher than ordinary antiques—a classic Veblen effect<sup><a id="fnref1" href="#" data-epub-href="ch2.xhtml#fn1" epub:type="noteref">[1]</a></sup> in an underground market where scarcity itself dictated value.</p>
        <p>Beside the glowing monitor sat Xu Qin's ledger, its margins filled with neat ink notes and sketches of midnight visitors.</p>
        <aside id="fn1" epub:type="footnote">
          <p><strong>[1] Veblen effect</strong> — abnormal market behavior where consumers purchase higher-priced goods when similar lower-priced substitutes are available, named after economist Thorstein Veblen. <a href="#" data-epub-href="ch2.xhtml#fnref1">↩</a></p>
        </aside>
      `,
    },
    {
      id: `${SAMPLE_BOOK_1_ID}::4`,
      bookId: SAMPLE_BOOK_1_ID,
      index: 4,
      href: 'ch3.xhtml',
      title: 'Chapter 3: Lanterns on the Threshold',
      wordCount: 275,
      plainText:
        'Han Fei adjusted the wick of the brass lantern while Xu Qin watched the courtyard gate.',
      htmlContent: `
        <h2>Chapter 3: Lanterns on the Threshold</h2>
        <p>Han Fei adjusted the wick of the brass lantern while Xu Qin watched the courtyard gate from the upper gallery.</p>
        <img src="${assetUrl('src/assets/images/illus_character_portrait_1795794810371.jpg')}" alt="Portrait of Xu Qin in crimson coat" />
        <p>"Notice how the shadows fall toward the well," Xu Qin said softly, resting a pale hand on the cedar balustrade. "They never point toward the street."</p>
        <p>Han Fei opened his notebook and underlined the observation twice. Every clue in Death Lane followed an inverted geometry—mirrors reflected rooms that hadn't been built yet, and clocks ran backward whenever rain struck the tiles.</p>
        <p>Down below, a distant bell tolled once, clear as struck glass, signaling the third watch of the night.</p>
        <p>Return to <a href="#" data-epub-href="contents.xhtml">Contents</a> or open Glossary to test live term replacement.</p>
      `,
    },
  ];

  const book1Images: BookImageAsset[] = [
    {
      id: `img_${SAMPLE_BOOK_1_ID}_cover`,
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 0,
      chapterTitle: 'Cover',
      href: 'cover.jpg',
      fileName: 'midnight_lane_cover.jpg',
      mimeType: 'image/jpeg',
      dataUrl: assetUrl('src/assets/images/cover_midnight_chronicle_1795794809012.jpg'),
    },
    {
      id: `img_${SAMPLE_BOOK_1_ID}_alley`,
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 2,
      chapterTitle: 'Chapter 1: A Name Given by the Dead',
      href: 'alley.jpg',
      fileName: 'courtyard_gate_plate.jpg',
      mimeType: 'image/jpeg',
      dataUrl: assetUrl('src/assets/images/illus_ancient_alley_1795794811224.jpg'),
    },
    {
      id: `img_${SAMPLE_BOOK_1_ID}_portrait`,
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 4,
      chapterTitle: 'Chapter 3: Lanterns on the Threshold',
      href: 'xu_qin.jpg',
      fileName: 'xu_qin_portrait.jpg',
      mimeType: 'image/jpeg',
      dataUrl: assetUrl('src/assets/images/illus_character_portrait_1795794810371.jpg'),
    },
  ];

  const book2: BookRecord = {
    id: SAMPLE_BOOK_2_ID,
    title: 'The Glass Observatory',
    author: 'Clara Vance',
    description:
      'An architectural chronicle of celestial clockmakers, coastal glasshouses, and the letters found inside a nineteenth-century astrolabe.',
    coverUrl: assetUrl('src/assets/images/cover_glass_observatory_1795794809668.jpg'),
    chapterCount: 3,
    totalWords: 440,
    totalChars: 2640,
    fileSizeBytes: 142_000,
    addedAt: now - 86400_000,
    lastReadAt: now - 43200_000,
    isSample: true,
    epubFontFamilies: ['Lora'],
  };

  const book2Chapters: ChapterData[] = [
    {
      id: `${SAMPLE_BOOK_2_ID}::0`,
      bookId: SAMPLE_BOOK_2_ID,
      index: 0,
      href: '__cover__.xhtml',
      title: 'Cover',
      wordCount: 0,
      plainText: '',
      htmlContent: `<div class="bf-cover-page"><img src="${assetUrl('src/assets/images/cover_glass_observatory_1795794809668.jpg')}" data-bf-cover="true" alt="The Glass Observatory Cover" /></div>`,
    },
    {
      id: `${SAMPLE_BOOK_2_ID}::1`,
      bookId: SAMPLE_BOOK_2_ID,
      index: 1,
      href: 'obs1.xhtml',
      title: 'Chapter 1: Brass & Conservatory Glass',
      wordCount: 230,
      plainText:
        'At dusk the iron ribs of the glass conservatory held the last amber light from the bay.',
      htmlContent: `
        <h2>Chapter 1: Brass &amp; Conservatory Glass</h2>
        <p>At dusk the iron ribs of the glass conservatory held the last amber light from the bay. Inside, row upon row of fern cases stood beside tables strewn with engraved brass rings.</p>
        <p>Clara turned the central astrolabe a quarter-turn east. Through the curved panes above, the first winter constellations were beginning to sharpen against the slate sky.</p>
        <p>"Every meridian tells a different story depending on the season," she wrote in the margin of her ledger. "What matters is keeping the dial clean enough to read by candlelight."</p>
      `,
    },
    {
      id: `${SAMPLE_BOOK_2_ID}::2`,
      bookId: SAMPLE_BOOK_2_ID,
      index: 2,
      href: 'obs2.xhtml',
      title: 'Chapter 2: Meridian Notes',
      wordCount: 210,
      plainText:
        'The cedar cabinet behind the south pillar contained seventeen brass plates wrapped in linen.',
      htmlContent: `
        <h2>Chapter 2: Meridian Notes</h2>
        <p>The cedar cabinet behind the south pillar contained seventeen brass plates wrapped in unbleached linen. Each bore a tiny stamped numeral along its bevel.</p>
        <p>When aligned under the dome's zenith oculus, the shadow of the pointer fell precisely across the ink mark left seventy years earlier.</p>
      `,
    },
  ];

  const book2Images: BookImageAsset[] = [
    {
      id: `img_${SAMPLE_BOOK_2_ID}_cover`,
      bookId: SAMPLE_BOOK_2_ID,
      chapterIndex: 0,
      chapterTitle: 'Cover',
      href: 'cover_obs.jpg',
      fileName: 'glass_observatory_cover.jpg',
      mimeType: 'image/jpeg',
      dataUrl: assetUrl('src/assets/images/cover_glass_observatory_1795794809668.jpg'),
    },
  ];

  await saveImportedBook(book1, book1Chapters, book1Images);
  await saveImportedBook(book2, book2Chapters, book2Images);

  if (!hasBook1) {
    // Seed initial demo illustrated term note & starting Cover progress for fresh installs
    const initialAnno1: AnnotationItem = {
      id: 'anno_demo_xuqin',
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 2,
      quote: 'Xu Qin',
      noteText: 'Female Lead',
      style: 'fill',
      color: '#38BDF8',
      highlightAllTerm: true,
      attachedImageId: `img_${SAMPLE_BOOK_1_ID}_portrait`,
      attachedImageDataUrl: assetUrl('src/assets/images/illus_character_portrait_1795794810371.jpg'),
      createdAt: now - 10000,
      updatedAt: now - 10000,
    };

    const initialAnno2: AnnotationItem = {
      id: 'anno_demo_hanfei',
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 2,
      quote: 'Han Fei',
      noteText: 'Protagonist — Former actor navigating Death Lane',
      style: 'fill',
      color: '#94A3B8',
      highlightAllTerm: true,
      createdAt: now - 9000,
      updatedAt: now - 9000,
    };

    const sampleGlossary: GlossaryRule = {
      id: 'gloss_demo_1',
      bookId: SAMPLE_BOOK_1_ID,
      findText: 'Death Lane',
      replaceText: 'Death Lane',
      matchCase: false,
      wholeWord: true,
      enabled: false,
      createdAt: now - 5000,
    };

    const progress1: ReadingProgress = {
      bookId: SAMPLE_BOOK_1_ID,
      chapterIndex: 0,
      scrollRatio: 0,
      pageIndex: 1,
      totalPagesInChapter: 1,
      overallPercent: 0,
      updatedAt: now,
    };

    await Promise.all([
      saveAnnotation(initialAnno1),
      saveAnnotation(initialAnno2),
      saveGlossaryRule(sampleGlossary),
      saveBookProgress(progress1),
    ]);
  }

  await getBookChapters(SAMPLE_BOOK_1_ID);
}
