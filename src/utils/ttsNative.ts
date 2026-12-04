/**
 * Bridge to the optional native Android TTS plugin (`BookFlowTts`).
 *
 * A Capacitor WebView cannot enumerate the TTS engines installed on the phone:
 * the Web Speech API only exposes the browser's own voice list, never the
 * Android `TextToSpeech` engines (Google Speech Services, Samsung TTS, eSpeak…).
 * Listing real engines therefore needs native code — see `android-plugin/`.
 *
 * When the plugin is absent (web build, or an Android build without the
 * plugin) every function here reports "unavailable" and the caller falls back
 * to the Web Speech API. Nothing throws.
 */

export interface NativeTtsEngine {
  id: string;
  name: string;
  isDefault: boolean;
  requiresNetwork?: boolean;
}

export interface NativeTtsVoice {
  id: string;
  name: string;
  lang: string;
  isDefault: boolean;
}

export type NativeSpeechOutcome = 'end' | 'error' | 'interrupted';

interface BookFlowTtsPlugin {
  listEngines(): Promise<{ engines?: NativeTtsEngine[] }>;
  listVoices(options: { engineId?: string }): Promise<{ voices?: NativeTtsVoice[] }>;
  speak(options: {
    text: string;
    engineId?: string;
    voiceId?: string;
    lang?: string;
    rate?: number;
    pitch?: number;
    volume?: number;
  }): Promise<{ outcome?: NativeSpeechOutcome; message?: string }>;
  stop(): Promise<unknown>;
  pause(): Promise<unknown>;
  resume(): Promise<unknown>;
  openSystemTtsSettings(): Promise<unknown>;
}

interface CapacitorGlobal {
  isNativePlatform?: () => boolean;
  getPlatform?: () => string;
  Plugins?: Record<string, unknown>;
}

function capacitorGlobal(): CapacitorGlobal | null {
  const cap = (globalThis as { Capacitor?: CapacitorGlobal }).Capacitor;
  return cap && typeof cap === 'object' ? cap : null;
}

export function isNativeShell(): boolean {
  const cap = capacitorGlobal();
  if (!cap) return false;
  try {
    if (typeof cap.isNativePlatform === 'function') return cap.isNativePlatform();
    if (typeof cap.getPlatform === 'function') return cap.getPlatform() !== 'web';
  } catch {
    return false;
  }
  return false;
}

/** The native TTS plugin, or null when this build does not include it. */
export function getNativeTtsPlugin(): BookFlowTtsPlugin | null {
  const cap = capacitorGlobal();
  const plugin = cap?.Plugins?.BookFlowTts;
  if (!plugin || typeof plugin !== 'object') return null;
  const candidate = plugin as Partial<BookFlowTtsPlugin>;
  if (typeof candidate.listEngines !== 'function' || typeof candidate.speak !== 'function') {
    return null;
  }
  return plugin as BookFlowTtsPlugin;
}

export function hasNativeTts(): boolean {
  return getNativeTtsPlugin() !== null;
}

export async function listNativeEngines(): Promise<NativeTtsEngine[]> {
  const plugin = getNativeTtsPlugin();
  if (!plugin) return [];
  try {
    const res = await plugin.listEngines();
    const engines = Array.isArray(res?.engines) ? res.engines : [];
    return engines
      .filter((e) => e && typeof e.id === 'string')
      .map((e) => ({
        id: e.id,
        name: typeof e.name === 'string' && e.name ? e.name : e.id,
        isDefault: Boolean(e.isDefault),
        requiresNetwork: Boolean(e.requiresNetwork),
      }));
  } catch {
    return [];
  }
}

export async function listNativeVoices(engineId?: string): Promise<NativeTtsVoice[]> {
  const plugin = getNativeTtsPlugin();
  if (!plugin) return [];
  try {
    const res = await plugin.listVoices({ engineId });
    const voices = Array.isArray(res?.voices) ? res.voices : [];
    return voices
      .filter((v) => v && typeof v.id === 'string')
      .map((v) => ({
        id: v.id,
        name: typeof v.name === 'string' && v.name ? v.name : v.id,
        lang: typeof v.lang === 'string' ? v.lang : '',
        isDefault: Boolean(v.isDefault),
      }));
  } catch {
    return [];
  }
}

export async function openSystemTtsSettings(): Promise<boolean> {
  const plugin = getNativeTtsPlugin();
  if (!plugin || typeof plugin.openSystemTtsSettings !== 'function') return false;
  try {
    await plugin.openSystemTtsSettings();
    return true;
  } catch {
    return false;
  }
}

/* ------------------------------------------------------------------ */
/* Notification + foreground playback service                          */
/* ------------------------------------------------------------------ */

/**
 * Android 13+ needs POST_NOTIFICATIONS before the narration notification can
 * appear. Called when playback starts so the prompt is contextual.
 */
export async function ensureNotificationPermission(): Promise<boolean> {
  const plugin = getNativeTtsPlugin() as
    | (BookFlowTtsPlugin & {
        requestNotificationsPermission?: () => Promise<{ granted?: boolean }>;
      })
    | null;
  if (!plugin || typeof plugin.requestNotificationsPermission !== 'function') return true;
  try {
    const res = await plugin.requestNotificationsPermission();
    return Boolean(res?.granted);
  } catch {
    return false;
  }
}

export interface PlaybackServiceState {
  title?: string;
  artist?: string;
  chapter?: string;
  playing?: boolean;
}

export type NativeMediaAction = 'play' | 'pause' | 'stop' | 'next' | 'previous';

