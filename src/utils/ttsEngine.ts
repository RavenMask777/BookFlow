/**
 * Speech engine abstraction for BookFlow TTS.
 *
 * Two providers share one interface:
 *  - `web`: the browser / Android WebView Web Speech API (`speechSynthesis`).
 *  - `native`: the optional Capacitor plugin, which can enumerate the real
 *    Android `TextToSpeech` engines installed on the device.
 *
 * Only one utterance is ever in flight. Callers chain utterances themselves,
 * which is what keeps the speech queue bounded and makes pause/resume exact.
 */

import {
  NativeSpeechOutcome,
  getNativeTtsPlugin,
  hasNativeTts,
  listNativeEngines,
  listNativeVoices,
  isNativeShell,
} from './ttsNative';

export type TtsEngineKind = 'web' | 'native';

export interface TtsEngineInfo {
  id: string;
  name: string;
  kind: TtsEngineKind;
  isDefault: boolean;
  requiresNetwork?: boolean;
}

export interface TtsVoiceInfo {
  id: string;
  name: string;
  lang: string;
  engineId: string;
  isDefault: boolean;
  localService: boolean;
}

export type SpeechOutcome = 'end' | 'error' | 'interrupted';

export interface SpeakRequest {
  text: string;
  engineId: string;
  voiceId: string;
  lang: string;
  rate: number;
  pitch: number;
  volume: number;
}

/** Engine id used by the browser provider. */
export const BROWSER_ENGINE_ID = 'browser-default';

export const DEFAULT_TTS_RATE = 1;
export const MIN_TTS_RATE = 0.5;
export const MAX_TTS_RATE = 3;
export const DEFAULT_TTS_PITCH = 1;
export const MIN_TTS_PITCH = 0.5;
export const MAX_TTS_PITCH = 2;

export function isWebSpeechSupported(): boolean {
  return (
    typeof window !== 'undefined' &&
    typeof window.speechSynthesis !== 'undefined' &&
    typeof window.SpeechSynthesisUtterance === 'function'
  );
}

export function isTtsSupported(): boolean {
  return isWebSpeechSupported() || hasNativeTts();
}

/* ------------------------------------------------------------------ */
/* Engines and voices                                                  */
/* ------------------------------------------------------------------ */

let cachedWebVoices: SpeechSynthesisVoice[] = [];

function readWebVoices(): SpeechSynthesisVoice[] {
  if (!isWebSpeechSupported()) return [];
  try {
    const voices = window.speechSynthesis.getVoices();
    if (voices && voices.length > 0) cachedWebVoices = Array.from(voices);
  } catch {
    // Some WebViews throw before the engine binds; the cache keeps the last list.
  }
  return cachedWebVoices;
}

/**
 * Resolve the voice list, waiting for `voiceschanged` when the WebView has not
 * populated it yet (Chrome/Android returns an empty array on first call).
 */
export function loadWebVoices(timeoutMs = 2500): Promise<SpeechSynthesisVoice[]> {
  return new Promise((resolve) => {
    if (!isWebSpeechSupported()) {
      resolve([]);
      return;
    }
    const immediate = readWebVoices();
    if (immediate.length > 0) {
      resolve(immediate);
      return;
    }
    let settled = false;
    const finish = () => {
      if (settled) return;
      settled = true;
      window.speechSynthesis.removeEventListener('voiceschanged', onChange);
      resolve(readWebVoices());
    };
    const onChange = () => {
      if (readWebVoices().length > 0) finish();
    };
    window.speechSynthesis.addEventListener('voiceschanged', onChange);
    window.setTimeout(finish, timeoutMs);
  });
}

function voiceLangTag(voice: SpeechSynthesisVoice): string {
  return (voice.lang || '').replace('_', '-');
}

export function toVoiceInfo(voice: SpeechSynthesisVoice): TtsVoiceInfo {
  return {
    id: voice.voiceURI || voice.name,
    name: voice.name,
    lang: voiceLangTag(voice),
    engineId: BROWSER_ENGINE_ID,
    isDefault: Boolean(voice.default),
    localService: Boolean(voice.localService),
  };
}

/**
 * Engines available to this build, best first.
 * Native engines are only visible inside the Android app with the plugin.
 */
