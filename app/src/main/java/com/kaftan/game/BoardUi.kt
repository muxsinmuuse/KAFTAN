package com.kaftan.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BoardScreen(vm: GameViewModel) {
    val so = vm.somali
    val myUid = Online.uid()
    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
            HomeButton { vm.goLobby() }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Txt("🏆 " + (if (so) "Liiska hormuudka" else "Leaderboard"), 24, FontWeight.Black, Gold)
            }
            Spacer(Modifier.width(44.dp))
        }
        Spacer(Modifier.height(14.dp))

        // Kaarkaaga: magac, dhibco, kaalin
        val me = vm.myEntry
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Glass)
                .border(2.dp, Gold, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(vm.name, 52, Gold)
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(vm.flag + " " + vm.name.trim(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    (if (so) "Dhibco: " else "Points: ") + (me?.total ?: 0L),
                    color = Soft, fontSize = 14.sp
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (so) "Kaalin" else "Rank", color = Soft, fontSize = 12.sp)
                Text(
                    if (vm.myRank > 0) "#" + vm.myRank else "--",
                    color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val list = vm.board
            when {
                !Online.available -> Txt(
                    if (so) "Online lama helin. Firebase weli lama xirin." else "Online is not available. Firebase is not set up yet.",
                    16
                )
                vm.boardLoading -> CircularProgressIndicator(color = Gold)
                list == null -> Txt(
                    if (so) "Liiska lama soo qaadi karin. Hubi internetka." else "Could not load the list. Check your internet.",
                    16
                )
                list.isEmpty() -> Txt(
                    if (so) "Weli cidina ma jirto. Noqo kii ugu horreeya!" else "No players yet. Be the first!",
                    16
                )
                else -> LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(list) { i, e ->
                        val mine = e.uid == myUid
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (mine) Color(0x33FFC857) else Glass)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RankBadge(i + 1)
                            Spacer(Modifier.width(8.dp))
                            Text(e.flag, fontSize = 22.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                e.name, color = Color.White, fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)
                            )
                            Text(e.total.toString(), color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GhostButton(if (so) "🔄 Cusboonaysii" else "🔄 Refresh") { vm.refreshBoard() }
    }
}
