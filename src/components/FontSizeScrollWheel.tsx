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
  const lastCommittedRef = useRef<number>(clampedValue);
  const ignoreScrollUntilRef = useRef<number>(0);
  const commitTimerRef = useRef<number | null>(null);
  const didMountRef = useRef(false);

  const sizes = useMemo(() => {
    const arr: number[] = [];
    for (let s = min; s <= max; s++) arr.push(s);
    return arr;
  }, [min, max]);

  useLayoutEffect(() => {
    const el = scrollRef.current;
    if (!el || didMountRef.current) return;
    didMountRef.current = true;
    const targetTop = scrollTopForFontSize(clampedValue, ITEM_HEIGHT, min, max);
    ignoreScrollUntilRef.current = Date.now() + 120;
    el.scrollTop = targetTop;
    setPreviewValue(clampedValue);
    lastCommittedRef.current = clampedValue;
  }, [clampedValue, min, max]);

  useEffect(() => {
    setPreviewValue(clampedValue);
    if (lastCommittedRef.current === clampedValue) return;
    lastCommittedRef.current = clampedValue;
    const el = scrollRef.current;
    if (!el) return;
    const targetTop = scrollTopForFontSize(clampedValue, ITEM_HEIGHT, min, max);
    if (Math.abs(el.scrollTop - targetTop) > 1) {
      ignoreScrollUntilRef.current = Date.now() + 360;
      el.scrollTo({ top: targetTop, behavior: 'smooth' });
    }
  }, [clampedValue, min, max]);

  useEffect(() => {
    return () => {
      if (commitTimerRef.current !== null) {
        window.clearTimeout(commitTimerRef.current);
      }
    };
  }, []);

  const commitSize = (nextSize: number, smoothScroll: boolean) => {
    const clamped = clampFontSizeInt(nextSize, min, max);
    if (commitTimerRef.current !== null) {
      window.clearTimeout(commitTimerRef.current);
      commitTimerRef.current = null;
    }
    setPreviewValue(clamped);
    lastCommittedRef.current = clamped;
    const el = scrollRef.current;
    if (el && smoothScroll) {
      const targetTop = scrollTopForFontSize(clamped, ITEM_HEIGHT, min, max);
      ignoreScrollUntilRef.current = Date.now() + 360;
      el.scrollTo({ top: targetTop, behavior: 'smooth' });
    }
    if (clamped !== clampedValue) {
      onChange(clamped);
    }
  };

  const handleScroll = () => {
    const el = scrollRef.current;
    if (!el) return;
    if (Date.now() < ignoreScrollUntilRef.current) return;

    const snapped = fontSizeFromScrollTop(el.scrollTop, ITEM_HEIGHT, min, max);
    setPreviewValue(snapped);

    if (commitTimerRef.current !== null) {
      window.clearTimeout(commitTimerRef.current);
    }
    commitTimerRef.current = window.setTimeout(() => {
      commitTimerRef.current = null;
      lastCommittedRef.current = snapped;
      if (snapped !== clampedValue) {
        onChange(snapped);
      }
    }, 90);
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
    <div className="relative w-20 shrink-0 select-none">
      {/* Center active selection reticle */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-1.5 top-8 h-8 border-y border-[var(--ui-primary)] rounded-sm z-10"
      />
      {/* Top & bottom soft fades */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 h-6 bg-gradient-to-b from-[var(--ui-surface-input)] to-transparent rounded-t-xl z-10 opacity-85"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 bottom-0 h-6 bg-gradient-to-t from-[var(--ui-surface-input)] to-transparent rounded-b-xl z-10 opacity-85"
      />

      <div
        ref={scrollRef}
        data-testid="font-size-scroll-wheel"
        role="listbox"
        tabIndex={0}
        aria-label="Scrollable font size picker"
        onScroll={handleScroll}
        onKeyDown={handleKeyDown}
        className="h-24 w-full overflow-y-auto snap-y snap-mandatory bf-no-scrollbar overscroll-contain touch-pan-y rounded-xl bf-ui-input border focus:outline-none focus-visible:ring-2 focus-visible:ring-[var(--ui-primary)]"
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
                e.currentTarget.blur();
                commitSize(sz, true);
              }}
              className={`snap-center h-8 w-full flex items-center justify-center font-mono tabular-nums transition-all ${
                isSelected
                  ? 'text-sm font-bold bf-ui-text scale-105'
                  : 'text-xs bf-ui-muted opacity-65 hover:opacity-100'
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
