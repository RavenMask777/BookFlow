import React, { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import {
  clampFontSizeInt,
  fontSizeFromScrollTop,
  scrollTopForFontSize,
} from '../utils/readerFeatures';

interface FontSizeScrollWheelProps {
  value: number;
  min?: number;
  max?: number;
  onChange: (nextSize: number) => void;
}

const ITEM_HEIGHT = 32;

export const FontSizeScrollWheel: React.FC<FontSizeScrollWheelProps> = ({
  value,
  min = 10,
  max = 36,
  onChange,
}) => {
  const clampedValue = clampFontSizeInt(value, min, max);
  const [previewValue, setPreviewValue] = useState(clampedValue);
  const scrollRef = useRef<HTMLDivElement>(null);
  const lastPropValueRef = useRef<number>(clampedValue);
  const commitTimerRef = useRef<number | null>(null);
  const rafRef = useRef<number | null>(null);
  const draggingRef = useRef<{ active: boolean; startY: number; startTop: number; moved: boolean }>({
    active: false,
    startY: 0,
    startTop: 0,
    moved: false,
  });

  const sizes = useMemo(() => {
    const arr: number[] = [];
    for (let s = min; s <= max; s++) arr.push(s);
    return arr;
  }, [min, max]);

  useLayoutEffect(() => {
    const el = scrollRef.current;
    if (!el) return;
    el.scrollTop = scrollTopForFontSize(clampedValue, ITEM_HEIGHT, min, max);
    setPreviewValue(clampedValue);
    lastPropValueRef.current = clampedValue;
    // Run once on initial mount
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    setPreviewValue(clampedValue);
    if (lastPropValueRef.current === clampedValue) return;
    lastPropValueRef.current = clampedValue;
    const el = scrollRef.current;
    if (!el) return;
    const targetTop = scrollTopForFontSize(clampedValue, ITEM_HEIGHT, min, max);
    if (Math.abs(el.scrollTop - targetTop) > ITEM_HEIGHT * 0.35) {
      el.scrollTo({ top: targetTop, behavior: 'smooth' });
    }
  }, [clampedValue, min, max]);

  useEffect(() => {
    return () => {
      if (commitTimerRef.current !== null) window.clearTimeout(commitTimerRef.current);
      if (rafRef.current !== null) window.cancelAnimationFrame(rafRef.current);
    };
  }, []);

  const commitSize = (nextSize: number, smoothScroll: boolean) => {
    const clamped = clampFontSizeInt(nextSize, min, max);
    if (commitTimerRef.current !== null) {
      window.clearTimeout(commitTimerRef.current);
      commitTimerRef.current = null;
    }
    setPreviewValue(clamped);
    lastPropValueRef.current = clamped;
    const el = scrollRef.current;
    if (el && smoothScroll) {
      const targetTop = scrollTopForFontSize(clamped, ITEM_HEIGHT, min, max);
      el.scrollTo({ top: targetTop, behavior: 'smooth' });
    }
    if (clamped !== clampedValue) {
      onChange(clamped);
    }
  };

  const handleScroll = () => {
    const el = scrollRef.current;
    if (!el) return;

    if (rafRef.current === null) {
      rafRef.current = window.requestAnimationFrame(() => {
        rafRef.current = null;
        if (!scrollRef.current) return;
        const liveSize = fontSizeFromScrollTop(scrollRef.current.scrollTop, ITEM_HEIGHT, min, max);
        setPreviewValue(liveSize);
      });
    }

    if (commitTimerRef.current !== null) {
      window.clearTimeout(commitTimerRef.current);
    }
    commitTimerRef.current = window.setTimeout(() => {
      commitTimerRef.current = null;
      if (!scrollRef.current) return;
      const snapped = fontSizeFromScrollTop(scrollRef.current.scrollTop, ITEM_HEIGHT, min, max);
      const exactTop = scrollTopForFontSize(snapped, ITEM_HEIGHT, min, max);
      if (Math.abs(scrollRef.current.scrollTop - exactTop) > 1.5) {
        scrollRef.current.scrollTo({ top: exactTop, behavior: 'smooth' });
      }
      setPreviewValue(snapped);
      lastPropValueRef.current = snapped;
      if (snapped !== clampedValue) {
        onChange(snapped);
      }
    }, 95);
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.pointerType === 'touch') return; // Native touch scrolling is already smooth
    const el = scrollRef.current;
    if (!el) return;
    draggingRef.current = {
      active: true,
      startY: e.clientY,
      startTop: el.scrollTop,
      moved: false,
    };
    el.setPointerCapture?.(e.pointerId);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingRef.current.active || !scrollRef.current) return;
    const dy = e.clientY - draggingRef.current.startY;
    if (Math.abs(dy) > 3) draggingRef.current.moved = true;
    scrollRef.current.scrollTop = draggingRef.current.startTop - dy;
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!draggingRef.current.active) return;
    draggingRef.current.active = false;
    scrollRef.current?.releasePointerCapture?.(e.pointerId);
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'ArrowUp') {
      e.preventDefault();
      commitSize(clampedValue - 1, true);
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      commitSize(clampedValue + 1, true);
    } else if (e.key === 'Home') {
      e.preventDefault();
      commitSize(min, true);
    } else if (e.key === 'End') {
      e.preventDefault();
      commitSize(max, true);
    }
  };

  return (
    <div className="relative w-24 shrink-0 select-none">
      {/* Crisp Moon+ style blue selection horizontal lines framing active integer */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-2 top-8 h-8 border-y-2 border-[var(--ui-primary)] z-10"
      />
      {/* Top & bottom soft fades */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 h-7 bg-gradient-to-b from-[var(--ui-surface-input)] via-[var(--ui-surface-input)]/70 to-transparent rounded-t-xl z-10"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 bottom-0 h-7 bg-gradient-to-t from-[var(--ui-surface-input)] via-[var(--ui-surface-input)]/70 to-transparent rounded-b-xl z-10"
      />

      <div
        ref={scrollRef}
        data-testid="font-size-scroll-wheel"
        role="listbox"
        tabIndex={0}
        aria-label="Scrollable font size picker"
        onScroll={handleScroll}
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onKeyDown={handleKeyDown}
        className="h-24 w-full overflow-y-auto snap-y snap-mandatory bf-no-scrollbar overscroll-contain touch-pan-y cursor-grab active:cursor-grabbing rounded-xl bf-ui-input border focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--ui-primary)]"
      >
        <div className="h-8 shrink-0" aria-hidden="true" />
        {sizes.map((sz) => {
          const isSelected = sz === previewValue;
          return (
            <button
              key={sz}
              type="button"
              role="option"
              aria-selected={sz === clampedValue}
              data-testid={`font-size-option-${sz}`}
              onClick={(e) => {
                if (draggingRef.current.moved) return;
                e.currentTarget.blur();
                commitSize(sz, true);
              }}
              className={`snap-center h-8 w-full flex items-center justify-center font-mono tabular-nums transition-transform duration-100 ${
                isSelected
                  ? 'text-[15px] font-bold bf-ui-text scale-105'
                  : 'text-xs bf-ui-muted opacity-55 hover:opacity-95'
              }`}
            >
              {sz}
            </button>
          );
        })}
        <div className="h-8 shrink-0" aria-hidden="true" />
      </div>
    </div>
  );
};
