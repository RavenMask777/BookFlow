import JSZip from 'jszip';
import { BookImageAsset } from '../types/bookflow';
import { getBookImagesByIds } from './storageDb';

interface CapacitorFilesystemPlugin {
  writeFile: (options: {
    path: string;
    data: string;
    directory?: string;
    recursive?: boolean;
  }) => Promise<{ uri: string }>;
  checkPermissions?: () => Promise<{ publicStorage?: string }>;
  requestPermissions?: () => Promise<{ publicStorage?: string }>;
}

interface CapacitorSharePlugin {
  share: (options: {
    title?: string;
    text?: string;
    url?: string;
    files?: string[];
    dialogTitle?: string;
  }) => Promise<unknown>;
}

export interface ExportFileResult {
  ok: boolean;
  method: 'capacitor-documents' | 'capacitor-share' | 'web-share' | 'browser-download' | 'error';
  fileName: string;
  message: string;
}

const MIME_EXT_MAP: Record<string, string> = {
  'image/jpeg': 'jpg',
  'image/jpg': 'jpg',
  'image/png': 'png',
  'image/webp': 'webp',
  'image/gif': 'gif',
  'image/svg+xml': 'svg',
  'application/json': 'json',
  'application/zip': 'zip',
  'text/plain': 'txt',
};

export function extensionFromMime(mime?: string): string {
  if (!mime) return '';
  const clean = mime.split(';')[0].trim().toLowerCase();
  return MIME_EXT_MAP[clean] || '';
}

/**
 * Normalizes any filename for safe local downloads, Android Filesystem paths, and ZIP entries.
 */
export function sanitizeExportFileName(rawName: string, fallback = 'bookflow-export', mimeType?: string): string {
  const base = (rawName || '')
    .replace(/^.*[\\/]/, '')
    .replace(/[\x00-\x1f<>:"/\\|?*]+/g, '_')
    .replace(/\s+/g, '_')
    .replace(/^_+|_+$/g, '');

  let name = base || fallback;
  const hasExt = /\.[a-z0-9]{1,6}$/i.test(name);
  if (!hasExt) {
    const ext = extensionFromMime(mimeType);
    if (ext) {
      name = `${name}.${ext}`;
    }
  }
  return name.slice(0, 120);
}

/**
 * Generates collision-free entry names when packing multiple EPUB images into a ZIP archive.
 */
export function dedupeZipEntryName(rawName: string, usedNames: Set<string>, mimeType?: string): string {
  const clean = sanitizeExportFileName(rawName, 'image', mimeType);
  if (!usedNames.has(clean)) {
    usedNames.add(clean);
    return clean;
  }
  const dotIdx = clean.lastIndexOf('.');
  const stem = dotIdx > 0 ? clean.slice(0, dotIdx) : clean;
  const ext = dotIdx > 0 ? clean.slice(dotIdx) : '';
  let n = 2;
  let candidate = `${stem}_${n}${ext}`;
  while (usedNames.has(candidate)) {
    n += 1;
    candidate = `${stem}_${n}${ext}`;
  }
  usedNames.add(candidate);
  return candidate;
}

export function dataUrlToBlob(dataUrl: string): Blob | null {
  const commaIdx = dataUrl.indexOf(',');
  if (commaIdx < 0) return null;
  const header = dataUrl.slice(0, commaIdx);
  const body = dataUrl.slice(commaIdx + 1);
  const mimeMatch = header.match(/^data:([^;]+)/i);
  const mime = mimeMatch?.[1] || 'application/octet-stream';
  const isBase64 = /;base64/i.test(header);

  if (isBase64) {
    const binary = atob(body);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return new Blob([bytes], { type: mime });
  }

  const decoded = decodeURIComponent(body);
  return new Blob([decoded], { type: mime });
}

export async function blobToBase64(blob: Blob): Promise<string> {
  if (typeof FileReader !== 'undefined') {
    return new Promise<string>((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => {
        const res = typeof reader.result === 'string' ? reader.result : '';
        const idx = res.indexOf(',');
        resolve(idx >= 0 ? res.slice(idx + 1) : res);
      };
      reader.onerror = () => reject(reader.error || new Error('Failed to encode file data'));
      reader.readAsDataURL(blob);
    });
  }

  const bytes = new Uint8Array(await blob.arrayBuffer());
  let binary = '';
  const chunk = 0x8000;
  for (let i = 0; i < bytes.length; i += chunk) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunk));
  }
  return btoa(binary);
}

/**
 * Resolves any EPUB image asset (already hydrated object URL, inline data URL, or IndexedDB Blob)
 * into a downloadable binary Blob without tripping cross-origin/CSP fetches or missing IDB fields.
 */
