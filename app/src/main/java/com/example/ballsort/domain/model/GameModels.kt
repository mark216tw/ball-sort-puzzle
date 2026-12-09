package com.example.ballsort.domain.model

const val TUBE_CAPACITY = 4

data class Ball(
    val id: Int,
    val color: BallColor,
    val isRevealed: Boolean = true
)

data class Tube(
    val id: Int,
    val balls: List<Ball> = emptyList(),
    val capacity: Int = TUBE_CAPACITY
) {
    val isEmpty: Boolean
        get() = balls.isEmpty()

    val isFull: Boolean
        get() = balls.size >= capacity

    val topBall: Ball?
        get() = balls.lastOrNull()

    val isSolved: Boolean
        get() = balls.size == capacity &&
            balls.all { it.color == balls.first().color && it.isRevealed }

    val isSingleColor: Boolean
        get() = balls.isNotEmpty() &&
            balls.all { it.color == balls.first().color && it.isRevealed }
}

enum class GameMode {
    CLASSIC,
    DAILY
}

enum class LevelType {
    NORMAL,
    MYSTERY,
    CHALLENGE,
    DAILY
}

data class MoveRecord(
    val fromIndex: Int,
    val toIndex: Int,
    val movedBall: Ball,
    val revealedBallId: Int? = null,
    val groupId: Int = 0
)

data class LevelConfig(
    val levelNumber: Int,
    val levelType: LevelType,
    val colorCount: Int,
    val emptyTubeCount: Int,
    val tubes: List<Tube>,
    val dailyDateIso: String? = null
)

data class SavedBoardState(
    val levelNumber: Int,
    val tubes: List<Tube>,
    val moveCount: Int,
    val extraTubeAdded: Boolean,
    val moveHistory: List<MoveRecord>,
    val dailyDateIso: String? = null
)
