import {
  AnnotationItem,
  BookBackupPayload,
  BookImageAsset,
  BookmarkItem,
  BookRecord,
  BookStats,
  ChapterData,
  GlossaryRule,
  ReaderSettings,
  ReadingProgress,
  TtsBookPreferences,
  TtsBookProgress,
} from '../types/bookflow';
import { DEFAULT_READER_SETTINGS, sanitizeReaderSettings } from './themes';
import { resolveUiTheme } from './uiThemes';

import { stripInlineEpubImagesFromHtml } from './imageAssetUrl';

const DB_NAME = 'bookflow_offline_db';
const DB_VERSION = 4;

const STORES = [
  'books',
  'chapters',
  'images',
  'progress',
  'annotations',
  'bookmarks',
  'glossary',
  'stats',
  'settings',
  'tts_progress',
  'tts_prefs',
] as const;

const BOOK_ID_KEYED_STORES: ReadonlySet<StoreName> = new Set([
  'progress',
  'stats',
  'tts_progress',
  'tts_prefs',
]);

const BOOK_SCOPED_STORES: ReadonlySet<StoreName> = new Set([
  'chapters',
  'images',
  'annotations',
  'bookmarks',
  'glossary',
]);

type StoreName = (typeof STORES)[number];

let dbPromise: Promise<IDBDatabase> | null = null;

function openDb(): Promise<IDBDatabase> {
  if (typeof indexedDB === 'undefined') {
    return Promise.reject(new Error('IndexedDB unavailable'));
  }
  if (dbPromise) return dbPromise;

  dbPromise = new Promise((resolve, reject) => {
    const req = indexedDB.open(DB_NAME, DB_VERSION);
    req.onupgradeneeded = () => {
      const db = req.result;
      const tx = req.transaction;
      for (const storeName of STORES) {
        let store: IDBObjectStore;
        if (!db.objectStoreNames.contains(storeName)) {
          if (BOOK_ID_KEYED_STORES.has(storeName)) {
            store = db.createObjectStore(storeName, { keyPath: 'bookId' });
          } else {
            store = db.createObjectStore(storeName, { keyPath: 'id' });
          }
        } else if (tx) {
          store = tx.objectStore(storeName);
        } else {
          continue;
        }

        if (BOOK_SCOPED_STORES.has(storeName) && !store.indexNames.contains('by_bookId')) {
          store.createIndex('by_bookId', 'bookId', { unique: false });
        }
      }
    };
    req.onsuccess = () => {
      const db = req.result;
      db.onclose = () => {
        dbPromise = null;
      };
      db.onversionchange = () => {
        db.close();
        dbPromise = null;
      };
      resolve(db);
    };
    req.onerror = () => {
      dbPromise = null;
      reject(req.error || new Error('Failed to open IndexedDB'));
    };
    req.onblocked = () => {
      dbPromise = null;
      reject(new Error('IndexedDB open blocked'));
    };
  });
  return dbPromise;
}

async function getAllFromStore<T>(storeName: StoreName): Promise<T[]> {
  try {
    const db = await openDb();
    return await new Promise<T[]>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readonly');
      const req = tx.objectStore(storeName).getAll();
      req.onsuccess = () => resolve((req.result as T[]) || []);
      req.onerror = () => reject(req.error);
    });
  } catch {
    try {
      const raw = typeof localStorage !== 'undefined' ? localStorage.getItem(`bf_${storeName}`) : null;
      if (!raw) return [];
      const parsed = JSON.parse(raw);
      return Array.isArray(parsed) ? (parsed as T[]) : [];
    } catch {
      return [];
    }
  }
}

async function getByKeyFromStore<T>(storeName: StoreName, keyVal: string): Promise<T | null> {
  try {
    const db = await openDb();
    return await new Promise<T | null>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readonly');
      const req = tx.objectStore(storeName).get(keyVal);
      req.onsuccess = () => resolve((req.result as T | undefined) ?? null);
      req.onerror = () => reject(req.error);
    });
  } catch {
    const all = await getAllFromStore<Record<string, unknown>>(storeName);
    const key = BOOK_ID_KEYED_STORES.has(storeName) ? 'bookId' : 'id';
    return ((all.find((item) => String(item[key]) === keyVal) as T | undefined) ?? null);
  }
}