function pluginWithService(): (BookFlowTtsPlugin & {
  startPlaybackService?: (o: PlaybackServiceState) => Promise<unknown>;
  updatePlaybackService?: (o: PlaybackServiceState) => Promise<unknown>;
  stopPlaybackService?: () => Promise<unknown>;
  addListener?: (
    event: string,
    cb: (data: { action?: NativeMediaAction }) => void
  ) => Promise<{ remove: () => Promise<void> }> | { remove: () => Promise<void> };
}) | null {
  return getNativeTtsPlugin() as never;
}

/** Start (or refresh) the foreground service that owns the notification. */
export async function startNativePlaybackService(state: PlaybackServiceState): Promise<boolean> {
  const plugin = pluginWithService();
  if (!plugin || typeof plugin.startPlaybackService !== 'function') return false;
  try {
    await plugin.startPlaybackService(state);
    return true;
  } catch {
    return false;
  }
}

export async function updateNativePlaybackService(state: PlaybackServiceState): Promise<boolean> {
  const plugin = pluginWithService();
  if (!plugin || typeof plugin.updatePlaybackService !== 'function') return false;
  try {
    await plugin.updatePlaybackService(state);
    return true;
  } catch {
    return false;
  }
}

export async function stopNativePlaybackService(): Promise<void> {
  const plugin = pluginWithService();
  if (!plugin || typeof plugin.stopPlaybackService !== 'function') return;
  try {
    await plugin.stopPlaybackService();
  } catch {
    // Service already gone.
  }
}

/** Subscribe to notification / lock-screen transport buttons. */
export function addNativeMediaActionListener(
  cb: (action: NativeMediaAction) => void
): () => void {
  const plugin = pluginWithService();
  if (!plugin || typeof plugin.addListener !== 'function') return () => undefined;
  let remove: (() => Promise<void>) | null = null;
  let cancelled = false;

  try {
    const handle = plugin.addListener('mediaAction', (data) => {
      const action = data?.action;
      if (action === 'play' || action === 'pause' || action === 'stop' || action === 'next' || action === 'previous') {
        cb(action);
      }
    });
    if (handle && typeof (handle as Promise<{ remove: () => Promise<void> }>).then === 'function') {
      void (handle as Promise<{ remove: () => Promise<void> }>).then((h) => {
        if (cancelled) void h.remove();
        else remove = h.remove;
      });
    } else if (handle) {
      remove = (handle as { remove: () => Promise<void> }).remove;
    }
  } catch {
    return () => undefined;
  }

  return () => {
    cancelled = true;
    if (remove) void remove();
  };
}

/* ------------------------------------------------------------------ */
/* Native sentence queue                                               */
/* ------------------------------------------------------------------ */

export interface NativeSessionRequest {
  sentences: string[];
  startIndex?: number;
  engineId?: string;
  voiceId?: string;
  lang?: string;
  rate?: number;
  pitch?: number;
  volume?: number;
}

interface SessionCapablePlugin {
  startSession?: (o: NativeSessionRequest) => Promise<unknown>;
  stopSession?: () => Promise<unknown>;
  pauseSession?: () => Promise<unknown>;
  getSessionState?: () => Promise<{ active?: boolean; index?: number }>;
  addListener?: (
    event: string,
    cb: (data: { index?: number; total?: number; reason?: string }) => void
  ) => Promise<{ remove: () => Promise<void> }> | { remove: () => Promise<void> };
}

function sessionPlugin(): SessionCapablePlugin | null {
  return getNativeTtsPlugin() as never;
}

/** True when this build can speak a whole chapter from native code. */
export function hasNativeSession(): boolean {
  const plugin = sessionPlugin();
  return Boolean(plugin && typeof plugin.startSession === 'function');
}

export async function startNativeSession(request: NativeSessionRequest): Promise<boolean> {
  const plugin = sessionPlugin();
  if (!plugin || typeof plugin.startSession !== 'function') return false;
  try {
    await plugin.startSession(request);
    return true;
  } catch {
    return false;
  }
}

/** Pause but keep the native queue, so resume can continue from the same sentence. */
export async function pauseNativeSession(): Promise<void> {
  const plugin = sessionPlugin();
  if (!plugin || typeof plugin.pauseSession !== 'function') {
    await stopNativeSession();
    return;
  }
  try {
    await plugin.pauseSession();
  } catch {
    // Nothing playing.
  }
}

export async function stopNativeSession(): Promise<void> {
  const plugin = sessionPlugin();
  if (!plugin || typeof plugin.stopSession !== 'function') return;
  try {
    await plugin.stopSession();
  } catch {
    // Session already finished.
  }
}

/**
 * Progress callbacks for a native session. These fire whenever the WebView is
 * running; when it is suspended the audio keeps going and JS resyncs on the next
 * event it receives.
 */
export function addNativeSessionListeners(handlers: {
  onSentence: (index: number) => void;
  onDone: (reason: 'end' | 'error' | string) => void;
}): () => void {
  const plugin = sessionPlugin();
  if (!plugin || typeof plugin.addListener !== 'function') return () => undefined;

  const removers: Array<() => void> = [];

  const subscribe = (event: string, cb: (data: never) => void) => {
    try {
      const handle = plugin.addListener!(event, cb as never);
      if (handle && typeof (handle as Promise<{ remove: () => Promise<void> }>).then === 'function') {
        void (handle as Promise<{ remove: () => Promise<void> }>).then((h) => {
          removers.push(() => void h.remove());
        });
      } else if (handle) {
        const remover = (handle as { remove: () => Promise<void> }).remove;
        removers.push(() => void remover());
      }
    } catch {
      // Listener unavailable on this platform.
    }
  };

  subscribe('ttsSentence', (data: { index?: number }) => {
    if (typeof data?.index === 'number') handlers.onSentence(data.index);
  });
  subscribe('ttsSessionDone', (data: { reason?: string }) => {
    handlers.onDone(data?.reason || 'end');
  });

  return () => {
    for (const remove of removers) remove();
  };
}
