package com.kaftan.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay

private val Indigo = Color(0xFF1B1464)
private val Indigo2 = Color(0xFF3A2BA8)
private val Gold = Color(0xFFFFC857)
private val Glass = Color(0x1AFFFFFF)
private val Good = Color(0xFF2ECC71)
private val Bad = Color(0xFFE74C3C)

@Composable
fun KaftanApp(vm: GameViewModel = viewModel()) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Indigo, Indigo2)))
            .safeDrawingPadding()
    ) {
        AnimatedContent(
            targetState = vm.screen,
            transitionSpec = {
                (fadeIn(tween(350)) + slideInVertically(tween(350)) { it / 14 }) togetherWith fadeOut(tween(200))
            },
            label = "screen"
        ) { s ->
            when (s) {
                Screen.HOME -> HomeScreen(vm)
                Screen.QUIZ -> QuizScreen(vm)
                Screen.RESULT -> ResultScreen(vm)
                Screen.BOARD -> BoardScreen(vm)
            }
        }
    }
}

@Composable
private fun Txt(
    text: String,
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.White
) {
    Text(text, fontSize = size.sp, fontWeight = weight, color = color, textAlign = TextAlign.Center)
}

@Composable
private fun GoldButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Gold,
            contentColor = Indigo,
            disabledContainerColor = Color(0x55FFC857),
            disabledContentColor = Indigo
        )
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun GhostButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
    ) { Text(label, fontSize = 16.sp) }
}

@Composable
private fun LangChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Gold else Glass, tween(250), label = "chip")
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) Indigo else Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Pill(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Glass)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

// ---------------- HOME ----------------
@Composable
private fun HomeScreen(vm: GameViewModel) {
    val so = vm.somali
    val pulse = rememberInfiniteTransition(label = "pulse")
    val s by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "logo"
    )
    Column(
        Modifier.fillMaxSize().imePadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(110.dp).scale(s).background(Gold, RoundedCornerShape(55.dp)),
            contentAlignment = Alignment.Center
        ) { Txt("K", 64, FontWeight.Black, Indigo) }
        Spacer(Modifier.height(14.dp))
        Txt("Kaftan", 44, FontWeight.Black, Gold)
        Txt(if (so) "Ciyaarta su'aalaha iyo dhibcaha" else "The quiz game of points", 15)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LangChip("Soomaali", so) { vm.setLanguage(true) }
            LangChip("English", !so) { vm.setLanguage(false) }
        }
        Spacer(Modifier.height(20.dp))
        OutlinedTextField(
            value = vm.name,
            onValueChange = { vm.updateName(it) },
            singleLine = true,
            label = { Text(if (so) "Magacaaga" else "Your name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Gold,
                unfocusedBorderColor = Color(0x88FFFFFF),
                cursorColor = Gold,
                focusedLabelColor = Gold,
                unfocusedLabelColor = Color(0xCCFFFFFF)
            )
        )
        Spacer(Modifier.height(16.dp))
        GoldButton(if (so) "Bilow ciyaarta" else "Start game", vm.nameOk) { vm.startRound() }
        Spacer(Modifier.height(10.dp))
        GhostButton("🏆 " + (if (so) "Liiska hormuudka" else "Leaderboard")) { vm.openBoard() }
        Spacer(Modifier.height(18.dp))
        Txt(
            (if (so) "Dhibcahaaga: " else "Your points: ") + vm.localTotal +
                (if (so) "  •  Ugu sarreeya: " else "  •  Best: ") + vm.localBest,
            14
        )
        Spacer(Modifier.height(6.dp))
        Txt(if (Online.available) "🌐 Online" else "📴 Offline", 13, color = Color(0xCCFFFFFF))
    }
}

// ---------------- QUIZ ----------------
@Composable
private fun QuizScreen(vm: GameViewModel) {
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
            Pill("⭐ " + vm.score)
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
            OptionButton(opts[vm.order[i]], state) { vm.choose(i) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun OptionButton(text: String, state: Int, onClick: () -> Unit) {
    val bg by animateColorAsState(
        when (state) {
            1 -> Good
            2 -> Bad
            3 -> Color(0x0DFFFFFF)
            else -> Glass
        },
        tween(250),
        label = "option"
    )
    val sc by animateFloatAsState(
        if (state == 1) 1.04f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "optionScale"
    )
    Box(
        Modifier
            .fillMaxWidth()
            .scale(sc)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(enabled = state == 0, onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

// ---------------- RESULT ----------------
@Composable
private fun ResultScreen(vm: GameViewModel) {
    val so = vm.somali
    val shown by animateIntAsState(vm.score, tween(1300), label = "count")
    val emoji = if (vm.correctCount >= 7) "🏆" else if (vm.correctCount >= 4) "👏" else "💪"
    val status = when (vm.submitState) {
        1 -> if (so) "Dhibcaha waa la gudbinayaa..." else "Sending score..."
        2 -> if (so) "✅ Waxaa lagu daray liiska online-ka" else "✅ Added to the online leaderboard"
        3 -> if (so) "⚠️ Online lama gudbin karin" else "⚠️ Could not send online"
        else -> if (Online.available) "" else
            if (so) "📴 Offline: dhibcaha qalabkaaga ayaa lagu kaydiyay" else "📴 Offline: saved on this device"
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Txt(emoji, 64)
        Spacer(Modifier.height(8.dp))
        Txt(shown.toString(), 72, FontWeight.Black, Gold)
        Txt(if (so) "dhibco" else "points", 18)
        Spacer(Modifier.height(10.dp))
        Txt(vm.correctCount.toString() + "/" + vm.round.size + (if (so) " jawaab sax ah" else " correct"), 18, FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Txt(status, 14, color = Color(0xCCFFFFFF))
        Spacer(Modifier.height(28.dp))
        GoldButton(if (so) "Mar kale ciyaar" else "Play again") { vm.startRound() }
        Spacer(Modifier.height(10.dp))
        GhostButton("🏆 " + (if (so) "Liiska hormuudka" else "Leaderboard")) { vm.openBoard() }
        Spacer(Modifier.height(10.dp))
        GhostButton(if (so) "Bogga hore" else "Home") { vm.goHome() }
    }
}

// ---------------- LEADERBOARD ----------------
@Composable
private fun BoardScreen(vm: GameViewModel) {
    val so = vm.somali
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Txt("🏆 " + (if (so) "Liiska hormuudka" else "Leaderboard"), 26, FontWeight.Black, Gold)
        Spacer(Modifier.height(14.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val list = vm.board
            when {
                !Online.available -> Txt(
                    if (so) "Online lama helin. Firebase weli lama xirin." else "Online is not available. Firebase is not set up yet.",
                    16
                )
                vm.boardLoading -> CircularProgressIndicator(color = Gold)
                list == null -> Txt(if (so) "Liiska lama soo qaadi karin. Hubi internetka." else "Could not load the list. Check your internet.", 16)
                list.isEmpty() -> Txt(if (so) "Weli cidina ma jirto. Noqo kii ugu horreeya!" else "No players yet. Be the first!", 16)
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(list) { i, e ->
                        val rank = when (i) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> (i + 1).toString()
                        }
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Glass).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(rank, color = Color.White, fontSize = 20.sp, modifier = Modifier.width(48.dp))
                            Text(e.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(e.total.toString(), color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GhostButton(if (so) "🔄 Cusboonaysii" else "🔄 Refresh") { vm.refreshBoard() }
        Spacer(Modifier.height(8.dp))
        GhostButton(if (so) "Bogga hore" else "Home") { vm.goHome() }
    }
}
