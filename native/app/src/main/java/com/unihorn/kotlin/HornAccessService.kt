package com.unihorn.kotlin

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.view.InputDevice
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Service d'accessibilité : reçoit les touches de la télécommande même quand une autre appli
 * est au premier plan ou que l'écran est éteint. L'utilisateur l'active une fois dans les
 * réglages d'accessibilité d'Android. Les touches de volume restent réservées à Android.
 */
class HornAccessService : AccessibilityService() {

    private lateinit var remote: RemoteMap
    private lateinit var horn: HornSound
    private val lastPressAt = HashMap<Int, Long>()

    // Remote « D02 » : double clic = touche HOME, clic long = touches VOLUME répétées.
    private val remoteHandler = Handler(Looper.getMainLooper())
    private var remoteHeld = false
    private var lastRemoteVolumeAt = 0L
    // Remote D02 : double clic = deux appuis MEDIA_NEXT rapprochés (mesuré : ~400 ms entre eux).
    private var lastRemoteNextDownAt = 0L
    private val releaseCheck = object : Runnable {
        override fun run() {
            if (remoteHeld && System.currentTimeMillis() - lastRemoteVolumeAt > RELEASE_MS) {
                remoteHeld = false
                horn.keyUp()
            }
            if (remoteHeld) remoteHandler.postDelayed(this, 100L)
        }
    }

    private fun onRemoteVolume() {
        lastRemoteVolumeAt = System.currentTimeMillis()
        if (!remoteHeld) {
            remoteHeld = true
            horn.keyDown(0) // Bouton 1 : boucle tant que le bouton est tenu
            remoteHandler.postDelayed(releaseCheck, 100L)
        }
    }
    private val main = Handler(Looper.getMainLooper())

    /** Vibration très courte des manettes connectées, pour qu'elles restent éveillées. */
    private val keepPadsAwake = object : Runnable {
        override fun run() {
            if (horn.keepPadAwake && !horn.batterySaver) pulsePads()
            main.postDelayed(this, PAD_KEEP_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        remote = RemoteMap(this)
        horn = HornSound(this)
        // Le filtre des touches doit être actif, sinon onKeyEvent n'est jamais appelé.
        serviceInfo?.let { info ->
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = info
        }
        main.removeCallbacks(keepPadsAwake)
        main.postDelayed(keepPadsAwake, PAD_KEEP_MS)
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        main.removeCallbacks(keepPadsAwake)
        return super.onUnbind(intent)
    }

    private fun pulsePads() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        for (id in InputDevice.getDeviceIds()) {
            val device = InputDevice.getDevice(id) ?: continue
            if (device.sources and InputDevice.SOURCE_GAMEPAD != InputDevice.SOURCE_GAMEPAD) continue
            val vibrator = device.vibrator
            if (vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(PAD_PULSE_MS, 1))
            }
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        // TEMPORAIRE : journal de test
        val now = System.currentTimeMillis()
        AccessKeyLog.add(
            "%02d.%03d ".format((now / 1000) % 60, now % 1000) +
                "${KeyEvent.keyCodeToString(code)} " +
                (if (event.action == KeyEvent.ACTION_DOWN) "DOWN" else "UP") +
                " rep=${event.repeatCount} dev=${event.device?.name ?: "?"}"
        )
        if (event.device?.name == REMOTE_NAME) {
            when (code) {
                KeyEvent.KEYCODE_HOME -> {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) horn.press(1) // Bouton 2
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    onRemoteVolume()
                    return true
                }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    // Consommée : le simple clic ne saute pas de piste. Seul le double clic joue.
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        val at = System.currentTimeMillis()
                        if (at - lastRemoteNextDownAt <= DOUBLE_CLICK_MS) {
                            lastRemoteNextDownAt = 0L
                            horn.press(1) // Bouton 2
                        } else {
                            lastRemoteNextDownAt = at
                        }
                    }
                    return true
                }
            }
        }
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return false
        if (code in VOLUME_KEYS) return false

        val learning = remote.learningSlot
        if (learning >= 0) {
            // La touche est apprise et ne va pas aussi à l'appli ou à la musique.
            remote.learn(learning, code)
            remote.learningSlot = -1
            return true
        }
        val slot = remote.slotFor(code) ?: return false
        // Une manette envoie parfois deux DOWN très rapprochés : on n'en garde qu'un.
        if (now - (lastPressAt[slot] ?: 0L) < REPEAT_MS) return true
        lastPressAt[slot] = now
        horn.press(slot)
        return true // consommée : pas de double klaxon avec l'appli au premier plan
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Non utilisé : seules les touches sont demandées.
    }

    override fun onInterrupt() {
        // Non utilisé.
    }

    companion object {
        /** Deux DOWN du même bouton plus rapprochés que ça sont une répétition de la manette. */
        private const val REPEAT_MS = 50L
        private const val RELEASE_MS = 200L
        private const val REMOTE_NAME = "D02"
        private const val DOUBLE_CLICK_MS = 450L

        /** Intervalle entre deux petites vibrations de la manette (les manettes s'endorment après 10 à 15 min). */
        private const val PAD_KEEP_MS = 4 * 60 * 1000L

        /** Durée de la vibration, en millisecondes : assez courte pour être imperceptible. */
        private const val PAD_PULSE_MS = 20L

        private val VOLUME_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE
        )
    }
}
