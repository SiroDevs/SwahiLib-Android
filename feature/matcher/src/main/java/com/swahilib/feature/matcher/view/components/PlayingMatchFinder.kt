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
import com.swahilib.core.ui.components.game.AndroidPauseOverlay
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
            BigWordCard(round.prompt.text, MaterialTheme.colorScheme.primaryContainer)
            Spacer(Modifier.height(12.dp))
            BigWordCard(slotsText(state), MaterialTheme.colorScheme.surfaceContainerHigh)
            FeedbackLine(state.feedback)
            Spacer(Modifier.height(12.dp))
            HelpLine(state)
            Spacer(Modifier.height(20.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                round.scrambledLetters.forEachIndexed { index, letter ->
                    val used = index in state.pickedIndices
                    LetterTile(letter, used, enabled = inputEnabled && !used, onClick = { onPick(index) })
                }
            }
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onUndo, Modifier.weight(1f), enabled = inputEnabled) { Text(stringResource(R.string.matcher_undo)) }
                OutlinedButton(onClear, Modifier.weight(1f), enabled = inputEnabled) { Text(stringResource(R.string.matcher_clear)) }
                OutlinedButton(onHint, Modifier.weight(1f), enabled = inputEnabled && !round.hintShown) { Text(stringResource(R.string.matcher_hint)) }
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

// Shows the hint while playing, then the answer or its meaning once the round is over.
@Composable
private fun HelpLine(state: MatchFinderUiState.Playing) {
    val round = state.round
    val text = when {
        round.timedOut -> stringResource(R.string.matcher_answer_label, round.answers.joinToString(" / ") { it.text })
        round.isSolved -> round.answers.first { it.text == round.solvedWith }.definition
        round.hintShown -> stringResource(R.string.matcher_hint_label, round.hint)
        else -> return
    }
    Text(text, style = MaterialTheme.typography.bodyMedium)
}

private fun slotsText(state: MatchFinderUiState.Playing): String {
    val round = state.round
    if (round.isSolved) return round.solvedWith.orEmpty()
    val letters = state.assembled.toList() + List(round.scrambledLetters.size - state.pickedIndices.size) { '_' }
    return letters.joinToString(" ")
}
