package com.swahilib.core.games.generator

import com.swahilib.core.database.entities.content.WordEntity
import com.swahilib.core.games.model.AnagramCatalogue
import com.swahilib.core.games.model.AnagramGroup
import com.swahilib.core.games.model.AnagramWord

object AnagramCatalogueBuilder {
    private const val MIN_WORD_LENGTH = 3

    // Groups single-token words that have a meaning by their sorted letters and keeps groups of two or more.
    fun build(words: List<WordEntity>): AnagramCatalogue {
        val groups = words
            .mapNotNull { it.toAnagramWord() }
            .distinctBy { it.text }
            .groupBy { it.text.toList().sorted().joinToString("") }
            .values
            .filter { it.size >= 2 }
            .map { group -> AnagramGroup(group.sortedBy { it.text }) }
            .sortedBy { it.words.first().text }
        return AnagramCatalogue(groups)
    }

    private fun WordEntity.toAnagramWord(): AnagramWord? {
        val text = title?.trim()?.uppercase().orEmpty()
        val definition = definitionText()
        val isUsable = text.length >= MIN_WORD_LENGTH && text.all { it.isLetter() }
        if (!isUsable || definition.isNullOrBlank()) return null
        return AnagramWord(text = text, rid = rid, definition = definition)
    }
}
