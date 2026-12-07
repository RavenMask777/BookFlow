import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildUiThemeCssVars,
  DEFAULT_UI_THEME,
  isLightHexColor,
  MATERIAL_UI_PRESETS,
  pickContrastTextColor,
  resetTypographyToEpubOriginal,
  resolveUiTheme,
} from './uiThemes';
import { DEFAULT_READER_SETTINGS, sanitizeReaderSettings } from './themes';

test('MATERIAL_UI_PRESETS all include 8 valid hex colors and light/dark variety', () => {
  assert.ok(MATERIAL_UI_PRESETS.length >= 6);
  const darkCount = MATERIAL_UI_PRESETS.filter((p) => !p.isLight).length;
  const lightCount = MATERIAL_UI_PRESETS.filter((p) => p.isLight).length;
  assert.ok(darkCount >= 3);
  assert.ok(lightCount >= 2);

  for (const preset of MATERIAL_UI_PRESETS) {
    for (const value of Object.values(preset.colors)) {
      assert.match(value, /^#[0-9A-Fa-f]{6}$/);
    }
    assert.equal(isLightHexColor(preset.colors.background), preset.isLight);
    assert.equal(
      pickContrastTextColor(preset.colors.primary),
      isLightHexColor(preset.colors.primary) ? '#0B0F17' : '#FFFFFF'
    );
  }
});

test('resolveUiTheme falls back to defaults and merges partial custom colors cleanly', () => {
  const fallback = resolveUiTheme(undefined);
  assert.deepEqual(fallback, DEFAULT_UI_THEME);

  const partialLight = resolveUiTheme({
    presetId: 'custom',
    style: 'crisp',
    colors: {
      ...DEFAULT_UI_THEME.colors,
      primary: '#E11D48',
      background: '#FFFFFF',
    },
  });
  assert.equal(partialLight.style, 'crisp');
  assert.equal(partialLight.isLight, true);
  assert.equal(partialLight.colors.primary, '#E11D48');
  assert.equal(partialLight.colors.surface, DEFAULT_UI_THEME.colors.surface);
});

test('buildUiThemeCssVars generates Material style geometry and sky harmony tokens', () => {
  const violetPreset = MATERIAL_UI_PRESETS.find((p) => p.id === 'm3-violet-dark')!;
  const m3Vars = buildUiThemeCssVars({
    presetId: violetPreset.id,
    style: 'material-you',
    isLight: violetPreset.isLight,
    colors: violetPreset.colors,
  });
  assert.equal(m3Vars['--ui-primary'], violetPreset.colors.primary);
  assert.equal(m3Vars['--color-sky-400'], violetPreset.colors.primary);
  assert.equal(m3Vars['--color-sky-500'], violetPreset.colors.primary);
  assert.equal(m3Vars['--ui-radius-card'], '18px');

  const daylightPreset = MATERIAL_UI_PRESETS.find((p) => p.id === 'm3-indigo-light')!;
  const crispVars = buildUiThemeCssVars({
    presetId: daylightPreset.id,
    style: 'crisp',
    isLight: daylightPreset.isLight,
    colors: daylightPreset.colors,
  });
  assert.equal(crispVars['--ui-radius-card'], '9px');
  assert.equal(crispVars['--ui-elevation'], 'none');
  assert.equal(crispVars['--ui-bg'], daylightPreset.colors.background);
  assert.equal(crispVars['--ui-text'], daylightPreset.colors.text);
});

test('resetTypographyToEpubOriginal restores EPUB defaults while preserving UI and reading themes', () => {
  const customUiTheme = {
    presetId: 'm3-violet-dark',
    style: 'tonal' as const,
    isLight: false,
    colors: MATERIAL_UI_PRESETS.find((p) => p.id === 'm3-violet-dark')!.colors,
  };
  const customized = {
    ...DEFAULT_READER_SETTINGS,
    fontFamily: 'Merriweather',
    usePublisherStyles: false,
    overrideBookColor: true,
    textAlign: 'left' as const,
    fontSize: 24,
    fontScale: 1.35,
    fontWeightBold: true,
    fontItalic: true,
    fontUnderline: true,
    textShadow: true,
    hyphenation: true,
    lineHeight: 2.1,
    paragraphSpacing: 1.8,
    letterSpacing: 0.08,
    indentFirstLine: true,
    trimBlankLines: true,
    bionicReading: true,
    highlightFirstWord: true,
    themeId: 'warm-sepia',
    uiTheme: customUiTheme,
  };

  const reset = resetTypographyToEpubOriginal(customized);
  assert.equal(reset.fontFamily, 'epub-default');
  assert.equal(reset.usePublisherStyles, true);
  assert.equal(reset.overrideBookColor, false);
  assert.equal(reset.textAlign, 'epub-default');
  assert.equal(reset.fontSize, 18);
  assert.equal(reset.fontScale, 1);
  assert.equal(reset.fontWeight, 400);
  assert.equal(reset.fontWeightBold, false);
  assert.equal(reset.fontItalic, false);
  assert.equal(reset.fontUnderline, false);
  assert.equal(reset.textShadow, false);
  assert.equal(reset.hyphenation, false);
  assert.equal(reset.indentFirstLine, false);
  assert.equal(reset.trimBlankLines, false);
  assert.equal(reset.bionicReading, false);
  assert.equal(reset.highlightFirstWord, false);
  assert.equal(reset.themeId, 'warm-sepia');
  assert.deepEqual(reset.uiTheme, customUiTheme);
});

test('DEFAULT_READER_SETTINGS sets 26px horizontal and 36px vertical margin defaults', () => {
  assert.equal(DEFAULT_READER_SETTINGS.marginLeft, 26);
  assert.equal(DEFAULT_READER_SETTINGS.marginRight, 26);
  assert.equal(DEFAULT_READER_SETTINGS.marginTop, 36);
  assert.equal(DEFAULT_READER_SETTINGS.marginBottom, 36);
  assert.equal(DEFAULT_READER_SETTINGS.fontWeight, 400);
});

test('sanitizeReaderSettings clamps out-of-range numbers, rejects NaN, and validates enums', () => {
  const dirty = sanitizeReaderSettings({
    fontSize: 999,
    fontWeight: 640,
    lineHeight: Number.NaN,
    screenDimmer: -2,
    readingMode: 'invalid' as never,
    pageAnimation: 'spin' as never,
    textAlign: 'weird' as never,
    statusBar: {
      ...DEFAULT_READER_SETTINGS.statusBar,
      align: 'top-left' as never,
      position: 'floating' as never,
      fontSize: 40,
    },
  });
  assert.equal(dirty.fontSize, 36);
  assert.equal(dirty.fontWeight, 600);
  assert.equal(dirty.fontWeightBold, true);
  assert.equal(dirty.lineHeight, DEFAULT_READER_SETTINGS.lineHeight);
  assert.equal(dirty.screenDimmer, 0);
  assert.equal(dirty.readingMode, 'vertical');
  assert.equal(dirty.pageAnimation, 'curl');
  assert.equal(dirty.textAlign, 'epub-default');
  assert.equal(dirty.statusBar.align, 'center');
  assert.equal(dirty.statusBar.position, 'bottom');
  assert.equal(dirty.statusBar.fontSize, 18);

  const legacyBold = sanitizeReaderSettings({ fontWeightBold: true });
  assert.equal(legacyBold.fontWeight, 700);
  assert.equal(legacyBold.fontWeightBold, true);

  const decimalAndRight = sanitizeReaderSettings({
    fontSize: 19.5,
    textAlign: 'right',
  });
  assert.equal(decimalAndRight.fontSize, 20);
  assert.equal(decimalAndRight.textAlign, 'right');

  const legacyWithTts = sanitizeReaderSettings({
    tapZones: [
      'tts' as never,
      'nextPage',
      'prevPage',
      'toggleChrome',
      'default',
      'bookmarks',
      'toc',
      'options',
      'none',
    ],
    tts: { enabled: true },
  } as never);
  assert.equal(legacyWithTts.tapZones[0], 'default');
  assert.equal(legacyWithTts.tapZones[1], 'nextPage');
  assert.equal('tts' in legacyWithTts, false);
});
