package com.swahilib.core.ui.components.game

import com.swahilib.core.data.repos.utils.PrefsRepo
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GamePace @Inject constructor(
    private val prefsRepo: PrefsRepo,
) {
    var autoAdvance: Boolean
        get() = prefsRepo.gameAutoAdvance
        set(value) {
            prefsRepo.gameAutoAdvance = value
        }
}
