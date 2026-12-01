import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  BookOpen,
  Calendar,
  Download,
  FileUp,
  Grid,
  Heart,
  Info,
  List,
  Menu,
  MoreVertical,
  Palette,
  Search,
  Shuffle,
  Star,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { BookRecord, BookStats, ReaderSettings, ReadingProgress } from '../types/bookflow';
import { resolveActiveTheme } from '../utils/themes';
import {
  ShelfFilter,
  isSafeImageUrl,
  isTiledTexturePreset,
  toggleShelfFilter,
} from '../utils/readerFeatures';
import { PWAInstallButton } from './PWAInstallButton';
import { BookInfoModal } from './BookInfoModal';
import { ReadingCalendarModal } from './ReadingCalendarModal';
import { AppThemeModal } from './AppThemeModal';

interface BookshelfViewProps {
  books: BookRecord[];
  progressMap: Record<string, ReadingProgress>;
  statsMap: Record<string, BookStats>;
  settings: ReaderSettings;
  isImporting: boolean;
  importError: string | null;
  onOpenBook: (book: BookRecord) => void;
  onImportEpub: (file: File) => void;
  onDeleteBook: (bookId: string) => void;
  onUpdateBook: (book: BookRecord) => void;
  onUpdateStats: (stats: BookStats) => void;
  onExportBackup: () => void;
  onImportBackup: (file: File) => void;
  onUpdateSettings: (next: ReaderSettings) => void;
  onImportError?: (message: string) => void;
  onDismissError: () => void;
}

