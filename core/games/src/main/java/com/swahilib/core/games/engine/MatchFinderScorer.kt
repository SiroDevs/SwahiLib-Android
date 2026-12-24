package com.swahilib.core.games.engine

import com.swahilib.core.engagement.engine.RewardRules
import com.swahilib.core.engagement.model.ActivityType
import com.swahilib.core.engagement.model.Difficulty
import com.swahilib.core.games.model.MatchFinderRound
import com.swahilib.core.games.model.MatchFinderSessionResult
import com.swahilib.core.games.model.MatchFinderSubmission
import com.swahilib.core.games.model.SubmitOutcome

object MatchFinderScorer {

    // Checks a full attempt; the round fails once maxTries wrong attempts are used, and the hint unlocks earlier.
    fun submit(round: MatchFinderRound, attempt: String, maxTries: Int): MatchFinderSubmission {
        val guess = attempt.uppercase()
        return when {
            round.isOver -> MatchFinderSubmission(round, SubmitOutcome.WRONG)
            guess == round.prompt.text -> MatchFinderSubmission(round, SubmitOutcome.SAME_WORD)
            round.answers.any { it.text == guess } ->
                MatchFinderSubmission(round.copy(solvedWith = guess), SubmitOutcome.CORRECT)
            else -> {
                val attempts = round.attempts + 1
                val unlocked = round.hintShown || attempts >= MatchFinderConfig.HINT_AFTER_WRONG_ATTEMPTS
                MatchFinderSubmission(round.copy(attempts = attempts, hintShown = unlocked, failed = attempts >= maxTries), SubmitOutcome.WRONG)
            }
        }
    }

    fun revealHint(round: MatchFinderRound): MatchFinderRound = round.copy(hintShown = true)

    // Words solved with a hint earn half the points.
    fun pointsFor(level: Int?, round: MatchFinderRound): Int {
        val base = level?.let(GameLevelConfig::pointsPerCorrect) ?: MatchFinderConfig.DEFAULT_POINTS_PER_WORD
        return if (round.hintShown) base / 2 else base
    }

    fun tally(rounds: List<MatchFinderRound>, difficulty: Difficulty, secondsSpent: Int): MatchFinderSessionResult {
        val total = rounds.size
        val solved = rounds.count { it.isSolved }
        val xpPerWord = RewardRules.activityXp(ActivityType.MATCHER, difficulty) / total.coerceAtLeast(1)

        return MatchFinderSessionResult(
            totalWords = total,
            solvedWords = solved,
            xpEarned = (xpPerWord * solved).coerceAtLeast(if (solved > 0) 1 else 0),
            secondsSpent = secondsSpent,
            isPerfect = total > 0 && solved == total,
        )
    }
}
