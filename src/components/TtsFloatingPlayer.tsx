import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ChevronLeft,
  ChevronRight,
  Gauge,
  Minus,
  Moon,
  Pause,
  Play,
  Plus,
  Settings2,
  SkipBack,
  SkipForward,
} from 'lucide-react';
import { ReaderTheme } from '../types/bookflow';
import { TtsNarrator } from '../hooks/useTtsNarrator';

interface TtsFloatingPlayerProps {
  narrator: TtsNarrator;
  theme: ReaderTheme;
  onOpenTtsSettings: () => void;
}

const POSITION_KEY = 'bf_tts_bubble_pos';
const BUBBLE = 52;
const EDGE = 14;
/** Default gap above the reader's bottom bar / Android navigation bar. */
const BOTTOM_LIFT = 96;

const SPEED_MIN = 0.5;
const SPEED_MAX = 3;
const SPEED_STEP = 0.05;

const SLEEP_OPTIONS: Array<{ id: string; label: string; mode: 'off' | 'duration' | 'chapter-end'; minutes?: number }> = [
  { id: 'off', label: 'Off', mode: 'off' },
  { id: '5', label: '5 min', mode: 'duration', minutes: 5 },
  { id: '10', label: '10 min', mode: 'duration', minutes: 10 },
  { id: '30', label: '30 min', mode: 'duration', minutes: 30 },
  { id: '60', label: '60 min', mode: 'duration', minutes: 60 },
  { id: 'chapter', label: 'End of chapter', mode: 'chapter-end' },
];

interface Position {
  right: number;
  bottom: number;
}

