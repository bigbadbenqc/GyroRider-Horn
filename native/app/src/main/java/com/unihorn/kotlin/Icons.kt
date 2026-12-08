package com.unihorn.kotlin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.sin

/** Mégaphone du gros bouton (trait, comme la version web). */
@Composable
fun MegaphoneIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(3f * k, 11f * k)
            lineTo(21f * k, 6f * k)
            lineTo(21f * k, 18f * k)
            lineTo(3f * k, 13f * k)
            close()
        }
        val handle = Path().apply {
            moveTo(11.6f * k, 16.8f * k)
            cubicTo(12.4f * k, 20.4f * k, 6.8f * k, 21f * k, 5.8f * k, 15.2f * k)
        }
        drawPath(body, color = color, style = stroke)
        drawPath(handle, color = color, style = stroke)
    }
}

/** Engrenage des réglages (trait, sans texte). */
@Composable
fun GearIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 1.8f * k, cap = StrokeCap.Round)
        val center = Offset(12f * k, 12f * k)
        drawCircle(color = color, radius = 7f * k, center = center, style = stroke)
        drawCircle(color = color, radius = 3f * k, center = center, style = stroke)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val from = Offset(
                12f * k + (7f * k * cos(a)).toFloat(),
                12f * k + (7f * k * sin(a)).toFloat()
            )
            val to = Offset(
                12f * k + (10f * k * cos(a)).toFloat(),
                12f * k + (10f * k * sin(a)).toFloat()
            )
            drawLine(color = color, start = from, end = to, strokeWidth = 1.8f * k, cap = StrokeCap.Round)
        }
    }
}

/** Cadenas du bouton verrouillé (trait). */
@Composable
fun LockIcon(size: Dp, color: Color) {
    Canvas(modifier = Modifier.size(size)) {
        val k = this.size.width / 24f
        val stroke = Stroke(width = 2f * k, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(5f * k, 11f * k),
            size = Size(14f * k, 10f * k),
            cornerRadius = CornerRadius(2f * k),
            style = stroke
        )
        val shackle = Path().apply {
            moveTo(8f * k, 11f * k)
            lineTo(8f * k, 7f * k)
            cubicTo(8f * k, 4.8f * k, 9.8f * k, 3.5f * k, 12f * k, 3.5f * k)
            cubicTo(14.2f * k, 3.5f * k, 16f * k, 4.8f * k, 16f * k, 7f * k)
            lineTo(16f * k, 11f * k)
        }
        drawPath(shackle, color = color, style = stroke)
    }
}
