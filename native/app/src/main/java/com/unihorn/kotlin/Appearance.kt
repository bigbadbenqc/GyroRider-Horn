package com.unihorn.kotlin

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/** Couleurs d'un fond : même palette que la version web. */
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

object Presets {
    val names = listOf("default", "dark", "sable", "sauge", "beige", "gris", "ardoise", "rose")

    private val table: Map<String, List<String>> = mapOf(
        "default" to listOf("#F4F5F7", "#FFFFFF", "#E6E9EE", "#DDE1E7", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "dark" to listOf("#17191D", "#22252B", "#2A2E35", "#2F333A", "#E9EAEC", "#8A8F98", "#F5A524", "#F5A524"),
        "sable" to listOf("#F7F3EA", "#FFFFFF", "#EFE8D8", "#E4DDCD", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "sauge" to listOf("#E8F0EA", "#FFFFFF", "#D9E6DC", "#CFDDD2", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "beige" to listOf("#F3ECE2", "#FFFFFF", "#E8DCCB", "#E2D6C4", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "gris" to listOf("#E6E9EE", "#FFFFFF", "#D9DEE6", "#CDD3DC", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "ardoise" to listOf("#EEF2F7", "#FFFFFF", "#E0E8F2", "#D3DDEA", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
        "rose" to listOf("#F6EEF0", "#FFFFFF", "#EEDDE2", "#E7D3D9", "#1C1F24", "#6B7079", "#F5A524", "#9A5B00"),
    )

    fun palette(name: String): Palette {
        val c = (table[name] ?: table.getValue("default")).map { Color(AndroidColor.parseColor(it)) }
        return Palette(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7])
    }
}

/** Réglages d'apparence mémorisés : fond, transparence des panneaux, assombrissement, image. */
class AppearanceStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("horn_appearance", Context.MODE_PRIVATE)

    var preset: String
        get() = prefs.getString("preset", "default") ?: "default"
        set(value) = prefs.edit().putString("preset", value).apply()

    /** Transparence des panneaux, de 35 % à 100 %. */
    var opacity: Int
        get() = prefs.getInt("opacity", 92).coerceIn(35, 100)
        set(value) = prefs.edit().putInt("opacity", value.coerceIn(35, 100)).apply()

    /** Assombrissement de la photo de fond, de 0 % à 80 %. */
    var dim: Int
        get() = prefs.getInt("dim", 0).coerceIn(0, 80)
        set(value) = prefs.edit().putInt("dim", value.coerceIn(0, 80)).apply()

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

/** Thème Material 3 construit à partir de la palette choisie. */
fun schemeFor(p: Palette): ColorScheme = lightColorScheme(
    primary = p.primary,
    onPrimary = p.primaryInk,
    background = p.bg,
    onBackground = p.fg,
    surface = p.surface,
    onSurface = p.fg,
    surfaceVariant = p.surface2,
    onSurfaceVariant = p.muted,
    outline = p.line,
)
