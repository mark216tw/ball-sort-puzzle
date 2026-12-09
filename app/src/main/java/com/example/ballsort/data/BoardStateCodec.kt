package com.example.ballsort.data

import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.MoveRecord
import com.example.ballsort.domain.model.SavedBoardState
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.Tube
import java.time.LocalDate

object BoardStateCodec {

    private const val VERSION = "v1"
    private const val MAX_STORED_MOVES = 400
    private const val MAX_STORED_TUBE_CAPACITY = 8
    private const val MAX_STORED_LEVEL = 1_000_000
    private const val MAX_STORED_MOVE_COUNT = 1_000_000

    fun encodeBoardState(state: SavedBoardState): String {
        val header = listOf(
            VERSION,
            state.levelNumber.toString(),
            state.moveCount.toString(),
            if (state.extraTubeAdded) "1" else "0",
            state.dailyDateIso.orEmpty()
        ).joinToString("|")

        val tubesSection = state.tubes.joinToString(";") { tube ->
            val ballsStr = tube.balls.joinToString(",") { ball ->
                "${ball.id}.${ball.color.ordinal}.${if (ball.isRevealed) "1" else "0"}"
            }
            "${tube.id}:${tube.capacity}:$ballsStr"
        }

        val historySection = trimHistory(state.moveHistory).joinToString(";") { record ->
            val revealed = record.revealedBallId?.toString() ?: "-1"
            listOf(
                record.fromIndex,
                record.toIndex,
                record.movedBall.id,
                record.movedBall.color.ordinal,
                if (record.movedBall.isRevealed) 1 else 0,
                revealed,
                record.groupId
            ).joinToString(",")
        }

        return "$header\n$tubesSection\n$historySection"
    }

    fun decodeBoardState(raw: String?): SavedBoardState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val lines = raw.split("\n")
            if (lines.size < 2) return null

            val header = lines[0].split("|")
            if ((header.size != 4 && header.size != 5) || header[0] != VERSION) return null
            val levelNumber = header[1].toInt()
            val moveCount = header[2].toInt()
            if (moveCount !in 0..MAX_STORED_MOVE_COUNT) return null
            val extraTubeAdded = header[3] == "1"
            val dailyDateIso = header.getOrNull(4)?.takeIf { it.isNotBlank() }
            if (dailyDateIso != null && runCatching { LocalDate.parse(dailyDateIso) }.isFailure) {
                return null
            }
            if (dailyDateIso == null && levelNumber !in 1..MAX_STORED_LEVEL) return null
            if (dailyDateIso != null && levelNumber !in 0..MAX_STORED_LEVEL) return null

            val colors = BallColor.entries
            val tubesRaw = lines[1]
            if (tubesRaw.isBlank()) return null
            val tubeIds = HashSet<Int>()
            val ballIds = HashSet<Int>()
            val tubes = tubesRaw.split(";").map { tubeToken ->
                val parts = tubeToken.split(":")
                if (parts.size != 3) return null
                val tubeId = parts[0].toInt()
                if (!tubeIds.add(tubeId)) return null
                val capacity = parts[1].toInt()
                if (capacity !in TUBE_CAPACITY..MAX_STORED_TUBE_CAPACITY) return null
                val balls = if (parts[2].isEmpty()) {
                    emptyList()
                } else {
                    parts[2].split(",").map { ballToken ->
                        val b = ballToken.split(".")
                        if (b.size != 3) return null
                        val ballId = b[0].toInt()
                        if (!ballIds.add(ballId)) return null
                        val colorOrdinal = b[1].toInt()
                        if (colorOrdinal !in colors.indices) return null
                        val isRevealed = b[2] == "1"
                        Ball(id = ballId, color = colors[colorOrdinal], isRevealed = isRevealed)
                    }.also { balls ->
                        if (balls.size > capacity) return null
                    }
                }
                Tube(id = tubeId, balls = balls, capacity = capacity)
            }
            if (tubes.isEmpty() || tubes.all { it.isEmpty }) return null

            val historyRaw = lines.getOrNull(2).orEmpty()
            val history = if (historyRaw.isBlank()) {
                emptyList()
            } else {
                historyRaw.split(";").mapNotNull { recToken ->
                    val r = recToken.split(",")
                    if (r.size != 6 && r.size != 7) return@mapNotNull null
                    val fromIndex = r[0].toInt()
                    val toIndex = r[1].toInt()
                    if (fromIndex !in tubes.indices || toIndex !in tubes.indices) return@mapNotNull null
                    val movedBallId = r[2].toInt()
                    if (movedBallId !in ballIds) return@mapNotNull null
                    val colorOrdinal = r[3].toInt()
                    if (colorOrdinal !in colors.indices) return@mapNotNull null
                    val revealedId = r[5].toInt().takeIf { it >= 0 }
                    if (revealedId != null && revealedId !in ballIds) return@mapNotNull null
                    val groupId = r.getOrNull(6)?.toIntOrNull() ?: 0
                    if (groupId < 0) return@mapNotNull null
                    MoveRecord(
                        fromIndex = fromIndex,
                        toIndex = toIndex,
                        movedBall = Ball(
                            id = movedBallId,
                            color = colors[colorOrdinal],
                            isRevealed = r[4] == "1"
                        ),
                        revealedBallId = revealedId,
                        groupId = groupId
                    )
                }.takeLast(MAX_STORED_MOVES)
            }

            SavedBoardState(
                levelNumber = levelNumber,
                tubes = tubes,
                moveCount = moveCount,
                extraTubeAdded = extraTubeAdded,
                moveHistory = history,
                dailyDateIso = dailyDateIso
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Keeps the stored history bounded. When trimming cuts into the middle of a
     * batched move group, the partial group is dropped so undo never restores
     * only part of a multi-ball action.
     */
    internal fun trimHistory(history: List<MoveRecord>): List<MoveRecord> {
        if (history.size <= MAX_STORED_MOVES) return history
        var trimmed = history.takeLast(MAX_STORED_MOVES)
        val firstGroupId = trimmed.first().groupId
        if (firstGroupId > 0) {
            while (trimmed.isNotEmpty() && trimmed.first().groupId == firstGroupId) {
                trimmed = trimmed.drop(1)
            }
        }
        return trimmed
    }

    fun encodeBestMoves(bestMoves: Map<Int, Int>): String {
        return bestMoves.entries
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }
    }

    fun decodeBestMoves(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<Int, Int>()
        for (entry in raw.split(",")) {
            val parts = entry.split(":")
            if (parts.size == 2) {
                val level = parts[0].toIntOrNull()
                val moves = parts[1].toIntOrNull()
                if (level != null && level >= 1 && moves != null && moves > 0) {
                    result[level] = moves
                }
            }
        }
        return result
    }

    fun encodeDateSet(dates: Set<String>): String {
        return dates.filter { it.isNotBlank() }.sorted().joinToString(",")
    }

    fun decodeDateSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").filter { it.isNotBlank() }.toSet()
    }
}
