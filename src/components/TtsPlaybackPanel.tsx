import React from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Pause,
  Play,
  Settings2,
  SkipBack,
  SkipForward,
  Square,
  Timer,
  Volume2,
} from 'lucide-react';
import { TtsNarrator } from '../hooks/useTtsNarrator';

interface TtsPlaybackPanelProps {
  narrator: TtsNarrator;
  bookTitle: string;
  onOpenTtsSettings: () => void;
  onClose: () => void;
  /** Lift the panel above the reader's bottom toolbar while the chrome is shown. */
  raised?: boolean;
}

/**
 * Compact audiobook-style playback panel.
 * Controls only — every setting lives in the dedicated TTS tab.
 */
export const TtsPlaybackPanel: React.FC<TtsPlaybackPanelProps> = ({
  narrator,
  bookTitle,
  onOpenTtsSettings,
  onClose,
  raised = false,
}) => {
  const progress = Math.min(100, Math.max(0, narrator.progressPercent));
  const sleepActive = narrator.sleep.mode !== 'off';

  return (
    <div
      data-testid="tts-playback-panel"
      role="region"
      aria-label="Narration controls"
      className="fixed inset-x-0 z-40 border-t bf-ui-surface shadow-2xl backdrop-blur-xl transition-[bottom] duration-200"
      style={{
        bottom: raised ? 'calc(5.75rem + var(--bf-safe-bottom))' : '0px',
        paddingBottom: 'calc(0.5rem + var(--bf-safe-bottom))',
        paddingLeft: 'max(0.75rem, var(--bf-safe-left))',
        paddingRight: 'max(0.75rem, var(--bf-safe-right))',
      }}
    >
      <div className="mx-auto max-w-2xl pt-2 space-y-1.5">
        {/* Titles */}
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <div className="text-[11px] font-semibold bf-ui-text truncate">{bookTitle}</div>
            <div className="text-[10.5px] bf-ui-muted truncate">
              {narrator.chapterTitle || 'Chapter'}
              {narrator.isActive && narrator.sentenceText
                ? ` · ${narrator.sentenceText.slice(0, 46)}${narrator.sentenceText.length > 46 ? '…' : ''}`
                : ''}
            </div>
          </div>
          <div className="flex items-center gap-1 shrink-0">
            {sleepActive && (
              <span
                className="inline-flex items-center gap-1 rounded-full bf-ui-input px-1.5 py-0.5 text-[10px] bf-ui-accent"
                aria-label="Sleep timer active"
              >
                <Timer className="h-2.5 w-2.5" />
                {narrator.sleep.mode === 'chapter-end' ? 'end' : 'on'}
              </span>
            )}
            <button
              type="button"
              aria-label="Open TTS settings"
              data-testid="tts-panel-settings-btn"
              onClick={onOpenTtsSettings}
              className="min-h-[32px] min-w-[32px] flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover"
            >
              <Settings2 className="h-3.5 w-3.5" />
            </button>
            <button
              type="button"
              aria-label="Close narration panel"
              onClick={onClose}
              className="min-h-[32px] min-w-[32px] flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover"
            >
              <Volume2 className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>

        {/* Progress */}
        <div
          className="h-1 w-full rounded-full overflow-hidden bf-ui-input"
          role="progressbar"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={Math.round(progress)}
          aria-label="Narration progress"
        >
          <div
            className="h-full rounded-full bf-ui-accent-bg transition-[width] duration-300"
            style={{ width: `${progress}%` }}
          />
        </div>

        {/* Transport */}
        <div className="flex items-center justify-between gap-1 pb-0.5">
          <button
            type="button"
            aria-label="Previous chapter"
            data-testid="tts-prev-chapter"
            onClick={narrator.prevChapter}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover"
          >
            <SkipBack className="h-4 w-4" />
          </button>
          <button
            type="button"
            aria-label="Previous paragraph"
            data-testid="tts-prev-paragraph"
            onClick={narrator.prevParagraph}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
          <button
            type="button"
            aria-label={narrator.isPlaying ? 'Pause narration' : 'Play narration'}
            data-testid="tts-play-pause"
            onClick={narrator.toggle}
            className="h-11 w-11 flex items-center justify-center rounded-full bf-ui-primary-btn shadow-lg"
          >
            {narrator.isPlaying ? (
              <Pause className="h-5 w-5" />
            ) : (
              <Play className="h-5 w-5 ml-0.5" />
            )}
          </button>
          <button
            type="button"
            aria-label="Next paragraph"
            data-testid="tts-next-paragraph"
            onClick={narrator.nextParagraph}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover"
          >
            <ChevronRight className="h-5 w-5" />
          </button>
          <button
            type="button"
            aria-label="Next chapter"
            data-testid="tts-next-chapter"
            onClick={narrator.nextChapter}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover"
          >
            <SkipForward className="h-4 w-4" />
          </button>
          <button
            type="button"
            aria-label="Stop narration"
            data-testid="tts-stop"
            onClick={narrator.stop}
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-rose-500/20 text-rose-400"
          >
            <Square className="h-3.5 w-3.5 fill-current" />
          </button>
        </div>
      </div>
    </div>
  );
};
