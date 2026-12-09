package com.example.ballsort.ui.game.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.ui.theme.BallHiddenBase
import com.example.ballsort.ui.theme.BallHiddenHighlight
import com.example.ballsort.ui.theme.BallHighlightGloss
import com.example.ballsort.ui.theme.BallShadowRim
import com.example.ballsort.ui.theme.BallSortTheme
import com.example.ballsort.ui.theme.BallSymbolLight
import com.example.ballsort.ui.theme.symbolTextColor
import com.example.ballsort.ui.theme.toComposeColor

@Composable
fun BallView(
    ball: Ball,
    skin: BallSkin,
    colorblindMode: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val hiddenDescription = stringResource(R.string.cd_ball_hidden)
    val revealedDescription = ballColorLabel(ball.color)

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = if (ball.isRevealed) revealedDescription else hiddenDescription
            },
        contentAlignment = Alignment.Center
    ) {
        if (!ball.isRevealed) {
            HiddenBallCanvas(modifier = Modifier.size(size))
            Text(
                text = "?",
                style = MaterialTheme.typography.labelLarge,
                color = BallSymbolLight
            )
        } else {
            val baseColor = ball.color.toComposeColor()
            RevealedBallCanvas(
                baseColor = baseColor,
                skin = skin,
                modifier = Modifier.size(size)
            )
            if (colorblindMode) {
                Text(
                    text = ball.color.symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = ball.color.symbolTextColor()
                )
            }
        }
    }
}

@Composable
private fun HiddenBallCanvas(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val gradientBrush = Brush.radialGradient(
                colors = listOf(BallHiddenHighlight, BallHiddenBase),
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
                radius = radius * 1.3f
            )
            val rimStroke = Stroke(width = 1.5.dp.toPx())
            val rimRadius = radius - 1.dp.toPx()

            onDrawBehind {
                drawCircle(
                    brush = gradientBrush,
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = BallShadowRim,
                    radius = rimRadius,
                    center = center,
                    style = rimStroke
                )
            }
        }
    )
}

@Composable
private fun RevealedBallCanvas(
    baseColor: androidx.compose.ui.graphics.Color,
    skin: BallSkin,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val sphereBrush = Brush.radialGradient(
                colors = listOf(baseColor, baseColor.copy(alpha = 0.85f)),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.25f
            )
            val rimStroke = Stroke(width = 1.5.dp.toPx())
            val rimRadius = radius - 0.75.dp.toPx()
            val facetPath = if (skin == BallSkin.GEM) {
                Path().apply {
                    moveTo(center.x, center.y - radius * 0.68f)
                    lineTo(center.x + radius * 0.62f, center.y)
                    lineTo(center.x, center.y + radius * 0.68f)
                    lineTo(center.x - radius * 0.62f, center.y)
                    close()
                }
            } else {
                null
            }
            val facetStroke = Stroke(width = 1.dp.toPx())
            val planetStroke = Stroke(width = 2.dp.toPx())

            onDrawBehind {
                drawCircle(
                    brush = sphereBrush,
                    radius = radius,
                    center = center
                )

                when (skin) {
                    BallSkin.CLASSIC -> {
                        drawOval(
                            color = BallHighlightGloss,
                            topLeft = Offset(center.x - radius * 0.52f, center.y - radius * 0.65f),
                            size = Size(radius * 0.55f, radius * 0.36f)
                        )
                    }

                    BallSkin.CANDY -> {
                        rotate(degrees = -28f, pivot = center) {
                            val stripeWidth = radius * 0.22f
                            drawLine(
                                color = BallHighlightGloss,
                                start = Offset(center.x - radius * 0.5f, center.y - radius * 0.55f),
                                end = Offset(center.x - radius * 0.5f, center.y + radius * 0.55f),
                                strokeWidth = stripeWidth,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = BallHighlightGloss,
                                start = Offset(center.x + radius * 0.25f, center.y - radius * 0.65f),
                                end = Offset(center.x + radius * 0.25f, center.y + radius * 0.65f),
                                strokeWidth = stripeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    BallSkin.GEM -> {
                        val facet = facetPath ?: return@onDrawBehind
                        drawPath(path = facet, color = BallHighlightGloss)
                        drawPath(
                            path = facet,
                            color = BallShadowRim,
                            style = facetStroke
                        )
                    }

                    BallSkin.PLANET -> {
                        rotate(degrees = -18f, pivot = center) {
                            drawOval(
                                color = BallHighlightGloss,
                                topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.22f),
                                size = Size(radius * 1.84f, radius * 0.44f),
                                style = planetStroke
                            )
                        }
                        drawCircle(
                            color = BallShadowRim,
                            radius = radius * 0.16f,
                            center = Offset(center.x + radius * 0.3f, center.y - radius * 0.25f)
                        )
                    }
                }

                drawCircle(
                    color = BallShadowRim,
                    radius = rimRadius,
                    center = center,
                    style = rimStroke
                )
            }
        }
    )
}

@Composable
fun ballColorLabel(color: BallColor): String = when (color) {
    BallColor.RED -> stringResource(R.string.ball_color_red)
    BallColor.BLUE -> stringResource(R.string.ball_color_blue)
    BallColor.YELLOW -> stringResource(R.string.ball_color_yellow)
    BallColor.GREEN -> stringResource(R.string.ball_color_green)
    BallColor.PURPLE -> stringResource(R.string.ball_color_purple)
    BallColor.ORANGE -> stringResource(R.string.ball_color_orange)
    BallColor.CYAN -> stringResource(R.string.ball_color_cyan)
    BallColor.PINK -> stringResource(R.string.ball_color_pink)
    BallColor.LIME -> stringResource(R.string.ball_color_lime)
    BallColor.INDIGO -> stringResource(R.string.ball_color_indigo)
    BallColor.BROWN -> stringResource(R.string.ball_color_brown)
    BallColor.TEAL -> stringResource(R.string.ball_color_teal)
}

@Preview(showBackground = true)
@Composable
private fun BallViewPreview() {
    BallSortTheme {
        BallView(
            ball = Ball(id = 1, color = BallColor.BLUE, isRevealed = true),
            skin = BallSkin.PLANET,
            colorblindMode = true,
            size = 44.dp
        )
    }
}
