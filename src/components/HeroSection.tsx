import { ArrowDownToLine, ArrowUpRight, Moon, Sun } from 'lucide-react';
import { useState } from 'react';
import { GITHUB_URLS, RELEASE_METRICS } from '../data/bookflowShowcase';
import { BookFlowMark } from './BookFlowMark';

interface HeroSectionProps {
  isDark: boolean;
  onToggleTheme: () => void;
}

type ReaderSurfacePreset = 'obsidian' | 'paper' | 'sepia';

const READER_SURFACES: Record<
  ReaderSurfacePreset,
  { label: string; bg: string; fg: string; muted: string; border: string }
> = {
  obsidian: {
    label: 'Obsidian',
    bg: '#11141B',
    fg: '#E5E7EB',
    muted: '#94A3B8',
    border: '#252B3B',
  },
  paper: {
    label: 'Paper',
    bg: '#F8F7F3',
    fg: '#1C1917',
    muted: '#78716C',
    border: '#E7E5E4',
  },
  sepia: {
    label: 'Warm Sepia',
    bg: '#F3EAD8',
    fg: '#3B2F21',
    muted: '#786652',
    border: '#DFD2BA',
  },
};

export function HeroSection({ isDark, onToggleTheme }: HeroSectionProps) {
  const [surface, setSurface] = useState<ReaderSurfacePreset>('obsidian');
  const [fontSize, setFontSize] = useState<number>(17);
  const [smoothText, setSmoothText] = useState<boolean>(true);
  const activeSurface = READER_SURFACES[surface];

  return (
    <section id="top" className="pt-12 pb-16 sm:pt-16 sm:pb-20 border-b border-slate-200/80 dark:border-slate-800/80">
      <div className="max-w-6xl mx-auto px-4 sm:px-6">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-stretch">
          <div className="lg:col-span-7 flex flex-col justify-center gap-6">
            <div className="space-y-5">
              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs sm:text-sm text-slate-500 dark:text-slate-400">
                <BookFlowMark className="w-5 h-5 text-sky-600 dark:text-sky-400 shrink-0" />
                <span className="font-semibold text-slate-800 dark:text-slate-200">BookFlow 2.0</span>
                <span aria-hidden="true">·</span>
                <span>Public Release Channel</span>
                <span aria-hidden="true">·</span>
                <span>Successor to v1.6.0</span>
              </div>

              <h1
                className="text-slate-900 dark:text-slate-50 font-bold tracking-tight leading-[1.08]"
                style={{ fontSize: 'clamp(2.25rem, 4vw, 3.6rem)', textWrap: 'balance' }}
              >
                Native Kotlin EPUB reading built for total offline focus.
              </h1>

              <p className="text-base sm:text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-2xl">
                Rewritten from the ground up in Kotlin and Jetpack Compose, BookFlow 2.0 replaces the
                legacy Capacitor wrapper with direct ZIP chapter streaming, 11 bundled OFL-1.1
                fonts, Canvas 3D page curls, and zero network permissions.
              </p>

              <div className="flex flex-wrap items-center gap-4 pt-1">
                <a
                  href={GITHUB_URLS.releases}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-2 px-5 py-3 text-sm font-semibold rounded-xl bg-sky-600 hover:bg-sky-700 dark:bg-sky-500 dark:hover:bg-sky-400 text-white dark:text-slate-950 transition-colors whitespace-nowrap shrink-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-sky-500"
                >
                  <ArrowDownToLine className="w-4 h-4" />
                  Download v2.0.0 APK
                </a>
                <a
                  href={GITHUB_URLS.nativeSource}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-1.5 px-4 py-3 text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800/70 transition-colors whitespace-nowrap shrink-0"
                >
                  Inspect Kotlin Source
                  <ArrowUpRight className="w-4 h-4" />
                </a>
                <button
                  type="button"
                  onClick={onToggleTheme}
                  aria-label={isDark ? 'Switch site to light mode' : 'Switch site to dark mode'}
                  className="inline-flex items-center gap-1.5 px-3.5 py-3 text-sm font-medium rounded-xl border border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800/70 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                  <span>{isDark ? 'Light View' : 'Dark View'}</span>
                </button>
              </div>
            </div>
          </div>

          <div className="lg:col-span-5 flex flex-col">
            <div className="h-full flex flex-col justify-between rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-5 sm:p-6">
              <div className="flex flex-wrap items-center justify-between gap-2 pb-4 border-b border-slate-200 dark:border-slate-800">
                <div>
                  <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    Interactive Typography Preview
                  </p>
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    Test BookFlow reader surfaces and smoothing
                  </p>
                </div>
                <div className="flex items-center gap-1 p-1 rounded-lg bg-slate-100 dark:bg-slate-900">
                  {(Object.keys(READER_SURFACES) as ReaderSurfacePreset[]).map((key) => (
                    <button
                      key={key}
                      type="button"
                      onClick={() => setSurface(key)}
                      className={`px-2.5 py-1 text-xs font-medium rounded-md transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                        surface === key
                          ? 'bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 shadow-xs'
                          : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
                      }`}
                    >
                      {READER_SURFACES[key].label}
                    </button>
                  ))}
                </div>
              </div>

              <div
                className="my-4 rounded-xl p-5 border transition-colors"
                style={{
                  backgroundColor: activeSurface.bg,
                  color: activeSurface.fg,
                  borderColor: activeSurface.border,
                }}
              >
                <p
                  className="text-xs font-medium tracking-wide mb-3"
                  style={{ color: activeSurface.muted }}
                >
                  Chapter 1 · The Uncharted Margin
                </p>
                <p
                  className={`font-reader-serif leading-[1.7] transition-all ${
                    smoothText ? 'antialiased' : ''
                  }`}
                  style={{
                    fontSize: `${fontSize}px`,
                    WebkitFontSmoothing: smoothText ? 'antialiased' : 'none',
                    textShadow: '0 1px 1px rgba(0,0,0,0.08)',
                  }}
                >
                  Reading should feel as quiet as turning a printed page. BookFlow inspects each
                  EPUB&apos;s own stylesheet first, aligning size, weight, and spacing before your
                  personal adjustments take effect.
                </p>
                <div
                  className="mt-5 pt-3 border-t flex items-center justify-between text-xs font-mono-code"
                  style={{ borderColor: activeSurface.border, color: activeSurface.muted }}
                >
                  <span>Ch. 1: The Uncharted Margin</span>
                  <span>Page 4 / 18 · 22%</span>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-4 pt-2 text-xs">
                <label className="flex items-center gap-3 text-slate-600 dark:text-slate-300">
                  <span className="font-medium whitespace-nowrap">
                    Size <span className="font-mono-code">{fontSize}px</span>
                  </span>
                  <input
                    type="range"
                    min={14}
                    max={22}
                    value={fontSize}
                    onChange={(e) => setFontSize(Number(e.target.value))}
                    aria-label="Preview font size"
                    className="w-24 accent-sky-600 dark:accent-sky-400 cursor-pointer"
                  />
                </label>

                <button
                  type="button"
                  onClick={() => setSmoothText((prev) => !prev)}
                  className={`px-3 py-1.5 rounded-lg border text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    smoothText
                      ? 'border-sky-600/50 bg-sky-500/10 text-sky-700 dark:text-sky-300'
                      : 'border-slate-300 dark:border-slate-700 text-slate-600 dark:text-slate-400'
                  }`}
                >
                  Smooth Anti-Alias: {smoothText ? 'On' : 'Off'}
                </button>
              </div>
            </div>
          </div>
        </div>

        <div className="mt-10 pt-8 border-t border-slate-200 dark:border-slate-800 grid grid-cols-2 lg:grid-cols-4 gap-6">
          {RELEASE_METRICS.map((item) => (
            <div key={item.label}>
              <p className="text-xs text-slate-500 dark:text-slate-400">{item.label}</p>
              <p className="mt-1 text-base sm:text-lg font-semibold text-slate-900 dark:text-slate-100 font-mono-code">
                {item.value}
              </p>
              <p className="text-xs text-slate-500 dark:text-slate-400">{item.detail}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
