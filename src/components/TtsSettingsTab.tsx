import React from 'react';
import {
  AlertCircle,
  ExternalLink,
  Minus,
  Moon,
  Pause,
  Play,
  Plus,
  RefreshCw,
  RotateCcw,
  Square,
  Volume2,
} from 'lucide-react';
import { ReaderSettings, TtsResumeAfterCallPolicy, TtsSleepTimerMode } from '../types/bookflow';
import { DEFAULT_TTS_SETTINGS } from '../utils/themes';
import {
  SUPPORTED_TTS_LANGUAGES,
  formatRemainingTimer,
  ttsBridge,
} from '../utils/ttsEngine';
import { useTtsSession } from '../hooks/useTtsSession';
import { UiToggleSwitch } from './UiToggleSwitch';

export type TtsSessionController = ReturnType<typeof useTtsSession>;

interface TtsSettingsTabProps {
  settings: ReaderSettings;
  onUpdateSettings: (next: ReaderSettings) => void;
  ttsSession?: TtsSessionController | null;
  bookLanguage?: string;
  onRequestCloseSheet?: () => void;
}

const SPEED_PRESETS = [0.85, 1.0, 1.25, 1.5, 1.75, 2.0];
const SLEEP_DURATIONS = [15, 30, 45, 60];

export const TtsSettingsTab: React.FC<TtsSettingsTabProps> = ({
  settings,
  onUpdateSettings,
  ttsSession,
  bookLanguage,
  onRequestCloseSheet,
}) => {
  const ttsSettings = settings.tts;
  const effectiveEngineId = ttsSession ? ttsSession.effectiveConfig.engineId : ttsSettings.engineId;
  const effectiveVoiceUri = ttsSession ? ttsSession.effectiveConfig.voiceUri : ttsSettings.voiceUri;
  const effectiveLanguage = ttsSession ? ttsSession.effectiveConfig.language : ttsSettings.language;
  const effectiveRate = ttsSession ? ttsSession.effectiveConfig.rate : ttsSettings.rate;
  const effectivePitch = ttsSession ? ttsSession.effectiveConfig.pitch : ttsSettings.pitch;

  const status =
    ttsSession?.status ??
    (!ttsSettings.enabled
      ? 'disabled'
      : ttsBridge.getCapabilities().available
        ? 'idle'
        : 'unavailable');
  const capabilities = ttsSession?.capabilities ?? ttsBridge.getCapabilities();
  const engines = ttsSession?.engines ?? [];
  const voices = ttsSession?.voices ?? [];
  const resolvedLang = ttsSession?.resolvedLang ?? {
    effectiveLang: bookLanguage || 'en-US',
    source: 'fallback' as const,
  };
  const voiceSelection = ttsSession?.voiceSelection;
  const sleepTimer = ttsSession?.sleepTimer;
  const sleepRemainingMs = ttsSession?.sleepRemainingMs ?? 0;

  const updateGlobalTts = (patch: Partial<typeof settings.tts>) => {
    onUpdateSettings({
      ...settings,
      tts: {
        ...settings.tts,
        ...patch,
      },
    });
  };

  const statusBadgeText: Record<typeof status, string> = {
    disabled: 'Disabled',
    idle: 'Idle',
    initializing: 'Initializing',
    speaking: 'Speaking',
    paused: 'Paused',
    interrupted: 'Call Pause',
    stopped: 'Stopped',
    unavailable: 'Unavailable',
  };

  const matchQualityText = (() => {
    if (!ttsSettings.enabled) return 'Turn on Text-to-Speech above to load device voices.';
    if (!voiceSelection) return null;
    if (voiceSelection.matchQuality === 'preferred') return 'Selected voice active';
    if (voiceSelection.matchQuality === 'exact') return `Exact language match (${resolvedLang.effectiveLang})`;
    if (voiceSelection.matchQuality === 'base') return `Base language match (${resolvedLang.effectiveLang})`;
    if (voiceSelection.matchQuality === 'fallback')
      return `No exact voice for ${resolvedLang.effectiveLang}; using fallback voice`;
    return 'No speech voices loaded yet — tap Refresh Voices';
  })();

  const stepRate = (delta: number) => {
    const next = Number(Math.min(2.5, Math.max(0.5, effectiveRate + delta)).toFixed(2));
    if (ttsSession) ttsSession.setLiveRate(next);
    else updateGlobalTts({ rate: next });
  };

  const stepPitch = (delta: number) => {
    const next = Number(Math.min(2.0, Math.max(0.5, effectivePitch + delta)).toFixed(2));
    if (ttsSession) ttsSession.setLivePitch(next);
    else updateGlobalTts({ pitch: next });
  };

  return (
    <div className="space-y-4" data-testid="tts-settings-tab">
      {/* Opt-In Activation & System Controls */}
      <div className="bf-ui-card border divide-y bf-ui-border overflow-hidden">
        <div className="px-3.5 py-2.5 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <Volume2 className="h-4 w-4 bf-ui-accent shrink-0" />
            <span className="text-xs font-semibold bf-ui-text truncate">
              Read Aloud (Opt-In)
            </span>
          </div>
          <span
            data-testid="tts-status-badge"
            className={`px-2 py-0.5 rounded-md text-[10.5px] font-semibold border ${
              status === 'speaking'
                ? 'bf-ui-option-active'
                : status === 'unavailable'
                  ? 'border-rose-500/40 bg-rose-500/10 text-rose-400'
                  : 'bf-ui-input bf-ui-muted'
            }`}
          >
            {statusBadgeText[status]}
          </span>
        </div>

        <label className="flex items-center justify-between gap-3 px-3.5 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-medium bf-ui-text">Enable Text-to-Speech</div>
            <div className="text-[11px] bf-ui-muted">
              Keep OFF to read silently without initializing speech engines or media controls. Saved voice &amp; speed settings stay intact.
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-master-toggle"
            ariaLabel="Enable Text-to-Speech"
            checked={ttsSettings.enabled}
            onChange={(checked) => {
              updateGlobalTts({ enabled: checked });
              if (!checked && !ttsSession) {
                void ttsBridge.stop(false);
              }
            }}
          />
        </label>

        <label
          className={`flex items-center justify-between gap-3 px-3.5 py-3 ${
            ttsSettings.enabled ? 'cursor-pointer' : 'opacity-55'
          }`}
        >
          <div>
            <div className="text-xs font-medium bf-ui-text">Show TTS playback notification</div>
            <div className="text-[11px] bf-ui-muted">
              Only appears while narration is actively speaking or paused
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-notification-toggle"
            ariaLabel="Show TTS playback notification"
            disabled={!ttsSettings.enabled}
            checked={ttsSettings.showNotification}
            onChange={(checked) => updateGlobalTts({ showNotification: checked })}
          />
        </label>

        <label
          className={`flex items-center justify-between gap-3 px-3.5 py-3 ${
            ttsSettings.enabled ? 'cursor-pointer' : 'opacity-55'
          }`}
        >
          <div>
            <div className="text-xs font-medium bf-ui-text">Enable lock-screen playback controls</div>
            <div className="text-[11px] bf-ui-muted">
              Allow media transport controls on lock screen during active playback
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-lockscreen-toggle"
            ariaLabel="Enable lock-screen playback controls"
            disabled={!ttsSettings.enabled}
            checked={ttsSettings.lockScreenControls}
            onChange={(checked) => updateGlobalTts({ lockScreenControls: checked })}
          />
        </label>

        <label
          className={`flex items-center justify-between gap-3 px-3.5 py-3 ${
            ttsSettings.enabled ? 'cursor-pointer' : 'opacity-55'
          }`}
        >
          <div>
            <div className="text-xs font-medium bf-ui-text">Allow background TTS playback</div>
            <div className="text-[11px] bf-ui-muted">
              Keep reading when switching apps or locking screen (Android requires a playback notification during background playback)
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-background-toggle"
            ariaLabel="Allow background TTS playback"
            disabled={!ttsSettings.enabled}
            checked={ttsSettings.allowBackgroundPlayback}
            onChange={(checked) => updateGlobalTts({ allowBackgroundPlayback: checked })}
          />
        </label>
      </div>

      {/* Engine Status & Quick Playback Controls */}
      <div className="bf-ui-card border p-3.5 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <Volume2 className="h-4 w-4 bf-ui-accent shrink-0" />
            <span className="text-xs font-semibold bf-ui-text truncate">
              Playback Controls
            </span>
          </div>
        </div>

        {(ttsSession?.statusNotice || status === 'unavailable') && (
          <div
            role="status"
            data-testid="tts-status-notice"
            className="flex items-start gap-2 rounded-xl border bf-ui-border bf-ui-input px-3 py-2 text-[11px] bf-ui-muted"
          >
            <AlertCircle className="h-3.5 w-3.5 shrink-0 mt-0.5 bf-ui-accent" />
            <span>
              {ttsSession?.statusNotice ||
                capabilities.reason ||
                'Speech synthesis is unavailable in this environment.'}
            </span>
          </div>
        )}

        <div className="flex flex-wrap items-center gap-2">
          {ttsSession && (
            <>
              <button
                type="button"
                data-testid="tts-tab-play-btn"
                disabled={!capabilities.available || !ttsSettings.enabled}
                onClick={() => {
                  const wasSpeaking = status === 'speaking';
                  void ttsSession.togglePlayPause();
                  if (!wasSpeaking) {
                    onRequestCloseSheet?.();
                  }
                }}
                className="bf-ui-primary-btn min-h-[38px] px-3.5 inline-flex items-center gap-1.5 text-xs font-semibold transition disabled:opacity-50"
              >
                {status === 'speaking' ? (
                  <>
                    <Pause className="h-3.5 w-3.5" />
                    Pause
                  </>
                ) : (
                  <>
                    <Play className="h-3.5 w-3.5" />
                    {status === 'paused' || status === 'interrupted' ? 'Resume' : 'Start Reading'}
                  </>
                )}
              </button>
              {(status === 'speaking' || status === 'paused' || status === 'interrupted') && (
                <button
                  type="button"
                  data-testid="tts-tab-stop-btn"
                  onClick={() => void ttsSession.stopTts()}
                  className="min-h-[38px] px-3 rounded-xl border bf-ui-border bf-ui-option inline-flex items-center gap-1.5 text-xs font-semibold text-rose-400"
                >
                  <Square className="h-3 w-3 fill-current" />
                  Stop
                </button>
              )}
            </>
          )}

          <button
            type="button"
            data-testid="tts-test-voice-btn"
            disabled={!capabilities.available || !ttsSettings.enabled}
            onClick={() => {
              if (!ttsSettings.enabled) return;
              if (ttsSession) {
                void ttsSession.testVoice();
              } else {
                void ttsBridge.speakUtterance({
                  utteranceId: `bf_preview_${Date.now()}`,
                  text: 'BookFlow voice preview. Balanced narration for comfortable reading.',
                  engineId: effectiveEngineId,
                  voiceId: effectiveVoiceUri,
                  language: resolvedLang.effectiveLang,
                  rate: effectiveRate,
                  pitch: effectivePitch,
                  bookId: 'preview',
                  bookTitle: 'Preview',
                  chapterTitle: 'Preview',
                  progressPercent: 0,
                  resumeAfterCallPolicy: ttsSettings.resumeAfterCallPolicy,
                  ttsEnabled: true,
                  showNotification: false,
                  lockScreenControls: false,
                  allowBackgroundPlayback: false,
                  isPreview: true,
                });
              }
            }}
            className="min-h-[38px] px-3 rounded-xl border bf-ui-option inline-flex items-center gap-1.5 text-xs font-semibold bf-ui-accent disabled:opacity-50"
          >
            <Volume2 className="h-3.5 w-3.5" />
            Test Voice
          </button>

          {capabilities.canOpenDeviceTtsSettings && (
            <button
              type="button"
              data-testid="tts-open-device-settings-btn"
              onClick={() => void ttsBridge.openDeviceTtsSettings()}
              className="min-h-[38px] px-3 rounded-xl border bf-ui-option inline-flex items-center gap-1.5 text-xs font-medium bf-ui-muted hover:bf-ui-text"
            >
              <ExternalLink className="h-3.5 w-3.5" />
              System TTS Settings
            </button>
          )}
        </div>
      </div>

      {/* Speech Engine, Language & Voice */}
      <div className="bf-ui-card border p-3.5 space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs font-semibold bf-ui-text">Voice &amp; Speech Engine</span>
          {ttsSession && (
            <button
              type="button"
              data-testid="tts-refresh-voices-btn"
              disabled={!ttsSettings.enabled}
              onClick={() => void ttsSession.refreshVoices(effectiveEngineId)}
              className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent disabled:opacity-50"
            >
              <RefreshCw className="h-3 w-3" />
              Refresh Voices
            </button>
          )}
        </div>

        <label className="block space-y-1">
          <span className="text-[11px] bf-ui-muted block">Speech Engine</span>
          <select
            aria-label="Speech Engine"
            data-testid="tts-engine-select"
            disabled={!capabilities.canSelectEngine && engines.length <= 1}
            value={effectiveEngineId}
            onChange={(e) => {
              const nextEngine = e.target.value;
              if (ttsSession) ttsSession.updateEffectiveSetting({ engineId: nextEngine, voiceUri: '' });
              else updateGlobalTts({ engineId: nextEngine, voiceUri: '' });
            }}
            className="bf-ui-input w-full min-h-[38px] border px-2.5 text-xs disabled:opacity-70"
          >
            {engines.length === 0 ? (
              <option value={effectiveEngineId}>
                {capabilities.platform === 'android-native'
                  ? 'Android System Speech Engine'
                  : 'Browser System Speech'}
              </option>
            ) : (
              engines.map((eng, idx) => (
                <option key={`${eng.id}::${idx}`} value={eng.id}>
                  {eng.label}
                  {eng.isDefault ? ' (Default)' : ''}
                </option>
              ))
            )}
          </select>
        </label>

        <label className="block space-y-1">
          <div className="flex items-center justify-between text-[11px]">
            <span className="bf-ui-muted">Narration Language</span>
            <span className="bf-ui-accent font-mono">
              {resolvedLang.source === 'book-metadata'
                ? `EPUB: ${resolvedLang.effectiveLang}`
                : resolvedLang.effectiveLang}
            </span>
          </div>
          <select
            aria-label="Narration Language"
            data-testid="tts-language-select"
            value={effectiveLanguage}
            onChange={(e) => {
              if (ttsSession) ttsSession.setLanguageAndRestartIfSpeaking(e.target.value);
              else updateGlobalTts({ language: e.target.value, voiceUri: '' });
            }}
            className="bf-ui-input w-full min-h-[38px] border px-2.5 text-xs"
          >
            {SUPPORTED_TTS_LANGUAGES.map((lang) => (
              <option key={lang.code} value={lang.code}>
                {lang.label}
              </option>
            ))}
          </select>
        </label>

        <label className="block space-y-1">
          <span className="text-[11px] bf-ui-muted block">Voice</span>
          <select
            aria-label="Voice"
            data-testid="tts-voice-select"
            value={effectiveVoiceUri}
            onChange={(e) => {
              if (ttsSession) ttsSession.setVoiceAndRestartIfSpeaking(e.target.value);
              else updateGlobalTts({ voiceUri: e.target.value });
            }}
            className="bf-ui-input w-full min-h-[38px] border px-2.5 text-xs"
          >
            <option value="">
              Auto ({voiceSelection?.voice ? voiceSelection.voice.name : 'System Default'})
            </option>
            {voices.map((v, idx) => (
              <option key={`${v.id}::${idx}`} value={v.id}>
                {v.name} ({v.lang}) {v.localService ? '[Offline]' : '[Network]'}
              </option>
            ))}
          </select>
          {matchQualityText && (
            <span className="text-[10.5px] bf-ui-muted block pt-0.5">{matchQualityText}</span>
          )}
        </label>
      </div>

      {/* Speech Rate & Pitch */}
      <div className="bf-ui-card border p-3.5 space-y-3.5">
        <div className="flex items-center justify-between gap-2">
          <span className="text-xs font-semibold bf-ui-text">Speed &amp; Pitch</span>
          <button
            type="button"
            data-testid="tts-reset-speed-pitch-btn"
            onClick={() => {
              if (ttsSession) {
                ttsSession.setLiveRate(DEFAULT_TTS_SETTINGS.rate);
                ttsSession.setLivePitch(DEFAULT_TTS_SETTINGS.pitch);
              } else {
                updateGlobalTts({
                  rate: DEFAULT_TTS_SETTINGS.rate,
                  pitch: DEFAULT_TTS_SETTINGS.pitch,
                });
              }
            }}
            className="inline-flex items-center gap-1 text-[11px] bf-ui-muted hover:bf-ui-accent"
          >
            <RotateCcw className="h-3 w-3" />
            Reset
          </button>
        </div>

        {/* Speech Rate */}
        <div className="space-y-1.5">
          <div className="flex items-center justify-between text-xs">
            <span className="bf-ui-text font-medium">Speech Rate</span>
            <span className="font-mono tabular-nums bf-ui-accent font-semibold" data-testid="tts-rate-value">
              {effectiveRate.toFixed(2)}x
            </span>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              aria-label="Decrease Speech Rate"
              onClick={() => stepRate(-0.05)}
              className="h-7 w-7 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-muted hover:bf-ui-accent bf-ui-hover shrink-0 transition"
            >
              <Minus className="h-3 w-3" />
            </button>
            <input
              type="range"
              aria-label="Speech Rate"
              data-testid="tts-rate-slider"
              min={0.5}
              max={2.5}
              step={0.05}
              value={effectiveRate}
              onChange={(e) => {
                const v = Number(e.target.value);
                if (ttsSession) ttsSession.setLiveRate(v);
                else updateGlobalTts({ rate: v });
              }}
              className="bf-slider flex-1"
            />
            <button
              type="button"
              aria-label="Increase Speech Rate"
              onClick={() => stepRate(0.05)}
              className="h-7 w-7 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-muted hover:bf-ui-accent bf-ui-hover shrink-0 transition"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
          <div className="grid grid-cols-6 gap-1 pt-0.5">
            {SPEED_PRESETS.map((spd) => {
              const active = Math.abs(effectiveRate - spd) < 0.03;
              return (
                <button
                  key={spd}
                  type="button"
                  onClick={() => {
                    if (ttsSession) ttsSession.setLiveRate(spd);
                    else updateGlobalTts({ rate: spd });
                  }}
                  className={`min-h-[30px] rounded-lg border text-[10.5px] font-mono transition ${
                    active ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
                  }`}
                >
                  {spd}x
                </button>
              );
            })}
          </div>
        </div>

        {/* Pitch */}
        <div className="space-y-1">
          <div className="flex items-center justify-between text-xs">
            <span className="bf-ui-text font-medium">Pitch</span>
            <span className="font-mono tabular-nums bf-ui-accent font-semibold" data-testid="tts-pitch-value">
              {effectivePitch.toFixed(2)}
            </span>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              aria-label="Decrease Pitch"
              onClick={() => stepPitch(-0.05)}
              className="h-7 w-7 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-muted hover:bf-ui-accent bf-ui-hover shrink-0 transition"
            >
              <Minus className="h-3 w-3" />
            </button>
            <input
              type="range"
              aria-label="Pitch"
              data-testid="tts-pitch-slider"
              min={0.5}
              max={2.0}
              step={0.05}
              value={effectivePitch}
              onChange={(e) => {
                const v = Number(e.target.value);
                if (ttsSession) ttsSession.setLivePitch(v);
                else updateGlobalTts({ pitch: v });
              }}
              className="bf-slider flex-1"
            />
            <button
              type="button"
              aria-label="Increase Pitch"
              onClick={() => stepPitch(0.05)}
              className="h-7 w-7 rounded-lg bf-ui-input border flex items-center justify-center bf-ui-muted hover:bf-ui-accent bf-ui-hover shrink-0 transition"
            >
              <Plus className="h-3 w-3" />
            </button>
          </div>
        </div>
      </div>

      {/* Reading Highlight, Auto-Scroll & Call Interruption Behavior */}
      <div className="bf-ui-card border divide-y bf-ui-border overflow-hidden">
        <div className="px-3.5 py-2.5 flex items-center justify-between">
          <span className="text-xs font-semibold bf-ui-text">Playback &amp; Follow-Along</span>
        </div>

        <label className="flex items-center justify-between gap-3 px-3.5 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-medium bf-ui-text">Follow-Along Text Highlighting</div>
            <div className="text-[11px] bf-ui-muted">
              Highlight the currently spoken sentence without shifting typography
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-highlight-toggle"
            ariaLabel="Follow-Along Text Highlighting"
            checked={ttsSettings.highlightSpokenText}
            onChange={(checked) => updateGlobalTts({ highlightSpokenText: checked })}
          />
        </label>

        <label className="flex items-center justify-between gap-3 px-3.5 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-medium bf-ui-text">Auto-Scroll During Narration</div>
            <div className="text-[11px] bf-ui-muted">
              Follow active sentences and turn pages automatically while reading
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-autoscroll-toggle"
            ariaLabel="Auto-Scroll During Narration"
            checked={ttsSettings.autoScrollFollow}
            onChange={(checked) => updateGlobalTts({ autoScrollFollow: checked })}
          />
        </label>

        <div className="p-3.5 space-y-2">
          <div className="text-xs font-medium bf-ui-text">After Phone Call Interruption</div>
          <div className="grid grid-cols-2 gap-2">
            {(
              [
                { id: 'manual', label: 'Stay Paused (Recommended)' },
                { id: 'auto', label: 'Auto-Resume After Call' },
              ] as Array<{ id: TtsResumeAfterCallPolicy; label: string }>
            ).map((opt) => {
              const active = ttsSettings.resumeAfterCallPolicy === opt.id;
              return (
                <button
                  key={opt.id}
                  type="button"
                  data-testid={`tts-call-policy-${opt.id}`}
                  aria-pressed={active}
                  onClick={() => updateGlobalTts({ resumeAfterCallPolicy: opt.id })}
                  className={`min-h-[36px] rounded-xl border px-2.5 text-[11px] font-medium transition ${
                    active ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
                  }`}
                >
                  {opt.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>

      {/* Sleep Timer */}
      <div className="bf-ui-card border p-3.5 space-y-2.5" data-testid="tts-sleep-timer-section">
        <div className="flex items-center justify-between gap-2">
          <div className="flex items-center gap-1.5">
            <Moon className="h-3.5 w-3.5 bf-ui-accent" />
            <span className="text-xs font-semibold bf-ui-text">Sleep Timer</span>
          </div>
          <span className="font-mono text-[11px] bf-ui-accent font-semibold" data-testid="tts-sleep-timer-status">
            {sleepTimer?.mode === 'duration' && sleepRemainingMs > 0
              ? formatRemainingTimer(sleepRemainingMs)
              : sleepTimer?.mode === 'end-of-chapter'
                ? 'End of Chapter'
                : 'Off'}
          </span>
        </div>

        <div className="grid grid-cols-3 sm:grid-cols-6 gap-1.5">
          <button
            type="button"
            data-testid="tts-sleep-off"
            aria-pressed={!sleepTimer || sleepTimer.mode === 'off'}
            onClick={() => {
              if (ttsSession) ttsSession.configureSleepTimer('off', 0);
              else updateGlobalTts({ defaultSleepTimerMinutes: 0 });
            }}
            className={`min-h-[34px] rounded-xl border px-2 text-[11px] font-medium transition ${
              !sleepTimer || sleepTimer.mode === 'off' ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
            }`}
          >
            Off
          </button>

          {SLEEP_DURATIONS.map((mins) => {
            const active = sleepTimer?.mode === 'duration' && sleepTimer.durationMinutes === mins;
            return (
              <button
                key={mins}
                type="button"
                data-testid={`tts-sleep-${mins}m`}
                aria-pressed={active}
                onClick={() => {
                  if (ttsSession) ttsSession.configureSleepTimer('duration', mins);
                  else updateGlobalTts({ defaultSleepTimerMinutes: mins });
                }}
                className={`min-h-[34px] rounded-xl border px-2 text-[11px] font-medium transition ${
                  active ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
                }`}
              >
                {mins}m
              </button>
            );
          })}

          <button
            type="button"
            data-testid="tts-sleep-chapter"
            aria-pressed={sleepTimer?.mode === ('end-of-chapter' as TtsSleepTimerMode)}
            onClick={() => {
              if (ttsSession) ttsSession.configureSleepTimer('end-of-chapter', 0);
            }}
            className={`min-h-[34px] rounded-xl border px-2 text-[11px] font-medium transition ${
              sleepTimer?.mode === 'end-of-chapter' ? 'bf-ui-option-active font-semibold' : 'bf-ui-option'
            }`}
          >
            Chapter End
          </button>
        </div>
      </div>

      {/* Per-Book Overrides vs General Defaults */}
      <div className="bf-ui-card border divide-y bf-ui-border overflow-hidden">
        <label className="flex items-center justify-between gap-3 px-3.5 py-3 cursor-pointer">
          <div>
            <div className="text-xs font-medium bf-ui-text">Per-Book Voice &amp; Speed Settings</div>
            <div className="text-[11px] bf-ui-muted">
              Save separate voice, language, speed, and pitch preferences for this book
            </div>
          </div>
          <UiToggleSwitch
            dataTestId="tts-per-book-toggle"
            ariaLabel="Per-Book Voice and Speed Settings"
            checked={ttsSettings.usePerBookOverrides}
            onChange={(checked) => {
              updateGlobalTts({ usePerBookOverrides: checked });
              if (ttsSession) {
                ttsSession.toggleBookOverride(checked);
              }
            }}
          />
        </label>

        {ttsSession && (
          <div className="px-3.5 py-2.5 flex items-center justify-between gap-2">
            <span className="text-[11px] bf-ui-muted">
              {ttsSession.effectiveConfig.usingBookOverride
                ? 'Using book-specific TTS overrides'
                : 'Using general TTS defaults'}
            </span>
            <button
              type="button"
              data-testid="tts-use-defaults-btn"
              onClick={() => void ttsSession.resetBookPreferencesToDefaults()}
              className="text-[11px] font-semibold bf-ui-accent hover:underline whitespace-nowrap"
            >
              Use General Defaults
            </button>
          </div>
        )}
      </div>
    </div>
  );
};
