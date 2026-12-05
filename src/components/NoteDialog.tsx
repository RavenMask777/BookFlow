import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ImagePlus, Settings, Trash2, X } from 'lucide-react';
import { AnnotationItem, BookImageAsset, HighlightStyle } from '../types/bookflow';
import { HIGHLIGHT_SWATCHES } from '../utils/themes';
import { isSafeImageUrl } from '../utils/readerFeatures';
import { useBookImageUrls } from '../hooks/useBookImageUrls';
import { getBookImagesByIds } from '../utils/storageDb';
import { downscaleImageBlobToDataUrl } from '../utils/imageAssetUrl';
import { UiToggleSwitch } from './UiToggleSwitch';

interface NoteDialogProps {
  initialQuote: string;
  initialAnnotation?: AnnotationItem | null;
  defaultStyle: HighlightStyle;
  defaultColor: string;
  bookImages: BookImageAsset[];
  onSave: (payload: {
    id?: string;
    quote: string;
    noteText: string;
    style: HighlightStyle;
    color: string;
    highlightAllTerm: boolean;
    attachedImageId?: string;
    attachedImageDataUrl?: string;
  }) => void;
  onDelete?: (id: string) => void;
  onClose: () => void;
}

export const NoteDialog: React.FC<NoteDialogProps> = ({
  initialQuote,
  initialAnnotation,
  defaultStyle,
  defaultColor,
  bookImages,
  onSave,
  onDelete,
  onClose,
}) => {
  const [noteText, setNoteText] = useState(initialAnnotation?.noteText ?? '');
  const [highlightAllTerm, setHighlightAllTerm] = useState(
    initialAnnotation?.highlightAllTerm ?? false
  );
  const [style, setStyle] = useState<HighlightStyle>(initialAnnotation?.style ?? defaultStyle);
  const [color, setColor] = useState(initialAnnotation?.color ?? defaultColor);
  const [attachedImageId, setAttachedImageId] = useState<string | undefined>(
    initialAnnotation?.attachedImageId
  );
  const [attachedImageDataUrl, setAttachedImageDataUrl] = useState<string | undefined>(
    initialAnnotation?.attachedImageDataUrl
  );
  const [showStyleSettings, setShowStyleSettings] = useState(false);
  const [showImagePicker, setShowImagePicker] = useState(false);
  const [pickerPage, setPickerPage] = useState(0);
  const [imageError, setImageError] = useState<string | null>(null);

  const pickerPerPage = 16;
  const totalPickerPages = Math.max(1, Math.ceil(bookImages.length / pickerPerPage));
  const clampedPickerPage = Math.min(pickerPage, totalPickerPages - 1);
  const visiblePickerImages = useMemo(
    () =>
      showImagePicker
        ? bookImages.slice(
            clampedPickerPage * pickerPerPage,
            (clampedPickerPage + 1) * pickerPerPage
          )
        : [],
    [showImagePicker, bookImages, clampedPickerPage]
  );
  const pickerUrlMap = useBookImageUrls(bookImages[0]?.bookId || '', visiblePickerImages);

  const fileInputRef = useRef<HTMLInputElement>(null);
  const quote = initialAnnotation?.quote || initialQuote;
  const shortTerm = quote.length > 24 ? `${quote.slice(0, 24)}…` : quote;

  const handleUploadImage = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    setImageError(null);
    if (!file) return;
    if (!file.type.startsWith('image/') || file.size > 8 * 1024 * 1024) {
      setImageError('Please select an image file under 8 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string' && isSafeImageUrl(reader.result)) {
        setAttachedImageId(undefined);
        setAttachedImageDataUrl(reader.result);
        setShowImagePicker(false);
      } else {
        setImageError('Unsupported or invalid image data.');
      }
    };
    reader.readAsDataURL(file);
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
      className="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Note editor"
        data-testid="note-dialog"
        className="w-full max-w-md rounded-xl border bf-ui-surface overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header Bar with Settings Gear */}
        <div
          className="flex items-center justify-between px-5 py-3"
          style={{ backgroundColor: 'var(--ui-primary)', color: 'var(--ui-on-primary)' }}
        >
          <h2 className="text-lg font-medium tracking-tight">Note</h2>
          <button
            type="button"
            data-testid="note-style-toggle-btn"
            aria-label="Toggle highlight style options"
            aria-expanded={showStyleSettings}
            onClick={() => setShowStyleSettings((s) => !s)}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg hover:bg-black/15"
          >
            <Settings className="h-5 w-5" />
          </button>
        </div>

        {/* Optional Style/Color Selector Row */}
        {showStyleSettings && (
          <div
            data-testid="note-style-panel"
            className="border-b bf-ui-border bf-ui-card rounded-none px-5 py-3 space-y-3"
          >
            <div className="flex items-center gap-2">
              {(['fill', 'underline', 'strike', 'wavy'] as HighlightStyle[]).map((s) => (
                <button
                  key={s}
                  type="button"
                  data-testid={`note-style-${s}`}
                  aria-pressed={style === s}
                  onClick={() => setStyle(s)}
                  className={`flex-1 min-h-[36px] rounded-lg border text-xs font-medium capitalize ${
                    style === s ? 'bf-ui-primary-btn border-transparent' : 'bf-ui-option'
                  }`}
                >
                  {s}
                </button>
              ))}
            </div>
            <div className="flex items-center justify-between gap-2">
              {HIGHLIGHT_SWATCHES.map((sw) => (
                <button
                  key={sw.id}
                  type="button"
                  data-testid={`note-swatch-${sw.id}`}
                  aria-label={`Select ${sw.label}`}
                  aria-pressed={color.toLowerCase() === sw.hex.toLowerCase()}
                  onClick={() => setColor(sw.hex)}
                  className={`h-6 flex-1 rounded-full ${
                    color.toLowerCase() === sw.hex.toLowerCase()
                      ? 'ring-2 scale-105'
                      : 'opacity-80'
                  }`}
                  style={{
                    backgroundColor: sw.hex,
                    boxShadow:
                      color.toLowerCase() === sw.hex.toLowerCase()
                        ? '0 0 0 2px var(--ui-primary)'
                        : undefined,
                  }}
                />
              ))}
            </div>
          </div>
        )}

        {/* Body */}
        <div className="p-5 space-y-5">
          <div className="flex items-center justify-between gap-2">
            <div className="text-xs bf-ui-muted truncate min-w-0">
              Term: <span className="bf-ui-text font-medium">"{quote}"</span>
            </div>
            <button
              type="button"
              data-testid="note-style-summary-btn"
              onClick={() => setShowStyleSettings((s) => !s)}
              className="shrink-0 inline-flex items-center gap-1.5 rounded-md border bf-ui-option px-2 py-1 text-[11px] font-medium capitalize"
              title="Change highlight style and color"
            >
              <span
                className="h-2.5 w-2.5 rounded-full border border-black/25 shrink-0"
                style={{ backgroundColor: color }}
              />
              <span>{style}</span>
            </button>
          </div>

          <textarea
            autoFocus
            rows={3}
            value={noteText}
            onChange={(e) => setNoteText(e.target.value)}
            placeholder="Write your note, character bio, or definition..."
            className="w-full resize-none bg-transparent border-b-2 bf-ui-border pb-2 text-base bf-ui-text placeholder:bf-ui-muted focus:outline-none"
            style={{ borderBottomColor: 'var(--ui-primary)' }}
          />

          {attachedImageDataUrl && (
            <div className="relative inline-block rounded-lg border bf-ui-border overflow-hidden bf-ui-card">
              <img
                src={attachedImageDataUrl}
                alt="Attached note illustration"
                referrerPolicy="no-referrer"
                className="max-h-36 w-auto object-contain"
              />
              <button
                type="button"
                aria-label="Remove attached image"
                onClick={() => {
                  setAttachedImageId(undefined);
                  setAttachedImageDataUrl(undefined);
                }}
                className="absolute top-1.5 right-1.5 flex h-7 w-7 items-center justify-center rounded-full bg-black/75 text-white hover:bg-red-600"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          )}

          {/* Switch + Image Attachment Row */}
          <div className="flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-h-[44px]">
              <UiToggleSwitch
                checked={highlightAllTerm}
                onChange={setHighlightAllTerm}
                ariaLabel={`Highlight all ${shortTerm} in this book`}
              />
              <span className="text-sm bf-ui-text">
                Highlight all "{shortTerm}" in this book
              </span>
            </div>

            <button
              type="button"
              aria-label="Attach image to note"
              onClick={() => setShowImagePicker((v) => !v)}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-text transition shrink-0"
            >
              <ImagePlus className="h-6 w-6" />
            </button>
          </div>

          {showImagePicker && (
            <div className="rounded-lg border bf-ui-card p-3 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium bf-ui-text">
                  Attach from EPUB Gallery or Device
                </span>
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  className="text-xs font-semibold bf-ui-accent hover:underline px-2 py-1"
                >
                  Upload Image
                </button>
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  onChange={handleUploadImage}
                  className="hidden"
                />
              </div>
              {imageError && (
                <p className="text-[11px] text-rose-400">{imageError}</p>
              )}
              {bookImages.length > 0 ? (
                <>
                  <div className="grid grid-cols-4 gap-2 max-h-32 overflow-y-auto">
                    {visiblePickerImages.map((img) => {
                      const srcUrl = pickerUrlMap[img.id] || img.dataUrl;
                      return (
                        <button
                          key={img.id}
                          type="button"
                          onClick={async () => {
                            let finalUrl = img.dataUrl;
                            if (!finalUrl && img.bookId) {
                              const fetched = await getBookImagesByIds(img.bookId, [img.id]);
                              const match = fetched[0];
                              if (match?.blob) {
                                finalUrl = await downscaleImageBlobToDataUrl(match.blob, 640, 640, 0.84);
                              } else if (match?.dataUrl) {
                                finalUrl = match.dataUrl;
                              }
                            }
                            setAttachedImageId(img.id);
                            if (finalUrl) setAttachedImageDataUrl(finalUrl);
                            setShowImagePicker(false);
                          }}
                          className="aspect-square rounded border bf-ui-border overflow-hidden transition hover:opacity-90"
                        >
                          {srcUrl ? (
                            <img
                              src={srcUrl}
                              alt={img.fileName}
                              loading="lazy"
                              referrerPolicy="no-referrer"
                              className="h-full w-full object-cover"
                            />
                          ) : (
                            <div className="h-full w-full flex items-center justify-center text-[9px] bf-ui-muted">
                              ...
                            </div>
                          )}
                        </button>
                      );
                    })}
                  </div>
                  {totalPickerPages > 1 && (
                    <div className="flex items-center justify-between text-[11px] pt-1">
                      <button
                        type="button"
                        disabled={clampedPickerPage <= 0}
                        onClick={() => setPickerPage((p) => Math.max(0, p - 1))}
                        className="px-2 py-0.5 rounded border bf-ui-option disabled:opacity-40"
                      >
                        Prev
                      </button>
                      <span className="bf-ui-muted tabular-nums">
                        {clampedPickerPage + 1} / {totalPickerPages}
                      </span>
                      <button
                        type="button"
                        disabled={clampedPickerPage + 1 >= totalPickerPages}
                        onClick={() => setPickerPage((p) => Math.min(totalPickerPages - 1, p + 1))}
                        className="px-2 py-0.5 rounded border bf-ui-option disabled:opacity-40"
                      >
                        Next
                      </button>
                    </div>
                  )}
                </>
              ) : (
                <p className="text-xs bf-ui-muted">No embedded images in this book yet.</p>
              )}
            </div>
          )}

          {/* Action Buttons: Delete / Cancel / OK */}
          <div className="grid grid-cols-3 gap-2.5 pt-1">
            {initialAnnotation && onDelete ? (
              <button
                type="button"
                data-testid="note-delete-btn"
                onClick={() => onDelete(initialAnnotation.id)}
                className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg border bf-ui-option text-sm font-medium hover:bg-red-600/80 hover:text-white"
              >
                <Trash2 className="h-4 w-4" />
                Delete
              </button>
            ) : (
              <button
                type="button"
                disabled
                className="min-h-[44px] rounded-lg border bf-ui-option text-sm font-medium opacity-45 cursor-not-allowed"
              >
                Delete
              </button>
            )}
            <button
              type="button"
              data-testid="note-cancel-btn"
              onClick={onClose}
              className="min-h-[44px] rounded-lg border bf-ui-option text-sm font-medium"
            >
              Cancel
            </button>
            <button
              type="button"
              data-testid="note-ok-btn"
              onClick={() =>
                onSave({
                  id: initialAnnotation?.id,
                  quote,
                  noteText: noteText.trim(),
                  style,
                  color,
                  highlightAllTerm,
                  attachedImageId,
                  attachedImageDataUrl,
                })
              }
              className="min-h-[44px] bf-ui-primary-btn text-sm font-semibold"
            >
              OK
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
