package com.swahilib.core.ui.components.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.delay

object AutoAdvanceDelay {
    const val INPUT = 600L
    const val RESULT = 1500L
    const val REVEAL = 2800L
}

// Moves to the next step by itself once the task is ready, when the player chose the game's own pace.
// Any change to [ready] or [stepKey] during the delay cancels the pending advance.
@Composable
fun AutoAdvanceEffect(
    gamePace: GamePace,
    ready: Boolean,
    stepKey: Any?,
    delayMs: Long,
    onAdvance: () -> Unit,
) {
    val latestAdvance = rememberUpdatedState(onAdvance)
    LaunchedEffect(ready, stepKey) {
        if (!ready || !gamePace.autoAdvance) return@LaunchedEffect
        delay(delayMs)
        latestAdvance.value()
    }
}