async function getByBookIdFromStore<T extends { bookId: string }>(
  storeName: StoreName,
  bookId: string
): Promise<T[]> {
  try {
    const db = await openDb();
    return await new Promise<T[]>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readonly');
      const store = tx.objectStore(storeName);
      if (store.indexNames.contains('by_bookId')) {
        const req = store.index('by_bookId').getAll(IDBKeyRange.only(bookId));
        req.onsuccess = () => resolve((req.result as T[]) || []);
        req.onerror = () => reject(req.error);
      } else {
        const out: T[] = [];
        const req = store.openCursor();
        req.onsuccess = () => {
          const cursor = req.result;
          if (!cursor) {
            resolve(out);
            return;
          }
          const val = cursor.value as T;
          if (val && val.bookId === bookId) out.push(val);
          cursor.continue();
        };
        req.onerror = () => reject(req.error);
      }
    });
  } catch {
    const all = await getAllFromStore<T>(storeName);
    return all.filter((item) => item.bookId === bookId);
  }
}

async function putManyToStore<T extends Record<string, unknown>>(
  storeName: StoreName,
  items: T[],
  chunkSize = 0
): Promise<void> {
  if (items.length === 0) return;
  try {
    const db = await openDb();
    const effectiveChunk = chunkSize > 0 ? chunkSize : items.length;
    for (let offset = 0; offset < items.length; offset += effectiveChunk) {
      const slice = items.slice(offset, offset + effectiveChunk);
      await new Promise<void>((resolve, reject) => {
        const tx = db.transaction(storeName, 'readwrite');
        const store = tx.objectStore(storeName);
        for (const item of slice) {
          store.put(item);
        }
        tx.oncomplete = () => resolve();
        tx.onerror = () => reject(tx.error);
      });
      if (offset + effectiveChunk < items.length) {
        await new Promise((resolve) => setTimeout(resolve, 0));
      }
    }
  } catch {
    // Chapters and images are large, partly binary records (an illustrated EPUB can
    // easily be 150 MB). Mirroring them into localStorage means reading the whole
    // store back, JSON.stringify-ing it and then failing the ~5 MB quota anyway —
    // several hundred MB of extra allocation at the exact moment the device is
    // already out of space. Surface the failure instead of crashing the tab.
    if (!supportsLocalStorageMirror(storeName)) {
      throw new Error(
        'Not enough storage space to save this book. Free up device storage, then import the EPUB again.'
      );
    }
    try {
      const existing = await getAllFromStore<T>(storeName);
      const key = BOOK_ID_KEYED_STORES.has(storeName) ? 'bookId' : 'id';
      const map = new Map<string, T>();
      for (const item of existing) map.set(String(item[key]), item);
      for (const item of items) map.set(String(item[key]), item);
      localStorage.setItem(`bf_${storeName}`, JSON.stringify(Array.from(map.values())));
    } catch {
      // Ignore localStorage quota failures in fallback environments
    }
  }
}

/**
 * Only small, text-shaped stores may be mirrored into localStorage when
 * IndexedDB is unavailable. `chapters` (whole XHTML documents) and `images`
 * (binary blobs) are excluded: serialising them is what exhausted memory on
 * large imports.
 */
function supportsLocalStorageMirror(storeName: StoreName): boolean {
  return storeName !== 'chapters' && storeName !== 'images';
}

async function deleteFromStore(storeName: StoreName, keyVal: string): Promise<void> {
  if (typeof indexedDB === 'undefined') {
    const existing = await getAllFromStore<Record<string, unknown>>(storeName);
    const key = BOOK_ID_KEYED_STORES.has(storeName) ? 'bookId' : 'id';
    const next = existing.filter((item) => String(item[key]) !== keyVal);
    localStorage.setItem(`bf_${storeName}`, JSON.stringify(next));
    return;
  }
  const db = await openDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    tx.objectStore(storeName).delete(keyVal);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error || new Error(`Failed to remove entry from ${storeName}`));
    tx.onabort = () => reject(tx.error || new Error(`Aborted removing entry from ${storeName}`));
  });
}

