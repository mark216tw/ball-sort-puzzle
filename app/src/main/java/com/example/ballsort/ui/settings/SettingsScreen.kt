package com.example.ballsort.ui.settings

import android.os.Build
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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ballsort.R
import com.example.ballsort.data.UserPreferences
import com.example.ballsort.domain.model.ThemeMode
import com.example.ballsort.ui.theme.BallSortTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onColorblindModeChange: (Boolean) -> Unit,
    onAutoMultiMoveChange: (Boolean) -> Unit,
    onSoundEnabledChange: (Boolean) -> Unit,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenAbout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    BackHandler(onBack = onNavigateBack)
    var showResetDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title)) },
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
            // Display section
            Text(
                text = stringResource(R.string.settings_section_display),
                style = MaterialTheme.typography.titleMedium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.settings_theme_mode),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.theme_mode_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.theme_mode_light)
                                    ThemeMode.DARK -> stringResource(R.string.theme_mode_dark)
                                }
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(text = label) }
                                )
                            }
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        HorizontalDivider()
                        ListItem(
                            headlineContent = {
                                Text(text = stringResource(R.string.settings_dynamic_color))
                            },
                            supportingContent = {
                                Text(text = stringResource(R.string.settings_dynamic_color_desc))
                            },
                            trailingContent = {
                                Switch(
                                    checked = preferences.dynamicColor,
                                    onCheckedChange = onDynamicColorChange
                                )
                            }
                        )
                    }

                    HorizontalDivider()
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_colorblind))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_colorblind_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = preferences.colorblindMode,
                                onCheckedChange = onColorblindModeChange
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_auto_multi_move))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_auto_multi_move_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = preferences.autoMultiMove,
                                onCheckedChange = onAutoMultiMoveChange
                            )
                        }
                    )
                }
            }

            // Feedback section
            Text(
                text = stringResource(R.string.settings_section_feedback),
                style = MaterialTheme.typography.titleMedium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_sound))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_sound_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = preferences.soundEnabled,
                                onCheckedChange = onSoundEnabledChange
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_haptics))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_haptics_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = preferences.hapticsEnabled,
                                onCheckedChange = onHapticsEnabledChange
                            )
                        }
                    )
                }
            }

            // Data & About section
            Text(
                text = stringResource(R.string.settings_section_data),
                style = MaterialTheme.typography.titleMedium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column {
                    ListItem(
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_stats_title))
                        },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(
                                        R.string.settings_stats_summary,
                                        preferences.highestLevel,
                                        preferences.totalWins,
                                        preferences.totalMoves
                                    )
                                )
                                Text(
                                    text = stringResource(
                                        R.string.settings_daily_stats_summary,
                                        preferences.dailyCompletedDates.size,
                                        preferences.dailyStreak,
                                        preferences.bestDailyStreak
                                    )
                                )
                            }
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        modifier = Modifier.clickable { showResetDialog = true },
                        headlineContent = {
                            Text(
                                text = stringResource(R.string.settings_reset_progress),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_reset_progress_desc))
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = stringResource(R.string.settings_reset_progress),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        modifier = Modifier.clickable(onClick = onOpenAchievements),
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_achievements))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_achievements_desc))
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = stringResource(R.string.settings_achievements),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    )
                    HorizontalDivider()
                    ListItem(
                        modifier = Modifier.clickable(onClick = onOpenAbout),
                        headlineContent = {
                            Text(text = stringResource(R.string.settings_about))
                        },
                        supportingContent = {
                            Text(text = stringResource(R.string.settings_about_desc))
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = stringResource(R.string.settings_about)
                            )
                        }
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(text = stringResource(R.string.settings_reset_dialog_title)) },
            text = { Text(text = stringResource(R.string.settings_reset_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_confirm_reset),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    BallSortTheme {
        SettingsScreen(
            preferences = UserPreferences(highestLevel = 7, totalWins = 6, totalMoves = 148),
            onThemeModeChange = {},
            onDynamicColorChange = {},
            onColorblindModeChange = {},
            onAutoMultiMoveChange = {},
            onSoundEnabledChange = {},
            onHapticsEnabledChange = {},
            onResetProgress = {},
            onOpenAchievements = {},
            onOpenAbout = {},
            onNavigateBack = {}
        )
    }
}
