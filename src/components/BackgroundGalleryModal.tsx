import React, { useEffect, useRef, useState } from 'react';
import { Check, ImagePlus, Trash2, X } from 'lucide-react';
import { TextureMode } from '../types/bookflow';
import {
  BACKGROUND_TEXTURE_PRESETS,
  isSafeImageUrl,
  isTiledTexturePreset,
  toggleBackgroundPreset,
} from '../utils/readerFeatures';

interface BackgroundGalleryModalProps {
  bgColor: string;
  textColor: string;
  texture: TextureMode;
  customBgImage?: string;
  opacity: number;
  blur: number;
  applyBgToLibrary: boolean;
  onToggleApplyBgToLibrary: (value: boolean) => void;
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
  applyBgToLibrary,
  onToggleApplyBgToLibrary,
  onUpdateBackground,
  onClose,
}) => {
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [uploadError, setUploadError] = useState<string | null>(null);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const handleUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    setUploadError(null);
    if (!file) return;
    if (!file.type.startsWith('image/') || file.size > 8 * 1024 * 1024) {
      setUploadError('Please select a valid image file under 8 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string' && isSafeImageUrl(reader.result)) {
        onUpdateBackground({
          texture: 'custom',
          customBgImage: reader.result,
          opacity: opacity <= 0.05 ? 0.9 : opacity,
        });
      } else {
        setUploadError('Unsupported or invalid image file.');
      }
    };
    reader.readAsDataURL(file);
  };

  const hasCustomImage = isSafeImageUrl(customBgImage);
  const customIsTiled = isTiledTexturePreset(customBgImage);
  const previewVisible = (texture !== 'none' || hasCustomImage) && opacity > 0;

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
        className="w-full max-w-md rounded-2xl border bf-ui-surface overflow-hidden max-h-[88vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-center justify-between px-4 py-3 border-b bf-ui-border">
          <h3 className="text-sm font-semibold bf-ui-text">Background Image &amp; Texture</h3>
          <button
            type="button"
            aria-label="Close background gallery"
            onClick={onClose}
            className="h-8 w-8 flex items-center justify-center rounded-lg bf-ui-muted bf-ui-hover hover:bf-ui-text"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="overflow-y-auto p-4 space-y-4">
          {/* Live Preview Card */}
          <div
            className="relative h-28 rounded-xl border bf-ui-border overflow-hidden p-4 flex items-center"
            style={{ backgroundColor: bgColor, color: textColor }}
          >
            {previewVisible && (
              <div
                aria-hidden="true"
                className={`absolute inset-0 ${
                  hasCustomImage
                    ? customIsTiled
                      ? 'bg-repeat'
                      : 'bg-cover bg-center'
                    : texture === 'starry'
                      ? 'bf-texture-starry'
                      : 'bf-texture-paper'
                }`}
                style={{
                  opacity,
                  filter: blur > 0 ? `blur(${blur}px)` : undefined,
                  backgroundImage: hasCustomImage ? `url("${customBgImage}")` : undefined,
                }}
              />
            )}
            <p className="relative z-10 text-xs leading-relaxed font-serif">
              "A large rose-tree stood near the entrance of the garden; the roses growing on it were white..."
            </p>
          </div>

          {/* Apply Scope: Reader vs Library & Reader */}
          <div className="flex items-center justify-between rounded-xl border bf-ui-card px-3 py-2">
            <span className="text-xs font-medium bf-ui-text">Apply Background To</span>
            <div className="grid grid-cols-2 rounded-lg bf-ui-input p-0.5 border">
              <button
                type="button"
                onClick={() => onToggleApplyBgToLibrary(true)}
                className={`px-3 py-1 rounded-md text-xs font-semibold transition ${
                  applyBgToLibrary ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:bf-ui-text'
                }`}
              >
                Library
              </button>
              <button
                type="button"
                onClick={() => onToggleApplyBgToLibrary(false)}
                className={`px-3 py-1 rounded-md text-xs font-semibold transition ${
                  !applyBgToLibrary ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:bf-ui-text'
                }`}
              >
                Reader
              </button>
            </div>
          </div>

          {/* Preset Textures & Gallery */}
          <div className="space-y-2">
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium bf-ui-muted">Built-in Paper &amp; Patterns</span>
              <div className="flex items-center gap-2">
                {hasCustomImage && !customIsTiled && (
                  <button
                    type="button"
                    onClick={() =>
                      onUpdateBackground({
                        texture: 'none',
                        customBgImage: undefined,
                        opacity: 0,
                      })
                    }
                    className="inline-flex items-center gap-1 text-xs font-medium text-rose-400 hover:underline"
                  >
                    <Trash2 className="h-3 w-3" />
                    Clear
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  className="inline-flex items-center gap-1.5 text-xs font-medium bf-ui-accent hover:underline"
                >
                  <ImagePlus className="h-3.5 w-3.5" />
                  Select Local Image
                </button>
              </div>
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
                    : texture === preset.textureMode && !hasCustomImage;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    data-testid={`bg-preset-${preset.id}`}
                    aria-pressed={isSelected}
                    onClick={(e) => {
                      e.currentTarget.blur();
                      onUpdateBackground(
                        toggleBackgroundPreset(
                          { texture, customBgImage, opacity },
                          preset
                        )
                      );
                    }}
                    className={`rounded-xl border p-1.5 text-left transition ${
                      isSelected ? 'bf-ui-option-active' : 'bf-ui-option'
                    }`}
                  >
                    <div
                      className={`h-11 w-full rounded-lg border border-black/20 ${
                        preset.textureMode === 'starry'
                          ? 'bf-texture-starry'
                          : preset.textureMode === 'paper'
                            ? 'bf-texture-paper'
                            : preset.isTiled
                              ? 'bg-repeat'
                              : 'bg-cover bg-center'
                      }`}
                      style={{
                        backgroundColor: preset.previewBg,
                        backgroundImage: preset.dataUrl ? `url("${preset.dataUrl}")` : undefined,
                      }}
                    />
                    <div className="mt-1 flex items-center justify-between gap-1">
                      <span
                        className={`text-[11px] truncate ${
                          isSelected ? 'font-semibold bf-ui-text' : 'font-medium bf-ui-muted'
                        }`}
                      >
                        {preset.label}
                      </span>
                      {isSelected && <Check className="h-3 w-3 bf-ui-accent shrink-0" />}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {uploadError && (
            <p role="alert" className="text-xs font-medium text-rose-500 px-1">
              {uploadError}
            </p>
          )}

          {/* Transparency & Blur Sliders */}
          <div className="rounded-xl border bf-ui-card p-3 space-y-3">
            <label className="space-y-1 block">
              <div className="flex items-center justify-between text-xs bf-ui-muted">
                <span>Transparency</span>
                <span className="font-mono bf-ui-accent tabular-nums">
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
                className="w-full h-2 cursor-pointer"
              />
            </label>

            <label className="space-y-1 block">
              <div className="flex items-center justify-between text-xs bf-ui-muted">
                <span>Blur</span>
                <span className="font-mono bf-ui-accent tabular-nums">{blur}px</span>
              </div>
              <input
                type="range"
                min={0}
                max={16}
                step={1}
                value={blur}
                onChange={(e) => onUpdateBackground({ blur: Number(e.target.value) })}
                className="w-full h-2 cursor-pointer"
              />
            </label>
          </div>
        </div>

        <div className="px-4 py-3 border-t bf-ui-border bf-ui-card rounded-none flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="min-h-[38px] px-5 bf-ui-primary-btn text-xs font-semibold transition"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
