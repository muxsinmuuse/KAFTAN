package com.kaftan.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { INTRO, LOBBY, OFFLINE_HOME, ONLINE_HOME, QUIZ, BOARD, DUEL, SETTINGS }

data class Reward(val points: Int, val online: Boolean, val info: String)

val FLAGS = listOf(
    "🇸🇴", "🇰🇪", "🇪🇹", "🇩🇯", "🇺🇬",
    "🇹🇿", "🇾🇪", "🇸🇦", "🇦🇪", "🇶🇦",
    "🇪🇬", "🇹🇷", "🇬🇧", "🇺🇸", "🇨🇦",
    "🇸🇪", "🇳🇴", "🇳🇱", "🇩🇪", "🇦🇺"
)

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("kaftan", Context.MODE_PRIVATE)
    val duel = DuelController(viewModelScope, app)
    private val firstSeen: Long

    init {
        Sfx.enabled = prefs.getBoolean("sound", true)
        var f = prefs.getLong("v2_first", 0L)
        if (f == 0L) {
            f = System.currentTimeMillis()
            prefs.edit().putLong("v2_first", f).apply()
        }
        firstSeen = f
        QuestionBank.load(app)
    }

    var screen by mutableStateOf(Screen.INTRO)
        private set
    var somali by mutableStateOf(prefs.getBoolean("somali", true))
        private set
    var name by mutableStateOf(prefs.getString("name", "") ?: "")
        private set
    var flag by mutableStateOf(prefs.getString("flag", "🇸🇴") ?: "🇸🇴")
        private set
    var sound by mutableStateOf(prefs.getBoolean("sound", true))
        private set
    var needName by mutableStateOf(false)
        private set
    var localTotal by mutableIntStateOf(prefs.getInt("total2", 0))
        private set

    // ----- reward + stars -----
    var reward by mutableStateOf<Reward?>(null)
        private set
    var pendingFly by mutableIntStateOf(0)
        private set
    private var pendingOnline = false

    // ----- offline quiz -----
    var round by mutableStateOf<List<Question>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    var order by mutableStateOf(listOf(0, 1, 2, 3))
        private set
    var picked by mutableIntStateOf(-1)
        private set
    var secondsLeft by mutableIntStateOf(ScoreCalculator.OFFLINE_SECONDS)
        private set
    var revealed by mutableStateOf(false)
        private set
    var paused by mutableStateOf(false)
        private set
    private var prevScreen = Screen.LOBBY
    var score by mutableIntStateOf(0)
        private set
    var correctCount by mutableIntStateOf(0)
        private set
    var lastPoints by mutableIntStateOf(0)
        private set

    // ----- leaderboard -----
    var board by mutableStateOf<List<Entry>?>(null)
        private set
    var boardLoading by mutableStateOf(false)
        private set
    var myEntry by mutableStateOf<Entry?>(null)
        private set
    var myRank by mutableIntStateOf(0)
        private set

    // ----- update toos ah -----
    var update by mutableStateOf<UpdateInfo?>(null)
        private set
    var updatePage by mutableStateOf(false)
        private set
    var updateStage by mutableIntStateOf(0) // 1 soo dajinaya, 2 diyaar, 3 fashil
        private set
    var updateBytes by mutableStateOf(0L)
        private set

    val showNew: Boolean
        get() = System.currentTimeMillis() - firstSeen < 5L * 3600L * 1000L

    val nameOk: Boolean
        get() = name.trim().length >= 2

    val currentQuestion: Question?
        get() = round.getOrNull(index)

    val correctShown: Int
        get() {
            val q = currentQuestion ?: return -1
            return order.indexOf(q.correct)
        }

    // ---------------- guud ----------------
    fun introDone() {
        if (screen == Screen.INTRO) screen = Screen.LOBBY
    }

    fun goLobby() {
        screen = Screen.LOBBY
    }

    fun openSettings() {
        prevScreen = screen
        screen = Screen.SETTINGS
    }

    fun openOfflineHome() {
        screen = Screen.OFFLINE_HOME
    }

    fun openOnlineHome() {
        screen = Screen.ONLINE_HOME
    }

    fun onBack() {
        when (screen) {
            Screen.OFFLINE_HOME, Screen.ONLINE_HOME, Screen.BOARD -> screen = Screen.LOBBY
            Screen.QUIZ -> if (paused) resumeQuiz() else pauseQuiz()
            Screen.SETTINGS -> {
                needName = false
                screen = if (prevScreen == Screen.OFFLINE_HOME || prevScreen == Screen.ONLINE_HOME) prevScreen else Screen.LOBBY
            }
            Screen.DUEL -> {
                val st = duel.stage
                if (st == DuelStage.ENDED) finishDuel()
                else if (st == DuelStage.PLAYING) duel.pauseTap()
                else leaveDuel()
            }
            else -> {
            }
        }
    }

    fun setLanguage(so: Boolean) {
        somali = so
        prefs.edit().putBoolean("somali", so).apply()
    }

    fun updateName(value: String) {
        name = value.take(16)
        prefs.edit().putString("name", name.trim()).apply()
    }

    fun updateFlag(f: String) {
        flag = f
        prefs.edit().putString("flag", f).apply()
    }

    fun changeSound(on: Boolean) {
        sound = on
        Sfx.enabled = on
        prefs.edit().putBoolean("sound", on).apply()
    }

    // ---------------- reward ----------------
    fun showReward(points: Int, online: Boolean, info: String) {
        reward = Reward(points, online, info)
    }

    fun claimReward() {
        val r = reward ?: return
        reward = null
        pendingFly = r.points
        pendingOnline = r.online
        screen = Screen.LOBBY
    }

    fun commitFly() {
        val p = pendingFly
        val online = pendingOnline
        pendingFly = 0
        pendingOnline = false
        if (p <= 0) return
        localTotal += p
        prefs.edit().putInt("total2", localTotal).apply()
        if (online && Online.available && nameOk) {
            Online.submitOnlinePoints(name.trim(), flag, p) { }
        }
    }

    // ---------------- offline quiz ----------------
    fun startQuiz() {
        val ids = QuestionBank.pick(getApplication<Application>(), ScoreCalculator.QUESTIONS_PER_ROUND, null)
        val list = ids.mapNotNull { QuestionBank.all.getOrNull(it) }
        if (list.isEmpty()) return
        round = list
        index = 0
        score = 0
        correctCount = 0
        lastPoints = 0
        order = shuffledOrder(list[0])
        picked = -1
        revealed = false
        paused = false
        secondsLeft = ScoreCalculator.OFFLINE_SECONDS
        screen = Screen.QUIZ
    }

    /**
     * Isku-xigxiga doorashooyinka: jawaabta saxda ah meel walba ayay gali kartaa.
     * Haddii su'aasha mar kale la weydiiyo, jawaabta saxda ah meel ka duwan ayay gelaysaa.
     */
    private fun shuffledOrder(q: Question?): List<Int> {
        var o = listOf(0, 1, 2, 3).shuffled()
        if (q == null) return o
        val key = "lp_" + q.text(true).hashCode()
        val last = prefs.getInt(key, -1)
        var tries = 0
        while (last >= 0 && o.indexOf(q.correct) == last && tries < 30) {
            o = listOf(0, 1, 2, 3).shuffled()
            tries += 1
        }
        prefs.edit().putInt(key, o.indexOf(q.correct)).apply()
        return o
    }

    fun tick() {
        if (paused || revealed || screen != Screen.QUIZ) return
        secondsLeft -= 1
        if (secondsLeft in 1..3) Sfx.tick()
        if (secondsLeft <= 0) {
            secondsLeft = 0
            reveal()
        }
    }

    /** Jawaabta waa la beddeli karaa ilaa wakhtigu dhamaado. */
    fun choose(i: Int) {
        if (revealed || paused || screen != Screen.QUIZ) return
        picked = i
        Sfx.tap()
    }

    private fun reveal() {
        revealed = true
        val right = picked >= 0 && picked == correctShown
        lastPoints = Native.pointsFor(right)
        score += lastPoints
        if (right) {
            correctCount += 1
            Sfx.correct()
        } else {
            Sfx.wrong()
        }
    }

    fun next() {
        if (index + 1 >= round.size) {
            finishQuiz()
            return
        }
        index += 1
        order = shuffledOrder(round.getOrNull(index))
        picked = -1
        revealed = false
        secondsLeft = ScoreCalculator.OFFLINE_SECONDS
    }

    fun pauseQuiz() {
        if (screen == Screen.QUIZ) paused = true
    }

    fun resumeQuiz() {
        paused = false
    }

    /** Ka bax ciyaarta: dhibcuhu kuma darmaan kuwa kore (ciyaartu ma dhamaan). */
    fun exitQuiz() {
        paused = false
        revealed = false
        screen = Screen.OFFLINE_HOME
    }

    private fun finishQuiz() {
        paused = false
        screen = Screen.LOBBY
        if (score > 0) {
            showReward(score, false, correctCount.toString() + "/" + round.size)
        }
    }

    // ---------------- leaderboard ----------------
    fun openBoard() {
        if (!nameOk) {
            needName = true
            prevScreen = Screen.LOBBY
            screen = Screen.SETTINGS
            return
        }
        screen = Screen.BOARD
        refreshBoard()
    }

    fun refreshBoard() {
        board = null
        myEntry = null
        myRank = 0
        if (!Online.available) {
            boardLoading = false
            return
        }
        boardLoading = true
        Online.ensureSignedIn { ok ->
            if (!ok) {
                boardLoading = false
            } else {
                Online.fetchTop { list ->
                    board = list
                    boardLoading = false
                    val uid = Online.uid()
                    if (list != null && uid != null) {
                        val idx = list.indexOfFirst { it.uid == uid }
                        if (idx >= 0) {
                            myEntry = list[idx]
                            myRank = idx + 1
                        } else {
                            Online.fetchMine { e ->
                                myEntry = e
                                if (e != null) {
                                    Online.fetchRank(e.total) { rk -> myRank = rk ?: 0 }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ---------------- online duel ----------------
    fun startFind() {
        if (!nameOk) {
            needName = true
            prevScreen = Screen.ONLINE_HOME
            screen = Screen.SETTINGS
            return
        }
        screen = Screen.DUEL
        duel.start(name.trim(), flag)
    }

    fun retryDuel() {
        duel.start(name.trim(), flag)
    }

    fun leaveDuel(toLobby: Boolean = false) {
        duel.leave()
        screen = if (toLobby) Screen.LOBBY else Screen.ONLINE_HOME
    }

    fun finishDuel() {
        val pts = duel.myPoints
        val forfeited = duel.forfeited
        val oppName = duel.room?.let { if (duel.myRole == "host") it.guestName else it.hostName } ?: ""
        duel.leave()
        screen = Screen.LOBBY
        if (pts > 0 && !forfeited) showReward(pts, true, oppName)
    }

    // ---------------- update toos ah ----------------
    private fun startUpdateWatch() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { Updater.cleanOld(getApplication<Application>()) }
            delay(5000)
            while (true) {
                if (update == null) {
                    val u = withContext(Dispatchers.IO) {
                        try {
                            Updater.check(getApplication<Application>())
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (u != null) update = u
                }
                delay(10L * 60L * 1000L)
            }
        }
    }

    fun beginUpdate() {
        updatePage = true
        startDownload()
    }

    fun retryUpdate() {
        startDownload()
    }

    private fun startDownload() {
        val u = update ?: return
        updateStage = 1
        updateBytes = 0L
        viewModelScope.launch {
            val f = withContext(Dispatchers.IO) {
                Updater.download(getApplication<Application>(), u) { b -> updateBytes = b }
            }
            if (f == null) {
                updateStage = 3
            } else {
                updateStage = 2
                Sfx.win()
                installNow()
            }
        }
    }

    fun installNow() {
        val u = update ?: return
        val f = Updater.apkFile(getApplication<Application>(), u)
        if (!f.exists()) {
            startDownload()
            return
        }
        try {
            Updater.install(getApplication<Application>(), f)
        } catch (e: Exception) {
            updateStage = 3
        }
    }

    override fun onCleared() {
        duel.leave()
        super.onCleared()
    }

    init {
        startUpdateWatch()
    }
}
