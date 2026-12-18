package com.kaftan.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Intro: madow 2s -> K, A, F, T, A, N si tartiib ah u soo galaan -> 3s joogitaan
 * -> F iyo T way weynaadaan, xarfaha kale bidix/midig ayay u kala baxaan -> zoom.
 */
@Composable
fun IntroScreen(onDone: () -> Unit) {
    val letters = "KAFTAN"
    val appear = remember { List(6) { Animatable(0f) } }
    val split = remember { Animatable(0f) }
    val zoom = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(2000)
        for (i in 0 until 6) {
            launch { appear[i].animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            Sfx.letter()
            delay(650)
        }
        delay(3250)
        launch { split.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
        delay(900)
        zoom.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDone() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.graphicsLayer {
                val z = zoom.value
                scaleX = 1f + z * 7f
                scaleY = 1f + z * 7f
                alpha = 1f - z
            },
            horizontalArrangement = Arrangement.Center
        ) {
            for (i in 0 until 6) {
                val mid = i == 2 || i == 3
                val dir = if (i < 2) -1f else if (i > 3) 1f else 0f
                Text(
                    letters[i].toString(),
                    color = if (mid) Color.White else Color(0xFFFFC857),
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .graphicsLayer {
                            val a = appear[i].value
                            val sp = split.value
                            alpha = a * (1f - (if (mid) 0f else 0.85f * sp))
                            translationY = (1f - a) * 260f
                            translationX = dir * sp * 520f
                            val s = (0.4f + 0.6f * a) * (1f + (if (mid) 0.9f * sp else 0f))
                            scaleX = s
                            scaleY = s
                        }
                )
            }
        }
    }
}
