import { useCallback, useEffect, useState } from 'react';
import { isNativeShell } from '../utils/systemBars';

/**
 * How much room the OS reserves at the bottom of the viewport for its own
 * navigation bar (back / home / recents buttons, or the gesture pill).
 *
 * A web page cannot ask Android whether the user chose button or gesture
 * navigation, so this reads the safe-area inset instead. It is 0 on desktop and
 * on phones where the browser has already inset the page, and non-zero when the
 * page is drawing edge-to-edge underneath a real system bar.
 */
export function measureBottomSystemInset(): number {
  if (typeof document === 'undefined' || !document.body) return 0;
  const probe = document.createElement('div');
  probe.setAttribute('aria-hidden', 'true');
  probe.style.cssText =
    'position:fixed;left:0;bottom:0;width:0;height:0;visibility:hidden;pointer-events:none;' +
    'padding-bottom:env(safe-area-inset-bottom,0px);';
  document.body.appendChild(probe);
  const inset = Math.round(probe.getBoundingClientRect().height);
  probe.remove();
  return Number.isFinite(inset) ? inset : 0;
}

/** True when the browser can actually put an element fullscreen (false on iOS Safari). */
export function supportsElementFullscreen(): boolean {
  if (typeof document === 'undefined') return false;
  if (typeof document.fullscreenEnabled === 'boolean') return document.fullscreenEnabled;
  return typeof document.documentElement?.requestFullscreen === 'function';
}

/** A reserved strip this tall at the bottom is a real navigation bar, not a rounding artefact. */
export const NAV_BAR_MIN_INSET_PX = 20;

export function shouldAllowElementFullscreen(options: {
  supportsFullscreen: boolean;
  bottomInsetPx: number;
  nativeShell: boolean;
}): boolean {
  if (options.nativeShell || !options.supportsFullscreen) return false;
  return options.bottomInsetPx < NAV_BAR_MIN_INSET_PX;
}

export function useFullscreen(targetRef: React.RefObject<HTMLElement | null>) {
  const [isFullscreen, setIsFullscreen] = useState(false);
  const [hasSystemNavigationBar, setHasSystemNavigationBar] = useState(false);
  const [canFullscreen, setCanFullscreen] = useState(false);

  useEffect(() => {
    const onChange = () => {
      setIsFullscreen(Boolean(document.fullscreenElement));
    };
    document.addEventListener('fullscreenchange', onChange);
    return () => document.removeEventListener('fullscreenchange', onChange);
  }, []);

  // Re-check on resize/rotation: the inset changes when the navigation bar
  // appears, disappears or the device is rotated.
  useEffect(() => {
    const measure = () => {
      const bottomInsetPx = measureBottomSystemInset();
      const hasNavBar = bottomInsetPx >= NAV_BAR_MIN_INSET_PX;
      setHasSystemNavigationBar(hasNavBar);
      setCanFullscreen(
        shouldAllowElementFullscreen({
          supportsFullscreen: supportsElementFullscreen(),
          bottomInsetPx,
          nativeShell: isNativeShell(),
        })
      );
    };
    measure();
    window.addEventListener('resize', measure);
    window.addEventListener('orientationchange', measure);
    return () => {
      window.removeEventListener('resize', measure);
      window.removeEventListener('orientationchange', measure);
    };
  }, []);

  const enterFullscreen = useCallback(async () => {
    // Never cover a system navigation bar the user relies on to leave the app.
    if (!canFullscreen) return;
    const el = targetRef.current || document.documentElement;
    if (!document.fullscreenElement && el?.requestFullscreen) {
      try {
        await el.requestFullscreen();
      } catch {
        // Browser may block fullscreen without direct user gesture
      }
    }
  }, [targetRef, canFullscreen]);

  const exitFullscreen = useCallback(async () => {
    if (document.fullscreenElement && document.exitFullscreen) {
      try {
        await document.exitFullscreen();
      } catch {
        // Ignore exit failures
      }
    }
  }, []);

  const toggleFullscreen = useCallback(async () => {
    if (document.fullscreenElement) {
      await exitFullscreen();
    } else {
      await enterFullscreen();
    }
  }, [enterFullscreen, exitFullscreen]);

  // Leave fullscreen if a navigation bar shows up while we are already in it.
  useEffect(() => {
    if (!canFullscreen && document.fullscreenElement) {
      void exitFullscreen();
    }
  }, [canFullscreen, exitFullscreen]);

  return {
    isFullscreen,
    /** False when a system navigation bar is present, or the browser cannot go fullscreen. */
    canFullscreen,
    hasSystemNavigationBar,
    enterFullscreen,
    exitFullscreen,
    toggleFullscreen,
  };
}
