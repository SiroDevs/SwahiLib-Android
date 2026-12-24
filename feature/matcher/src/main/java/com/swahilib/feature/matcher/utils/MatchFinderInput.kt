package com.swahilib.feature.matcher.utils

import com.swahilib.core.games.engine.MatchFinderScorer
import com.swahilib.core.games.model.MatchFinderRound
import com.swahilib.core.games.model.SubmitOutcome
import com.swahilib.feature.matcher.utils.MatchFinderUiState.Playing

data class SubmitResult(val state: Playing, val outcome: SubmitOutcome)

fun Playing.withRound(round: MatchFinderRound): Playing =
    copy(rounds = rounds.toMutableList().apply { set(index, round) })

private val Playing.isLocked: Boolean get() = round.isOver || paused

// Pure state changes for in-round input; each returns null when the input is not allowed right now.
object MatchFinderInput {

    fun pick(state: Playing, tileIndex: Int): Playing? {
        if (state.isLocked || tileIndex in state.pickedIndices) return null
        return state.copy(pickedIndices = state.pickedIndices + tileIndex, feedback = MatchFeedback.NONE)
    }

    fun undo(state: Playing): Playing? {
        if (state.isLocked) return null
        return state.copy(pickedIndices = state.pickedIndices.dropLast(1), feedback = MatchFeedback.NONE)
    }

    fun clear(state: Playing): Playing? {
        if (state.isLocked) return null
        return state.copy(pickedIndices = emptyList(), feedback = MatchFeedback.NONE)
    }

    fun hint(state: Playing): Playing? {
        if (state.isLocked || state.round.hintShown) return null
        return state.withRound(MatchFinderScorer.revealHint(state.round))
    }

    fun isComplete(state: Playing): Boolean =
        state.pickedIndices.size == state.round.letters.size

    fun submit(state: Playing, maxTries: Int): SubmitResult {
        val submission = MatchFinderScorer.submit(state.round, state.assembled, maxTries)
        val next = state.withRound(submission.round).copy(pickedIndices = emptyList())
        val resolved = when (submission.outcome) {
            SubmitOutcome.CORRECT -> next.copy(
                livePoints = state.livePoints + MatchFinderScorer.pointsFor(state.level, submission.round),
            )
            SubmitOutcome.SAME_WORD -> next.copy(feedback = MatchFeedback.SAME_WORD)
            SubmitOutcome.WRONG -> next.copy(feedback = MatchFeedback.WRONG)
        }
        return SubmitResult(resolved, submission.outcome)
    }
}