export async function listTtsEngines(): Promise<TtsEngineInfo[]> {
  const engines: TtsEngineInfo[] = [];
  if (hasNativeTts()) {
    const native = await listNativeEngines();
    for (const engine of native) {
      engines.push({
        id: engine.id,
        name: engine.name,
        kind: 'native',
        isDefault: engine.isDefault,
        requiresNetwork: engine.requiresNetwork,
      });
    }
  }
  if (isWebSpeechSupported()) {
    const shell = isNativeShell() ? 'Android WebView' : 'Browser';
    engines.push({
      id: BROWSER_ENGINE_ID,
      name: `Web Speech API voices — ${shell}`,
      kind: 'web',
      isDefault: engines.length === 0,
    });
  }
  return engines;
}

export async function listTtsVoices(engineId: string): Promise<TtsVoiceInfo[]> {
  if (engineId && engineId !== BROWSER_ENGINE_ID) {
    const native = await listNativeVoices(engineId);
    if (native.length > 0) {
      return native.map((v) => ({
        id: v.id,
        name: v.name,
        lang: (v.lang || '').replace('_', '-'),
        engineId,
        isDefault: v.isDefault,
        localService: true,
      }));
    }
    return [];
  }
  const voices = await loadWebVoices();
  return voices.map(toVoiceInfo);
}

/** Find a voice by id, tolerating ids that only exist in a different engine. */
export function resolveVoiceId(voices: TtsVoiceInfo[], voiceId: string): TtsVoiceInfo | null {
  if (!voiceId) return null;
  return voices.find((v) => v.id === voiceId) || null;
}

/** Primary language subtag, e.g. `en` for `en-IN`. */
export function primaryLanguage(lang: string): string {
  return (lang || '').split(/[-_]/)[0].toLowerCase();
}

/**
 * Pick the best voice for a language: exact tag, then primary subtag,
 * preferring local (offline) voices and the engine default.
 */
export function pickVoiceForLanguage(
  voices: TtsVoiceInfo[],
  lang: string
): TtsVoiceInfo | null {
  if (voices.length === 0) return null;
  const wanted = (lang || '').replace('_', '-').toLowerCase();
  if (wanted) {
    const exact = voices.filter((v) => v.lang.toLowerCase() === wanted);
    if (exact.length > 0) {
      return exact.find((v) => v.localService) || exact.find((v) => v.isDefault) || exact[0];
    }
    const primary = primaryLanguage(wanted);
    const sameLanguage = voices.filter((v) => primaryLanguage(v.lang) === primary);
    if (sameLanguage.length > 0) {
      return (
        sameLanguage.find((v) => v.localService) ||
        sameLanguage.find((v) => v.isDefault) ||
        sameLanguage[0]
      );
    }
  }
  return voices.find((v) => v.isDefault) || voices.find((v) => v.localService) || voices[0];
}

/** Languages present in a voice list, de-duplicated, English first. */
export function availableLanguages(voices: TtsVoiceInfo[]): string[] {
  const seen = new Set<string>();
  for (const voice of voices) {
    if (!voice.lang) continue;
    seen.add(voice.lang.replace('_', '-'));
  }
  return Array.from(seen).sort((a, b) => {
    const aEn = primaryLanguage(a) === 'en';
    const bEn = primaryLanguage(b) === 'en';
    if (aEn !== bEn) return aEn ? -1 : 1;
    return a.localeCompare(b);
  });
}

export function languageDisplayName(tag: string): string {
  if (!tag) return 'Unknown';
  try {
    const locale = tag.replace('_', '-');
    const base = locale.split('-')[0];
    const dn = new Intl.DisplayNames([locale, base, 'en'], { type: 'language' });
    const name = dn.of(base) || base;
    const region = locale.split('-')[1];
    return region ? `${name} (${locale})` : name;
  } catch {
    return tag;
  }
}

/* ------------------------------------------------------------------ */
/* Speaking                                                            */
/* ------------------------------------------------------------------ */

interface WebSpeakHandle {
  utterance: SpeechSynthesisUtterance;
  settle: (outcome: SpeechOutcome) => void;
  startedAt: number;
  settled: boolean;
}

let activeWebHandle: WebSpeakHandle | null = null;
let webWatchdog: number | null = null;
let webCancelledByUs = false;

