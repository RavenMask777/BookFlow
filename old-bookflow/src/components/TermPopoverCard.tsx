import React from 'react';
import { Edit3, Replace, Trash2, X } from 'lucide-react';
import { AnnotationItem, HighlightStyle } from '../types/bookflow';
import { HIGHLIGHT_SWATCHES } from '../utils/themes';

interface TermPopoverCardProps {
  annotation: AnnotationItem;
  anchorRect: { top: number; bottom: number; left: number; width: number };
  onUpdateHighlight: (id: string, style: HighlightStyle, color: string) => void;
  onEdit: (annotation: AnnotationItem) => void;
  onDelete: (id: string) => void;
  onReplaceTerm: (term: string) => void;
  onClose: () => void;
}

const STYLE_BUTTONS: Array<{ id: HighlightStyle; label: string; glyph: React.ReactNode }> = [
  {
    id: 'fill',
    label: 'Solid highlight',
    glyph: <span className="font-serif text-[11px] font-bold">A</span>,
  },
  {
    id: 'underline',
    label: 'Underline',
    glyph: <span className="font-serif text-xs font-semibold underline decoration-2">U</span>,
  },
  {
    id: 'strike',
    label: 'Strikethrough',
    glyph: <span className="font-serif text-xs font-semibold line-through decoration-2">S</span>,
  },
  {
    id: 'wavy',
    label: 'Squiggly underline',
    glyph: <span className="font-serif text-xs font-semibold underline decoration-wavy">W</span>,
  },
];

export const TermPopoverCard: React.FC<TermPopoverCardProps> = ({
  annotation,
  anchorRect,
  onUpdateHighlight,
  onEdit,
  onDelete,
  onReplaceTerm,
  onClose,
}) => {
  const viewportW = typeof window !== 'undefined' ? window.innerWidth : 390;
  const viewportH = typeof window !== 'undefined' ? window.innerHeight : 844;
  const cardWidth = Math.min(340, viewportW - 32);
  const centerX = anchorRect.left + anchorRect.width / 2;
  const left = Math.max(16, Math.min(viewportW - cardWidth - 16, centerX - cardWidth / 2));

  const hasImage = Boolean(annotation.attachedImageDataUrl);
  const estHeight = hasImage ? 375 : 190;
  const showBelow = anchorRect.bottom + estHeight + 16 < viewportH;
  const top = showBelow
    ? anchorRect.bottom + 10
    : Math.max(16, anchorRect.top - estHeight - 10);

  return (
    <div
      className="fixed inset-0 z-40"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-label={`Note for ${annotation.quote}`}
        data-testid="term-popover-card"
        className="fixed z-50 rounded-xl border-4 border-[#F6E27F] bg-[#FAF0A6] text-[#1D1B16] shadow-2xl overflow-hidden"
        style={{ left, top, width: cardWidth }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-2 px-3.5 pt-2.5 pb-2">
          <div className="min-w-0">
            <p className="text-base font-serif font-semibold leading-snug text-[#1D1B16] break-words">
              {annotation.noteText || annotation.quote}
            </p>
            <p className="text-xs text-[#595036] mt-0.5 truncate">
              {annotation.noteText ? `Term: ${annotation.quote}` : 'Highlight'}
              {annotation.highlightAllTerm ? ' · Highlighted across book' : ''}
            </p>
          </div>
          <div className="flex items-center gap-0.5 shrink-0">
            <button
              type="button"
              data-testid="popover-edit-btn"
              aria-label="Edit note"
              onClick={() => onEdit(annotation)}
              className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-md hover:bg-black/10"
              title="Edit note"
            >
              <Edit3 className="h-4 w-4" />
            </button>
            <button
              type="button"
              data-testid="popover-replace-btn"
              aria-label="Replace term in glossary"
              onClick={() => onReplaceTerm(annotation.quote)}
              className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-md hover:bg-black/10"
              title="Replace term"
            >
              <Replace className="h-4 w-4" />
            </button>
            <button
              type="button"
              data-testid="popover-delete-btn"
              aria-label="Remove highlight"
              onClick={() => onDelete(annotation.id)}
              className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-md text-rose-700 hover:bg-rose-600/15"
              title="Remove highlight"
            >
              <Trash2 className="h-4 w-4" />
            </button>
            <button
              type="button"
              data-testid="popover-close-btn"
              aria-label="Close note card"
              onClick={onClose}
              className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-md hover:bg-black/10"
              title="Close"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* 1-Tap Quick Highlight Color & Style Bar */}
        <div
          data-testid="popover-highlight-controls"
          className="flex items-center justify-between gap-2 px-3 py-1.5 border-t border-black/15 bg-black/5"
        >
          <div className="flex items-center gap-1" role="group" aria-label="Change highlight color">
            {HIGHLIGHT_SWATCHES.map((sw) => {
              const selected = annotation.color.toLowerCase() === sw.hex.toLowerCase();
              return (
                <button
                  key={sw.id}
                  type="button"
                  data-testid={`popover-swatch-${sw.id}`}
                  aria-label={`Change highlight color to ${sw.label}`}
                  aria-pressed={selected}
                  onClick={() => onUpdateHighlight(annotation.id, annotation.style, sw.hex)}
                  className="h-7 w-6 flex items-center justify-center rounded hover:bg-black/10"
                >
                  <span
                    className="block h-4 w-4 rounded-full border border-black/30"
                    style={{
                      backgroundColor: sw.hex,
                      boxShadow: selected ? '0 0 0 2px #FAF0A6, 0 0 0 3.5px #1D1B16' : undefined,
                    }}
                  />
                </button>
              );
            })}
          </div>

          <div className="flex items-center gap-0.5" role="group" aria-label="Change highlight style">
            {STYLE_BUTTONS.map((opt) => {
              const selected = annotation.style === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  data-testid={`popover-style-${opt.id}`}
                  aria-label={`Change highlight style to ${opt.label}`}
                  aria-pressed={selected}
                  onClick={() => onUpdateHighlight(annotation.id, opt.id, annotation.color)}
                  className={`h-7 w-7 flex items-center justify-center rounded border text-xs ${
                    selected
                      ? 'bg-[#1D1B16] text-[#FAF0A6] border-[#1D1B16]'
                      : 'border-black/20 text-[#1D1B16] hover:bg-black/10'
                  }`}
                >
                  {opt.glyph}
                </button>
              );
            })}
          </div>
        </div>

        {annotation.attachedImageDataUrl && (
          <div className="p-3 pt-2">
            <img
              src={annotation.attachedImageDataUrl}
              alt={annotation.noteText || annotation.quote}
              referrerPolicy="no-referrer"
              className="w-full max-h-64 object-cover rounded border border-black/15"
            />
          </div>
        )}
      </div>
    </div>
  );
};
