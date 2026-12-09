package com.unihorn.kotlin

import com.unihorn.shared.ui.Palette
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Dessins explicatifs des quatre étapes de la télécommande. Repère 300 x 130, mis à l'échelle. */
@Composable
fun StepIllustration(step: Int, palette: Palette) {
    Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        val sx = size.width / 300f
        val sy = size.height / 130f
        val r = minOf(sx, sy)
        val line = Stroke(width = 2.2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f * sx, 6f * sx))
        val fg = palette.fg
        val accent = palette.primary
        val soft = palette.surface2

        fun p(x: Float, y: Float) = Offset(x * sx, y * sy)
        fun box(x: Float, y: Float, w: Float, h: Float, rad: Float, color: androidx.compose.ui.graphics.Color, filled: Boolean) {
            drawRoundRect(
                color = color,
                topLeft = p(x, y),
                size = Size(w * sx, h * sy),
                cornerRadius = CornerRadius(rad * sx),
                style = if (filled) Fill else line
            )
        }

        // Téléphone (gauche) et télécommande (droite), communs à plusieurs étapes.
        fun phone() {
            box(60f, 20f, 60f, 100f, 10f, fg, filled = false)
            box(68f, 32f, 44f, 76f, 4f, soft, filled = true)
        }
        fun remote() {
            box(180f, 40f, 60f, 60f, 10f, fg, filled = false)
            drawCircle(color = accent, radius = 6f * r, center = p(200f, 58f))
            drawCircle(color = accent, radius = 6f * r, center = p(220f, 58f))
            drawCircle(color = accent, radius = 6f * r, center = p(210f, 80f))
        }

        when (step) {
            1 -> {
                // Jumeler : téléphone, symbole Bluetooth, télécommande, liaison pointillée.
                phone()
                remote()
                drawLine(color = accent, start = p(120f, 70f), end = p(180f, 70f), strokeWidth = 2.2f * sx, pathEffect = dash)
                val bt = Path().apply {
                    moveTo(140f * sx, 50f * sy)
                    lineTo(160f * sx, 70f * sy)
                    lineTo(150f * sx, 80f * sy)
                    lineTo(150f * sx, 50f * sy)
                    lineTo(160f * sx, 60f * sy)
                    lineTo(140f * sx, 80f * sy)
                }
                drawPath(bt, color = accent, style = line)
            }
            2 -> {
                // Apprendre : on appuie sur un bouton de la télécommande, la flèche va vers « Apprendre ».
                phone()
                box(72f, 90f, 36f, 16f, 6f, accent, filled = true)
                remote()
                drawCircle(color = accent, radius = 9f * r, center = p(210f, 58f))
                drawLine(color = accent, start = p(180f, 62f), end = p(134f, 96f), strokeWidth = 2.2f * sx, pathEffect = dash)
            }
            3 -> {
                // Tester : le téléphone joue le klaxon, ondes sonores et bouton lecture.
                phone()
                val play = Path().apply {
                    moveTo(82f * sx, 50f * sy)
                    lineTo(82f * sx, 78f * sy)
                    lineTo(104f * sx, 64f * sy)
                    close()
                }
                drawPath(play, color = accent, style = Fill)
                val waves = listOf(
                    Path().apply {
                        moveTo(140f * sx, 50f * sy)
                        cubicTo(152f * sx, 58f * sy, 152f * sx, 82f * sy, 140f * sx, 90f * sy)
                    },
                    Path().apply {
                        moveTo(158f * sx, 40f * sy)
                        cubicTo(176f * sx, 54f * sy, 176f * sx, 86f * sy, 158f * sx, 100f * sy)
                    },
                    Path().apply {
                        moveTo(176f * sx, 30f * sy)
                        cubicTo(204f * sx, 50f * sy, 204f * sx, 90f * sy, 176f * sx, 110f * sy)
                    },
                )
                waves.forEach { drawPath(it, color = accent, style = line) }
            }
            4 -> {
                // Écran éteint : la télécommande reste liée, le téléphone dort (lune).
                phone()
                drawRoundRect(
                    color = fg,
                    topLeft = p(68f, 32f),
                    size = Size(44f * sx, 76f * sy),
                    cornerRadius = CornerRadius(4f * sx),
                    style = Fill,
                    alpha = 0.85f
                )
                drawCircle(color = accent, radius = 12f * r, center = p(90f, 70f))
                drawCircle(color = fg, radius = 10f * r, center = p(96f, 64f))
                remote()
                drawLine(color = accent, start = p(120f, 70f), end = p(180f, 70f), strokeWidth = 2.2f * sx, pathEffect = dash)
            }
        }
    }
}
