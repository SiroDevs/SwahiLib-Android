package com.swahilib.core.ui.components.game

import androidx.compose.runtime.Composable
import com.swahilib.core.ui.components.action.AppTopBar

// Top bar for a game's overview, level select and result screens.
@Composable
fun GameAppTopBar(
    title: String,
    onBack: () -> Unit,
    onSettings: () -> Unit,
) {
    AppTopBar(
        title = title,
        showGoBack = true,
        onNavIconClick = onBack,
        actions = { GameSettingsAction(onSettings) },
    )
}
