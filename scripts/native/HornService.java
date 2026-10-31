package com.unihorn.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.media.VolumeProvider;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.view.KeyEvent;

import java.io.File;

/**
 * Klaxon actif écran éteint : une session média reçoit les boutons de la télécommande Bluetooth
 * (lecture/pause, suivant, précédent, volume +/−) et joue le son enregistré par l'application.
 */
public class HornService extends Service {
    static final String ACTION_START = "com.unihorn.app.HORN_START";
    static final String ACTION_STOP = "com.unihorn.app.HORN_STOP";
    private static final String CHANNEL = "horn_bg";
    private static final int NOTIF_ID = 4217;
    private static final int FULL_MAX_MS = 12000;

    private MediaSession session;
    private MediaPlayer player;
    private AudioTrack silent;
    private PowerManager.WakeLock wake;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String key = "";
    private float volume = 0.8f;
    private boolean held = false;
    private boolean playing = false;
    private long startedAt = 0;
    private String baseTitle = "GyroRider Horn";
    private String baseText = "";

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) {
            shutdown();
            return START_NOT_STICKY;
        }
        if (intent != null) {
            key = intent.getStringExtra("key") == null ? "" : intent.getStringExtra("key");
            volume = intent.getFloatExtra("volume", 0.8f);
            goForeground(intent.getStringExtra("title"), intent.getStringExtra("text"));
        } else {
            goForeground("GyroRider Horn", "");
        }
        setupSession();
        keepAlive();
        return START_STICKY;
    }

    private void goForeground(String title, String text) {
        baseTitle = title == null ? "GyroRider Horn" : title;
        baseText = text == null ? "" : text;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "GyroRider Horn", NotificationManager.IMPORTANCE_LOW));
        }
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(getApplicationInfo().icon)
                .setContentTitle(title == null ? "GyroRider Horn" : title)
                .setContentText(text == null ? "" : text)
                .setOngoing(true)
                .setContentIntent(pi);
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    private boolean isVolumeKey() {
        return key.startsWith("AudioVolume");
    }

    private boolean matches(int code) {
        switch (key) {
            case "MediaPlayPause":
                return code == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == KeyEvent.KEYCODE_MEDIA_PLAY
                        || code == KeyEvent.KEYCODE_MEDIA_PAUSE || code == KeyEvent.KEYCODE_HEADSETHOOK
                        || code == KeyEvent.KEYCODE_MEDIA_STOP;
            case "MediaTrackNext":
                return code == KeyEvent.KEYCODE_MEDIA_NEXT;
            case "MediaTrackPrevious":
                return code == KeyEvent.KEYCODE_MEDIA_PREVIOUS;
            default:
                // Touche non multimédia ou non associée : n'importe quel bouton média déclenche le klaxon.
                return true;
        }
    }

    private void setupSession() {
        if (session == null) {
            session = new MediaSession(this, "GyroRiderHorn");
            session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS | MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS);
            session.setCallback(new MediaSession.Callback() {
                @Override
                public boolean onMediaButtonEvent(Intent intent) {
                    KeyEvent e = intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT);
                    if (e == null) return true;
                    if (e.getAction() == KeyEvent.ACTION_DOWN) showKey(KeyEvent.keyCodeToString(e.getKeyCode()));
                    if (!matches(e.getKeyCode())) return true;
                    if (e.getAction() == KeyEvent.ACTION_DOWN) {
                        if (e.getRepeatCount() == 0) honkStart();
                    } else if (e.getAction() == KeyEvent.ACTION_UP) {
                        handler.postDelayed(HornService.this::honkStop, 350);
                    }
                    return true;
                }
            });
        }
        // Les touches de volume ne sont détournées que si c'est le bouton choisi pour klaxonner.
        if (isVolumeKey()) {
            final boolean up = key.equals("AudioVolumeUp");
            VolumeProvider vp = new VolumeProvider(VolumeProvider.VOLUME_CONTROL_RELATIVE, 100, 50) {
                @Override
                public void onAdjustVolume(int direction) {
                    showKey(direction > 0 ? "VOLUME_UP" : "VOLUME_DOWN");
                    if (direction == 0 || (direction > 0) != up) return;
                    honkStart();
                    handler.removeCallbacks(releaseRunnable);
                    handler.postDelayed(releaseRunnable, 450);
                }
            };
            session.setPlaybackToRemote(vp);
        } else {
            session.setPlaybackToLocal(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        }
        PlaybackState st = new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                        | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_STOP)
                .setState(PlaybackState.STATE_PLAYING, 0, 1f).build();
        session.setPlaybackState(st);
        session.setActive(true);
    }

    private final Runnable releaseRunnable = this::honkStop;

    /** Silence en boucle + verrou CPU : maintient la session média prioritaire écran éteint. */
    private void keepAlive() {
        try {
            if (silent == null) {
                int sr = 8000;
                short[] zeros = new short[sr];
                silent = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(zeros.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC).build();
                silent.write(zeros, 0, zeros.length);
                silent.setLoopPoints(0, zeros.length, -1);
                silent.play();
            }
        } catch (Exception ignored) {
        }
        if (wake == null) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gyroriderhorn:bg");
            wake.setReferenceCounted(false);
            wake.acquire();
        }
    }

    /** Aide au diagnostic : la notification indique la dernière touche reçue. */
    private void showKey(String what) {
        try {
            goForeground(baseTitle, baseText + " · " + what);
        } catch (Exception ignored) {
        }
    }

    private void honkStart() {
        handler.removeCallbacks(releaseRunnable);
        held = true;
        if (playing) return;
        File f = new File(getFilesDir(), "horn.snd");
        if (!f.exists()) return;
        try {
            if (player != null) player.release();
            player = new MediaPlayer();
            // Flux « alarme » : audible même si le volume média du téléphone est à zéro.
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(f.getAbsolutePath());
            player.setVolume(volume, volume);
            player.setOnCompletionListener(mp -> {
                if (held) {
                    mp.seekTo(0);
                    mp.start();
                } else {
                    playing = false;
                }
            });
            player.setOnPreparedListener(mp -> {
                startedAt = System.currentTimeMillis();
                mp.start();
            });
            playing = true;
            player.prepareAsync();
        } catch (Exception e) {
            playing = false;
        }
    }

    /** Le son se termine tout seul (comme dans l'appli), sauf s'il dépasse 12 s. */
    private void honkStop() {
        held = false;
        if (!playing || player == null) return;
        try {
            if (player.getDuration() > FULL_MAX_MS) {
                player.stop();
                playing = false;
            }
        } catch (Exception ignored) {
        }
    }

    private void shutdown() {
        handler.removeCallbacksAndMessages(null);
        try { if (player != null) player.release(); } catch (Exception ignored) { }
        player = null;
        try { if (silent != null) { silent.stop(); silent.release(); } } catch (Exception ignored) { }
        silent = null;
        try { if (session != null) { session.setActive(false); session.release(); } } catch (Exception ignored) { }
        session = null;
        if (wake != null && wake.isHeld()) wake.release();
        wake = null;
        stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        shutdown();
        super.onDestroy();
    }
}
