import React, { useEffect, useState } from 'react';
import { AlertTriangle, Trash2, X } from 'lucide-react';
import { BookRecord } from '../types/bookflow';

interface RemoveBookModalProps {
  book: BookRecord;
  isCurrentlyOpen?: boolean;
  onConfirm: (book: BookRecord) => Promise<void> | void;
  onClose: () => void;
}

export const RemoveBookModal: React.FC<RemoveBookModalProps> = ({
  book,
  isCurrentlyOpen = false,
  onConfirm,
  onClose,
}) => {
  const [isRemoving, setIsRemoving] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !isRemoving) {
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isRemoving, onClose]);

  const handleConfirm = async () => {
    if (isRemoving) return;
    setIsRemoving(true);
    setErrorMessage(null);
    try {
      await onConfirm(book);
    } catch (err) {
      setErrorMessage(
        err instanceof Error && err.message
          ? err.message
          : 'Unable to remove this book from local library storage.'
      );
      setIsRemoving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-[70] flex items-center justify-center bg-black/75 p-4"
      onClick={() => {
        if (!isRemoving) onClose();
      }}
    >
      <div
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="remove-book-title"
        aria-describedby="remove-book-desc"
        data-testid="remove-book-modal"
        className="w-full max-w-md rounded-2xl border bf-ui-surface overflow-hidden shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b bf-ui-border">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 text-rose-400 shrink-0" />
            <h2 id="remove-book-title" className="text-sm font-semibold bf-ui-text">
              Remove from Library?
            </h2>
          </div>
          <button
            type="button"
            aria-label="Close confirmation dialog"
            disabled={isRemoving}
            onClick={onClose}
            className="min-h-[38px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text disabled:opacity-40"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div id="remove-book-desc" className="p-4 sm:p-5 space-y-3 text-xs leading-relaxed">
          <div className="rounded-xl border bf-ui-card p-3">
            <div className="font-semibold bf-ui-text text-sm truncate">{book.title}</div>
            <div className="bf-ui-muted mt-0.5 truncate">{book.author}</div>
          </div>

          <p className="bf-ui-text">
            Removing <span className="font-semibold">"{book.title}"</span> clears its BookFlow library entry, reading progress, highlights, notes, bookmarks, and cached offline data.
          </p>

          <p className="bf-ui-muted">
            Your original <span className="font-mono">.epub</span> file stored on your device will not be deleted.
          </p>

          {isCurrentlyOpen && (
            <p className="rounded-lg border border-amber-500/35 bg-amber-500/10 px-3 py-2 text-amber-300">
              This book is currently open. Removing it will close the reader and return you to the library.
            </p>
          )}

          {errorMessage && (
            <div
              role="alert"
              className="rounded-lg border border-rose-500/40 bg-rose-500/15 px-3 py-2 text-rose-300"
            >
              {errorMessage}
            </div>
          )}
        </div>

        <div className="px-4 py-3 border-t bf-ui-border bf-ui-card rounded-none flex items-center justify-end gap-2">
          <button
            type="button"
            disabled={isRemoving}
            onClick={onClose}
            className="min-h-[44px] px-4 rounded-xl border bf-ui-option text-xs font-semibold transition disabled:opacity-40"
          >
            Cancel
          </button>
          <button
            type="button"
            data-testid="confirm-remove-book-btn"
            disabled={isRemoving}
            onClick={handleConfirm}
            className="min-h-[44px] inline-flex items-center gap-1.5 px-4 rounded-xl bg-rose-600 text-xs font-semibold text-white hover:bg-rose-500 transition disabled:opacity-60"
          >
            <Trash2 className="h-3.5 w-3.5" />
            {isRemoving ? 'Removing...' : 'Remove from Library'}
          </button>
        </div>
      </div>
    </div>
  );
};
