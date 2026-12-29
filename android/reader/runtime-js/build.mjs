import { build } from 'esbuild';
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve('android/reader/runtime-js');
const outDir = path.resolve('android/reader/webview/src/main/assets/runtime');
fs.mkdirSync(outDir, { recursive: true });

const CORE_LIMIT_BYTES = 65536; // 64 KiB target/limit after N2-1 split
const CHUNK_LIMIT_BYTES = 49152; // 48 KiB guard per optional chunk

const bundles = [
  { entry: 'src/readerRuntime.ts', out: 'reader_runtime.js', limit: CORE_LIMIT_BYTES },
  { entry: 'src/runtimeImages.ts', out: 'reader_images.js', limit: CHUNK_LIMIT_BYTES },
  { entry: 'src/runtimeExtras.ts', out: 'reader_extras.js', limit: CHUNK_LIMIT_BYTES },
];

for (const bundle of bundles) {
  const outFile = path.join(outDir, bundle.out);
  await build({
    entryPoints: [path.join(root, bundle.entry)],
    outfile: outFile,
    bundle: true,
    minify: true,
    format: 'iife',
    target: ['chrome100', 'es2020'],
    legalComments: 'none',
  });
  const bytes = fs.statSync(outFile).size;
  console.log(`Built ${path.relative(process.cwd(), outFile)} (${bytes} / ${bundle.limit} bytes)`);
  if (bytes > bundle.limit) {
    console.error(`[ERROR] ${bundle.out} (${bytes} bytes) exceeds ${bundle.limit} byte limit.`);
    process.exit(1);
  }
}
