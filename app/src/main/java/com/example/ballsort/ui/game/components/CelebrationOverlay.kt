package com.example.ballsort.ui.game.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ballsort.ui.theme.ConfettiColors
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val swayAmplitude: Float,
    val sizeDp: Float,
    val rotationSpeed: Float,
    val color: Color
)

@Composable
fun CelebrationOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val progress = remember { Animatable(0f) }
    val pieces = remember {
        val random = Random(42)
        List(48) {
            ConfettiPiece(
                xFraction = random.nextFloat(),
                startYOffset = -random.nextFloat() * 0.35f,
                speed = 0.7f + random.nextFloat() * 0.6f,
                swayAmplitude = 18f + random.nextFloat() * 26f,
                sizeDp = 6f + random.nextFloat() * 6f,
                rotationSpeed = (random.nextFloat() - 0.5f) * 360f,
                color = ConfettiColors[it % ConfettiColors.size]
            )
        }
    }

    LaunchedEffect(visible) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = progress.value
        val alpha = (1f - ((t - 0.75f).coerceAtLeast(0f) / 0.25f)).coerceIn(0f, 1f)

        for (piece in pieces) {
            val y = (piece.startYOffset + t * piece.speed * 1.35f) * size.height
            if (y < -20f || y > size.height + 20f) continue
            val x = piece.xFraction * size.width + sin(t * 8f + piece.xFraction * 10f) * piece.swayAmplitude
            val pxSize = piece.sizeDp * density

            rotate(degrees = t * piece.rotationSpeed, pivot = Offset(x, y)) {
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - pxSize / 2f, y - pxSize / 2f),
                    size = Size(pxSize, pxSize * 0.6f)
                )
            }
        }
    }
}
