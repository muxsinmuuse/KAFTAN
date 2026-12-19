package com.kaftan.game

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

val Gold = Color(0xFFFFC857)
val Ink = Color(0xFF0B0720)
val Glass = Color(0x22FFFFFF)
val Good = Color(0xFF2ECC71)
val Bad = Color(0xFFE74C3C)
val Soft = Color(0xCCFFFFFF)

private class Star(val x: Float, val y: Float, val r: Float, val phase: Float)

/** Background-ka ciyaarta: gradient, nalal waaweyn oo socda iyo xiddigo dhalaalaya. */
@Composable
fun GameBackground(variant: Int = 0) {
    val pal = when (variant) {
        1 -> listOf(Color(0xFF04202B), Color(0xFF0B4F6C), Color(0xFF1B8DA6))   // offline: buluug-cagaar
        2 -> listOf(Color(0xFF2B0716), Color(0xFF6B1240), Color(0xFFB5223F))   // online: casaan-guduud
        3 -> listOf(Color(0xFF070B26), Color(0xFF1B2A6B), Color(0xFF3F51B5))   // quiz: buluug mugdi
        4 -> listOf(Color(0xFF241104), Color(0xFF63360B), Color(0xFFB5651D))   // liiska: bunni-dahab
        5 -> listOf(Color(0xFF0E1118), Color(0xFF222A3A), Color(0xFF3B4A63))   // settings: bir-mugdi
        else -> listOf(Color(0xFF0F0838), Color(0xFF2A1A85), Color(0xFF6A2BB8)) // lobby: guduud
    }
    val c0 by animateColorAsState(pal[0], tween(700), label = "bg0")
    val c1 by animateColorAsState(pal[1], tween(700), label = "bg1")
    val c2 by animateColorAsState(pal[2], tween(700), label = "bg2")
    val stars = remember {
        val rnd = Random(7)
        List(48) { Star(rnd.nextFloat(), rnd.nextFloat(), 1.2f + rnd.nextFloat() * 2.4f, rnd.nextFloat()) }
    }
    val t = rememberInfiniteTransition(label = "bg")
    val tw by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "tw"
    )
    val drift by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(c0, c1, c2)))
        val orbs = listOf(
            Triple(Offset(w * (0.15f + 0.12f * drift), h * 0.2f), w * 0.55f, Color(0x55FFC857)),
            Triple(Offset(w * (0.9f - 0.15f * drift), h * 0.45f), w * 0.6f, Color(0x4400C2FF)),
            Triple(Offset(w * (0.3f + 0.2f * drift), h * 0.85f), w * 0.7f, Color(0x44FF4FA3))
        )
        for (o in orbs) {
            drawCircle(
                brush = Brush.radialGradient(listOf(o.third, Color.Transparent), center = o.first, radius = o.second),
                radius = o.second,
                center = o.first
            )
        }
        for (s in stars) {
            val a = 0.25f + 0.75f * abs(sin((tw + s.phase) * 2f * PI.toFloat()))
            drawCircle(Color.White.copy(alpha = a), radius = s.r, center = Offset(s.x * w, s.y * h))
        }
    }
}

@Composable
fun Txt(
    text: String,
    size: Int,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Text(
        text,
        modifier = modifier,
        fontSize = size.sp,
        fontWeight = weight,
        color = color,
        textAlign = TextAlign.Center
    )
}

@Composable
fun GoldButton(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = {
            Sfx.tap()
            onClick()
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Gold,
            contentColor = Ink,
            disabledContainerColor = Color(0x55FFC857),
            disabledContentColor = Ink
        )
    ) { Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun GhostButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = {
            Sfx.tap()
            onClick()
        },
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
    ) { Text(label, fontSize = 16.sp) }
}

@Composable
fun RoundIconButton(symbol: String, onClick: () -> Unit) {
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
    ) { Text(symbol, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun LangChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Gold else Glass, tween(250), label = "chip")
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable {
                Sfx.tap()
                onClick()
            }
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        Text(label, color = if (selected) Ink else Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Pill(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Glass)
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

fun Modifier.glass(radius: Int = 20): Modifier =
    this
        .clip(RoundedCornerShape(radius.dp))
        .background(Glass)
        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(radius.dp))

@Composable
fun OptionButton(text: String, state: Int, enabled: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        when (state) {
            1 -> Good
            2 -> Bad
            3 -> Color(0x0DFFFFFF)
            4 -> Color(0x66FFC857)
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
            .border(if (state == 4) 2.dp else 1.dp, if (state == 4) Gold else Color(0x33FFFFFF), RoundedCornerShape(16.dp))
            .clickable(enabled = enabled && (state == 0 || state == 4)) { onClick() }
            .padding(vertical = 16.dp, horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun Avatar(name: String, size: Int = 56, ring: Color = Gold) {
    val letter = name.trim().take(1).uppercase().ifEmpty { "?" }
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF8A6BFF), Color(0xFF2B1B8A))))
            .border(3.dp, ring, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(letter, color = Color.White, fontSize = (size * 0.42f).sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun PlayerBar(name: String, flag: String, label: String, ring: Color, active: Boolean = false) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.horizontalGradient(listOf(Color(0x40FFFFFF), Color(0x14FFFFFF))))
            .border(if (active) 3.dp else 1.dp, if (active) ring else Color(0x44FFFFFF), RoundedCornerShape(24.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name, 52, ring)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = Soft, fontSize = 12.sp)
        }
        Text(flag, fontSize = 30.sp)
    }
}

