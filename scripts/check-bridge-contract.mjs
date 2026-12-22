#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const ktPath = path.join(root, 'android/reader/webview/src/main/kotlin/app/bookflow/reader/webview/ReaderWebViewOwner.kt');
const tsPath = path.join(root, 'android/reader/runtime-js/src/readerRuntime.ts');

const kt = fs.readFileSync(ktPath, 'utf8');
const ts = fs.readFileSync(tsPath, 'utf8');

function extractMatches(src, regex) {
  const out = new Set();
  for (const m of src.matchAll(regex)) {
    if (m[1]) out.add(m[1]);
  }
  return out;
}

// 1. JS -> Kotlin events: sendToKotlin('type', ...) <-> when (type) { "type" -> ... }
const jsEmitted = extractMatches(ts, /sendToKotlin\(\s*['"]([a-zA-Z0-9_]+)['"]/g);
const whenStart = kt.indexOf('when (type)');
if (whenStart < 0) {
  console.error('[FAIL] Could not locate when (type) dispatcher in ReaderWebViewOwner.kt');
  process.exit(1);
}
const ktWhenBlock = kt.slice(whenStart, whenStart + 9000);
const ktHandled = extractMatches(ktWhenBlock, /^\s*"([a-zA-Z0-9_]+)"\s*->/gm);

// 2. Kotlin -> JS commands: sendCommand("type", ...) <-> case 'type':
const ktSent = extractMatches(kt, /sendCommand\(\s*"([a-zA-Z0-9_]+)"/g);
const switchStart = ts.indexOf('switch (data.type)');
if (switchStart < 0) {
  console.error('[FAIL] Could not locate switch (data.type) dispatcher in readerRuntime.ts');
  process.exit(1);
}
const tsSwitchBlock = ts.slice(switchStart, switchStart + 6000);
const jsHandled = extractMatches(tsSwitchBlock, /case\s+['"]([a-zA-Z0-9_]+)['"]\s*:/g);

let failures = 0;

for (const ev of [...jsEmitted].sort()) {
  if (!ktHandled.has(ev)) {
    console.error(`[FAIL] JS emits '${ev}' via sendToKotlin, but Kotlin when(type) has no handler.`);
    failures++;
  }
}
for (const cmd of [...ktSent].sort()) {
  if (!jsHandled.has(cmd)) {
    console.error(`[FAIL] Kotlin sends '${cmd}' via sendCommand, but readerRuntime.ts switch(data.type) has no case.`);
    failures++;
  }
}

console.log(`[OK] JS -> Kotlin events verified (${jsEmitted.size}): ${[...jsEmitted].sort().join(', ')}`);
console.log(`[OK] Kotlin -> JS commands verified (${ktSent.size}): ${[...ktSent].sort().join(', ')}`);

// Report unused Kotlin handlers / JS cases as informational only
const extraKt = [...ktHandled].filter((x) => !jsEmitted.has(x));
if (extraKt.length > 0) {
  console.log(`[INFO] Kotlin handles additional legacy/internal events: ${extraKt.sort().join(', ')}`);
}
const extraJs = [...jsHandled].filter((x) => !ktSent.has(x));
if (extraJs.length > 0) {
  console.log(`[INFO] JS accepts additional commands: ${extraJs.sort().join(', ')}`);
}

if (failures > 0) {
  console.error(`Bridge contract check failed with ${failures} mismatch(es).`);
  process.exit(1);
}
console.log('Bridge contract verified cleanly.');
