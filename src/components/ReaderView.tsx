import React, { Suspense, lazy, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  BookmarkCheck,
  ChevronLeft,
  ChevronRight,
  Images,
  Info,
  List,
  Maximize2,
  Minimize2,
  Moon,
  MoreVertical,
  Pause,
  Play,
  Replace,
  Search,
  Share2,
  SlidersHorizontal,
  Sun,
  Volume2,
  X,
} from 'lucide-react';
import {
  AnnotationItem,
  BookImageAsset,
  BookmarkItem,
  BookRecord,
  BookStats,
  ChapterData,
  ContextMenuActionId,
  GlossaryRule,
  HighlightStyle,
  ReaderSettings,
  ReadingProgress,
  StatusBarTapAction,
  TapZoneAction,
} from '../types/bookflow';
import { PRESET_THEMES, resolveActiveTheme } from '../utils/themes';
import {
  applyFocusAndTypesettingToHtml,
  applyGlossaryToHtml,
  calculateChapterAndOverallProgress,
  injectAnnotationsIntoHtml,
  searchChapters,
} from '../utils/textEngine';
import {
  clearPendingBookOpen,
  decideChromeTapAction,
  formatLocalDateKey,
  isSafeImageUrl,
  isTiledTexturePreset,
  resolveTapZoneAction,
  sanitizeHexColor,
} from '../utils/readerFeatures';
import { resolveEpubInternalLink, ResolvedFootnotePopup } from '../utils/footnoteEngine';
import { processChapterHtmlImages } from '../utils/imageProcessor';
import {
  dataUrlToBlob,
  extractEpubImagePathsFromHtml,
  hydrateChapterHtmlWithImageUrls,
} from '../utils/imageAssetUrl';
import { copyTextRobustly } from '../utils/fileExport';
import { getBookImagesByHrefs } from '../utils/storageDb';
import { useFullscreen } from '../hooks/useFullscreen';
import { useSystemBars } from '../hooks/useSystemBars';
import {
  computeReaderSystemBarsVisibility,
  setNativeBarsVisibility,
} from '../utils/systemBars';
import { sanitizeRuntimeEmbeddedCss, adaptChapterInlineColorsForTheme } from '../utils/epubCss';
import {
  bookHasRealEmbeddedFonts,
  ensureReadingFontLoaded,
  resolveEffectiveBodyWeight,
  resolveEffectiveFontSelection,
} from '../utils/readingFonts';
import { computeFragmentPageIndex } from '../utils/pagedLayout';
import { computeVerticalPull } from '../utils/pullPhysics';
import { PullToLoadIndicator } from './PullToLoadIndicator';
import { SelectionContextMenu, SelectionState } from './SelectionContextMenu';
import { NoteDialog } from './NoteDialog';
import { TermPopoverCard } from './TermPopoverCard';
import { FootnotePopupCard } from './FootnotePopupCard';
import type { SettingsTabId } from './ReaderSettingsSheet';
import { InteractivePagedReader } from './InteractivePagedReader';
import { RemoveBookModal } from './RemoveBookModal';
import { TtsPlaybackPanel } from './TtsPlaybackPanel';
import { useTtsSession } from '../hooks/useTtsSession';

const ReaderSettingsSheet = lazy(() =>
  import('./ReaderSettingsSheet').then((m) => ({ default: m.ReaderSettingsSheet }))
);
const TocAndNotesDrawer = lazy(() =>
  import('./TocAndNotesDrawer').then((m) => ({ default: m.TocAndNotesDrawer }))
);
const GlossaryDrawer = lazy(() =>
  import('./GlossaryDrawer').then((m) => ({ default: m.GlossaryDrawer }))
);
const ImageGalleryModal = lazy(() =>
  import('./ImageGalleryModal').then((m) => ({ default: m.ImageGalleryModal }))
);
const QuoteShareModal = lazy(() =>
  import('./QuoteShareModal').then((m) => ({ default: m.QuoteShareModal }))
);
const BookInfoModal = lazy(() =>
  import('./BookInfoModal').then((m) => ({ default: m.BookInfoModal }))
);

interface ReaderViewProps {
  book: BookRecord;
  chapters: ChapterData[];
  images: BookImageAsset[];
  initialProgress?: ReadingProgress;
  stats?: BookStats;
  annotations: AnnotationItem[];
  bookmarks: BookmarkItem[];
  glossaryRules: GlossaryRule[];
  settings: ReaderSettings;
  initialSettingsTab?: SettingsTabId | null;
  onConsumeInitialSettingsTab?: () => void;
  onSaveProgress: (progress: ReadingProgress) => void;
  onUpdateBook: (book: BookRecord) => void;
  onUpdateStats: (stats: BookStats) => void;
  onSaveAnnotation: (annotation: AnnotationItem) => void;
  onDeleteAnnotation: (id: string) => void;
  onSaveBookmark: (bookmark: BookmarkItem) => void;
  onDeleteBookmark: (id: string) => void;
  onSaveGlossaryRule: (rule: GlossaryRule) => void;
  onDeleteGlossaryRule: (id: string) => void;
  onUpdateSettings: (next: ReaderSettings) => void;
  onRemoveBook?: (bookId: string) => Promise<void> | void;
  onBackToLibrary: () => void;
}

const PULL_THRESHOLD = 72;

