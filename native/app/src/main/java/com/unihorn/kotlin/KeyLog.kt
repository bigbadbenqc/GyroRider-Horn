package com.unihorn.kotlin

import android.view.KeyEvent
import androidx.compose.runtime.mutableStateListOf
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Journal de diagnostic des touches de la télécommande (en mémoire, aucune donnée envoyée).
 * Chaque ligne montre l'heure, l'action, la touche reçue et ce que l'app en a fait.
 * Sert à comprendre un double appui qui ne marche pas comme prévu.
 */
object KeyLog {
    private const val MAX = 80
    private val fmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)

    /** Lignes, la plus récente en premier. Lu par la page Télécommande. */
    val lines = mutableStateListOf<String>()

    fun event(event: KeyEvent?, origin: String) {
        val action = when (event?.action) {
            KeyEvent.ACTION_DOWN -> "DOWN"
            KeyEvent.ACTION_UP -> "UP"
            else -> "?"
        }
        val key = event?.keyCode?.let { KeyEvent.keyCodeToString(it) } ?: "-"
        val rep = event?.repeatCount ?: 0
        add("$origin $action $key rep=$rep")
    }

    fun add(text: String) {
        val stamp = fmt.format(System.currentTimeMillis())
        lines.add(0, "$stamp $text")
        while (lines.size > MAX) lines.removeAt(lines.size - 1)
    }

    fun clear() = lines.clear()

    fun asText(): String = lines.asReversed().joinToString("\n")
}
