import React, { useState } from 'react';
import { Download } from 'lucide-react';
import { usePWAInstall } from '../hooks/usePWAInstall';

export const PWAInstallButton: React.FC = () => {
  const { isInstallable, isInstalled, isIOS, install } = usePWAInstall();
  const [showIOSGuide, setShowIOSGuide] = useState(false);

  if (isInstalled) {
    return null;
  }

  if (isInstallable) {
    return (
      <button
        type="button"
        onClick={install}
        className="min-h-[44px] inline-flex items-center gap-2 rounded-xl border bf-ui-option-active bf-ui-accent px-3.5 py-2 text-xs font-semibold transition whitespace-nowrap shrink-0"
      >
        <Download className="w-4 h-4" />
        Install App
      </button>
    );
  }

  if (isIOS) {
    return (
      <>
        <button
          type="button"
          onClick={() => setShowIOSGuide(true)}
          className="min-h-[44px] inline-flex items-center gap-2 rounded-xl border bf-ui-option px-3 py-2 text-xs font-medium transition whitespace-nowrap shrink-0"
        >
          <Download className="w-4 h-4" />
          Install iOS
        </button>

        {showIOSGuide && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
            <div className="w-full max-w-sm rounded-2xl border bf-ui-surface p-6">
              <h3 className="text-base font-semibold bf-ui-text">Install BookFlow on iOS</h3>
              <p className="mt-2 text-sm bf-ui-muted leading-relaxed">
                1. Tap the <strong className="bf-ui-text">Share</strong> icon in Safari.<br />
                2. Scroll down and select <strong className="bf-ui-text">Add to Home Screen</strong> for full-screen offline reading.
              </p>
              <button
                type="button"
                onClick={() => setShowIOSGuide(false)}
                className="mt-5 w-full min-h-[44px] bf-ui-primary-btn font-semibold text-sm transition"
              >
                Got it
              </button>
            </div>
          </div>
        )}
      </>
    );
  }

  return null;
};
