import { useCallback, useEffect, useRef } from 'react';
import {
  isNativeShell,
  setNativeBarsStyle,
  setNativeBarsVisibility,
  SystemBarsVisibility,
} from '../utils/systemBars';

/**
 * Ties the Android system bars to whatever the current screen wants.
 *
 * Outside the APK this does nothing at all — a browser page cannot show or hide
 * the phone's system bars, so the web build relies on the rules in
 * `useFullscreen` instead.
 */
export function useSystemBars() {
  const native = isNativeShell();
  const desiredVisibilityRef = useRef<SystemBarsVisibility | null>(null);
  const lastAppliedLight = useRef<boolean | null>(null);

  const setBarsVisibility = useCallback(
    (visibility: SystemBarsVisibility) => {
      if (!native) return;
      desiredVisibilityRef.current = visibility;
      void setNativeBarsVisibility(visibility);
    },
    [native]
  );

  const setBarsHidden = useCallback(
    (hidden: boolean) => {
      setBarsVisibility({ hideStatusBar: hidden, hideNavigationBar: hidden });
    },
    [setBarsVisibility]
  );

  const setBarsStyle = useCallback(
    (isLightSurface: boolean) => {
      if (!native || lastAppliedLight.current === isLightSurface) return;
      lastAppliedLight.current = isLightSurface;
      void setNativeBarsStyle(isLightSurface);
    },
    [native]
  );

  // Re-apply desired bars visibility when app resumes/regains focus (e.g. after Android shade pull)
  useEffect(() => {
    if (!native || typeof window === 'undefined' || typeof document === 'undefined') return;
    const resync = () => {
      if (document.visibilityState === 'visible' && desiredVisibilityRef.current) {
        void setNativeBarsVisibility(desiredVisibilityRef.current);
      }
    };
    window.addEventListener('focus', resync);
    document.addEventListener('visibilitychange', resync);
    return () => {
      window.removeEventListener('focus', resync);
      document.removeEventListener('visibilitychange', resync);
    };
  }, [native]);

  return { isNativeShell: native, setBarsVisibility, setBarsHidden, setBarsStyle };
}
