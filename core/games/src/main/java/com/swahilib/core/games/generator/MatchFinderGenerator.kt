package com.swahilib.core.games.generator

import com.swahilib.core.database.daos.content.WordDao
import com.swahilib.core.games.engine.MatchFinderConfig
import com.swahilib.core.games.model.AnagramCatalogue
import com.swahilib.core.games.model.AnagramGroup
import com.swahilib.core.games.model.MatchFinderRound
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class MatchFinderGenerator @Inject constructor(
    private val wordDao: WordDao,
) {
    // Builds the anagram catalogue from the current word list when the game is opened.
    suspend fun openCatalogue(): AnagramCatalogue = withContext(Dispatchers.Default) {
        AnagramCatalogueBuilder.build(wordDao.getAll().first())
    }

    fun session(
        catalogue: AnagramCatalogue,
        lengthRange: IntRange,
        count: Int,
        seed: Long,
    ): List<MatchFinderRound> {
        val random = Random(seed)
        return poolFor(catalogue, lengthRange, count)
            .shuffled(random)
            .take(count)
            .map { it.toRound(random) }
    }

    private fun poolFor(catalogue: AnagramCatalogue, lengthRange: IntRange, count: Int): List<AnagramGroup> {
        for (step in MatchFinderConfig.wideningSteps()) {
            val range = MatchFinderConfig.widened(lengthRange, step)
            val pool = catalogue.groups.filter { it.wordLength in range }
            if (pool.size >= count) return pool
        }
        return catalogue.groups
    }

    private fun AnagramGroup.toRound(random: Random): MatchFinderRound {
        val prompt = words.random(random)
        return MatchFinderRound(
            prompt = prompt,
            answers = words.filter { it != prompt },
            scrambledLetters = prompt.text.toList().shuffled(random),
        )
    }
}
