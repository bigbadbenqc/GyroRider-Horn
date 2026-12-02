package com.unihorn.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;
import android.view.KeyEvent;

import androidx.core.app.NotificationCompat;

/**
 * Service de premier plan qui garde une session média active.
 *
 * Pourquoi ça marche écran éteint : Android envoie les touches média (Play) de la
 * télécommande Bluetooth à la dernière session média active. Le service en
 * premier plan garde cette session ouverte, même quand l'écran est éteint.
 *
 * Pourquoi les boutons de volume ne sont pas utilisés : Android les réserve pour
 * régler le volume du téléphone. Les intercepter bloquerait ce réglage.
 */
public class HornMediaService extends Service {
    private static final String CHANNEL = "horn_media";
    private static final int NOTIF_ID = 42;
    // Index du son choisi dans les réglages (0 = klaxon de vélo, 1 = aigu, 2 = grave)
    private static final int[] SOUNDS = {R.raw.horn_default, R.raw.horn_aigu, R.raw.horn_grave};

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
            // Appui sur Play : réagit dès l'appui (DOWN). L'appui long répète la touche,
            // ces répétitions sont ignorées pour ne klaxonner qu'une fois.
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
                            honk();
                        }
                        return true; // évite les rappels onPlay/onPause en double
                    default:
                        return super.onMediaButtonEvent(mediaButtonIntent);
                }
            }

            @Override
            public void onPlay() {
                honk();
            }

            @Override
            public void onPause() {
                honk();
            }

            @Override
            public void onStop() {
                stopHonk();
            }
        });
        // État « en pause » : Play arrive comme commande Play, et les boutons de volume
        // restent au système (pas de capture du volume).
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
                        | PlaybackStateCompat.ACTION_PAUSE
                        | PlaybackStateCompat.ACTION_PLAY_PAUSE
                        | PlaybackStateCompat.ACTION_STOP)
                .setState(state, 0, 1f)
                .build());
    }

    private void honk() {
        stopHonk();
        int index = getSharedPreferences("horn", Context.MODE_PRIVATE).getInt("sound", 0);
        if (index < 0 || index >= SOUNDS.length) index = 0;
        player = MediaPlayer.create(this, SOUNDS[index]);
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
