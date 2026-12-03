import React, { useEffect, useState } from 'react';
import { Check, Copy, Download, Share2, X } from 'lucide-react';
import { copyTextRobustly, dataUrlToBlob, exportBlobFile, sanitizeExportFileName } from '../utils/fileExport';

interface QuoteShareModalProps {
  quote: string;
  bookTitle: string;
  bookAuthor: string;
  chapterTitle?: string;
  onClose: () => void;
}

const CARD_THEMES = [
  {
    id: 'parchment',
    label: 'Warm Parchment',
    bg: '#F3EAD7',
    text: '#2F251B',
    accent: '#B45309',
    border: '#DCCFB6',
  },
  {
    id: 'charcoal',
    label: 'Editorial Dark',
    bg: '#161922',
    text: '#E6EAF2',
    accent: '#38BDF8',
    border: '#2B3242',
  },
  {
    id: 'starry',
    label: 'Midnight Ink',
    bg: '#080A10',
    text: '#DCE1EB',
    accent: '#60A5FA',
    border: '#222838',
  },
  {
    id: 'ivory',
    label: 'Crisp Ivory',
    bg: '#FAFAFA',
    text: '#18181B',
    accent: '#2563EB',
    border: '#E4E4E7',
  },
] as const;

export const QuoteShareModal: React.FC<QuoteShareModalProps> = ({
  quote,
  bookTitle,
  bookAuthor,
  chapterTitle,
  onClose,
}) => {
  const [selectedThemeId, setSelectedThemeId] = useState<(typeof CARD_THEMES)[number]['id']>('parchment');
  const [copied, setCopied] = useState(false);
  const [actionStatus, setActionStatus] = useState<string | null>(null);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const theme = CARD_THEMES.find((t) => t.id === selectedThemeId) || CARD_THEMES[0];

  const showNotice = (msg: string) => {
    setActionStatus(msg);
    window.setTimeout(() => setActionStatus(null), 2600);
  };

  const renderCanvasBlob = async (): Promise<Blob | null> => {
    const canvas = document.createElement('canvas');
    const width = 1080;
    const padding = 96;
    const maxWidth = width - padding * 2;
    const ctx = canvas.getContext('2d');
    if (!ctx) return null;

    const trimmedQuote = quote.trim();
    const initialSize = trimmedQuote.length > 360 ? 30 : trimmedQuote.length > 200 ? 34 : 40;
    ctx.font = `${initialSize}px Georgia, serif`;
    const paragraphs = `"${trimmedQuote}"`.split(/\r?\n/);
    const lines: string[] = [];

    for (const para of paragraphs) {
      const words = para.trim().split(/\s+/).filter(Boolean);
      if (words.length === 0) {
        if (lines.length > 0 && lines[lines.length - 1] !== '') lines.push('');
        continue;
      }
      let currentLine = '';
      for (const word of words) {
        const test = currentLine ? `${currentLine} ${word}` : word;
        if (ctx.measureText(test).width > maxWidth && currentLine) {
          lines.push(currentLine);
          currentLine = word;
        } else {
          currentLine = test;
        }
      }
      if (currentLine) lines.push(currentLine);
    }

    const clampedLines = lines.slice(0, 18);
    if (lines.length > 18 && clampedLines.length > 0) {
      clampedLines[17] = `${clampedLines[17].replace(/[…”]+$/, '')}…”`;
    }

    const lineHeight = Math.round(initialSize * 1.52);
    const height = Math.max(760, padding * 2 + 120 + clampedLines.length * lineHeight + 140);
    canvas.width = width;
    canvas.height = height;

    // Background
    ctx.fillStyle = theme.bg;
    ctx.fillRect(0, 0, width, height);

    // Subtle inset border
    ctx.strokeStyle = theme.border;
    ctx.lineWidth = 4;
    ctx.strokeRect(36, 36, width - 72, height - 72);

    // Top accent mark
    ctx.fillStyle = theme.accent;
    ctx.font = 'bold 72px Georgia, serif';
    ctx.fillText('“', padding, padding + 42);

    // Quote text
    ctx.fillStyle = theme.text;
    ctx.font = `${initialSize}px Georgia, serif`;
    clampedLines.forEach((line, idx) => {
      if (line) ctx.fillText(line, padding, padding + 120 + idx * lineHeight);
    });

    // Divider line
    const footerY = height - padding - 64;
    ctx.strokeStyle = theme.accent;
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(padding, footerY - 34);
    ctx.lineTo(padding + 96, footerY - 34);
    ctx.stroke();

    // Attribution
    ctx.fillStyle = theme.text;
    ctx.font = 'bold 30px system-ui, sans-serif';
    ctx.fillText(bookTitle, padding, footerY + 6);

    ctx.globalAlpha = 0.72;
    ctx.font = '24px system-ui, sans-serif';
    ctx.fillText(
      chapterTitle ? `${bookAuthor} · ${chapterTitle}` : bookAuthor,
      padding,
      footerY + 44
    );
    ctx.globalAlpha = 1;

    const blob = await new Promise<Blob | null>((resolve) =>
      canvas.toBlob((b) => resolve(b), 'image/png')
    );
    if (blob) return blob;
    return dataUrlToBlob(canvas.toDataURL('image/png'));
  };

  const handleDownloadPng = async () => {
    const blob = await renderCanvasBlob();
    if (!blob) {
      showNotice('Unable to render quote image.');
      return;
    }
    const slug = sanitizeExportFileName(bookTitle, 'bookflow').replace(/\.[^.]+$/, '');
    const res = await exportBlobFile({
      fileName: `${slug}-quote.png`,
      blob,
      title: `${bookTitle} Quote`,
    });
    showNotice(res.message);
  };

  const handleShareNative = async () => {
    const formatted = `"${quote.trim()}"\n\n— ${bookTitle}, ${bookAuthor}`;
    const blob = await renderCanvasBlob();
    if (blob) {
      const slug = sanitizeExportFileName(bookTitle, 'bookflow').replace(/\.[^.]+$/, '');
      const res = await exportBlobFile({
        fileName: `${slug}-quote.png`,
        blob,
        title: bookTitle,
        text: formatted,
        preferShare: true,
      });
      showNotice(res.message);
      return;
    }
    const copiedOk = await copyTextRobustly(formatted);
    if (copiedOk) {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
      showNotice('Quote copied to clipboard');
    }
  };

  const handleCopyFormatted = async () => {
    const formatted = `"${quote.trim()}" — ${bookTitle} (${bookAuthor})`;
    const ok = await copyTextRobustly(formatted);
    if (ok) {
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
      showNotice('Quote copied to clipboard');
    } else {
      showNotice('Clipboard unavailable on this device.');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Share quote card"
        data-testid="quote-share-modal"
        className="w-full max-w-md rounded-2xl border bf-ui-surface overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b bf-ui-border">
          <h2 className="text-sm font-semibold bf-ui-text">Share Quote Card</h2>
          <button
            type="button"
            aria-label="Close quote share modal"
            onClick={onClose}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover hover:bf-ui-text"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="p-4 space-y-4">
          {/* Live Quote Card Preview */}
          <div
            className="rounded-xl border p-6 shadow-inner space-y-5 transition-colors"
            style={{
              backgroundColor: theme.bg,
              color: theme.text,
              borderColor: theme.border,
            }}
          >
            <div className="text-3xl font-serif leading-none" style={{ color: theme.accent }}>
              “
            </div>
            <p className="font-serif text-base leading-relaxed max-h-48 overflow-y-auto">
              {quote}
            </p>
            <div className="pt-2">
              <div className="h-0.5 w-10 mb-2.5" style={{ backgroundColor: theme.accent }} />
              <div className="text-xs font-bold">{bookTitle}</div>
              <div className="text-[11px] opacity-75">
                {chapterTitle ? `${bookAuthor} · ${chapterTitle}` : bookAuthor}
              </div>
            </div>
          </div>

          {/* Card Style Picker */}
          <div className="grid grid-cols-4 gap-2">
            {CARD_THEMES.map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => setSelectedThemeId(item.id)}
                className={`min-h-[42px] rounded-xl border px-2 py-1.5 text-[11px] font-medium transition ${
                  selectedThemeId === item.id
                    ? 'ring-2'
                    : 'bf-ui-border opacity-85 hover:opacity-100'
                }`}
                style={{
                  backgroundColor: item.bg,
                  color: item.text,
                  borderColor: selectedThemeId === item.id ? 'var(--ui-primary)' : undefined,
                  boxShadow:
                    selectedThemeId === item.id ? '0 0 0 2px var(--ui-primary)' : undefined,
                }}
              >
                {item.label.split(' ')[0]}
              </button>
            ))}
          </div>

          {actionStatus && (
            <div
              role="status"
              data-testid="quote-export-status"
              className="rounded-xl border bf-ui-border bf-ui-card px-3 py-2 text-xs font-medium bf-ui-accent text-center"
            >
              {actionStatus}
            </div>
          )}

          {/* Export Actions */}
          <div className="grid grid-cols-3 gap-2 pt-1">
            <button
              type="button"
              onClick={handleCopyFormatted}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-xl border bf-ui-option text-xs font-medium transition"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-400" /> : <Copy className="h-3.5 w-3.5" />}
              {copied ? 'Copied' : 'Copy Quote'}
            </button>
            <button
              type="button"
              onClick={handleDownloadPng}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 rounded-xl border bf-ui-option text-xs font-medium transition"
            >
              <Download className="h-3.5 w-3.5" />
              Save PNG
            </button>
            <button
              type="button"
              onClick={handleShareNative}
              className="min-h-[44px] inline-flex items-center justify-center gap-1.5 bf-ui-primary-btn text-xs font-semibold transition"
            >
              <Share2 className="h-3.5 w-3.5" />
              Share
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
