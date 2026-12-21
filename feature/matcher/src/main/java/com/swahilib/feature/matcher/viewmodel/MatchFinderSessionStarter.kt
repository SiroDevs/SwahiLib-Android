package com.swahilib.feature.matcher.viewmodel

import com.swahilib.core.engagement.model.Difficulty
import com.swahilib.core.games.engine.GameLevelConfig
import com.swahilib.core.games.engine.MatchFinderConfig
import com.swahilib.core.games.generator.MatchFinderGenerator
import com.swahilib.core.games.model.AnagramCatalogue
import com.swahilib.feature.matcher.utils.MatchFinderUiState
import javax.inject.Inject
import kotlin.random.Random

data class StartedSession(
    val state: MatchFinderUiState.Playing,
    val seed: Long,
)

// Creates playable sessions from the catalogue, resuming a saved one when the level matches.
class MatchFinderSessionStarter @Inject constructor(
    private val generator: MatchFinderGenerator,
    private val recorder: MatchFinderRecorder,
) {
    suspend fun openCatalogue(): AnagramCatalogue = generator.openCatalogue()

    suspend fun create(
        catalogue: AnagramCatalogue,
        level: Int?,
        difficulty: Difficulty,
        resume: Boolean,
        practice: Boolean,
    ): StartedSession? {
        val saved = if (resume && level != null) recorder.loadSaved(level) else null
        val seed = saved?.seed ?: Random.nextLong()
        val lengthRange = level?.let(MatchFinderConfig::lengthRangeForLevel)
            ?: MatchFinderConfig.lengthRangeFor(difficulty)

        val generated = generator.session(catalogue, lengthRange, GameLevelConfig.DEFAULT_STEP_COUNT, seed)
        if (generated.isEmpty()) return null

        val rounds = saved?.snapshot?.applyTo(generated) ?: generated
        val totalSeconds = level?.let(GameLevelConfig::timerSecondsForLevel)
            ?: MatchFinderConfig.DEFAULT_SECONDS_PER_WORD
        val state = MatchFinderUiState.Playing(
            rounds = rounds,
            index = saved?.stepIndex?.coerceIn(0, rounds.lastIndex) ?: 0,
            level = level,
            previousPoints = recorder.totalPoints(),
            livePoints = saved?.livePoints ?: 0,
            secondsRemaining = totalSeconds,
            secondsTotal = totalSeconds,
            practice = practice,
        )
        return StartedSession(state, seed)
    }
}
