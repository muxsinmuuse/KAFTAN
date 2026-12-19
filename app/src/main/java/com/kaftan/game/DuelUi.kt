package com.kaftan.game

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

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
        if (d.stage == DuelStage.PLAYING && d.intro == 0) {
            PauseRequestUi(vm)
            if (!d.paused && (!d.netOk || d.oppLag || d.stalled)) {
                NetOverlay(vm)
            }
        }
    }
}

// ---------------- raadinta ----------------
@Composable
private fun SearchingView(vm: GameViewModel) {
    val so = vm.somali
    val d = vm.duel
    val r = d.room
    val found = d.searchStep >= 2 && r != null
    val host = d.myRole == "host"
    val oppName = if (r == null) "" else if (host) r.guestName else r.hostName
    val oppFlag = if (r == null) "" else if (host) r.guestFlag else r.hostFlag
    Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) { HomeButton { vm.leaveDuel(true) } }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (found) {
                ProfileCard(oppName, oppFlag, d.oppTotal, d.oppRank, Bad)
            } else {
                LoadingDots()
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(
                targetState = d.searchStep,
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                label = "step"
            ) { st ->
                Txt(stepText(st, so), 18, FontWeight.SemiBold)
            }
        }
        Txt("VS", 34, FontWeight.Black, Gold)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            ProfileCard(vm.name, vm.flag, d.myTotal, d.myRank, Gold)
        }
        GhostButton(if (so) "Jooji" else "Cancel") { vm.leaveDuel() }
    }
}

private fun stepText(step: Int, so: Boolean): String = when (step) {
    0 -> if (so) "Waxaa la hubinayaa internet-kaaga" else "Checking your internet"
    1 -> if (so) "Waxaa la raadinayaa qof" else "Searching for a person"
    2 -> if (so) "Waxaa la helay qof" else "A person was found"
    else -> if (so) "Waxaa la hubinayaa internet-kiisa" else "Checking their internet"
}

/** Saddex dhibcood oo kor u hoos u dhaqaaqaya (loading). */
@Composable
private fun LoadingDots() {
    val t = rememberInfiniteTransition(label = "dots")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "p"
    )
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until 3) {
            val ph = (p + (2 - i) * 0.2f) % 1f
            val sc = 0.6f + 0.6f * kotlin.math.abs(kotlin.math.sin(ph * 3.1416f))
            Box(
                Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = sc
                        scaleY = sc
                        alpha = 0.5f + 0.5f * (sc - 0.6f) / 0.6f
                    }
                    .background(Gold, CircleShape)
            )
        }
    }
}

/** Kaar afar-gees ah: username, calan, dhibcaha liiska iyo kaalinta (bidix hoose, naqshadeeda). */
@Composable
private fun ProfileCard(name: String, flag: String, total: Long, rank: Int, ring: Color, size: Dp = 170.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(Color(0x55FFFFFF), Color(0x1AFFFFFF))))
            .border(2.dp, ring, RoundedCornerShape(28.dp))
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(name, 68, ring)
            Spacer(Modifier.height(6.dp))
            Text(
                flag + " " + name.trim(),
                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text("🏆 " + total, color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        if (rank > 0) {
            Box(Modifier.align(Alignment.BottomStart).padding(start = 4.dp, bottom = 4.dp)) {
                RankBadge(rank)
            }
        }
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
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Gold) }
}

@Composable
private fun PlayingView(vm: GameViewModel) {
    val d = vm.duel
    val so = vm.somali
    val r = d.room
    if (r == null) {
        Loading()
        return
    }
    val host = d.myRole == "host"
    val myName = if (host) r.hostName else r.guestName
    val myFlag = if (host) r.hostFlag else r.guestFlag
    val oppName = if (host) r.guestName else r.hostName
    val oppFlag = if (host) r.guestFlag else r.hostFlag
    if (d.intro == 1) {
        MatchIntro(d, myName, myFlag, oppName, oppFlag, so)
    } else if (d.intro == 2) {
        Box(Modifier.fillMaxSize())
    } else if (r.phase == "pick" || r.phase == "rolling") {
        PickView(vm, r, myName, myFlag, oppName, oppFlag)
    } else if (r.phase == "preview") {
        PreviewView(vm, r)
    } else if (r.phase == "ask" || r.phase == "steal" || r.phase == "reveal") {
        QuestionView(vm, r, myName, oppName)
    } else {
        Loading()
    }
}

