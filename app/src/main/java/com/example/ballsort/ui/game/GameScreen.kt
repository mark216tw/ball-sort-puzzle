package com.example.ballsort.ui.game

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.domain.engine.LevelGenerator
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.GameMode
import com.example.ballsort.domain.model.LevelType
import com.example.ballsort.domain.model.TUBE_CAPACITY
import com.example.ballsort.domain.model.TubeSkin
import com.example.ballsort.ui.game.components.BallView
import com.example.ballsort.ui.game.components.CelebrationOverlay
import com.example.ballsort.ui.game.components.TubeView
import com.example.ballsort.ui.theme.BadgeChallengeColor
import com.example.ballsort.ui.theme.BadgeDailyColor
import com.example.ballsort.ui.theme.BadgeMysteryColor
import com.example.ballsort.ui.theme.BallSortTheme
import com.example.ballsort.ui.theme.BallSymbolLight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private data class TubeBounds(
    val topLeftInRoot: Offset,
    val size: IntSize
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: GameUiState,
    onTubeClicked: (Int) -> Unit,
    onFlightAnimationFinished: (Int) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onAddExtraTube: () -> Unit,
    onNextLevel: () -> Unit,
    onReplayLevel: () -> Unit,
    onRetryLoad: () -> Unit,
    onOpenLevels: () -> Unit,
    onStartDaily: () -> Unit,
    onExitDaily: () -> Unit,
    onOpenSkins: () -> Unit,
    onOpenSettings: () -> Unit,
    onTutorialDismiss: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val exitPromptText = stringResource(R.string.exit_back_prompt)
    var lastBackPressMs by remember { mutableLongStateOf(0L) }
    var showRestartConfirmDialog by remember { mutableStateOf(false) }
    var showWinDialog by remember { mutableStateOf(false) }
    var tutorialStep by remember { mutableStateOf(0) }

    val todayIso = remember { LocalDate.now().toString() }
    val isDailyPending = todayIso !in uiState.preferences.dailyCompletedDates

    LaunchedEffect(uiState.isLevelWon, uiState.flyingBall == null) {
        if (uiState.isLevelWon && uiState.flyingBall == null) {
            delay(320)
            showWinDialog = true
        } else if (!uiState.isLevelWon) {
            showWinDialog = false
        }
    }

    val handleRestartRequest: () -> Unit = {
        if (uiState.moveCount > 0 || uiState.extraTubeAdded) {
            showRestartConfirmDialog = true
        } else {
            onRestart()
        }
    }

    BackHandler {
        when {
            uiState.gameMode == GameMode.DAILY -> onExitDaily()
            uiState.selectedTubeIndex != null -> onTubeClicked(uiState.selectedTubeIndex)
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs <= 2_000L) {
                    (context as? Activity)?.finish()
                } else {
                    lastBackPressMs = now
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            message = exitPromptText,
                            duration = SnackbarDuration.Short
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (uiState.gameMode == GameMode.DAILY) {
                        IconButton(onClick = onExitDaily) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            if (uiState.gameMode == GameMode.DAILY) {
                                Text(
                                    text = stringResource(R.string.daily_title),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = stringResource(
                                        R.string.daily_subtitle,
                                        uiState.dailyDateIso.orEmpty(),
                                        uiState.moveCount
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.level_title, uiState.levelNumber),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = stringResource(R.string.moves_count, uiState.moveCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (uiState.levelType != LevelType.NORMAL) {
                            LevelTypeBadge(levelType = uiState.levelType)
                        }
                    }
                },
                actions = {
                    if (uiState.gameMode == GameMode.CLASSIC) {
                        IconButton(onClick = onOpenLevels) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = stringResource(R.string.cd_levels)
                            )
                        }
                        IconButton(onClick = onStartDaily) {
                            BadgedBox(
                                badge = {
                                    if (isDailyPending) {
                                        Badge()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = stringResource(
                                        if (isDailyPending) R.string.cd_daily_pending
                                        else R.string.cd_daily
                                    )
                                )
                            }
                        }
                    }
                    IconButton(onClick = onOpenSkins) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = stringResource(R.string.cd_skins)
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_settings)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = stringResource(R.string.state_loading),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                uiState.errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.state_error),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Button(onClick = onRetryLoad) {
                            Text(text = stringResource(R.string.action_retry))
                        }
                    }
                }

                else -> {
                    GameBoardContent(
                        uiState = uiState,
                        onTubeClicked = onTubeClicked,
                        onFlightAnimationFinished = onFlightAnimationFinished,
                        onUndo = onUndo,
                        onRestart = handleRestartRequest,
                        onHint = onHint,
                        onAddExtraTube = onAddExtraTube
                    )
                }
            }

            CelebrationOverlay(visible = uiState.isLevelWon)

            if (showWinDialog && uiState.isLevelWon) {
                WinDialog(
                    uiState = uiState,
                    onNextLevel = onNextLevel,
                    onExitDaily = onExitDaily,
                    onReplayLevel = onReplayLevel
                )
            }

            if (
                !uiState.preferences.hasSeenTutorial &&
                !uiState.isLoading &&
                uiState.errorMessage == null &&
                !uiState.isLevelWon
            ) {
                TutorialDialog(
                    step = tutorialStep,
                    onStepChange = { tutorialStep = it },
                    onFinish = onTutorialDismiss
                )
            }

            if (showRestartConfirmDialog) {
                AlertDialog(
                    onDismissRequest = { showRestartConfirmDialog = false },
                    title = { Text(text = stringResource(R.string.restart_dialog_title)) },
                    text = { Text(text = stringResource(R.string.restart_dialog_message)) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showRestartConfirmDialog = false
                                onRestart()
                            }
                        ) {
                            Text(text = stringResource(R.string.action_confirm_restart))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showRestartConfirmDialog = false }) {
                            Text(text = stringResource(R.string.action_cancel))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LevelTypeBadge(levelType: LevelType) {
    val (labelRes, containerColor) = when (levelType) {
        LevelType.MYSTERY -> R.string.level_badge_mystery to BadgeMysteryColor
        LevelType.CHALLENGE -> R.string.level_badge_challenge to BadgeChallengeColor
        LevelType.DAILY -> R.string.level_badge_daily to BadgeDailyColor
        LevelType.NORMAL -> return
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            color = BallSymbolLight,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun GameBoardContent(
    uiState: GameUiState,
    onTubeClicked: (Int) -> Unit,
    onFlightAnimationFinished: (Int) -> Unit,
    onUndo: () -> Unit,
    onRestart: () -> Unit,
    onHint: () -> Unit,
    onAddExtraTube: () -> Unit
) {
    val tubeBoundsMap = remember { mutableStateMapOf<Int, TubeBounds>() }
    var boardOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    val totalTubes = uiState.tubes.size
    val rows = splitIntoRows(totalTubes)
    val maxPerRow = rows.maxOfOrNull { it.size } ?: 1
    var activeBallSize by remember { mutableStateOf(36.dp) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                boardOriginInRoot = coords.positionInRoot()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Optional special level banner or hint/stuck status
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (uiState.levelType) {
                    LevelType.MYSTERY -> InfoBanner(text = stringResource(R.string.level_hint_mystery))
                    LevelType.CHALLENGE -> InfoBanner(text = stringResource(R.string.level_hint_challenge))
                    LevelType.DAILY -> InfoBanner(text = stringResource(R.string.level_hint_daily))
                    LevelType.NORMAL -> Unit
                }

                val hint = uiState.hintMove
                if (hint != null) {
                    InfoBanner(
                        text = stringResource(
                            R.string.hint_suggested,
                            hint.fromIndex + 1,
                            hint.toIndex + 1
                        )
                    )
                } else if (uiState.hintUnavailable) {
                    InfoBanner(text = stringResource(R.string.hint_no_move))
                } else if (uiState.isStuck) {
                    StuckRecoveryCard(
                        canUndo = uiState.canUndo,
                        canAddExtraTube = uiState.canAddExtraTube,
                        onUndo = onUndo,
                        onAddExtraTube = onAddExtraTube,
                        onRestart = onRestart
                    )
                }
            }

            // Adaptive tube grid sized from actual viewport bounds
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val horizontalSpacing = 8.dp
                val verticalSpacing = 12.dp
                val rowCount = rows.size.coerceAtLeast(1)
                val maxTubeFromWidth = (
                    (maxWidth - horizontalSpacing * (maxPerRow - 1)) / maxPerRow
                    )
                val maxBallFromWidth = maxTubeFromWidth - 16.dp
                // totalTubeHeight = ballSize * (TUBE_CAPACITY + 1) + 4.dp * (TUBE_CAPACITY + 1) + 24.dp
                val fixedTubeHeightPerRow = (4.dp * (TUBE_CAPACITY + 1)) + 24.dp
                val availableHeightPerRow =
                    (maxHeight - verticalSpacing * (rowCount - 1)) / rowCount
                val maxBallFromHeight =
                    (availableHeightPerRow - fixedTubeHeightPerRow) / (TUBE_CAPACITY + 1)
                val computedBallSize = minOf(maxBallFromWidth, maxBallFromHeight)
                    .coerceIn(22.dp, 44.dp)
                activeBallSize = computedBallSize
                val enforceMinimumTouchSize = maxTubeFromWidth >= 48.dp &&
                    computedBallSize + 16.dp < 48.dp

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(verticalSpacing, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (rowIndices in rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(
                                horizontalSpacing,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            for (tubeIndex in rowIndices) {
                                val tube = uiState.tubes[tubeIndex]
                                val isHinted = uiState.hintMove?.let {
                                    it.fromIndex == tubeIndex || it.toIndex == tubeIndex
                                } ?: false
                                val shakeTrigger = if (uiState.shakeTubeIndex == tubeIndex) {
                                    uiState.shakeTick
                                } else {
                                    0
                                }
                                val hiddenBallIds = uiState.flyingBall
                                    ?.takeIf { it.toTubeIndex == tubeIndex }
                                    ?.hiddenBallIds
                                    ?: emptySet()

                                TubeView(
                                    tube = tube,
                                    tubeDisplayIndex = tubeIndex + 1,
                                    isSelected = uiState.selectedTubeIndex == tubeIndex,
                                    isHintHighlighted = isHinted,
                                    shakeTrigger = shakeTrigger,
                                    ballSkin = uiState.preferences.ballSkin,
                                    tubeSkin = uiState.preferences.tubeSkin,
                                    colorblindMode = uiState.preferences.colorblindMode,
                                    ballSize = computedBallSize,
                                    hiddenBallIds = hiddenBallIds,
                                    enforceMinimumTouchSize = enforceMinimumTouchSize,
                                    onClick = { onTubeClicked(tubeIndex) },
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        tubeBoundsMap[tubeIndex] = TubeBounds(
                                            topLeftInRoot = coords.positionInRoot(),
                                            size = coords.size
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom action bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(12.dp),
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActionButton(
                        icon = Icons.AutoMirrored.Filled.Undo,
                        label = stringResource(R.string.action_undo),
                        enabled = uiState.canUndo,
                        onClick = onUndo
                    )
                    ActionButton(
                        icon = Icons.Default.Refresh,
                        label = stringResource(R.string.action_restart),
                        enabled = !uiState.isLevelWon,
                        onClick = onRestart
                    )
                    ActionButton(
                        icon = Icons.Default.Lightbulb,
                        label = stringResource(R.string.action_hint),
                        enabled = !uiState.isLevelWon,
                        onClick = onHint
                    )
                    ActionButton(
                        icon = Icons.Default.Add,
                        label = stringResource(
                            if (uiState.extraTubeAdded) R.string.action_add_tube_used
                            else R.string.action_add_tube
                        ),
                        enabled = uiState.canAddExtraTube,
                        onClick = onAddExtraTube
                    )
                }
            }
        }

        // Cross-tube parabolic flying ball overlay
        val flight = uiState.flyingBall
        if (flight != null) {
            FlyingBallOverlay(
                flight = flight,
                boardOriginInRoot = boardOriginInRoot,
                fromBounds = tubeBoundsMap[flight.fromTubeIndex],
                toBounds = tubeBoundsMap[flight.toTubeIndex],
                ballSize = activeBallSize,
                ballSkin = uiState.preferences.ballSkin,
                colorblindMode = uiState.preferences.colorblindMode,
                onFinished = { onFlightAnimationFinished(flight.id) }
            )
        }
    }
}

@Composable
private fun FlyingBallOverlay(
    flight: FlyingBallAnimation,
    boardOriginInRoot: Offset,
    fromBounds: TubeBounds?,
    toBounds: TubeBounds?,
    ballSize: Dp,
    ballSkin: BallSkin,
    colorblindMode: Boolean,
    onFinished: () -> Unit
) {
    if (fromBounds == null || toBounds == null) {
        LaunchedEffect(flight.id) {
            onFinished()
        }
        return
    }

    val density = LocalDensity.current
    val ballSizePx = with(density) { ballSize.toPx() }
    val ballSpacingPx = with(density) { 4.dp.toPx() }
    val bottomPaddingPx = with(density) { 8.dp.toPx() }
    val rimOffsetPx = with(density) { 4.dp.toPx() }
    val arcLiftPx = with(density) { 44.dp.toPx() }

    val fromTopLeft = fromBounds.topLeftInRoot - boardOriginInRoot
    val toTopLeft = toBounds.topLeftInRoot - boardOriginInRoot

    val startX = fromTopLeft.x + (fromBounds.size.width - ballSizePx) / 2f
    val startY = fromTopLeft.y + rimOffsetPx

    val rimX = toTopLeft.x + (toBounds.size.width - ballSizePx) / 2f
    val rimY = toTopLeft.y + rimOffsetPx

    val slotHeight = ballSizePx + ballSpacingPx
    val endY = toTopLeft.y + toBounds.size.height - bottomPaddingPx -
        (ballSpacingPx / 2f) - ballSizePx - (flight.toSlotIndex * slotHeight)

    val controlX = (startX + rimX) / 2f
    val controlY = minOf(startY, rimY) - arcLiftPx

    val arcProgress = remember(flight.id) { Animatable(0f) }
    val dropProgress = remember(flight.id) { Animatable(0f) }

    LaunchedEffect(flight.id) {
        arcProgress.snapTo(0f)
        dropProgress.snapTo(0f)
        arcProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
        )
        dropProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
        onFinished()
    }

    val currentPos = if (arcProgress.value < 1f) {
        val t = arcProgress.value
        val oneMinusT = 1f - t
        val x = oneMinusT * oneMinusT * startX + 2f * oneMinusT * t * controlX + t * t * rimX
        val y = oneMinusT * oneMinusT * startY + 2f * oneMinusT * t * controlY + t * t * rimY
        Offset(x, y)
    } else {
        val d = dropProgress.value
        val y = rimY + (endY - rimY) * d
        Offset(rimX, y)
    }

    BallView(
        ball = flight.ball,
        skin = ballSkin,
        colorblindMode = colorblindMode,
        size = ballSize,
        modifier = Modifier.offset {
            IntOffset(currentPos.x.roundToInt(), currentPos.y.roundToInt())
        }
    )
}

@Composable
private fun StuckRecoveryCard(
    canUndo: Boolean,
    canAddExtraTube: Boolean,
    onUndo: () -> Unit,
    onAddExtraTube: () -> Unit,
    onRestart: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.stuck_banner_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = stringResource(R.string.stuck_banner_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canUndo) {
                    FilledTonalButton(onClick = onUndo, shape = RoundedCornerShape(12.dp)) {
                        Text(text = stringResource(R.string.action_undo))
                    }
                }
                if (canAddExtraTube) {
                    FilledTonalButton(onClick = onAddExtraTube, shape = RoundedCornerShape(12.dp)) {
                        Text(text = stringResource(R.string.action_add_tube))
                    }
                }
                TextButton(onClick = onRestart) {
                    Text(
                        text = stringResource(R.string.action_restart),
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBanner(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun StarRating(stars: Int) {
    val description = stringResource(R.string.cd_star_rating, stars)
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.semantics { contentDescription = description }
    ) {
        for (index in 1..3) {
            Icon(
                imageVector = if (index <= stars) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = null,
                tint = if (index <= stars) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TutorialDialog(
    step: Int,
    onStepChange: (Int) -> Unit,
    onFinish: () -> Unit
) {
    val steps = listOf(
        R.string.tutorial_step1_title to R.string.tutorial_step1_desc,
        R.string.tutorial_step2_title to R.string.tutorial_step2_desc,
        R.string.tutorial_step3_title to R.string.tutorial_step3_desc
    )
    val safeStep = step.coerceIn(0, steps.lastIndex)
    val (titleRes, descRes) = steps[safeStep]
    val isLastStep = safeStep == steps.lastIndex

    AlertDialog(
        onDismissRequest = onFinish,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = stringResource(R.string.tutorial_title))
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(descRes),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.tutorial_progress, safeStep + 1, steps.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isLastStep) {
                        onFinish()
                    } else {
                        onStepChange(safeStep + 1)
                    }
                }
            ) {
                Text(
                    text = stringResource(
                        if (isLastStep) R.string.tutorial_start else R.string.tutorial_next
                    )
                )
            }
        },
        dismissButton = {
            if (!isLastStep) {
                TextButton(onClick = onFinish) {
                    Text(text = stringResource(R.string.tutorial_skip))
                }
            }
        }
    )
}

@Composable
private fun WinDialog(
    uiState: GameUiState,
    onNextLevel: () -> Unit,
    onExitDaily: () -> Unit,
    onReplayLevel: () -> Unit
) {
    val unlockedSkinName = uiState.newlyUnlockedBallSkin?.let { ballSkinLabel(it) }
        ?: uiState.newlyUnlockedTubeSkin?.let { tubeSkinLabel(it) }

    AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                text = stringResource(
                    if (uiState.gameMode == GameMode.DAILY) R.string.win_daily_title
                    else R.string.win_title
                ),
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (uiState.gameMode != GameMode.DAILY) {
                    val type = LevelGenerator.determineLevelType(uiState.levelNumber)
                    val colorCount = LevelGenerator.determineColorCount(uiState.levelNumber, type)
                    val stars = LevelGenerator.starRating(
                        moveCount = uiState.moveCount,
                        targetMoves = LevelGenerator.targetMoveCount(
                            uiState.levelNumber,
                            type,
                            colorCount
                        )
                    )
                    StarRating(stars = stars)
                }
                if (uiState.gameMode == GameMode.DAILY) {
                    Text(
                        text = stringResource(
                            R.string.win_daily_subtitle,
                            uiState.dailyDateIso.orEmpty(),
                            uiState.moveCount
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (uiState.dailyWinStreak > 0) {
                        Text(
                            text = stringResource(R.string.win_daily_streak, uiState.dailyWinStreak),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                } else {
                    Text(
                        text = stringResource(
                            R.string.win_subtitle,
                            uiState.levelNumber,
                            uiState.moveCount
                        ),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (uiState.isNewBestMoves) {
                        Text(
                            text = stringResource(R.string.win_new_best),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    if (unlockedSkinName != null) {
                        Text(
                            text = stringResource(R.string.win_unlocked_skin, unlockedSkinName),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (uiState.gameMode == GameMode.DAILY) {
                Button(onClick = onExitDaily) {
                    Text(text = stringResource(R.string.win_back_to_classic))
                }
            } else {
                Button(onClick = onNextLevel) {
                    Text(text = stringResource(R.string.win_next_level))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onReplayLevel) {
                Text(text = stringResource(R.string.win_replay))
            }
        }
    )
}

private fun splitIntoRows(count: Int): List<List<Int>> {
    if (count <= 0) return emptyList()
    if (count <= 5) return listOf((0 until count).toList())
    if (count <= 12) {
        val topCount = (count + 1) / 2
        return listOf(
            (0 until topCount).toList(),
            (topCount until count).toList()
        )
    }
    val perRow = (count + 2) / 3
    val row1End = perRow
    val row2End = (perRow * 2).coerceAtMost(count)
    return listOf(
        (0 until row1End).toList(),
        (row1End until row2End).toList(),
        (row2End until count).toList()
    ).filter { it.isNotEmpty() }
}

@Composable
fun ballSkinLabel(skin: BallSkin): String = when (skin) {
    BallSkin.CLASSIC -> stringResource(R.string.ball_skin_classic)
    BallSkin.CANDY -> stringResource(R.string.ball_skin_candy)
    BallSkin.GEM -> stringResource(R.string.ball_skin_gem)
    BallSkin.PLANET -> stringResource(R.string.ball_skin_planet)
}

@Composable
fun tubeSkinLabel(skin: TubeSkin): String = when (skin) {
    TubeSkin.GLASS -> stringResource(R.string.tube_skin_glass)
    TubeSkin.NEON -> stringResource(R.string.tube_skin_neon)
    TubeSkin.WOOD -> stringResource(R.string.tube_skin_wood)
}

@Preview(showBackground = true)
@Composable
private fun GameScreenPreview() {
    val sample = LevelGenerator.generate(5)
    BallSortTheme {
        GameScreen(
            uiState = GameUiState(
                isLoading = false,
                levelNumber = sample.levelNumber,
                levelType = sample.levelType,
                tubes = sample.tubes
            ),
            onTubeClicked = {},
            onFlightAnimationFinished = {},
            onUndo = {},
            onRestart = {},
            onHint = {},
            onAddExtraTube = {},
            onNextLevel = {},
            onReplayLevel = {},
            onRetryLoad = {},
            onOpenLevels = {},
            onStartDaily = {},
            onExitDaily = {},
            onOpenSkins = {},
            onOpenSettings = {},
            onTutorialDismiss = {}
        )
    }
}
