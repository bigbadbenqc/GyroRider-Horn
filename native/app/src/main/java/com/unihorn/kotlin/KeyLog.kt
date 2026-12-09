package com.unihorn.kotlin

import android.view.KeyEvent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Journal de diagnostic des touches de la télécommande (en mémoire, aucune donnée envoyée).
 * Chaque ligne montre l'heure, l'écart avec la touche précédente, l'appareil source,
 * l'action, la touche reçue et ce que l'app en a fait.
 */
object KeyLog {
    private const val MAX = 120
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    /** Lignes, la plus récente en premier. Lu par la page Télécommande. */
    val lines = mutableStateListOf<String>()

    /** Nombre de touches reçues par l'app depuis le dernier effacement. */
    val received = mutableIntStateOf(0)

    private var lastAt = 0L

    fun event(event: KeyEvent?, origin: String) {
        val now = System.currentTimeMillis()
        val gap = if (lastAt == 0L) "-" else "${now - lastAt} ms"
        lastAt = now
        val action = when (event?.action) {
            KeyEvent.ACTION_DOWN -> "DOWN"
            KeyEvent.ACTION_UP -> "UP"
            else -> "?"
        }
        val key = event?.keyCode?.let { KeyEvent.keyCodeToString(it) } ?: "-"
        val rep = event?.repeatCount ?: 0
        val device = event?.device?.name ?: "inconnu"
        if (event?.action == KeyEvent.ACTION_DOWN && rep == 0) received.intValue++
        add("$origin $action $key rep=$rep écart=$gap appareil=\"$device\"", now)
    }

    fun add(text: String, at: Long = System.currentTimeMillis()) {
        lines.add(0, "${fmt.format(at)} $text")
        while (lines.size > MAX) lines.removeAt(lines.size - 1)
    }

    fun clear() {
        lines.clear()
        received.intValue = 0
        lastAt = 0L
    }

    fun asText(): String = lines.asReversed().joinToString("\n")
}
