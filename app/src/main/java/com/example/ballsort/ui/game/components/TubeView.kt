package com.example.ballsort.ui.game.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.Tube
import com.example.ballsort.domain.model.TubeSkin
import com.example.ballsort.ui.theme.BallSortTheme
import com.example.ballsort.ui.theme.LocalIsDarkTheme
import com.example.ballsort.ui.theme.TubeGlassFillDark
import com.example.ballsort.ui.theme.TubeGlassFillLight
import com.example.ballsort.ui.theme.TubeGlassGlare
import com.example.ballsort.ui.theme.TubeGlassStrokeDark
import com.example.ballsort.ui.theme.TubeGlassStrokeLight
import com.example.ballsort.ui.theme.TubeHintGlow
import com.example.ballsort.ui.theme.TubeNeonFill
import com.example.ballsort.ui.theme.TubeNeonGlow
import com.example.ballsort.ui.theme.TubeNeonStroke
import com.example.ballsort.ui.theme.TubeSelectedGlow
import com.example.ballsort.ui.theme.TubeSolvedGlow
import com.example.ballsort.ui.theme.TubeWoodBase
import com.example.ballsort.ui.theme.TubeWoodFill
import com.example.ballsort.ui.theme.TubeWoodStroke
import kotlin.math.roundToInt

@Composable
fun TubeView(
    tube: Tube,
    tubeDisplayIndex: Int,
    isSelected: Boolean,
    isHintHighlighted: Boolean,
    shakeTrigger: Int,
    ballSkin: BallSkin,
    tubeSkin: TubeSkin,
    colorblindMode: Boolean,
    ballSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hiddenBallIds: Set<Int> = emptySet(),
    enforceMinimumTouchSize: Boolean = false
) {
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            shakeOffset.snapTo(0f)
            val offsets = listOf(-12f, 12f, -8f, 8f, -4f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 38))
            }
        }
    }

    val tubeWidth = ballSize + 16.dp
    val ballSpacing = 4.dp
    val tubeBodyHeight = (ballSize * TUBE_CAPACITY) + (ballSpacing * (TUBE_CAPACITY + 1)) + 12.dp
    val liftHeadroom = ballSize + 12.dp
    val totalHeight = tubeBodyHeight + liftHeadroom
    val layoutWidth = if (enforceMinimumTouchSize) maxOf(tubeWidth, 48.dp) else tubeWidth
    val layoutHeight = if (enforceMinimumTouchSize) maxOf(totalHeight, 48.dp) else totalHeight

    val hiddenBallDescription = stringResource(R.string.cd_ball_hidden)
    val ballNames = tube.balls.map { ball ->
        if (ball.isRevealed) ballColorLabel(ball.color) else hiddenBallDescription
    }
    val tubeState = when {
        tube.isSolved -> stringResource(R.string.cd_tube_completed, tubeDisplayIndex)
        isSelected -> stringResource(R.string.cd_tube_selected, tubeDisplayIndex)
        else -> stringResource(R.string.cd_tube, tubeDisplayIndex)
    }
    val tubeContents = if (tube.isEmpty) {
        stringResource(R.string.cd_tube_empty)
    } else {
        stringResource(R.string.cd_tube_contents, ballNames.joinToString("、"))
    }
    val description = "$tubeState，$tubeContents"

    val darkTheme = LocalIsDarkTheme.current

    Box(
        modifier = modifier
            .width(layoutWidth)
            .height(layoutHeight)
            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Tube background + border
        TubeBodyCanvas(
            tubeSkin = tubeSkin,
            isSelected = isSelected,
            isHintHighlighted = isHintHighlighted,
            isSolved = tube.isSolved,
            darkTheme = darkTheme,
            modifier = Modifier
                .width(tubeWidth)
                .height(tubeBodyHeight)
        )

        // Balls stacked from bottom to top
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Render from top slot down to bottom slot
            for (slotIndex in (tube.balls.size - 1) downTo 0) {
                val ball = tube.balls[slotIndex]
                val isTopBall = slotIndex == tube.balls.lastIndex
                val targetLift = if (isSelected && isTopBall) {
                    val emptySlotsAbove = (TUBE_CAPACITY - tube.balls.size).coerceAtLeast(0)
                    -((ballSize + ballSpacing) * emptySlotsAbove + 22.dp)
                } else {
                    0.dp
                }

                val animatedLift by animateDpAsState(
                    targetValue = targetLift,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "ballLift"
                )

                BallView(
                    ball = ball,
                    skin = ballSkin,
                    colorblindMode = colorblindMode,
                    size = ballSize,
                    modifier = Modifier
                        .padding(vertical = ballSpacing / 2)
                        .offset(y = animatedLift)
                        .alpha(if (ball.id in hiddenBallIds) 0f else 1f)
                        .clearAndSetSemantics { }
                )
            }
        }
    }
}

