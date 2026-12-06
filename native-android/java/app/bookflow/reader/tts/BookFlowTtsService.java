package app.bookflow.reader.tts;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.support.v4.media.MediaMetadataCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.telephony.PhoneStateListener;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.media.app.NotificationCompat.MediaStyle;
import java.util.Locale;

public class BookFlowTtsService extends Service {
  public static final String CHANNEL_ID = "bookflow_tts_playback";
  public static final int NOTIFICATION_ID = 4201;
  private static final long PAUSE_IDLE_TIMEOUT_MS = 5 * 60 * 1000L;

  public static final String ACTION_SPEAK = "app.bookflow.reader.tts.ACTION_SPEAK";
  public static final String ACTION_PLAY = "app.bookflow.reader.tts.ACTION_PLAY";
  public static final String ACTION_PAUSE = "app.bookflow.reader.tts.ACTION_PAUSE";
  public static final String ACTION_TOGGLE = "app.bookflow.reader.tts.ACTION_TOGGLE";
  public static final String ACTION_NEXT = "app.bookflow.reader.tts.ACTION_NEXT";
  public static final String ACTION_PREV = "app.bookflow.reader.tts.ACTION_PREV";
  public static final String ACTION_STOP = "app.bookflow.reader.tts.ACTION_STOP";
  public static final String ACTION_UPDATE_META = "app.bookflow.reader.tts.ACTION_UPDATE_META";
  public static final String ACTION_SET_RATE = "app.bookflow.reader.tts.ACTION_SET_RATE";
  public static final String ACTION_SET_PITCH = "app.bookflow.reader.tts.ACTION_SET_PITCH";
  public static final String ACTION_SYNC_POLICY = "app.bookflow.reader.tts.ACTION_SYNC_POLICY";

  public static final String EXTRA_UTTERANCE_ID = "utteranceId";
  public static final String EXTRA_TEXT = "text";
  public static final String EXTRA_ENGINE_ID = "engineId";
  public static final String EXTRA_VOICE_ID = "voiceId";
  public static final String EXTRA_LANGUAGE = "language";
  public static final String EXTRA_RATE = "rate";
  public static final String EXTRA_PITCH = "pitch";
  public static final String EXTRA_BOOK_ID = "bookId";
  public static final String EXTRA_BOOK_TITLE = "bookTitle";
  public static final String EXTRA_CHAPTER_TITLE = "chapterTitle";
  public static final String EXTRA_SEGMENT_LABEL = "segmentLabel";
  public static final String EXTRA_PROGRESS_PERCENT = "progressPercent";
  public static final String EXTRA_IS_PLAYING = "isPlaying";
  public static final String EXTRA_RESUME_POLICY = "resumeAfterCallPolicy";
  public static final String EXTRA_TTS_ENABLED = "ttsEnabled";
  public static final String EXTRA_SHOW_NOTIFICATION = "showNotification";
  public static final String EXTRA_LOCK_SCREEN_CONTROLS = "lockScreenControls";
  public static final String EXTRA_ALLOW_BACKGROUND = "allowBackgroundPlayback";
  public static final String EXTRA_IS_PREVIEW = "isPreview";

  private BookFlowTtsSessionState state;
  private TextToSpeech tts;
  private String activeEngineId = "";
  private boolean ttsReady = false;
  private PendingSpeak pendingSpeak = null;

  private MediaSessionCompat mediaSession;
  private AudioManager audioManager;
  private AudioFocusRequest audioFocusRequest;
  private boolean hasAudioFocus = false;
  private boolean wasPlayingBeforeCall = false;
  private boolean isForeground = false;

  private final Handler pauseIdleHandler = new Handler(Looper.getMainLooper());
  private final Runnable pauseIdleRunnable = () -> {
    if (state != null && !state.isPlaying) {
      stopAllAndFinish(false);
    }
  };

  private PowerManager.WakeLock wakeLock;
  private TelephonyManager telephonyManager;
  private Object telephonyCallbackOrListener;

  private static class PendingSpeak {
    final String utteranceId;
    final String text;
    final String voiceId;
    final String language;
    final float rate;
    final float pitch;

    PendingSpeak(String utteranceId, String text, String voiceId, String language, float rate, float pitch) {
      this.utteranceId = utteranceId;
      this.text = text;
      this.voiceId = voiceId;
      this.language = language;
      this.rate = rate;
      this.pitch = pitch;
    }
  }

