package com.example.ballsort.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementTest {

    @Test
    fun achievementsUnlockAtExpectedThresholds() {
        val progress = AchievementProgress(
            highestLevel = 10,
            totalWins = 10,
            dailyCompletedCount = 1,
            bestDailyStreak = 3,
            threeStarLevelCount = 5
        )

        assertTrue(Achievement.FIRST_WIN.isUnlocked(progress))
        assertTrue(Achievement.WIN_10.isUnlocked(progress))
        assertTrue(Achievement.REACH_LEVEL_10.isUnlocked(progress))
        assertTrue(Achievement.DAILY_FIRST.isUnlocked(progress))
        assertTrue(Achievement.DAILY_STREAK_3.isUnlocked(progress))
        assertTrue(Achievement.PERFECT_5.isUnlocked(progress))
        assertTrue(Achievement.SKIN_COLLECTOR.isUnlocked(progress))

        assertFalse(Achievement.WIN_50.isUnlocked(progress))
        assertFalse(Achievement.REACH_LEVEL_25.isUnlocked(progress))
        assertFalse(Achievement.DAILY_STREAK_7.isUnlocked(progress))
    }

    @Test
    fun achievementsStayLockedBelowThresholds() {
        val progress = AchievementProgress()

        Achievement.entries.forEach { achievement ->
            assertFalse(achievement.name, achievement.isUnlocked(progress))
        }
    }
}
