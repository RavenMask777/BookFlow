import { ArrowDownToLine, FileDown, Moon, Plus, RotateCcw, Sun } from 'lucide-react';
import { useMemo, useState } from 'react';
import {
  DEFAULT_EPUB_EDIT_PARAGRAPHS,
  DEFAULT_EPUB_EDIT_RULES,
  GITHUB_URLS,
  RELEASE_METRICS,
} from '../data/bookflowShowcase';
import {
  applyPreviewTermRules,
  PreviewExportSummary,
  PreviewTermRule,
  summarizeModifiedExport,
} from '../utils/epubEditPreview';
import { BookFlowMark } from './BookFlowMark';

type ReaderSurfacePreset = 'night' | 'sepia' | 'daylight';

const READER_SURFACES: Record<
  ReaderSurfacePreset,
  { label: string; bg: string; fg: string; muted: string; border: string; highlightBg: string }
> = {
  night: {
    label: 'Night',
    bg: '#10141D',
    fg: '#E2E8F0',
    muted: '#94A3B8',
    border: '#1E293B',
    highlightBg: 'rgba(56, 189, 248, 0.2)',
  },
  sepia: {
    label: 'Sepia',
    bg: '#F4ECD8',
    fg: '#3B2F23',
    muted: '#7A6855',
    border: '#DFD2BA',
    highlightBg: 'rgba(180, 83, 9, 0.16)',
  },
  daylight: {
    label: 'Daylight',
    bg: '#FAFAFA',
    fg: '#18181B',
    muted: '#71717A',
    border: '#E4E4E7',
    highlightBg: 'rgba(37, 99, 235, 0.14)',
  },
};

interface HeroSectionProps {
  isDark: boolean;
  onToggleTheme: () => void;
}

