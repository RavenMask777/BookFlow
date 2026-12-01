import { useCallback, useEffect, useRef } from 'react';
import { isNativeShell, refreshNativeInsets, setNativeImmersive } from '../utils/systemBars';

/**
 * Ties the Android system bars to whatever the current screen wants.
 *
 * Outside the APK this does nothing at all — a browser page cannot show or hide
 * the phone's system bars, so the web build relies on the fullscreen rules in
 * `useFullscreen` instead.
 */
export function useSystemBars() {
  const native = isNativeShell();
  const lastApplied = useRef<boolean | null>(null);

  useEffect(() => {
    if (!native) return;
    void refreshNativeInsets();
    const onResize = () => void refreshNativeInsets();
    window.addEventListener('resize', onResize);
    window.addEventListener('orientationchange', onResize);
    return () => {
      window.removeEventListener('resize', onResize);
      window.removeEventListener('orientationchange', onResize);
    };
  }, [native]);

  const setImmersive = useCallback(
    (enabled: boolean) => {
      if (!native || lastApplied.current === enabled) return;
      lastApplied.current = enabled;
      void setNativeImmersive(enabled);
    },
    [native]
  );

  return { isNativeShell: native, setImmersive };
}
