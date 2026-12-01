/**
 * Bridge to the BookFlow Android shell (see `.github/workflows/release-apk.yml`,
 * which generates `MainActivity.java` and `SystemBarsPlugin.java`).
 *
 * The web build has no `window.Capacitor`, so every helper here is a no-op in a
 * browser and the app keeps working exactly as before.
 */

export interface SystemBarInsets {
  top: number;
  right: number;
  bottom: number;
  left: number;
}

interface SystemBarsBridge {
  setImmersive: (options: { enabled: boolean }) => Promise<Partial<SystemBarInsets> | undefined>;
  getInsets: () => Promise<Partial<SystemBarInsets> | undefined>;
}

interface CapacitorGlobal {
  isNativePlatform?: () => boolean;
  Plugins?: Record<string, unknown>;
}

declare global {
  interface Window {
    Capacitor?: CapacitorGlobal;
  }
}

function readBridge(): SystemBarsBridge | null {
  if (typeof window === 'undefined') return null;
  const cap = window.Capacitor;
  if (!cap || typeof cap.isNativePlatform !== 'function' || !cap.isNativePlatform()) return null;
  const plugin = cap.Plugins?.SystemBars as Partial<SystemBarsBridge> | undefined;
  if (!plugin || typeof plugin.setImmersive !== 'function') return null;
  return plugin as SystemBarsBridge;
}

/** True only inside the Android APK that ships the SystemBars plugin. */
export function isNativeShell(): boolean {
  return readBridge() !== null;
}

function applyInsetsToCssVars(insets: Partial<SystemBarInsets> | undefined): void {
  if (!insets || typeof document === 'undefined') return;
  const root = document.documentElement;
  const set = (name: string, value: unknown) => {
    if (typeof value !== 'number' || !Number.isFinite(value)) return;
    root.style.setProperty(name, `${Math.max(0, Math.round(value))}px`);
  };
  set('--bf-nav-inset-top', insets.top);
  set('--bf-nav-inset-right', insets.right);
  set('--bf-nav-inset-bottom', insets.bottom);
  set('--bf-nav-inset-left', insets.left);
}

/**
 * Hide (reading) or reveal (reader chrome visible) the Android status and
 * navigation bars, and publish the resulting insets so the layout can stay
 * clear of the navigation bar.
 */
export async function setNativeImmersive(enabled: boolean): Promise<void> {
  const bridge = readBridge();
  if (!bridge) return;
  try {
    applyInsetsToCssVars(await bridge.setImmersive({ enabled }));
  } catch {
    // Shell without the plugin: leave the windowed layout untouched.
  }
}

/** Refresh the published insets without changing bar visibility (rotation, resize). */
export async function refreshNativeInsets(): Promise<void> {
  const bridge = readBridge();
  if (!bridge || typeof bridge.getInsets !== 'function') return;
  try {
    applyInsetsToCssVars(await bridge.getInsets());
  } catch {
    // Keep the CSS env() fallbacks.
  }
}
