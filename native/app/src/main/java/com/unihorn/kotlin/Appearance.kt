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
 * Thème saisonnier du jour (mode « Automatique ») :
 * Saint-Valentin (1 au 14 février), hiver (décembre à février), Noël (15 au 26 décembre),
 * Québec (24 juin), Canada (1er juillet), Halloween (15 au 31 octobre), sinon le fond par défaut.
 */
fun seasonalPreset(today: LocalDate = LocalDate.now()): String {
    val m = today.monthValue
    val d = today.dayOfMonth
    return when {
        m == 6 && d == 24 -> "quebec"
        m == 7 && d == 1 -> "canada"
        m == 2 && d <= 14 -> "valentin"
        m == 10 && d >= 15 -> "halloween"
        m == 12 && d in 15..26 -> "noel"
        m == 12 || m <= 2 -> "hiver"
        else -> "default"
    }
}

object Presets {
    /** Fonds proposés en thème clair, dans l'ordre de la maquette. */
    val names = listOf(
        "auto", "default", "blanc", "sable", "sauge", "beige", "gris", "ardoise", "rose",
        "valentin", "halloween", "hiver", "noel", "quebec", "canada",
    )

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
        "valentin" to listOf("#FDF0F3", "#FFFFFF", "#F9DDE5", "#F0C4D0", "#3A1A24", "#8A5A69", "#E0457B", "#FFFFFF"),
        "halloween" to listOf("#FFF3E6", "#FFFFFF", "#FBE0C4", "#F0C49A", "#2B1A0E", "#7A5A3E", "#E8731A", "#1C1F24"),
        "noel" to listOf("#EEF6EE", "#FFFFFF", "#DCEDDC", "#BBD9BB", "#173A1E", "#557A5A", "#C8102E", "#FFFFFF"),
        "canada" to listOf("#FFF5F5", "#FFFFFF", "#FBE3E3", "#F2C4C4", "#3A1212", "#7A4A4A", "#D52B1E", "#FFFFFF"),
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

    /** Choix brut : "auto" (thème saisonnier) ou le nom d'un fond. Sans choix, "auto". */
    var presetChoice: String
        get() = prefs.getString("preset", null) ?: "auto"
        set(value) = prefs.edit().putString("preset", value).apply()

    /** Fond réellement affiché : le thème saisonnier en mode automatique. */
    var preset: String
        get() = presetChoice.let { if (it == "auto") seasonalPreset() else it }
        set(value) {
            presetChoice = value
        }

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
