export interface PullStateUpdate {
  direction: 'prev' | 'next' | null;
  distance: number;
  progress: number; // 0..1
  anchorY: number | null;
}

/**
 * Computes anchored vertical overscroll distance & normalized progress (0..1).
 * Tracks finger 1:1 as user pulls into overscroll AND unfills cleanly when easing back.
 */
export function computeVerticalPull(params: {
  atTop: boolean;
  atBottom: boolean;
  currentY: number;
  anchorY: number | null;
  currentDirection: 'prev' | 'next' | null;
  threshold: number;
  maxDistance?: number;
  resistance?: number;
}): PullStateUpdate {
  const {
    atTop,
    atBottom,
    currentY,
    anchorY,
    currentDirection,
    threshold,
    maxDistance = 120,
    resistance = 0.65,
  } = params;

  // Continue active pull until user eases completely back past anchorY
  if (currentDirection === 'prev' && anchorY !== null) {
    const rawDelta = currentY - anchorY;
    if (rawDelta <= 0) {
      return { direction: null, distance: 0, progress: 0, anchorY: null };
    }
    const distance = Math.min(maxDistance, rawDelta * resistance);
    return {
      direction: 'prev',
      distance,
      progress: Math.min(1, distance / threshold),
      anchorY,
    };
  }

  if (currentDirection === 'next' && anchorY !== null) {
    const rawDelta = anchorY - currentY;
    if (rawDelta <= 0) {
      return { direction: null, distance: 0, progress: 0, anchorY: null };
    }
    const distance = Math.min(maxDistance, rawDelta * resistance);
    return {
      direction: 'next',
      distance,
      progress: Math.min(1, distance / threshold),
      anchorY,
    };
  }

  // Not yet overscrolling: anchor when reaching boundary
  if (anchorY === null) {
    if (atTop || atBottom) {
      return { direction: null, distance: 0, progress: 0, anchorY: currentY };
    }
    return { direction: null, distance: 0, progress: 0, anchorY: null };
  }

  const dy = currentY - anchorY;
  if (atBottom && dy < -6) {
    const distance = Math.min(maxDistance, Math.abs(dy) * resistance);
    return {
      direction: 'next',
      distance,
      progress: Math.min(1, distance / threshold),
      anchorY,
    };
  }

  if (atTop && dy > 6) {
    const distance = Math.min(maxDistance, dy * resistance);
    return {
      direction: 'prev',
      distance,
      progress: Math.min(1, distance / threshold),
      anchorY,
    };
  }

  // Re-anchor if user scrolled into boundary in the opposite direction
  if (!atTop && !atBottom) {
    return { direction: null, distance: 0, progress: 0, anchorY: null };
  }

  return { direction: null, distance: 0, progress: 0, anchorY };
}
