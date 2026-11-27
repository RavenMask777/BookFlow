import React from 'react';
import { Edit3, Replace, X } from 'lucide-react';
import { AnnotationItem } from '../types/bookflow';

interface TermPopoverCardProps {
  annotation: AnnotationItem;
  anchorRect: { top: number; bottom: number; left: number; width: number };
  onEdit: (annotation: AnnotationItem) => void;
  onReplaceTerm: (term: string) => void;
  onClose: () => void;
}

export const TermPopoverCard: React.FC<TermPopoverCardProps> = ({
  annotation,
  anchorRect,
  onEdit,
  onReplaceTerm,
  onClose,
}) => {
  const viewportW = typeof window !== 'undefined' ? window.innerWidth : 390;
  const viewportH = typeof window !== 'undefined' ? window.innerHeight : 844;
  const cardWidth = Math.min(340, viewportW - 32);
  const centerX = anchorRect.left + anchorRect.width / 2;
  const left = Math.max(16, Math.min(viewportW - cardWidth - 16, centerX - cardWidth / 2));

  const hasImage = Boolean(annotation.attachedImageDataUrl);
  const estHeight = hasImage ? 330 : 140;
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
        className="fixed z-50 rounded-lg border-4 border-[#F6E27F] bg-[#FAF0A6] text-[#1D1B16] shadow-2xl overflow-hidden"
        style={{ left, top, width: cardWidth }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-3 px-3.5 pt-2.5 pb-2">
          <div>
            <p className="text-base font-serif font-semibold leading-snug text-[#1D1B16]">
              {annotation.noteText || annotation.quote}
            </p>
            {annotation.noteText && (
              <p className="text-xs text-[#595036] mt-0.5">
                Term: {annotation.quote}
                {annotation.highlightAllTerm ? ' · Highlighted across book' : ''}
              </p>
            )}
          </div>
          <div className="flex items-center gap-1 shrink-0">
            <button
              type="button"
              aria-label="Edit note"
              onClick={() => onEdit(annotation)}
              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-md hover:bg-black/10 transition"
            >
              <Edit3 className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label="Replace term in glossary"
              onClick={() => onReplaceTerm(annotation.quote)}
              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-md hover:bg-black/10 transition"
            >
              <Replace className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label="Close note card"
              onClick={onClose}
              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-md hover:bg-black/10 transition"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {annotation.attachedImageDataUrl && (
          <div className="px-3 pb-3">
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
