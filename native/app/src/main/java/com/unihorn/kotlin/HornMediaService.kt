package com.unihorn.kotlin

import android.app.NotificationChannel
import android.app.PendingIntent
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.view.KeyEvent
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

/**
 * Session média au premier plan : reçoit les touches de la télécommande Bluetooth même écran
 * éteint, comme la version web. Une notification discrète indique que la télécommande est active.
 */
class HornMediaService : Service() {

    private lateinit var session: MediaSessionCompat
    private lateinit var remote: RemoteMap
    private lateinit var horn: HornSound
    private var lastNextDownAt = 0L

    override fun onCreate() {
        super.onCreate()
        remote = RemoteMap(this)
        horn = HornSound(this)
        createChannel()
        horn.warm(horn.bigSlot)

        session = MediaSessionCompat(this, "GyroRiderHorn")
        session.setFlags(
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        session.setCallback(object : MediaSessionCompat.Callback() {
            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val event = keyEventFrom(mediaButtonIntent)
                    ?: return super.onMediaButtonEvent(mediaButtonIntent)
                // TEMPORAIRE : journal des touches reçues par la session média (écran éteint inclus)
                run {
                    val now = System.currentTimeMillis()
                    AccessKeyLog.add(
                        "%02d.%03d ".format((now / 1000) % 60, now % 1000) +
                            "MEDIA " + KeyEvent.keyCodeToString(event.keyCode) + " " +
                            (if (event.action == KeyEvent.ACTION_DOWN) "DOWN" else "UP") +
                            " rep=${event.repeatCount} dev=${event.device?.name ?: "?"}"
                    )
                }
                if (event.action == KeyEvent.ACTION_UP) {
                    if (remote.slotFor(event.keyCode) != null) horn.keyUp()
                    return true
                }
                if (event.repeatCount > 0) return true
                if (event.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT && remote.learningSlot < 0 &&
                    remote.slotFor(event.keyCode) == null
                ) {
                    // Remote D02 : double clic = deux « suivant » rapprochés. Un simple clic ne fait rien.
                    val at = System.currentTimeMillis()
                    if (at - lastNextDownAt <= DOUBLE_CLICK_MS) {
                        lastNextDownAt = 0L
                        horn.press(1) // Bouton 2
                    } else {
                        lastNextDownAt = at
                    }
                    return true
                }
                return handleKey(event.keyCode)
            }

            override fun onPlay() {
                horn.press(0)
            }
        })
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE
                )
                .setState(PlaybackStateCompat.STATE_PAUSED, 0L, 1f)
                .build()
        )
        session.isActive = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Bouton « Klaxonner » de la notification : même règle que le gros bouton (verrouillage).
        if (intent?.action == ACTION_HONK && !horn.locked) horn.press(horn.bigSlot)
        if (intent?.action == ACTION_LOCK) {
            horn.locked = !horn.locked
            if (horn.locked) horn.stop()
        }
        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        return START_STICKY
    }

    /** Apprend la touche si un bouton attend, sinon klaxonne le bouton associé. */
    private fun handleKey(code: Int): Boolean {
        val learning = remote.learningSlot
        if (learning >= 0) {
            remote.learn(learning, code)
            remote.learningSlot = -1
            return true
        }
        val slot = remote.slotFor(code)
        if (slot != null) {
            horn.keyDown(slot)
            return true
        }
        // Touche Play sans bouton appris : bouton 1.
        if (code == KeyEvent.KEYCODE_MEDIA_PLAY) {
            horn.press(0)
            return true
        }
        return false
    }

    private fun keyEventFrom(intent: Intent): KeyEvent? =
        if (Build.VERSION.SDK_INT >= 33) {
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL, "Télécommande", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): android.app.Notification {
        val honk = PendingIntent.getService(
            this,
            0,
            Intent(this, HornMediaService::class.java).setAction(ACTION_HONK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val lock = PendingIntent.getService(
            this,
            1,
            Intent(this, HornMediaService::class.java).setAction(ACTION_LOCK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("GyroRider Horn")
            .setContentText(
                if (horn.locked) Lang.tr("Verrouillé") else Lang.tr("Prêt à klaxonner")
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, Lang.tr("Klaxonner"), honk)
            .addAction(
                0,
                if (horn.locked) Lang.tr("Déverrouiller") else Lang.tr("Verrouiller"),
                lock
            )
            .build()
    }

    override fun onDestroy() {
        session.isActive = false
        session.release()
        horn.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "horn_remote"
        private const val NOTIF_ID = 42
        const val ACTION_HONK = "com.unihorn.kotlin.HONK"
        const val ACTION_LOCK = "com.unihorn.kotlin.LOCK"
        private const val DOUBLE_CLICK_MS = 600L

        /** Démarre le service de télécommande (idempotent). */
        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, HornMediaService::class.java))
        }
    }
}
