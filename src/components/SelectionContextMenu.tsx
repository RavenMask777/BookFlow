import React, { useRef, useState } from 'react';
import {
  BookOpen,
  Check,
  ExternalLink,
  GitFork,
  Globe,
  Languages,
  Replace,
  Settings2,
  Share2,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  ContextMenuActionId,
  HighlightStyle,
  PreferredLookupApp,
} from '../types/bookflow';
import { HIGHLIGHT_SWATCHES } from '../utils/themes';
import { buildExternalLookupUrls } from '../utils/textEngine';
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
}

interface SelectionContextMenuProps {
  selection: SelectionState;
  activeStyle: HighlightStyle;
  activeColor: string;
  preferredLookupApp: PreferredLookupApp;
  enabledActions: ContextMenuActionId[];
  existingAnnotationId?: string | null;
  onChangeStyle: (style: HighlightStyle) => void;
  onChangeColor: (color: string) => void;
  onUpdateExistingHighlight?: (id: string, style: HighlightStyle, color: string) => void;
  onUpdateEnabledActions: (next: ContextMenuActionId[]) => void;
  onSelectionAdjusted: () => void;
  onCopy: (text: string) => void;
  onHighlight: (text: string, style: HighlightStyle, color: string) => void;
  onDeleteHighlight?: (id: string) => void;
  onOpenNote: (text: string, style: HighlightStyle, color: string) => void;
  onOpenReplaceTerm: (text: string) => void;
  onShareQuote: (text: string) => void;
  onDismiss: () => void;
}

