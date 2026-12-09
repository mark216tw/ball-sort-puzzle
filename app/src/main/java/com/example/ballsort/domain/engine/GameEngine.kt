package com.example.ballsort.domain.engine

import com.example.ballsort.domain.model.MoveRecord
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.Tube

object GameEngine {

    fun canMove(tubes: List<Tube>, fromIndex: Int, toIndex: Int): Boolean {
        if (fromIndex == toIndex) return false
        if (fromIndex !in tubes.indices || toIndex !in tubes.indices) return false

        val fromTube = tubes[fromIndex]
        val toTube = tubes[toIndex]
        val movingBall = fromTube.topBall ?: return false

        if (!movingBall.isRevealed) return false
        if (toTube.isFull) return false
        if (toTube.isEmpty) return true

        val targetTop = toTube.topBall ?: return true
        return targetTop.isRevealed && targetTop.color == movingBall.color
    }

    fun applyMove(
        tubes: List<Tube>,
        fromIndex: Int,
        toIndex: Int,
        groupId: Int = 0
    ): Pair<List<Tube>, MoveRecord>? {
        if (!canMove(tubes, fromIndex, toIndex)) return null

        val fromTube = tubes[fromIndex]
        val toTube = tubes[toIndex]
        val movedBall = fromTube.balls.last()

        val remainingFromBalls = fromTube.balls.dropLast(1).toMutableList()
        var revealedBallId: Int? = null
        if (remainingFromBalls.isNotEmpty() && !remainingFromBalls.last().isRevealed) {
            val exposed = remainingFromBalls.last()
            remainingFromBalls[remainingFromBalls.lastIndex] = exposed.copy(isRevealed = true)
            revealedBallId = exposed.id
        }

        val updatedFrom = fromTube.copy(balls = remainingFromBalls)
        val updatedTo = toTube.copy(balls = toTube.balls + movedBall)

        val newTubes = tubes.toMutableList().apply {
            this[fromIndex] = updatedFrom
            this[toIndex] = updatedTo
        }

        val record = MoveRecord(
            fromIndex = fromIndex,
            toIndex = toIndex,
            movedBall = movedBall,
            revealedBallId = revealedBallId,
            groupId = groupId
        )
        return newTubes to record
    }

    /**
     * Applies either a single ball move or moves all contiguous revealed top balls of the same color
     * from [fromIndex] to [toIndex] until the target tube is full or a different/hidden ball is reached.
     */
    fun applyMoveBatch(
        tubes: List<Tube>,
        fromIndex: Int,
        toIndex: Int,
        moveAllContiguous: Boolean,
        groupId: Int = 0
    ): Pair<List<Tube>, List<MoveRecord>>? {
        val first = applyMove(tubes, fromIndex, toIndex, groupId = groupId) ?: return null
        if (!moveAllContiguous) {
            return first.first to listOf(first.second)
        }

        var currentTubes = first.first
        val records = mutableListOf(first.second)
        val targetColor = first.second.movedBall.color

        while (true) {
            // Stop if moving exposed a previously hidden mystery ball
            if (records.last().revealedBallId != null) break
            val nextTop = currentTubes[fromIndex].topBall ?: break
            if (!nextTop.isRevealed || nextTop.color != targetColor) break
            if (currentTubes[toIndex].isFull) break
            val step = applyMove(currentTubes, fromIndex, toIndex, groupId = groupId) ?: break
            currentTubes = step.first
            records.add(step.second)
        }
        return currentTubes to records
    }

    /**
     * Undoes the last move (or entire contiguous batch sharing the same positive groupId).
     */
    fun undoLastAction(
        tubes: List<Tube>,
        history: List<MoveRecord>
    ): Pair<List<Tube>, List<MoveRecord>> {
        if (history.isEmpty()) return tubes to history
        val lastGroupId = history.last().groupId
        var currentTubes = tubes
        var remaining = history

        if (lastGroupId > 0) {
            while (remaining.isNotEmpty() && remaining.last().groupId == lastGroupId) {
                currentTubes = undoMove(currentTubes, remaining.last())
                remaining = remaining.dropLast(1)
            }
        } else {
            currentTubes = undoMove(currentTubes, remaining.last())
            remaining = remaining.dropLast(1)
        }
        return currentTubes to remaining
    }

    fun undoMove(tubes: List<Tube>, record: MoveRecord): List<Tube> {
        if (record.fromIndex !in tubes.indices || record.toIndex !in tubes.indices) {
            return tubes
        }

        val fromTube = tubes[record.fromIndex]
        val toTube = tubes[record.toIndex]
        if (toTube.isEmpty) return tubes

        val updatedTo = toTube.copy(balls = toTube.balls.dropLast(1))
        val restoredFromBalls = fromTube.balls.map { ball ->
            if (record.revealedBallId != null && ball.id == record.revealedBallId) {
                ball.copy(isRevealed = false)
            } else {
                ball
            }
        } + record.movedBall

        val updatedFrom = fromTube.copy(balls = restoredFromBalls)

        return tubes.toMutableList().apply {
            this[record.fromIndex] = updatedFrom
            this[record.toIndex] = updatedTo
        }
    }

    fun addExtraTube(tubes: List<Tube>): List<Tube> {
        val nextId = (tubes.maxOfOrNull { it.id } ?: -1) + 1
        return tubes + Tube(id = nextId, balls = emptyList(), capacity = TUBE_CAPACITY)
    }

    fun isLevelWon(tubes: List<Tube>): Boolean {
        return tubes.isNotEmpty() && tubes.all { it.isEmpty || it.isSolved }
    }

    fun hasUsefulMove(tubes: List<Tube>): Boolean {
        return findUsefulMoves(tubes).isNotEmpty()
    }

    fun findUsefulMoves(tubes: List<Tube>): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        for (i in tubes.indices) {
            val fromTube = tubes[i]
            if (fromTube.isEmpty || fromTube.isSolved) continue
            for (j in tubes.indices) {
                if (!canMove(tubes, i, j)) continue
                val toTube = tubes[j]
                // Moving a single-color tube into an empty tube is a no-op
                if (toTube.isEmpty && fromTube.isSingleColor) continue
                result.add(i to j)
            }
        }
        return result
    }

    fun isDeadlocked(tubes: List<Tube>): Boolean {
        if (isLevelWon(tubes)) return false
        return !hasUsefulMove(tubes)
    }
}
