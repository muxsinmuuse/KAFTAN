package com.kaftan.game

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------- Bog soo dhaweyn ----------------
private fun guide(so: Boolean): List<Pair<String, String>> =
    if (so) listOf(
        "🎯 Ciyaarta Offline" to "Ku ciyaar 10 su'aalood oo ku saabsan Soomaaliya, aqoonta guud, Ingiriisiga iyo sayniska. Su'aal kasta waxaad haysataa 10 ilbiriqsi; marka aad jawaab doorato isla markiiba waxaa lagu tusayaa sax ama khalad. Jawaab sax ah waa 10 dhibcood.",
        "⚔️ Online" to "Raadi qof dhab ah oo ka dheel. Mid ayaa tuuraya lambar, su'aasha ayaa soo baxda, kan jawaabaya ayaa dhibco helaya. Haddii uu khaldamo, kan kale ayaa fursad labaad helaya. Dhammaadka waxaa jira 3 su'aalood oo dheeraad ah.",
        "🏆 Liiska hormuudka" to "Dhibcaha aad online ku hesho waxay kuu kordhiyaan liiska hormuudka. Kaalintaada ayaa lagu tusaa kaar gaar ah. Hoos u jiid liiska si aad u cusboonaysiiso.",
        "⏸️ Joojin (Pause)" to "Ciyaarta waad joojin kartaa. Offline wakhtigu wuu istaagaa. Online, codsi ayaa loo diraa ka-dheelaha (aqbal ama diid), ama isla markiiba ayaa la joojiyaa inta u dhexeysa su'aalaha. Joojintu 50 ilbiriqsi kadib ayay is-furtaa.",
        "👤 Username" to "Waa inaad samaysaa username gaar ah. Waxaa lagu arkayaa liiska hormuudka iyo ciyaaraha online. Waad bedeli kartaa 14 maalmood kadib.",
        "🔄 Cusboonaysiin" to "Marka nooc cusub la sii daayo, ciyaarta ayaa ku wargelinaysa oo si toos ah u cusboonaysiin kartaa."
    ) else listOf(
        "🎯 Offline game" to "Play 10 questions about Somalia, general knowledge, English and science. You have 10 seconds for each question and you see right or wrong as soon as you pick. A correct answer is worth 10 points.",
        "⚔️ Online" to "Find a real person and compete. One player rolls a number, the question appears, and the player who answers earns points. If they get it wrong, the other player gets a second chance. There are 3 bonus questions at the end.",
        "🏆 Leaderboard" to "Points you earn online raise your place on the leaderboard. Your rank is shown on a special card. Pull the list down to refresh it.",
        "⏸️ Pause" to "You can pause the game. Offline, the timer stops. Online, a request is sent to your opponent (accept or reject), or the game pauses immediately between questions. A pause ends by itself after 50 seconds.",
        "👤 Username" to "You must create a unique username. It is shown on the leaderboard and in online games. You can change it after 14 days.",
        "🔄 Updates" to "When a new version is released the game tells you and can update itself."
    )

