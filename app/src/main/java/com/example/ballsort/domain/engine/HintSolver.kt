package com.example.ballsort.domain.engine

import com.example.ballsort.domain.model.Tube
import java.util.PriorityQueue

data class HintMove(
    val fromIndex: Int,
    val toIndex: Int
)

object HintSolver {

    private data class SearchNode(
        val tubes: List<Tube>,
        val firstMove: HintMove?,
        val depth: Int,
        val score: Int
    ) : Comparable<SearchNode> {
        override fun compareTo(other: SearchNode): Int = other.score.compareTo(this.score)
    }

    /**
     * Finds a promising next move using bounded best-first search.
     * Falls back to the highest-scoring immediate move if the board is too deep.
     */
    fun findHint(tubes: List<Tube>, maxExpandedNodes: Int = 4_000): HintMove? {
        if (GameEngine.isLevelWon(tubes)) return null

        val visited = HashSet<String>()
        val queue = PriorityQueue<SearchNode>()

        val startKey = canonicalKey(tubes)
        visited.add(startKey)
        queue.add(SearchNode(tubes = tubes, firstMove = null, depth = 0, score = evaluate(tubes)))

        var bestFallbackMove: HintMove? = null
        var bestFallbackScore = Int.MIN_VALUE
        var expanded = 0

        while (queue.isNotEmpty() && expanded < maxExpandedNodes) {
            val current = queue.poll() ?: break
            expanded++

            if (current.firstMove != null && GameEngine.isLevelWon(current.tubes)) {
                return current.firstMove
            }

            if (current.depth >= 30) continue

            val candidateMoves = generateUsefulMoves(current.tubes)
            for (move in candidateMoves) {
                val (nextTubes, _) = GameEngine.applyMove(current.tubes, move.fromIndex, move.toIndex)
                    ?: continue

                val key = canonicalKey(nextTubes)
                if (!visited.add(key)) continue

                val nextFirstMove = current.firstMove ?: move
                val nextScore = evaluate(nextTubes) - current.depth * 2

                if (GameEngine.isLevelWon(nextTubes)) {
                    return nextFirstMove
                }

                if (nextScore > bestFallbackScore) {
                    bestFallbackScore = nextScore
                    bestFallbackMove = nextFirstMove
                }

                queue.add(
                    SearchNode(
                        tubes = nextTubes,
                        firstMove = nextFirstMove,
                        depth = current.depth + 1,
                        score = nextScore
                    )
                )
            }
        }

        return bestFallbackMove ?: generateUsefulMoves(tubes).firstOrNull()
    }

    /**
     * Checks whether the given board can reach a winning state within [maxExpandedNodes] nodes.
     */
    fun isSolvable(
        tubes: List<Tube>,
        maxExpandedNodes: Int = 500,
        maxDepth: Int = 40
    ): Boolean {
        if (GameEngine.isLevelWon(tubes)) return true

        val visited = HashSet<String>()
        val queue = PriorityQueue<SearchNode>()

        visited.add(canonicalKey(tubes))
        queue.add(SearchNode(tubes = tubes, firstMove = null, depth = 0, score = evaluate(tubes)))

        var expanded = 0
        while (queue.isNotEmpty() && expanded < maxExpandedNodes) {
            val current = queue.poll() ?: break
            expanded++

            if (GameEngine.isLevelWon(current.tubes)) return true
            if (current.depth >= maxDepth) continue

            val candidateMoves = generateUsefulMoves(current.tubes)
            for (move in candidateMoves) {
                val (nextTubes, _) = GameEngine.applyMove(current.tubes, move.fromIndex, move.toIndex)
                    ?: continue
                if (GameEngine.isLevelWon(nextTubes)) return true

                val key = canonicalKey(nextTubes)
                if (!visited.add(key)) continue

                queue.add(
                    SearchNode(
                        tubes = nextTubes,
                        firstMove = null,
                        depth = current.depth + 1,
                        score = evaluate(nextTubes) - current.depth
                    )
                )
            }
        }
        return false
    }

    private fun generateUsefulMoves(tubes: List<Tube>): List<HintMove> {
        val moves = mutableListOf<HintMove>()

        for (i in tubes.indices) {
            val fromTube = tubes[i]
            if (fromTube.isEmpty || fromTube.isSolved) continue

            var usedEmptyTargetForSource = false
            for (j in tubes.indices) {
                if (!GameEngine.canMove(tubes, i, j)) continue
                val toTube = tubes[j]

                if (toTube.isEmpty) {
                    if (fromTube.isSingleColor) continue
                    if (usedEmptyTargetForSource) continue
                    usedEmptyTargetForSource = true
                }
                moves.add(HintMove(fromIndex = i, toIndex = j))
            }
        }
        return moves
    }

    private fun evaluate(tubes: List<Tube>): Int {
        var score = 0
        for (tube in tubes) {
            if (tube.isEmpty) {
                score += 6
                continue
            }
            if (tube.isSolved) {
                score += 40
                continue
            }
            // Reward contiguous matching balls from the bottom
            val baseColor = tube.balls.first().color
            var contiguousBottom = 0
            for (ball in tube.balls) {
                if (ball.isRevealed && ball.color == baseColor) {
                    contiguousBottom++
                } else {
                    break
                }
            }
            score += contiguousBottom * 5

            // Reward adjacent same-color pairs
            for (idx in 1 until tube.balls.size) {
                val prev = tube.balls[idx - 1]
                val curr = tube.balls[idx]
                if (prev.isRevealed && curr.isRevealed && prev.color == curr.color) {
                    score += 4
                }
            }

            // Slight penalty for hidden balls still unrevealed
            val hiddenCount = tube.balls.count { !it.isRevealed }
            score -= hiddenCount * 3
        }
        return score
    }

    private fun canonicalKey(tubes: List<Tube>): String {
        return tubes.map { tube ->
            tube.balls.joinToString(",") { ball ->
                if (ball.isRevealed) ball.color.ordinal.toString() else "?"
            }
        }.sorted().joinToString("|")
    }
}
