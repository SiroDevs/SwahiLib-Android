package com.swahilib.feature.spelling.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.swahilib.core.ui.components.game.TriesLeftLabel
import com.swahilib.core.ui.components.game.AndroidPauseOverlay
import com.swahilib.core.ui.components.game.GamePace
import com.swahilib.core.ui.components.game.HintButton
import com.swahilib.feature.spelling.utils.SpellingUiState

@Composable
fun PlayingSpelling(
    state: SpellingUiState.Playing,
    typed: String,
    onTypedChange: (String) -> Unit,
    onHint: () -> Unit,
    onTogglePause: () -> Unit,
    gamePace: GamePace,
) {
    val inputEnabled = !state.locked && !state.paused

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text(
                "Neno ${state.index + 1}/${state.questions.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(16.dp))
            TriesLeftLabel(state.triesLeft, Modifier.padding(bottom = 8.dp))
            Text(
                "Andika neno la Kiswahili lenye maana:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(state.question.clue, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.height(16.dp))

            if (state.revealedLetters > 0) {
                Text(
                    text = "${state.hintText[0].uppercaseChar()}${state.hintText.drop(1)} ni?",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = typed,
                onValueChange = { if (inputEnabled) onTypedChange(it) },
                label = { Text("Jibu lako") },
                singleLine = true,
                enabled = inputEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))

            HintButton(
                label = "Kidokezo",
                gamePace = gamePace,
                secondsRemaining = state.secondsRemaining,
                available = inputEnabled,
                onClick = onHint,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        AndroidPauseOverlay(visible = state.paused, onResume = onTogglePause)
    }
}
