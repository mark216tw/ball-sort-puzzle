package com.example.ballsort.ui.achievements

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.data.UserPreferences
import com.example.ballsort.domain.engine.LevelGenerator
import com.example.ballsort.domain.model.Achievement
import com.example.ballsort.domain.model.AchievementProgress
import com.example.ballsort.ui.theme.BallSortTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    preferences: UserPreferences,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    val threeStarLevelCount = preferences.levelBestMoves.count { (level, moves) ->
        val type = LevelGenerator.determineLevelType(level)
        val colorCount = LevelGenerator.determineColorCount(level, type)
        LevelGenerator.starRating(
            moveCount = moves,
            targetMoves = LevelGenerator.targetMoveCount(level, type, colorCount)
        ) == 3
    }
    val progress = AchievementProgress(
        highestLevel = preferences.highestLevel,
        totalWins = preferences.totalWins,
        dailyCompletedCount = preferences.dailyCompletedDates.size,
        bestDailyStreak = preferences.bestDailyStreak,
        threeStarLevelCount = threeStarLevelCount
    )
    val unlockedCount = Achievement.entries.count { it.isUnlocked(progress) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.achievements_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(
                    R.string.achievements_summary,
                    unlockedCount,
                    Achievement.entries.size
                ),
                style = MaterialTheme.typography.titleMedium
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    Achievement.entries.forEachIndexed { index, achievement ->
                        val unlocked = achievement.isUnlocked(progress)
                        ListItem(
                            leadingContent = {
                                Icon(
                                    imageVector = if (unlocked) {
                                        Icons.Filled.EmojiEvents
                                    } else {
                                        Icons.Filled.Lock
                                    },
                                    contentDescription = null,
                                    tint = if (unlocked) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            },
                            headlineContent = {
                                Text(text = achievementTitle(achievement))
                            },
                            supportingContent = {
                                Text(text = achievementDescription(achievement))
                            },
                            trailingContent = {
                                Text(
                                    text = stringResource(
                                        if (unlocked) {
                                            R.string.achievement_unlocked
                                        } else {
                                            R.string.achievement_locked
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (unlocked) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        )
                        if (index < Achievement.entries.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun achievementTitle(achievement: Achievement): String = when (achievement) {
    Achievement.FIRST_WIN -> stringResource(R.string.achievement_first_win_title)
    Achievement.WIN_10 -> stringResource(R.string.achievement_win_10_title)
    Achievement.WIN_50 -> stringResource(R.string.achievement_win_50_title)
    Achievement.REACH_LEVEL_10 -> stringResource(R.string.achievement_reach_10_title)
    Achievement.REACH_LEVEL_25 -> stringResource(R.string.achievement_reach_25_title)
    Achievement.DAILY_FIRST -> stringResource(R.string.achievement_daily_first_title)
    Achievement.DAILY_STREAK_3 -> stringResource(R.string.achievement_streak_3_title)
    Achievement.DAILY_STREAK_7 -> stringResource(R.string.achievement_streak_7_title)
    Achievement.PERFECT_5 -> stringResource(R.string.achievement_perfect_5_title)
    Achievement.SKIN_COLLECTOR -> stringResource(R.string.achievement_skin_collector_title)
}

@Composable
private fun achievementDescription(achievement: Achievement): String = when (achievement) {
    Achievement.FIRST_WIN -> stringResource(R.string.achievement_first_win_desc)
    Achievement.WIN_10 -> stringResource(R.string.achievement_win_10_desc)
    Achievement.WIN_50 -> stringResource(R.string.achievement_win_50_desc)
    Achievement.REACH_LEVEL_10 -> stringResource(R.string.achievement_reach_10_desc)
    Achievement.REACH_LEVEL_25 -> stringResource(R.string.achievement_reach_25_desc)
    Achievement.DAILY_FIRST -> stringResource(R.string.achievement_daily_first_desc)
    Achievement.DAILY_STREAK_3 -> stringResource(R.string.achievement_streak_3_desc)
    Achievement.DAILY_STREAK_7 -> stringResource(R.string.achievement_streak_7_desc)
    Achievement.PERFECT_5 -> stringResource(R.string.achievement_perfect_5_desc)
    Achievement.SKIN_COLLECTOR -> stringResource(R.string.achievement_skin_collector_desc)
}

@Preview(showBackground = true)
@Composable
private fun AchievementsScreenPreview() {
    BallSortTheme {
        AchievementsScreen(
            preferences = UserPreferences(
                highestLevel = 11,
                totalWins = 12,
                bestDailyStreak = 4,
                dailyCompletedDates = setOf("2026-12-06", "2026-12-07"),
                levelBestMoves = mapOf(1 to 6, 2 to 9, 5 to 18)
            ),
            onNavigateBack = {}
        )
    }
}
