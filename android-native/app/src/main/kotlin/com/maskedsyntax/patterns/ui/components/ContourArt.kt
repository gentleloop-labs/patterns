package com.maskedsyntax.patterns.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

/** The concept's contour lines: five nested, slightly tilted loops. */
@Composable
fun ContourArt(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.clearAndSetSemantics {}) {
        val stroke = Stroke(1.2.dp.toPx())
        rotate(-8f) {
            for (i in 0 until 5) {
                val f = 1f - i * 0.17f
                val w = size.width * f
                val h = size.height * f
                val left = (size.width - w) / 2
                val top = (size.height - h) / 2 + i * 1.5.dp.toPx()
                // A soft rounded triangle in the box (left, top, w, h).
                fun p(x: Float, y: Float) = Offset(left + w * x, top + h * y)
                val path = Path().apply {
                    p(0.5f, 0.02f).let { moveTo(it.x, it.y) }
                    fun c(a: Offset, b: Offset, e: Offset) = cubicTo(a.x, a.y, b.x, b.y, e.x, e.y)
                    c(p(0.78f, 0.02f), p(1.02f, 0.5f), p(0.98f, 0.78f))
                    c(p(0.95f, 0.98f), p(0.6f, 1.0f), p(0.38f, 0.98f))
                    c(p(0.12f, 0.96f), p(-0.02f, 0.86f), p(0.02f, 0.66f))
                    c(p(0.07f, 0.4f), p(0.25f, 0.02f), p(0.5f, 0.02f))
                    close()
                }
                drawPath(path, color, style = stroke)
            }
        }
    }
}
