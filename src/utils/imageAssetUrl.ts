import { decodeXmlEntities } from './xmlEntities';

export const LAZY_IMAGE_PLACEHOLDER_SRC =
  'data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///yH5BAEAAAAALAAAAAABAAEAAAIBRAA7';
export const LAZY_IMAGE_SENTINEL = '__bf_lazy_asset__';

export function dataUrlToBlob(dataUrl: string): Blob | null {
  if (typeof Blob === 'undefined' || typeof atob !== 'function') return null;
  const commaIdx = dataUrl.indexOf(',');
  if (commaIdx === -1) return null;
  const header = dataUrl.slice(0, commaIdx);
  const body = dataUrl.slice(commaIdx + 1);
  const mimeMatch = header.match(/^data:([^;]+)/i);
  const mime = mimeMatch ? mimeMatch[1] : 'application/octet-stream';
  try {
    const isBase64 = /;base64/i.test(header);
    if (isBase64) {
      const bin = atob(body);
      const bytes = new Uint8Array(bin.length);
      for (let i = 0; i < bin.length; i++) {
        bytes[i] = bin.charCodeAt(i);
      }
      return new Blob([bytes], { type: mime });
    }
    return new Blob([decodeURIComponent(body)], { type: mime });
  } catch {
    return null;
  }
}

export async function blobToDataUrl(blob: Blob): Promise<string> {
  if (typeof FileReader !== 'undefined') {
    return await new Promise<string>((resolve, reject) => {
      const reader = new FileReader();
      reader.onload = () => resolve(typeof reader.result === 'string' ? reader.result : '');
      reader.onerror = () => reject(reader.error || new Error('Failed to read blob'));
      reader.readAsDataURL(blob);
    });
  }
  const buf = await blob.arrayBuffer();
  const bytes = new Uint8Array(buf);
  let binary = '';
  const chunkSize = 0x8000;
  for (let i = 0; i < bytes.length; i += chunkSize) {
    binary += String.fromCharCode(...bytes.subarray(i, i + chunkSize));
  }
  return `data:${blob.type || 'application/octet-stream'};base64,${btoa(binary)}`;
}

/**
 * Downscales an image Blob into a compact JPEG/PNG dataUrl for bookshelf covers or
 * note attachments so we never store multi-MB strings in IndexedDB book rows or React state.
 */
export async function downscaleImageBlobToDataUrl(
  blob: Blob,
  maxWidth = 440,
  maxHeight = 660,
  quality = 0.82
): Promise<string> {
  if (
    blob.size <= 90_000 ||
    blob.type === 'image/svg+xml' ||
    typeof document === 'undefined' ||
    typeof URL === 'undefined' ||
    typeof Image === 'undefined'
  ) {
    return blob.size <= 450_000 ? blobToDataUrl(blob) : '';
  }

  const objUrl = URL.createObjectURL(blob);
  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error('Image decode failed'));
      el.src = objUrl;
    });
    const w = img.naturalWidth || 1;
    const h = img.naturalHeight || 1;
    const scale = Math.min(1, maxWidth / w, maxHeight / h);
    const outW = Math.max(1, Math.round(w * scale));
    const outH = Math.max(1, Math.round(h * scale));
    const canvas = document.createElement('canvas');
    canvas.width = outW;
    canvas.height = outH;
    const ctx = canvas.getContext('2d');
    if (!ctx) return '';
    ctx.drawImage(img, 0, 0, outW, outH);
    const hasAlpha = blob.type === 'image/png' || blob.type === 'image/webp';
    return canvas.toDataURL(hasAlpha ? 'image/webp' : 'image/jpeg', quality);
  } catch {
    return blob.size <= 450_000 ? blobToDataUrl(blob) : '';
  } finally {
    URL.revokeObjectURL(objUrl);
  }
}

export function extractEpubImagePathsFromHtml(html: string): string[] {
  if (!html || !html.includes('data-epub-path=')) return [];
  const paths = new Set<string>();
  const regex = /\bdata-epub-path\s*=\s*(?:"([^"]+)"|'([^']+)')/gi;
  let match: RegExpExecArray | null;
  while ((match = regex.exec(html)) !== null) {
    const raw = match[1] ?? match[2] ?? '';
    if (raw) paths.add(decodeXmlEntities(raw));
  }
  return Array.from(paths);
}

