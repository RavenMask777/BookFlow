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
  setStyle?: (options: { bar: string; style: 'LIGHT' | 'DARK' }) => Promise<void>;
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
const STATUS_BAR = 'StatusBar';
const NAVIGATION_BAR = 'NavigationBar';

export interface SystemBarsVisibility {
  hideStatusBar: boolean;
  hideNavigationBar: boolean;
}

/**
 * Pure decision rule for phone notification panel (StatusBar) & bottom navigation bar:
 * - Library home screen (!inReader): both bars MUST always be visible.
 * - Reader option menu open (inReader && showChrome): both bars MUST be shown together.
 * - Reader active reading (inReader && !showChrome): bottom nav buttons are hidden, and the
 *   phone notification panel follows the user's `hideNotificationPanel` preference.
 */
export function computeReaderSystemBarsVisibility(params: {
  inReader: boolean;
  showChrome: boolean;
  hideNotificationPanel: boolean;
}): SystemBarsVisibility {
  if (!params.inReader || params.showChrome) {
    return { hideStatusBar: false, hideNavigationBar: false };
  }
  return {
    hideStatusBar: params.hideNotificationPanel,
    hideNavigationBar: true,
  };
}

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

/** Apply independent visibility states for Android StatusBar (notification panel) & NavigationBar. */
export async function setNativeBarsVisibility(visibility: SystemBarsVisibility): Promise<void> {
  const plugin = readPlugin();
  if (!plugin) return;
  try {
    if (visibility.hideStatusBar === visibility.hideNavigationBar) {
      if (visibility.hideStatusBar) {
        await plugin.hide({ bar: BOTH_BARS });
      } else {
        await plugin.show({ bar: BOTH_BARS });
      }
      return;
    }

    await (visibility.hideStatusBar
      ? plugin.hide({ bar: STATUS_BAR })
      : plugin.show({ bar: STATUS_BAR }));
    await (visibility.hideNavigationBar
      ? plugin.hide({ bar: NAVIGATION_BAR })
      : plugin.show({ bar: NAVIGATION_BAR }));
  } catch (error) {
    // Shell without the plugin, or a rejected call: leave the layout exactly as it is,
    // but say so — a silent failure here is what makes the Android navigation bar look
    // permanently stuck off, with nothing in the console to explain it.
    console.warn('[BookFlow] SystemBars visibility call failed', visibility, error);
  }
}

/** Hide both system bars (reading) or bring them back (reader chrome visible). */
export async function setNativeBarsHidden(hidden: boolean): Promise<void> {
  await setNativeBarsVisibility({
    hideStatusBar: hidden,
    hideNavigationBar: hidden,
  });
}

/**
 * Sync Android status & navigation bar icon foreground contrast with the current surface.
 * In Capacitor SystemBars, 'LIGHT' renders dark icons (for light backgrounds) and
 * 'DARK' renders light icons (for dark backgrounds).
 */
export async function setNativeBarsStyle(isLightSurface: boolean): Promise<void> {
  const plugin = readPlugin();
  if (!plugin || typeof plugin.setStyle !== 'function') return;
  try {
    await plugin.setStyle({
      bar: BOTH_BARS,
      style: isLightSurface ? 'LIGHT' : 'DARK',
    });
  } catch (error) {
    // Older/minimal native shell without setStyle: leave OS default untouched.
    console.warn('[BookFlow] SystemBars setStyle call failed', isLightSurface, error);
  }
}