  private final AudioManager.OnAudioFocusChangeListener audioFocusChangeListener = focusChange -> {
    if (focusChange == AudioManager.AUDIOFOCUS_LOSS || focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
      hasAudioFocus = false;
      boolean wasSpeaking = state != null && state.isPlaying;
      if (wasSpeaking) {
        pauseInternal("Audio focus paused", false);
      }
      Bundle b = new Bundle();
      if (state != null) b.putString("bookId", state.bookId);
      if (state != null) state.dispatchEvent("audioFocusLost", b);
    } else if (focusChange == AudioManager.AUDIOFOCUS_GAIN) {
      hasAudioFocus = true;
      Bundle b = new Bundle();
      if (state != null) {
        b.putString("bookId", state.bookId);
        b.putBoolean("shouldAutoResume", "auto".equals(state.resumeAfterCallPolicy));
        state.dispatchEvent("audioFocusGained", b);
      }
    }
  };

  @Override
  public void onCreate() {
    super.onCreate();
    state = BookFlowTtsSessionState.getInstance(this);
    audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
  }

  @Override
  public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent == null || intent.getAction() == null) {
      if (state == null || !state.ttsEnabled || !state.hasActiveSession) {
        stopAllAndFinish(false);
      }
      return START_NOT_STICKY;
    }

    String action = intent.getAction();
    switch (action) {
      case ACTION_SPEAK:
        handleSpeakIntent(intent);
        break;
      case ACTION_PLAY:
        handlePlayRequest();
        break;
      case ACTION_TOGGLE:
        if (!state.ttsEnabled || !state.hasActiveSession) {
          stopAllAndFinish(false);
        } else if (state.isPlaying) {
          pauseInternal("Paused", true);
        } else {
          handlePlayRequest();
        }
        break;
      case ACTION_PAUSE:
        pauseInternal("Paused", true);
        break;
      case ACTION_NEXT:
        if (state.ttsEnabled && state.hasActiveSession) {
          notifySimpleAction("actionNext");
        }
        break;
      case ACTION_PREV:
        if (state.ttsEnabled && state.hasActiveSession) {
          notifySimpleAction("actionPrev");
        }
        break;
      case ACTION_STOP:
        stopAllAndFinish(true);
        break;
      case ACTION_UPDATE_META:
        handleUpdateMetaIntent(intent);
        break;
      case ACTION_SYNC_POLICY:
        syncPolicyFromIntent(intent);
        if (!state.ttsEnabled) {
          stopAllAndFinish(true);
        } else {
          syncNotificationAndMediaSession();
        }
        break;
      case ACTION_SET_RATE:
        state.rate = clampFloat(intent.getFloatExtra(EXTRA_RATE, state.rate), 0.5f, 2.5f);
        if (tts != null && ttsReady) {
          tts.setSpeechRate(state.rate);
        }
        state.save(this);
        break;
      case ACTION_SET_PITCH:
        state.pitch = clampFloat(intent.getFloatExtra(EXTRA_PITCH, state.pitch), 0.5f, 2.0f);
        if (tts != null && ttsReady) {
          tts.setPitch(state.pitch);
        }
        state.save(this);
        break;
    }

    return START_NOT_STICKY;
  }

  private void syncPolicyFromIntent(Intent intent) {
    if (intent.hasExtra(EXTRA_TTS_ENABLED)) {
      state.ttsEnabled = intent.getBooleanExtra(EXTRA_TTS_ENABLED, state.ttsEnabled);
    }
    if (intent.hasExtra(EXTRA_SHOW_NOTIFICATION)) {
      state.showNotification = intent.getBooleanExtra(EXTRA_SHOW_NOTIFICATION, state.showNotification);
    }
    if (intent.hasExtra(EXTRA_LOCK_SCREEN_CONTROLS)) {
      state.lockScreenControls = intent.getBooleanExtra(EXTRA_LOCK_SCREEN_CONTROLS, state.lockScreenControls);
    }
    if (intent.hasExtra(EXTRA_ALLOW_BACKGROUND)) {
      state.allowBackgroundPlayback = intent.getBooleanExtra(EXTRA_ALLOW_BACKGROUND, state.allowBackgroundPlayback);
    }
  }

  private void handleSpeakIntent(Intent intent) {
    syncPolicyFromIntent(intent);
    boolean isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false);
    if (!state.ttsEnabled) {
      stopAllAndFinish(false);
      return;
    }

    String utteranceId = nonEmptyOr(intent.getStringExtra(EXTRA_UTTERANCE_ID), "bf_utt_" + System.currentTimeMillis());
    String text = intent.getStringExtra(EXTRA_TEXT);
    if (text == null || text.trim().isEmpty()) {
      return;
    }

    String engineId = nonEmptyOr(intent.getStringExtra(EXTRA_ENGINE_ID), "system");
    String voiceId = nonEmptyOr(intent.getStringExtra(EXTRA_VOICE_ID), "");
    String language = nonEmptyOr(intent.getStringExtra(EXTRA_LANGUAGE), "en-US");
    float rate = clampFloat(intent.getFloatExtra(EXTRA_RATE, 1.0f), 0.5f, 2.5f);
    float pitch = clampFloat(intent.getFloatExtra(EXTRA_PITCH, 1.0f), 0.5f, 2.0f);

    if (isPreview) {
      cancelPauseIdleTimer();
      requestAudioFocusIfNeeded();
      ensureTtsEngine(engineId, new PendingSpeak(utteranceId, text, voiceId, language, rate, pitch));
      return;
    }

    cancelPauseIdleTimer();
    String bookId = intent.getStringExtra(EXTRA_BOOK_ID);
    if (bookId != null) state.bookId = bookId;
    String bookTitle = intent.getStringExtra(EXTRA_BOOK_TITLE);
    if (bookTitle != null) state.bookTitle = bookTitle;
    String chapterTitle = intent.getStringExtra(EXTRA_CHAPTER_TITLE);
    if (chapterTitle != null) state.chapterTitle = chapterTitle;
    state.progressPercent = intent.getIntExtra(EXTRA_PROGRESS_PERCENT, state.progressPercent);
    String policy = intent.getStringExtra(EXTRA_RESUME_POLICY);
    if (policy != null) state.resumeAfterCallPolicy = policy;

    state.engineId = engineId;
    state.voiceId = voiceId;
    state.language = language;
    state.rate = rate;
    state.pitch = pitch;
    state.hasActiveSession = true;
    state.isPlaying = true;
    state.statusText = "Speaking";
    state.save(this);

    requestAudioFocusIfNeeded();
    acquireWakeLock();
    registerPrivacySafeCallMonitor();
    syncNotificationAndMediaSession();

    ensureTtsEngine(engineId, new PendingSpeak(utteranceId, text, voiceId, language, rate, pitch));
  }

  private void handlePlayRequest() {
    if (!state.ttsEnabled || !state.hasActiveSession) {
      stopAllAndFinish(false);
      return;
    }
    cancelPauseIdleTimer();
    state.isPlaying = true;
    state.statusText = "Speaking";
    state.save(this);
    requestAudioFocusIfNeeded();
    syncNotificationAndMediaSession();
    Bundle b = new Bundle();
    b.putString("bookId", state.bookId);
    state.dispatchEvent("actionPlay", b);
  }

  private void handleUpdateMetaIntent(Intent intent) {
    syncPolicyFromIntent(intent);
    if (!state.ttsEnabled) {
      stopAllAndFinish(false);
      return;
    }
    if (!state.hasActiveSession) {
      state.save(this);
      clearNotificationAndMediaSession();
      refreshWidgets();
      return;
    }
    String bId = intent.getStringExtra(EXTRA_BOOK_ID);
    if (bId != null) state.bookId = bId;
    String bTitle = intent.getStringExtra(EXTRA_BOOK_TITLE);
    if (bTitle != null) state.bookTitle = bTitle;
    String cTitle = intent.getStringExtra(EXTRA_CHAPTER_TITLE);
    if (cTitle != null) state.chapterTitle = cTitle;
    String segLbl = intent.getStringExtra(EXTRA_SEGMENT_LABEL);
    if (segLbl != null) state.segmentLabel = segLbl;
    if (intent.hasExtra(EXTRA_PROGRESS_PERCENT)) {
      state.progressPercent = intent.getIntExtra(EXTRA_PROGRESS_PERCENT, state.progressPercent);
    }
    if (intent.hasExtra(EXTRA_IS_PLAYING)) {
      state.isPlaying = intent.getBooleanExtra(EXTRA_IS_PLAYING, state.isPlaying);
      state.statusText = state.isPlaying ? "Speaking" : "Paused";
    }
    state.save(this);
    syncNotificationAndMediaSession();
  }

  private void ensureTtsEngine(String engineId, PendingSpeak speakRequest) {
    pendingSpeak = speakRequest;
    String normalizedEngine = (engineId == null || engineId.trim().isEmpty() || "system".equals(engineId))
      ? ""
      : engineId.trim();

    if (tts != null && ttsReady && normalizedEngine.equals(activeEngineId)) {
      speakPendingNow();
      return;
    }

    if (tts != null && !normalizedEngine.equals(activeEngineId)) {
      try {
        tts.stop();
        tts.shutdown();
      } catch (Exception ignored) {
      }
      tts = null;
      ttsReady = false;
    }

    if (tts == null) {
      activeEngineId = normalizedEngine;
      TextToSpeech.OnInitListener listener = status -> {
        if (status == TextToSpeech.SUCCESS && tts != null) {
          ttsReady = true;
          attachUtteranceListener();
          speakPendingNow();
        } else {
          ttsReady = false;
          if (pendingSpeak != null) {
            Bundle err = new Bundle();
            err.putString("utteranceId", pendingSpeak.utteranceId);
            err.putString("bookId", state.bookId);
            err.putString("error", "Android Text-to-Speech failed to initialize.");
            pendingSpeak = null;
            state.dispatchEvent("utteranceError", err);
          }
          pauseInternal("TTS unavailable", false);
        }
      };

      tts = normalizedEngine.isEmpty()
        ? new TextToSpeech(getApplicationContext(), listener)
        : new TextToSpeech(getApplicationContext(), listener, normalizedEngine);
    }
  }

  private void attachUtteranceListener() {
    if (tts == null) return;
    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
      @Override
      public void onStart(String utteranceId) {
        Bundle b = new Bundle();
        b.putString("utteranceId", utteranceId);
        b.putString("bookId", state.bookId);
        state.dispatchEvent("utteranceStart", b);
      }

      @Override
      public void onDone(String utteranceId) {
        Bundle b = new Bundle();
        b.putString("utteranceId", utteranceId);
        b.putString("bookId", state.bookId);
        state.dispatchEvent("utteranceDone", b);
      }

      @Override
      public void onError(String utteranceId) {
        onError(utteranceId, TextToSpeech.ERROR);
      }

      @Override
      public void onError(String utteranceId, int errorCode) {
        Bundle b = new Bundle();
        b.putString("utteranceId", utteranceId);
        b.putString("bookId", state.bookId);
        b.putString("error", "Speech synthesis error (" + errorCode + ")");
        state.dispatchEvent("utteranceError", b);
      }
    });
  }

  private void speakPendingNow() {
    PendingSpeak req = pendingSpeak;
    if (req == null || tts == null || !ttsReady) return;
    pendingSpeak = null;

    try {
      Locale locale = Locale.forLanguageTag(req.language);
      tts.setLanguage(locale);
      if (req.voiceId != null && !req.voiceId.isEmpty() && tts.getVoices() != null) {
        for (Voice v : tts.getVoices()) {
          if (req.voiceId.equals(v.getName())) {
            tts.setVoice(v);
            break;
          }
        }
      }
      tts.setSpeechRate(req.rate);
      tts.setPitch(req.pitch);

      Bundle params = new Bundle();
      params.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f);
      tts.speak(req.text, TextToSpeech.QUEUE_FLUSH, params, req.utteranceId);
    } catch (Exception ex) {
      Bundle b = new Bundle();
      b.putString("utteranceId", req.utteranceId);
      b.putString("bookId", state.bookId);
      b.putString("error", ex.getMessage() != null ? ex.getMessage() : "Unable to speak text");
      state.dispatchEvent("utteranceError", b);
    }
  }

  private void cancelPauseIdleTimer() {
    pauseIdleHandler.removeCallbacks(pauseIdleRunnable);
  }

  private void schedulePauseIdleTimer() {
    cancelPauseIdleTimer();
    pauseIdleHandler.postDelayed(pauseIdleRunnable, PAUSE_IDLE_TIMEOUT_MS);
  }

  private void pauseInternal(String label, boolean notifyJs) {
    pendingSpeak = null;
    if (tts != null) {
      try {
        tts.stop();
      } catch (Exception ignored) {
      }
    }
    state.isPlaying = false;
    state.statusText = label;
    state.save(this);
    releaseWakeLock();
    if (state.hasActiveSession) {
      schedulePauseIdleTimer();
    }
    syncNotificationAndMediaSession();

    if (notifyJs) {
      notifySimpleAction("actionPause");
    }
  }

  private void stopAllAndFinish(boolean notifyJs) {
    cancelPauseIdleTimer();
    pendingSpeak = null;
    if (tts != null) {
      try {
        tts.stop();
        tts.shutdown();
      } catch (Exception ignored) {
      }
      tts = null;
      ttsReady = false;
      activeEngineId = "";
    }
    if (state != null) {
      state.clearActiveSession(this);
    }
    abandonAudioFocus();
    releaseWakeLock();
    unregisterCallMonitor();
    clearNotificationAndMediaSession();
    refreshWidgets();

    if (notifyJs && state != null) {
      notifySimpleAction("actionStop");
    }
    stopSelf();
  }

  private void notifySimpleAction(String type) {
    Bundle b = new Bundle();
    b.putString("bookId", state.bookId);
    state.dispatchEvent(type, b);
  }

  private void ensureMediaSession() {
    if (mediaSession != null) return;
    mediaSession = new MediaSessionCompat(this, "BookFlowTtsSession");
    mediaSession.setCallback(new MediaSessionCompat.Callback() {
      @Override
      public void onPlay() {
        handlePlayRequest();
      }

      @Override
      public void onPause() {
        pauseInternal("Paused", true);
      }

      @Override
      public void onSkipToNext() {
        notifySimpleAction("actionNext");
      }

      @Override
      public void onSkipToPrevious() {
        notifySimpleAction("actionPrev");
      }

      @Override
      public void onStop() {
        stopAllAndFinish(true);
      }
    });
    mediaSession.setActive(true);
  }

  private void releaseMediaSession() {
    if (mediaSession == null) return;
    try {
      mediaSession.setPlaybackState(
        new PlaybackStateCompat.Builder()
          .setActions(0)
          .setState(PlaybackStateCompat.STATE_NONE, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
          .build()
      );
      mediaSession.setMetadata(null);
      mediaSession.setActive(false);
      mediaSession.release();
    } catch (Exception ignored) {
    }
    mediaSession = null;
  }

  private void updateMediaSessionMetadataAndState() {
    if (mediaSession == null) return;
    MediaMetadataCompat meta = new MediaMetadataCompat.Builder()
      .putString(MediaMetadataCompat.METADATA_KEY_TITLE, nonEmptyOr(state.bookTitle, "BookFlow"))
      .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, nonEmptyOr(state.chapterTitle, "Audiobook Narration"))
      .build();
    mediaSession.setMetadata(meta);

    int playbackState = state.isPlaying ? PlaybackStateCompat.STATE_PLAYING : PlaybackStateCompat.STATE_PAUSED;
    long actions =
      PlaybackStateCompat.ACTION_PLAY |
      PlaybackStateCompat.ACTION_PAUSE |
      PlaybackStateCompat.ACTION_PLAY_PAUSE |
      PlaybackStateCompat.ACTION_SKIP_TO_NEXT |
      PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS |
      PlaybackStateCompat.ACTION_STOP;
    mediaSession.setPlaybackState(
      new PlaybackStateCompat.Builder()
        .setActions(actions)
        .setState(playbackState, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, state.rate)
        .build()
    );
  }

  private void syncNotificationAndMediaSession() {
    boolean allowMediaSession = state.ttsEnabled && state.hasActiveSession && state.lockScreenControls;
    boolean requireForegroundService = state.ttsEnabled && state.hasActiveSession && state.allowBackgroundPlayback;
    boolean allowNotification = state.ttsEnabled && state.hasActiveSession && (state.allowBackgroundPlayback || state.showNotification);

    if (allowMediaSession) {
      ensureMediaSession();
      updateMediaSessionMetadataAndState();
    } else {
      releaseMediaSession();
    }

    if (requireForegroundService) {
      createNotificationChannel();
      Notification notification = buildNotification(allowMediaSession);
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
      } else {
        startForeground(NOTIFICATION_ID, notification);
      }
      isForeground = true;
    } else if (allowNotification) {
      if (isForeground) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
          stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
          stopForeground(true);
        }
        isForeground = false;
      }
      createNotificationChannel();
      NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
      if (nm != null) {
        nm.notify(NOTIFICATION_ID, buildNotification(allowMediaSession));
      }
    } else {
      clearNotificationAndMediaSession();
    }
    refreshWidgets();
  }

  private void clearNotificationAndMediaSession() {
    releaseMediaSession();
    if (isForeground) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        stopForeground(STOP_FOREGROUND_REMOVE);
      } else {
        stopForeground(true);
      }
      isForeground = false;
    }
    NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    if (nm != null) {
      nm.cancel(NOTIFICATION_ID);
    }
  }

  private Notification buildNotification(boolean attachMediaStyle) {
    Intent openIntent = new Intent(this, getMainActivityClass());
    openIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    if (state.bookId != null && !state.bookId.isEmpty()) {
      openIntent.putExtra("openBookId", state.bookId);
    }
    PendingIntent contentPi = PendingIntent.getActivity(
      this,
      100,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
    );

    PendingIntent prevPi = serviceActionPi(ACTION_PREV, 101);
    PendingIntent togglePi = serviceActionPi(state.isPlaying ? ACTION_PAUSE : ACTION_PLAY, 102);
    PendingIntent nextPi = serviceActionPi(ACTION_NEXT, 103);
    PendingIntent stopPi = serviceActionPi(ACTION_STOP, 104);

    String sub = nonEmptyOr(state.chapterTitle, "Narration")
      + (state.segmentLabel != null && !state.segmentLabel.isEmpty() ? " • " + state.segmentLabel : "");

    NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
      .setContentTitle(nonEmptyOr(state.bookTitle, "BookFlow"))
      .setContentText(sub)
      .setContentIntent(contentPi)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setOngoing(state.isPlaying)
      .setOnlyAlertOnce(true)
      .addAction(android.R.drawable.ic_media_previous, "Previous", prevPi)
      .addAction(
        state.isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
        state.isPlaying ? "Pause" : "Play",
        togglePi
      )
      .addAction(android.R.drawable.ic_media_next, "Next", nextPi)
      .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPi);

    if (attachMediaStyle && mediaSession != null) {
      builder.setStyle(
        new MediaStyle()
          .setMediaSession(mediaSession.getSessionToken())
          .setShowActionsInCompactView(0, 1, 2)
      );
    }

    return builder.build();
  }

  private PendingIntent serviceActionPi(String action, int reqCode) {
    Intent i = new Intent(this, BookFlowTtsService.class);
    i.setAction(action);
    return PendingIntent.getService(
      this,
      reqCode,
      i,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
    );
  }

  private void refreshWidgets() {
    BookFlowTtsWidgetProvider.refreshAllWidgets(this);
  }

  private void createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      NotificationChannel ch = new NotificationChannel(
        CHANNEL_ID,
        "BookFlow Read Aloud",
        NotificationManager.IMPORTANCE_LOW
      );
      ch.setDescription("Controls for offline book narration");
      ch.setShowBadge(false);
      NotificationManager nm = getSystemService(NotificationManager.class);
      if (nm != null) {
        nm.createNotificationChannel(ch);
      }
    }
  }

  private void requestAudioFocusIfNeeded() {
    if (audioManager == null || hasAudioFocus) return;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      audioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
          new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        .setAcceptsDelayedFocusGain(true)
        .setOnAudioFocusChangeListener(audioFocusChangeListener)
        .build();
      int res = audioManager.requestAudioFocus(audioFocusRequest);
      hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    } else {
      int res = audioManager.requestAudioFocus(
        audioFocusChangeListener,
        AudioManager.STREAM_MUSIC,
        AudioManager.AUDIOFOCUS_GAIN
      );
      hasAudioFocus = res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }
  }

  private void abandonAudioFocus() {
    if (audioManager == null) return;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
      audioManager.abandonAudioFocusRequest(audioFocusRequest);
    } else {
      audioManager.abandonAudioFocus(audioFocusChangeListener);
    }
    hasAudioFocus = false;
  }

  // Privacy-safe call interruption detection: reads ONLY coarse call state, never phone numbers/contacts/logs.
  private void registerPrivacySafeCallMonitor() {
    if (telephonyCallbackOrListener != null) return;
    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
      != PackageManager.PERMISSION_GRANTED) {
      return; // AudioManager audio focus still protects playback automatically without phone permission.
    }
    telephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
    if (telephonyManager == null) return;

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BookFlowCallCallback cb = new BookFlowCallCallback();
        telephonyManager.registerTelephonyCallback(getMainExecutor(), cb);
        telephonyCallbackOrListener = cb;
      } else {
        @SuppressWarnings("deprecation")
        PhoneStateListener legacyListener = new PhoneStateListener() {
          @Override
          public void onCallStateChanged(int callState, String incomingNumber) {
            handleCallStateChanged(callState);
          }
        };
        telephonyManager.listen(legacyListener, PhoneStateListener.LISTEN_CALL_STATE);
        telephonyCallbackOrListener = legacyListener;
      }
    } catch (SecurityException ignored) {
    }
  }

  private void unregisterCallMonitor() {
    if (telephonyManager != null && telephonyCallbackOrListener != null) {
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && telephonyCallbackOrListener instanceof TelephonyCallback) {
          telephonyManager.unregisterTelephonyCallback((TelephonyCallback) telephonyCallbackOrListener);
        } else if (telephonyCallbackOrListener instanceof PhoneStateListener) {
          @SuppressWarnings("deprecation")
          PhoneStateListener listener = (PhoneStateListener) telephonyCallbackOrListener;
          telephonyManager.listen(listener, PhoneStateListener.LISTEN_NONE);
        }
      } catch (Exception ignored) {
      }
      telephonyCallbackOrListener = null;
    }
  }

  @androidx.annotation.RequiresApi(api = Build.VERSION_CODES.S)
  private class BookFlowCallCallback extends TelephonyCallback implements TelephonyCallback.CallStateListener {
    @Override
    public void onCallStateChanged(int callState) {
      handleCallStateChanged(callState);
    }
  }

  private void handleCallStateChanged(int callState) {
    if (callState == TelephonyManager.CALL_STATE_RINGING || callState == TelephonyManager.CALL_STATE_OFFHOOK) {
      if (state.isPlaying) {
        wasPlayingBeforeCall = true;
        pauseInternal("Paused for call", false);
      }
      Bundle b = new Bundle();
      b.putString("bookId", state.bookId);
      state.dispatchEvent("callInterrupted", b);
    } else if (callState == TelephonyManager.CALL_STATE_IDLE) {
      boolean shouldAuto = wasPlayingBeforeCall && "auto".equals(state.resumeAfterCallPolicy) && hasAudioFocus;
      wasPlayingBeforeCall = false;
      Bundle b = new Bundle();
      b.putString("bookId", state.bookId);
      b.putBoolean("shouldAutoResume", shouldAuto);
      state.dispatchEvent("callEnded", b);
    }
  }

  private void acquireWakeLock() {
    if (wakeLock != null && wakeLock.isHeld()) return;
    PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
    if (pm != null) {
      wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BookFlow::TtsWakeLock");
      wakeLock.setReferenceCounted(false);
      wakeLock.acquire(60 * 60 * 1000L);
    }
  }

  private void releaseWakeLock() {
    if (wakeLock != null && wakeLock.isHeld()) {
      try {
        wakeLock.release();
      } catch (Exception ignored) {
      }
    }
  }

  @Override
  public void onDestroy() {
    cancelPauseIdleTimer();
    releaseWakeLock();
    abandonAudioFocus();
    unregisterCallMonitor();
    if (tts != null) {
      try {
        tts.stop();
        tts.shutdown();
      } catch (Exception ignored) {
      }
      tts = null;
      ttsReady = false;
    }
    clearNotificationAndMediaSession();
    super.onDestroy();
  }

  @Nullable
  @Override
  public IBinder onBind(Intent intent) {
    return null;
  }

  private Class<?> getMainActivityClass() {
    try {
      return Class.forName("app.bookflow.reader.MainActivity");
    } catch (ClassNotFoundException e) {
      return Service.class;
    }
  }

  private static String nonEmptyOr(@Nullable String val, String fallback) {
    return (val != null && !val.trim().isEmpty()) ? val : fallback;
  }

  private static float clampFloat(float val, float min, float max) {
    return Math.min(max, Math.max(min, val));
  }
}
