package com.unihorn.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import androidx.core.app.NotificationCompat;

/**
 * Service de premier plan qui garde une session média active.
 * La touche Play (ou Play/Pause) d'une télécommande Bluetooth est reçue ici,
 * même quand l'écran est éteint, et déclenche le klaxon natif.
 */
public class HornMediaService extends Service {
    private static final String CHANNEL = "horn_media";
    private static final int NOTIF_ID = 42;

    private MediaSessionCompat session;
    private MediaPlayer player;

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        session = new MediaSessionCompat(this, "GyroRiderHorn");
        session.setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS
                | MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS);
        session.setCallback(new MediaSessionCompat.Callback() {
            @Override
            public void onPlay() {
                honk();
            }

            @Override
            public void onPlayPause() {
                honk();
            }

            @Override
            public void onStop() {
                stopHonk();
            }
        });
        // L'état reste « en pause » : la touche Play reste une commande Play à chaque appui.
        setState(PlaybackStateCompat.STATE_PAUSED);
        session.setActive(true);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }
        return START_STICKY;
    }

    private void setState(int state) {
        session.setPlaybackState(new PlaybackStateCompat.Builder()
                .setActions(PlaybackStateCompat.ACTION_PLAY
                        | PlaybackStateCompat.ACTION_PLAY_PAUSE
                        | PlaybackStateCompat.ACTION_STOP)
                .setState(state, 0, 1f)
                .build());
    }

    private void honk() {
        stopHonk();
        player = MediaPlayer.create(this, R.raw.horn_native);
        if (player == null) return;
        final MediaPlayer current = player;
        current.setOnCompletionListener(mp -> {
            mp.release();
            if (player == current) player = null;
        });
        current.start();
    }

    private void stopHonk() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Télécommande", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle("GyroRider Horn")
                .setContentText("Télécommande active : Play klaxonne")
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Override
    public void onDestroy() {
        stopHonk();
        if (session != null) {
            session.setActive(false);
            session.release();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
