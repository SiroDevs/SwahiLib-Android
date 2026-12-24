package com.swahilib.core.ui.components.game

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.swahilib.core.ui.R

object GameTries {

    // Tries left after a wrong attempt, or null when the question has none left.
    fun afterWrong(triesLeft: Int?, maxTries: Int): Int? = ((triesLeft ?: maxTries) - 1).takeIf { it > 0 }
}

// Shown only after a wrong attempt, while the question still has tries left.
@Composable
fun TriesLeftLabel(triesLeft: Int?, modifier: Modifier = Modifier) {
    if (triesLeft == null) return
    Text(
        stringResource(R.string.game_tries_left, triesLeft),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
    )
}