export const BookshelfView: React.FC<BookshelfViewProps> = ({
  books,
  progressMap,
  statsMap,
  settings,
  isImporting,
  importError,
  onOpenBook,
  onImportEpub,
  onDeleteBook,
  onUpdateBook,
  onUpdateStats,
  onExportBackup,
  onImportBackup,
  onUpdateSettings,
  onImportError,
  onDismissError,
}) => {
  const [query, setQuery] = useState('');
  const [viewMode, setViewMode] = useState<'grid' | 'list'>('grid');
  const [filter, setFilter] = useState<ShelfFilter>('all');
  const [isDragging, setIsDragging] = useState(false);
  const [confirmDeleteId, setConfirmDeleteId] = useState<string | null>(null);
  const [showDrawer, setShowDrawer] = useState(false);
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const [infoBook, setInfoBook] = useState<BookRecord | null>(null);
  const [showCalendarModal, setShowCalendarModal] = useState(false);
  const [showAppThemeModal, setShowAppThemeModal] = useState(false);

  const epubInputRef = useRef<HTMLInputElement>(null);
  const backupInputRef = useRef<HTMLInputElement>(null);
  const overflowMenuRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!showOverflowMenu && !showDrawer) return;
    const handlePointerDown = (e: PointerEvent) => {
      if (
        showOverflowMenu &&
        overflowMenuRef.current &&
        !overflowMenuRef.current.contains(e.target as Node)
      ) {
        setShowOverflowMenu(false);
      }
    };
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setShowOverflowMenu(false);
        setShowDrawer(false);
      }
    };
    document.addEventListener('pointerdown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [showOverflowMenu, showDrawer]);

  const mostRecentBook = useMemo(() => {
    if (books.length === 0) return null;
    return [...books].sort((a, b) => b.lastReadAt - a.lastReadAt)[0];
  }, [books]);

  const filteredBooks = useMemo(() => {
    const q = query.trim().toLowerCase();
    return books.filter((book) => {
      const prog = progressMap[book.id]?.overallPercent ?? 0;
      const isFav = statsMap[book.id]?.isFavorite ?? false;
      if (filter === 'reading' && (prog <= 0 || prog >= 99.5)) return false;
      if (filter === 'finished' && prog < 99.5) return false;
      if (filter === 'favorites' && !isFav) return false;
      if (!q) return true;
      return (
        book.title.toLowerCase().includes(q) ||
        book.author.toLowerCase().includes(q) ||
        (book.category || '').toLowerCase().includes(q) ||
        (book.series || '').toLowerCase().includes(q) ||
        (book.tags || []).some((t) => t.toLowerCase().includes(q))
      );
    });
  }, [books, progressMap, statsMap, query, filter]);

  const handleOpenRandomBook = () => {
    if (books.length === 0) return;
    const chosen = books[Math.floor(Math.random() * books.length)];
    onOpenBook(chosen);
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setIsDragging(false);
    const file = e.dataTransfer.files?.[0];
    if (!file) return;
    if (file.name.toLowerCase().endsWith('.epub')) {
      onImportEpub(file);
    } else {
      onImportError?.('Unsupported file format. Please drop a valid .epub file.');
    }
  };

  const toggleFavorite = (book: BookRecord) => {
    const existing = statsMap[book.id] || {
      bookId: book.id,
      readingSeconds: 0,
      lastWpm: 220,
      isFavorite: false,
      rating: 0,
      dailySeconds: {},
    };
    onUpdateStats({ ...existing, isFavorite: !existing.isFavorite });
  };

  const activeTheme = resolveActiveTheme(settings);
  const applyBg = Boolean(settings.applyBgToLibrary);
  const hasCustomBg = applyBg && isSafeImageUrl(activeTheme.customBgImage);
  const customIsTiled = isTiledTexturePreset(activeTheme.customBgImage);
  const textureClass =
    applyBg && !hasCustomBg
      ? activeTheme.texture === 'starry'
        ? 'bf-texture-starry'
        : activeTheme.texture === 'paper'
          ? 'bf-texture-paper'
          : ''
      : '';

  return (
    <div
      data-testid="bookshelf-root"
      className="min-h-screen relative bf-ui-bg flex flex-col"
      style={{
        backgroundColor: applyBg ? activeTheme.bgColor : undefined,
        paddingTop: 'var(--bf-safe-top)',
        paddingRight: 'var(--bf-safe-right)',
        paddingBottom: 'var(--bf-safe-bottom)',
        paddingLeft: 'var(--bf-safe-left)',
      }}
      onDragOver={(e) => {
        e.preventDefault();
        setIsDragging(true);
      }}
      onDragLeave={() => setIsDragging(false)}
      onDrop={handleDrop}
    >
      {applyBg && (hasCustomBg || textureClass) && settings.backgroundTextureOpacity > 0 && (
        <div
          aria-hidden="true"
          data-testid="library-bg-layer"
          className={`pointer-events-none fixed inset-0 z-0 ${
            hasCustomBg
              ? customIsTiled
                ? 'bg-repeat'
                : 'bg-cover bg-center'
              : textureClass
          }`}
          style={{
            opacity: settings.backgroundTextureOpacity,
            filter:
              settings.backgroundTextureBlur > 0
                ? `blur(${settings.backgroundTextureBlur}px)`
                : undefined,
            backgroundImage: hasCustomBg ? `url("${activeTheme.customBgImage}")` : undefined,
          }}
        />
      )}

      {/* Top Bar */}
      <header className="sticky top-0 z-30 border-b bf-ui-header backdrop-blur-md">
        <div className="mx-auto max-w-6xl px-3 sm:px-6 h-16 flex items-center justify-between gap-3 sm:gap-6">
          <div className="flex items-center gap-2">
            <button
              type="button"
              aria-label="Open library navigation drawer"
              onClick={() => setShowDrawer(true)}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bf-ui-text bf-ui-hover transition"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-lg font-bold tracking-tight bf-ui-text whitespace-nowrap shrink-0">
              BookFlow
            </span>
          </div>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium bf-ui-muted">
            <button
              type="button"
              onClick={() => setFilter('all')}
              className={`hover:text-[var(--ui-text)] transition whitespace-nowrap shrink-0 ${
                filter === 'all' ? 'bf-ui-text underline underline-offset-8' : ''
              }`}
              style={filter === 'all' ? { textDecorationColor: 'var(--ui-primary)' } : undefined}
            >
              All Books
            </button>
            <button
              type="button"
              onClick={() => setFilter('reading')}
              className={`hover:text-[var(--ui-text)] transition whitespace-nowrap shrink-0 ${
                filter === 'reading' ? 'bf-ui-text underline underline-offset-8' : ''
              }`}
              style={filter === 'reading' ? { textDecorationColor: 'var(--ui-primary)' } : undefined}
            >
              In Progress
            </button>
            <button
              type="button"
              onClick={() => setFilter('favorites')}
              className={`hover:text-[var(--ui-text)] transition whitespace-nowrap shrink-0 ${
                filter === 'favorites' ? 'bf-ui-text underline underline-offset-8' : ''
              }`}
              style={filter === 'favorites' ? { textDecorationColor: 'var(--ui-primary)' } : undefined}
            >
              Favorites
            </button>
            <button
              type="button"
              onClick={handleOpenRandomBook}
              className="hover:text-[var(--ui-text)] transition whitespace-nowrap shrink-0"
            >
              Random Book
            </button>
          </nav>

          <div className="flex items-center gap-1.5 sm:gap-2 shrink-0 relative">
            <PWAInstallButton />
            <button
              type="button"
              aria-label="Open reading calendar"
              data-testid="bookshelf-calendar-btn"
              onClick={() => setShowCalendarModal(true)}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:text-[var(--ui-primary)] transition"
              title="Reading Calendar & Statistics"
            >
              <Calendar className="h-4.5 w-4.5" />
            </button>
            <button
              type="button"
              onClick={() => epubInputRef.current?.click()}
              disabled={isImporting}
              className="bf-ui-primary-btn min-h-[44px] inline-flex items-center gap-2 px-3.5 sm:px-4 py-2 text-xs sm:text-sm font-semibold disabled:opacity-60 transition whitespace-nowrap shrink-0"
            >
              <FileUp className="h-4 w-4" />
              {isImporting ? 'Importing...' : 'Import EPUB'}
            </button>

            <div ref={overflowMenuRef} className="relative">
              <button
                type="button"
                aria-label="More shelf actions"
                aria-expanded={showOverflowMenu}
                onClick={() => setShowOverflowMenu((v) => !v)}
                className="min-h-[44px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover transition"
              >
                <MoreVertical className="h-4 w-4" />
              </button>

              {showOverflowMenu && (
              <div
                className="absolute right-0 top-14 z-40 w-56 rounded-2xl border bf-ui-surface p-1.5 shadow-2xl text-xs"
                onClick={() => setShowOverflowMenu(false)}
              >
                <button
                  type="button"
                  onClick={() => setShowAppThemeModal(true)}
                  className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-text bf-ui-hover text-left font-medium"
                >
                  <Palette className="h-3.5 w-3.5 bf-ui-accent" />
                  App Theme &amp; UI Colors
                </button>
                <button
                  type="button"
                  onClick={handleOpenRandomBook}
                  className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-text bf-ui-hover text-left"
                >
                  <Shuffle className="h-3.5 w-3.5 bf-ui-accent" />
                  Open a random book
                </button>
                <button
                  type="button"
                  onClick={onExportBackup}
                  className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-text bf-ui-hover text-left"
                >
                  <Download className="h-3.5 w-3.5 bf-ui-muted" />
                  Export Backup JSON
                </button>
                <button
                  type="button"
                  onClick={() => backupInputRef.current?.click()}
                  className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-text bf-ui-hover text-left"
                >
                  <Upload className="h-3.5 w-3.5 bf-ui-muted" />
                  Restore Backup JSON
                </button>
              </div>
              )}
            </div>
          </div>
        </div>
      </header>

      <input
        ref={epubInputRef}
        type="file"
        accept=".epub,application/epub+zip"
        onChange={(e) => {
          const f = e.target.files?.[0];
          if (f) onImportEpub(f);
          e.target.value = '';
        }}
        className="hidden"
      />
      <input
        ref={backupInputRef}
        type="file"
        accept=".json,application/json"
        onChange={(e) => {
          const f = e.target.files?.[0];
          if (f) onImportBackup(f);
          e.target.value = '';
        }}
        className="hidden"
      />

      {/* Main Content */}
      <main className="relative z-10 flex-1 mx-auto w-full max-w-6xl px-4 sm:px-6 py-6 sm:py-8 pb-24 space-y-6">
        {importError && (
          <div
            role="alert"
            className={`rounded-xl border px-4 py-3 text-sm flex items-center justify-between gap-4 ${
              settings.uiTheme?.isLight
                ? 'border-rose-300 bg-rose-100 text-rose-900'
                : 'border-rose-500/40 bg-rose-500/15 text-rose-200'
            }`}
          >
            <span>{importError}</span>
            <button
              type="button"
              onClick={onDismissError}
              className={`text-xs font-semibold underline shrink-0 ${
                settings.uiTheme?.isLight
                  ? 'text-rose-700 hover:text-rose-950'
                  : 'text-rose-300 hover:text-white'
              }`}
            >
              Dismiss
            </button>
          </div>
        )}

        {/* Workspace Toolbar: Search, Filters, View Mode */}
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="relative flex-1 max-w-md">
            <Search className="h-4 w-4 bf-ui-muted absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              aria-label="Search offline library"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search title or author..."
              className="bf-ui-input w-full min-h-[44px] border pl-10 pr-4 text-sm focus:outline-none transition"
            />
          </div>

          <div className="flex items-center justify-between sm:justify-end gap-2">
            <div className="flex items-center gap-0.5 sm:gap-1 rounded-xl bf-ui-card p-1 border overflow-x-auto bf-no-scrollbar min-w-0">
              {(
                [
                  { id: 'all', label: `All (${books.length})` },
                  { id: 'reading', label: 'Reading' },
                  { id: 'favorites', label: 'Favorites' },
                  { id: 'finished', label: 'Finished' },
                ] as const
              ).map((tab) => (
                <button
                  key={tab.id}
                  type="button"
                  aria-pressed={filter === tab.id}
                  onClick={(e) => {
                    e.currentTarget.blur();
                    setFilter((prev) => toggleShelfFilter(prev, tab.id));
                  }}
                  className={`min-h-[36px] px-2 sm:px-3 rounded-lg text-[11px] sm:text-xs font-medium transition whitespace-nowrap ${
                    filter === tab.id
                      ? 'bf-ui-primary-btn font-semibold'
                      : 'bf-ui-muted hover:text-[var(--ui-text)]'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>

            <div className="flex items-center gap-1 rounded-xl bf-ui-card p-1 border shrink-0">
              <button
                type="button"
                aria-label="Grid view"
                aria-pressed={viewMode === 'grid'}
                onClick={() => setViewMode('grid')}
                className={`min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg transition ${
                  viewMode === 'grid' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <Grid className="h-4 w-4" />
              </button>
              <button
                type="button"
                aria-label="List view"
                aria-pressed={viewMode === 'list'}
                onClick={() => setViewMode('list')}
                className={`min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg transition ${
                  viewMode === 'list' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <List className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>

        {/* Books Grid / List */}
        {filteredBooks.length === 0 ? (
          <div className="rounded-2xl border border-dashed bf-ui-card p-12 text-center space-y-3">
            <BookOpen className="h-9 w-9 bf-ui-muted mx-auto" />
            <h2 className="text-base font-semibold bf-ui-text">
              {books.length === 0 ? 'Your offline bookshelf is empty' : 'No matching books'}
            </h2>
            <p className="text-xs bf-ui-muted max-w-sm mx-auto leading-relaxed">
              Import any .epub file from your device to read offline with customizable typography, pull-to-load chapters, and notes.
            </p>
            <button
              type="button"
              onClick={() => epubInputRef.current?.click()}
              className="bf-ui-primary-btn mt-2 min-h-[44px] inline-flex items-center gap-2 px-5 text-sm font-semibold transition"
            >
              <FileUp className="h-4 w-4" />
              Import .EPUB File
            </button>
          </div>
        ) : viewMode === 'grid' ? (
          <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-5">
            {filteredBooks.map((book) => {
              const prog = progressMap[book.id]?.overallPercent ?? 0;
              const bookStats = statsMap[book.id];
              return (
                <article key={book.id} className="group flex flex-col space-y-2.5">
                  <div className="relative aspect-[3/4] w-full rounded-xl overflow-hidden border bf-ui-border bf-ui-card shadow-lg">
                    <button
                      type="button"
                      onClick={() => onOpenBook(book)}
                      aria-label={`Read ${book.title}`}
                      className="w-full h-full block text-left focus-visible:outline-2 focus-visible:outline-[var(--ui-primary)]"
                    >
                      {book.coverUrl ? (
                        <img
                          src={book.coverUrl}
                          alt={book.title}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover group-hover:scale-[1.03] transition-transform duration-200"
                        />
                      ) : (
                        <div className="h-full w-full flex flex-col items-center justify-center p-4 text-center bf-ui-card">
                          <BookOpen className="h-8 w-8 bf-ui-muted mb-2" />
                          <span className="text-xs font-serif font-semibold bf-ui-text line-clamp-3">
                            {book.title}
                          </span>
                        </div>
                      )}
                    </button>

                    {/* Top-left Favorite Heart */}
                    <button
                      type="button"
                      aria-label={bookStats?.isFavorite ? `Unfavorite ${book.title}` : `Favorite ${book.title}`}
                      onClick={() => toggleFavorite(book)}
                      className={`absolute top-2 left-2 h-8 w-8 rounded-lg bg-black/65 flex items-center justify-center transition ${
                        bookStats?.isFavorite
                          ? 'text-rose-400 opacity-100'
                          : 'text-slate-300 opacity-0 group-hover:opacity-100 focus:opacity-100 hover:text-rose-400'
                      }`}
                    >
                      <Heart className={`h-3.5 w-3.5 ${bookStats?.isFavorite ? 'fill-rose-400' : ''}`} />
                    </button>

                    {/* Top-right Info & Remove actions */}
                    <div className="absolute top-2 right-2 flex items-center gap-1 opacity-0 group-hover:opacity-100 focus-within:opacity-100 transition">
                      <button
                        type="button"
                        aria-label={`Book info for ${book.title}`}
                        onClick={() => setInfoBook(book)}
                        className="h-8 w-8 rounded-lg bg-black/70 text-slate-200 hover:bg-[var(--ui-primary)] hover:text-[var(--ui-on-primary)] flex items-center justify-center transition"
                      >
                        <Info className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        aria-label={`Remove ${book.title}`}
                        onClick={() =>
                          setConfirmDeleteId(confirmDeleteId === book.id ? null : book.id)
                        }
                        className="h-8 w-8 rounded-lg bg-black/70 text-slate-300 hover:bg-rose-600 hover:text-white flex items-center justify-center transition"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>

                    {/* Progress hairline bar */}
                    <div className="absolute bottom-0 inset-x-0 h-1 bg-black/50">
                      <div
                        className="h-full bf-ui-accent-bg transition-all"
                        style={{ width: `${Math.max(prog > 0 ? 4 : 0, prog)}%` }}
                      />
                    </div>
                  </div>

                  <div className="flex items-start justify-between gap-1.5">
                    <div className="min-w-0 flex-1">
                      <button
                        type="button"
                        onClick={() => onOpenBook(book)}
                        className="text-left w-full"
                      >
                        <h3 className="text-sm font-semibold bf-ui-text line-clamp-1 group-hover:text-[var(--ui-primary)] transition-colors">
                          {book.title}
                        </h3>
                      </button>
                      <p className="text-xs bf-ui-muted mt-0.5 truncate tabular-nums">
                        {book.author} · {prog.toFixed(0)}%
                        {bookStats?.rating ? ` · ★${bookStats.rating}` : ''}
                      </p>
                    </div>
                    <button
                      type="button"
                      aria-label={`Inspect statistics for ${book.title}`}
                      onClick={() => setInfoBook(book)}
                      className="h-7 w-7 flex items-center justify-center rounded-lg bf-ui-muted hover:text-[var(--ui-text)] bf-ui-hover shrink-0"
                    >
                      <MoreVertical className="h-3.5 w-3.5" />
                    </button>
                  </div>

                  {confirmDeleteId === book.id && (
                    <div className="flex items-center gap-2 pt-1">
                      <button
                        type="button"
                        onClick={() => {
                          onDeleteBook(book.id);
                          setConfirmDeleteId(null);
                        }}
                        className="flex-1 min-h-[34px] rounded-lg bg-rose-600 text-xs font-semibold text-white hover:bg-rose-500"
                      >
                        Delete
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteId(null)}
                        className="flex-1 min-h-[34px] rounded-lg bf-ui-input border text-xs bf-ui-muted"
                      >
                        Cancel
                      </button>
                    </div>
                  )}
                </article>
              );
            })}
          </div>
        ) : (
          <div className="divide-y bf-ui-border rounded-2xl border bf-ui-card overflow-hidden">
            {filteredBooks.map((book) => {
              const prog = progressMap[book.id]?.overallPercent ?? 0;
              const bookStats = statsMap[book.id];
              return (
                <div
                  key={book.id}
                  className="flex items-center justify-between gap-3 px-4 py-3 bf-ui-hover transition"
                >
                  <button
                    type="button"
                    onClick={() => onOpenBook(book)}
                    className="flex items-center gap-4 flex-1 min-w-0 text-left"
                  >
                    <div className="h-16 w-12 rounded-lg overflow-hidden border bf-ui-border bf-ui-input shrink-0">
                      {book.coverUrl ? (
                        <img
                          src={book.coverUrl}
                          alt={book.title}
                          referrerPolicy="no-referrer"
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <div className="h-full w-full flex items-center justify-center">
                          <BookOpen className="h-5 w-5 bf-ui-muted" />
                        </div>
                      )}
                    </div>
                    <div className="min-w-0 flex-1">
                      <h3 className="text-sm font-semibold bf-ui-text truncate">
                        {book.title}
                      </h3>
                      <p className="text-xs bf-ui-muted mt-0.5 truncate tabular-nums">
                        {book.author} · {book.chapterCount} Chapters · {prog.toFixed(1)}% read
                      </p>
                    </div>
                  </button>

                  <div className="flex items-center gap-1 shrink-0">
                    {confirmDeleteId === book.id ? (
                      <div className="flex items-center gap-1.5">
                        <button
                          type="button"
                          onClick={() => {
                            onDeleteBook(book.id);
                            setConfirmDeleteId(null);
                          }}
                          className="min-h-[34px] rounded-lg bg-rose-600 px-2.5 text-xs font-semibold text-white hover:bg-rose-500"
                        >
                          Delete
                        </button>
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(null)}
                          className="min-h-[34px] rounded-lg bf-ui-input border px-2.5 text-xs bf-ui-muted"
                        >
                          Cancel
                        </button>
                      </div>
                    ) : (
                      <>
                        <button
                          type="button"
                          aria-label={`Book info for ${book.title}`}
                          onClick={() => setInfoBook(book)}
                          className="min-h-[42px] min-w-[42px] flex items-center justify-center rounded-xl bf-ui-muted hover:text-[var(--ui-primary)] bf-ui-hover transition"
                        >
                          <Info className="h-4 w-4" />
                        </button>
                        <button
                          type="button"
                          aria-label={bookStats?.isFavorite ? `Unfavorite ${book.title}` : `Favorite ${book.title}`}
                          onClick={() => toggleFavorite(book)}
                          className="min-h-[42px] min-w-[42px] flex items-center justify-center rounded-xl bf-ui-muted hover:text-rose-400 bf-ui-hover transition"
                        >
                          <Heart className={`h-4 w-4 ${bookStats?.isFavorite ? 'fill-rose-400 text-rose-400' : ''}`} />
                        </button>
                        <button
                          type="button"
                          aria-label={`Remove ${book.title}`}
                          onClick={() => setConfirmDeleteId(book.id)}
                          className="min-h-[42px] min-w-[42px] flex items-center justify-center rounded-xl bf-ui-muted hover:text-rose-400 bf-ui-hover transition"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </main>

      {/* Bottom-Right Continue Reading FAB (Moon+ style) */}
      {mostRecentBook && (
        <button
          type="button"
          aria-label={`Continue reading ${mostRecentBook.title}`}
          data-testid="continue-reading-fab"
          onClick={() => onOpenBook(mostRecentBook)}
          className="fixed bottom-6 right-6 z-30 h-14 w-14 rounded-full bf-ui-primary-btn border bf-ui-border shadow-2xl flex items-center justify-center transition-transform hover:scale-105"
          style={{ bottom: 'calc(1.5rem + var(--bf-safe-bottom))' }}
          title={`Continue: ${mostRecentBook.title}`}
        >
          <BookOpen className="h-6 w-6" />
        </button>
      )}

      {/* Left Slide-Out Library Drawer (Moon+ Shelf Menu) */}
      {showDrawer && (
        <div
          className="fixed inset-0 z-50 flex justify-start bg-black/65 backdrop-blur-xs"
          onClick={() => setShowDrawer(false)}
        >
          <aside
            role="dialog"
            aria-modal="true"
            aria-label="Library menu"
            data-testid="library-drawer"
            className="w-72 h-full bf-ui-surface border-r flex flex-col shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="px-4 py-4 border-b bf-ui-border flex items-center justify-between">
              <div>
                <h2 className="text-base font-bold bf-ui-text">BookFlow</h2>
                <p className="text-[11px] bf-ui-muted">Offline EPUB Library</p>
              </div>
              <button
                type="button"
                aria-label="Close library menu"
                onClick={() => setShowDrawer(false)}
                className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto p-2 space-y-1 text-sm">
              {mostRecentBook && (
                <button
                  type="button"
                  onClick={() => {
                    setShowDrawer(false);
                    onOpenBook(mostRecentBook);
                  }}
                  className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-option-active border font-medium"
                >
                  <BookOpen className="h-4 w-4 shrink-0 bf-ui-accent" />
                  <span className="truncate">Recent: {mostRecentBook.title}</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => {
                  setFilter('all');
                  setShowDrawer(false);
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Grid className="h-4 w-4 bf-ui-muted" />
                My Shelf ({books.length})
              </button>
              <button
                type="button"
                onClick={() => {
                  setFilter('favorites');
                  setShowDrawer(false);
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Star className="h-4 w-4 text-amber-400" />
                Favorites
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowDrawer(false);
                  handleOpenRandomBook();
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Shuffle className="h-4 w-4 bf-ui-muted" />
                Open a random book
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowDrawer(false);
                  setShowCalendarModal(true);
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Calendar className="h-4 w-4 bf-ui-accent" />
                Reading Calendar &amp; Stats
              </button>

              <div className="my-2 border-t bf-ui-border" />

              {/* App Theme & Material UI Color Settings */}
              <button
                type="button"
                data-testid="drawer-app-theme-btn"
                onClick={() => {
                  setShowDrawer(false);
                  setShowAppThemeModal(true);
                }}
                className="w-full min-h-[46px] flex items-center justify-between gap-2 rounded-xl px-3 text-left bf-ui-card border bf-ui-hover transition"
              >
                <span className="flex items-center gap-3 font-medium bf-ui-text">
                  <Palette className="h-4 w-4 bf-ui-accent shrink-0" />
                  <span>App Theme &amp; UI Colors</span>
                </span>
                <span className="flex items-center gap-1 shrink-0">
                  <span
                    className="h-3.5 w-3.5 rounded-full border bf-ui-border"
                    style={{ backgroundColor: settings.uiTheme?.colors?.primary || '#38BDF8' }}
                  />
                  <span
                    className="h-3.5 w-3.5 rounded-full border bf-ui-border"
                    style={{ backgroundColor: settings.uiTheme?.colors?.surface || '#14171F' }}
                  />
                </span>
              </button>

              <div className="my-2 border-t bf-ui-border" />

              <button
                type="button"
                onClick={() => {
                  setShowDrawer(false);
                  epubInputRef.current?.click();
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <FileUp className="h-4 w-4 bf-ui-accent" />
                Import EPUB File
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowDrawer(false);
                  onExportBackup();
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Download className="h-4 w-4 bf-ui-muted" />
                Export Backup JSON
              </button>
              <button
                type="button"
                onClick={() => {
                  setShowDrawer(false);
                  backupInputRef.current?.click();
                }}
                className="w-full min-h-[44px] flex items-center gap-3 rounded-xl px-3 text-left bf-ui-text bf-ui-hover"
              >
                <Upload className="h-4 w-4 bf-ui-muted" />
                Restore Backup JSON
              </button>
            </div>
          </aside>
        </div>
      )}

      {/* App Theme & Material UI Color Modal */}
      {showAppThemeModal && (
        <AppThemeModal
          uiTheme={settings.uiTheme}
          onUpdateUiTheme={(nextUiTheme) =>
            onUpdateSettings({
              ...settings,
              uiTheme: nextUiTheme,
            })
          }
          onClose={() => setShowAppThemeModal(false)}
        />
      )}

      {/* Book Information & Reading Statistics Modal */}
      {infoBook && (
        <BookInfoModal
          book={infoBook}
          progress={progressMap[infoBook.id]}
          stats={statsMap[infoBook.id]}
          onUpdateBook={(updated) => {
            setInfoBook(updated);
            onUpdateBook(updated);
          }}
          onUpdateStats={onUpdateStats}
          onOpenBook={onOpenBook}
          onClose={() => setInfoBook(null)}
        />
      )}

      {/* Monthly Reading Calendar & Annual Statistics Modal */}
      {showCalendarModal && (
        <ReadingCalendarModal
          books={books}
          statsMap={statsMap}
          onOpenBook={onOpenBook}
          onClose={() => setShowCalendarModal(false)}
        />
      )}

      {/* Drag-and-drop EPUB overlay */}
      {isDragging && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm pointer-events-none">
          <div className="rounded-2xl border-2 border-dashed border-[var(--ui-primary)] bf-ui-surface px-8 py-6 text-center">
            <FileUp className="h-8 w-8 bf-ui-accent mx-auto mb-2" />
            <p className="text-base font-semibold bf-ui-text">Drop .EPUB file to import offline</p>
          </div>
        </div>
      )}
    </div>
  );
};
