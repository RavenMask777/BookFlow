import { GITHUB_URLS } from '../data/bookflowShowcase';
import { BookFlowMark } from './BookFlowMark';

export function Footer() {
  return (
    <footer className="border-t border-slate-200/80 dark:border-slate-800/80 py-10">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6">
        <div className="flex items-center gap-3">
          <BookFlowMark className="w-6 h-6 text-sky-600 dark:text-sky-400 shrink-0" />
          <div>
            <p className="text-sm font-semibold text-slate-900 dark:text-slate-100">BookFlow</p>
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Free and open source (GPL-3.0-or-later) · Android 8.0+
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-x-5 gap-y-2 text-xs font-medium text-slate-600 dark:text-slate-400">
          <a
            href={GITHUB_URLS.releases}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            Releases
          </a>
          <a
            href={GITHUB_URLS.changelog}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            Changelog
          </a>
          <a
            href={GITHUB_URLS.license}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            License
          </a>
          <a
            href={GITHUB_URLS.thirdPartyLicenses}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            Font Licenses
          </a>
          <a
            href={GITHUB_URLS.disclaimer}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            Disclaimer
          </a>
          <a
            href={GITHUB_URLS.issues}
            target="_blank"
            rel="noreferrer"
            className="hover:text-slate-900 dark:hover:text-slate-100 hover:underline underline-offset-4 whitespace-nowrap"
          >
            Issues
          </a>
        </div>
      </div>
    </footer>
  );
}
