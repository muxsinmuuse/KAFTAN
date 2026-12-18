package com.kaftan.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LobbyScreen(vm: GameViewModel) {
    val so = vm.somali
    var showFriends by remember { mutableStateOf(false) }
    var rootWin by remember { mutableStateOf(Offset.Zero) }
    var chipCenter by remember { mutableStateOf(Offset.Zero) }
    val shown by animateIntAsState(vm.localTotal, tween(900), label = "total")

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootWin = it.positionInWindow() }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.onGloballyPositioned { c ->
                        val p = c.positionInWindow()
                        chipCenter = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                    }
                ) { Pill("⭐ " + shown) }
                Spacer(Modifier.weight(1f))
                RoundIconButton("⚙️") { vm.openSettings() }
            }
            BouncingK(Modifier.fillMaxWidth().height(200.dp))
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LobbyCard(
                        Modifier.weight(1f).height(170.dp), "🎯",
                        if (so) "Ciyaar" else "Play",
                        if (so) "Offline • liis la'aan" else "Offline • no ranking",
                        Color(0xFF7B5CFF), Color(0xFF3A2BA8), null
                    ) { vm.startQuiz() }
                    LobbyCard(
                        Modifier.weight(1f).height(170.dp), "🏆",
                        if (so) "Liiska" else "Leaderboard",
                        if (so) "Kaalintaada" else "Your rank",
                        Color(0xFFFFB347), Color(0xFFD9772B), null
                    ) { vm.openBoard() }
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LobbyCard(
                        Modifier.weight(1f).height(170.dp), "⚔️",
                        "Online",
                        if (so) "Ka dheeli qof dhab ah" else "Duel a real player",
                        Color(0xFFFF5C7A), Color(0xFFB5179E),
                        if (vm.showNew) "NEW" else null
                    ) { vm.openDuel() }
                    LobbyCard(
                        Modifier.weight(1f).height(170.dp), "👥",
                        if (so) "Saaxiibo" else "Friends",
                        if (so) "Dhawaan" else "Coming soon",
                        Color(0xFF2EC4B6), Color(0xFF1B7F8C), null
                    ) { showFriends = true }
                }
            }
        }
        if (vm.pendingFly > 0) {
            StarFlight(vm.pendingFly, { chipCenter - rootWin }) { vm.commitFly() }
        }
        if (showFriends) {
            FriendsDialog(so) { showFriends = false }
        }
    }
}

@Composable
private fun BouncingK(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "k")
    val h by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "kh"
    )
    Box(modifier, contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .padding(bottom = 6.dp)
                .width(170.dp)
                .height(28.dp)
                .graphicsLayer {
                    scaleX = 1f - 0.3f * h
                    alpha = 0.9f - 0.45f * h
                }
                .background(Brush.radialGradient(listOf(Color(0xAA000000), Color.Transparent)), CircleShape)
        )
        Box(
            Modifier
                .padding(bottom = 22.dp)
                .offset { IntOffset(0, (-h * 70.dp.toPx()).toInt()) }
                .graphicsLayer {
                    scaleY = 0.88f + 0.12f * h
                    scaleX = 1.12f - 0.12f * h
                }
                .size(96.dp)
                .background(
                    Brush.linearGradient(listOf(Color(0xFFFFE08A), Gold, Color(0xFFE59B00))),
                    CircleShape
                )
                .border(3.dp, Color(0xAAFFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("K", fontSize = 60.sp, fontWeight = FontWeight.Black, color = Ink)
        }
    }
}

@Composable
private fun LobbyCard(
    modifier: Modifier,
    emoji: String,
    title: String,
    subtitle: String,
    c1: Color,
    c2: Color,
    badge: String?,
    onClick: () -> Unit
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "card"
    )
    Box(
        modifier
            .scale(sc)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(c1, c2)))
            .border(1.5.dp, Color(0x77FFFFFF), RoundedCornerShape(26.dp))
            .clickable(interactionSource = src, indication = null) {
                Sfx.tap()
                onClick()
            }
            .padding(12.dp)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji, fontSize = 46.sp)
            Spacer(Modifier.height(6.dp))
            Txt(title, 20, FontWeight.Black)
            Spacer(Modifier.height(2.dp))
            Txt(subtitle, 12, color = Color(0xDDFFFFFF))
        }
        if (badge != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFFF1744))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) { Text(badge, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black) }
        }
    }
}

