package com.unihorn.kotlin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.unihorn.shared.ui.Palette

/**
 * Dessins de la page « Activer l'écran éteint », repris de la maquette du guide.
 * Repère 300 x 150, mis à l'échelle. Numéros : 1 recherche, 2 refus, 3 menu trois points,
 * 4 interrupteur, 5 confirmation, 6 test avec la télécommande.
 */
@Composable
fun ActivationFigure(figure: Int, palette: Palette, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.aspectRatio(2f)) {
        drawActivationFigure(figure, palette, size.width / 300f)
    }
}

private fun DrawScope.drawActivationFigure(figure: Int, palette: Palette, s: Float) {
    val fg = palette.fg
    val accent = palette.primary
    val soft = palette.surface2
    val surface = palette.surface
    val muted = palette.muted.copy(alpha = 0.55f)
    val line = Stroke(width = 2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val accentLine = Stroke(width = 2.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val dash = Stroke(
        width = 2.2f * s,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f * s, 6f * s))
    )

    fun p(x: Float, y: Float) = Offset(x * s, y * s)

    fun rr(x: Float, y: Float, w: Float, h: Float, rx: Float, color: Color, style: DrawStyle) {
        drawRoundRect(
            color = color,
            topLeft = p(x, y),
            size = Size(w * s, h * s),
            cornerRadius = CornerRadius(rx * s),
            style = style
        )
    }

    fun circle(cx: Float, cy: Float, r: Float, color: Color, style: DrawStyle) {
        drawCircle(color = color, radius = r * s, center = p(cx, cy), style = style)
    }

    // Téléphone : contour et écran.
    fun phone() {
        rr(100f, 8f, 100f, 134f, 14f, surface, Fill)
        rr(100f, 8f, 100f, 134f, 14f, fg, line)
        rr(108f, 20f, 84f, 110f, 6f, soft, Fill)
    }
    fun lBox(x: Float, y: Float, w: Float, h: Float, rx: Float) = rr(x, y, w, h, rx, fg, line)
    fun aBox(x: Float, y: Float, w: Float, h: Float, rx: Float) = rr(x, y, w, h, rx, accent, accentLine)
    fun afBox(x: Float, y: Float, w: Float, h: Float, rx: Float) = rr(x, y, w, h, rx, accent, Fill)
    fun slBox(x: Float, y: Float, w: Float, h: Float, rx: Float) = rr(x, y, w, h, rx, muted, Fill)
    fun panel(x: Float, y: Float, w: Float, h: Float, rx: Float) {
        rr(x, y, w, h, rx, surface, Fill)
        rr(x, y, w, h, rx, fg, line)
    }

    when (figure) {
        1 -> {
            phone()
            lBox(114f, 28f, 72f, 16f, 8f)
            circle(122f, 36f, 4f, fg, line)
            afBox(130f, 34f, 36f, 4f, 2f)
            lBox(114f, 54f, 72f, 22f, 6f)
            slBox(120f, 62f, 44f, 4f, 2f)
            aBox(114f, 84f, 72f, 26f, 6f)
            afBox(120f, 93f, 48f, 5f, 2.5f)
        }
        2 -> {
            phone()
            lBox(114f, 34f, 72f, 18f, 6f)
            lBox(114f, 58f, 72f, 18f, 6f)
            panel(118f, 48f, 64f, 58f, 8f)
            val shield = Path().apply {
                moveTo(150f * s, 58f * s)
                lineTo(160f * s, 62f * s)
                lineTo(160f * s, 72f * s)
                quadraticBezierTo(160f * s, 80f * s, 150f * s, 84f * s)
                quadraticBezierTo(140f * s, 80f * s, 140f * s, 72f * s)
                lineTo(140f * s, 62f * s)
                close()
            }
            drawPath(shield, accent, style = accentLine)
            slBox(126f, 90f, 48f, 4f, 2f)
            afBox(128f, 98f, 44f, 6f, 3f)
        }
        3 -> {
            phone()
            slBox(114f, 30f, 60f, 6f, 3f)
            circle(186f, 33f, 11f, accent, accentLine)
            circle(182f, 33f, 1.8f, fg, Fill)
            circle(186f, 33f, 1.8f, fg, Fill)
            circle(190f, 33f, 1.8f, fg, Fill)
            panel(122f, 48f, 66f, 34f, 6f)
            afBox(128f, 56f, 54f, 4f, 2f)
            slBox(128f, 66f, 40f, 4f, 2f)
            slBox(114f, 94f, 72f, 4f, 2f)
            slBox(114f, 104f, 56f, 4f, 2f)
        }
        4 -> {
            phone()
            lBox(114f, 28f, 72f, 22f, 11f)
            slBox(122f, 35f, 40f, 8f, 4f)
            aBox(158f, 32f, 22f, 14f, 7f)
            circle(173f, 39f, 4.5f, accent, Fill)
            slBox(114f, 62f, 72f, 4f, 2f)
            slBox(114f, 72f, 56f, 4f, 2f)
            slBox(114f, 82f, 64f, 4f, 2f)
        }
        5 -> {
            phone()
            panel(112f, 34f, 76f, 72f, 8f)
            afBox(118f, 44f, 40f, 4f, 2f)
            slBox(118f, 56f, 64f, 4f, 2f)
            slBox(118f, 66f, 56f, 4f, 2f)
            lBox(118f, 82f, 30f, 16f, 8f)
            afBox(152f, 82f, 30f, 16f, 8f)
        }
        6 -> {
            // Télécommande à gauche, téléphone à droite, ondes qui partent du téléphone.
            lBox(26f, 48f, 52f, 56f, 10f)
            circle(42f, 64f, 4f, accent, Fill)
            circle(54f, 64f, 4f, accent, Fill)
            circle(48f, 84f, 7f, accent, accentLine)
            drawLine(color = accent, start = p(84f, 76f), end = p(96f, 76f), strokeWidth = 2.2f * s, cap = StrokeCap.Round, pathEffect = dash.pathEffect)
            phone()
            aBox(124f, 36f, 52f, 18f, 9f)
            circle(132f, 45f, 3.5f, accent, Fill)
            val wave1 = Path().apply {
                moveTo(218f * s, 60f * s)
                cubicTo(228f * s, 68f * s, 228f * s, 84f * s, 218f * s, 92f * s)
            }
            val wave2 = Path().apply {
                moveTo(228f * s, 50f * s)
                cubicTo(242f * s, 62f * s, 242f * s, 90f * s, 228f * s, 102f * s)
            }
            drawPath(wave1, accent, style = accentLine)
            drawPath(wave2, accent, style = accentLine)
        }
    }
}