async function deleteByBookIdFromStore(storeName: StoreName, bookId: string): Promise<void> {
  if (typeof indexedDB === 'undefined') {
    if (!supportsLocalStorageMirror(storeName)) return;
    const existing = await getAllFromStore<Record<string, unknown>>(storeName);
    const next = existing.filter((item) => String(item.bookId) !== bookId);
    localStorage.setItem(`bf_${storeName}`, JSON.stringify(next));
    return;
  }
  const db = await openDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(storeName, 'readwrite');
    const store = tx.objectStore(storeName);
    if (store.indexNames.contains('by_bookId')) {
      const req = store.index('by_bookId').openKeyCursor(IDBKeyRange.only(bookId));
      req.onsuccess = () => {
        const cursor = req.result;
        if (!cursor) return;
        store.delete(cursor.primaryKey);
        cursor.continue();
      };
      req.onerror = () => reject(req.error || new Error(`Failed deleting ${storeName} index entries`));
    } else {
      const req = store.openCursor();
      req.onsuccess = () => {
        const cursor = req.result;
        if (!cursor) return;
        const val = cursor.value as { bookId?: string };
        if (val?.bookId === bookId) {
          cursor.delete();
        }
        cursor.continue();
      };
      req.onerror = () => reject(req.error || new Error(`Failed scanning ${storeName} for deletion`));
    }
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error || new Error(`Failed to clear ${storeName} entries`));
    tx.onabort = () => reject(tx.error || new Error(`Aborted clearing ${storeName} entries`));
  });
}

export async function listBooks(): Promise<BookRecord[]> {
  const books = await getAllFromStore<BookRecord>('books');
  return books.sort((a, b) => b.lastReadAt - a.lastReadAt);
}

export interface SaveImportedBookOptions {
  /**
   * Set when every image was already written by `appendBookImage` while the archive was
   * being parsed, so the (metadata-only) list must not be written again over the top of
   * the stored blobs.
   */
  imagesAlreadyStored?: boolean;
}

/** Persist one image straight away, so the parser can release its bytes. */
export async function appendBookImage(asset: BookImageAsset): Promise<void> {
  await putManyToStore('images', [asset as unknown as Record<string, unknown>]);
}

export async function saveImportedBook(
  book: BookRecord,
  chapters: ChapterData[],
  images: BookImageAsset[],
  options?: SaveImportedBookOptions
): Promise<void> {
  const nextChapterIds = new Set(chapters.map((c) => c.id));
  const nextImageIds = new Set(images.map((img) => img.id));
  const [existingChapters, existingImageMetas] = await Promise.all([
    getByBookIdFromStore<ChapterData>('chapters', book.id),
    getBookImageMetas(book.id),
  ]);
  await Promise.all([
    ...existingChapters
      .filter((c) => !nextChapterIds.has(c.id))
      .map((c) => deleteFromStore('chapters', c.id)),
    ...existingImageMetas
      .filter((img) => !nextImageIds.has(img.id))
      .map((img) => deleteFromStore('images', img.id)),
  ]);
  // Persist chapters and images BEFORE the book record so failed writes never leave an unopenable 0-chapter book on the shelf
  await putManyToStore('chapters', chapters as unknown as Record<string, unknown>[], 20);
  if (!options?.imagesAlreadyStored) {
    await putManyToStore('images', images as unknown as Record<string, unknown>[], 10);
  }
  await putManyToStore('books', [book as unknown as Record<string, unknown>]);
}

export async function updateBookRecord(book: BookRecord): Promise<void> {
  await putManyToStore('books', [book as unknown as Record<string, unknown>]);
}

export async function touchBookLastRead(bookId: string): Promise<void> {
  const found = await getByKeyFromStore<BookRecord>('books', bookId);
  if (!found) return;
  await putManyToStore('books', [{ ...found, lastReadAt: Date.now() } as unknown as Record<string, unknown>]);
}

/** Remove a single stored image, used to roll back a failed import. */
export async function deleteImageAsset(imageId: string): Promise<void> {
  await deleteFromStore('images', imageId);
}

