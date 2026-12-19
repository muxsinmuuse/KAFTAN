package com.kaftan.game

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.sin
import kotlin.random.Random

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

private fun mb(b: Long): String = String.format(Locale.US, "%.1f", b / 1048576.0)

@Composable
fun UpdateOverlay(vm: GameViewModel) {
    val u = vm.update ?: return
    if (vm.updatePage) {
        UpdatePage(vm, u)
    } else if (vm.screen == Screen.LOBBY && vm.reward == null) {
        UpdateDialog(vm)
    }
}

@Composable
private fun UpdateDialog(vm: GameViewModel) {
    val so = vm.somali
    val ctx = LocalContext.current
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        Sfx.pop()
        appear.animateTo(1f, spring(dampingRatio = 0.6f))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .padding(26.dp)
                .graphicsLayer {
                    scaleX = appear.value
                    scaleY = appear.value
                    alpha = appear.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF4B35C9), Color(0xFF1B1464))))
                .border(2.dp, Gold, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Txt("🎁", 58)
                Spacer(Modifier.height(10.dp))
                Txt(
                    if (so) "Cusboonaysiin cusub ayaa diyaar ah" else "A new update is available",
                    20, FontWeight.Black, Gold
                )
                Spacer(Modifier.height(10.dp))
                Txt(if (so) "Waxa cusub:" else "What's new:", 14, FontWeight.Bold, Soft)
                Spacer(Modifier.height(6.dp))
                val notes = vm.update?.let { if (so) it.so else it.en } ?: ""
                Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Txt(notes, 16, FontWeight.SemiBold)
                }
                Spacer(Modifier.height(22.dp))
                GoldButton("Update") { vm.beginUpdate() }
                Spacer(Modifier.height(10.dp))
                GhostButton("Exit") { ctx.findActivity()?.finishAffinity() }
            }
        }
    }
}

@Composable
private fun UpdatePage(vm: GameViewModel, u: UpdateInfo) {
    val so = vm.somali
    var open by remember { mutableStateOf(false) }
    var original by remember { mutableStateOf(true) }
    val total = if (u.size > 0) u.size else 1L
    val frac = (vm.updateBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val anim by animateFloatAsState(frac, tween(300), label = "dl")

    val t = rememberInfiniteTransition(label = "upd")
    val bounce by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bounce"
    )
    val shine by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shine"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0F0838), Color(0xFF2A1A85), Color(0xFF6A2BB8))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
    ) {
        FloatingStuff()
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(30.dp))
            Txt(if (so) "Cusboonaysiin" else "Updating", 28, FontWeight.Black, Gold)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .offset { IntOffset(0, (-bounce * 24.dp.toPx()).toInt()) }
                    .size(120.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFFFE08A), Gold, Color(0xFFE59B00))), CircleShape)
                    .border(3.dp, Color(0xAAFFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("⬇", fontSize = 64.sp, color = Ink, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(34.dp))

            // progress
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Glass)
                    .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(13.dp))
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(anim)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFFFE08A), Gold, Color(0xFFE59B00))))
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.25f)
                            .graphicsLayer { translationX = shine * 900f - 100f }
                            .background(Color(0x55FFFFFF))
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Txt(
                mb(vm.updateBytes) + " MB / " + mb(u.size) + " MB  •  " + (anim * 100f).toInt() + "%",
                16, FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Txt(
                when (vm.updateStage) {
                    1 -> if (so) "Waa la soo dajinayaa..." else "Downloading..."
                    2 -> if (so) "Waa diyaar. Riix Install." else "Ready. Tap Install."
                    else -> if (so) "Dhibaato ayaa dhacday. Isku day mar kale." else "Something went wrong. Try again."
                },
                15, color = Soft
            )
            if (vm.updateStage == 2) {
                Spacer(Modifier.height(14.dp))
                GoldButton("Install") { vm.installNow() }
            } else if (vm.updateStage == 3) {
                Spacer(Modifier.height(14.dp))
                GoldButton(if (so) "Isku day mar kale" else "Retry") { vm.retryUpdate() }
            }
            Spacer(Modifier.weight(1f))

            // maxaa cusub
            Column(Modifier.fillMaxWidth().glass(18).padding(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable {
                        Sfx.tap()
                        open = !open
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (so) "Maxaa cusub?" else "What's new?",
                        color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(if (open) "▲" else "▼", color = Gold, fontSize = 18.sp)
                }
                if (open) {
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.fillMaxWidth().height(110.dp).verticalScroll(rememberScrollState())) {
                        Text(
                            if (original) u.so else u.en,
                            color = Soft, fontSize = 15.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (original) (if (so) "Eeg tarjumaadda" else "See translation")
                        else (if (so) "Eeg asalka" else "See original"),
                        color = Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            Sfx.tap()
                            original = !original
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun FloatingStuff() {
    val items = remember {
        val rnd = Random(11)
        val icons = listOf("⭐", "🎮", "🏆", "⚡", "🎁", "✨", "🚀")
        List(16) { i -> Triple(icons[i % icons.size], rnd.nextFloat(), rnd.nextFloat()) }
    }
    val t = rememberInfiniteTransition(label = "float")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "p"
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        for ((i, item) in items.withIndex()) {
            val icon = item.first
            val xf = item.second
            val ph = item.third
            Text(
                icon,
                fontSize = (18 + (i % 4) * 6).sp,
                modifier = Modifier
                    .offset {
                        val f = (p + ph) % 1f
                        val x = w * xf + sin(f * 12.566f) * 24f
                        val y = h * (1f - f) - 40f
                        IntOffset(x.toInt(), y.toInt())
                    }
                    .graphicsLayer {
                        val f = (p + ph) % 1f
                        alpha = sin(f * 3.1416f)
                    }
            )
        }
    }
}
