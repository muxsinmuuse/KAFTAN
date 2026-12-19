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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
            if (vm.needName) {
                Box(Modifier.fillMaxWidth().glass(14).padding(12.dp), contentAlignment = Alignment.Center) {
                    Txt(
                        if (so) "Fadlan geli magacaaga (2+ xaraf) si aad u ciyaarto online." else "Please enter your name (2+ letters) to play online.",
                        15, FontWeight.SemiBold, Gold
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            Label(if (so) "Magacaaga" else "Your name")
            OutlinedTextField(
                value = vm.name,
                onValueChange = { vm.updateName(it) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Color(0x88FFFFFF),
                    cursorColor = Gold
                )
            )

            Spacer(Modifier.height(18.dp))
            Label(if (so) "Calanka (liiska hormuudka)" else "Flag (shown on leaderboard)")
            for (row in FLAGS.chunked(5)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (f in row) {
                        val sel = f == vm.flag
                        Box(
                            Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (sel) Color(0x44FFC857) else Glass)
                                .border(if (sel) 2.dp else 1.dp, if (sel) Gold else Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                                .clickable {
                                    Sfx.tap()
                                    vm.updateFlag(f)
                                },
                            contentAlignment = Alignment.Center
                        ) { Text(f, fontSize = 28.sp) }
                    }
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
            Label(if (so) "Cusboonaysiin (v2.4)" else "What's new (v2.4)")
            Column(Modifier.fillMaxWidth().glass(16).padding(14.dp)) {
                val items = if (so) listOf(
                    "• Kaararka lobby-ga waa afar gees isle'eg",
                    "• Offline: 10 ilbiriqsi, jawaabta waad beddeli kartaa",
                    "• Dhibcuhu waxay ku darmaan marka ciyaartu dhamaato",
                    "• Badhanka joojinta (pause) iyo guri madow",
                    "• Online: raadi qof, tuur lambar, 3 su'aalood oo dheeraad ah",
                    "• 399 su'aalood oo cusub (caadi + adag)"
                ) else listOf(
                    "• Lobby cards are now equal squares",
                    "• Offline: 10 seconds, you can change your answer",
                    "• Points are added only when the game ends",
                    "• Pause button and a black home icon",
                    "• Online: find a person, roll a number, 3 extra questions",
                    "• 399 new questions (normal + advanced)"
                )
                for (t in items) {
                    Text(t, color = Soft, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        GoldButton(if (so) "Kaydi oo dib u noqo" else "Save & back") { vm.onBack() }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text, color = Gold, fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}
