package com.bookflow.tts;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Build;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * BookFlowTts — native Android TextToSpeech bridge.
 *
 * Why this exists: a Capacitor WebView only exposes the browser's own voices
 * through the Web Speech API. It cannot see the TTS engines installed on the
 * phone (Google Speech Services, Samsung TTS, eSpeak, Pico…). This plugin
 * enumerates them with `TextToSpeech.getEngines()` and speaks through the
 * engine the user picked.
 *
 * The JS side (src/utils/ttsNative.ts) detects this plugin at runtime and falls
 * back to the Web Speech API when it is absent, so the web build keeps working.
 *
 * NOTE: this file is shipped as source only. It has not been compiled or run
 * here — see README.md for the install steps and what to test on a device.
 */
@CapacitorPlugin(
        name = "BookFlowTts",
        permissions = {
                @Permission(
                        alias = "notifications",
                        strings = { "android.permission.POST_NOTIFICATIONS" })
        })
public class BookFlowTtsPlugin extends Plugin {

    private boolean serviceListenerBound = false;

    // Chapter queue owned by native code, so narration survives the WebView being
    // throttled or suspended when the app is backgrounded.
    private String[] sessionSentences = new String[0];
    private int sessionIndex = 0;
    private boolean sessionActive = false;
    private int sessionErrors = 0;
    /** Highest sentence index already handed to the engine's own queue. */
    private int sessionQueuedUpTo = -1;
    /** How many sentences to keep buffered ahead of the one being spoken. */
    private static final int SESSION_QUEUE_AHEAD = 3;
    /** Sentence to resume from after a pause; -1 means "use sessionIndex". */
    private int pausedIndex = -1;
    private TextToSpeech tts;
    private String boundEngine = null;
    private String pendingUtteranceId = null;
    private PluginCall pendingSpeakCall = null;

    @Override
    public void load() {
        bindServiceListener();
    }

    private void bindServiceListener() {
        if (serviceListenerBound) return;
        serviceListenerBound = true;
        TtsPlaybackService.setActionListener(new TtsPlaybackService.ActionListener() {
            @Override
            public void onPlay() {
                resumeSessionNative();
                emitMediaAction("play");
            }

            @Override
            public void onPause() {
                pauseSessionNative();
                emitMediaAction("pause");
            }

            @Override
            public void onStop() {
                stopSessionNative();
                emitMediaAction("stop");
            }

            @Override
            public void onNext() {
                skipSession(1);
                emitMediaAction("next");
            }

            @Override
            public void onPrevious() {
                skipSession(-1);
                emitMediaAction("previous");
            }
        });
    }

    /** Notification / lock-screen button -> JS. */
    private void emitMediaAction(final String action) {
        if (getActivity() == null) return;
        getActivity().runOnUiThread(() -> {
            JSObject data = new JSObject();
            data.put("action", action);
            notifyListeners("mediaAction", data);
        });
    }

    /* ------------------------------------------------------------------ */
    /* Notification permission (Android 13+)                              */
    /* ------------------------------------------------------------------ */

    private boolean notificationsGranted() {
        if (Build.VERSION.SDK_INT < 33) return true;
        return getPermissionState("notifications") == PermissionState.GRANTED;
    }

    @PluginMethod
    public void checkNotificationsPermission(PluginCall call) {
        JSObject result = new JSObject();
        result.put("granted", notificationsGranted());
        call.resolve(result);
    }

    /**
     * Android 13+ hides the narration notification until POST_NOTIFICATIONS is
     * granted. Ask when playback starts, so the controls actually appear.
     */
    @PluginMethod
    public void requestNotificationsPermission(PluginCall call) {
        if (notificationsGranted()) {
            JSObject result = new JSObject();
            result.put("granted", true);
            call.resolve(result);
            return;
        }
        requestPermissionForAlias("notifications", call, "notificationsPermCallback");
    }