const CUSTOMIZE_ACTION_ITEMS: Array<{ id: ContextMenuActionId; label: string }> = [
  { id: 'copy', label: 'Copy' },
  { id: 'highlight', label: 'Highlight' },
  { id: 'note', label: 'Note' },
  { id: 'dict', label: 'Dict.' },
  { id: 'translate', label: 'Translate' },
  { id: 'google', label: 'Google Search' },
  { id: 'wikipedia', label: 'Wikipedia' },
  { id: 'replace', label: 'Names Replacement' },
  { id: 'claude', label: 'Ask Claude' },
  { id: 'chatgpt', label: 'Ask ChatGPT' },
  { id: 'gemini', label: 'Ask Gemini' },
  { id: 'grok', label: 'Ask Grok' },
  { id: 'share', label: 'Share / AI App' },
];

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
  existingAnnotationId,
  onChangeStyle,
  onChangeColor,
  onUpdateExistingHighlight,
  onUpdateEnabledActions,
  onSelectionAdjusted,
  onCopy,
  onHighlight,
  onDeleteHighlight,
  onOpenNote,
  onOpenReplaceTerm,
  onShareQuote,
  onDismiss,
}) => {
  const [showMore, setShowMore] = useState(false);
  const [showCustomize, setShowCustomize] = useState(false);
  const [loupeState, setLoupeState] = useState<{
    x: number;
    y: number;
    snippet: string;
  } | null>(null);
  const draggingHandleRef = useRef<'start' | 'end' | null>(null);

  const isEnabled = (id: ContextMenuActionId) => enabledActions.includes(id);

  const viewportW = typeof window !== 'undefined' ? window.innerWidth : 390;
  const viewportH = typeof window !== 'undefined' ? window.innerHeight : 844;
  const menuWidth = Math.min(328, viewportW - 24);
  const centerX = selection.anchorRect.left + selection.anchorRect.width / 2;
  const clampedLeft = Math.max(12, Math.min(viewportW - menuWidth - 12, centerX - menuWidth / 2));

  const placeAbove = selection.anchorRect.top > 195;
  const estMenuHeight = showCustomize ? 360 : showMore ? 305 : 152;
  const rawTop = placeAbove
    ? selection.anchorRect.top - estMenuHeight - 10
    : selection.anchorRect.bottom + 30;
  const topPos = Math.max(12, Math.min(viewportH - estMenuHeight - 12, rawTop));

  const urls = buildExternalLookupUrls(selection.text);

  const handleStylePick = (nextStyle: HighlightStyle) => {
    onChangeStyle(nextStyle);
    if (existingAnnotationId && onUpdateExistingHighlight) {
      onUpdateExistingHighlight(existingAnnotationId, nextStyle, activeColor);
    }
  };

  const handleColorPick = (nextColor: string) => {
    onChangeColor(nextColor);
    if (existingAnnotationId && onUpdateExistingHighlight) {
      onUpdateExistingHighlight(existingAnnotationId, activeStyle, nextColor);
    }
  };

  const handleDictionaryLookup = async () => {
    if (preferredLookupApp === 'share' && typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share({
          title: `Define: ${selection.text}`,
          text: selection.text,
        });
        onDismiss();
        return;
      } catch {
        // Fallback to web search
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
    const anchor = document.createElement('a');
    anchor.href = targetUrl;
    anchor.target = '_blank';
    anchor.rel = 'noopener noreferrer';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
    onDismiss();
  };

  const handleShareToInstalledApp = async () => {
    if (typeof navigator !== 'undefined' && navigator.share) {
      try {
        await navigator.share({
          title: selection.text,
          text: selection.text,
        });
        onDismiss();
        return;
      } catch {
        // Ignore cancellation
      }
    }
    const anchor = document.createElement('a');
    anchor.href = urls.googleSearch;
    anchor.target = '_blank';
    anchor.rel = 'noopener noreferrer';
    document.body.appendChild(anchor);
    anchor.click();
    document.body.removeChild(anchor);
    onDismiss();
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
        <span className="inline-flex h-6 w-6 items-center justify-center rounded bg-slate-200 text-slate-900 font-serif text-sm font-bold">
          T
        </span>
      ),
    },
    {
      id: 'underline',
      label: 'Underline',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-base font-semibold underline decoration-2 underline-offset-4">
          T
        </span>
      ),
    },
    {
      id: 'strike',
      label: 'Strikethrough',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-base font-semibold line-through decoration-2">
          T
        </span>
      ),
    },
    {
      id: 'wavy',
      label: 'Squiggly underline',
      glyph: (
        <span className="inline-flex items-center justify-center font-serif text-base font-semibold underline decoration-wavy underline-offset-4">
          T
        </span>
      ),
    },
  ];

  const moreLinks = [
    isEnabled('translate') && (
      <a
        key="translate"
        href={urls.googleTranslate}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <Languages className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
        <span className="truncate">Translate</span>
      </a>
    ),
    isEnabled('google') && (
      <a
        key="google"
        href={urls.googleSearch}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <Globe className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
        <span className="truncate">Google Search</span>
      </a>
    ),
    isEnabled('claude') && (
      <a
        key="claude"
        href={urls.claude}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <Sparkles className="h-3.5 w-3.5 text-orange-400 shrink-0" />
        <span className="truncate">Ask Claude</span>
      </a>
    ),
    isEnabled('chatgpt') && (
      <a
        key="chatgpt"
        href={urls.chatgpt}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <ExternalLink className="h-3.5 w-3.5 text-emerald-400 shrink-0" />
        <span className="truncate">Ask ChatGPT</span>
      </a>
    ),
    isEnabled('gemini') && (
      <a
        key="gemini"
        href={urls.gemini}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <Sparkles className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
        <span className="truncate">Ask Gemini</span>
      </a>
    ),
    isEnabled('grok') && (
      <a
        key="grok"
        href={urls.grok}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors"
      >
        <ExternalLink className="h-3.5 w-3.5 bf-ui-muted shrink-0" />
        <span className="truncate">Ask Grok</span>
      </a>
    ),
    isEnabled('replace') && (
      <button
        key="replace"
        type="button"
        onClick={() => onOpenReplaceTerm(selection.text)}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors text-left"
      >
        <Replace className="h-3.5 w-3.5 text-rose-400 shrink-0" />
        <span className="truncate">Names replace</span>
      </button>
    ),
    isEnabled('share') && (
      <button
        key="share"
        type="button"
        onClick={handleShareToInstalledApp}
        className="min-h-[38px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-text bf-ui-hover transition-colors text-left"
      >
        <Share2 className="h-3.5 w-3.5 bf-ui-muted shrink-0" />
        <span className="truncate">Share / AI App</span>
      </button>
    ),
    isEnabled('wikipedia') && (
      <a
        key="wikipedia"
        href={urls.wikipedia}
        target="_blank"
        rel="noopener noreferrer"
        onClick={onDismiss}
        className="col-span-2 min-h-[36px] flex items-center gap-2 rounded-lg px-2.5 bf-ui-muted bf-ui-hover transition-colors"
      >
        <BookOpen className="h-3.5 w-3.5 bf-ui-muted shrink-0" />
        <span className="truncate">Wikipedia: "{selection.text.slice(0, 24)}"</span>
      </a>
    ),
  ].filter(Boolean);

  return (
    <>
      {/* Interactive Draggable Teardrop Selection Handles */}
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

      {/* Floating Circular Magnifying Loupe While Dragging Selection Handles */}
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

      {/* Moon+ Reader 3-Row Floating Selection Context Menu */}
      <div
        role="toolbar"
        aria-label="Text selection menu"
        data-testid="selection-context-menu"
        className="fixed z-50 rounded-xl border bf-ui-surface overflow-hidden"
        style={{
          left: clampedLeft,
          top: topPos,
          width: menuWidth,
        }}
        onPointerDown={(e) => e.stopPropagation()}
        onClick={(e) => e.stopPropagation()}
      >
        {/* Row 1: Style icons + Share Quote Card */}
        <div className="grid grid-cols-5 items-center border-b bf-ui-border px-1.5 py-1">
          {styleOptions.map((opt) => {
            const selected = activeStyle === opt.id;
            return (
              <button
                key={opt.id}
                type="button"
                aria-label={opt.label}
                aria-pressed={selected}
                onClick={() => handleStylePick(opt.id)}
                className={`min-h-[44px] flex items-center justify-center rounded-lg border transition-colors ${
                  selected
                    ? 'bf-ui-option-active'
                    : 'border-transparent bf-ui-muted bf-ui-hover hover:bf-ui-text'
                }`}
              >
                {opt.glyph}
              </button>
            );
          })}
          <button
            type="button"
            aria-label="Share quote card"
            onClick={() => onShareQuote(selection.text)}
            className="min-h-[44px] flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-text transition-colors"
            title="Share Quote Card"
          >
            <GitFork className="h-4 w-4 rotate-180" />
          </button>
        </div>

        {/* Row 2: 5 Highlight Color Swatches (updates saved highlight in-place if selected) */}
        <div className="grid grid-cols-5 items-center gap-2 border-b bf-ui-border px-3 py-2">
          {HIGHLIGHT_SWATCHES.map((swatch) => {
            const isActive = activeColor.toLowerCase() === swatch.hex.toLowerCase();
            return (
              <button
                key={swatch.id}
                type="button"
                aria-label={`Color ${swatch.label}`}
                aria-pressed={isActive}
                onClick={() => handleColorPick(swatch.hex)}
                className="min-h-[36px] flex items-center justify-center rounded-full focus-visible:outline-2"
              >
                <span
                  className={`block h-5 w-11 rounded-full transition-transform ${
                    isActive
                      ? 'scale-105 ring-2'
                      : 'opacity-90 hover:opacity-100'
                  }`}
                  style={{
                    backgroundColor: swatch.hex,
                    boxShadow: isActive ? '0 0 0 2px var(--ui-primary)' : undefined,
                  }}
                />
              </button>
            );
          })}
        </div>

        {/* Row 3: Primary Moon+ Actions (Copy, Highlight/Trash, Note, Dict., More) */}
        <div className="grid grid-cols-5 items-center text-xs font-medium">
          {isEnabled('copy') ? (
            <button
              type="button"
              onClick={() => {
                onCopy(selection.text);
                onDismiss();
              }}
              className="min-h-[44px] flex items-center justify-center bf-ui-text bf-ui-hover transition-colors"
            >
              Copy
            </button>
          ) : (
            <span />
          )}

          {existingAnnotationId && onDeleteHighlight ? (
            <button
              type="button"
              aria-label="Delete highlight"
              onClick={() => {
                onDeleteHighlight(existingAnnotationId);
                onDismiss();
              }}
              className="min-h-[44px] flex items-center justify-center text-rose-400 hover:bg-rose-500/20 transition-colors"
              title="Delete Highlight"
            >
              <Trash2 className="h-4 w-4" />
            </button>
          ) : isEnabled('highlight') ? (
            <button
              type="button"
              onClick={() => {
                onHighlight(selection.text, activeStyle, activeColor);
                onDismiss();
              }}
              className="min-h-[44px] flex items-center justify-center bf-ui-text bf-ui-hover transition-colors"
            >
              Highlight
            </button>
          ) : (
            <span />
          )}

          {isEnabled('note') ? (
            <button
              type="button"
              onClick={() => onOpenNote(selection.text, activeStyle, activeColor)}
              className="min-h-[44px] flex items-center justify-center bf-ui-text bf-ui-hover transition-colors"
            >
              Note
            </button>
          ) : (
            <span />
          )}

          {isEnabled('dict') ? (
            <button
              type="button"
              onClick={handleDictionaryLookup}
              className="min-h-[44px] flex items-center justify-center bf-ui-text bf-ui-hover transition-colors"
            >
              Dict.
            </button>
          ) : (
            <span />
          )}

          <button
            type="button"
            aria-expanded={showMore}
            onClick={() => {
              setShowCustomize(false);
              setShowMore((prev) => !prev);
            }}
            className={`min-h-[44px] flex items-center justify-center transition-colors ${
              showMore ? 'bf-ui-option-active bf-ui-accent' : 'bf-ui-text bf-ui-hover'
            }`}
          >
            More
          </button>
        </div>

        {/* Expandable More Actions + Customize Checklist */}
        {showMore && (
          <div className="border-t bf-ui-border bf-ui-card p-1.5 space-y-1.5 text-xs rounded-none">
            {showCustomize ? (
              <div className="p-1.5 space-y-2 max-h-48 overflow-y-auto">
                <div className="flex items-center justify-between text-[11px] font-semibold bf-ui-muted">
                  <span>Customize Context Menu</span>
                  <button
                    type="button"
                    onClick={() => setShowCustomize(false)}
                    className="inline-flex items-center gap-1 bf-ui-accent hover:underline"
                  >
                    <Check className="h-3 w-3" />
                    Done
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-1">
                  {CUSTOMIZE_ACTION_ITEMS.map((item) => {
                    const checked = isEnabled(item.id);
                    return (
                      <div
                        key={item.id}
                        className="flex items-center justify-between gap-2 rounded-lg border bf-ui-input px-2 py-1.5"
                      >
                        <span className="text-[11px] bf-ui-text truncate">{item.label}</span>
                        <UiToggleSwitch
                          checked={checked}
                          ariaLabel={item.label}
                          onChange={() => {
                            const next = checked
                              ? enabledActions.filter((a) => a !== item.id)
                              : [...enabledActions, item.id];
                            onUpdateEnabledActions(next.length > 0 ? next : ['copy']);
                          }}
                        />
                      </div>
                    );
                  })}
                </div>
              </div>
            ) : (
              <>
                <div className="grid grid-cols-2 gap-1">{moreLinks}</div>
                <button
                  type="button"
                  onClick={() => setShowCustomize(true)}
                  className="w-full min-h-[34px] flex items-center justify-center gap-1.5 rounded-lg border bf-ui-option text-[11px] font-medium transition"
                >
                  <Settings2 className="h-3.5 w-3.5 bf-ui-accent" />
                  Customize...
                </button>
              </>
            )}
          </div>
        )}
      </div>
    </>
  );
};