export function HeroSection({ isDark, onToggleTheme }: HeroSectionProps) {
  const [surface, setSurface] = useState<ReaderSurfacePreset>('night');
  const [rules, setRules] = useState<PreviewTermRule[]>(DEFAULT_EPUB_EDIT_RULES);
  const [findTerm, setFindTerm] = useState('');
  const [replaceTerm, setReplaceTerm] = useState('');
  const [exportNotice, setExportNotice] = useState<PreviewExportSummary | null>(null);

  const activeSurface = READER_SURFACES[surface];

  const renderedParagraphs = useMemo(
    () => DEFAULT_EPUB_EDIT_PARAGRAPHS.map((p) => applyPreviewTermRules(p, rules)),
    [rules]
  );

  const liveSummary = useMemo(
    () => summarizeModifiedExport('The Paper Mariner', DEFAULT_EPUB_EDIT_PARAGRAPHS, rules),
    [rules]
  );

  const handleToggleRule = (id: string) => {
    setRules((prev) => prev.map((r) => (r.id === id ? { ...r, enabled: !r.enabled } : r)));
    setExportNotice(null);
  };

  const handleAddRule = (event: React.FormEvent) => {
    event.preventDefault();
    const orig = findTerm.trim();
    const repl = replaceTerm.trim();
    if (!orig || !repl) return;
    setRules((prev) => [
      {
        id: `custom-${Date.now()}`,
        original: orig,
        replacement: repl,
        wholeWord: true,
        caseSensitive: false,
        enabled: true,
      },
      ...prev,
    ]);
    setFindTerm('');
    setReplaceTerm('');
    setExportNotice(null);
  };

  const handleResetDemo = () => {
    setRules(DEFAULT_EPUB_EDIT_RULES);
    setFindTerm('');
    setReplaceTerm('');
    setExportNotice(null);
  };

  const handlePreviewExport = () => {
    setExportNotice(liveSummary);
  };

  return (
    <section
      id="top"
      className="border-b border-slate-200/80 dark:border-slate-800/80 bg-slate-50 dark:bg-[#0B0C10]"
    >
      <div id="edit-export" className="max-w-6xl mx-auto px-4 sm:px-6 pt-12 pb-14 lg:pt-16 lg:pb-18">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 lg:gap-12 items-stretch">
          <div className="lg:col-span-6 flex flex-col justify-center gap-6">
            <div className="space-y-5">
              <div className="flex flex-wrap items-center gap-x-2.5 gap-y-1 text-xs sm:text-sm text-slate-500 dark:text-slate-400">
                <BookFlowMark className="w-5 h-5 text-sky-600 dark:text-sky-400 shrink-0" />
                <span className="font-semibold text-slate-800 dark:text-slate-200">BookFlow v2.0.2</span>
                <span aria-hidden="true">·</span>
                <span>Offline Android EPUB Reader</span>
                <span className="hidden sm:inline" aria-hidden="true">·</span>
                <span className="hidden sm:inline">Successor to v1.6.0</span>
              </div>

              <h1
                className="text-slate-900 dark:text-slate-50 font-bold tracking-tight leading-[1.08]"
                style={{ fontSize: 'clamp(2.35rem, 4.2vw, 3.6rem)', textWrap: 'balance' }}
              >
                Read it. Fix it. Keep it.
              </h1>

              <p className="text-base sm:text-lg text-slate-600 dark:text-slate-300 leading-relaxed max-w-xl">
                BookFlow is an offline EPUB reader for Android that lets you fix a book while
                you&apos;re reading it. Character name keeps changing? Awkward translated term? Same
                typo in every chapter? Add a Find &amp; Replace rule, see it live on the page, and
                export a new <code className="font-mono-code text-sm">.epub</code> copy with your
                original file untouched.
              </p>

              <div className="flex flex-wrap items-center gap-3.5 pt-1">
                <a
                  href={GITHUB_URLS.releases}
                  target="_blank"
                  rel="noreferrer"
                  className="inline-flex items-center gap-2 px-5 py-3 text-sm font-semibold rounded-xl bg-sky-600 hover:bg-sky-700 dark:bg-sky-500 dark:hover:bg-sky-400 text-white dark:text-slate-950 transition-colors whitespace-nowrap shrink-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-sky-500"
                >
                  <ArrowDownToLine className="w-4 h-4" />
                  Download v2.0.2 APK
                </a>
                <a
                  href="#gallery"
                  className="inline-flex items-center gap-1.5 px-4 py-3 text-sm font-medium rounded-xl border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800/70 transition-colors whitespace-nowrap shrink-0"
                >
                  See App Screenshots
                </a>
                <button
                  type="button"
                  onClick={onToggleTheme}
                  aria-label={isDark ? 'Switch site to light mode' : 'Switch site to dark mode'}
                  className="inline-flex items-center gap-1.5 px-3.5 py-3 text-sm font-medium rounded-xl border border-slate-200 dark:border-slate-800 text-slate-600 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-slate-800/70 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {isDark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
                  <span>{isDark ? 'Light' : 'Dark'}</span>
                </button>
              </div>
            </div>
          </div>

          <div className="lg:col-span-6 flex flex-col">
            <div className="h-full flex flex-col justify-between rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-5 sm:p-6 gap-4">
              <div className="flex flex-wrap sm:flex-nowrap items-center justify-between gap-3 pb-3 border-b border-slate-200 dark:border-slate-800">
                <div className="min-w-0">
                  <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                    Live Edit & Export EPUB
                  </p>
                  <p className="text-xs text-slate-500 dark:text-slate-400">
                    Non-destructive term rules on chapter prose
                  </p>
                </div>
                <div className="flex items-center gap-1 p-1 rounded-lg bg-slate-100 dark:bg-slate-900 shrink-0">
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

              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap items-center gap-2">
                  {rules.map((rule) => (
                    <button
                      key={rule.id}
                      type="button"
                      onClick={() => handleToggleRule(rule.id)}
                      aria-pressed={rule.enabled}
                      className={`px-2.5 py-1.5 rounded-lg border text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                        rule.enabled
                          ? 'border-sky-600/50 bg-sky-500/10 text-sky-700 dark:text-sky-300'
                          : 'border-slate-300 dark:border-slate-700 text-slate-500 dark:text-slate-400 line-through'
                      }`}
                    >
                      {rule.original} → {rule.replacement}
                    </button>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={handleResetDemo}
                  className="inline-flex items-center gap-1 text-xs font-medium text-slate-500 dark:text-slate-400 hover:text-slate-800 dark:hover:text-slate-200 cursor-pointer whitespace-nowrap shrink-0"
                >
                  <RotateCcw className="w-3.5 h-3.5" />
                  Reset
                </button>
              </div>

              <form onSubmit={handleAddRule} className="grid grid-cols-1 sm:grid-cols-12 gap-2">
                <input
                  type="text"
                  value={findTerm}
                  onChange={(e) => setFindTerm(e.target.value)}
                  placeholder="Find word (e.g. compass)"
                  aria-label="Find term in chapter"
                  className="sm:col-span-5 px-3 py-2 text-xs rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-[#0B0C10] text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none focus:border-sky-500"
                />
                <input
                  type="text"
                  value={replaceTerm}
                  onChange={(e) => setReplaceTerm(e.target.value)}
                  placeholder="Replace with (e.g. sextant)"
                  aria-label="Replacement term"
                  className="sm:col-span-5 px-3 py-2 text-xs rounded-lg border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-[#0B0C10] text-slate-900 dark:text-slate-100 placeholder:text-slate-400 focus:outline-none focus:border-sky-500"
                />
                <button
                  type="submit"
                  disabled={!findTerm.trim() || !replaceTerm.trim()}
                  className="sm:col-span-2 inline-flex items-center justify-center gap-1 px-3 py-2 text-xs font-semibold rounded-lg border border-slate-300 dark:border-slate-700 text-slate-800 dark:text-slate-100 hover:bg-slate-100 dark:hover:bg-slate-800 disabled:opacity-45 transition-colors whitespace-nowrap cursor-pointer"
                >
                  <Plus className="w-3.5 h-3.5" />
                  Add
                </button>
              </form>

              <div
                className="rounded-xl p-4 sm:p-5 border transition-colors space-y-3"
                style={{
                  backgroundColor: activeSurface.bg,
                  color: activeSurface.fg,
                  borderColor: activeSurface.border,
                }}
              >
                <div className="flex items-center justify-between text-xs" style={{ color: activeSurface.muted }}>
                  <span className="font-medium">Chapter 1 · The Paper Mariner</span>
                  <span className="font-mono-code">{liveSummary.replacementCount} live edits</span>
                </div>

                {renderedParagraphs.map((para, pIndex) => (
                  <p key={pIndex} className="font-reader-serif text-[15px] leading-[1.68]">
                    {para.segments.map((seg, sIndex) =>
                      seg.replacedFrom ? (
                        <mark
                          key={sIndex}
                          title={`Edited from "${seg.replacedFrom}"`}
                          className="rounded px-1 py-0.5 font-semibold"
                          style={{
                            backgroundColor: activeSurface.highlightBg,
                            color: activeSurface.fg,
                          }}
                        >
                          {seg.text}
                        </mark>
                      ) : (
                        <span key={sIndex}>{seg.text}</span>
                      )
                    )}
                  </p>
                ))}
              </div>

              <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
                <p className="text-xs text-slate-500 dark:text-slate-400">
                  {exportNotice ? (
                    <span className="text-sky-700 dark:text-sky-300 font-medium">
                      Export ready: <span className="font-mono-code">{exportNotice.exportedFileName}</span> ({exportNotice.replacementCount} replacements across {exportNotice.updatedParagraphs} sections)
                    </span>
                  ) : (
                    <span>
                      {liveSummary.activeRuleCount} active rules · Original EPUB stays untouched
                    </span>
                  )}
                </p>

                <button
                  type="button"
                  onClick={handlePreviewExport}
                  className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-slate-900 hover:bg-slate-800 dark:bg-sky-500 dark:hover:bg-sky-400 text-white dark:text-slate-950 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  <FileDown className="w-3.5 h-3.5" />
                  Export Edited EPUB
                </button>
              </div>
            </div>
          </div>
        </div>

        <div className="mt-10 pt-8 border-t border-slate-200 dark:border-slate-800 grid grid-cols-2 lg:grid-cols-4 gap-6">
          {RELEASE_METRICS.map((item) => (
            <div key={item.label}>
              <p className="text-xs text-slate-500 dark:text-slate-400">{item.label}</p>
              <p className="mt-1 text-base sm:text-lg font-semibold text-slate-900 dark:text-slate-100">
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