@Composable
private fun TubeBodyCanvas(
    tubeSkin: TubeSkin,
    isSelected: Boolean,
    isHintHighlighted: Boolean,
    isSolved: Boolean,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val strokePx = 2.5.dp.toPx()
            val inset = strokePx / 2f
            val width = size.width - strokePx
            val height = size.height - strokePx
            val bottomRadius = width / 2f

            val fillColor = when (tubeSkin) {
                TubeSkin.GLASS -> if (darkTheme) TubeGlassFillDark else TubeGlassFillLight
                TubeSkin.NEON -> TubeNeonFill
                TubeSkin.WOOD -> TubeWoodFill
            }

            val baseStrokeColor: Color = when (tubeSkin) {
                TubeSkin.GLASS -> if (darkTheme) TubeGlassStrokeDark else TubeGlassStrokeLight
                TubeSkin.NEON -> TubeNeonStroke
                TubeSkin.WOOD -> TubeWoodStroke
            }

            val strokeColor = when {
                isSelected -> TubeSelectedGlow
                isHintHighlighted -> TubeHintGlow
                isSolved -> TubeSolvedGlow
                else -> baseStrokeColor
            }

            val tubePath = Path().apply {
                moveTo(inset, inset + 4.dp.toPx())
                lineTo(inset, height - bottomRadius)
                arcTo(
                    rect = androidx.compose.ui.geometry.Rect(
                        left = inset,
                        top = height - bottomRadius * 2f,
                        right = inset + width,
                        bottom = height
                    ),
                    startAngleDegrees = 180f,
                    sweepAngleDegrees = -180f,
                    forceMoveTo = false
                )
                lineTo(inset + width, inset + 4.dp.toPx())
            }

            val showGlow = tubeSkin == TubeSkin.NEON || isSelected || isHintHighlighted || isSolved
            val glowColor = when {
                isSelected -> TubeSelectedGlow.copy(alpha = 0.28f)
                isHintHighlighted -> TubeHintGlow.copy(alpha = 0.32f)
                isSolved -> TubeSolvedGlow.copy(alpha = 0.28f)
                else -> TubeNeonGlow
            }
            val glowStroke = Stroke(width = strokePx * 3f, cap = StrokeCap.Round)
            val outlineStroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            val rimStroke = Stroke(width = 2.dp.toPx())
            val rimSize = Size(size.width, 6.dp.toPx())
            val rimCorner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            val glareStart = Offset(inset + 6.dp.toPx(), inset + 14.dp.toPx())
            val glareEnd = Offset(inset + 6.dp.toPx(), height - bottomRadius - 4.dp.toPx())
            val glareWidth = 2.dp.toPx()
            val woodTopLeft = Offset(size.width * 0.12f, size.height - 7.dp.toPx())
            val woodSize = Size(size.width * 0.76f, 7.dp.toPx())

            onDrawBehind {
                if (showGlow) {
                    drawPath(
                        path = tubePath,
                        color = glowColor,
                        style = glowStroke
                    )
                }

                drawPath(path = tubePath, color = fillColor)

                drawPath(
                    path = tubePath,
                    color = strokeColor,
                    style = outlineStroke
                )

                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset.Zero,
                    size = rimSize,
                    cornerRadius = rimCorner,
                    style = rimStroke
                )

                drawLine(
                    color = TubeGlassGlare,
                    start = glareStart,
                    end = glareEnd,
                    strokeWidth = glareWidth,
                    cap = StrokeCap.Round
                )

                if (tubeSkin == TubeSkin.WOOD) {
                    drawRoundRect(
                        color = TubeWoodBase,
                        topLeft = woodTopLeft,
                        size = woodSize,
                        cornerRadius = rimCorner
                    )
                }
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun TubeViewPreview() {
    BallSortTheme {
        TubeView(
            tube = Tube(
                id = 0,
                balls = listOf(
                    Ball(1, BallColor.RED),
                    Ball(2, BallColor.BLUE),
                    Ball(3, BallColor.YELLOW)
                )
            ),
            tubeDisplayIndex = 1,
            isSelected = true,
            isHintHighlighted = false,
            shakeTrigger = 0,
            ballSkin = BallSkin.CLASSIC,
            tubeSkin = TubeSkin.GLASS,
            colorblindMode = false,
            ballSize = 36.dp,
            onClick = {}
        )
    }
}