/**
 * Kaarka ka-dheelaha ayaa soo galaya, 1.3s kadib labada kaar way kala wareegaan
 * (kaygu kor ayuu u kacaa midig, kiisu bidix) oo way yaraadaan si boosku u deeqo, kadibna 3s ayaa la akhriyaa.
 */
@Composable
private fun MatchIntro(d: DuelController, myName: String, myFlag: String, oppName: String, oppFlag: String, so: Boolean) {
    val appear = remember { Animatable(0f) }
    val swap = remember { Animatable(0f) }
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        Sfx.pop()
        appear.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        delay(1300)
        swap.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        for (k in 3 downTo 1) {
            count = k
            Sfx.tick()
            delay(1000)
        }
        count = 0
    }
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hPx = constraints.maxHeight.toFloat()
        val csPx = with(density) { 170.dp.toPx() }
        val dy = hPx * 0.27f
        val dx = csPx * 0.58f
        Box(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val sw = swap.value
                    translationY = -dy * (1f - sw) - (1f - appear.value) * hPx * 0.2f
                    translationX = -dx * sw
                    val sc = 1f - 0.24f * sw
                    scaleX = sc
                    scaleY = sc
                    alpha = appear.value
                }
        ) { ProfileCard(oppName, oppFlag, d.oppTotal, d.oppRank, Bad) }
        Box(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val sw = swap.value
                    translationY = dy * (1f - sw)
                    translationX = dx * sw
                    val sc = 1f - 0.24f * sw
                    scaleX = sc
                    scaleY = sc
                }
        ) { ProfileCard(myName, myFlag, d.myTotal, d.myRank, Gold) }
        Txt(
            "VS", 36, FontWeight.Black, Gold,
            Modifier.align(Alignment.Center).graphicsLayer { alpha = swap.value }
        )
        if (count > 0) {
            Txt(
                count.toString(), 64, FontWeight.Black, Gold,
                Modifier.align(Alignment.TopCenter).padding(top = 48.dp)
            )
        }
    }
}

private val LudoColors = listOf(Color(0xFFE53935), Color(0xFF43A047), Color(0xFFFDD835), Color(0xFF1E88E5))

@Composable
private fun PickView(vm: GameViewModel, r: Room, myName: String, myFlag: String, oppName: String, oppFlag: String) {
    val d = vm.duel
    val so = vm.somali
    val myTurn = r.turn == d.myRole
    val rolling = r.phase == "rolling"
    var busy by remember(r.step) { mutableStateOf(false) }
    val doneCount = r.used.count { it <= BOARD_SIZE }
    val roundNo = if (doneCount + 1 > BOARD_SIZE) BOARD_SIZE else doneCount + 1

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PauseButton { d.pauseTap() }
            Pill("🎯 " + roundNo + "/" + BOARD_SIZE)
            Pill("⏱ " + d.pickSeconds)
        }
        Spacer(Modifier.height(10.dp))
        PlayerBar(oppName, oppFlag, if (so) "Ka-dheelaha" else "Opponent", Bad, !myTurn)
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Txt(
                if (rolling) (if (so) "🎲 Lambarka waa la doorayaa..." else "🎲 Rolling...")
                else if (myTurn) (if (so) "🎲 Adiga ayaa tuuraya. Riix Tuur!" else "🎲 Your turn. Press Roll!")
                else (if (so) oppName + " ayaa tuuraya..." else oppName + " is rolling..."),
                17, FontWeight.SemiBold
            )
            Spacer(Modifier.height(14.dp))
            // badhanka kore: dice-ka ayaa hoos uga dhacaya lambarka
            Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                if (myTurn && !rolling) {
                    GoldButton(if (so) "🎲 Tuur" else "🎲 Roll", !busy) {
                        busy = true
                        d.roll()
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ArrowBoard(r.used, if (rolling) r.number else 0, r.step)
        }
        PlayerBar(myName, myFlag, if (so) "Adiga" else "You", Gold, myTurn)
    }
}

