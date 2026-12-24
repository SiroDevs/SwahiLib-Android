package com.swahilib.feature.matcher.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swahilib.core.games.model.MatchFinderRound
import com.swahilib.core.ui.components.game.AndroidPauseOverlay
import com.swahilib.core.ui.components.game.GamePace
import com.swahilib.core.ui.components.game.HintButton
import com.swahilib.core.ui.components.game.TriesLeftLabel
import com.swahilib.core.ui.components.game.LetterTile
import com.swahilib.feature.matcher.R
import com.swahilib.feature.matcher.utils.MatchFeedback
import com.swahilib.feature.matcher.utils.MatchFinderUiState

@Composable
fun PlayingMatchFinder(
    state: MatchFinderUiState.Playing,
    onPick: (Int) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onHint: () -> Unit,
    onTogglePause: () -> Unit,
    gamePace: GamePace,
) {
    val round = state.round
    val inputEnabled = !round.isOver && !state.paused
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                stringResource(R.string.matcher_word_progress, state.index + 1, state.rounds.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.matcher_rearrange),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            TriesLeftLabel(triesLeft(round, gamePace.maxTries), Modifier.padding(bottom = 8.dp))
            Text(
                stringResource(R.string.matcher_prompt_meaning, round.prompt.definition),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                round.letters.forEachIndexed { index, letter ->
                    val used = index in state.pickedIndices
                    LetterTile(letter, used, enabled = inputEnabled && !used, onClick = { onPick(index) })
                }
            }
            Spacer(Modifier.height(16.dp))
            BigWordCard(slotsText(state), MaterialTheme.colorScheme.surfaceContainerHigh)
            FeedbackLine(state.feedback)
            Spacer(Modifier.height(12.dp))
            HelpLine(state)
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onUndo, Modifier.weight(1f), enabled = inputEnabled) { Text(stringResource(R.string.matcher_undo)) }
                OutlinedButton(onClear, Modifier.weight(1f), enabled = inputEnabled) { Text(stringResource(R.string.matcher_clear)) }
                HintButton(
                    label = stringResource(R.string.matcher_hint),
                    gamePace = gamePace,
                    secondsRemaining = state.secondsRemaining,
                    available = inputEnabled && !round.hintShown,
                    onClick = onHint,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        AndroidPauseOverlay(visible = state.paused, onResume = onTogglePause)
    }
}

@Composable
private fun BigWordCard(text: String, container: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Text(
            text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 4.sp),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FeedbackLine(feedback: MatchFeedback) {
    val message = when (feedback) {
        MatchFeedback.NONE -> return
        MatchFeedback.WRONG -> R.string.matcher_feedback_wrong
        MatchFeedback.SAME_WORD -> R.string.matcher_feedback_same
    }
    Text(
        stringResource(message),
        modifier = Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

// Shows the hint while playing and the answer on timeout; a solved word's meaning waits for the review.
@Composable
private fun HelpLine(state: MatchFinderUiState.Playing) {
    val round = state.round
    val text = when {
        round.timedOut || round.failed -> stringResource(R.string.matcher_answer_label, round.answers.joinToString(" / ") { it.text })
        round.hintShown -> stringResource(R.string.matcher_hint_label, round.hint)
        else -> return
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

private fun triesLeft(round: MatchFinderRound, maxTries: Int): Int? =
    (maxTries - round.attempts).takeIf { round.attempts > 0 && !round.isOver && it > 0 }

private fun slotsText(state: MatchFinderUiState.Playing): String {
    val round = state.round
    if (round.isSolved) return round.solvedWith.orEmpty()
    val letters = state.assembled.toList() + List(round.letters.size - state.pickedIndices.size) { '_' }
    return letters.joinToString(" ")
}
