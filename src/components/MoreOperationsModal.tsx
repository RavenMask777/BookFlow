import React, { useEffect } from 'react';
import {
  Bookmark,
  Eye,
  Grid3X3,
  Images,
  Info,
  List,
  PlayCircle,
  Replace,
  Search,
  Share2,
  SlidersHorizontal,
  Volume2,
  X,
} from 'lucide-react';

interface MoreOperationsModalProps {
  autoScrollEnabled: boolean;
  readingRuler: boolean;
  ttsActive: boolean;
  onTrigger: (
    action:
      | 'tts'
      | 'search'
      | 'chapters'
      | 'autoscroll'
      | 'bookmark'
      | 'visual'
      | 'control'
      | 'ruler'
      | 'gallery'
      | 'glossary'
      | 'share'
      | 'bookInfo'
  ) => void;
  onClose: () => void;
}

export const MoreOperationsModal: React.FC<MoreOperationsModalProps> = ({
  autoScrollEnabled,
  readingRuler,
  ttsActive,
  onTrigger,
  onClose,
}) => {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const ops = [
    {
      id: 'tts' as const,
      label: ttsActive ? 'Stop Speak' : 'Speak (TTS)',
      icon: Volume2,
      active: ttsActive,
    },
    { id: 'search' as const, label: 'Search', icon: Search, active: false },
    { id: 'chapters' as const, label: 'Chapters', icon: List, active: false },
    {
      id: 'autoscroll' as const,
      label: autoScrollEnabled ? 'Autoscroll On' : 'Autoscroll',
      icon: PlayCircle,
      active: autoScrollEnabled,
    },
    { id: 'bookmark' as const, label: 'Bookmark', icon: Bookmark, active: false },
    { id: 'visual' as const, label: 'Visual Options', icon: SlidersHorizontal, active: false },
    {
      id: 'ruler' as const,
      label: readingRuler ? 'Ruler On' : 'Reading Ruler',
      icon: Eye,
      active: readingRuler,
    },
    { id: 'control' as const, label: 'Tap Zones', icon: Grid3X3, active: false },
    { id: 'glossary' as const, label: 'Replace Name', icon: Replace, active: false },
    { id: 'gallery' as const, label: 'Image Gallery', icon: Images, active: false },
    { id: 'share' as const, label: 'Share Quote', icon: Share2, active: false },
    { id: 'bookInfo' as const, label: 'Book Info', icon: Info, active: false },
  ];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-xs p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="More reader operations"
        data-testid="more-operations-modal"
        className="w-full max-w-sm rounded-2xl border bf-ui-surface overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b bf-ui-border">
          <h3 className="text-sm font-semibold bf-ui-text">More Operations</h3>
          <button
            type="button"
            aria-label="Close more operations"
            onClick={onClose}
            className="h-8 w-8 flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-text"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="p-3 grid grid-cols-3 gap-2">
          {ops.map((op) => {
            const Icon = op.icon;
            return (
              <button
                key={op.id}
                type="button"
                onClick={() => {
                  onClose();
                  onTrigger(op.id);
                }}
                className={`min-h-[68px] rounded-xl border p-2 flex flex-col items-center justify-center gap-1.5 text-center transition ${
                  op.active ? 'bf-ui-option-active bf-ui-accent' : 'bf-ui-option'
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                <span className="text-[11px] font-medium leading-tight">{op.label}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
