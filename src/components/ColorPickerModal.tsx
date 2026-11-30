import React, { useEffect, useRef, useState } from 'react';
import { Check, X } from 'lucide-react';
import { hexToRgb, hsvToRgb, rgbToHex, rgbToHsv } from '../utils/readerFeatures';

interface ColorPickerModalProps {
  title: string;
  initialHex: string;
  onApply: (hex: string) => void;
  onClose: () => void;
}

const QUICK_PALETTE = [
  '#000000',
  '#07080B',
  '#161922',
  '#1E293B',
  '#2C241B',
  '#3B2F23',
  '#FAFAFA',
  '#F3EAD7',
  '#EAE1CE',
  '#DCE6DC',
  '#D6DAE2',
  '#38BDF8',
  '#A5C48D',
  '#F59E0B',
  '#D8A2C5',
  '#EF4444',
];

export const ColorPickerModal: React.FC<ColorPickerModalProps> = ({
  title,
  initialHex,
  onApply,
  onClose,
}) => {
  const wheelCanvasRef = useRef<HTMLCanvasElement>(null);
  const startRgb = hexToRgb(initialHex);
  const startHsv = rgbToHsv(startRgb.r, startRgb.g, startRgb.b);

  const [hue, setHue] = useState(startHsv.h);
  const [sat, setSat] = useState(startHsv.s);
  const [val, setVal] = useState(startHsv.v);
  const [rgb, setRgb] = useState(startRgb);
  const [hexInput, setHexInput] = useState(initialHex.toUpperCase());

  const draggingRef = useRef(false);

  const syncFromHsv = (h: number, s: number, v: number) => {
    setHue(h);
    setSat(s);
    setVal(v);
    const nextRgb = hsvToRgb(h, s, v);
    setRgb(nextRgb);
    setHexInput(rgbToHex(nextRgb.r, nextRgb.g, nextRgb.b));
  };

  const syncFromRgb = (r: number, g: number, b: number) => {
    const nextRgb = { r, g, b };
    setRgb(nextRgb);
    setHexInput(rgbToHex(r, g, b));
    const nextHsv = rgbToHsv(r, g, b);
    setHue(nextHsv.h);
    setSat(nextHsv.s);
    setVal(nextHsv.v);
  };

  // Draw HSV color wheel onto canvas whenever brightness value changes
  useEffect(() => {
    const canvas = wheelCanvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    const size = canvas.width;
    const radius = size / 2;
    const img = ctx.createImageData(size, size);
    const data = img.data;

    for (let y = 0; y < size; y++) {
      for (let x = 0; x < size; x++) {
        const dx = x - radius;
        const dy = y - radius;
        const dist = Math.sqrt(dx * dx + dy * dy);
        const idx = (y * size + x) * 4;
        if (dist <= radius) {
          const angle = ((Math.atan2(dy, dx) * 180) / Math.PI + 360) % 360;
          const s = Math.min(1, dist / radius);
          const c = hsvToRgb(angle, s, val);
          data[idx] = c.r;
          data[idx + 1] = c.g;
          data[idx + 2] = c.b;
          data[idx + 3] = 255;
        } else {
          data[idx + 3] = 0;
        }
      }
    }
    ctx.putImageData(img, 0, 0);
  }, [val]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const pickWheelAt = (clientX: number, clientY: number) => {
    const canvas = wheelCanvasRef.current;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const dx = clientX - cx;
    const dy = clientY - cy;
    const radius = rect.width / 2;
    const dist = Math.min(radius, Math.sqrt(dx * dx + dy * dy));
    const nextHue = ((Math.atan2(dy, dx) * 180) / Math.PI + 360) % 360;
    const nextSat = Math.min(1, dist / Math.max(1, radius));
    syncFromHsv(nextHue, nextSat, val);
  };

  const markerAngleRad = (hue * Math.PI) / 180;
  const markerR = sat * 78;
  const markerX = 88 + Math.cos(markerAngleRad) * markerR;
  const markerY = 88 + Math.sin(markerAngleRad) * markerR;

  const currentHex = rgbToHex(rgb.r, rgb.g, rgb.b);

  return (
    <div
      className="fixed inset-0 z-[60] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={title}
        data-testid="color-picker-modal"
        className="w-full max-w-sm rounded-2xl border bf-ui-surface overflow-hidden"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b bf-ui-border">
          <h3 className="text-sm font-semibold bf-ui-text">{title}</h3>
          <button
            type="button"
            aria-label="Close color picker"
            onClick={onClose}
            className="h-8 w-8 flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-text"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="p-4 space-y-4">
          {/* Interactive Color Wheel + Preview Swatch */}
          <div className="flex items-center justify-center gap-4">
            <div className="relative w-[176px] h-[176px] shrink-0">
              <canvas
                ref={wheelCanvasRef}
                width={176}
                height={176}
                onPointerDown={(e) => {
                  draggingRef.current = true;
                  e.currentTarget.setPointerCapture(e.pointerId);
                  pickWheelAt(e.clientX, e.clientY);
                }}
                onPointerMove={(e) => {
                  if (draggingRef.current) pickWheelAt(e.clientX, e.clientY);
                }}
                onPointerUp={() => {
                  draggingRef.current = false;
                }}
                className="w-full h-full rounded-full cursor-crosshair touch-none"
              />
              <div
                aria-hidden="true"
                className="pointer-events-none absolute h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-white shadow-md"
                style={{ left: markerX, top: markerY, backgroundColor: currentHex }}
              />
            </div>

            <div className="flex flex-col gap-2 flex-1">
              <div
                className="h-14 w-full rounded-xl border bf-ui-border shadow-inner"
                style={{ backgroundColor: currentHex }}
              />
              <input
                type="text"
                aria-label="Hex color code"
                value={hexInput}
                onChange={(e) => {
                  const raw = e.target.value;
                  setHexInput(raw);
                  if (/^#[0-9A-Fa-f]{6}$/.test(raw)) {
                    const parsed = hexToRgb(raw);
                    syncFromRgb(parsed.r, parsed.g, parsed.b);
                  }
                }}
                className="w-full rounded-lg border bf-ui-input px-2.5 py-1.5 font-mono text-xs uppercase focus:outline-none"
              />
            </div>
          </div>

          {/* Brightness (Value) + R / G / B Sliders */}
          <div className="space-y-2 text-xs">
            <label className="flex items-center gap-2">
              <span className="w-10 bf-ui-muted">Light</span>
              <input
                type="range"
                min={0.05}
                max={1}
                step={0.02}
                value={val}
                onChange={(e) => syncFromHsv(hue, sat, Number(e.target.value))}
                className="flex-1 h-2 cursor-pointer"
              />
              <span className="w-9 text-right font-mono tabular-nums bf-ui-text">{Math.round(val * 100)}%</span>
            </label>
            <label className="flex items-center gap-2">
              <span className="w-10 text-rose-400 font-semibold">R</span>
              <input
                type="range"
                min={0}
                max={255}
                value={rgb.r}
                onChange={(e) => syncFromRgb(Number(e.target.value), rgb.g, rgb.b)}
                className="flex-1 accent-rose-400 h-2 cursor-pointer"
              />
              <span className="w-9 text-right font-mono tabular-nums">{rgb.r}</span>
            </label>
            <label className="flex items-center gap-2">
              <span className="w-10 text-emerald-400 font-semibold">G</span>
              <input
                type="range"
                min={0}
                max={255}
                value={rgb.g}
                onChange={(e) => syncFromRgb(rgb.r, Number(e.target.value), rgb.b)}
                className="flex-1 accent-emerald-400 h-2 cursor-pointer"
              />
              <span className="w-9 text-right font-mono tabular-nums">{rgb.g}</span>
            </label>
            <label className="flex items-center gap-2">
              <span className="w-10 text-sky-400 font-semibold">B</span>
              <input
                type="range"
                min={0}
                max={255}
                value={rgb.b}
                onChange={(e) => syncFromRgb(rgb.r, rgb.g, Number(e.target.value))}
                className="flex-1 accent-sky-400 h-2 cursor-pointer"
              />
              <span className="w-9 text-right font-mono tabular-nums">{rgb.b}</span>
            </label>
          </div>

          {/* Preset Swatches */}
          <div className="grid grid-cols-8 gap-1.5">
            {QUICK_PALETTE.map((swatch) => (
              <button
                key={swatch}
                type="button"
                aria-label={`Select color ${swatch}`}
                onClick={() => {
                  const parsed = hexToRgb(swatch);
                  syncFromRgb(parsed.r, parsed.g, parsed.b);
                }}
                className={`h-7 rounded-lg border transition ${
                  currentHex === swatch ? 'scale-105 ring-2' : 'bf-ui-border'
                }`}
                style={{
                  backgroundColor: swatch,
                  borderColor: currentHex === swatch ? 'var(--ui-primary)' : undefined,
                  boxShadow: currentHex === swatch ? '0 0 0 1px var(--ui-primary)' : undefined,
                }}
              />
            ))}
          </div>
        </div>

        <div className="px-4 py-3 border-t bf-ui-border bf-ui-card rounded-none flex items-center justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] px-4 rounded-xl border bf-ui-option text-xs font-medium transition"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={() => {
              onApply(currentHex);
              onClose();
            }}
            className="min-h-[38px] inline-flex items-center gap-1.5 px-4 bf-ui-primary-btn text-xs font-semibold transition"
          >
            <Check className="h-3.5 w-3.5" />
            OK
          </button>
        </div>
      </div>
    </div>
  );
};
