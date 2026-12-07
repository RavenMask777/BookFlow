/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { Suspense, lazy, useCallback, useEffect, useRef, useState } from 'react';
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
} from './types/bookflow';
import { DEFAULT_READER_SETTINGS } from './utils/themes';
import { buildUiThemeCssVars, resolveUiTheme } from './utils/uiThemes';
import { exportBlobFile } from './utils/fileExport';
import {
  clearPendingBookOpen,
  consumePendingBookCrashId,
  markPendingBookOpen,
  resolveStartupBookTarget,
} from './utils/readerFeatures';
import {
  appendBookImage,
  deleteAnnotation,
  deleteBookAndAssets,
  deleteBookmark,
  deleteGlossaryRule,
  deleteImageAsset,
  exportPortableBackup,
  flushPendingReaderSettings,
  getAllBookStats,
  getAllProgress,
  getBookAnnotations,
  getBookBookmarks,
  getBookChapters,
  getBookGlossary,
  getBookImageMetas,
  getReaderSettings,
  importPortableBackup,
  listBooks,
  saveAnnotation,
  saveBookmark,
  saveBookProgress,
  saveBookStats,
  saveGlossaryRule,
  saveImportedBook,
  saveReaderSettingsDebounced,
  touchBookLastRead,
  updateBookRecord,
} from './utils/storageDb';
import { useOnlineStatus } from './hooks/usePWAInstall';
import { setNativeBarsStyle, setNativeBarsVisibility } from './utils/systemBars';
import { ttsBridge } from './utils/ttsEngine';
import { BookshelfView } from './components/BookshelfView';
import { ErrorBoundary } from './components/ErrorBoundary';
import type { SettingsTabId } from './components/ReaderSettingsSheet';

const ReaderView = lazy(() =>
  import('./components/ReaderView').then((m) => ({ default: m.ReaderView }))
);

const formatMb = (bytes: number) =>
  `${(bytes / (1024 * 1024)).toFixed(bytes >= 100 * 1024 * 1024 ? 0 : 1)} MB`;

/**
 * An import holds the whole archive in memory while it is parsed, then writes every
 * image to IndexedDB — a 150 MB EPUB therefore needs roughly twice its size in free
 * space before it starts. Ask the browser for its real quota and fail with a readable
 * message instead of letting a half-written import fill the origin's storage.
 */
async function assertRoomForImport(file: File): Promise<void> {
  if (file.size === 0) throw new Error('That file is empty.');
  if (typeof navigator === 'undefined' || !navigator.storage?.estimate) return;
  let quota: number | undefined;
  let usage = 0;
  try {
    const estimate = await navigator.storage.estimate();
    quota = estimate.quota;
    usage = estimate.usage ?? 0;
  } catch {
    return;
  }
  if (!quota) return;
  const free = quota - usage;
  const needed = file.size * 2.2;
  if (needed > free) {
    throw new Error(
      `Not enough storage for this ${formatMb(file.size)} EPUB — it needs about ${formatMb(
        needed
      )} free and only ${formatMb(Math.max(free, 0))} is available. Delete a book or free up device space, then try again.`
    );
  }
}