export async function resolveImageAssetBlob(
  img: BookImageAsset,
  cachedUrl?: string
): Promise<Blob | null> {
  if (img.blob instanceof Blob && img.blob.size > 0) {
    return img.blob;
  }
  if (img.dataUrl && img.dataUrl.startsWith('data:')) {
    const parsed = dataUrlToBlob(img.dataUrl);
    if (parsed && parsed.size > 0) return parsed;
  }
  if (img.bookId) {
    try {
      const records = await getBookImagesByIds(img.bookId, [img.id]);
      const match = records[0];
      if (match?.blob instanceof Blob && match.blob.size > 0) {
        return match.blob;
      }
      if (match?.dataUrl) {
        if (match.dataUrl.startsWith('data:')) {
          const parsed = dataUrlToBlob(match.dataUrl);
          if (parsed && parsed.size > 0) return parsed;
        } else if (typeof fetch === 'function') {
          const res = await fetch(match.dataUrl);
          if (res.ok) return res.blob();
        }
      }
    } catch {
      // Fall through to cached URL fetch
    }
  }
  const sourceUrl = cachedUrl || img.dataUrl;
  if (sourceUrl && typeof fetch === 'function') {
    try {
      const res = await fetch(sourceUrl);
      if (res.ok) return res.blob();
    } catch {
      return null;
    }
  }
  return null;
}

function getCapacitorPlugins(): {
  isNative: boolean;
  filesystem?: CapacitorFilesystemPlugin;
  share?: CapacitorSharePlugin;
} {
  if (typeof window === 'undefined') return { isNative: false };
  const cap = window.Capacitor;
  const isNative = Boolean(cap && typeof cap.isNativePlatform === 'function' && cap.isNativePlatform());
  const plugins = cap?.Plugins as Record<string, unknown> | undefined;
  const fsCandidate = plugins?.Filesystem as Partial<CapacitorFilesystemPlugin> | undefined;
  const shareCandidate = plugins?.Share as Partial<CapacitorSharePlugin> | undefined;
  return {
    isNative,
    filesystem: fsCandidate && typeof fsCandidate.writeFile === 'function'
      ? (fsCandidate as CapacitorFilesystemPlugin)
      : undefined,
    share: shareCandidate && typeof shareCandidate.share === 'function'
      ? (shareCandidate as CapacitorSharePlugin)
      : undefined,
  };
}

function triggerBrowserAnchorDownload(blob: Blob, fileName: string): boolean {
  if (typeof document === 'undefined' || typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') {
    return false;
  }
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  a.rel = 'noopener';
  a.style.display = 'none';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  // Delay revocation generously so slow WebViews / mobile download managers finish reading the blob
  window.setTimeout(() => {
    try {
      URL.revokeObjectURL(url);
    } catch {
      // Ignore
    }
  }, 60_000);
  return true;
}

export interface ExportBlobOptions {
  fileName: string;
  blob: Blob;
  title?: string;
  text?: string;
  /** Prefer OS share sheet (e.g. Quote Card Share button or mobile Web Share fallback). */
  preferShare?: boolean;
}

/**
 * Multi-platform reliable exporter supporting:
 * 1. Native Android Capacitor APK (writes directly to Documents/BookFlow or shares from Cache via FileProvider)
 * 2. Web Share API with files (mobile PWAs / standalone WebViews)
 * 3. Browser <a download> with generous Blob lifetime (desktop & mobile browsers)
 */
