import { ArrowDownToLine, Check, Copy } from 'lucide-react';
import { useState } from 'react';
import { CHANNEL_TABLE, GITHUB_URLS } from '../data/bookflowShowcase';
import { evaluateUpgradePath, InstalledOrigin } from '../utils/releaseHelpers';

const UPGRADE_ORIGINS: Array<{ id: InstalledOrigin; label: string }> = [
  { id: 'v1_6_0', label: 'Updating from v1.6.0' },
  { id: 'fresh', label: 'Fresh Android Install' },
  { id: 'v2_beta', label: 'Switching from v2 Beta (.beta)' },
];

const GRADLE_COMMANDS = `bun install
bun run runtime:test
bun run runtime:build
gradle -p android testDebugUnitTest assembleRelease`;

export function UpgradeAndReleaseSection() {
  const [origin, setOrigin] = useState<InstalledOrigin>('v1_6_0');
  const [copied, setCopied] = useState(false);

  const guidance = evaluateUpgradePath(origin);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(GRADLE_COMMANDS);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  return (
    <section id="upgrade" className="py-16 sm:py-20">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 space-y-12">
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-stretch">
          <div className="lg:col-span-7 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-6 sm:p-8 flex flex-col justify-between gap-6">
            <div className="space-y-5">
              <div className="space-y-2">
                <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
                  Public Release Transition
                </p>
                <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-slate-900 dark:text-slate-50">
                  Upgrade seamlessly from v1.6.0 to v2.0.2.
                </h2>
              </div>

              <div
                className="flex flex-wrap items-center gap-1.5 p-1 rounded-xl bg-slate-100 dark:bg-slate-900 border border-slate-200 dark:border-slate-800"
                role="tablist"
                aria-label="Installation scenario"
              >
                {UPGRADE_ORIGINS.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    role="tab"
                    aria-selected={origin === item.id}
                    onClick={() => setOrigin(item.id)}
                    className={`px-3 py-1.5 text-xs font-medium rounded-lg transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                      origin === item.id
                        ? 'bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 shadow-xs'
                        : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-slate-200'
                    }`}
                  >
                    {item.label}
                  </button>
                ))}
              </div>

              <div className="space-y-3 pt-1">
                <h3 className="text-lg font-semibold text-slate-900 dark:text-slate-100">
                  {guidance.headline}
                </h3>
                <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                  {guidance.summary}
                </p>
                <ol className="space-y-2.5 pt-2 text-sm text-slate-700 dark:text-slate-200">
                  {guidance.steps.map((step, index) => (
                    <li key={step} className="flex items-start gap-3">
                      <span className="font-mono-code text-xs font-semibold text-sky-600 dark:text-sky-400 mt-0.5 shrink-0">
                        0{index + 1}.
                      </span>
                      <span>{step}</span>
                    </li>
                  ))}
                </ol>
              </div>
            </div>

            <div className="pt-4 border-t border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-4">
              <div className="text-xs text-slate-500 dark:text-slate-400">
                Package ID <span className="font-mono-code text-slate-700 dark:text-slate-200">app.bookflow.reader</span>{' '}
                · Version <span className="font-mono-code text-slate-700 dark:text-slate-200">2.0.2 (20002)</span>
              </div>
              <a
                href={GITHUB_URLS.releases}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-2 px-4 py-2 text-xs sm:text-sm font-semibold rounded-lg bg-sky-600 hover:bg-sky-700 dark:bg-sky-500 dark:hover:bg-sky-400 text-white dark:text-slate-950 transition-colors whitespace-nowrap shrink-0"
              >
                <ArrowDownToLine className="w-4 h-4" />
                Open GitHub Releases
              </a>
            </div>
          </div>

          <div className="lg:col-span-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-[#13161E] p-6 sm:p-8 flex flex-col justify-between gap-6">
            <div className="space-y-5">
              <div className="space-y-1.5">
                <p className="text-xs font-semibold tracking-wide text-sky-600 dark:text-sky-400">
                  Release Channels & Archive
                </p>
                <h3 className="text-xl font-bold text-slate-900 dark:text-slate-50">
                  Repository Layout
                </h3>
              </div>

              <div className="divide-y divide-slate-200 dark:divide-slate-800">
                {CHANNEL_TABLE.map((row) => (
                  <div key={row.label} className="py-3.5 first:pt-0 last:pb-0 space-y-1">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="text-sm font-semibold text-slate-900 dark:text-slate-100">
                        {row.label}
                      </span>
                      <span className="text-xs font-mono-code text-sky-700 dark:text-sky-300">
                        {row.value}
                      </span>
                    </div>
                    <p className="text-xs text-slate-500 dark:text-slate-400 leading-relaxed">
                      {row.note}
                    </p>
                  </div>
                ))}
              </div>
            </div>

            <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-[#0B0C10] p-4 space-y-2.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-slate-600 dark:text-slate-300">
                  Build v2.0.2 Locally
                </span>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="inline-flex items-center gap-1 text-xs font-medium text-sky-600 dark:text-sky-400 hover:underline cursor-pointer"
                >
                  {copied ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
                  {copied ? 'Copied' : 'Copy commands'}
                </button>
              </div>
              <pre className="text-xs font-mono-code text-slate-700 dark:text-slate-300 overflow-x-auto leading-relaxed">
                {GRADLE_COMMANDS}
              </pre>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
