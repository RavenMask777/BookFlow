import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  BookmarkCheck,
  ChevronLeft,
  ChevronRight,
  Grid3X3,
  Images,
  Info,
  List,
  Maximize2,
  Minimize2,
  Moon,
  MoreVertical,
  Palette,
  Pause,
  Play,
  Replace,
  Search,
  Share2,
  SlidersHorizontal,
  Square,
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
import { FONT_FAMILIES, resolveActiveTheme } from '../utils/themes';
import {
  applyFocusAndTypesettingToHtml,
  applyGlossaryToHtml,
  calculateChapterAndOverallProgress,
  injectAnnotationsIntoHtml,
} from '../utils/textEngine';
import { formatLocalDateKey, isSafeImageUrl, resolveTapZoneAction } from '../utils/readerFeatures';
import { useFullscreen } from '../hooks/useFullscreen';
import { computeVerticalPull } from '../utils/pullPhysics';
import { PullToLoadIndicator } from './PullToLoadIndicator';
import { SelectionContextMenu, SelectionState } from './SelectionContextMenu';
import { NoteDialog } from './NoteDialog';
import { TermPopoverCard } from './TermPopoverCard';
import { ReaderSettingsSheet, SettingsTabId } from './ReaderSettingsSheet';
import { TocAndNotesDrawer } from './TocAndNotesDrawer';
import { GlossaryDrawer } from './GlossaryDrawer';
import { ImageGalleryModal } from './ImageGalleryModal';
import { QuoteShareModal } from './QuoteShareModal';
import { BookInfoModal } from './BookInfoModal';
import { InteractivePagedReader } from './InteractivePagedReader';
import { MoreOperationsModal } from './MoreOperationsModal';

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
  onBackToLibrary,
}) => {
  const rootRef = useRef<HTMLDivElement>(null);
  const scrollContainerRef = useRef<HTMLDivElement>(null);
  const proseRef = useRef<HTMLDivElement>(null);
  const verticalLastTapRef = useRef<number>(0);

  const [chapterIndex, setChapterIndex] = useState(
    Math.min(Math.max(0, initialProgress?.chapterIndex ?? 0), Math.max(0, chapters.length - 1))
  );
  const [scrollRatio, setScrollRatio] = useState(initialProgress?.scrollRatio ?? 0);
  const [pagedPageIndex, setPagedPageIndex] = useState(0);
  const [pagedTotalPages, setPagedTotalPages] = useState(1);

  const [showChrome, setShowChrome] = useState(false);
  const [showOverflowMenu, setShowOverflowMenu] = useState(false);
  const [showMoreOpsModal, setShowMoreOpsModal] = useState(false);
  const [showSettingsSheet, setShowSettingsSheet] = useState(false);
  const [settingsInitialTab, setSettingsInitialTab] = useState<SettingsTabId>('visual');
  const [showTocDrawer, setShowTocDrawer] = useState(false);
  const [showGlossaryDrawer, setShowGlossaryDrawer] = useState(false);
  const [glossaryInitialFind, setGlossaryInitialFind] = useState('');
  const [showGalleryModal, setShowGalleryModal] = useState(false);
  const [showBookInfoModal, setShowBookInfoModal] = useState(false);
  const [quoteToShare, setQuoteToShare] = useState<string | null>(null);
  const [showSearchBar, setShowSearchBar] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  // Offline Web Speech TTS state
  const [ttsActive, setTtsActive] = useState(false);
  const [ttsPaused, setTtsPaused] = useState(false);
  const [ttsRate, setTtsRate] = useState(1);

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
  const [noteDialogState, setNoteDialogState] = useState<{
    quote: string;
    existing?: AnnotationItem | null;
    style: HighlightStyle;
    color: string;
  } | null>(null);
  const [popoverState, setPopoverState] = useState<{
    annotation: AnnotationItem;
    rect: { top: number; bottom: number; left: number; width: number };
  } | null>(null);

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

  const { isFullscreen, exitFullscreen, toggleFullscreen } = useFullscreen(rootRef);

  const activeTheme = resolveActiveTheme(settings);
  const currentChapter = chapters[chapterIndex] || chapters[0];
  const chapterWordCounts = useMemo(
    () => chapters.map((c) => c.wordCount || 300),
    [chapters]
  );

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
    window.setTimeout(() => setToastMessage((cur) => (cur === msg ? null : cur)), 2000);
  }, []);

  // Clock update for Mini Status Bar
  useEffect(() => {
    setClockText(formatClock(settings.statusBar.use12Hour));
    const id = window.setInterval(() => {
      setClockText(formatClock(settings.statusBar.use12Hour));
    }, 30_000);
    return () => window.clearInterval(id);
  }, [formatClock, settings.statusBar.use12Hour]);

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

  // Exit fullscreen, clear timers & stop TTS cleanly when leaving the reader
  useEffect(() => {
    return () => {
      if (wheelTimeoutRef.current) {
        window.clearTimeout(wheelTimeoutRef.current);
      }
      if (document.fullscreenElement) {
        exitFullscreen();
      }
      if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
        window.speechSynthesis.cancel();
      }
    };
  }, [exitFullscreen]);

  const stopTts = useCallback(() => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
    setTtsActive(false);
    setTtsPaused(false);
  }, []);

  const startOrToggleTts = useCallback(
    (rateOverride?: number) => {
      if (typeof window === 'undefined' || !('speechSynthesis' in window)) {
        showToast('Speech synthesis unavailable in this browser');
        return;
      }
      if (ttsActive && rateOverride === undefined) {
        stopTts();
        return;
      }
      const text = currentChapter?.plainText?.trim();
      if (!text) return;
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text.slice(0, 12000));
      utter.rate = rateOverride ?? ttsRate;
      utter.onend = () => {
        setTtsActive(false);
        setTtsPaused(false);
      };
      utter.onerror = () => {
        setTtsActive(false);
        setTtsPaused(false);
      };
      window.speechSynthesis.speak(utter);
      setTtsActive(true);
      setTtsPaused(false);
    },
    [currentChapter, ttsActive, ttsRate, stopTts, showToast]
  );

  const openSettingsTab = useCallback((tab: SettingsTabId) => {
    setSettingsInitialTab(tab);
    setShowSettingsSheet(true);
    setShowOverflowMenu(false);
  }, []);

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

  // Apply non-destructive glossary replacement + annotations + Bionic/Focus/Trimming
  const renderChapterHtml = useCallback(
    (targetIdx: number): string | null => {
      const ch = chapters[targetIdx];
      if (!ch) return null;
      const afterGlossary = applyGlossaryToHtml(ch.htmlContent, glossaryRules);
      const afterAnnotations = injectAnnotationsIntoHtml(afterGlossary, annotations, targetIdx);
      return applyFocusAndTypesettingToHtml(afterAnnotations, {
        bionicReading: settings.bionicReading,
        highlightFirstWord: settings.highlightFirstWord,
        trimBlankLines: settings.trimBlankLines,
      });
    },
    [
      chapters,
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
  const prevChapterHtml = useMemo(
    () => (chapterIndex > 0 ? renderChapterHtml(chapterIndex - 1) : null),
    [renderChapterHtml, chapterIndex]
  );
  const nextChapterHtml = useMemo(
    () => (chapterIndex + 1 < chapters.length ? renderChapterHtml(chapterIndex + 1) : null),
    [renderChapterHtml, chapterIndex, chapters.length]
  );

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

  // Persist reading progress
  useEffect(() => {
    const timer = window.setTimeout(() => {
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
    return () => window.clearTimeout(timer);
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

  const jumpToChapter = useCallback(
    (targetIdx: number, targetScrollRatio = 0) => {
      const clamped = Math.min(Math.max(0, targetIdx), chapters.length - 1);
      setSelectionState(null);
      setPopoverState(null);
      setChapterIndex(clamped);
      setScrollRatio(targetScrollRatio);
      setPagedPageIndex(0);
      requestAnimationFrame(() => {
        if (scrollContainerRef.current) {
          const el = scrollContainerRef.current;
          const maxScroll = Math.max(0, el.scrollHeight - el.clientHeight);
          el.scrollTop = targetScrollRatio * maxScroll;
        }
      });
    },
    [chapters.length]
  );

  const triggerChapterLoad = useCallback(
    (dir: 'prev' | 'next') => {
      const targetIdx = dir === 'next' ? chapterIndex + 1 : chapterIndex - 1;
      if (targetIdx < 0 || targetIdx >= chapters.length) {
        setPullDirection(null);
        setPullDistance(0);
        return;
      }
      setIsLoadingChapter(true);
      window.setTimeout(() => {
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

    if (edgeSwipeRef.current) {
      const dy = edgeSwipeRef.current.startY - touch.clientY;
      if (edgeSwipeRef.current.side === 'left') {
        const nextDim = Math.max(0, Math.min(70, Math.round(edgeSwipeRef.current.startValue - dy * 0.25)));
        onUpdateSettings({ ...settings, screenDimmer: nextDim });
        setEdgeGestureHud(`Brightness: ${100 - nextDim}%`);
      } else {
        const nextSize = Math.max(11, Math.min(34, Number((edgeSwipeRef.current.startValue + dy * 0.04).toFixed(1))));
        onUpdateSettings({ ...settings, fontSize: nextSize });
        setEdgeGestureHud(`Font Size: ${nextSize.toFixed(1)}`);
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
      window.setTimeout(() => setEdgeGestureHud(null), 900);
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
    });
  }, []);

  useEffect(() => {
    const onSelChange = () => {
      const sel = window.getSelection();
      if (!sel || sel.isCollapsed) {
        setSelectionState(null);
      }
    };
    document.addEventListener('selectionchange', onSelChange);
    return () => document.removeEventListener('selectionchange', onSelChange);
  }, []);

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

  const handleProseClick = (e: React.MouseEvent) => {
    const target = e.target as HTMLElement;
    if (target.closest('button, a, input, textarea, select')) {
      return;
    }

    if (settings.readingRuler) {
      setRulerYPercent(Math.max(15, Math.min(82, Math.round((e.clientY / window.innerHeight) * 100))));
    }

    const now = performance.now();
    const isDoubleTap = now - verticalLastTapRef.current < 300 || e.detail >= 2;
    if (isDoubleTap && !showChrome) {
      verticalLastTapRef.current = 0;
      window.getSelection()?.removeAllRanges();
      setSelectionState(null);
      setShowChrome(true);
      return;
    }

    const sel = window.getSelection();
    if (sel && !sel.isCollapsed && sel.toString().trim().length > 0) {
      inspectSelection();
      return;
    }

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

    if (showChrome) {
      setShowChrome(false);
      setShowOverflowMenu(false);
      verticalLastTapRef.current = 0;
      return;
    }

    // Check custom 9-grid tap zones in vertical mode when configured
    const zoneAction = resolveTapZoneAction(
      e.clientX / Math.max(1, window.innerWidth),
      e.clientY / Math.max(1, window.innerHeight),
      settings.tapZones || []
    );
    if (zoneAction !== 'default') {
      if (zoneAction === 'toggleChrome') setShowChrome(true);
      else if (zoneAction === 'nextChapter' && chapterIndex + 1 < chapters.length) jumpToChapter(chapterIndex + 1, 0);
      else if (zoneAction === 'prevChapter' && chapterIndex > 0) jumpToChapter(chapterIndex - 1, 0);
      else if (zoneAction === 'bookmarks') handleToggleBookmark();
      else if (zoneAction === 'toc') setShowTocDrawer(true);
      else if (zoneAction === 'options') openSettingsTab('visual');
      else if (zoneAction === 'tts') startOrToggleTts();
      return;
    }

    verticalLastTapRef.current = now;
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
    try {
      await navigator.clipboard.writeText(text);
      showToast('Copied to clipboard');
    } catch {
      showToast('Selection copied');
    }
    window.getSelection()?.removeAllRanges();
  };

  const triggerStatusAction = (action: StatusBarTapAction) => {
    if (action === 'bookInfo') setShowBookInfoModal(true);
    else if (action === 'bookmarks') handleToggleBookmark();
    else if (action === 'toc') setShowTocDrawer(true);
  };

  const executeTapZoneAction = useCallback(
    (action: TapZoneAction) => {
      if (action === 'toggleChrome') setShowChrome((p) => !p);
      else if (action === 'nextChapter' && chapterIndex + 1 < chapters.length) jumpToChapter(chapterIndex + 1, 0);
      else if (action === 'prevChapter' && chapterIndex > 0) jumpToChapter(chapterIndex - 1, 0);
      else if (action === 'bookmarks') handleToggleBookmark();
      else if (action === 'toc') setShowTocDrawer(true);
      else if (action === 'options') openSettingsTab('visual');
      else if (action === 'tts') startOrToggleTts();
    },
    [chapterIndex, chapters.length, jumpToChapter, handleToggleBookmark, openSettingsTab, startOrToggleTts]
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
    const norm = selectionState.text.trim().toLowerCase();
    return (
      annotations.find(
        (a) =>
          a.quote.trim().toLowerCase() === norm &&
          (a.chapterIndex === chapterIndex || a.highlightAllTerm)
      ) || null
    );
  }, [selectionState, annotations, chapterIndex]);

  const searchMatches = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (q.length < 2) return [];
    const results: Array<{ chapterIndex: number; title: string; snippet: string }> = [];
    for (const ch of chapters) {
      const idx = ch.plainText.toLowerCase().indexOf(q);
      if (idx !== -1) {
        const start = Math.max(0, idx - 32);
        const end = Math.min(ch.plainText.length, idx + q.length + 64);
        results.push({
          chapterIndex: ch.index,
          title: ch.title,
          snippet: ch.plainText.slice(start, end),
        });
      }
    }
    return results;
  }, [chapters, searchQuery]);

  const customFontMatch = settings.customFonts.find((cf) => cf.id === settings.fontFamily);
  const activeFontStack = customFontMatch
    ? `"BF_${customFontMatch.id}", serif`
    : FONT_FAMILIES.find((f) => f.id === settings.fontFamily)?.stack ||
      "'Plus Jakarta Sans', system-ui, sans-serif";

  const textureClass =
    activeTheme.texture === 'starry'
      ? 'bf-texture-starry'
      : activeTheme.texture === 'paper'
        ? 'bf-texture-paper'
        : '';

  const nextChapter = chapters[chapterIndex + 1];
  const prevChapter = chapters[chapterIndex - 1];

  const miniStatusBarNode = settings.statusBar.visible && (
    <footer
      data-testid="mini-status-bar"
      className="h-7 flex items-center justify-between tabular-nums select-none z-20 shrink-0"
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
        className="flex items-center gap-2 hover:opacity-100 opacity-90"
      >
        {settings.statusBar.showBatteryTime && (
          <>
            <span className="inline-flex items-center rounded border border-current/40 px-1 py-0 text-[9px] leading-tight">
              100
            </span>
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
        className="hover:opacity-100 opacity-90"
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
      }}
    >
      {customFontCss && <style>{customFontCss}</style>}

      {/* Independent Background Texture / Custom Image Layer with Configurable Opacity & Blur */}
      {(textureClass || isSafeImageUrl(activeTheme.customBgImage)) && settings.backgroundTextureOpacity > 0 && (
        <div
          aria-hidden="true"
          className={`pointer-events-none fixed inset-0 z-0 ${
            isSafeImageUrl(activeTheme.customBgImage) ? 'bg-cover bg-center' : textureClass
          }`}
          style={{
            opacity: settings.backgroundTextureOpacity,
            filter:
              settings.backgroundTextureBlur > 0
                ? `blur(${settings.backgroundTextureBlur}px)`
                : undefined,
            backgroundImage: isSafeImageUrl(activeTheme.customBgImage)
              ? `url(${activeTheme.customBgImage})`
              : undefined,
          }}
        />
      )}

      {/* Optional Top Mini Status Bar */}
      {settings.statusBar.position === 'top' && miniStatusBarNode}

      {/* Floating Top Bar */}
      {showChrome && (
        <header
          className="fixed top-0 inset-x-0 z-40 h-14 px-2 sm:px-4 flex items-center justify-between gap-2 backdrop-blur-md border-b transition-opacity duration-150"
          style={{
            backgroundColor: `${activeTheme.surfaceColor}E6`,
            borderColor: activeTheme.borderColor,
            color: activeTheme.textColor,
          }}
        >
          <div className="flex items-center gap-1 min-w-0">
            <button
              type="button"
              aria-label="Back to library"
              onClick={onBackToLibrary}
              className="min-h-[44px] min-w-[44px] flex items-center justify-center rounded-xl hover:bg-black/10 dark:hover:bg-white/10 transition"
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
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10 transition"
            >
              <Search className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label="EPUB image gallery"
              onClick={() => setShowGalleryModal(true)}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10 transition"
            >
              <Images className="h-4 w-4" />
            </button>
            <button
              type="button"
              aria-label={currentBookmark ? 'Remove bookmark' : 'Add bookmark'}
              onClick={handleToggleBookmark}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10 transition"
            >
              {currentBookmark ? (
                <BookmarkCheck className="h-4 w-4" style={{ color: activeTheme.accentColor }} />
              ) : (
                <Bookmark className="h-4 w-4" />
              )}
            </button>
            <button
              type="button"
              aria-label={isFullscreen ? 'Exit fullscreen' : 'Enter fullscreen'}
              onClick={toggleFullscreen}
              className="min-h-[42px] min-w-[40px] flex items-center justify-center rounded-xl hover:bg-white/10 transition"
            >
              {isFullscreen ? <Minimize2 className="h-4 w-4" /> : <Maximize2 className="h-4 w-4" />}
            </button>
            <div className="relative">
              <button
                type="button"
                aria-label="Reader overflow menu"
                aria-expanded={showOverflowMenu}
                data-testid="reader-overflow-btn"
                onClick={() => setShowOverflowMenu((v) => !v)}
                className="min-h-[42px] min-w-[38px] flex items-center justify-center rounded-xl hover:bg-white/10 transition"
              >
                <MoreVertical className="h-4 w-4" />
              </button>

              {showOverflowMenu && (
                <div
                  role="menu"
                  data-testid="reader-overflow-menu"
                  className="absolute right-0 top-12 z-50 w-56 rounded-2xl border border-slate-700/80 bg-[#1B1F2A] text-slate-100 p-1.5 shadow-2xl text-xs"
                  onClick={() => setShowOverflowMenu(false)}
                >
                  <button
                    type="button"
                    onClick={() => openSettingsTab('visual')}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <SlidersHorizontal className="h-3.5 w-3.5 text-sky-400" />
                    Visual Options
                  </button>
                  <button
                    type="button"
                    onClick={() => openSettingsTab('control')}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <Grid3X3 className="h-3.5 w-3.5 text-sky-400" />
                    Control Options (9-Grid)
                  </button>
                  <button
                    type="button"
                    onClick={() => openSettingsTab('theme')}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <Palette className="h-3.5 w-3.5 text-amber-400" />
                    Themes Studio
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setGlossaryInitialFind('');
                      setShowGlossaryDrawer(true);
                    }}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <Replace className="h-3.5 w-3.5 text-rose-400" />
                    Names replacement
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowMoreOpsModal(true)}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left font-medium text-sky-300"
                  >
                    <Volume2 className="h-3.5 w-3.5" />
                    More Operations...
                  </button>
                  <div className="my-1 border-t border-slate-800" />
                  <button
                    type="button"
                    onClick={() =>
                      setQuoteToShare(currentChapter?.plainText.slice(0, 180) || book.title)
                    }
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <Share2 className="h-3.5 w-3.5 text-slate-400" />
                    Share Quote Card...
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowBookInfoModal(true)}
                    className="w-full min-h-[40px] flex items-center gap-2.5 rounded-xl px-3 hover:bg-slate-800 text-left"
                  >
                    <Info className="h-3.5 w-3.5 text-slate-400" />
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
          className="fixed top-14 inset-x-0 z-40 border-b p-3 shadow-xl backdrop-blur-lg"
          style={{
            backgroundColor: activeTheme.surfaceColor,
            borderColor: activeTheme.borderColor,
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
                className="flex-1 min-h-[42px] rounded-xl border border-slate-700/70 bg-black/25 px-3 text-sm focus:outline-none focus:border-sky-400"
              />
              <button
                type="button"
                aria-label="Close search"
                onClick={() => setShowSearchBar(false)}
                className="min-h-[42px] min-w-[42px] flex items-center justify-center rounded-xl hover:bg-white/10"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            {searchQuery.trim().length >= 2 && (
              <div className="max-h-52 overflow-y-auto divide-y divide-slate-800/50">
                {searchMatches.length === 0 ? (
                  <p className="py-3 text-xs opacity-70">No matches found.</p>
                ) : (
                  searchMatches.map((m, idx) => (
                    <button
                      key={`${m.chapterIndex}_${idx}`}
                      type="button"
                      onClick={() => {
                        jumpToChapter(m.chapterIndex, 0);
                        setShowSearchBar(false);
                      }}
                      className="w-full py-2.5 text-left hover:bg-white/5 px-2 rounded"
                    >
                      <div className="text-xs font-semibold" style={{ color: activeTheme.accentColor }}>
                        {m.title}
                      </div>
                      <div className="text-xs opacity-75 line-clamp-1">…{m.snippet}…</div>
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
              const el = e.currentTarget;
              const max = Math.max(1, el.scrollHeight - el.clientHeight);
              setScrollRatio(Math.min(1, Math.max(0, el.scrollTop / max)));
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
              onMouseDown={(e) => {
                if (e.detail >= 2) {
                  e.preventDefault();
                  window.getSelection()?.removeAllRanges();
                }
              }}
              onPointerUp={(e) => {
                if (e.detail < 2) window.setTimeout(inspectSelection, 20);
              }}
              onTouchEnd={() => window.setTimeout(inspectSelection, 60)}
              className={`bookflow-reader-prose bf-chapter-enter mx-auto max-w-2xl ${
                isPullDragging ? '' : 'transition-transform duration-200 ease-out'
              }`}
              style={{
                paddingLeft: `${settings.marginLeft}px`,
                paddingRight: `${settings.marginRight}px`,
                paddingTop: `${settings.marginTop + 10}px`,
                paddingBottom: `${settings.marginBottom + 36}px`,
                fontFamily: activeFontStack,
                fontSize: `${(settings.fontSize * settings.fontScale).toFixed(1)}px`,
                fontWeight: settings.fontWeightBold ? 700 : 400,
                fontStyle: settings.fontItalic ? 'italic' : 'normal',
                textDecoration: settings.fontUnderline ? 'underline' : 'none',
                textShadow: settings.textShadow ? '0 1px 2px rgba(0,0,0,0.45)' : 'none',
                hyphens: settings.hyphenation ? 'auto' : 'none',
                lineHeight: settings.lineHeight,
                letterSpacing: activeTheme.isDark
                  ? `${Math.max(0.01, settings.letterSpacing)}em`
                  : `${settings.letterSpacing}em`,
                textAlign: settings.textAlign,
                ['--bf-para-spacing' as string]: `${settings.paragraphSpacing}em`,
                ['--bf-para-indent' as string]: settings.indentFirstLine ? '1.6em' : '0em',
                transform:
                  pullDirection === 'next' && nextChapter
                    ? `translate3d(0, -${Math.round(pullDistance * 0.42)}px, 0)`
                    : pullDirection === 'prev' && prevChapter
                      ? `translate3d(0, ${Math.round(pullDistance * 0.42)}px, 0)`
                      : 'translate3d(0, 0, 0)',
              }}
              dangerouslySetInnerHTML={{ __html: renderedChapterHtml }}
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
          currentChapterHtml={renderedChapterHtml}
          prevChapterHtml={prevChapterHtml}
          nextChapterHtml={nextChapterHtml}
          chapterIndex={chapterIndex}
          totalChapters={chapters.length}
          pagedPageIndex={pagedPageIndex}
          pagedTotalPages={pagedTotalPages}
          settings={settings}
          activeTheme={activeTheme}
          activeFontStack={activeFontStack}
          textureClass={textureClass}
          showChrome={showChrome}
          isModalOpen={Boolean(
            noteDialogState ||
              showSettingsSheet ||
              showTocDrawer ||
              showGlossaryDrawer ||
              showGalleryModal ||
              showBookInfoModal ||
              showMoreOpsModal ||
              quoteToShare ||
              showSearchBar
          )}
          onPagedTotalPagesChange={setPagedTotalPages}
          onCommitPageChange={(nextPageIndex, chapterDelta) => {
            setSelectionState(null);
            setPopoverState(null);
            if (chapterDelta === 0) {
              setPagedPageIndex(nextPageIndex);
            } else {
              const targetChapter = Math.min(
                Math.max(0, chapterIndex + chapterDelta),
                chapters.length - 1
              );
              setChapterIndex(targetChapter);
              setPagedPageIndex(nextPageIndex);
              setScrollRatio(0);
            }
          }}
          onToggleChrome={() => {
            setShowOverflowMenu(false);
            setShowChrome((prev) => !prev);
          }}
          onDismissChrome={() => {
            setShowOverflowMenu(false);
            setShowChrome(false);
          }}
          onTapAnnotation={handleTapAnnotationById}
          onInspectSelection={() => window.setTimeout(inspectSelection, 20)}
          onEdgeSwipeUpdate={(hud) => setEdgeGestureHud(hud)}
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
        <div className="fixed bottom-10 right-4 z-30 flex items-center gap-1.5 rounded-full border border-slate-700 bg-[#151821]/90 px-2.5 py-1 text-xs text-white shadow-xl backdrop-blur-md">
          <button
            type="button"
            aria-label={autoScrollPlaying ? 'Pause auto-scroll' : 'Resume auto-scroll'}
            onClick={() => setAutoScrollPlaying((p) => !p)}
            className="h-7 w-7 flex items-center justify-center rounded-full hover:bg-slate-800"
          >
            {autoScrollPlaying ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
          </button>
          <span className="font-mono text-[11px] tabular-nums pr-1">{settings.autoScrollSpeed}x</span>
        </div>
      )}

      {/* Offline Web Speech Read Aloud (TTS) Bar */}
      {ttsActive && (
        <div
          data-testid="tts-bar"
          className="fixed bottom-10 left-4 z-30 flex items-center gap-1.5 rounded-full border border-slate-700 bg-[#151821]/95 px-3 py-1.5 text-xs text-white shadow-xl backdrop-blur-md"
        >
          <Volume2 className="h-3.5 w-3.5 text-sky-400" />
          <button
            type="button"
            aria-label={ttsPaused ? 'Resume speech' : 'Pause speech'}
            onClick={() => {
              if (!('speechSynthesis' in window)) return;
              if (ttsPaused) {
                window.speechSynthesis.resume();
                setTtsPaused(false);
              } else {
                window.speechSynthesis.pause();
                setTtsPaused(true);
              }
            }}
            className="h-7 w-7 flex items-center justify-center rounded-full hover:bg-slate-800"
          >
            {ttsPaused ? <Play className="h-3.5 w-3.5" /> : <Pause className="h-3.5 w-3.5" />}
          </button>
          <button
            type="button"
            aria-label="Cycle speech rate"
            onClick={() => {
              const nextRate = ttsRate === 1 ? 1.25 : ttsRate === 1.25 ? 1.5 : 1;
              setTtsRate(nextRate);
              startOrToggleTts(nextRate);
            }}
            className="px-1.5 py-0.5 rounded bg-slate-800 text-[11px] font-mono tabular-nums"
          >
            {ttsRate}x
          </button>
          <button
            type="button"
            aria-label="Stop speech"
            onClick={stopTts}
            className="h-7 w-7 flex items-center justify-center rounded-full hover:bg-rose-500/20 text-rose-300"
          >
            <Square className="h-3 w-3 fill-current" />
          </button>
        </div>
      )}

      {/* Edge Swipe Brightness / Font Size HUD */}
      {edgeGestureHud && (
        <div className="fixed top-1/2 left-1/2 -translate-x-1/2 -translate-y-1/2 z-50 rounded-xl bg-black/85 border border-slate-700 px-4 py-2 text-xs font-semibold text-white shadow-2xl">
          {edgeGestureHud}
        </div>
      )}

      {/* Floating Bottom Toolbar */}
      {showChrome && (
        <div
          className="fixed bottom-0 inset-x-0 z-40 border-t backdrop-blur-md px-3 py-2.5 space-y-2"
          style={{
            backgroundColor: `${activeTheme.surfaceColor}F0`,
            borderColor: activeTheme.borderColor,
            color: activeTheme.textColor,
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
              className="flex-1 h-1.5 accent-sky-400 cursor-pointer"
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
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10 transition"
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
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10 transition"
            >
              <span className="text-xs font-bold">
                {settings.readingMode === 'vertical' ? 'Scroll' : 'Paged'}
              </span>
              <span>Mode</span>
            </button>
            <button
              type="button"
              onClick={() =>
                onUpdateSettings({
                  ...settings,
                  themeId: activeTheme.isDark ? 'crisp-paper' : 'starry-night',
                })
              }
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10 transition"
            >
              {activeTheme.isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              <span>{activeTheme.isDark ? 'Day' : 'Night'}</span>
            </button>
            <button
              type="button"
              onClick={() => setShowGlossaryDrawer(true)}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10 transition"
            >
              <Replace className="h-4 w-4" />
              <span>Glossary</span>
            </button>
            <button
              type="button"
              onClick={() => openSettingsTab('visual')}
              className="min-h-[44px] flex flex-col items-center justify-center gap-0.5 rounded-xl hover:bg-white/10 transition"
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
          existingAnnotationId={matchingSelectionAnnotation?.id}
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
            setSelectionState(null);
            setNoteDialogState({
              quote,
              style,
              color,
              existing: matchingSelectionAnnotation,
            });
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

      {/* Illustrated Inline Term Note Popover */}
      {popoverState && (
        <TermPopoverCard
          annotation={popoverState.annotation}
          anchorRect={popoverState.rect}
          onEdit={(anno) => {
            setPopoverState(null);
            setNoteDialogState({
              quote: anno.quote,
              existing: anno,
              style: anno.style,
              color: anno.color,
            });
          }}
          onReplaceTerm={(term) => {
            setPopoverState(null);
            setGlossaryInitialFind(term);
            setShowGlossaryDrawer(true);
          }}
          onClose={() => setPopoverState(null)}
        />
      )}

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

      {/* Split Live-Preview Visual Options & Theme Studio */}
      {showSettingsSheet && (
        <ReaderSettingsSheet
          settings={settings}
          initialTab={settingsInitialTab}
          onUpdate={onUpdateSettings}
          onClose={() => setShowSettingsSheet(false)}
        />
      )}

      {/* Moon+ More Operations Popup */}
      {showMoreOpsModal && (
        <MoreOperationsModal
          autoScrollEnabled={settings.autoScrollEnabled}
          readingRuler={settings.readingRuler}
          ttsActive={ttsActive}
          onTrigger={(action) => {
            if (action === 'tts') startOrToggleTts();
            else if (action === 'search') setShowSearchBar(true);
            else if (action === 'chapters') setShowTocDrawer(true);
            else if (action === 'autoscroll')
              onUpdateSettings({ ...settings, autoScrollEnabled: !settings.autoScrollEnabled });
            else if (action === 'bookmark') handleToggleBookmark();
            else if (action === 'visual') openSettingsTab('visual');
            else if (action === 'control') openSettingsTab('control');
            else if (action === 'ruler')
              onUpdateSettings({ ...settings, readingRuler: !settings.readingRuler });
            else if (action === 'glossary') {
              setGlossaryInitialFind('');
              setShowGlossaryDrawer(true);
            } else if (action === 'gallery') setShowGalleryModal(true);
            else if (action === 'share')
              setQuoteToShare(currentChapter?.plainText.slice(0, 180) || book.title);
            else if (action === 'bookInfo') setShowBookInfoModal(true);
          }}
          onClose={() => setShowMoreOpsModal(false)}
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
          onJumpToAnnotation={(anno) => jumpToChapter(anno.chapterIndex, 0)}
          onEditAnnotation={(anno) =>
            setNoteDialogState({
              quote: anno.quote,
              existing: anno,
              style: anno.style,
              color: anno.color,
            })
          }
          onDeleteAnnotation={onDeleteAnnotation}
          onOpenSearch={() => setShowSearchBar(true)}
          onOpenSettings={() => setShowSettingsSheet(true)}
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
          onClose={() => setShowBookInfoModal(false)}
        />
      )}

      {/* Subtle Toast */}
      {toastMessage && (
        <div className="fixed bottom-12 left-1/2 -translate-x-1/2 z-50 rounded-xl bg-slate-900/95 border border-slate-700 px-4 py-2 text-xs font-medium text-white shadow-xl">
          {toastMessage}
        </div>
      )}
    </div>
  );
};
