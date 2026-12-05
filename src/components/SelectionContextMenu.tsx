import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  BookOpen,
  Check,
  ChevronDown,
  Copy,
  ExternalLink,
  Globe,
  Highlighter,
  Languages,
  MoreHorizontal,
  Quote,
  Replace,
  Settings2,
  Share2,
  Sparkles,
  StickyNote,
  Trash2,
  Volume2,
} from 'lucide-react';
import {
  AnnotationItem,
  ContextMenuActionId,
  HighlightStyle,
  PreferredLookupApp,
} from '../types/bookflow';
import { HIGHLIGHT_SWATCHES } from '../utils/themes';
import { buildExternalLookupUrls } from '../utils/textEngine';
import { shareTextRobustly } from '../utils/fileExport';
import {
  CUSTOMIZABLE_SECONDARY_ITEMS,
  ComputedMenuPosition,
  SecondaryActionDescriptor,
  computeContextMenuPosition,
  filterVisibleSecondaryActions,
} from '../utils/contextMenuLayout';
import { UiToggleSwitch } from './UiToggleSwitch';

export interface SelectionState {
  text: string;
  anchorRect: {
    top: number;
    bottom: number;
    left: number;
    right: number;
    width: number;
  };
  startHandle?: { x: number; y: number };
  endHandle?: { x: number; y: number };
  matchedAnnotationId?: string | null;
  occurrenceIndex?: number;
}

interface SelectionContextMenuProps {
  selection: SelectionState;
  activeStyle: HighlightStyle;
  activeColor: string;
  preferredLookupApp: PreferredLookupApp;
  enabledActions: ContextMenuActionId[];
  existingAnnotation?: AnnotationItem | null;
  onChangeStyle: (style: HighlightStyle) => void;
  onChangeColor: (color: string) => void;
  onUpdateExistingHighlight?: (id: string, style: HighlightStyle, color: string) => void;
  onUpdateEnabledActions: (next: ContextMenuActionId[]) => void;
  onSelectionAdjusted: () => void;
  onCopy: (text: string) => void;
  onHighlight: (text: string, style: HighlightStyle, color: string) => void;
  onDeleteHighlight?: (id: string) => void;
  onOpenNote: (text: string, style: HighlightStyle, color: string) => void;
  onSpeakSelection?: (text: string) => void;
  onOpenReplaceTerm: (text: string) => void;
  onShareQuote: (text: string) => void;
  onDismiss: () => void;
}

function getCaretPositionFromXY(
  x: number,
  y: number
): { node: Node; offset: number } | null {
  const doc = document as Document & {
    caretRangeFromPoint?: (px: number, py: number) => Range | null;
    caretPositionFromPoint?: (
      px: number,
      py: number
    ) => { offsetNode: Node; offset: number } | null;
  };
  if (doc.caretRangeFromPoint) {
    const range = doc.caretRangeFromPoint(x, y);
    if (range) return { node: range.startContainer, offset: range.startOffset };
  }
  if (doc.caretPositionFromPoint) {
    const pos = doc.caretPositionFromPoint(x, y);
    if (pos) return { node: pos.offsetNode, offset: pos.offset };
  }
  return null;
}

