export interface CurlGeometry {
  direction: 'next' | 'prev';
  progress: number; // 0..1
  topFoldX: number; // percentage 0..100
  bottomFoldX: number; // percentage 0..100
  flapOuterTopX: number; // percentage 0..100
  flapOuterBottomX: number; // percentage 0..100
  frontClipPath: string;
  flapClipPath: string;
  revealedClipPath: string;
  shadowXPercent: number;
  shadowAngleDeg: number;
  flapWidthPercent: number;
  shadowOpacity: number;
}

function clamp(val: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, val));
}

/**
 * Computes realistic cylindrical + corner-tilted page curl geometry
 * driven directly by finger drag progress (0..1) and vertical touch ratio (0..1).
 */
export function computePageCurlGeometry(
  direction: 'next' | 'prev',
  rawProgress: number,
  fingerYRatio = 0.5
): CurlGeometry {
  const p = clamp(rawProgress, 0, 1);
  const yRatio = clamp(fingerYRatio, 0.05, 0.95);

  // Tapered tilt envelope peaks mid-turn and settles straight at boundaries (0 and 1)
  const envelope = Math.sin(Math.PI * p);
  const tilt = (yRatio - 0.5) * 34 * envelope;

  // Spine crease line from top (y=0) to bottom (y=100%)
  const baseFoldX = direction === 'next' ? (1 - p) * 100 : p * 100;
  const topFoldX = clamp(baseFoldX + tilt, 0, 100);
  const bottomFoldX = clamp(baseFoldX - tilt, 0, 100);

  // Curled flap width grows rapidly at start, peaks ~28% mid-turn, tapers cleanly at end
  const flapWidthPercent = clamp(Math.sin(Math.PI * Math.pow(p, 0.72)) * 28, 0, 32);

  // Outer curled paper edge sits to the left of the crease (for 'next') or right of the crease (for 'prev')
  const flapOffset = direction === 'next' ? -flapWidthPercent : flapWidthPercent;
  const flapOuterTopX = clamp(topFoldX + flapOffset, 0, 100);
  const flapOuterBottomX = clamp(bottomFoldX + flapOffset, 0, 100);

  const frontClipPath =
    direction === 'next'
      ? `polygon(0% 0%, ${topFoldX.toFixed(2)}% 0%, ${bottomFoldX.toFixed(2)}% 100%, 0% 100%)`
      : `polygon(${topFoldX.toFixed(2)}% 0%, 100% 0%, 100% 100%, ${bottomFoldX.toFixed(2)}% 100%)`;

  const revealedClipPath =
    direction === 'next'
      ? `polygon(${topFoldX.toFixed(2)}% 0%, 100% 0%, 100% 100%, ${bottomFoldX.toFixed(2)}% 100%)`
      : `polygon(0% 0%, ${topFoldX.toFixed(2)}% 0%, ${bottomFoldX.toFixed(2)}% 100%, 0% 100%)`;

  const flapClipPath =
    direction === 'next'
      ? `polygon(${flapOuterTopX.toFixed(2)}% 0%, ${topFoldX.toFixed(2)}% 0%, ${bottomFoldX.toFixed(2)}% 100%, ${flapOuterBottomX.toFixed(2)}% 100%)`
      : `polygon(${topFoldX.toFixed(2)}% 0%, ${flapOuterTopX.toFixed(2)}% 0%, ${flapOuterBottomX.toFixed(2)}% 100%, ${bottomFoldX.toFixed(2)}% 100%)`;

  const dx = bottomFoldX - topFoldX;
  const shadowAngleDeg = Math.atan2(dx, 100) * (180 / Math.PI) * -1;
  const shadowXPercent = (topFoldX + bottomFoldX) / 2;
  const shadowOpacity = clamp(envelope * 1.15, 0, 0.92);

  return {
    direction,
    progress: p,
    topFoldX,
    bottomFoldX,
    flapOuterTopX,
    flapOuterBottomX,
    frontClipPath,
    flapClipPath,
    revealedClipPath,
    shadowXPercent,
    shadowAngleDeg,
    flapWidthPercent,
    shadowOpacity,
  };
}

/**
 * Determines whether a dragged page turn should commit to the target page or spring back
 * based on drag distance progress (0..1) and horizontal release velocity (px/ms).
 */
export function shouldCommitPageTurn(
  progress: number,
  velocityPxPerMs: number,
  direction: 'next' | 'prev'
): boolean {
  const directionalVelocity = direction === 'next' ? -velocityPxPerMs : velocityPxPerMs;
  if (directionalVelocity >= 0.35) return true;
  if (directionalVelocity <= -0.35) return false;
  return progress >= 0.3;
}
