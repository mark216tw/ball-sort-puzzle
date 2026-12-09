package com.example.ballsort.domain.engine

import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.LevelType
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.Tube
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LevelGeneratorAndHintTest {

    @Test
    fun generate_levels1To30_areValidDeterministicAndUnpreSolved() {
        for (level in 1..30) {
            val configA = LevelGenerator.generate(level)
            val configB = LevelGenerator.generate(level)

            // Deterministic
            assertEquals(configA, configB)

            // Tube counts
            assertEquals(configA.colorCount + configA.emptyTubeCount, configA.tubes.size)
            assertEquals(2, configA.emptyTubeCount)

            // Ball count conservation: exactly TUBE_CAPACITY of each color
            val allBalls = configA.tubes.flatMap { it.balls }
            assertEquals(configA.colorCount * TUBE_CAPACITY, allBalls.size)
            val colorCounts = allBalls.groupingBy { it.color }.eachCount()
            assertEquals(configA.colorCount, colorCounts.size)
            assertTrue(colorCounts.values.all { it == TUBE_CAPACITY })

            // No pre-solved tube
            assertTrue(configA.tubes.none { it.isSolved })
            assertFalse(GameEngine.isLevelWon(configA.tubes))
            assertTrue(GameEngine.hasUsefulMove(configA.tubes))
        }
    }

    @Test
    fun generate_assignsSpecialLevelTypesCorrectly() {
        assertEquals(LevelType.NORMAL, LevelGenerator.generate(1).levelType)
        assertEquals(LevelType.MYSTERY, LevelGenerator.generate(5).levelType)
        assertEquals(LevelType.CHALLENGE, LevelGenerator.generate(10).levelType)
        assertEquals(LevelType.MYSTERY, LevelGenerator.generate(15).levelType)

        // Mystery level hides lower balls and reveals top ball
        val mystery = LevelGenerator.generate(5)
        val filledTubes = mystery.tubes.filter { !it.isEmpty }
        assertTrue(filledTubes.isNotEmpty())
        for (tube in filledTubes) {
            assertTrue(tube.topBall!!.isRevealed)
            assertTrue(tube.balls.dropLast(1).all { !it.isRevealed })
        }
    }

    @Test
    fun hintSolver_findsWinningMoveInEndgame() {
        val tubes = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.RED),
                    Ball(2, BallColor.RED),
                    Ball(3, BallColor.RED)
                )
            ),
            Tube(1, listOf(Ball(4, BallColor.RED))),
            Tube(2, emptyList())
        )

        val hint = HintSolver.findHint(tubes)
        assertNotNull(hint)
        assertTrue(GameEngine.canMove(tubes, hint!!.fromIndex, hint.toIndex))
        val (nextTubes, _) = GameEngine.applyMove(tubes, hint.fromIndex, hint.toIndex)!!
        assertTrue(GameEngine.isLevelWon(nextTubes))
    }

    @Test
    fun hintSolver_findsValidMoveOnGeneratedLevel() {
        val level1 = LevelGenerator.generate(1)
        val hint = HintSolver.findHint(level1.tubes)
        assertNotNull(hint)
        assertTrue(GameEngine.canMove(level1.tubes, hint!!.fromIndex, hint.toIndex))
    }

    @Test
    fun generateDaily_isDeterministicPerDateAndDiffersAcrossDays() {
        val day1 = LocalDate.of(2026, 12, 7)
        val day2 = LocalDate.of(2026, 12, 8)
        val saturday = LocalDate.of(2026, 12, 12)

        val config1a = LevelGenerator.generateDaily(day1)
        val config1b = LevelGenerator.generateDaily(day1)
        val config2 = LevelGenerator.generateDaily(day2)
        val configSat = LevelGenerator.generateDaily(saturday)

        assertEquals(config1a, config1b)
        assertEquals(LevelType.DAILY, config1a.levelType)
        assertEquals("2026-12-07", config1a.dailyDateIso)
        assertEquals(7, config1a.colorCount)
        assertEquals(8, configSat.colorCount)
        assertNotEquals(config1a.tubes, config2.tubes)
        assertTrue(config1a.tubes.none { it.isSolved })
        assertTrue(GameEngine.hasUsefulMove(config1a.tubes))
    }

    @Test
    fun hintSolver_considersEmptyTubeForNonFirstSourceTube() {
        // Tube 0 can move into empty tube 2, but only moving Tube 1's top RED into empty tube 2
        // immediately exposes BLUE to complete Tube 0 (3 BLUE + 1 BLUE).
        val tubes = listOf(
            Tube(
                0,
                listOf(
                    Ball(1, BallColor.BLUE),
                    Ball(2, BallColor.BLUE),
                    Ball(3, BallColor.BLUE),
                    Ball(4, BallColor.GREEN)
                )
            ),
            Tube(
                1,
                listOf(
                    Ball(5, BallColor.BLUE),
                    Ball(6, BallColor.RED)
                )
            ),
            Tube(2, emptyList()),
            Tube(
                3,
                listOf(
                    Ball(7, BallColor.RED),
                    Ball(8, BallColor.RED),
                    Ball(9, BallColor.RED)
                )
            ),
            Tube(
                4,
                listOf(
                    Ball(10, BallColor.GREEN),
                    Ball(11, BallColor.GREEN),
                    Ball(12, BallColor.GREEN)
                )
            )
        )

        assertTrue(HintSolver.isSolvable(tubes, maxExpandedNodes = 100))
        val hint = HintSolver.findHint(tubes)
        assertNotNull(hint)
        assertTrue(GameEngine.canMove(tubes, hint!!.fromIndex, hint.toIndex))
    }

    @Test
    fun targetMoveCountAndStarRating_produceThreeTwoAndOneStarThresholds() {
        val target = LevelGenerator.targetMoveCount(
            levelNumber = 5,
            levelType = LevelType.MYSTERY,
            colorCount = 6
        )
        assertTrue(target >= 4)
        assertEquals(3, LevelGenerator.starRating(target, target))
        assertEquals(2, LevelGenerator.starRating(target + 1, target))
        assertEquals(1, LevelGenerator.starRating(target * 2, target))
    }

    @Test
    fun hintSolver_verifiesEarlyGeneratedLevelsAreSolvable() {
        for (level in 1..6) {
            val config = LevelGenerator.generate(level)
            val unhidden = config.tubes.map { tube ->
                tube.copy(balls = tube.balls.map { it.copy(isRevealed = true) })
            }
            assertTrue("Level $level should be solvable", HintSolver.isSolvable(unhidden, maxExpandedNodes = 600))
        }
    }
}
