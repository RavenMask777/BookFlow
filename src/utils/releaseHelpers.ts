export type InstalledOrigin = 'fresh' | 'v1_6_0' | 'v2_beta';

export interface UpgradeRecommendation {
  canUpdateInPlace: boolean;
  preservesLibraryAutomatically: boolean;
  headline: string;
  summary: string;
  steps: string[];
}

export const CURRENT_RELEASE_VERSION = '2.14.0';

export function computeReleaseVersionCode(versionName: string): number {
  const cleaned =
    (versionName || CURRENT_RELEASE_VERSION).replace(/^v/i, '').replace(/[^0-9.]/g, '') ||
    CURRENT_RELEASE_VERSION;
  const parts = cleaned.split('.').map((part) => Math.max(0, parseInt(part, 10) || 0));
  const major = parts[0] || 0;
  const minor = parts[1] || 0;
  const patch = parts[2] || 0;
  return Math.max(1, major * 10000 + minor * 100 + patch);
}

export const CURRENT_RELEASE_VERSION_CODE = computeReleaseVersionCode(CURRENT_RELEASE_VERSION);
export const CURRENT_RELEASE_APK_NAME = `BookFlow-v${CURRENT_RELEASE_VERSION}-universal.apk`;

export function evaluateUpgradePath(origin: InstalledOrigin): UpgradeRecommendation {
  switch (origin) {
    case 'v1_6_0':
      return {
        canUpdateInPlace: true,
        preservesLibraryAutomatically: true,
        headline: 'Direct in-place upgrade over BookFlow v1.6.0',
        summary: `Install ${CURRENT_RELEASE_APK_NAME} directly over v1.6.0 without uninstalling. Package ID (app.bookflow.reader) and release signing certificate remain identical.`,
        steps: [
          'Optional safety step: export a JSON backup inside v1.6.0 before updating.',
          `Download ${CURRENT_RELEASE_APK_NAME} from GitHub Releases and install directly without uninstalling.`,
          `Open BookFlow ${CURRENT_RELEASE_VERSION} once: the read-only IndexedDB migrator copies books, progress, bookmarks, annotations, glossaries, and settings automatically.`,
        ],
      };
    case 'v2_beta':
      return {
        canUpdateInPlace: false,
        preservesLibraryAutomatically: false,
        headline: 'Separate side-by-side beta package (.beta)',
        summary: `Earlier 2.0 alpha/beta prototype builds used applicationId app.bookflow.reader.beta with debug signing. Export a JSON backup from your beta build, then import it into public v${CURRENT_RELEASE_VERSION}.`,
        steps: [
          'Open the Bookshelf drawer in the beta build and tap Export Reading Backup (.json).',
          `Install ${CURRENT_RELEASE_APK_NAME} (app.bookflow.reader, release-signed).`,
          `Open BookFlow ${CURRENT_RELEASE_VERSION}, import your EPUBs or restore the .json backup, then remove the old beta build when ready.`,
        ],
      };
    case 'fresh':
    default:
      return {
        canUpdateInPlace: true,
        preservesLibraryAutomatically: true,
        headline: 'Clean installation on Android 8.0+',
        summary:
          'Ships as one universal pure-DEX APK with zero network permissions, 11 bundled OFL-1.1 WOFF2 fonts, and built-in sample test books.',
        steps: [
          `Download ${CURRENT_RELEASE_APK_NAME} from GitHub Releases on Android 8.0 or newer.`,
          'Approve installation from your browser or file manager when prompted.',
          'Launch BookFlow and tap Import EPUB to load books straight from local storage.',
        ],
      };
  }
}
