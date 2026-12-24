package com.swahilib.feature.matcher.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swahilib.core.engagement.model.Difficulty
import com.swahilib.core.games.engine.GameLevelConfig
import com.swahilib.core.games.engine.GameStepTimer
import com.swahilib.core.games.engine.MatchFinderScorer
import com.swahilib.core.games.model.AnagramCatalogue
import com.swahilib.core.games.model.SubmitOutcome
import com.swahilib.core.ui.components.game.GameSound
import com.swahilib.core.ui.components.game.GamePace
import com.swahilib.core.ui.components.game.GameSoundPlayer
import com.swahilib.feature.matcher.utils.MatchFeedback
import com.swahilib.feature.matcher.utils.MatchFinderInput
import com.swahilib.feature.matcher.utils.MatchFinderUiState
import com.swahilib.feature.matcher.utils.withRound
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MatchFinderViewModel @Inject constructor(
    private val starter: MatchFinderSessionStarter,
    private val recorder: MatchFinderRecorder,
    val soundPlayer: GameSoundPlayer,
    val gamePace: GamePace,
) : ViewModel() {

    private val _uiState = MutableStateFlow<MatchFinderUiState>(MatchFinderUiState.Loading)
    val uiState: StateFlow<MatchFinderUiState> = _uiState.asStateFlow()

    private var catalogue = AnagramCatalogue(emptyList())
    private var hasStarted = false
    private var challengeId: String? = null
    private var activityId: String? = null
    private var difficulty = Difficulty.BEGINNER
    private var eventTitle = ""
    private var startedAtMs = 0L
    private var contentSeed = 0L

    private val stepTimer = GameStepTimer(viewModelScope, ::onTick, ::onStepExpired)

    // Opens the game: builds the word catalogue, then shows the overview or starts a challenge directly.
    fun start(challengeId: String?, activityId: String?, difficulty: Difficulty, eventTitle: String) {
        if (hasStarted) return
        hasStarted = true
        this.challengeId = challengeId
        this.activityId = activityId
        this.difficulty = difficulty
        this.eventTitle = eventTitle

        viewModelScope.launch {
            catalogue = starter.openCatalogue()
            when {
                catalogue.isEmpty -> _uiState.value = MatchFinderUiState.Empty
                challengeId != null -> beginSession(level = null, resume = false, practice = false)
                else -> _uiState.value = MatchFinderUiState.Overview(recorder.totalPoints())
            }
        }
    }

    fun startPractice() { viewModelScope.launch { beginSession(level = 1, resume = false, practice = true) } }

    fun chooseLevel(level: Int) {
        viewModelScope.launch {
            if (recorder.canPlay(level)) beginSession(level, resume = true, practice = false) else soundPlayer.play(GameSound.LOCKED)
        }
    }

    fun startNextLevel() {
        (_uiState.value as? MatchFinderUiState.Finished)?.level?.let { chooseLevel(it + 1) }
    }

    fun showLevelSelect() {
        viewModelScope.launch {
            _uiState.value = MatchFinderUiState.LevelSelect(recorder.levelModels(), recorder.totalPoints())
        }
    }

    private suspend fun beginSession(level: Int?, resume: Boolean, practice: Boolean) {
        startedAtMs = System.currentTimeMillis()
        val started = starter.create(catalogue, level, difficulty, resume, practice)
            ?: return run { _uiState.value = MatchFinderUiState.Empty }
        contentSeed = started.seed
        soundPlayer.startMusic()
        _uiState.value = started.state
        stepTimer.start(started.state.secondsTotal)
    }

    private fun playing(): MatchFinderUiState.Playing? = _uiState.value as? MatchFinderUiState.Playing

    private fun onTick(secondsRemaining: Int) {
        val state = playing() ?: return
        _uiState.value = state.copy(secondsRemaining = secondsRemaining)
        if (secondsRemaining in 1..5) soundPlayer.play(GameSound.TICK, volume = 0.5f)
    }

    private fun onStepExpired() {
        val state = playing() ?: return
        if (state.round.isOver) return
        soundPlayer.play(GameSound.TIME_UP)
        _uiState.value = state.withRound(state.round.copy(timedOut = true)).copy(pickedIndices = emptyList())
    }

    fun pickLetter(tileIndex: Int) {
        val state = playing() ?: return
        val next = MatchFinderInput.pick(state, tileIndex) ?: return
        soundPlayer.play(GameSound.TAP)
        _uiState.value = next
        if (MatchFinderInput.isComplete(next)) submit(next)
    }

    fun undoLetter() = applyInput(MatchFinderInput::undo)

    fun clearLetters() = applyInput(MatchFinderInput::clear)

    fun showHint() = applyInput(MatchFinderInput::hint)

    private fun applyInput(change: (MatchFinderUiState.Playing) -> MatchFinderUiState.Playing?) {
        val state = playing() ?: return
        change(state)?.let { _uiState.value = it }
    }

    private fun submit(state: MatchFinderUiState.Playing) {
        val result = MatchFinderInput.submit(state, gamePace.maxTries)
        _uiState.value = result.state
        when (result.outcome) {
            SubmitOutcome.CORRECT -> {
                soundPlayer.play(GameSound.CORRECT)
                stepTimer.stop()
            }
            SubmitOutcome.WRONG -> {
                soundPlayer.play(GameSound.WRONG)
                if (result.state.round.isOver) stepTimer.stop()
            }
            SubmitOutcome.SAME_WORD -> Unit
        }
    }

    fun continueToNext() {
        val state = playing() ?: return
        if (!state.round.isOver) return
        val nextIndex = state.index + 1
        if (nextIndex >= state.rounds.size) {
            finish(state)
            return
        }
        val next = state.copy(index = nextIndex, secondsRemaining = state.secondsTotal, pickedIndices = emptyList(), feedback = MatchFeedback.NONE)
        _uiState.value = next
        viewModelScope.launch { recorder.save(next, contentSeed) }
        stepTimer.start(state.secondsTotal)
    }

    fun togglePause() {
        val state = playing() ?: return
        if (state.paused) {
            _uiState.value = state.copy(paused = false)
            stepTimer.start(state.secondsRemaining)
        } else {
            stepTimer.stop()
            _uiState.value = state.copy(paused = true)
        }
    }

    fun restart() {
        val state = playing()
        stepTimer.stop()
        _uiState.value = MatchFinderUiState.Loading
        viewModelScope.launch {
            if (state?.practice != true) recorder.clear()
            beginSession(level = state?.level, resume = false, practice = state?.practice ?: false)
        }
    }

    fun discardAndExit(onDone: () -> Unit) {
        val practice = playing()?.practice ?: false
        stopPlayback()
        viewModelScope.launch {
            if (!practice) recorder.clear()
            onDone()
        }
    }

    fun saveAndExit(onDone: () -> Unit) {
        val state = playing()
        stopPlayback()
        viewModelScope.launch {
            state?.let { recorder.save(it, contentSeed) }
            onDone()
        }
    }

    private fun finish(state: MatchFinderUiState.Playing) {
        stopPlayback()
        val secondsSpent = ((System.currentTimeMillis() - startedAtMs) / 1000).toInt().coerceAtLeast(1)
        val effectiveDifficulty = state.level?.let(GameLevelConfig::difficultyForLevel) ?: difficulty
        viewModelScope.launch {
            val request = CompletionRequest(state, effectiveDifficulty, secondsSpent, challengeId, activityId, eventTitle)
            val finished = recorder.finish(request)
            if (!state.practice && state.level != null) soundPlayer.play(GameSound.LEVEL_COMPLETE)
            _uiState.value = finished
        }
    }

    private fun stopPlayback() {
        stepTimer.stop()
        soundPlayer.stopMusic()
    }

    override fun onCleared() {
        stopPlayback()
        super.onCleared()
    }
}
