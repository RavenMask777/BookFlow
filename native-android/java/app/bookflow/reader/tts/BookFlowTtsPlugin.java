package app.bookflow.reader.tts;

import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import androidx.core.content.ContextCompat;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.List;
import java.util.Set;

@CapacitorPlugin(name = "BookFlowTts")
public class BookFlowTtsPlugin extends Plugin {
  private TextToSpeech voiceProbeTts;

  @Override
  public void load() {
    super.load();
    BookFlowTtsSessionState.getInstance(getContext()).setDispatcher((type, data) -> {
      JSObject payload = new JSObject();
      payload.put("type", type);
      if (data != null) {
        for (String key : data.keySet()) {
          Object val = data.get(key);
          if (val != null) {
            payload.put(key, val);
          }
        }
      }
      notifyListeners("ttsEvent", payload);
    });
  }

  @Override
  protected void handleOnDestroy() {
    BookFlowTtsSessionState.getInstance(getContext()).setDispatcher(null);
    if (voiceProbeTts != null) {
      try {
        voiceProbeTts.shutdown();
      } catch (Exception ignored) {
      }
      voiceProbeTts = null;
    }
    super.handleOnDestroy();
  }

  @PluginMethod
  public void getEngines(PluginCall call) {
    TextToSpeech probe = new TextToSpeech(getContext().getApplicationContext(), status -> {});
    try {
      List<TextToSpeech.EngineInfo> list = probe.getEngines();
      String defaultEngine = probe.getDefaultEngine();
      JSArray engines = new JSArray();
      if (list != null) {
        for (TextToSpeech.EngineInfo info : list) {
          JSObject obj = new JSObject();
          obj.put("id", info.name);
          obj.put("label", info.label != null ? info.label : info.name);
          obj.put("isDefault", info.name.equals(defaultEngine));
          obj.put("isNative", true);
          engines.put(obj);
        }
      }
      probe.shutdown();
      JSObject res = new JSObject();
      res.put("engines", engines);
      call.resolve(res);
    } catch (Exception ex) {
      try {
        probe.shutdown();
      } catch (Exception ignored) {
      }
      JSObject fallback = new JSObject();
      JSArray arr = new JSArray();
      JSObject def = new JSObject();
      def.put("id", "system");
      def.put("label", "Android System Speech Engine");
      def.put("isDefault", true);
      def.put("isNative", true);
      arr.put(def);
      fallback.put("engines", arr);
      call.resolve(fallback);
    }
  }

  @PluginMethod
  public void getVoices(PluginCall call) {
    String requestedEngine = call.getString("engineId", "system");
    final String enginePkg = (requestedEngine == null || requestedEngine.trim().isEmpty() || "system".equals(requestedEngine))
      ? null
      : requestedEngine.trim();

    if (voiceProbeTts != null) {
      try {
        voiceProbeTts.shutdown();
      } catch (Exception ignored) {
      }
      voiceProbeTts = null;
    }

    TextToSpeech.OnInitListener listener = status -> {
      JSArray arr = new JSArray();
      if (status == TextToSpeech.SUCCESS && voiceProbeTts != null) {
        try {
          Set<Voice> voiceSet = voiceProbeTts.getVoices();
          Voice defVoice = voiceProbeTts.getDefaultVoice();
          if (voiceSet != null) {
            for (Voice v : voiceSet) {
              JSObject obj = new JSObject();
              obj.put("id", v.getName());
              obj.put("name", v.getName());
              obj.put("lang", v.getLocale() != null ? v.getLocale().toLanguageTag() : "en-US");
              obj.put("engineId", enginePkg != null ? enginePkg : "system");
              obj.put("localService", !v.isNetworkConnectionRequired());
              obj.put("requiresNetwork", v.isNetworkConnectionRequired());
              obj.put("isDefault", defVoice != null && v.getName().equals(defVoice.getName()));
              arr.put(obj);
            }
          }
        } catch (Exception ignored) {
        }
      }
      if (voiceProbeTts != null) {
        try {
          voiceProbeTts.shutdown();
        } catch (Exception ignored) {
        }
        voiceProbeTts = null;
      }
      JSObject res = new JSObject();
      res.put("voices", arr);
      call.resolve(res);
    };

    voiceProbeTts = enginePkg == null
      ? new TextToSpeech(getContext().getApplicationContext(), listener)
      : new TextToSpeech(getContext().getApplicationContext(), listener, enginePkg);
  }