function escapeAttr(val: string): string {
  return val
    .replace(/&/g, '&amp;')
    .replace(/"/g, '&quot;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;');
}

export function hydrateChapterHtmlWithImageUrls(
  html: string,
  urlByPath: Record<string, string>
): string {
  if (!html || !html.includes('data-epub-path=') || Object.keys(urlByPath).length === 0) {
    return html;
  }

  let out = html.replace(/<img\b([^>]*)>/gi, (full, attrs: string) => {
    const pathMatch = attrs.match(/\bdata-epub-path\s*=\s*(?:"([^"]*)"|'([^']*)')/i);
    if (!pathMatch) return full;
    const epubPath = decodeXmlEntities(pathMatch[1] ?? pathMatch[2] ?? '');
    const resolvedUrl = urlByPath[epubPath];
    if (!resolvedUrl) return full;

    const safeUrl = escapeAttr(resolvedUrl);
    if (/\bsrc\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/i.test(attrs)) {
      const updated = attrs.replace(/\bsrc\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/i, `src="${safeUrl}"`);
      return `<img${updated}>`;
    }
    return `<img src="${safeUrl}"${attrs}>`;
  });

  out = out.replace(/<image\b([^>]*)>/gi, (full, attrs: string) => {
    const pathMatch = attrs.match(/\bdata-epub-path\s*=\s*(?:"([^"]*)"|'([^']*)')/i);
    if (!pathMatch) return full;
    const epubPath = decodeXmlEntities(pathMatch[1] ?? pathMatch[2] ?? '');
    const resolvedUrl = urlByPath[epubPath];
    if (!resolvedUrl) return full;

    const safeUrl = escapeAttr(resolvedUrl);
    const cleaned = attrs
      .replace(/\bxlink:href\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .replace(/\bhref\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .trim();
    return `<image ${cleaned} href="${safeUrl}" xlink:href="${safeUrl}" />`.replace(/\s+/g, ' ');
  });

  return out;
}

/**
 * Strips huge inline base64 data:image/... URIs out of EPUB chapter HTML whenever
 * data-epub-path is present so chapters stay tiny in IndexedDB and JS heap.
 */
export function stripInlineEpubImagesFromHtml(html: string): { html: string; changed: boolean } {
  if (!html || !html.includes('data-epub-path=') || !html.includes('data:image/')) {
    return { html, changed: false };
  }

  let changed = false;
  let out = html.replace(/<img\b([^>]*)>/gi, (full, attrs: string) => {
    if (!/\bdata-epub-path\s*=/i.test(attrs)) return full;
    const srcMatch = attrs.match(/\bsrc\s*=\s*(?:"(data:image\/[^"]+)"|'(data:image\/[^']+)')/i);
    if (!srcMatch) return full;
    const dataUri = srcMatch[1] ?? srcMatch[2] ?? '';
    if (dataUri.length <= 2048) return full;
    changed = true;
    const updated = attrs.replace(
      /\bsrc\s*=\s*(?:"[^"]*"|'[^']*')/i,
      `src="${LAZY_IMAGE_PLACEHOLDER_SRC}"`
    );
    return `<img${updated}>`;
  });

  out = out.replace(/<image\b([^>]*)>/gi, (full, attrs: string) => {
    if (!/\bdata-epub-path\s*=/i.test(attrs)) return full;
    const hrefMatch = attrs.match(
      /\b(?:xlink:)?href\s*=\s*(?:"(data:image\/[^"]+)"|'(data:image\/[^']+)')/i
    );
    if (!hrefMatch) return full;
    const dataUri = hrefMatch[1] ?? hrefMatch[2] ?? '';
    if (dataUri.length <= 2048) return full;
    changed = true;
    const cleaned = attrs
      .replace(/\bxlink:href\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .replace(/\bhref\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+)/gi, '')
      .trim();
    return `<image ${cleaned} href="${LAZY_IMAGE_PLACEHOLDER_SRC}" xlink:href="${LAZY_IMAGE_PLACEHOLDER_SRC}" />`.replace(
      /\s+/g,
      ' '
    );
  });

  return { html: out, changed };
}
