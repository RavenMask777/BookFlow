import { useCallback, useRef } from 'react';
import { isNativeShell, setNativeBarsHidden } from '../utils/systemBars';

/**
 * Ties the Android system bars to whatever the current screen wants.
 *
 * Outside the APK this does nothing at all — a browser page cannot show or hide
 * the phone's system bars, so the web build relies on the rules in
 * `useFullscreen` instead.
 */
export function useSystemBars() {
  const native = isNativeShell();
  const lastApplied = useRef<boolean | null>(null);

  const setBarsHidden = useCallback(
    (hidden: boolean) => {
      if (!native || lastApplied.current === hidden) return;
      lastApplied.current = hidden;
      void setNativeBarsHidden(hidden);
    },
    [native]
  );

  return { isNativeShell: native, setBarsHidden };
}