export async function deleteBookAndAssets(bookId: string): Promise<void> {
  await Promise.all([
    deleteFromStore('books', bookId),
    deleteFromStore('progress', bookId),
    deleteFromStore('stats', bookId),
    deleteFromStore('tts_progress', bookId),
    deleteFromStore('tts_prefs', bookId),
    deleteByBookIdFromStore('chapters', bookId),
    deleteByBookIdFromStore('images', bookId),
    deleteByBookIdFromStore('annotations', bookId),
    deleteByBookIdFromStore('bookmarks', bookId),
    deleteByBookIdFromStore('glossary', bookId),
  ]);
  if (typeof localStorage !== 'undefined') {
    try {
      localStorage.removeItem(`bf_tts_sleep_timer_${bookId}`);
    } catch {
      // Ignore
    }
  }
}

export async function getBookChapters(bookId: string): Promise<ChapterData[]> {
  const chapters = await getByBookIdFromStore<ChapterData>('chapters', bookId);
  const sorted = chapters.sort((a, b) => a.index - b.index);
  const slimmedUpdates: ChapterData[] = [];
  for (let i = 0; i < sorted.length; i++) {
    const ch = sorted[i];
    if (ch.htmlContent.includes('data:image/') && ch.htmlContent.includes('data-epub-path=')) {
      const { html, changed } = stripInlineEpubImagesFromHtml(ch.htmlContent);
      if (changed) {
        const updated = { ...ch, htmlContent: html };
        sorted[i] = updated;
        slimmedUpdates.push(updated);
      }
    }
  }
  if (slimmedUpdates.length > 0) {
    // Lazily persist stripped chapters back to IDB so legacy heavy imports never OOM again
    void putManyToStore('chapters', slimmedUpdates as unknown as Record<string, unknown>[], 15).catch(
      () => {
        // Non-fatal background optimization; chapters remain slimmed in memory for this session
      }
    );
  }
  return sorted;
}

export async function getBookImages(bookId: string): Promise<BookImageAsset[]> {
  const imgs = await getByBookIdFromStore<BookImageAsset>('images', bookId);
  return imgs.sort((a, b) => a.chapterIndex - b.chapterIndex);
}

/**
 * Loads lightweight image metadata without materializing binary Blobs or multi-MB base64 strings
 * in React state. Ideal for opening heavily illustrated 150MB+ EPUBs without OOM crashes.
 */
export async function getBookImageMetas(bookId: string): Promise<BookImageAsset[]> {
  try {
    const db = await openDb();
    const metas = await new Promise<BookImageAsset[]>((resolve, reject) => {
      const tx = db.transaction('images', 'readonly');
      const store = tx.objectStore('images');
      const out: BookImageAsset[] = [];
      const req = store.indexNames.contains('by_bookId')
        ? store.index('by_bookId').openCursor(IDBKeyRange.only(bookId))
        : store.openCursor();

      req.onsuccess = () => {
        const cursor = req.result;
        if (!cursor) {
          resolve(out);
          return;
        }
        const rec = cursor.value as BookImageAsset;
        if (rec && rec.bookId === bookId) {
          const keepSmallDataUrl =
            !rec.blob && typeof rec.dataUrl === 'string' && rec.dataUrl.length <= 4096
              ? rec.dataUrl
              : '';
          out.push({
            id: rec.id,
            bookId: rec.bookId,
            chapterIndex: rec.chapterIndex,
            chapterTitle: rec.chapterTitle,
            href: rec.href,
            fileName: rec.fileName,
            mimeType: rec.mimeType,
            dataUrl: keepSmallDataUrl,
            byteSize: rec.byteSize,
            width: rec.width,
            height: rec.height,
          });
        }
        cursor.continue();
      };
      req.onerror = () => reject(req.error);
    });
    return metas.sort((a, b) => a.chapterIndex - b.chapterIndex);
  } catch {
    const list = await getBookImages(bookId);
    return list.map((rec) => ({
      id: rec.id,
      bookId: rec.bookId,
      chapterIndex: rec.chapterIndex,
      chapterTitle: rec.chapterTitle,
      href: rec.href,
      fileName: rec.fileName,
      mimeType: rec.mimeType,
      dataUrl: !rec.blob && rec.dataUrl.length <= 4096 ? rec.dataUrl : '',
      byteSize: rec.byteSize,
      width: rec.width,
      height: rec.height,
    }));
  }
}

