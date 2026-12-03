#!/usr/bin/env node
/**
 * Installs the BookFlowTts native plugin into the generated Capacitor Android
 * project, so the APK can actually speak and can list the TTS engines installed
 * on the phone.
 *
 * Why a script: the Android project is not committed. `.github/workflows/release-apk.yml`
 * runs `npx cap add android` on every build, so anything dropped into `android/`
 * by hand disappears on the next build. This runs after `cap add` and wires the
 * plugin in deterministically.
 *
 * Usage (from the repo root, after `npx cap add android`):
 *   node scripts/install-tts-plugin.mjs
 *
 * Exits non-zero if anything it needs is missing, so the build fails loudly
 * instead of silently shipping an APK without speech.
 */

import { existsSync, readFileSync, writeFileSync, mkdirSync, readdirSync, statSync } from 'node:fs';
import { join } from 'node:path';

const ROOT = process.cwd();
const ANDROID = join(ROOT, 'android');
const PLUGIN_SRC = join(ROOT, 'android-plugin', 'src', 'main', 'java', 'com', 'bookflow', 'tts');
const PLUGIN_PKG_DIR = join('com', 'bookflow', 'tts');

function fail(message) {
  console.error(`[tts-plugin] ERROR: ${message}`);
  process.exit(1);
}

function log(message) {
  console.log(`[tts-plugin] ${message}`);
}

if (!existsSync(ANDROID)) {
  fail('android/ not found. Run `npx cap add android` first.');
}
if (!existsSync(PLUGIN_SRC)) {
  fail(`plugin sources not found at ${PLUGIN_SRC}`);
}

/* ------------------------------------------------------------------ */
/* 1. Locate the generated Java source root and MainActivity           */
/* ------------------------------------------------------------------ */

const javaRoot = join(ANDROID, 'app', 'src', 'main', 'java');
if (!existsSync(javaRoot)) {
  fail(`Java source root not found at ${javaRoot}`);
}

function findFile(dir, fileName) {
  const stack = [dir];
  while (stack.length > 0) {
    const current = stack.pop();
    let entries;
    try {
      entries = readdirSync(current);
    } catch {
      continue;
    }
    for (const entry of entries) {
      const full = join(current, entry);
      let info;
      try {
        info = statSync(full);
      } catch {
        continue;
      }
      if (info.isDirectory()) stack.push(full);
      else if (entry === fileName) return full;
    }
  }
  return null;
}

const mainActivityPath = findFile(javaRoot, 'MainActivity.java');
const mainActivityKtPath = mainActivityPath ? null : findFile(javaRoot, 'MainActivity.kt');
if (!mainActivityPath && !mainActivityKtPath) {
  fail('MainActivity.java/.kt not found under android/app/src/main/java');
}

/* ------------------------------------------------------------------ */
/* 2. Copy the plugin sources                                          */
/* ------------------------------------------------------------------ */

const destDir = join(javaRoot, PLUGIN_PKG_DIR);
mkdirSync(destDir, { recursive: true });

let copied = 0;
for (const entry of readdirSync(PLUGIN_SRC)) {
  if (!entry.endsWith('.java')) continue;
  writeFileSync(join(destDir, entry), readFileSync(join(PLUGIN_SRC, entry)));
  copied += 1;
  log(`copied ${entry}`);
}
if (copied === 0) fail('no .java files found to copy');

/* ------------------------------------------------------------------ */
/* 3. Register the plugin in MainActivity                              */
/* ------------------------------------------------------------------ */

const IMPORT_LINE = 'import com.bookflow.tts.BookFlowTtsPlugin;';
const REGISTER_LINE = 'registerPlugin(BookFlowTtsPlugin.class);';

if (!mainActivityPath) {
  fail('MainActivity.kt found — add registerPlugin(BookFlowTtsPlugin.class) manually');
}

let source = readFileSync(mainActivityPath, 'utf8');

if (!source.includes(IMPORT_LINE)) {
  const pkgMatch = source.match(/^package\s+[\w.]+\s*;\s*$/m);
  if (!pkgMatch) fail('could not find the package declaration in MainActivity.java');
  source = source.replace(pkgMatch[0], `${pkgMatch[0]}\n\n${IMPORT_LINE}`);
  log('added plugin import');
}

