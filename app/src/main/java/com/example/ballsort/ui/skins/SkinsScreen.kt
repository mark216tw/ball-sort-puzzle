package com.example.ballsort.ui.skins

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.data.UserPreferences
import com.example.ballsort.domain.model.Ball
import com.example.ballsort.domain.model.BallColor
import com.example.ballsort.domain.model.BallSkin
import com.example.ballsort.domain.model.Tube
import com.example.ballsort.domain.model.TubeSkin
import com.example.ballsort.ui.game.ballSkinLabel
import com.example.ballsort.ui.game.components.BallView
import com.example.ballsort.ui.game.components.TubeView
import com.example.ballsort.ui.game.tubeSkinLabel
import com.example.ballsort.ui.theme.BallSortTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SkinsScreen(
    preferences: UserPreferences,
    onSelectBallSkin: (BallSkin) -> Unit,
    onSelectTubeSkin: (TubeSkin) -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.skins_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skins_preview_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        TubeView(
                            tube = Tube(
                                id = 0,
                                balls = listOf(
                                    Ball(1, BallColor.RED),
                                    Ball(2, BallColor.YELLOW),
                                    Ball(3, BallColor.BLUE)
                                )
                            ),
                            tubeDisplayIndex = 1,
                            isSelected = true,
                            isHintHighlighted = false,
                            shakeTrigger = 0,
                            ballSkin = preferences.ballSkin,
                            tubeSkin = preferences.tubeSkin,
                            colorblindMode = preferences.colorblindMode,
                            ballSize = 32.dp,
                            onClick = {}
                        )
                        TubeView(
                            tube = Tube(
                                id = 1,
                                balls = listOf(
                                    Ball(4, BallColor.GREEN),
                                    Ball(5, BallColor.GREEN),
                                    Ball(6, BallColor.GREEN),
                                    Ball(7, BallColor.GREEN)
                                )
                            ),
                            tubeDisplayIndex = 2,
                            isSelected = false,
                            isHintHighlighted = false,
                            shakeTrigger = 0,
                            ballSkin = preferences.ballSkin,
                            tubeSkin = preferences.tubeSkin,
                            colorblindMode = preferences.colorblindMode,
                            ballSize = 32.dp,
                            onClick = {}
                        )
                    }
                }
            }

            // Ball Skins Section
            Text(
                text = stringResource(R.string.skins_ball_section),
                style = MaterialTheme.typography.titleMedium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    BallSkin.entries.forEachIndexed { index, skin ->
                        val unlocked = skin.isUnlocked(preferences.highestLevel)
                        val selected = preferences.ballSkin == skin
                        val supportingText = when {
                            selected -> stringResource(R.string.skin_selected)
                            unlocked -> stringResource(R.string.skin_unlocked)
                            else -> stringResource(R.string.skin_locked_hint, skin.unlockLevel)
                        }
                        ListItem(
                            modifier = Modifier.clickable(enabled = unlocked) {
                                onSelectBallSkin(skin)
                            },
                            leadingContent = {
                                BallView(
                                    ball = Ball(id = index, color = BallColor.BLUE),
                                    skin = skin,
                                    colorblindMode = preferences.colorblindMode,
                                    size = 36.dp
                                )
                            },
                            headlineContent = {
                                Text(text = ballSkinLabel(skin))
                            },
                            supportingContent = {
                                Text(text = supportingText)
                            },
                            trailingContent = {
                                when {
                                    selected -> Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = stringResource(R.string.skin_selected),
                                        tint = MaterialTheme.colorScheme.primary
                                    )

                                    !unlocked -> Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = supportingText,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        if (index < BallSkin.entries.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
            }

            // Tube Skins Section
            Text(
                text = stringResource(R.string.skins_tube_section),
                style = MaterialTheme.typography.titleMedium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    TubeSkin.entries.forEachIndexed { index, skin ->
                        val unlocked = skin.isUnlocked(preferences.highestLevel)
                        val selected = preferences.tubeSkin == skin
                        val supportingText = when {
                            selected -> stringResource(R.string.skin_selected)
                            unlocked -> stringResource(R.string.skin_unlocked)
                            else -> stringResource(R.string.skin_locked_hint, skin.unlockLevel)
                        }
                        ListItem(
                            modifier = Modifier.clickable(enabled = unlocked) {
                                onSelectTubeSkin(skin)
                            },
                            headlineContent = {
                                Text(text = tubeSkinLabel(skin))
                            },
                            supportingContent = {
                                Text(text = supportingText)
                            },
                            trailingContent = {
                                when {
                                    selected -> Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = stringResource(R.string.skin_selected),
                                        tint = MaterialTheme.colorScheme.primary
                                    )

                                    !unlocked -> Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = supportingText,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        )
                        if (index < TubeSkin.entries.lastIndex) {
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkinsScreenPreview() {
    BallSortTheme {
        SkinsScreen(
            preferences = UserPreferences(highestLevel = 5),
            onSelectBallSkin = {},
            onSelectTubeSkin = {},
            onNavigateBack = {}
        )
    }
}
