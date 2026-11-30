import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  AlignCenter,
  AlignJustify,
  AlignLeft,
  BookOpen,
  Check,
  Eye,
  FileUp,
  Grid3X3,
  Image as ImageIcon,
  Minus,
  Palette,
  PanelBottom,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  Trash2,
  Type,
  Upload,
  X,
} from 'lucide-react';
import {
  PageAnimation,
  PreferredLookupApp,
  ReaderSettings,
  ReaderTheme,
  ReadingMode,
  ReadingRulerStyle,
  StatusBarTapAction,
  TapZoneAction,
  TextAlignMode,
  TextureMode,
} from '../types/bookflow';
import {
  DEFAULT_READER_SETTINGS,
  PRESET_THEMES,
  resolveActiveTheme,
} from '../utils/themes';
import { resetTypographyToEpubOriginal } from '../utils/uiThemes';
import {
  DeviceFontEntry,
  enumerateDeviceFonts,
  supportsLocalFontAccessApi,
} from '../utils/deviceFonts';
import {
  BACKGROUND_TEXTURE_PRESETS,
  isSafeImageUrl,
  isTiledTexturePreset,
  isValidFontBinary,
  toggleBackgroundPreset,
  toggleFontFamily,
  toggleTextAlign,
} from '../utils/readerFeatures';
import { ColorPickerModal } from './ColorPickerModal';
import { BackgroundGalleryModal } from './BackgroundGalleryModal';
import { UiToggleSwitch } from './UiToggleSwitch';

export type SettingsTabId = 'visual' | 'theme' | 'statusbar' | 'focus' | 'control';

interface ReaderSettingsSheetProps {
  settings: ReaderSettings;
  bookEpubFonts?: string[];
  initialTab?: SettingsTabId;
  onUpdate: (next: ReaderSettings) => void;
  onClose: () => void;
}

const PAGE_ANIM_CARDS: Array<{
  id: PageAnimation;
  title: string;
  sub: string;
  previewType: 'curl' | 'slide' | 'cover' | 'shift' | 'fade' | 'instant';
}> = [
  { id: 'curl', title: 'Apple Curl', sub: 'Real page peel', previewType: 'curl' },
  { id: 'slide', title: 'Book Slide', sub: 'Smooth glide', previewType: 'slide' },
  { id: 'cover', title: 'Cover', sub: 'Layered sheet', previewType: 'cover' },
  { id: 'shift', title: 'Shift', sub: 'Depth zoom', previewType: 'shift' },
  { id: 'fade', title: 'Fade', sub: 'Soft dissolve', previewType: 'fade' },
  { id: 'instant', title: 'None', sub: 'Instant snap', previewType: 'instant' },
];

const TAP_ZONE_LABELS: Record<TapZoneAction, string> = {
  default: 'Whole Screen',
  none: 'None',
  nextPage: 'Next Page',
  prevPage: 'Prev Page',
  toggleChrome: 'Menu Bar',
  nextChapter: 'Next Ch.',
  prevChapter: 'Prev Ch.',
  bookmarks: 'Bookmark',
  toc: 'Contents',
  options: 'Options',
  tts: 'Speak TTS',
};

const TAP_ZONE_LIST: TapZoneAction[] = [
  'default',
  'nextPage',
  'prevPage',
  'toggleChrome',
  'nextChapter',
  'prevChapter',
  'bookmarks',
  'toc',
  'options',
  'tts',
  'none',
];