  @PluginMethod
  public void speakSegment(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    boolean ttsEnabled = Boolean.TRUE.equals(call.getBoolean("ttsEnabled", state.ttsEnabled));
    boolean showNotification = Boolean.TRUE.equals(call.getBoolean("showNotification", state.showNotification));
    boolean lockScreenControls = Boolean.TRUE.equals(call.getBoolean("lockScreenControls", state.lockScreenControls));
    boolean allowBackgroundPlayback = Boolean.TRUE.equals(call.getBoolean("allowBackgroundPlayback", state.allowBackgroundPlayback));
    boolean isPreview = Boolean.TRUE.equals(call.getBoolean("isPreview", false));

    state.ttsEnabled = ttsEnabled;
    state.showNotification = showNotification;
    state.lockScreenControls = lockScreenControls;
    state.allowBackgroundPlayback = allowBackgroundPlayback;
    state.save(getContext());

    String text = call.getString("text", "");
    if (!ttsEnabled || text == null || text.trim().isEmpty()) {
      JSObject res = new JSObject();
      res.put("started", false);
      res.put("reason", !ttsEnabled ? "Text-to-Speech is turned off." : "No speakable text.");
      call.resolve(res);
      return;
    }

    if (!isPreview) {
      state.hasActiveSession = true;
      state.save(getContext());
    }

    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_SPEAK);
    intent.putExtra(BookFlowTtsService.EXTRA_UTTERANCE_ID, call.getString("utteranceId", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_TEXT, text);
    intent.putExtra(BookFlowTtsService.EXTRA_ENGINE_ID, call.getString("engineId", "system"));
    intent.putExtra(BookFlowTtsService.EXTRA_VOICE_ID, call.getString("voiceId", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_LANGUAGE, call.getString("language", "en-US"));
    intent.putExtra(BookFlowTtsService.EXTRA_RATE, call.getFloat("rate", 1.0f));
    intent.putExtra(BookFlowTtsService.EXTRA_PITCH, call.getFloat("pitch", 1.0f));
    intent.putExtra(BookFlowTtsService.EXTRA_BOOK_ID, call.getString("bookId", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_BOOK_TITLE, call.getString("bookTitle", "BookFlow"));
    intent.putExtra(BookFlowTtsService.EXTRA_CHAPTER_TITLE, call.getString("chapterTitle", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_PROGRESS_PERCENT, call.getInt("progressPercent", 0));
    intent.putExtra(BookFlowTtsService.EXTRA_RESUME_POLICY, call.getString("resumeAfterCallPolicy", "manual"));
    intent.putExtra(BookFlowTtsService.EXTRA_TTS_ENABLED, ttsEnabled);
    intent.putExtra(BookFlowTtsService.EXTRA_SHOW_NOTIFICATION, showNotification);
    intent.putExtra(BookFlowTtsService.EXTRA_LOCK_SCREEN_CONTROLS, lockScreenControls);
    intent.putExtra(BookFlowTtsService.EXTRA_ALLOW_BACKGROUND, allowBackgroundPlayback);
    intent.putExtra(BookFlowTtsService.EXTRA_IS_PREVIEW, isPreview);

    if (!isPreview && allowBackgroundPlayback) {
      ContextCompat.startForegroundService(getContext(), intent);
    } else {
      getContext().startService(intent);
    }
    JSObject res = new JSObject();
    res.put("started", true);
    call.resolve(res);
  }

  @PluginMethod
  public void pause(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    if (!state.ttsEnabled || !state.hasActiveSession) {
      call.resolve();
      return;
    }
    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_PAUSE);
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void resume(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    if (!state.ttsEnabled || !state.hasActiveSession) {
      call.resolve();
      return;
    }
    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_PLAY);
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void stop(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    if (!state.hasActiveSession && !state.isPlaying) {
      NotificationManager nm = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) {
        nm.cancel(BookFlowTtsService.NOTIFICATION_ID);
      }
      state.clearActiveSession(getContext());
      BookFlowTtsWidgetProvider.refreshAllWidgets(getContext());
      call.resolve();
      return;
    }
    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_STOP);
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void setRate(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    if (!state.ttsEnabled || !state.hasActiveSession) {
      call.resolve();
      return;
    }
    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_SET_RATE);
    intent.putExtra(BookFlowTtsService.EXTRA_RATE, call.getFloat("rate", 1.0f));
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void setPitch(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    if (!state.ttsEnabled || !state.hasActiveSession) {
      call.resolve();
      return;
    }
    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_SET_PITCH);
    intent.putExtra(BookFlowTtsService.EXTRA_PITCH, call.getFloat("pitch", 1.0f));
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void updateMetadata(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    boolean ttsEnabled = Boolean.TRUE.equals(call.getBoolean("ttsEnabled", state.ttsEnabled));
    boolean showNotification = Boolean.TRUE.equals(call.getBoolean("showNotification", state.showNotification));
    boolean lockScreenControls = Boolean.TRUE.equals(call.getBoolean("lockScreenControls", state.lockScreenControls));
    boolean allowBackgroundPlayback = Boolean.TRUE.equals(call.getBoolean("allowBackgroundPlayback", state.allowBackgroundPlayback));

    state.ttsEnabled = ttsEnabled;
    state.showNotification = showNotification;
    state.lockScreenControls = lockScreenControls;
    state.allowBackgroundPlayback = allowBackgroundPlayback;
    state.save(getContext());

    if (!ttsEnabled || !state.hasActiveSession) {
      call.resolve();
      return;
    }

    Intent intent = new Intent(getContext(), BookFlowTtsService.class);
    intent.setAction(BookFlowTtsService.ACTION_UPDATE_META);
    intent.putExtra(BookFlowTtsService.EXTRA_BOOK_ID, call.getString("bookId", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_BOOK_TITLE, call.getString("bookTitle", "BookFlow"));
    intent.putExtra(BookFlowTtsService.EXTRA_CHAPTER_TITLE, call.getString("chapterTitle", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_SEGMENT_LABEL, call.getString("segmentLabel", ""));
    intent.putExtra(BookFlowTtsService.EXTRA_PROGRESS_PERCENT, call.getInt("progressPercent", 0));
    intent.putExtra(BookFlowTtsService.EXTRA_IS_PLAYING, call.getBoolean("isPlaying", false));
    intent.putExtra(BookFlowTtsService.EXTRA_TTS_ENABLED, ttsEnabled);
    intent.putExtra(BookFlowTtsService.EXTRA_SHOW_NOTIFICATION, showNotification);
    intent.putExtra(BookFlowTtsService.EXTRA_LOCK_SCREEN_CONTROLS, lockScreenControls);
    intent.putExtra(BookFlowTtsService.EXTRA_ALLOW_BACKGROUND, allowBackgroundPlayback);
    getContext().startService(intent);
    call.resolve();
  }

  @PluginMethod
  public void syncPolicy(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    state.ttsEnabled = Boolean.TRUE.equals(call.getBoolean("ttsEnabled", state.ttsEnabled));
    state.showNotification = Boolean.TRUE.equals(call.getBoolean("showNotification", state.showNotification));
    state.lockScreenControls = Boolean.TRUE.equals(call.getBoolean("lockScreenControls", state.lockScreenControls));
    state.allowBackgroundPlayback = Boolean.TRUE.equals(call.getBoolean("allowBackgroundPlayback", state.allowBackgroundPlayback));
    if (!state.ttsEnabled && !state.hasActiveSession) {
      state.statusText = "Disabled";
    }
    state.save(getContext());

    if (!state.ttsEnabled) {
      if (state.hasActiveSession || state.isPlaying) {
        Intent intent = new Intent(getContext(), BookFlowTtsService.class);
        intent.setAction(BookFlowTtsService.ACTION_STOP);
        getContext().startService(intent);
      } else {
        NotificationManager nm = (NotificationManager) getContext().getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
          nm.cancel(BookFlowTtsService.NOTIFICATION_ID);
        }
        BookFlowTtsWidgetProvider.refreshAllWidgets(getContext());
      }
      call.resolve();
      return;
    }

    if (state.hasActiveSession) {
      Intent intent = new Intent(getContext(), BookFlowTtsService.class);
      intent.setAction(BookFlowTtsService.ACTION_SYNC_POLICY);
      intent.putExtra(BookFlowTtsService.EXTRA_TTS_ENABLED, state.ttsEnabled);
      intent.putExtra(BookFlowTtsService.EXTRA_SHOW_NOTIFICATION, state.showNotification);
      intent.putExtra(BookFlowTtsService.EXTRA_LOCK_SCREEN_CONTROLS, state.lockScreenControls);
      intent.putExtra(BookFlowTtsService.EXTRA_ALLOW_BACKGROUND, state.allowBackgroundPlayback);
      getContext().startService(intent);
    } else {
      BookFlowTtsWidgetProvider.refreshAllWidgets(getContext());
    }
    call.resolve();
  }

  @PluginMethod
  public void openTtsSettings(PluginCall call) {
    JSObject res = new JSObject();
    try {
      Intent intent = new Intent("com.android.settings.TTS_SETTINGS");
      intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getContext().startActivity(intent);
      res.put("opened", true);
    } catch (Exception ex) {
      res.put("opened", false);
    }
    call.resolve(res);
  }

  @PluginMethod
  public void getPendingLaunchBookId(PluginCall call) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(getContext());
    String pending = state.consumePendingLaunchBookId(getContext());
    boolean openSettings = state.consumePendingOpenTtsSettings(getContext());
    JSObject res = new JSObject();
    if (pending != null) {
      res.put("bookId", pending);
    }
    res.put("openTtsSettings", openSettings);
    call.resolve(res);
  }
}
