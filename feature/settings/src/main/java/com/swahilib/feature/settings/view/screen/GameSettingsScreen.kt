package com.swahilib.feature.settings.view.screen

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.swahilib.core.ui.components.action.AppTopBar
import com.swahilib.core.ui.components.game.MAX_GAME_TRIES
import com.swahilib.core.ui.components.game.MIN_GAME_TRIES
import com.swahilib.feature.settings.R
import com.swahilib.feature.settings.viewmodel.GameSettingsViewModel

/**
 * Music/SFX mute switches for the engagement games (ChemshaBongo) - the same
 * switches also live behind the sound icon on each game's own top bar, so
 * either place stays in sync since both read/write the same prefs.
 */
@Composable
fun GameSettingsScreen(
    navController: NavHostController,
    viewModel: GameSettingsViewModel,
) {
    val soundPlayer = viewModel.soundPlayer
    var musicOn by remember { mutableStateOf(soundPlayer.musicEnabled) }
    var sfxOn by remember { mutableStateOf(soundPlayer.sfxEnabled) }
    var autoAdvance by remember { mutableStateOf(viewModel.gamePace.autoAdvance) }
    var alwaysShowHints by remember { mutableStateOf(viewModel.gamePace.alwaysShowHints) }
    var maxTries by remember { mutableStateOf(viewModel.gamePace.maxTries) }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Michezo (ChemshaBongo)",
                showGoBack = true,
                onNavIconClick = { navController.popBackStack() },
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            ListItem(
                leadingContent = { Icon(Icons.Default.MusicNote, contentDescription = null) },
                headlineContent = { Text("Muziki wa Mchezo") },
                supportingContent = { Text("Muziki wa nyuma unapocheza mchezo") },
                trailingContent = {
                    Switch(checked = musicOn, onCheckedChange = { musicOn = it; soundPlayer.musicEnabled = it })
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Default.VolumeUp, contentDescription = null) },
                headlineContent = { Text("Sauti za Kugusa (SFX)") },
                supportingContent = { Text("Sauti fupi za vitendo kama vile kugusa na kuwasilisha") },
                trailingContent = {
                    Switch(checked = sfxOn, onCheckedChange = { sfxOn = it; soundPlayer.sfxEnabled = it })
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Default.Lightbulb, contentDescription = null) },
                headlineContent = { Text(stringResource(R.string.game_hints_title)) },
                supportingContent = { Text(stringResource(R.string.game_hints_subtitle)) },
                trailingContent = {
                    Switch(
                        checked = alwaysShowHints,
                        onCheckedChange = { alwaysShowHints = it; viewModel.gamePace.alwaysShowHints = it },
                    )
                },
            )
            ListItem(
                leadingContent = { Icon(Icons.Default.Replay, contentDescription = null) },
                headlineContent = { Text(stringResource(R.string.game_tries_title)) },
                supportingContent = {
                    Column {
                        Text(stringResource(R.string.game_tries_subtitle))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            (MIN_GAME_TRIES..MAX_GAME_TRIES).forEach { tries ->
                                FilterChip(
                                    selected = maxTries == tries,
                                    onClick = { maxTries = tries; viewModel.gamePace.maxTries = tries },
                                    label = { Text(tries.toString()) },
                                )
                            }
                        }
                    }
                },
            )
            Text(
                stringResource(R.string.game_pace_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp),
            )
            PaceOption(!autoAdvance, R.string.game_pace_own_title, R.string.game_pace_own_subtitle) {
                autoAdvance = false
                viewModel.gamePace.autoAdvance = false
            }
            PaceOption(autoAdvance, R.string.game_pace_game_title, R.string.game_pace_game_subtitle) {
                autoAdvance = true
                viewModel.gamePace.autoAdvance = true
            }
        }
    }
}

@Composable
private fun PaceOption(
    selected: Boolean,
    @StringRes title: Int,
    @StringRes subtitle: Int,
    onSelect: () -> Unit,
) {
    ListItem(
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(subtitle)) },
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onSelect),
    )
}
