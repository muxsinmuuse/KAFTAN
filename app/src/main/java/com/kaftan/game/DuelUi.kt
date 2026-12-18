package com.kaftan.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DuelScreen(vm: GameViewModel) {
    val d = vm.duel
    Box(Modifier.fillMaxSize()) {
        when (d.stage) {
            DuelStage.IDLE, DuelStage.SEARCHING -> SearchingView(vm)
            DuelStage.NOTFOUND -> NotFoundView(vm)
            DuelStage.PLAYING -> PlayingView(vm)
            DuelStage.ENDED -> EndedView(vm)
        }
        if (d.stage == DuelStage.PLAYING && (!d.netOk || d.stalled)) {
            NetOverlay(vm)
        }
    }
}

// ---------------- raadinta ----------------
@Composable
private fun SearchingView(vm: GameViewModel) {
    val so = vm.somali
    val t = rememberInfiniteTransition(label = "radar")
    val pulse by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "pulse"
    )
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) { RoundIconButton("🏠") { vm.leaveDuel() } }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(150.dp)
                        .graphicsLayer {
                            scaleX = 0.6f + pulse * 0.8f
                            scaleY = 0.6f + pulse * 0.8f
                            alpha = 1f - pulse
                        }
                        .border(3.dp, Gold, CircleShape)
                )
                Box(
                    Modifier.size(84.dp).clip(CircleShape).background(Glass),
                    contentAlignment = Alignment.Center
                ) { Txt("?", 44, FontWeight.Black) }
            }
            Spacer(Modifier.height(16.dp))
            Txt(if (so) "Qof baa la raadinayaa..." else "Searching for a player...", 18, FontWeight.SemiBold)
        }
        Txt("VS", 34, FontWeight.Black, Gold)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Avatar(vm.name, 84, Gold)
            Spacer(Modifier.height(10.dp))
            Txt(vm.flag + " " + vm.name.trim(), 20, FontWeight.Bold)
        }
        GhostButton(if (so) "Jooji" else "Cancel") { vm.leaveDuel() }
    }
}

@Composable
private fun NotFoundView(vm: GameViewModel) {
    val so = vm.somali
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Txt("😕", 64)
        Spacer(Modifier.height(12.dp))
        Txt(
            if (!Online.available) (if (so) "Online lama helin. Firebase weli lama xirin." else "Online is not available.")
            else (if (so) "Qof lama helin ama isku xirka waa go'ay." else "No player found or the connection was lost."),
            18, FontWeight.SemiBold
        )
        Spacer(Modifier.height(24.dp))
        if (Online.available) {
            GoldButton(if (so) "Isku day mar kale" else "Try again") { vm.retryDuel() }
            Spacer(Modifier.height(10.dp))
        }
        GhostButton(if (so) "Dib u noqo" else "Back") { vm.leaveDuel() }
    }
}

// ---------------- ciyaarta ----------------
@Composable
private fun PlayingView(vm: GameViewModel) {
    val d = vm.duel
    val so = vm.somali
    val r = d.room
    if (r == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        return
    }
    val host = d.myRole == "host"
    val myName = if (host) r.hostName else r.guestName
    val myFlag = if (host) r.hostFlag else r.guestFlag
    val oppName = if (host) r.guestName else r.hostName
    val oppFlag = if (host) r.guestFlag else r.hostFlag
    if (d.vsIntro) {
        VsIntro(myName, myFlag, oppName, oppFlag)
    } else if (r.phase == "pick") {
        PickView(vm, r, myName, myFlag, oppName, oppFlag)
    } else if (r.phase == "ask" || r.phase == "steal" || r.phase == "reveal") {
        QuestionView(vm, r, myName, oppName)
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
    }
}

