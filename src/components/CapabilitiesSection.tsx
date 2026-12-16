import { useState } from 'react';
import { READER_FEATURES } from '../data/bookflowShowcase';

export function CapabilitiesSection() {
  const [activeId, setActiveId] = useState<string>(READER_FEATURES[0].id);
  const active = READER_FEATURES.find((item) => item.id === activeId) ?? READER_FEATURES[0];

  return (
    <section
      id="features"
      className="py-16 sm:py-20 border-b border-slate-200/80 dark:border-slate-800/80"
    >
      <div className="max-w-6xl mx-auto px-4 sm:px-6 space-y-10">
        <div className="max-w-2xl space-y-3">
          <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
            Core Features
          </p>
          <h2
            className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50"
            style={{ textWrap: 'balance' }}
          >
            Everything readers expect, without ads or accounts.
          </h2>
          <p className="text-sm sm:text-base text-slate-600 dark:text-slate-300 leading-relaxed">
            Built natively for Android in Kotlin and Jetpack Compose so large books open fast,
            chapters stay crisp, and every feature works completely offline.
          </p>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
          <div className="lg:col-span-5 flex flex-col gap-2.5" role="tablist" aria-label="BookFlow reader features">
            {READER_FEATURES.map((item) => {
              const selected = item.id === active.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  role="tab"
                  aria-selected={selected}
                  onClick={() => setActiveId(item.id)}
                  className={`text-left p-4 rounded-xl border transition-colors cursor-pointer ${
                    selected
                      ? 'bg-white dark:bg-[#13161E] border-sky-600/60 dark:border-sky-400/60'
                      : 'bg-transparent border-slate-200 dark:border-slate-800 hover:bg-white/70 dark:hover:bg-[#13161E]/60'
                  }`}
                >
                  <div className="flex items-center justify-between gap-3">
                    <span className="text-sm sm:text-base font-semibold text-slate-900 dark:text-slate-100">
                      {item.number}. {item.title}
                    </span>
                    <span className="text-xs text-slate-500 dark:text-slate-400 shrink-0 whitespace-nowrap">
                      {item.tag}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>

          <div className="lg:col-span-7" role="tabpanel" aria-label={active.title}>
            <div className="h-full rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-6 sm:p-8 flex flex-col justify-between gap-6">
              <div className="space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400">
                  <span>
                    {active.number} · {active.tag}
                  </span>
                  <span className="font-mono-code">
                    {active.badgeLabel}: {active.badgeValue}
                  </span>
                </div>

                <h3 className="text-xl sm:text-2xl font-bold text-slate-900 dark:text-slate-50">
                  {active.headline}
                </h3>

                <p className="text-sm sm:text-base text-slate-600 dark:text-slate-300 leading-relaxed">
                  {active.description}
                </p>

                <ul className="space-y-2.5 pt-2 text-sm text-slate-700 dark:text-slate-200">
                  {active.highlights.map((highlight) => (
                    <li key={highlight} className="flex items-start gap-2.5">
                      <span aria-hidden="true" className="text-sky-600 dark:text-sky-400 font-semibold shrink-0">
                        —
                      </span>
                      <span>{highlight}</span>
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
