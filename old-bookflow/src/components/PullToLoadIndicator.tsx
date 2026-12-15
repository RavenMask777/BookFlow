import React from 'react';

interface PullToLoadIndicatorProps {
  direction: 'prev' | 'next';
  pullDistance: number;
  threshold: number;
  isLoading: boolean;
  hasTargetChapter: boolean;
  accentColor: string;
  textColor: string;
}

export const PullToLoadIndicator: React.FC<PullToLoadIndicatorProps> = ({
  direction,
  pullDistance,
  threshold,
  isLoading,
  hasTargetChapter,
  accentColor,
  textColor,
}) => {
  if (!hasTargetChapter || (pullDistance <= 4 && !isLoading)) {
    return null;
  }

  const progress = Math.min(1, Math.max(0, pullDistance / threshold));
  const ready = progress >= 1;
  const radius = 11;
  const circumference = 2 * Math.PI * radius;
  const strokeDashoffset = circumference * (1 - progress);

  return (
    <div
      data-testid="pull-loading-ring"
      data-direction={direction}
      data-progress={progress.toFixed(2)}
      role="progressbar"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={Math.round(progress * 100)}
      aria-label={direction === 'next' ? 'Loading next chapter' : 'Loading previous chapter'}
      className={`pointer-events-none select-none absolute left-1/2 -translate-x-1/2 z-20 flex items-center justify-center ${
        direction === 'prev' ? 'top-4' : 'bottom-4'
      }`}
      style={{
        opacity: isLoading ? 1 : Math.min(1, 0.25 + progress * 0.75),
      }}
    >
      <svg
        className={`h-7 w-7 ${isLoading ? 'animate-spin' : '-rotate-90'}`}
        viewBox="0 0 28 28"
        style={{
          transform: isLoading ? undefined : `scale(${(0.84 + progress * 0.16).toFixed(3)})`,
        }}
      >
        <circle
          cx="14"
          cy="14"
          r={radius}
          fill="none"
          stroke={textColor}
          strokeOpacity={0.2}
          strokeWidth="2.4"
        />
        <circle
          cx="14"
          cy="14"
          r={radius}
          fill="none"
          stroke={ready || isLoading ? accentColor : textColor}
          strokeOpacity={ready || isLoading ? 1 : 0.85}
          strokeWidth="2.4"
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={isLoading ? circumference * 0.28 : strokeDashoffset}
        />
      </svg>
    </div>
  );
};
