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
} from '../types/bookflow';
import { DEFAULT_READER_SETTINGS, sanitizeReaderSettings } from './themes';
import { resolveUiTheme } from './uiThemes';

const DB_NAME = 'bookflow_offline_db';
const DB_VERSION = 2;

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
] as const;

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
      for (const store of STORES) {
        if (!db.objectStoreNames.contains(store)) {
          if (store === 'progress' || store === 'stats') {
            db.createObjectStore(store, { keyPath: 'bookId' });
          } else {
            db.createObjectStore(store, { keyPath: 'id' });
          }
        }
      }
    };
    req.onsuccess = () => resolve(req.result);
    req.onerror = () => reject(req.error || new Error('Failed to open IndexedDB'));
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
    const raw = localStorage.getItem(`bf_${storeName}`);
    return raw ? (JSON.parse(raw) as T[]) : [];
  }
}

async function putManyToStore<T extends Record<string, unknown>>(
  storeName: StoreName,
  items: T[]
): Promise<void> {
  if (items.length === 0) return;
  try {
    const db = await openDb();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readwrite');
      const store = tx.objectStore(storeName);
      for (const item of items) {
        store.put(item);
      }
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch {
    const existing = await getAllFromStore<T>(storeName);
    const key = storeName === 'progress' || storeName === 'stats' ? 'bookId' : 'id';
    const map = new Map<string, T>();
    for (const item of existing) map.set(String(item[key]), item);
    for (const item of items) map.set(String(item[key]), item);
    localStorage.setItem(`bf_${storeName}`, JSON.stringify(Array.from(map.values())));
  }
}

async function deleteFromStore(storeName: StoreName, keyVal: string): Promise<void> {
  try {
    const db = await openDb();
    await new Promise<void>((resolve, reject) => {
      const tx = db.transaction(storeName, 'readwrite');
      tx.objectStore(storeName).delete(keyVal);
      tx.oncomplete = () => resolve();
      tx.onerror = () => reject(tx.error);
    });
  } catch {
    const existing = await getAllFromStore<Record<string, unknown>>(storeName);
    const key = storeName === 'progress' || storeName === 'stats' ? 'bookId' : 'id';
    const next = existing.filter((item) => String(item[key]) !== keyVal);
    localStorage.setItem(`bf_${storeName}`, JSON.stringify(next));
  }
}

export async function listBooks(): Promise<BookRecord[]> {
  const books = await getAllFromStore<BookRecord>('books');
  return books.sort((a, b) => b.lastReadAt - a.lastReadAt);
}

export async function saveImportedBook(
  book: BookRecord,
  chapters: ChapterData[],
  images: BookImageAsset[]
): Promise<void> {
  const nextChapterIds = new Set(chapters.map((c) => c.id));
  const nextImageIds = new Set(images.map((img) => img.id));
  const [existingChapters, existingImages] = await Promise.all([
    getAllFromStore<ChapterData>('chapters'),
    getAllFromStore<BookImageAsset>('images'),
  ]);
  await Promise.all([
    ...existingChapters
      .filter((c) => c.bookId === book.id && !nextChapterIds.has(c.id))
      .map((c) => deleteFromStore('chapters', c.id)),
    ...existingImages
      .filter((img) => img.bookId === book.id && !nextImageIds.has(img.id))
      .map((img) => deleteFromStore('images', img.id)),
  ]);
  await putManyToStore('books', [book as unknown as Record<string, unknown>]);
  await putManyToStore('chapters', chapters as unknown as Record<string, unknown>[]);
  await putManyToStore('images', images as unknown as Record<string, unknown>[]);
}

export async function updateBookRecord(book: BookRecord): Promise<void> {
  await putManyToStore('books', [book as unknown as Record<string, unknown>]);
}

export async function touchBookLastRead(bookId: string): Promise<void> {
  const books = await listBooks();
  const found = books.find((b) => b.id === bookId);
  if (!found) return;
  await putManyToStore('books', [{ ...found, lastReadAt: Date.now() } as unknown as Record<string, unknown>]);
}

export async function deleteBookAndAssets(bookId: string): Promise<void> {
  await deleteFromStore('books', bookId);
  await deleteFromStore('progress', bookId);
  await deleteFromStore('stats', bookId);

  const [chapters, images, annotations, bookmarks, glossary] = await Promise.all([
    getAllFromStore<ChapterData>('chapters'),
    getAllFromStore<BookImageAsset>('images'),
    getAllFromStore<AnnotationItem>('annotations'),
    getAllFromStore<BookmarkItem>('bookmarks'),
    getAllFromStore<GlossaryRule>('glossary'),
  ]);

  await Promise.all([
    ...chapters.filter((c) => c.bookId === bookId).map((c) => deleteFromStore('chapters', c.id)),
    ...images.filter((img) => img.bookId === bookId).map((img) => deleteFromStore('images', img.id)),
    ...annotations.filter((a) => a.bookId === bookId).map((a) => deleteFromStore('annotations', a.id)),
    ...bookmarks.filter((b) => b.bookId === bookId).map((b) => deleteFromStore('bookmarks', b.id)),
    ...glossary.filter((g) => g.bookId === bookId).map((g) => deleteFromStore('glossary', g.id)),
  ]);
}

export async function getBookChapters(bookId: string): Promise<ChapterData[]> {
  const all = await getAllFromStore<ChapterData>('chapters');
  return all.filter((c) => c.bookId === bookId).sort((a, b) => a.index - b.index);
}

export async function getBookImages(bookId: string): Promise<BookImageAsset[]> {
  const all = await getAllFromStore<BookImageAsset>('images');
  return all.filter((img) => img.bookId === bookId).sort((a, b) => a.chapterIndex - b.chapterIndex);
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

export async function getBookAnnotations(bookId: string): Promise<AnnotationItem[]> {
  const all = await getAllFromStore<AnnotationItem>('annotations');
  return all.filter((a) => a.bookId === bookId).sort((a, b) => b.updatedAt - a.updatedAt);
}

export async function saveAnnotation(item: AnnotationItem): Promise<void> {
  await putManyToStore('annotations', [item as unknown as Record<string, unknown>]);
}

export async function deleteAnnotation(id: string): Promise<void> {
  await deleteFromStore('annotations', id);
}

export async function getBookBookmarks(bookId: string): Promise<BookmarkItem[]> {
  const all = await getAllFromStore<BookmarkItem>('bookmarks');
  return all.filter((b) => b.bookId === bookId).sort((a, b) => b.createdAt - a.createdAt);
}

export async function saveBookmark(item: BookmarkItem): Promise<void> {
  await putManyToStore('bookmarks', [item as unknown as Record<string, unknown>]);
}

export async function deleteBookmark(id: string): Promise<void> {
  await deleteFromStore('bookmarks', id);
}

export async function getBookGlossary(bookId: string): Promise<GlossaryRule[]> {
  const all = await getAllFromStore<GlossaryRule>('glossary');
  return all.filter((g) => g.bookId === bookId).sort((a, b) => a.createdAt - b.createdAt);
}

export async function saveGlossaryRule(rule: GlossaryRule): Promise<void> {
  await putManyToStore('glossary', [rule as unknown as Record<string, unknown>]);
}

export async function deleteGlossaryRule(id: string): Promise<void> {
  await deleteFromStore('glossary', id);
}

export async function getReaderSettings(): Promise<ReaderSettings> {
  const all = await getAllFromStore<{ id: string; value: ReaderSettings }>('settings');
  const found = all.find((item) => item.id === 'reader_settings');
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


