import { useMemo, useState } from 'react';
import {
  SCREENSHOT_CATEGORY_TABS,
  SCREENSHOT_ENTRIES,
  ScreenshotCategory,
  ScreenshotEntry,
} from '../data/bookflowShowcase';
import { BookFlowMark } from './BookFlowMark';

function ScreenshotImage({
  shot,
  sizes,
  className = 'w-full h-auto rounded-xl border border-slate-200 dark:border-slate-800 object-cover',
}: {
  shot: ScreenshotEntry;
  sizes: string;
  className?: string;
}) {
  const [useFallback, setUseFallback] = useState(false);
  const [failed, setFailed] = useState(false);
  const baseUrl = import.meta.env.BASE_URL;
  const fallbackSrc = `${baseUrl}${shot.fileName}`;
  const webpSrcSet = shot.webpWidths
    .map((w) => `${baseUrl}${shot.webpStem}-${w}.webp ${w}w`)
    .join(', ');
  const defaultWebpSrc = `${baseUrl}${shot.webpStem}-${shot.webpWidths[shot.webpWidths.length - 1]}.webp`;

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
      src={useFallback ? fallbackSrc : defaultWebpSrc}
      srcSet={useFallback ? undefined : webpSrcSet}
      sizes={useFallback ? undefined : sizes}
      width={shot.width}
      height={shot.height}
      alt={shot.title}
      referrerPolicy="no-referrer"
      onError={() => {
        if (!useFallback) {
          setUseFallback(true);
        } else {
          setFailed(true);
        }
      }}
      className={className}
      loading="lazy"
      decoding="async"
    />
  );
}

export function ScreenshotGallery() {
  const [activeCategory, setActiveCategory] = useState<ScreenshotCategory>('workflow');
  const [selectedId, setSelectedId] = useState<string>(SCREENSHOT_ENTRIES[0].id);

  const visibleEntries = useMemo(
    () => SCREENSHOT_ENTRIES.filter((entry) => entry.category === activeCategory),
    [activeCategory]
  );

  const selected =
    SCREENSHOT_ENTRIES.find((entry) => entry.id === selectedId) ?? visibleEntries[0] ?? SCREENSHOT_ENTRIES[0];

  const handleSelectCategory = (category: ScreenshotCategory) => {
    setActiveCategory(category);
    const firstInCategory = SCREENSHOT_ENTRIES.find((entry) => entry.category === category);
    if (firstInCategory) {
      setSelectedId(firstInCategory.id);
    }
  };

  return (
    <section
      id="gallery"
      className="py-16 sm:py-20 border-b border-slate-200/80 dark:border-slate-800/80"
    >
      <div className="max-w-6xl mx-auto px-4 sm:px-6 space-y-8">
        <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-5">
          <div className="max-w-lg space-y-2">
            <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
              Screenshots &amp; UI Setting Panels
            </p>
            <h2
              className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50"
              style={{ textWrap: 'balance' }}
            >
              Inspect the editing workflow and every Reader Options tab.
            </h2>
          </div>

          <div
            role="tablist"
            aria-label="Screenshot showcase categories"
            className="inline-flex flex-wrap sm:flex-nowrap items-center gap-1 p-1 rounded-xl bg-slate-100 dark:bg-slate-900 border border-slate-200 dark:border-slate-800 self-start lg:self-auto shrink-0"
          >
            {SCREENSHOT_CATEGORY_TABS.map((tab) => {
              const isSelected = tab.id === activeCategory;
              return (
                <button
                  key={tab.id}
                  type="button"
                  role="tab"
                  aria-selected={isSelected}
                  onClick={() => handleSelectCategory(tab.id)}
                  className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    isSelected
                      ? 'bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 shadow-xs'
                      : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
                  }`}
                >
                  {tab.label} ({tab.count})
                </button>
              );
            })}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-5 sm:p-8 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
          <div className="lg:col-span-5 flex justify-center">
            <div
              className={
                selected.width / selected.height > 0.72
                  ? 'w-full max-w-[380px] sm:max-w-[420px]'
                  : 'w-[240px] sm:w-[270px]'
              }
            >
              <ScreenshotImage
                key={selected.id}
                shot={selected}
                sizes={
                  selected.width / selected.height > 0.72
                    ? '(max-width: 640px) 360px, 420px'
                    : '(max-width: 640px) 240px, 270px'
                }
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
                    <span
                      aria-hidden="true"
                      className="text-sky-600 dark:text-sky-400 font-semibold shrink-0"
                    >
                      —
                    </span>
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>

            <div className="pt-4 border-t border-slate-200 dark:border-slate-800 space-y-3">
              <div className="flex items-center justify-between text-xs text-slate-500 dark:text-slate-400">
                <span>
                  {activeCategory === 'settings'
                    ? 'Click any UI settings panel to inspect its controls'
                    : 'Select a screenshot card to preview'}
                </span>
                <span className="font-mono-code tabular-nums">
                  {visibleEntries.findIndex((e) => e.id === selected.id) + 1}/{visibleEntries.length}
                </span>
              </div>

              <div
                className={`grid gap-3 ${
                  visibleEntries.length === 5
                    ? 'grid-cols-2 sm:grid-cols-5'
                    : visibleEntries.length === 4
                      ? 'grid-cols-2 sm:grid-cols-4'
                      : 'grid-cols-2 sm:grid-cols-3'
                }`}
              >
                {visibleEntries.map((shot) => {
                  const isHighlighted = shot.id === selected.id;
                  const thumbObjectPos =
                    shot.category === 'workflow' && shot.id !== 'term-edits'
                      ? 'object-center'
                      : 'object-top';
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
                      <div className="h-28 w-full overflow-hidden rounded-lg border border-slate-200/80 dark:border-slate-800 bg-[#0B0C10]">
                        <ScreenshotImage
                          shot={shot}
                          sizes="180px"
                          className={`w-full h-full object-cover ${thumbObjectPos}`}
                        />
                      </div>
                      <div className="space-y-0.5 px-0.5">
                        <p className="text-xs font-semibold text-slate-900 dark:text-slate-100 leading-snug">
                          {shot.tabLabel}
                        </p>
                        <p className="text-[11px] text-slate-500 dark:text-slate-400 leading-snug line-clamp-1">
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
      </div>
    </section>
  );
}
