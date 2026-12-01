import React, { useEffect, useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, Download, Images, X, ZoomIn } from 'lucide-react';
import { BookImageAsset } from '../types/bookflow';
import { useBookImageUrls } from '../hooks/useBookImageUrls';
import { getBookImagesByIds } from '../utils/storageDb';

interface ImageGalleryModalProps {
  bookTitle: string;
  images: BookImageAsset[];
  onClose: () => void;
}

const PAGE_SIZE = 16;

export const ImageGalleryModal: React.FC<ImageGalleryModalProps> = ({
  bookTitle,
  images,
  onClose,
}) => {
  const [selected, setSelected] = useState<BookImageAsset | null>(null);
  const [page, setPage] = useState(0);

  const bookId = images[0]?.bookId || '';
  const totalPages = Math.max(1, Math.ceil(images.length / PAGE_SIZE));
  const clampedPage = Math.min(page, totalPages - 1);

  const visibleImages = useMemo(
    () => images.slice(clampedPage * PAGE_SIZE, (clampedPage + 1) * PAGE_SIZE),
    [images, clampedPage]
  );

  const activeAssets = useMemo(
    () =>
      selected && !visibleImages.some((v) => v.id === selected.id)
        ? [...visibleImages, selected]
        : visibleImages,
    [visibleImages, selected]
  );

  const urlMap = useBookImageUrls(bookId, activeAssets);

  const downloadImage = async (img: BookImageAsset) => {
    let href = urlMap[img.id] || img.dataUrl;
    let revokeLater: string | null = null;
    if (!href && img.bookId) {
      const fetched = await getBookImagesByIds(img.bookId, [img.id]);
      const match = fetched[0];
      if (match?.blob && typeof URL !== 'undefined') {
        href = URL.createObjectURL(match.blob);
        revokeLater = href;
      } else if (match?.dataUrl) {
        href = match.dataUrl;
      }
    }
    if (!href) return;

    const a = document.createElement('a');
    a.href = href;
    a.download = img.fileName || `bookflow_plate_${img.chapterIndex + 1}.jpg`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    if (revokeLater) {
      window.setTimeout(() => URL.revokeObjectURL(revokeLater!), 2000);
    }
  };

  const exportAllImages = () => {
    images.forEach((img, idx) => {
      setTimeout(() => void downloadImage(img), idx * 180);
    });
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        if (selected) setSelected(null);
        else onClose();
      }
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [selected, onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="EPUB image gallery"
        data-testid="image-gallery-modal"
        className="w-full max-w-4xl max-h-[88vh] rounded-2xl border bf-ui-surface flex flex-col overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-center justify-between gap-3 px-5 py-4 border-b bf-ui-border">
          <div className="flex items-center gap-2.5 min-w-0">
            <Images className="h-5 w-5 bf-ui-accent shrink-0" />
            <div className="min-w-0">
              <h2 className="text-base font-semibold truncate">EPUB Illustration Gallery</h2>
              <p className="text-xs bf-ui-muted truncate tabular-nums">
                {bookTitle} · {images.length} extracted visual assets
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {images.length > 0 && (
              <button
                type="button"
                onClick={exportAllImages}
                className="min-h-[40px] inline-flex items-center gap-1.5 bf-ui-primary-btn px-3.5 text-xs font-semibold transition whitespace-nowrap"
              >
                <Download className="h-3.5 w-3.5" />
                Export All
              </button>
            )}
            <button
              type="button"
              aria-label="Close image gallery"
              onClick={onClose}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text transition"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Grid */}
        <div className="flex-1 overflow-y-auto p-5 space-y-4">
          {images.length === 0 ? (
            <div className="py-16 text-center text-sm bf-ui-muted">
              No embedded images were found inside this EPUB archive.
            </div>
          ) : (
            <>
              <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-4">
                {visibleImages.map((img) => {
                  const srcUrl = urlMap[img.id] || img.dataUrl;
                  return (
                    <div
                      key={img.id}
                      className="group rounded-xl border bf-ui-card overflow-hidden flex flex-col"
                    >
                      <button
                        type="button"
                        onClick={() => setSelected(img)}
                        className="relative aspect-[3/4] w-full overflow-hidden bg-black/30"
                      >
                        {srcUrl ? (
                          <img
                            src={srcUrl}
                            alt={img.fileName}
                            loading="lazy"
                            referrerPolicy="no-referrer"
                            className="h-full w-full object-cover group-hover:scale-105 transition-transform duration-200"
                          />
                        ) : (
                          <div className="h-full w-full flex items-center justify-center text-[11px] bf-ui-muted">
                            Loading...
                          </div>
                        )}
                        <span className="absolute bottom-2 right-2 rounded-lg bg-black/70 p-1.5 text-white opacity-0 group-hover:opacity-100 transition">
                          <ZoomIn className="h-4 w-4" />
                        </span>
                      </button>
                      <div className="p-2.5 flex items-center justify-between gap-2">
                        <div className="min-w-0">
                          <div className="text-xs font-medium bf-ui-text truncate">
                            {img.fileName}
                          </div>
                          <div className="text-[11px] bf-ui-muted truncate">
                            {img.chapterTitle}
                          </div>
                        </div>
                        <button
                          type="button"
                          aria-label={`Export ${img.fileName}`}
                          onClick={() => void downloadImage(img)}
                          className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-accent transition shrink-0"
                        >
                          <Download className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  );
                })}
              </div>

              {totalPages > 1 && (
                <div className="flex items-center justify-center gap-3 pt-2">
                  <button
                    type="button"
                    disabled={clampedPage <= 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="min-h-[36px] inline-flex items-center gap-1 rounded-xl border bf-ui-option px-3 text-xs font-medium disabled:opacity-40"
                  >
                    <ChevronLeft className="h-4 w-4" />
                    Prev
                  </button>
                  <span className="text-xs bf-ui-muted tabular-nums">
                    Page {clampedPage + 1} / {totalPages}
                  </span>
                  <button
                    type="button"
                    disabled={clampedPage + 1 >= totalPages}
                    onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                    className="min-h-[36px] inline-flex items-center gap-1 rounded-xl border bf-ui-option px-3 text-xs font-medium disabled:opacity-40"
                  >
                    Next
                    <ChevronRight className="h-4 w-4" />
                  </button>
                </div>
              )}
            </>
          )}
        </div>

        {/* Lightbox */}
        {selected && (
          <div
            className="fixed inset-0 z-60 flex flex-col items-center justify-center bg-black/92 p-4"
            onClick={() => setSelected(null)}
          >
            <div
              className="w-full max-w-3xl flex items-center justify-between pb-3 text-slate-200"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="text-sm font-medium truncate">
                {selected.fileName} · {selected.chapterTitle}
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => void downloadImage(selected)}
                  className="min-h-[40px] inline-flex items-center gap-1.5 bf-ui-primary-btn px-3.5 text-xs font-semibold"
                >
                  <Download className="h-4 w-4" />
                  Download
                </button>
                <button
                  type="button"
                  aria-label="Close lightbox"
                  onClick={() => setSelected(null)}
                  className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bg-slate-800 text-white"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
            </div>
            {(urlMap[selected.id] || selected.dataUrl) && (
              <img
                src={urlMap[selected.id] || selected.dataUrl}
                alt={selected.fileName}
                referrerPolicy="no-referrer"
                className="max-h-[80vh] max-w-full object-contain rounded-lg shadow-2xl"
                onClick={(e) => e.stopPropagation()}
              />
            )}
          </div>
        )}
      </div>
    </div>
  );
};