/**
 * Calaamad kaalin: 1 = dahab (taaj), 2-3 = dahab huruud ah, 4-5 = jawharad madow,
 * 6+ = lambar caadi ah (goobo iyo naqshad la'aan).
 */
@Composable
fun RankBadge(rank: Int) {
    if (rank <= 0) return
    if (rank > 5) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Text(rank.toString(), color = Soft, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        return
    }
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        if (rank <= 3) {
            val c1 = if (rank == 1) Color(0xFFFFF3A0) else Color(0xFFFFEB3B)
            val c2 = if (rank == 1) Color(0xFFC77D00) else Color(0xFFFBC02D)
            val ring = if (rank == 1) Color(0xFFFFFBD6) else Color(0xFFFFF176)
            val ink = if (rank == 1) Color(0xFF3A2400) else Color(0xFF5A4300)
            Box(
                Modifier
                    .size(38.dp)
                    .background(Brush.linearGradient(listOf(c1, c2)), CircleShape)
                    .border(2.dp, ring, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(rank.toString(), color = ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
            if (rank == 1) {
                Text(
                    "\uD83D\uDC51",
                    fontSize = 15.sp,
                    modifier = Modifier.align(Alignment.TopCenter).offset { IntOffset(0, -14) }
                )
            }
        } else {
            Canvas(Modifier.size(40.dp)) {
                val w = size.width
                val h = size.height
                val gem = Path().apply {
                    moveTo(w * 0.25f, h * 0.12f)
                    lineTo(w * 0.75f, h * 0.12f)
                    lineTo(w * 0.98f, h * 0.40f)
                    lineTo(w * 0.5f, h * 0.96f)
                    lineTo(w * 0.02f, h * 0.40f)
                    close()
                }
                drawPath(
                    gem,
                    Brush.linearGradient(
                        listOf(Color(0xFF55555F), Color(0xFF050508)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )
                drawPath(gem, Color(0xFFB9B9C9), style = Stroke(width = 2f))
                val facet = Color(0x88FFFFFF)
                drawLine(facet, Offset(w * 0.02f, h * 0.40f), Offset(w * 0.98f, h * 0.40f), 1.5f)
                drawLine(facet, Offset(w * 0.25f, h * 0.12f), Offset(w * 0.38f, h * 0.40f), 1.5f)
                drawLine(facet, Offset(w * 0.75f, h * 0.12f), Offset(w * 0.62f, h * 0.40f), 1.5f)
                drawLine(facet, Offset(w * 0.38f, h * 0.40f), Offset(w * 0.5f, h * 0.96f), 1.5f)
                drawLine(facet, Offset(w * 0.62f, h * 0.40f), Offset(w * 0.5f, h * 0.96f), 1.5f)
                val shine = Path().apply {
                    moveTo(w * 0.27f, h * 0.15f)
                    lineTo(w * 0.45f, h * 0.15f)
                    lineTo(w * 0.36f, h * 0.37f)
                    close()
                }
                drawPath(shine, Color(0x55FFFFFF))
            }
            Text(
                rank.toString(),
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.offset { IntOffset(0, 3) }
            )
        }
    }
}

/** Coin jaale ah, dhexdeeda "P" (points). */
@Composable
fun Coin(size: Int = 24) {
    Box(
        Modifier
            .size(size.dp)
            .background(
                Brush.linearGradient(listOf(Color(0xFFFFE680), Color(0xFFFFB800), Color(0xFFE08A00))),
                CircleShape
            )
            .border((size / 12f).coerceAtLeast(1.5f).dp, Color(0xFFB36B00), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size((size * 0.72f).dp).border(1.dp, Color(0x77FFFFFF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("P", fontSize = (size * 0.46f).sp, fontWeight = FontWeight.Black, color = Color(0xFF7A4A00))
        }
    }
}

@Composable
fun CoinBox(modifier: Modifier) {
    Box(modifier) { Coin(30) }
}

@Composable
fun PointsPill(value: String) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Glass)
            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(50))
            .padding(start = 8.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Coin(24)
        Spacer(Modifier.width(8.dp))
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** Dhibcaha kore: booskiisa waa la xusuustaa si xiddigaha ugu duulaan. */
@Composable
fun TrackedPointsPill(vm: GameViewModel) {
    Box(
        Modifier.onGloballyPositioned { c ->
            val p = c.positionInWindow()
            vm.setChipCenter(Offset(p.x + 36f, p.y + c.size.height / 2f))
        }
    ) {
        PointsPill(vm.shownTotal.toString())
    }
}

@Composable
fun BlueButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = {
            Sfx.tap()
            onClick()
        },
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0A2A8C), contentColor = Color.White)
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

@Composable
fun SmallButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = {
            Sfx.tap()
            onClick()
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Ink),
        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