function clearWebWatchdog() {
  if (webWatchdog !== null) {
    window.clearInterval(webWatchdog);
    webWatchdog = null;
  }
}

function settleActive(outcome: SpeechOutcome) {
  const handle = activeWebHandle;
  if (!handle || handle.settled) return;
  handle.settled = true;
  activeWebHandle = null;
  clearWebWatchdog();
  handle.settle(outcome);
}

/**
 * Watchdog for the well-known WebView deadlock: the engine reports `speaking`
 * for a while, then silently stops firing `onend`. Without this the narration
 * queue would wait forever.
 */
function startWebWatchdog() {
  if (typeof window === 'undefined') return;
  clearWebWatchdog();
  let idleTicks = 0;
  webWatchdog = window.setInterval(() => {
    const handle = activeWebHandle;
    if (!handle || handle.settled) {
      clearWebWatchdog();
      return;
    }
    const synth = window.speechSynthesis;
    if (synth.speaking || synth.pending) {
      idleTicks = 0;
      return;
    }
    idleTicks += 1;
    const elapsed = Date.now() - handle.startedAt;
    if (idleTicks >= 2 && elapsed > 700) {
      settleActive(webCancelledByUs ? 'interrupted' : 'error');
    }
  }, 1000);
}

function speakWithWebSpeech(req: SpeakRequest): Promise<SpeechOutcome> {
  return new Promise<SpeechOutcome>((resolve) => {
    if (!isWebSpeechSupported()) {
      resolve('error');
      return;
    }
    const synth = window.speechSynthesis;
    const voices = readWebVoices();
    const utter = new window.SpeechSynthesisUtterance(req.text);
    const chosen =
      voices.find((v) => (v.voiceURI || v.name) === req.voiceId) ||
      (req.lang ? voices.find((v) => v.lang.replace('_', '-') === req.lang) : undefined);
    if (chosen) {
      utter.voice = chosen;
      utter.lang = chosen.lang;
    } else if (req.lang) {
      utter.lang = req.lang;
    }
    utter.rate = Math.min(MAX_TTS_RATE, Math.max(MIN_TTS_RATE, req.rate || DEFAULT_TTS_RATE));
    utter.pitch = Math.min(MAX_TTS_PITCH, Math.max(MIN_TTS_PITCH, req.pitch || DEFAULT_TTS_PITCH));
    utter.volume = Math.min(1, Math.max(0, typeof req.volume === 'number' ? req.volume : 1));

    const handle: WebSpeakHandle = {
      utterance: utter,
      settle: resolve,
      startedAt: Date.now(),
      settled: false,
    };
    activeWebHandle = handle;

    utter.onend = () => settleActive(webCancelledByUs ? 'interrupted' : 'end');
    utter.onerror = (event) => {
      const reason = (event as SpeechSynthesisErrorEvent).error;
      if (webCancelledByUs || reason === 'interrupted' || reason === 'canceled') {
        settleActive('interrupted');
      } else {
        settleActive('error');
      }
    };

    try {
      // Cancel a stale utterance left over from a previous session first.
      webCancelledByUs = false;
      if (synth.speaking || synth.pending) synth.cancel();
      synth.speak(utter);
      startWebWatchdog();
    } catch {
      settleActive('error');
    }
  });
}

let activeNativeToken = 0;

async function speakWithNative(req: SpeakRequest): Promise<SpeechOutcome> {
  const plugin = getNativeTtsPlugin();
  if (!plugin) return 'error';
  const token = ++activeNativeToken;
  try {
    const res = await plugin.speak({
      text: req.text,
      engineId: req.engineId,
      voiceId: req.voiceId,
      lang: req.lang,
      rate: req.rate,
      pitch: req.pitch,
      volume: req.volume,
    });
    if (token !== activeNativeToken) return 'interrupted';
    const outcome = (res?.outcome || 'end') as NativeSpeechOutcome;
    return outcome;
  } catch {
    return token === activeNativeToken ? 'error' : 'interrupted';
  }
}

/** Speak exactly one utterance and resolve when it finishes. */
export function speakOnce(req: SpeakRequest): Promise<SpeechOutcome> {
  if (req.engineId && req.engineId !== BROWSER_ENGINE_ID && hasNativeTts()) {
    return speakWithNative(req);
  }
  return speakWithWebSpeech(req);
}

