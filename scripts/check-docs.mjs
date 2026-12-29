import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const errors = [];

function readText(relPath) {
  return fs.readFileSync(path.join(root, relPath), 'utf8');
}

function listMarkdownFiles(dirRel) {
  const full = path.join(root, dirRel);
  if (!fs.existsSync(full)) return [];
  const results = [];
  for (const entry of fs.readdirSync(full, { withFileTypes: true })) {
    const rel = path.posix.join(dirRel, entry.name);
    if (entry.isDirectory()) {
      results.push(...listMarkdownFiles(rel));
    } else if (entry.name.endsWith('.md')) {
      results.push(rel);
    }
  }
  return results;
}

// 1. Parse real Gradle modules from android/settings.gradle.kts
const settingsText = readText('android/settings.gradle.kts');
const includeMatch = settingsText.match(/include\(([\s\S]*?)\)/);
if (!includeMatch) {
  console.error('[ERROR] Could not parse include(...) block from android/settings.gradle.kts');
  process.exit(1);
}
const validModules = new Set(
  [...includeMatch[1].matchAll(/"(:[a-zA-Z0-9:_-]+)"/g)].map((m) => m[1]),
);

// 2. Parse stable versionName and versionCode from android/app/build.gradle.kts
const gradleText = readText('android/app/build.gradle.kts');
const versionNameMatch = gradleText.match(/versionName\s*=.*\?:\s*"([^"]+)"/);
const versionCodeMatch = gradleText.match(/versionCode\s*=.*\?:\s*(\d+)/);
const stableVersion = versionNameMatch?.[1] ?? '';
const stableCode = versionCodeMatch?.[1] ?? '';

if (!stableVersion || !stableCode) {
  console.error('[ERROR] Could not parse fallback versionName/versionCode from android/app/build.gradle.kts');
  process.exit(1);
}

// 3. Files to validate (skip historical changelogs and user attachments)
const docsToCheck = [
  'README.md',
  'TECH_STACK.md',
  'AGENTS.md',
  ...listMarkdownFiles('docs'),
].filter((rel) => fs.existsSync(path.join(root, rel)));

// Module reference pattern for backticked Gradle module names (e.g. `:core:epub`, `:reader:data`, `:app`)
// Ignore things like `:text` or `:123` by requiring known BookFlow roots or exact `:app` / `:migration`.
const MODULE_REF_RE = /`(:(?:app|migration|core:[a-z0-9_-]+|reader:[a-z0-9_-]+))`/g;
const LINK_RE = /\[[^\]]*\]\(([^)\s]+)(?:\s+"[^"]*")?\)/g;

for (const rel of docsToCheck) {
  const text = readText(rel);
  const lines = text.split(/\r?\n/);
  const dir = path.dirname(path.join(root, rel));

  // Ignore fenced code blocks for link/module checks
  let inFence = false;
  for (let i = 0; i < lines.length; i += 1) {
    const line = lines[i];
    if (/^\s*```/.test(line)) {
      inFence = !inFence;
      continue;
    }
    if (inFence) continue;

    // Check backticked Gradle module names
    for (const match of line.matchAll(MODULE_REF_RE)) {
      const mod = match[1];
      if (!validModules.has(mod)) {
        errors.push(`${rel}:${i + 1}: unknown Gradle module \`${mod}\` (valid: ${[...validModules].join(', ')})`);
      }
    }

    // Check local relative Markdown links
    for (const match of line.matchAll(LINK_RE)) {
      const rawTarget = match[1];
      if (
        rawTarget.startsWith('http://') ||
        rawTarget.startsWith('https://') ||
        rawTarget.startsWith('mailto:') ||
        rawTarget.startsWith('#')
      ) {
        continue;
      }
      const targetNoHash = rawTarget.split('#')[0].split('?')[0];
      if (!targetNoHash) continue;
      const decoded = decodeURIComponent(targetNoHash);
      const resolved = decoded.startsWith('/')
        ? path.join(root, decoded.slice(1))
        : path.resolve(dir, decoded);
      if (!fs.existsSync(resolved)) {
        errors.push(`${rel}:${i + 1}: broken relative link (${rawTarget})`);
      }
    }
  }
}

// 4. Verify docs/ROADMAP.md baseline matches android/app/build.gradle.kts stable version
if (fs.existsSync(path.join(root, 'docs/ROADMAP.md'))) {
  const roadmapText = readText('docs/ROADMAP.md');
  const baselineMatch = roadmapText.match(/\*\*Baseline version:\*\*\s*`([^\s`(]+)\s*\((\d+)\)`/);
  if (!baselineMatch) {
    errors.push('docs/ROADMAP.md: missing **Baseline version:** `x.y.z (code)` header');
  } else if (baselineMatch[1].trim() !== stableVersion || baselineMatch[2].trim() !== stableCode) {
    errors.push(
      `docs/ROADMAP.md: baseline ${baselineMatch[1]} (${baselineMatch[2]}) != android/app/build.gradle.kts ${stableVersion} (${stableCode})`,
    );
  }
}

if (errors.length > 0) {
  console.error('[ERROR] Documentation verification failed:');
  for (const err of errors) {
    console.error(`  - ${err}`);
  }
  process.exit(1);
}

console.log(
  `[OK] Verified ${docsToCheck.length} doc(s), ${validModules.size} Gradle module(s), baseline ${stableVersion} (${stableCode}).`,
);