export async function exportBlobFile(options: ExportBlobOptions): Promise<ExportFileResult> {
  const safeName = sanitizeExportFileName(options.fileName, 'bookflow-export', options.blob.type);
  const { isNative, filesystem, share } = getCapacitorPlugins();

  if (isNative && filesystem) {
    try {
      const base64Data = await blobToBase64(options.blob);

      if (options.preferShare && share) {
        const cached = await filesystem.writeFile({
          path: safeName,
          data: base64Data,
          directory: 'CACHE',
          recursive: true,
        });
        await share.share({
          title: options.title || safeName,
          text: options.text,
          files: [cached.uri],
          dialogTitle: options.title || `Share ${safeName}`,
        });
        return {
          ok: true,
          method: 'capacitor-share',
          fileName: safeName,
          message: `Shared ${safeName}`,
        };
      }

      try {
        if (typeof filesystem.checkPermissions === 'function' && typeof filesystem.requestPermissions === 'function') {
          const perm = await filesystem.checkPermissions();
          if (perm?.publicStorage === 'prompt' || perm?.publicStorage === 'denied') {
            await filesystem.requestPermissions();
          }
        }
        await filesystem.writeFile({
          path: `BookFlow/${safeName}`,
          data: base64Data,
          directory: 'DOCUMENTS',
          recursive: true,
        });
        return {
          ok: true,
          method: 'capacitor-documents',
          fileName: safeName,
          message: `Saved to Documents/BookFlow/${safeName}`,
        };
      } catch {
        // Fallback inside restricted Android shells: write to Cache and open native Share / Save sheet
        if (share) {
          const cached = await filesystem.writeFile({
            path: safeName,
            data: base64Data,
            directory: 'CACHE',
            recursive: true,
          });
          await share.share({
            title: options.title || safeName,
            text: options.text,
            files: [cached.uri],
            dialogTitle: `Save ${safeName}`,
          });
          return {
            ok: true,
            method: 'capacitor-share',
            fileName: safeName,
            message: `Opened share/save sheet for ${safeName}`,
          };
        }
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to save file on device.';
      return {
        ok: false,
        method: 'error',
        fileName: safeName,
        message: msg,
      };
    }
  }

  // Mobile Web / PWA Share with File (when explicitly requested or inside iOS standalone WebView where <a download> can fail)
  const nav = typeof navigator !== 'undefined' ? navigator : undefined;
  const isStandaloneIos =
    typeof window !== 'undefined' &&
    /iphone|ipad|ipod/i.test(nav?.userAgent || '') &&
    (window.matchMedia?.('(display-mode: standalone)')?.matches ||
      (nav as unknown as { standalone?: boolean })?.standalone === true);

  if ((options.preferShare || isStandaloneIos) && nav && typeof nav.share === 'function') {
    try {
      const file = new File([options.blob], safeName, {
        type: options.blob.type || 'application/octet-stream',
      });
      if (typeof nav.canShare === 'function' && nav.canShare({ files: [file] })) {
        await nav.share({
          title: options.title || safeName,
          text: options.text,
          files: [file],
        });
        return {
          ok: true,
          method: 'web-share',
          fileName: safeName,
          message: `Shared ${safeName}`,
        };
      }
    } catch (err) {
      if (err instanceof Error && err.name === 'AbortError') {
        return {
          ok: false,
          method: 'web-share',
          fileName: safeName,
          message: 'Share cancelled',
        };
      }
    }
  }

  const triggered = triggerBrowserAnchorDownload(options.blob, safeName);
  if (triggered) {
    return {
      ok: true,
      method: 'browser-download',
      fileName: safeName,
      message: `Saved ${safeName}`,
    };
  }

  return {
    ok: false,
    method: 'error',
    fileName: safeName,
    message: 'File download is unsupported in this environment.',
  };
}

/**
 * Bundles multiple EPUB image assets into a single ZIP archive in small sequential chunks
 * so multi-hundred-image illustrated EPUBs export cleanly on mobile without OOM or popup blocking.
 */
export async function buildImagesZipBlob(
  images: BookImageAsset[],
  cachedUrlMap: Record<string, string> = {},
  onProgress?: (done: number, total: number) => void
): Promise<{ blob: Blob; addedCount: number }> {
  const zip = new JSZip();
  const usedNames = new Set<string>();
  const batchSize = 8;
  let done = 0;
  let addedCount = 0;
  const bookId = images[0]?.bookId || '';

  for (let i = 0; i < images.length; i += batchSize) {
    const batch = images.slice(i, i + batchSize);
    const missingIds = batch
      .filter((img) => !(img.blob instanceof Blob) && !(img.dataUrl && img.dataUrl.startsWith('data:')))
      .map((img) => img.id);

    const idbMap = new Map<string, BookImageAsset>();
    if (bookId && missingIds.length > 0) {
      try {
        const fetched = await getBookImagesByIds(bookId, missingIds);
        for (const rec of fetched) {
          idbMap.set(rec.id, rec);
        }
      } catch {
        // Ignore and fall back per item
      }
    }

    for (const img of batch) {
      const hydrated = idbMap.get(img.id) || img;
      const blob = await resolveImageAssetBlob(hydrated, cachedUrlMap[img.id]);
      if (blob && blob.size > 0) {
        const entryName = dedupeZipEntryName(
          img.fileName || `plate_${img.chapterIndex + 1}`,
          usedNames,
          blob.type || img.mimeType
        );
        zip.file(entryName, blob);
        addedCount += 1;
      }
      done += 1;
      onProgress?.(done, images.length);
    }
  }

  const zipBlob = await zip.generateAsync({
    type: 'blob',
    compression: 'STORE',
  });
  return { blob: zipBlob, addedCount };
}

export async function copyTextRobustly(text: string): Promise<boolean> {
  if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch {
      // Fallback to execCommand below for WebViews with strict permissions
    }
  }
  if (typeof document !== 'undefined') {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    ta.style.pointerEvents = 'none';
    document.body.appendChild(ta);
    ta.select();
    let ok = false;
    try {
      ok = document.execCommand('copy');
    } catch {
      ok = false;
    }
    document.body.removeChild(ta);
    return ok;
  }
  return false;
}

export async function shareTextRobustly(title: string, text: string): Promise<boolean> {
  const { isNative, share } = getCapacitorPlugins();
  if (isNative && share) {
    try {
      await share.share({ title, text, dialogTitle: title });
      return true;
    } catch {
      return false;
    }
  }
  if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
    try {
      await navigator.share({ title, text });
      return true;
    } catch {
      return false;
    }
  }
  return false;
}
