export type InstalledOrigin = 'fresh' | 'v1_6_0' | 'v2_beta';
export type ReleaseChannel = 'stable' | 'alpha' | 'beta' | 'rc';

export interface ParsedReleaseVersion {
  major: number;
  minor: number;
  patch: number;
  channel: ReleaseChannel;
  prereleaseNumber: number | null;
  stage: number;
  versionName: string;
  isPrerelease: boolean;
}

export interface UpgradeRecommendation {
  canUpdateInPlace: boolean;
  preservesLibraryAutomatically: boolean;
  headline: string;
  summary: string;
  steps: string[];
}

export const CURRENT_RELEASE_VERSION = '2.22.0';

const RELEASE_SEMVER_REGEX = /^v?(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.([1-9]\d*))?$/;
const LEGACY_VERSION_CODE_CUTOFF = 22_200; // v2.22.0 shipped using major*10000 + minor*100 + patch
const ANDROID_VERSION_CODE_MAX = 2_147_483_647;

export function parseReleaseVersion(versionName: string): ParsedReleaseVersion {
  const raw = String(versionName ?? '').trim();
  const match = raw.match(RELEASE_SEMVER_REGEX);
  if (!match) {
    throw new Error(
      `Invalid release version "${raw}". Expected vX.Y.Z or vX.Y.Z-(alpha|beta|rc).N`
    );
  }

  const major = Number.parseInt(match[1], 10);
  const minor = Number.parseInt(match[2], 10);
  const patch = Number.parseInt(match[3], 10);
  if (minor > 99 || patch > 99) {
    throw new Error(`Minor (${minor}) and patch (${patch}) must be between 0 and 99.`);
  }

  const channelRaw = match[4] as 'alpha' | 'beta' | 'rc' | undefined;
  const prereleaseNumber = match[5] ? Number.parseInt(match[5], 10) : null;

  let channel: ReleaseChannel = 'stable';
  let stage = 99;
  if (channelRaw && prereleaseNumber !== null) {
    channel = channelRaw;
    if (channelRaw === 'alpha') {
      if (prereleaseNumber < 1 || prereleaseNumber > 29) {
        throw new Error(`Alpha pre-release number must be 1..29 (got ${prereleaseNumber}).`);
      }
      stage = prereleaseNumber;
    } else if (channelRaw === 'beta') {
      if (prereleaseNumber < 1 || prereleaseNumber > 29) {
        throw new Error(`Beta pre-release number must be 1..29 (got ${prereleaseNumber}).`);
      }
      stage = 30 + prereleaseNumber;
    } else if (channelRaw === 'rc') {
      if (prereleaseNumber < 1 || prereleaseNumber > 38) {
        throw new Error(`RC pre-release number must be 1..38 (got ${prereleaseNumber}).`);
      }
      stage = 60 + prereleaseNumber;
    }
  }

  const normalized =
    channel === 'stable'
      ? `${major}.${minor}.${patch}`
      : `${major}.${minor}.${patch}-${channel}.${prereleaseNumber}`;

  return {
    major,
    minor,
    patch,
    channel,
    prereleaseNumber,
    stage,
    versionName: normalized,
    isPrerelease: channel !== 'stable',
  };
}

export function isPrereleaseVersion(versionName: string): boolean {
  return parseReleaseVersion(versionName).isPrerelease;
}

/**
 * Computes Android's strictly monotonic versionCode.
 *
 * - Historical stable releases <= v2.22.0 keep legacy major*10000 + minor*100 + patch
 *   so v1.6.0 (10600) through v2.22.0 (22200) match the actually shipped APKs.
 * - All releases after v2.22.0 use the 2-digit stage slot formula:
 *     major * 1_000_000 + minor * 10_000 + patch * 100 + stage
 *   where alpha.1..29 -> 1..29, beta.1..29 -> 31..59, rc.1..38 -> 61..98, stable -> 99.
 */
export function computeReleaseVersionCode(versionName: string): number {
  const parsed = parseReleaseVersion(versionName);
  const legacyCode = parsed.major * 10_000 + parsed.minor * 100 + parsed.patch;

  if (parsed.isPrerelease && legacyCode <= LEGACY_VERSION_CODE_CUTOFF) {
    throw new Error(
      `Pre-release versions are only supported after v2.22.0 (got "${parsed.versionName}").`
    );
  }

  const code =
    !parsed.isPrerelease && legacyCode <= LEGACY_VERSION_CODE_CUTOFF
      ? Math.max(1, legacyCode)
      : parsed.major * 1_000_000 + parsed.minor * 10_000 + parsed.patch * 100 + parsed.stage;

  if (!Number.isSafeInteger(code) || code <= 0 || code > ANDROID_VERSION_CODE_MAX) {
    throw new Error(`Computed versionCode ${code} is outside Android Int32 range.`);
  }
  return code;
}

export const CURRENT_RELEASE_VERSION_CODE = computeReleaseVersionCode(CURRENT_RELEASE_VERSION);
export const CURRENT_RELEASE_APK_NAME = `BookFlow-v${CURRENT_RELEASE_VERSION}-universal.apk`;

export function evaluateUpgradePath(origin: InstalledOrigin): UpgradeRecommendation {
  switch (origin) {
    case 'v1_6_0':
      return {
        canUpdateInPlace: true,
        preservesLibraryAutomatically: true,
        headline: 'Direct in-place upgrade over BookFlow v1.6.0 & v2.x',
        summary: `Install ${CURRENT_RELEASE_APK_NAME} directly over v1.6.0 or any earlier v2.x release without uninstalling. Package ID (app.bookflow.reader) and release signing certificate remain identical.`,
        steps: [
          'Optional safety step: export a JSON backup before updating.',
          `Download ${CURRENT_RELEASE_APK_NAME} from GitHub Releases (Latest) and install directly without uninstalling.`,
          `Open BookFlow ${CURRENT_RELEASE_VERSION} once: existing v2.x data stays intact, and v1.6.0 IndexedDB libraries migrate automatically.`,
        ],
      };
    case 'v2_beta':
      return {
        canUpdateInPlace: false,
        preservesLibraryAutomatically: false,
        headline: 'Separate side-by-side beta / debug CI package',
        summary: `Debug CI builds (app.bookflow.reader.debug) and early 2.0 prototype builds (app.bookflow.reader.beta) install side-by-side with debug signing. Export a JSON backup, then restore it into public v${CURRENT_RELEASE_VERSION}.`,
        steps: [
          'Open the Bookshelf drawer in your debug or beta build and tap Export Reading Backup (.json).',
          `Install ${CURRENT_RELEASE_APK_NAME} (app.bookflow.reader, release-signed).`,
          `Open BookFlow ${CURRENT_RELEASE_VERSION}, import your EPUBs or restore the .json backup, then remove the side-by-side build when ready.`,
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
          `Download ${CURRENT_RELEASE_APK_NAME} from GitHub Releases (Latest) on Android 8.0 or newer.`,
          'Approve installation from your browser or file manager when prompted.',
          'Launch BookFlow and import EPUB, TXT, or FB2 books straight from local storage.',
        ],
      };
  }
}
