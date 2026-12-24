package com.swahilib.core.games.model

data class AnagramWord(
    val text: String,
    val rid: Int,
    val definition: String,
)

data class AnagramGroup(val words: List<AnagramWord>) {
    val wordLength: Int get() = words.first().text.length
}

data class AnagramCatalogue(val groups: List<AnagramGroup>) {
    val isEmpty: Boolean get() = groups.isEmpty()
}

enum class SubmitOutcome { CORRECT, SAME_WORD, WRONG }

data class MatchFinderRound(
    val prompt: AnagramWord,
    val answers: List<AnagramWord>,
    val attempts: Int = 0,
    val hintShown: Boolean = false,
    val solvedWith: String? = null,
    val timedOut: Boolean = false,
    val failed: Boolean = false,
) {
    val letters: List<Char> get() = prompt.text.toList()
    val hint: String get() = answers.first().definition
    val isSolved: Boolean get() = solvedWith != null
    val isOver: Boolean get() = isSolved || timedOut || failed
}

data class MatchFinderSubmission(
    val round: MatchFinderRound,
    val outcome: SubmitOutcome,
)

data class MatchFinderSessionResult(
    val totalWords: Int,
    val solvedWords: Int,
    val xpEarned: Int,
    val secondsSpent: Int,
    val isPerfect: Boolean,
)
