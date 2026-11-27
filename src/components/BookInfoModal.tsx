import React, { useRef, useState } from 'react';
import {
  BookOpen,
  Check,
  Clock,
  Edit3,
  ExternalLink,
  Heart,
  ImagePlus,
  RotateCcw,
  Star,
  X,
} from 'lucide-react';
import { BookRecord, BookStats, ReadingProgress } from '../types/bookflow';
import { estimateRemainingReadingMinutes, isSafeImageUrl } from '../utils/readerFeatures';

interface BookInfoModalProps {
  book: BookRecord;
  progress?: ReadingProgress;
  stats?: BookStats;
  chapterWordCounts?: number[];
  onUpdateBook: (book: BookRecord) => void;
  onUpdateStats: (stats: BookStats) => void;
  onOpenBook?: (book: BookRecord) => void;
  onClose: () => void;
}

function formatDuration(totalSeconds: number): string {
  if (totalSeconds < 60) return `${totalSeconds}s`;
  const mins = Math.floor(totalSeconds / 60);
  const hrs = Math.floor(mins / 60);
  const remMins = mins % 60;
  return hrs > 0 ? `${hrs}h ${remMins}m` : `${mins}m`;
}

function formatBytes(bytes?: number): string {
  if (!bytes) return 'Local EPUB';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

export const BookInfoModal: React.FC<BookInfoModalProps> = ({
  book,
  progress,
  stats,
  chapterWordCounts,
  onUpdateBook,
  onUpdateStats,
  onOpenBook,
  onClose,
}) => {
  const coverInputRef = useRef<HTMLInputElement>(null);
  const [editingMetadata, setEditingMetadata] = useState(false);
  const [draftTitle, setDraftTitle] = useState(book.title);
  const [draftAuthor, setDraftAuthor] = useState(book.author);
  const [draftCategory, setDraftCategory] = useState(book.category || '');
  const [draftSeries, setDraftSeries] = useState(book.series || '');
  const [draftTags, setDraftTags] = useState((book.tags || []).join(', '));
  const [draftDesc, setDraftDesc] = useState(book.description || '');

  const currentStats: BookStats = stats || {
    bookId: book.id,
    readingSeconds: 0,
    lastWpm: 220,
    isFavorite: false,
    rating: 0,
    dailySeconds: {},
  };

  const estPages = Math.max(1, Math.ceil((book.totalWords || 300) / 220));
  const estChars = book.totalChars || Math.round((book.totalWords || 0) * 6);
  const pct = progress?.overallPercent ?? 0;
  const currentPageEst = Math.max(1, Math.round((pct / 100) * estPages));

  const timeRem = estimateRemainingReadingMinutes({
    chapterWordCounts:
      chapterWordCounts && chapterWordCounts.length > 0
        ? chapterWordCounts
        : [Math.max(200, Math.round((book.totalWords || 1000) * (1 - pct / 100)))],
    chapterIndex: chapterWordCounts ? progress?.chapterIndex ?? 0 : 0,
    chapterRatio: chapterWordCounts ? progress?.scrollRatio ?? 0 : 0,
    wpm: currentStats.lastWpm || 220,
  });

  const recentDays = Object.entries(currentStats.dailySeconds || {})
    .sort((a, b) => b[0].localeCompare(a[0]))
    .slice(0, 5);

  const handleCoverUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !file.type.startsWith('image/') || file.size > 8 * 1024 * 1024) {
      e.target.value = '';
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string' && isSafeImageUrl(reader.result)) {
        onUpdateBook({ ...book, coverUrl: reader.result });
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const handleSaveMetadata = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanTags = draftTags
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean);
    onUpdateBook({
      ...book,
      title: draftTitle.trim() || book.title,
      author: draftAuthor.trim() || book.author,
      category: draftCategory.trim() || undefined,
      series: draftSeries.trim() || undefined,
      tags: cleanTags.length > 0 ? cleanTags : undefined,
      description: draftDesc.trim(),
    });
    setEditingMetadata(false);
  };

  const searchQuery = encodeURIComponent(`${book.title} ${book.author}`.trim());

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={`Book information for ${book.title}`}
        data-testid="book-info-modal"
        className="w-full max-w-lg rounded-2xl border border-slate-700/80 bg-[#14171F] text-slate-100 shadow-2xl overflow-hidden max-h-[88vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b border-slate-800">
          <h2 className="text-sm font-semibold">
            {editingMetadata ? 'Edit Book Details' : 'Book Information & Statistics'}
          </h2>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => setEditingMetadata((v) => !v)}
              className={`min-h-[34px] inline-flex items-center gap-1.5 rounded-lg px-2.5 text-xs font-medium transition ${
                editingMetadata
                  ? 'bg-sky-500 text-slate-950'
                  : 'bg-[#1D222E] text-sky-400 hover:bg-slate-800'
              }`}
            >
              <Edit3 className="h-3.5 w-3.5" />
              {editingMetadata ? 'Summary' : 'MORE...'}
            </button>
            <button
              type="button"
              aria-label="Close book information"
              onClick={onClose}
              className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-xl text-slate-400 hover:bg-slate-800 hover:text-white"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div className="overflow-y-auto p-4 sm:p-5 space-y-5">
          {editingMetadata ? (
            <form onSubmit={handleSaveMetadata} className="space-y-3.5 text-xs">
              <div className="flex items-center gap-4">
                <div className="relative w-20 h-28 rounded-xl overflow-hidden border border-slate-700 bg-[#1B1F2A] shrink-0">
                  {book.coverUrl ? (
                    <img
                      src={book.coverUrl}
                      alt={book.title}
                      referrerPolicy="no-referrer"
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="h-full w-full flex items-center justify-center">
                      <BookOpen className="h-6 w-6 text-slate-500" />
                    </div>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => coverInputRef.current?.click()}
                  className="min-h-[40px] inline-flex items-center gap-2 rounded-xl border border-slate-700 bg-[#1B1F2A] px-3.5 text-xs font-medium text-sky-400 hover:border-sky-500"
                >
                  <ImagePlus className="h-4 w-4" />
                  Select Cover Image
                </button>
              </div>

              <label className="block space-y-1">
                <span className="text-slate-400">Book Title</span>
                <input
                  type="text"
                  value={draftTitle}
                  onChange={(e) => setDraftTitle(e.target.value)}
                  className="w-full min-h-[40px] rounded-xl border border-slate-700 bg-[#0E1117] px-3 text-slate-100 focus:outline-none focus:border-sky-400"
                />
              </label>

              <label className="block space-y-1">
                <span className="text-slate-400">Book Author</span>
                <input
                  type="text"
                  value={draftAuthor}
                  onChange={(e) => setDraftAuthor(e.target.value)}
                  className="w-full min-h-[40px] rounded-xl border border-slate-700 bg-[#0E1117] px-3 text-slate-100 focus:outline-none focus:border-sky-400"
                />
              </label>

              <div className="grid grid-cols-2 gap-3">
                <label className="block space-y-1">
                  <span className="text-slate-400">Category</span>
                  <input
                    type="text"
                    value={draftCategory}
                    onChange={(e) => setDraftCategory(e.target.value)}
                    placeholder="e.g. Fiction, Sci-Fi"
                    className="w-full min-h-[40px] rounded-xl border border-slate-700 bg-[#0E1117] px-3 text-slate-100 focus:outline-none focus:border-sky-400"
                  />
                </label>
                <label className="block space-y-1">
                  <span className="text-slate-400">Series</span>
                  <input
                    type="text"
                    value={draftSeries}
                    onChange={(e) => setDraftSeries(e.target.value)}
                    placeholder="Series name"
                    className="w-full min-h-[40px] rounded-xl border border-slate-700 bg-[#0E1117] px-3 text-slate-100 focus:outline-none focus:border-sky-400"
                  />
                </label>
              </div>

              <label className="block space-y-1">
                <span className="text-slate-400">Tags (comma separated)</span>
                <input
                  type="text"
                  value={draftTags}
                  onChange={(e) => setDraftTags(e.target.value)}
                  placeholder="classic, mystery, favorite"
                  className="w-full min-h-[40px] rounded-xl border border-slate-700 bg-[#0E1117] px-3 text-slate-100 focus:outline-none focus:border-sky-400"
                />
              </label>

              <label className="block space-y-1">
                <span className="text-slate-400">Description</span>
                <textarea
                  rows={3}
                  value={draftDesc}
                  onChange={(e) => setDraftDesc(e.target.value)}
                  className="w-full rounded-xl border border-slate-700 bg-[#0E1117] p-3 text-slate-100 focus:outline-none focus:border-sky-400"
                />
              </label>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditingMetadata(false)}
                  className="min-h-[40px] px-4 rounded-xl bg-slate-800 text-slate-300 hover:text-white"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="min-h-[40px] inline-flex items-center gap-1.5 px-4 rounded-xl bg-sky-500 text-slate-950 font-semibold hover:bg-sky-400"
                >
                  <Check className="h-3.5 w-3.5" />
                  Save Changes
                </button>
              </div>
            </form>
          ) : (
            <>
              {/* Header: Cover + Title + Favorite & Rating */}
              <div className="flex gap-4">
                <div className="relative w-24 h-34 rounded-xl overflow-hidden border border-slate-700 bg-[#1B1F2A] shrink-0">
                  {book.coverUrl ? (
                    <img
                      src={book.coverUrl}
                      alt={book.title}
                      referrerPolicy="no-referrer"
                      className="h-full w-full object-cover"
                    />
                  ) : (
                    <div className="h-full w-full flex items-center justify-center">
                      <BookOpen className="h-7 w-7 text-slate-500" />
                    </div>
                  )}
                  <button
                    type="button"
                    aria-label="Upload custom cover image"
                    onClick={() => coverInputRef.current?.click()}
                    className="absolute bottom-1.5 right-1.5 h-7 w-7 rounded-lg bg-black/75 text-slate-200 hover:bg-sky-500 hover:text-slate-950 flex items-center justify-center transition"
                    title="Change Cover"
                  >
                    <ImagePlus className="h-3.5 w-3.5" />
                  </button>
                </div>

                <div className="flex-1 min-w-0 space-y-2">
                  <div>
                    <h3 className="text-base font-bold text-white leading-snug">{book.title}</h3>
                    <p className="text-xs text-slate-400 mt-0.5">{book.author}</p>
                    {(book.category || book.series) && (
                      <p className="text-[11px] text-sky-400 mt-1 truncate">
                        {[book.category, book.series].filter(Boolean).join(' · ')}
                      </p>
                    )}
                  </div>

                  {/* 1-5 Star Rating + Favorite */}
                  <div className="flex items-center gap-3 pt-1">
                    <div className="flex items-center gap-0.5" aria-label="Book rating">
                      {[1, 2, 3, 4, 5].map((star) => (
                        <button
                          key={star}
                          type="button"
                          aria-label={`Rate ${star} stars`}
                          onClick={() =>
                            onUpdateStats({
                              ...currentStats,
                              rating: currentStats.rating === star ? 0 : star,
                            })
                          }
                          className="p-1 rounded hover:bg-slate-800 transition"
                        >
                          <Star
                            className={`h-4 w-4 ${
                              star <= currentStats.rating
                                ? 'fill-amber-400 text-amber-400'
                                : 'text-slate-600'
                            }`}
                          />
                        </button>
                      ))}
                    </div>
                    <button
                      type="button"
                      aria-label={currentStats.isFavorite ? 'Remove from favorites' : 'Add to favorites'}
                      aria-pressed={currentStats.isFavorite}
                      onClick={() =>
                        onUpdateStats({ ...currentStats, isFavorite: !currentStats.isFavorite })
                      }
                      className={`min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border px-2.5 text-xs font-medium transition ${
                        currentStats.isFavorite
                          ? 'border-rose-500/60 bg-rose-500/15 text-rose-300'
                          : 'border-slate-700 bg-slate-800/70 text-slate-300 hover:text-white'
                      }`}
                    >
                      <Heart
                        className={`h-3.5 w-3.5 ${currentStats.isFavorite ? 'fill-rose-400 text-rose-400' : ''}`}
                      />
                      Favorite
                    </button>
                  </div>

                  {/* Progress Strip */}
                  <div className="space-y-1 pt-1">
                    <div className="flex items-center justify-between text-[11px] text-slate-400 tabular-nums">
                      <span>
                        Page {currentPageEst} / {estPages}
                      </span>
                      <span className="text-sky-400 font-semibold">{pct.toFixed(1)}%</span>
                    </div>
                    <div className="h-1.5 rounded-full bg-slate-800 overflow-hidden">
                      <div
                        className="h-full bg-sky-400 transition-all"
                        style={{ width: `${Math.min(100, Math.max(0, pct))}%` }}
                      />
                    </div>
                  </div>
                </div>
              </div>

              {book.tags && book.tags.length > 0 && (
                <div className="flex flex-wrap gap-1.5">
                  {book.tags.map((tag) => (
                    <span
                      key={tag}
                      className="rounded-md bg-[#1D222E] border border-slate-700/80 px-2 py-0.5 text-[11px] text-slate-300"
                    >
                      #{tag}
                    </span>
                  ))}
                </div>
              )}

              {book.description && (
                <p className="text-xs text-slate-300 leading-relaxed bg-[#0E1117] border border-slate-800/80 rounded-xl p-3">
                  {book.description}
                </p>
              )}

              {/* Reading Statistics Grid */}
              <div className="rounded-xl border border-slate-800 bg-[#0E1117] p-3.5 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-200">
                    <Clock className="h-3.5 w-3.5 text-sky-400" />
                    Reading Statistics
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateStats({
                        ...currentStats,
                        readingSeconds: 0,
                        dailySeconds: {},
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] text-slate-400 hover:text-rose-400 transition"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Clear Statistics
                  </button>
                </div>

                <div className="grid grid-cols-3 gap-2.5 text-center">
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {formatDuration(currentStats.readingSeconds)}
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Reading Time</div>
                  </div>
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {currentStats.lastWpm || 220} wpm
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Reading Speed</div>
                  </div>
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {timeRem.minsLeftInChapter}m / {timeRem.minsLeftInBook}m
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Left (Ch / Book)</div>
                  </div>
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {book.chapterCount} ch · {estPages} p
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Length</div>
                  </div>
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {(book.totalWords || 0).toLocaleString()}
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Words</div>
                  </div>
                  <div className="rounded-lg bg-[#161A23] p-2.5">
                    <div className="text-xs font-bold text-white tabular-nums">
                      {estChars.toLocaleString()} ({formatBytes(book.fileSizeBytes)})
                    </div>
                    <div className="text-[10px] text-slate-400 mt-0.5">Chars / Size</div>
                  </div>
                </div>

                {recentDays.length > 0 && (
                  <div className="pt-1 border-t border-slate-800/80 space-y-1">
                    <div className="text-[11px] font-medium text-slate-400">Recent Daily History</div>
                    {recentDays.map(([day, secs]) => (
                      <div key={day} className="flex items-center justify-between text-xs text-slate-300 tabular-nums">
                        <span>{day}</span>
                        <span>{formatDuration(secs)}</span>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* External Book Information Links (Moon+ style) */}
              <div className="space-y-1.5">
                <div className="text-[11px] font-medium text-slate-400">External Book Information</div>
                <div className="grid grid-cols-3 gap-2">
                  <a
                    href={`https://www.google.com/search?q=${searchQuery}`}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-800 bg-[#1A1E28] text-xs font-medium text-slate-200 hover:border-sky-500/60 transition"
                  >
                    Google
                    <ExternalLink className="h-3 w-3 text-slate-400" />
                  </a>
                  <a
                    href={`https://en.wikipedia.org/w/index.php?search=${searchQuery}`}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-800 bg-[#1A1E28] text-xs font-medium text-slate-200 hover:border-sky-500/60 transition"
                  >
                    Wikipedia
                    <ExternalLink className="h-3 w-3 text-slate-400" />
                  </a>
                  <a
                    href={`https://www.goodreads.com/search?q=${searchQuery}`}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl border border-slate-800 bg-[#1A1E28] text-xs font-medium text-slate-200 hover:border-sky-500/60 transition"
                  >
                    Goodreads
                    <ExternalLink className="h-3 w-3 text-slate-400" />
                  </a>
                </div>
              </div>
            </>
          )}

          <input
            ref={coverInputRef}
            type="file"
            accept="image/*"
            onChange={handleCoverUpload}
            className="hidden"
          />
        </div>

        {onOpenBook && !editingMetadata && (
          <div className="px-4 py-3 border-t border-slate-800 bg-[#0E1117] flex justify-end">
            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenBook(book);
              }}
              className="min-h-[44px] w-full sm:w-auto px-6 rounded-xl bg-sky-500 hover:bg-sky-400 text-xs font-semibold text-slate-950 transition"
            >
              Read Book
            </button>
          </div>
        )}
      </div>
    </div>
  );
};
