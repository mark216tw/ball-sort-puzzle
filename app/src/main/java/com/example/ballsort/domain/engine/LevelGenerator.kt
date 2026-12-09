package com.example.ballsort.domain.engine

import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.LevelConfig
import com.example.ballsort.domain.model.LevelType
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.Tube
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.random.Random

object LevelGenerator {

    private const val EMPTY_TUBE_COUNT = 2

    fun determineLevelType(levelNumber: Int): LevelType {
        return when {
            levelNumber >= 10 && levelNumber % 10 == 0 -> LevelType.CHALLENGE
            levelNumber >= 5 && levelNumber % 5 == 0 -> LevelType.MYSTERY
            else -> LevelType.NORMAL
        }
    }

    fun determineColorCount(levelNumber: Int, levelType: LevelType): Int {
        val base = when {
            levelNumber <= 1 -> 3
            levelNumber == 2 -> 4
            levelNumber <= 4 -> 5
            levelNumber <= 6 -> 6
            levelNumber <= 9 -> 7
            else -> minOf(BallColor.entries.size, 7 + (levelNumber - 7) / 3)
        }
        return if (levelType == LevelType.CHALLENGE) {
            minOf(BallColor.entries.size, base + 1)
        } else {
            base
        }
    }

    fun generate(levelNumber: Int): LevelConfig {
        val safeLevel = levelNumber.coerceAtLeast(1)
        val levelType = determineLevelType(safeLevel)
        val colorCount = determineColorCount(safeLevel, levelType)
        val seed = safeLevel.toLong() * 31_337L + 17L
        val tubes = buildTubes(
            colorCount = colorCount,
            isMystery = levelType == LevelType.MYSTERY,
            seed = seed
        )

        return LevelConfig(
            levelNumber = safeLevel,
            levelType = levelType,
            colorCount = colorCount,
            emptyTubeCount = EMPTY_TUBE_COUNT,
            tubes = tubes
        )
    }

    /**
     * Reference move count used for the three-star rating. It is derived from
     * the number of colors and level type, so the target stays deterministic
     * without running a solver on every level load.
     */
    fun targetMoveCount(levelNumber: Int, levelType: LevelType, colorCount: Int): Int {
        val typeBonus = when (levelType) {
            LevelType.NORMAL -> 0
            LevelType.MYSTERY -> colorCount
            LevelType.CHALLENGE -> colorCount + 3
            LevelType.DAILY -> 3
        }
        val earlyAdjust = when (levelNumber) {
            1 -> -2
            2 -> -1
            else -> 0
        }
        return (colorCount * 3 + typeBonus + earlyAdjust).coerceAtLeast(4)
    }

    fun starRating(moveCount: Int, targetMoves: Int): Int {
        val twoStarLimit = (targetMoves * 1.35).toInt().coerceAtLeast(targetMoves)
        return when {
            moveCount <= targetMoves -> 3
            moveCount <= twoStarLimit -> 2
            else -> 1
        }
    }

    fun generateDaily(date: LocalDate = LocalDate.now()): LevelConfig {
        val epochDay = date.toEpochDay()
        val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
        val colorCount = if (isWeekend) 8 else 7
        val seed = epochDay * 97_531L + 42_007L
        val tubes = buildTubes(
            colorCount = colorCount,
            isMystery = false,
            seed = seed
        )

        return LevelConfig(
            levelNumber = 0,
            levelType = LevelType.DAILY,
            colorCount = colorCount,
            emptyTubeCount = EMPTY_TUBE_COUNT,
            tubes = tubes,
            dailyDateIso = date.toString()
        )
    }

    private fun buildTubes(
        colorCount: Int,
        isMystery: Boolean,
        seed: Long
    ): List<Tube> {
        val colors = BallColor.entries.take(colorCount)
        val random = Random(seed)

        var tubes: List<Tube> = emptyList()
        var fallbackCandidate: List<Tube>? = null
        var attempts = 0
        val maxAttempts = if (colorCount <= 7) 25 else 15
        val solverBudget = when {
            colorCount <= 5 -> 300
            colorCount <= 7 -> 600
            colorCount <= 9 -> 1_000
            else -> 1_400
        }

        while (attempts < maxAttempts) {
            attempts++
            val pool = buildList {
                var ballId = 1
                for (color in colors) {
                    repeat(TUBE_CAPACITY) {
                        add(Ball(id = ballId++, color = color, isRevealed = true))
                    }
                }
            }.shuffled(random)

            val filledTubes = List(colorCount) { tubeIndex ->
                val slice = pool.subList(
                    tubeIndex * TUBE_CAPACITY,
                    (tubeIndex + 1) * TUBE_CAPACITY
                )
                val finalBalls = if (isMystery) {
                    slice.mapIndexed { idx, ball ->
                        ball.copy(isRevealed = idx == slice.lastIndex)
                    }
                } else {
                    slice
                }
                Tube(id = tubeIndex, balls = finalBalls, capacity = TUBE_CAPACITY)
            }

            val hasPreSolvedTube = filledTubes.any { tube ->
                tube.balls.all { it.color == tube.balls.first().color }
            }
            if (!hasPreSolvedTube) {
                val emptyTubes = List(EMPTY_TUBE_COUNT) { idx ->
                    Tube(id = colorCount + idx, balls = emptyList(), capacity = TUBE_CAPACITY)
                }
                val candidate = filledTubes + emptyTubes
                if (!GameEngine.hasUsefulMove(candidate)) continue
                if (fallbackCandidate == null) {
                    fallbackCandidate = candidate
                }

                val unhiddenForCheck = if (isMystery) {
                    candidate.map { tube ->
                        tube.copy(balls = tube.balls.map { it.copy(isRevealed = true) })
                    }
                } else {
                    candidate
                }
                if (HintSolver.isSolvable(unhiddenForCheck, maxExpandedNodes = solverBudget)) {
                    tubes = candidate
                    break
                }
            }
        }

        if (tubes.isEmpty() && fallbackCandidate != null) {
            tubes = fallbackCandidate
        }

        if (tubes.isEmpty()) {
            val buckets = List(colorCount) { mutableListOf<Ball>() }
            var ballId = 1
            for (slot in 0 until TUBE_CAPACITY) {
                for (c in 0 until colorCount) {
                    val targetTube = (c + slot) % colorCount
                    val isRevealed = !isMystery || slot == TUBE_CAPACITY - 1
                    buckets[targetTube].add(
                        Ball(id = ballId++, color = colors[c], isRevealed = isRevealed)
                    )
                }
            }
            val filled = buckets.mapIndexed { idx, balls ->
                Tube(id = idx, balls = balls, capacity = TUBE_CAPACITY)
            }
            val empty = List(EMPTY_TUBE_COUNT) { idx ->
                Tube(id = colorCount + idx, balls = emptyList(), capacity = TUBE_CAPACITY)
            }
            tubes = filled + empty
        }

        return tubes
    }
}
