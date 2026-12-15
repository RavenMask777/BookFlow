import React, { useEffect, useMemo, useRef, useState } from 'react';
import { Check, FileUp, RefreshCw, RotateCcw, Search, Trash2, Upload } from 'lucide-react';
import { ReaderSettings } from '../types/bookflow';
import { DeviceFontEntry, supportsLocalFontAccessApi } from '../utils/deviceFonts';
import { isValidFontBinary, toggleFontFamily } from '../utils/readerFeatures';
import { DEFAULT_READER_SETTINGS } from '../utils/themes';
import { resetTypographyToEpubOriginal } from '../utils/uiThemes';
import {
  CURATED_READING_FONTS,
  HELVETICA_CSS_STACK,
  READING_FONT_CARD_SNIPPET,
  READING_FONT_SAMPLE_PARAGRAPH,
  ReadingFontCategory,
  ReadingFontPreset,
  ensureCategoryFontsStylesheetLoaded,
  ensureReadingFontLoaded,
  findCuratedReadingFont,
  resolveEffectiveBodyWeight,
} from '../utils/readingFonts';
import { UiToggleSwitch } from './UiToggleSwitch';

type FontFilterCategory = 'all' | ReadingFontCategory | 'device';

interface FontLibraryPickerProps {
  settings: ReaderSettings;
  bookEpubFonts: string[];
  bookHasEmbeddedFonts: boolean;
  deviceFonts: DeviceFontEntry[];
  isScanningFonts: boolean;
  onScanSystemFonts: () => void;
  onUpdate: (next: ReaderSettings) => void;
}

const CATEGORY_TABS: Array<{ id: FontFilterCategory; label: string }> = [
  { id: 'all', label: 'All' },
  { id: 'sans', label: 'Sans-serif' },
  { id: 'serif', label: 'Serif' },
  { id: 'rounded', label: 'Rounded' },
  { id: 'device', label: 'Device' },
];

export function fontSlug(family: string): string {
  return family.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
}

