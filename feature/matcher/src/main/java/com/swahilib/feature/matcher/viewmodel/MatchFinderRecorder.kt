package com.swahilib.feature.matcher.viewmodel

import com.swahilib.core.data.repos.games.EngagementRepo
import com.swahilib.core.data.repos.games.GameProgressRepo
import com.swahilib.core.engagement.engine.RewardRules
import com.swahilib.core.engagement.engine.StatisticsEngine
import com.swahilib.core.engagement.model.ActivityType
import com.swahilib.core.engagement.model.Difficulty
import com.swahilib.core.engagement.model.XpAward
import com.swahilib.core.engagement.model.XpSource
import com.swahilib.core.games.engine.GameLevelConfig
import com.swahilib.core.games.engine.MatchFinderScorer
import com.swahilib.core.ui.components.game.GameLevelUiModel
import com.swahilib.feature.matcher.utils.MatchFinderSnapshot
import com.swahilib.feature.matcher.utils.MatchFinderUiState
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class SavedMatchFinder(
    val seed: Long,
    val stepIndex: Int,
    val livePoints: Int,
    val snapshot: MatchFinderSnapshot,
)

data class CompletionRequest(
    val state: MatchFinderUiState.Playing,
    val difficulty: Difficulty,
    val secondsSpent: Int,
    val challengeId: String?,
    val activityId: String?,
    val eventTitle: String,
)

// Handles level progress, saved sessions, XP and statistics for MatchFinder.
class MatchFinderRecorder @Inject constructor(
    private val engageRepo: EngagementRepo,
    private val gameProgressRepo: GameProgressRepo,
) {
    private val gameType = StatisticsEngine.EventType.MATCHER.name

    suspend fun totalPoints(): Int = gameProgressRepo.getProgress(gameType).totalPoints.toInt()

    suspend fun canPlay(level: Int): Boolean = gameProgressRepo.canPlay(gameType, level)

    suspend fun levelModels(): List<GameLevelUiModel> {
        val highestUnlocked = gameProgressRepo.getProgress(gameType).highestUnlockedLevel
        return GameLevelConfig.levels().map { level ->
            GameLevelUiModel(
                level = level,
                bannerPoints = GameLevelConfig.bannerPointsForLevel(level),
                unlocked = level <= highestUnlocked,
                isCurrent = level == highestUnlocked,
            )
        }
    }

    suspend fun loadSaved(level: Int): SavedMatchFinder? {
        val saved = gameProgressRepo.loadSession(gameType)?.takeIf { it.level == level } ?: return null
        val snapshot = runCatching { Json.decodeFromString<MatchFinderSnapshot>(saved.snapshotJson) }
            .getOrNull() ?: return null
        return SavedMatchFinder(saved.contentSeed, saved.stepIndex, saved.livePoints, snapshot)
    }

    suspend fun save(state: MatchFinderUiState.Playing, seed: Long) {
        if (state.practice) return
        gameProgressRepo.saveSession(
            gameType = gameType,
            level = state.level ?: 0,
            contentSeed = seed,
            stepIndex = state.index,
            livePoints = state.livePoints,
            snapshotJson = Json.encodeToString(
                MatchFinderSnapshot.serializer(),
                MatchFinderSnapshot.from(state.rounds, state.index),
            ),
        )
    }

    suspend fun clear() = gameProgressRepo.clearSession(gameType)

    // Scores the finished session; practice runs never touch XP, points, saved progress or unlocks.
    suspend fun finish(request: CompletionRequest): MatchFinderUiState.Finished {
        val (state, difficulty, secondsSpent) = request
        val result = MatchFinderScorer.tally(state.rounds, difficulty, secondsSpent)
        if (state.practice) {
            return MatchFinderUiState.Finished(result, state.rounds, level = state.level, pointsEarned = 0, leveledUp = false, practice = true)
        }
        val xpEarned = awardXp(request, result.xpEarned, result.isPerfect)
        val unlocked = engageRepo.recordLearningEvent(
            type = StatisticsEngine.EventType.MATCHER,
            title = request.eventTitle,
            score = result.solvedWords,
            maxScore = result.totalWords,
            xpEarned = xpEarned,
            secondsSpent = secondsSpent,
        )
        return MatchFinderUiState.Finished(
            result = result.copy(xpEarned = xpEarned),
            rounds = state.rounds,
            unlockedAchievements = unlocked,
            level = state.level,
            pointsEarned = state.livePoints,
            leveledUp = completeLevel(state),
        )
    }

    private suspend fun awardXp(request: CompletionRequest, earned: Int, isPerfect: Boolean): Int {
        val challengeId = request.challengeId
        val activityId = request.activityId
        if (challengeId != null && activityId != null) {
            engageRepo.markActivityComplete(challengeId, activityId, request.secondsSpent)
            return RewardRules.activityXp(ActivityType.MATCHER, request.difficulty)
        }
        if (earned > 0) {
            engageRepo.awardXp(
                XpAward(
                    source = if (isPerfect) XpSource.PERFECT_QUIZ else XpSource.ACTIVITY_COMPLETE,
                    amount = earned,
                    activityType = ActivityType.MATCHER,
                    secondsSpent = request.secondsSpent,
                )
            )
        }
        return earned
    }

    private suspend fun completeLevel(state: MatchFinderUiState.Playing): Boolean {
        val level = state.level
        if (level == null) {
            clear()
            return false
        }
        val leveledUp = level >= gameProgressRepo.getProgress(gameType).highestUnlockedLevel && level < GameLevelConfig.LEVEL_COUNT
        gameProgressRepo.completeLevel(gameType, level, state.livePoints)
        return leveledUp
    }
}