@Composable
private fun VsIntro(myName: String, myFlag: String, oppName: String, oppFlag: String) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        Sfx.pop()
        a.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
    }
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Column(
            Modifier.graphicsLayer {
                translationY = (a.value - 1f) * 500f
                alpha = a.value
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(oppName, 96, Bad)
            Spacer(Modifier.height(8.dp))
            Txt(oppFlag + " " + oppName, 24, FontWeight.Black)
        }
        Txt("VS", 56, FontWeight.Black, Gold)
        Column(
            Modifier.graphicsLayer {
                translationY = (1f - a.value) * 500f
                alpha = a.value
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(myName, 96, Gold)
            Spacer(Modifier.height(8.dp))
            Txt(myFlag + " " + myName, 24, FontWeight.Black)
        }
    }
}

private val LudoColors = listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF1E88E5))

@Composable
private fun PickView(vm: GameViewModel, r: Room, myName: String, myFlag: String, oppName: String, oppFlag: String) {
    val d = vm.duel
    val so = vm.somali
    val myTurn = r.turn == d.myRole
    val scope = rememberCoroutineScope()
    var hi by remember(r.step) { mutableIntStateOf(0) }
    var busy by remember(r.step) { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PlayerBar(oppName, oppFlag, if (so) "Ka-dheelaha" else "Opponent", Bad)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Txt(myName, 20, FontWeight.Black, Gold)
                Txt("  ⚔️  ", 20)
                Txt(oppName, 20, FontWeight.Black, Color(0xFFFF8A80))
            }
            Spacer(Modifier.height(10.dp))
            Pill("⏱ " + d.pickSeconds)
            Spacer(Modifier.height(10.dp))
            Txt(
                if (myTurn) (if (so) "🎲 Adiga ayaa tuuraya. Dooro lambar!" else "🎲 Your turn. Pick a number!")
                else (if (so) oppName + " ayaa dooranaya..." else oppName + " is choosing..."),
                17, FontWeight.SemiBold
            )
            Spacer(Modifier.height(16.dp))
            NumberBoard(r.used, myTurn && !busy, hi) { n ->
                if (myTurn && !busy) d.pick(n)
            }
            Spacer(Modifier.height(16.dp))
            if (myTurn) {
                GoldButton(if (so) "🎲 Tuur" else "🎲 Roll", !busy) {
                    busy = true
                    scope.launch {
                        val free = (1..10).filter { it !in r.used }
                        if (free.isEmpty()) {
                            busy = false
                        } else {
                            for (k in 0 until 14) {
                                hi = free.random()
                                Sfx.dice()
                                delay(90L + k * 12L)
                            }
                            val chosen = free.random()
                            hi = chosen
                            delay(350)
                            d.pick(chosen)
                        }
                    }
                }
            }
        }
        PlayerBar(myName, myFlag, if (so) "Adiga" else "You", Gold)
    }
}

