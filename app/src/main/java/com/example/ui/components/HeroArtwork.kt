package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance

/**
 * Hero decorative artwork for the Today screen:
 * Deep cool arctic blue gradient with a crisp crimson diagonal accent ribbon,
 * geometric concentric arcs, angled horizon wedge, and soaring swallows.
 */
@Composable
fun MorningSkyHeroArtwork(
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val deepTop = if (isDark) Color(0xFF051324) else Color(0xFF0B2D54)
    val midBlue = if (isDark) Color(0xFF0E2F54) else Color(0xFF164E87)
    val deepBottom = if (isDark) Color(0xFF071A30) else Color(0xFF0A2342)
    val crimson = if (isDark) Color(0xFFFF5A67) else Color(0xFFD62839)
    val iceBlue = Color(0xFFD6E6F7)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Deep cool-blue backdrop gradient (preserves high contrast for white hero text in both modes)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(deepTop, midBlue, deepBottom),
                start = Offset(0f, 0f),
                end = Offset(w, h),
            )
        )

        // Subtle crimson radial glow near upper-left corner
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    crimson.copy(alpha = 0.28f),
                    crimson.copy(alpha = 0.08f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.14f, h * 0.18f),
                radius = w * 0.52f,
            ),
            radius = w * 0.52f,
            center = Offset(w * 0.14f, h * 0.18f),
        )

        // Secondary cool-ice radial glow near right horizon
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    iceBlue.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.88f, h * 0.40f),
                radius = w * 0.46f,
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.88f, h * 0.40f),
        )

        // Crisp diagonal crimson ribbon band
        val ribbonPath = Path().apply {
            moveTo(w * 0.62f, 0f)
            lineTo(w * 0.72f, 0f)
            lineTo(w * 0.36f, h)
            lineTo(w * 0.26f, h)
            close()
        }
        drawPath(
            path = ribbonPath,
            color = crimson.copy(alpha = 0.14f),
        )

        // Thin sharp crimson accent line along the diagonal edge
        drawLine(
            color = crimson.copy(alpha = 0.62f),
            start = Offset(w * 0.62f, 0f),
            end = Offset(w * 0.26f, h),
            strokeWidth = 2.5f,
        )

        // Sharp geometric concentric arcs in ice-blue
        drawCircle(
            color = iceBlue.copy(alpha = 0.10f),
            radius = w * 0.34f,
            center = Offset(w * 0.12f, h * 0.12f),
            style = Stroke(width = 1.6f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = w * 0.50f,
            center = Offset(w * 0.12f, h * 0.12f),
            style = Stroke(width = 1.2f),
        )
        drawCircle(
            color = crimson.copy(alpha = 0.18f),
            radius = w * 0.20f,
            center = Offset(w * 0.12f, h * 0.12f),
            style = Stroke(width = 1.4f),
        )

        // Crisp angled geometric horizon wedge at the bottom
        val frontWedge = Path().apply {
            moveTo(0f, h * 0.84f)
            lineTo(w * 0.58f, h * 0.72f)
            lineTo(w, h * 0.88f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = frontWedge,
            color = Color.Black.copy(alpha = 0.16f),
        )

        // Fine crimson crest accent along the left horizon edge
        drawLine(
            color = crimson.copy(alpha = 0.55f),
            start = Offset(0f, h * 0.84f),
            end = Offset(w * 0.58f, h * 0.72f),
            strokeWidth = 2f,
        )

        // Subtle second horizon plane
        val backWedge = Path().apply {
            moveTo(0f, h * 0.78f)
            lineTo(w * 0.36f, h * 0.64f)
            lineTo(w, h * 0.79f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = backWedge,
            color = iceBlue.copy(alpha = 0.05f),
        )

        // Soaring flock of swallows in crisp white and frosted ice-blue
        drawSwallow(Offset(w * 0.14f, h * 0.36f), scale = 1.05f, color = Color.White.copy(alpha = 0.90f))
        drawSwallow(Offset(w * 0.25f, h * 0.25f), scale = 0.78f, color = iceBlue.copy(alpha = 0.85f))
        drawSwallow(Offset(w * 0.09f, h * 0.50f), scale = 0.68f, color = Color.White.copy(alpha = 0.74f))
        drawSwallow(Offset(w * 0.33f, h * 0.35f), scale = 0.55f, color = iceBlue.copy(alpha = 0.72f))
        drawSwallow(Offset(w * 0.20f, h * 0.48f), scale = 0.48f, color = crimson.copy(alpha = 0.78f))
        drawSwallow(Offset(w * 0.78f, h * 0.24f), scale = 0.62f, color = iceBlue.copy(alpha = 0.55f))
        drawSwallow(Offset(w * 0.87f, h * 0.33f), scale = 0.46f, color = Color.White.copy(alpha = 0.48f))
    }
}

private fun DrawScope.drawSwallow(
    center: Offset,
    scale: Float,
    color: Color,
) {
    val s = 18f * scale
    val path = Path().apply {
        moveTo(center.x, center.y)
        cubicTo(
            center.x - s * 0.45f, center.y - s * 0.65f,
            center.x - s * 1.15f, center.y - s * 0.75f,
            center.x - s * 1.55f, center.y - s * 0.35f,
        )
        cubicTo(
            center.x - s * 1.05f, center.y - s * 0.25f,
            center.x - s * 0.55f, center.y - s * 0.08f,
            center.x - s * 0.15f, center.y + s * 0.15f,
        )
        lineTo(center.x - s * 0.32f, center.y + s * 0.58f)
        lineTo(center.x, center.y + s * 0.28f)
        lineTo(center.x + s * 0.22f, center.y + s * 0.55f)
        lineTo(center.x + s * 0.12f, center.y + s * 0.15f)
        cubicTo(
            center.x + s * 0.55f, center.y - s * 0.12f,
            center.x + s * 1.05f, center.y - s * 0.32f,
            center.x + s * 1.55f, center.y - s * 0.42f,
        )
        cubicTo(
            center.x + s * 1.10f, center.y - s * 0.78f,
            center.x + s * 0.42f, center.y - s * 0.68f,
            center.x, center.y,
        )
        close()
    }
    drawPath(path = path, color = color)
}
