package com.kaftan.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Xiddigaha dhibcaha ayaa u duulaya dhibcaha kore. Waa overlay heer-app ah, sidaa darteed
 * wuu sii socdaa xitaa haddii qofku bog kale galo. Tirada kore (vm.shownTotal) waxay
 * isla markiiba raacdaa duulimaadka oo way isku mar dhamaadaan.
 */
@Composable
fun FlyOverlay(vm: GameViewModel) {
    val count = vm.flyCount
    if (count <= 0) return
    val id = vm.flyId
    val n = count.coerceIn(8, 20)
    var rootWin by remember { mutableStateOf(Offset.Zero) }
    val prog = remember(id) { List(n) { Animatable(0f) } }
    val rnd = remember(id) { List(n) { i -> (i * 37 % 11) / 11f - 0.5f } }

    LaunchedEffect(id) {
        coroutineScope {
            for (i in 0 until n) {
                launch {
                    delay(i * 80L)
                    prog[i].animateTo(1f, tween(800, easing = FastOutSlowInEasing))
                    if (i % 2 == 0) Sfx.coin()
                }
            }
        }
        vm.flyDone()
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootWin = it.positionInWindow() }
    ) {
        val startX = constraints.maxWidth / 2f
        val startY = constraints.maxHeight * 0.55f
        val target = vm.chipCenter - rootWin
        for (i in 0 until n) {
            val p = prog[i].value
            if (p <= 0f || p >= 1f) continue
            val x = startX + (target.x - startX) * p + sin(p * 3.1416f) * rnd[i] * 260f
            val y = startY + (target.y - startY) * p - sin(p * 3.1416f) * 140f
            CoinBox(
                Modifier
                    .offset { IntOffset((x - 30f).toInt(), (y - 30f).toInt()) }
                    .graphicsLayer {
                        val sc = 1f - 0.4f * p
                        scaleX = sc
                        scaleY = sc
                    }
            )
        }
    }
}
