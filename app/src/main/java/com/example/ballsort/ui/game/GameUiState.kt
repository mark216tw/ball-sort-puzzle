package com.example.ballsort.ui.game

import com.example.ballsort.data.UserPreferences
import com.example.ballsort.domain.engine.HintMove
import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.GameMode
import com.example.ballsort.domain.model.LevelType
import com.example.ballsort.domain.model.MoveRecord
import com.example.ballsort.domain.model.Tube
import com.example.ballsort.domain.model.TubeSkin

data class FlyingBallAnimation(
    val id: Int,
    val ball: Ball,
    val fromTubeIndex: Int,
    val toTubeIndex: Int,
    val toSlotIndex: Int,
    val hiddenBallIds: Set<Int> = setOf(ball.id)
)

data class GameUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val gameMode: GameMode = GameMode.CLASSIC,
    val levelNumber: Int = 1,
    val dailyDateIso: String? = null,
    val levelType: LevelType = LevelType.NORMAL,
    val tubes: List<Tube> = emptyList(),
    val selectedTubeIndex: Int? = null,
    val flyingBall: FlyingBallAnimation? = null,
    val moveHistory: List<MoveRecord> = emptyList(),
    val moveCount: Int = 0,
    val extraTubeAdded: Boolean = false,
    val hintMove: HintMove? = null,
    val hintUnavailable: Boolean = false,
    val shakeTubeIndex: Int? = null,
    val shakeTick: Int = 0,
    val isLevelWon: Boolean = false,
    val isStuck: Boolean = false,
    val isNewBestMoves: Boolean = false,
    val dailyWinStreak: Int = 0,
    val newlyUnlockedBallSkin: BallSkin? = null,
    val newlyUnlockedTubeSkin: TubeSkin? = null,
    val preferences: UserPreferences = UserPreferences()
) {
    val canUndo: Boolean
        get() = moveHistory.isNotEmpty() && !isLevelWon

    val canAddExtraTube: Boolean
        get() = !extraTubeAdded && !isLevelWon
}
