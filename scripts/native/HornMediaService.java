package com.unihorn.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;

import java.io.File;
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
 *
 * Le son joué est le klaxon de vélo par défaut.
 */
public class HornMediaService extends Service {
    private static final String CHANNEL = "horn_media";
    private static final int NOTIF_ID = 42;

    /** Action envoyée par le service d'accessibilité pour klaxonner. */
    static final String ACTION_HONK = "com.unihorn.app.HONK";

    /** Vrai quand l'app est au premier plan (la page web gère alors les touches). */
    static volatile boolean appVisible = false;

    /** Heure du dernier klaxon natif (pour le flash de l'écran dans la page). */
    static volatile long lastHonkMs = 0;

    private MediaSessionCompat session;
    private MediaPlayer player;
    private long lastHonk = 0;

    /** Demande un klaxon depuis le service d'accessibilité. */
    static void requestHonk(Context c, int slot) {
        try {
            c.startService(new Intent(c, HornMediaService.class).setAction(ACTION_HONK).putExtra("slot", slot));
        } catch (Exception e) {
            log("démarrage du klaxon refusé : " + e.getMessage());
        }
    }

    // Journal de diagnostic, lu par la page web (mode diagnostic)
    private static final java.util.ArrayDeque<String> LOG = new java.util.ArrayDeque<>();

    static synchronized void log(String msg) {
        String ts = new java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(new java.util.Date());
        LOG.addLast(ts + " " + msg);
        while (LOG.size() > 200) LOG.removeFirst();
    }

    static synchronized String getLog() {
        StringBuilder b = new StringBuilder();
        for (String l : LOG) b.append(l).append('\n');
        return b.toString();
    }

    static synchronized void clearLog() {
        LOG.clear();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        log("service créé");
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
                log("media " + KeyEvent.keyCodeToString(ev.getKeyCode()) + " action=" + ev.getAction() + " rep=" + ev.getRepeatCount());
                // Toute touche apprise (Play, Next, Previous...) klaxonne, écran éteint.
                int learned = HornAccessService.slotForKey(HornMediaService.this, ev.getKeyCode());
                if (learned >= 0) {
                    if (ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) {
                        press(learned);
                    }
                    return true;
                }
                switch (ev.getKeyCode()) {
                    case KeyEvent.KEYCODE_MEDIA_PLAY:
                    case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                    case KeyEvent.KEYCODE_HEADSETHOOK:
                        if (ev.getAction() == KeyEvent.ACTION_DOWN && ev.getRepeatCount() == 0) {
                            press(slotOrDefault(ev.getKeyCode()));
                        }
                        return true; // évite les rappels onPlay/onPause en double
                    default:
                        return super.onMediaButtonEvent(mediaButtonIntent);
                }
            }

            @Override
            public void onPlay() {
                log("callback onPlay");
                honk();
            }

            @Override
            public void onPause() {
                log("callback onPause");
                honk();
            }

            @Override
            public void onStop() {
                stopHonk();
            }
        });
        // État « en pause » : Play arrive comme commande Play, et les boutons de volume
        // restent au système.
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
        if (intent != null && ACTION_HONK.equals(intent.getAction())) {
            press(intent.getIntExtra("slot", 0));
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

    /** Fichier du son importé pour un bouton (écrit par le pont). Bouton 1 : horn_custom. */
    static File customFile(Context c, int slot) {
        return new File(c.getFilesDir(), slot == 0 ? "horn_custom" : "horn_custom" + slot);
    }

    /** Bouton de la télécommande associé à ce code de touche (Play = bouton 1 par défaut). */
    private int slotOrDefault(int keyCode) {
        int s = HornAccessService.slotForKey(this, keyCode);
        return s < 0 ? 0 : s;
    }

    /** Un appui de la télécommande. Anti-doublon : plusieurs chemins peuvent le signaler. */
    private void press(int slot) {
        long now = SystemClock.elapsedRealtime();
        if (now - lastHonk < 250) return;
        lastHonk = now;
        lastHonkMs = System.currentTimeMillis();
        if (loopOn(this)) {
            if (player != null) {
                log("boucle arrêtée");
                stopHonk();
                return;
            }
            honkNow(slot, true);
        } else {
            honkNow(slot, false);
        }
    }

    /** Réglage « Jouer en boucle », écrit par la page. */
    static boolean loopOn(Context c) {
        return HornAccessService.prefs(c).getBoolean("loop", false);
    }

    /** Touche Play sans bouton appris : bouton 1. */
    private void honk() {
        press(0);
    }

    private void honkNow(int slot, boolean loop) {
        log((loop ? "honk (boucle) " : "honk ") + (slot + 1));
        // Prend le focus média : notre session devient la plus récente à réagir à Play.
        try {
            session.setActive(true);
            setState(PlaybackStateCompat.STATE_PLAYING);
        } catch (Exception e) {
            log("focus média impossible : " + e.getMessage());
        }
        stopHonk();
        player = createPlayer(slot);
        if (player == null) return;
        if (loop) player.setLooping(true);
        final MediaPlayer current = player;
        current.setOnCompletionListener(mp -> {
            mp.release();
            if (player == current) player = null;
        });
        current.start();
    }

    /** Son importé pour ce bouton s'il existe, sinon le son par défaut du bouton. */
    private MediaPlayer createPlayer(int slot) {
        File f = customFile(this, slot);
        if (f.exists()) {
            try {
                MediaPlayer mp = new MediaPlayer();
                mp.setDataSource(this, Uri.fromFile(f));
                mp.prepare();
                return mp;
            } catch (Exception e) {
                log("son importé illisible, défaut utilisé : " + e.getMessage());
            }
        }
        int raw = slot == 1 ? R.raw.horn_grave : slot == 2 ? R.raw.horn_aigu : R.raw.horn_default;
        return MediaPlayer.create(this, raw);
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
