package com.kaftan.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun QuizScreen(vm: GameViewModel) {
    val so = vm.somali

    LaunchedEffect(vm.index) {
        while (vm.picked == -1 && vm.secondsLeft > 0) {
            delay(1000)
            vm.tick()
        }
    }
    LaunchedEffect(vm.picked) {
        if (vm.picked != -1) {
            delay(1200)
            vm.next()
        }
    }

    val progress by animateFloatAsState(
        targetValue = vm.secondsLeft / ScoreCalculator.QUESTION_SECONDS.toFloat(),
        animationSpec = tween(900, easing = LinearEasing),
        label = "time"
    )
    val q = vm.currentQuestion ?: return

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton("🏠") { vm.goLobby() }
            PointsPill(vm.score.toString())
            Txt((vm.index + 1).toString() + "/" + vm.round.size, 16, FontWeight.Bold)
            Pill("⏱ " + vm.secondsLeft)
        }
        Spacer(Modifier.height(14.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = if (vm.secondsLeft <= 5) Bad else Gold,
            trackColor = Glass
        )
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Txt(if (so) q.category.so else q.category.en, 14, FontWeight.Bold, Gold)
        }
        AnimatedContent(
            targetState = vm.index,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "question"
        ) { i ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Txt(vm.round.getOrNull(i)?.text(so) ?: "", 24, FontWeight.Bold)
            }
        }
        Box(Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = vm.picked != -1,
                transitionSpec = { (scaleIn() + fadeIn()) togetherWith fadeOut() },
                label = "feedback"
            ) { shown ->
                if (!shown) {
                    Spacer(Modifier.height(1.dp))
                } else if (vm.lastPoints > 0) {
                    Txt("+" + vm.lastPoints, 26, FontWeight.Black, Good)
                } else if (vm.picked == -2) {
                    Txt(if (so) "Waqtigii wuu dhammaaday" else "Time's up", 20, FontWeight.Bold, Bad)
                } else {
                    Txt("✗", 26, FontWeight.Black, Bad)
                }
            }
        }
        val opts = q.options(so)
        for (i in 0..3) {
            val state = when {
                vm.picked == -1 -> 0
                i == vm.correctShown -> 1
                i == vm.picked -> 2
                else -> 3
            }
            OptionButton(opts[vm.order[i]], state, true) { vm.choose(i) }
            Spacer(Modifier.height(10.dp))
        }
    }
}
