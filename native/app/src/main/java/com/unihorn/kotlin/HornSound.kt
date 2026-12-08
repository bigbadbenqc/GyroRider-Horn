package com.unihorn.kotlin

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/**
 * Klaxon natif : joue le son du bouton (importé ou par défaut) et demande le focus audio
 * avec « duck » : la musique (Spotify…) baisse pendant le klaxon, puis remonte.
 */
class HornSound(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null

    private val prefs = context.getSharedPreferences("horn", Context.MODE_PRIVATE)

    /** Volume du klaxon, de 0.0 à 1.0 ; mémorisé entre les lancements. */
    var volume: Float = prefs.getFloat("volume", 0.8f)
        set(value) {
            field = value.coerceIn(0f, 1f)
            prefs.edit().putFloat("volume", field).apply()
        }

    /** Bouton utilisé par le gros bouton de l'écran principal (0 à 15), mémorisé. */
    var bigSlot: Int
        get() = prefs.getInt("big", 0).coerceIn(0, 15)
        set(value) = prefs.edit().putInt("big", value.coerceIn(0, 15)).apply()

    /** Mode boucle : un appui lance le klaxon en boucle, un autre appui l'arrête. */
    var loop: Boolean
        get() = prefs.getBoolean("loop", false)
        set(value) = prefs.edit().putBoolean("loop", value).apply()

    /** Bouton verrouillé : le gros bouton de l'écran ne klaxonne plus (évite les appuis accidentels). */
    var locked: Boolean
        get() = prefs.getBoolean("locked", false)
        set(value) = prefs.edit().putBoolean("locked", value).apply()

    val isPlaying: Boolean get() = player != null

    /** Prévient l'écran quand le klaxon démarre ou s'arrête (pour le flash). */
    var onPlayingChanged: ((Boolean) -> Unit)? = null

    /** Vibration courte à chaque klaxon. */
    var vibration: Boolean
        get() = prefs.getBoolean("vib", true)
        set(value) = prefs.edit().putBoolean("vib", value).apply()

    /** Flash de l'écran pendant le klaxon. */
    var flash: Boolean
        get() = prefs.getBoolean("flash", false)
        set(value) = prefs.edit().putBoolean("flash", value).apply()

    /** Garde l'écran allumé pendant l'utilisation. */
    var keepAwake: Boolean
        get() = prefs.getBoolean("keep", false)
        set(value) = prefs.edit().putBoolean("keep", value).apply()

    /** Premier démarrage terminé : l'assistant n'est plus affiché. */
    var onboarded: Boolean
        get() = prefs.getBoolean("onboarded", false)
        set(value) = prefs.edit().putBoolean("onboarded", value).apply()

    /** Affiche l'introduction au démarrage ; désactivée une fois terminée, réactivable dans les réglages. */
    var showIntro: Boolean
        get() = prefs.getBoolean("intro", true)
        set(value) = prefs.edit().putBoolean("intro", value).apply()

    /** Déclenchement par secousse (le capteur est géré par l'activité). */
    var shake: Boolean
        get() = prefs.getBoolean("shake", false)
        set(value) = prefs.edit().putBoolean("shake", value).apply()

    /** Appui sur un bouton : klaxon simple, ou bascule en boucle si le mode boucle est actif. */
    fun press(slot: Int) {
        if (loop) {
            if (isPlaying) stop() else honk(slot, loop = true)
        } else {
            honk(slot)
        }
    }

    fun hasCustom(slot: Int): Boolean = customFile(slot).exists()

    /** Copie le son choisi (fichier audio) pour ce bouton. Retourne false si la copie échoue. */
    fun importSound(slot: Int, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                customFile(slot).outputStream().use { out -> input.copyTo(out) }
            }
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            prefs.edit().putString("name$slot", name ?: "").apply()
            customFile(slot).exists()
        } catch (e: Exception) {
            false
        }
    }

    /** Supprime le son importé : le bouton revient au son par défaut. */
    fun resetSound(slot: Int) {
        customFile(slot).delete()
        prefs.edit().remove("name$slot").apply()
    }

    /** Nom affiché du son importé (nom du fichier), ou vide. */
    fun soundName(slot: Int): String = prefs.getString("name$slot", "") ?: ""

    fun customFile(slot: Int): File =
        File(context.filesDir, if (slot == 0) "horn_custom" else "horn_custom$slot")

    private fun defaultRes(slot: Int): Int = when (slot) {
        1 -> R.raw.horn_grave
        2 -> R.raw.horn_aigu
        else -> R.raw.horn_default
    }

    private fun createPlayer(slot: Int): MediaPlayer? {
        val file = customFile(slot)
        val player = try {
            if (file.exists()) {
                MediaPlayer().apply {
                    setDataSource(context, Uri.fromFile(file))
                    prepare()
                }
            } else {
                MediaPlayer.create(context, defaultRes(slot))
            }
        } catch (e: Exception) {
            // Son importé illisible : on retombe sur le son par défaut du bouton.
            MediaPlayer.create(context, defaultRes(slot))
        } ?: return null
        player.setAudioAttributes(ATTRIBUTES)
        return player
    }

    private fun requestFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ATTRIBUTES)
            .build()
        focusRequest = request
        audioManager.requestAudioFocus(request)
    }

    private fun releaseFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }

    /** Joue le klaxon du bouton [slot] (0 à 15). Un appel arrête le son précédent. */
    fun honk(slot: Int, loop: Boolean = false) {
        stop()
        requestFocus()
        val p = createPlayer(slot)
        if (p == null) {
            releaseFocus()
            return
        }
        p.isLooping = loop
        p.setVolume(volume, volume)
        p.setOnCompletionListener {
            if (!loop) {
                it.release()
                if (player === it) {
                    player = null
                    onPlayingChanged?.invoke(false)
                }
                releaseFocus()
            }
        }
        player = p
        p.start()
        if (vibration) vibrateOnce()
        onPlayingChanged?.invoke(true)
    }

    /** Arrête le klaxon et rend le focus audio à la musique. */
    fun stop() {
        val wasPlaying = player != null
        player?.let {
            try { it.stop() } catch (_: Exception) {}
            it.release()
        }
        player = null
        releaseFocus()
        if (wasPlaying) onPlayingChanged?.invoke(false)
    }

    private fun vibrateOnce() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    companion object {
        private val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