export default function App() {
  const [isReady, setIsReady] = useState(false);
  const [books, setBooks] = useState<BookRecord[]>([]);
  const [progressMap, setProgressMap] = useState<Record<string, ReadingProgress>>({});
  const [statsMap, setStatsMap] = useState<Record<string, BookStats>>({});
  const [settings, setSettings] = useState<ReaderSettings>(DEFAULT_READER_SETTINGS);

  const [activeBook, setActiveBook] = useState<BookRecord | null>(null);
  const [activeChapters, setActiveChapters] = useState<ChapterData[]>([]);
  const [activeImages, setActiveImages] = useState<BookImageAsset[]>([]);
  const [activeAnnotations, setActiveAnnotations] = useState<AnnotationItem[]>([]);
  const [activeBookmarks, setActiveBookmarks] = useState<BookmarkItem[]>([]);
  const [activeGlossary, setActiveGlossary] = useState<GlossaryRule[]>([]);

  const [isImporting, setIsImporting] = useState(false);
  const [importError, setImportError] = useState<string | null>(null);
  const [appToast, setAppToast] = useState<string | null>(null);
  const [pendingSettingsTab, setPendingSettingsTab] = useState<SettingsTabId | null>(null);

  const isOnline = useOnlineStatus();

  useEffect(() => {
    const resolved = resolveUiTheme(settings.uiTheme);
    const vars = buildUiThemeCssVars(resolved);
    const rootStyle = document.documentElement.style;
    for (const [prop, val] of Object.entries(vars)) {
      rootStyle.setProperty(prop, val);
    }
    document.documentElement.dataset.uiStyle = resolved.style;
    document.documentElement.dataset.uiMode = resolved.isLight ? 'light' : 'dark';
    if (!activeBook) {
      // The library is never immersive: the Android status bar and the bottom
      // navigation buttons must always be reachable here. Re-assert on every way the
      // screen can come back to the foreground, because a WebView that was hidden
      // mid-hide (or restored from the recents list) can otherwise keep the bars off.
      const showHomeBars = () => {
        if (typeof document !== 'undefined' && document.visibilityState === 'hidden') return;
        void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
        void setNativeBarsStyle(resolved.isLight);
      };
      showHomeBars();
      window.addEventListener('focus', showHomeBars);
      window.addEventListener('pageshow', showHomeBars);
      document.addEventListener('visibilitychange', showHomeBars);
      return () => {
        window.removeEventListener('focus', showHomeBars);
        window.removeEventListener('pageshow', showHomeBars);
        document.removeEventListener('visibilitychange', showHomeBars);
      };
    }
  }, [settings.uiTheme, activeBook]);

  const openBook = useCallback(async (book: BookRecord): Promise<boolean> => {
    markPendingBookOpen(book.id);
    try {
      const [chapters, images, annotations, bookmarks, glossary] = await Promise.all([
        getBookChapters(book.id),
        getBookImageMetas(book.id),
        getBookAnnotations(book.id),
        getBookBookmarks(book.id),
        getBookGlossary(book.id),
      ]);

      if (chapters.length === 0) {
        clearPendingBookOpen(book.id);
        setImportError(
          `"${book.title}" has no readable chapters stored. Remove it from the shelf and re-import the EPUB.`
        );
        return false;
      }

      const touchedAt = Date.now();
      void touchBookLastRead(book.id).catch(() => {});
      const updatedBook = { ...book, lastReadAt: touchedAt };
      setBooks((prev) =>
        prev
          .map((b) => (b.id === book.id ? updatedBook : b))
          .sort((a, b) => (b.lastReadAt || 0) - (a.lastReadAt || 0))
      );
      setImportError(null);
      setActiveBook(updatedBook);
      setActiveChapters(chapters);
      setActiveImages(images);
      setActiveAnnotations(annotations);
      setActiveBookmarks(bookmarks);
      setActiveGlossary(glossary);
      return true;
    } catch (err) {
      clearPendingBookOpen(book.id);
      const raw = err instanceof Error ? err.message : '';
      setImportError(raw || `Unable to open "${book.title}".`);
      return false;
    }
  }, []);

  const appToastTimerRef = useRef<number | null>(null);
  const showAppToast = useCallback((message: string, durationMs = 2600) => {
    setAppToast(message);
    if (appToastTimerRef.current !== null) {
      window.clearTimeout(appToastTimerRef.current);
    }
    appToastTimerRef.current = window.setTimeout(() => {
      appToastTimerRef.current = null;
      setAppToast(null);
    }, durationMs);
  }, []);

  useEffect(() => {
    return () => {
      if (appToastTimerRef.current !== null) {
        window.clearTimeout(appToastTimerRef.current);
        appToastTimerRef.current = null;
      }
    };
  }, []);

  // Bootstrap offline DB (purge legacy bundled samples while keeping user EPUBs intact)
  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const crashedBookId = consumePendingBookCrashId();
        const initialBooks = await listBooks();
        const legacySamples = initialBooks.filter(
          (b) => b.isSample || b.id === 'sample_midnight_lane' || b.id === 'sample_glass_observatory'
        );
        if (legacySamples.length > 0) {
          await Promise.all(legacySamples.map((b) => deleteBookAndAssets(b.id)));
        }
        const [loadedBooks, loadedProgress, loadedStats, loadedSettings] = await Promise.all([
          legacySamples.length > 0 ? listBooks() : Promise.resolve(initialBooks),
          getAllProgress(),
          getAllBookStats(),
          getReaderSettings(),
        ]);
        if (cancelled) return;
        setBooks(loadedBooks);
        setProgressMap(loadedProgress);
        setStatsMap(loadedStats);
        setSettings(loadedSettings);
        setIsReady(true);

        const params = new URLSearchParams(window.location.search);
        const queryOpenId = params.get('openBookId');
        const openLibraryOnly = params.get('view') === 'library';
        const pendingNative = await ttsBridge.getPendingLaunchTarget().catch(() => ({
          bookId: null,
          openTtsSettings: false,
        }));
        if (cancelled) return;
        const hasExplicitTarget = Boolean(queryOpenId || pendingNative.bookId);

        if (crashedBookId && !hasExplicitTarget && !openLibraryOnly) {
          const crashedBook = loadedBooks.find((b) => b.id === crashedBookId);
          setImportError(
            `"${crashedBook?.title || 'The previous book'}" closed unexpectedly while opening. Returned to your library so you can pick another book or re-import it.`
          );
        }

        const targetBook = resolveStartupBookTarget({
          books: loadedBooks,
          queryOpenBookId: queryOpenId,
          nativeOpenBookId: pendingNative.bookId,
          openLibraryOnly: openLibraryOnly || (Boolean(crashedBookId) && !hasExplicitTarget),
          skipBookId: hasExplicitTarget ? null : crashedBookId,
        });
        if (pendingNative.openTtsSettings) {
          setPendingSettingsTab('tts');
        }
        if (targetBook) {
          await openBook(targetBook);
        } else if (pendingNative.openTtsSettings && !crashedBookId && loadedBooks[0]) {
          await openBook(loadedBooks[0]);
        }
      } catch (err) {
        if (!cancelled) {
          const msg = err instanceof Error ? err.message : '';
          setImportError(msg || 'Failed to load offline library storage.');
          setIsReady(true);
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [openBook]);

  // Handle widget/notification tap bringing an already-running app to foreground
  useEffect(() => {
    const checkPendingLaunch = async () => {
      const pending = await ttsBridge.getPendingLaunchTarget();
      if (pending.openTtsSettings) {
        setPendingSettingsTab('tts');
      }
      if (!pending.bookId) {
        if (pending.openTtsSettings && !activeBook && books[0]) {
          await openBook(books[0]);
        }
        return;
      }
      if (activeBook?.id === pending.bookId) return;
      const matched = books.find((b) => b.id === pending.bookId);
      if (matched) {
        await openBook(matched);
      }
    };
    const onResume = () => {
      if (document.visibilityState === 'visible') {
        void checkPendingLaunch();
      }
    };
    document.addEventListener('visibilitychange', onResume);
    window.addEventListener('focus', onResume);
    return () => {
      document.removeEventListener('visibilitychange', onResume);
      window.removeEventListener('focus', onResume);
    };
  }, [activeBook, books, openBook]);

  const handleImportEpub = async (file: File) => {
    setIsImporting(true);
    setImportError(null);
    const streamedImageIds: string[] = [];
    let streamedBookId: string | null = null;
    try {
      await assertRoomForImport(file);
      // Parse and persist inside a scoped async helper so the ArrayBuffer, parsed chapters,
      // and image metadata are all eligible for GC before opening ReaderView.
      const bookToSave = await (async (): Promise<BookRecord> => {
        const parsed = await (async () => {
          const [{ parseEpubFile }, buffer] = await Promise.all([
            import('./utils/epubParser'),
            file.arrayBuffer(),
          ]);
          return parseEpubFile(buffer, file.name, {
            inlineChapterImages: false,
            onImageAsset: async (asset) => {
              streamedBookId = asset.bookId;
              await appendBookImage(asset);
              streamedImageIds.push(asset.id);
            },
          });
        })();
        const existing = books.find((b) => b.id === parsed.book.id);
        const record: BookRecord = existing
          ? {
              ...parsed.book,
              addedAt: existing.addedAt,
              category: existing.category,
              series: existing.series,
              tags: existing.tags,
              lastReadAt: Date.now(),
            }
          : parsed.book;
        await saveImportedBook(record, parsed.chapters, parsed.images, {
          imagesAlreadyStored: true,
        });
        return record;
      })();
      const updatedBooks = await listBooks();
      setBooks(updatedBooks);
      await openBook(bookToSave);
    } catch (err) {
      // A failed import of a brand-new book would otherwise leave its images in storage
      // with no book pointing at them. Never touch the images of a book already on the
      // shelf — those belong to the copy the reader can still open.
      const isNewBook = streamedBookId !== null && !books.some((b) => b.id === streamedBookId);
      if (isNewBook) {
        await Promise.all(streamedImageIds.map((id) => deleteImageAsset(id)));
      }
      const raw = err instanceof Error ? err.message : '';
      const outOfMemory = err instanceof RangeError || /alloc|memory|array buffer/i.test(raw);
      setImportError(
        outOfMemory
          ? 'This EPUB is too large to open on this device. Try a smaller file, or close other apps to free memory.'
          : raw || 'Unable to parse EPUB file.'
      );
    } finally {
      setIsImporting(false);
    }
  };

  const handleDeleteBook = async (bookId: string) => {
    const targetBook = books.find((b) => b.id === bookId) || (activeBook?.id === bookId ? activeBook : null);
    await deleteBookAndAssets(bookId);
    if (activeBook?.id === bookId) {
      await flushPendingReaderSettings();
      setActiveBook(null);
      setActiveChapters([]);
      setActiveImages([]);
      setActiveAnnotations([]);
      setActiveBookmarks([]);
      setActiveGlossary([]);
      void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
    }
    const [updatedBooks, updatedProgress, updatedStats] = await Promise.all([
      listBooks(),
      getAllProgress(),
      getAllBookStats(),
    ]);
    setBooks(updatedBooks);
    setProgressMap(updatedProgress);
    setStatsMap(updatedStats);
    if (targetBook) {
      showAppToast(`Removed "${targetBook.title}" from library`, 2600);
    }
  };

  const handleUpdateBook = useCallback(async (updated: BookRecord) => {
    await updateBookRecord(updated);
    setBooks((prev) => prev.map((b) => (b.id === updated.id ? updated : b)));
    setActiveBook((prev) => (prev?.id === updated.id ? updated : prev));
  }, []);

  const handleUpdateStats = useCallback(async (nextStats: BookStats) => {
    await saveBookStats(nextStats);
    setStatsMap((prev) => ({ ...prev, [nextStats.bookId]: nextStats }));
  }, []);

  const handleSaveProgress = useCallback(async (progress: ReadingProgress) => {
    await saveBookProgress(progress);
    setProgressMap((prev) => ({ ...prev, [progress.bookId]: progress }));
  }, []);

  const handleSaveAnnotation = async (item: AnnotationItem) => {
    setActiveAnnotations((prev) => {
      const idx = prev.findIndex((a) => a.id === item.id);
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = item;
        return next;
      }
      return [item, ...prev];
    });
    await saveAnnotation(item);
  };

  const handleDeleteAnnotation = async (id: string) => {
    setActiveAnnotations((prev) => prev.filter((a) => a.id !== id));
    await deleteAnnotation(id);
  };

  const handleSaveBookmark = async (item: BookmarkItem) => {
    await saveBookmark(item);
    setActiveBookmarks((prev) => [item, ...prev.filter((b) => b.id !== item.id)]);
  };

  const handleDeleteBookmark = async (id: string) => {
    await deleteBookmark(id);
    setActiveBookmarks((prev) => prev.filter((b) => b.id !== id));
  };

  const handleSaveGlossaryRule = async (rule: GlossaryRule) => {
    await saveGlossaryRule(rule);
    setActiveGlossary((prev) => {
      const idx = prev.findIndex((r) => r.id === rule.id);
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = rule;
        return next;
      }
      return [...prev, rule];
    });
  };

  const handleDeleteGlossaryRule = async (id: string) => {
    await deleteGlossaryRule(id);
    setActiveGlossary((prev) => prev.filter((r) => r.id !== id));
  };

  const handleUpdateSettings = useCallback((next: ReaderSettings) => {
    setSettings(next);
    saveReaderSettingsDebounced(next);
  }, []);

  const handleExportBackup = async () => {
    try {
      await flushPendingReaderSettings();
      const payload = await exportPortableBackup();
      const blob = new Blob([JSON.stringify(payload, null, 2)], {
        type: 'application/json',
      });
      const res = await exportBlobFile({
        fileName: `bookflow-backup-${new Date().toISOString().slice(0, 10)}.json`,
        blob,
        title: 'BookFlow Library Backup',
      });
      showAppToast(res.message, 3200);
    } catch {
      showAppToast('Unable to export backup JSON.', 3200);
    }
  };

  const handleImportBackup = async (file: File) => {
    try {
      const text = await file.text();
      const payload = JSON.parse(text) as BookBackupPayload;
      await importPortableBackup(payload);
      const [updatedProgress, updatedStats, updatedSettings] = await Promise.all([
        getAllProgress(),
        getAllBookStats(),
        getReaderSettings(),
      ]);
      setProgressMap(updatedProgress);
      setStatsMap(updatedStats);
      setSettings(updatedSettings);
      showAppToast('Backup restored', 2000);
    } catch {
      setImportError('Invalid BookFlow backup JSON file.');
    }
  };

  const handleReturnToLibrary = useCallback(async () => {
    clearPendingBookOpen();
    await flushPendingReaderSettings();
    setActiveBook(null);
    setActiveChapters([]);
    setActiveImages([]);
    setActiveAnnotations([]);
    setActiveBookmarks([]);
    setActiveGlossary([]);
    void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
    try {
      setBooks(await listBooks());
    } catch {
      // Keep existing shelf list if refresh fails
    }
  }, []);

  if (!isReady) {
    return (
      <div className="min-h-screen bf-ui-bg bf-ui-muted flex items-center justify-center text-sm">
        Loading offline library...
      </div>
    );
  }

  return (
    <>
      {activeBook ? (
        <ErrorBoundary
          resetKey={activeBook.id}
          contextLabel={`"${activeBook.title}"`}
          onReturnToLibrary={() => {
            void handleReturnToLibrary();
          }}
        >
          <Suspense
            fallback={
              <div className="min-h-screen bf-ui-bg bf-ui-muted flex items-center justify-center text-sm">
                Opening book...
              </div>
            }
          >
            <ReaderView
              key={activeBook.id}
              book={activeBook}
              chapters={activeChapters}
              images={activeImages}
              initialProgress={progressMap[activeBook.id]}
              stats={statsMap[activeBook.id]}
              annotations={activeAnnotations}
              bookmarks={activeBookmarks}
              glossaryRules={activeGlossary}
              settings={settings}
              initialSettingsTab={pendingSettingsTab}
              onConsumeInitialSettingsTab={() => setPendingSettingsTab(null)}
              onSaveProgress={handleSaveProgress}
              onUpdateBook={handleUpdateBook}
              onUpdateStats={handleUpdateStats}
              onSaveAnnotation={handleSaveAnnotation}
              onDeleteAnnotation={handleDeleteAnnotation}
              onSaveBookmark={handleSaveBookmark}
              onDeleteBookmark={handleDeleteBookmark}
              onSaveGlossaryRule={handleSaveGlossaryRule}
              onDeleteGlossaryRule={handleDeleteGlossaryRule}
              onUpdateSettings={handleUpdateSettings}
              onRemoveBook={handleDeleteBook}
              onBackToLibrary={handleReturnToLibrary}
            />
          </Suspense>
        </ErrorBoundary>
      ) : (
        <BookshelfView
          books={books}
          progressMap={progressMap}
          statsMap={statsMap}
          settings={settings}
          isImporting={isImporting}
          importError={importError}
          onOpenBook={openBook}
          onImportEpub={handleImportEpub}
          onDeleteBook={handleDeleteBook}
          onUpdateBook={handleUpdateBook}
          onUpdateStats={handleUpdateStats}
          onExportBackup={handleExportBackup}
          onImportBackup={handleImportBackup}
          onUpdateSettings={handleUpdateSettings}
          onImportError={setImportError}
          onDismissError={() => setImportError(null)}
        />
      )}

      {!isOnline && !activeBook && (
        <div
          className="fixed bottom-4 left-4 z-50 rounded-xl bg-amber-500/95 px-3 py-1.5 text-xs font-semibold text-slate-950 shadow-lg"
          style={{
            bottom: 'calc(1rem + var(--bf-safe-bottom))',
            left: 'calc(1rem + var(--bf-safe-left))',
          }}
        >
          Offline Mode — Reading from local storage
        </div>
      )}

      {appToast && (
        <div
          className="fixed left-1/2 -translate-x-1/2 z-50 rounded-xl bf-ui-surface border px-4 py-2 text-xs font-medium shadow-xl max-w-[calc(100vw-2rem)] text-center"
          style={{
            bottom: 'calc(1.25rem + var(--bf-safe-bottom))',
          }}
        >
          {appToast}
        </div>
      )}
    </>
  );
}
