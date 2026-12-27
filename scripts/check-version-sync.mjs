import { readFileSync, existsSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { resolve } from 'node:path';

const skipGit = process.argv.includes('--no-git');
const allowAhead = process.argv.includes('--allow-ahead');
const prereleaseFlag = process.argv.includes('--prerelease');
const targetTagIdx = process.argv.indexOf('--target-tag');
const targetTagArg = targetTagIdx >= 0 ? String(process.argv[targetTagIdx + 1] || '').trim() : '';
const root = process.cwd();

const SEMVER_RE = /^v?(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.([1-9]\d*))?$/;
const LEGACY_CUTOFF_CODE = 22_200; // v2.22.0 shipped under legacy major*10000+minor*100+patch
const ANDROID_INT_MAX = 2_147_483_647;

function readText(relPath) {
  return readFileSync(resolve(root, relPath), 'utf8');
}

function parseVersion(version) {
  const match = String(version || '').trim().match(SEMVER_RE);
  if (!match) return null;
  const major = Number.parseInt(match[1], 10);
  const minor = Number.parseInt(match[2], 10);
  const patch = Number.parseInt(match[3], 10);
  const channel = match[4] || '';
  const preNum = match[5] ? Number.parseInt(match[5], 10) : 0;
  if (minor > 99 || patch > 99) return null;

  let stage = 99;
  if (channel === 'alpha') {
    if (preNum < 1 || preNum > 29) return null;
    stage = preNum;
  } else if (channel === 'beta') {
    if (preNum < 1 || preNum > 29) return null;
    stage = 30 + preNum;
  } else if (channel === 'rc') {
    if (preNum < 1 || preNum > 38) return null;
    stage = 60 + preNum;
  }

  const legacyCode = major * 10_000 + minor * 100 + patch;
  if (channel && legacyCode <= LEGACY_CUTOFF_CODE) return null;
  const code = !channel && legacyCode <= LEGACY_CUTOFF_CODE
    ? Math.max(1, legacyCode)
    : major * 1_000_000 + minor * 10_000 + patch * 100 + stage;
  if (!Number.isSafeInteger(code) || code > ANDROID_INT_MAX) return null;

  return {
    normalized: `${major}.${minor}.${patch}${channel ? `-${channel}.${preNum}` : ''}`,
    major,
    minor,
    patch,
    channel,
    preNum,
    stage,
    isPrerelease: Boolean(channel),
    code,
  };
}

// 1. package.json
const pkg = JSON.parse(readText('package.json'));
const pkgVersion = String(pkg.version || '').trim();
const pkgParsed = parseVersion(pkgVersion);

if (!pkgParsed) {
  console.error(`[ERROR] Invalid package.json version "${pkgVersion}". Expected X.Y.Z or X.Y.Z-(alpha|beta|rc).N within valid stage bounds.`);
  process.exit(1);
}

const isPrereleaseMode = prereleaseFlag || pkgParsed.isPrerelease;

// 2. Stable-facing sources
const gradleText = readText('android/app/build.gradle.kts');
const gradleMatch = gradleText.match(/versionName\s*=.*?"(\d+\.\d+\.\d+(?:-(?:alpha|beta|rc)\.[1-9]\d*)?)"/);
const gradleVersion = gradleMatch ? gradleMatch[1] : '';

const readmeText = readText('README.md');
const readmeMatch = readmeText.match(/img\.shields\.io\/badge\/version-v(\d+\.\d+\.\d+)-/);
const readmeVersion = readmeMatch ? readmeMatch[1] : '';

const readmeLatestMatch = readmeText.match(/\[BookFlow v(\d+\.\d+\.\d+) on GitHub Releases\]/);
const readmeLatestVersion = readmeLatestMatch ? readmeLatestMatch[1] : '';

const readmeApkMatches = [...readmeText.matchAll(/BookFlow-v(\d+\.\d+\.\d+)-universal\.apk/g)].map((m) => m[1]);
const readmeApkVersion = readmeApkMatches.length > 0 && readmeApkMatches.every((v) => v === readmeApkMatches[0])
  ? readmeApkMatches[0]
  : '';

const readmeCodeMatch = readmeText.match(/\*\*Version Code\*\*:\s*`(\d+)`/);
const gradleCodeMatch = gradleText.match(/versionCode\s*=.*?:\s*(\d+)/);
const readmeCode = readmeCodeMatch ? readmeCodeMatch[1] : '';
const gradleCode = gradleCodeMatch ? gradleCodeMatch[1] : '';

const changelogText = readText('CHANGELOG.md');
const changelogMatch = changelogText.match(/^## \[(\d+\.\d+\.\d+(?:-(?:alpha|beta|rc)\.[1-9]\d*)?)\]/m);
const changelogVersion = changelogMatch ? changelogMatch[1] : '';

const releaseNotesText = readText('RELEASE_NOTES.md');
const releaseNotesMatch = releaseNotesText.match(/^# BookFlow v(\d+\.\d+\.\d+(?:-(?:alpha|beta|rc)\.[1-9]\d*)?)\b/m);
const releaseNotesVersion = releaseNotesMatch ? releaseNotesMatch[1] : '';

const releaseHelpersText = readText('src/utils/releaseHelpers.ts');
const releaseHelpersMatch = releaseHelpersText.match(/CURRENT_RELEASE_VERSION\s*=\s*['"](\d+\.\d+\.\d+)['"]/);
const releaseHelpersVersion = releaseHelpersMatch ? releaseHelpersMatch[1] : '';

if (isPrereleaseMode) {
  // Pre-release builds must NOT force README.md / GitHub Pages to advertise pre-release as Latest.
  const targetVersion = targetTagArg ? targetTagArg.replace(/^v/, '') : pkgVersion;
  const targetParsed = parseVersion(targetVersion);
  if (!targetParsed || !targetParsed.isPrerelease) {
    console.error(`[ERROR] Invalid pre-release target "${targetTagArg || pkgVersion}". Expected vX.Y.Z-(alpha|beta|rc).N.`);
    process.exit(1);
  }

  const stableExpected = releaseHelpersVersion || readmeVersion;
  const stableParsed = parseVersion(stableExpected);
  if (!stableParsed || stableParsed.isPrerelease) {
    console.error(`[ERROR] Public stable baseline in src/utils/releaseHelpers.ts / README.md is invalid: "${stableExpected}".`);
    process.exit(1);
  }

  if (targetParsed.code <= stableParsed.code) {
    console.error(`[ERROR] Pre-release ${targetParsed.normalized} (${targetParsed.code}) must be strictly newer than stable baseline ${stableParsed.normalized} (${stableParsed.code}).`);
    process.exit(1);
  }

  const stableChecks = [
    { source: 'README.md (badge)', version: readmeVersion },
    { source: 'README.md (download latest)', version: readmeLatestVersion },
    { source: 'README.md (download APK names)', version: readmeApkVersion },
    { source: 'src/utils/releaseHelpers.ts', version: releaseHelpersVersion },
  ];

  const badStable = stableChecks.filter((c) => !c.version || c.version !== stableExpected);
  for (const c of stableChecks) {
    console.log(`[${c.version === stableExpected ? 'OK' : 'MISMATCH'}] ${c.source} (stable showcase): ${c.version || '<missing>'}`);
  }
  console.log(`[OK] Pre-release target: v${targetParsed.normalized} (versionCode ${targetParsed.code} > stable ${stableParsed.code})`);
  console.log(`[OK] Public showcase remains locked to stable v${stableParsed.normalized}`);

  if (badStable.length > 0) {
    console.error('\nPre-release check failed: stable public showcase files are out of sync with each other.');
    process.exit(1);
  }
  process.exit(0);
}

// Strict stable sync mode
const checks = [
  { source: 'package.json', version: pkgVersion },
  { source: 'android/app/build.gradle.kts', version: gradleVersion },
  { source: 'README.md (badge)', version: readmeVersion },
  { source: 'README.md (download latest)', version: readmeLatestVersion },
  { source: 'README.md (download APK names)', version: readmeApkVersion },
  { source: 'CHANGELOG.md (newest heading)', version: changelogVersion },
  { source: 'RELEASE_NOTES.md (title)', version: releaseNotesVersion },
  { source: 'src/utils/releaseHelpers.ts', version: releaseHelpersVersion },
];

const codeCheckMismatch = !readmeCode || !gradleCode || readmeCode !== gradleCode || Number.parseInt(gradleCode, 10) !== pkgParsed.code;
if (codeCheckMismatch) {
  console.log(`[MISMATCH] README.md/gradle versionCode: readme=${readmeCode || '<missing>'}, gradle=${gradleCode || '<missing>'}, expected=${pkgParsed.code}`);
} else {
  console.log(`[OK] README.md & gradle versionCode: ${readmeCode}`);
}

let gitCheck = null;
if (!skipGit && existsSync(resolve(root, '.git'))) {
  try {
    const out = execFileSync(
      'git',
      ['tag', '-l', 'v[0-9]*.[0-9]*.[0-9]*', '--sort=-v:refname'],
      { cwd: root, encoding: 'utf8' }
    ).trim();
    const stableTags = out
      .split('\n')
      .map((s) => s.trim())
      .map((t) => ({ tag: t, parsed: parseVersion(t) }))
      .filter((entry) => entry.parsed && !entry.parsed.isPrerelease)
      .sort((a, b) => b.parsed.code - a.parsed.code);
    const highest = stableTags[0] || null;
    gitCheck = { source: 'git tag (latest stable vX.Y.Z)', version: highest ? highest.parsed.normalized : '', code: highest ? highest.parsed.code : -1 };
  } catch (err) {
    console.error(`Failed to read git tags: ${err instanceof Error ? err.message : String(err)}`);
    process.exit(1);
  }
} else if (!skipGit) {
  console.log('Skipping git tag check (.git directory not present).');
}

const expected = pkgVersion;
const missing = checks.filter((c) => !c.version);
const mismatched = checks.filter((c) => c.version !== expected);

for (const c of checks) {
  const status = c.version && c.version === expected ? 'OK' : 'MISMATCH';
  console.log(`[${status}] ${c.source}: ${c.version || '<missing>'}`);
}

let gitFailed = false;
if (gitCheck) {
  if (!gitCheck.version || gitCheck.code < 0) {
    console.log(`[MISMATCH] ${gitCheck.source}: <missing>`);
    gitFailed = true;
  } else if (gitCheck.version === expected) {
    console.log(`[OK] ${gitCheck.source}: ${gitCheck.version}`);
  } else if (allowAhead && pkgParsed.code >= gitCheck.code) {
    console.log(`[OK] ${gitCheck.source}: ${gitCheck.version} (repo ahead: ${expected})`);
  } else if (allowAhead) {
    console.log(`[BEHIND] ${gitCheck.source}: ${gitCheck.version} (repo ${expected} is older)`);
    gitFailed = true;
  } else {
    console.log(`[MISMATCH] ${gitCheck.source}: ${gitCheck.version}`);
    gitFailed = true;
  }
}

if (missing.length > 0 || mismatched.length > 0 || gitFailed || codeCheckMismatch) {
  console.error(
    `\nVersion sync check failed! All stable file sources must agree on "${expected}" (versionCode ${pkgParsed.code})${allowAhead ? ' and not trail the latest stable git tag' : ', including the latest stable git tag'}.`
  );
  process.exit(1);
}

const totalSources = checks.length + (gitCheck ? 1 : 0);
console.log(
  `\nVersion sync verified: all ${totalSources} sources ${allowAhead ? 'satisfy' : 'agree on'} v${expected} (versionCode ${pkgParsed.code}).`
);
