package com.swahilib.core.ui.components.game

import androidx.compose.foundation.background
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.swahilib.core.ui.components.indicators.ShimmerBrush

// Hint button that follows the hint preference and shimmers while time is running out.
@Composable
fun HintButton(
    label: String,
    gamePace: GamePace,
    secondsRemaining: Int,
    available: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!gamePace.showsHint(secondsRemaining, available)) return
    val shape = ButtonDefaults.outlinedShape
    val shimmerModifier = if (gamePace.hintShimmers(secondsRemaining, available)) {
        modifier.clip(shape).background(ShimmerBrush())
    } else {
        modifier
    }
    OutlinedButton(onClick = onClick, enabled = available, shape = shape, modifier = shimmerModifier) {
        Text(label)
    }
}