export const SelectionContextMenu: React.FC<SelectionContextMenuProps> = ({
  selection,
  activeStyle,
  activeColor,
  preferredLookupApp,
  enabledActions,
  existingAnnotation,
  onChangeStyle,
  onChangeColor,
  onUpdateExistingHighlight,
  onUpdateEnabledActions,
  onSelectionAdjusted,
  onCopy,
  onHighlight,
  onDeleteHighlight,
  onOpenNote,
  onSpeakSelection,
  onOpenReplaceTerm,
  onShareQuote,
  onDismiss,
}) => {
  const existingAnnotationId = existingAnnotation?.id ?? null;
  const displayedStyle = existingAnnotation?.style ?? activeStyle;
  const displayedColor = existingAnnotation?.color ?? activeColor;
  const [showMoreDrawer, setShowMoreDrawer] = useState(false);
  const [showCustomize, setShowCustomize] = useState(false);
  const [loupeState, setLoupeState] = useState<{
    x: number;
    y: number;
    snippet: string;
  } | null>(null);
  const draggingHandleRef = useRef<'start' | 'end' | null>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const morePopoverRef = useRef<HTMLDivElement>(null);

  const [menuPos, setMenuPos] = useState<ComputedMenuPosition>(() =>
    computeContextMenuPosition({
      anchorRect: selection.anchorRect,
      startHandle: selection.startHandle,
      endHandle: selection.endHandle,
      menuWidth: 332,
      menuHeight: 96,
      viewport: {
        offsetLeft: 0,
        offsetTop: 0,
        width: typeof window !== 'undefined' ? window.innerWidth : 390,
        height: typeof window !== 'undefined' ? window.innerHeight : 844,
      },
    })
  );

  // Measure actual rendered menu dimensions synchronously before paint — zero lag
  useLayoutEffect(() => {
    const compute = () => {
      const el = menuRef.current;
      const moreEl = morePopoverRef.current;
      const overflowDelta = moreEl ? Math.max(0, moreEl.scrollHeight - moreEl.clientHeight) : 0;
      const naturalHeight = (el?.offsetHeight || 96) + overflowDelta;
      const vv = typeof window !== 'undefined' ? window.visualViewport : null;
      const next = computeContextMenuPosition({
        anchorRect: selection.anchorRect,
        startHandle: selection.startHandle,
        endHandle: selection.endHandle,
        menuWidth: el?.offsetWidth || 332,
        menuHeight: naturalHeight,
        viewport: {
          offsetLeft: vv?.offsetLeft ?? 0,
          offsetTop: vv?.offsetTop ?? 0,
          width: vv?.width ?? (typeof window !== 'undefined' ? window.innerWidth : 390),
          height: vv?.height ?? (typeof window !== 'undefined' ? window.innerHeight : 844),
        },
      });
      setMenuPos((prev) =>
        prev.left === next.left &&
        prev.top === next.top &&
        prev.placement === next.placement &&
        prev.arrowLeft === next.arrowLeft &&
        prev.maxMenuHeight === next.maxMenuHeight
          ? prev
          : next
      );
    };

    compute();
    const vv = typeof window !== 'undefined' ? window.visualViewport : null;
    window.addEventListener('resize', compute);
    vv?.addEventListener('resize', compute);
    vv?.addEventListener('scroll', compute);
    return () => {
      window.removeEventListener('resize', compute);
      vv?.removeEventListener('resize', compute);
      vv?.removeEventListener('scroll', compute);
    };
  }, [selection, showMoreDrawer, showCustomize]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key !== 'Escape') return;
      if (showCustomize) {
        setShowCustomize(false);
        return;
      }
      if (showMoreDrawer) {
        setShowMoreDrawer(false);
        return;
      }
      onDismiss();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [showMoreDrawer, showCustomize, onDismiss]);

  const urls = buildExternalLookupUrls(selection.text);

  const handleStylePick = (nextStyle: HighlightStyle) => {
    onChangeStyle(nextStyle);
    if (existingAnnotation && onUpdateExistingHighlight) {
      onUpdateExistingHighlight(existingAnnotation.id, nextStyle, existingAnnotation.color);
    }
  };

  // Instant 1-tap highlight or recolor right from the quick swatch strip
  const handleQuickSwatch = (hex: string) => {
    onChangeColor(hex);
    if (existingAnnotation && onUpdateExistingHighlight) {
      onUpdateExistingHighlight(existingAnnotation.id, existingAnnotation.style, hex);
    } else {
      onHighlight(selection.text, displayedStyle, hex);
      onDismiss();
    }
  };

  const openExternal = (href: string) => {
    const anchor = document.createElement('a');
    anchor.href = href;
    anchor.target = '_blank';
    anchor.rel = 'noopener noreferrer';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
    onDismiss();
  };

  const handleDictionaryLookup = async () => {
    if (preferredLookupApp === 'share') {
      const shared = await shareTextRobustly(`Define: ${selection.text}`, selection.text);
      if (shared) {
        onDismiss();
        return;
      }
    }
    const targetUrl =
      preferredLookupApp === 'gemini'
        ? urls.gemini
        : preferredLookupApp === 'chatgpt'
          ? urls.chatgpt
          : preferredLookupApp === 'claude'
            ? urls.claude
            : preferredLookupApp === 'grok'
              ? urls.grok
              : urls.googleDefine;
    openExternal(targetUrl);
  };

  const handleShareToInstalledApp = async () => {
    const shared = await shareTextRobustly(selection.text, selection.text);
    if (shared) {
      onDismiss();
      return;
    }
    openExternal(urls.googleSearch);
  };

  const handleDragHandleMove = (which: 'start' | 'end', clientX: number, clientY: number) => {
    const proseRoot =
      document.querySelector('[data-testid="active-paged-prose"]') ||
      document.querySelector('.bookflow-reader-prose');
    const sel = window.getSelection();
    if (!proseRoot || !sel || sel.rangeCount === 0) return;

    const hit = getCaretPositionFromXY(clientX, clientY - 18);
    if (!hit || !proseRoot.contains(hit.node)) return;

    const currentRange = sel.getRangeAt(0).cloneRange();
    const nextRange = document.createRange();

    try {
      if (which === 'start') {
        nextRange.setStart(hit.node, hit.offset);
        nextRange.setEnd(currentRange.endContainer, currentRange.endOffset);
      } else {
        nextRange.setStart(currentRange.startContainer, currentRange.startOffset);
        nextRange.setEnd(hit.node, hit.offset);
      }
      if (!nextRange.collapsed && nextRange.toString().trim().length > 0) {
        sel.removeAllRanges();
        sel.addRange(nextRange);
        onSelectionAdjusted();
      }
    } catch {
      // Ignore inverted range positions when handles cross
    }

    const rawText = (hit.node.textContent || '').trim();
    const sliceStart = Math.max(0, hit.offset - 10);
    const sliceEnd = Math.min(rawText.length, hit.offset + 14);
    const snippet = rawText.slice(sliceStart, sliceEnd) || selection.text.slice(0, 18);
    setLoupeState({ x: clientX, y: clientY, snippet });
  };

  const startHandleDrag = (which: 'start' | 'end', e: React.PointerEvent<HTMLButtonElement>) => {
    e.stopPropagation();
    e.preventDefault();
    draggingHandleRef.current = which;
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch {
      // Ignore
    }
    handleDragHandleMove(which, e.clientX, e.clientY);
  };

  const moveHandleDrag = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (!draggingHandleRef.current) return;
    e.stopPropagation();
    handleDragHandleMove(draggingHandleRef.current, e.clientX, e.clientY);
  };

  const endHandleDrag = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (!draggingHandleRef.current) return;
    e.stopPropagation();
    draggingHandleRef.current = null;
    setLoupeState(null);
    onSelectionAdjusted();
  };

  const styleOptions: Array<{ id: HighlightStyle; label: string; glyph: React.ReactNode }> = [
    {
      id: 'fill',
      label: 'Solid highlight',
      glyph: (
        <span className="inline-flex h-4 w-4 items-center justify-center rounded bg-current/15 font-serif text-[11px] font-bold">
          A
        </span>
      ),
    },
    {
      id: 'underline',
      label: 'Underline',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-xs font-semibold underline decoration-2 underline-offset-2">
          U
        </span>
      ),
    },
    {
      id: 'strike',
      label: 'Strikethrough',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-xs font-semibold line-through decoration-2">
          S
        </span>
      ),
    },
    {
      id: 'wavy',
      label: 'Squiggly underline',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-xs font-semibold underline decoration-wavy underline-offset-2">
          W
        </span>
      ),
    },
  ];

  const groupedSecondary = filterVisibleSecondaryActions(
    enabledActions,
    Boolean(onSpeakSelection)
  );

  const renderSecondaryItem = (item: SecondaryActionDescriptor) => {
    switch (item.id) {
      case 'speak':
        return (
          <button
            key={item.id}
            type="button"
            data-testid="sel-action-speak"
            onClick={() => {
              onSpeakSelection?.(selection.text);
              onDismiss();
            }}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover text-left whitespace-nowrap"
          >
            <Volume2 className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </button>
        );
      case 'quoteCard':
        return (
          <button
            key={item.id}
            type="button"
            data-testid="sel-action-quote-card"
            onClick={() => onShareQuote(selection.text)}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover text-left whitespace-nowrap"
          >
            <Quote className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </button>
        );
      case 'replace':
        return (
          <button
            key={item.id}
            type="button"
            onClick={() => onOpenReplaceTerm(selection.text)}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover text-left whitespace-nowrap"
          >
            <Replace className="h-3.5 w-3.5 text-rose-400 shrink-0" />
            <span className="truncate">{item.label}</span>
          </button>
        );
      case 'share':
        return (
          <button
            key={item.id}
            type="button"
            onClick={handleShareToInstalledApp}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover text-left whitespace-nowrap"
          >
            <Share2 className="h-3.5 w-3.5 bf-ui-muted shrink-0" />
            <span className="truncate">{item.label}</span>
          </button>
        );
      case 'translate':
        return (
          <a
            key={item.id}
            href={urls.googleTranslate}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <Languages className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'google':
        return (
          <a
            key={item.id}
            href={urls.googleSearch}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <Globe className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'wikipedia':
        return (
          <a
            key={item.id}
            href={urls.wikipedia}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <BookOpen className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'gemini':
        return (
          <a
            key={item.id}
            href={urls.gemini}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <Sparkles className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'chatgpt':
        return (
          <a
            key={item.id}
            href={urls.chatgpt}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <ExternalLink className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'claude':
        return (
          <a
            key={item.id}
            href={urls.claude}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <Sparkles className="h-3.5 w-3.5 text-orange-400 shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
      case 'grok':
        return (
          <a
            key={item.id}
            href={urls.grok}
            target="_blank"
            rel="noopener noreferrer"
            onClick={onDismiss}
            className="min-h-[34px] flex items-center gap-2 rounded-lg px-2 py-1 text-xs font-medium bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <ExternalLink className="h-3.5 w-3.5 bf-ui-muted shrink-0" />
            <span className="truncate">{item.label}</span>
          </a>
        );
    }
  };

  const viewportW = typeof window !== 'undefined' ? window.innerWidth : 390;

  return (
    <>
      {/* Draggable Selection Range Handles */}
      {selection.startHandle && (
        <button
          type="button"
          aria-label="Adjust selection start handle"
          data-testid="selection-handle-start"
          onPointerDown={(e) => startHandleDrag('start', e)}
          onPointerMove={moveHandleDrag}
          onPointerUp={endHandleDrag}
          onPointerCancel={endHandleDrag}
          className="fixed z-40 p-1 -m-1 cursor-grab active:cursor-grabbing touch-none"
          style={{
            left: selection.startHandle.x - 10,
            top: selection.startHandle.y + 2,
          }}
        >
          <svg width="20" height="24" viewBox="0 0 20 24" className="drop-shadow-md">
            <path d="M10 0 L19 10 C19 16 15 22 10 22 C5 22 1 16 1 10 Z" style={{ fill: 'var(--ui-primary)' }} />
          </svg>
        </button>
      )}
      {selection.endHandle && (
        <button
          type="button"
          aria-label="Adjust selection end handle"
          data-testid="selection-handle-end"
          onPointerDown={(e) => startHandleDrag('end', e)}
          onPointerMove={moveHandleDrag}
          onPointerUp={endHandleDrag}
          onPointerCancel={endHandleDrag}
          className="fixed z-40 p-1 -m-1 cursor-grab active:cursor-grabbing touch-none"
          style={{
            left: selection.endHandle.x - 10,
            top: selection.endHandle.y + 2,
          }}
        >
          <svg width="20" height="24" viewBox="0 0 20 24" className="drop-shadow-md">
            <path d="M10 0 L19 10 C19 16 15 22 10 22 C5 22 1 16 1 10 Z" style={{ fill: 'var(--ui-primary)' }} />
          </svg>
        </button>
      )}

      {/* Floating Circular Magnifying Loupe While Dragging Handles */}
      {loupeState && (
        <div
          aria-hidden="true"
          className="pointer-events-none fixed z-[70] h-20 w-20 -translate-x-1/2 rounded-full border-2 bf-ui-surface shadow-2xl flex items-center justify-center p-2 text-center overflow-hidden"
          style={{
            left: Math.max(48, Math.min(viewportW - 48, loupeState.x)),
            top: Math.max(16, loupeState.y - 106),
            borderColor: 'var(--ui-primary)',
          }}
        >
          <span className="text-[15px] font-semibold bf-ui-text leading-tight break-words">
            {loupeState.snippet}
          </span>
        </div>
      )}

      {/* Redesigned Zero-Delay Reader Context Menu */}
      <div
        ref={menuRef}
        role="toolbar"
        aria-label="Text selection menu"
        data-testid="selection-context-menu"
        data-placement={menuPos.placement}
        className="fixed z-50 flex flex-col rounded-2xl border bf-ui-surface shadow-2xl overflow-visible w-[340px] max-w-[calc(100vw-20px)]"
        style={{
          left: menuPos.left,
          top: menuPos.top,
          maxHeight: menuPos.maxMenuHeight,
        }}
        onPointerDown={(e) => e.stopPropagation()}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Crisp Directional Pointer Caret */}
        <span
          aria-hidden="true"
          className="pointer-events-none absolute h-2.5 w-2.5 rotate-45 border bf-ui-border"
          style={{
            left: menuPos.arrowLeft - 5,
            backgroundColor:
              menuPos.placement === 'below' || showMoreDrawer
                ? 'var(--ui-surface-card)'
                : 'var(--ui-surface)',
            ...(menuPos.placement === 'above'
              ? { bottom: -6, borderTopColor: 'transparent', borderLeftColor: 'transparent' }
              : { top: -6, borderBottomColor: 'transparent', borderRightColor: 'transparent' }),
          }}
        />

        {/* Band 1: 1-Tap Highlight Swatch & Style Strip (Instant Highlight or Recolor) */}
        <div
          data-testid="quick-highlight-strip"
          className="shrink-0 flex items-center justify-between gap-1.5 px-2.5 py-1.5 border-b bf-ui-border rounded-t-2xl"
          style={{ backgroundColor: 'var(--ui-surface-card)' }}
        >
          <div className="flex items-center gap-0.5" role="group" aria-label="Highlight colors">
            {HIGHLIGHT_SWATCHES.map((swatch) => {
              const isSelected = displayedColor.toLowerCase() === swatch.hex.toLowerCase();
              return (
                <button
                  key={swatch.id}
                  type="button"
                  data-testid={`quick-swatch-${swatch.id}`}
                  aria-label={`Highlight ${swatch.label}`}
                  aria-pressed={isSelected}
                  onClick={() => handleQuickSwatch(swatch.hex)}
                  className="h-8 w-7 flex items-center justify-center rounded-lg bf-ui-hover"
                >
                  <span
                    className="block h-4.5 w-4.5 rounded-full border border-black/25"
                    style={{
                      backgroundColor: swatch.hex,
                      boxShadow: isSelected
                        ? '0 0 0 2px var(--ui-surface), 0 0 0 3.5px var(--ui-primary)'
                        : undefined,
                    }}
                  />
                </button>
              );
            })}
          </div>

          <div className="flex items-center gap-0.5" role="group" aria-label="Highlight styles">
            {styleOptions.map((opt) => {
              const selected = displayedStyle === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  data-testid={`quick-style-${opt.id}`}
                  aria-label={opt.label}
                  aria-pressed={selected}
                  onClick={() => handleStylePick(opt.id)}
                  className={`h-8 w-7 flex items-center justify-center rounded-lg border text-xs ${
                    selected
                      ? 'bf-ui-option-active bf-ui-accent'
                      : 'border-transparent bf-ui-muted hover:bf-ui-text bf-ui-hover'
                  }`}
                >
                  {opt.glyph}
                </button>
              );
            })}

            {existingAnnotationId && onDeleteHighlight && (
              <button
                type="button"
                data-testid="quick-remove-highlight-btn"
                aria-label="Remove highlight"
                onClick={() => {
                  onDeleteHighlight(existingAnnotationId);
                  onDismiss();
                }}
                className="h-8 w-7 ml-0.5 flex items-center justify-center rounded-lg text-rose-400 hover:bg-rose-500/15"
                title="Remove highlight"
              >
                <Trash2 className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
        </div>

        {/* Band 2: Primary Reader Actions (Strictly Ordered by Reader Usage Frequency) */}
        <div
          data-testid="selection-primary-row"
          className="shrink-0 grid grid-cols-5 divide-x bf-ui-border text-[11px] font-semibold"
        >
          <button
            type="button"
            data-testid="sel-action-highlight"
            onClick={() => {
              if (existingAnnotationId && onDeleteHighlight) {
                onDeleteHighlight(existingAnnotationId);
                onDismiss();
              } else {
                onHighlight(selection.text, displayedStyle, displayedColor);
                onDismiss();
              }
            }}
            className={`min-h-[46px] px-1 flex flex-col items-center justify-center gap-0.5 bf-ui-text bf-ui-hover whitespace-nowrap ${
              showMoreDrawer ? '' : 'rounded-bl-2xl'
            }`}
          >
            <Highlighter className="h-3.5 w-3.5" style={{ color: displayedColor }} />
            <span>{existingAnnotationId ? 'Unhighlight' : 'Highlight'}</span>
          </button>

          <button
            type="button"
            data-testid="sel-action-note"
            onClick={() => onOpenNote(selection.text, displayedStyle, displayedColor)}
            className="min-h-[46px] px-1 flex flex-col items-center justify-center gap-0.5 bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <StickyNote className="h-3.5 w-3.5 bf-ui-accent" />
            <span>Note</span>
          </button>

          <button
            type="button"
            data-testid="sel-action-dictionary"
            onClick={handleDictionaryLookup}
            className="min-h-[46px] px-1 flex flex-col items-center justify-center gap-0.5 bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <BookOpen className="h-3.5 w-3.5 bf-ui-accent" />
            <span>Define</span>
          </button>

          <button
            type="button"
            data-testid="sel-action-copy"
            onClick={() => {
              onCopy(selection.text);
              onDismiss();
            }}
            className="min-h-[46px] px-1 flex flex-col items-center justify-center gap-0.5 bf-ui-text bf-ui-hover whitespace-nowrap"
          >
            <Copy className="h-3.5 w-3.5 bf-ui-muted" />
            <span>Copy</span>
          </button>

          <button
            type="button"
            data-testid="sel-action-more"
            aria-expanded={showMoreDrawer}
            onClick={() => {
              setShowCustomize(false);
              setShowMoreDrawer((cur) => !cur);
            }}
            className={`min-h-[46px] px-1 flex flex-col items-center justify-center gap-0.5 whitespace-nowrap ${
              showMoreDrawer ? 'bf-ui-accent' : 'rounded-br-2xl bf-ui-text bf-ui-hover'
            }`}
            style={showMoreDrawer ? { backgroundColor: 'var(--ui-primary-soft)' } : undefined}
          >
            {showMoreDrawer ? (
              <ChevronDown className="h-3.5 w-3.5" />
            ) : (
              <MoreHorizontal className="h-3.5 w-3.5 bf-ui-muted" />
            )}
            <span>More</span>
          </button>
        </div>

        {/* Band 3: Organized Secondary Actions Drawer (Instant Open/Close, Zero Delay) */}
        {showMoreDrawer && (
          <div
            ref={morePopoverRef}
            data-testid="selection-more-popover"
            className="flex-1 min-h-0 border-t bf-ui-border p-2 space-y-2 rounded-b-2xl overflow-y-auto"
            style={{ backgroundColor: 'var(--ui-surface-card)' }}
          >
            {showCustomize ? (
              <div className="space-y-2">
                <div className="flex items-center justify-between text-xs font-semibold bf-ui-muted px-0.5">
                  <span>Customize More Actions</span>
                  <button
                    type="button"
                    onClick={() => setShowCustomize(false)}
                    className="inline-flex items-center gap-1 bf-ui-accent hover:underline min-h-[32px] px-1"
                  >
                    <Check className="h-3.5 w-3.5" />
                    Done
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-1.5">
                  {CUSTOMIZABLE_SECONDARY_ITEMS.map((item) => {
                    const checked = enabledActions.includes(item.id);
                    return (
                      <div
                        key={item.id}
                        className="flex items-center justify-between gap-2 rounded-lg border bf-ui-input px-2.5 py-1.5"
                      >
                        <span className="text-[11px] bf-ui-text truncate">{item.label}</span>
                        <UiToggleSwitch
                          checked={checked}
                          ariaLabel={item.label}
                          onChange={() => {
                            const next = checked
                              ? enabledActions.filter((a) => a !== item.id)
                              : [...enabledActions, item.id];
                            onUpdateEnabledActions(next);
                          }}
                        />
                      </div>
                    );
                  })}
                </div>
              </div>
            ) : (
              <>
                {groupedSecondary.reading.length > 0 && (
                  <div className="space-y-1">
                    <div className="text-[11px] font-medium bf-ui-muted px-1">
                      Reading &amp; Tools
                    </div>
                    <div className="grid grid-cols-2 gap-1">
                      {groupedSecondary.reading.map(renderSecondaryItem)}
                    </div>
                  </div>
                )}

                {groupedSecondary.lookup.length > 0 && (
                  <div className="space-y-1 pt-1 border-t bf-ui-border">
                    <div className="text-[11px] font-medium bf-ui-muted px-1">
                      Reference &amp; Language
                    </div>
                    <div className="grid grid-cols-2 gap-1">
                      {groupedSecondary.lookup.map(renderSecondaryItem)}
                    </div>
                  </div>
                )}

                {groupedSecondary.ai.length > 0 && (
                  <div className="space-y-1 pt-1 border-t bf-ui-border">
                    <div className="text-[11px] font-medium bf-ui-muted px-1">
                      Ask AI
                    </div>
                    <div className="grid grid-cols-2 gap-1">
                      {groupedSecondary.ai.map(renderSecondaryItem)}
                    </div>
                  </div>
                )}

                <button
                  type="button"
                  data-testid="customize-context-menu-btn"
                  onClick={() => setShowCustomize(true)}
                  className="w-full min-h-[34px] flex items-center justify-center gap-1.5 rounded-xl border bf-ui-option text-xs font-medium"
                >
                  <Settings2 className="h-3.5 w-3.5 bf-ui-accent" />
                  Customize Menu
                </button>
              </>
            )}
          </div>
        )}
      </div>
    </>
  );
};
