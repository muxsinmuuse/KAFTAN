package com.kaftan.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
fun SettingsScreen(vm: GameViewModel) {
    val so = vm.somali
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
            HomeButton { vm.onBack() }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Txt("⚙️ " + (if (so) "Dejinta" else "Settings"), 24, FontWeight.Black, Gold)
            }
            Spacer(Modifier.width(44.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(16.dp))
            Label("Username")
            Column(Modifier.fillMaxWidth().glass(16).padding(14.dp)) {
                if (vm.nameOk) {
                    Text(vm.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    if (vm.daysLeft > 0) {
                        Text(
                            if (so) "Waad bedeli kartaa " + vm.daysLeft + " maalmood kadib."
                            else "You can change it in " + vm.daysLeft + " days.",
                            color = Soft, fontSize = 14.sp
                        )
                    } else {
                        GhostButton(if (so) "Beddel username" else "Change username") {
                            vm.openUsername(Screen.SETTINGS, false)
                        }
                    }
                } else {
                    Text(
                        if (so) "Weli username ma samaysan." else "You have not created a username yet.",
                        color = Soft, fontSize = 14.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    GoldButton(if (so) "Samee username" else "Create username") {
                        vm.openUsername(Screen.SETTINGS, false)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Label(if (so) "Calanka (liiska hormuudka)" else "Flag (shown on leaderboard)")
            val flagRows = androidx.compose.runtime.remember { FLAGS.chunked(6) }
            for (row in flagRows) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (f in row) {
                        val sel = f == vm.flag
                        Box(
                            Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) Color(0x44FFC857) else Glass)
                                .border(if (sel) 2.dp else 1.dp, if (sel) Gold else Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                                .clickable {
                                    Sfx.tap()
                                    vm.updateFlag(f)
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(f, fontSize = 26.sp) }
                    }
                    for (k in row.size until 6) Spacer(Modifier.size(46.dp))
                }
            }

            Spacer(Modifier.height(18.dp))
            Label(if (so) "Codka" else "Sound")
            Row(
                Modifier.fillMaxWidth().glass(16).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    (if (vm.sound) "🔊 " else "🔇 ") + (if (so) (if (vm.sound) "Cod: On" else "Cod: Off") else (if (vm.sound) "Sound: On" else "Sound: Off")),
                    color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = vm.sound,
                    onCheckedChange = {
                        vm.changeSound(it)
                        Sfx.tap()
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Ink, checkedTrackColor = Gold)
                )
            }

            Spacer(Modifier.height(18.dp))
            Label(if (so) "Luuqadda" else "Language")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LangChip("Soomaali", so) { vm.setLanguage(true) }
                LangChip("English", !so) { vm.setLanguage(false) }
            }

            Spacer(Modifier.height(22.dp))
            Label(if (so) "Cusboonaysiin (v3.0)" else "What's new (v3.0)")
            Column(Modifier.fillMaxWidth().glass(16).padding(14.dp)) {
                val items = if (so) listOf(
                    "• Raadinta: kaararka waaweyn, kaarka ka-dheelaha ayaa soo muuqda marka la helo",
                    "• Tuurashada falaar wareegaysa",
                    "• Internet daciif: 20 ilbiriqsi, kadib ciyaarta way dhamaanaysaa (Forfeit)",
                    "• Joojin: codsi ✅ / ❌, 50 ilbiriqsi kadib is-furmaysaa",
                    "• Offline: jawaabta isla markiiba ayaa lagu tusaa"
                ) else listOf(
                    "• Finding a person: bigger cards, opponent card shown when found",
                    "• Spinning arrow roll",
                    "• Weak internet: 20 seconds, then the game ends (Forfeit)",
                    "• Pause: request ✅ / ❌, auto-resume after 50 seconds",
                    "• Offline: answers are shown instantly"
                )
                for (t in items) {
                    Text(t, color = Soft, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        GoldButton(if (so) "Dib u noqo" else "Back") { vm.onBack() }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text, color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}
