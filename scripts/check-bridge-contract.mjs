#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

const root = process.cwd();
const ktPath = path.join(root, 'android/reader/webview/src/main/kotlin/app/bookflow/reader/webview/ReaderWebViewOwner.kt');
const tsPath = path.join(root, 'android/reader/runtime-js/src/readerRuntime.ts');
const tsEmitPaths = [
  tsPath,
  path.join(root, 'android/reader/runtime-js/src/runtimeImages.ts'),
  path.join(root, 'android/reader/runtime-js/src/runtimeExtras.ts'),
];
const schemaPath = path.join(root, 'schemas/bridge-contract.schema.json');

const kt = fs.readFileSync(ktPath, 'utf8');
const ts = fs.readFileSync(tsPath, 'utf8');
const tsAllEmit = tsEmitPaths.map((p) => fs.readFileSync(p, 'utf8')).join('\n');
const schema = JSON.parse(fs.readFileSync(schemaPath, 'utf8'));

function extractMatches(src, regex) {
  const out = new Set();
  for (const m of src.matchAll(regex)) {
    if (m[1]) out.add(m[1]);
  }
  return out;
}

// 1. JS -> Kotlin events: sendToKotlin('type', ...) <-> when (type) { "type" -> ... }
const jsEmitted = extractMatches(tsAllEmit, /sendToKotlin\(\s*['"]([a-zA-Z0-9_]+)['"]/g);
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

// 3. Schema-first contract keys
const schemaJsToKt = new Set(Object.keys(schema['x-jsToKotlinEvents'] || {}));
const schemaKtToJs = new Set(Object.keys(schema['x-kotlinToJsCommands'] || {}));

let failures = 0;

for (const ev of [...jsEmitted].sort()) {
  if (!ktHandled.has(ev)) {
    console.error(`[FAIL] JS emits '${ev}' via sendToKotlin, but Kotlin when(type) has no handler.`);
    failures++;
  }
  if (!schemaJsToKt.has(ev)) {
    console.error(`[FAIL] JS event '${ev}' is missing from schemas/bridge-contract.schema.json.`);
    failures++;
  }
}
for (const ev of [...schemaJsToKt].sort()) {
  if (!jsEmitted.has(ev) || !ktHandled.has(ev)) {
    console.error(`[FAIL] Schema JS->Kotlin event '${ev}' is stale (emitted=${jsEmitted.has(ev)}, handled=${ktHandled.has(ev)}).`);
    failures++;
  }
}
for (const cmd of [...ktSent].sort()) {
  if (!jsHandled.has(cmd)) {
    console.error(`[FAIL] Kotlin sends '${cmd}' via sendCommand, but readerRuntime.ts switch(data.type) has no case.`);
    failures++;
  }
  if (!schemaKtToJs.has(cmd)) {
    console.error(`[FAIL] Kotlin command '${cmd}' is missing from schemas/bridge-contract.schema.json.`);
    failures++;
  }
}
for (const cmd of [...schemaKtToJs].sort()) {
  if (!ktSent.has(cmd) || !jsHandled.has(cmd)) {
    console.error(`[FAIL] Schema Kotlin->JS command '${cmd}' is stale (sent=${ktSent.has(cmd)}, handled=${jsHandled.has(cmd)}).`);
    failures++;
  }
}

console.log(`[OK] JS -> Kotlin events verified against schema (${jsEmitted.size}): ${[...jsEmitted].sort().join(', ')}`);
console.log(`[OK] Kotlin -> JS commands verified against schema (${ktSent.size}): ${[...ktSent].sort().join(', ')}`);

if (failures > 0) {
  console.error(`Bridge contract check failed with ${failures} mismatch(es).`);
  process.exit(1);
}
console.log('Schema-first bridge contract verified cleanly.');