function readPosition(): Position | null {
  try {
    const raw = localStorage.getItem(POSITION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Position;
    if (typeof parsed.right !== 'number' || typeof parsed.bottom !== 'number') return null;
    return parsed;
  } catch {
    return null;
  }
}

function defaultPosition(): Position {
  return { right: EDGE + 4, bottom: BOTTOM_LIFT };
}

function clampPosition(pos: Position): Position {
  const maxRight = Math.max(EDGE, (typeof window !== 'undefined' ? window.innerWidth : 360) - BUBBLE - EDGE);
  const maxBottom = Math.max(EDGE, (typeof window !== 'undefined' ? window.innerHeight : 800) - BUBBLE - EDGE);
  return {
    right: Math.min(maxRight, Math.max(EDGE, pos.right)),
    bottom: Math.min(maxBottom, Math.max(EDGE, pos.bottom)),
  };
}

function alpha(hex: string, a: string): string {
  const clean = (hex || '').trim();
  if (/^#[0-9a-fA-F]{6}$/.test(clean)) return `${clean}${a}`;
  if (/^#[0-9a-fA-F]{3}$/.test(clean)) {
    const r = clean[1];
    const g = clean[2];
    const b = clean[3];
    return `#${r}${r}${g}${g}${b}${b}${a}`;
  }
  return clean || `rgba(20,23,31,${a === 'D9' ? '0.85' : '0.6'})`;
}

/**
 * Floating narration bubble.
 *
 * Collapsed: one round play/pause button in the theme accent colour, draggable,
 * parked just above the bottom bar (and Android navigation bar).
 * Expanded: a translucent "hazy mist" pill with the transport, speed and sleep
 * controls. Settings themselves stay in the TTS tab.
 */
export const TtsFloatingPlayer: React.FC<TtsFloatingPlayerProps> = ({
  narrator,
  theme,
  onOpenTtsSettings,
}) => {
  const [expanded, setExpanded] = useState(false);
  const [position, setPosition] = useState<Position>(() => clampPosition(readPosition() || defaultPosition()));
  const [openPopover, setOpenPopover] = useState<'none' | 'speed' | 'sleep'>('none');

  const dragRef = useRef<{
    pointerId: number;
    startX: number;
    startY: number;
    startRight: number;
    startBottom: number;
    moved: boolean;
  } | null>(null);

  const accent = theme.accentColor || '#38BDF8';
  const surface = alpha(theme.surfaceColor || '#14171F', 'E6');
  const text = theme.textColor || '#F1F5F9';

  // The pill normally sits near the bottom of the screen, so popovers open
  // upward unless the user has dragged it high up.
  const openAbove = position.bottom < 300;

  useEffect(() => {
    const onResize = () => setPosition((p) => clampPosition(p));
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Collapse the popovers whenever playback state changes underneath them.
  useEffect(() => {
    setOpenPopover('none');
  }, [narrator.status]);

  const handlePointerDown = useCallback(
    (e: React.PointerEvent) => {
      if (e.button !== 0 && e.pointerType === 'mouse') return;
      dragRef.current = {
        pointerId: e.pointerId,
        startX: e.clientX,
        startY: e.clientY,
        startRight: position.right,
        startBottom: position.bottom,
        moved: false,
      };
      (e.currentTarget as HTMLElement).setPointerCapture?.(e.pointerId);
    },
    [position.bottom, position.right]
  );

  const handlePointerMove = useCallback((e: React.PointerEvent) => {
    const drag = dragRef.current;
    if (!drag || drag.pointerId !== e.pointerId) return;
    const dx = e.clientX - drag.startX;
    const dy = e.clientY - drag.startY;
    if (!drag.moved && Math.abs(dx) + Math.abs(dy) > 6) drag.moved = true;
    if (!drag.moved) return;
    setPosition(
      clampPosition({
        right: drag.startRight - dx,
        bottom: drag.startBottom - dy,
      })
    );
  }, []);

  const handlePointerUp = useCallback(
    (e: React.PointerEvent) => {
      const drag = dragRef.current;
      if (!drag || drag.pointerId !== e.pointerId) return;
      const wasTap = !drag.moved;
      dragRef.current = null;
      try {
        localStorage.setItem(POSITION_KEY, JSON.stringify(position));
      } catch {
        // Position is a convenience; ignore storage failures.
      }
      if (wasTap) {
        setExpanded((v) => !v);
        setOpenPopover('none');
      }
    },
    [position]
  );

  const speedLabel = `${narrator.speed.toFixed(2)}×`;

  const changeSpeed = useCallback(
    (delta: number) => {
      const next = Math.min(
        SPEED_MAX,
        Math.max(SPEED_MIN, Number((narrator.speed + delta).toFixed(2)))
      );
      narrator.setSpeed(next);
    },
    [narrator]
  );

  const sleepLabel = useMemo(() => {
    if (narrator.sleep.mode === 'chapter-end') return 'end';
    if (narrator.sleep.mode === 'duration') {
      const remaining = narrator.sleep.remainingMs;
      if (remaining === null) return `${narrator.sleep.minutes}m`;
      const total = Math.max(0, Math.round(remaining / 1000));
      return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
    }
    return '';
  }, [narrator.sleep]);

  const btn = 'flex items-center justify-center rounded-full transition-colors';
  const iconBtn = `${btn} h-9 w-9`;

  if (!expanded) {
    return (
      <button
        type="button"
        data-testid="tts-bubble"
        aria-label={narrator.isPlaying ? 'Pause narration' : 'Play narration'}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        className="fixed z-40 flex items-center justify-center rounded-full shadow-xl backdrop-blur-md"
        style={{
          right: position.right,
          bottom: position.bottom,
          width: BUBBLE,
          height: BUBBLE,
          backgroundColor: alpha(accent, 'E6'),
          color: theme.isDark ? '#06131F' : '#04121B',
          touchAction: 'none',
        }}
      >
        {narrator.isPlaying ? <Pause className="h-5 w-5" /> : <Play className="h-5 w-5 ml-0.5" />}
      </button>
    );
  }

  return (
    <div
      data-testid="tts-floating-player"
      className="fixed z-40"
      style={{ right: position.right, bottom: position.bottom }}
    >
      {/* Speed popover */}
      {openPopover === 'speed' && (
        <div
          data-testid="tts-speed-popover"
          className={`absolute right-2 ${openAbove ? 'bottom-full mb-2' : 'top-full mt-2'} rounded-2xl border px-2.5 py-2 shadow-2xl backdrop-blur-xl`}
          style={{
            backgroundColor: alpha(theme.surfaceColor || '#14171F', 'F2'),
            borderColor: alpha(accent, '55'),
            color: text,
          }}
        >
          <div className="flex items-center gap-2">
            <button
              type="button"
              aria-label="Slower"
              data-testid="tts-speed-minus"
              onClick={() => changeSpeed(-SPEED_STEP)}
              className={`${btn} h-9 w-9 border active:scale-95`}
              style={{ borderColor: alpha(text, '33') }}
            >
              <Minus className="h-4 w-4" />
            </button>
            <span className="min-w-[54px] text-center font-mono text-[13px] tabular-nums">
              {speedLabel}
            </span>
            <button
              type="button"
              aria-label="Faster"
              data-testid="tts-speed-plus"
              onClick={() => changeSpeed(SPEED_STEP)}
              className={`${btn} h-9 w-9 border active:scale-95`}
              style={{ borderColor: alpha(text, '33') }}
            >
              <Plus className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}

      {/* Sleep popover */}
      {openPopover === 'sleep' && (
        <div
          className={`absolute right-2 ${openAbove ? 'bottom-full mb-2' : 'top-full mt-2'} w-[164px] rounded-2xl border p-1 shadow-2xl backdrop-blur-xl`}
          style={{ backgroundColor: alpha(theme.surfaceColor || '#14171F', 'F2'), borderColor: alpha(accent, '55'), color: text }}
        >
          {SLEEP_OPTIONS.map((opt) => {
            const active =
              narrator.sleep.mode === opt.mode &&
              (opt.mode !== 'duration' || narrator.sleep.minutes === opt.minutes);
            return (
              <button
                key={opt.id}
                type="button"
                data-testid={`tts-sleep-option-${opt.id}`}
                onClick={() => {
                  narrator.setSleepMode(opt.mode, opt.minutes);
                  setOpenPopover('none');
                }}
                className="w-full flex items-center justify-between rounded-xl px-2.5 py-2 text-left text-[11.5px] font-medium"
                style={active ? { backgroundColor: alpha(accent, '33'), color: accent } : undefined}
              >
                <span>{opt.label}</span>
                {active && <span aria-hidden="true">•</span>}
              </button>
            );
          })}
        </div>
      )}

      {/* The pill: transport on top, speed / sleep / settings underneath */}
      <div
        data-testid="tts-pill"
        className="flex flex-col gap-1 rounded-[30px] border p-1.5 backdrop-blur-xl"
        style={{
          backgroundColor: alpha(theme.surfaceColor || '#14171F', 'D9'),
          borderColor: alpha(accent, '59'),
          color: text,
          maxWidth: 'calc(100vw - 28px)',
          boxShadow: `0 10px 34px ${alpha(accent, '3D')}, 0 2px 10px rgba(0,0,0,0.45)`,
        }}
      >
        <div className="flex items-center justify-between gap-0.5 px-0.5">
        <button
          type="button"
          aria-label="Previous chapter"
          data-testid="tts-prev-chapter"
          onClick={narrator.prevChapter}
          className={iconBtn}
        >
          <SkipBack className="h-4 w-4" />
        </button>
        <button
          type="button"
          aria-label="Previous sentence"
          data-testid="tts-prev-paragraph"
          onClick={narrator.prevParagraph}
          className={iconBtn}
        >
          <ChevronLeft className="h-5 w-5" />
        </button>

        <button
          type="button"
          aria-label={narrator.isPlaying ? 'Pause narration' : 'Play narration'}
          data-testid="tts-play-pause"
          onClick={narrator.toggle}
          className="mx-0.5 flex h-10 w-10 items-center justify-center rounded-full shadow-md"
          style={{ backgroundColor: alpha(accent, 'F0'), color: theme.isDark ? '#06131F' : '#04121B' }}
        >
          {narrator.isPlaying ? <Pause className="h-4.5 w-4.5" /> : <Play className="h-4.5 w-4.5 ml-0.5" />}
        </button>

        <button
          type="button"
          aria-label="Next sentence"
          data-testid="tts-next-paragraph"
          onClick={narrator.nextParagraph}
          className={iconBtn}
        >
          <ChevronRight className="h-5 w-5" />
        </button>
        <button
          type="button"
          aria-label="Next chapter"
          data-testid="tts-next-chapter"
          onClick={narrator.nextChapter}
          className={iconBtn}
        >
          <SkipForward className="h-4 w-4" />
        </button>

        </div>

        <div
          className="flex items-center justify-between gap-1 rounded-full px-1 py-0.5"
          style={{ backgroundColor: alpha(text, '0F') }}
        >
        <button
          type="button"
          aria-label={`Playback speed ${speedLabel}`}
          data-testid="tts-speed-btn"
          onClick={() => setOpenPopover((p) => (p === 'speed' ? 'none' : 'speed'))}
          className="flex h-8 items-center gap-1 rounded-full px-2 font-mono text-[11px] tabular-nums"
          style={{
            backgroundColor: openPopover === 'speed' ? alpha(accent, '33') : 'transparent',
            color: openPopover === 'speed' ? accent : text,
          }}
        >
          <Gauge className="h-3.5 w-3.5" />
          {speedLabel}
        </button>

        <button
          type="button"
          aria-label={narrator.sleep.mode === 'off' ? 'Sleep timer' : `Sleep timer ${sleepLabel}`}
          data-testid="tts-sleep-btn"
          onClick={() => setOpenPopover((p) => (p === 'sleep' ? 'none' : 'sleep'))}
          className="flex h-8 items-center gap-0.5 rounded-full px-2 text-[11px] font-semibold"
          style={{
            backgroundColor: openPopover === 'sleep' ? alpha(accent, '33') : 'transparent',
            color: narrator.sleep.mode === 'off' ? text : accent,
          }}
        >
          <Moon className="h-3.5 w-3.5" />
          {narrator.sleep.mode !== 'off' && sleepLabel}
        </button>

        <button
          type="button"
          aria-label="Open TTS settings"
          data-testid="tts-panel-settings-btn"
          onClick={onOpenTtsSettings}
          className={iconBtn}
        >
          <Settings2 className="h-3.5 w-3.5" />
        </button>

        <button
          type="button"
          aria-label="Collapse player"
          data-testid="tts-collapse-btn"
          onClick={() => {
            setExpanded(false);
            setOpenPopover('none');
          }}
          className="flex h-8 w-8 items-center justify-center rounded-full"
        >
          <ChevronRight className="h-4 w-4" style={{ transform: 'rotate(90deg)' }} />
        </button>
        </div>
      </div>
    </div>
  );
};
