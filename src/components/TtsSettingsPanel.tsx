import React, { useCallback, useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  Check,
  CircleSlash,
  Gauge,
  Languages,
  Loader2,
  Minus,
  Moon,
  Play,
  Plus,
  Radio,
  RotateCcw,
  Timer,
  Volume2,
} from 'lucide-react';
import { BookRecord, TtsSettings } from '../types/bookflow';
import {
  TtsEngineInfo,
  TtsVoiceInfo,
  availableLanguages,
  describeTtsProblem,
  languageDisplayName,
  primaryLanguage,
} from '../utils/ttsEngine';
import { TtsNarrator } from '../hooks/useTtsNarrator';
import { UiToggleSwitch } from './UiToggleSwitch';

interface TtsSettingsPanelProps {
  tts: TtsSettings;
  onUpdate: (next: TtsSettings) => void;
  book: BookRecord;
  narrator: TtsNarrator;
  engines: TtsEngineInfo[];
  enginesLoading: boolean;
  nativeAvailable: boolean;
  ttsSupported: boolean;
  bookPrefsActive: boolean;
  onToggleBookPrefs: (enabled: boolean) => void;
  onResetBookPrefs: () => void;
  onOpenSystemTtsSettings: () => void;
}

const SectionCard: React.FC<{
  title: string;
  hint?: string;
  action?: React.ReactNode;
  children: React.ReactNode;
}> = ({ title, hint, action, children }) => (
  <div className="bf-ui-card border bf-ui-border rounded-2xl overflow-hidden">
    <div className="flex items-start justify-between gap-2 px-4 py-2.5 border-b bf-ui-border">
      <div>
        <div className="text-xs font-semibold bf-ui-text">{title}</div>
        {hint && <p className="text-[11px] bf-ui-muted mt-0.5 leading-snug">{hint}</p>}
      </div>
      {action}
    </div>
    <div className="divide-y bf-ui-border">{children}</div>
  </div>
);

const SliderRow: React.FC<{
  label: string;
  valueText: string;
  value: number;
  min: number;
  max: number;
  step: number;
  testId?: string;
  onChange: (next: number) => void;
  onCommit?: () => void;
}> = ({ label, valueText, value, min, max, step, testId, onChange }) => {
  const nudge = (delta: number) => {
    const next = Math.min(max, Math.max(min, Number((value + delta).toFixed(2))));
    onChange(next);
  };
  return (
    <div className="space-y-1 px-4 py-3">
      <div className="flex items-center justify-between text-xs">
        <span className="bf-ui-text font-medium">{label}</span>
        <span className="font-mono tabular-nums bf-ui-accent font-semibold">{valueText}</span>
      </div>
      <div className="flex items-center gap-2">
        <button
          type="button"
          aria-label={`Decrease ${label}`}
          onClick={() => nudge(-step)}
          className="h-7 w-7 rounded-lg bf-ui-input border bf-ui-border flex items-center justify-center bf-ui-muted hover:bf-ui-accent shrink-0 transition"
        >
          <Minus className="h-3 w-3" />
        </button>
        <input
          type="range"
          data-testid={testId}
          aria-label={label}
          min={min}
          max={max}
          step={step}
          value={value}
          onChange={(e) => onChange(Number(e.target.value))}
          className="bf-slider flex-1"
        />
        <button
          type="button"
          aria-label={`Increase ${label}`}
          onClick={() => nudge(step)}
          className="h-7 w-7 rounded-lg bf-ui-input border bf-ui-border flex items-center justify-center bf-ui-muted hover:bf-ui-accent shrink-0 transition"
        >
          <Plus className="h-3 w-3" />
        </button>
      </div>
    </div>
  );
};

const SLEEP_PRESETS = [5, 10, 15, 30, 45, 60];

function formatRemaining(ms: number | null): string {
  if (ms === null || ms <= 0) return '0:00';
  const total = Math.round(ms / 1000);
  const minutes = Math.floor(total / 60);
  const seconds = total % 60;
  return `${minutes}:${String(seconds).padStart(2, '0')}`;
}

