package com.unihorn.kotlin

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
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

    override fun onServiceConnected() {
        super.onServiceConnected()
        remote = RemoteMap(this)
        horn = HornSound(this)
        // Le filtre des touches doit être actif, sinon onKeyEvent n'est jamais appelé.
        serviceInfo?.let { info ->
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = info
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        KeyLog.event(event, "accès")
        if (event.action != KeyEvent.ACTION_DOWN || event.repeatCount > 0) return false
        if (code in VOLUME_KEYS) return false

        val learning = remote.learningSlot
        if (learning >= 0) {
            // La touche est apprise et ne va pas aussi à l'appli ou à la musique.
            remote.learn(learning, code)
            remote.learningSlot = -1
            KeyLog.add("  → touche apprise pour bouton ${learning + 1}")
            return true
        }
        val slot = remote.slotFor(code)
        if (slot == null) {
            KeyLog.add("  → non associée (ignorée)")
            return false
        }
        KeyLog.add("  → bouton ${slot + 1} (klaxon)")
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
        private val VOLUME_KEYS = setOf(
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE
        )
    }
}
