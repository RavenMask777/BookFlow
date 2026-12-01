/**
 * Android system bars, driven through Capacitor 9's built-in `SystemBars` plugin.
 *
 * Do not add a custom Capacitor plugin called `SystemBars`: Capacitor already
 * ships one under that name, and a second registration fights its window-insets
 * handling (that combination crashed the APK).
 *
 * The built-in plugin also keeps page content clear of the bars on its own, so
 * nothing here needs to measure or publish insets.
 */

interface SystemBarsPlugin {
  hide: (options: { bar: string }) => Promise<void>;
  show: (options: { bar: string }) => Promise<void>;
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

/** An empty bar name means "both the status bar and the navigation bar". */
const BOTH_BARS = '';

function readPlugin(): SystemBarsPlugin | null {
  if (typeof window === 'undefined') return null;
  const cap = window.Capacitor;
  if (!cap || typeof cap.isNativePlatform !== 'function' || !cap.isNativePlatform()) return null;
  const plugin = cap.Plugins?.SystemBars as Partial<SystemBarsPlugin> | undefined;
  if (!plugin || typeof plugin.hide !== 'function' || typeof plugin.show !== 'function') return null;
  return plugin as SystemBarsPlugin;
}

/** True only inside the Android APK. */
export function isNativeShell(): boolean {
  return readPlugin() !== null;
}

/** Hide both system bars (reading) or bring them back (reader chrome visible). */
export async function setNativeBarsHidden(hidden: boolean): Promise<void> {
  const plugin = readPlugin();
  if (!plugin) return;
  try {
    if (hidden) {
      await plugin.hide({ bar: BOTH_BARS });
    } else {
      await plugin.show({ bar: BOTH_BARS });
    }
  } catch {
    // Shell without the plugin: leave the layout exactly as it is.
  }
}