if (!source.includes(REGISTER_LINE)) {
  // Register before super.onCreate() so the bridge picks the plugin up.
  const onCreateRe = /(void\s+onCreate\s*\([^)]*\)\s*\{\s*\n)(\s*)/;
  const match = source.match(onCreateRe);
  if (match) {
    const indent = match[2] || '        ';
    source = source.replace(onCreateRe, `$1${indent}${REGISTER_LINE}\n${indent}`);
  } else {
    const classMatch = source.match(/class\s+MainActivity\s+extends\s+BridgeActivity\s*\{/);
    if (!classMatch) fail('MainActivity does not extend BridgeActivity');
    const body =
      `\n    @Override\n    public void onCreate(Bundle savedInstanceState) {\n` +
      `        ${REGISTER_LINE}\n        super.onCreate(savedInstanceState);\n    }\n`;
    source = source.replace(classMatch[0], `${classMatch[0]}${body}`);
    if (!source.includes('import android.os.Bundle;')) {
      source = source.replace(IMPORT_LINE, `${IMPORT_LINE}\nimport android.os.Bundle;`);
    }
  }
  if (!source.includes(REGISTER_LINE)) {
    fail('failed to insert registerPlugin(...) into MainActivity');
  }
  log('registered BookFlowTtsPlugin');
} else {
  log('plugin already registered');
}

writeFileSync(mainActivityPath, source);

/* ------------------------------------------------------------------ */
/* 3b. Ensure androidx.media is on the classpath (MediaStyle)          */
/* ------------------------------------------------------------------ */

const gradleFiles = [
  join(ANDROID, 'app', 'build.gradle'),
  join(ANDROID, 'app', 'build.gradle.kts'),
].filter((f) => existsSync(f));

if (gradleFiles.length === 0) {
  fail('app/build.gradle(.kts) not found');
}

const MEDIA_DEP = 'androidx.media:media:1.7.0';
let mediaAdded = false;
for (const file of gradleFiles) {
  let gradle = readFileSync(file, 'utf8');
  if (gradle.includes(MEDIA_DEP) || gradle.includes('androidx.media:media')) continue;
  const line = file.endsWith('.kts')
    ? `    implementation("${MEDIA_DEP}")\n`
    : `    implementation "${MEDIA_DEP}"\n`;
  if (!/dependencies\s*\{/.test(gradle)) continue;
  gradle = gradle.replace(/dependencies\s*\{/, (m) => `${m}\n${line}`);
  writeFileSync(file, gradle);
  mediaAdded = true;
  log(`added ${MEDIA_DEP} to ${file.split('/').pop()}`);
}
if (!mediaAdded) log('androidx.media already present or not needed');

/* ------------------------------------------------------------------ */
/* 4. Patch AndroidManifest.xml                                        */
/* ------------------------------------------------------------------ */

const manifestPath = join(ANDROID, 'app', 'src', 'main', 'AndroidManifest.xml');
if (!existsSync(manifestPath)) fail(`manifest not found at ${manifestPath}`);

let manifest = readFileSync(manifestPath, 'utf8');

const permissions = [
  'android.permission.POST_NOTIFICATIONS',
  'android.permission.FOREGROUND_SERVICE',
  'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK',
];

for (const permission of permissions) {
  if (manifest.includes(permission)) continue;
  manifest = manifest.replace(
    /<application/,
    `    <uses-permission android:name="${permission}" />\n\n    <application`
  );
  log(`added permission ${permission}`);
}

// Android 11+ hides TTS engine services unless they are queryable.
if (!manifest.includes('android.intent.action.TTS_SERVICE')) {
  manifest = manifest.replace(
    /<application/,
    `    <queries>\n        <intent>\n            <action android:name="android.intent.action.TTS_SERVICE" />\n        </intent>\n    </queries>\n\n    <application`
  );
  log('added TTS_SERVICE <queries>');
}

// The foreground playback service.
if (!manifest.includes('TtsPlaybackService')) {
  manifest = manifest.replace(
    /<\/application>/,
    `        <service\n            android:name="com.bookflow.tts.TtsPlaybackService"\n            android:exported="false"\n            android:foregroundServiceType="mediaPlayback" />\n    </application>`
  );
  log('registered TtsPlaybackService');
}

writeFileSync(manifestPath, manifest);

log('done — the APK will now list installed TTS engines and speak through them');
