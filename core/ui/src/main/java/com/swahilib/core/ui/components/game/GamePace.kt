package com.swahilib.core.ui.components.game

import com.swahilib.core.data.repos.utils.PrefsRepo
import javax.inject.Inject
import javax.inject.Singleton

private const val HINT_TIME_THRESHOLD_SECONDS = 20
const val MIN_GAME_TRIES = 1
const val MAX_GAME_TRIES = 5

// Player preferences for how games move on and when they offer hints.
@Singleton
class GamePace @Inject constructor(
    private val prefsRepo: PrefsRepo,
) {
    var autoAdvance: Boolean
        get() = prefsRepo.gameAutoAdvance
        set(value) {
            prefsRepo.gameAutoAdvance = value
        }

    var alwaysShowHints: Boolean
        get() = prefsRepo.gameAlwaysShowHints
        set(value) {
            prefsRepo.gameAlwaysShowHints = value
        }

    var maxTries: Int
        get() = prefsRepo.gameMaxTries.coerceIn(MIN_GAME_TRIES, MAX_GAME_TRIES)
        set(value) {
            prefsRepo.gameMaxTries = value.coerceIn(MIN_GAME_TRIES, MAX_GAME_TRIES)
        }

    // With hints off, the hint button only appears once time is running out.
    fun showsHint(secondsRemaining: Int, available: Boolean): Boolean =
        alwaysShowHints || (available && secondsRemaining <= HINT_TIME_THRESHOLD_SECONDS)

    fun hintShimmers(secondsRemaining: Int, available: Boolean): Boolean =
        !alwaysShowHints && available && secondsRemaining <= HINT_TIME_THRESHOLD_SECONDS
}
