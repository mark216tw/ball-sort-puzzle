package com.example.ballsort.ui.levels

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.data.UserPreferences
import com.example.ballsort.domain.engine.LevelGenerator
import com.example.ballsort.domain.model.LevelType
import com.example.ballsort.ui.theme.BadgeChallengeColor
import com.example.ballsort.ui.theme.BadgeDailyColor
import com.example.ballsort.ui.theme.BadgeMysteryColor
import com.example.ballsort.ui.theme.BallSortTheme
import com.example.ballsort.ui.theme.BallSymbolLight
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelSelectScreen(
    preferences: UserPreferences,
    currentLevel: Int,
    onSelectLevel: (Int) -> Unit,
    onStartDaily: () -> Unit,
    onNavigateBack: () -> Unit,
    todayIso: String = LocalDate.now().toString()
) {
    BackHandler(onBack = onNavigateBack)

    val isTodayCompleted = todayIso in preferences.dailyCompletedDates
    val displayCount = maxOf(20, preferences.highestLevel + 6)
    val chapterCount = (displayCount + 9) / 10

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.levels_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Daily Challenge Banner Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                DailyChallengeCard(
                    todayIso = todayIso,
                    isCompleted = isTodayCompleted,
                    streak = preferences.dailyStreak,
                    bestStreak = preferences.bestDailyStreak,
                    onStartDaily = onStartDaily
                )
            }

            // Classic Levels Section Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(R.string.levels_section_classic, preferences.highestLevel),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Classic Level Grid grouped into chapters of ten levels
            for (chapter in 1..chapterCount) {
                val chapterStart = (chapter - 1) * 10 + 1
                val chapterEnd = minOf(chapter * 10, displayCount)

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.levels_chapter_title, chapter),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(
                    count = chapterEnd - chapterStart + 1,
                    key = { chapterStart + it }
                ) { idx ->
                    val levelNumber = chapterStart + idx
                    val isUnlocked = levelNumber <= preferences.highestLevel
                    val isCurrent = levelNumber == currentLevel
                    val bestMoves = preferences.levelBestMoves[levelNumber]
                    val levelType = LevelGenerator.determineLevelType(levelNumber)

                    LevelGridCard(
                        levelNumber = levelNumber,
                        levelType = levelType,
                        isUnlocked = isUnlocked,
                        isCurrent = isCurrent,
                        bestMoves = bestMoves,
                        onClick = {
                            if (isUnlocked) onSelectLevel(levelNumber)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyChallengeCard(
    todayIso: String,
    isCompleted: Boolean,
    streak: Int,
    bestStreak: Int,
    onStartDaily: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.CalendarToday,
                        contentDescription = stringResource(R.string.cd_daily),
                        tint = if (isCompleted) BadgeDailyColor else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.levels_daily_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = if (isCompleted) {
                        stringResource(R.string.levels_daily_card_completed, streak, bestStreak)
                    } else {
                        stringResource(R.string.levels_daily_card_pending, todayIso, streak, bestStreak)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            if (isCompleted) {
                FilledTonalButton(
                    onClick = onStartDaily,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.levels_daily_replay))
                }
            } else {
                Button(
                    onClick = onStartDaily,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(text = stringResource(R.string.levels_daily_play))
                }
            }
        }
    }
}

@Composable
private fun LevelGridCard(
    levelNumber: Int,
    levelType: LevelType,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    bestMoves: Int?,
    onClick: () -> Unit
) {
    val cardDescription = if (isUnlocked) {
        stringResource(R.string.cd_level_card, levelNumber)
    } else {
        stringResource(R.string.cd_level_locked, levelNumber)
    }

    val containerColor = when {
        !isUnlocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        isCurrent -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val border = if (isCurrent) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val stars = if (isUnlocked && bestMoves != null) {
        val type = LevelGenerator.determineLevelType(levelNumber)
        val colorCount = LevelGenerator.determineColorCount(levelNumber, type)
        LevelGenerator.starRating(
            moveCount = bestMoves,
            targetMoves = LevelGenerator.targetMoveCount(levelNumber, type, colorCount)
        )
    } else {
        null
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = cardDescription }
            .clickable(enabled = isUnlocked, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = levelNumber.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = if (isUnlocked) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (bestMoves != null) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (levelType == LevelType.MYSTERY || levelType == LevelType.CHALLENGE) {
                val badgeColor = if (levelType == LevelType.MYSTERY) {
                    BadgeMysteryColor
                } else {
                    BadgeChallengeColor
                }
                val badgeText = stringResource(
                    if (levelType == LevelType.MYSTERY) R.string.level_badge_mystery
                    else R.string.level_badge_challenge
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = BallSymbolLight,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(18.dp))
            }

            Text(
                text = when {
                    !isUnlocked -> stringResource(R.string.levels_locked)
                    bestMoves != null -> stringResource(R.string.levels_best_moves, bestMoves)
                    else -> stringResource(R.string.levels_not_cleared)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (stars != null) {
                val starDescription = stringResource(R.string.cd_star_rating, stars)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                    modifier = Modifier.semantics { contentDescription = starDescription }
                ) {
                    for (index in 1..3) {
                        Icon(
                            imageVector = if (index <= stars) {
                                Icons.Filled.Star
                            } else {
                                Icons.Filled.StarBorder
                            },
                            contentDescription = null,
                            tint = if (index <= stars) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LevelSelectScreenPreview() {
    BallSortTheme {
        LevelSelectScreen(
            preferences = UserPreferences(
                currentLevel = 6,
                highestLevel = 11,
                levelBestMoves = mapOf(1 to 8, 2 to 14, 5 to 26, 10 to 38),
                dailyCompletedDates = setOf("2026-12-07"),
                dailyStreak = 3,
                bestDailyStreak = 5
            ),
            currentLevel = 6,
            onSelectLevel = {},
            onStartDaily = {},
            onNavigateBack = {},
            todayIso = "2026-12-07"
        )
    }
}