    @PermissionCallback
    private void notificationsPermCallback(PluginCall call) {
        JSObject result = new JSObject();
        result.put("granted", notificationsGranted());
        call.resolve(result);
    }

    /* ------------------------------------------------------------------ */
    /* Native sentence queue (keeps playing with the screen off)           */
    /* ------------------------------------------------------------------ */

    /**
     * Speak a whole chapter from native code.
     *
     * The JS layer used to chain one utterance per sentence, which stops as soon
     * as Android throttles the WebView. Handing the queue to native means the
     * foreground service keeps speaking through the chapter; JS only reacts to
     * progress events when it happens to be running.
     */
    @PluginMethod
    public void startSession(final PluginCall call) {
        final JSArray sentences = call.getArray("sentences");
        if (sentences == null) {
            call.reject("sentences array is required");
            return;
        }
        final String[] texts = new String[sentences.length()];
        try {
            for (int i = 0; i < sentences.length(); i++) {
                texts[i] = sentences.getString(i);
            }
        } catch (Exception e) {
            call.reject("sentences must be strings: " + e.getMessage());
            return;
        }
        if (texts.length == 0) {
            call.reject("sentences array is empty");
            return;
        }

        final int startIndex = Math.max(0, Math.min(texts.length - 1, call.getInt("startIndex", 0)));
        final String engineId = call.getString("engineId", null);
        final String voiceId = call.getString("voiceId", null);
        final String lang = call.getString("lang", null);
        final double rate = call.getDouble("rate", 1.0);
        final double pitch = call.getDouble("pitch", 1.0);

        bindEngine(engineId, new EngineCallback() {
            @Override
            public void onReady(final TextToSpeech engine) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && voiceId != null && !voiceId.isEmpty()) {
                    try {
                        for (Voice voice : engine.getVoices()) {
                            if (voice.getName().equals(voiceId)) {
                                engine.setVoice(voice);
                                break;
                            }
                        }
                    } catch (Exception ignored) {
                        // Fall back to the language below.
                    }
                }
                if (lang != null && !lang.isEmpty()) {
                    Locale locale = Locale.forLanguageTag(lang);
                    if (locale != null) {
                        engine.setLanguage(locale);
                    }
                }
                engine.setSpeechRate((float) Math.max(0.1, Math.min(4.0, rate)));
                engine.setPitch((float) Math.max(0.1, Math.min(3.0, pitch)));

                sessionSentences = texts;
                sessionIndex = startIndex;
                sessionErrors = 0;
                sessionActive = true;
                pausedIndex = -1;

                engine.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String utteranceId) {
                        if (!sessionActive) return;
                        int index = indexFromUtteranceId(utteranceId);
                        if (index < 0) return;
                        sessionIndex = index;
                        sessionErrors = 0;

                        JSObject progress = new JSObject();
                        progress.put("index", index);
                        progress.put("total", sessionSentences.length);
                        notifyListeners("ttsSentence", progress);

                        // Top the queue back up so the next sentence is always ready.
                        if (sessionQueuedUpTo < sessionSentences.length - 1) {
                            enqueueSessionFrom(sessionQueuedUpTo + 1, false);
                        }
                    }

                    @Override
                    public void onDone(String utteranceId) {
                        if (!sessionActive) return;
                        int index = indexFromUtteranceId(utteranceId);
                        if (index >= sessionSentences.length - 1) {
                            sessionActive = false;
                            emitSessionDone("end");
                        }
                    }

                    @Override
                    public void onError(String utteranceId) {
                        if (!sessionActive) return;
                        int index = indexFromUtteranceId(utteranceId);
                        sessionErrors += 1;
                        if (sessionErrors > 5) {
                            sessionActive = false;
                            emitSessionDone("error");
                            return;
                        }
                        if (index >= sessionSentences.length - 1) {
                            sessionActive = false;
                            emitSessionDone("end");
                        }
                    }
                });

                sessionQueuedUpTo = startIndex - 1;
                enqueueSessionFrom(startIndex, true);
                JSObject result = new JSObject();
                result.put("started", true);
                call.resolve(result);
            }

            @Override
            public void onError(String message) {
                call.reject(message);
            }
        });
    }

    /**
     * Keep the engine's own queue topped up.
     *
     * Speaking one sentence and waiting for `onDone` leaves an audible gap: the
     * engine has to be woken for every utterance. Instead the first sentence is
     * flushed in and the next few are appended with QUEUE_ADD, so the engine runs
     * straight from one into the next.
     */
    private void enqueueSessionFrom(int index, boolean flushFirst) {
        if (!sessionActive) return;
        if (tts == null) {
            sessionActive = false;
            emitSessionDone("error");
            return;
        }
        int queued = 0;
        for (int i = index; i < sessionSentences.length && queued < SESSION_QUEUE_AHEAD; i++) {
            int queueMode = (flushFirst && queued == 0) ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD;
            android.os.Bundle params = new android.os.Bundle();
            int result = tts.speak(sessionSentences[i], queueMode, params, utteranceIdFor(i));
            if (result != TextToSpeech.SUCCESS) {
                // Engine refused this one; try the next instead of stalling.
                sessionErrors += 1;
                if (sessionErrors > 5) {
                    sessionActive = false;
                    emitSessionDone("error");
                    return;
                }
                continue;
            }
            sessionQueuedUpTo = i;
            queued += 1;
        }
        if (queued == 0) {
            sessionActive = false;
            emitSessionDone("end");
        }
    }

    private static String utteranceIdFor(int index) {
        return "bf-session-" + index;
    }

    private static int indexFromUtteranceId(String utteranceId) {
        if (utteranceId == null) return -1;
        int dash = utteranceId.lastIndexOf('-');
        if (dash < 0 || dash == utteranceId.length() - 1) return -1;
        try {
            return Integer.parseInt(utteranceId.substring(dash + 1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void emitSessionDone(String reason) {
        JSObject data = new JSObject();
        data.put("reason", reason);
        notifyListeners("ttsSessionDone", data);
    }

    /**
     * Transport handled in native code.
     *
     * Notification buttons and headset controls must work while the WebView is
     * suspended, so they act on the queue directly and only *report* to JS.
     */
    private void pauseSessionNative() {
        if (!sessionActive) return;
        pausedIndex = sessionIndex;
        sessionActive = false;
        if (tts != null) {
            tts.stop();
        }
    }

    private void resumeSessionNative() {
        if (sessionActive || sessionSentences.length == 0) return;
        int from = pausedIndex >= 0 ? pausedIndex : Math.max(0, sessionIndex);
        from = Math.min(from, sessionSentences.length - 1);
        sessionActive = true;
        sessionQueuedUpTo = from - 1;
        enqueueSessionFrom(from, true);
    }

    private void skipSession(int delta) {
        if (sessionSentences.length == 0) return;
        int from = Math.max(0, Math.min(sessionSentences.length - 1, sessionIndex + delta));
        if (tts != null) {
            tts.stop();
        }
        pausedIndex = -1;
        sessionActive = true;
        sessionQueuedUpTo = from - 1;
        enqueueSessionFrom(from, true);
    }

    private void stopSessionNative() {
        sessionActive = false;
        pausedIndex = -1;
        sessionSentences = new String[0];
        sessionQueuedUpTo = -1;
        if (tts != null) {
            tts.stop();
        }
    }

    /** Pause without discarding the queue, so resume works from native. */
    @PluginMethod
    public void pauseSession(PluginCall call) {
        pauseSessionNative();
        call.resolve();
    }

    @PluginMethod
    public void stopSession(PluginCall call) {
        sessionActive = false;
        sessionSentences = new String[0];
        sessionQueuedUpTo = -1;
        if (tts != null) {
            tts.stop();
        }
        call.resolve();
    }

    @PluginMethod
    public void getSessionState(PluginCall call) {
        JSObject result = new JSObject();
        result.put("active", sessionActive);
        result.put("index", sessionIndex);
        call.resolve(result);
    }

    /* ------------------------------------------------------------------ */
    /* Foreground playback service + notification                         */
    /* ------------------------------------------------------------------ */

    private Intent playbackIntent(String action) {
        Intent intent = new Intent(getContext(), TtsPlaybackService.class);
        intent.setAction(action);
        return intent;
    }

    private void startPlaybackServiceInternal(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getContext().startForegroundService(intent);
        } else {
            getContext().startService(intent);
        }
    }

    @PluginMethod
    public void startPlaybackService(PluginCall call) {
        bindServiceListener();
        Intent intent = playbackIntent(TtsPlaybackService.ACTION_START);
        intent.putExtra(TtsPlaybackService.EXTRA_TITLE, call.getString("title", "BookFlow"));
        intent.putExtra(TtsPlaybackService.EXTRA_ARTIST, call.getString("artist", ""));
        intent.putExtra(TtsPlaybackService.EXTRA_CHAPTER, call.getString("chapter", ""));
        intent.putExtra(TtsPlaybackService.EXTRA_PLAYING, call.getBoolean("playing", Boolean.TRUE));
        try {
            startPlaybackServiceInternal(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Could not start playback service: " + e.getMessage());
        }
    }

    @PluginMethod
    public void updatePlaybackService(PluginCall call) {
        Intent intent = playbackIntent(TtsPlaybackService.ACTION_UPDATE);
        if (call.getString("title", null) != null) {
            intent.putExtra(TtsPlaybackService.EXTRA_TITLE, call.getString("title", "BookFlow"));
        }
        if (call.getString("chapter", null) != null) {
            intent.putExtra(TtsPlaybackService.EXTRA_CHAPTER, call.getString("chapter", ""));
        }
        if (call.getBoolean("playing", null) != null) {
            intent.putExtra(TtsPlaybackService.EXTRA_PLAYING, call.getBoolean("playing", Boolean.FALSE));
        }
        try {
            startPlaybackServiceInternal(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Could not update playback service: " + e.getMessage());
        }
    }

    @PluginMethod
    public void stopPlaybackService(PluginCall call) {
        Intent intent = playbackIntent(TtsPlaybackService.ACTION_STOP);
        try {
            getContext().startService(intent);
            call.resolve();
        } catch (Exception e) {
            call.reject("Could not stop playback service: " + e.getMessage());
        }
    }

    /* ------------------------------------------------------------------ */
    /* Engine + voice discovery                                           */
    /* ------------------------------------------------------------------ */

    @PluginMethod
    public void listEngines(PluginCall call) {
        JSArray engines = new JSArray();
        String defaultEngine = null;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                defaultEngine = Settings.Secure.getString(
                        getContext().getContentResolver(), "tts_default_synth");
            }
        } catch (Exception ignored) {
            // Some OEM builds hide this setting; the first engine is then treated as default.
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                TextToSpeech probe = tts;
                boolean ownsProbe = false;
                if (probe == null) {
                    probe = new TextToSpeech(getContext(), null);
                    ownsProbe = true;
                }
                List<TextToSpeech.EngineInfo> installed;
                try {
                    installed = probe.getEngines();
                } finally {
                    if (ownsProbe) {
                        try {
                            probe.shutdown();
                        } catch (Exception ignored) {
                            // Nothing bound yet.
                        }
                    }
                }
                boolean markedDefault = false;
                for (TextToSpeech.EngineInfo info : installed) {
                    JSObject item = new JSObject();
                    item.put("id", info.name);
                    item.put("name", info.label != null && !info.label.isEmpty() ? info.label : info.name);
                    boolean isDefault = info.name.equals(defaultEngine) && !markedDefault;
                    item.put("isDefault", isDefault);
                    if (isDefault) markedDefault = true;
                    engines.put(item);
                }
            } else {
                // API 21–22: fall back to querying the TTS service intent.
                PackageManager pm = getContext().getPackageManager();
                Intent intent = new Intent("android.intent.action.TTS_SERVICE");
                List<android.content.pm.ResolveInfo> services =
                        pm.queryIntentServices(intent, PackageManager.MATCH_DEFAULT_ONLY);
                for (android.content.pm.ResolveInfo resolve : services) {
                    String pkg = resolve.serviceInfo.packageName;
                    JSObject item = new JSObject();
                    item.put("id", pkg);
                    CharSequence label = resolve.serviceInfo.loadLabel(pm);
                    item.put("name", label != null ? label.toString() : pkg);
                    item.put("isDefault", pkg.equals(defaultEngine));
                    engines.put(item);
                }
            }
        } catch (Exception e) {
            call.reject("Could not list TTS engines: " + e.getMessage());
            return;
        }

        JSObject result = new JSObject();
        result.put("engines", engines);
        call.resolve(result);
    }

    @PluginMethod
    public void listVoices(PluginCall call) {
        final String engineId = call.getString("engineId", null);
        bindEngine(engineId, new EngineCallback() {
            @Override
            public void onReady(TextToSpeech engine) {
                JSArray voices = new JSArray();
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        Set<Voice> available = engine.getVoices();
                        if (available != null) {
                            for (Voice voice : available) {
                                Locale locale = voice.getLocale();
                                String tag = locale != null ? locale.toLanguageTag() : "";
                                JSObject item = new JSObject();
                                item.put("id", voice.getName());
                                item.put("name", voice.getName());
                                item.put("lang", tag);
                                item.put("isDefault", false);
                                voices.put(item);
                            }
                        }
                    }
                } catch (Exception e) {
                    call.reject("Could not read voices: " + e.getMessage());
                    return;
                }
                JSObject result = new JSObject();
                result.put("voices", voices);
                call.resolve(result);
            }

            @Override
            public void onError(String message) {
                call.reject(message);
            }
        });
    }

    /* ------------------------------------------------------------------ */
    /* Speaking                                                           */
    /* ------------------------------------------------------------------ */

    @PluginMethod
    public void speak(final PluginCall call) {
        final String text = call.getString("text", "");
        if (text == null || text.isEmpty()) {
            JSObject result = new JSObject();
            result.put("outcome", "error");
            result.put("message", "Empty text");
            call.resolve(result);
            return;
        }
        final String engineId = call.getString("engineId", null);
        final String voiceId = call.getString("voiceId", null);
        final String lang = call.getString("lang", null);
        final double rate = call.getDouble("rate", 1.0);
        final double pitch = call.getDouble("pitch", 1.0);
        final double volume = call.getDouble("volume", 1.0);

        if (pendingSpeakCall != null) {
            // Never queue: a new request supersedes the previous one.
            JSObject interrupted = new JSObject();
            interrupted.put("outcome", "interrupted");
            pendingSpeakCall.resolve(interrupted);
            pendingSpeakCall = null;
        }

        bindEngine(engineId, new EngineCallback() {
            @Override
            public void onReady(TextToSpeech engine) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && voiceId != null && !voiceId.isEmpty()) {
                    try {
                        for (Voice voice : engine.getVoices()) {
                            if (voice.getName().equals(voiceId)) {
                                engine.setVoice(voice);
                                break;
                            }
                        }
                    } catch (Exception ignored) {
                        // Voice unavailable: fall back to the language below.
                    }
                }
                if (lang != null && !lang.isEmpty()) {
                    Locale locale = Locale.forLanguageTag(lang);
                    if (locale != null) {
                        int status = engine.setLanguage(locale);
                        if (status == TextToSpeech.LANG_MISSING_DATA
                                || status == TextToSpeech.LANG_NOT_SUPPORTED) {
                            JSObject result = new JSObject();
                            result.put("outcome", "error");
                            result.put("message", "Language not installed: " + lang);
                            call.resolve(result);
                            return;
                        }
                    }
                }
                engine.setSpeechRate((float) Math.max(0.1, Math.min(4.0, rate)));
                engine.setPitch((float) Math.max(0.1, Math.min(3.0, pitch)));

                final String utteranceId = UUID.randomUUID().toString();
                pendingUtteranceId = utteranceId;
                pendingSpeakCall = call;

                engine.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String id) { }

                    @Override
                    public void onDone(String id) {
                        resolvePending("end");
                    }

                    @Override
                    public void onError(String id) {
                        resolvePending("error");
                    }

                    @Override
                    public void onError(String id, int errorCode) {
                        resolvePending("error");
                    }

                    @Override
                    public void onStop(String id, boolean interrupted) {
                        resolvePending(interrupted ? "interrupted" : "end");
                    }
                });

                // Pass a Bundle explicitly: a bare `null` is ambiguous between the
                // Bundle and HashMap overloads of TextToSpeech.speak().
                android.os.Bundle speakParams = new android.os.Bundle();
                int queued = engine.speak(text, TextToSpeech.QUEUE_FLUSH, speakParams, utteranceId);
                if (queued != TextToSpeech.SUCCESS) {
                    resolvePending("error");
                }
            }

            @Override
            public void onError(String message) {
                JSObject result = new JSObject();
                result.put("outcome", "error");
                result.put("message", message);
                call.resolve(result);
            }
        });
    }

    private void resolvePending(String outcome) {
        PluginCall call = pendingSpeakCall;
        pendingSpeakCall = null;
        pendingUtteranceId = null;
        if (call == null) return;
        JSObject result = new JSObject();
        result.put("outcome", outcome);
        call.resolve(result);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        if (tts != null) {
            tts.stop();
        }
        resolvePending("interrupted");
        JSObject result = new JSObject();
        result.put("stopped", true);
        call.resolve(result);
    }

    /**
     * Android's TextToSpeech has no pause primitive. The JS narrator cancels and
     * re-speaks the current sentence, so these exist only for interface parity.
     */
    @PluginMethod
    public void pause(PluginCall call) {
        if (tts != null) tts.stop();
        resolvePending("interrupted");
        call.resolve();
    }

    @PluginMethod
    public void resume(PluginCall call) {
        call.resolve();
    }

    @PluginMethod
    public void openSystemTtsSettings(PluginCall call) {
        try {
            Intent intent = new Intent("com.android.settings.TTS_SETTINGS");
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            call.resolve();
        } catch (Exception first) {
            try {
                Intent fallback = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(fallback);
                call.resolve();
            } catch (Exception second) {
                call.reject("Could not open TTS settings: " + second.getMessage());
            }
        }
    }

    /* ------------------------------------------------------------------ */
    /* Engine binding                                                     */
    /* ------------------------------------------------------------------ */

    private interface EngineCallback {
        void onReady(TextToSpeech engine);

        void onError(String message);
    }

    /** Bind (or rebind) a TextToSpeech instance to the requested engine. */
    private void bindEngine(String engineId, final EngineCallback callback) {
        boolean sameEngine = tts != null
                && (engineId == null || engineId.equals(boundEngine));

        if (sameEngine) {
            callback.onReady(tts);
            return;
        }

        if (tts != null) {
            try {
                tts.shutdown();
            } catch (Exception ignored) {
                // Already gone.
            }
            tts = null;
            boundEngine = null;
        }

        final String target = engineId;
        TextToSpeech.OnInitListener listener = (status) -> {
            if (status == TextToSpeech.SUCCESS) {
                boundEngine = target;
                callback.onReady(tts);
            } else {
                callback.onError("TTS engine failed to initialise (status " + status + ")");
            }
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.ICE_CREAM_SANDWICH_MR1 && target != null) {
            tts = new TextToSpeech(getContext(), listener, target);
        } else {
            tts = new TextToSpeech(getContext(), listener);
        }
    }

    @Override
    protected void handleOnDestroy() {
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
                // Nothing to release.
            }
            tts = null;
        }
        super.handleOnDestroy();
    }
}
