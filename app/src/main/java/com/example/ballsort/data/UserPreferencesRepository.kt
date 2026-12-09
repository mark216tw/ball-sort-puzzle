package com.example.ballsort.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.SavedBoardState
import com.example.ballsort.domain.model.ThemeMode
import com.example.ballsort.domain.model.TubeSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ball_sort_prefs"
)

data class UserPreferences(
    val currentLevel: Int = 1,
    val highestLevel: Int = 1,
    val totalWins: Int = 0,
    val totalMoves: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val colorblindMode: Boolean = false,
    val autoMultiMove: Boolean = true,
    val hasSeenTutorial: Boolean = false,
    val ballSkin: BallSkin = BallSkin.CLASSIC,
    val tubeSkin: TubeSkin = TubeSkin.GLASS,
    val levelBestMoves: Map<Int, Int> = emptyMap(),
    val dailyCompletedDates: Set<String> = emptySet(),
    val dailyStreak: Int = 0,
    val bestDailyStreak: Int = 0,
    val lastDailyCompletedDate: String? = null
)

class UserPreferencesRepository(context: Context) {

    private val dataStore = context.applicationContext.userPreferencesDataStore

    private object Keys {
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val TOTAL_MOVES = intPreferencesKey("total_moves")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val COLORBLIND_MODE = booleanPreferencesKey("colorblind_mode")
        val AUTO_MULTI_MOVE = booleanPreferencesKey("auto_multi_move")
        val HAS_SEEN_TUTORIAL = booleanPreferencesKey("has_seen_tutorial")
        val BALL_SKIN = stringPreferencesKey("ball_skin")
        val TUBE_SKIN = stringPreferencesKey("tube_skin")
        val LEVEL_BEST_MOVES = stringPreferencesKey("level_best_moves")
        val SAVED_BOARD_STATE = stringPreferencesKey("saved_board_state")
        val SAVED_DAILY_BOARD_STATE = stringPreferencesKey("saved_daily_board_state")
        val DAILY_COMPLETED_DATES = stringPreferencesKey("daily_completed_dates")
        val DAILY_STREAK = intPreferencesKey("daily_streak")
        val BEST_DAILY_STREAK = intPreferencesKey("best_daily_streak")
        val LAST_DAILY_DATE = stringPreferencesKey("last_daily_date")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val highestLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceAtLeast(1)
            val savedBallSkin = prefs[Keys.BALL_SKIN]
                ?.let { name -> BallSkin.entries.firstOrNull { it.name == name } }
                ?.takeIf { it.isUnlocked(highestLevel) }
                ?: BallSkin.CLASSIC
            val savedTubeSkin = prefs[Keys.TUBE_SKIN]
                ?.let { name -> TubeSkin.entries.firstOrNull { it.name == name } }
                ?.takeIf { it.isUnlocked(highestLevel) }
                ?: TubeSkin.GLASS
            val lastDailyDate = prefs[Keys.LAST_DAILY_DATE]?.takeIf { it.isNotBlank() }
            val rawDailyStreak = (prefs[Keys.DAILY_STREAK] ?: 0).coerceAtLeast(0)

