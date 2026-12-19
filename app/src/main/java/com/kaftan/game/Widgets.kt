package com.kaftan.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

/** Badhanka guriga: guri madow oo la xardhay (ma aha emoji midab leh). */
@Composable
fun HomeButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(0xEEFFFFFF))
            .border(1.dp, Color(0x88FFFFFF), CircleShape)
            .clickable {
                Sfx.tap()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            val w = size.width
            val h = size.height
            val roof = Path().apply {
                moveTo(w * 0.5f, h * 0.06f)
                lineTo(w * 0.97f, h * 0.50f)
                lineTo(w * 0.83f, h * 0.50f)
                lineTo(w * 0.83f, h * 0.94f)
                lineTo(w * 0.17f, h * 0.94f)
                lineTo(w * 0.17f, h * 0.50f)
                lineTo(w * 0.03f, h * 0.50f)
                close()
            }
            drawPath(roof, Color.Black)
            drawRect(
                Color(0xEEFFFFFF),
                topLeft = Offset(w * 0.41f, h * 0.60f),
                size = Size(w * 0.18f, h * 0.34f)
            )
        }
    }
}

/** Badhanka joojinta (pause): laba xariiq. */
@Composable
fun PauseButton(onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Glass)
            .border(1.dp, Color(0x55FFFFFF), CircleShape)
            .clickable {
                Sfx.tap()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(18.dp)) {
            val w = size.width
            val h = size.height
            drawRect(Color.White, topLeft = Offset(w * 0.10f, h * 0.05f), size = Size(w * 0.30f, h * 0.90f))
            drawRect(Color.White, topLeft = Offset(w * 0.60f, h * 0.05f), size = Size(w * 0.30f, h * 0.90f))
        }
    }
}

/** Xariiqda kore ee bogagga: dhibcaha (bidix), guri (dhex-midig), setting (midig). */
@Composable
fun TopBar(vm: GameViewModel, onHome: (() -> Unit)?) {
    val shown by animateIntAsState(vm.localTotal, tween(900), label = "total")
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PointsPill(shown.toString())
        Spacer(Modifier.weight(1f))
        if (onHome != null) {
            HomeButton(onHome)
            Spacer(Modifier.width(10.dp))
        }
        RoundIconButton("⚙️") { vm.openSettings() }
    }
}

/** Daaqad macluumaad leh: X + badhan dib-u-laabasho. */
@Composable
fun InfoDialog(emoji: String, text: String, so: Boolean, onClose: () -> Unit) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.65f)) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .padding(28.dp)
                .graphicsLayer {
                    scaleX = 0.7f + 0.3f * appear.value
                    scaleY = 0.7f + 0.3f * appear.value
                    alpha = appear.value
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF3A2BA0), Color(0xFF170E52))))
                .border(2.dp, Gold, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    RoundIconButton("✕") { onClose() }
                }
                Txt(emoji, 56)
                Spacer(Modifier.height(10.dp))
                Txt(text, 18, FontWeight.Bold)
                Spacer(Modifier.height(18.dp))
                GhostButton(if (so) "Dib u noqo" else "Back") { onClose() }
            }
        }
    }
}

/** Bogga joojinta: Resume, Cod on/off, Exit. */
@Composable
fun PauseOverlay(vm: GameViewModel, online: Boolean, onResume: () -> Unit, onExit: () -> Unit) {
    val so = vm.somali
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, spring(dampingRatio = 0.65f)) }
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
            Txt(if (so) "Ciyaarta waa la joojiyay" else "Game paused", 22, FontWeight.Black, Gold)
            Spacer(Modifier.height(16.dp))
            GoldButton(if (so) "Sii wad (Resume)" else "Resume") { onResume() }
            Spacer(Modifier.height(10.dp))
            GhostButton(if (vm.sound) "🔊 Cod: On" else "🔇 Cod: Off") { vm.changeSound(!vm.sound) }
            Spacer(Modifier.height(10.dp))
            GhostButton(if (so) "Ka bax (Exit)" else "Exit") { onExit() }
            Spacer(Modifier.height(12.dp))
            Txt(
                if (online) {
                    if (so) "Haddii aad baxdo waad dhaafaysaa (forfeit) oo dhibco ma helaysid."
                    else "If you exit you forfeit and get no points."
                } else {
                    if (so) "Haddii aad baxdo, dhibcaha ciyaartan lama kordhin doono."
                    else "If you exit, this game's points are not added."
                },
                13,
                FontWeight.Normal,
                Soft
            )
        }
    }
}

/** Background firfircoon oo ciyaar u eg: astaamo ka sii kaca hoos ilaa sare. */
@Composable
fun GameBackdrop() {
    val items = remember {
        val rnd = Random(21)
        val icons = listOf("🎯", "⭐", "❓", "🏆", "💡", "🎮", "✨", "🧠")
        List(14) { i -> Triple(icons[i % icons.size], rnd.nextFloat(), rnd.nextFloat()) }
    }
    val t = rememberInfiniteTransition(label = "backdrop")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing)),
        label = "p"
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        items.forEachIndexed { i, it ->
            val prog = (p + it.third) % 1f
            val x = it.second * wPx * 0.9f + sin((prog * 6.28f) + i) * 22f
            val y = hPx * (1f - prog)
            Box(
                Modifier
                    .offset { IntOffset(x.toInt(), y.toInt()) }
                    .graphicsLayer { alpha = 0.18f + 0.22f * sin(prog * 3.14f) }
            ) {
                Txt(it.first, 30 + (i % 3) * 8)
            }
        }
    }
}
