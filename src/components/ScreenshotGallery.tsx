import { useState } from 'react';
import { SCREENSHOT_ENTRIES, ScreenshotEntry } from '../data/bookflowShowcase';
import { BookFlowMark } from './BookFlowMark';

function ScreenshotImage({ shot }: { shot: ScreenshotEntry }) {
  const [failed, setFailed] = useState(false);
  const src = `${import.meta.env.BASE_URL}${shot.fileName}`;

  if (failed) {
    return (
      <div className="aspect-[9/19] w-full rounded-xl bg-slate-100 dark:bg-slate-900 border border-slate-200 dark:border-slate-800 flex flex-col items-center justify-center p-6 text-center gap-3">
        <BookFlowMark className="w-10 h-10 text-sky-600 dark:text-sky-400" />
        <p className="text-xs font-medium text-slate-600 dark:text-slate-300">{shot.title}</p>
      </div>
    );
  }

  return (
    <img
      src={src}
      alt={shot.title}
      referrerPolicy="no-referrer"
      onError={() => setFailed(true)}
      className="w-full h-auto rounded-xl border border-slate-200 dark:border-slate-800 object-cover"
      loading="lazy"
    />
  );
}

export function ScreenshotGallery() {
  const [selectedId, setSelectedId] = useState<string>(SCREENSHOT_ENTRIES[0].id);
  const selected =
    SCREENSHOT_ENTRIES.find((entry) => entry.id === selectedId) ?? SCREENSHOT_ENTRIES[0];

  return (
    <section
      id="gallery"
      className="py-16 sm:py-20 border-b border-slate-200/80 dark:border-slate-800/80"
    >
      <div className="max-w-6xl mx-auto px-4 sm:px-6 space-y-10">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div className="max-w-xl space-y-2">
            <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
              Visual Interface
            </p>
            <h2
              className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50"
              style={{ textWrap: 'balance' }}
            >
              Adaptive Material palettes from bookshelf to reading page.
            </h2>
          </div>

          <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400">
            Selected view: <span className="font-medium text-slate-800 dark:text-slate-200">{selected.title}</span>
          </p>
        </div>

        <div className="grid grid-cols-2 lg:grid-cols-4 gap-5">
          {SCREENSHOT_ENTRIES.map((shot) => {
            const isHighlighted = shot.id === selected.id;
            return (
              <button
                key={shot.id}
                type="button"
                onClick={() => setSelectedId(shot.id)}
                className={`text-left rounded-2xl p-3.5 border transition-colors cursor-pointer ${
                  isHighlighted
                    ? 'bg-white dark:bg-[#13161E] border-sky-600/60 dark:border-sky-400/60'
                    : 'bg-white/60 dark:bg-[#13161E]/60 border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                }`}
              >
                <ScreenshotImage shot={shot} />
                <div className="mt-3.5 space-y-1">
                  <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    {shot.title}
                  </p>
                  <p className="text-xs text-slate-500 dark:text-slate-400 leading-relaxed">
                    {shot.caption}
                  </p>
                </div>
              </button>
            );
          })}
        </div>
      </div>
    </section>
  );
}
