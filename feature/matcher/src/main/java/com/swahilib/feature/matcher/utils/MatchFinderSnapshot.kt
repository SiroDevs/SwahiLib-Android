package com.swahilib.feature.matcher.utils

import com.swahilib.core.games.model.MatchFinderRound
import kotlinx.serialization.Serializable

@Serializable
data class MatchFinderRoundSnapshot(
    val attempts: Int,
    val hintShown: Boolean,
    val solvedWith: String?,
    val timedOut: Boolean,
    val failed: Boolean = false,
)

@Serializable
data class MatchFinderSnapshot(val roundsSoFar: List<MatchFinderRoundSnapshot>) {

    // Re-applies saved progress onto freshly generated rounds.
    fun applyTo(rounds: List<MatchFinderRound>): List<MatchFinderRound> =
        rounds.mapIndexed { index, round ->
            roundsSoFar.getOrNull(index)?.let {
                round.copy(
                    attempts = it.attempts,
                    hintShown = it.hintShown,
                    solvedWith = it.solvedWith,
                    timedOut = it.timedOut,
                    failed = it.failed,
                )
            } ?: round
        }

    companion object {
        fun from(rounds: List<MatchFinderRound>, lastIndex: Int) = MatchFinderSnapshot(
            rounds.take(lastIndex + 1).map {
                MatchFinderRoundSnapshot(it.attempts, it.hintShown, it.solvedWith, it.timedOut, it.failed)
            }
        )
    }
}
