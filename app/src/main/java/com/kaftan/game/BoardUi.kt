package com.kaftan.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BoardScreen(vm: GameViewModel) {
    val so = vm.somali
    val myUid = Online.uid()
    val list = vm.board
    val listState = rememberLazyListState()
    val me = vm.myEntry
    val myIdx = if (list != null && myUid != null) list.indexOfFirst { it.uid == myUid } else -1

    // jiid hoos (pull-to-refresh)
    var pull by remember { mutableFloatStateOf(0f) }
    val threshold = with(LocalDensity.current) { 90.dp.toPx() }
    val conn = remember(vm) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag) {
                    if (available.y > 0f) pull += available.y else if (available.y < 0f) pull = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull >= threshold && !vm.boardLoading) vm.refreshBoard()
                pull = 0f
                return Velocity.Zero
            }
        }
    }

    // Kaalintayda: ka muuqataa kaliya marka safkaygu shaashadda ka qarsoon yahay
    val visibleIdx by remember { derivedStateOf { listState.layoutInfo.visibleItemsInfo.map { it.index } } }
    val pinned: Int = when {
        me == null -> 0
        myIdx < 0 -> 2
        myIdx in visibleIdx -> 0
        myIdx < (visibleIdx.firstOrNull() ?: 0) -> 1
        else -> 2
    }

    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
            HomeButton { vm.goLobby() }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Txt("🏆 " + (if (so) "Liiska hormuudka" else "Leaderboard"), 24, FontWeight.Black, Gold)
            }
            Spacer(Modifier.width(44.dp))
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.weight(1f).fillMaxWidth().nestedScroll(conn)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 40.dp, bottom = 96.dp)
            ) {
                if (!Online.available) {
                    item {
                        Box(Modifier.fillParentMaxHeight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Txt(
                                if (so) "Online lama helin. Firebase weli lama xirin." else "Online is not available. Firebase is not set up yet.",
                                16
                            )
                        }
                    }
                } else if (list == null) {
                    item {
                        Box(Modifier.fillParentMaxHeight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (vm.boardLoading) {
                                CircularProgressIndicator(color = Gold)
                            } else {
                                Txt(
                                    if (so) "Liiska lama soo qaadi karin. Hubi internetka, kadibna hoos jiid." else "Could not load the list. Check your internet, then pull down.",
                                    16
                                )
                            }
                        }
                    }
                } else if (list.isEmpty()) {
                    item {
                        Box(Modifier.fillParentMaxHeight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Txt(if (so) "Weli cidina ma jirto. Noqo kii ugu horreeya!" else "No players yet. Be the first!", 16)
                        }
                    }
                } else {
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
                            if (e.flag.isNotEmpty()) {
                                Text(e.flag, fontSize = 22.sp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                e.name, color = Color.White, fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(e.total.toString(), color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
            // tilmaame jiid / loading
            if (vm.boardLoading && list != null) {
                CircularProgressIndicator(
                    Modifier.align(Alignment.TopCenter).padding(top = 6.dp).height(28.dp),
                    color = Gold, strokeWidth = 3.dp
                )
            } else if (pull > 0f) {
                Text(
                    if (pull >= threshold) (if (so) "⬇ Sii daa si aad u cusboonaysiiso" else "⬇ Release to refresh")
                    else (if (so) "⬇ Hoos jiid" else "⬇ Pull down"),
                    color = Soft, fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                )
            }
            AnimatedVisibility(
                visible = pinned == 1,
                modifier = Modifier.align(Alignment.TopCenter),
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut()
            ) { MyRankCard(vm) }
            AnimatedVisibility(
                visible = pinned == 2,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) { MyRankCard(vm) }
        }
    }
}

/** Kaarka kaalintayda (dhejiyaa) - ka muuqda marka safkaygu qarsoon yahay. */
@Composable
private fun MyRankCard(vm: GameViewModel) {
    val so = vm.somali
    val me = vm.myEntry
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xEE3B2410))
            .border(2.dp, Gold, RoundedCornerShape(22.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(vm.name, 46, Gold)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                vm.flag + " " + vm.name.trim(), color = Color.White, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text((if (so) "Dhibco: " else "Points: ") + (me?.total ?: 0L), color = Soft, fontSize = 14.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (so) "Kaalin" else "Rank", color = Soft, fontSize = 12.sp)
            Text(
                if (vm.myRank > 0) "#" + vm.myRank else "--",
                color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Black
            )
        }
    }
}
