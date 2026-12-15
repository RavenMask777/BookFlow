import test from 'node:test';
import assert from 'node:assert/strict';
import JSZip from 'jszip';
import {
  blobToBase64,
  buildImagesZipBlob,
  dataUrlToBlob,
  dedupeZipEntryName,
  extensionFromMime,
  sanitizeExportFileName,
} from './fileExport';
import { BookImageAsset } from '../types/bookflow';

test('sanitizeExportFileName cleans unsafe characters and appends MIME extension when missing', () => {
  assert.equal(sanitizeExportFileName('folder/my:plate*1?.jpg'), 'my_plate_1_.jpg');
  assert.equal(sanitizeExportFileName('cover_image', 'plate', 'image/png'), 'cover_image.png');
  assert.equal(sanitizeExportFileName('', 'quote-card', 'image/jpeg'), 'quote-card.jpg');
  assert.equal(sanitizeExportFileName('backup.json', 'backup', 'application/json'), 'backup.json');
  assert.equal(extensionFromMime('image/webp; charset=utf-8'), 'webp');
});

test('dedupeZipEntryName prevents duplicate ZIP filenames cleanly', () => {
  const used = new Set<string>();
  assert.equal(dedupeZipEntryName('plate.jpg', used), 'plate.jpg');
  assert.equal(dedupeZipEntryName('plate.jpg', used), 'plate_2.jpg');
  assert.equal(dedupeZipEntryName('plate.jpg', used), 'plate_3.jpg');
  assert.equal(dedupeZipEntryName('noext', used, 'image/png'), 'noext.png');
});

test('dataUrlToBlob and blobToBase64 round-trip binary and UTF-8 payloads losslessly', async () => {
  const bytes = new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10, 42, 99]);
  const blob = new Blob([bytes], { type: 'image/png' });
  const b64 = await blobToBase64(blob);
  const restored = dataUrlToBlob(`data:image/png;base64,${b64}`);
  assert.ok(restored);
  assert.equal(restored.type, 'image/png');
  const outBytes = new Uint8Array(await restored.arrayBuffer());
  assert.deepEqual(Array.from(outBytes), Array.from(bytes));

  const svgBlob = dataUrlToBlob('data:image/svg+xml;utf8,%3Csvg%3E%3C/svg%3E');
  assert.ok(svgBlob);
  assert.equal(await svgBlob.text(), '<svg></svg>');
});

test('buildImagesZipBlob packs multiple EPUB illustrations into one clean ZIP archive without filename collisions', async () => {
  const imgA: BookImageAsset = {
    id: 'img_1',
    bookId: '',
    chapterIndex: 0,
    chapterTitle: 'Cover',
    href: 'images/cover.png',
    fileName: 'cover.png',
    mimeType: 'image/png',
    dataUrl: '',
    blob: new Blob([new Uint8Array([1, 2, 3, 4])], { type: 'image/png' }),
  };
  const imgB: BookImageAsset = {
    id: 'img_2',
    bookId: '',
    chapterIndex: 1,
    chapterTitle: 'Ch 1',
    href: 'images/alt/cover.png',
    fileName: 'cover.png',
    mimeType: 'image/png',
    dataUrl: 'data:image/png;base64,AQIDBAU=',
  };

  const progressSteps: Array<[number, number]> = [];
  const { blob, addedCount } = await buildImagesZipBlob([imgA, imgB], {}, (d, t) => {
    progressSteps.push([d, t]);
  });

  assert.equal(addedCount, 2);
  assert.deepEqual(progressSteps, [
    [1, 2],
    [2, 2],
  ]);

  const zip = await JSZip.loadAsync(await blob.arrayBuffer());
  const names = Object.keys(zip.files).sort();
  assert.deepEqual(names, ['cover.png', 'cover_2.png']);
  const firstEntry = await zip.file('cover.png')!.async('uint8array');
  assert.deepEqual(Array.from(firstEntry), [1, 2, 3, 4]);
});
