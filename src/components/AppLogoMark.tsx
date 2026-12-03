import React from 'react';

interface AppLogoMarkProps {
  className?: string;
}

/**
 * Minimalist monoline origami boat + twin waves + birds mark derived from the
 * BookFlow icon reference. Inherits `currentColor` so it adapts cleanly to any
 * light, dark, or custom UI color scheme.
 */
export const AppLogoMark: React.FC<AppLogoMarkProps> = ({ className = 'h-6 w-6' }) => (
  <svg
    viewBox="0 0 64 64"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    className={className}
    aria-hidden="true"
  >
    {/* Origami paper boat / open-book sailboat */}
    <path
      d="M13 28L21 36.75M13 28L23.75 32.25L31 18.5L38.5 31.25L48.75 23M13 28L30.5 38M31 18.5L30.5 38M30.5 38L51 24.75L43.5 37.25"
      stroke="currentColor"
      strokeWidth={2.05}
      strokeLinecap="round"
      strokeLinejoin="round"
    />
    {/* Upper cradling wave */}
    <path
      d="M5.5 37.25C13.5 33.5 22 39.75 32 39.75C42 39.75 50.5 34.25 58.5 37"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      opacity={0.74}
    />
    {/* Lower flowing wave */}
    <path
      d="M5.5 43C16.5 37.25 24.75 44.75 34.75 43.75C44.5 42.75 51.75 38.5 58.5 41.5"
      stroke="currentColor"
      strokeWidth={2.05}
      strokeLinecap="round"
    />
    {/* Subtle curved water ripples */}
    <path
      d="M22.75 48Q32 47 41.25 48"
      stroke="currentColor"
      strokeWidth={1.65}
      strokeLinecap="round"
      opacity={0.44}
    />
    {/* Minimalist twin birds */}
    <path
      d="M44.25 14.25Q47 12.75 48.75 15Q51.25 11.75 55 12.5"
      stroke="currentColor"
      strokeWidth={1.65}
      strokeLinecap="round"
      strokeLinejoin="round"
      opacity={0.82}
    />
    <path
      d="M39.25 18Q41.5 16.85 43 18.75Q45.25 16.1 48 16.75"
      stroke="currentColor"
      strokeWidth={1.5}
      strokeLinecap="round"
      strokeLinejoin="round"
      opacity={0.66}
    />
  </svg>
);