@Composable
private fun FriendsDialog(so: Boolean, onClose: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        Sfx.pop()
        appear.animateTo(1f, spring(dampingRatio = 0.6f))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xAA000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .padding(28.dp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                    alpha = appear.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3A2BA8), Color(0xFF1B1464))))
                .border(2.dp, Gold, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    RoundIconButton("✕") { onClose() }
                }
                Txt("🛠️", 54)
                Spacer(Modifier.height(10.dp))
                Txt(
                    if (so) "Waxaa ku socota shaqo farsamo. Adeeg goor dhow ayaad heli doontaa. Fadlan dulqaado."
                    else "Technical work is in progress. You will get this service soon. Please be patient.",
                    18, FontWeight.SemiBold
                )
                Spacer(Modifier.height(20.dp))
                GoldButton(if (so) "Dib u noqo" else "Back") { onClose() }
            }
        }
    }
}

// ---------------- Reward dialog + xiddigaha ----------------
@Composable
fun RewardDialog(vm: GameViewModel) {
    val r = vm.reward ?: return
    val so = vm.somali
    val appear = remember(r) { Animatable(0f) }
    var go by remember(r) { mutableStateOf(false) }
    val shown by animateIntAsState(if (go) r.points else 0, tween(900), label = "reward")
    LaunchedEffect(r) {
        Sfx.pop()
        go = true
        appear.animateTo(1f, spring(dampingRatio = 0.55f))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xBB000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .padding(28.dp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                    alpha = appear.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF4B35C9), Color(0xFF1B1464))))
                .border(2.5.dp, Gold, RoundedCornerShape(30.dp))
                .padding(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt("🌟", 56)
                Spacer(Modifier.height(6.dp))
                Txt(if (so) "Dhibco ayaad heshay!" else "You earned points!", 20, FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Txt("+" + shown, 64, FontWeight.Black, Gold)
                if (r.info.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Txt(
                        if (r.online) (if (so) "Online vs " else "Online vs ") + r.info
                        else r.info + (if (so) " jawaab sax ah" else " correct"),
                        15, color = Soft
                    )
                }
                Spacer(Modifier.height(20.dp))
                GoldButton(if (so) "Mahadsanid" else "Thanks") { vm.claimReward() }
            }
        }
    }
}

@Composable
private fun StarFlight(count: Int, to: () -> Offset, onDone: () -> Unit) {
    val n = count.coerceIn(8, 20)
    val prog = remember { List(n) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        coroutineScope {
            for (i in 0 until n) {
                launch {
                    delay(i * 80L)
                    prog[i].animateTo(1f, tween(800, easing = FastOutSlowInEasing))
                    if (i % 2 == 0) Sfx.coin()
                }
            }
        }
        onDone()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val cx = constraints.maxWidth / 2f
        val cy = constraints.maxHeight / 2f
        for (i in 0 until n) {
            val ang = i * 2.399f
            val rad = 40f + (i % 5) * 35f
            val sx = cx + cos(ang) * rad
            val sy = cy + sin(ang) * rad
            Text(
                "⭐",
                fontSize = 28.sp,
                modifier = Modifier
                    .offset {
                        val p = prog[i].value
                        val t = to()
                        val x = sx + (t.x - sx) * p
                        val y = sy + (t.y - sy) * p - sin(p * 3.1416f) * 120f
                        IntOffset(x.toInt(), y.toInt())
                    }
                    .graphicsLayer {
                        val p = prog[i].value
                        alpha = if (p <= 0f) 0f else 1f - 0.3f * p
                        scaleX = 1.3f - 0.6f * p
                        scaleY = 1.3f - 0.6f * p
                    }
            )
        }
    }
}
