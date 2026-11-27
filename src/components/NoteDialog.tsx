import React, { useRef, useState } from 'react';
import { ImagePlus, Settings, Trash2, X } from 'lucide-react';
import { AnnotationItem, BookImageAsset, HighlightStyle } from '../types/bookflow';
import { HIGHLIGHT_SWATCHES } from '../utils/themes';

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

  const fileInputRef = useRef<HTMLInputElement>(null);
  const quote = initialAnnotation?.quote || initialQuote;
  const shortTerm = quote.length > 24 ? `${quote.slice(0, 24)}…` : quote;

  const handleUploadImage = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setAttachedImageId(undefined);
        setAttachedImageDataUrl(reader.result);
        setShowImagePicker(false);
      }
    };
    reader.readAsDataURL(file);
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-xs p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Note editor"
        data-testid="note-dialog"
        className="w-full max-w-md rounded-xl border border-[#343842] bg-[#0B0C0F] text-slate-100 shadow-2xl overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Moon+ Gray Header Bar with Settings Gear */}
        <div className="flex items-center justify-between bg-[#5A5D63] px-5 py-3 text-white">
          <h2 className="text-lg font-medium tracking-tight">Note</h2>
          <button
            type="button"
            aria-label="Toggle highlight style options"
            onClick={() => setShowStyleSettings((s) => !s)}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg hover:bg-black/15 transition"
          >
            <Settings className="h-5 w-5" />
          </button>
        </div>

        {/* Optional Style/Color Selector Row */}
        {showStyleSettings && (
          <div className="border-b border-[#252830] bg-[#14161C] px-5 py-3 space-y-3">
            <div className="flex items-center gap-2">
              {(['fill', 'underline', 'strike', 'wavy'] as HighlightStyle[]).map((s) => (
                <button
                  key={s}
                  type="button"
                  onClick={() => setStyle(s)}
                  className={`flex-1 min-h-[36px] rounded-lg text-xs font-medium capitalize transition ${
                    style === s ? 'bg-sky-500 text-slate-950' : 'bg-[#20232C] text-slate-300'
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
                  aria-label={`Select ${sw.label}`}
                  onClick={() => setColor(sw.hex)}
                  className={`h-6 flex-1 rounded-full ${
                    color.toLowerCase() === sw.hex.toLowerCase()
                      ? 'ring-2 ring-white ring-offset-2 ring-offset-[#14161C]'
                      : 'opacity-80'
                  }`}
                  style={{ backgroundColor: sw.hex }}
                />
              ))}
            </div>
          </div>
        )}

        {/* Body */}
        <div className="p-5 space-y-5">
          <div className="text-xs text-slate-400 truncate">
            Term: <span className="text-slate-200 font-medium">"{quote}"</span>
          </div>

          <textarea
            autoFocus
            rows={3}
            value={noteText}
            onChange={(e) => setNoteText(e.target.value)}
            placeholder="Write your note, character bio, or definition..."
            className="w-full resize-none bg-transparent border-b-2 border-[#3A78B8] pb-2 text-base text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-sky-400"
          />

          {attachedImageDataUrl && (
            <div className="relative inline-block rounded-lg border border-[#2C303A] overflow-hidden bg-[#15171E]">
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
                className="absolute top-1.5 right-1.5 flex h-7 w-7 items-center justify-center rounded-full bg-black/75 text-white hover:bg-red-600 transition"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          )}

          {/* Checkbox + Image Attachment Row */}
          <div className="flex items-center justify-between gap-3">
            <label className="flex items-center gap-3 cursor-pointer select-none min-h-[44px]">
              <input
                type="checkbox"
                checked={highlightAllTerm}
                onChange={(e) => setHighlightAllTerm(e.target.checked)}
                className="h-5 w-5 rounded border-slate-500 accent-[#3A78B8]"
              />
              <span className="text-sm text-slate-200">
                Highlight all "{shortTerm}" in this book
              </span>
            </label>

            <button
              type="button"
              aria-label="Attach image to note"
              onClick={() => setShowImagePicker((v) => !v)}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-lg text-slate-300 hover:bg-[#1E212B] hover:text-white transition shrink-0"
            >
              <ImagePlus className="h-6 w-6" />
            </button>
          </div>

          {showImagePicker && (
            <div className="rounded-lg border border-[#2C303A] bg-[#14171F] p-3 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-300">
                  Attach from EPUB Gallery or Device
                </span>
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  className="text-xs font-semibold text-sky-400 hover:text-sky-300 px-2 py-1"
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
              {bookImages.length > 0 ? (
                <div className="grid grid-cols-4 gap-2 max-h-32 overflow-y-auto">
                  {bookImages.map((img) => (
                    <button
                      key={img.id}
                      type="button"
                      onClick={() => {
                        setAttachedImageId(img.id);
                        setAttachedImageDataUrl(img.dataUrl);
                        setShowImagePicker(false);
                      }}
                      className="aspect-square rounded border border-[#2F3442] overflow-hidden hover:border-sky-400 transition"
                    >
                      <img
                        src={img.dataUrl}
                        alt={img.fileName}
                        referrerPolicy="no-referrer"
                        className="h-full w-full object-cover"
                      />
                    </button>
                  ))}
                </div>
              ) : (
                <p className="text-xs text-slate-500">No embedded images in this book yet.</p>
              )}
            </div>
          )}

          {/* Action Buttons: Delete / Cancel / OK */}
          <div className="grid grid-cols-3 gap-2.5 pt-1">
            {initialAnnotation && onDelete ? (
              <button
                type="button"
                onClick={() => onDelete(initialAnnotation.id)}
                className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-lg bg-[#2C2F36] text-sm font-medium text-slate-200 hover:bg-red-600/80 hover:text-white transition"
              >
                <Trash2 className="h-4 w-4" />
                Delete
              </button>
            ) : (
              <button
                type="button"
                disabled
                className="min-h-[44px] rounded-lg bg-[#23252A] text-sm font-medium text-slate-500 cursor-not-allowed"
              >
                Delete
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] rounded-lg bg-[#2C2F36] text-sm font-medium text-slate-200 hover:bg-[#3A3E48] transition"
            >
              Cancel
            </button>
            <button
              type="button"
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
              className="min-h-[44px] rounded-lg bg-[#2C2F36] text-sm font-semibold text-white hover:bg-[#3A78B8] transition"
            >
              OK
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
