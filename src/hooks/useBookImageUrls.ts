import { useEffect, useRef, useState } from 'react';
import { BookImageAsset } from '../types/bookflow';
import { getBookImagesByIds } from '../utils/storageDb';

/**
 * Lazily hydrates binary Blobs for ONLY the currently visible subset of BookImageAssets
 * into `blob:` URLs, revoking stale object URLs automatically to prevent WebView OOM.
 */
export function useBookImageUrls(
  bookId: string,
  visibleAssets: BookImageAsset[]
): Record<string, string> {
  const [urlMap, setUrlMap] = useState<Record<string, string>>({});
  const activeObjectUrlsRef = useRef<Map<string, string>>(new Map());

  const visibleKey = visibleAssets.map((a) => `${a.id}:${a.dataUrl ? 'd' : 'b'}`).join('|');

  useEffect(() => {
    let cancelled = false;
    const visibleIds = new Set(visibleAssets.map((a) => a.id));

    // Revoke any previously created object URLs no longer in the visible set
    for (const [id, objUrl] of Array.from(activeObjectUrlsRef.current.entries())) {
      if (!visibleIds.has(id)) {
        URL.revokeObjectURL(objUrl);
        activeObjectUrlsRef.current.delete(id);
      }
    }

    const immediate: Record<string, string> = {};
    const missingIds: string[] = [];

    for (const asset of visibleAssets) {
      if (asset.dataUrl) {
        immediate[asset.id] = asset.dataUrl;
      } else if (asset.blob && typeof URL !== 'undefined') {
        let objUrl = activeObjectUrlsRef.current.get(asset.id);
        if (!objUrl) {
          objUrl = URL.createObjectURL(asset.blob);
          activeObjectUrlsRef.current.set(asset.id, objUrl);
        }
        immediate[asset.id] = objUrl;
      } else {
        const cachedObj = activeObjectUrlsRef.current.get(asset.id);
        if (cachedObj) {
          immediate[asset.id] = cachedObj;
        } else {
          missingIds.push(asset.id);
        }
      }
    }

    setUrlMap(immediate);

    if (missingIds.length === 0 || !bookId) {
      return () => {
        cancelled = true;
      };
    }

    (async () => {
      try {
        const fetched = await getBookImagesByIds(bookId, missingIds);
        if (cancelled) return;
        const nextMap: Record<string, string> = { ...immediate };
        for (const item of fetched) {
          if (item.blob && typeof URL !== 'undefined') {
            let objUrl = activeObjectUrlsRef.current.get(item.id);
            if (!objUrl) {
              objUrl = URL.createObjectURL(item.blob);
              activeObjectUrlsRef.current.set(item.id, objUrl);
            }
            nextMap[item.id] = objUrl;
          } else if (item.dataUrl) {
            nextMap[item.id] = item.dataUrl;
          }
        }
        setUrlMap(nextMap);
      } catch {
        // Ignore IDB fetch race if closed early
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [bookId, visibleKey]);

  useEffect(() => {
    const urls = activeObjectUrlsRef.current;
    return () => {
      for (const objUrl of urls.values()) {
        URL.revokeObjectURL(objUrl);
      }
      urls.clear();
    };
  }, []);

  return urlMap;
}