export async function getBookImagesByHrefs(
  bookId: string,
  hrefs: string[]
): Promise<BookImageAsset[]> {
  const wanted = new Set(hrefs.filter(Boolean));
  if (wanted.size === 0) return [];
  try {
    const db = await openDb();
    return await new Promise<BookImageAsset[]>((resolve, reject) => {
      const tx = db.transaction('images', 'readonly');
      const store = tx.objectStore('images');
      const out: BookImageAsset[] = [];
      const req = store.indexNames.contains('by_bookId')
        ? store.index('by_bookId').openCursor(IDBKeyRange.only(bookId))
        : store.openCursor();
      req.onsuccess = () => {
        const cursor = req.result;
        if (!cursor) {
          resolve(out);
          return;
        }
        const rec = cursor.value as BookImageAsset;
        if (rec && rec.bookId === bookId && wanted.has(rec.href)) {
          out.push(rec);
        }
        cursor.continue();
      };
      req.onerror = () => reject(req.error);
    });
  } catch {
    const all = await getBookImages(bookId);
    return all.filter((img) => wanted.has(img.href));
  }
}

export async function getBookImagesByIds(
  bookId: string,
  ids: string[]
): Promise<BookImageAsset[]> {
  const wanted = new Set(ids.filter(Boolean));
  if (wanted.size === 0) return [];
  try {
    const db = await openDb();
    return await new Promise<BookImageAsset[]>((resolve, reject) => {
      const tx = db.transaction('images', 'readonly');
      const store = tx.objectStore('images');
      const out: BookImageAsset[] = [];
      const req = store.indexNames.contains('by_bookId')
        ? store.index('by_bookId').openCursor(IDBKeyRange.only(bookId))
        : store.openCursor();
      req.onsuccess = () => {
        const cursor = req.result;
        if (!cursor) {
          resolve(out);
          return;
        }
        const rec = cursor.value as BookImageAsset;
        if (rec && rec.bookId === bookId && wanted.has(rec.id)) {
          out.push(rec);
        }
        cursor.continue();
      };
      req.onerror = () => reject(req.error);
    });
  } catch {
    const all = await getBookImages(bookId);
    return all.filter((img) => wanted.has(img.id));
  }
}

export async function getAllProgress(): Promise<Record<string, ReadingProgress>> {
  const list = await getAllFromStore<ReadingProgress>('progress');
  const map: Record<string, ReadingProgress> = {};
  for (const item of list) map[item.bookId] = item;
  return map;
}

export async function saveBookProgress(progress: ReadingProgress): Promise<void> {
  await putManyToStore('progress', [progress as unknown as Record<string, unknown>]);
}

export async function getAllBookStats(): Promise<Record<string, BookStats>> {
  const list = await getAllFromStore<BookStats>('stats');
  const map: Record<string, BookStats> = {};
  for (const item of list) map[item.bookId] = item;
  return map;
}

export async function saveBookStats(stats: BookStats): Promise<void> {
  await putManyToStore('stats', [stats as unknown as Record<string, unknown>]);
}

export async function getTtsProgress(bookId: string): Promise<TtsBookProgress | null> {
  return getByKeyFromStore<TtsBookProgress>('tts_progress', bookId);
}

export async function saveTtsProgress(progress: TtsBookProgress): Promise<void> {
  await putManyToStore('tts_progress', [progress as unknown as Record<string, unknown>]);
}

export async function clearTtsProgress(bookId: string): Promise<void> {
  await deleteFromStore('tts_progress', bookId);
}

export async function getTtsBookPreferences(bookId: string): Promise<TtsBookPreferences | null> {
  return getByKeyFromStore<TtsBookPreferences>('tts_prefs', bookId);
}

export async function saveTtsBookPreferences(prefs: TtsBookPreferences): Promise<void> {
  await putManyToStore('tts_prefs', [prefs as unknown as Record<string, unknown>]);
}

export async function clearTtsBookPreferences(bookId: string): Promise<void> {
  await deleteFromStore('tts_prefs', bookId);
}

export async function getBookAnnotations(bookId: string): Promise<AnnotationItem[]> {
  const all = await getByBookIdFromStore<AnnotationItem>('annotations', bookId);
  return all.sort((a, b) => b.updatedAt - a.updatedAt);
}

export async function saveAnnotation(item: AnnotationItem): Promise<void> {
  await putManyToStore('annotations', [item as unknown as Record<string, unknown>]);
}

