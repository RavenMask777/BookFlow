#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const failures = [];

function check(label, cond, detail = '') {
  if (cond) {
    console.log(`[OK] ${label}`);
  } else {
    failures.push(`${label}${detail ? `: ${detail}` : ''}`);
    console.error(`[FAIL] ${label}${detail ? `: ${detail}` : ''}`);
  }
}

// 1. Check all AndroidManifest.xml files for forbidden network/background permissions
const manifestPaths = [];
function walkManifests(dir) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      if (entry.name === 'build' || entry.name === '.gradle') continue;
      walkManifests(full);
    } else if (entry.name === 'AndroidManifest.xml') {
      manifestPaths.push(full);
    }
  }
}
walkManifests(path.join(root, 'android'));

const forbiddenPerms = [
  'android.permission.INTERNET',
  'android.permission.ACCESS_NETWORK_STATE',
  'android.permission.FOREGROUND_SERVICE',
  'android.permission.POST_NOTIFICATIONS',
  'android.permission.READ_PHONE_STATE',
  'android.permission.WAKE_LOCK',
];

for (const mp of manifestPaths) {
  const rel = path.relative(root, mp);
  const xml = fs.readFileSync(mp, 'utf8');
  const found = forbiddenPerms.filter((p) => xml.includes(p));
  check(`Manifest ${rel} has zero forbidden permissions`, found.length === 0, found.join(', '));
}

// 2. Check strict CSP directives in XhtmlPreparedDocument.kt
const xhtmlPath = path.join(root, 'android/core/epub/src/main/kotlin/app/bookflow/core/epub/XhtmlPreparedDocument.kt');
const xhtml = fs.readFileSync(xhtmlPath, 'utf8');
check("CSP sets default-src 'none'", xhtml.includes("default-src 'none'"));
check("CSP gates scripts by nonce", xhtml.includes("script-src 'nonce-$nonce'"));
check("CSP sets object-src 'none'", xhtml.includes("object-src 'none'"));
check("CSP sets form-action 'none'", xhtml.includes("form-action 'none'"));
check("CSP does not allow unsafe-eval", !xhtml.includes("'unsafe-eval'"));

// 3. Check compileSdk / targetSdk / minSdk in android/app/build.gradle.kts
const gradlePath = path.join(root, 'android/app/build.gradle.kts');
const gradle = fs.readFileSync(gradlePath, 'utf8');
const targetMatch = gradle.match(/targetSdk\s*=\s*(\d+)/);
const compileMatch = gradle.match(/compileSdk\s*=\s*(\d+)/);
const targetSdk = targetMatch ? Number(targetMatch[1]) : 0;
const compileSdk = compileMatch ? Number(compileMatch[1]) : 0;
check('targetSdk >= 35', targetSdk >= 35, `got ${targetSdk}`);
check('compileSdk >= 35', compileSdk >= 35, `got ${compileSdk}`);

// 4. Verify all runtime JS bundles contain no fetch/XMLHttpRequest/WebSocket/sendBeacon calls
const runtimeDir = path.join(root, 'android/reader/webview/src/main/assets/runtime');
const runtimeFiles = fs.readdirSync(runtimeDir).filter((f) => f.endsWith('.js')).sort();
check('runtime directory contains reader_runtime.js', runtimeFiles.includes('reader_runtime.js'));
for (const rf of runtimeFiles) {
  const runtimeJs = fs.readFileSync(path.join(runtimeDir, rf), 'utf8');
  check(
    `${rf} has zero network APIs`,
    !/\b(fetch|XMLHttpRequest|WebSocket|EventSource|sendBeacon)\s*\(/.test(runtimeJs)
  );
}

if (failures.length > 0) {
  console.error(`\nSecurity gate failed (${failures.length} issue(s)).`);
  process.exit(1);
}
console.log('\nAndroid security gate verified cleanly.');
