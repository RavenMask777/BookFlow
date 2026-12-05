import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  ArrowUpDown,
  Bookmark,
  BookOpen,
  Check,
  Download,
  Highlighter,
  Image as ImageIcon,
  Trash2,
} from 'lucide-react';
import {
  AnnotationItem,
  BookImageAsset,
  BookmarkItem,
  ChapterData,
} from '../types/bookflow';
import { useBookImageUrls } from '../hooks/useBookImageUrls';
import { exportBlobFile, resolveImageAssetBlob } from '../utils/fileExport';

interface TocAndNotesDrawerProps {
  bookTitle: string;
  chapters: ChapterData[];
  currentChapterIndex: number;
  bookmarks: BookmarkItem[];
  annotations: AnnotationItem[];
  images: BookImageAsset[];
  onSelectChapter: (chapterIndex: number) => void;
  onJumpToBookmark: (bookmark: BookmarkItem) => void;
  onDeleteBookmark: (id: string) => void;
  onJumpToAnnotation: (annotation: AnnotationItem) => void;
  onEditAnnotation: (annotation: AnnotationItem) => void;
  onDeleteAnnotation: (id: string) => void;
  onOpenFullGallery: () => void;
  onClose: () => void;
}

export const TocAndNotesDrawer: React.FC<TocAndNotesDrawerProps> = ({
  bookTitle,
  chapters,
  currentChapterIndex,
  bookmarks,
  annotations,
  images,
  onSelectChapter,
  onJumpToBookmark,
  onDeleteBookmark,
  onJumpToAnnotation,
  onEditAnnotation,
  onDeleteAnnotation,
  onOpenFullGallery,
  onClose,
}) => {
  const [tab, setTab] = useState<'toc' | 'bookmarks' | 'notes' | 'images'>('toc');
  const [reverseOrder, setReverseOrder] = useState(false);
  const [imagesPage, setImagesPage] = useState(0);
  const [exportNotice, setExportNotice] = useState<string | null>(null);

  const displayedChapters = useMemo(
    () => (reverseOrder ? [...chapters].reverse() : chapters),
    [chapters, reverseOrder]
  );

  const currentChapter = chapters[currentChapterIndex];

  const imagesPerPage = 12;
  const totalImagePages = Math.max(1, Math.ceil(images.length / imagesPerPage));
  const clampedImagePage = Math.min(imagesPage, totalImagePages - 1);
  const visibleImages = useMemo(
    () =>
      tab === 'images'
        ? images.slice(clampedImagePage * imagesPerPage, (clampedImagePage + 1) * imagesPerPage)
        : [],
    [tab, images, clampedImagePage]
  );
  const imageBookId = images[0]?.bookId || '';
  const imageUrlMap = useBookImageUrls(imageBookId, visibleImages);

  const handleExportImage = async (img: BookImageAsset) => {
    const blob = await resolveImageAssetBlob(img, imageUrlMap[img.id]);
    if (!blob || blob.size === 0) {
      setExportNotice('Unable to read image data.');
      window.setTimeout(() => setExportNotice(null), 2600);
      return;
    }
    const res = await exportBlobFile({
      fileName: img.fileName || `bookflow-${img.id}`,
      blob,
      title: img.fileName || bookTitle,
    });
    setExportNotice(res.message);
    window.setTimeout(() => setExportNotice(null), 2800);
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex justify-start bg-black/60"
      onClick={onClose}
    >
      <aside
        role="dialog"
        aria-modal="true"
        aria-label="Contents and notes"
        data-testid="toc-drawer"
        className="w-full max-w-sm h-full bf-ui-surface border-r flex flex-col"
        style={{
          paddingTop: 'var(--bf-safe-top)',
          paddingBottom: 'var(--bf-safe-bottom)',
          paddingLeft: 'var(--bf-safe-left)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header with Back Arrow, Book Title, and Reverse Sort */}
        <div className="flex items-center justify-between gap-2 px-3 py-2.5 border-b bf-ui-border bf-ui-card rounded-none">
          <div className="flex items-center gap-2 min-w-0">
            <button
              type="button"
              aria-label="Close contents drawer"
              onClick={onClose}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text transition"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <h2 className="text-sm font-semibold bf-ui-text truncate">{bookTitle}</h2>
              <p className="text-[11px] bf-ui-muted tabular-nums">
                {chapters.length} Chapters · {images.length} Images
              </p>
            </div>
          </div>

          <button
            type="button"
            aria-label={reverseOrder ? 'Sort chapters ascending' : 'Reverse chapter sort'}
            aria-pressed={reverseOrder}
            onClick={() => setReverseOrder((r) => !r)}
            className={`min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl transition ${
              reverseOrder ? 'bf-ui-option-active bf-ui-accent' : 'bf-ui-muted bf-ui-hover hover:bf-ui-text'
            }`}
            title="Reverse chapter order"
          >
            <ArrowUpDown className="h-4 w-4" />
          </button>
        </div>

        {/* 4-Tab Bar: Chapters | Bookmarks | Notes | Images */}
        <div className="grid grid-cols-4 border-b bf-ui-border bf-ui-card rounded-none px-1">
          <button
            type="button"
            onClick={() => setTab('toc')}
            className={`min-h-[42px] inline-flex items-center justify-center gap-1 text-xs font-semibold border-b-2 transition ${
              tab === 'toc' ? 'bf-ui-accent' : 'border-transparent bf-ui-muted hover:bf-ui-text'
            }`}
            style={tab === 'toc' ? { borderBottomColor: 'var(--ui-primary)' } : undefined}
          >
            <BookOpen className="h-3.5 w-3.5" />
            <span>Chapters</span>
          </button>
          <button
            type="button"
            onClick={() => setTab('bookmarks')}
            className={`min-h-[42px] inline-flex items-center justify-center gap-1 text-xs font-semibold border-b-2 transition ${
              tab === 'bookmarks' ? 'bf-ui-accent' : 'border-transparent bf-ui-muted hover:bf-ui-text'
            }`}
            style={tab === 'bookmarks' ? { borderBottomColor: 'var(--ui-primary)' } : undefined}
          >
            <Bookmark className="h-3.5 w-3.5" />
            <span>Marks ({bookmarks.length})</span>
          </button>
          <button
            type="button"
            onClick={() => setTab('notes')}
            className={`min-h-[42px] inline-flex items-center justify-center gap-1 text-xs font-semibold border-b-2 transition ${
              tab === 'notes' ? 'bf-ui-accent' : 'border-transparent bf-ui-muted hover:bf-ui-text'
            }`}
            style={tab === 'notes' ? { borderBottomColor: 'var(--ui-primary)' } : undefined}
          >
            <Highlighter className="h-3.5 w-3.5" />
            <span>Notes ({annotations.length})</span>
          </button>
          <button
            type="button"
            aria-label="Book images tab"
            onClick={() => setTab('images')}
            className={`min-h-[42px] inline-flex items-center justify-center gap-1 text-xs font-semibold border-b-2 transition ${
              tab === 'images' ? 'bf-ui-accent' : 'border-transparent bf-ui-muted hover:bf-ui-text'
            }`}
            style={tab === 'images' ? { borderBottomColor: 'var(--ui-primary)' } : undefined}
          >
            <ImageIcon className="h-3.5 w-3.5" />
            <span>({images.length})</span>
          </button>
        </div>

        {/* List Body */}
        <div className="flex-1 overflow-y-auto divide-y bf-ui-border">
          {tab === 'toc' &&
            displayedChapters.map((ch) => {
              const active = ch.index === currentChapterIndex;
              return (
                <button
                  key={ch.id}
                  type="button"
                  onClick={() => {
                    onSelectChapter(ch.index);
                    onClose();
                  }}
                  className={`w-full min-h-[50px] px-4 py-3 text-left flex items-center justify-between gap-3 transition ${
                    active ? 'bf-ui-option-active bf-ui-accent' : 'bf-ui-text bf-ui-hover'
                  }`}
                >
                  <span className="text-sm font-medium truncate flex items-center gap-2">
                    <span className="truncate">{ch.title}</span>
                    {active && <Check className="h-3.5 w-3.5 bf-ui-accent shrink-0" />}
                  </span>
                  <span className="text-[11px] font-mono tabular-nums bf-ui-muted shrink-0">
                    {ch.index + 1}/{chapters.length}
                  </span>
                </button>
              );
            })}

          {tab === 'bookmarks' &&
            (bookmarks.length === 0 ? (
              <div className="p-8 text-center text-xs bf-ui-muted">
                No bookmarks yet. Tap the bookmark icon in the reader bar to save your spot.
              </div>
            ) : (
              bookmarks.map((bm) => (
                <div
                  key={bm.id}
                  className="px-4 py-3 flex items-start justify-between gap-2 bf-ui-hover"
                >
                  <button
                    type="button"
                    onClick={() => {
                      onJumpToBookmark(bm);
                      onClose();
                    }}
                    className="flex-1 text-left min-w-0"
                  >
                    <div className="text-xs font-semibold bf-ui-accent truncate">
                      {bm.chapterTitle}
                    </div>
                    <div className="text-xs bf-ui-muted line-clamp-2 mt-1">
                      {bm.snippet}
                    </div>
                  </button>
                  <button
                    type="button"
                    aria-label="Delete bookmark"
                    onClick={() => onDeleteBookmark(bm.id)}
                    className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-lg bf-ui-muted hover:text-rose-400"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))
            ))}

          {tab === 'notes' &&
            (annotations.length === 0 ? (
              <div className="p-8 text-center text-xs bf-ui-muted">
                No highlights or notes yet. Select any word or passage while reading to annotate.
              </div>
            ) : (
              annotations.map((anno) => (
                <div
                  key={anno.id}
                  className="px-4 py-3 space-y-2 bf-ui-hover"
                >
                  <div className="flex items-start justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => {
                        onJumpToAnnotation(anno);
                        onClose();
                      }}
                      className="flex-1 text-left min-w-0"
                    >
                      <div className="flex items-center gap-2">
                        <span
                          className="h-2.5 w-2.5 rounded-full shrink-0"
                          style={{ backgroundColor: anno.color }}
                        />
                        <span className="text-xs font-semibold bf-ui-text truncate">
                          "{anno.quote}"
                        </span>
                        <span className="shrink-0 rounded border bf-ui-border px-1.5 py-0.5 text-[10px] font-medium capitalize bf-ui-muted">
                          {anno.style}
                        </span>
                        {anno.highlightAllTerm && (
                          <span className="shrink-0 rounded border bf-ui-border px-1.5 py-0.5 text-[10px] font-medium bf-ui-accent">
                            All
                          </span>
                        )}
                      </div>
                      {anno.noteText && (
                        <p className="text-xs bf-ui-muted mt-1 leading-relaxed">
                          {anno.noteText}
                        </p>
                      )}
                    </button>
                    <div className="flex items-center gap-1 shrink-0">
                      <button
                        type="button"
                        onClick={() => onEditAnnotation(anno)}
                        className="px-2 py-1 text-[11px] font-medium bf-ui-accent hover:underline"
                      >
                        Edit
                      </button>
                      <button
                        type="button"
                        aria-label={`Delete note for ${anno.quote}`}
                        onClick={() => onDeleteAnnotation(anno.id)}
                        className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded bf-ui-muted hover:text-rose-400"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    </div>
                  </div>
                  {anno.attachedImageDataUrl && (
                    <img
                      src={anno.attachedImageDataUrl}
                      alt={anno.noteText || anno.quote}
                      referrerPolicy="no-referrer"
                      className="h-20 w-auto rounded border bf-ui-border object-cover"
                    />
                  )}
                </div>
              ))
            ))}

          {tab === 'images' && (
            <div className="p-3 space-y-3">
              {images.length === 0 ? (
                <div className="p-8 text-center text-xs bf-ui-muted">
                  No images embedded in this EPUB.
                </div>
              ) : (
                <>
                  <div className="grid grid-cols-2 gap-2.5">
                    {visibleImages.map((img) => {
                      const thumbUrl = imageUrlMap[img.id] || img.dataUrl;
                      return (
                        <div
                          key={img.id}
                          className="rounded-xl border bf-ui-card overflow-hidden flex flex-col"
                        >
                          <button
                            type="button"
                            onClick={() => {
                              onClose();
                              onOpenFullGallery();
                            }}
                            className="aspect-square w-full overflow-hidden bg-black/30"
                          >
                            {thumbUrl ? (
                              <img
                                src={thumbUrl}
                                alt={img.fileName}
                                loading="lazy"
                                referrerPolicy="no-referrer"
                                className="h-full w-full object-cover hover:scale-105 transition-transform"
                              />
                            ) : (
                              <div className="h-full w-full flex items-center justify-center text-[10px] bf-ui-muted">
                                Loading...
                              </div>
                            )}
                          </button>
                          <div className="px-2 py-1.5 flex items-center justify-between gap-1">
                            <span className="text-[10px] bf-ui-muted truncate">
                              {img.fileName}
                            </span>
                            <button
                              type="button"
                              aria-label={`Export ${img.fileName}`}
                              onClick={() => void handleExportImage(img)}
                              className="h-7 w-7 flex items-center justify-center rounded bf-ui-muted bf-ui-hover hover:bf-ui-accent shrink-0"
                            >
                              <Download className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                  {totalImagePages > 1 && (
                    <div className="flex items-center justify-between gap-2 text-xs">
                      <button
                        type="button"
                        disabled={clampedImagePage <= 0}
                        onClick={() => setImagesPage((p) => Math.max(0, p - 1))}
                        className="px-2.5 py-1 rounded-lg border bf-ui-option disabled:opacity-40"
                      >
                        Prev
                      </button>
                      <span className="text-[11px] bf-ui-muted tabular-nums">
                        {clampedImagePage + 1} / {totalImagePages}
                      </span>
                      <button
                        type="button"
                        disabled={clampedImagePage + 1 >= totalImagePages}
                        onClick={() => setImagesPage((p) => Math.min(totalImagePages - 1, p + 1))}
                        className="px-2.5 py-1 rounded-lg border bf-ui-option disabled:opacity-40"
                      >
                        Next
                      </button>
                    </div>
                  )}
                  <button
                    type="button"
                    onClick={() => {
                      onClose();
                      onOpenFullGallery();
                    }}
                    className="w-full min-h-[40px] rounded-xl border bf-ui-option text-xs font-semibold bf-ui-accent transition"
                  >
                    Open Fullscreen Image Gallery
                  </button>
                </>
              )}
            </div>
          )}
        </div>

        {/* Drawer Footer: Export Notice or Current chapter summary */}
        {exportNotice && (
          <div
            role="status"
            data-testid="toc-export-status"
            className="px-4 py-2 border-t bf-ui-border bf-ui-input text-xs font-medium bf-ui-accent truncate"
          >
            {exportNotice}
          </div>
        )}
        <div className="px-4 py-2.5 border-t bf-ui-border bf-ui-card rounded-none flex items-center justify-between gap-2">
          <div className="text-xs bf-ui-muted truncate tabular-nums">
            {currentChapter?.title || 'Chapter'} ({currentChapterIndex + 1}/{chapters.length})
          </div>
        </div>
      </aside>
    </div>
  );
};
