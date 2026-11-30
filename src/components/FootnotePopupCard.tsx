import React, { useEffect } from 'react';
import { BookOpen, X } from 'lucide-react';
import { ResolvedFootnotePopup } from '../utils/footnoteEngine';
import { ReaderTheme } from '../types/bookflow';

interface FootnotePopupCardProps {
  footnote: ResolvedFootnotePopup;
  theme: ReaderTheme;
  onOpenInBook: (chapterIndex: number, fragmentId: string | null) => void;
  onClose: () => void;
}

export const FootnotePopupCard: React.FC<FootnotePopupCardProps> = ({
  footnote,
  theme,
  onOpenInBook,
  onClose,
}) => {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/35 p-3 sm:p-5"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={`Note ${footnote.label}`}
        data-testid="footnote-popup-card"
        className="w-full max-w-lg rounded-2xl border shadow-2xl overflow-hidden transition-all"
        style={{
          backgroundColor: theme.surfaceColor,
          borderColor: theme.borderColor,
          color: theme.textColor,
        }}
        onClick={(e) => e.stopPropagation()}
        onPointerDown={(e) => e.stopPropagation()}
      >
        <div
          className="flex items-center justify-between gap-3 px-4 py-2.5 border-b"
          style={{ borderColor: theme.borderColor }}
        >
          <span className="text-sm font-semibold tracking-tight">
            Note {footnote.label}
          </span>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              data-testid="footnote-open-btn"
              onClick={() => onOpenInBook(footnote.targetChapterIndex, footnote.fragmentId)}
              className="min-h-[34px] inline-flex items-center gap-1 rounded-lg px-2.5 text-xs font-bold tracking-wide uppercase hover:bg-black/10 dark:hover:bg-white/10 transition"
              style={{ color: theme.accentColor }}
            >
              <BookOpen className="h-3.5 w-3.5" />
              Open
            </button>
            <button
              type="button"
              aria-label="Close footnote popup"
              onClick={onClose}
              className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-lg opacity-70 hover:opacity-100 hover:bg-black/10 dark:hover:bg-white/10 transition"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        <div
          className="px-4 py-3.5 max-h-60 overflow-y-auto text-sm leading-relaxed space-y-2"
          dangerouslySetInnerHTML={{ __html: footnote.contentHtml }}
        />
      </div>
    </div>
  );
};
