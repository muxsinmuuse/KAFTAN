package com.kaftan.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun KaftanApp(vm: GameViewModel = viewModel()) {
    BackHandler(
        enabled = vm.screen != Screen.LOBBY && vm.screen != Screen.INTRO && vm.screen != Screen.WELCOME
    ) { vm.onBack() }
    BackHandler(enabled = vm.updatePage) { }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (vm.screen != Screen.INTRO) {
            val variant = when (vm.screen) {
                Screen.OFFLINE_HOME -> 1
                Screen.ONLINE_HOME, Screen.DUEL -> 2
                Screen.QUIZ -> 3
                Screen.BOARD -> 4
                Screen.SETTINGS -> 5
                Screen.RESULTS -> 3
                else -> 0
            }
            GameBackground(variant)
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            AnimatedContent(
                targetState = vm.screen,
                transitionSpec = {
                    (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 14 }) togetherWith fadeOut(tween(200))
                },
                label = "screen"
            ) { s ->
                when (s) {
                    Screen.INTRO -> IntroScreen { vm.introDone() }
                    Screen.WELCOME -> WelcomeScreen(vm)
                    Screen.TERMS -> TermsScreen(vm)
                    Screen.USERNAME -> UsernameScreen(vm)
                    Screen.RESULTS -> ResultsScreen(vm)
                    Screen.LOBBY -> LobbyScreen(vm)
                    Screen.OFFLINE_HOME -> OfflineHomeScreen(vm)
                    Screen.ONLINE_HOME -> OnlineHomeScreen(vm)
                    Screen.QUIZ -> QuizScreen(vm)
                    Screen.BOARD -> BoardScreen(vm)
                    Screen.DUEL -> DuelScreen(vm)
                    Screen.SETTINGS -> SettingsScreen(vm)
                }
            }
        }
        UsernameBanner(vm)
        RewardDialog(vm)
        FlyOverlay(vm)
        UpdateOverlay(vm)
        if (vm.screen == Screen.QUIZ && vm.paused) {
            PauseOverlay(vm, false, { vm.resumeQuiz() }, { vm.exitQuiz() })
        }
        if (vm.screen == Screen.DUEL && vm.duel.stage == DuelStage.PLAYING && vm.duel.intro == 0 && vm.duel.paused) {
            PauseOverlay(vm, true, { vm.duel.resume() }, { vm.duel.forfeit() })
        }
        if (vm.screen == Screen.DUEL && vm.duel.stage == DuelStage.PLAYING && vm.duel.intro == 2) {
            Box(Modifier.fillMaxSize().background(Color.Black))
        }
    }
}