/** Cancel any in-flight speech immediately. */
export function stopSpeaking(): void {
  activeNativeToken += 1;
  if (activeWebHandle) {
    webCancelledByUs = true;
  }
  if (isWebSpeechSupported()) {
    try {
      window.speechSynthesis.cancel();
    } catch {
      // Nothing to cancel.
    }
  }
  settleActive('interrupted');
  const plugin = getNativeTtsPlugin();
  if (plugin) {
    void plugin.stop().catch(() => undefined);
  }
}

/**
 * Pause is implemented by cancelling and remembering the position, then
 * re-speaking the current sentence on resume. Native pause on Android WebView
 * is unreliable (a known Chrome bug leaves the queue stuck), and this keeps
 * resume exact and overlap-free.
 */
export function pauseSpeaking(): void {
  stopSpeaking();
}

export function resumeSpeaking(): void {
  // Handled by the narrator, which re-speaks the remembered sentence.
}

/** Speak a short sample with the current settings (the "Test voice" action). */
export async function speakTestSample(
  req: Omit<SpeakRequest, 'text'>,
  sample = 'This is how BookFlow will read your book aloud.'
): Promise<SpeechOutcome> {
  return speakOnce({ ...req, text: sample });
}

/* ------------------------------------------------------------------ */
/* Diagnostics                                                         */
/* ------------------------------------------------------------------ */

export type TtsProblem =
  | 'ok'
  | 'webview-no-web-speech'
  | 'no-voices'
  | 'plugin-missing'
  | 'no-engines';

export interface TtsDiagnostics {
  /** True when the browser/WebView exposes speechSynthesis at all. */
  webSpeechApi: boolean;
  /** Voices the web engine reported (0 on Android WebView). */
  webVoiceCount: number;
  /** True when the native Capacitor plugin is compiled into this build. */
  nativePlugin: boolean;
  /** Engines the native plugin reported (0 when absent). */
  nativeEngineCount: number;
  /** True when running inside the Capacitor shell rather than a browser. */
  nativeShell: boolean;
  supported: boolean;
  problem: TtsProblem;
}

/**
 * Work out exactly why narration can or cannot start, so the UI can say
 * something true instead of "no engine available" on a phone with five of them.
 */
export async function diagnoseTts(): Promise<TtsDiagnostics> {
  const webSpeechApi = isWebSpeechSupported();
  const nativePlugin = hasNativeTts();
  const nativeShell = isNativeShell();

  let webVoiceCount = 0;
  if (webSpeechApi) {
    const voices = await loadWebVoices(1200);
    webVoiceCount = voices.length;
  }

  let nativeEngineCount = 0;
  if (nativePlugin) {
    nativeEngineCount = (await listNativeEngines()).length;
  }

  const supported = webVoiceCount > 0 || nativeEngineCount > 0;
  let problem: TtsProblem = 'ok';
  if (!supported) {
    if (nativeShell && !nativePlugin) problem = 'plugin-missing';
    else if (nativeShell && nativePlugin) problem = 'no-engines';
    else if (!webSpeechApi) problem = 'webview-no-web-speech';
    else problem = 'no-voices';
  }

  return {
    webSpeechApi,
    webVoiceCount,
    nativePlugin,
    nativeEngineCount,
    nativeShell,
    supported,
    problem,
  };
}

/** Short, accurate explanation of a diagnosis, for toasts and banners. */
export function describeTtsProblem(diag: TtsDiagnostics): string {
  switch (diag.problem) {
    case 'plugin-missing':
      return 'This Android build has no speech bridge. Android WebView has no built-in speech, and the native TTS plugin is not included in this APK.';
    case 'no-engines':
      return 'The speech bridge is installed but reported no engines. Install voice data in Android Settings → Accessibility → Text-to-speech output.';
    case 'webview-no-web-speech':
      return 'This WebView does not implement the Web Speech API, so narration cannot start here. Open BookFlow in Chrome, or install the native TTS plugin.';
    case 'no-voices':
      return 'The speech API is present but reports no voices. Install voice data in your device text-to-speech settings.';
    default:
      return 'Speech is ready.';
  }
}