export const ReaderSettingsSheet: React.FC<ReaderSettingsSheetProps> = ({
  settings,
  bookEpubFonts = [],
  initialTab = 'visual',
  onUpdate,
  onClose,
}) => {
  const [activeTab, setActiveTab] = useState<SettingsTabId>(initialTab);
  const [colorModalTarget, setColorModalTarget] = useState<
    null | { key: 'bgColor' | 'textColor' | 'accentColor' | 'footerColor'; label: string; value: string }
  >(null);
  const [showBgGalleryModal, setShowBgGalleryModal] = useState(false);

  const activeTheme = resolveActiveTheme(settings);

  const [customName, setCustomName] = useState('My Custom Theme');
  const [draftBg, setDraftBg] = useState(activeTheme.bgColor);
  const [draftText, setDraftText] = useState(activeTheme.textColor);
  const [draftAccent, setDraftAccent] = useState(activeTheme.accentColor);
  const [draftFooter, setDraftFooter] = useState(activeTheme.footerColor);
  const [draftTexture, setDraftTexture] = useState<TextureMode>(activeTheme.texture);
  const [draftCustomBgImg, setDraftCustomBgImg] = useState<string | undefined>(
    activeTheme.customBgImage
  );

  const [deviceFonts, setDeviceFonts] = useState<DeviceFontEntry[]>([]);
  const [fontSearch, setFontSearch] = useState('');
  const [isScanningFonts, setIsScanningFonts] = useState(false);
  const [isFontDragging, setIsFontDragging] = useState(false);
  const [fontUploadError, setFontUploadError] = useState<string | null>(null);
  const [bgUploadError, setBgUploadError] = useState<string | null>(null);

  const fontFileInputRef = useRef<HTMLInputElement>(null);
  const bgImgInputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    setDraftBg(activeTheme.bgColor);
    setDraftText(activeTheme.textColor);
    setDraftAccent(activeTheme.accentColor);
    setDraftFooter(activeTheme.footerColor);
    setDraftTexture(activeTheme.texture);
    setDraftCustomBgImg(activeTheme.customBgImage);
  }, [
    activeTheme.id,
    activeTheme.bgColor,
    activeTheme.textColor,
    activeTheme.accentColor,
    activeTheme.footerColor,
    activeTheme.texture,
    activeTheme.customBgImage,
  ]);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      const list = await enumerateDeviceFonts(bookEpubFonts);
      if (!cancelled) {
        setDeviceFonts(list);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [bookEpubFonts]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !colorModalTarget && !showBgGalleryModal) {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [colorModalTarget, showBgGalleryModal, onClose]);

  const handleScanSystemFonts = async () => {
    setIsScanningFonts(true);
    try {
      const list = await enumerateDeviceFonts(bookEpubFonts);
      setDeviceFonts(list);
    } finally {
      setIsScanningFonts(false);
    }
  };

  const filteredDeviceFonts = useMemo(() => {
    const q = fontSearch.trim().toLowerCase();
    if (!q) return deviceFonts;
    return deviceFonts.filter((entry) => entry.family.toLowerCase().includes(q));
  }, [deviceFonts, fontSearch]);

  const allThemes = [...PRESET_THEMES, ...settings.customThemes];

  const selectTheme = (theme: ReaderTheme) => {
    setDraftBg(theme.bgColor);
    setDraftText(theme.textColor);
    setDraftAccent(theme.accentColor);
    setDraftFooter(theme.footerColor);
    setDraftTexture(theme.texture);
    setDraftCustomBgImg(theme.customBgImage);
    onUpdate({
      ...settings,
      themeId: theme.id,
      backgroundTextureOpacity: theme.textureOpacity ?? 0.85,
    });
  };

  const applyLiveCustomColors = (
    patch: Partial<{
      bgColor: string;
      textColor: string;
      accentColor: string;
      footerColor: string;
      texture: TextureMode;
      customBgImage?: string;
      textureOpacity: number;
      textureBlur: number;
    }>
  ) => {
    const nextBg = patch.bgColor ?? draftBg;
    const nextText = patch.textColor ?? draftText;
    const nextAccent = patch.accentColor ?? draftAccent;
    const nextFooter = patch.footerColor ?? draftFooter;
    const nextTexture = patch.texture ?? draftTexture;
    const nextCustomImg =
      'customBgImage' in patch ? patch.customBgImage : draftCustomBgImg;

    const autoOpacity =
      typeof patch.textureOpacity === 'number'
        ? patch.textureOpacity
        : nextTexture === 'none' && !isSafeImageUrl(nextCustomImg)
          ? 0
          : settings.backgroundTextureOpacity <= 0.05
            ? 0.85
            : settings.backgroundTextureOpacity;

    const nextBlur =
      typeof patch.textureBlur === 'number' ? patch.textureBlur : settings.backgroundTextureBlur;

    setDraftBg(nextBg);
    setDraftText(nextText);
    setDraftAccent(nextAccent);
    setDraftFooter(nextFooter);
    setDraftTexture(nextTexture);
    setDraftCustomBgImg(nextCustomImg);

    const hex = nextBg.replace('#', '');
    const r = parseInt(hex.slice(0, 2) || '10', 16);
    const g = parseInt(hex.slice(2, 4) || '10', 16);
    const b = parseInt(hex.slice(4, 6) || '14', 16);
    const isDark = 0.299 * r + 0.587 * g + 0.114 * b < 140;

    const liveCustomId = 'custom-live';
    const liveTheme: ReaderTheme = {
      id: liveCustomId,
      name: 'Custom Live',
      isDark,
      bgColor: nextBg,
      textColor: nextText,
      accentColor: nextAccent,
      footerColor: nextFooter,
      surfaceColor: isDark ? '#151821' : '#FFFFFF',
      borderColor: isDark ? '#2A2F3D' : '#E2E8F0',
      texture: nextTexture,
      textureOpacity: autoOpacity,
      customBgImage: nextCustomImg,
      isCustom: true,
    };

    const filtered = settings.customThemes.filter((t) => t.id !== liveCustomId);
    onUpdate({
      ...settings,
      themeId: liveCustomId,
      backgroundTextureOpacity: autoOpacity,
      backgroundTextureBlur: nextBlur,
      customThemes: [...filtered, liveTheme],
    });
  };

  const saveNamedCustomPreset = () => {
    const cleanName = customName.trim() || 'Custom Preset';
    const hex = draftBg.replace('#', '');
    const r = parseInt(hex.slice(0, 2) || '10', 16);
    const g = parseInt(hex.slice(2, 4) || '10', 16);
    const b = parseInt(hex.slice(4, 6) || '14', 16);
    const isDark = 0.299 * r + 0.587 * g + 0.114 * b < 140;

    const newId = `custom_${Date.now()}`;
    const newPreset: ReaderTheme = {
      id: newId,
      name: cleanName,
      isDark,
      bgColor: draftBg,
      textColor: draftText,
      accentColor: draftAccent,
      footerColor: draftFooter,
      surfaceColor: isDark ? '#151821' : '#FFFFFF',
      borderColor: isDark ? '#2A2F3D' : '#E2E8F0',
      texture: draftTexture,
      textureOpacity: settings.backgroundTextureOpacity,
      customBgImage: draftCustomBgImg,
      isCustom: true,
    };

    onUpdate({
      ...settings,
      themeId: newId,
      customThemes: [
        ...settings.customThemes.filter((t) => t.id !== 'custom-live'),
        newPreset,
      ],
    });
  };

  const deleteCustomTheme = (id: string) => {
    const remaining = settings.customThemes.filter((t) => t.id !== id);
    onUpdate({
      ...settings,
      customThemes: remaining,
      themeId: settings.themeId === id ? PRESET_THEMES[0].id : settings.themeId,
    });
  };

  const processFontFile = async (file: File) => {
    setFontUploadError(null);
    if (!/\.(ttf|otf|woff2?)$/i.test(file.name)) {
      setFontUploadError('Please drop a .ttf, .otf, .woff, or .woff2 font file.');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      setFontUploadError('Font file exceeds the 10 MB offline storage limit.');
      return;
    }
    try {
      const buf = await file.arrayBuffer();
      const bytes = new Uint8Array(buf);
      if (!isValidFontBinary(bytes)) {
        setFontUploadError('Invalid or corrupted font file. Please choose a valid .ttf, .otf, .woff, or .woff2 font.');
        return;
      }
      if (typeof FontFace !== 'undefined') {
        const probe = new FontFace('BF_Validate_Probe', buf);
        await probe.load();
      }
      const lower = file.name.toLowerCase();
      const mime = lower.endsWith('.woff2')
        ? 'font/woff2'
        : lower.endsWith('.woff')
          ? 'font/woff'
          : lower.endsWith('.otf')
            ? 'font/otf'
            : 'font/ttf';
      let binary = '';
      const chunkSize = 0x8000;
      for (let i = 0; i < bytes.length; i += chunkSize) {
        binary += String.fromCharCode(...bytes.subarray(i, i + chunkSize));
      }
      const dataUrl = `data:${mime};base64,${btoa(binary)}`;
      const fontName = file.name.replace(/\.(ttf|otf|woff2?)$/i, '').replace(/[_-]+/g, ' ').trim();
      const newFont = {
        id: `customfont_${Date.now()}`,
        name: fontName || 'Custom Font',
        dataUrl,
      };
      onUpdate({
        ...settings,
        customFonts: [...settings.customFonts, newFont],
        fontFamily: newFont.id,
      });
    } catch {
      setFontUploadError('Invalid or corrupted font file. Browser failed to decode font data.');
    }
  };

  const handleImportFont = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (file) void processFontFile(file);
    e.target.value = '';
  };

  const handleFontDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setIsFontDragging(false);
    const file = e.dataTransfer.files?.[0];
    if (file) void processFontFile(file);
  };

  const handleImportBgImage = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    setBgUploadError(null);
    if (!file) return;
    if (!file.type.startsWith('image/') || file.size > 8 * 1024 * 1024) {
      setBgUploadError('Please select a valid image file under 8 MB.');
      return;
    }
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string' && isSafeImageUrl(reader.result)) {
        applyLiveCustomColors({
          texture: 'custom',
          customBgImage: reader.result,
          textureOpacity:
            settings.backgroundTextureOpacity <= 0.05 ? 0.9 : settings.backgroundTextureOpacity,
        });
      } else {
        setBgUploadError('Unsupported or invalid image file.');
      }
    };
    reader.readAsDataURL(file);
  };

  const updateStatusBar = (patch: Partial<ReaderSettings['statusBar']>) => {
    onUpdate({
      ...settings,
      statusBar: {
        ...settings.statusBar,
        ...patch,
      },
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 flex flex-col justify-end bg-black/20"
      onClick={onClose}
    >
      {/* Top 26% remains open and transparent so live chapter prose stays visible above */}
      <div
        className="flex-1 min-h-[20vh] cursor-pointer"
        aria-hidden="true"
      />

      <div
        role="dialog"
        aria-modal="true"
        aria-label="Reader customization"
        data-testid="reader-settings-sheet"
        className="w-full max-w-2xl mx-auto rounded-t-3xl border-t border-x bf-ui-sheet backdrop-blur-xl shadow-2xl max-h-[75vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Drag Handle + 5 Moon+ Tabs */}
        <div className="px-4 pt-2.5 pb-2 border-b bf-ui-border">
          <div className="mx-auto mb-2.5 h-1.5 w-10 rounded-full bg-current opacity-25" />
          <div className="flex items-center justify-between gap-2">
            <div className="flex-1 grid grid-cols-5 gap-0.5 rounded-xl bf-ui-input p-1">
              <button
                type="button"
                onClick={() => setActiveTab('visual')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'visual' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <Type className="h-3 w-3 shrink-0" />
                <span>Visual</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('theme')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'theme' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <Palette className="h-3 w-3 shrink-0" />
                <span>Themes</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('statusbar')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'statusbar' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <PanelBottom className="h-3 w-3 shrink-0" />
                <span>Status</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('focus')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'focus' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <Eye className="h-3 w-3 shrink-0" />
                <span>Focus</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('control')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'control' ? 'bf-ui-primary-btn' : 'bf-ui-muted hover:text-[var(--ui-text)]'
                }`}
              >
                <Grid3X3 className="h-3 w-3 shrink-0" />
                <span>Control</span>
              </button>
            </div>
            <button
              type="button"
              aria-label="Close settings"
              onClick={onClose}
              className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl bf-ui-muted bf-ui-hover transition shrink-0"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Scrollable Sheet Content */}
        <div className="overflow-y-auto p-4 sm:p-5 space-y-5 pb-8">
          {activeTab === 'visual' && (
            <>
              {/* One-tap EPUB Original Typography Reset Banner */}
              <div className="bf-ui-card border p-3 flex items-center justify-between gap-3">
                <div className="min-w-0">
                  <div className="text-xs font-semibold bf-ui-text">
                    EPUB Original Typography
                  </div>
                  <div className="text-[11px] bf-ui-muted truncate">
                    Restore publisher fonts, title alignment &amp; original CSS
                  </div>
                </div>
                <button
                  type="button"
                  data-testid="reset-epub-typography-btn"
                  onClick={() => onUpdate(resetTypographyToEpubOriginal(settings))}
                  className="min-h-[36px] inline-flex items-center gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-3 text-xs font-semibold bf-ui-accent bf-ui-hover transition shrink-0"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Reset to Default
                </button>
              </div>

              {/* EPUB Default + Drag-and-Drop Custom Font + Available Device Fonts */}
              <div className="bf-ui-card border p-3.5 space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-semibold bf-ui-text">Book &amp; Device Fonts</span>
                  <div className="flex items-center gap-3">
                    <label className="inline-flex items-center gap-2 text-[11px] bf-ui-muted cursor-pointer">
                      <span>Load Book CSS</span>
                      <UiToggleSwitch
                        checked={settings.usePublisherStyles}
                        onChange={(checked) =>
                          onUpdate({ ...settings, usePublisherStyles: checked })
                        }
                      />
                    </label>
                    <button
                      type="button"
                      data-testid="reset-fonts-section-btn"
                      onClick={() =>
                        onUpdate({
                          ...settings,
                          fontFamily: DEFAULT_READER_SETTINGS.fontFamily,
                          usePublisherStyles: DEFAULT_READER_SETTINGS.usePublisherStyles,
                        })
                      }
                      className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                    >
                      <RotateCcw className="h-3 w-3" />
                      Reset to Default
                    </button>
                  </div>
                </div>

                {/* EPUB Default (Prioritizes Embedded EPUB CSS & Fonts) */}
                <button
                  type="button"
                  data-testid="font-epub-default-btn"
                  aria-pressed={settings.fontFamily === 'epub-default' || !settings.fontFamily}
                  onClick={(e) => {
                    e.currentTarget.blur();
                    onUpdate({ ...settings, fontFamily: 'epub-default' });
                  }}
                  className={`w-full rounded-xl border px-3 py-2.5 text-left transition flex items-center justify-between gap-2 ${
                    settings.fontFamily === 'epub-default' || !settings.fontFamily
                      ? 'bf-ui-option-active font-semibold'
                      : 'bf-ui-option'
                  }`}
                >
                  <div className="min-w-0">
                    <div
                      className={`text-xs font-semibold ${
                        settings.fontFamily === 'epub-default' || !settings.fontFamily
                          ? 'bf-ui-text'
                          : 'bf-ui-muted'
                      }`}
                    >
                      EPUB Default (Publisher Font)
                    </div>
                    <div className="text-[10.5px] bf-ui-muted truncate mt-0.5">
                      {bookEpubFonts.length > 0
                        ? `Embedded in book: ${bookEpubFonts.join(', ')}`
                        : "Uses the EPUB's embedded @font-face & CSS styling"}
                    </div>
                  </div>
                  {(settings.fontFamily === 'epub-default' || !settings.fontFamily) && (
                    <Check className="h-4 w-4 bf-ui-accent shrink-0" />
                  )}
                </button>

                {/* Drag & Drop Custom Font Importer */}
                <div
                  data-testid="font-dropzone"
                  onDragOver={(e) => {
                    e.preventDefault();
                    setIsFontDragging(true);
                  }}
                  onDragLeave={() => setIsFontDragging(false)}
                  onDrop={handleFontDrop}
                  className={`rounded-xl border-2 border-dashed p-3 transition flex items-center justify-between gap-3 ${
                    isFontDragging
                      ? 'bf-ui-option-active'
                      : 'bf-ui-option'
                  }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="h-9 w-9 rounded-lg bf-ui-card border bf-ui-border flex items-center justify-center shrink-0 bf-ui-accent">
                      <Upload className="h-4 w-4" />
                    </div>
                    <div className="min-w-0">
                      <div className="text-xs font-medium bf-ui-text truncate">
                        Drag &amp; drop font file here
                      </div>
                      <div className="text-[10px] bf-ui-muted">
                        Supports .TTF, .OTF, .WOFF, .WOFF2
                      </div>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => fontFileInputRef.current?.click()}
                    className="min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border bf-ui-border bf-ui-card px-2.5 text-[11px] font-medium bf-ui-accent hover:border-[var(--ui-primary)] transition shrink-0"
                  >
                    <FileUp className="h-3.5 w-3.5" />
                    Browse
                  </button>
                  <input
                    ref={fontFileInputRef}
                    type="file"
                    accept=".ttf,.otf,.woff,.woff2"
                    onChange={handleImportFont}
                    className="hidden"
                  />
                </div>

                {fontUploadError && (
                  <p role="alert" className="text-[11px] font-medium text-rose-500">
                    {fontUploadError}
                  </p>
                )}

                {/* User Imported Font Chips */}
                {settings.customFonts.length > 0 && (
                  <div className="space-y-1.5">
                    <span className="text-[10.5px] font-medium bf-ui-muted block">
                      Imported Font Files
                    </span>
                    <div className="grid grid-cols-2 gap-2">
                      {settings.customFonts.map((cf) => {
                        const selected = settings.fontFamily === cf.id;
                        return (
                          <div key={cf.id} className="relative group">
                            <button
                              type="button"
                              aria-pressed={selected}
                              onClick={(e) => {
                                e.currentTarget.blur();
                                onUpdate({
                                  ...settings,
                                  fontFamily: toggleFontFamily(settings.fontFamily, cf.id),
                                });
                              }}
                              style={{ fontFamily: `"BF_${cf.id}", serif` }}
                              className={`w-full min-h-[38px] rounded-xl border px-3 py-1.5 text-xs transition text-left pr-8 ${
                                selected
                                  ? 'bf-ui-option-active font-semibold'
                                  : 'bf-ui-option'
                              }`}
                            >
                              <div className="truncate">{cf.name}</div>
                            </button>
                            <button
                              type="button"
                              aria-label={`Remove font ${cf.name}`}
                              onClick={() =>
                                onUpdate({
                                  ...settings,
                                  customFonts: settings.customFonts.filter((f) => f.id !== cf.id),
                                  fontFamily:
                                    settings.fontFamily === cf.id
                                      ? DEFAULT_READER_SETTINGS.fontFamily
                                      : settings.fontFamily,
                                })
                              }
                              className="absolute right-1.5 top-1/2 -translate-y-1/2 h-6 w-6 rounded flex items-center justify-center bf-ui-muted hover:text-rose-400"
                            >
                              <Trash2 className="h-3 w-3" />
                            </button>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Available Device Fonts Browser */}
                <div className="space-y-2 pt-1 border-t bf-ui-border">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[11px] font-medium bf-ui-muted">
                      Available Device Fonts ({filteredDeviceFonts.length})
                    </span>
                    <button
                      type="button"
                      onClick={handleScanSystemFonts}
                      disabled={isScanningFonts}
                      className="inline-flex items-center gap-1 text-[11px] font-medium bf-ui-accent hover:underline disabled:opacity-50"
                    >
                      <RefreshCw className={`h-3 w-3 ${isScanningFonts ? 'animate-spin' : ''}`} />
                      {supportsLocalFontAccessApi() ? 'Scan System Fonts' : 'Refresh Device Fonts'}
                    </button>
                  </div>

                  <div className="relative">
                    <Search className="h-3.5 w-3.5 bf-ui-muted absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
                    <input
                      type="search"
                      aria-label="Filter available device fonts"
                      value={fontSearch}
                      onChange={(e) => setFontSearch(e.target.value)}
                      placeholder="Filter device fonts..."
                      className="bf-ui-input w-full min-h-[34px] border pl-8 pr-3 text-xs focus:outline-none"
                    />
                  </div>

                  <div
                    data-testid="device-fonts-list"
                    className="max-h-44 overflow-y-auto rounded-xl border bf-ui-input divide-y bf-ui-border"
                  >
                    {filteredDeviceFonts.length === 0 ? (
                      <div className="px-3 py-4 text-center text-[11px] bf-ui-muted">
                        No matching fonts found. Drop a .ttf/.otf file above to install one.
                      </div>
                    ) : (
                      filteredDeviceFonts.map((entry) => {
                        const selected = settings.fontFamily === entry.family;
                        const sourceLabel =
                          entry.source === 'epub'
                            ? 'EPUB'
                            : entry.source === 'local-api'
                              ? 'System'
                              : 'Device';
                        return (
                          <button
                            key={`${entry.source}_${entry.family}`}
                            type="button"
                            aria-pressed={selected}
                            onClick={(e) => {
                              e.currentTarget.blur();
                              onUpdate({
                                ...settings,
                                fontFamily: toggleFontFamily(settings.fontFamily, entry.family),
                              });
                            }}
                            className={`w-full min-h-[38px] px-3 py-2 flex items-center justify-between gap-2 text-left transition ${
                              selected
                                ? 'bf-ui-option-active font-semibold'
                                : 'bf-ui-muted bf-ui-hover'
                            }`}
                          >
                            <span
                              className="text-xs truncate"
                              style={{ fontFamily: `"${entry.family}", sans-serif` }}
                            >
                              {entry.family}
                            </span>
                            <div className="flex items-center gap-2 shrink-0">
                              <span className="text-[10px] px-1.5 py-0.5 rounded bf-ui-card border bf-ui-border bf-ui-muted">
                                {sourceLabel}
                              </span>
                              {selected && <Check className="h-3.5 w-3.5 bf-ui-accent" />}
                            </div>
                          </button>
                        );
                      })
                    )}
                  </div>
                </div>
              </div>

              {/* Moon+ Font Size Drum Wheel + Quick Color & Background Triggers */}
              <div className="bf-ui-card border p-3.5 space-y-4">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold bf-ui-text">Typography &amp; Alignment</span>
                  <button
                    type="button"
                    data-testid="reset-typography-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        fontSize: DEFAULT_READER_SETTINGS.fontSize,
                        fontScale: DEFAULT_READER_SETTINGS.fontScale,
                        fontWeightBold: DEFAULT_READER_SETTINGS.fontWeightBold,
                        fontItalic: DEFAULT_READER_SETTINGS.fontItalic,
                        fontUnderline: DEFAULT_READER_SETTINGS.fontUnderline,
                        textShadow: DEFAULT_READER_SETTINGS.textShadow,
                        hyphenation: DEFAULT_READER_SETTINGS.hyphenation,
                        textAlign: DEFAULT_READER_SETTINGS.textAlign,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                {(() => {
                  const whole = Math.floor(settings.fontSize);
                  const decimal = Math.round((settings.fontSize - whole) * 10) >= 5 ? 5 : 0;
                  const setSize = (w: number, d: number) => {
                    const clamped = Math.max(10, Math.min(36, Number(`${w}.${d}`)));
                    onUpdate({ ...settings, fontSize: clamped });
                  };
                  return (
                    <div className="flex items-center justify-between gap-3">
                      <div className="space-y-1">
                        <span className="text-xs font-semibold bf-ui-text block">Font Size</span>
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            aria-label="Decrease font size"
                            onClick={() =>
                              onUpdate({
                                ...settings,
                                fontSize: Math.max(10, Number((settings.fontSize - 0.5).toFixed(1))),
                              })
                            }
                            className="h-8 w-8 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-accent bf-ui-hover"
                          >
                            <Minus className="h-3.5 w-3.5" />
                          </button>
                          <button
                            type="button"
                            aria-label="Increase font size"
                            onClick={() =>
                              onUpdate({
                                ...settings,
                                fontSize: Math.min(36, Number((settings.fontSize + 0.5).toFixed(1))),
                              })
                            }
                            className="h-8 w-8 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-accent bf-ui-hover"
                          >
                            <Plus className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>

                      {/* Moon+ Dual-Column Drum Wheel (18 / 19 / 20 . 0 / 5) */}
                      <div
                        data-testid="font-size-drum-wheel"
                        className="flex items-center gap-2 rounded-xl bf-ui-input border px-3 py-1.5 select-none"
                        onWheel={(e) => {
                          e.preventDefault();
                          const delta = e.deltaY > 0 ? 0.5 : -0.5;
                          const next = Math.max(10, Math.min(36, Number((settings.fontSize + delta).toFixed(1))));
                          onUpdate({ ...settings, fontSize: next });
                        }}
                      >
                        <div className="flex flex-col items-center w-11">
                          <button
                            type="button"
                            aria-label="Previous integer font size"
                            onClick={() => setSize(Math.max(10, whole - 1), decimal)}
                            className="text-[11px] bf-ui-muted hover:text-[var(--ui-text)] leading-4"
                          >
                            {whole > 10 ? whole - 1 : ''}
                          </button>
                          <div className="w-full text-center font-mono text-sm font-bold bf-ui-text border-y border-[var(--ui-primary)] py-0.5 tabular-nums">
                            {whole}
                          </div>
                          <button
                            type="button"
                            aria-label="Next integer font size"
                            onClick={() => setSize(Math.min(36, whole + 1), decimal)}
                            className="text-[11px] bf-ui-muted hover:text-[var(--ui-text)] leading-4"
                          >
                            {whole < 36 ? whole + 1 : ''}
                          </button>
                        </div>

                        <span className="font-mono font-bold bf-ui-muted">.</span>

                        <div className="flex flex-col items-center w-9">
                          <button
                            type="button"
                            onClick={() => setSize(whole, decimal === 0 ? 5 : 0)}
                            className="text-[11px] bf-ui-muted hover:text-[var(--ui-text)] leading-4"
                          >
                            {decimal === 5 ? '0' : ''}
                          </button>
                          <div className="w-full text-center font-mono text-sm font-bold bf-ui-text border-y border-[var(--ui-primary)] py-0.5 tabular-nums">
                            {decimal}
                          </div>
                          <button
                            type="button"
                            onClick={() => setSize(whole, decimal === 0 ? 5 : 0)}
                            className="text-[11px] bf-ui-muted hover:text-[var(--ui-text)] leading-4"
                          >
                            {decimal === 0 ? '5' : ''}
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })()}

                {/* Quick Moon+ Color & Background Rows */}
                <div className="grid grid-cols-3 gap-2 pt-1 border-t bf-ui-border">
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({
                        key: 'textColor',
                        label: 'Font Color',
                        value: draftText,
                      })
                    }
                    className="rounded-xl border bf-ui-input p-2 text-left bf-ui-hover transition"
                  >
                    <div className="text-[10px] bf-ui-muted">Font Color</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <span
                        className="h-4 w-4 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftText }}
                      />
                      <span className="font-mono text-[10px] bf-ui-text uppercase truncate">
                        {draftText}
                      </span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({
                        key: 'bgColor',
                        label: 'Background Color',
                        value: draftBg,
                      })
                    }
                    className="rounded-xl border bf-ui-input p-2 text-left bf-ui-hover transition"
                  >
                    <div className="text-[10px] bf-ui-muted">Background</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <span
                        className="h-4 w-4 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftBg }}
                      />
                      <span className="font-mono text-[10px] bf-ui-text uppercase truncate">
                        {draftBg}
                      </span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowBgGalleryModal(true)}
                    className="rounded-xl border bf-ui-input p-2 text-left bf-ui-hover transition"
                  >
                    <div className="text-[10px] bf-ui-muted">Bg Texture</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <ImageIcon className="h-3.5 w-3.5 bf-ui-accent shrink-0" />
                      <span className="text-[10px] font-medium bf-ui-text capitalize truncate">
                        {isSafeImageUrl(draftCustomBgImg)
                          ? isTiledTexturePreset(draftCustomBgImg)
                            ? 'Pattern'
                            : 'Custom Image'
                          : draftTexture === 'none'
                            ? 'Solid Flat'
                            : draftTexture}
                      </span>
                    </div>
                  </button>
                </div>

                {/* Font Scale */}
                <label className="space-y-1.5 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Font Scale</span>
                    <span className="font-mono tabular-nums bf-ui-accent">
                      {Math.round(settings.fontScale * 100)}%
                    </span>
                  </div>
                  <input
                    type="range"
                    min={0.8}
                    max={1.5}
                    step={0.05}
                    value={settings.fontScale}
                    onChange={(e) => onUpdate({ ...settings, fontScale: Number(e.target.value) })}
                    className="w-full h-2 cursor-pointer"
                  />
                </label>

                {/* Typography Style Toggles: Bold, Italic, Underline, Shadow, Hyphenation, Justify */}
                <div className="flex flex-wrap gap-2" data-testid="typography-style-toggles">
                  {(
                    [
                      { key: 'fontWeightBold', label: 'Bold' },
                      { key: 'fontItalic', label: 'Italic' },
                      { key: 'fontUnderline', label: 'Underline' },
                      { key: 'textShadow', label: 'Shadow' },
                      { key: 'hyphenation', label: 'Hyphenation' },
                    ] as const
                  ).map((item) => {
                    const active = settings[item.key];
                    return (
                      <button
                        key={item.key}
                        type="button"
                        aria-pressed={active}
                        onClick={(e) => {
                          e.currentTarget.blur();
                          onUpdate({ ...settings, [item.key]: !active });
                        }}
                        className={`min-h-[36px] px-3 rounded-xl border text-xs font-medium transition ${
                          active ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
                        }`}
                      >
                        {item.label}
                      </button>
                    );
                  })}
                  <button
                    type="button"
                    data-testid="align-justify-btn"
                    aria-pressed={settings.textAlign === 'justify'}
                    onClick={(e) => {
                      e.currentTarget.blur();
                      onUpdate({
                        ...settings,
                        textAlign: settings.textAlign === 'justify' ? 'epub-default' : 'justify',
                      });
                    }}
                    className={`min-h-[36px] px-3 rounded-xl border text-xs font-medium inline-flex items-center gap-1.5 transition ${
                      settings.textAlign === 'justify'
                        ? 'bf-ui-option-active font-semibold'
                        : 'bf-ui-option'
                    }`}
                  >
                    <AlignJustify className="h-3.5 w-3.5 shrink-0" />
                    Justify
                  </button>
                </div>

                {/* Text Alignment (Original EPUB + Left + Center) */}
                <div className="space-y-1.5 pt-1" data-testid="text-alignment-section">
                  <span className="text-[11px] font-medium bf-ui-muted block">
                    Text Alignment
                  </span>
                  <div className="grid grid-cols-3 gap-2">
                    {(
                      [
                        { id: 'epub-default', label: 'Original', icon: BookOpen },
                        { id: 'left', label: 'Left', icon: AlignLeft },
                        { id: 'center', label: 'Center', icon: AlignCenter },
                      ] as Array<{
                        id: TextAlignMode;
                        label: string;
                        icon: React.ComponentType<{ className?: string }>;
                      }>
                    ).map((item) => {
                      const Icon = item.icon;
                      const active = settings.textAlign === item.id;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          data-testid={`align-${item.id}-btn`}
                          aria-pressed={active}
                          onClick={(e) => {
                            e.currentTarget.blur();
                            onUpdate({
                              ...settings,
                              textAlign: toggleTextAlign(settings.textAlign, item.id),
                            });
                          }}
                          className={`min-h-[40px] inline-flex items-center justify-center gap-1 rounded-xl border text-[11px] font-semibold transition px-1.5 ${
                            active ? 'bf-ui-option-active' : 'bf-ui-option'
                          }`}
                        >
                          <Icon className="h-3.5 w-3.5 shrink-0" />
                          <span>{item.label}</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              </div>

              {/* Spacing & 4-Sided Margins with - / + and Reset */}
              <div className="bf-ui-card border p-3.5 space-y-3.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold bf-ui-text">Spacing &amp; Margins</span>
                  <button
                    type="button"
                    data-testid="reset-spacing-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        lineHeight: DEFAULT_READER_SETTINGS.lineHeight,
                        paragraphSpacing: DEFAULT_READER_SETTINGS.paragraphSpacing,
                        letterSpacing: DEFAULT_READER_SETTINGS.letterSpacing,
                        marginLeft: DEFAULT_READER_SETTINGS.marginLeft,
                        marginRight: DEFAULT_READER_SETTINGS.marginRight,
                        marginTop: DEFAULT_READER_SETTINGS.marginTop,
                        marginBottom: DEFAULT_READER_SETTINGS.marginBottom,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Line Spacing</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {settings.lineHeight.toFixed(2)}
                      </span>
                    </div>
                    <input
                      type="range"
                      min={1.1}
                      max={2.4}
                      step={0.05}
                      value={settings.lineHeight}
                      onChange={(e) => onUpdate({ ...settings, lineHeight: Number(e.target.value) })}
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Paragraph Spacing</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {settings.paragraphSpacing.toFixed(2)}em
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0.4}
                      max={2.2}
                      step={0.05}
                      value={settings.paragraphSpacing}
                      onChange={(e) =>
                        onUpdate({ ...settings, paragraphSpacing: Number(e.target.value) })
                      }
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block sm:col-span-2">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Letter Spacing</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {settings.letterSpacing.toFixed(2)}em
                      </span>
                    </div>
                    <input
                      type="range"
                      min={-0.04}
                      max={0.15}
                      step={0.01}
                      value={settings.letterSpacing}
                      onChange={(e) =>
                        onUpdate({ ...settings, letterSpacing: Number(e.target.value) })
                      }
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Left Margin</span>
                      <span className="font-mono tabular-nums bf-ui-accent">{settings.marginLeft}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={64}
                      step={2}
                      value={settings.marginLeft}
                      onChange={(e) => onUpdate({ ...settings, marginLeft: Number(e.target.value) })}
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Right Margin</span>
                      <span className="font-mono tabular-nums bf-ui-accent">{settings.marginRight}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={64}
                      step={2}
                      value={settings.marginRight}
                      onChange={(e) => onUpdate({ ...settings, marginRight: Number(e.target.value) })}
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Top Margin</span>
                      <span className="font-mono tabular-nums bf-ui-accent">{settings.marginTop}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={72}
                      step={2}
                      value={settings.marginTop}
                      onChange={(e) => onUpdate({ ...settings, marginTop: Number(e.target.value) })}
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs bf-ui-muted">
                      <span>Bottom Margin</span>
                      <span className="font-mono tabular-nums bf-ui-accent">{settings.marginBottom}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={72}
                      step={2}
                      value={settings.marginBottom}
                      onChange={(e) => onUpdate({ ...settings, marginBottom: Number(e.target.value) })}
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>
                </div>
              </div>

              {/* Reading Navigation Mode + Visual Page Flip Animation Thumbnail Grid */}
              <div className="bf-ui-card border p-3.5 space-y-3.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold bf-ui-text">
                    Reading Mode &amp; Page Animation
                  </span>
                  <button
                    type="button"
                    data-testid="reset-reading-mode-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        readingMode: DEFAULT_READER_SETTINGS.readingMode,
                        pageAnimation: DEFAULT_READER_SETTINGS.pageAnimation,
                        animationSpeedMs: DEFAULT_READER_SETTINGS.animationSpeedMs,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-2">
                  {(
                    [
                      { id: 'vertical', title: 'Vertical Scroll', sub: 'Pull-to-Load chapters' },
                      { id: 'paged', title: 'Horizontal Paged', sub: 'Swipe or tap edges' },
                    ] as Array<{ id: ReadingMode; title: string; sub: string }>
                  ).map((mode) => {
                    const active = settings.readingMode === mode.id;
                    return (
                      <button
                        key={mode.id}
                        type="button"
                        aria-pressed={active}
                        onClick={(e) => {
                          e.currentTarget.blur();
                          onUpdate({ ...settings, readingMode: mode.id });
                        }}
                        className={`min-h-[52px] rounded-xl border p-2.5 text-left transition ${
                          active ? 'bf-ui-option-active' : 'bf-ui-option'
                        }`}
                      >
                        <div className={`text-xs font-semibold ${active ? 'bf-ui-text' : 'bf-ui-muted'}`}>
                          {mode.title}
                        </div>
                        <div className="text-[11px] bf-ui-muted">{mode.sub}</div>
                      </button>
                    );
                  })}
                </div>

                <div className="space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold bf-ui-text">Page Flip Animation</span>
                    <span className="bf-ui-accent capitalize">{settings.pageAnimation}</span>
                  </div>
                  <div className="grid grid-cols-3 gap-2">
                    {PAGE_ANIM_CARDS.map((card) => {
                      const active = settings.pageAnimation === card.id;
                      return (
                        <button
                          key={card.id}
                          type="button"
                          aria-pressed={active}
                          onClick={(e) => {
                            e.currentTarget.blur();
                            onUpdate({ ...settings, pageAnimation: card.id });
                          }}
                          className={`rounded-xl border p-2 text-left transition flex flex-col gap-1.5 ${
                            active ? 'bf-ui-option-active' : 'bf-ui-option'
                          }`}
                        >
                          {/* Mini tactile paper preview graphic */}
                          <div className="h-11 w-full rounded bg-[#EAE1CE] relative overflow-hidden p-1.5 flex flex-col justify-between">
                            <div className="space-y-1">
                              <div className="h-1 w-4/5 rounded-full bg-slate-700/45" />
                              <div className="h-1 w-3/5 rounded-full bg-slate-700/35" />
                              <div className="h-1 w-full rounded-full bg-slate-700/30" />
                            </div>
                            {card.previewType === 'curl' && (
                              <div
                                className="absolute right-0 top-0 bottom-0 w-5 bg-gradient-to-l from-black/35 via-white/75 to-transparent"
                                style={{ clipPath: 'polygon(100% 0, 0 100%, 100% 100%)' }}
                              />
                            )}
                            {card.previewType === 'slide' && (
                              <div className="absolute inset-y-0 left-1/2 w-0.5 bg-slate-700/40" />
                            )}
                            {card.previewType === 'cover' && (
                              <div className="absolute inset-y-0 right-0 w-1/2 bg-[#F8F3E8] shadow-[-4px_0_8px_rgba(0,0,0,0.25)]" />
                            )}
                          </div>
                          <div>
                            <div
                              className={`text-[11px] font-semibold leading-tight ${
                                active ? 'bf-ui-text' : 'bf-ui-muted'
                              }`}
                            >
                              {card.title}
                            </div>
                            <div className="text-[10px] bf-ui-muted leading-tight">{card.sub}</div>
                          </div>
                        </button>
                      );
                    })}
                  </div>

                  <label className="space-y-1 block pt-1">
                    <div className="flex items-center justify-between text-xs bf-ui-text">
                      <span>Animation Speed</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {settings.animationSpeedMs}ms
                      </span>
                    </div>
                    <input
                      type="range"
                      min={120}
                      max={650}
                      step={20}
                      value={settings.animationSpeedMs}
                      onChange={(e) =>
                        onUpdate({ ...settings, animationSpeedMs: Number(e.target.value) })
                      }
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>
                </div>
              </div>
            </>
          )}

          {activeTab === 'theme' && (
            <>
              {/* Preset Swatches */}
              <div className="space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-medium bf-ui-muted">
                    Theme Presets ({allThemes.length})
                  </span>
                  <button
                    type="button"
                    data-testid="reset-themes-preset-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        themeId: DEFAULT_READER_SETTINGS.themeId,
                        backgroundTextureOpacity: DEFAULT_READER_SETTINGS.backgroundTextureOpacity,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                  {allThemes.map((theme) => {
                    const selected = activeTheme.id === theme.id;
                    return (
                      <div key={theme.id} className="relative group">
                        <button
                          type="button"
                          onClick={() => selectTheme(theme)}
                          className={`w-full min-h-[60px] rounded-xl border p-2.5 text-left transition flex flex-col justify-between ${
                            selected
                              ? 'ring-2 ring-[var(--ui-primary)] border-[var(--ui-primary)]'
                              : 'bf-ui-border hover:border-[var(--ui-muted)]'
                          }`}
                          style={{ backgroundColor: theme.bgColor, color: theme.textColor }}
                        >
                          <div className="flex items-center justify-between">
                            <span className="text-xs font-semibold truncate">{theme.name}</span>
                            {selected && (
                              <Check
                                className="h-3.5 w-3.5 shrink-0"
                                style={{ color: theme.accentColor }}
                              />
                            )}
                          </div>
                          <span className="text-[11px] opacity-70">Aa Bb Cc</span>
                        </button>
                        {theme.isCustom && theme.id !== 'custom-live' && (
                          <button
                            type="button"
                            aria-label={`Delete theme ${theme.name}`}
                            onClick={() => deleteCustomTheme(theme.id)}
                            className="absolute -top-1.5 -right-1.5 h-6 w-6 rounded-full bf-ui-surface border bf-ui-border bf-ui-text hover:text-rose-400 flex items-center justify-center"
                          >
                            <Trash2 className="h-3 w-3" />
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Moon+ Image & Color Rendering Toggles */}
              <div className="bf-ui-card border divide-y bf-ui-border">
                <div className="flex items-center justify-between gap-2 px-4 py-2.5">
                  <span className="text-xs font-semibold bf-ui-text">Image &amp; Book Colors</span>
                  <button
                    type="button"
                    data-testid="reset-image-color-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        invertImageInDarkMode: DEFAULT_READER_SETTINGS.invertImageInDarkMode,
                        transparentImageBackground:
                          DEFAULT_READER_SETTINGS.transparentImageBackground,
                        overrideBookColor: DEFAULT_READER_SETTINGS.overrideBookColor,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                {(
                  [
                    {
                      key: 'invertImageInDarkMode',
                      label: 'Invert Image In Dark Mode',
                    },
                    {
                      key: 'transparentImageBackground',
                      label: 'Transparent Image Background',
                    },
                    {
                      key: 'overrideBookColor',
                      label: 'Override Book Color',
                    },
                  ] as const
                ).map((item) => {
                  const enabled = settings[item.key];
                  return (
                    <label
                      key={item.key}
                      className="flex items-center justify-between gap-3 px-4 py-3 cursor-pointer"
                    >
                      <span className="text-xs font-medium bf-ui-text">{item.label}</span>
                      <UiToggleSwitch
                        checked={enabled}
                        onChange={(checked) => onUpdate({ ...settings, [item.key]: checked })}
                      />
                    </label>
                  );
                })}
              </div>

              {/* Custom Color Pickers + Background Image & Library Toggle */}
              <div className="bf-ui-card border p-4 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="text-xs font-semibold bf-ui-text">
                    Custom Color &amp; Background Image
                  </div>
                  <div className="flex items-center gap-2.5">
                    <div className="grid grid-cols-2 rounded-lg bf-ui-input p-0.5 border bf-ui-border">
                      <button
                        type="button"
                        onClick={() => onUpdate({ ...settings, applyBgToLibrary: true })}
                        className={`px-2.5 py-1 rounded-md text-[11px] font-semibold transition ${
                          settings.applyBgToLibrary
                            ? 'bf-ui-primary-btn'
                            : 'bf-ui-muted hover:text-[var(--ui-text)]'
                        }`}
                      >
                        Library
                      </button>
                      <button
                        type="button"
                        onClick={() => onUpdate({ ...settings, applyBgToLibrary: false })}
                        className={`px-2.5 py-1 rounded-md text-[11px] font-semibold transition ${
                          !settings.applyBgToLibrary
                            ? 'bf-ui-primary-btn'
                            : 'bf-ui-muted hover:text-[var(--ui-text)]'
                        }`}
                      >
                        Reader
                      </button>
                    </div>
                    <button
                      type="button"
                      data-testid="reset-custom-bg-section-btn"
                      onClick={() =>
                        onUpdate({
                          ...settings,
                          themeId: DEFAULT_READER_SETTINGS.themeId,
                          applyBgToLibrary: DEFAULT_READER_SETTINGS.applyBgToLibrary,
                          backgroundTextureOpacity:
                            DEFAULT_READER_SETTINGS.backgroundTextureOpacity,
                          backgroundTextureBlur: DEFAULT_READER_SETTINGS.backgroundTextureBlur,
                          customThemes: settings.customThemes.filter((t) => t.id !== 'custom-live'),
                        })
                      }
                      className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                    >
                      <RotateCcw className="h-3 w-3" />
                      Reset to Default
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({ key: 'bgColor', label: 'Background Color', value: draftBg })
                    }
                    className="space-y-1.5 block text-xs bf-ui-text text-left"
                  >
                    <span>Background</span>
                    <div className="flex items-center gap-2 rounded-lg border bf-ui-input px-2.5 py-2 hover:border-[var(--ui-primary)]">
                      <span
                        className="h-5 w-5 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftBg }}
                      />
                      <span className="font-mono text-[11px] uppercase">{draftBg}</span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({ key: 'textColor', label: 'Prose Text Color', value: draftText })
                    }
                    className="space-y-1.5 block text-xs bf-ui-text text-left"
                  >
                    <span>Prose Text</span>
                    <div className="flex items-center gap-2 rounded-lg border bf-ui-input px-2.5 py-2 hover:border-[var(--ui-primary)]">
                      <span
                        className="h-5 w-5 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftText }}
                      />
                      <span className="font-mono text-[11px] uppercase">{draftText}</span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({ key: 'accentColor', label: 'Accent Color', value: draftAccent })
                    }
                    className="space-y-1.5 block text-xs bf-ui-text text-left"
                  >
                    <span>Accent</span>
                    <div className="flex items-center gap-2 rounded-lg border bf-ui-input px-2.5 py-2 hover:border-[var(--ui-primary)]">
                      <span
                        className="h-5 w-5 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftAccent }}
                      />
                      <span className="font-mono text-[11px] uppercase">{draftAccent}</span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({ key: 'footerColor', label: 'Status Text Color', value: draftFooter })
                    }
                    className="space-y-1.5 block text-xs bf-ui-text text-left"
                  >
                    <span>Status Text</span>
                    <div className="flex items-center gap-2 rounded-lg border bf-ui-input px-2.5 py-2 hover:border-[var(--ui-primary)]">
                      <span
                        className="h-5 w-5 rounded border bf-ui-border shrink-0"
                        style={{ backgroundColor: draftFooter }}
                      />
                      <span className="font-mono text-[11px] uppercase">{draftFooter}</span>
                    </div>
                  </button>
                </div>

                {/* Background Texture & Image Quick Strip + Gallery Trigger */}
                <div className="space-y-2.5">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-xs bf-ui-muted whitespace-nowrap">Background Image</span>
                    <div className="flex items-center gap-3 shrink-0">
                      <button
                        type="button"
                        onClick={() => bgImgInputRef.current?.click()}
                        className="text-[11px] bf-ui-accent hover:underline font-medium whitespace-nowrap"
                      >
                        + Custom Image
                      </button>
                      <button
                        type="button"
                        onClick={() => setShowBgGalleryModal(true)}
                        className="text-[11px] font-medium bf-ui-text hover:underline whitespace-nowrap"
                      >
                        Full Gallery...
                      </button>
                    </div>
                    <input
                      ref={bgImgInputRef}
                      type="file"
                      accept="image/*"
                      onChange={handleImportBgImage}
                      className="hidden"
                    />
                  </div>
                  {bgUploadError && (
                    <p role="alert" className="text-[11px] font-medium text-rose-500">
                      {bgUploadError}
                    </p>
                  )}

                  <div className="grid grid-cols-3 gap-2">
                    {BACKGROUND_TEXTURE_PRESETS.map((preset) => {
                      const hasCustom = isSafeImageUrl(draftCustomBgImg);
                      const isSelected =
                        preset.textureMode === 'custom'
                          ? draftTexture === 'custom' && draftCustomBgImg === preset.dataUrl
                          : draftTexture === preset.textureMode && !hasCustom;
                      return (
                        <button
                          key={preset.id}
                          type="button"
                          data-testid={`theme-bg-preset-${preset.id}`}
                          aria-pressed={isSelected}
                          onClick={(e) => {
                            e.currentTarget.blur();
                            const nextBg = toggleBackgroundPreset(
                              {
                                texture: draftTexture,
                                customBgImage: draftCustomBgImg,
                                opacity: settings.backgroundTextureOpacity,
                              },
                              preset
                            );
                            applyLiveCustomColors({
                              texture: nextBg.texture,
                              customBgImage: nextBg.customBgImage,
                              textureOpacity: nextBg.opacity,
                            });
                          }}
                          className={`rounded-xl border p-1.5 text-left transition ${
                            isSelected ? 'bf-ui-option-active' : 'bf-ui-option'
                          }`}
                        >
                          <div
                            className={`h-9 w-full rounded-lg border border-black/25 ${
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
                          <div
                            className={`mt-1 text-[10.5px] truncate ${
                              isSelected ? 'font-semibold bf-ui-text' : 'font-medium bf-ui-muted'
                            }`}
                          >
                            {preset.label}
                          </div>
                        </button>
                      );
                    })}
                  </div>

                  <label className="space-y-1 block pt-1">
                    <div className="flex items-center justify-between text-xs bf-ui-text">
                      <span>Background Texture Transparency</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {Math.round(settings.backgroundTextureOpacity * 100)}%
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0}
                      max={1}
                      step={0.05}
                      value={settings.backgroundTextureOpacity}
                      onChange={(e) =>
                        onUpdate({
                          ...settings,
                          backgroundTextureOpacity: Number(e.target.value),
                        })
                      }
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1 block">
                    <div className="flex items-center justify-between text-xs bf-ui-text">
                      <span>Background Blur</span>
                      <span className="font-mono tabular-nums bf-ui-accent">
                        {settings.backgroundTextureBlur}px
                      </span>
                    </div>
                    <input
                      type="range"
                      min={0}
                      max={16}
                      step={1}
                      value={settings.backgroundTextureBlur}
                      onChange={(e) =>
                        onUpdate({
                          ...settings,
                          backgroundTextureBlur: Number(e.target.value),
                        })
                      }
                      className="w-full h-2 cursor-pointer"
                    />
                  </label>
                </div>

                {/* Save Preset */}
                <div className="flex items-center gap-2 pt-1">
                  <input
                    type="text"
                    value={customName}
                    onChange={(e) => setCustomName(e.target.value)}
                    placeholder="Preset name"
                    className="bf-ui-input flex-1 min-h-[42px] border px-3 text-xs focus:outline-none"
                  />
                  <button
                    type="button"
                    onClick={saveNamedCustomPreset}
                    className="bf-ui-primary-btn min-h-[42px] inline-flex items-center gap-1.5 px-3.5 text-xs font-semibold transition whitespace-nowrap"
                  >
                    <Plus className="h-3.5 w-3.5" />
                    Save Preset
                  </button>
                </div>
              </div>
            </>
          )}

          {activeTab === 'statusbar' && (
            <div className="space-y-4">
              {/* Live PREVIEW Strip */}
              <div className="bf-ui-card border p-3.5 space-y-2">
                <div className="text-[10px] font-bold tracking-wider bf-ui-muted uppercase">
                  Preview
                </div>
                <div
                  className={`rounded-lg px-3 py-2 flex items-center tabular-nums border ${
                    settings.statusBar.align === 'left'
                      ? 'justify-start gap-3'
                      : settings.statusBar.align === 'right'
                        ? 'justify-end gap-3'
                        : 'justify-between'
                  }`}
                  style={{
                    backgroundColor: activeTheme.bgColor,
                    color: activeTheme.footerColor,
                    borderColor: activeTheme.borderColor,
                    fontSize: `${settings.statusBar.fontSize}px`,
                  }}
                >
                  {settings.statusBar.visible ? (
                    <>
                      {settings.statusBar.showBatteryTime && (
                        <span>
                          {settings.statusBar.use12Hour ? '09:04 pm' : '21:04'}
                        </span>
                      )}
                      {(settings.statusBar.showChapterName ||
                        settings.statusBar.showChapterPages ||
                        settings.statusBar.showTotalPages) && (
                        <span className="truncate">
                          {settings.statusBar.showChapterName ? 'Chapter 1 ' : ''}
                          {settings.statusBar.showChapterPages ? '(1/16) ' : ''}
                          {settings.statusBar.showTotalPages ? '[1/42]' : ''}
                        </span>
                      )}
                      {settings.statusBar.showProgress && <span>21.8%</span>}
                    </>
                  ) : (
                    <span className="mx-auto opacity-60">Mini Status Bar Hidden</span>
                  )}
                </div>
              </div>

              {/* Toggles */}
              <div className="bf-ui-card border divide-y bf-ui-border">
                <div className="flex items-center justify-between gap-2 px-4 py-2.5">
                  <span className="text-xs font-semibold bf-ui-text">Status Bar Elements</span>
                  <button
                    type="button"
                    data-testid="reset-statusbar-elements-section-btn"
                    onClick={() =>
                      updateStatusBar({
                        visible: DEFAULT_READER_SETTINGS.statusBar.visible,
                        showBatteryTime: DEFAULT_READER_SETTINGS.statusBar.showBatteryTime,
                        use12Hour: DEFAULT_READER_SETTINGS.statusBar.use12Hour,
                        showChapterName: DEFAULT_READER_SETTINGS.statusBar.showChapterName,
                        showChapterPages: DEFAULT_READER_SETTINGS.statusBar.showChapterPages,
                        showTotalPages: DEFAULT_READER_SETTINGS.statusBar.showTotalPages,
                        showProgress: DEFAULT_READER_SETTINGS.statusBar.showProgress,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                {(
                  [
                    { key: 'visible', label: 'Show Mini Status Bar' },
                    { key: 'showBatteryTime', label: 'Show Battery & Clock' },
                    { key: 'use12Hour', label: '12 Hour Clock' },
                    { key: 'showChapterName', label: 'Show Chapter Title' },
                    { key: 'showChapterPages', label: 'Show Chapter Page Count' },
                    { key: 'showTotalPages', label: 'Show Total Book Pages' },
                    { key: 'showProgress', label: 'Show Reading Percentage' },
                  ] as const
                ).map((item) => (
                  <label
                    key={item.key}
                    className="flex items-center justify-between px-4 py-3 cursor-pointer"
                  >
                    <span className="text-xs font-medium bf-ui-text">{item.label}</span>
                    <UiToggleSwitch
                      checked={settings.statusBar[item.key]}
                      onChange={(checked) => updateStatusBar({ [item.key]: checked })}
                    />
                  </label>
                ))}
              </div>

              {/* Position, Alignment, Font Size, Margin & Tap Actions */}
              <div className="bf-ui-card border p-3.5 space-y-3.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold bf-ui-text">Layout &amp; Tap Actions</span>
                  <button
                    type="button"
                    data-testid="reset-statusbar-layout-section-btn"
                    onClick={() =>
                      updateStatusBar({
                        position: DEFAULT_READER_SETTINGS.statusBar.position,
                        align: DEFAULT_READER_SETTINGS.statusBar.align,
                        fontSize: DEFAULT_READER_SETTINGS.statusBar.fontSize,
                        margin: DEFAULT_READER_SETTINGS.statusBar.margin,
                        tapLeftAction: DEFAULT_READER_SETTINGS.statusBar.tapLeftAction,
                        tapRightAction: DEFAULT_READER_SETTINGS.statusBar.tapRightAction,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    aria-pressed={settings.statusBar.position === 'bottom'}
                    onClick={(e) => {
                      e.currentTarget.blur();
                      updateStatusBar({ position: 'bottom' });
                    }}
                    className={`min-h-[38px] rounded-xl border text-xs font-semibold transition ${
                      settings.statusBar.position === 'bottom'
                        ? 'bf-ui-option-active'
                        : 'bf-ui-option'
                    }`}
                  >
                    Bottom Edge
                  </button>
                  <button
                    type="button"
                    aria-pressed={settings.statusBar.position === 'top'}
                    onClick={(e) => {
                      e.currentTarget.blur();
                      updateStatusBar({ position: 'top' });
                    }}
                    className={`min-h-[38px] rounded-xl border text-xs font-semibold transition ${
                      settings.statusBar.position === 'top'
                        ? 'bf-ui-option-active'
                        : 'bf-ui-option'
                    }`}
                  >
                    Top Edge
                  </button>
                </div>

                <div className="space-y-1.5">
                  <span className="text-xs bf-ui-muted block">Status Alignment</span>
                  <div className="grid grid-cols-3 gap-2">
                    {(['left', 'center', 'right'] as const).map((alignOpt) => (
                      <button
                        key={alignOpt}
                        type="button"
                        data-testid={`status-align-${alignOpt}`}
                        aria-pressed={settings.statusBar.align === alignOpt}
                        onClick={(e) => {
                          e.currentTarget.blur();
                          updateStatusBar({ align: alignOpt });
                        }}
                        className={`min-h-[36px] rounded-xl border text-xs font-semibold capitalize transition ${
                          settings.statusBar.align === alignOpt
                            ? 'bf-ui-option-active'
                            : 'bf-ui-option'
                        }`}
                      >
                        {alignOpt}
                      </button>
                    ))}
                  </div>
                </div>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Status Font Size</span>
                    <span className="font-mono bf-ui-accent">{settings.statusBar.fontSize}px</span>
                  </div>
                  <input
                    type="range"
                    min={9}
                    max={15}
                    step={1}
                    value={settings.statusBar.fontSize}
                    onChange={(e) => updateStatusBar({ fontSize: Number(e.target.value) })}
                    className="w-full h-2 cursor-pointer"
                  />
                </label>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Status Margin</span>
                    <span className="font-mono bf-ui-accent">{settings.statusBar.margin}px</span>
                  </div>
                  <input
                    type="range"
                    min={4}
                    max={36}
                    step={2}
                    value={settings.statusBar.margin}
                    onChange={(e) => updateStatusBar({ margin: Number(e.target.value) })}
                    className="w-full h-2 cursor-pointer"
                  />
                </label>

                <div className="grid grid-cols-2 gap-3 pt-1">
                  <label className="space-y-1 block text-xs">
                    <span className="bf-ui-muted">Tap Left Action</span>
                    <select
                      value={settings.statusBar.tapLeftAction}
                      onChange={(e) =>
                        updateStatusBar({ tapLeftAction: e.target.value as StatusBarTapAction })
                      }
                      className="bf-ui-input w-full min-h-[38px] border px-2.5 text-xs"
                    >
                      <option value="bookInfo">Book Information</option>
                      <option value="bookmarks">Bookmarks</option>
                      <option value="toc">Contents</option>
                      <option value="none">None</option>
                    </select>
                  </label>
                  <label className="space-y-1 block text-xs">
                    <span className="bf-ui-muted">Tap Right Action</span>
                    <select
                      value={settings.statusBar.tapRightAction}
                      onChange={(e) =>
                        updateStatusBar({ tapRightAction: e.target.value as StatusBarTapAction })
                      }
                      className="bf-ui-input w-full min-h-[38px] border px-2.5 text-xs"
                    >
                      <option value="bookmarks">Bookmarks</option>
                      <option value="bookInfo">Book Information</option>
                      <option value="toc">Contents</option>
                      <option value="none">None</option>
                    </select>
                  </label>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'focus' && (
            <div className="space-y-4">
              {/* Focus & Typesetting Toggles */}
              <div className="bf-ui-card border divide-y bf-ui-border">
                <div className="flex items-center justify-between gap-2 px-4 py-2.5">
                  <span className="text-xs font-semibold bf-ui-text">Focus &amp; Typesetting</span>
                  <button
                    type="button"
                    data-testid="reset-focus-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        bionicReading: DEFAULT_READER_SETTINGS.bionicReading,
                        readingRuler: DEFAULT_READER_SETTINGS.readingRuler,
                        readingRulerStyle: DEFAULT_READER_SETTINGS.readingRulerStyle,
                        readingRulerHeight: DEFAULT_READER_SETTINGS.readingRulerHeight,
                        readingRulerOpacity: DEFAULT_READER_SETTINGS.readingRulerOpacity,
                        highlightFirstWord: DEFAULT_READER_SETTINGS.highlightFirstWord,
                        indentFirstLine: DEFAULT_READER_SETTINGS.indentFirstLine,
                        trimBlankLines: DEFAULT_READER_SETTINGS.trimBlankLines,
                        twoColumnOnWide: DEFAULT_READER_SETTINGS.twoColumnOnWide,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                {(
                  [
                    {
                      key: 'bionicReading',
                      title: 'Bionic Reading',
                      sub: 'Emphasize initial letters of each word for faster scanning',
                    },
                    {
                      key: 'readingRuler',
                      title: 'Reading Ruler',
                      sub: 'Translucent horizontal tracking band over active prose',
                    },
                    {
                      key: 'highlightFirstWord',
                      title: 'Highlight First Word',
                      sub: 'Subtle anchor underline on the opening word of each sentence',
                    },
                    {
                      key: 'indentFirstLine',
                      title: 'Indent First Line of Paragraph',
                      sub: 'Classic book-style 1.6em paragraph indentation',
                    },
                    {
                      key: 'trimBlankLines',
                      title: 'Trim Blank Lines',
                      sub: 'Collapse empty spacing paragraphs inside EPUB chapters',
                    },
                    {
                      key: 'twoColumnOnWide',
                      title: 'Two-Column Spread on Wide Screens',
                      sub: 'Dual book pages in horizontal paged mode',
                    },
                  ] as const
                ).map((item) => (
                  <label
                    key={item.key}
                    className="flex items-center justify-between gap-3 px-4 py-3 cursor-pointer"
                  >
                    <div>
                      <div className="text-xs font-semibold bf-ui-text">{item.title}</div>
                      <div className="text-[11px] bf-ui-muted">{item.sub}</div>
                    </div>
                    <UiToggleSwitch
                      checked={settings[item.key]}
                      onChange={(checked) => onUpdate({ ...settings, [item.key]: checked })}
                    />
                  </label>
                ))}
                {settings.readingRuler && (
                  <div className="px-4 py-3 space-y-3 bf-ui-input">
                    <div className="grid grid-cols-4 gap-1.5">
                      {(
                        [
                          { id: 'band', label: 'Band' },
                          { id: 'underline', label: 'Line' },
                          { id: 'spotlight', label: 'Focus' },
                          { id: 'classic', label: 'Ruler' },
                        ] as Array<{ id: ReadingRulerStyle; label: string }>
                      ).map((rs) => (
                        <button
                          key={rs.id}
                          type="button"
                          aria-pressed={settings.readingRulerStyle === rs.id}
                          onClick={(e) => {
                            e.currentTarget.blur();
                            onUpdate({ ...settings, readingRulerStyle: rs.id });
                          }}
                          className={`min-h-[34px] rounded-lg border text-[11px] font-medium transition ${
                            settings.readingRulerStyle === rs.id
                              ? 'bf-ui-option-active font-semibold'
                              : 'bf-ui-option'
                          }`}
                        >
                          {rs.label}
                        </button>
                      ))}
                    </div>
                    <div className="grid grid-cols-2 gap-3">
                      <label className="space-y-1 block">
                        <div className="flex justify-between text-[11px] bf-ui-muted">
                          <span>Height</span>
                          <span className="font-mono bf-ui-accent">{settings.readingRulerHeight}px</span>
                        </div>
                        <input
                          type="range"
                          min={32}
                          max={110}
                          step={2}
                          value={settings.readingRulerHeight}
                          onChange={(e) =>
                            onUpdate({ ...settings, readingRulerHeight: Number(e.target.value) })
                          }
                          className="w-full h-1.5 cursor-pointer"
                        />
                      </label>
                      <label className="space-y-1 block">
                        <div className="flex justify-between text-[11px] bf-ui-muted">
                          <span>Opacity</span>
                          <span className="font-mono bf-ui-accent">
                            {Math.round(settings.readingRulerOpacity * 100)}%
                          </span>
                        </div>
                        <input
                          type="range"
                          min={0.1}
                          max={0.85}
                          step={0.05}
                          value={settings.readingRulerOpacity}
                          onChange={(e) =>
                            onUpdate({ ...settings, readingRulerOpacity: Number(e.target.value) })
                          }
                          className="w-full h-1.5 cursor-pointer"
                        />
                      </label>
                    </div>
                  </div>
                )}
              </div>

              {/* Eye Care: Bluelight Filter & Screen Dimmer */}
              <div className="bf-ui-card border p-3.5 space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <div className="text-xs font-semibold bf-ui-text">Eye Care &amp; Screen Dimmer</div>
                  <button
                    type="button"
                    data-testid="reset-eyecare-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        bluelightFilter: DEFAULT_READER_SETTINGS.bluelightFilter,
                        screenDimmer: DEFAULT_READER_SETTINGS.screenDimmer,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>
                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Bluelight Filter (Warm Amber)</span>
                    <span className="font-mono text-amber-400">{settings.bluelightFilter}%</span>
                  </div>
                  <input
                    type="range"
                    min={0}
                    max={60}
                    step={2}
                    value={settings.bluelightFilter}
                    onChange={(e) =>
                      onUpdate({ ...settings, bluelightFilter: Number(e.target.value) })
                    }
                    className="w-full accent-amber-400 h-2 cursor-pointer"
                  />
                </label>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Screen Dimmer</span>
                    <span className="font-mono bf-ui-accent">{settings.screenDimmer}%</span>
                  </div>
                  <input
                    type="range"
                    min={0}
                    max={70}
                    step={2}
                    value={settings.screenDimmer}
                    onChange={(e) =>
                      onUpdate({ ...settings, screenDimmer: Number(e.target.value) })
                    }
                    className="w-full h-2 cursor-pointer"
                  />
                </label>
              </div>

              {/* Gestures, Auto-Scroll & Dictionary Target */}
              <div className="bf-ui-card border p-3.5 space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <div className="text-xs font-semibold bf-ui-text">
                    Edge Gestures, Auto-Scroll &amp; Lookups
                  </div>
                  <button
                    type="button"
                    data-testid="reset-gestures-lookup-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        leftEdgeBrightness: DEFAULT_READER_SETTINGS.leftEdgeBrightness,
                        rightEdgeFontSize: DEFAULT_READER_SETTINGS.rightEdgeFontSize,
                        autoScrollEnabled: DEFAULT_READER_SETTINGS.autoScrollEnabled,
                        autoScrollSpeed: DEFAULT_READER_SETTINGS.autoScrollSpeed,
                        preferredLookupApp: DEFAULT_READER_SETTINGS.preferredLookupApp,
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs bf-ui-text">Swipe left edge to adjust brightness</span>
                  <UiToggleSwitch
                    checked={settings.leftEdgeBrightness}
                    onChange={(checked) =>
                      onUpdate({ ...settings, leftEdgeBrightness: checked })
                    }
                  />
                </label>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs bf-ui-text">Swipe right edge to adjust font size</span>
                  <UiToggleSwitch
                    checked={settings.rightEdgeFontSize}
                    onChange={(checked) =>
                      onUpdate({ ...settings, rightEdgeFontSize: checked })
                    }
                  />
                </label>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs bf-ui-text">Auto-Scroll Continuous Reader</span>
                  <UiToggleSwitch
                    checked={settings.autoScrollEnabled}
                    onChange={(checked) =>
                      onUpdate({ ...settings, autoScrollEnabled: checked })
                    }
                  />
                </label>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs bf-ui-text">
                    <span>Auto-Scroll Speed</span>
                    <span className="font-mono bf-ui-accent">{settings.autoScrollSpeed}x</span>
                  </div>
                  <input
                    type="range"
                    min={1}
                    max={10}
                    step={1}
                    value={settings.autoScrollSpeed}
                    onChange={(e) =>
                      onUpdate({ ...settings, autoScrollSpeed: Number(e.target.value) })
                    }
                    className="w-full h-2 cursor-pointer"
                  />
                </label>

                <div className="space-y-1.5 pt-2">
                  <span className="text-xs font-medium bf-ui-muted block">
                    Default "Dict." Quick Lookup Action
                  </span>
                  <div className="grid grid-cols-3 gap-2">
                    {(
                      [
                        { id: 'google', label: 'Google Define' },
                        { id: 'share', label: 'Installed App' },
                        { id: 'gemini', label: 'Gemini Web' },
                        { id: 'chatgpt', label: 'ChatGPT Web' },
                        { id: 'claude', label: 'Claude Web' },
                        { id: 'grok', label: 'Grok Web' },
                      ] as Array<{ id: PreferredLookupApp; label: string }>
                    ).map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        aria-pressed={settings.preferredLookupApp === item.id}
                        onClick={(e) => {
                          e.currentTarget.blur();
                          onUpdate({ ...settings, preferredLookupApp: item.id });
                        }}
                        className={`min-h-[38px] rounded-xl border text-xs font-semibold transition px-2 ${
                          settings.preferredLookupApp === item.id
                            ? 'bf-ui-option-active'
                            : 'bf-ui-option'
                        }`}
                      >
                        {item.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'control' && (
            <div className="space-y-4">
              <div className="bf-ui-card border p-3.5 space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <div className="text-xs font-semibold bf-ui-text">
                      9-Grid Screen Tap Events
                    </div>
                    <p className="text-[11px] bf-ui-muted mt-0.5">
                      Customize each zone or leave as Whole Screen for default tap-to-turn + double-tap menu.
                    </p>
                  </div>
                  <button
                    type="button"
                    data-testid="reset-tapzones-section-btn"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        tapZones: [...DEFAULT_READER_SETTINGS.tapZones],
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:text-[var(--ui-primary)] shrink-0"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset to Default
                  </button>
                </div>

                <div
                  data-testid="tap-zone-9grid"
                  className="w-full grid grid-cols-3 gap-2"
                >
                  {settings.tapZones.map((zoneAction, idx) => (
                    <div
                      key={idx}
                      className="min-h-[76px] rounded-xl border bf-ui-input p-2 flex flex-col justify-between"
                    >
                      <span className="text-[10px] font-mono bf-ui-muted">Zone {idx + 1}</span>
                      <select
                        aria-label={`Tap Zone ${idx + 1} action`}
                        value={zoneAction}
                        onChange={(e) => {
                          const next = [...settings.tapZones];
                          next[idx] = e.target.value as TapZoneAction;
                          onUpdate({ ...settings, tapZones: next });
                        }}
                        className="w-full rounded-lg bf-ui-card border bf-ui-border px-1.5 py-1 text-[11px] font-medium bf-ui-accent focus:outline-none focus:border-[var(--ui-primary)]"
                      >
                        {TAP_ZONE_LIST.map((act) => (
                          <option key={act} value={act}>
                            {TAP_ZONE_LABELS[act]}
                          </option>
                        ))}
                      </select>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Moon+ HSV Color Wheel Modal */}
      {colorModalTarget && (
        <ColorPickerModal
          title={colorModalTarget.label}
          initialHex={colorModalTarget.value}
          onApply={(hex) => applyLiveCustomColors({ [colorModalTarget.key]: hex })}
          onClose={() => setColorModalTarget(null)}
        />
      )}

      {/* Moon+ Background Texture & Blur Modal */}
      {showBgGalleryModal && (
        <BackgroundGalleryModal
          bgColor={draftBg}
          textColor={draftText}
          texture={draftTexture}
          customBgImage={draftCustomBgImg}
          opacity={settings.backgroundTextureOpacity}
          blur={settings.backgroundTextureBlur}
          applyBgToLibrary={settings.applyBgToLibrary}
          onToggleApplyBgToLibrary={(val) => onUpdate({ ...settings, applyBgToLibrary: val })}
          onUpdateBackground={(patch) => {
            if ('texture' in patch || 'customBgImage' in patch) {
              applyLiveCustomColors({
                texture: patch.texture ?? draftTexture,
                customBgImage:
                  'customBgImage' in patch ? patch.customBgImage : draftCustomBgImg,
                textureOpacity: patch.opacity,
                textureBlur: patch.blur,
              });
            } else {
              onUpdate({
                ...settings,
                backgroundTextureOpacity: patch.opacity ?? settings.backgroundTextureOpacity,
                backgroundTextureBlur: patch.blur ?? settings.backgroundTextureBlur,
              });
            }
          }}
          onClose={() => setShowBgGalleryModal(false)}
        />
      )}
    </div>
  );
};
