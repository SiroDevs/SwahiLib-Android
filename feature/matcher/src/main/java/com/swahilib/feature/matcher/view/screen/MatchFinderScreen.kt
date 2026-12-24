package com.swahilib.feature.matcher.view.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.swahilib.core.common.utils.Routes
import com.swahilib.core.common.R as CommonR
import com.swahilib.core.engagement.model.Difficulty
import com.swahilib.core.ui.components.game.AutoAdvanceDelay
import com.swahilib.core.ui.components.game.AutoAdvanceEffect
import com.swahilib.core.ui.components.game.GameAppTopBar
import com.swahilib.core.ui.components.game.GameBottomBar
import com.swahilib.core.ui.components.game.GameExitDialog
import com.swahilib.core.ui.components.game.GameFinished
import com.swahilib.core.ui.components.game.GameOverviewScreen
import com.swahilib.core.ui.components.game.GameRestartDialog
import com.swahilib.core.ui.components.game.GameReviewRow
import com.swahilib.core.ui.components.game.GameSoundFab
import com.swahilib.core.ui.components.game.GameTopBar
import com.swahilib.core.ui.components.game.LevelSelectContent
import com.swahilib.feature.matcher.R
import com.swahilib.feature.matcher.utils.MatchFinderUiState
import com.swahilib.feature.matcher.view.components.PlayingMatchFinder
import com.swahilib.feature.matcher.viewmodel.MatchFinderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchFinderScreen(
    navController: NavHostController,
    viewModel: MatchFinderViewModel,
    challengeId: String?,
    activityId: String?,
    difficulty: Difficulty = Difficulty.BEGINNER,
) {
    val title = stringResource(CommonR.string.game_matcher_title)
    val eventTitle = stringResource(R.string.matcher_event_title)
    LaunchedEffect(challengeId, activityId) {
        viewModel.start(challengeId, activityId, difficulty, eventTitle)
    }
    val state by viewModel.uiState.collectAsState()
    var showRestart by remember { mutableStateOf(false) }
    var showExit by remember { mutableStateOf(false) }

    val isPlaying = state is MatchFinderUiState.Playing
    val playing = state as? MatchFinderUiState.Playing
    val advanceDelay = if (playing?.round?.isSolved == true) AutoAdvanceDelay.RESULT else AutoAdvanceDelay.REVEAL
    AutoAdvanceEffect(viewModel.gamePace, playing?.round?.isOver == true && !playing.paused, playing?.index, advanceDelay, viewModel::continueToNext)
    BackHandler(enabled = isPlaying) { showExit = true }

    if (showRestart) {
        GameRestartDialog(
            onConfirm = { showRestart = false; viewModel.restart() },
            onDismiss = { showRestart = false },
        )
    }
    if (showExit) {
        GameExitDialog(
            onGoBackDiscard = { showExit = false; viewModel.discardAndExit { navController.popBackStack() } },
            onSaveAndGoBack = { showExit = false; viewModel.saveAndExit { navController.popBackStack() } },
            onCancel = { showExit = false },
        )
    }

    val openSettings = { navController.navigate(Routes.SETTINGS_GAMES) }
    Scaffold(
        topBar = {
            when (val s = state) {
                is MatchFinderUiState.Playing -> GameTopBar(
                    title = title,
                    level = s.level,
                    previousPoints = s.previousPoints,
                    livePoints = s.livePoints,
                    onBack = { showExit = true },
                    onRefresh = { showRestart = true },
                    onSettings = { if (!s.paused) viewModel.togglePause(); openSettings() },
                    isPractice = s.practice,
                )
                else -> GameAppTopBar(title, onBack = { navController.popBackStack() }, onSettings = openSettings)
            }
        },
        bottomBar = {
            val s = state
            if (s is MatchFinderUiState.Playing) {
                GameBottomBar(
                    remainingSeconds = s.secondsRemaining,
                    totalSeconds = s.secondsTotal,
                    paused = s.paused,
                    onTogglePause = viewModel::togglePause,
                    onAction = viewModel::continueToNext,
                    actionEnabled = s.round.isOver && !s.paused,
                    actionLabel = stringResource(R.string.matcher_continue),
                )
            }
        },
        floatingActionButton = { if (isPlaying) GameSoundFab(viewModel.soundPlayer) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is MatchFinderUiState.Loading -> CenteredBox { CircularProgressIndicator() }
                is MatchFinderUiState.Empty -> CenteredBox {
                    Text(stringResource(R.string.matcher_empty), style = MaterialTheme.typography.bodyLarge)
                }
                is MatchFinderUiState.Overview -> GameOverviewScreen(
                    tagline = stringResource(R.string.matcher_tagline),
                    instructions = stringArrayResource(R.array.matcher_instructions).toList(),
                    onStart = viewModel::showLevelSelect,
                    onPractice = viewModel::startPractice,
                    startLabel = stringResource(R.string.matcher_start),
                )
                is MatchFinderUiState.LevelSelect -> LevelSelectContent(
                    previousPoints = s.previousPoints,
                    levels = s.levels,
                    onLevelTap = { model -> viewModel.chooseLevel(model.level) },
                )
                is MatchFinderUiState.Playing -> AnimatedContent(
                    targetState = s,
                    contentKey = { it.index },
                    transitionSpec = {
                        (slideInHorizontally(tween(280)) { it } + fadeIn()) togetherWith
                            (slideOutHorizontally(tween(280)) { -it } + fadeOut())
                    },
                    label = "matchFinderRound",
                ) { playingState ->
                    PlayingMatchFinder(
                        state = playingState,
                        onPick = viewModel::pickLetter,
                        onUndo = viewModel::undoLetter,
                        onClear = viewModel::clearLetters,
                        onHint = viewModel::showHint,
                        onTogglePause = viewModel::togglePause,
                        gamePace = viewModel.gamePace,
                    )
                }
                is MatchFinderUiState.Finished -> FinishedContent(s, viewModel, navController)
            }
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun FinishedContent(
    state: MatchFinderUiState.Finished,
    viewModel: MatchFinderViewModel,
    navController: NavHostController,
) {
    GameFinished(
        practice = state.practice,
        headline = stringResource(
            if (state.result.isPerfect) R.string.matcher_headline_perfect else R.string.matcher_headline_done
        ),
        statLines = listOf(stringResource(R.string.matcher_stat_matched, state.result.solvedWords, state.result.totalWords)),
        xpEarned = state.result.xpEarned,
        level = state.level,
        pointsEarned = state.pointsEarned,
        unlockedAchievements = state.unlockedAchievements,
        soundPlayer = viewModel.soundPlayer,
        onPlayAgain = viewModel::showLevelSelect,
        onNextLevel = if (state.leveledUp) viewModel::startNextLevel else null,
        onDone = { navController.popBackStack() },
        extraContent = {
            AnimatedVisibility(visible = state.leveledUp) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.padding(top = 12.dp),
                ) {
                    Text(stringResource(R.string.matcher_level_unlocked), Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        reviewItems = {
            items(state.rounds) { round ->
                val matched = round.solvedWith ?: round.answers.first().text
                GameReviewRow(
                    correct = round.isSolved,
                    primaryText = stringResource(R.string.matcher_review_pair, round.prompt.text, matched),
                    secondaryText = round.answers.first { it.text == matched }.definition,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    )
}
