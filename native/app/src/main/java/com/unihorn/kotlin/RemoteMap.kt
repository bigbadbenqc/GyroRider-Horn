package com.unihorn.kotlin

import android.content.Context
import android.view.KeyEvent

/**
 * Correspondance entre les touches de la télécommande Bluetooth et les boutons du klaxon.
 * 3 boutons affichés par défaut ; l'utilisateur en ajoute jusqu'à 16 pour une mini-télécommande.
 */
class RemoteMap(context: Context) {

    private val prefs = context.getSharedPreferences("horn_remote", Context.MODE_PRIVATE)

    /** Nombre de boutons affichés, de 3 à 16. */
    var visibleCount: Int
        get() = prefs.getInt("count", 3).coerceIn(MIN, MAX)
        set(value) = prefs.edit().putInt("count", value.coerceIn(MIN, MAX)).apply()

    /** Bouton en attente d'apprentissage (partagé avec le service d'accessibilité), ou -1. */
    var learningSlot: Int
        get() = prefs.getInt("learning", -1)
        set(value) = prefs.edit().putInt("learning", value).apply()

    /** Code de touche appris pour ce bouton, ou -1 s'il n'y en a pas. */
    fun keyFor(slot: Int): Int = prefs.getInt("key$slot", -1)

    fun learn(slot: Int, keyCode: Int) {
        if (keyCode in RESERVED) return
        // Un même code ne peut être appris que sur un seul bouton : on retire l'ancien.
        for (s in 0 until MAX) if (keyFor(s) == keyCode) prefs.edit().putInt("key$s", -1).apply()
        prefs.edit().putInt("key$slot", keyCode).apply()
    }

    fun clear(slot: Int) = prefs.edit().putInt("key$slot", -1).apply()

    /** Bouton associé à ce code de touche, ou null. */
    fun slotFor(keyCode: Int): Int? =
        if (keyCode in RESERVED) null else (0 until MAX).firstOrNull { keyFor(it) == keyCode }

    companion object {
        const val MIN = 3
        const val MAX = 16

        /** Touches du système (Retour, Accueil, volume…) : jamais apprises ni utilisées pour klaxonner. */
        val RESERVED = setOf(
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_HOME,
            KeyEvent.KEYCODE_APP_SWITCH,
            KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_POWER,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE,
        )
    }
}