export async function deleteAnnotation(id: string): Promise<void> {
  await deleteFromStore('annotations', id);
}

export async function getBookBookmarks(bookId: string): Promise<BookmarkItem[]> {
  const all = await getByBookIdFromStore<BookmarkItem>('bookmarks', bookId);
  return all.sort((a, b) => b.createdAt - a.createdAt);
}

export async function saveBookmark(item: BookmarkItem): Promise<void> {
  await putManyToStore('bookmarks', [item as unknown as Record<string, unknown>]);
}

export async function deleteBookmark(id: string): Promise<void> {
  await deleteFromStore('bookmarks', id);
}

export async function getBookGlossary(bookId: string): Promise<GlossaryRule[]> {
  const all = await getByBookIdFromStore<GlossaryRule>('glossary', bookId);
  return all.sort((a, b) => a.createdAt - b.createdAt);
}

export async function saveGlossaryRule(rule: GlossaryRule): Promise<void> {
  await putManyToStore('glossary', [rule as unknown as Record<string, unknown>]);
}

export async function deleteGlossaryRule(id: string): Promise<void> {
  await deleteFromStore('glossary', id);
}

export async function getReaderSettings(): Promise<ReaderSettings> {
  const found = await getByKeyFromStore<{ id: string; value: ReaderSettings }>(
    'settings',
    'reader_settings'
  );
  return sanitizeReaderSettings(found?.value);
}

let pendingSettingsTimer: number | null = null;
let pendingSettingsSnapshot: ReaderSettings | null = null;
let flushListenersAttached = false;

function ensureSettingsFlushListeners(): void {
  if (flushListenersAttached || typeof window === 'undefined') return;
  flushListenersAttached = true;
  const flush = () => {
    void flushPendingReaderSettings();
  };
  window.addEventListener('pagehide', flush);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') flush();
  });
}

export async function flushPendingReaderSettings(): Promise<void> {
  if (pendingSettingsTimer !== null && typeof window !== 'undefined') {
    window.clearTimeout(pendingSettingsTimer);
    pendingSettingsTimer = null;
  }
  if (!pendingSettingsSnapshot) return;
  const toSave = pendingSettingsSnapshot;
  pendingSettingsSnapshot = null;
  await putManyToStore('settings', [{ id: 'reader_settings', value: toSave }]);
}

export function saveReaderSettingsDebounced(settings: ReaderSettings, delayMs = 180): void {
  pendingSettingsSnapshot = settings;
  ensureSettingsFlushListeners();
  if (typeof window === 'undefined') {
    void flushPendingReaderSettings();
    return;
  }
  if (pendingSettingsTimer !== null) {
    window.clearTimeout(pendingSettingsTimer);
  }
  pendingSettingsTimer = window.setTimeout(() => {
    pendingSettingsTimer = null;
    void flushPendingReaderSettings();
  }, delayMs);
}

export async function saveReaderSettings(settings: ReaderSettings): Promise<void> {
  if (pendingSettingsTimer !== null && typeof window !== 'undefined') {
    window.clearTimeout(pendingSettingsTimer);
    pendingSettingsTimer = null;
  }
  pendingSettingsSnapshot = null;
  await putManyToStore('settings', [{ id: 'reader_settings', value: settings }]);
}

export async function exportPortableBackup(): Promise<BookBackupPayload> {
  await flushPendingReaderSettings();
  const [progress, annotations, bookmarks, glossary, stats, settings] = await Promise.all([
    getAllFromStore<ReadingProgress>('progress'),
    getAllFromStore<AnnotationItem>('annotations'),
    getAllFromStore<BookmarkItem>('bookmarks'),
    getAllFromStore<GlossaryRule>('glossary'),
    getAllFromStore<BookStats>('stats'),
    getReaderSettings(),
  ]);
  return {
    version: 1,
    exportedAt: Date.now(),
    progress,
    annotations,
    bookmarks,
    glossary,
    stats,
    settings,
  };
}

function isPlainObject(value: unknown): value is Record<string, unknown> {
  return Boolean(value && typeof value === 'object' && !Array.isArray(value));
}

function stripProtoKeys(obj: unknown): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  if (!isPlainObject(obj)) return out;
  for (const [k, v] of Object.entries(obj)) {
    if (k === '__proto__' || k === 'constructor' || k === 'prototype') continue;
    out[k] = v;
  }
  return out;
}

