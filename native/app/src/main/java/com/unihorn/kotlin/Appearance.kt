package com.unihorn.kotlin

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.time.LocalDate

/** Couleurs d'un fond : même palette que la version web et la maquette. */
data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val fg: Color,
    val muted: Color,
    val primary: Color,
    val primaryInk: Color,
)

/**
 * Thème saisonnier du jour, utilisé tant que l'utilisateur n'a rien choisi :
 * hiver de décembre à février, Québec le 24 juin (Fête nationale), sinon le fond par défaut.
 */
fun seasonalPreset(today: LocalDate = LocalDate.now()): String = when {
    today.monthValue == 6 && today.dayOfMonth == 24 -> "quebec"
    today.monthValue == 12 || today.monthValue <= 2 -> "hiver"
    else -> "default"
}

object Presets {
    /** Fonds proposés en thème clair, dans l'ordre de la maquette. */
    val names = listOf("default", "blanc", "sable", "sauge", "beige", "gris", "ardoise", "rose", "hiver", "quebec")

    private val table: Map<String, List<String>> = mapOf(
        "default" to listOf("#FFFFFF", "#FFFFFF", "#E6E9EE", "#DDE1E7", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "blanc" to listOf("#F4F5F7", "#FFFFFF", "#F4F5F7", "#E6E9EE", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "sable" to listOf("#F7F3EA", "#FFFFFF", "#EFE8D8", "#E4DDCD", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "sauge" to listOf("#E8F0EA", "#FFFFFF", "#D9E6DC", "#CFDDD2", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "beige" to listOf("#F3ECE2", "#FFFFFF", "#E8DCCB", "#E2D6C4", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "gris" to listOf("#E6E9EE", "#FFFFFF", "#D9DEE6", "#CDD3DC", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "ardoise" to listOf("#EEF2F7", "#FFFFFF", "#E0E8F2", "#D3DDEA", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "rose" to listOf("#F6EEF0", "#FFFFFF", "#EEDDE2", "#E7D3D9", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        // Thèmes saisonniers : hiver (bleu glacé) et Québec (bleu fleurdelisé).
        "hiver" to listOf("#E4F0F8", "#FFFFFF", "#D2E6F3", "#BCD6E8", "#1B2A38", "#5C7185", "#3FA9D8", "#0B2B3D"),
        "quebec" to listOf("#E9EEF8", "#FFFFFF", "#DCE4F4", "#C5D1EA", "#1C1F24", "#5A6478", "#1F4FA3", "#FFFFFF"),
    )

    /** Thème sombre (indépendant des fonds clairs). */
    val dark = Palette(
        bg = Color(0xFF17191D),
        surface = Color(0xFF22252B),
        surface2 = Color(0xFF2A2E35),
        line = Color(0xFF2F333A),
        fg = Color(0xFFE9EAEC),
        muted = Color(0xFF8A8F98),
        primary = Color(0xFFF5A524),
        primaryInk = Color(0xFF1C1F24),
    )

    fun palette(name: String): Palette {
        val c = (table[name] ?: table.getValue("default")).map { Color(AndroidColor.parseColor(it)) }
        return Palette(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
    }
}

/** Réglages d'apparence mémorisés : thème, fond, transparence des bulles, assombrissement, photo. */
class AppearanceStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("horn_appearance", Context.MODE_PRIVATE)

    /** Fond choisi ; sans choix, le thème saisonnier du jour. */
    var preset: String
        get() = prefs.getString("preset", null) ?: seasonalPreset()
        set(value) = prefs.edit().putString("preset", value).apply()

    var dark: Boolean
        get() = prefs.getBoolean("dark", false)
        set(value) = prefs.edit().putBoolean("dark", value).apply()

    /** Opacité des bulles, de 60 % à 100 % (défaut 85 % comme la maquette). */
    var opacity: Int
        get() = prefs.getInt("opacity", 85).coerceIn(60, 100)
        set(value) = prefs.edit().putInt("opacity", value.coerceIn(60, 100)).apply()

    /** Assombrissement de la photo de fond, de 0 % à 80 %. */
    var dim: Int
        get() = prefs.getInt("dim", 0).coerceIn(0, 80)
        set(value) = prefs.edit().putInt("dim", value.coerceIn(0, 80)).apply()

    /** Palette réellement affichée : thème sombre, sinon fond choisi. */
    fun current(): Palette {
        if (dark) return Presets.dark
        // Clair : le fond est neutre, la couleur choisie colore les bulles.
        return Presets.palette(preset).copy(bg = Color(0xFFF4F5F7), surface = Presets.palette(preset).bg)
    }

    private fun imageFile(): File = File(appContext.filesDir, "bg_image")

    fun hasImage(): Boolean = imageFile().exists()

    /** Copie la photo choisie dans le stockage de l'appli. */
    fun importImage(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            imageFile().outputStream().use { out -> input.copyTo(out) }
        }
        imageFile().exists()
    } catch (e: Exception) {
        false
    }

    fun removeImage() {
        imageFile().delete()
    }

    fun bitmap(): ImageBitmap? =
        if (!hasImage()) null
        else BitmapFactory.decodeFile(imageFile().absolutePath)?.asImageBitmap()
}

/** Thème Material 3 construit à partir de la palette affichée. */
fun schemeFor(p: Palette, dark: Boolean): ColorScheme =
    if (dark) darkColorScheme(
        primary = p.primary, onPrimary = p.primaryInk, background = p.bg, onBackground = p.fg,
        surface = p.surface, onSurface = p.fg, surfaceVariant = p.surface2,
        onSurfaceVariant = p.muted, outline = p.line,
    ) else lightColorScheme(
        primary = p.primary, onPrimary = p.primaryInk, background = p.bg, onBackground = p.fg,
        surface = p.surface, onSurface = p.fg, surfaceVariant = p.surface2,
        onSurfaceVariant = p.muted, outline = p.line,
    )
