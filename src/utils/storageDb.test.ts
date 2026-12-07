import test from 'node:test';
import assert from 'node:assert/strict';
import {
  getBookChapters,
  getReaderSettings,
  getTtsBookPreferences,
  getTtsProgress,
  listBooks,
  saveReaderSettings,
  saveTtsBookPreferences,
  saveTtsProgress,
  touchBookLastRead,
} from './storageDb';

function installMockLocalStorage(initial: Record<string, string> = {}) {
  const store = new Map<string, string>(Object.entries(initial));
  const mockStorage = {
    getItem: (k: string) => store.get(k) ?? null,
    setItem: (k: string, v: string) => {
      store.set(k, String(v));
    },
    removeItem: (k: string) => {
      store.delete(k);
    },
    clear: () => store.clear(),
  };
  Object.defineProperty(globalThis, 'localStorage', {
    value: mockStorage,
    configurable: true,
    writable: true,
  });
  return store;
}

test('storageDb recovers cleanly from corrupted localStorage JSON without throwing', async () => {
  installMockLocalStorage({
    bf_books: '{not-valid-json',
    bf_settings: '"not-an-array"',
  });

  const books = await listBooks();
  assert.deepEqual(books, []);

  const settings = await getReaderSettings();
  assert.ok(settings.fontSize >= 10);
  assert.ok(settings.themeId.length > 0);
});

test('storageDb keyed lookups read and update settings, TTS progress, TTS prefs, and books', async () => {
  const store = installMockLocalStorage({
    bf_books: JSON.stringify([
      {
        id: 'book_1',
        title: 'Alpha',
        author: 'A',
        coverUrl: '',
        chapterCount: 2,
        totalWords: 500,
        totalChars: 2500,
        fileSizeBytes: 1024,
        addedAt: 10,
        lastReadAt: 10,
        isSample: false,
      },
    ]),
  });

  await saveTtsProgress({
    bookId: 'book_1',
    chapterIndex: 1,
    segmentIndex: 4,
    segmentId: 'seg_1_4',
    chapterHref: 'OEBPS/ch1.xhtml',
    snippet: 'Lantern light',
    updatedAt: 100,
  });
  const ttsProg = await getTtsProgress('book_1');
  assert.equal(ttsProg?.segmentId, 'seg_1_4');
  assert.equal(await getTtsProgress('missing_book'), null);

  await saveTtsBookPreferences({
    bookId: 'book_1',
    useBookOverride: true,
    rate: 1.35,
    pitch: 1.0,
    language: 'en-US',
    voiceUri: 'voice-1',
    updatedAt: 200,
  });
  const ttsPrefs = await getTtsBookPreferences('book_1');
  assert.equal(ttsPrefs?.rate, 1.35);

  const curSettings = await getReaderSettings();
  await saveReaderSettings({ ...curSettings, fontSize: 22 });
  const reloadedSettings = await getReaderSettings();
  assert.equal(reloadedSettings.fontSize, 22);

  await touchBookLastRead('book_1');
  const updatedBooks = JSON.parse(store.get('bf_books') || '[]');
  assert.ok(updatedBooks[0].lastReadAt > 10);
});

test('getBookChapters returns slimmed chapters even when persistence fallback is unavailable', async () => {
  const oversized = 'A'.repeat(3000);
  installMockLocalStorage({
    bf_chapters: JSON.stringify([
      {
        id: 'b_legacy::0',
        bookId: 'b_legacy',
        index: 0,
        href: 'ch0.xhtml',
        title: 'Legacy',
        htmlContent: `<p><img src="data:image/png;base64,${oversized}" data-epub-path="OEBPS/img.png" alt="Plate"/></p>`,
        plainText: '',
        wordCount: 0,
      },
    ]),
  });

  const chapters = await getBookChapters('b_legacy');
  assert.equal(chapters.length, 1);
  assert.equal(chapters[0].htmlContent.includes(oversized), false);
});
