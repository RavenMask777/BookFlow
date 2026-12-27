import { readFileSync, existsSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { resolve } from 'node:path';

const skipGit = process.argv.includes('--no-git');
const allowAhead = process.argv.includes('--allow-ahead');
const root = process.cwd();

function readText(relPath) {
  return readFileSync(resolve(root, relPath), 'utf8');
}

function toVersionCode(version) {
  const parts = String(version || '')
    .split('.')
    .map((p) => Number.parseInt(p, 10));
  if (parts.length !== 3 || parts.some((n) => !Number.isFinite(n) || n < 0)) {
    return -1;
  }
  return parts[0] * 10000 + parts[1] * 100 + parts[2];
}

const checks = [];

// 1. package.json
const pkg = JSON.parse(readText('package.json'));
const pkgVersion = String(pkg.version || '').trim();
checks.push({ source: 'package.json', version: pkgVersion });

// 2. android/app/build.gradle.kts
const gradleText = readText('android/app/build.gradle.kts');
const gradleMatch = gradleText.match(/versionName\s*=.*?"(\d+\.\d+\.\d+)"/);
const gradleVersion = gradleMatch ? gradleMatch[1] : '';
checks.push({ source: 'android/app/build.gradle.kts', version: gradleVersion });

// 3. README.md badge + download section (DOC-1)
const readmeText = readText('README.md');
const readmeMatch = readmeText.match(/img\.shields\.io\/badge\/version-v(\d+\.\d+\.\d+)-/);
const readmeVersion = readmeMatch ? readmeMatch[1] : '';
checks.push({ source: 'README.md (badge)', version: readmeVersion });

const readmeLatestMatch = readmeText.match(/\[BookFlow v(\d+\.\d+\.\d+) on GitHub Releases\]/);
checks.push({ source: 'README.md (download latest)', version: readmeLatestMatch ? readmeLatestMatch[1] : '' });

const readmeApkMatches = [...readmeText.matchAll(/BookFlow-v(\d+\.\d+\.\d+)-universal\.apk/g)].map((m) => m[1]);
const readmeApkVersion = readmeApkMatches.length > 0 && readmeApkMatches.every((v) => v === readmeApkMatches[0])
  ? readmeApkMatches[0]
  : '';
checks.push({ source: 'README.md (download APK names)', version: readmeApkVersion });

const readmeCodeMatch = readmeText.match(/\*\*Version Code\*\*:\s*`(\d+)`/);
const gradleCodeMatch = gradleText.match(/versionCode\s*=.*?:\s*(\d+)/);
const readmeCode = readmeCodeMatch ? readmeCodeMatch[1] : '';
const gradleCode = gradleCodeMatch ? gradleCodeMatch[1] : '';
const codeCheckMismatch = !readmeCode || !gradleCode || readmeCode !== gradleCode;
if (codeCheckMismatch) {
  console.log(`[MISMATCH] README.md (versionCode): ${readmeCode || '<missing>'} vs gradle ${gradleCode || '<missing>'}`);
} else {
  console.log(`[OK] README.md (versionCode): ${readmeCode}`);
}

// 4. CHANGELOG.md newest heading
const changelogText = readText('CHANGELOG.md');
const changelogMatch = changelogText.match(/^## \[(\d+\.\d+\.\d+)\]/m);
const changelogVersion = changelogMatch ? changelogMatch[1] : '';
checks.push({ source: 'CHANGELOG.md (newest heading)', version: changelogVersion });

// 5. RELEASE_NOTES.md title
const releaseNotesText = readText('RELEASE_NOTES.md');
const releaseNotesMatch = releaseNotesText.match(/^# BookFlow v(\d+\.\d+\.\d+)\b/m);
const releaseNotesVersion = releaseNotesMatch ? releaseNotesMatch[1] : '';
checks.push({ source: 'RELEASE_NOTES.md (title)', version: releaseNotesVersion });

// 6. src/utils/releaseHelpers.ts (web showcase portal release constant)
const releaseHelpersText = readText('src/utils/releaseHelpers.ts');
const releaseHelpersMatch = releaseHelpersText.match(/CURRENT_RELEASE_VERSION\s*=\s*['"](\d+\.\d+\.\d+)['"]/);
const releaseHelpersVersion = releaseHelpersMatch ? releaseHelpersMatch[1] : '';
checks.push({ source: 'src/utils/releaseHelpers.ts', version: releaseHelpersVersion });

// 6. Latest semver git tag (vX.Y.Z)
let gitCheck = null;
if (!skipGit && existsSync(resolve(root, '.git'))) {
  try {
    const out = execFileSync(
      'git',
      ['tag', '-l', 'v[0-9]*.[0-9]*.[0-9]*', '--sort=-v:refname'],
      { cwd: root, encoding: 'utf8' }
    ).trim();
    const latestTag = out.split('\n').map((s) => s.trim()).find(Boolean) || '';
    const tagMatch = latestTag.match(/^v(\d+\.\d+\.\d+)$/);
    gitCheck = { source: 'git tag (latest vX.Y.Z)', version: tagMatch ? tagMatch[1] : '' };
  } catch (err) {
    console.error(`Failed to read git tags: ${err instanceof Error ? err.message : String(err)}`);
    process.exit(1);
  }
} else if (!skipGit) {
  console.log('Skipping git tag check (.git directory not present).');
}

const expected = pkgVersion;
const expectedCode = toVersionCode(expected);
const missing = checks.filter((c) => !c.version);
const mismatched = checks.filter((c) => c.version !== expected);

for (const c of checks) {
  const status = c.version && c.version === expected ? 'OK' : 'MISMATCH';
  console.log(`[${status}] ${c.source}: ${c.version || '<missing>'}`);
}

let gitFailed = false;
if (gitCheck) {
  const tagCode = toVersionCode(gitCheck.version);
  if (!gitCheck.version || tagCode < 0) {
    console.log(`[MISMATCH] ${gitCheck.source}: <missing>`);
    gitFailed = true;
  } else if (gitCheck.version === expected) {
    console.log(`[OK] ${gitCheck.source}: ${gitCheck.version}`);
  } else if (allowAhead && expectedCode >= tagCode) {
    console.log(`[OK] ${gitCheck.source}: ${gitCheck.version} (repo ahead: ${expected})`);
  } else if (allowAhead) {
    console.log(`[BEHIND] ${gitCheck.source}: ${gitCheck.version} (repo ${expected} is older)`);
    gitFailed = true;
  } else {
    console.log(`[MISMATCH] ${gitCheck.source}: ${gitCheck.version}`);
    gitFailed = true;
  }
}

if (!expected || expectedCode < 0 || missing.length > 0 || mismatched.length > 0 || gitFailed || codeCheckMismatch) {
  console.error(
    `\nVersion sync check failed! All file sources must agree on "${expected || '<valid X.Y.Z>'}"${allowAhead ? ' and not trail the latest git tag' : ', including the latest git tag'}.`
  );
  process.exit(1);
}

const totalSources = checks.length + (gitCheck ? 1 : 0);
console.log(
  `\nVersion sync verified: all ${totalSources} sources ${allowAhead ? 'satisfy' : 'agree on'} v${expected}.`
);

