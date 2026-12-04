package com.bookflow.tts;

import android.app.Notification;
import android.graphics.drawable.Icon;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

/**
 * Foreground service that keeps narration alive when BookFlow is backgrounded
 * or the screen is locked, and exposes lock-screen / notification controls.
 *
 * The web layer drives it: BookFlowTtsPlugin calls start/update/stop here and
 * registers a listener for the notification actions. All actual speech still
 * happens through TextToSpeech in the plugin.
 *
 * NOTE: shipped as source only, not compiled or run here. See README.md.
 */
public class TtsPlaybackService extends Service {

    public static final String ACTION_START = "com.bookflow.tts.START";
    public static final String ACTION_UPDATE = "com.bookflow.tts.UPDATE";
    public static final String ACTION_STOP = "com.bookflow.tts.STOP";
    public static final String ACTION_PLAY = "com.bookflow.tts.PLAY";
    public static final String ACTION_PAUSE = "com.bookflow.tts.PAUSE";
    public static final String ACTION_NEXT = "com.bookflow.tts.NEXT";
    public static final String ACTION_PREV = "com.bookflow.tts.PREV";

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_ARTIST = "artist";
    public static final String EXTRA_CHAPTER = "chapter";
    public static final String EXTRA_PLAYING = "playing";

    private static final String CHANNEL_ID = "bookflow_tts";
    private static final int NOTIFICATION_ID = 4711;

    /** Set by the plugin so notification actions can reach the narrator. */
    public interface ActionListener {
        void onPlay();

        void onPause();

        void onStop();

        void onNext();

        void onPrevious();
    }

    private static ActionListener actionListener;

    private MediaSession mediaSession;
    private boolean playing = false;
    private String title = "BookFlow";
    private String artist = "";
    private String chapter = "";

    public static void setActionListener(ActionListener listener) {
        actionListener = listener;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        mediaSession = new MediaSession(this, "BookFlowTts");
        mediaSession.setCallback(new MediaSession.Callback() {
            @Override
            public void onPlay() {
                if (actionListener != null) actionListener.onPlay();
            }

            @Override
            public void onPause() {
                if (actionListener != null) actionListener.onPause();
            }

            @Override
            public void onStop() {
                if (actionListener != null) actionListener.onStop();
                stopSelf();
            }

            @Override
            public void onSkipToNext() {
                if (actionListener != null) actionListener.onNext();
            }

            @Override
            public void onSkipToPrevious() {
                if (actionListener != null) actionListener.onPrevious();
            }
        });
        mediaSession.setActive(true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_STICKY;
        String action = intent.getAction();
        if (action == null) action = ACTION_UPDATE;

        switch (action) {
            case ACTION_PLAY:
                if (actionListener != null) actionListener.onPlay();
                break;
            case ACTION_PAUSE:
                if (actionListener != null) actionListener.onPause();
                break;
            case ACTION_NEXT:
                if (actionListener != null) actionListener.onNext();
                break;
            case ACTION_PREV:
                if (actionListener != null) actionListener.onPrevious();
                break;
            case ACTION_STOP:
                if (actionListener != null) actionListener.onStop();
                stopSelf();
                return START_NOT_STICKY;
            default:
                break;
        }

        if (intent.hasExtra(EXTRA_TITLE)) title = intent.getStringExtra(EXTRA_TITLE);
        if (intent.hasExtra(EXTRA_ARTIST)) artist = intent.getStringExtra(EXTRA_ARTIST);
        if (intent.hasExtra(EXTRA_CHAPTER)) chapter = intent.getStringExtra(EXTRA_CHAPTER);
        if (intent.hasExtra(EXTRA_PLAYING)) playing = intent.getBooleanExtra(EXTRA_PLAYING, playing);

        updateSession();
        startForeground(NOTIFICATION_ID, buildNotification());
        return START_STICKY;
    }

    private void updateSession() {
        if (mediaSession == null) return;
        MediaMetadata metadata = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, chapter != null && !chapter.isEmpty() ? chapter : title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, title)
                .build();
        mediaSession.setMetadata(metadata);

        PlaybackState.Builder state = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY
                        | PlaybackState.ACTION_PAUSE
                        | PlaybackState.ACTION_STOP
                        | PlaybackState.ACTION_SKIP_TO_NEXT
                        | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
                .setState(
                        playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        playing ? PlaybackState.PLAYBACK_POSITION_UNKNOWN : 0,
                        playing ? 1f : 0f);
        mediaSession.setPlaybackState(state.build());
    }

    private PendingIntent serviceIntent(String action) {
        Intent intent = new Intent(this, TtsPlaybackService.class);
        intent.setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getService(this, action.hashCode(), intent, flags);
    }

    /** Tapping the notification brings BookFlow back to the reader. */
    private PendingIntent contentIntent() {
        Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
        if (launch == null) return null;
        launch.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getActivity(this, 0, launch, flags);
    }

    private Notification.Action action(int iconRes, CharSequence label, PendingIntent intent) {
        Icon icon = Icon.createWithResource(this, iconRes);
        return new Notification.Action.Builder(icon, label, intent).build();
    }

    private Notification buildNotification() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        builder.setContentTitle(title)
                .setContentText(chapter)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setOngoing(playing)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PUBLIC);

        PendingIntent open = contentIntent();
        if (open != null) {
            builder.setContentIntent(open);
        }

        // Order matters: the media-style compact row shows actions 0..2, mirroring
        // the bubble's transport row (previous / play-pause / next).
        builder.addAction(action(android.R.drawable.ic_media_previous, "Previous", serviceIntent(ACTION_PREV)));
        builder.addAction(action(
                playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                playing ? "Pause" : "Play",
                serviceIntent(playing ? ACTION_PAUSE : ACTION_PLAY)));
        builder.addAction(action(android.R.drawable.ic_media_next, "Next", serviceIntent(ACTION_NEXT)));
        builder.addAction(action(android.R.drawable.ic_menu_close_clear_cancel, "Stop", serviceIntent(ACTION_STOP)));

        // Framework MediaStyle (API 21+) takes the framework MediaSession token, so
        // the plugin needs no androidx.media dependency at all.
        builder.setStyle(new Notification.MediaStyle()
                .setMediaSession(mediaSession.getSessionToken())
                .setShowActionsInCompactView(0, 1, 2));

        return builder.build();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Narration", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Playback controls while BookFlow reads aloud");
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    @Override
    public void onDestroy() {
        if (mediaSession != null) {
            mediaSession.setActive(false);
            mediaSession.release();
            mediaSession = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