export const TtsSettingsPanel: React.FC<TtsSettingsPanelProps> = ({
  tts,
  onUpdate,
  book,
  narrator,
  engines,
  enginesLoading,
  nativeAvailable,
  ttsSupported,
  bookPrefsActive,
  onToggleBookPrefs,
  onResetBookPrefs,
  onOpenSystemTtsSettings,
}) => {
  const [showAllVoices, setShowAllVoices] = useState(false);

  const patch = useCallback(
    (partial: Partial<TtsSettings>) => onUpdate({ ...tts, ...partial }),
    [onUpdate, tts]
  );

  const languages = useMemo(() => availableLanguages(narrator.voices), [narrator.voices]);
  const bookLanguage = (book.language || 'en').replace('_', '-');
  const desiredLanguage = tts.language === 'auto' ? bookLanguage : tts.language;
  const desiredPrimary = primaryLanguage(desiredLanguage);
  const languageVoices = useMemo(
    () => narrator.voices.filter((v) => primaryLanguage(v.lang) === desiredPrimary),
    [narrator.voices, desiredPrimary]
  );
  const hasVoiceForLanguage = languageVoices.length > 0;

  const visibleVoices = useMemo(() => {
    const base = languageVoices.length > 0 ? languageVoices : narrator.voices;
    return showAllVoices ? narrator.voices : base;
  }, [languageVoices, narrator.voices, showAllVoices]);

  const statusLabel =
    narrator.status === 'playing'
      ? 'Speaking'
      : narrator.status === 'paused'
        ? 'Paused'
        : narrator.status === 'initializing'
          ? 'Preparing engine'
          : narrator.status === 'error'
            ? 'Engine problem'
            : 'Idle';

  useEffect(() => {
    if (enginesLoading) return;
    // If the saved engine no longer exists (uninstalled), fall back gracefully.
    if (tts.engineId && engines.length > 0 && !engines.some((e) => e.id === tts.engineId)) {
      const fallback = engines.find((e) => e.isDefault) || engines[0];
      patch({ engineId: fallback.id, voiceId: '' });
    }
  }, [engines, enginesLoading, patch, tts.engineId]);

  return (
    <div className="space-y-4" data-testid="tts-settings-panel">
      {!ttsSupported && (
        <div
          data-testid="tts-unavailable-banner"
          className="flex items-start gap-2 rounded-2xl border border-rose-500/40 bg-rose-500/10 px-3 py-2.5 text-[11px] text-rose-300"
        >
          <AlertTriangle className="h-3.5 w-3.5 shrink-0 mt-0.5" />
          <span>
            {narrator.diagnostics
              ? describeTtsProblem(narrator.diagnostics)
              : 'Speech is not available in this build, so narration cannot start.'}
          </span>
        </div>
      )}

      {/* Status + test voice */}
      <div className="bf-ui-card border bf-ui-border rounded-2xl p-3.5 space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <Volume2 className="h-4 w-4 bf-ui-accent shrink-0" />
            <div className="min-w-0">
              <div className="text-xs font-semibold bf-ui-text truncate">
                Narration · {statusLabel}
              </div>
              <div className="text-[11px] bf-ui-muted truncate">
                {narrator.activeVoice
                  ? `${narrator.activeVoice.name} · ${narrator.activeVoice.lang || 'unknown language'}`
                  : 'No voice selected yet'}
              </div>
            </div>
          </div>
          <button
            type="button"
            data-testid="tts-test-voice-btn"
            onClick={() => narrator.speakTestSample()}
            className="min-h-[34px] inline-flex items-center gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-2.5 text-[11px] font-semibold bf-ui-accent shrink-0"
          >
            <Play className="h-3 w-3" />
            Test voice
          </button>
        </div>
        {narrator.errorMessage && (
          <div className="flex items-start gap-1.5 rounded-xl border border-rose-500/40 bg-rose-500/10 px-2.5 py-2 text-[11px] text-rose-300">
            <AlertTriangle className="h-3.5 w-3.5 shrink-0 mt-0.5" />
            <span>{narrator.errorMessage}</span>
          </div>
        )}
        {!narrator.voicesLoading &&
          narrator.voices.length === 0 &&
          !narrator.errorMessage &&
          // Only blame missing voice data when a working engine actually exists.
          (!narrator.diagnostics || narrator.diagnostics.problem === 'no-voices' || narrator.diagnostics.problem === 'no-engines') && (
            <div className="flex items-start gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-2.5 py-2 text-[11px] bf-ui-muted">
              <CircleSlash className="h-3.5 w-3.5 shrink-0 mt-0.5" />
              <span>
                {narrator.diagnostics?.problem === 'no-engines'
                  ? 'The speech bridge found no engines on this device. Install voice data in Android Settings → Accessibility → Text-to-speech output.'
                  : 'No voices are available from this engine. Install voice data in Android Settings → Accessibility → Text-to-speech output.'}
              </span>
            </div>
          )}
        {narrator.status === 'playing' && (
          <div className="text-[11px] bf-ui-muted">
            Reading: <span className="bf-ui-accent">{narrator.chapterTitle || 'this chapter'}</span>
            {narrator.sentenceText ? ` — “${narrator.sentenceText.slice(0, 90)}${narrator.sentenceText.length > 90 ? '…' : ''}”` : ''}
          </div>
        )}
      </div>

      {/* Speech engine */}
      <SectionCard
        title="Speech engine"
        hint="Engines installed on this device. Native Android engines are listed inside the BookFlow Android app."
        action={
          <button
            type="button"
            onClick={narrator.refreshVoices}
            className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
          >
            <RotateCcw className={`h-3 w-3 ${enginesLoading ? 'animate-spin' : ''}`} />
            Refresh
          </button>
        }
      >
        {enginesLoading && (
          <div className="flex items-center gap-2 px-4 py-3 text-[11px] bf-ui-muted">
            <Loader2 className="h-3.5 w-3.5 animate-spin" />
            Detecting engines…
          </div>
        )}
        {!enginesLoading &&
          engines.map((engine) => {
            const selected = engine.id === tts.engineId;
            return (
              <button
                key={engine.id}
                type="button"
                data-testid={`tts-engine-${engine.id}`}
                onClick={() => patch({ engineId: engine.id, voiceId: '' })}
                className="w-full flex items-start justify-between gap-3 px-4 py-3 text-left"
              >
                <div className="min-w-0">
                  <div className="text-xs font-semibold bf-ui-text flex items-center gap-1.5 min-w-0">
                    <Radio className="h-3 w-3 shrink-0 bf-ui-muted" />
                    <span className="truncate">{engine.name}</span>
                    {engine.isDefault && (
                      <span className="shrink-0 text-[9px] font-bold uppercase tracking-wide rounded px-1 py-0.5 bf-ui-input bf-ui-muted">
                        default
                      </span>
                    )}
                  </div>
                  <div className="text-[10.5px] bf-ui-muted truncate mt-0.5">
                    {engine.kind === 'native' ? 'Android TTS engine' : 'Web Speech API'}
                    {engine.requiresNetwork ? ' · needs network' : ''}
                  </div>
                </div>
                <span
                  className={`h-4 w-4 mt-0.5 rounded-full border flex items-center justify-center shrink-0 ${
                    selected ? 'bf-ui-accent-bg border-transparent' : 'bf-ui-border'
                  }`}
                >
                  {selected && <Check className="h-2.5 w-2.5" />}
                </span>
              </button>
            );
          })}
        <div className="px-4 py-3 space-y-2">
          <div className="text-[11px] font-semibold bf-ui-text">Engine check</div>
          <div className="space-y-1 text-[11px]">
            {[
              {
                label: 'Web Speech API in this WebView',
                ok: Boolean(narrator.diagnostics?.webSpeechApi),
                detail: narrator.diagnostics?.webSpeechApi ? 'present' : 'not implemented',
              },
              {
                label: 'Browser voices',
                ok: (narrator.diagnostics?.webVoiceCount ?? 0) > 0,
                detail: `${narrator.diagnostics?.webVoiceCount ?? 0}`,
              },
              {
                label: 'Native speech bridge',
                ok: Boolean(narrator.diagnostics?.nativePlugin),
                detail: narrator.diagnostics?.nativePlugin ? 'installed' : 'not in this build',
              },
              {
                label: 'Android TTS engines',
                ok: (narrator.diagnostics?.nativeEngineCount ?? 0) > 0,
                detail: `${narrator.diagnostics?.nativeEngineCount ?? 0}`,
              },
            ].map((row) => (
              <div key={row.label} className="flex items-center justify-between gap-2">
                <span className="bf-ui-muted">{row.label}</span>
                <span
                  className={`font-mono ${row.ok ? 'bf-ui-accent' : 'text-amber-400'}`}
                >
                  {row.ok ? '✓ ' : '✕ '}
                  {row.detail}
                </span>
              </div>
            ))}
          </div>

          {narrator.diagnostics?.problem === 'plugin-missing' && (
            <p className="text-[10.5px] bf-ui-muted leading-snug">
              Android WebView has no built-in speech, so this APK cannot use your installed
              engines. Build with the plugin in <span className="font-mono">android-plugin/</span>{' '}
              (see its README) to list and use them. Opening BookFlow in Chrome on the same phone
              works today without rebuilding.
            </p>
          )}

          <div className="flex flex-wrap items-center gap-1.5 pt-0.5">
            <button
              type="button"
              onClick={() => void narrator.refreshDiagnostics()}
              className="min-h-[32px] inline-flex items-center gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-2.5 text-[11px] font-semibold bf-ui-muted"
            >
              <RotateCcw className="h-3 w-3" />
              Re-check
            </button>
            <button
              type="button"
              onClick={onOpenSystemTtsSettings}
              className="min-h-[32px] inline-flex items-center gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-2.5 text-[11px] font-semibold bf-ui-accent"
            >
              <Gauge className="h-3 w-3" />
              Open Android TTS settings
            </button>
          </div>
        </div>
      </SectionCard>

      {/* Voice */}
      <SectionCard
        title="Voice"
        hint={`${narrator.voices.length} voice${narrator.voices.length === 1 ? '' : 's'} available from this engine.`}
        action={
          narrator.voices.length > languageVoices.length && languageVoices.length > 0 ? (
            <button
              type="button"
              onClick={() => setShowAllVoices((v) => !v)}
              className="text-[11px] bf-ui-muted hover:bf-ui-accent whitespace-nowrap"
            >
              {showAllVoices ? 'Match language' : 'Show all'}
            </button>
          ) : undefined
        }
      >
        <label className="flex items-center justify-between gap-3 px-4 py-3">
          <div className="min-w-0">
            <div className="text-xs font-semibold bf-ui-text">Use engine default voice</div>
            <div className="text-[11px] bf-ui-muted">
              Let the engine choose the best voice for the language.
            </div>
          </div>
          <UiToggleSwitch
            checked={!tts.voiceId}
            onChange={(checked) => patch({ voiceId: checked ? '' : visibleVoices[0]?.id || '' })}
          />
        </label>
        <div className="px-4 py-3 space-y-1.5">
          <label className="text-[11px] font-medium bf-ui-muted" htmlFor="tts-voice-select">
            Voice
          </label>
          <select
            id="tts-voice-select"
            data-testid="tts-voice-select"
            value={tts.voiceId}
            disabled={visibleVoices.length === 0}
            onChange={(e) => patch({ voiceId: e.target.value })}
            className="w-full rounded-lg bf-ui-input border bf-ui-border px-2 py-1.5 text-[11px] font-medium bf-ui-text focus:outline-none focus:border-[var(--ui-primary)] disabled:opacity-50"
          >
            <option value="">Engine default</option>
            {visibleVoices.map((voice: TtsVoiceInfo) => (
              <option key={voice.id} value={voice.id}>
                {voice.name} · {voice.lang || 'unknown'}
                {voice.localService ? ' · offline' : ' · network'}
              </option>
            ))}
          </select>
          {!hasVoiceForLanguage && narrator.voices.length > 0 && (
            <p className="text-[10.5px] text-amber-400 leading-snug">
              This engine has no voice for {languageDisplayName(desiredLanguage)}. Pick another
              language below, or install the language data in Android settings.
            </p>
          )}
        </div>
      </SectionCard>

      {/* Language */}
      <SectionCard
        title="Language"
        hint="BookFlow starts from the book's declared language when a matching voice exists."
      >
        <div className="px-4 py-3 space-y-1.5">
          <div className="flex items-center gap-1.5 text-[11px] bf-ui-muted">
            <Languages className="h-3 w-3" />
            Book declares:{' '}
            <span className="bf-ui-accent font-mono">{book.language || 'not declared'}</span>
          </div>
          <select
            aria-label="Narration language"
            data-testid="tts-language-select"
            value={tts.language}
            onChange={(e) => patch({ language: e.target.value })}
            className="w-full rounded-lg bf-ui-input border bf-ui-border px-2 py-1.5 text-[11px] font-medium bf-ui-text focus:outline-none focus:border-[var(--ui-primary)]"
          >
            <option value="auto">
              Automatic — follow book language ({bookLanguage})
            </option>
            {languages.map((lang) => (
              <option key={lang} value={lang}>
                {languageDisplayName(lang)}
              </option>
            ))}
          </select>
          <p className="text-[10.5px] bf-ui-muted leading-snug">
            Speaking now with{' '}
            <span className="bf-ui-accent font-mono">{narrator.resolvedLanguage}</span>. Switching
            language mid-sentence is not supported by every engine; BookFlow applies it to the next
            sentence.
          </p>
        </div>
      </SectionCard>

      {/* Rate & pitch */}
      <SectionCard
        title="Rate & pitch"
        hint="Applied to the next sentence immediately — playback does not restart."
      >
        <SliderRow
          label="Speech rate"
          testId="tts-rate-slider"
          valueText={`${tts.rate.toFixed(2)}×`}
          value={tts.rate}
          min={0.5}
          max={3}
          step={0.05}
          onChange={(rate) => patch({ rate })}
        />
        <SliderRow
          label="Pitch"
          testId="tts-pitch-slider"
          valueText={tts.pitch.toFixed(2)}
          value={tts.pitch}
          min={0.5}
          max={2}
          step={0.05}
          onChange={(pitch) => patch({ pitch })}
        />
        <SliderRow
          label="Volume"
          testId="tts-volume-slider"
          valueText={`${Math.round(tts.volume * 100)}%`}
          value={tts.volume}
          min={0}
          max={1}
          step={0.05}
          onChange={(volume) => patch({ volume })}
        />
        <div className="px-4 py-2 text-[10.5px] bf-ui-muted leading-snug">
          Engine behaviour varies: the same rate value can sound different between engines, so
          these are relative values, not standardised speed multipliers.
        </div>
      </SectionCard>

      {/* Follow-along */}
      <SectionCard
        title="Follow-along"
        hint="Highlights the sentence being spoken and keeps it on screen."
      >
        <label className="flex items-center justify-between gap-3 px-4 py-3">
          <div>
            <div className="text-xs font-semibold bf-ui-text">Highlight spoken text</div>
            <div className="text-[11px] bf-ui-muted">
              Sentence-level, with paragraph fallback when mapping is unreliable.
            </div>
          </div>
          <UiToggleSwitch
            checked={tts.highlightEnabled}
            onChange={(highlightEnabled) => patch({ highlightEnabled })}
          />
        </label>
        <div className="px-4 py-3 space-y-1.5">
          <div className="text-[11px] font-medium bf-ui-muted">Highlight granularity</div>
          <div className="grid grid-cols-2 gap-1 rounded-xl bf-ui-input p-1">
            {(
              [
                { id: 'sentence', label: 'Sentence' },
                { id: 'paragraph', label: 'Paragraph' },
              ] as const
            ).map((opt) => (
              <button
                key={opt.id}
                type="button"
                onClick={() => patch({ highlightMode: opt.id })}
                className={`min-h-[32px] rounded-lg text-[11px] font-semibold transition-colors ${
                  tts.highlightMode === opt.id ? 'bf-ui-primary-btn' : 'bf-ui-muted'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
          <p className="text-[10.5px] bf-ui-muted leading-snug">
            In Paged mode BookFlow highlights the spoken sentence and turns to its page using the
            page animation you chose.
          </p>
        </div>
        <label className="flex items-center justify-between gap-3 px-4 py-3">
          <div>
            <div className="text-xs font-semibold bf-ui-text">Follow the spoken text</div>
            <div className="text-[11px] bf-ui-muted">
              Scroll mode: scrolls to the sentence, backing off a few seconds after you scroll by
              hand. Paged mode: turns to its page with your chosen page animation.
            </div>
          </div>
          <UiToggleSwitch checked={tts.autoScroll} onChange={(autoScroll) => patch({ autoScroll })} />
        </label>
        <label className="flex items-center justify-between gap-3 px-4 py-3">
          <div>
            <div className="text-xs font-semibold bf-ui-text">Resume where I stopped</div>
            <div className="text-[11px] bf-ui-muted">
              Otherwise narration restarts at the top of the chapter.
            </div>
          </div>
          <UiToggleSwitch
            checked={tts.resumeBehavior === 'resume'}
            onChange={(checked) =>
              patch({ resumeBehavior: checked ? 'resume' : 'chapter-start' })
            }
          />
        </label>
      </SectionCard>

      {/* Sleep timer */}
      <SectionCard
        title="Sleep timer"
        hint="Sticky: stays set until you choose Off, and re-arms on every play."
        action={
          <span className="inline-flex items-center gap-1 text-[11px] bf-ui-muted whitespace-nowrap">
            <Timer className="h-3 w-3" />
            {narrator.sleep.mode === 'duration'
              ? `${narrator.sleep.minutes}m${narrator.sleep.endsAt ? ` · ${formatRemaining(narrator.sleep.remainingMs)}` : ''}`
              : narrator.sleep.mode === 'chapter-end'
                ? 'chapter end'
                : 'off'}
          </span>
        }
      >
        <div className="px-4 py-3 space-y-2">
          <div className="flex flex-wrap gap-1.5">
            {SLEEP_PRESETS.map((minutes) => (
              <button
                key={minutes}
                type="button"
                data-testid={`tts-sleep-${minutes}`}
                onClick={() => narrator.setSleepMode('duration', minutes)}
                className={`min-h-[32px] px-2.5 rounded-lg border text-[11px] font-semibold transition-colors ${
                  narrator.sleep.mode === 'duration' && narrator.sleep.minutes === minutes
                    ? 'bf-ui-primary-btn border-transparent'
                    : 'bf-ui-input bf-ui-border bf-ui-text'
                }`}
              >
                {minutes}m
              </button>
            ))}
          </div>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              onClick={() => narrator.setSleepMode('chapter-end')}
              className={`flex-1 min-h-[34px] inline-flex items-center justify-center gap-1.5 rounded-xl border text-[11px] font-semibold ${
                narrator.sleep.mode === 'chapter-end'
                  ? 'bf-ui-primary-btn border-transparent'
                  : 'bf-ui-input bf-ui-border bf-ui-text'
              }`}
            >
              <Moon className="h-3 w-3" />
              End of chapter
            </button>
            <button
              type="button"
              onClick={() => narrator.setSleepMode('off')}
              className="min-h-[34px] px-3 rounded-xl border bf-ui-border bf-ui-input text-[11px] font-semibold bf-ui-muted"
            >
              Cancel
            </button>
          </div>
        </div>
      </SectionCard>

      {/* Per-book */}
      <SectionCard
        title="This book"
        hint="Narration preferences can be stored per book, independently of your defaults."
      >
        <label className="flex items-center justify-between gap-3 px-4 py-3">
          <div>
            <div className="text-xs font-semibold bf-ui-text">
              Use this book&apos;s own narration settings
            </div>
            <div className="text-[11px] bf-ui-muted">
              {bookPrefsActive
                ? 'Voice, language, rate and pitch are saved for this book.'
                : 'This book follows your general TTS defaults.'}
            </div>
          </div>
          <UiToggleSwitch checked={bookPrefsActive} onChange={onToggleBookPrefs} />
        </label>
        <div className="px-4 py-3 flex items-center justify-between gap-2">
          <span className="text-[11px] bf-ui-muted">
            Reset this book to your general defaults.
          </span>
          <button
            type="button"
            onClick={onResetBookPrefs}
            className="min-h-[32px] inline-flex items-center gap-1.5 rounded-xl border bf-ui-border bf-ui-input px-2.5 text-[11px] font-semibold bf-ui-accent"
          >
            <RotateCcw className="h-3 w-3" />
            Reset
          </button>
        </div>
      </SectionCard>
    </div>
  );
};
