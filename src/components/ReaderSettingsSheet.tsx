import React, { useRef, useState } from 'react';
import {
  AlignCenter,
  AlignJustify,
  AlignLeft,
  Check,
  Eye,
  FileUp,
  Grid3X3,
  Image as ImageIcon,
  Minus,
  Palette,
  PanelBottom,
  Plus,
  RotateCcw,
  Sliders,
  Trash2,
  Type,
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
  FONT_FAMILIES,
  PRESET_THEMES,
  resolveActiveTheme,
} from '../utils/themes';
import { ColorPickerModal } from './ColorPickerModal';
import { BackgroundGalleryModal } from './BackgroundGalleryModal';

export type SettingsTabId = 'visual' | 'theme' | 'statusbar' | 'focus' | 'control';

interface ReaderSettingsSheetProps {
  settings: ReaderSettings;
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

  const fontFileInputRef = useRef<HTMLInputElement>(null);
  const bgImgInputRef = useRef<HTMLInputElement>(null);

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
    }>
  ) => {
    const nextBg = patch.bgColor ?? draftBg;
    const nextText = patch.textColor ?? draftText;
    const nextAccent = patch.accentColor ?? draftAccent;
    const nextFooter = patch.footerColor ?? draftFooter;
    const nextTexture = patch.texture ?? draftTexture;
    const nextCustomImg =
      'customBgImage' in patch ? patch.customBgImage : draftCustomBgImg;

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
      textureOpacity: settings.backgroundTextureOpacity,
      customBgImage: nextCustomImg,
      isCustom: true,
    };

    const filtered = settings.customThemes.filter((t) => t.id !== liveCustomId);
    onUpdate({
      ...settings,
      themeId: liveCustomId,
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

  const handleImportFont = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const fontName = file.name.replace(/\.(ttf|otf|woff2?)$/i, '').replace(/[_-]+/g, ' ');
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result !== 'string') return;
      const newFont = {
        id: `customfont_${Date.now()}`,
        name: fontName,
        dataUrl: reader.result,
      };
      onUpdate({
        ...settings,
        customFonts: [...settings.customFonts, newFont],
        fontFamily: newFont.id,
      });
    };
    reader.readAsDataURL(file);
    e.target.value = '';
  };

  const handleImportBgImage = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        applyLiveCustomColors({ texture: 'custom', customBgImage: reader.result });
      }
    };
    reader.readAsDataURL(file);
    e.target.value = '';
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
        className="w-full max-w-2xl mx-auto rounded-t-3xl border-t border-x border-slate-700/70 bg-[#14171F]/96 backdrop-blur-xl text-slate-100 shadow-2xl max-h-[75vh] flex flex-col"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Drag Handle + 5 Moon+ Tabs */}
        <div className="px-4 pt-2.5 pb-2 border-b border-slate-800/80">
          <div className="mx-auto mb-2.5 h-1.5 w-10 rounded-full bg-slate-600/70" />
          <div className="flex items-center justify-between gap-2">
            <div className="flex-1 grid grid-cols-5 gap-0.5 rounded-xl bg-[#0D0F15] p-1">
              <button
                type="button"
                onClick={() => setActiveTab('visual')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'visual' ? 'bg-sky-500 text-slate-950' : 'text-slate-300 hover:text-white'
                }`}
              >
                <Type className="h-3 w-3 shrink-0" />
                <span>Visual</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('theme')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'theme' ? 'bg-sky-500 text-slate-950' : 'text-slate-300 hover:text-white'
                }`}
              >
                <Palette className="h-3 w-3 shrink-0" />
                <span>Themes</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('statusbar')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'statusbar' ? 'bg-sky-500 text-slate-950' : 'text-slate-300 hover:text-white'
                }`}
              >
                <PanelBottom className="h-3 w-3 shrink-0" />
                <span>Status</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('focus')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'focus' ? 'bg-sky-500 text-slate-950' : 'text-slate-300 hover:text-white'
                }`}
              >
                <Eye className="h-3 w-3 shrink-0" />
                <span>Focus</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('control')}
                className={`min-h-[38px] inline-flex items-center justify-center gap-0.5 rounded-lg px-0.5 text-[10.5px] font-semibold transition-colors whitespace-nowrap ${
                  activeTab === 'control' ? 'bg-sky-500 text-slate-950' : 'text-slate-300 hover:text-white'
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
              className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-xl text-slate-400 hover:bg-slate-800 hover:text-white transition shrink-0"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Scrollable Sheet Content */}
        <div className="overflow-y-auto p-4 sm:p-5 space-y-5 pb-8">
          {activeTab === 'visual' && (
            <>
              {/* Font Name & Custom TTF/OTF/WOFF2 Font Import */}
              <div className="rounded-2xl border border-slate-800/90 bg-[#181C26] p-3.5 space-y-3">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-slate-200">Font Name</span>
                  <button
                    type="button"
                    onClick={() => fontFileInputRef.current?.click()}
                    className="min-h-[34px] inline-flex items-center gap-1.5 rounded-lg border border-slate-700 bg-[#10131B] px-2.5 text-[11px] font-medium text-sky-400 hover:border-sky-500 transition"
                  >
                    <FileUp className="h-3.5 w-3.5" />
                    Import .TTF/.OTF
                  </button>
                  <input
                    ref={fontFileInputRef}
                    type="file"
                    accept=".ttf,.otf,.woff,.woff2"
                    onChange={handleImportFont}
                    className="hidden"
                  />
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
                  {FONT_FAMILIES.map((font) => {
                    const selected = settings.fontFamily === font.id;
                    return (
                      <button
                        key={font.id}
                        type="button"
                        onClick={() => onUpdate({ ...settings, fontFamily: font.id })}
                        style={{ fontFamily: font.stack }}
                        className={`min-h-[42px] rounded-xl border px-3 py-2 text-xs transition text-left ${
                          selected
                            ? 'border-sky-400 bg-sky-500/15 text-white font-semibold'
                            : 'border-slate-800 bg-[#11141C] text-slate-300 hover:border-slate-700'
                        }`}
                      >
                        <div className="truncate">{font.label}</div>
                      </button>
                    );
                  })}
                  {settings.customFonts.map((cf) => {
                    const selected = settings.fontFamily === cf.id;
                    return (
                      <div key={cf.id} className="relative group">
                        <button
                          type="button"
                          onClick={() => onUpdate({ ...settings, fontFamily: cf.id })}
                          className={`w-full min-h-[42px] rounded-xl border px-3 py-2 text-xs transition text-left pr-7 ${
                            selected
                              ? 'border-sky-400 bg-sky-500/15 text-white font-semibold'
                              : 'border-slate-800 bg-[#11141C] text-slate-300'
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
                          className="absolute right-1.5 top-1/2 -translate-y-1/2 h-6 w-6 rounded flex items-center justify-center text-slate-500 hover:text-rose-400"
                        >
                          <Trash2 className="h-3 w-3" />
                        </button>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Moon+ Font Size Drum Wheel + Quick Color & Background Triggers */}
              <div className="rounded-2xl border border-slate-800/90 bg-[#181C26] p-3.5 space-y-4">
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
                        <span className="text-xs font-semibold text-slate-200 block">Font Size</span>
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
                            className="h-8 w-8 rounded-lg bg-[#10131B] border border-slate-700 flex items-center justify-center text-sky-400 hover:bg-slate-800"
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
                            className="h-8 w-8 rounded-lg bg-[#10131B] border border-slate-700 flex items-center justify-center text-sky-400 hover:bg-slate-800"
                          >
                            <Plus className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      </div>

                      {/* Moon+ Dual-Column Drum Wheel (18 / 19 / 20 . 0 / 5) */}
                      <div
                        data-testid="font-size-drum-wheel"
                        className="flex items-center gap-2 rounded-xl bg-[#11141C] border border-slate-800 px-3 py-1.5 select-none"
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
                            className="text-[11px] text-slate-500 hover:text-slate-300 leading-4"
                          >
                            {whole > 10 ? whole - 1 : ''}
                          </button>
                          <div className="w-full text-center font-mono text-sm font-bold text-white border-y border-sky-400/70 py-0.5 tabular-nums">
                            {whole}
                          </div>
                          <button
                            type="button"
                            aria-label="Next integer font size"
                            onClick={() => setSize(Math.min(36, whole + 1), decimal)}
                            className="text-[11px] text-slate-500 hover:text-slate-300 leading-4"
                          >
                            {whole < 36 ? whole + 1 : ''}
                          </button>
                        </div>

                        <span className="font-mono font-bold text-slate-300">.</span>

                        <div className="flex flex-col items-center w-9">
                          <button
                            type="button"
                            onClick={() => setSize(whole, decimal === 0 ? 5 : 0)}
                            className="text-[11px] text-slate-500 hover:text-slate-300 leading-4"
                          >
                            {decimal === 5 ? '0' : ''}
                          </button>
                          <div className="w-full text-center font-mono text-sm font-bold text-white border-y border-sky-400/70 py-0.5 tabular-nums">
                            {decimal}
                          </div>
                          <button
                            type="button"
                            onClick={() => setSize(whole, decimal === 0 ? 5 : 0)}
                            className="text-[11px] text-slate-500 hover:text-slate-300 leading-4"
                          >
                            {decimal === 0 ? '5' : ''}
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })()}

                {/* Quick Moon+ Color & Background Rows */}
                <div className="grid grid-cols-3 gap-2 pt-1 border-t border-slate-800/80">
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({
                        key: 'textColor',
                        label: 'Font Color',
                        value: draftText,
                      })
                    }
                    className="rounded-xl border border-slate-800 bg-[#11141C] p-2 text-left hover:border-slate-700 transition"
                  >
                    <div className="text-[10px] text-slate-400">Font Color</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <span
                        className="h-4 w-4 rounded border border-slate-600 shrink-0"
                        style={{ backgroundColor: draftText }}
                      />
                      <span className="font-mono text-[10px] text-slate-200 uppercase truncate">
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
                    className="rounded-xl border border-slate-800 bg-[#11141C] p-2 text-left hover:border-slate-700 transition"
                  >
                    <div className="text-[10px] text-slate-400">Background</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <span
                        className="h-4 w-4 rounded border border-slate-600 shrink-0"
                        style={{ backgroundColor: draftBg }}
                      />
                      <span className="font-mono text-[10px] text-slate-200 uppercase truncate">
                        {draftBg}
                      </span>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => setShowBgGalleryModal(true)}
                    className="rounded-xl border border-slate-800 bg-[#11141C] p-2 text-left hover:border-slate-700 transition"
                  >
                    <div className="text-[10px] text-slate-400">Bg Texture</div>
                    <div className="mt-1 flex items-center gap-1.5">
                      <ImageIcon className="h-3.5 w-3.5 text-sky-400 shrink-0" />
                      <span className="text-[10px] font-medium text-slate-200 capitalize truncate">
                        {draftTexture}
                      </span>
                    </div>
                  </button>
                </div>

                {/* Font Scale */}
                <label className="space-y-1.5 block">
                  <div className="flex items-center justify-between text-xs text-slate-300">
                    <span>Font Scale</span>
                    <span className="font-mono tabular-nums text-sky-400">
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
                    className="w-full accent-sky-400 h-2 cursor-pointer"
                  />
                </label>

                {/* Moon+ Style Toggles: Bold, Italic, Underline, Shadow, Hyphenation */}
                <div className="flex flex-wrap gap-2">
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
                        onClick={() => onUpdate({ ...settings, [item.key]: !active })}
                        className={`min-h-[36px] px-3 rounded-xl border text-xs font-medium transition ${
                          active
                            ? 'border-sky-400 bg-sky-500/20 text-sky-300'
                            : 'border-slate-800 bg-[#11141C] text-slate-300 hover:border-slate-700'
                        }`}
                      >
                        {item.label}
                      </button>
                    );
                  })}
                </div>

                {/* Text Alignment */}
                <div className="grid grid-cols-3 gap-2 pt-1">
                  {(
                    [
                      { id: 'left', label: 'Left', icon: AlignLeft },
                      { id: 'justify', label: 'Justify', icon: AlignJustify },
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
                        onClick={() => onUpdate({ ...settings, textAlign: item.id })}
                        className={`min-h-[40px] inline-flex items-center justify-center gap-1.5 rounded-xl border text-xs font-semibold transition ${
                          active
                            ? 'border-sky-400 bg-sky-500/15 text-white'
                            : 'border-slate-800 bg-[#11141C] text-slate-300 hover:border-slate-700'
                        }`}
                      >
                        <Icon className="h-3.5 w-3.5" />
                        {item.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Spacing & 4-Sided Margins with - / + and Reset */}
              <div className="rounded-2xl border border-slate-800/90 bg-[#181C26] p-3.5 space-y-3.5">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-slate-200">Spacing & Margins</span>
                  <button
                    type="button"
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
                    className="inline-flex items-center gap-1 text-[11px] text-slate-400 hover:text-sky-400"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset
                  </button>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Line Spacing</span>
                      <span className="font-mono tabular-nums text-sky-400">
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
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Paragraph Spacing</span>
                      <span className="font-mono tabular-nums text-sky-400">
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
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Left Margin</span>
                      <span className="font-mono tabular-nums text-sky-400">{settings.marginLeft}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={64}
                      step={2}
                      value={settings.marginLeft}
                      onChange={(e) => onUpdate({ ...settings, marginLeft: Number(e.target.value) })}
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Right Margin</span>
                      <span className="font-mono tabular-nums text-sky-400">{settings.marginRight}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={64}
                      step={2}
                      value={settings.marginRight}
                      onChange={(e) => onUpdate({ ...settings, marginRight: Number(e.target.value) })}
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Top Margin</span>
                      <span className="font-mono tabular-nums text-sky-400">{settings.marginTop}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={72}
                      step={2}
                      value={settings.marginTop}
                      onChange={(e) => onUpdate({ ...settings, marginTop: Number(e.target.value) })}
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>

                  <label className="space-y-1.5 block">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Bottom Margin</span>
                      <span className="font-mono tabular-nums text-sky-400">{settings.marginBottom}px</span>
                    </div>
                    <input
                      type="range"
                      min={8}
                      max={72}
                      step={2}
                      value={settings.marginBottom}
                      onChange={(e) => onUpdate({ ...settings, marginBottom: Number(e.target.value) })}
                      className="w-full accent-sky-400 h-2 cursor-pointer"
                    />
                  </label>
                </div>
              </div>

              {/* Reading Navigation Mode + Visual Page Flip Animation Thumbnail Grid */}
              <div className="rounded-2xl border border-slate-800/90 bg-[#181C26] p-3.5 space-y-3.5">
                <div className="grid grid-cols-2 gap-2">
                  {(
                    [
                      { id: 'vertical', title: 'Vertical Scroll', sub: 'Pull-to-Load chapters' },
                      { id: 'paged', title: 'Horizontal Paged', sub: 'Swipe or tap edges' },
                    ] as Array<{ id: ReadingMode; title: string; sub: string }>
                  ).map((mode) => (
                    <button
                      key={mode.id}
                      type="button"
                      onClick={() => onUpdate({ ...settings, readingMode: mode.id })}
                      className={`min-h-[52px] rounded-xl border p-2.5 text-left transition ${
                        settings.readingMode === mode.id
                          ? 'border-sky-400 bg-sky-500/15 text-white'
                          : 'border-slate-800 bg-[#11141C] text-slate-300'
                      }`}
                    >
                      <div className="text-xs font-semibold">{mode.title}</div>
                      <div className="text-[11px] text-slate-400">{mode.sub}</div>
                    </button>
                  ))}
                </div>

                <div className="space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-semibold text-slate-200">Page Flip Animation</span>
                    <span className="text-sky-400 capitalize">{settings.pageAnimation}</span>
                  </div>
                  <div className="grid grid-cols-3 gap-2">
                    {PAGE_ANIM_CARDS.map((card) => {
                      const active = settings.pageAnimation === card.id;
                      return (
                        <button
                          key={card.id}
                          type="button"
                          onClick={() => onUpdate({ ...settings, pageAnimation: card.id })}
                          className={`rounded-xl border p-2 text-left transition flex flex-col gap-1.5 ${
                            active
                              ? 'border-sky-400 ring-1 ring-sky-400 bg-sky-500/15'
                              : 'border-slate-800 bg-[#11141C] hover:border-slate-700'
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
                            <div className="text-[11px] font-semibold text-slate-100 leading-tight">
                              {card.title}
                            </div>
                            <div className="text-[10px] text-slate-400 leading-tight">{card.sub}</div>
                          </div>
                        </button>
                      );
                    })}
                  </div>

                  <label className="space-y-1 block pt-1">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Animation Speed</span>
                      <span className="font-mono tabular-nums text-sky-400">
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
                      className="w-full accent-sky-400 h-2 cursor-pointer"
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
                <span className="text-xs font-medium text-slate-400 block">
                  Theme Presets ({allThemes.length})
                </span>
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
                              ? 'ring-2 ring-sky-400 border-sky-400'
                              : 'border-slate-700/80 hover:border-slate-500'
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
                            className="absolute -top-1.5 -right-1.5 h-6 w-6 rounded-full bg-slate-900 border border-slate-700 text-slate-300 hover:text-rose-400 flex items-center justify-center"
                          >
                            <Trash2 className="h-3 w-3" />
                          </button>
                        )}
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Custom Color Pickers + Texture Transparency & Gallery */}
              <div className="rounded-2xl border border-slate-800 bg-[#0E1117] p-4 space-y-4">
                <div className="flex items-center justify-between">
                  <div className="text-xs font-semibold text-slate-200">Custom Color & Background Studio</div>
                  <button
                    type="button"
                    onClick={() => setShowBgGalleryModal(true)}
                    className="text-xs font-medium text-sky-400 hover:underline"
                  >
                    Texture & Blur Gallery...
                  </button>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  <button
                    type="button"
                    onClick={() =>
                      setColorModalTarget({ key: 'bgColor', label: 'Background Color', value: draftBg })
                    }
                    className="space-y-1.5 block text-xs text-slate-300 text-left"
                  >
                    <span>Background</span>
                    <div className="flex items-center gap-2 rounded-lg border border-slate-800 bg-[#171B24] px-2.5 py-2 hover:border-sky-500/60">
                      <span
                        className="h-5 w-5 rounded border border-slate-600 shrink-0"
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
                    className="space-y-1.5 block text-xs text-slate-300 text-left"
                  >
                    <span>Prose Text</span>
                    <div className="flex items-center gap-2 rounded-lg border border-slate-800 bg-[#171B24] px-2.5 py-2 hover:border-sky-500/60">
                      <span
                        className="h-5 w-5 rounded border border-slate-600 shrink-0"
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
                    className="space-y-1.5 block text-xs text-slate-300 text-left"
                  >
                    <span>Accent</span>
                    <div className="flex items-center gap-2 rounded-lg border border-slate-800 bg-[#171B24] px-2.5 py-2 hover:border-sky-500/60">
                      <span
                        className="h-5 w-5 rounded border border-slate-600 shrink-0"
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
                    className="space-y-1.5 block text-xs text-slate-300 text-left"
                  >
                    <span>Status Text</span>
                    <div className="flex items-center gap-2 rounded-lg border border-slate-800 bg-[#171B24] px-2.5 py-2 hover:border-sky-500/60">
                      <span
                        className="h-5 w-5 rounded border border-slate-600 shrink-0"
                        style={{ backgroundColor: draftFooter }}
                      />
                      <span className="font-mono text-[11px] uppercase">{draftFooter}</span>
                    </div>
                  </button>
                </div>

                {/* Surface Texture & Image + Opacity Slider */}
                <div className="space-y-2.5">
                  <div className="flex items-center justify-between">
                    <span className="text-xs text-slate-400">Surface Texture / Background Image</span>
                    <button
                      type="button"
                      onClick={() => bgImgInputRef.current?.click()}
                      className="text-[11px] text-sky-400 hover:underline font-medium"
                    >
                      + Custom Image
                    </button>
                    <input
                      ref={bgImgInputRef}
                      type="file"
                      accept="image/*"
                      onChange={handleImportBgImage}
                      className="hidden"
                    />
                  </div>
                  <div className="grid grid-cols-3 gap-2">
                    {(['starry', 'paper', 'none'] as TextureMode[]).map((tex) => (
                      <button
                        key={tex}
                        type="button"
                        onClick={() => applyLiveCustomColors({ texture: tex, customBgImage: undefined })}
                        className={`min-h-[40px] rounded-xl border text-xs font-medium capitalize transition ${
                          draftTexture === tex
                            ? 'border-sky-400 bg-sky-500/15 text-white'
                            : 'border-slate-800 bg-[#171B24] text-slate-300'
                        }`}
                      >
                        {tex === 'none' ? 'Solid Flat' : tex === 'starry' ? 'Starry Night' : 'Fine Paper'}
                      </button>
                    ))}
                  </div>

                  <label className="space-y-1 block pt-1">
                    <div className="flex items-center justify-between text-xs text-slate-300">
                      <span>Background Texture Transparency</span>
                      <span className="font-mono tabular-nums text-sky-400">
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
                      className="w-full accent-sky-400 h-2 cursor-pointer"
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
                    className="flex-1 min-h-[42px] rounded-xl border border-slate-800 bg-[#171B24] px-3 text-xs text-slate-100 focus:outline-none focus:border-sky-400"
                  />
                  <button
                    type="button"
                    onClick={saveNamedCustomPreset}
                    className="min-h-[42px] inline-flex items-center gap-1.5 rounded-xl bg-sky-500 px-3.5 text-xs font-semibold text-slate-950 hover:bg-sky-400 transition whitespace-nowrap"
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
              <div className="rounded-2xl border border-slate-800 bg-[#0E1117] p-3.5 space-y-2">
                <div className="text-[10px] font-bold tracking-wider text-slate-500 uppercase">
                  Preview
                </div>
                <div
                  className="rounded-lg px-3 py-2 flex items-center justify-between tabular-nums border"
                  style={{
                    backgroundColor: activeTheme.bgColor,
                    color: activeTheme.footerColor,
                    borderColor: activeTheme.borderColor,
                    fontSize: `${settings.statusBar.fontSize}px`,
                  }}
                >
                  {settings.statusBar.visible ? (
                    <>
                      <span>
                        {settings.statusBar.showBatteryTime
                          ? settings.statusBar.use12Hour
                            ? '09:04 pm'
                            : '21:04'
                          : ''}
                      </span>
                      <span className="truncate mx-2">
                        {settings.statusBar.showChapterName ? 'Chapter 1 ' : ''}
                        {settings.statusBar.showChapterPages ? '(1/16) ' : ''}
                        {settings.statusBar.showTotalPages ? '[1/42]' : ''}
                      </span>
                      <span>{settings.statusBar.showProgress ? '21.8%' : ''}</span>
                    </>
                  ) : (
                    <span className="mx-auto opacity-60">Mini Status Bar Hidden</span>
                  )}
                </div>
              </div>

              {/* Toggles */}
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] divide-y divide-slate-800/80">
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
                    <span className="text-xs font-medium text-slate-200">{item.label}</span>
                    <input
                      type="checkbox"
                      checked={settings.statusBar[item.key]}
                      onChange={(e) => updateStatusBar({ [item.key]: e.target.checked })}
                      className="h-4 w-4 accent-sky-400"
                    />
                  </label>
                ))}
              </div>

              {/* Position, Alignment, Font Size, Margin & Tap Actions */}
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] p-3.5 space-y-3.5">
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => updateStatusBar({ position: 'bottom' })}
                    className={`min-h-[38px] rounded-xl border text-xs font-semibold ${
                      settings.statusBar.position === 'bottom'
                        ? 'border-sky-400 bg-sky-500/15 text-white'
                        : 'border-slate-800 bg-[#11141C] text-slate-300'
                    }`}
                  >
                    Bottom Edge
                  </button>
                  <button
                    type="button"
                    onClick={() => updateStatusBar({ position: 'top' })}
                    className={`min-h-[38px] rounded-xl border text-xs font-semibold ${
                      settings.statusBar.position === 'top'
                        ? 'border-sky-400 bg-sky-500/15 text-white'
                        : 'border-slate-800 bg-[#11141C] text-slate-300'
                    }`}
                  >
                    Top Edge
                  </button>
                </div>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs text-slate-300">
                    <span>Status Font Size</span>
                    <span className="font-mono text-sky-400">{settings.statusBar.fontSize}px</span>
                  </div>
                  <input
                    type="range"
                    min={9}
                    max={15}
                    step={1}
                    value={settings.statusBar.fontSize}
                    onChange={(e) => updateStatusBar({ fontSize: Number(e.target.value) })}
                    className="w-full accent-sky-400 h-2 cursor-pointer"
                  />
                </label>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs text-slate-300">
                    <span>Status Margin</span>
                    <span className="font-mono text-sky-400">{settings.statusBar.margin}px</span>
                  </div>
                  <input
                    type="range"
                    min={4}
                    max={36}
                    step={2}
                    value={settings.statusBar.margin}
                    onChange={(e) => updateStatusBar({ margin: Number(e.target.value) })}
                    className="w-full accent-sky-400 h-2 cursor-pointer"
                  />
                </label>

                <div className="grid grid-cols-2 gap-3 pt-1">
                  <label className="space-y-1 block text-xs">
                    <span className="text-slate-400">Tap Left Action</span>
                    <select
                      value={settings.statusBar.tapLeftAction}
                      onChange={(e) =>
                        updateStatusBar({ tapLeftAction: e.target.value as StatusBarTapAction })
                      }
                      className="w-full min-h-[38px] rounded-xl border border-slate-700 bg-[#11141C] px-2.5 text-xs text-slate-100"
                    >
                      <option value="bookInfo">Book Information</option>
                      <option value="bookmarks">Bookmarks</option>
                      <option value="toc">Contents</option>
                      <option value="none">None</option>
                    </select>
                  </label>
                  <label className="space-y-1 block text-xs">
                    <span className="text-slate-400">Tap Right Action</span>
                    <select
                      value={settings.statusBar.tapRightAction}
                      onChange={(e) =>
                        updateStatusBar({ tapRightAction: e.target.value as StatusBarTapAction })
                      }
                      className="w-full min-h-[38px] rounded-xl border border-slate-700 bg-[#11141C] px-2.5 text-xs text-slate-100"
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
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] divide-y divide-slate-800/80">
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
                      <div className="text-xs font-semibold text-slate-200">{item.title}</div>
                      <div className="text-[11px] text-slate-400">{item.sub}</div>
                    </div>
                    <input
                      type="checkbox"
                      checked={settings[item.key]}
                      onChange={(e) => onUpdate({ ...settings, [item.key]: e.target.checked })}
                      className="h-4 w-4 accent-sky-400 shrink-0"
                    />
                  </label>
                ))}
                {settings.readingRuler && (
                  <div className="px-4 py-3 space-y-3 bg-[#12161E]">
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
                          onClick={() => onUpdate({ ...settings, readingRulerStyle: rs.id })}
                          className={`min-h-[34px] rounded-lg border text-[11px] font-medium transition ${
                            settings.readingRulerStyle === rs.id
                              ? 'border-sky-400 bg-sky-500/15 text-white'
                              : 'border-slate-800 bg-[#181C26] text-slate-300'
                          }`}
                        >
                          {rs.label}
                        </button>
                      ))}
                    </div>
                    <div className="grid grid-cols-2 gap-3">
                      <label className="space-y-1 block">
                        <div className="flex justify-between text-[11px] text-slate-400">
                          <span>Height</span>
                          <span className="font-mono text-sky-400">{settings.readingRulerHeight}px</span>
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
                          className="w-full accent-sky-400 h-1.5 cursor-pointer"
                        />
                      </label>
                      <label className="space-y-1 block">
                        <div className="flex justify-between text-[11px] text-slate-400">
                          <span>Opacity</span>
                          <span className="font-mono text-sky-400">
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
                          className="w-full accent-sky-400 h-1.5 cursor-pointer"
                        />
                      </label>
                    </div>
                  </div>
                )}
              </div>

              {/* Eye Care: Bluelight Filter & Screen Dimmer */}
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] p-3.5 space-y-3">
                <div className="text-xs font-semibold text-slate-200">Eye Care & Screen Dimmer</div>
                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs text-slate-300">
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
                  <div className="flex items-center justify-between text-xs text-slate-300">
                    <span>Screen Dimmer</span>
                    <span className="font-mono text-sky-400">{settings.screenDimmer}%</span>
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
                    className="w-full accent-sky-400 h-2 cursor-pointer"
                  />
                </label>
              </div>

              {/* Gestures, Auto-Scroll & Dictionary Target */}
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] p-3.5 space-y-3">
                <div className="text-xs font-semibold text-slate-200">
                  Edge Gestures, Auto-Scroll & Lookups
                </div>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs text-slate-200">Swipe left edge to adjust brightness</span>
                  <input
                    type="checkbox"
                    checked={settings.leftEdgeBrightness}
                    onChange={(e) =>
                      onUpdate({ ...settings, leftEdgeBrightness: e.target.checked })
                    }
                    className="h-4 w-4 accent-sky-400"
                  />
                </label>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs text-slate-200">Swipe right edge to adjust font size</span>
                  <input
                    type="checkbox"
                    checked={settings.rightEdgeFontSize}
                    onChange={(e) =>
                      onUpdate({ ...settings, rightEdgeFontSize: e.target.checked })
                    }
                    className="h-4 w-4 accent-sky-400"
                  />
                </label>

                <label className="flex items-center justify-between py-1 cursor-pointer">
                  <span className="text-xs text-slate-200">Auto-Scroll Continuous Reader</span>
                  <input
                    type="checkbox"
                    checked={settings.autoScrollEnabled}
                    onChange={(e) =>
                      onUpdate({ ...settings, autoScrollEnabled: e.target.checked })
                    }
                    className="h-4 w-4 accent-sky-400"
                  />
                </label>

                <label className="space-y-1 block">
                  <div className="flex items-center justify-between text-xs text-slate-300">
                    <span>Auto-Scroll Speed</span>
                    <span className="font-mono text-sky-400">{settings.autoScrollSpeed}x</span>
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
                    className="w-full accent-sky-400 h-2 cursor-pointer"
                  />
                </label>

                <div className="space-y-1.5 pt-2">
                  <span className="text-xs font-medium text-slate-400 block">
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
                        onClick={() => onUpdate({ ...settings, preferredLookupApp: item.id })}
                        className={`min-h-[38px] rounded-xl border text-xs font-semibold transition px-2 ${
                          settings.preferredLookupApp === item.id
                            ? 'border-sky-400 bg-sky-500/15 text-white'
                            : 'border-slate-800 bg-[#11141C] text-slate-300'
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
              <div className="rounded-2xl border border-slate-800 bg-[#181C26] p-3.5 space-y-3">
                <div className="flex items-center justify-between">
                  <div>
                    <div className="text-xs font-semibold text-slate-200">
                      9-Grid Screen Tap Events
                    </div>
                    <p className="text-[11px] text-slate-400 mt-0.5">
                      Customize each zone or leave as Whole Screen for default tap-to-turn + double-tap menu.
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() =>
                      onUpdate({
                        ...settings,
                        tapZones: [...DEFAULT_READER_SETTINGS.tapZones],
                      })
                    }
                    className="inline-flex items-center gap-1 text-[11px] text-slate-400 hover:text-sky-400 shrink-0"
                  >
                    <RotateCcw className="h-3 w-3" />
                    Reset
                  </button>
                </div>

                <div
                  data-testid="tap-zone-9grid"
                  className="w-full grid grid-cols-3 gap-2"
                >
                  {settings.tapZones.map((zoneAction, idx) => (
                    <div
                      key={idx}
                      className="min-h-[76px] rounded-xl border border-slate-700/80 bg-[#11141C] p-2 flex flex-col justify-between"
                    >
                      <span className="text-[10px] font-mono text-slate-500">Zone {idx + 1}</span>
                      <select
                        aria-label={`Tap Zone ${idx + 1} action`}
                        value={zoneAction}
                        onChange={(e) => {
                          const next = [...settings.tapZones];
                          next[idx] = e.target.value as TapZoneAction;
                          onUpdate({ ...settings, tapZones: next });
                        }}
                        className="w-full rounded-lg bg-[#1A1F2B] border border-slate-700 px-1.5 py-1 text-[11px] font-medium text-sky-300 focus:outline-none focus:border-sky-400"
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
          onUpdateBackground={(patch) => {
            if ('texture' in patch || 'customBgImage' in patch) {
              applyLiveCustomColors({
                texture: patch.texture ?? draftTexture,
                customBgImage:
                  'customBgImage' in patch ? patch.customBgImage : draftCustomBgImg,
              });
            }
            if (typeof patch.opacity === 'number' || typeof patch.blur === 'number') {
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
