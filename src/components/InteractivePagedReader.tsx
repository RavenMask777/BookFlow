import React, { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { ReaderSettings, ReaderTheme, TapZoneAction } from '../types/bookflow';
import { computePageCurlGeometry, shouldCommitPageTurn } from '../utils/pageCurlMath';
import { computePagedLayoutGeometry, computePagedTotalPages } from '../utils/pagedLayout';
import {
  decideChromeTapAction,
  isSafeImageUrl,
  isTiledTexturePreset,
  resolveTapZoneAction,
} from '../utils/readerFeatures';

interface InteractivePagedReaderProps {
  currentChapterHtml: string;
  prevChapterHtml: string | null;
  nextChapterHtml: string | null;
  bookLanguage?: string;
  chapterIndex: number;
  totalChapters: number;
  pagedPageIndex: number;
  pagedTotalPages: number;
  settings: ReaderSettings;
  activeTheme: ReaderTheme;
  activeFontStack: string | null;
  effectiveWeightOverride?: number;
  hasCustomWeightOverride?: boolean;
  isNativeWeight?: boolean;
  activeFontLabel?: string;
  fontSourceTag?: string;
  fontReadyTick?: number;
  textureClass: string;
  showChrome: boolean;
  isModalOpen?: boolean;
  onPagedTotalPagesChange: (totalPages: number) => void;
  onCommitPageChange: (nextPageIndex: number, chapterDelta: -1 | 0 | 1) => void;
  onToggleChrome: () => void;
  onDismissChrome: () => void;
  onTapAnnotation: (annoId: string, rect: { top: number; bottom: number; left: number; width: number }) => void;
  onTapLink: (anchor: HTMLAnchorElement) => void;
  onUpdateRulerY?: (yPercent: number) => void;
  onInspectSelection: () => void;
  onEdgeSwipeUpdate: (hud: string | null) => void;
  onUpdateSettings: (next: ReaderSettings) => void;
  onExecuteTapAction?: (action: TapZoneAction) => void;
}

interface ActiveTurnState {
  direction: 'next' | 'prev';
  progress: number; // 0..1
  fingerYRatio: number; // 0..1
  targetKind: 'same-chapter' | 'next-chapter' | 'prev-chapter';
  targetPageIndex: number;
  isAnimating: boolean;
}

export const InteractivePagedReader: React.FC<InteractivePagedReaderProps> = React.memo(({
  currentChapterHtml,
  prevChapterHtml,
  nextChapterHtml,
  bookLanguage = 'en',
  chapterIndex,
  totalChapters,
  pagedPageIndex,
  pagedTotalPages,
  settings,
  activeTheme,
  activeFontStack,
  effectiveWeightOverride,
  hasCustomWeightOverride,
  isNativeWeight = false,
  activeFontLabel,
  fontSourceTag,
  fontReadyTick = 0,
  textureClass,
  showChrome,
  isModalOpen = false,
  onPagedTotalPagesChange,
  onCommitPageChange,
  onToggleChrome,
  onDismissChrome,
  onTapAnnotation,
  onTapLink,
  onUpdateRulerY,
  onInspectSelection,
  onEdgeSwipeUpdate,
  onUpdateSettings,
  onExecuteTapAction,
}) => {
  const containerRef = useRef<HTMLDivElement>(null);
  const measureProseRef = useRef<HTMLDivElement>(null);
  const prevChapterMeasureRef = useRef<HTMLDivElement>(null);
  const latestSettingsRef = useRef(settings);
  latestSettingsRef.current = settings;

  const [containerSize, setContainerSize] = useState({ width: 390, height: 760 });
  const [prevChapterTotalPages, setPrevChapterTotalPages] = useState(1);
  const [activeTurn, setActiveTurn] = useState<ActiveTurnState | null>(null);

  // Refs for smooth 60fps rAF completion / spring-back & gesture tracking
  const rafRef = useRef<number | null>(null);
  const edgeSwipeRafRef = useRef<number | null>(null);
  const edgeHudTimerRef = useRef<number | null>(null);
  const tapTimerRef = useRef<number | null>(null);
  const lastTapTimeRef = useRef<number>(0);
  const chromeDismissedAtRef = useRef<number>(0);
  const activeTurnRef = useRef<ActiveTurnState | null>(null);
  activeTurnRef.current = activeTurn;
  const pendingCommitRef = useRef<{
    commit: boolean;
    targetPageIndex: number;
    targetKind: ActiveTurnState['targetKind'];
  } | null>(null);
  const livePageRef = useRef({ chapterIndex, pagedPageIndex });
  livePageRef.current = { chapterIndex, pagedPageIndex };
  const triggerAnimatedTurnRef = useRef<(dir: 'next' | 'prev', fingerYRatio?: number) => void>(() => {});

  const gestureRef = useRef<{
    active: boolean;
    pointerId: number | null;
    startX: number;
    startY: number;
    startTime: number;
    lastX: number;
    lastTime: number;
    velocityX: number;
    mode: 'pending' | 'curl' | 'edge-left' | 'edge-right' | 'select';
    edgeStartValue: number;
    isDoubleTap: boolean;
  }>({
    active: false,
    pointerId: null,
    startX: 0,
    startY: 0,
    startTime: 0,
    lastX: 0,
    lastTime: 0,
    velocityX: 0,
    mode: 'pending',
    edgeStartValue: 0,
    isDoubleTap: false,
  });

  // Measure viewport container dynamically
  useLayoutEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const updateSize = () => {
      const rect = el.getBoundingClientRect();
      const nextW = el.clientWidth || Math.floor(rect.width);
      const nextH = el.clientHeight || Math.floor(rect.height);
      if (nextW > 0 && nextH > 0) {
        setContainerSize((cur) =>
          cur.width === nextW && cur.height === nextH ? cur : { width: nextW, height: nextH }
        );
      }
    };
    updateSize();
    const ro = new ResizeObserver(updateSize);
    ro.observe(el);
    window.addEventListener('resize', updateSize);
    return () => {
      ro.disconnect();
      window.removeEventListener('resize', updateSize);
    };
  }, []);

  const layoutGeo = useMemo(
    () =>
      computePagedLayoutGeometry({
        containerWidth: containerSize.width,
        containerHeight: containerSize.height,
        marginLeft: settings.marginLeft,
        marginRight: settings.marginRight,
        marginTop: settings.marginTop,
        marginBottom: settings.marginBottom,
        twoColumnOnWide: settings.twoColumnOnWide,
      }),
    [
      containerSize.width,
      containerSize.height,
      settings.marginLeft,
      settings.marginRight,
      settings.marginTop,
      settings.marginBottom,
      settings.twoColumnOnWide,
    ]
  );

  // Measure total pages in current chapter (including after image/font/style updates)
  useEffect(() => {
    const el = measureProseRef.current;
    if (!el || layoutGeo.width <= 0) return;
    let cancelled = false;
    const calc = () => {
      if (cancelled || !measureProseRef.current) return;
      const pages = computePagedTotalPages(measureProseRef.current.scrollWidth, layoutGeo.width);
      onPagedTotalPagesChange(pages);
    };
    calc();
    const t = window.setTimeout(calc, 80);
    const onImgLoad = () => calc();
    el.addEventListener('load', onImgLoad, true);
    document.fonts?.ready.then(() => {
      if (!cancelled) calc();
    });
    return () => {
      cancelled = true;
      window.clearTimeout(t);
      el.removeEventListener('load', onImgLoad, true);
    };
  }, [
    currentChapterHtml,
    layoutGeo.width,
    layoutGeo.height,
    layoutGeo.columnWidth,
    layoutGeo.columnGap,
    layoutGeo.marginTop,
    layoutGeo.marginBottom,
    settings.fontSize,
    settings.fontScale,
    settings.fontWeight,
    settings.fontWeightBold,
    settings.fontItalic,
    settings.fontUnderline,
    settings.textShadow,
    settings.hyphenation,
    settings.textAlign,
    settings.indentFirstLine,
    settings.trimBlankLines,
    settings.bionicReading,
    settings.highlightFirstWord,
    settings.lineHeight,
    settings.paragraphSpacing,
    settings.letterSpacing,
    settings.fontFamily,
    settings.usePublisherStyles,
    activeFontStack,
    effectiveWeightOverride,
    hasCustomWeightOverride,
    isNativeWeight,
    fontReadyTick,
    onPagedTotalPagesChange,
  ]);

  // Measure prev chapter page count so peeling backward lands on its true last page
  useEffect(() => {
    const el = prevChapterMeasureRef.current;
    if (!el || !prevChapterHtml || layoutGeo.width <= 0) {
      setPrevChapterTotalPages(1);
      return;
    }
    const calcPrev = () => {
      if (!prevChapterMeasureRef.current) return;
      const pages = computePagedTotalPages(
        prevChapterMeasureRef.current.scrollWidth,
        layoutGeo.width
      );
      setPrevChapterTotalPages(pages);
    };
    calcPrev();
    const t = window.setTimeout(calcPrev, 60);
    el.addEventListener('load', calcPrev, true);
    return () => {
      window.clearTimeout(t);
      el.removeEventListener('load', calcPrev, true);
    };
  }, [
    prevChapterHtml,
    layoutGeo.width,
    layoutGeo.height,
    layoutGeo.columnWidth,
    layoutGeo.columnGap,
    layoutGeo.marginTop,
    layoutGeo.marginBottom,
    settings.fontSize,
    settings.fontScale,
    settings.fontWeight,
    settings.fontWeightBold,
    settings.fontItalic,
    settings.fontUnderline,
    settings.textShadow,
    settings.hyphenation,
    settings.textAlign,
    settings.indentFirstLine,
    settings.trimBlankLines,
    settings.bionicReading,
    settings.highlightFirstWord,
    settings.lineHeight,
    settings.paragraphSpacing,
    settings.letterSpacing,
    settings.fontFamily,
    settings.usePublisherStyles,
    activeFontStack,
    effectiveWeightOverride,
    hasCustomWeightOverride,
    isNativeWeight,
    fontReadyTick,
  ]);

  useEffect(() => {
    return () => {
      if (rafRef.current) cancelAnimationFrame(rafRef.current);
      if (edgeSwipeRafRef.current) cancelAnimationFrame(edgeSwipeRafRef.current);
      if (edgeHudTimerRef.current) window.clearTimeout(edgeHudTimerRef.current);
      if (tapTimerRef.current) window.clearTimeout(tapTimerRef.current);
    };
  }, []);

  const canTurnDirection = useCallback(
    (
      dir: 'next' | 'prev',
      curPageOverride?: number,
      curChapterOverride?: number
    ): {
      allowed: boolean;
      targetKind: 'same-chapter' | 'next-chapter' | 'prev-chapter';
      targetPageIndex: number;
    } => {
      const curPage = curPageOverride ?? pagedPageIndex;
      const curCh = curChapterOverride ?? chapterIndex;
      if (curCh !== chapterIndex) {
        return { allowed: false, targetKind: 'same-chapter', targetPageIndex: curPage };
      }
      if (dir === 'next') {
        if (curPage + 1 < pagedTotalPages) {
          return { allowed: true, targetKind: 'same-chapter', targetPageIndex: curPage + 1 };
        }
        if (curCh + 1 < totalChapters && nextChapterHtml) {
          return { allowed: true, targetKind: 'next-chapter', targetPageIndex: 0 };
        }
        return { allowed: false, targetKind: 'same-chapter', targetPageIndex: curPage };
      } else {
        if (curPage > 0) {
          return { allowed: true, targetKind: 'same-chapter', targetPageIndex: curPage - 1 };
        }
        if (curCh > 0 && prevChapterHtml) {
          return {
            allowed: true,
            targetKind: 'prev-chapter',
            targetPageIndex: Math.max(0, prevChapterTotalPages - 1),
          };
        }
        return { allowed: false, targetKind: 'same-chapter', targetPageIndex: 0 };
      }
    },
    [
      pagedPageIndex,
      pagedTotalPages,
      chapterIndex,
      totalChapters,
      nextChapterHtml,
      prevChapterHtml,
      prevChapterTotalPages,
    ]
  );

  const flushPendingTurnCommit = useCallback((): {
    chapterIndex: number;
    pagedPageIndex: number;
  } => {
    if (rafRef.current) {
      cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
    if (pendingCommitRef.current?.commit) {
      const { targetPageIndex, targetKind } = pendingCommitRef.current;
      pendingCommitRef.current = null;
      setActiveTurn(null);
      const delta: -1 | 0 | 1 =
        targetKind === 'next-chapter' ? 1 : targetKind === 'prev-chapter' ? -1 : 0;
      const nextLive = {
        chapterIndex: livePageRef.current.chapterIndex + delta,
        pagedPageIndex: targetPageIndex,
      };
      livePageRef.current = nextLive;
      onCommitPageChange(targetPageIndex, delta);
      return nextLive;
    }
    pendingCommitRef.current = null;
    return livePageRef.current;
  }, [onCommitPageChange]);

  // Smooth rAF animation from current progress -> 1 (commit) or 0 (spring back)
  const animateTurnTo = useCallback(
    (turn: ActiveTurnState, commit: boolean) => {
      if (rafRef.current) cancelAnimationFrame(rafRef.current);

      if (settings.pageAnimation === 'instant') {
        pendingCommitRef.current = null;
        setActiveTurn(null);
        if (commit) {
          const delta: -1 | 0 | 1 =
            turn.targetKind === 'next-chapter' ? 1 : turn.targetKind === 'prev-chapter' ? -1 : 0;
          livePageRef.current = {
            chapterIndex: livePageRef.current.chapterIndex + delta,
            pagedPageIndex: turn.targetPageIndex,
          };
          onCommitPageChange(turn.targetPageIndex, delta);
        }
        return;
      }

      pendingCommitRef.current = {
        commit,
        targetPageIndex: turn.targetPageIndex,
        targetKind: turn.targetKind,
      };

      const startProgress = turn.progress;
      const targetProgress = commit ? 1 : 0;
      const distance = Math.abs(targetProgress - startProgress);
      const duration = Math.max(120, Math.round(settings.animationSpeedMs * Math.max(0.32, distance)));
      const startTime = performance.now();

      const step = (now: number) => {
        const t = Math.min(1, (now - startTime) / duration);
        // Smooth cubic ease-out for natural paper settling
        const eased = 1 - Math.pow(1 - t, 3);
        const currentProgress = startProgress + (targetProgress - startProgress) * eased;

        setActiveTurn({
          ...turn,
          progress: currentProgress,
          isAnimating: true,
        });

        if (t < 1) {
          rafRef.current = requestAnimationFrame(step);
        } else {
          rafRef.current = null;
          pendingCommitRef.current = null;
          setActiveTurn(null);
          if (commit) {
            const delta: -1 | 0 | 1 =
              turn.targetKind === 'next-chapter' ? 1 : turn.targetKind === 'prev-chapter' ? -1 : 0;
            livePageRef.current = {
              chapterIndex: livePageRef.current.chapterIndex + delta,
              pagedPageIndex: turn.targetPageIndex,
            };
            onCommitPageChange(turn.targetPageIndex, delta);
          }
        }
      };

      rafRef.current = requestAnimationFrame(step);
    },
    [settings.animationSpeedMs, settings.pageAnimation, onCommitPageChange]
  );

  // Trigger an animated page turn from a tap or keyboard shortcut
  const triggerAnimatedTurn = useCallback(
    (dir: 'next' | 'prev', fingerYRatio = 0.56) => {
      const latestPos = flushPendingTurnCommit();
      const target = canTurnDirection(dir, latestPos.pagedPageIndex, latestPos.chapterIndex);
      if (!target.allowed) return;
      const initialTurn: ActiveTurnState = {
        direction: dir,
        progress: 0.02,
        fingerYRatio,
        targetKind: target.targetKind,
        targetPageIndex: target.targetPageIndex,
        isAnimating: true,
      };
      setActiveTurn(initialTurn);
      animateTurnTo(initialTurn, true);
    },
    [flushPendingTurnCommit, canTurnDirection, animateTurnTo]
  );
  triggerAnimatedTurnRef.current = triggerAnimatedTurn;

  // Keyboard ArrowLeft / ArrowRight support
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (isModalOpen) return;
      const activeTag = document.activeElement?.tagName;
      if (activeTag === 'INPUT' || activeTag === 'TEXTAREA') return;
      if (e.key === 'ArrowRight' || e.key === 'PageDown') {
        e.preventDefault();
        triggerAnimatedTurn('next', 0.52);
      } else if (e.key === 'ArrowLeft' || e.key === 'PageUp') {
        e.preventDefault();
        triggerAnimatedTurn('prev', 0.52);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [triggerAnimatedTurn, isModalOpen]);

  const handlePointerDown = (e: React.PointerEvent) => {
    if (isModalOpen) return;
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    if (e.detail >= 2) {
      e.preventDefault();
      window.getSelection()?.removeAllRanges();
    }

    const sel = window.getSelection();
    if (sel && !sel.isCollapsed && sel.toString().trim().length > 0 && e.detail < 2) {
      return;
    }

    if (rafRef.current) {
      flushPendingTurnCommit();
    }

    const now = performance.now();
    const w = containerSize.width || window.innerWidth;
    const isLeftEdge = e.clientX < 26 && settings.leftEdgeBrightness;
    const isRightEdge = e.clientX > w - 26 && settings.rightEdgeFontSize;

    gestureRef.current = {
      active: true,
      pointerId: e.pointerId,
      startX: e.clientX,
      startY: e.clientY,
      startTime: now,
      lastX: e.clientX,
      lastTime: now,
      velocityX: 0,
      mode: e.shiftKey ? 'select' : isLeftEdge ? 'edge-left' : isRightEdge ? 'edge-right' : 'pending',
      edgeStartValue: isLeftEdge ? settings.screenDimmer : settings.fontSize,
      isDoubleTap: e.detail >= 2 || now - lastTapTimeRef.current < 280,
    };
  };

  const handlePointerMove = (e: React.PointerEvent) => {
    const g = gestureRef.current;
    if (!g.active) return;

    const dx = e.clientX - g.startX;
    const dy = e.clientY - g.startY;
    const now = performance.now();
    const dt = Math.max(1, now - g.lastTime);
    g.velocityX = (e.clientX - g.lastX) / dt;
    g.lastX = e.clientX;
    g.lastTime = now;

    // Decide gesture mode if still pending
    if (g.mode === 'pending') {
      const absDx = Math.abs(dx);
      const absDy = Math.abs(dy);
      if (absDx < 8 && absDy < 8) return;

      // Long-press (>340ms) or strongly vertical move lets user select text natively
      if (now - g.startTime > 340 || absDy > absDx * 1.4) {
        g.mode = 'select';
        return;
      }

      const dir: 'next' | 'prev' = dx < 0 ? 'next' : 'prev';
      const target = canTurnDirection(dir);
      if (!target.allowed) {
        g.active = false;
        return;
      }
      g.mode = 'curl';
      try {
        (e.currentTarget as HTMLElement).setPointerCapture(e.pointerId);
      } catch {
        // Ignore if capture unsupported
      }
    }

    if (g.mode === 'edge-left') {
      const deltaY = g.startY - e.clientY;
      const nextDim = Math.max(0, Math.min(70, Math.round(g.edgeStartValue - deltaY * 0.25)));
      if (edgeSwipeRafRef.current === null) {
        edgeSwipeRafRef.current = requestAnimationFrame(() => {
          edgeSwipeRafRef.current = null;
          onUpdateSettings({ ...latestSettingsRef.current, screenDimmer: nextDim });
          onEdgeSwipeUpdate(`Brightness: ${100 - nextDim}%`);
        });
      }
      return;
    }

    if (g.mode === 'edge-right') {
      const deltaY = g.startY - e.clientY;
      const nextSize = Math.max(
        10,
        Math.min(36, Math.round(g.edgeStartValue + deltaY * 0.04))
      );
      if (edgeSwipeRafRef.current === null) {
        edgeSwipeRafRef.current = requestAnimationFrame(() => {
          edgeSwipeRafRef.current = null;
          onUpdateSettings({ ...latestSettingsRef.current, fontSize: nextSize });
          onEdgeSwipeUpdate(`Font Size: ${nextSize}`);
        });
      }
      return;
    }

    if (g.mode === 'curl') {
      const w = Math.max(1, containerSize.width);
      const h = Math.max(1, containerSize.height);
      const rect = containerRef.current?.getBoundingClientRect();
      const localY = rect ? e.clientY - rect.top : e.clientY;
      const fingerYRatio = Math.min(0.95, Math.max(0.05, localY / h));

      const dir: 'next' | 'prev' = dx <= 0 ? 'next' : 'prev';
      const target = canTurnDirection(dir);
      if (!target.allowed) return;

      // 1:1 finger tracking across screen width (slightly amplified so full turn finishes comfortably)
      const progress = Math.min(0.99, Math.max(0.01, Math.abs(dx) / (w * 0.85)));

      setActiveTurn({
        direction: dir,
        progress,
        fingerYRatio,
        targetKind: target.targetKind,
        targetPageIndex: target.targetPageIndex,
        isAnimating: false,
      });
    }
  };

  const handlePointerUp = (e: React.PointerEvent) => {
    const g = gestureRef.current;
    if (!g.active) return;
    g.active = false;

    if (g.mode === 'edge-left' || g.mode === 'edge-right') {
      if (edgeHudTimerRef.current !== null) {
        window.clearTimeout(edgeHudTimerRef.current);
      }
      edgeHudTimerRef.current = window.setTimeout(() => {
        edgeHudTimerRef.current = null;
        onEdgeSwipeUpdate(null);
      }, 900);
      return;
    }

    if (g.mode === 'select') {
      onInspectSelection();
      return;
    }

    if (g.mode === 'curl' && activeTurnRef.current) {
      const curTurn = activeTurnRef.current;
      const commit = shouldCommitPageTurn(curTurn.progress, g.velocityX, curTurn.direction);
      animateTurnTo(curTurn, commit);
      return;
    }

    // Check if user tapped an EPUB internal TOC link or footnote reference BEFORE turning page
    const target = e.target as HTMLElement;
    const anchorEl = target.closest('a') as HTMLAnchorElement | null;
    if (anchorEl) {
      if (!anchorEl.hasAttribute('data-epub-external')) {
        onTapLink(anchorEl);
      }
      return;
    }

    // Check if user tapped an interactive annotated term
    const annoEl = target.closest('[data-anno-id]') as HTMLElement | null;
    if (annoEl) {
      const annoId = annoEl.getAttribute('data-anno-id');
      if (annoId) {
        const rect = annoEl.getBoundingClientRect();
        onTapAnnotation(annoId, {
          top: rect.top,
          bottom: rect.bottom,
          left: rect.left,
          width: rect.width,
        });
        return;
      }
    }

    if (settings.readingRuler && onUpdateRulerY) {
      onUpdateRulerY(Math.max(15, Math.min(82, Math.round((e.clientY / window.innerHeight) * 100))));
    }

    // Coordinate tap / double-tap transitions so dismissing chrome never bounces back open
    const now = performance.now();
    const isDoubleTap = g.isDoubleTap || e.detail >= 2;
    const chromeDecision = decideChromeTapAction({
      showChrome,
      isDoubleTap,
      now,
      lastTapAt: lastTapTimeRef.current,
      lastDismissedAt: chromeDismissedAtRef.current,
    });
    lastTapTimeRef.current = chromeDecision.nextLastTapAt;
    chromeDismissedAtRef.current = chromeDecision.nextDismissedAt;

    if (chromeDecision.action === 'dismiss') {
      if (tapTimerRef.current) {
        window.clearTimeout(tapTimerRef.current);
        tapTimerRef.current = null;
      }
      onDismissChrome();
      return;
    }

    if (chromeDecision.action === 'absorb') {
      if (tapTimerRef.current) {
        window.clearTimeout(tapTimerRef.current);
        tapTimerRef.current = null;
      }
      window.getSelection()?.removeAllRanges();
      return;
    }

    if (chromeDecision.action === 'open') {
      if (tapTimerRef.current) {
        window.clearTimeout(tapTimerRef.current);
        tapTimerRef.current = null;
      }
      window.getSelection()?.removeAllRanges();
      onToggleChrome();
      return;
    }

    // Quick Tap (movement < 8px) with active drag selection
    const sel = window.getSelection();
    if (sel && !sel.isCollapsed && sel.toString().trim().length > 0) {
      onInspectSelection();
      return;
    }

    const clickX = e.clientX;
    const clickY = e.clientY;
    const rect = containerRef.current?.getBoundingClientRect();
    const w = rect?.width || window.innerWidth;
    const h = rect?.height || window.innerHeight;
    const localX = rect ? clickX - rect.left : clickX;
    const localY = rect ? clickY - rect.top : clickY;
    const yRatio = Math.min(0.92, Math.max(0.08, localY / Math.max(1, h)));

    tapTimerRef.current = window.setTimeout(() => {
      tapTimerRef.current = null;
      const zoneAction = resolveTapZoneAction(
        localX / Math.max(1, w),
        localY / Math.max(1, h),
        settings.tapZones || []
      );
      if (zoneAction === 'none') return;
      if (zoneAction === 'nextPage') {
        triggerAnimatedTurnRef.current('next', yRatio);
        return;
      }
      if (zoneAction === 'prevPage') {
        triggerAnimatedTurnRef.current('prev', yRatio);
        return;
      }
      if (zoneAction !== 'default' && onExecuteTapAction) {
        onExecuteTapAction(zoneAction);
        return;
      }
      const dir: 'next' | 'prev' = localX < w * 0.33 ? 'prev' : 'next';
      triggerAnimatedTurnRef.current(dir, yRatio);
    }, 220);
  };

  const hasAlignOverride = settings.textAlign && settings.textAlign !== 'epub-default';
  const computedFontSize = `${(settings.fontSize * settings.fontScale).toFixed(1)}px`;
  const effectiveFontWeight =
    typeof effectiveWeightOverride === 'number' && Number.isFinite(effectiveWeightOverride)
      ? effectiveWeightOverride
      : typeof settings.fontWeight === 'number' && Number.isFinite(settings.fontWeight)
        ? settings.fontWeight
        : settings.fontWeightBold
          ? 700
          : 400;
  const hasCustomWeight =
    typeof hasCustomWeightOverride === 'boolean'
      ? hasCustomWeightOverride
      : effectiveFontWeight !== 400;

  const sharedProseStyle: React.CSSProperties = useMemo(
    () => ({
      width: `${layoutGeo.width}px`,
      columnWidth: `${layoutGeo.columnWidth}px`,
      columnGap: `${layoutGeo.columnGap}px`,
      columnFill: 'auto',
      height: '100%',
      paddingLeft: `${layoutGeo.marginLeft}px`,
      paddingRight: `${layoutGeo.marginRight}px`,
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
      ['--bf-page-width' as string]: `${layoutGeo.width}px`,
      ['--bf-col-width' as string]: `${layoutGeo.columnWidth}px`,
      ['--bf-col-gap' as string]: `${layoutGeo.columnGap}px`,
      ['--bf-page-pl' as string]: `${layoutGeo.marginLeft}px`,
      ['--bf-page-pr' as string]: `${layoutGeo.marginRight}px`,
      ['--bf-page-inner-height' as string]: `${layoutGeo.innerHeight}px`,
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
    }),
    [
      layoutGeo,
      computedFontSize,
      effectiveFontWeight,
      hasCustomWeight,
      settings,
      activeFontStack,
      hasAlignOverride,
      activeTheme.isDark,
    ]
  );

  const proseClassNames = [
    'bookflow-reader-prose bf-paged-columns',
    settings.usePublisherStyles ? 'bf-epub-css' : '',
    settings.overrideBookColor ? 'bf-override-color' : '',
    activeFontStack ? 'bf-force-font' : '',
    hasAlignOverride ? 'bf-align-override' : '',
    hasCustomWeight ? 'bf-custom-weight' : '',
    isNativeWeight ? 'bf-no-synth-weight' : '',
    settings.fontWeightBold && !hasCustomWeight ? 'bf-bold' : '',
    settings.fontItalic ? 'bf-italic' : '',
    settings.fontUnderline ? 'bf-underline' : '',
    settings.textShadow ? 'bf-text-shadow' : '',
    settings.hyphenation ? 'bf-hyphenate' : '',
  ]
    .filter(Boolean)
    .join(' ');

  const hasCustomBgImg = isSafeImageUrl(activeTheme.customBgImage);
  const customBgIsTiled = isTiledTexturePreset(activeTheme.customBgImage);

  const renderPageSlice = (html: string, pageIdx: number, isMirroredFlap = false) => (
    <div
      className="w-full h-full overflow-hidden relative"
      style={{
        backgroundColor: isMirroredFlap ? 'transparent' : activeTheme.bgColor,
        paddingTop: `${layoutGeo.marginTop}px`,
        paddingBottom: `${layoutGeo.marginBottom}px`,
      }}
    >
      {!isMirroredFlap &&
        (textureClass || hasCustomBgImg) &&
        settings.backgroundTextureOpacity > 0 && (
          <div
            aria-hidden="true"
            className={`pointer-events-none absolute inset-0 ${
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
      <div
        lang={bookLanguage}
        className={`${proseClassNames} relative z-10 h-full`}
        style={{
          ...sharedProseStyle,
          transform: isMirroredFlap
            ? `scaleX(-1) translate3d(-${pageIdx * layoutGeo.width}px, 0, 0)`
            : `translate3d(-${pageIdx * layoutGeo.width}px, 0, 0)`,
          opacity: isMirroredFlap ? (activeTheme.isDark ? 0.16 : 0.22) : 1,
          filter: isMirroredFlap ? 'blur(0.3px)' : undefined,
        }}
        dangerouslySetInnerHTML={{ __html: html }}
      />
    </div>
  );

  const targetHtml = activeTurn
    ? activeTurn.targetKind === 'next-chapter'
      ? nextChapterHtml || currentChapterHtml
      : activeTurn.targetKind === 'prev-chapter'
        ? prevChapterHtml || currentChapterHtml
        : currentChapterHtml
    : currentChapterHtml;

  const curlGeo =
    activeTurn && settings.pageAnimation === 'curl'
      ? computePageCurlGeometry(activeTurn.direction, activeTurn.progress, activeTurn.fingerYRatio)
      : null;

  return (
    <div
      ref={containerRef}
      data-testid="paged-reader-surface"
      data-col-width={layoutGeo.columnWidth}
      data-col-gap={layoutGeo.columnGap}
      data-page-width={layoutGeo.width}
      data-two-column={layoutGeo.isTwoColumn ? 'true' : 'false'}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
      onPointerCancel={() => {
        gestureRef.current.active = false;
        setActiveTurn(null);
        requestAnimationFrame(() => onInspectSelection());
      }}
      onClick={(e) => {
        const a = (e.target as HTMLElement).closest('a');
        if (a && !a.hasAttribute('data-epub-external')) {
          e.preventDefault();
        }
      }}
      className="relative z-10 flex-1 overflow-hidden touch-pan-y select-none"
      style={{ touchAction: 'none' }}
    >
      {/* Hidden off-screen measurement nodes for exact current & prev chapter page counts */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed opacity-0 -z-50 overflow-hidden"
        style={{
          width: `${layoutGeo.width}px`,
          height: `${layoutGeo.height}px`,
          paddingTop: `${layoutGeo.marginTop}px`,
          paddingBottom: `${layoutGeo.marginBottom}px`,
        }}
      >
        <div
          ref={measureProseRef}
          lang={bookLanguage}
          className={`${proseClassNames} h-full`}
          style={sharedProseStyle}
          dangerouslySetInnerHTML={{ __html: currentChapterHtml }}
        />
      </div>
      {prevChapterHtml && (
        <div
          aria-hidden="true"
          className="pointer-events-none fixed opacity-0 -z-50 overflow-hidden"
          style={{
            width: `${layoutGeo.width}px`,
            height: `${layoutGeo.height}px`,
            paddingTop: `${layoutGeo.marginTop}px`,
            paddingBottom: `${layoutGeo.marginBottom}px`,
          }}
        >
          <div
            ref={prevChapterMeasureRef}
            lang={bookLanguage}
            className={`${proseClassNames} h-full`}
            style={sharedProseStyle}
            dangerouslySetInnerHTML={{ __html: prevChapterHtml }}
          />
        </div>
      )}

      {/* IDLE STATE: Render Current Page Cleanly */}
      {!activeTurn && (
        <div
          className="w-full h-full overflow-hidden"
          style={{
            paddingTop: `${layoutGeo.marginTop}px`,
            paddingBottom: `${layoutGeo.marginBottom}px`,
          }}
        >
          <div
            data-testid="active-paged-prose"
            data-active-font-family={activeFontLabel || 'EPUB Original'}
            data-font-source={fontSourceTag || 'epub-embedded'}
            data-effective-weight={effectiveFontWeight}
            lang={bookLanguage}
            className={`${proseClassNames} h-full`}
            style={{
              ...sharedProseStyle,
              transform: `translate3d(-${pagedPageIndex * layoutGeo.width}px, 0, 0)`,
            }}
            dangerouslySetInnerHTML={{ __html: currentChapterHtml }}
          />
        </div>
      )}

      {/* ACTIVE FINGER-FOLLOWING / ANIMATED TURN: REAL PAGE CURL */}
      {activeTurn && curlGeo && (
        <>
          {/* 1. Underlying Revealed Target Page */}
          <div className="absolute inset-0 z-10">
            {renderPageSlice(targetHtml, activeTurn.targetPageIndex)}
          </div>

          {/* 2. Directional Ambient Shadow Cast Onto Revealed Page */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-y-0 z-15"
            style={{
              left: `${curlGeo.shadowXPercent}%`,
              width: '46px',
              transform: `translateX(${curlGeo.direction === 'next' ? '-4px' : '-42px'}) rotate(${curlGeo.shadowAngleDeg}deg)`,
              transformOrigin: 'center center',
              opacity: curlGeo.shadowOpacity,
              background:
                curlGeo.direction === 'next'
                  ? 'linear-gradient(to right, rgba(0,0,0,0.68) 0%, rgba(0,0,0,0.28) 42%, transparent 100%)'
                  : 'linear-gradient(to left, rgba(0,0,0,0.68) 0%, rgba(0,0,0,0.28) 42%, transparent 100%)',
            }}
          />

          {/* 3. Front Curling Current Page (Clipped along moving crease) */}
          <div
            className="absolute inset-0 z-20"
            style={{ clipPath: curlGeo.frontClipPath }}
          >
            {renderPageSlice(currentChapterHtml, pagedPageIndex)}
          </div>

          {/* 4. Curled Back-of-Page Flap (Cylindrical paper shading + faint mirrored text) */}
          {(() => {
            const flapMinX = Math.min(
              curlGeo.topFoldX,
              curlGeo.bottomFoldX,
              curlGeo.flapOuterTopX,
              curlGeo.flapOuterBottomX
            );
            const flapMaxX = Math.max(
              curlGeo.topFoldX,
              curlGeo.bottomFoldX,
              curlGeo.flapOuterTopX,
              curlGeo.flapOuterBottomX
            );
            const flapSpan = Math.max(2, flapMaxX - flapMinX);

            return (
              <div
                aria-hidden="true"
                className="pointer-events-none absolute inset-0 z-30"
                style={{
                  clipPath: curlGeo.flapClipPath,
                  backgroundColor: activeTheme.isDark ? '#14171F' : '#EAE0CE',
                }}
              >
                {/* Mirrored ghost prose visible on back of curled page */}
                <div className="absolute inset-0">
                  {renderPageSlice(currentChapterHtml, pagedPageIndex, true)}
                </div>

                {/* Cylindrical paper roll highlight + crease shadow fitted to the flap width */}
                <div
                  className="absolute inset-y-0"
                  style={{
                    left: `${flapMinX}%`,
                    width: `${flapSpan}%`,
                    background: activeTheme.isDark
                      ? curlGeo.direction === 'next'
                        ? 'linear-gradient(to right, rgba(0,0,0,0.65) 0%, rgba(36,41,54,0.82) 32%, rgba(92,102,122,0.44) 68%, rgba(255,255,255,0.22) 86%, rgba(0,0,0,0.78) 100%)'
                        : 'linear-gradient(to left, rgba(0,0,0,0.65) 0%, rgba(36,41,54,0.82) 32%, rgba(92,102,122,0.44) 68%, rgba(255,255,255,0.22) 86%, rgba(0,0,0,0.78) 100%)'
                      : curlGeo.direction === 'next'
                        ? 'linear-gradient(to right, rgba(0,0,0,0.22) 0%, rgba(238,229,211,0.84) 36%, rgba(255,255,255,0.92) 78%, rgba(0,0,0,0.28) 100%)'
                        : 'linear-gradient(to left, rgba(0,0,0,0.22) 0%, rgba(238,229,211,0.84) 36%, rgba(255,255,255,0.92) 78%, rgba(0,0,0,0.28) 100%)',
                  }}
                />
              </div>
            );
          })()}
        </>
      )}

      {/* ACTIVE FINGER-FOLLOWING TURN: SLIDE / COVER / SHIFT / FADE */}
      {activeTurn && !curlGeo && (
        <>
          <div
            className="absolute inset-0 z-10"
            style={{
              transform:
                settings.pageAnimation === 'slide'
                  ? `translate3d(${
                      (activeTurn.direction === 'next' ? 1 - activeTurn.progress : activeTurn.progress - 1) *
                      100
                    }%, 0, 0)`
                  : settings.pageAnimation === 'shift'
                    ? `scale(${0.96 + 0.04 * activeTurn.progress})`
                    : 'none',
              opacity:
                settings.pageAnimation === 'fade' ? activeTurn.progress : 1,
            }}
          >
            {renderPageSlice(targetHtml, activeTurn.targetPageIndex)}
          </div>

          <div
            className="absolute inset-0 z-20"
            style={{
              transform:
                settings.pageAnimation === 'slide' || settings.pageAnimation === 'cover' || settings.pageAnimation === 'shift'
                  ? `translate3d(${
                      (activeTurn.direction === 'next' ? -activeTurn.progress : activeTurn.progress) * 100
                    }%, 0, 0)`
                  : 'none',
              opacity:
                settings.pageAnimation === 'fade' ? 1 - activeTurn.progress : 1,
              boxShadow:
                settings.pageAnimation === 'cover' ? '0 0 36px rgba(0,0,0,0.55)' : undefined,
            }}
          >
            {renderPageSlice(currentChapterHtml, pagedPageIndex)}
          </div>
        </>
      )}
    </div>
  );
});
