package com.example.ballsort.domain.model

data class AchievementProgress(
    val highestLevel: Int = 1,
    val totalWins: Int = 0,
    val dailyCompletedCount: Int = 0,
    val bestDailyStreak: Int = 0,
    val threeStarLevelCount: Int = 0
)

enum class Achievement {
    FIRST_WIN,
    WIN_10,
    WIN_50,
    REACH_LEVEL_10,
    REACH_LEVEL_25,
    DAILY_FIRST,
    DAILY_STREAK_3,
    DAILY_STREAK_7,
    PERFECT_5,
    SKIN_COLLECTOR;

    fun isUnlocked(progress: AchievementProgress): Boolean = when (this) {
        FIRST_WIN -> progress.totalWins >= 1
        WIN_10 -> progress.totalWins >= 10
        WIN_50 -> progress.totalWins >= 50
        REACH_LEVEL_10 -> progress.highestLevel >= 10
        REACH_LEVEL_25 -> progress.highestLevel >= 25
        DAILY_FIRST -> progress.dailyCompletedCount >= 1
        DAILY_STREAK_3 -> progress.bestDailyStreak >= 3
        DAILY_STREAK_7 -> progress.bestDailyStreak >= 7
        PERFECT_5 -> progress.threeStarLevelCount >= 5
        SKIN_COLLECTOR -> progress.highestLevel >= maxOf(
            BallSkin.entries.maxOf { it.unlockLevel },
            TubeSkin.entries.maxOf { it.unlockLevel }
        )
    }
}
