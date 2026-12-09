package com.unihorn.kotlin

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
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

    /** Lecteurs déjà préparés par bouton : l'appui joue sans recharger le fichier. */
    private val cache = HashMap<Int, MediaPlayer>()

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
    /** Figer l'écran en mode portrait. */
    var portraitLock: Boolean
        get() = prefs.getBoolean("portrait", false)
        set(value) = prefs.edit().putBoolean("portrait", value).apply()

    /** Garder le lien audio Bluetooth éveillé en jouant du silence en continu. */
    /** Économie de batterie : coupe le maintien du lien audio éveillé. */
    var batterySaver: Boolean
        get() = prefs.getBoolean("battery", false)
        set(value) = prefs.edit().putBoolean("battery", value).apply()

    var keepLinkAwake: Boolean
        get() = prefs.getBoolean("keeplink", false)
        set(value) = prefs.edit().putBoolean("keeplink", value).apply()

    private var silentTrack: AudioTrack? = null

    /** Démarre la piste silencieuse (ne demande pas le focus audio, donc ne coupe rien). */
    fun startKeepLink() {
        if (silentTrack != null) return
        val rate = 44100
        val minBuf = AudioTrack.getMinBufferSize(
            rate, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        val silence = ByteArray(minBuf)
        track.play()
        silentTrack = track
        Thread {
            while (silentTrack === track) {
                if (track.write(silence, 0, silence.size) < 0) break
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stopKeepLink() {
        val track = silentTrack ?: return
        silentTrack = null
        try {
            track.pause()
            track.flush()
            track.stop()
            track.release()
        } catch (_: Exception) {
        }
    }

    var shake: Boolean
        get() = prefs.getBoolean("shake", false)
        set(value) = prefs.edit().putBoolean("shake", value).apply()

    /** Appui sur un bouton : klaxon simple, ou bascule en boucle si le mode boucle est actif. */
    /** Compteur de klaxons (appuis sur les boutons, pas les écoutes). */
    private fun recordHonk() {
        val today = java.time.LocalDate.now().toString()
        val sameDay = prefs.getString("count_day", "") == today
        prefs.edit()
            .putString("count_day", today)
            .putInt("count_today", (if (sameDay) prefs.getInt("count_today", 0) else 0) + 1)
            .putInt("count_total", prefs.getInt("count_total", 0) + 1)
            .apply()
    }

    val honksToday: Int
        get() = if (prefs.getString("count_day", "") == java.time.LocalDate.now().toString())
            prefs.getInt("count_today", 0) else 0

    val honksTotal: Int
        get() = prefs.getInt("count_total", 0)

    private val main = Handler(Looper.getMainLooper())
    private var lastDownAt = 0L
    private var lastDownSlot = -1
    private var holdRunnable: Runnable? = null
    private var holding = false

    /**
     * Appui sur une touche de télécommande. Le son part tout de suite ; si le bouton reste
     * enfoncé plus de HOLD_MS, le son boucle jusqu'au relâchement (appui long).
     * En mode « Boucle » (bascule), on garde le comportement d'origine.
     */
    fun keyDown(slot: Int) {
        recordHonk()
        val now = System.currentTimeMillis()
        val isDouble = slot == lastDownSlot && now - lastDownAt < DOUBLE_MS
        lastDownAt = now
        lastDownSlot = if (isDouble) -1 else slot
        if (isDouble) {
            KeyLog.add("  → double appui (son alternatif)")
            holdRunnable?.let { main.removeCallbacks(it) }
            holdRunnable = null
            holding = false
            honkAlt(slot)
            return
        }
        if (loop) {
            press(slot)
            return
        }
        holdRunnable?.let { main.removeCallbacks(it) }
        holding = false
        KeyLog.add("  → son simple")
        honk(slot)
        val r = Runnable {
            KeyLog.add("  → appui long : boucle")
            holding = true
            player?.isLooping = true
        }
        holdRunnable = r
        main.postDelayed(r, HOLD_MS)
    }

    /** Relâchement : si le son bouclait (appui long), on l'arrête. Un appui court joue en entier. */
    fun keyUp() {
        holdRunnable?.let { main.removeCallbacks(it) }
        holdRunnable = null
        if (holding) {
            holding = false
            stop()
        }
    }

    fun press(slot: Int) {
        recordHonk()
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
            invalidate(slot)
            customFile(slot).exists()
        } catch (e: Exception) {
            false
        }
    }

    /** Supprime le son importé : le bouton revient au son par défaut. */
    fun resetSound(slot: Int) {
        invalidate(slot)
        customFile(slot).delete()
        prefs.edit().remove("name$slot").apply()
    }

    /** Nom affiché du son importé (nom du fichier), ou vide. */
    fun soundName(slot: Int): String = prefs.getString("name$slot", "") ?: ""

    fun customFile(slot: Int): File =
        File(context.filesDir, if (slot == 0) "horn_custom" else "horn_custom$slot")

    /** Sons intégrés proposés pour chaque bouton (bibliothèque). Index : 0 standard, 1 grave, 2 aigu. */
    fun builtin(slot: Int): Int =
        prefs.getInt("builtin$slot", when (slot) { 1 -> 1; 2 -> 2; else -> 0 })

    fun setBuiltin(slot: Int, index: Int) {
        prefs.edit().putInt("builtin$slot", index.coerceIn(0, BUILTIN_COUNT - 1)).apply()
        invalidate(slot)
    }

    private fun builtinRes(index: Int): Int = when (index) {
        1 -> R.raw.horn_grave
        2 -> R.raw.horn_aigu
        3 -> R.raw.horn_air
        4 -> R.raw.horn_bell
        5 -> R.raw.horn_whistle
        else -> R.raw.horn_default
    }

    private fun defaultRes(slot: Int): Int = builtinRes(builtin(slot))

    /** Son du double appui : un second son intégré par bouton. */
    fun altBuiltin(slot: Int): Int = prefs.getInt("alt$slot", 3)

    fun cycleAltBuiltin(slot: Int) {
        prefs.edit().putInt("alt$slot", (altBuiltin(slot) + 1) % BUILTIN_COUNT).apply()
        altCache.remove(slot)?.release()
    }

    private val altCache = HashMap<Int, MediaPlayer>()

    private val altKey = HashMap<Int, Int>()

    /** Choisit le son du double appui pour ce bouton. */
    fun setAltBuiltin(slot: Int, index: Int) {
        prefs.edit().putInt("alt$slot", index.coerceIn(0, BUILTIN_COUNT - 1)).apply()
        if (player != null && player === altCache[slot]) stop()
        altCache.remove(slot)?.release()
    }

    private fun altPlayer(slot: Int): MediaPlayer? {
        val index = altBuiltin(slot)
        if (altKey[slot] != index) {
            if (player != null && player === altCache[slot]) stop()
            altCache.remove(slot)?.release()
            altKey[slot] = index
        }
        return altCache[slot] ?: try {
            MediaPlayer.create(context, builtinRes(altBuiltin(slot)))?.also {
                it.setAudioAttributes(ATTRIBUTES)
                altCache[slot] = it
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Joue le son du double appui (remplace le son en cours). */
    fun honkAlt(slot: Int) {
        stop()
        requestFocus()
        val p = altPlayer(slot)
        if (p == null) {
            releaseFocus()
            return
        }
        p.isLooping = false
        p.setVolume(volume, volume)
        p.setOnCompletionListener {
            if (player === it) {
                player = null
                onPlayingChanged?.invoke(false)
            }
            releaseFocus()
        }
        player = p
        p.seekTo(0)
        p.start()
        onPlayingChanged?.invoke(true)
        if (vibration) vibrateOnce()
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
        val p = cachedPlayer(slot)
        if (p == null) {
            releaseFocus()
            return
        }
        p.isLooping = loop
        p.setVolume(volume, volume)
        p.setOnCompletionListener {
            if (!loop) {
                if (player === it) {
                    player = null
                    onPlayingChanged?.invoke(false)
                }
                releaseFocus()
            }
        }
        player = p
        p.seekTo(0)
        p.start()
        if (vibration) vibrateOnce()
        onPlayingChanged?.invoke(true)
    }

    /** Arrête le klaxon et rend le focus audio à la musique. */
    fun stop() {
        val wasPlaying = player != null
        player?.let {
            try {
                it.pause()
                it.seekTo(0)
            } catch (_: Exception) {
            }
        }
        player = null
        releaseFocus()
        if (wasPlaying) onPlayingChanged?.invoke(false)
    }

    /** Lecteur préparé du bouton, créé une seule fois puis gardé en mémoire. */
    private val cacheKey = HashMap<Int, String>()

    /** Empreinte du son : si le choix ou le fichier change (même depuis une autre instance), on recharge. */
    private fun soundKey(slot: Int): String {
        val file = customFile(slot)
        return "${builtin(slot)}|${if (file.exists()) file.lastModified() else 0L}"
    }

    private fun cachedPlayer(slot: Int): MediaPlayer? {
        val key = soundKey(slot)
        if (cacheKey[slot] != key) {
            if (player != null && player === cache[slot]) stop()
            cache.remove(slot)?.release()
            cacheKey[slot] = key
        }
        return cache[slot] ?: createPlayer(slot)?.also { cache[slot] = it }
    }

    /** Prépare à l'avance le son d'un bouton pour que le premier appui joue tout de suite. */
    fun warm(slot: Int) {
        cachedPlayer(slot)
    }

    /** Libère un lecteur après import ou retour au son par défaut. */
    /** Range l'enregistrement du micro comme son du bouton (même logique qu'un import). */
    fun saveRecording(slot: Int, file: File) {
        file.copyTo(customFile(slot), overwrite = true)
        prefs.edit().putString("name$slot", "Mon klaxon").apply()
        invalidate(slot)
    }

    private fun invalidate(slot: Int) {
        if (player != null && player === cache[slot]) stop()
        cache.remove(slot)?.let {
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
    }

    /** Libère tous les lecteurs (à la fermeture de l'appli). */
    fun releaseAll() {
        stop()
        stopKeepLink()
        cache.values.forEach {
            try {
                it.release()
            } catch (_: Exception) {
            }
        }
        cache.clear()
    }

    private fun vibrateOnce() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            vibrator.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    companion object {
        /** Délai avant qu'un appui devienne un appui long (boucle). */
        const val HOLD_MS = 450L

        /** Nombre de sons intégrés disponibles dans la bibliothèque. */
        const val BUILTIN_COUNT = 6

        /** Deux appuis plus rapprochés que ce délai forment un double appui. */
        const val DOUBLE_MS = 350L

        private val ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