/** 10 lambar oo goobo ah; falaar ayaa wareegaysa oo meel aan la qiyaasi karin ku istaagta. */
@Composable
private fun ArrowBoard(used: List<Int>, target: Int, step: Int) {
    val end = remember(step, target) {
        if (target in 1..BOARD_SIZE) {
            val jitter = ((step * 37 + target * 11) % 15) - 7
            360f * 4f + (target - 1) * 36f + jitter
        } else {
            0f
        }
    }
    val spin = remember(step, target) { Animatable(0f) }
    LaunchedEffect(step, target) {
        if (target in 1..BOARD_SIZE) {
            launch {
                repeat(13) {
                    Sfx.dice()
                    delay(170)
                }
            }
            spin.animateTo(end, tween(2300, easing = CubicBezierEasing(0.08f, 0.55f, 0.12f, 1f)))
        }
    }
    val settled = target in 1..BOARD_SIZE && spin.value >= end - 0.5f
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val boardSize = if (maxWidth < 264.dp) maxWidth else 264.dp
        val tile = 44.dp
        val radius = (boardSize - tile) / 2
        Box(Modifier.size(boardSize)) {
            for (n in 1..BOARD_SIZE) {
                val ang = ((n - 1) * 36f) * 3.1415927f / 180f
                val x = boardSize / 2 + radius * sin(ang) - tile / 2
                val y = boardSize / 2 - radius * cos(ang) - tile / 2
                Box(Modifier.offset(x, y)) {
                    NumberTile(n, n in used, settled && n == target, tile)
                }
            }
            Canvas(Modifier.fillMaxSize().graphicsLayer { rotationZ = spin.value }) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val len = size.width / 2f - tile.toPx() - 6f
                val head = Path().apply {
                    moveTo(cx, cy - len)
                    lineTo(cx - 16f, cy - len + 34f)
                    lineTo(cx + 16f, cy - len + 34f)
                    close()
                }
                drawLine(Gold, Offset(cx, cy), Offset(cx, cy - len + 30f), strokeWidth = 9f, cap = StrokeCap.Round)
                drawPath(head, Gold)
                drawCircle(Color.White, 16f, Offset(cx, cy))
            }
        }
    }
}

@Composable
private fun NumberTile(n: Int, isUsed: Boolean, hl: Boolean, size: androidx.compose.ui.unit.Dp) {
    val color = LudoColors[(n - 1) % 4]
    val sc by animateFloatAsState(if (hl) 1.18f else 1f, tween(120), label = "tile")
    Box(
        Modifier
            .size(size)
            .scale(sc)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isUsed) Color(0x33FFFFFF) else color)
            .border(
                if (hl) 4.dp else 2.dp,
                if (hl) Color.White else Color(0x88FFFFFF),
                RoundedCornerShape(14.dp)
            ),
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

/** Bog dhan oo su'aasha oo keliya muujinaya (1.5s), kadibna ka-jawaabaha ayaa doorashooyinka arkaya. */
@Composable
private fun PreviewView(vm: GameViewModel, r: Room) {
    val so = vm.somali
    val qi = r.qIds.getOrNull(r.number - 1)
    val q = if (qi != null) QuestionBank.all.getOrNull(qi) else null
    if (q == null) {
        Loading()
        return
    }
    Box(Modifier.fillMaxSize().padding(26.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Txt(
                if (r.number > BOARD_SIZE) "⭐ Extra " + (r.number - BOARD_SIZE) + "/" + EXTRA_COUNT
                else "🎯 #" + r.number,
                20, FontWeight.Black, Gold
            )
            Spacer(Modifier.height(8.dp))
            Txt(if (so) q.category.so else q.category.en, 14, FontWeight.Bold, Soft)
            Spacer(Modifier.height(22.dp))
            Txt(q.text(so), 25, FontWeight.Bold)
        }
    }
}