export const ReaderView: React.FC<ReaderViewProps> = ({
  book,
  chapters,
  images,
  initialProgress,
  stats,
  annotations,
  bookmarks,
  glossaryRules,
  settings,
  initialSettingsTab,
  onConsumeInitialSettingsTab,
  onSaveProgress,
  onUpdateBook,
  onUpdateStats,
  onSaveAnnotation,
  onDeleteAnnotation,
  onSaveBookmark,
  onDeleteBookmark,
  onSaveGlossaryRule,
  onDeleteGlossaryRule,
  onUpdateSettings,
  onRemoveBook,
  onBackToLibrary,
}) => {
  const rootRef = useRef<HTMLDivElement>(null);
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const proseRef = useRef<HTMLDivElement>(null);
  const verticalLastTapRef = useRef<number>(0);
  const chromeDismissedAtRef = useRef<number>(0);
  const isProsePointerDownRef = useRef(false);
  const selChangeTimerRef = useRef<number | null>(null);

  const overflowMenuRef = useRef<HTMLDivElement>(null);
  const didRestoreInitialScrollRef = useRef(false);
  const didRestoreInitialPagedRef = useRef(false);
  const userScrolledInitialRef = useRef(false);
  const programmaticScrollRef = useRef(false);
  const latestSettingsRef = useRef(settings);
  latestSettingsRef.current = settings;
  const pendingFragmentTargetRef = useRef<{
    chapterIndex: number;
    fragmentId?: string | null;
    annotationId?: string | null;
  } | null>(null);

  const safeInitialChapter = Number.isFinite(initialProgress?.chapterIndex)
    ? Math.trunc(initialProgress!.chapterIndex)
    : 0;
  const safeInitialRatio = Number.isFinite(initialProgress?.scrollRatio)
    ? Math.min(1, Math.max(0, initialProgress!.scrollRatio))
    : 0;
  const safeInitialPage = Number.isFinite(initialProgress?.pageIndex)
    ? Math.trunc(initialProgress!.pageIndex)
    : 1;

  const [chapterIndex, setChapterIndex] = useState(
    Math.min(Math.max(0, safeInitialChapter), Math.max(0, chapters.length - 1))
  );
  const [scrollRatio, setScrollRatio] = useState(safeInitialRatio);
  const [pagedPageIndex, setPagedPageIndex] = useState(() =>
    settings.readingMode === 'paged' ? Math.max(0, safeInitialPage - 1) : 0
  );
  const [pagedTotalPages, setPagedTotalPages] = useState(1);
  const [fontReadyTick, setFontReadyTick] = useState(0);

  // Clear pending-open crash guard only after ReaderView mounts and paints cleanly
  useEffect(() => {
    let cancelled = false;
    let raf2 = 0;
    const raf1 = requestAnimationFrame(() => {
      raf2 = requestAnimationFrame(() => {
        if (!cancelled) {
          clearPendingBookOpen(book.id);
        }
      });
    });
    return () => {
      cancelled = true;
      cancelAnimationFrame(raf1);
      if (raf2) cancelAnimationFrame(raf2);
    };
  }, [book.id]);

  const [showChrome, setShowChrome] = useState(false);
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const [showSettingsSheet, setShowSettingsSheet] = useState(false);
  const [settingsInitialTab, setSettingsInitialTab] = useState<SettingsTabId>('visual');
  const [showTocDrawer, setShowTocDrawer] = useState(false);
  const [showGlossaryDrawer, setShowGlossaryDrawer] = useState(false);
  const [glossaryInitialFind, setGlossaryInitialFind] = useState('');
  const [showGalleryModal, setShowGalleryModal] = useState(false);
  const [showBookInfoModal, setShowBookInfoModal] = useState(false);
  const [confirmRemoveOpen, setConfirmRemoveOpen] = useState(false);
  const [quoteToShare, setQuoteToShare] = useState<string | null>(null);
  const [showSearchBar, setShowSearchBar] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [debouncedSearchQuery, setDebouncedSearchQuery] = useState('');
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const edgeHudTimerRef = useRef<number | null>(null);
  const chapterLoadTimerRef = useRef<number | null>(null);
  const verticalScrollRafRef = useRef<number | null>(null);
  const progressSaveTimerRef = useRef<number | null>(null);

  useEffect(() => {
    if (!showSearchBar || !searchQuery.trim()) {
      setDebouncedSearchQuery('');
      return;
    }
    const id = window.setTimeout(() => {
      setDebouncedSearchQuery(searchQuery);
    }, 120);
    return () => window.clearTimeout(id);
  }, [searchQuery, showSearchBar]);

  // User manual scroll timestamp so TTS follow-along auto-scroll pauses briefly after manual scrolling
  const lastManualScrollAtRef = useRef<number>(0);

  // Focus & Auto-scroll states
  const [rulerYPercent, setRulerYPercent] = useState(44);
  const [autoScrollPlaying, setAutoScrollPlaying] = useState(true);
  const [edgeGestureHud, setEdgeGestureHud] = useState<string | null>(null);
  const edgeSwipeRef = useRef<{
    side: 'left' | 'right';
    startY: number;
    startValue: number;
  } | null>(null);

  // Pull-to-Load state (Vertical mode)
  const [pullDirection, setPullDirection] = useState<'prev' | 'next' | null>(null);
  const [pullDistance, setPullDistance] = useState(0);
  const [isPullDragging, setIsPullDragging] = useState(false);
  const [isLoadingChapter, setIsLoadingChapter] = useState(false);
  const pullAnchorYRef = useRef<number | null>(null);
  const pullDirectionRef = useRef<'prev' | 'next' | null>(null);
  pullDirectionRef.current = pullDirection;
  const wheelAccumRef = useRef<number>(0);
  const wheelTimeoutRef = useRef<number | null>(null);

  // Selection & Annotation states
  const [selectionState, setSelectionState] = useState<SelectionState | null>(null);
  const [activeStyle, setActiveStyle] = useState<HighlightStyle>(settings.defaultHighlightStyle);
  const [activeColor, setActiveColor] = useState<string>(settings.defaultHighlightColor);

  useEffect(() => {
    setActiveStyle(settings.defaultHighlightStyle);
  }, [settings.defaultHighlightStyle]);

  useEffect(() => {
    setActiveColor(settings.defaultHighlightColor);
  }, [settings.defaultHighlightColor]);

  useEffect(() => {
    if (!showOverflowMenu && !showSearchBar) return;
    const handlePointerDown = (e: PointerEvent) => {
      if (
        showOverflowMenu &&
        overflowMenuRef.current &&
        !overflowMenuRef.current.contains(e.target as Node)
      ) {
        setShowOverflowMenu(false);
      }
    };
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setShowOverflowMenu(false);
        setShowSearchBar(false);
      }
    };
    document.addEventListener('pointerdown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [showOverflowMenu, showSearchBar]);

  const pendingPagedRatioRef = useRef<number | null>(
    safeInitialRatio > 0 ? safeInitialRatio : null
  );
  const pendingPagedTimerRef = useRef<number | null>(null);
  const prevReadingModeRef = useRef(settings.readingMode);
  const latestChapterIndexRef = useRef(chapterIndex);
  latestChapterIndexRef.current = chapterIndex;
  const latestScrollRatioRef = useRef(scrollRatio);
  const latestPagedPageIndexRef = useRef(pagedPageIndex);
  latestPagedPageIndexRef.current = pagedPageIndex;
  const latestPagedTotalPagesRef = useRef(pagedTotalPages);
  latestPagedTotalPagesRef.current = pagedTotalPages;

  useEffect(() => {
    didRestoreInitialScrollRef.current = false;
    didRestoreInitialPagedRef.current = false;
    userScrolledInitialRef.current = false;
    pendingPagedRatioRef.current = safeInitialRatio > 0 ? safeInitialRatio : null;
  }, [book.id]);

  useEffect(() => {
    const prevMode = prevReadingModeRef.current;
    prevReadingModeRef.current = settings.readingMode;
    if (prevMode === settings.readingMode) return;
    const curScrollRatio = latestScrollRatioRef.current;
    const curPagedIdx = latestPagedPageIndexRef.current;
    const curPagedTotal = latestPagedTotalPagesRef.current;
    if (settings.readingMode === 'paged') {
      pendingPagedRatioRef.current = curScrollRatio > 0 ? curScrollRatio : null;
      if (curPagedTotal > 1 && curScrollRatio > 0) {
        setPagedPageIndex(
          Math.min(curPagedTotal - 1, Math.max(0, Math.round(curScrollRatio * (curPagedTotal - 1))))
        );
      }
    } else {
      pendingPagedRatioRef.current = null;
      const ratio = curPagedTotal <= 1 ? 0 : curPagedIdx / Math.max(1, curPagedTotal - 1);
      latestScrollRatioRef.current = ratio;
      setScrollRatio(ratio);
      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          const container = scrollContainerRef.current;
          if (!container) return;
          const maxScroll = Math.max(0, container.scrollHeight - container.clientHeight);
          if (maxScroll > 0) {
            programmaticScrollRef.current = true;
            container.scrollTop = ratio * maxScroll;
            requestAnimationFrame(() => {
              programmaticScrollRef.current = false;
            });
          }
        });
      });
    }
  }, [settings.readingMode]);

  const handlePagedTotalPagesChange = useCallback(
    (total: number) => {
      const safeTotal = Math.max(1, total);
      setPagedTotalPages(safeTotal);
      if (
        !didRestoreInitialPagedRef.current &&
        initialProgress &&
        initialProgress.pageIndex >= 1 &&
        initialProgress.totalPagesInChapter === safeTotal
      ) {
        didRestoreInitialPagedRef.current = true;
        pendingPagedRatioRef.current = null;
        setPagedPageIndex(Math.min(safeTotal - 1, Math.max(0, initialProgress.pageIndex - 1)));
        return;
      }
      const pendingRatio = pendingPagedRatioRef.current;
      if (pendingRatio !== null && safeTotal > 1) {
        didRestoreInitialPagedRef.current = true;
        const targetPage = Math.min(
          safeTotal - 1,
          Math.max(0, Math.round(pendingRatio * (safeTotal - 1)))
        );
        setPagedPageIndex(targetPage);
        if (pendingPagedTimerRef.current !== null) {
          window.clearTimeout(pendingPagedTimerRef.current);
        }
        pendingPagedTimerRef.current = window.setTimeout(() => {
          pendingPagedRatioRef.current = null;
          pendingPagedTimerRef.current = null;
        }, 220);
        return;
      }
      if (safeTotal > 1) {
        didRestoreInitialPagedRef.current = true;
      }
      setPagedPageIndex((cur) => Math.min(cur, safeTotal - 1));
    },
    [initialProgress]
  );
  const [fragmentJumpTick, setFragmentJumpTick] = useState(0);
  const [noteDialogState, setNoteDialogState] = useState<{
    quote: string;
    existing?: AnnotationItem | null;
    style: HighlightStyle;
    color: string;
    occurrenceIndex?: number;
  } | null>(null);
  const [popoverState, setPopoverState] = useState<{
    annotation: AnnotationItem;
    rect: { top: number; bottom: number; left: number; width: number };
  } | null>(null);
  const [footnotePopup, setFootnotePopup] = useState<ResolvedFootnotePopup | null>(null);
  const [batteryPercent, setBatteryPercent] = useState<number | null>(null);

  const formatClock = useCallback(
    (use12Hour: boolean) =>
      new Date().toLocaleTimeString([], {
        hour: '2-digit',
        minute: '2-digit',
        hour12: use12Hour,
      }),
    []
  );

  const [clockText, setClockText] = useState(() =>
    formatClock(settings.statusBar.use12Hour)
  );

  const { isFullscreen, canFullscreen, exitFullscreen, toggleFullscreen } = useFullscreen(rootRef);

  // Android shell: hide/show system bars according to chrome visibility and the user's
  // notification panel preference; always restore both bars when returning to Library.
  const { isNativeShell: isNativeApp, setBarsVisibility, setBarsStyle } = useSystemBars();
  const activeTheme = resolveActiveTheme(settings);

  useEffect(() => {
    if (!isNativeApp) return;
    setBarsVisibility(
      computeReaderSystemBarsVisibility({
        inReader: true,
        showChrome,
        hideNotificationPanel: settings.hideNotificationPanel,
      })
    );
  }, [isNativeApp, setBarsVisibility, showChrome, settings.hideNotificationPanel]);

  useEffect(() => {
    if (!isNativeApp) return;
    setBarsStyle(!activeTheme.isDark);
  }, [isNativeApp, setBarsStyle, activeTheme.isDark]);

  // Leaving the reader returns to the library, which always shows the bars.
  useEffect(() => {
    if (!isNativeApp) return;
    const restoreLibraryBars = () => {
      void setNativeBarsVisibility({ hideStatusBar: false, hideNavigationBar: false });
    };
    // Also restore if the WebView is hidden or discarded while still in the reader:
    // Android keeps the last immersive state across a cold start, so the library would
    // otherwise reopen with no navigation buttons.
    window.addEventListener('pagehide', restoreLibraryBars);
    return () => {
      window.removeEventListener('pagehide', restoreLibraryBars);
      restoreLibraryBars();
    };
  }, [isNativeApp]);
  const currentChapter = chapters[chapterIndex] || chapters[0];
  const chapterWordCounts = useMemo(
    () => chapters.map((c) => c.wordCount || 300),
    [chapters]
  );

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
    if (toastTimerRef.current !== null) {
      window.clearTimeout(toastTimerRef.current);
    }
    toastTimerRef.current = window.setTimeout(() => {
      toastTimerRef.current = null;
      setToastMessage((cur) => (cur === msg ? null : cur));
    }, 2000);
  }, []);

  // Clock update for Mini Status Bar
  useEffect(() => {
    setClockText(formatClock(settings.statusBar.use12Hour));
    const id = window.setInterval(() => {
      setClockText(formatClock(settings.statusBar.use12Hour));
    }, 30_000);
    return () => window.clearInterval(id);
  }, [formatClock, settings.statusBar.use12Hour]);

  // Real Battery Status API (when supported on Android Chrome / WebView / desktop Chromium)
  useEffect(() => {
    let mounted = true;
    type BatteryManager = {
      level: number;
      addEventListener?: (ev: string, fn: () => void) => void;
      removeEventListener?: (ev: string, fn: () => void) => void;
    };
    const nav = navigator as Navigator & { getBattery?: () => Promise<BatteryManager> };
    if (typeof nav.getBattery !== 'function') return;

    let batteryObj: BatteryManager | null = null;
    const syncLevel = () => {
      if (mounted && batteryObj && typeof batteryObj.level === 'number') {
        setBatteryPercent(Math.round(batteryObj.level * 100));
      }
    };
    nav
      .getBattery()
      .then((bat) => {
        if (!mounted) return;
        batteryObj = bat;
        syncLevel();
        bat.addEventListener?.('levelchange', syncLevel);
      })
      .catch(() => {
        // Unsupported in this context
      });

    return () => {
      mounted = false;
      batteryObj?.removeEventListener?.('levelchange', syncLevel);
    };
  }, []);

  // Real Reading Time & WPM Tracker (persists every 15s of active reading)
  const latestStatsRef = useRef(stats);
  latestStatsRef.current = stats;
  useEffect(() => {
    const id = window.setInterval(() => {
      if (document.hidden) return;
      const todayKey = formatLocalDateKey(Date.now());
      const cur: BookStats = latestStatsRef.current || {
        bookId: book.id,
        readingSeconds: 0,
        lastWpm: 220,
        isFavorite: false,
        rating: 0,
        dailySeconds: {},
      };
      onUpdateStats({
        ...cur,
        readingSeconds: cur.readingSeconds + 15,
        dailySeconds: {
          ...cur.dailySeconds,
          [todayKey]: (cur.dailySeconds[todayKey] || 0) + 15,
        },
      });
    }, 15_000);
    return () => window.clearInterval(id);
  }, [book.id, onUpdateStats]);

  // Auto-Scroll loop (when enabled in Focus & More)
  useEffect(() => {
    if (!settings.autoScrollEnabled || !autoScrollPlaying || settings.readingMode !== 'vertical') {
      return;
    }
    let rafId = 0;
    let lastTs = performance.now();
    const step = (now: number) => {
      const dt = Math.min(0.1, (now - lastTs) / 1000);
      lastTs = now;
      const el = scrollContainerRef.current;
      if (el) {
        const pxPerSec = 14 + settings.autoScrollSpeed * 12;
        el.scrollTop += pxPerSec * dt;
      }
      rafId = requestAnimationFrame(step);
    };
    rafId = requestAnimationFrame(step);
    return () => cancelAnimationFrame(rafId);
  }, [
    settings.autoScrollEnabled,
    settings.autoScrollSpeed,
    settings.readingMode,
    autoScrollPlaying,
  ]);

  // Exit fullscreen & clear timers/rAFs cleanly when leaving the reader
  useEffect(() => {
    return () => {
      if (wheelTimeoutRef.current !== null) {
        window.clearTimeout(wheelTimeoutRef.current);
      }
      if (toastTimerRef.current !== null) {
        window.clearTimeout(toastTimerRef.current);
      }
      if (edgeHudTimerRef.current !== null) {
        window.clearTimeout(edgeHudTimerRef.current);
      }
      if (chapterLoadTimerRef.current !== null) {
        window.clearTimeout(chapterLoadTimerRef.current);
      }
      if (pendingPagedTimerRef.current !== null) {
        window.clearTimeout(pendingPagedTimerRef.current);
      }
      if (verticalScrollRafRef.current !== null) {
        cancelAnimationFrame(verticalScrollRafRef.current);
      }
      if (document.fullscreenElement) {
        exitFullscreen();
      }
    };
  }, [exitFullscreen]);

  const openSettingsTab = useCallback((tab: SettingsTabId) => {
    setSettingsInitialTab(tab);
    setShowSettingsSheet(true);
    setShowOverflowMenu(false);
  }, []);

  useEffect(() => {
    if (initialSettingsTab) {
      setSettingsInitialTab(initialSettingsTab);
      setShowSettingsSheet(true);
      setShowOverflowMenu(false);
      onConsumeInitialSettingsTab?.();
    }
  }, [initialSettingsTab, onConsumeInitialSettingsTab]);

  // Dynamic @font-face rules for custom imported .ttf/.otf/.woff2 fonts
  const customFontCss = useMemo(() => {
    return settings.customFonts
      .filter(
        (cf) =>
          /^[a-zA-Z0-9_-]+$/.test(cf.id) &&
          /^data:(font\/|application\/(font|x-font|vnd\.ms-fontobject|octet-stream))/i.test(
            cf.dataUrl
          ) &&
          !/["'()\\<>\r\n]/.test(cf.dataUrl)
      )
      .map(
        (cf) =>
          `@font-face { font-family: "BF_${cf.id}"; src: url("${cf.dataUrl}"); font-display: swap; }`
      )
      .join('\n');
  }, [settings.customFonts]);

  // Lazily hydrate binary Blobs -> blob: URLs for ONLY current chapter in vertical mode, or [prev, current, next] in paged mode
  const windowImagePaths = useMemo(() => {
    const indices =
      settings.readingMode === 'paged'
        ? [chapterIndex - 1, chapterIndex, chapterIndex + 1]
        : [chapterIndex];
    const paths = new Set<string>();
    for (const idx of indices) {
      const ch = chapters[idx];
      if (ch) {
        for (const p of extractEpubImagePathsFromHtml(ch.htmlContent)) {
          paths.add(p);
        }
      }
    }
    return Array.from(paths);
  }, [chapters, chapterIndex, settings.readingMode]);

  const activeWindowBlobUrlsRef = useRef<Map<string, string>>(new Map());
  const [hydratedImageUrls, setHydratedImageUrls] = useState<Record<string, string>>({});
  const windowImagePathsKey = windowImagePaths.join('|');

  useEffect(() => {
    let cancelled = false;
    const wanted = new Set(windowImagePaths);

    for (const [href, objUrl] of Array.from(activeWindowBlobUrlsRef.current.entries())) {
      if (!wanted.has(href)) {
        URL.revokeObjectURL(objUrl);
        activeWindowBlobUrlsRef.current.delete(href);
      }
    }

    if (wanted.size === 0) {
      setHydratedImageUrls({});
      return;
    }

    const metaByHref = new Map(images.map((img) => [img.href, img]));
    const immediate: Record<string, string> = {};
    const missingHrefs: string[] = [];

    for (const href of wanted) {
      const cachedBlobUrl = activeWindowBlobUrlsRef.current.get(href);
      if (cachedBlobUrl) {
        immediate[href] = cachedBlobUrl;
        continue;
      }
      const meta = metaByHref.get(href);
      if (meta?.dataUrl) {
        immediate[href] = meta.dataUrl;
      } else {
        missingHrefs.push(href);
      }
    }

    setHydratedImageUrls(immediate);

    if (missingHrefs.length === 0) {
      return;
    }

    (async () => {
      try {
        const fetched = await getBookImagesByHrefs(book.id, missingHrefs);
        if (cancelled) return;
        const nextMap: Record<string, string> = { ...immediate };
        for (const rec of fetched) {
          let blob = rec.blob;
          if (!blob && rec.dataUrl && /^data:image\//i.test(rec.dataUrl) && rec.dataUrl.length > 16384) {
            blob = dataUrlToBlob(rec.dataUrl) || undefined;
          }
          if (blob && typeof URL !== 'undefined') {
            let objUrl = activeWindowBlobUrlsRef.current.get(rec.href);
            if (!objUrl) {
              objUrl = URL.createObjectURL(blob);
              activeWindowBlobUrlsRef.current.set(rec.href, objUrl);
            }
            nextMap[rec.href] = objUrl;
          } else if (rec.dataUrl) {
            nextMap[rec.href] = rec.dataUrl;
          }
        }
        setHydratedImageUrls(nextMap);
      } catch {
        // Ignore race if book closed while hydrating
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [book.id, windowImagePathsKey, images]);

  useEffect(() => {
    const mapRef = activeWindowBlobUrlsRef.current;
    return () => {
      for (const objUrl of mapRef.values()) {
        URL.revokeObjectURL(objUrl);
      }
      mapRef.clear();
    };
  }, [book.id]);

  // Apply lazy image URLs + theme-safe inline colors + glossary replacement + annotations + Bionic/Focus/Trimming
  const renderChapterHtml = useCallback(
    (targetIdx: number): string | null => {
      const ch = chapters[targetIdx];
      if (!ch) return null;
      const hydrated = hydrateChapterHtmlWithImageUrls(ch.htmlContent, hydratedImageUrls);
      const afterInlineColors = adaptChapterInlineColorsForTheme(hydrated, {
        isDarkTheme: activeTheme.isDark,
        overrideBookColor: settings.overrideBookColor,
      });
      const afterGlossary = applyGlossaryToHtml(afterInlineColors, glossaryRules);
      const afterAnnotations = injectAnnotationsIntoHtml(afterGlossary, annotations, targetIdx);
      return applyFocusAndTypesettingToHtml(afterAnnotations, {
        bionicReading: settings.bionicReading,
        highlightFirstWord: settings.highlightFirstWord,
        trimBlankLines: settings.trimBlankLines,
      });
    },
    [
      chapters,
      hydratedImageUrls,
      activeTheme.isDark,
      settings.overrideBookColor,
      glossaryRules,
      annotations,
      settings.bionicReading,
      settings.highlightFirstWord,
      settings.trimBlankLines,
    ]
  );

  const renderedChapterHtml = useMemo(
    () => renderChapterHtml(chapterIndex) || '',
    [renderChapterHtml, chapterIndex]
  );

  useEffect(() => {
    if (didRestoreInitialScrollRef.current || userScrolledInitialRef.current) return;
    if (settings.readingMode !== 'vertical') return;
    const targetRatio = safeInitialRatio;
    if (targetRatio <= 0) {
      didRestoreInitialScrollRef.current = true;
      return;
    }
    let cancelled = false;
    let raf2 = 0;
    let raf3 = 0;
    const raf1 = requestAnimationFrame(() => {
      raf2 = requestAnimationFrame(() => {
        if (cancelled || didRestoreInitialScrollRef.current || userScrolledInitialRef.current) return;
        const container = scrollContainerRef.current;
        if (!container) return;
        const maxScroll = Math.max(0, container.scrollHeight - container.clientHeight);
        if (maxScroll > 0) {
          programmaticScrollRef.current = true;
          container.scrollTop = targetRatio * maxScroll;
          didRestoreInitialScrollRef.current = true;
          raf3 = requestAnimationFrame(() => {
            programmaticScrollRef.current = false;
          });
        }
      });
    });
    return () => {
      cancelled = true;
      cancelAnimationFrame(raf1);
      if (raf2) cancelAnimationFrame(raf2);
      if (raf3) cancelAnimationFrame(raf3);
    };
  }, [
    book.id,
    settings.readingMode,
    safeInitialRatio,
    renderedChapterHtml,
    fontReadyTick,
  ]);
  const prevChapterHtml = useMemo(
    () =>
      settings.readingMode === 'paged' && chapterIndex > 0
        ? renderChapterHtml(chapterIndex - 1)
        : null,
    [renderChapterHtml, chapterIndex, settings.readingMode]
  );
  const nextChapterHtml = useMemo(
    () =>
      settings.readingMode === 'paged' && chapterIndex + 1 < chapters.length
        ? renderChapterHtml(chapterIndex + 1)
        : null,
    [renderChapterHtml, chapterIndex, chapters.length, settings.readingMode]
  );

  const needsImgProcessing =
    settings.transparentImageBackground ||
    (activeTheme.isDark && settings.invertImageInDarkMode);

  // Transform text-like images into transparent PNGs / dark-mode adapted assets asynchronously
  const [asyncImgCurrent, setAsyncImgCurrent] = useState<{ src: string; out: string } | null>(null);
  const [asyncImgPrev, setAsyncImgPrev] = useState<{ src: string; out: string } | null>(null);
  const [asyncImgNext, setAsyncImgNext] = useState<{ src: string; out: string } | null>(null);

  useEffect(() => {
    if (!needsImgProcessing) return;
    let cancelled = false;
    const imgOpts = {
      transparentImageBackground: settings.transparentImageBackground,
      invertImageInDarkMode: settings.invertImageInDarkMode,
      isDarkTheme: activeTheme.isDark,
    };

    processChapterHtmlImages(renderedChapterHtml, imgOpts).then((out) => {
      if (!cancelled) setAsyncImgCurrent({ src: renderedChapterHtml, out });
    });
    if (prevChapterHtml) {
      processChapterHtmlImages(prevChapterHtml, imgOpts).then((out) => {
        if (!cancelled) setAsyncImgPrev({ src: prevChapterHtml, out });
      });
    }
    if (nextChapterHtml) {
      processChapterHtmlImages(nextChapterHtml, imgOpts).then((out) => {
        if (!cancelled) setAsyncImgNext({ src: nextChapterHtml, out });
      });
    }

    return () => {
      cancelled = true;
    };
  }, [
    renderedChapterHtml,
    prevChapterHtml,
    nextChapterHtml,
    needsImgProcessing,
    settings.transparentImageBackground,
    settings.invertImageInDarkMode,
    activeTheme.isDark,
  ]);

  const processedCurrentHtml =
    needsImgProcessing && asyncImgCurrent?.src === renderedChapterHtml
      ? asyncImgCurrent.out
      : renderedChapterHtml;
  const processedPrevHtml =
    prevChapterHtml && needsImgProcessing && asyncImgPrev?.src === prevChapterHtml
      ? asyncImgPrev.out
      : prevChapterHtml;
  const processedNextHtml =
    nextChapterHtml && needsImgProcessing && asyncImgNext?.src === nextChapterHtml
      ? asyncImgNext.out
      : nextChapterHtml;

  // Progress calculation
  const effectiveRatio =
    settings.readingMode === 'paged'
      ? pagedTotalPages <= 1
        ? 0
        : pagedPageIndex / Math.max(1, pagedTotalPages - 1)
      : scrollRatio;

  const progressMetrics = useMemo(
    () =>
      calculateChapterAndOverallProgress(
        chapterIndex,
        chapters.length,
        effectiveRatio,
        chapterWordCounts
      ),
    [chapterIndex, chapters.length, effectiveRatio, chapterWordCounts]
  );

  const buildLiveProgressPayload = useCallback((): ReadingProgress => {
    const mode = latestSettingsRef.current.readingMode;
    const chIdx = latestChapterIndexRef.current;
    const pIdx = latestPagedPageIndexRef.current;
    const pTotal = latestPagedTotalPagesRef.current;
    const ratio =
      mode === 'paged'
        ? pTotal <= 1
          ? 0
          : pIdx / Math.max(1, pTotal - 1)
        : latestScrollRatioRef.current;
    const metrics = calculateChapterAndOverallProgress(
      chIdx,
      chapters.length,
      ratio,
      chapterWordCounts
    );
    return {
      bookId: book.id,
      chapterIndex: chIdx,
      scrollRatio: ratio,
      pageIndex: mode === 'paged' ? pIdx + 1 : metrics.chapterPage,
      totalPagesInChapter: mode === 'paged' ? pTotal : metrics.totalChapterPages,
      overallPercent: metrics.overallPercent,
      updatedAt: Date.now(),
    };
  }, [book.id, chapters.length, chapterWordCounts]);

  const flushProgressNow = useCallback(() => {
    if (progressSaveTimerRef.current !== null) {
      window.clearTimeout(progressSaveTimerRef.current);
      progressSaveTimerRef.current = null;
    }
    onSaveProgress(buildLiveProgressPayload());
  }, [buildLiveProgressPayload, onSaveProgress]);

  // Persist reading progress (debounced during active scroll/page turns + immediate flush on exit/background)
  useEffect(() => {
    if (progressSaveTimerRef.current !== null) {
      window.clearTimeout(progressSaveTimerRef.current);
    }
    progressSaveTimerRef.current = window.setTimeout(() => {
      progressSaveTimerRef.current = null;
      onSaveProgress({
        bookId: book.id,
        chapterIndex,
        scrollRatio: effectiveRatio,
        pageIndex:
          settings.readingMode === 'paged'
            ? pagedPageIndex + 1
            : progressMetrics.chapterPage,
        totalPagesInChapter:
          settings.readingMode === 'paged'
            ? pagedTotalPages
            : progressMetrics.totalChapterPages,
        overallPercent: progressMetrics.overallPercent,
        updatedAt: Date.now(),
      });
    }, 250);
    return () => {
      if (progressSaveTimerRef.current !== null) {
        window.clearTimeout(progressSaveTimerRef.current);
        progressSaveTimerRef.current = null;
      }
    };
  }, [
    book.id,
    chapterIndex,
    effectiveRatio,
    pagedPageIndex,
    pagedTotalPages,
    progressMetrics,
    settings.readingMode,
    onSaveProgress,
  ]);

  useEffect(() => {
    const onHidden = () => {
      if (document.visibilityState === 'hidden') {
        flushProgressNow();
      }
    };
    window.addEventListener('pagehide', flushProgressNow);
    document.addEventListener('visibilitychange', onHidden);
    return () => {
      window.removeEventListener('pagehide', flushProgressNow);
      document.removeEventListener('visibilitychange', onHidden);
      flushProgressNow();
    };
  }, [flushProgressNow]);

  const handleBackClick = useCallback(() => {
    flushProgressNow();
    onBackToLibrary();
  }, [flushProgressNow, onBackToLibrary]);

  const jumpToChapter = useCallback(
    (
      targetIdx: number,
      targetScrollRatio = 0,
      fragmentId?: string | null,
      annotationId?: string | null
    ) => {
      const clamped = Math.min(Math.max(0, targetIdx), Math.max(0, chapters.length - 1));
      setSelectionState(null);
      setPopoverState(null);
      setFootnotePopup(null);
      setChapterIndex(clamped);
      latestScrollRatioRef.current = targetScrollRatio;
      setScrollRatio(targetScrollRatio);
      if (fragmentId || annotationId) {
        pendingPagedRatioRef.current = null;
        pendingFragmentTargetRef.current = {
          chapterIndex: clamped,
          fragmentId,
          annotationId,
        };
        setPagedPageIndex(0);
        setFragmentJumpTick((t) => t + 1);
      } else {
        pendingFragmentTargetRef.current = null;
        pendingPagedRatioRef.current = targetScrollRatio > 0 ? targetScrollRatio : null;
        if (clamped === chapterIndex && pagedTotalPages > 1 && targetScrollRatio > 0) {
          setPagedPageIndex(
            Math.min(
              pagedTotalPages - 1,
              Math.max(0, Math.round(targetScrollRatio * (pagedTotalPages - 1)))
            )
          );
        } else {
          setPagedPageIndex(0);
        }
      }

      if (!fragmentId && !annotationId) {
        requestAnimationFrame(() => {
          requestAnimationFrame(() => {
            if (scrollContainerRef.current) {
              const el = scrollContainerRef.current;
              const maxScroll = Math.max(0, el.scrollHeight - el.clientHeight);
              programmaticScrollRef.current = true;
              el.scrollTop = targetScrollRatio * maxScroll;
              requestAnimationFrame(() => {
                programmaticScrollRef.current = false;
              });
            }
          });
        });
      }
    },
    [chapters.length, chapterIndex, pagedTotalPages]
  );

  // Resolve pending fragment / annotation scroll or page target once chapter DOM & pagination settle
  useEffect(() => {
    const pending = pendingFragmentTargetRef.current;
    if (!pending || pending.chapterIndex !== chapterIndex) return;

    const escapeIdSelector = (id: string) =>
      typeof CSS !== 'undefined' && typeof CSS.escape === 'function'
        ? CSS.escape(id)
        : id.replace(/([ #;?%&,.+*~':"!^$[\]()=>|/@])/g, '\\$1');
    const escapeAttrVal = (val: string) => val.replace(/["\\]/g, '\\$&');

    const findTargetElement = (root: HTMLElement): HTMLElement | null => {
      if (pending.annotationId) {
        const annoEl = root.querySelector(
          `[data-anno-id="${escapeAttrVal(pending.annotationId)}"]`
        ) as HTMLElement | null;
        if (annoEl) return annoEl;
      }
      if (pending.fragmentId) {
        const safeId = escapeIdSelector(pending.fragmentId);
        const safeAttr = escapeAttrVal(pending.fragmentId);
        return root.querySelector(`#${safeId}, [name="${safeAttr}"]`) as HTMLElement | null;
      }
      return null;
    };

    const timer = window.setTimeout(() => {
      if (pendingFragmentTargetRef.current !== pending) return;
      if (settings.readingMode === 'vertical') {
        if (proseRef.current) {
          const targetEl = findTargetElement(proseRef.current);
          if (targetEl) {
            targetEl.scrollIntoView({ behavior: 'auto', block: 'center' });
            pendingFragmentTargetRef.current = null;
          }
        }
        return;
      }

      const pagedActive = document.querySelector(
        '[data-testid="active-paged-prose"]'
      ) as HTMLElement | null;
      const pagedSurface = document.querySelector(
        '[data-testid="paged-reader-surface"]'
      ) as HTMLElement | null;
      if (pagedActive && pagedSurface) {
        const targetEl = findTargetElement(pagedActive);
        const pageW = pagedSurface.clientWidth || pagedSurface.getBoundingClientRect().width;
        if (targetEl && pageW > 0) {
          const measureNode =
            targetEl.getClientRects().length > 0
              ? targetEl
              : ((targetEl.querySelector('p, span, div, li') as HTMLElement | null) ?? targetEl);
          const rect = measureNode.getClientRects()[0] || measureNode.getBoundingClientRect();
          const proseRect = pagedActive.getBoundingClientRect();
          const targetPage = computeFragmentPageIndex({
            elementLeft: rect.left,
            proseLeft: proseRect.left,
            pageWidth: pageW,
            totalPages: pagedTotalPages,
          });
          setPagedPageIndex(targetPage);
          pendingFragmentTargetRef.current = null;
        }
      }
    }, 90);

    return () => window.clearTimeout(timer);
  }, [chapterIndex, processedCurrentHtml, settings.readingMode, pagedTotalPages, fragmentJumpTick]);

  const triggerChapterLoad = useCallback(
    (dir: 'prev' | 'next') => {
      const targetIdx = dir === 'next' ? chapterIndex + 1 : chapterIndex - 1;
      if (targetIdx < 0 || targetIdx >= chapters.length) {
        setPullDirection(null);
        setPullDistance(0);
        return;
      }
      setIsLoadingChapter(true);
      if (chapterLoadTimerRef.current !== null) {
        window.clearTimeout(chapterLoadTimerRef.current);
      }
      chapterLoadTimerRef.current = window.setTimeout(() => {
        chapterLoadTimerRef.current = null;
        jumpToChapter(targetIdx, dir === 'prev' ? 0.92 : 0);
        setIsLoadingChapter(false);
        setPullDirection(null);
        setPullDistance(0);
      }, 280);
    },
    [chapterIndex, chapters.length, jumpToChapter]
  );

  // Touch Handlers (Pull-to-Load + Left/Right Edge Swipe Gestures)
  const handleTouchStart = (e: React.TouchEvent) => {
    const touch = e.touches[0];
    if (!touch) return;

    const w = window.innerWidth;
    if (touch.clientX < 30 && settings.leftEdgeBrightness) {
      edgeSwipeRef.current = {
        side: 'left',
        startY: touch.clientY,
        startValue: settings.screenDimmer,
      };
      return;
    }
    if (touch.clientX > w - 30 && settings.rightEdgeFontSize) {
      edgeSwipeRef.current = {
        side: 'right',
        startY: touch.clientY,
        startValue: settings.fontSize,
      };
      return;
    }

    if (settings.readingMode !== 'vertical' || isLoadingChapter) return;
    const el = scrollContainerRef.current;
    const atTop = el ? el.scrollTop <= 2 : false;
    const atBottom = el ? el.scrollTop + el.clientHeight >= el.scrollHeight - 4 : false;
    pullAnchorYRef.current = atTop || atBottom ? touch.clientY : null;
    setIsPullDragging(true);
  };

  const handleTouchMove = (e: React.TouchEvent) => {
    const touch = e.touches[0];
    if (!touch) return;
    lastManualScrollAtRef.current = Date.now();

    if (edgeSwipeRef.current) {
      const dy = edgeSwipeRef.current.startY - touch.clientY;
      if (edgeSwipeRef.current.side === 'left') {
        const nextDim = Math.max(0, Math.min(70, Math.round(edgeSwipeRef.current.startValue - dy * 0.25)));
        onUpdateSettings({ ...latestSettingsRef.current, screenDimmer: nextDim });
        setEdgeGestureHud(`Brightness: ${100 - nextDim}%`);
      } else {
        const nextSize = Math.max(10, Math.min(36, Math.round(edgeSwipeRef.current.startValue + dy * 0.04)));
        onUpdateSettings({ ...latestSettingsRef.current, fontSize: nextSize });
        setEdgeGestureHud(`Font Size: ${nextSize}`);
      }
      return;
    }

    if (settings.readingMode !== 'vertical' || isLoadingChapter) return;
    const el = scrollContainerRef.current;
    if (!el) return;

    const atTop = el.scrollTop <= 2;
    const atBottom = el.scrollTop + el.clientHeight >= el.scrollHeight - 4;
    const nextPull = computeVerticalPull({
      atTop,
      atBottom,
      currentY: touch.clientY,
      anchorY: pullAnchorYRef.current,
      currentDirection: pullDirectionRef.current,
      threshold: PULL_THRESHOLD,
    });

    pullAnchorYRef.current = nextPull.anchorY;
    setPullDirection(nextPull.direction);
    setPullDistance(nextPull.distance);
  };

  const handleTouchEnd = () => {
    if (edgeSwipeRef.current) {
      edgeSwipeRef.current = null;
      if (edgeHudTimerRef.current !== null) {
        window.clearTimeout(edgeHudTimerRef.current);
      }
      edgeHudTimerRef.current = window.setTimeout(() => {
        edgeHudTimerRef.current = null;
        setEdgeGestureHud(null);
      }, 900);
      return;
    }
    if (settings.readingMode !== 'vertical') return;
    setIsPullDragging(false);
    pullAnchorYRef.current = null;
    if (pullDirection && pullDistance >= PULL_THRESHOLD) {
      triggerChapterLoad(pullDirection);
    } else {
      setPullDirection(null);
      setPullDistance(0);
    }
  };

  const handleWheel = (e: React.WheelEvent) => {
    lastManualScrollAtRef.current = Date.now();
    if (settings.readingMode !== 'vertical' || isLoadingChapter) return;
    const el = scrollContainerRef.current;
    if (!el) return;

    const atTop = el.scrollTop <= 2;
    const atBottom = el.scrollTop + el.clientHeight >= el.scrollHeight - 4;

    if (pullDirectionRef.current === 'next' && atBottom && e.deltaY < 0) {
      e.preventDefault();
      wheelAccumRef.current = Math.max(0, wheelAccumRef.current - Math.abs(e.deltaY) * 0.45);
      setPullDistance(wheelAccumRef.current);
      if (wheelAccumRef.current <= 0) setPullDirection(null);
      return;
    }

    if (pullDirectionRef.current === 'prev' && atTop && e.deltaY > 0) {
      e.preventDefault();
      wheelAccumRef.current = Math.max(0, wheelAccumRef.current - Math.abs(e.deltaY) * 0.45);
      setPullDistance(wheelAccumRef.current);
      if (wheelAccumRef.current <= 0) setPullDirection(null);
      return;
    }

    if ((atBottom && e.deltaY > 0) || (atTop && e.deltaY < 0)) {
      const dir: 'prev' | 'next' = e.deltaY > 0 ? 'next' : 'prev';
      wheelAccumRef.current = Math.min(120, wheelAccumRef.current + Math.abs(e.deltaY) * 0.38);
      setPullDirection(dir);
      setPullDistance(wheelAccumRef.current);

      if (wheelTimeoutRef.current) window.clearTimeout(wheelTimeoutRef.current);
      if (wheelAccumRef.current >= PULL_THRESHOLD) {
        wheelAccumRef.current = 0;
        triggerChapterLoad(dir);
      } else {
        wheelTimeoutRef.current = window.setTimeout(() => {
          wheelAccumRef.current = 0;
          setPullDirection(null);
          setPullDistance(0);
        }, 280);
      }
    }
  };

  const inspectSelection = useCallback(() => {
    const sel = window.getSelection();
    const containerEl =
      proseRef.current ||
      (document.querySelector('[data-testid="active-paged-prose"]') as HTMLElement | null);
    if (!sel || sel.isCollapsed || !containerEl) {
      return;
    }
    const text = sel.toString().trim();
    if (!text) return;

    const range = sel.getRangeAt(0);
    if (!containerEl.contains(range.commonAncestorContainer)) {
      return;
    }

    const rect = range.getBoundingClientRect();
    if (rect.width === 0 && rect.height === 0) return;

    const clientRects = range.getClientRects();
    const firstRect = clientRects[0] || rect;
    const lastRect = clientRects[clientRects.length - 1] || rect;

    // Detect if the selection lies inside or overlaps an existing highlighted span
    let matchedAnnotationId: string | null = null;
    const startEl =
      range.startContainer.nodeType === Node.ELEMENT_NODE
        ? (range.startContainer as HTMLElement)
        : range.startContainer.parentElement;
    const endEl =
      range.endContainer.nodeType === Node.ELEMENT_NODE
        ? (range.endContainer as HTMLElement)
        : range.endContainer.parentElement;
    const startAnnoId = startEl?.closest('[data-anno-id]')?.getAttribute('data-anno-id') || null;
    const endAnnoId = endEl?.closest('[data-anno-id]')?.getAttribute('data-anno-id') || null;
    if (startAnnoId && (!endAnnoId || startAnnoId === endAnnoId)) {
      matchedAnnotationId = startAnnoId;
    } else if (endAnnoId && !startAnnoId) {
      matchedAnnotationId = endAnnoId;
    } else {
      const annoNodes = containerEl.querySelectorAll('[data-anno-id]');
      for (let i = 0; i < annoNodes.length; i++) {
        const node = annoNodes[i];
        if (typeof range.intersectsNode === 'function' && range.intersectsNode(node)) {
          matchedAnnotationId = node.getAttribute('data-anno-id');
          break;
        }
      }
    }

    // Compute which occurrence index of this quote in the chapter was selected
    let occurrenceIndex: number | undefined;
    try {
      const normQuote = text.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
      if (normQuote.length > 0) {
        const walker = document.createTreeWalker(containerEl, NodeFilter.SHOW_TEXT);
        let beforeText = '';
        let lastBlockEl: Element | null = null;
        let node: Node | null;
        while ((node = walker.nextNode())) {
          const parentEl = node.parentElement;
          if (parentEl && /^(style|script|svg|noscript)$/i.test(parentEl.tagName)) {
            continue;
          }
          const cmpStart = range.comparePoint(node, 0);
          if (cmpStart >= 0) break;

          const blockEl =
            parentEl?.closest(
              'p, div, li, h1, h2, h3, h4, h5, h6, blockquote, dd, dt, td, th, pre, figcaption, article, section'
            ) ?? null;
          if (
            lastBlockEl &&
            blockEl !== lastBlockEl &&
            beforeText.length > 0 &&
            !beforeText.endsWith(' ')
          ) {
            beforeText += ' ';
          }
          lastBlockEl = blockEl;

          const textNode = node as Text;
          const cmpEnd = range.comparePoint(textNode, textNode.length);
          const chunk = cmpEnd > 0 ? textNode.data.slice(0, range.startOffset) : textNode.data;
          const normalizedChunk = chunk.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ');
          if (normalizedChunk === ' ') {
            if (beforeText.length > 0 && !beforeText.endsWith(' ')) beforeText += ' ';
          } else if (normalizedChunk.startsWith(' ') && beforeText.endsWith(' ')) {
            beforeText += normalizedChunk.slice(1);
          } else {
            beforeText += normalizedChunk;
          }
          if (cmpEnd > 0) break;
        }

        const beforeLower = beforeText.toLowerCase();
        let count = 0;
        let searchIdx = 0;
        while (searchIdx <= beforeLower.length - normQuote.length) {
          const hit = beforeLower.indexOf(normQuote, searchIdx);
          if (hit === -1) break;
          count++;
          searchIdx = hit + Math.max(1, normQuote.length);
        }
        occurrenceIndex = count;
      }
    } catch {
      // Ignore DOM edge cases
    }

    setPopoverState(null);
    setSelectionState({
      text,
      anchorRect: {
        top: rect.top,
        bottom: rect.bottom,
        left: rect.left,
        right: rect.right,
        width: rect.width,
      },
      startHandle: { x: firstRect.left, y: firstRect.bottom },
      endHandle: { x: lastRect.right, y: lastRect.bottom },
      matchedAnnotationId,
      occurrenceIndex,
    });
  }, []);

  const inspectSelectionImmediate = useCallback(() => {
    inspectSelection();
    const sel = window.getSelection();
    if (!sel || sel.isCollapsed) {
      requestAnimationFrame(() => inspectSelection());
    }
  }, [inspectSelection]);

  useEffect(() => {
    const onPointerRelease = () => {
      isProsePointerDownRef.current = false;
    };
    const onSelChange = () => {
      const sel = window.getSelection();
      if (!sel || sel.isCollapsed || !sel.toString().trim()) {
        setSelectionState(null);
        return;
      }
      if (!isProsePointerDownRef.current) {
        if (selChangeTimerRef.current !== null) {
          window.clearTimeout(selChangeTimerRef.current);
        }
        selChangeTimerRef.current = window.setTimeout(() => {
          selChangeTimerRef.current = null;
          inspectSelection();
        }, 24);
      }
    };
    window.addEventListener('pointerup', onPointerRelease, { capture: true });
    window.addEventListener('pointercancel', onPointerRelease, { capture: true });
    document.addEventListener('selectionchange', onSelChange);
    return () => {
      window.removeEventListener('pointerup', onPointerRelease, { capture: true });
      window.removeEventListener('pointercancel', onPointerRelease, { capture: true });
      document.removeEventListener('selectionchange', onSelChange);
      if (selChangeTimerRef.current !== null) {
        window.clearTimeout(selChangeTimerRef.current);
      }
    };
  }, [inspectSelection]);

  const handleTapAnnotationById = useCallback(
    (annoId: string, rect: { top: number; bottom: number; left: number; width: number }) => {
      const found = annotations.find((a) => a.id === annoId);
      if (found) {
        setSelectionState(null);
        setPopoverState({
          annotation: found,
          rect,
        });
      }
    },
    [annotations]
  );

  const handleChapterLinkClick = useCallback(
    (anchorEl: HTMLAnchorElement) => {
      const resolved = resolveEpubInternalLink({
        rawHref: anchorEl.getAttribute('href') || '',
        epubHref: anchorEl.getAttribute('data-epub-href'),
        linkText: anchorEl.textContent || '',
        epubType: anchorEl.getAttribute('epub:type') || '',
        role: anchorEl.getAttribute('role') || '',
        className: anchorEl.className || '',
        chapters,
        currentChapterIndex: chapterIndex,
      });

      if (resolved.kind === 'footnote') {
        setPopoverState(null);
        setSelectionState(null);
        setFootnotePopup(resolved.footnote);
      } else if (resolved.kind === 'chapter') {
        jumpToChapter(resolved.chapterIndex, 0, resolved.fragmentId);
      }
    },
    [chapters, chapterIndex, jumpToChapter]
  );

  const handleProseClick = (e: React.MouseEvent) => {
    const target = e.target as HTMLElement;
    const anchorEl = target.closest('a') as HTMLAnchorElement | null;
    if (anchorEl) {
      if (!anchorEl.hasAttribute('data-epub-external')) {
        e.preventDefault();
        e.stopPropagation();
        handleChapterLinkClick(anchorEl);
      }
      return;
    }

    if (target.closest('button, input, textarea, select')) {
      return;
    }

    const sel = window.getSelection();
    if (sel && !sel.isCollapsed && sel.toString().trim().length > 0) {
      inspectSelection();
      return;
    }

    // Check existing highlight tap BEFORE chrome dismissal so tapping a highlight always opens its card
    const annoEl = target.closest('[data-anno-id]') as HTMLElement | null;
    if (annoEl) {
      const annoId = annoEl.getAttribute('data-anno-id');
      if (annoId) {
        const rect = annoEl.getBoundingClientRect();
        handleTapAnnotationById(annoId, {
          top: rect.top,
          bottom: rect.bottom,
          left: rect.left,
          width: rect.width,
        });
        return;
      }
    }

    if (settings.readingRuler) {
      setRulerYPercent(Math.max(15, Math.min(82, Math.round((e.clientY / window.innerHeight) * 100))));
    }

    const now = performance.now();
    const isDoubleTap = e.detail >= 2;
    const chromeDecision = decideChromeTapAction({
      showChrome,
      isDoubleTap,
      now,
      lastTapAt: verticalLastTapRef.current,
      lastDismissedAt: chromeDismissedAtRef.current,
    });

    if (chromeDecision.action === 'dismiss') {
      verticalLastTapRef.current = chromeDecision.nextLastTapAt;
      chromeDismissedAtRef.current = chromeDecision.nextDismissedAt;
      setShowChrome(false);
      setShowOverflowMenu(false);
      return;
    }

    if (chromeDecision.action === 'absorb') {
      verticalLastTapRef.current = chromeDecision.nextLastTapAt;
      chromeDismissedAtRef.current = chromeDecision.nextDismissedAt;
      window.getSelection()?.removeAllRanges();
      return;
    }

    if (chromeDecision.action === 'open') {
      verticalLastTapRef.current = chromeDecision.nextLastTapAt;
      chromeDismissedAtRef.current = chromeDecision.nextDismissedAt;
      window.getSelection()?.removeAllRanges();
      setSelectionState(null);
      setShowChrome(true);
      return;
    }

    verticalLastTapRef.current = chromeDecision.nextLastTapAt;
    chromeDismissedAtRef.current = chromeDecision.nextDismissedAt;

    // Check custom 9-grid tap zones in vertical mode when configured
    const zoneAction = resolveTapZoneAction(
      e.clientX / Math.max(1, window.innerWidth),
      e.clientY / Math.max(1, window.innerHeight),
      settings.tapZones || []
    );
    if (zoneAction !== 'default') {
      const scroller = scrollContainerRef.current;
      if (zoneAction === 'toggleChrome') {
        setShowChrome((prev) => {
          if (prev) chromeDismissedAtRef.current = performance.now();
          return !prev;
        });
      } else if (zoneAction === 'nextPage' && scroller) {
        scroller.scrollBy({ top: Math.round(scroller.clientHeight * 0.85), behavior: 'smooth' });
      } else if (zoneAction === 'prevPage' && scroller) {
        scroller.scrollBy({ top: -Math.round(scroller.clientHeight * 0.85), behavior: 'smooth' });
      } else if (zoneAction === 'nextChapter' && chapterIndex + 1 < chapters.length) {
        jumpToChapter(chapterIndex + 1, 0);
      } else if (zoneAction === 'prevChapter' && chapterIndex > 0) {
        jumpToChapter(chapterIndex - 1, 0);
      } else if (zoneAction === 'bookmarks') handleToggleBookmark();
      else if (zoneAction === 'toc') setShowTocDrawer(true);
      else if (zoneAction === 'options') openSettingsTab('visual');
      else if (zoneAction === 'tts') ttsSession.requestTtsAction({ kind: 'toggle' });
      return;
    }
  };

  const currentBookmark = bookmarks.find(
    (b) => b.chapterIndex === chapterIndex && Math.abs(b.scrollRatio - effectiveRatio) < 0.08
  );

  const handleToggleBookmark = () => {
    if (currentBookmark) {
      onDeleteBookmark(currentBookmark.id);
      showToast('Bookmark removed');
    } else {
      const snippet = currentChapter?.plainText.slice(0, 110) || currentChapter?.title || '';
      onSaveBookmark({
        id: `bm_${Date.now()}`,
        bookId: book.id,
        chapterIndex,
        chapterTitle: currentChapter?.title || `Chapter ${chapterIndex + 1}`,
        snippet,
        scrollRatio: effectiveRatio,
        createdAt: Date.now(),
      });
      showToast('Bookmark added');
    }
  };

  const handleQuickHighlight = (quote: string, style: HighlightStyle, color: string) => {
    const now = Date.now();
    onSaveAnnotation({
      id: `anno_${now}_${Math.random().toString(36).slice(2, 6)}`,
      bookId: book.id,
      chapterIndex,
      quote,
      occurrenceIndex: selectionState?.occurrenceIndex,
      noteText: '',
      style,
      color,
      highlightAllTerm: false,
      createdAt: now,
      updatedAt: now,
    });
    window.getSelection()?.removeAllRanges();
    showToast('Highlighted');
  };

  const handleCopyText = async (text: string) => {
    const ok = await copyTextRobustly(text);
    showToast(ok ? 'Copied to clipboard' : 'Clipboard unavailable');
    window.getSelection()?.removeAllRanges();
  };

  const triggerStatusAction = (action: StatusBarTapAction) => {
    if (action === 'bookInfo') setShowBookInfoModal(true);
    else if (action === 'bookmarks') handleToggleBookmark();
    else if (action === 'toc') setShowTocDrawer(true);
  };

  const findVisibleStartSegmentId = useCallback((): string | null => {
    const isVertical = settings.readingMode === 'vertical';
    const root = isVertical
      ? proseRef.current
      : (document.querySelector('[data-testid="active-paged-prose"]') as HTMLElement | null);
    if (!root) return null;

    const bounds = isVertical
      ? scrollContainerRef.current?.getBoundingClientRect()
      : (document.querySelector('[data-testid="paged-reader-surface"]') as HTMLElement | null)?.getBoundingClientRect();

    const segEls = root.querySelectorAll('.bf-tts-seg[data-tts-seg]');
    for (let i = 0; i < segEls.length; i++) {
      const el = segEls[i] as HTMLElement;
      const rect = el.getBoundingClientRect();
      if (rect.width === 0 && rect.height === 0) continue;
      if (!bounds) return el.getAttribute('data-tts-seg');
      if (
        rect.bottom >= bounds.top + 8 &&
        rect.top <= bounds.bottom - 8 &&
        rect.right >= bounds.left + 8 &&
        rect.left <= bounds.right - 8
      ) {
        return el.getAttribute('data-tts-seg');
      }
    }
    return segEls[0]?.getAttribute('data-tts-seg') || null;
  }, [settings.readingMode]);

  const findVisibleStartText = useCallback((): string | null => {
    const isVertical = settings.readingMode === 'vertical';
    const root = isVertical
      ? proseRef.current
      : (document.querySelector('[data-testid="active-paged-prose"]') as HTMLElement | null);
    if (!root) return null;

    const bounds = isVertical
      ? scrollContainerRef.current?.getBoundingClientRect()
      : (document.querySelector('[data-testid="paged-reader-surface"]') as HTMLElement | null)?.getBoundingClientRect();

    const blocks = root.querySelectorAll('p, h1, h2, h3, h4, h5, h6, li, blockquote, pre, dd, dt');
    for (let i = 0; i < blocks.length; i++) {
      const el = blocks[i] as HTMLElement;
      const text = (el.textContent || '').replace(/\s+/g, ' ').trim();
      if (!text || !/[a-zA-Z0-9\u00C0-\uFFFF]/.test(text)) continue;
      const rect = el.getBoundingClientRect();
      if (rect.width === 0 && rect.height === 0) continue;
      if (!bounds) return text;
      if (
        rect.bottom >= bounds.top + 8 &&
        rect.top <= bounds.bottom - 8 &&
        rect.right >= bounds.left + 8 &&
        rect.left <= bounds.right - 8
      ) {
        return text;
      }
    }
    return null;
  }, [settings.readingMode]);

  const ttsSession = useTtsSession({
    book,
    chapters,
    chapterIndex,
    processedChapterHtml: processedCurrentHtml,
    settings,
    onUpdateSettings,
    onNavigateToChapter: jumpToChapter,
    onToast: showToast,
    findVisibleStartSegmentId,
    findVisibleStartText,
  });

  const ttsHtmlActive =
    ttsSession.panelVisible ||
    ttsSession.status === 'speaking' ||
    ttsSession.status === 'paused' ||
    ttsSession.status === 'interrupted';

  const effectiveChapterHtml = ttsHtmlActive
    ? ttsSession.preparedChapter.markedHtml
    : processedCurrentHtml;

  // Apply non-destructive DOM highlight & auto-scroll/page follow for active spoken segment
  useEffect(() => {
    const containers = [
      proseRef.current,
      settings.readingMode === 'paged'
        ? (document.querySelector('[data-testid="active-paged-prose"]') as HTMLElement | null)
        : null,
    ].filter(Boolean) as HTMLElement[];

    for (const c of containers) {
      c.querySelectorAll('.bf-tts-seg[data-tts-active="true"]').forEach((node) => {
        node.removeAttribute('data-tts-active');
      });
    }

    const activeId = ttsSession.activeSegmentId;
    if (!activeId) return;

    const escapedId = activeId.replace(/["\\]/g, '\\$&');
    const matchedEls: HTMLElement[] = [];
    for (const c of containers) {
      c.querySelectorAll(`.bf-tts-seg[data-tts-seg="${escapedId}"]`).forEach((node) => {
        node.setAttribute('data-tts-active', 'true');
        matchedEls.push(node as HTMLElement);
      });
    }

    const primaryEl = matchedEls[0];
    if (!primaryEl) return;

    const shouldFollow =
      settings.tts.autoScrollFollow &&
      ttsSession.status === 'speaking' &&
      Date.now() - lastManualScrollAtRef.current > 4500;
    if (!shouldFollow) return;

    if (settings.readingMode === 'vertical') {
      const containerRect = scrollContainerRef.current?.getBoundingClientRect();
      const elRect = primaryEl.getBoundingClientRect();
      if (
        !containerRect ||
        elRect.top < containerRect.top + 48 ||
        elRect.bottom > containerRect.bottom - 120
      ) {
        primaryEl.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
      return;
    }

    const pagedActive = document.querySelector('[data-testid="active-paged-prose"]') as HTMLElement | null;
    const pagedSurface = document.querySelector('[data-testid="paged-reader-surface"]') as HTMLElement | null;
    if (pagedActive && pagedSurface && pagedActive.contains(primaryEl)) {
      const pageW = pagedSurface.clientWidth || pagedSurface.getBoundingClientRect().width;
      if (pageW > 0) {
        const rect = primaryEl.getClientRects()[0] || primaryEl.getBoundingClientRect();
        const proseRect = pagedActive.getBoundingClientRect();
        const targetPage = computeFragmentPageIndex({
          elementLeft: rect.left,
          proseLeft: proseRect.left,
          pageWidth: pageW,
          totalPages: pagedTotalPages,
        });
        if (targetPage !== pagedPageIndex) {
          setPagedPageIndex(targetPage);
        }
      }
    }
  }, [
    ttsSession.activeSegmentId,
    ttsSession.status,
    effectiveChapterHtml,
    chapterIndex,
    settings.readingMode,
    settings.tts.autoScrollFollow,
    pagedTotalPages,
    pagedPageIndex,
  ]);

  const executeTapZoneAction = useCallback(
    (action: TapZoneAction) => {
      if (action === 'toggleChrome') {
        setShowChrome((p) => {
          if (p) chromeDismissedAtRef.current = performance.now();
          return !p;
        });
      } else if (action === 'nextChapter' && chapterIndex + 1 < chapters.length) jumpToChapter(chapterIndex + 1, 0);
      else if (action === 'prevChapter' && chapterIndex > 0) jumpToChapter(chapterIndex - 1, 0);
      else if (action === 'bookmarks') handleToggleBookmark();
      else if (action === 'toc') setShowTocDrawer(true);
      else if (action === 'options') openSettingsTab('visual');
      else if (action === 'tts') ttsSession.requestTtsAction({ kind: 'toggle' });
    },
    [chapterIndex, chapters.length, jumpToChapter, handleToggleBookmark, openSettingsTab, ttsSession]
  );

  const handleUpdateExistingHighlight = useCallback(
    (id: string, style: HighlightStyle, color: string) => {
      const existing = annotations.find((a) => a.id === id);
      if (!existing) return;
      onSaveAnnotation({
        ...existing,
        style,
        color,
        updatedAt: Date.now(),
      });
    },
    [annotations, onSaveAnnotation]
  );

  const matchingSelectionAnnotation = useMemo(() => {
    if (!selectionState) return null;
    const norm = selectionState.text.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
    if (selectionState.matchedAnnotationId) {
      const direct = annotations.find((a) => a.id === selectionState.matchedAnnotationId);
      if (direct) {
        const directNorm = direct.quote.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
        if (directNorm === norm || directNorm.includes(norm)) {
          return direct;
        }
      }
    }
    return (
      annotations.find((a) => {
        if (a.chapterIndex !== chapterIndex && !a.highlightAllTerm) return false;
        const qNorm = a.quote.replace(/\u00A0/g, ' ').replace(/\s+/g, ' ').trim().toLowerCase();
        if (qNorm !== norm) return false;
        if (
          typeof selectionState.occurrenceIndex === 'number' &&
          typeof a.occurrenceIndex === 'number' &&
          !a.highlightAllTerm
        ) {
          return a.occurrenceIndex === selectionState.occurrenceIndex;
        }
        return true;
      }) || null
    );
  }, [selectionState, annotations, chapterIndex]);

  const handleCommitPagedChange = useCallback(
    (nextPageIndex: number, chapterDelta: -1 | 0 | 1) => {
      pendingPagedRatioRef.current = null;
      setSelectionState(null);
      setPopoverState(null);
      setFootnotePopup(null);
      if (chapterDelta === 0) {
        setPagedPageIndex(nextPageIndex);
      } else {
        const curIdx = latestChapterIndexRef.current;
        const targetChapter = Math.min(Math.max(0, curIdx + chapterDelta), chapters.length - 1);
        setChapterIndex(targetChapter);
        setPagedPageIndex(nextPageIndex);
        latestScrollRatioRef.current = 0;
        setScrollRatio(0);
      }
    },
    [chapters.length]
  );

  const handleToggleChromeFromPaged = useCallback(() => {
    setShowOverflowMenu(false);
    setShowChrome((prev) => !prev);
  }, []);

  const handleDismissChromeFromPaged = useCallback(() => {
    setShowOverflowMenu(false);
    setShowChrome(false);
  }, []);

  const isAnyModalOpen = Boolean(
    noteDialogState ||
      footnotePopup ||
      showSettingsSheet ||
      showTocDrawer ||
      showGlossaryDrawer ||
      showGalleryModal ||
      showBookInfoModal ||
      quoteToShare ||
      showSearchBar
  );

  const searchMatches = useMemo(() => {
    if (!showSearchBar || debouncedSearchQuery.trim().length < 2) return [];
    return searchChapters(chapters, debouncedSearchQuery, glossaryRules);
  }, [showSearchBar, chapters, debouncedSearchQuery, glossaryRules]);

  const bookHasEmbeddedFonts = useMemo(() => bookHasRealEmbeddedFonts(book), [book]);
  const fontResolution = useMemo(
    () =>
      resolveEffectiveFontSelection({
        fontFamily: settings.fontFamily,
        usePublisherStyles: settings.usePublisherStyles,
        bookHasEmbeddedFonts,
        customFonts: settings.customFonts,
      }),
    [settings.fontFamily, settings.usePublisherStyles, bookHasEmbeddedFonts, settings.customFonts]
  );
  const activeFontStack = fontResolution.activeFontStack;
  const fontSourceTag =
    activeFontStack === null
      ? 'epub-embedded'
      : fontResolution.appliedDefaultHelvetica
        ? 'default-helvetica'
        : settings.customFonts.some((cf) => cf.id === settings.fontFamily)
          ? 'custom-upload'
          : fontResolution.preset
            ? 'curated-preset'
            : 'device-font';

  // Load selected Google Font once per family selection and cache globally across chapters
  useEffect(() => {
    if (!fontResolution.familyToLoad) return;
    let cancelled = false;
    ensureReadingFontLoaded(fontResolution.familyToLoad).then(() => {
      if (!cancelled) {
        setFontReadyTick((t) => t + 1);
      }
    });
    return () => {
      cancelled = true;
    };
  }, [fontResolution.familyToLoad]);

  const runtimeEmbeddedCss = useMemo(
    () =>
      settings.usePublisherStyles
        ? sanitizeRuntimeEmbeddedCss(book.embeddedCss, {
            isDarkTheme: activeTheme.isDark,
            overrideBookColor: settings.overrideBookColor,
          })
        : '',
    [settings.usePublisherStyles, book.embeddedCss, activeTheme.isDark, settings.overrideBookColor]
  );

  const hasAlignOverride = settings.textAlign && settings.textAlign !== 'epub-default';
  const computedFontSize = `${(settings.fontSize * settings.fontScale).toFixed(1)}px`;
  const weightResolution = useMemo(
    () =>
      resolveEffectiveBodyWeight({
        requestedWeight: settings.fontWeight,
        fontWeightBold: settings.fontWeightBold,
        preset: fontResolution.preset,
      }),
    [settings.fontWeight, settings.fontWeightBold, fontResolution.preset]
  );
  const effectiveFontWeight = weightResolution.effectiveWeight;
  const hasCustomWeight = weightResolution.hasCustomWeight;

  const verticalProseClasses = [
    'bookflow-reader-prose bf-vertical-prose bf-chapter-enter mx-auto max-w-2xl',
    settings.usePublisherStyles ? 'bf-epub-css' : '',
    settings.overrideBookColor ? 'bf-override-color' : '',
    activeFontStack ? 'bf-force-font' : '',
    hasAlignOverride ? 'bf-align-override' : '',
    hasCustomWeight ? 'bf-custom-weight' : '',
    weightResolution.isNativeWeight ? 'bf-no-synth-weight' : '',
    settings.fontWeightBold && !hasCustomWeight ? 'bf-bold' : '',
    settings.fontItalic ? 'bf-italic' : '',
    settings.fontUnderline ? 'bf-underline' : '',
    settings.textShadow ? 'bf-text-shadow' : '',
    settings.hyphenation ? 'bf-hyphenate' : '',
    isPullDragging ? '' : 'transition-transform duration-200 ease-out',
  ]
    .filter(Boolean)
    .join(' ');

  const textureClass =
    activeTheme.texture === 'starry'
      ? 'bf-texture-starry'
      : activeTheme.texture === 'paper'
        ? 'bf-texture-paper'
        : '';

  const hasCustomBgImg = isSafeImageUrl(activeTheme.customBgImage);
  const customBgIsTiled = isTiledTexturePreset(activeTheme.customBgImage);

  const nextChapter = chapters[chapterIndex + 1];
  const prevChapter = chapters[chapterIndex - 1];

  const statusBarAlignClass =
    settings.statusBar.align === 'left'
      ? 'justify-start gap-3'
      : settings.statusBar.align === 'right'
        ? 'justify-end gap-3'
        : 'justify-between';

  const miniStatusBarNode = settings.statusBar.visible && (
    <footer
      data-testid="mini-status-bar"
      data-align={settings.statusBar.align}
      className={`h-7 flex items-center ${statusBarAlignClass} tabular-nums select-none z-20 shrink-0`}
      style={{
        color: activeTheme.footerColor,
        fontSize: `${settings.statusBar.fontSize}px`,
        paddingLeft: `${settings.statusBar.margin}px`,
        paddingRight: `${settings.statusBar.margin}px`,
      }}
    >
      <button
        type="button"
        aria-label="Status bar left action"
        onClick={() => triggerStatusAction(settings.statusBar.tapLeftAction)}
        className="flex items-center gap-2 hover:opacity-100 opacity-90 shrink-0"
      >
        {settings.statusBar.showBatteryTime && (
          <>
            {batteryPercent !== null && (
              <span className="inline-flex items-center rounded border border-current/40 px-1 py-0 text-[9px] leading-tight">
                {batteryPercent}%
              </span>
            )}
            <span>{clockText}</span>
          </>
        )}
      </button>

      <button
        type="button"
        aria-label="Open contents from status bar"
        onClick={() => setShowTocDrawer(true)}
        className="flex items-center justify-center gap-1 min-w-0 max-w-[60%] hover:opacity-100 opacity-90"
      >
        {settings.statusBar.showChapterName && (
          <span className="truncate">{currentChapter?.title}</span>
        )}
        {settings.statusBar.showChapterPages && (
          <span className="shrink-0">
            (
            {settings.readingMode === 'paged'
              ? `${pagedPageIndex + 1}/${pagedTotalPages}`
              : `${progressMetrics.chapterPage}/${progressMetrics.totalChapterPages}`}
            )
          </span>
        )}
        {settings.statusBar.showTotalPages && (
          <span className="shrink-0">
            [{progressMetrics.estimatedBookPage}/{progressMetrics.estimatedTotalBookPages}]
          </span>
        )}
      </button>

      <button
        type="button"
        aria-label="Status bar right action"
        onClick={() => triggerStatusAction(settings.statusBar.tapRightAction)}
        className="hover:opacity-100 opacity-90 shrink-0"
      >
        {settings.statusBar.showProgress ? `${progressMetrics.overallPercent.toFixed(1)}%` : ''}
      </button>
    </footer>
  );

  return (
    <div
      ref={rootRef}
      data-testid="reader-root"
      onContextMenu={(e) => {
        e.preventDefault();
        e.stopPropagation();
      }}
      className="fixed inset-0 flex flex-col overflow-hidden select-none"
      style={{
        backgroundColor: activeTheme.bgColor,
        color: activeTheme.textColor,
        paddingTop: 'var(--bf-safe-top)',
        paddingRight: 'var(--bf-safe-right)',
        paddingBottom: 'var(--bf-safe-bottom)',
        paddingLeft: 'var(--bf-safe-left)',
      }}
    >
      {customFontCss && <style>{customFontCss}</style>}
      {runtimeEmbeddedCss && <style>{runtimeEmbeddedCss}</style>}
      {settings.overrideBookColor && (
        <style>{`.bookflow-reader-prose.bf-override-color, .bookflow-reader-prose.bf-override-color * { color: ${sanitizeHexColor(activeTheme.textColor, '#e2e8f0')} !important; } .bookflow-reader-prose.bf-override-color, .bookflow-reader-prose.bf-override-color *:not(.bf-anno-span):not(.bf-tts-seg) { background-color: transparent !important; }`}</style>
      )}

      {/* Independent Background Texture / Custom Image Layer with Configurable Opacity & Blur */}
      {(textureClass || hasCustomBgImg) && settings.backgroundTextureOpacity > 0 && (
        <div
          aria-hidden="true"
          data-testid="reader-bg-layer"
          className={`pointer-events-none fixed inset-0 z-0 ${
            hasCustomBgImg
              ? customBgIsTiled
                ? 'bg-repeat'
                : 'bg-cover bg-center'
              : textureClass
          }`}
          style={{
            opacity: settings.backgroundTextureOpacity,
            filter:
              settings.backgroundTextureBlur > 0
                ? `blur(${settings.backgroundTextureBlur}px)`
                : undefined,
            backgroundImage: hasCustomBgImg ? `url("${activeTheme.customBgImage}")` : undefined,
          }}
        />
      )}

      {/* Optional Top Mini Status Bar */}
      {settings.statusBar.position === 'top' && miniStatusBarNode}

      {/* Floating Top Bar */}
      {showChrome && (
        <header
          data-testid="reader-top-bar"
          className="fixed top-0 inset-x-0 z-40 h-14 px-2 sm:px-4 flex items-center justify-between gap-2 border-b"
          style={{
            backgroundColor: `${activeTheme.surfaceColor}F7`,
            borderColor: activeTheme.borderColor,
            color: activeTheme.textColor,
            height: 'calc(3.5rem + var(--bf-safe-top))',
            paddingTop: 'var(--bf-safe-top)',
            paddingLeft: 'max(0.5rem, var(--bf-safe-left))',
            paddingRight: 'max(0.5rem, var(--bf-safe-right))',
          }}
        >
          <div className="flex items-center gap-1 min-w-0">
            <button
              type="button"
              aria-label="Back to library"
              onClick={handleBackClick}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl hover:bg-black/10 dark:hover:bg-white/10"
            >
              <ArrowLeft className="h-5 w-5" />
            </button>
            <div className="min-w-0">
              <h1 className="text-sm font-semibold truncate">{book.title}</h1>
              <p className="text-[11px] opacity-70 truncate">{currentChapter?.title}</p>
            </div>
          </div>

          <div className="flex items-center gap-0.5 shrink-0">
            <button
              type="button"
              aria-label="Search in book"
              onClick={() => setShowSearchBar((s) => !s)}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10"
            >
              <Search className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label="EPUB image gallery"
              onClick={() => setShowGalleryModal(true)}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10"
            >
              <Images className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label={currentBookmark ? 'Remove bookmark' : 'Add bookmark'}
              onClick={handleToggleBookmark}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10"
            >
              {currentBookmark ? (
                <BookmarkCheck className="h-4 w-4" style={{ color: activeTheme.accentColor }} />
              ) : (
                <Bookmark className="h-4 w-4" />
              )}
            </button>
            {!isNativeApp && canFullscreen && (
              <button
                type="button"
                aria-label={isFullscreen ? 'Exit fullscreen' : 'Enter fullscreen'}
                onClick={toggleFullscreen}
                className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10"
              >
                {isFullscreen ? <Minimize2 className="h-4 w-4" /> : <Maximize2 className="h-4 w-4" />}
              </button>
            )}
            <div ref={overflowMenuRef} className="relative">
              <button
                type="button"
                aria-label="Reader overflow menu"
                aria-expanded={showOverflowMenu}
                data-testid="reader-overflow-btn"
                onClick={() => setShowOverflowMenu((v) => !v)}
                className="min-h-[42px] min-w-[38px] flex items-center justify-center rounded-xl hover:bg-white/10"
              >
                <MoreVertical className="h-4 w-4" />
              </button>

              {showOverflowMenu && (
                <div
                  role="menu"
                  data-testid="reader-overflow-menu"
                  className="absolute right-0 top-12 z-50 w-56 rounded-2xl border bf-ui-surface p-1.5 shadow-2xl text-xs"
                  onClick={() => setShowOverflowMenu(false)}
                >
                  <button
                    type="button"
                    data-testid="overflow-speak-tts-btn"
                    onClick={() => {
                      if (!settings.tts.enabled) {
                        ttsSession.requestTtsAction({ kind: 'play', fromVisible: true });
                      } else if (ttsSession.panelVisible && ttsSession.status === 'speaking') {
                        void ttsSession.pauseTts('user');
                      } else if (ttsSession.panelVisible) {
                        void ttsSession.stopTts('user');
                      } else {
                        ttsSession.requestTtsAction({ kind: 'play', fromVisible: true });
                      }
                    }}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-hover text-left font-medium bf-ui-accent"
                  >
                    <Volume2 className="h-3.5 w-3.5" />
                    {ttsSession.panelVisible ? 'Close Speak (TTS)' : 'Speak (TTS)'}
                  </button>
                  <div className="my-1 border-t bf-ui-border" />
                  <button
                    type="button"
                    onClick={() =>
                      setQuoteToShare(currentChapter?.plainText.slice(0, 180) || book.title)
                    }
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-hover text-left"
                  >
                    <Share2 className="h-3.5 w-3.5 bf-ui-muted" />
                    Share Quote Card...
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowBookInfoModal(true)}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 bf-ui-hover text-left"
                  >
                    <Info className="h-3.5 w-3.5 bf-ui-muted" />
                    Book Information
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>
      )}

      {/* In-Book Search Overlay */}
      {showSearchBar && (
        <div
          data-testid="reader-search-overlay"
          className="fixed top-14 inset-x-0 z-40 border-b bf-ui-surface p-3 shadow-xl"
          style={{
            top: 'calc(3.5rem + var(--bf-safe-top))',
            paddingLeft: 'max(0.75rem, var(--bf-safe-left))',
            paddingRight: 'max(0.75rem, var(--bf-safe-right))',
          }}
        >
          <div className="mx-auto max-w-2xl space-y-2">
            <div className="flex items-center gap-2">
              <input
                type="search"
                autoFocus
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Search across all chapters..."
                className="bf-ui-input flex-1 min-h-[42px] border px-3 text-sm"
              />
              <button
                type="button"
                aria-label="Close search"
                onClick={() => setShowSearchBar(false)}
                className="min-h-[42px] min-w-[42px] flex items-center justify-center rounded-xl bf-ui-hover"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {searchQuery.trim().length >= 2 && (
              <div className="max-h-52 overflow-y-auto divide-y bf-ui-border">
                {searchMatches.length === 0 ? (
                  <p className="py-3 text-xs bf-ui-muted">No matches found.</p>
                ) : (
                  searchMatches.map((m, idx) => (
                    <button
                      key={`${m.chapterIndex}_${idx}`}
                      type="button"
                      onClick={() => {
                        jumpToChapter(m.chapterIndex, m.ratioHint);
                        setShowSearchBar(false);
                      }}
                      className="w-full py-2.5 text-left bf-ui-hover px-2 rounded"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold bf-ui-accent truncate">{m.title}</span>
                        <span className="text-[10.5px] bf-ui-muted shrink-0 tabular-nums">
                          {m.matchCount} {m.matchCount === 1 ? 'match' : 'matches'}
                        </span>
                      </div>
                      <div className="text-xs bf-ui-muted line-clamp-1 mt-0.5">…{m.snippet}…</div>
                    </button>
                  ))
                )}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Primary Reading Surface */}
      {settings.readingMode === 'vertical' ? (
        <div className="relative z-10 flex-1 overflow-hidden flex flex-col">
          {pullDirection === 'prev' && (
            <PullToLoadIndicator
              direction="prev"
              pullDistance={pullDistance}
              threshold={PULL_THRESHOLD}
              isLoading={isLoadingChapter}
              hasTargetChapter={Boolean(prevChapter)}
              accentColor={activeTheme.accentColor}
              textColor={activeTheme.textColor}
            />
          )}

          <div
            ref={scrollContainerRef}
            data-testid="vertical-reader-scroll"
            onClick={handleProseClick}
            onScroll={(e) => {
              if (!programmaticScrollRef.current) {
                userScrolledInitialRef.current = true;
              }
              const el = e.currentTarget;
              const max = Math.max(1, el.scrollHeight - el.clientHeight);
              const nextRatio = Math.min(1, Math.max(0, el.scrollTop / max));
              latestScrollRatioRef.current = nextRatio;
              if (verticalScrollRafRef.current === null) {
                verticalScrollRafRef.current = requestAnimationFrame(() => {
                  verticalScrollRafRef.current = null;
                  const latest = latestScrollRatioRef.current;
                  setScrollRatio((cur) =>
                    latest === 0 || latest === 1 || Math.abs(cur - latest) >= 0.0005 ? latest : cur
                  );
                });
              }
            }}
            onTouchStart={handleTouchStart}
            onTouchMove={handleTouchMove}
            onTouchEnd={handleTouchEnd}
            onTouchCancel={handleTouchEnd}
            onWheel={handleWheel}
            className="flex-1 overflow-y-auto bf-no-scrollbar"
          >
            <div
              key={`ch_${chapterIndex}`}
              ref={proseRef}
              lang={book.language || 'en'}
              data-testid="vertical-reader-prose"
              data-active-font-family={fontResolution.displayLabel}
              data-font-source={fontSourceTag}
              data-effective-weight={effectiveFontWeight}
              onPointerDown={() => {
                isProsePointerDownRef.current = true;
              }}
              onMouseDown={(e) => {
                if (e.detail >= 2) {
                  e.preventDefault();
                  window.getSelection()?.removeAllRanges();
                }
              }}
              onPointerUp={(e) => {
                isProsePointerDownRef.current = false;
                if (e.detail < 2) inspectSelection();
              }}
              onPointerCancel={() => {
                isProsePointerDownRef.current = false;
                requestAnimationFrame(() => inspectSelection());
              }}
              onTouchEnd={() => {
                isProsePointerDownRef.current = false;
                inspectSelectionImmediate();
              }}
              className={verticalProseClasses}
              style={{
                paddingLeft: `${settings.marginLeft}px`,
                paddingRight: `${settings.marginRight}px`,
                paddingTop: `${settings.marginTop}px`,
                paddingBottom: `${settings.marginBottom}px`,
                fontFamily: activeFontStack || undefined,
                fontSize: computedFontSize,
                fontWeight: hasCustomWeight ? effectiveFontWeight : undefined,
                fontStyle: settings.fontItalic ? 'italic' : undefined,
                textDecoration: settings.fontUnderline ? 'underline' : undefined,
                textShadow: settings.textShadow
                  ? activeTheme.isDark
                    ? '0 1px 2px rgba(0,0,0,0.65)'
                    : '0 1px 2px rgba(0,0,0,0.28)'
                  : undefined,
                hyphens: settings.hyphenation ? 'auto' : undefined,
                lineHeight: settings.lineHeight,
                letterSpacing: `${settings.letterSpacing}em`,
                ...(hasAlignOverride
                  ? {
                      textAlign: settings.textAlign as React.CSSProperties['textAlign'],
                      ['--bf-align-override' as string]: settings.textAlign,
                    }
                  : {}),
                ...(activeFontStack ? { ['--bf-forced-font' as string]: activeFontStack } : {}),
                ['--bf-page-pl' as string]: `${settings.marginLeft}px`,
                ['--bf-page-pr' as string]: `${settings.marginRight}px`,
                ['--bf-page-pt' as string]: `${settings.marginTop}px`,
                ['--bf-page-pb' as string]: `${settings.marginBottom}px`,
                ['--bf-font-size' as string]: computedFontSize,
                ['--bf-font-weight' as string]: String(effectiveFontWeight),
                ['--bf-heading-weight' as string]: String(Math.max(effectiveFontWeight, 600)),
                ['--bf-line-height' as string]: String(settings.lineHeight),
                ['--bf-letter-spacing' as string]: `${settings.letterSpacing}em`,
                ['--bf-para-spacing' as string]: `${settings.paragraphSpacing}em`,
                ['--bf-para-indent' as string]: settings.indentFirstLine ? '1.6em' : '0em',
                ['--bf-text-shadow-color' as string]: activeTheme.isDark
                  ? 'rgba(0,0,0,0.65)'
                  : 'rgba(0,0,0,0.28)',
                transform:
                  pullDirection === 'next' && nextChapter
                    ? `translate3d(0, -${Math.round(pullDistance * 0.42)}px, 0)`
                    : pullDirection === 'prev' && prevChapter
                      ? `translate3d(0, ${Math.round(pullDistance * 0.42)}px, 0)`
                      : 'translate3d(0, 0, 0)',
              }}
              dangerouslySetInnerHTML={{ __html: effectiveChapterHtml }}
            />
          </div>

          {pullDirection === 'next' && (
            <PullToLoadIndicator
              direction="next"
              pullDistance={pullDistance}
              threshold={PULL_THRESHOLD}
              isLoading={isLoadingChapter}
              hasTargetChapter={Boolean(nextChapter)}
              accentColor={activeTheme.accentColor}
              textColor={activeTheme.textColor}
            />
          )}
        </div>
      ) : (
        /* Interactive Finger-Following Paged Mode */
        <InteractivePagedReader
          currentChapterHtml={effectiveChapterHtml}
          prevChapterHtml={processedPrevHtml}
          nextChapterHtml={processedNextHtml}
          bookLanguage={book.language || 'en'}
          chapterIndex={chapterIndex}
          totalChapters={chapters.length}
          pagedPageIndex={pagedPageIndex}
          pagedTotalPages={pagedTotalPages}
          settings={settings}
          activeTheme={activeTheme}
          activeFontStack={activeFontStack}
          effectiveWeightOverride={effectiveFontWeight}
          hasCustomWeightOverride={hasCustomWeight}
          isNativeWeight={weightResolution.isNativeWeight}
          activeFontLabel={fontResolution.displayLabel}
          fontSourceTag={fontSourceTag}
          fontReadyTick={fontReadyTick}
          textureClass={textureClass}
          showChrome={showChrome}
          isModalOpen={isAnyModalOpen}
          onPagedTotalPagesChange={handlePagedTotalPagesChange}
          onCommitPageChange={handleCommitPagedChange}
          onToggleChrome={handleToggleChromeFromPaged}
          onDismissChrome={handleDismissChromeFromPaged}
          onTapAnnotation={handleTapAnnotationById}
          onTapLink={handleChapterLinkClick}
          onUpdateRulerY={setRulerYPercent}
          onInspectSelection={inspectSelectionImmediate}
          onEdgeSwipeUpdate={setEdgeGestureHud}
          onUpdateSettings={onUpdateSettings}
          onExecuteTapAction={executeTapZoneAction}
        />
      )}

      {/* Optional Bottom Mini Status Bar */}
      {settings.statusBar.position === 'bottom' && miniStatusBarNode}

      {/* Configurable Reading Ruler (4 Moon+ Styles: Band, Underline, Focus Spotlight, Classic Ruler) */}
      {settings.readingRuler && (() => {
        const h = settings.readingRulerHeight || 62;
        const op = settings.readingRulerOpacity ?? 0.25;
        if (settings.readingRulerStyle === 'underline') {
          return (
            <div
              aria-hidden="true"
              data-testid="reading-ruler"
              className="pointer-events-none fixed inset-x-0 z-20 transition-all duration-150"
              style={{
                top: `${rulerYPercent}%`,
                height: '3px',
                backgroundColor: activeTheme.accentColor,
                opacity: Math.min(0.95, op + 0.35),
                boxShadow: `0 2px 8px ${activeTheme.accentColor}55`,
              }}
            />
          );
        }
        if (settings.readingRulerStyle === 'spotlight') {
          return (
            <div
              aria-hidden="true"
              data-testid="reading-ruler"
              className="pointer-events-none fixed inset-0 z-20 transition-all duration-150"
              style={{
                background: `linear-gradient(to bottom, rgba(0,0,0,${Math.min(0.75, op + 0.2)}) 0%, rgba(0,0,0,${Math.min(0.75, op + 0.2)}) ${Math.max(0, rulerYPercent - 4)}%, transparent ${rulerYPercent}%, transparent calc(${rulerYPercent}% + ${h}px), rgba(0,0,0,${Math.min(0.75, op + 0.2)}) calc(${rulerYPercent}% + ${h + 18}px), rgba(0,0,0,${Math.min(0.75, op + 0.2)}) 100%)`,
              }}
            />
          );
        }
        if (settings.readingRulerStyle === 'classic') {
          return (
            <div
              aria-hidden="true"
              data-testid="reading-ruler"
              className="pointer-events-none fixed inset-x-0 z-20 transition-all duration-150 border-t-2 border-b"
              style={{
                top: `${rulerYPercent}%`,
                height: `${h}px`,
                backgroundImage:
                  'repeating-linear-gradient(90deg, transparent, transparent 15px, currentColor 15px, currentColor 16px)',
                backgroundSize: '100% 6px',
                backgroundRepeat: 'no-repeat',
                backgroundPosition: 'top left',
                backgroundColor: activeTheme.isDark
                  ? `rgba(15, 23, 42, ${op})`
                  : `rgba(217, 119, 6, ${op * 0.55})`,
                borderColor: activeTheme.accentColor,
                color: activeTheme.accentColor,
              }}
            />
          );
        }
        return (
          <div
            aria-hidden="true"
            data-testid="reading-ruler"
            className="pointer-events-none fixed inset-x-0 z-20 transition-all duration-150 border-y"
            style={{
              top: `${rulerYPercent}%`,
              height: `${h}px`,
              backgroundColor: activeTheme.isDark
                ? `rgba(56, 189, 248, ${op * 0.4})`
                : `rgba(180, 83, 9, ${op * 0.35})`,
              borderColor: `${activeTheme.accentColor}66`,
            }}
          />
        );
      })()}

      {/* Bluelight Filter Overlay */}
      {settings.bluelightFilter > 0 && (
        <div
          aria-hidden="true"
          className="pointer-events-none fixed inset-0 z-30"
          style={{
            backgroundColor: `rgba(255, 168, 48, ${(settings.bluelightFilter / 100) * 0.55})`,
          }}
        />
      )}

      {/* Screen Dimmer Overlay */}
      {settings.screenDimmer > 0 && (
        <div
          aria-hidden="true"
          className="pointer-events-none fixed inset-0 z-30"
          style={{
            backgroundColor: `rgba(0, 0, 0, ${settings.screenDimmer / 100})`,
          }}
        />
      )}

      {/* Auto-Scroll Floating Controls */}
      {settings.autoScrollEnabled && settings.readingMode === 'vertical' && (
        <div
          className="fixed bottom-10 right-4 z-30 flex items-center gap-1.5 rounded-full border bf-ui-surface px-2.5 py-1 text-xs bf-ui-text shadow-xl"
          style={{
            bottom: 'calc(2.5rem + var(--bf-safe-bottom))',
            right: 'calc(1rem + var(--bf-safe-right))',
          }}
        >
          <button
            type="button"
            aria-label={autoScrollPlaying ? 'Pause auto-scroll' : 'Resume auto-scroll'}
            onClick={() => setAutoScrollPlaying((p) => !p)}
            className="h-7 w-7 flex items-center justify-center rounded-full bf-ui-hover"
          >
            {autoScrollPlaying ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
          </button>
          <span className="font-mono text-[11px] tabular-nums pr-1">{settings.autoScrollSpeed}x</span>
        </div>
      )}

      {/* Audiobook Text-to-Speech Playback Panel */}
      {ttsSession.panelVisible && (
        <TtsPlaybackPanel
          bookTitle={book.title}
          chapterTitle={currentChapter?.title || `Chapter ${chapterIndex + 1}`}
          chapterIndex={chapterIndex}
          totalChapters={chapters.length}
          ttsSession={ttsSession}
          showChrome={showChrome}
          onOpenTtsSettings={() => openSettingsTab('tts')}
        />
      )}

      {/* Edge Swipe Brightness / Font Size HUD */}
      {edgeGestureHud && (
        <div className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 z-50 rounded-xl bf-ui-surface border px-4 py-2 text-xs font-semibold bf-ui-text shadow-2xl">
          {edgeGestureHud}
        </div>
      )}

      {/* Floating Bottom Toolbar */}
      {showChrome && (
        <div
          data-testid="reader-bottom-bar"
          className="fixed bottom-0 inset-x-0 z-40 border-t px-3 py-2.5 space-y-2"
          style={{
            backgroundColor: `${activeTheme.surfaceColor}F7`,
            borderColor: activeTheme.borderColor,
            color: activeTheme.textColor,
            paddingBottom: 'calc(0.625rem + var(--bf-safe-bottom))',
            paddingLeft: 'max(0.75rem, var(--bf-safe-left))',
            paddingRight: 'max(0.75rem, var(--bf-safe-right))',
          }}
        >
          <div className="mx-auto max-w-2xl flex items-center gap-3 px-2">
            <button
              type="button"
              aria-label="Previous chapter"
              disabled={!prevChapter}
              onClick={() => jumpToChapter(chapterIndex - 1, 0)}
              className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg disabled:opacity-30 hover:bg-white/10"
            >
              <ChevronLeft className="h-4 w-4" />
            </button>
            <input
              type="range"
              aria-label="Chapter scrubber"
              min={0}
              max={Math.max(0, chapters.length - 1)}
              value={chapterIndex}
              onChange={(e) => jumpToChapter(Number(e.target.value), 0)}
              className="flex-1 h-1.5 cursor-pointer"
            />
            <button
              type="button"
              aria-label="Next chapter"
              disabled={!nextChapter}
              onClick={() => jumpToChapter(chapterIndex + 1, 0)}
              className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg disabled:opacity-30 hover:bg-white/10"
            >
              <ChevronRight className="h-4 w-4" />
            </button>
          </div>

          <div className="mx-auto max-w-2xl grid grid-cols-5 items-center text-[11px] font-medium">
            <button
              type="button"
              onClick={() => setShowTocDrawer(true)}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10"
            >
              <List className="h-4 w-4" />
              <span>Contents</span>
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateSettings({
                  ...settings,
                  readingMode: settings.readingMode === 'vertical' ? 'paged' : 'vertical',
                })
              }
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10"
            >
              <span className="text-xs font-bold">
                {settings.readingMode === 'vertical' ? 'Scroll' : 'Paged'}
              </span>
              <span>Mode</span>
            </button>
            <button
              type="button"
              onClick={() => {
                const targetId = activeTheme.isDark ? 'crisp-paper' : 'starry-night';
                const targetPreset = PRESET_THEMES.find((t) => t.id === targetId);
                onUpdateSettings({
                  ...settings,
                  themeId: targetId,
                  backgroundTextureOpacity: targetPreset?.textureOpacity ?? settings.backgroundTextureOpacity,
                });
              }}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10"
            >
              {activeTheme.isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              <span>{activeTheme.isDark ? 'Day' : 'Night'}</span>
            </button>
            <button
              type="button"
              onClick={() => setShowGlossaryDrawer(true)}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10"
            >
              <Replace className="h-4 w-4" />
              <span>Glossary</span>
            </button>
            <button
              type="button"
              onClick={() => openSettingsTab('visual')}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10"
            >
              <SlidersHorizontal className="h-4 w-4" />
              <span>Options</span>
            </button>
          </div>
        </div>
      )}

      {/* Custom Moon+ Selection Context Menu */}
      {selectionState && (
        <SelectionContextMenu
          selection={selectionState}
          activeStyle={activeStyle}
          activeColor={activeColor}
          preferredLookupApp={settings.preferredLookupApp}
          enabledActions={settings.contextMenuActions}
          existingAnnotation={matchingSelectionAnnotation}
          onChangeStyle={(st) => {
            setActiveStyle(st);
            onUpdateSettings({ ...settings, defaultHighlightStyle: st });
          }}
          onChangeColor={(col) => {
            setActiveColor(col);
            onUpdateSettings({ ...settings, defaultHighlightColor: col });
          }}
          onUpdateExistingHighlight={handleUpdateExistingHighlight}
          onUpdateEnabledActions={(next: ContextMenuActionId[]) =>
            onUpdateSettings({ ...settings, contextMenuActions: next })
          }
          onSelectionAdjusted={inspectSelection}
          onCopy={handleCopyText}
          onHighlight={handleQuickHighlight}
          onDeleteHighlight={(id) => {
            onDeleteAnnotation(id);
            window.getSelection()?.removeAllRanges();
            showToast('Highlight removed');
          }}
          onOpenNote={(quote, style, color) => {
            const occ = selectionState.occurrenceIndex;
            setSelectionState(null);
            setNoteDialogState({
              quote,
              style,
              color,
              existing: matchingSelectionAnnotation,
              occurrenceIndex: occ,
            });
          }}
          onSpeakSelection={(text) => {
            setSelectionState(null);
            ttsSession.requestTtsAction({ kind: 'selection', text });
          }}
          onOpenReplaceTerm={(term) => {
            setSelectionState(null);
            setGlossaryInitialFind(term);
            setShowGlossaryDrawer(true);
          }}
          onShareQuote={(quote) => {
            setSelectionState(null);
            window.getSelection()?.removeAllRanges();
            setQuoteToShare(quote);
          }}
          onDismiss={() => {
            setSelectionState(null);
            window.getSelection()?.removeAllRanges();
          }}
        />
      )}

      {/* Interactive EPUB Footnote Note Popup */}
      {footnotePopup && (
        <FootnotePopupCard
          footnote={footnotePopup}
          theme={activeTheme}
          onOpenInBook={(chIdx, frag) => {
            setFootnotePopup(null);
            jumpToChapter(chIdx, 0, frag);
          }}
          onClose={() => setFootnotePopup(null)}
        />
      )}

      {/* Illustrated Inline Term Note Popover */}
      {popoverState && (() => {
        const liveAnno =
          annotations.find((a) => a.id === popoverState.annotation.id) || popoverState.annotation;
        return (
          <TermPopoverCard
            annotation={liveAnno}
            anchorRect={popoverState.rect}
            onUpdateHighlight={handleUpdateExistingHighlight}
            onEdit={(anno) => {
              setPopoverState(null);
              setNoteDialogState({
                quote: anno.quote,
                existing: anno,
                style: anno.style,
                color: anno.color,
                occurrenceIndex: anno.occurrenceIndex,
              });
            }}
            onDelete={(id) => {
              onDeleteAnnotation(id);
              setPopoverState(null);
              showToast('Highlight removed');
            }}
            onReplaceTerm={(term) => {
              setPopoverState(null);
              setGlossaryInitialFind(term);
              setShowGlossaryDrawer(true);
            }}
            onClose={() => setPopoverState(null)}
          />
        );
      })()}

      {/* Note & Image Attachment Dialog */}
      {noteDialogState && (
        <NoteDialog
          initialQuote={noteDialogState.quote}
          initialAnnotation={noteDialogState.existing}
          defaultStyle={noteDialogState.style}
          defaultColor={noteDialogState.color}
          bookImages={images}
          onSave={(payload) => {
            const now = Date.now();
            onSaveAnnotation({
              id: payload.id || `anno_${now}_${Math.random().toString(36).slice(2, 6)}`,
              bookId: book.id,
              chapterIndex: noteDialogState.existing?.chapterIndex ?? chapterIndex,
              quote: payload.quote,
              occurrenceIndex:
                noteDialogState.existing?.occurrenceIndex ?? noteDialogState.occurrenceIndex,
              noteText: payload.noteText,
              style: payload.style,
              color: payload.color,
              highlightAllTerm: payload.highlightAllTerm,
              attachedImageId: payload.attachedImageId,
              attachedImageDataUrl: payload.attachedImageDataUrl,
              createdAt: noteDialogState.existing?.createdAt ?? now,
              updatedAt: now,
            });
            setNoteDialogState(null);
            window.getSelection()?.removeAllRanges();
            showToast('Note saved');
          }}
          onDelete={(id) => {
            onDeleteAnnotation(id);
            setNoteDialogState(null);
            showToast('Note deleted');
          }}
          onClose={() => setNoteDialogState(null)}
        />
      )}

      <Suspense fallback={null}>
        {/* Split Live-Preview Visual Options & Theme Studio */}
        {showSettingsSheet && (
          <ReaderSettingsSheet
            settings={settings}
            bookEpubFonts={book.epubFontFamilies || []}
            bookHasEmbeddedFonts={bookHasEmbeddedFonts}
            bookLanguage={book.language}
            ttsSession={ttsSession}
            initialTab={settingsInitialTab}
            onUpdate={onUpdateSettings}
            onClose={() => setShowSettingsSheet(false)}
          />
        )}

        {/* 4-Tab Contents, Bookmarks, Notes & Images Drawer */}
        {showTocDrawer && (
          <TocAndNotesDrawer
            bookTitle={book.title}
            chapters={chapters}
            currentChapterIndex={chapterIndex}
            bookmarks={bookmarks}
            annotations={annotations}
            images={images}
            onSelectChapter={(idx) => jumpToChapter(idx, 0)}
            onJumpToBookmark={(bm) => jumpToChapter(bm.chapterIndex, bm.scrollRatio)}
            onDeleteBookmark={onDeleteBookmark}
            onJumpToAnnotation={(anno) => jumpToChapter(anno.chapterIndex, 0, undefined, anno.id)}
            onEditAnnotation={(anno) =>
              setNoteDialogState({
                quote: anno.quote,
                existing: anno,
                style: anno.style,
                color: anno.color,
              })
            }
            onDeleteAnnotation={onDeleteAnnotation}
            onOpenFullGallery={() => setShowGalleryModal(true)}
            onClose={() => setShowTocDrawer(false)}
          />
        )}

        {/* Term / Name Replacement Glossary Drawer */}
        {showGlossaryDrawer && (
          <GlossaryDrawer
            bookId={book.id}
            initialFindText={glossaryInitialFind}
            rules={glossaryRules}
            onSaveRule={onSaveGlossaryRule}
            onDeleteRule={onDeleteGlossaryRule}
            onClose={() => setShowGlossaryDrawer(false)}
          />
        )}

        {/* EPUB Image Gallery Modal */}
        {showGalleryModal && (
          <ImageGalleryModal
            bookTitle={book.title}
            images={images}
            onClose={() => setShowGalleryModal(false)}
          />
        )}

        {/* Share Quote Card Modal */}
        {quoteToShare && (
          <QuoteShareModal
            quote={quoteToShare}
            bookTitle={book.title}
            bookAuthor={book.author}
            chapterTitle={currentChapter?.title}
            onClose={() => setQuoteToShare(null)}
          />
        )}

        {/* Book Info & Reading Statistics Modal */}
        {showBookInfoModal && (
          <BookInfoModal
            book={book}
            progress={{
              bookId: book.id,
              chapterIndex,
              scrollRatio: effectiveRatio,
              pageIndex: progressMetrics.chapterPage,
              totalPagesInChapter: progressMetrics.totalChapterPages,
              overallPercent: progressMetrics.overallPercent,
              updatedAt: Date.now(),
            }}
            stats={stats}
            chapterWordCounts={chapterWordCounts}
            onUpdateBook={onUpdateBook}
            onUpdateStats={onUpdateStats}
            onRequestRemove={onRemoveBook ? () => setConfirmRemoveOpen(true) : undefined}
            onClose={() => setShowBookInfoModal(false)}
          />
        )}
      </Suspense>

      {/* Confirm Removing Currently Open Book */}
      {confirmRemoveOpen && onRemoveBook && (
        <RemoveBookModal
          book={book}
          isCurrentlyOpen
          onConfirm={async () => {
            await ttsSession.stopTts();
            if (document.fullscreenElement) {
              exitFullscreen();
            }
            await onRemoveBook(book.id);
            setConfirmRemoveOpen(false);
          }}
          onClose={() => setConfirmRemoveOpen(false)}
        />
      )}

      {/* Opt-In TTS Confirmation Dialog (when TTS is disabled) */}
      {ttsSession.optInPrompt && (
        <div
          className="fixed inset-0 z-50 bg-black/60 backdrop-blur-[1px] flex items-center justify-center p-4"
          onClick={ttsSession.dismissOptInPrompt}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Enable Text-to-Speech"
            data-testid="tts-opt-in-dialog"
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm rounded-2xl border bf-ui-surface p-4 shadow-2xl space-y-3"
          >
            <div className="flex items-center gap-2">
              <Volume2 className="h-4 w-4 bf-ui-accent shrink-0" />
              <h3 className="text-sm font-semibold bf-ui-text">
                Text-to-Speech is Turned Off
              </h3>
            </div>
            <p className="text-xs bf-ui-muted leading-relaxed">
              BookFlow keeps speech synthesis, playback notifications, and lock-screen media controls off until you choose to enable Read Aloud.
            </p>
            <div className="flex flex-col gap-2 pt-1">
              <button
                type="button"
                data-testid="tts-opt-in-confirm-btn"
                onClick={ttsSession.confirmEnableTts}
                className="bf-ui-primary-btn min-h-[40px] px-3.5 text-xs font-semibold w-full"
              >
                Enable Text-to-Speech
              </button>
              <button
                type="button"
                data-testid="tts-opt-in-settings-btn"
                onClick={() => {
                  ttsSession.dismissOptInPrompt();
                  openSettingsTab('tts');
                }}
                className="min-h-[38px] rounded-xl border bf-ui-option px-3.5 text-xs font-medium bf-ui-text w-full"
              >
                Open TTS Settings
              </button>
              <button
                type="button"
                data-testid="tts-opt-in-cancel-btn"
                onClick={ttsSession.dismissOptInPrompt}
                className="min-h-[36px] rounded-xl px-3.5 text-xs font-medium bf-ui-muted hover:bf-ui-text w-full"
              >
                Not Now
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Subtle Toast */}
      {toastMessage && (
        <div
          className="fixed bottom-12 left-1/2 -translate-x-1/2 z-50 rounded-xl bf-ui-surface border px-4 py-2 text-xs font-medium bf-ui-text shadow-xl"
          style={{ bottom: 'calc(3rem + var(--bf-safe-bottom))' }}
        >
          {toastMessage}
        </div>
      )}
    </div>
  );
};
