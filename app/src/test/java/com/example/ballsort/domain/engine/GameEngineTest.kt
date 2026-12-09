package com.example.ballsort.domain.engine

import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.Tube
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun canMove_allowsMovingToEmptyOrSameColorAndRejectsDifferentOrFull() {
        val tubes = listOf(
            Tube(0, listOf(Ball(1, BallColor.RED), Ball(2, BallColor.BLUE))),
            Tube(1, listOf(Ball(3, BallColor.BLUE))),
            Tube(2, listOf(Ball(4, BallColor.RED))),
            Tube(3, emptyList()),
            Tube(
                4,
                listOf(
                    Ball(5, BallColor.BLUE),
                    Ball(6, BallColor.BLUE),
                    Ball(7, BallColor.BLUE),
                    Ball(8, BallColor.BLUE)
                )
            )
        )

        assertTrue(GameEngine.canMove(tubes, 0, 1)) // same color
        assertTrue(GameEngine.canMove(tubes, 0, 3)) // empty tube
        assertFalse(GameEngine.canMove(tubes, 0, 2)) // different color
        assertFalse(GameEngine.canMove(tubes, 0, 4)) // target full
        assertFalse(GameEngine.canMove(tubes, 0, 0)) // same tube
        assertFalse(GameEngine.canMove(tubes, 3, 1)) // empty source
    }

    @Test
    fun applyMove_andUndo_handlesHiddenMysteryBallReveal() {
        val hiddenBall = Ball(1, BallColor.GREEN, isRevealed = false)
        val topBall = Ball(2, BallColor.RED, isRevealed = true)
        val tubes = listOf(
            Tube(0, listOf(hiddenBall, topBall)),
            Tube(1, emptyList())
        )

        val result = GameEngine.applyMove(tubes, 0, 1)
        assertNotNull(result)
        val (afterMove, record) = result!!

        assertEquals(1, afterMove[0].balls.size)
        assertTrue(afterMove[0].balls.first().isRevealed)
        assertEquals(1, record.revealedBallId)
        assertEquals(1, afterMove[1].balls.size)
        assertEquals(BallColor.RED, afterMove[1].topBall?.color)

        val afterUndo = GameEngine.undoMove(afterMove, record)
        assertEquals(2, afterUndo[0].balls.size)
        assertFalse(afterUndo[0].balls[0].isRevealed)
        assertEquals(BallColor.RED, afterUndo[0].balls[1].color)
        assertTrue(afterUndo[1].isEmpty)
    }

    @Test
    fun isLevelWon_returnsTrueOnlyWhenAllTubesEmptyOrSolved() {
        val solved = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.RED),
                    Ball(2, BallColor.RED),
                    Ball(3, BallColor.RED),
                    Ball(4, BallColor.RED)
                )
            ),
            Tube(1, emptyList())
        )
        assertTrue(GameEngine.isLevelWon(solved))

        val unsolved = listOf(
            Tube(0, listOf(Ball(1, BallColor.RED), Ball(2, BallColor.RED))),
            Tube(1, listOf(Ball(3, BallColor.RED), Ball(4, BallColor.RED)))
        )
        assertFalse(GameEngine.isLevelWon(unsolved))
    }

    @Test
    fun addExtraTube_appendsNewEmptyTube() {
        val tubes = listOf(Tube(0, listOf(Ball(1, BallColor.RED))))
        val expanded = GameEngine.addExtraTube(tubes)
        assertEquals(2, expanded.size)
        assertTrue(expanded.last().isEmpty)
        assertEquals(1, expanded.last().id)
    }

    @Test
    fun applyMove_returnsNullForInvalidMove() {
        val tubes = listOf(
            Tube(0, listOf(Ball(1, BallColor.RED))),
            Tube(1, listOf(Ball(2, BallColor.BLUE)))
        )
        assertNull(GameEngine.applyMove(tubes, 0, 1))
    }

    @Test
    fun isDeadlocked_detectsNoUsefulMoves() {
        val deadlocked = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.RED),
                    Ball(2, BallColor.BLUE),
                    Ball(3, BallColor.RED),
                    Ball(4, BallColor.BLUE)
                )
            ),
            Tube(
                1,
                listOf(
                    Ball(5, BallColor.BLUE),
                    Ball(6, BallColor.RED),
                    Ball(7, BallColor.BLUE),
                    Ball(8, BallColor.RED)
                )
            )
        )
        assertTrue(GameEngine.isDeadlocked(deadlocked))

        val playable = listOf(
            Tube(0, listOf(Ball(1, BallColor.RED), Ball(2, BallColor.BLUE))),
            Tube(1, listOf(Ball(3, BallColor.BLUE))),
            Tube(2, emptyList())
        )
        assertFalse(GameEngine.isDeadlocked(playable))
    }

    @Test
    fun applyMoveBatch_movesAllContiguousSameColorAndUndoRestoresWholeBatch() {
        val tubes = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.RED),
                    Ball(2, BallColor.BLUE),
                    Ball(3, BallColor.BLUE)
                )
            ),
            Tube(1, listOf(Ball(4, BallColor.BLUE))),
            Tube(2, emptyList())
        )

        val batch = GameEngine.applyMoveBatch(
            tubes = tubes,
            fromIndex = 0,
            toIndex = 1,
            moveAllContiguous = true,
            groupId = 7
        )
        assertNotNull(batch)
        val (afterMove, records) = batch!!

        assertEquals(2, records.size)
        assertTrue(records.all { it.groupId == 7 })
        assertEquals(1, afterMove[0].balls.size)
        assertEquals(BallColor.RED, afterMove[0].topBall?.color)
        assertEquals(3, afterMove[1].balls.size)

        val (afterUndo, remaining) = GameEngine.undoLastAction(afterMove, records)
        assertTrue(remaining.isEmpty())
        assertEquals(tubes, afterUndo)
    }

    @Test
    fun applyMoveBatch_stopsWhenMysteryBallIsRevealed() {
        val tubes = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.BLUE, isRevealed = false),
                    Ball(2, BallColor.BLUE, isRevealed = true)
                )
            ),
            Tube(1, emptyList())
        )

        val batch = GameEngine.applyMoveBatch(
            tubes = tubes,
            fromIndex = 0,
            toIndex = 1,
            moveAllContiguous = true,
            groupId = 3
        )
        assertNotNull(batch)
        val (afterMove, records) = batch!!

        assertEquals(1, records.size)
        assertEquals(1, records.first().revealedBallId)
        assertEquals(1, afterMove[0].balls.size)
        assertTrue(afterMove[0].topBall!!.isRevealed)
        assertEquals(1, afterMove[1].balls.size)
    }
}