@Composable
private fun QuestionView(vm: GameViewModel, r: Room, myName: String, oppName: String) {
    val d = vm.duel
    val so = vm.somali
    val qi = r.qIds.getOrNull(r.number - 1)
    val q = if (qi != null) QuestionBank.all.getOrNull(qi) else null
    if (q == null) {
        Loading()
        return
    }
    val me = d.myRole
    val order = orderFor(r.seed, r.number)
    val shownCorrect = order.indexOf(q.correct)
    val reveal = r.phase == "reveal"
    val asking = r.phase == "ask"
    val steal = r.phase == "steal"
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
        asking && actor -> if (so) "Adiga ayaa jawaabaya" else "Your turn to answer"
        asking -> if (so) oppName + " ayaa jawaabaya..." else oppName + " is answering..."
        steal && actor -> if (so) "Jawaabtii hore waa khaldantay. Adiga ayaa jawaabaya!" else "Wrong answer. Your chance to answer!"
        else -> if (so) oppName + " ayaa jawaabaya (fursad labaad)" else oppName + " is answering (second chance)"
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PauseButton { d.pauseTap() }
            Txt(
                (if (r.number > BOARD_SIZE) "⭐ " else "🎯 #") + (if (r.number > BOARD_SIZE) (r.number - BOARD_SIZE).toString() else r.number.toString()),
                15, FontWeight.Black, Gold
            )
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
            Txt(myName + " ⚔️ " + oppName, 13, FontWeight.Bold, Soft)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Txt(q.text(so), 21, FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
            Txt(msg, 16, FontWeight.Bold, if (reveal) Gold else Soft)
        }
        Spacer(Modifier.height(6.dp))
        if (asking && !actor) {
            // Ka-dheelaha waxba uma soo baxayaan ilaa jawaabta la doorto
            Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                Txt("⏳", 44)
            }
        } else {
            val opts = q.options(so)
            for (i in 0..3) {
                val state = when {
                    reveal -> if (i == shownCorrect) 1 else if (i == r.pick1 || i == r.pick2) 2 else 3
                    steal && i == r.pick1 -> 2
                    else -> 0
                }
                OptionButton(opts[order[i]], state, actor && !reveal) { d.answer(i) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ---------------- joojin: codsi + ogolaansho ----------------
@Composable
private fun MiniBtn(symbol: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable {
                Sfx.tap()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) { Text(symbol, fontSize = 17.sp, color = Color.White) }
}

/** Daaqad dhuuban oo ka muuqata agtiisa badhanka pause: codsigaaga ama codsiga ka-dheelaha. */
@Composable
private fun PauseRequestUi(vm: GameViewModel) {
    val d = vm.duel
    val r = d.room ?: return
    val so = vm.somali
    if (d.paused) return
    val me = d.myRole
    val opp = if (me == "host") "guest" else "host"
    val req = r.pauseReq
    if (req != me && req != opp && req != "no:" + me) return
    Box(Modifier.fillMaxSize().padding(start = 18.dp, top = 70.dp), contentAlignment = Alignment.TopStart) {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xEE1B1464))
                .border(1.dp, Gold, RoundedCornerShape(50))
                .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (req == me) {
                Text(
                    if (so) "Ka-dheelaha waa la sugayaa" else "Waiting your opponent",
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                MiniBtn("✕") { d.cancelPauseRequest() }
            } else if (req == opp) {
                Text(
                    if (so) "Ka-dheelaha: joojin?" else "Opponent: pause?",
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(6.dp))
                MiniBtn("✅") { d.acceptPause() }
                MiniBtn("❌") { d.declinePause() }
            } else {
                Text(
                    if (so) "❌ Codsigaaga waa la diiday" else "❌ Request rejected",
                    color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(10.dp))
            }
        }
    }
}

/** Bogga joojinta online: Resume wuxuu sugaa ka-dheelaha ilaa 20s; 50s kadib ciyaartu is-furmaysaa. */
@Composable
fun OnlinePauseOverlay(vm: GameViewModel) {
    val d = vm.duel
    val r = d.room ?: return
    val so = vm.somali
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.65f)) }
    val iAsked = r.resumeReq == d.myRole
    val oppReady = r.resumeReq.isNotEmpty() && !iAsked
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xDD000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .padding(26.dp)
                .graphicsLayer {
                    scaleX = 0.7f + 0.3f * appear.value
                    scaleY = 0.7f + 0.3f * appear.value
                    alpha = appear.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3A2BA0), Color(0xFF170E52))))
                .border(2.dp, Gold, RoundedCornerShape(28.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Txt("⏸", 52)
            Spacer(Modifier.height(6.dp))
            if (iAsked) {
                Txt(if (so) "Ka-dheelaha waa la sugayaa" else "Waiting your opponent", 20, FontWeight.Black, Gold)
                Spacer(Modifier.height(8.dp))
                Txt(d.resumeLeft.toString(), 56, FontWeight.Black, Color.White)
                Txt(
                    if (so) "ilbiriqsi kadib ciyaartu way sii socotaa" else "seconds, then the game continues",
                    13, FontWeight.Normal, Soft
                )
                Spacer(Modifier.height(18.dp))
                GhostButton(if (so) "Dib u noqo (pause)" else "Back to pause") { d.cancelResume() }
            } else {
                Txt(if (so) "Ciyaarta waa la joojiyay" else "Game paused", 22, FontWeight.Black, Gold)
                Spacer(Modifier.height(6.dp))
                Txt(
                    (if (so) "Is-furmaysaa: " else "Auto-resume in: ") + d.pauseLeft + "s",
                    14, FontWeight.Normal, Soft
                )
                if (oppReady) {
                    Spacer(Modifier.height(6.dp))
                    Txt(if (so) "Ka-dheelaha wuu diyaar yahay" else "Your opponent is ready", 15, FontWeight.Bold, Good)
                }
                Spacer(Modifier.height(14.dp))
                GoldButton(if (so) "Sii wad (Resume)" else "Resume") { d.requestResume() }
                Spacer(Modifier.height(10.dp))
                GhostButton(if (vm.sound) "🔊 Cod: On" else "🔇 Cod: Off") { vm.changeSound(!vm.sound) }
                Spacer(Modifier.height(10.dp))
                GhostButton(if (so) "Ka bax (Exit)" else "Exit") { d.forfeit() }
                Spacer(Modifier.height(12.dp))
                Txt(
                    if (so) "Haddii aad baxdo waad dhaafaysaa (forfeit) oo dhibco ma helaysid."
                    else "If you exit you forfeit and get no points.",
                    13, FontWeight.Normal, Soft
                )
            }
        }
    }
}

