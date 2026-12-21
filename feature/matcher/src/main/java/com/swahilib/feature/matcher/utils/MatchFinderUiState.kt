package com.swahilib.feature.matcher.utils

import com.swahilib.core.engagement.model.Achievement
import com.swahilib.core.games.model.MatchFinderRound
import com.swahilib.core.games.model.MatchFinderSessionResult
import com.swahilib.core.ui.components.game.GameLevelUiModel

enum class MatchFeedback { NONE, WRONG, SAME_WORD }

sealed interface MatchFinderUiState {
    data object Loading : MatchFinderUiState
    data object Empty : MatchFinderUiState
    data class Overview(val previousPoints: Int) : MatchFinderUiState
    data class LevelSelect(val levels: List<GameLevelUiModel>, val previousPoints: Int) : MatchFinderUiState

    data class Playing(
        val rounds: List<MatchFinderRound>,
        val index: Int,
        val level: Int?,
        val previousPoints: Int,
        val livePoints: Int,
        val secondsRemaining: Int,
        val secondsTotal: Int,
        val pickedIndices: List<Int> = emptyList(),
        val feedback: MatchFeedback = MatchFeedback.NONE,
        val practice: Boolean = false,
        val paused: Boolean = false,
    ) : MatchFinderUiState {
        val round: MatchFinderRound get() = rounds[index]
        val assembled: String get() = pickedIndices.map { round.scrambledLetters[it] }.joinToString("")
    }

    data class Finished(
        val result: MatchFinderSessionResult,
        val rounds: List<MatchFinderRound>,
        val unlockedAchievements: List<Achievement> = emptyList(),
        val level: Int?,
        val pointsEarned: Int,
        val leveledUp: Boolean,
        val practice: Boolean = false,
    ) : MatchFinderUiState
}
