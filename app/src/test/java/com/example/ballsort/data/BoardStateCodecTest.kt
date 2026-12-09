package com.example.ballsort.data

import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.MoveRecord
import com.example.ballsort.domain.model.SavedBoardState
import com.example.ballsort.domain.model.Tube
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BoardStateCodecTest {

    @Test
    fun encodeAndDecodeBoardState_roundTripsWithHiddenBallsAndHistory() {
        val original = SavedBoardState(
            levelNumber = 5,
            tubes = listOf(
                Tube(
                    id = 0,
                    balls = listOf(
                        Ball(1, BallColor.RED, isRevealed = false),
                        Ball(2, BallColor.BLUE, isRevealed = true)
                    )
                ),
                Tube(id = 1, balls = emptyList()),
                Tube(id = 2, balls = listOf(Ball(3, BallColor.GREEN, isRevealed = true)))
            ),
            moveCount = 7,
            extraTubeAdded = true,
            moveHistory = listOf(
                MoveRecord(
                    fromIndex = 0,
                    toIndex = 2,
                    movedBall = Ball(3, BallColor.GREEN, isRevealed = true),
                    revealedBallId = 2
                )
            )
        )

        val encoded = BoardStateCodec.encodeBoardState(original)
        val decoded = BoardStateCodec.decodeBoardState(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodeBoardState_returnsNullOnCorruptedData() {
        assertNull(BoardStateCodec.decodeBoardState(null))
        assertNull(BoardStateCodec.decodeBoardState(""))
        assertNull(BoardStateCodec.decodeBoardState("invalid|data"))
        assertNull(BoardStateCodec.decodeBoardState("v1|1|0|0\nbad_tube_format"))
    }

    @Test
    fun encodeAndDecodeBestMoves_roundTripsProperly() {
        val best = mapOf(1 to 8, 5 to 22, 10 to 39)
        val encoded = BoardStateCodec.encodeBestMoves(best)
        val decoded = BoardStateCodec.decodeBestMoves(encoded)
        assertEquals(best, decoded)
    }

    @Test
    fun encodeAndDecodeDateSet_roundTripsProperly() {
        val dates = setOf("2026-12-05", "2026-12-06", "2026-12-07")
        val encoded = BoardStateCodec.encodeDateSet(dates)
        val decoded = BoardStateCodec.decodeDateSet(encoded)
        assertEquals(dates, decoded)
    }

    @Test
    fun encodeAndDecodeBoardState_supportsDailyModeAndMoveGroupId() {
        val original = SavedBoardState(
            levelNumber = 0,
            dailyDateIso = "2026-12-07",
            tubes = listOf(
                Tube(id = 0, balls = listOf(Ball(1, BallColor.RED), Ball(2, BallColor.BLUE))),
                Tube(id = 1, balls = emptyList())
            ),
            moveCount = 4,
            extraTubeAdded = false,
            moveHistory = listOf(
                MoveRecord(
                    fromIndex = 0,
                    toIndex = 1,
                    movedBall = Ball(2, BallColor.BLUE),
                    revealedBallId = null,
                    groupId = 9
                )
            )
        )

        val encoded = BoardStateCodec.encodeBoardState(original)
        val decoded = BoardStateCodec.decodeBoardState(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun decodeBoardState_remainsBackwardCompatibleWithLegacyFourFieldHeader() {
        val legacyRaw = "v1|3|5|0\n0:4:1.0.1,2.1.1;1:4:\n0,1,2,1,1,-1"
        val decoded = BoardStateCodec.decodeBoardState(legacyRaw)
        assertEquals(3, decoded?.levelNumber)
        assertEquals(5, decoded?.moveCount)
        assertNull(decoded?.dailyDateIso)
        assertEquals(0, decoded?.moveHistory?.firstOrNull()?.groupId)
    }

    @Test
    fun calculateNextDailyStreak_handlesConsecutiveReplayAndBrokenStreak() {
        // First day ever
        assertEquals(
            1,
            UserPreferencesRepository.calculateNextDailyStreak(
                dateIso = "2026-12-07",
                alreadyCompleted = false,
                prevStreak = 0,
                lastCompletedDateIso = null
            )
        )
        // Consecutive next day
        assertEquals(
            4,
            UserPreferencesRepository.calculateNextDailyStreak(
                dateIso = "2026-12-08",
                alreadyCompleted = false,
                prevStreak = 3,
                lastCompletedDateIso = "2026-12-07"
            )
        )
        // Replaying already completed date preserves streak
        assertEquals(
            4,
            UserPreferencesRepository.calculateNextDailyStreak(
                dateIso = "2026-12-08",
                alreadyCompleted = true,
                prevStreak = 4,
                lastCompletedDateIso = "2026-12-08"
            )
        )
        // Skipped a day resets streak to 1
        assertEquals(
            1,
            UserPreferencesRepository.calculateNextDailyStreak(
                dateIso = "2026-12-10",
                alreadyCompleted = false,
                prevStreak = 4,
                lastCompletedDateIso = "2026-12-08"
            )
        )
    }

    @Test
    fun effectiveDailyStreak_keepsActiveStreakAndExpiresOldStreak() {
        val today = LocalDate.of(2026, 12, 9)

        assertEquals(
            4,
            UserPreferencesRepository.effectiveDailyStreak(4, "2026-12-09", today)
        )
        assertEquals(
            4,
            UserPreferencesRepository.effectiveDailyStreak(4, "2026-12-08", today)
        )
        assertEquals(
            0,
            UserPreferencesRepository.effectiveDailyStreak(4, "2026-12-07", today)
        )
        assertEquals(
            0,
            UserPreferencesRepository.effectiveDailyStreak(0, "2026-12-09", today)
        )
        assertEquals(
            0,
            UserPreferencesRepository.effectiveDailyStreak(4, null, today)
        )
    }

    @Test
    fun decodeBoardState_rejectsSemanticallyInvalidData() {
        // Duplicate tube ids
        assertNull(
            BoardStateCodec.decodeBoardState("v1|3|1|0\n0:4:1.0.1;0:4:2.1.1")
        )
        // Capacity below the supported minimum
        assertNull(
            BoardStateCodec.decodeBoardState("v1|3|1|0\n0:2:1.0.1")
        )
        // More balls than the tube capacity
        assertNull(
            BoardStateCodec.decodeBoardState(
                "v1|3|1|0\n0:4:1.0.1,2.0.1,3.0.1,4.0.1,5.0.1"
            )
        )
        // Duplicate ball ids
        assertNull(
            BoardStateCodec.decodeBoardState("v1|3|1|0\n0:4:1.0.1,1.1.1")
        )
        // Invalid daily date
        assertNull(
            BoardStateCodec.decodeBoardState("v1|0|0|0|2026-13-40\n0:4:1.0.1")
        )
        // No balls at all
        assertNull(
            BoardStateCodec.decodeBoardState("v1|3|0|0\n0:4:;1:4:")
        )

        // History entries with out-of-range tube indices are dropped
        val decoded = BoardStateCodec.decodeBoardState(
            "v1|3|1|0\n0:4:1.0.1,2.1.1\n9,0,1,0,1,-1"
        )
        assertEquals(emptyList<MoveRecord>(), decoded?.moveHistory)
    }

    @Test
    fun trimHistory_keepsLimitAndDropsPartialLeadingGroup() {
        val ball = Ball(1, BallColor.RED)
        val small = List(5) {
            MoveRecord(fromIndex = 0, toIndex = 1, movedBall = ball, groupId = 0)
        }
        assertEquals(small, BoardStateCodec.trimHistory(small))

        val records = List(400) {
            MoveRecord(fromIndex = 0, toIndex = 1, movedBall = ball, groupId = 7)
        } + List(10) {
            MoveRecord(fromIndex = 0, toIndex = 1, movedBall = ball, groupId = 8)
        }
        val trimmed = BoardStateCodec.trimHistory(records)
        assertEquals(10, trimmed.size)
        assertTrue(trimmed.all { it.groupId == 8 })
    }
}
