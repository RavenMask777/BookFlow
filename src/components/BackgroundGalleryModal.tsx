import React, { useRef } from 'react';
import { Check, ImagePlus, X } from 'lucide-react';
import { TextureMode } from '../types/bookflow';
import { BACKGROUND_TEXTURE_PRESETS, isSafeImageUrl } from '../utils/readerFeatures';

interface BackgroundGalleryModalProps {
  bgColor: string;
  textColor: string;
  texture: TextureMode;
  customBgImage?: string;
  opacity: number;
  blur: number;
  onUpdateBackground: (patch: {
    texture?: TextureMode;
    customBgImage?: string;
    opacity?: number;
    blur?: number;
  }) => void;
  onClose: () => void;
}

export const BackgroundGalleryModal: React.FC<BackgroundGalleryModalProps> = ({
  bgColor,
  textColor,
  texture,
  customBgImage,
  opacity,
  blur,
  onUpdateBackground,
  onClose,
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file || !file.type.startsWith('image/') || file.size > 8 * 1024 * 1024) {
      e.target.value = '';
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string' && isSafeImageUrl(reader.result)) {
        onUpdateBackground({ texture: 'custom', customBgImage: reader.result });
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  return (
    <div
      className="fixed inset-0 z-[60] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Background Image and Transparency"
        data-testid="background-gallery-modal"
        className="w-full max-w-md rounded-2xl border border-slate-700/80 bg-[#181B24] text-slate-100 shadow-2xl overflow-hidden max-h-[88vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b border-slate-800">
          <h3 className="text-sm font-semibold">Background Image & Texture</h3>
          <button
            type="button"
            aria-label="Close background gallery"
            onClick={onClose}
            className="h-8 w-8 flex items-center justify-center rounded-lg text-slate-400 hover:bg-slate-800 hover:text-white"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="overflow-y-auto p-4 space-y-4">
          {/* Live Preview Card */}
          <div
            className="relative h-28 rounded-xl border border-slate-700 overflow-hidden p-4 flex items-center"
            style={{ backgroundColor: bgColor, color: textColor }}
          >
            {(texture !== 'none' || isSafeImageUrl(customBgImage)) && opacity > 0 && (
              <div
                aria-hidden="true"
                className={`absolute inset-0 ${
                  isSafeImageUrl(customBgImage)
                    ? 'bg-cover bg-center'
                    : texture === 'starry'
                      ? 'bf-texture-starry'
                      : 'bf-texture-paper'
                }`}
                style={{
                  opacity,
                  filter: blur > 0 ? `blur(${blur}px)` : undefined,
                  backgroundImage: isSafeImageUrl(customBgImage) ? `url(${customBgImage})` : undefined,
                }}
              />
            )}
            <p className="relative z-10 text-xs leading-relaxed font-serif">
              "A large rose-tree stood near the entrance of the garden; the roses growing on it were white..."
            </p>
          </div>

          {/* Preset Textures & Gallery */}
          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium text-slate-400">Built-in Paper & Patterns</span>
              <button
                type="button"
                onClick={() => fileInputRef.current?.click()}
                className="inline-flex items-center gap-1.5 text-xs font-medium text-sky-400 hover:underline"
              >
                <ImagePlus className="h-3.5 w-3.5" />
                Select Local Image
              </button>
              <input
                ref={fileInputRef}
                type="file"
                accept="image/*"
                onChange={handleUpload}
                className="hidden"
              />
            </div>

            <div className="grid grid-cols-3 gap-2">
              {BACKGROUND_TEXTURE_PRESETS.map((preset) => {
                const isSelected =
                  preset.textureMode === 'custom'
                    ? texture === 'custom' && customBgImage === preset.dataUrl
                    : texture === preset.textureMode && !customBgImage;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() =>
                      onUpdateBackground({
                        texture: preset.textureMode,
                        customBgImage: preset.dataUrl,
                      })
                    }
                    className={`rounded-xl border p-1.5 text-left transition ${
                      isSelected
                        ? 'border-sky-400 ring-1 ring-sky-400 bg-sky-500/10'
                        : 'border-slate-800 bg-[#11141C] hover:border-slate-700'
                    }`}
                  >
                    <div
                      className={`h-11 w-full rounded-lg border border-black/20 ${
                        preset.textureMode === 'starry'
                          ? 'bf-texture-starry'
                          : preset.textureMode === 'paper'
                            ? 'bf-texture-paper'
                            : 'bg-cover bg-center'
                      }`}
                      style={{
                        backgroundColor: preset.previewBg,
                        backgroundImage: preset.dataUrl ? `url(${preset.dataUrl})` : undefined,
                      }}
                    />
                    <div className="mt-1 flex items-center justify-between gap-1">
                      <span className="text-[11px] font-medium text-slate-200 truncate">
                        {preset.label}
                      </span>
                      {isSelected && <Check className="h-3 w-3 text-sky-400 shrink-0" />}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Transparency & Blur Sliders */}
          <div className="rounded-xl border border-slate-800 bg-[#11141C] p-3 space-y-3">
            <label className="space-y-1 block">
              <div className="flex items-center justify-between text-xs text-slate-300">
                <span>Transparency</span>
                <span className="font-mono text-sky-400 tabular-nums">
                  {Math.round(opacity * 100)}%
                </span>
              </div>
              <input
                type="range"
                min={0}
                max={1}
                step={0.05}
                value={opacity}
                onChange={(e) => onUpdateBackground({ opacity: Number(e.target.value) })}
                className="w-full accent-sky-400 h-2 cursor-pointer"
              />
            </label>

            <label className="space-y-1 block">
              <div className="flex items-center justify-between text-xs text-slate-300">
                <span>Blur</span>
                <span className="font-mono text-sky-400 tabular-nums">{blur}px</span>
              </div>
              <input
                type="range"
                min={0}
                max={16}
                step={1}
                value={blur}
                onChange={(e) => onUpdateBackground({ blur: Number(e.target.value) })}
                className="w-full accent-sky-400 h-2 cursor-pointer"
              />
            </label>
          </div>
        </div>

        <div className="px-4 py-3 border-t border-slate-800 bg-[#10131B] flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] px-5 rounded-xl bg-sky-500 text-xs font-semibold text-slate-950 hover:bg-sky-400"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
