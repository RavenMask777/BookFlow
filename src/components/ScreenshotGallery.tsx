import { useState } from 'react';
import { SCREENSHOT_ENTRIES, ScreenshotEntry } from '../data/bookflowShowcase';
import { BookFlowMark } from './BookFlowMark';

function ScreenshotImage({
  shot,
  className = 'w-full h-auto rounded-xl border border-slate-200 dark:border-slate-800 object-cover',
}: {
  shot: ScreenshotEntry;
  className?: string;
}) {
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
      className={className}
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
      <div className="max-w-6xl mx-auto px-4 sm:px-6 space-y-8">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div className="max-w-xl space-y-2">
            <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
              Inside BookFlow
            </p>
            <h2
              className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50"
              style={{ textWrap: 'balance' }}
            >
              Built for long reading sessions, from shelf to final page.
            </h2>
          </div>

          <p className="text-xs sm:text-sm text-slate-500 dark:text-slate-400">
            Select a screen to inspect features in detail
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-5 sm:p-8 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          <div className="lg:col-span-5 flex justify-center">
            <div className="w-[240px] sm:w-[260px]">
              <ScreenshotImage
                shot={selected}
                className="w-full h-auto rounded-2xl border border-slate-200 dark:border-slate-700 object-cover shadow-xs"
              />
            </div>
          </div>

          <div className="lg:col-span-7 flex flex-col justify-between gap-6">
            <div className="space-y-4">
              <div className="space-y-1">
                <p className="text-xs font-medium text-sky-600 dark:text-sky-400">
                  {selected.subtitle}
                </p>
                <h3 className="text-2xl font-bold text-slate-900 dark:text-slate-50">
                  {selected.title}
                </h3>
              </div>

              <p className="text-sm sm:text-base text-slate-600 dark:text-slate-300 leading-relaxed">
                {selected.caption}
              </p>

              <ul className="space-y-2 text-sm text-slate-700 dark:text-slate-200">
                {selected.highlights.map((item) => (
                  <li key={item} className="flex items-start gap-2.5">
                    <span aria-hidden="true" className="text-sky-600 dark:text-sky-400 font-semibold shrink-0">
                      —
                    </span>
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="pt-4 border-t border-slate-200 dark:border-slate-800 grid grid-cols-2 sm:grid-cols-4 gap-3">
              {SCREENSHOT_ENTRIES.map((shot) => {
                const isHighlighted = shot.id === selected.id;
                return (
                  <button
                    key={shot.id}
                    type="button"
                    onClick={() => setSelectedId(shot.id)}
                    aria-pressed={isHighlighted}
                    className={`text-left rounded-xl p-2 border transition-colors cursor-pointer flex flex-col gap-2 ${
                      isHighlighted
                        ? 'bg-slate-50 dark:bg-[#0B0C10] border-sky-600/70 dark:border-sky-400/70'
                        : 'bg-transparent border-slate-200 dark:border-slate-800 hover:border-slate-300 dark:hover:border-slate-700'
                    }`}
                  >
                    <div className="h-28 w-full overflow-hidden rounded-lg border border-slate-200/80 dark:border-slate-800">
                      <ScreenshotImage
                        shot={shot}
                        className="w-full h-full object-cover object-top"
                      />
                    </div>
                    <div className="space-y-0.5 px-0.5">
                      <p className="text-xs font-semibold text-slate-900 dark:text-slate-100 leading-snug">
                        {shot.title}
                      </p>
                      <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-snug">
                        {shot.subtitle}
                      </p>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
