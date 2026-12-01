/**
 * @license
 * SPDX-License-Identifier: Apache-2.0
 */

import { useCallback, useEffect, useState } from 'react';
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
import { parseEpubFile } from './utils/epubParser';
import { ensureSampleLibrarySeeded } from './utils/sampleBooks';
import {
  deleteAnnotation,
  deleteBookAndAssets,
  deleteBookmark,
  deleteGlossaryRule,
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
import { BookshelfView } from './components/BookshelfView';
import { ReaderView } from './components/ReaderView';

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
      const showHomeBars = () => {
        void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
        void setNativeBarsStyle(resolved.isLight);
      };
      showHomeBars();
      window.addEventListener('focus', showHomeBars);
      document.addEventListener('visibilitychange', showHomeBars);
      return () => {
        window.removeEventListener('focus', showHomeBars);
        document.removeEventListener('visibilitychange', showHomeBars);
      };
    }
  }, [settings.uiTheme, activeBook]);

  const openBook = useCallback(async (book: BookRecord) => {
    const [chapters, images, annotations, bookmarks, glossary] = await Promise.all([
      getBookChapters(book.id),
      getBookImageMetas(book.id),
      getBookAnnotations(book.id),
      getBookBookmarks(book.id),
      getBookGlossary(book.id),
    ]);

    await touchBookLastRead(book.id);
    setActiveBook(book);
    setActiveChapters(chapters);
    setActiveImages(images);
    setActiveAnnotations(annotations);
    setActiveBookmarks(bookmarks);
    setActiveGlossary(glossary);
  }, []);

  // Bootstrap offline DB & starter books
  useEffect(() => {
    let cancelled = false;
    (async () => {
      await ensureSampleLibrarySeeded();
      const [loadedBooks, loadedProgress, loadedStats, loadedSettings] = await Promise.all([
        listBooks(),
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
      if (params.get('autostart') === '1' && loadedBooks[0]) {
        openBook(loadedBooks[0]);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [openBook]);

  const handleImportEpub = async (file: File) => {
    setIsImporting(true);
    setImportError(null);
    try {
      const buffer = await file.arrayBuffer();
      const parsed = await parseEpubFile(buffer, file.name, { inlineChapterImages: false });
      const existing = books.find((b) => b.id === parsed.book.id);
      const bookToSave: BookRecord = existing
        ? {
            ...parsed.book,
            addedAt: existing.addedAt,
            category: existing.category,
            series: existing.series,
            tags: existing.tags,
            lastReadAt: Date.now(),
          }
        : parsed.book;
      await saveImportedBook(bookToSave, parsed.chapters, parsed.images);
      const updatedBooks = await listBooks();
      setBooks(updatedBooks);
      await openBook(bookToSave);
    } catch (err) {
      setImportError(
        err instanceof Error ? err.message : 'Unable to parse EPUB file.'
      );
    } finally {
      setIsImporting(false);
    }
  };

  const handleDeleteBook = async (bookId: string) => {
    await deleteBookAndAssets(bookId);
    const [updatedBooks, updatedProgress, updatedStats] = await Promise.all([
      listBooks(),
      getAllProgress(),
      getAllBookStats(),
    ]);
    setBooks(updatedBooks);
    setProgressMap(updatedProgress);
    setStatsMap(updatedStats);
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
    await saveAnnotation(item);
    setActiveAnnotations((prev) => {
      const idx = prev.findIndex((a) => a.id === item.id);
      if (idx >= 0) {
        const next = [...prev];
        next[idx] = item;
        return next;
      }
      return [item, ...prev];
    });
  };

  const handleDeleteAnnotation = async (id: string) => {
    await deleteAnnotation(id);
    setActiveAnnotations((prev) => prev.filter((a) => a.id !== id));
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
    const payload = await exportPortableBackup();
    const blob = new Blob([JSON.stringify(payload, null, 2)], {
      type: 'application/json',
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `bookflow-backup-${new Date().toISOString().slice(0, 10)}.json`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    setAppToast('Backup exported');
    window.setTimeout(() => setAppToast(null), 2000);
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
      setAppToast('Backup restored');
      window.setTimeout(() => setAppToast(null), 2000);
    } catch {
      setImportError('Invalid BookFlow backup JSON file.');
    }
  };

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
        <ReaderView
          book={activeBook}
          chapters={activeChapters}
          images={activeImages}
          initialProgress={progressMap[activeBook.id]}
          stats={statsMap[activeBook.id]}
          annotations={activeAnnotations}
          bookmarks={activeBookmarks}
          glossaryRules={activeGlossary}
          settings={settings}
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
          onBackToLibrary={async () => {
            await flushPendingReaderSettings();
            setActiveBook(null);
            setActiveChapters([]);
            setActiveImages([]);
            setActiveAnnotations([]);
            setActiveBookmarks([]);
            setActiveGlossary([]);
            void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
            setBooks(await listBooks());
          }}
        />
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
          className="fixed bottom-4 right-4 z-50 rounded-xl bf-ui-surface border px-4 py-2 text-xs font-medium shadow-xl"
          style={{
            bottom: 'calc(1rem + var(--bf-safe-bottom))',
            right: 'calc(1rem + var(--bf-safe-right))',
          }}
        >
          {appToast}
        </div>
      )}
    </>
  );
}
