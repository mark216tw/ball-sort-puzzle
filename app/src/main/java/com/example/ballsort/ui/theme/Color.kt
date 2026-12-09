package com.example.ballsort.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.ballsort.domain.model.BallColor

// Material 3 Fallback Light Scheme
val PrimaryLight = Color(0xFF2563EB)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFDBEAFE)
val OnPrimaryContainerLight = Color(0xFF1E3A8A)
val SecondaryLight = Color(0xFF7C3AED)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFEDE9FE)
val OnSecondaryContainerLight = Color(0xFF4C1D95)
val TertiaryLight = Color(0xFF0D9488)
val OnTertiaryLight = Color(0xFFFFFFFF)
val BackgroundLight = Color(0xFFF8FAFC)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFE2E8F0)
val OnSurfaceLight = Color(0xFF0F172A)
val OnSurfaceVariantLight = Color(0xFF475569)

// Material 3 Fallback Dark Scheme
val PrimaryDark = Color(0xFF93C5FD)
val OnPrimaryDark = Color(0xFF1E3A8A)
val PrimaryContainerDark = Color(0xFF1D4ED8)
val OnPrimaryContainerDark = Color(0xFFDBEAFE)
val SecondaryDark = Color(0xFFC4B5FD)
val OnSecondaryDark = Color(0xFF4C1D95)
val SecondaryContainerDark = Color(0xFF5B21B6)
val OnSecondaryContainerDark = Color(0xFFEDE9FE)
val TertiaryDark = Color(0xFF5EEAD4)
val OnTertiaryDark = Color(0xFF134E4A)
val BackgroundDark = Color(0xFF0F172A)
val SurfaceDark = Color(0xFF1E293B)
val SurfaceVariantDark = Color(0xFF334155)
val OnSurfaceDark = Color(0xFFF1F5F9)
val OnSurfaceVariantDark = Color(0xFF94A3B8)

// Ball Palette (12 high-contrast colors)
val BallRed = Color(0xFFD31928)
val BallBlue = Color(0xFF3B82F6)
val BallYellow = Color(0xFFFACC15)
val BallGreen = Color(0xFF22C55E)
val BallPurple = Color(0xFFA855F7)
val BallOrange = Color(0xFFFF9500)
val BallCyan = Color(0xFF06B6D4)
val BallPink = Color(0xFFEC4899)
val BallLime = Color(0xFF84CC16)
val BallIndigo = Color(0xFF6366F1)
val BallBrown = Color(0xFF92400E)
val BallTeal = Color(0xFF14B8A6)

// Ball Hidden / Mystery Colors
val BallHiddenBase = Color(0xFF475569)
val BallHiddenHighlight = Color(0xFF64748B)
val BallSymbolLight = Color(0xFFFFFFFF)
val BallSymbolDark = Color(0xFF0F172A)
val BallHighlightGloss = Color(0x88FFFFFF)
val BallShadowRim = Color(0x44000000)

// Tube Skin Colors
val TubeGlassStrokeLight = Color(0xFF94A3B8)
val TubeGlassStrokeDark = Color(0xFFCBD5E1)
val TubeGlassFillLight = Color(0x33FFFFFF)
val TubeGlassFillDark = Color(0x22FFFFFF)
val TubeGlassGlare = Color(0x44FFFFFF)

val TubeNeonStroke = Color(0xFF38BDF8)
val TubeNeonGlow = Color(0x5538BDF8)
val TubeNeonFill = Color(0x260EA5E9)

val TubeWoodStroke = Color(0xFFB45309)
val TubeWoodBase = Color(0xFF92400E)
val TubeWoodFill = Color(0x26F59E0B)

// Special States & Badges
val TubeSelectedGlow = Color(0xFF3B82F6)
val TubeHintGlow = Color(0xFFF59E0B)
val TubeSolvedGlow = Color(0xFF22C55E)
val BadgeMysteryColor = Color(0xFF7C3AED)
val BadgeChallengeColor = Color(0xFFDC2626)
val BadgeDailyColor = Color(0xFF0D9488)

// Celebration Confetti Colors
val ConfettiColors = listOf(
    BallRed,
    BallBlue,
    BallYellow,
    BallGreen,
    BallPurple,
    BallOrange,
    BallCyan,
    BallPink
)

fun BallColor.toComposeColor(): Color = when (this) {
    BallColor.RED -> BallRed
    BallColor.BLUE -> BallBlue
    BallColor.YELLOW -> BallYellow
    BallColor.GREEN -> BallGreen
    BallColor.PURPLE -> BallPurple
    BallColor.ORANGE -> BallOrange
    BallColor.CYAN -> BallCyan
    BallColor.PINK -> BallPink
    BallColor.LIME -> BallLime
    BallColor.INDIGO -> BallIndigo
    BallColor.BROWN -> BallBrown
    BallColor.TEAL -> BallTeal
}

fun BallColor.symbolTextColor(): Color = when (this) {
    BallColor.YELLOW, BallColor.ORANGE, BallColor.LIME, BallColor.CYAN -> BallSymbolDark
    else -> BallSymbolLight
}
