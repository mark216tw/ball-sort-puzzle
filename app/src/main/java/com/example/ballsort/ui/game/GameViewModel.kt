package com.example.ballsort.ui.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ballsort.data.UserPreferences
import com.example.ballsort.data.UserPreferencesRepository
import com.example.ballsort.domain.engine.GameEngine
import com.example.ballsort.domain.engine.HintSolver
import com.example.ballsort.domain.engine.LevelGenerator
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.GameMode
import com.example.ballsort.domain.model.SavedBoardState
import com.example.ballsort.domain.model.ThemeMode
import com.example.ballsort.domain.model.TubeSkin
import com.example.ballsort.util.HapticsHelper
import com.example.ballsort.util.SoundEffect
import com.example.ballsort.util.SoundManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = UserPreferencesRepository(application)
    private val soundManager = SoundManager(application)
    private val hapticsHelper = HapticsHelper(application)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var nextFlightId = 1
    private var nextMoveGroupId = 1
    private var boardRevision = 0
    private var hintJob: Job? = null
    private var loadJob: Job? = null
    private var loadRevision = 0

    private fun invalidatePendingHint() {
        boardRevision++
        hintJob?.cancel()
        hintJob = null
    }

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                soundManager.setEnabled(prefs.soundEnabled)
                hapticsHelper.setEnabled(prefs.hapticsEnabled)
                _uiState.update { it.copy(preferences = prefs) }
            }
        }
        loadInitialLevel()
    }

    fun loadInitialLevel() {
        invalidatePendingHint()
        loadJob?.cancel()
        loadRevision++
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val prefs = preferencesRepository.preferencesFlow.first()
                val savedBoard = preferencesRepository.loadSavedBoardState()
                if (
                    savedBoard != null &&
                    savedBoard.levelNumber == prefs.currentLevel &&
                    !GameEngine.isLevelWon(savedBoard.tubes)
                ) {
                    val maxSavedGroup = savedBoard.moveHistory.maxOfOrNull { it.groupId } ?: 0
                    if (maxSavedGroup >= nextMoveGroupId) {
                        nextMoveGroupId = maxSavedGroup + 1
                    }
                    val levelType = LevelGenerator.determineLevelType(savedBoard.levelNumber)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            gameMode = GameMode.CLASSIC,
                            levelNumber = savedBoard.levelNumber,
                            dailyDateIso = null,
                            levelType = levelType,
                            tubes = savedBoard.tubes,
                            selectedTubeIndex = null,
                            flyingBall = null,
                            moveHistory = savedBoard.moveHistory,
                            moveCount = savedBoard.moveCount,
                            extraTubeAdded = savedBoard.extraTubeAdded,
                            hintMove = null,
                            hintUnavailable = false,
                            shakeTubeIndex = null,
                            isLevelWon = false,
                            isStuck = GameEngine.isDeadlocked(savedBoard.tubes),
                            isNewBestMoves = false,
                            dailyWinStreak = 0,
                            newlyUnlockedBallSkin = null,
                            newlyUnlockedTubeSkin = null,
                            preferences = prefs
                        )
                    }
                } else {
                    loadLevelInternal(prefs.currentLevel, prefs)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Load failed")
                }
            }
        }
    }

    private fun loadLevelInternal(
        levelNumber: Int,
        prefs: UserPreferences = _uiState.value.preferences
    ) {
        invalidatePendingHint()
        loadJob?.cancel()
        val revision = ++loadRevision
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                preferences = prefs
            )
        }
        loadJob = viewModelScope.launch {
            try {
                val config = withContext(Dispatchers.Default) {
                    LevelGenerator.generate(levelNumber)
                }
                if (revision != loadRevision) return@launch
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = null,
                        gameMode = GameMode.CLASSIC,
                        levelNumber = config.levelNumber,
                        dailyDateIso = null,
                        levelType = config.levelType,
                        tubes = config.tubes,
                        selectedTubeIndex = null,
                        flyingBall = null,
                        moveHistory = emptyList(),
                        moveCount = 0,
                        extraTubeAdded = false,
                        hintMove = null,
                        hintUnavailable = false,
                        shakeTubeIndex = null,
                        isLevelWon = false,
                        isStuck = false,
                        isNewBestMoves = false,
                        dailyWinStreak = 0,
                        newlyUnlockedBallSkin = null,
                        newlyUnlockedTubeSkin = null,
                        preferences = prefs
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (revision == loadRevision) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Load failed"
                        )
                    }
                }
            }
        }
    }

    fun selectLevel(levelNumber: Int) {
        val prefs = _uiState.value.preferences
        val clamped = levelNumber.coerceIn(1, prefs.highestLevel)
        hapticsHelper.lightTap()
        loadLevelInternal(clamped)
        viewModelScope.launch {
            preferencesRepository.setCurrentLevel(clamped)
            preferencesRepository.clearSavedBoardState()
        }
    }

    fun startDailyChallenge(
        date: LocalDate = LocalDate.now(),
        forceRestart: Boolean = false
    ) {
        invalidatePendingHint()
        hapticsHelper.lightTap()
        loadJob?.cancel()
        val revision = ++loadRevision
        val dateIso = date.toString()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        loadJob = viewModelScope.launch {
            try {
                val savedDaily = if (forceRestart) {
                    preferencesRepository.clearSavedDailyBoardState()
                    null
                } else {
                    preferencesRepository.loadSavedDailyBoardState(dateIso)
                }
                if (revision != loadRevision) return@launch
                if (savedDaily != null && !GameEngine.isLevelWon(savedDaily.tubes)) {
                    val maxSavedGroup = savedDaily.moveHistory.maxOfOrNull { it.groupId } ?: 0
                    if (maxSavedGroup >= nextMoveGroupId) {
                        nextMoveGroupId = maxSavedGroup + 1
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            gameMode = GameMode.DAILY,
                            levelNumber = 0,
                            dailyDateIso = dateIso,
                            levelType = com.example.ballsort.domain.model.LevelType.DAILY,
                            tubes = savedDaily.tubes,
                            selectedTubeIndex = null,
                            flyingBall = null,
                            moveHistory = savedDaily.moveHistory,
                            moveCount = savedDaily.moveCount,
                            extraTubeAdded = savedDaily.extraTubeAdded,
                            hintMove = null,
                            hintUnavailable = false,
                            shakeTubeIndex = null,
                            isLevelWon = false,
                            isStuck = GameEngine.isDeadlocked(savedDaily.tubes),
                            isNewBestMoves = false,
                            dailyWinStreak = it.preferences.dailyStreak,
                            newlyUnlockedBallSkin = null,
                            newlyUnlockedTubeSkin = null
                        )
                    }
                } else {
                    val config = withContext(Dispatchers.Default) {
                        LevelGenerator.generateDaily(date)
                    }
                    if (revision != loadRevision) return@launch
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = null,
                            gameMode = GameMode.DAILY,
                            levelNumber = 0,
                            dailyDateIso = config.dailyDateIso,
                            levelType = config.levelType,
                            tubes = config.tubes,
                            selectedTubeIndex = null,
                            flyingBall = null,
                            moveHistory = emptyList(),
                            moveCount = 0,
                            extraTubeAdded = false,
                            hintMove = null,
                            hintUnavailable = false,
                            shakeTubeIndex = null,
                            isLevelWon = false,
                            isStuck = false,
                            isNewBestMoves = false,
                            dailyWinStreak = it.preferences.dailyStreak,
                            newlyUnlockedBallSkin = null,
                            newlyUnlockedTubeSkin = null
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (revision == loadRevision) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.localizedMessage ?: "Load failed"
                        )
                    }
                }
            }
        }
    }

    fun exitDailyChallenge() {
        hapticsHelper.lightTap()
        loadInitialLevel()
    }

    fun onTubeClicked(index: Int) {
        val state = _uiState.value
        if (state.isLoading || state.isLevelWon) return
        if (index !in state.tubes.indices) return

        val selected = state.selectedTubeIndex
        if (selected == null) {
            val clickedTube = state.tubes[index]
            if (clickedTube.isEmpty || clickedTube.isSolved) {
                triggerInvalidShake(index)
                return
            }
            soundManager.play(SoundEffect.PICK)
            hapticsHelper.lightTap()
            _uiState.update {
                it.copy(
                    selectedTubeIndex = index,
                    flyingBall = null,
                    hintUnavailable = false
                )
            }
            return
        }

        if (selected == index) {
            hapticsHelper.lightTap()
            _uiState.update { it.copy(selectedTubeIndex = null) }
            return
        }

        val groupId = nextMoveGroupId++
        val moveResult = GameEngine.applyMoveBatch(
            tubes = state.tubes,
            fromIndex = selected,
            toIndex = index,
            moveAllContiguous = state.preferences.autoMultiMove,
            groupId = groupId
        )
        if (moveResult == null) {
            val clickedTube = state.tubes[index]
            if (!clickedTube.isEmpty && !clickedTube.isSolved) {
                soundManager.play(SoundEffect.PICK)
                hapticsHelper.lightTap()
                _uiState.update {
                    it.copy(
                        selectedTubeIndex = index,
                        flyingBall = null,
                        hintUnavailable = false
                    )
                }
            } else {
                triggerInvalidShake(index)
            }
            return
        }

        invalidatePendingHint()
        val (newTubes, records) = moveResult
        val lastMovedBall = records.last().movedBall
        val hiddenIds = records.map { it.movedBall.id }.toSet()
        val newMoveCount = state.moveCount + 1
        val targetJustSolved = !state.tubes[index].isSolved && newTubes[index].isSolved
        val won = GameEngine.isLevelWon(newTubes)
        val stuck = GameEngine.isDeadlocked(newTubes)
        val flight = FlyingBallAnimation(
            id = nextFlightId++,
            ball = lastMovedBall,
            fromTubeIndex = selected,
            toTubeIndex = index,
            toSlotIndex = newTubes[index].balls.lastIndex,
            hiddenBallIds = hiddenIds
        )

        if (won) {
            soundManager.play(SoundEffect.LEVEL_WIN)
            hapticsHelper.success()
            if (state.gameMode == GameMode.DAILY) {
                val dateIso = state.dailyDateIso ?: LocalDate.now().toString()
                _uiState.update {
                    it.copy(
                        tubes = newTubes,
                        selectedTubeIndex = null,
                        flyingBall = flight,
                        moveHistory = it.moveHistory + records,
                        moveCount = newMoveCount,
                        hintMove = null,
                        hintUnavailable = false,
                        isLevelWon = true,
                        isStuck = false,
                        isNewBestMoves = false,
                        newlyUnlockedBallSkin = null,
                        newlyUnlockedTubeSkin = null
                    )
                }
                viewModelScope.launch {
                    val streak = preferencesRepository.recordDailyWin(
                        dateIso = dateIso,
                        movesUsed = newMoveCount
                    )
                    _uiState.update { it.copy(dailyWinStreak = streak) }
                }
            } else {
                val prevHighest = state.preferences.highestLevel
                val nextLevel = state.levelNumber + 1
                val newHighest = maxOf(prevHighest, nextLevel)
                val unlockedBall = BallSkin.entries.firstOrNull {
                    !it.isUnlocked(prevHighest) && it.isUnlocked(newHighest)
                }
                val unlockedTube = TubeSkin.entries.firstOrNull {
                    !it.isUnlocked(prevHighest) && it.isUnlocked(newHighest)
                }
                val prevBest = state.preferences.levelBestMoves[state.levelNumber]
                val isNewBest = prevBest == null || newMoveCount < prevBest

                _uiState.update {
                    it.copy(
                        tubes = newTubes,
                        selectedTubeIndex = null,
                        flyingBall = flight,
                        moveHistory = it.moveHistory + records,
                        moveCount = newMoveCount,
                        hintMove = null,
                        hintUnavailable = false,
                        isLevelWon = true,
                        isStuck = false,
                        isNewBestMoves = isNewBest,
                        newlyUnlockedBallSkin = unlockedBall,
                        newlyUnlockedTubeSkin = unlockedTube
                    )
                }

                viewModelScope.launch {
                    preferencesRepository.recordLevelWin(
                        completedLevel = state.levelNumber,
                        movesUsed = newMoveCount
                    )
                }
            }
        } else {
            if (targetJustSolved) {
                soundManager.play(SoundEffect.TUBE_COMPLETE)
                hapticsHelper.success()
            } else {
                soundManager.play(SoundEffect.DROP)
                hapticsHelper.lightTap()
            }

            val updatedHistory = state.moveHistory + records
            _uiState.update {
                it.copy(
                    tubes = newTubes,
                    selectedTubeIndex = null,
                    flyingBall = flight,
                    moveHistory = updatedHistory,
                    moveCount = newMoveCount,
                    hintMove = null,
                    hintUnavailable = false,
                    isStuck = stuck
                )
            }
            persistBoardIfNeeded(
                gameMode = state.gameMode,
                levelNumber = state.levelNumber,
                dailyDateIso = state.dailyDateIso,
                tubes = newTubes,
                moveCount = newMoveCount,
                extraTubeAdded = state.extraTubeAdded,
                moveHistory = updatedHistory
            )
        }
    }

    fun onFlightAnimationFinished(flightId: Int) {
        _uiState.update { state ->
            if (state.flyingBall?.id == flightId) {
                state.copy(flyingBall = null)
            } else {
                state
            }
        }
    }

    private fun triggerInvalidShake(tubeIndex: Int) {
        soundManager.play(SoundEffect.INVALID)
        hapticsHelper.error()
        _uiState.update {
            it.copy(
                selectedTubeIndex = null,
                shakeTubeIndex = tubeIndex,
                shakeTick = it.shakeTick + 1
            )
        }
    }

    fun undo() {
        val state = _uiState.value
        if (!state.canUndo) return
        invalidatePendingHint()
        val (restoredTubes, remainingHistory) = GameEngine.undoLastAction(
            tubes = state.tubes,
            history = state.moveHistory
        )
        soundManager.play(SoundEffect.UNDO)
        hapticsHelper.lightTap()
        _uiState.update {
            it.copy(
                tubes = restoredTubes,
                selectedTubeIndex = null,
                flyingBall = null,
                moveHistory = remainingHistory,
                hintMove = null,
                hintUnavailable = false,
                isStuck = GameEngine.isDeadlocked(restoredTubes)
            )
        }
        persistBoardIfNeeded(
            gameMode = state.gameMode,
            levelNumber = state.levelNumber,
            dailyDateIso = state.dailyDateIso,
            tubes = restoredTubes,
            moveCount = state.moveCount,
            extraTubeAdded = state.extraTubeAdded,
            moveHistory = remainingHistory
        )
    }

    fun restartLevel() {
        invalidatePendingHint()
        hapticsHelper.lightTap()
        val state = _uiState.value
        if (state.gameMode == GameMode.DAILY) {
            val date = state.dailyDateIso?.let {
                try { LocalDate.parse(it) } catch (_: Exception) { LocalDate.now() }
            } ?: LocalDate.now()
            startDailyChallenge(date = date, forceRestart = true)
        } else {
            loadLevelInternal(state.levelNumber)
            viewModelScope.launch {
                preferencesRepository.clearSavedBoardState()
            }
        }
    }

    fun addExtraTube() {
        val state = _uiState.value
        if (!state.canAddExtraTube) return
        invalidatePendingHint()
        val expanded = GameEngine.addExtraTube(state.tubes)
        soundManager.play(SoundEffect.PICK)
        hapticsHelper.success()
        _uiState.update {
            it.copy(
                tubes = expanded,
                extraTubeAdded = true,
                selectedTubeIndex = null,
                flyingBall = null,
                hintMove = null,
                hintUnavailable = false,
                isStuck = false
            )
        }
        persistBoardIfNeeded(
            gameMode = state.gameMode,
            levelNumber = state.levelNumber,
            dailyDateIso = state.dailyDateIso,
            tubes = expanded,
            moveCount = state.moveCount,
            extraTubeAdded = true,
            moveHistory = state.moveHistory
        )
    }

    fun requestHint() {
        val state = _uiState.value
        if (state.isLoading || state.isLevelWon) return
        hintJob?.cancel()
        val requestRevision = boardRevision
        val snapshotTubes = state.tubes
        hintJob = viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                HintSolver.findHint(snapshotTubes)
            }
            if (requestRevision != boardRevision) return@launch
            if (hint != null) {
                soundManager.play(SoundEffect.PICK)
                hapticsHelper.lightTap()
                _uiState.update {
                    it.copy(
                        hintMove = hint,
                        hintUnavailable = false,
                        selectedTubeIndex = hint.fromIndex
                    )
                }
            } else {
                soundManager.play(SoundEffect.INVALID)
                hapticsHelper.error()
                _uiState.update {
                    it.copy(hintMove = null, hintUnavailable = true)
                }
            }
        }
    }

    fun nextLevel() {
        val next = _uiState.value.levelNumber + 1
        loadLevelInternal(next)
        viewModelScope.launch {
            preferencesRepository.setCurrentLevel(next)
            preferencesRepository.clearSavedBoardState()
        }
    }

    fun replayCurrentLevel() {
        restartLevel()
    }

    private fun persistBoardIfNeeded(
        gameMode: GameMode,
        levelNumber: Int,
        dailyDateIso: String?,
        tubes: List<com.example.ballsort.domain.model.Tube>,
        moveCount: Int,
        extraTubeAdded: Boolean,
        moveHistory: List<com.example.ballsort.domain.model.MoveRecord>
    ) {
        viewModelScope.launch {
            val isFreshBoard = moveCount == 0 && !extraTubeAdded && moveHistory.isEmpty()
            if (gameMode == GameMode.DAILY) {
                val dateIso = dailyDateIso ?: return@launch
                if (isFreshBoard) {
                    preferencesRepository.clearSavedDailyBoardState()
                } else {
                    preferencesRepository.saveDailyBoardState(
                        SavedBoardState(
                            levelNumber = 0,
                            tubes = tubes,
                            moveCount = moveCount,
                            extraTubeAdded = extraTubeAdded,
                            moveHistory = moveHistory,
                            dailyDateIso = dateIso
                        )
                    )
                }
            } else {
                if (isFreshBoard) {
                    preferencesRepository.clearSavedBoardState()
                } else {
                    preferencesRepository.saveBoardState(
                        SavedBoardState(
                            levelNumber = levelNumber,
                            tubes = tubes,
                            moveCount = moveCount,
                            extraTubeAdded = extraTubeAdded,
                            moveHistory = moveHistory
                        )
                    )
                }
            }
        }
    }

    // Settings & Skins updates
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDynamicColor(enabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setColorblindMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setColorblindMode(enabled) }
    }

    fun setAutoMultiMove(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoMultiMove(enabled) }
    }

    fun setBallSkin(skin: BallSkin) {
        if (!skin.isUnlocked(_uiState.value.preferences.highestLevel)) return
        hapticsHelper.lightTap()
        viewModelScope.launch { preferencesRepository.setBallSkin(skin) }
    }

    fun setTubeSkin(skin: TubeSkin) {
        if (!skin.isUnlocked(_uiState.value.preferences.highestLevel)) return
        hapticsHelper.lightTap()
        viewModelScope.launch { preferencesRepository.setTubeSkin(skin) }
    }

    fun setTutorialSeen() {
        if (_uiState.value.preferences.hasSeenTutorial) return
        viewModelScope.launch { preferencesRepository.setTutorialSeen(true) }
    }

    fun resetProgress() {
        viewModelScope.launch {
            preferencesRepository.resetProgress()
            loadInitialLevel()
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundManager.release()
    }
}
