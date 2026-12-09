import { build } from 'esbuild';
import fs from 'node:fs';
import path from 'node:path';

const root = path.resolve('android-v2/reader/runtime-js');
const entry = path.join(root, 'src/readerRuntime.ts');
const outFile = path.resolve('android-v2/reader/webview/src/main/assets/runtime/reader_runtime.js');

fs.mkdirSync(path.dirname(outFile), { recursive: true });

await build({
  entryPoints: [entry],
  outfile: outFile,
  bundle: true,
  minify: true,
  format: 'iife',
  target: ['chrome100', 'es2020'],
  legalComments: 'none',
});

const bytes = fs.statSync(outFile).size;
console.log(`Built ${path.relative(process.cwd(), outFile)} (${bytes} bytes)`);
