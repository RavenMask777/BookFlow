package app.bookflow.reader.tts;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.annotation.Nullable;

public class BookFlowTtsSessionState {
  public interface EventDispatcher {
    void onTtsEvent(String type, Bundle data);
  }

  private static final String PREFS_NAME = "bookflow_tts_session";
  private static final String KEY_BOOK_ID = "bookId";
  private static final String KEY_BOOK_TITLE = "bookTitle";
  private static final String KEY_CHAPTER_TITLE = "chapterTitle";
  private static final String KEY_SEGMENT_LABEL = "segmentLabel";
  private static final String KEY_PROGRESS_PERCENT = "progressPercent";
  private static final String KEY_IS_PLAYING = "isPlaying";
  private static final String KEY_STATUS_TEXT = "statusText";
  private static final String KEY_ENGINE_ID = "engineId";
  private static final String KEY_VOICE_ID = "voiceId";
  private static final String KEY_LANGUAGE = "language";
  private static final String KEY_RATE = "rate";
  private static final String KEY_PITCH = "pitch";
  private static final String KEY_RESUME_POLICY = "resumeAfterCallPolicy";
  private static final String KEY_PENDING_LAUNCH_BOOK_ID = "pendingLaunchBookId";

  private static BookFlowTtsSessionState instance;

  public String bookId = "";
  public String bookTitle = "BookFlow";
  public String chapterTitle = "Tap a book to start reading";
  public String segmentLabel = "";
  public int progressPercent = 0;
  public boolean isPlaying = false;
  public String statusText = "Ready";
  public String engineId = "system";
  public String voiceId = "";
  public String language = "en-US";
  public float rate = 1.0f;
  public float pitch = 1.0f;
  public String resumeAfterCallPolicy = "manual";

  private @Nullable EventDispatcher dispatcher;

  private BookFlowTtsSessionState(Context context) {
    SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    bookId = prefs.getString(KEY_BOOK_ID, "");
    bookTitle = prefs.getString(KEY_BOOK_TITLE, "BookFlow");
    chapterTitle = prefs.getString(KEY_CHAPTER_TITLE, "Ready to narrate");
    segmentLabel = prefs.getString(KEY_SEGMENT_LABEL, "");
    progressPercent = prefs.getInt(KEY_PROGRESS_PERCENT, 0);
    isPlaying = false; // Service always starts non-playing after cold process kill
    statusText = prefs.getString(KEY_STATUS_TEXT, "Ready");
    engineId = prefs.getString(KEY_ENGINE_ID, "system");
    voiceId = prefs.getString(KEY_VOICE_ID, "");
    language = prefs.getString(KEY_LANGUAGE, "en-US");
    rate = prefs.getFloat(KEY_RATE, 1.0f);
    pitch = prefs.getFloat(KEY_PITCH, 1.0f);
    resumeAfterCallPolicy = prefs.getString(KEY_RESUME_POLICY, "manual");
  }

  public static synchronized BookFlowTtsSessionState getInstance(Context context) {
    if (instance == null) {
      instance = new BookFlowTtsSessionState(context);
    }
    return instance;
  }

  public synchronized void save(Context context) {
    SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    prefs.edit()
      .putString(KEY_BOOK_ID, bookId != null ? bookId : "")
      .putString(KEY_BOOK_TITLE, bookTitle != null ? bookTitle : "BookFlow")
      .putString(KEY_CHAPTER_TITLE, chapterTitle != null ? chapterTitle : "")
      .putString(KEY_SEGMENT_LABEL, segmentLabel != null ? segmentLabel : "")
      .putInt(KEY_PROGRESS_PERCENT, Math.max(0, Math.min(100, progressPercent)))
      .putBoolean(KEY_IS_PLAYING, isPlaying)
      .putString(KEY_STATUS_TEXT, statusText != null ? statusText : "Ready")
      .putString(KEY_ENGINE_ID, engineId != null ? engineId : "system")
      .putString(KEY_VOICE_ID, voiceId != null ? voiceId : "")
      .putString(KEY_LANGUAGE, language != null ? language : "en-US")
      .putFloat(KEY_RATE, rate)
      .putFloat(KEY_PITCH, pitch)
      .putString(KEY_RESUME_POLICY, resumeAfterCallPolicy != null ? resumeAfterCallPolicy : "manual")
      .apply();
  }

  public synchronized void setPendingLaunchBookId(Context context, @Nullable String targetBookId) {
    if (targetBookId == null || targetBookId.trim().isEmpty()) return;
    SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    prefs.edit().putString(KEY_PENDING_LAUNCH_BOOK_ID, targetBookId.trim()).apply();
  }

  public synchronized @Nullable String consumePendingLaunchBookId(Context context) {
    SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    String val = prefs.getString(KEY_PENDING_LAUNCH_BOOK_ID, null);
    if (val != null) {
      prefs.edit().remove(KEY_PENDING_LAUNCH_BOOK_ID).apply();
    }
    return (val != null && !val.trim().isEmpty()) ? val : null;
  }

  public synchronized void setDispatcher(@Nullable EventDispatcher d) {
    this.dispatcher = d;
  }

  public void dispatchEvent(String type, @Nullable Bundle data) {
    EventDispatcher target;
    synchronized (this) {
      target = this.dispatcher;
    }
    if (target != null) {
      target.onTtsEvent(type, data != null ? data : new Bundle());
    }
  }
}
