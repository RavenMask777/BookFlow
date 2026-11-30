import React, { useEffect, useState } from 'react';
import { Check, Palette, RotateCcw, Sparkles, X } from 'lucide-react';
import { UiThemeColors, UiThemeConfig, UiThemeStyle } from '../types/bookflow';
import {
  DEFAULT_UI_THEME,
  MATERIAL_UI_PRESETS,
  UI_STYLE_OPTIONS,
  isLightHexColor,
  pickContrastTextColor,
  resolveUiTheme,
} from '../utils/uiThemes';
import { ColorPickerModal } from './ColorPickerModal';
import { UiToggleSwitch } from './UiToggleSwitch';

interface AppThemeModalProps {
  uiTheme: UiThemeConfig;
  onUpdateUiTheme: (next: UiThemeConfig) => void;
  onClose: () => void;
}

const COLOR_SLOTS: Array<{
  key: keyof UiThemeColors;
  label: string;
  hint: string;
}> = [
  { key: 'primary', label: 'Primary & Toggles', hint: 'Switches, sliders, active tabs' },
  { key: 'onPrimary', label: 'Primary Button Text', hint: 'Icons & labels on primary' },
  { key: 'background', label: 'App Background', hint: 'Main library canvas' },
  { key: 'surface', label: 'Drawer & Modals', hint: 'Side panel & bottom sheets' },
  { key: 'surfaceCard', label: 'Cards & Toolbars', hint: 'Grouped setting panels' },
  { key: 'border', label: 'Borders & Dividers', hint: 'Outlines & hairlines' },
  { key: 'text', label: 'Primary Text', hint: 'Headings & labels' },
  { key: 'textMuted', label: 'Muted Text', hint: 'Subtitles & secondary icons' },
];

