package com.swahilib.core.games.engine

import com.swahilib.core.engagement.model.Difficulty

object MatchFinderConfig {
    const val HINT_AFTER_WRONG_ATTEMPTS = 2
    const val DEFAULT_POINTS_PER_WORD = 10
    const val DEFAULT_SECONDS_PER_WORD = 60
    private const val MIN_LENGTH = 3
    private const val MAX_LENGTH = 99
    private const val MAX_WIDEN_STEPS = 6

    // Level 1 starts with 3-letter words and each level adds one letter.
    fun lengthRangeForLevel(level: Int): IntRange = when (level.coerceIn(1, GameLevelConfig.LEVEL_COUNT)) {
        1 -> 3..3
        2 -> 4..4
        3 -> 5..5
        4 -> 6..6
        else -> 7..MAX_LENGTH
    }

    fun lengthRangeFor(difficulty: Difficulty): IntRange = when (difficulty) {
        Difficulty.BEGINNER -> 3..4
        Difficulty.INTERMEDIATE -> 5..6
        Difficulty.ADVANCED -> 7..MAX_LENGTH
    }

    // Grows the range by one letter on each side per step when the catalogue has too few words of that length.
    fun widened(range: IntRange, step: Int): IntRange =
        (range.first - step).coerceAtLeast(MIN_LENGTH)..(range.last + step).coerceAtMost(MAX_LENGTH)

    fun wideningSteps(): IntRange = 0..MAX_WIDEN_STEPS
}
