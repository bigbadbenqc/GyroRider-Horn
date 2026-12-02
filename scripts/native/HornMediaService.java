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
import android.view.KeyEvent;
import androidx.media.VolumeProviderCompat;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import androidx.core.app.NotificationCompat;

/**
 * Service de premier plan qui garde une session média active.
 * Play (télécommande Bluetooth) joue le klaxon de vélo ; Volume + et Volume −
 * jouent les deux autres sons. Fonctionne écran éteint.
 */
public class HornMediaService extends Service {
    private static final String CHANNEL = "horn_media";
    private static final int NOTIF_ID = 42;
    // 0 = Play (klaxon de vélo), 1 = Volume + (électrique), 2 = Volume − (cloche)
    private static final int[] SOUNDS = {R.raw.horn_default, R.raw.horn_electric, R.raw.horn_bell};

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
            // Réagit à l'appui (DOWN) sur la touche Play, court ou long : l'appui long
            // répète la touche, on ignore ces répétitions pour ne klaxonner qu'une fois.
            @Override
            public boolean onMediaButtonEvent(Intent mediaButtonIntent) {
                KeyEvent ev = mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                if (ev == null) return super.onMediaButtonEvent(mediaButtonIntent);
                switch (ev.getKeyCode()) {
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                    case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    case KeyEvent.KEYCODE_HEADSETHOOK:
                        if (ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) {
                            honk(0);
                        }
                        return true; // empêche les rappels onPlay/onPause en double
                    default:
                        return super.onMediaButtonEvent(mediaButtonIntent);
                }
            }

            @Override
            public void onPlay() {
                honk(0);
            }

            @Override
            public void onPause() {
                honk(0);
            }

            @Override
            public void onStop() {
                stopHonk();
            }
        });
        // Les boutons de volume passent par cette session tant qu'elle est active.
        session.setPlaybackToRemote(new VolumeProviderCompat(
                VolumeProviderCompat.VOLUME_CONTROL_RELATIVE, 100, 50) {
            @Override
            public void onAdjustVolume(int direction) {
                if (direction > 0) honk(1);
                else if (direction < 0) honk(2);
            }
        });
        // État « en lecture » : Play/Play-Pause et les boutons de volume arrivent à la session.
        setState(PlaybackStateCompat.STATE_PLAYING);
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
                        | PlaybackStateCompat.ACTION_PAUSE
                        | PlaybackStateCompat.ACTION_PLAY_PAUSE
                        | PlaybackStateCompat.ACTION_STOP)
                .setState(state, 0, 1f)
                .build());
    }

    private void honk(int slot) {
        stopHonk();
        player = MediaPlayer.create(this, SOUNDS[slot]);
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
                .setContentText("Télécommande active : Play et volume klaxonnent")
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
