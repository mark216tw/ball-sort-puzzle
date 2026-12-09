package com.example.ballsort.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ballsort.ui.about.AboutScreen
import com.example.ballsort.ui.achievements.AchievementsScreen
import com.example.ballsort.ui.game.GameScreen
import com.example.ballsort.ui.game.GameViewModel
import com.example.ballsort.ui.levels.LevelSelectScreen
import com.example.ballsort.ui.settings.SettingsScreen
import com.example.ballsort.ui.skins.SkinsScreen
import com.example.ballsort.ui.theme.BallSortTheme

private object Routes {
    const val GAME = "game"
    const val LEVELS = "levels"
    const val SKINS = "skins"
    const val SETTINGS = "settings"
    const val ACHIEVEMENTS = "achievements"
    const val ABOUT = "about"
}

@Composable
fun BallSortApp(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    BallSortTheme(
        themeMode = uiState.preferences.themeMode,
        dynamicColor = uiState.preferences.dynamicColor
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.GAME
        ) {
            composable(Routes.GAME) {
                GameScreen(
                    uiState = uiState,
                    onTubeClicked = viewModel::onTubeClicked,
                    onFlightAnimationFinished = viewModel::onFlightAnimationFinished,
                    onUndo = viewModel::undo,
                    onRestart = viewModel::restartLevel,
                    onHint = viewModel::requestHint,
                    onAddExtraTube = viewModel::addExtraTube,
                    onNextLevel = viewModel::nextLevel,
                    onReplayLevel = viewModel::replayCurrentLevel,
                    onRetryLoad = viewModel::loadInitialLevel,
                    onOpenLevels = { navController.navigate(Routes.LEVELS) },
                    onStartDaily = { viewModel.startDailyChallenge() },
                    onExitDaily = viewModel::exitDailyChallenge,
                    onOpenSkins = { navController.navigate(Routes.SKINS) },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onTutorialDismiss = viewModel::setTutorialSeen
                )
            }

            composable(Routes.LEVELS) {
                LevelSelectScreen(
                    preferences = uiState.preferences,
                    currentLevel = uiState.preferences.currentLevel,
                    onSelectLevel = { level ->
                        viewModel.selectLevel(level)
                        navController.popBackStack()
                    },
                    onStartDaily = {
                        viewModel.startDailyChallenge()
                        navController.popBackStack()
                    },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SKINS) {
                SkinsScreen(
                    preferences = uiState.preferences,
                    onSelectBallSkin = viewModel::setBallSkin,
                    onSelectTubeSkin = viewModel::setTubeSkin,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    preferences = uiState.preferences,
                    onThemeModeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onColorblindModeChange = viewModel::setColorblindMode,
                    onAutoMultiMoveChange = viewModel::setAutoMultiMove,
                    onSoundEnabledChange = viewModel::setSoundEnabled,
                    onHapticsEnabledChange = viewModel::setHapticsEnabled,
                    onResetProgress = viewModel::resetProgress,
                    onOpenAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ACHIEVEMENTS) {
                AchievementsScreen(
                    preferences = uiState.preferences,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
