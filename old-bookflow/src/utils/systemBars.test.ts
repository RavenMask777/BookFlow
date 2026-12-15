import test from 'node:test';
import assert from 'node:assert/strict';
import {
  computeReaderSystemBarsVisibility,
  isNativeShell,
  setNativeBarsHidden,
  setNativeBarsStyle,
  setNativeBarsVisibility,
} from './systemBars';
import { sanitizeReaderSettings } from './themes';
import { NAV_BAR_MIN_INSET_PX, shouldAllowElementFullscreen } from '../hooks/useFullscreen';

interface MockWindow {
  Capacitor?: {
    isNativePlatform?: () => boolean;
    Plugins?: Record<string, unknown>;
  };
}

function withMockWindow<T>(mockWin: MockWindow | undefined, fn: () => Promise<T> | T): Promise<T> | T {
  const globalObj = globalThis as unknown as { window?: MockWindow };
  const hadWindow = 'window' in globalObj;
  const prevWindow = globalObj.window;
  if (mockWin === undefined) {
    delete globalObj.window;
  } else {
    globalObj.window = mockWin;
  }
  const restore = () => {
    if (hadWindow) {
      globalObj.window = prevWindow;
    } else {
      delete globalObj.window;
    }
  };
  try {
    const res = fn();
    if (res && typeof (res as Promise<T>).then === 'function') {
      return (res as Promise<T>).finally(restore);
    }
    restore();
    return res;
  } catch (err) {
    restore();
    throw err;
  }
}

test('isNativeShell returns false when window or Capacitor SystemBars plugin is absent', () => {
  withMockWindow(undefined, () => {
    assert.equal(isNativeShell(), false);
  });
  withMockWindow({}, () => {
    assert.equal(isNativeShell(), false);
  });
  withMockWindow(
    {
      Capacitor: {
        isNativePlatform: () => false,
        Plugins: { SystemBars: { hide: async () => {}, show: async () => {} } },
      },
    },
    () => {
      assert.equal(isNativeShell(), false);
    }
  );
  withMockWindow(
    {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {},
      },
    },
    () => {
      assert.equal(isNativeShell(), false);
    }
  );
});

test('setNativeBarsHidden and setNativeBarsStyle invoke Capacitor SystemBars plugin correctly', async () => {
  const calls: Array<{ method: string; payload: unknown }> = [];
  await withMockWindow(
    {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {
          SystemBars: {
            hide: async (opts: unknown) => {
              calls.push({ method: 'hide', payload: opts });
            },
            show: async (opts: unknown) => {
              calls.push({ method: 'show', payload: opts });
            },
            setStyle: async (opts: unknown) => {
              calls.push({ method: 'setStyle', payload: opts });
            },
          },
        },
      },
    },
    async () => {
      assert.equal(isNativeShell(), true);
      await setNativeBarsHidden(true);
      await setNativeBarsHidden(false);
      await setNativeBarsStyle(true);
      await setNativeBarsStyle(false);
    }
  );

  assert.deepEqual(calls, [
    { method: 'hide', payload: { bar: '' } },
    { method: 'show', payload: { bar: '' } },
    { method: 'setStyle', payload: { bar: '', style: 'LIGHT' } },
    { method: 'setStyle', payload: { bar: '', style: 'DARK' } },
  ]);
});

test('setNativeBarsVisibility drives StatusBar and NavigationBar independently when split', async () => {
  const calls: Array<{ method: string; payload: unknown }> = [];
  await withMockWindow(
    {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {
          SystemBars: {
            hide: async (opts: unknown) => {
              calls.push({ method: 'hide', payload: opts });
            },
            show: async (opts: unknown) => {
              calls.push({ method: 'show', payload: opts });
            },
          },
        },
      },
    },
    async () => {
      await setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: true });
      await setNativeBarsVisibility({ hideStatusBar: true, hideNavigationBar: false });
      await setNativeBarsVisibility({ hideStatusBar: true, hideNavigationBar: true });
      await setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
    }
  );

  assert.deepEqual(calls, [
    { method: 'show', payload: { bar: 'StatusBar' } },
    { method: 'hide', payload: { bar: 'NavigationBar' } },
    { method: 'hide', payload: { bar: 'StatusBar' } },
    { method: 'show', payload: { bar: 'NavigationBar' } },
    { method: 'hide', payload: { bar: '' } },
    { method: 'show', payload: { bar: '' } },
  ]);
});

test('computeReaderSystemBarsVisibility enforces library home, option menu sync, and notification panel preference', () => {
  // Library home screen: notification panel & bottom navigation buttons always shown
  assert.deepEqual(
    computeReaderSystemBarsVisibility({ inReader: false, showChrome: false, hideNotificationPanel: true }),
    { hideStatusBar: false, hideNavigationBar: false }
  );

  // Reader option menu open: both notification panel & bottom nav buttons shown together
  assert.deepEqual(
    computeReaderSystemBarsVisibility({ inReader: true, showChrome: true, hideNotificationPanel: true }),
    { hideStatusBar: false, hideNavigationBar: false }
  );

  // Active reading with hideNotificationPanel enabled: hides both
  assert.deepEqual(
    computeReaderSystemBarsVisibility({ inReader: true, showChrome: false, hideNotificationPanel: true }),
    { hideStatusBar: true, hideNavigationBar: true }
  );

  // Active reading with hideNotificationPanel disabled: keeps notification panel visible, hides bottom nav
  assert.deepEqual(
    computeReaderSystemBarsVisibility({ inReader: true, showChrome: false, hideNotificationPanel: false }),
    { hideStatusBar: false, hideNavigationBar: true }
  );
});

test('sanitizeReaderSettings preserves hideNotificationPanel boolean and defaults safely', () => {
  assert.equal(sanitizeReaderSettings().hideNotificationPanel, true);
  assert.equal(sanitizeReaderSettings({ hideNotificationPanel: false }).hideNotificationPanel, false);
  assert.equal(sanitizeReaderSettings({ hideNotificationPanel: true }).hideNotificationPanel, true);
});

test('setNativeBarsHidden and setNativeBarsStyle ignore plugin rejections and missing setStyle', async () => {
  await withMockWindow(
    {
      Capacitor: {
        isNativePlatform: () => true,
        Plugins: {
          SystemBars: {
            hide: async () => {
              throw new Error('native bridge error');
            },
            show: async () => {},
          },
        },
      },
    },
    async () => {
      await setNativeBarsHidden(true);
      await setNativeBarsStyle(true);
    }
  );
});

test('shouldAllowElementFullscreen suppresses DOM fullscreen inside native APK shell and on mobile nav bars', () => {
  assert.equal(
    shouldAllowElementFullscreen({ supportsFullscreen: true, bottomInsetPx: 0, nativeShell: true }),
    false
  );
  assert.equal(
    shouldAllowElementFullscreen({ supportsFullscreen: true, bottomInsetPx: 0, nativeShell: false }),
    true
  );
  assert.equal(
    shouldAllowElementFullscreen({
      supportsFullscreen: true,
      bottomInsetPx: NAV_BAR_MIN_INSET_PX,
      nativeShell: false,
    }),
    false
  );
  assert.equal(
    shouldAllowElementFullscreen({ supportsFullscreen: false, bottomInsetPx: 0, nativeShell: false }),
    false
  );
});