// ---------------- internet / forfeit ----------------
@Composable
private fun NetOverlay(vm: GameViewModel) {
    val so = vm.somali
    val mine = !vm.duel.netOk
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
            Txt(
                if (mine) (if (so) "Internet-ka hubi..." else "Checking internet...")
                else (if (so) "Ka-dheelahaagu internet dhib buu qabaa..." else "Your opponent has a connection problem..."),
                22, FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.height(8.dp))
            Txt(vm.duel.lagLeft.toString(), 52, FontWeight.Black, Gold)
            Spacer(Modifier.height(6.dp))
            Txt(
                if (so) "Ciyaarta way istaagtay. Haddii aan la soo noqon, ciyaartu way dhamaanaysaa: kan internet-kiisu daciifka yahay wuu lumiyaa (Forfeit)."
                else "The game is paused. If the connection does not come back the game ends: the player with the weak internet loses (Forfeit).",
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
    val r = d.room
    val me = d.myRole
    val host = me == "host"
    val myName = if (r == null) vm.name else if (host) r.hostName else r.guestName
    val myFlag = if (r == null) vm.flag else if (host) r.hostFlag else r.guestFlag
    val oppName = if (r == null) "-" else if (host) r.guestName else r.hostName
    val oppFlag = if (r == null) "" else if (host) r.guestFlag else r.hostFlag
    val myPts = d.myPoints
    val oppPts = if (r == null) 0 else if (host) r.guestPts else r.hostPts
    val qIds = r?.qIds ?: emptyList()
    val nums = if (d.forfeited || r == null) emptyList() else r.used.sorted()
    val hist = d.history
    LaunchedEffect(Unit) {
        if (outcome == "win") Sfx.win() else if (outcome == "lose") Sfx.lose() else Sfx.pop()
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Txt(
            if (outcome == "win") "🏆 You won" else if (outcome == "lose") "😢 You lose" else "⚖️ Draw",
            28, FontWeight.Black,
            if (outcome == "win") Gold else if (outcome == "lose") Bad else Color.White,
            Modifier.fillMaxWidth()
        )
        val fb = r?.forfeitBy ?: ""
        if (d.forfeited || fb.isNotEmpty()) {
            val who = if (d.forfeited || fb == me) myName else oppName
            Txt("🏳️ Forfeit: " + who.trim(), 14, FontWeight.Bold, Soft, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            MiniProfile(myName, myFlag, if (so) "Adiga" else "You", Gold)
            Txt("VS", 20, FontWeight.Black, Gold)
            MiniProfile(oppName, oppFlag, if (so) "Ka-dheelaha" else "Opponent", Bad)
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().glass(18),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (so) "Su'aasha" else "Question", color = Soft, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(if (so) "Adiga" else "You", color = Gold, fontSize = 12.sp, modifier = Modifier.width(50.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text(if (so) "Kan kale" else "Opp.", color = Bad, fontSize = 12.sp, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            if (nums.isEmpty()) {
                item { Txt("—", 18, FontWeight.Normal, Soft, Modifier.fillMaxWidth().padding(16.dp)) }
            }
            items(nums) { n ->
                val qi = qIds.getOrNull(n - 1)
                val q = if (qi != null) QuestionBank.all.getOrNull(qi) else null
                val res = hist[n]
                val oppRole = if (host) "guest" else "host"
                val mine = if (res == null) -1 else if (res == "r:" + me || res == "s:" + me) ScoreCalculator.POINTS_PER_CORRECT else 0
                val theirs = if (res == null) -1 else if (res == "r:" + oppRole || res == "s:" + oppRole) ScoreCalculator.POINTS_PER_CORRECT else 0
                Row(
                    Modifier.fillMaxWidth().background(Color(0x14FFFFFF)).padding(horizontal = 6.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        (if (n > BOARD_SIZE) "⭐ " else "#") + (if (n > BOARD_SIZE) n - BOARD_SIZE else n) + "  " + (q?.text(so) ?: ""),
                        color = Color.White, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        if (mine < 0) "–" else "+" + mine,
                        color = if (mine > 0) Gold else Soft, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(50.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Text(
                        if (theirs < 0) "–" else "+" + theirs,
                        color = if (theirs > 0) Bad else Soft, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    (if (so) "Wadarta: " else "Total: ") + myPts,
                    color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Black
                )
                Text(oppName.trim() + ": " + oppPts, color = Soft, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            SmallButton(if (so) "Xiga" else "Next") { vm.finishDuel() }
        }
    }
}

@Composable
private fun MiniProfile(name: String, flag: String, label: String, ring: Color) {
    Column(Modifier.width(120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Avatar(name, 46, ring)
        Spacer(Modifier.height(4.dp))
        Text(
            flag + " " + name.trim(), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(label, color = Soft, fontSize = 11.sp)
    }
}