export const AppThemeModal: React.FC<AppThemeModalProps> = ({
  uiTheme,
  onUpdateUiTheme,
  onClose,
}) => {
  const resolved = resolveUiTheme(uiTheme);
  const [editingSlot, setEditingSlot] = useState<
    null | { key: keyof UiThemeColors; label: string; value: string }
  >(null);
  const [previewSwitchA, setPreviewSwitchA] = useState(true);
  const [previewSwitchB, setPreviewSwitchB] = useState(false);
  const [previewSlider, setPreviewSlider] = useState(65);

  const selectPreset = (presetId: string) => {
    const preset = MATERIAL_UI_PRESETS.find((p) => p.id === presetId);
    if (!preset) return;
    onUpdateUiTheme({
      presetId: preset.id,
      style: resolved.style,
      isLight: preset.isLight,
      colors: { ...preset.colors },
    });
  };

  const selectStyle = (style: UiThemeStyle) => {
    onUpdateUiTheme({
      ...resolved,
      style,
    });
  };

  const updateColorSlot = (key: keyof UiThemeColors, hex: string) => {
    const nextColors: UiThemeColors = {
      ...resolved.colors,
      [key]: hex,
    };
    if (key === 'primary') {
      nextColors.onPrimary = pickContrastTextColor(hex);
    }
    const nextIsLight =
      key === 'background' ? isLightHexColor(hex) : isLightHexColor(nextColors.background);

    onUpdateUiTheme({
      presetId: 'custom',
      style: resolved.style,
      isLight: nextIsLight,
      colors: nextColors,
    });
  };

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !editingSlot) onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [editingSlot, onClose]);

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 backdrop-blur-xs p-3 sm:p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="App Theme & UI Colors"
        data-testid="app-theme-modal"
        className="bf-ui-surface w-full max-w-xl rounded-2xl border overflow-hidden max-h-[90vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="px-4 py-3.5 border-b bf-ui-border flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="h-9 w-9 rounded-xl bf-ui-primary-btn flex items-center justify-center shrink-0">
              <Palette className="h-4.5 w-4.5" />
            </div>
            <div>
              <h2 className="text-sm font-bold bf-ui-text">App Theme &amp; UI Colors</h2>
              <p className="text-[11px] bf-ui-muted">
                Customize Material UI style, palettes, toggles, drawers &amp; surfaces
              </p>
            </div>
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              data-testid="reset-app-theme-btn"
              onClick={() => onUpdateUiTheme({ ...DEFAULT_UI_THEME, colors: { ...DEFAULT_UI_THEME.colors } })}
              className="min-h-[34px] inline-flex items-center gap-1 rounded-lg border bf-ui-border px-2.5 text-[11px] font-medium bf-ui-muted bf-ui-hover transition"
              title="Reset App UI Theme"
            >
              <RotateCcw className="h-3 w-3" />
              Reset to Default
            </button>
            <button
              type="button"
              aria-label="Close app theme settings"
              onClick={onClose}
              className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover transition"
            >
              <X className="h-4 w-4" />
            </button>
          </div>
        </div>

        {/* Scrollable Content */}
        <div className="flex-1 overflow-y-auto p-4 space-y-5">
          {/* Live Interactive Material UI Preview */}
          <div className="bf-ui-card border p-3.5 space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-[10.5px] font-bold uppercase tracking-wider bf-ui-muted flex items-center gap-1.5">
                <Sparkles className="h-3 w-3 bf-ui-accent" />
                Live UI Preview
              </span>
              <span className="text-[11px] font-semibold bf-ui-accent">
                {resolved.presetId === 'custom'
                  ? 'Custom Palette'
                  : MATERIAL_UI_PRESETS.find((p) => p.id === resolved.presetId)?.name || 'Custom'}
              </span>
            </div>

            <div className="rounded-xl border bf-ui-border bf-ui-input p-3 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <label className="flex items-center gap-2 cursor-pointer text-[11.5px] font-medium bf-ui-text whitespace-nowrap shrink-0">
                  <UiToggleSwitch checked={previewSwitchA} onChange={setPreviewSwitchA} />
                  <span>Active Toggle</span>
                </label>
                <label className="flex items-center gap-2 cursor-pointer text-[11.5px] bf-ui-muted whitespace-nowrap shrink-0">
                  <UiToggleSwitch checked={previewSwitchB} onChange={setPreviewSwitchB} />
                  <span>Inactive</span>
                </label>
                <button
                  type="button"
                  onClick={() => setPreviewSwitchA((v) => !v)}
                  className="bf-ui-primary-btn px-2.5 py-1.5 text-[11px] font-semibold shrink-0 whitespace-nowrap"
                >
                  Action
                </button>
              </div>
              <div className="flex items-center gap-3">
                <input
                  type="range"
                  aria-label="Preview slider"
                  min={10}
                  max={100}
                  value={previewSlider}
                  onChange={(e) => setPreviewSlider(Number(e.target.value))}
                  className="flex-1 h-2 cursor-pointer"
                />
                <span className="text-[11px] font-mono tabular-nums bf-ui-accent w-9 text-right">
                  {previewSlider}%
                </span>
              </div>
            </div>
          </div>

          {/* Material UI Style Mode */}
          <div className="space-y-2">
            <span className="text-xs font-semibold bf-ui-text block">Material UI Style</span>
            <div className="grid grid-cols-3 gap-2">
              {UI_STYLE_OPTIONS.map((opt) => {
                const active = resolved.style === opt.id;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    data-testid={`ui-style-${opt.id}`}
                    onClick={() => selectStyle(opt.id)}
                    className={`rounded-xl border p-2.5 text-left transition ${
                      active ? 'bf-ui-option-active' : 'bf-ui-option'
                    }`}
                  >
                    <div className="text-xs font-semibold">{opt.label}</div>
                    <div className="text-[10px] bf-ui-muted mt-0.5 leading-snug">
                      {opt.description}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Material UI Color Palettes */}
          <div className="space-y-2">
            <span className="text-xs font-semibold bf-ui-text block">
              Material Color Palettes
            </span>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-2">
              {MATERIAL_UI_PRESETS.map((preset) => {
                const active = resolved.presetId === preset.id;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    data-testid={`ui-preset-${preset.id}`}
                    onClick={() => selectPreset(preset.id)}
                    className="rounded-xl border p-2.5 text-left transition relative"
                    style={{
                      backgroundColor: preset.colors.surface,
                      borderColor: active ? preset.colors.primary : preset.colors.border,
                      color: preset.colors.text,
                      boxShadow: active ? `0 0 0 1px ${preset.colors.primary}` : undefined,
                    }}
                  >
                    <div className="flex items-center justify-between gap-1 mb-2">
                      <div className="flex items-center gap-1">
                        <span
                          className="h-4 w-4 rounded-full border border-black/20"
                          style={{ backgroundColor: preset.colors.primary }}
                        />
                        <span
                          className="h-4 w-4 rounded-full border border-black/20"
                          style={{ backgroundColor: preset.colors.surfaceCard }}
                        />
                        <span
                          className="h-4 w-4 rounded-full border border-black/20"
                          style={{ backgroundColor: preset.colors.background }}
                        />
                      </div>
                      {active && (
                        <Check
                          className="h-3.5 w-3.5 shrink-0"
                          style={{ color: preset.colors.primary }}
                        />
                      )}
                    </div>
                    <div className="text-[11.5px] font-semibold leading-tight truncate">
                      {preset.name}
                    </div>
                    <div
                      className="text-[10px] truncate mt-0.5"
                      style={{ color: preset.colors.textMuted }}
                    >
                      {preset.isLight ? 'Light' : 'Dark'} · {preset.subtitle}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Individual UI Color Pickers (Every Single Color) */}
          <div className="bf-ui-card border p-3.5 space-y-3">
            <div>
              <h3 className="text-xs font-semibold bf-ui-text">
                Customize Every UI Color
              </h3>
              <p className="text-[11px] bf-ui-muted mt-0.5">
                Tap any color token to change toggles, buttons, drawers, cards, borders, or text.
              </p>
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
              {COLOR_SLOTS.map((slot) => {
                const hex = resolved.colors[slot.key];
                return (
                  <button
                    key={slot.key}
                    type="button"
                    data-testid={`ui-color-slot-${slot.key}`}
                    onClick={() =>
                      setEditingSlot({ key: slot.key, label: slot.label, value: hex })
                    }
                    className="bf-ui-input border px-3 py-2 flex items-center justify-between gap-2.5 text-left bf-ui-hover transition"
                  >
                    <div className="min-w-0">
                      <div className="text-xs font-semibold bf-ui-text truncate">
                        {slot.label}
                      </div>
                      <div className="text-[10px] bf-ui-muted truncate">{slot.hint}</div>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <span className="font-mono text-[10.5px] bf-ui-muted uppercase">
                        {hex}
                      </span>
                      <span
                        className="h-6 w-6 rounded-lg border bf-ui-border shadow-inner"
                        style={{ backgroundColor: hex }}
                      />
                    </div>
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {/* Footer */}
        <div className="px-4 py-3 border-t bf-ui-border flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="bf-ui-primary-btn min-h-[40px] px-5 text-xs font-semibold transition"
          >
            Done
          </button>
        </div>
      </div>

      {editingSlot && (
        <ColorPickerModal
          title={editingSlot.label}
          initialHex={editingSlot.value}
          onApply={(hex) => updateColorSlot(editingSlot.key, hex)}
          onClose={() => setEditingSlot(null)}
        />
      )}
    </div>
  );
};
