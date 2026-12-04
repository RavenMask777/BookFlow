package app.bookflow.reader.tts;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.widget.RemoteViews;
import app.bookflow.reader.R;

public class BookFlowTtsWidgetProvider extends AppWidgetProvider {

  public static void refreshAllWidgets(Context context) {
    AppWidgetManager mgr = AppWidgetManager.getInstance(context);
    if (mgr == null) return;
    int[] ids = mgr.getAppWidgetIds(new ComponentName(context, BookFlowTtsWidgetProvider.class));
    if (ids == null || ids.length == 0) return;
    for (int id : ids) {
      updateSingleWidget(context, mgr, id);
    }
  }

  @Override
  public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
    for (int appWidgetId : appWidgetIds) {
      updateSingleWidget(context, appWidgetManager, appWidgetId);
    }
  }

  @Override
  public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager, int appWidgetId, Bundle newOptions) {
    updateSingleWidget(context, appWidgetManager, appWidgetId);
  }

  private static void updateSingleWidget(Context context, AppWidgetManager manager, int widgetId) {
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(context);
    Bundle opts = manager.getAppWidgetOptions(widgetId);
    int minHeight = opts != null ? opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 64) : 64;
    boolean useLarge = minHeight >= 110;

    RemoteViews views = new RemoteViews(
      context.getPackageName(),
      useLarge ? R.layout.widget_bookflow_tts_large : R.layout.widget_bookflow_tts_compact
    );

    views.setTextViewText(R.id.widget_book_title, state.bookTitle != null && !state.bookTitle.isEmpty() ? state.bookTitle : "BookFlow");
    views.setTextViewText(
      R.id.widget_chapter_title,
      state.chapterTitle != null && !state.chapterTitle.isEmpty() ? state.chapterTitle : "Ready to narrate"
    );

    if (useLarge) {
      String statusMeta = state.statusText + (state.segmentLabel != null && !state.segmentLabel.isEmpty() ? " • " + state.segmentLabel : "");
      views.setTextViewText(R.id.widget_status_text, statusMeta);
      views.setProgressBar(R.id.widget_progress_bar, 100, Math.max(0, Math.min(100, state.progressPercent)), false);
      views.setOnClickPendingIntent(R.id.widget_btn_stop, servicePi(context, BookFlowTtsService.ACTION_STOP, 204, false));
    }

    views.setImageViewResource(
      R.id.widget_btn_play_pause,
      state.isPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play
    );
    views.setOnClickPendingIntent(R.id.widget_btn_prev, servicePi(context, BookFlowTtsService.ACTION_PREV, 201, false));
    views.setOnClickPendingIntent(
      R.id.widget_btn_play_pause,
      state.isPlaying
        ? servicePi(context, BookFlowTtsService.ACTION_PAUSE, 202, false)
        : servicePi(context, BookFlowTtsService.ACTION_PLAY, 202, Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
    );
    views.setOnClickPendingIntent(R.id.widget_btn_next, servicePi(context, BookFlowTtsService.ACTION_NEXT, 203, false));

    Intent launchIntent;
    try {
      launchIntent = new Intent(context, Class.forName("app.bookflow.reader.MainActivity"));
    } catch (ClassNotFoundException e) {
      launchIntent = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
    }
    if (launchIntent != null) {
      launchIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      if (state.bookId != null && !state.bookId.isEmpty()) {
        launchIntent.putExtra("openBookId", state.bookId);
      }
      PendingIntent openPi = PendingIntent.getActivity(
        context,
        200,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
      );
      views.setOnClickPendingIntent(R.id.widget_root, openPi);
    }

    manager.updateAppWidget(widgetId, views);
  }

  private static PendingIntent servicePi(Context context, String action, int requestCode, boolean foreground) {
    Intent i = new Intent(context, BookFlowTtsService.class);
    i.setAction(action);
    if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      return PendingIntent.getForegroundService(
        context,
        requestCode,
        i,
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
      );
    }
    return PendingIntent.getService(
      context,
      requestCode,
      i,
      PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
    );
  }
}