@Composable
fun WelcomeScreen(vm: GameViewModel) {
    val so = vm.somali
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33FFFFFF))
                        .clickable {
                            Sfx.tap()
                            menu = true
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🌐", fontSize = 22.sp)
                    Spacer(Modifier.width(6.dp))
                    Text("▼", color = Color.White, fontSize = 12.sp)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("English") },
                        onClick = {
                            vm.setLanguage(false)
                            menu = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Soomaali") },
                        onClick = {
                            vm.setLanguage(true)
                            menu = false
                        }
                    )
                }
            }
            Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Txt(if (so) "Soo dhawoow" else "Welcome", 30, FontWeight.Black, Gold, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .glass(22)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            for ((t, b) in guide(so)) {
                Column {
                    Text(t, color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(b, color = Color.White, fontSize = 15.sp, lineHeight = 21.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GoldButton(if (so) "Bilow (Get started)" else "Get started") { vm.goTerms() }
    }
}

// ---------------- Shuruudaha ----------------
@Composable
fun TermsScreen(vm: GameViewModel) {
    val so = vm.somali
    var a by remember { mutableStateOf(false) }
    var b by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Txt(if (so) "Shuruudaha isticmaalka" else "Terms of use", 26, FontWeight.Black, Gold, Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .glass(22)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val lines = if (so) listOf(
                "1. Ciyaartan waa madadaalo iyo waxbarasho. Ku ciyaar si daacad ah.",
                "2. Hal username ayaad leedahay. Ha isticmaalin magac cid kale ama magac xun.",
                "3. Ma ogola khiyaano, bots, ama isku day aad ku bedeshid dhibcaha si aan sharci ahayn. Akoonnada ku kala baxa waa la tirtiri karaa.",
                "4. Username-kaaga, calankaaga iyo dhibcahaaga waxaa dadka kale ugu muuqan doona liiska hormuudka iyo ciyaaraha online.",
                "5. Waxaan kaydinaa xog yar (username, calan, dhibco) si ciyaarta online u shaqeyso. Xogtaas lama iibiyo.",
                "6. Ciyaartu waxay isticmaali kartaa internet online-ka. Waxaa laga yaabaa in nooc cusub lagu qasbo marka la sii daayo."
            ) else listOf(
                "1. This game is for fun and learning. Play fairly.",
                "2. You get one username. Do not use someone else's name or an offensive name.",
                "3. Cheating, bots, or trying to change points unlawfully is not allowed. Accounts that do so may be removed.",
                "4. Your username, flag and points are visible to other players on the leaderboard and in online games.",
                "5. We store a small amount of data (username, flag, points) so online play works. This data is not sold.",
                "6. Online play uses the internet. A new version may be required when it is released."
            )
            for (l in lines) Text(l, color = Color.White, fontSize = 15.sp, lineHeight = 21.sp)
        }
        Spacer(Modifier.height(10.dp))
        CheckLine(a, if (so) "Waan akhriyay oo waan ogolahay shuruudaha isticmaalka." else "I have read and accept the terms of use.") { a = it }
        CheckLine(b, if (so) "Waan ogolahay in username-kayga, calankayga iyo dhibcahayga lagu muujiyo liiska hormuudka." else "I agree that my username, flag and points are shown on the leaderboard.") { b = it }
        Spacer(Modifier.height(8.dp))
        GoldButton(if (so) "Xiga" else "Next", a && b) { vm.goUsernameFromTerms() }
    }
}

@Composable
private fun CheckLine(checked: Boolean, text: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onChange(it) },
            colors = CheckboxDefaults.colors(
                checkedColor = Gold,
                uncheckedColor = Color.White,
                checkmarkColor = Ink
            )
        )
        Spacer(Modifier.width(4.dp))
        Text(text, color = Color.White, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

// ---------------- Samee username ----------------
@Composable
fun UsernameScreen(vm: GameViewModel) {
    val so = vm.somali
    val st = vm.unStatus
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        if (vm.onboarded) {
            Row(Modifier.fillMaxWidth().darkBand(), verticalAlignment = Alignment.CenterVertically) {
                HomeButton { vm.onBack() }
                Spacer(Modifier.width(10.dp))
                Text(
                    "👤 Username",
                    color = Gold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(44.dp))
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Txt("👤", 60)
            Spacer(Modifier.height(8.dp))
            Txt(
                if (so) "Samee username" else "Create username",
                26, FontWeight.Black, Gold, Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Txt(
                if (so) "3 ilaa 16 xaraf: a-z, 0-9, _ iyo ." else "3 to 16 characters: a-z, 0-9, _ and .",
                14, FontWeight.Normal, Soft, Modifier.fillMaxWidth()
            )
            if (vm.needName) {
                Spacer(Modifier.height(10.dp))
                Txt(
                    if (so) "Waxaad u baahan tahay username si aad u isticmaasho qaybtan."
                    else "You need a username to use this feature.",
                    14, FontWeight.SemiBold, Color.White,
                    Modifier.fillMaxWidth().glass(14).padding(10.dp)
                )
            }
            if (vm.onboarded && vm.nameOk) {
                Spacer(Modifier.height(8.dp))
                Txt(
                    (if (so) "Hadda: " else "Current: ") + vm.name,
                    14, FontWeight.Normal, Soft, Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(18.dp))
            OutlinedTextField(
                value = vm.draft,
                onValueChange = { vm.onDraft(it) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("username", color = Color(0x88FFFFFF)) },
                trailingIcon = {
                    when (st) {
                        1 -> CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Gold,
                            strokeWidth = 2.dp
                        )
                        2 -> Text("✓", color = Good, fontSize = 26.sp, fontWeight = FontWeight.Black)
                        3 -> Text("✗", color = Bad, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Gold,
                    focusedBorderColor = if (st == 3) Bad else if (st == 2) Good else Gold,
                    unfocusedBorderColor = if (st == 3) Bad else if (st == 2) Good else Color(0x88FFFFFF)
                )
            )
            Spacer(Modifier.height(8.dp))
            when (st) {
                1 -> Txt(if (so) "Waa la hubinayaa..." else "Checking...", 14, FontWeight.Normal, Soft, Modifier.fillMaxWidth())
                2 -> Txt(
                    if (so) "Magacan waa diyaar (ready to use this username)" else "Ready to use this username",
                    15, FontWeight.Bold, Good, Modifier.fillMaxWidth()
                )
                3 -> Txt(
                    if (so) "Magacan horey ayaa loo qaatay (already taken)" else "Already taken",
                    15, FontWeight.Bold, Bad, Modifier.fillMaxWidth()
                )
                4 -> Txt(
                    if (so) "Internet-ka hubi, kadibna mar kale isku day." else "Check your internet and try again.",
                    14, FontWeight.SemiBold, Bad, Modifier.fillMaxWidth()
                )
            }
            if (vm.unError) {
                Spacer(Modifier.height(6.dp))
                Txt(
                    if (so) "Lama sameyn karin. Internet-ka hubi oo mar kale isku day." else "Could not create it. Check your internet and try again.",
                    14, FontWeight.SemiBold, Bad, Modifier.fillMaxWidth()
                )
            }
            if (st == 3) {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (so) "Magacyo kale oo banaan:" else "Other available names:",
                        color = Soft, fontSize = 14.sp, modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .clickable(enabled = !vm.suggesting) {
                                Sfx.tap()
                                vm.retrySuggestions()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (vm.suggesting) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Gold, strokeWidth = 2.dp)
                        } else {
                            Text("🔄", fontSize = 18.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                for (n in vm.suggestions) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x33FFFFFF))
                            .clickable {
                                Sfx.tap()
                                vm.onDraft(n)
                            }
                            .padding(14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(n, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        GoldButton(
            if (vm.unBusy) (if (so) "Waa la sameynayaa..." else "Creating...") else (if (so) "Samee" else "Create"),
            st == 2 && !vm.unBusy
        ) { vm.createUsername() }
    }
}

// ---------------- Banner (isticmaalayaasha hore) ----------------
@Composable
fun UsernameBanner(vm: GameViewModel) {
    val s = vm.screen
    if (!vm.bannerVisible || vm.reward != null || vm.update != null || vm.updatePage) return
    if (s != Screen.LOBBY && s != Screen.OFFLINE_HOME && s != Screen.ONLINE_HOME) return
    val so = vm.somali
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .padding(start = 18.dp, end = 18.dp, top = 80.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFFFC857), Color(0xFFFFA726))))
                .clickable {
                    Sfx.tap()
                    vm.openUsername(s, true)
                }
                .padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("👤", fontSize = 22.sp)
            Spacer(Modifier.width(8.dp))
            Text(
                if (so) "Samee username" else "Create username",
                color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable { vm.dismissBanner() },
                contentAlignment = Alignment.Center
            ) {
                Text("✕", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
