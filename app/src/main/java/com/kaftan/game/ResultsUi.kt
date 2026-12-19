package com.kaftan.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Bogga natiijada ciyaarta offline: profile-kaaga, su'aalaha oo dhan, dhibcaha iyo wadarta. */
@Composable
fun ResultsScreen(vm: GameViewModel) {
    val so = vm.somali
    val shownName = if (vm.name.isBlank()) (if (so) "Adiga" else "You") else vm.name
    LaunchedEffect(Unit) { if (vm.score > 0) Sfx.win() }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "📋 " + (if (so) "Natiijada" else "Results"),
                color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = 8.dp)
            )
            Pill(vm.correctCount.toString() + "/" + vm.round.size)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().glass(18).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(shownName, 46, Gold)
            Spacer(Modifier.width(12.dp))
            Text(
                vm.flag + " " + shownName,
                color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().glass(18),
            contentPadding = PaddingValues(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(vm.quizLog) { i, q ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(if (q.correct) Color(0x222ECC71) else Color(0x22E74C3C))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text((i + 1).toString(), color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        q.text,
                        color = Color.White, fontSize = 14.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (q.correct) "✓" else "✗", color = if (q.correct) Good else Bad, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "+" + q.points,
                        color = if (q.points > 0) Gold else Soft,
                        fontSize = 15.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                (if (so) "Wadarta: " else "Total: ") + vm.score,
                color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.weight(1f)
            )
            SmallButton(if (so) "Xiga" else "Next") { vm.leaveResults() }
        }
    }
}
