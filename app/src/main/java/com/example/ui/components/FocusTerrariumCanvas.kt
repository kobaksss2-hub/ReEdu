package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStudyPulseColors

@Composable
fun FocusTerrariumCanvas(
    points: Int,
    modifier: Modifier = Modifier
) {
    val ext = LocalStudyPulseColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val emerald = ext.emerald
    val amber = ext.amber
    val borderColor = ext.border

    val pulse = rememberInfiniteTransition(label = "terrarium_pulse")
    val shimmerAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "firefly_alpha"
    )

    val stage = when {
        points <= 1 -> 1
        points <= 3 -> 2
        points <= 6 -> 3
        else -> 4
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(175.dp)
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Soft ambient glow behind dome
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(emerald.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(cx, h * 0.52f),
                radius = h * 0.65f
            ),
            radius = h * 0.65f,
            center = Offset(cx, h * 0.52f)
        )

        // Terrarium glass jar outline
        val domeW = w * 0.56f
        val domeLeft = cx - domeW / 2f
        val domeRight = cx + domeW / 2f
        val domeTop = h * 0.12f
        val domeBottom = h * 0.88f

        val domePath = Path().apply {
            moveTo(domeLeft + 24f, domeBottom)
            lineTo(domeLeft, domeTop + domeW * 0.4f)
            cubicTo(
                domeLeft, domeTop,
                domeRight, domeTop,
                domeRight, domeTop + domeW * 0.4f
            )
            lineTo(domeRight - 24f, domeBottom)
            close()
        }

        drawPath(
            path = domePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    primaryColor.copy(alpha = 0.08f),
                    emerald.copy(alpha = 0.12f)
                )
            )
        )

        // Soil layers inside bottom of dome
        val soilTop = h * 0.72f
        drawRoundRect(
            color = Color(0xFF4B3621),
            topLeft = Offset(domeLeft + 18f, soilTop),
            size = Size(domeW - 36f, domeBottom - soilTop),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = Color(0xFF6B4F35),
            topLeft = Offset(domeLeft + 22f, soilTop),
            size = Size(domeW - 44f, 10f),
            cornerRadius = CornerRadius(8f, 8f)
        )

        // Pebbles
        drawCircle(color = Color(0xFF94A3B8), radius = 5f, center = Offset(cx - 38f, soilTop + 6f))
        drawCircle(color = Color(0xFF64748B), radius = 4f, center = Offset(cx + 32f, soilTop + 7f))

        // Stage 1+: Main central sprout stem
        val stemHeight = when (stage) {
            1 -> h * 0.16f
            2 -> h * 0.28f
            3 -> h * 0.34f
            else -> h * 0.38f
        }
        val stemTopY = soilTop - stemHeight
        drawLine(
            color = emerald,
            start = Offset(cx, soilTop + 2f),
            end = Offset(cx, stemTopY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )

        // Stage 1 leaves (2 baby cotyledons)
        val leaf1 = Path().apply {
            moveTo(cx, stemTopY + 8f)
            quadraticTo(cx - 26f, stemTopY - 12f, cx - 34f, stemTopY + 6f)
            quadraticTo(cx - 16f, stemTopY + 14f, cx, stemTopY + 8f)
        }
        drawPath(leaf1, color = emerald)

        val leaf2 = Path().apply {
            moveTo(cx, stemTopY + 8f)
            quadraticTo(cx + 26f, stemTopY - 12f, cx + 34f, stemTopY + 6f)
            quadraticTo(cx + 16f, stemTopY + 14f, cx, stemTopY + 8f)
        }
        drawPath(leaf2, color = emerald.copy(alpha = 0.88f))

        // Stage 2+: Lush lower leaves
        if (stage >= 2) {
            val midY = soilTop - stemHeight * 0.48f
            val leftBig = Path().apply {
                moveTo(cx, midY)
                quadraticTo(cx - 42f, midY - 22f, cx - 50f, midY + 4f)
                quadraticTo(cx - 24f, midY + 18f, cx, midY)
            }
            val rightBig = Path().apply {
                moveTo(cx, midY - 4f)
                quadraticTo(cx + 42f, midY - 26f, cx + 50f, midY)
                quadraticTo(cx + 24f, midY + 14f, cx, midY - 4f)
            }
            drawPath(leftBig, color = Color(0xFF059669))
            drawPath(rightBig, color = emerald)
        }

        // Stage 3+: Side fern & blooming flower
        if (stage >= 3) {
            drawLine(
                color = Color(0xFF34D399),
                start = Offset(cx - 24f, soilTop),
                end = Offset(cx - 40f, soilTop - 42f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            // Flower blossom on main stem
            drawCircle(color = amber, radius = 11f, center = Offset(cx, stemTopY - 4f))
            drawCircle(color = primaryColor, radius = 5.5f, center = Offset(cx, stemTopY - 4f))
        }

        // Stage 4: Full Ecosystem — second blossom + glowing firefly particles
        if (stage >= 4) {
            drawLine(
                color = Color(0xFF34D399),
                start = Offset(cx + 26f, soilTop),
                end = Offset(cx + 42f, soilTop - 48f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawCircle(color = primaryColor, radius = 9f, center = Offset(cx + 42f, soilTop - 52f))
            drawCircle(color = amber, radius = 4.5f, center = Offset(cx + 42f, soilTop - 52f))

            // Animated firefly particles
            drawCircle(color = amber.copy(alpha = shimmerAlpha), radius = 4f, center = Offset(cx - 32f, stemTopY - 10f))
            drawCircle(color = emerald.copy(alpha = shimmerAlpha), radius = 3.5f, center = Offset(cx + 34f, stemTopY + 12f))
            drawCircle(color = primaryColor.copy(alpha = shimmerAlpha), radius = 3.5f, center = Offset(cx + 6f, stemTopY - 28f))
        }

        // Glass rim & highlight reflection
        drawPath(
            path = domePath,
            color = borderColor.copy(alpha = 0.8f),
            style = Stroke(width = 3.5f)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.25f),
            start = Offset(domeLeft + 18f, domeTop + 34f),
            end = Offset(domeLeft + 14f, soilTop - 16f),
            strokeWidth = 4f,
            cap = StrokeCap.Round
        )
    }
}