export const FontLibraryPicker: React.FC<FontLibraryPickerProps> = ({
  settings,
  bookEpubFonts,
  bookHasEmbeddedFonts,
  deviceFonts,
  isScanningFonts,
  onScanSystemFonts,
  onUpdate,
}) => {
  const [categoryTab, setCategoryTab] = useState<FontFilterCategory>('all');
  const [fontSearch, setFontSearch] = useState('');
  const [previewFamily, setPreviewFamily] = useState<string>(settings.fontFamily || 'epub-default');
  const [isFontDragging, setIsFontDragging] = useState(false);
  const [fontUploadError, setFontUploadError] = useState<string | null>(null);
  const fontFileInputRef = useRef<HTMLInputElement>(null);

  // Sync preview selection when parent setting resets/changes externally
  useEffect(() => {
    setPreviewFamily(settings.fontFamily || 'epub-default');
  }, [settings.fontFamily]);

  // Preload category font CSS once when Font Picker mounts or category changes so previews render in real faces
  useEffect(() => {
    if (categoryTab === 'sans' || categoryTab === 'serif' || categoryTab === 'rounded') {
      ensureCategoryFontsStylesheetLoaded(categoryTab);
    } else if (categoryTab === 'all') {
      ensureCategoryFontsStylesheetLoaded('all');
    }
  }, [categoryTab]);

  // Preload currently previewed font immediately
  useEffect(() => {
    if (previewFamily && previewFamily !== 'epub-default') {
      void ensureReadingFontLoaded(previewFamily);
    }
  }, [previewFamily]);

  const query = fontSearch.trim().toLowerCase();

  const filteredCuratedFonts = useMemo(() => {
    return CURATED_READING_FONTS.filter((font) => {
      if (categoryTab !== 'all' && categoryTab !== 'device' && font.category !== categoryTab) {
        return false;
      }
      if (!query) return true;
      return (
        font.family.toLowerCase().includes(query) ||
        font.categoryLabel.toLowerCase().includes(query) ||
        font.description.toLowerCase().includes(query)
      );
    });
  }, [categoryTab, query]);

  const groupedCurated = useMemo(() => {
    const groups: Array<{ category: ReadingFontCategory; label: string; items: ReadingFontPreset[] }> = [
      { category: 'sans', label: 'Sans-serif', items: [] },
      { category: 'serif', label: 'Serif', items: [] },
      { category: 'rounded', label: 'Rounded & Soft', items: [] },
    ];
    for (const font of filteredCuratedFonts) {
      const target = groups.find((g) => g.category === font.category);
      if (target) target.items.push(font);
    }
    return groups.filter((g) => g.items.length > 0);
  }, [filteredCuratedFonts]);

  const curatedLowerSet = useMemo(
    () => new Set(CURATED_READING_FONTS.map((f) => f.family.toLowerCase())),
    []
  );

  const filteredDeviceFonts = useMemo(() => {
    return deviceFonts.filter((entry) => {
      // Show EPUB fonts and non-duplicate system fonts cleanly
      if (entry.source !== 'epub' && curatedLowerSet.has(entry.family.toLowerCase())) {
        return false;
      }
      if (!query) return true;
      return entry.family.toLowerCase().includes(query);
    });
  }, [deviceFonts, curatedLowerSet, query]);

  // Resolve metadata & CSS font-family stack for the live comparison preview stage
  const previewMeta = useMemo(() => {
    const fam = previewFamily || 'epub-default';
    if (fam === 'epub-default') {
      if (bookHasEmbeddedFonts) {
        const embeddedPrimary = bookEpubFonts[0];
        return {
          id: 'epub-default',
          name: embeddedPrimary ? `${embeddedPrimary} (EPUB Original)` : 'EPUB Original',
          categoryLabel: 'Embedded Book Typography',
          cssStack: embeddedPrimary
            ? `"${embeddedPrimary.replace(/["\\]/g, '')}", ${HELVETICA_CSS_STACK}`
            : HELVETICA_CSS_STACK,
          weightMeta: 'Preserves publisher fonts',
        };
      }
      return {
        id: 'epub-default',
        name: 'Helvetica',
        categoryLabel: 'Sans-serif · Default for books without embedded fonts',
        cssStack: HELVETICA_CSS_STACK,
        weightMeta: 'Regular 400 · Medium 500',
      };
    }

    const custom = settings.customFonts.find((cf) => cf.id === fam);
    if (custom) {
      return {
        id: custom.id,
        name: custom.name,
        categoryLabel: 'Custom Imported Font',
        cssStack: `"BF_${custom.id}", ${HELVETICA_CSS_STACK}`,
        weightMeta: 'Local font file',
      };
    }

    const curated = findCuratedReadingFont(fam);
    if (curated) {
      return {
        id: curated.family,
        name: curated.family,
        categoryLabel: curated.categoryLabel,
        cssStack: curated.cssStack,
        weightMeta: `Weights ${curated.supportedWeights.join(' · ')}`,
      };
    }

    return {
      id: fam,
      name: fam,
      categoryLabel: bookEpubFonts.includes(fam) ? 'EPUB Embedded' : 'Device Font',
      cssStack: `"${fam.replace(/["\\]/g, '')}", ${HELVETICA_CSS_STACK}`,
      weightMeta: 'System / EPUB face',
    };
  }, [previewFamily, bookHasEmbeddedFonts, bookEpubFonts, settings.customFonts]);

  const appliedFamily = settings.fontFamily || 'epub-default';
  const hasPendingPreview = previewMeta.id !== appliedFamily;
  const previewPreset = findCuratedReadingFont(previewMeta.id);
  const previewWeightInfo = resolveEffectiveBodyWeight({
    requestedWeight: settings.fontWeight,
    fontWeightBold: settings.fontWeightBold,
    preset: previewPreset,
  });
  const activeWeight = previewWeightInfo.effectiveWeight;

  const commitFont = (family: string) => {
    void ensureReadingFontLoaded(family);
    setPreviewFamily(family);
    onUpdate({
      ...settings,
      fontFamily: family,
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
        setFontUploadError(
          'Invalid or corrupted font file. Please choose a valid .ttf, .otf, .woff, or .woff2 font.'
        );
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
      setPreviewFamily(newFont.id);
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

  return (
    <div className="px-3.5 pb-3.5 pt-2.5 border-t bf-ui-border space-y-3 bf-ui-input">
      {/* Top Bar: Publisher CSS + Restore Original EPUB */}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <label className="inline-flex items-center gap-2 text-xs font-medium bf-ui-text cursor-pointer min-h-[36px]">
          <span>Load Book CSS</span>
          <UiToggleSwitch
            ariaLabel="Load Book CSS"
            checked={settings.usePublisherStyles}
            onChange={(checked) => onUpdate({ ...settings, usePublisherStyles: checked })}
          />
        </label>
        <button
          type="button"
          data-testid="reset-fonts-section-btn"
          onClick={() => {
            setPreviewFamily(DEFAULT_READER_SETTINGS.fontFamily);
            onUpdate(resetTypographyToEpubOriginal(settings));
          }}
          className="min-h-[34px] inline-flex items-center gap-1.5 text-[11px] font-medium bf-ui-muted hover:bf-ui-accent whitespace-nowrap px-2 rounded-lg bf-ui-hover transition"
        >
          <RotateCcw className="h-3 w-3" />
          Restore EPUB Typography
        </button>
      </div>

      {/* Default / Publisher Mode Selector */}
      <button
        type="button"
        data-testid="font-epub-default-btn"
        aria-pressed={appliedFamily === 'epub-default'}
        onClick={(e) => {
          e.currentTarget.blur();
          commitFont('epub-default');
        }}
        className={`w-full min-h-[44px] rounded-xl border px-3 py-2 text-left transition flex items-center justify-between gap-2 ${
          appliedFamily === 'epub-default' ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
        }`}
      >
        <div className="min-w-0">
          <div className="text-xs font-semibold bf-ui-text">
            {bookHasEmbeddedFonts
              ? 'EPUB Original (Embedded Font)'
              : 'Default Reading Font (Helvetica)'}
          </div>
          <div className="text-[11px] bf-ui-muted truncate">
            {bookHasEmbeddedFonts
              ? `Preserves embedded typography: ${bookEpubFonts.join(', ')}`
              : 'No embedded font files in EPUB · Uses Helvetica with sans-serif fallback'}
          </div>
        </div>
        {appliedFamily === 'epub-default' && <Check className="h-4 w-4 bf-ui-accent shrink-0" />}
      </button>

      {/* Live Sample Paragraph Comparison & Preview-Before-Apply Card */}
      <div
        data-testid="font-live-preview-card"
        className="rounded-xl border bf-ui-border bf-ui-card p-3 space-y-2.5"
      >
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="min-w-0">
            <div className="flex items-center gap-2 text-xs font-semibold bf-ui-text">
              <span data-testid="font-preview-name" className="truncate">
                {previewMeta.name}
              </span>
            </div>
            <div
              data-testid="font-preview-meta"
              className="text-[11px] bf-ui-muted flex items-center gap-1.5 flex-wrap"
            >
              <span>{previewMeta.categoryLabel}</span>
              <span aria-hidden="true">·</span>
              <span>{previewMeta.weightMeta}</span>
            </div>
          </div>
          <div className="flex items-center gap-1.5 shrink-0">
            {hasPendingPreview ? (
              <>
                <button
                  type="button"
                  onClick={() => setPreviewFamily(appliedFamily)}
                  className="min-h-[34px] px-2.5 rounded-lg border bf-ui-border text-[11px] font-medium bf-ui-muted bf-ui-hover transition whitespace-nowrap"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  data-testid="apply-preview-font-btn"
                  onClick={() => commitFont(previewMeta.id)}
                  className="min-h-[34px] px-3 rounded-lg bf-ui-primary-btn text-[11px] font-semibold transition whitespace-nowrap"
                >
                  Apply Font
                </button>
              </>
            ) : (
              <span className="text-[11px] font-semibold bf-ui-accent whitespace-nowrap">
                Applied
              </span>
            )}
          </div>
        </div>

        <p
          data-testid="font-preview-sample-text"
          className="text-[14.5px] leading-[1.65] bf-ui-text pt-1.5 border-t bf-ui-border"
          style={{
            fontFamily: previewMeta.cssStack,
            fontWeight: activeWeight,
          }}
        >
          {READING_FONT_SAMPLE_PARAGRAPH}
        </p>
      </div>

      {/* Search + Category Filter Tabs */}
      <div className="space-y-2">
        <div className="relative">
          <Search className="h-3.5 w-3.5 bf-ui-muted absolute left-2.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            aria-label="Filter reading fonts"
            value={fontSearch}
            onChange={(e) => setFontSearch(e.target.value)}
            placeholder="Search Helvetica, Literata, Nunito..."
            className="bf-ui-card w-full min-h-[38px] border bf-ui-border rounded-xl pl-8 pr-3 text-xs focus:outline-none"
          />
        </div>

        <div
          data-testid="font-category-tabs"
          className="flex items-center gap-1 overflow-x-auto bf-no-scrollbar p-1 rounded-xl bf-ui-card border bf-ui-border"
        >
          {CATEGORY_TABS.map((tab) => {
            const active = categoryTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                data-testid={`font-cat-${tab.id}`}
                aria-pressed={active}
                onClick={() => setCategoryTab(tab.id)}
                className={`min-h-[34px] flex-1 px-2.5 rounded-lg text-[11px] font-semibold transition whitespace-nowrap shrink-0 ${
                  active ? 'bf-ui-primary-btn' : 'bf-ui-muted bf-ui-hover'
                }`}
              >
                {tab.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Curated Font Catalog (Displayed in Each Font's Actual Typeface) */}
      {categoryTab !== 'device' && (
        <div
          data-testid="curated-fonts-list"
          className="max-h-72 overflow-y-auto rounded-xl border bf-ui-card bf-ui-border divide-y bf-ui-border"
        >
          {groupedCurated.length === 0 ? (
            <div className="px-3 py-4 text-center text-xs bf-ui-muted">
              No curated fonts match your search.
            </div>
          ) : (
            groupedCurated.map((group) => (
              <div key={group.category} className="divide-y bf-ui-border">
                <div className="px-3 py-1.5 text-[11px] font-semibold bf-ui-muted bg-black/[0.04] dark:bg-white/[0.03] flex items-center justify-between">
                  <span>{group.label}</span>
                  <span className="tabular-nums">{group.items.length}</span>
                </div>
                {group.items.map((font) => {
                  const isApplied = appliedFamily === font.family;
                  const isPreviewing = previewMeta.id === font.family;
                  return (
                    <div
                      key={font.family}
                      data-testid={`font-row-${fontSlug(font.family)}`}
                      className={`px-3 py-2.5 flex items-center justify-between gap-2.5 transition ${
                        isApplied
                          ? 'bf-ui-option-active'
                          : isPreviewing
                            ? 'bg-black/[0.05] dark:bg-white/[0.05]'
                            : 'bf-ui-hover'
                      }`}
                    >
                      <button
                        type="button"
                        data-testid={`font-preview-btn-${fontSlug(font.family)}`}
                        aria-pressed={isPreviewing}
                        onClick={() => {
                          void ensureReadingFontLoaded(font.family);
                          setPreviewFamily(font.family);
                        }}
                        className="flex-1 min-w-0 text-left space-y-0.5 py-0.5"
                      >
                        <div className="flex items-baseline gap-2 min-w-0">
                          <span
                            className="text-sm font-medium bf-ui-text truncate"
                            style={{ fontFamily: font.cssStack }}
                          >
                            {font.family}
                          </span>
                          <span className="text-[10.5px] bf-ui-muted shrink-0">
                            {font.categoryLabel}
                          </span>
                        </div>
                        <div
                          className="text-xs bf-ui-muted truncate"
                          style={{ fontFamily: font.cssStack, fontWeight: 400 }}
                        >
                          {READING_FONT_CARD_SNIPPET}
                        </div>
                      </button>

                      <button
                        type="button"
                        data-testid={`font-apply-btn-${fontSlug(font.family)}`}
                        aria-label={isApplied ? `${font.family} active` : `Apply ${font.family}`}
                        onClick={() => {
                          if (isApplied) {
                            commitFont('epub-default');
                          } else {
                            commitFont(font.family);
                          }
                        }}
                        className={`min-h-[34px] px-2.5 rounded-lg text-[11px] font-semibold transition whitespace-nowrap shrink-0 flex items-center gap-1 ${
                          isApplied
                            ? 'bf-ui-primary-btn'
                            : 'border bf-ui-border bf-ui-input bf-ui-accent bf-ui-hover'
                        }`}
                      >
                        {isApplied ? (
                          <>
                            <Check className="h-3 w-3" />
                            Active
                          </>
                        ) : (
                          'Apply'
                        )}
                      </button>
                    </div>
                  );
                })}
              </div>
            ))
          )}
        </div>
      )}

      {/* Custom Imported Fonts */}
      <div
        data-testid="font-dropzone"
        onDragOver={(e) => {
          e.preventDefault();
          setIsFontDragging(true);
        }}
        onDragLeave={() => setIsFontDragging(false)}
        onDrop={handleFontDrop}
        className={`rounded-xl border border-dashed p-2.5 transition flex items-center justify-between gap-3 ${
          isFontDragging ? 'bf-ui-option-active' : 'bf-ui-card'
        }`}
      >
        <div className="flex items-center gap-2 min-w-0">
          <Upload className="h-4 w-4 bf-ui-accent shrink-0" />
          <div className="min-w-0">
            <div className="text-xs font-medium bf-ui-text truncate">Import Custom Font</div>
            <div className="text-[10px] bf-ui-muted">.TTF, .OTF, .WOFF, .WOFF2</div>
          </div>
        </div>
        <button
          type="button"
          onClick={() => fontFileInputRef.current?.click()}
          className="min-h-[34px] inline-flex items-center gap-1 rounded-lg border bf-ui-border bf-ui-input px-2.5 text-[11px] font-medium bf-ui-accent hover:border-[var(--ui-primary)] transition shrink-0"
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

      {settings.customFonts.length > 0 && (
        <div className="grid grid-cols-2 gap-2">
          {settings.customFonts.map((cf) => {
            const selected = appliedFamily === cf.id;
            return (
              <div key={cf.id} className="relative">
                <button
                  type="button"
                  aria-pressed={selected}
                  onClick={(e) => {
                    e.currentTarget.blur();
                    const nextFam = toggleFontFamily(appliedFamily, cf.id);
                    commitFont(nextFam);
                  }}
                  style={{ fontFamily: `"BF_${cf.id}", serif` }}
                  className={`w-full min-h-[38px] rounded-xl border px-3 py-1.5 text-xs transition text-left pr-8 ${
                    selected ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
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
                        appliedFamily === cf.id
                          ? DEFAULT_READER_SETTINGS.fontFamily
                          : appliedFamily,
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
      )}

      {/* Embedded EPUB & Additional Device Fonts */}
      {(categoryTab === 'device' || categoryTab === 'all') && (
        <div className="space-y-2 pt-1 border-t bf-ui-border">
          <div className="flex items-center justify-between gap-2">
            <span className="text-[11px] font-medium bf-ui-muted">
              Embedded &amp; Device Fonts ({filteredDeviceFonts.length})
            </span>
            <button
              type="button"
              onClick={onScanSystemFonts}
              disabled={isScanningFonts}
              className="inline-flex items-center gap-1 text-[11px] font-medium bf-ui-accent hover:underline disabled:opacity-50 min-h-[30px]"
            >
              <RefreshCw className={`h-3 w-3 ${isScanningFonts ? 'animate-spin' : ''}`} />
              {supportsLocalFontAccessApi() ? 'Scan System' : 'Refresh'}
            </button>
          </div>

          <div
            data-testid="device-fonts-list"
            className="max-h-36 overflow-y-auto rounded-xl border bf-ui-card bf-ui-border divide-y bf-ui-border"
          >
            {filteredDeviceFonts.length === 0 ? (
              <div className="px-3 py-3 text-center text-[11px] bf-ui-muted">
                No extra system or embedded EPUB fonts detected.
              </div>
            ) : (
              filteredDeviceFonts.map((entry) => {
                const selected = appliedFamily === entry.family;
                const sourceLabel =
                  entry.source === 'epub'
                    ? 'EPUB Embedded'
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
                      const nextFam = toggleFontFamily(appliedFamily, entry.family);
                      commitFont(nextFam);
                    }}
                    className={`w-full min-h-[40px] px-3 py-1.5 flex items-center justify-between gap-2 text-left transition ${
                      selected ? 'bf-ui-option-active font-semibold' : 'bf-ui-muted bf-ui-hover'
                    }`}
                  >
                    <span
                      className="text-xs truncate"
                      style={{ fontFamily: `"${entry.family}", sans-serif` }}
                    >
                      {entry.family}
                    </span>
                    <div className="flex items-center gap-2 shrink-0 text-[10.5px]">
                      <span className="bf-ui-muted">{sourceLabel}</span>
                      {selected && <Check className="h-3.5 w-3.5 bf-ui-accent" />}
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>
      )}
    </div>
  );
};
