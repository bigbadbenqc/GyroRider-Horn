package com.unihorn.kotlin

import androidx.compose.runtime.mutableStateListOf

/** TEMPORAIRE : dernières touches reçues par le service d'accessibilité, pour le test du remote. */
object AccessKeyLog {
    val lines = mutableStateListOf<String>()

    fun add(line: String) {
        lines.add(0, line)
        while (lines.size > 15) lines.removeAt(lines.lastIndex)
    }
}