export async function importPortableBackup(payload: BookBackupPayload): Promise<void> {
  if (!isPlainObject(payload) || payload.version !== 1) {
    throw new Error('Unsupported BookFlow backup file.');
  }

  const progress = Array.isArray(payload.progress)
    ? (payload.progress as unknown[])
        .filter((p): p is Record<string, unknown> => isPlainObject(p) && typeof p.bookId === 'string')
        .map(stripProtoKeys)
    : [];

  const annotations = Array.isArray(payload.annotations)
    ? (payload.annotations as unknown[])
        .filter(
          (a): a is Record<string, unknown> =>
            isPlainObject(a) && typeof a.id === 'string' && typeof a.bookId === 'string'
        )
        .map((a) => {
          const clean = stripProtoKeys(a);
          if (typeof clean.color === 'string' && !/^#[0-9a-fA-F]{3,8}$/.test(clean.color.trim())) {
            clean.color = '#38BDF8';
          }
          return clean;
        })
    : [];

  const bookmarks = Array.isArray(payload.bookmarks)
    ? (payload.bookmarks as unknown[])
        .filter(
          (b): b is Record<string, unknown> =>
            isPlainObject(b) && typeof b.id === 'string' && typeof b.bookId === 'string'
        )
        .map(stripProtoKeys)
    : [];

  const glossary = Array.isArray(payload.glossary)
    ? (payload.glossary as unknown[])
        .filter(
          (g): g is Record<string, unknown> =>
            isPlainObject(g) && typeof g.id === 'string' && typeof g.bookId === 'string'
        )
        .map(stripProtoKeys)
    : [];

  const stats = Array.isArray(payload.stats)
    ? (payload.stats as unknown[])
        .filter((s): s is Record<string, unknown> => isPlainObject(s) && typeof s.bookId === 'string')
        .map(stripProtoKeys)
    : [];

  let settingsToSave: ReaderSettings | null = null;
  if (isPlainObject(payload.settings)) {
    const cleanSettings = stripProtoKeys(payload.settings);
    const safeCustomFonts = Array.isArray(cleanSettings.customFonts)
      ? cleanSettings.customFonts.filter(
          (cf) =>
            isPlainObject(cf) &&
            typeof cf.id === 'string' &&
            /^[a-zA-Z0-9_-]+$/.test(cf.id) &&
            typeof cf.dataUrl === 'string' &&
            /^data:(font\/|application\/(font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(cf.dataUrl)
        )
      : DEFAULT_READER_SETTINGS.customFonts;

    const safeCustomThemes = Array.isArray(cleanSettings.customThemes)
      ? cleanSettings.customThemes.filter(isPlainObject).map((theme) => {
          const cleanTheme = stripProtoKeys(theme);
          if (
            typeof cleanTheme.customBgImage === 'string' &&
            !/^data:image\/(png|jpeg|jpg|webp|gif|svg\+xml);/i.test(cleanTheme.customBgImage)
          ) {
            delete cleanTheme.customBgImage;
          }
          return cleanTheme;
        })
      : DEFAULT_READER_SETTINGS.customThemes;

    settingsToSave = sanitizeReaderSettings({
      ...(cleanSettings as Partial<ReaderSettings>),
      customFonts: safeCustomFonts as ReaderSettings['customFonts'],
      customThemes: safeCustomThemes as unknown as ReaderSettings['customThemes'],
      statusBar: {
        ...DEFAULT_READER_SETTINGS.statusBar,
        ...(isPlainObject(cleanSettings.statusBar) ? stripProtoKeys(cleanSettings.statusBar) : {}),
      },
      uiTheme: resolveUiTheme(
        isPlainObject(cleanSettings.uiTheme)
          ? (stripProtoKeys(cleanSettings.uiTheme) as Partial<ReaderSettings['uiTheme']>)
          : undefined
      ),
    });
  }

  await Promise.all([
    putManyToStore('progress', progress),
    putManyToStore('annotations', annotations),
    putManyToStore('bookmarks', bookmarks),
    putManyToStore('glossary', glossary),
    putManyToStore('stats', stats),
    settingsToSave ? saveReaderSettings(settingsToSave) : Promise.resolve(),
  ]);
}


