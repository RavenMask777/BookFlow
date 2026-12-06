import React from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Moon,
  Pause,
  Play,
  RotateCcw,
  Settings2,
  SkipBack,
  SkipForward,
  Square,
  Volume2,
} from 'lucide-react';
import { formatRemainingTimer } from '../utils/ttsEngine';
import { TtsSessionController } from './TtsSettingsTab';

interface TtsPlaybackPanelProps {
  bookTitle: string;
  chapterTitle: string;
  chapterIndex: number;
  totalChapters: number;
  ttsSession: TtsSessionController;
  showChrome?: boolean;
  onOpenTtsSettings: () => void;
}

const QUICK_RATES = [0.85, 1.0, 1.25, 1.5, 1.75, 2.0];

export const TtsPlaybackPanel: React.FC<TtsPlaybackPanelProps> = ({
  bookTitle,
  chapterTitle,
  chapterIndex,
  totalChapters,
  ttsSession,
  showChrome = false,
  onOpenTtsSettings,
}) => {
  const {
    status,
    statusNotice,
    activeSegmentIndex,
    segments,
    effectiveConfig,
    sleepTimer,
    sleepRemainingMs,
    savedTtsProgress,
    togglePlayPause,
    stopTts,
    startOrResumeTts,
    nextParagraph,
    prevParagraph,
    nextChapterTts,
    prevChapterTts,
    setLiveRate,
  } = ttsSession;

  const totalSegs = Math.max(1, segments.length);
  const currentPos = Math.min(totalSegs, activeSegmentIndex + 1);
  const progressPct = Math.round((currentPos / totalSegs) * 100);

  const cycleRate = () => {
    const idx = QUICK_RATES.findIndex((r) => Math.abs(effectiveConfig.rate - r) < 0.04);
    const nextRate = QUICK_RATES[(idx + 1) % QUICK_RATES.length];
    setLiveRate(nextRate);
  };

  const hasDifferentSavedSpot =
    Boolean(savedTtsProgress) &&
    status !== 'speaking' &&
    (savedTtsProgress!.chapterIndex !== chapterIndex ||
      Math.abs(savedTtsProgress!.segmentIndex - activeSegmentIndex) > 1);

  const statusLabel =
    status === 'speaking'
      ? 'Speaking'
      : status === 'interrupted'
        ? 'Interrupted'
        : status === 'paused'
          ? 'Paused'
          : status === 'unavailable'
            ? 'Unavailable'
            : status === 'disabled'
              ? 'Disabled'
              : status === 'stopped'
                ? 'Stopped'
                : 'Idle';

  return (
    <section
      data-testid="tts-playback-panel"
      aria-label="Text-to-speech playback controls"
      className="fixed inset-x-3 sm:inset-x-auto sm:left-1/2 sm:-translate-x-1/2 z-[45] mx-auto w-auto sm:w-[440px] max-w-[calc(100vw-1.5rem)] rounded-2xl border bf-ui-surface px-3.5 py-2.5 shadow-2xl space-y-2"
      style={{
        bottom: showChrome
          ? 'calc(7.75rem + var(--bf-safe-bottom))'
          : 'calc(2.5rem + var(--bf-safe-bottom))',
      }}
    >
      {/* Top Info + Progress Strip */}
      <div className="flex items-center justify-between gap-2 min-w-0">
        <div className="flex items-center gap-2 min-w-0">
          <Volume2
            className={`h-4 w-4 shrink-0 ${
              status === 'speaking' ? 'bf-ui-accent animate-pulse' : 'bf-ui-muted'
            }`}
          />
          <div className="min-w-0">
            <div className="flex items-center gap-1.5 min-w-0">
              <span className="text-xs font-semibold bf-ui-text truncate">{chapterTitle || bookTitle}</span>
              <span
                data-testid="tts-panel-status"
                className="text-[10px] px-1.5 py-0.2 rounded border bf-ui-border bf-ui-input bf-ui-muted shrink-0"
              >
                {statusLabel}
              </span>
            </div>
            <div className="text-[10.5px] bf-ui-muted tabular-nums flex items-center gap-2">
              <span data-testid="tts-panel-segment-counter">
                Segment {currentPos} / {totalSegs} ({progressPct}%)
              </span>
              {sleepTimer.mode === 'duration' && sleepRemainingMs > 0 && (
                <span className="inline-flex items-center gap-0.5 bf-ui-accent font-mono">
                  <Moon className="h-2.5 w-2.5" />
                  {formatRemainingTimer(sleepRemainingMs)}
                </span>
              )}
              {sleepTimer.mode === 'end-of-chapter' && (
                <span className="inline-flex items-center gap-0.5 bf-ui-accent">
                  <Moon className="h-2.5 w-2.5" />
                  Ch. End
                </span>
              )}
            </div>
          </div>
        </div>

        <div className="flex items-center gap-1 shrink-0">
          <button
            type="button"
            aria-label="TTS speed"
            data-testid="tts-panel-rate-btn"
            onClick={cycleRate}
            className="min-h-[32px] px-2 rounded-lg border bf-ui-border bf-ui-input text-[11px] font-mono tabular-nums bf-ui-accent font-semibold"
          >
            {effectiveConfig.rate.toFixed(effectiveConfig.rate % 1 === 0 ? 1 : 2)}x
          </button>
          <button
            type="button"
            aria-label="TTS settings"
            data-testid="tts-panel-settings-btn"
            onClick={onOpenTtsSettings}
            className="min-h-[34px] min-w-[34px] flex items-center justify-center rounded-xl bf-ui-hover bf-ui-muted hover:bf-ui-accent transition"
          >
            <Settings2 className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Slim Chapter Audio Progress Bar */}
      <div className="h-1 w-full rounded-full bf-ui-input overflow-hidden">
        <div
          className="h-full bf-ui-accent-bg transition-all duration-200"
          style={{ width: `${progressPct}%` }}
        />
      </div>

      {statusNotice && (
        <div className="text-[10.5px] bf-ui-muted truncate" role="status">
          {statusNotice}
        </div>
      )}

      {hasDifferentSavedSpot && savedTtsProgress && (
        <button
          type="button"
          data-testid="tts-resume-saved-btn"
          onClick={() => void startOrResumeTts({ resumeSaved: true })}
          className="w-full min-h-[30px] rounded-xl border bf-ui-border bf-ui-input px-2.5 text-[11px] font-medium bf-ui-accent inline-flex items-center justify-center gap-1.5 bf-ui-hover transition"
        >
          <RotateCcw className="h-3 w-3" />
          Resume Saved Position (Ch. {savedTtsProgress.chapterIndex + 1}, Seg{' '}
          {savedTtsProgress.segmentIndex + 1})
        </button>
      )}

      {/* Primary Audiobook Controls */}
      <div className="flex items-center justify-between gap-1">
        <button
          type="button"
          aria-label="Previous chapter"
          data-testid="tts-prev-chapter-btn"
          disabled={chapterIndex <= 0}
          onClick={() => void prevChapterTts()}
          className="min-h-[40px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-hover bf-ui-muted disabled:opacity-35 transition"
        >
          <ChevronLeft className="h-4 w-4" />
        </button>

        <button
          type="button"
          aria-label="Previous paragraph"
          data-testid="tts-prev-para-btn"
          onClick={() => void prevParagraph()}
          className="min-h-[40px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-hover bf-ui-text transition"
        >
          <SkipBack className="h-4 w-4" />
        </button>

        <button
          type="button"
          aria-label={status === 'speaking' ? 'Pause narration' : 'Play narration'}
          data-testid="tts-play-pause-btn"
          onClick={() => void togglePlayPause()}
          className="min-h-[44px] px-5 rounded-xl bf-ui-primary-btn flex items-center justify-center gap-1.5 text-xs font-semibold shadow transition"
        >
          {status === 'speaking' ? (
            <>
              <Pause className="h-4 w-4" />
              <span>Pause</span>
            </>
          ) : (
            <>
              <Play className="h-4 w-4" />
              <span>{status === 'paused' || status === 'interrupted' ? 'Resume' : 'Play'}</span>
            </>
          )}
        </button>

        <button
          type="button"
          aria-label="Next paragraph"
          data-testid="tts-next-para-btn"
          onClick={() => void nextParagraph()}
          className="min-h-[40px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-hover bf-ui-text transition"
        >
          <SkipForward className="h-4 w-4" />
        </button>

        <button
          type="button"
          aria-label="Next chapter"
          data-testid="tts-next-chapter-btn"
          disabled={chapterIndex + 1 >= totalChapters}
          onClick={() => void nextChapterTts()}
          className="min-h-[40px] min-w-[38px] flex items-center justify-center rounded-xl bf-ui-hover bf-ui-muted disabled:opacity-35 transition"
        >
          <ChevronRight className="h-4 w-4" />
        </button>

        <button
          type="button"
          aria-label="Stop narration"
          data-testid="tts-stop-btn"
          onClick={() => void stopTts()}
          className="min-h-[40px] min-w-[38px] flex items-center justify-center rounded-xl hover:bg-rose-500/20 text-rose-400 transition"
        >
          <Square className="h-3.5 w-3.5 fill-current" />
        </button>
      </div>
    </section>
  );
};