            UserPreferences(
                currentLevel = (prefs[Keys.CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
                highestLevel = highestLevel,
                totalWins = (prefs[Keys.TOTAL_WINS] ?: 0).coerceAtLeast(0),
                totalMoves = (prefs[Keys.TOTAL_MOVES] ?: 0).coerceAtLeast(0),
                themeMode = prefs[Keys.THEME_MODE]
                    ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                    ?: ThemeMode.SYSTEM,
                dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: true,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                colorblindMode = prefs[Keys.COLORBLIND_MODE] ?: false,
                autoMultiMove = prefs[Keys.AUTO_MULTI_MOVE] ?: true,
                hasSeenTutorial = prefs[Keys.HAS_SEEN_TUTORIAL] ?: false,
                ballSkin = savedBallSkin,
                tubeSkin = savedTubeSkin,
                levelBestMoves = BoardStateCodec.decodeBestMoves(prefs[Keys.LEVEL_BEST_MOVES]),
                dailyCompletedDates = BoardStateCodec.decodeDateSet(prefs[Keys.DAILY_COMPLETED_DATES]),
                dailyStreak = effectiveDailyStreak(rawDailyStreak, lastDailyDate),
                bestDailyStreak = (prefs[Keys.BEST_DAILY_STREAK] ?: 0).coerceAtLeast(0),
                lastDailyCompletedDate = lastDailyDate
            )
        }

    suspend fun loadSavedBoardState(): SavedBoardState? {
        val prefs = dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()
        return BoardStateCodec.decodeBoardState(prefs[Keys.SAVED_BOARD_STATE])
    }

    suspend fun saveBoardState(state: SavedBoardState) {
        dataStore.edit { prefs ->
            prefs[Keys.SAVED_BOARD_STATE] = BoardStateCodec.encodeBoardState(state)
        }
    }

    suspend fun clearSavedBoardState() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_BOARD_STATE)
        }
    }

    suspend fun loadSavedDailyBoardState(dateIso: String): SavedBoardState? {
        val prefs = dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .first()
        val decoded = BoardStateCodec.decodeBoardState(prefs[Keys.SAVED_DAILY_BOARD_STATE])
        return decoded?.takeIf { it.dailyDateIso == dateIso }
    }

    suspend fun saveDailyBoardState(state: SavedBoardState) {
        dataStore.edit { prefs ->
            prefs[Keys.SAVED_DAILY_BOARD_STATE] = BoardStateCodec.encodeBoardState(state)
        }
    }

    suspend fun clearSavedDailyBoardState() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SAVED_DAILY_BOARD_STATE)
        }
    }

    suspend fun recordLevelWin(completedLevel: Int, movesUsed: Int) {
        dataStore.edit { prefs ->
            val nextLevel = completedLevel + 1
            val prevHighest = prefs[Keys.HIGHEST_LEVEL] ?: 1
            prefs[Keys.CURRENT_LEVEL] = nextLevel
            prefs[Keys.HIGHEST_LEVEL] = maxOf(prevHighest, nextLevel)
            prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            prefs[Keys.TOTAL_MOVES] = (prefs[Keys.TOTAL_MOVES] ?: 0) + movesUsed

            val bestMap = BoardStateCodec.decodeBestMoves(prefs[Keys.LEVEL_BEST_MOVES]).toMutableMap()
            val previousBest = bestMap[completedLevel]
            if (previousBest == null || movesUsed < previousBest) {
                bestMap[completedLevel] = movesUsed
                prefs[Keys.LEVEL_BEST_MOVES] = BoardStateCodec.encodeBestMoves(bestMap)
            }
            prefs.remove(Keys.SAVED_BOARD_STATE)
        }
    }

    suspend fun recordDailyWin(dateIso: String, movesUsed: Int): Int {
        var resultingStreak = 1
        dataStore.edit { prefs ->
            val completedDates = BoardStateCodec
                .decodeDateSet(prefs[Keys.DAILY_COMPLETED_DATES])
                .toMutableSet()
            val alreadyCompleted = dateIso in completedDates
            completedDates.add(dateIso)

            val prevStreak = (prefs[Keys.DAILY_STREAK] ?: 0).coerceAtLeast(0)
            val prevBest = (prefs[Keys.BEST_DAILY_STREAK] ?: 0).coerceAtLeast(0)
            val lastDateRaw = prefs[Keys.LAST_DAILY_DATE]

            resultingStreak = calculateNextDailyStreak(
                dateIso = dateIso,
                alreadyCompleted = alreadyCompleted,
                prevStreak = prevStreak,
                lastCompletedDateIso = lastDateRaw
            )

            prefs[Keys.DAILY_COMPLETED_DATES] = BoardStateCodec.encodeDateSet(completedDates)
            prefs[Keys.DAILY_STREAK] = resultingStreak
            prefs[Keys.BEST_DAILY_STREAK] = maxOf(prevBest, resultingStreak)
            if (!alreadyCompleted) {
                prefs[Keys.LAST_DAILY_DATE] = dateIso
                prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
                prefs[Keys.TOTAL_MOVES] = (prefs[Keys.TOTAL_MOVES] ?: 0) + movesUsed
            }
            prefs.remove(Keys.SAVED_DAILY_BOARD_STATE)
        }
        return resultingStreak
    }

    suspend fun setCurrentLevel(level: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = level.coerceAtLeast(1)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.SOUND_ENABLED] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setColorblindMode(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.COLORBLIND_MODE] = enabled
        }
    }

    suspend fun setAutoMultiMove(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_MULTI_MOVE] = enabled
        }
    }

    suspend fun setTutorialSeen(seen: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_SEEN_TUTORIAL] = seen
        }
    }

    suspend fun setBallSkin(skin: BallSkin) {
        dataStore.edit { prefs ->
            prefs[Keys.BALL_SKIN] = skin.name
        }
    }

    suspend fun setTubeSkin(skin: TubeSkin) {
        dataStore.edit { prefs ->
            prefs[Keys.TUBE_SKIN] = skin.name
        }
    }

    suspend fun resetProgress() {
        dataStore.edit { prefs ->
            prefs[Keys.CURRENT_LEVEL] = 1
            prefs[Keys.HIGHEST_LEVEL] = 1
            prefs[Keys.TOTAL_WINS] = 0
            prefs[Keys.TOTAL_MOVES] = 0
            prefs[Keys.BALL_SKIN] = BallSkin.CLASSIC.name
            prefs[Keys.TUBE_SKIN] = TubeSkin.GLASS.name
            prefs.remove(Keys.LEVEL_BEST_MOVES)
            prefs.remove(Keys.SAVED_BOARD_STATE)
            prefs.remove(Keys.SAVED_DAILY_BOARD_STATE)
            prefs.remove(Keys.DAILY_COMPLETED_DATES)
            prefs.remove(Keys.DAILY_STREAK)
            prefs.remove(Keys.BEST_DAILY_STREAK)
            prefs.remove(Keys.LAST_DAILY_DATE)
        }
    }

    companion object {
        fun effectiveDailyStreak(
            streak: Int,
            lastCompletedDateIso: String?,
            today: LocalDate = LocalDate.now()
        ): Int {
            if (streak <= 0 || lastCompletedDateIso == null) return 0
            val lastDate = try {
                LocalDate.parse(lastCompletedDateIso)
            } catch (_: Exception) {
                return 0
            }
            return if (lastDate >= today.minusDays(1)) streak else 0
        }

        fun calculateNextDailyStreak(
            dateIso: String,
            alreadyCompleted: Boolean,
            prevStreak: Int,
            lastCompletedDateIso: String?
        ): Int {
            if (alreadyCompleted) {
                return maxOf(prevStreak, 1)
            }
            val isConsecutive = try {
                lastCompletedDateIso != null &&
                    LocalDate.parse(lastCompletedDateIso).plusDays(1) == LocalDate.parse(dateIso)
            } catch (_: Exception) {
                false
            }
            return if (isConsecutive) prevStreak + 1 else 1
        }
    }
}
