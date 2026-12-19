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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Bogga Offline: dhibcaha, guri, setting kor; qoraal dhex; "Bilow" hoos. */
@Composable
fun OfflineHomeScreen(vm: GameViewModel) {
    val so = vm.somali
    Box(Modifier.fillMaxSize()) {
        GameBackdrop()
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)) {
            TopBar(vm) { vm.goLobby() }
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Txt("🎯", 84)
                Spacer(Modifier.height(10.dp))
                Txt(if (so) "Ciyaarta Offline" else "Offline game", 30, FontWeight.Black, Gold)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().glass(24).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(
                        if (so) "10 su'aalood, mid walba 10 ilbiriqsi." else "10 questions, 10 seconds each.",
                        17,
                        FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Txt(
                        if (so) "Jawaabtaada waad beddeli kartaa ilaa wakhtigu dhamaado; kadib waxaa lagu tusayaa sax iyo khalad."
                        else "You can change your answer until time runs out; then you see right or wrong.",
                        15,
                        FontWeight.Normal,
                        Soft
                    )
                    Spacer(Modifier.height(8.dp))
                    Txt(
                        if (so) "Dhibcuhu waxay ku darmaan dhibcahaaga kore marka ciyaartu dhamaato."
                        else "Points are added to your top points when the game ends.",
                        15,
                        FontWeight.Normal,
                        Soft
                    )
                }
            }
            GoldButton(if (so) "Bilow" else "Start") { vm.startQuiz() }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Bogga Online: dhibcaha, guri, setting kor; qoraal dhex; labo badhan hoos. */
@Composable
fun OnlineHomeScreen(vm: GameViewModel) {
    val so = vm.somali
    var showRooms by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        GameBackdrop()
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 8.dp)) {
            TopBar(vm) { vm.goLobby() }
            Column(
                Modifier.weight(1f).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Txt("⚔️", 84)
                Spacer(Modifier.height(10.dp))
                Txt(if (so) "Online duel" else "Online duel", 30, FontWeight.Black, Gold)
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier.fillMaxWidth().glass(24).padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(
                        if (so) "Ku ciyaar qof dhab ah. Tuur lambar, jawaab su'aasha, oo dhibcaha ku kordhi liiska hormuudka."
                        else "Play a real person. Roll a number, answer the question, and climb the leaderboard.",
                        16,
                        FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Txt(
                        if (so) "10 su'aalood + 3 su'aalood oo dheeraad ah (aqoon guud). Haddii ka-dheelahaagu khaldamo, adiga ayaa fursad labaad helaya."
                        else "10 questions + 3 extra general-knowledge questions. If your opponent gets it wrong, you get a second chance.",
                        15,
                        FontWeight.Normal,
                        Soft
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BlueButton("Find a person", Modifier.weight(1f)) { vm.startFind() }
                BlueButton("Get rooms", Modifier.weight(1f)) { showRooms = true }
            }
            Spacer(Modifier.height(16.dp))
        }
        if (showRooms) {
            InfoDialog(
                "🚪",
                if (so) "Wax yar saacadaha soo socda waa diyaar" else "Ready in a few hours",
                so
            ) { showRooms = false }
        }
    }
}