@Composable
private fun NumberBoard(used: List<Int>, enabled: Boolean, highlight: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in 0 until 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (col in 0 until 5) {
                    val n = row * 5 + col + 1
                    val isUsed = n in used
                    val color = LudoColors[(n - 1) % 4]
                    val hl = n == highlight
                    val sc by animateFloatAsState(if (hl) 1.18f else 1f, tween(120), label = "tile")
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .scale(sc)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isUsed) Color(0x33FFFFFF) else color)
                            .border(
                                if (hl) 4.dp else 2.dp,
                                if (hl) Color.White else Color(0x88FFFFFF),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = enabled && !isUsed) {
                                Sfx.tap()
                                onPick(n)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (isUsed) "✓" else n.toString(),
                            color = if (color == LudoColors[2] && !isUsed) Ink else Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionView(vm: GameViewModel, r: Room, myName: String, oppName: String) {
    val d = vm.duel
    val so = vm.somali
    if (r.qIds.isEmpty() || r.number < 1 || r.number > r.qIds.size) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
        return
    }
    val me = d.myRole
    val q = ALL_QUESTIONS[r.qIds[r.number - 1]]
    val order = orderFor(r.seed, r.number)
    val shownCorrect = order.indexOf(q.correct)
    val reveal = r.phase == "reveal"
    val actor = d.isActor(r)
    val res = r.result

    val progress by animateFloatAsState(
        targetValue = d.secondsLeft / ScoreCalculator.QUESTION_SECONDS.toFloat(),
        animationSpec = tween(900, easing = LinearEasing),
        label = "duelTime"
    )

    val msg = when {
        reveal && res == "r:" + me -> if (so) "✅ Adigaa jawaabay!" else "✅ You got it!"
        reveal && res.startsWith("r:") -> if (so) "✅ " + oppName + " ayaa jawaabay" else "✅ " + oppName + " got it"
        reveal && res == "s:" + me -> if (so) "✅ Adigaa ka jawaabay!" else "✅ You stole it!"
        reveal && res.startsWith("s:") -> if (so) "✅ " + oppName + " ayaa ka jawaabay" else "✅ " + oppName + " stole it"
        reveal -> if (so) "❌ Midna ma jawaabin" else "❌ Nobody got it"
        r.phase == "ask" && actor -> if (so) "Adiga ayaa jawaabaya" else "Your turn to answer"
        r.phase == "ask" -> if (so) oppName + " ayaa jawaabaya" else oppName + " is answering"
        r.phase == "steal" && actor -> if (so) "Jawaabtii hore waa khaldantay. Adiga ayaa jawaabaya!" else "Wrong answer. Your chance to answer!"
        else -> if (so) oppName + " ayaa jawaabaya (fursad labaad)" else oppName + " is answering (second chance)"
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Pill("🎯 #" + r.number)
            Txt(myName + " ⚔️ " + oppName, 14, FontWeight.Bold)
            Pill("⏱ " + d.secondsLeft)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = if (d.secondsLeft <= 5) Bad else Gold,
            trackColor = Glass
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Txt(if (so) q.category.so else q.category.en, 14, FontWeight.Bold, Gold)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Txt(q.text(so), 24, FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Txt(msg, 16, FontWeight.Bold, if (reveal) Gold else Soft)
        }
        Spacer(Modifier.height(6.dp))
        val opts = q.options(so)
        for (i in 0..3) {
            val state = if (reveal) (if (i == shownCorrect) 1 else 3) else 0
            OptionButton(opts[order[i]], state, actor && !reveal) { d.answer(i) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

// ---------------- internet / forfeit ----------------
@Composable
private fun NetOverlay(vm: GameViewModel) {
    val so = vm.somali
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xDD000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(color = Gold)
            Spacer(Modifier.height(18.dp))
            Txt(if (so) "Internet-ka hubi..." else "Checking internet...", 22, FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Txt(
                if (so) "Ciyaarta way sugaysaa. Haddii aan la soo noqon, isdhiib."
                else "Waiting for the connection. If it does not come back, forfeit.",
                14, color = Soft
            )
            Spacer(Modifier.height(24.dp))
            GhostButton(if (so) "🏳️ Isdhiib (Forfeit)" else "🏳️ Forfeit") { vm.duel.forfeit() }
        }
    }
}

// ---------------- dhammaadka ----------------
@Composable
private fun EndedView(vm: GameViewModel) {
    val d = vm.duel
    val so = vm.somali
    val outcome = d.outcome
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        if (outcome == "win") Sfx.win() else if (outcome == "lose") Sfx.lose() else Sfx.pop()
        appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            Modifier.graphicsLayer {
                scaleX = appear.value
                scaleY = appear.value
                alpha = appear.value.coerceIn(0f, 1f)
            },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt(if (outcome == "win") "🏆" else if (outcome == "lose") "😢" else "⚖️", 96)
            Spacer(Modifier.height(10.dp))
            Txt(
                if (outcome == "win") "You won" else if (outcome == "lose") "You lose" else "Draw",
                46, FontWeight.Black,
                if (outcome == "win") Gold else if (outcome == "lose") Bad else Color.White
            )
            Spacer(Modifier.height(8.dp))
            Txt(
                if (outcome == "win") (if (so) "Hambalyo! Adigaa guuleystay." else "Congratulations!")
                else if (outcome == "lose") (if (so) "Mar dambe ayaad ka guuleysan doontaa." else "Better luck next time.")
                else (if (so) "Sinnaan." else "It's a tie."),
                16, color = Soft
            )
        }
        Spacer(Modifier.height(36.dp))
        GoldButton(if (so) "Sii wad" else "Continue") { vm.finishDuel() }
    }
}
