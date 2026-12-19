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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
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

/** Xariiq madow khafiif ah oo bar-ka kore ka duwaya background-ka bogga. */
fun Modifier.darkBand(): Modifier =
    this
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0x66000000))
        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(24.dp))
        .padding(horizontal = 8.dp, vertical = 6.dp)

/** Xariiqda kore ee bogagga: dhibcaha (bidix), guri (dhex-midig), setting (midig). */
@Composable
fun TopBar(vm: GameViewModel, onHome: (() -> Unit)?) {
    val shown by animateIntAsState(vm.localTotal, tween(900), label = "total")
    Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
        if (onHome != null) {
            HomeButton(onHome)
            Spacer(Modifier.width(10.dp))
        }
        PointsPill(shown.toString())
        Spacer(Modifier.weight(1f))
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

/** Naqshad firfircoon oo kaararka lobby-ga gadaashooda ah (4 nooc). */
@Composable
fun CardArt(kind: Int, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "cardArt")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "p"
    )
    val q by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "q"
    )
    val twoPi = 6.2832f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w * 0.5f, h * 0.5f)
        when (kind) {
            0 -> {
                // Ciyaar: wareegyo iyo xiddigo kor u kaca + iftiin dhaadheer oo gudbaya
                for (i in 0 until 10) {
                    val prog = (p * 1f + i * 0.173f) % 1f
                    val x = w * ((i * 0.37f + 0.08f) % 1f)
                    val y = h * (1.1f - prog * 1.3f)
                    val r = w * (0.025f + 0.02f * ((i * 5) % 4))
                    drawCircle(Color(0x30FFFFFF), r, Offset(x, y))
                    drawCircle(Color(0x66FFFFFF), r, Offset(x, y), style = Stroke(2f))
                }
                for (i in 0 until 6) {
                    val a = 0.25f + 0.75f * abs(sin((q + i * 0.17f) * 3.1416f))
                    val sx = w * ((i * 0.23f + 0.1f) % 1f)
                    val sy = h * ((i * 0.31f + 0.12f) % 1f)
                    drawLine(Color.White.copy(alpha = a * 0.7f), Offset(sx - 6f, sy), Offset(sx + 6f, sy), strokeWidth = 2.5f)
                    drawLine(Color.White.copy(alpha = a * 0.7f), Offset(sx, sy - 6f), Offset(sx, sy + 6f), strokeWidth = 2.5f)
                }
                val sx = (p * 2.4f - 0.7f) * w
                drawLine(Color(0x2EFFFFFF), Offset(sx, 0f), Offset(sx - w * 0.35f, h), strokeWidth = w * 0.10f)
            }
            1 -> {
                // Liiska: falaadho wareegaya + dhalaal + koob dahab ah
                for (k in 0 until 10) {
                    val ang = p * twoPi + k * (twoPi / 10f)
                    val end = Offset(c.x + cos(ang) * w, c.y + sin(ang) * w)
                    drawLine(Color(0x26FFFFFF), c, end, strokeWidth = w * 0.07f)
                }
                for (k in 1..3) {
                    val prog = (q + k * 0.33f) % 1f
                    drawCircle(Color.White.copy(alpha = (1f - prog) * 0.3f), w * 0.55f * prog, c, style = Stroke(3f))
                }
                for (i in 0 until 7) {
                    val a = 0.2f + 0.8f * abs(sin((q + i * 0.14f) * 3.1416f))
                    drawCircle(Color(0xFFFFF3B0).copy(alpha = a), 3.5f, Offset(w * ((i * 0.29f + 0.07f) % 1f), h * ((i * 0.43f + 0.1f) % 1f)))
                }
            }
            2 -> {
                // Online: radar + xariiqyo tamar leh
                for (k in 0 until 3) {
                    val prog = (p * 2f + k * 0.33f) % 1f
                    drawCircle(Color.White.copy(alpha = (1f - prog) * 0.38f), w * 0.75f * prog, c, style = Stroke(3.5f))
                }
                val ang = p * twoPi * 2f
                drawLine(Color(0x44FFFFFF), c, Offset(c.x + cos(ang) * w * 0.7f, c.y + sin(ang) * w * 0.7f), strokeWidth = 4f)
                for (i in 0 until 5) {
                    val prog = (p * 3f + i * 0.2f) % 1f
                    val y = h * prog
                    drawLine(Color.White.copy(alpha = 0.18f * (1f - prog)), Offset(0f, y), Offset(w, y - h * 0.18f), strokeWidth = 3f)
                }
                for (i in 0 until 4) {
                    val a = 0.3f + 0.7f * abs(sin((q + i * 0.25f) * 3.1416f))
                    drawCircle(Color(0xFFFFB3C7).copy(alpha = a), 4f, Offset(w * ((i * 0.31f + 0.12f) % 1f), h * ((i * 0.47f + 0.15f) % 1f)))
                }
            }
            else -> {
                // Saaxiibo: dhibco wareegaya + iftiin garaacaya
                drawCircle(
                    Color.White.copy(alpha = 0.10f + 0.10f * abs(sin(q * 3.1416f))),
                    w * (0.36f + 0.06f * q),
                    c
                )
                for (k in 0 until 7) {
                    val ang = p * twoPi + k * (twoPi / 7f)
                    val pos = Offset(c.x + cos(ang) * w * 0.40f, c.y + sin(ang) * h * 0.40f)
                    drawCircle(Color(0x40FFFFFF), w * 0.06f, pos)
                    drawCircle(Color(0x88FFFFFF), w * 0.06f, pos, style = Stroke(2f))
                }
                for (k in 0 until 5) {
                    val ang = -p * twoPi * 1.5f + k * (twoPi / 5f)
                    val pos = Offset(c.x + cos(ang) * w * 0.24f, c.y + sin(ang) * h * 0.24f)
                    drawCircle(Color(0x55FFFFFF), w * 0.03f, pos)
                }
            }
        }
    }
}
