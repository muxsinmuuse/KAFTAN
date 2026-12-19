package com.kaftan.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen {
    INTRO, WELCOME, TERMS, USERNAME, LOBBY, OFFLINE_HOME, ONLINE_HOME, QUIZ, RESULTS, BOARD, DUEL, SETTINGS
}

data class Reward(val points: Int, val online: Boolean, val info: String)

data class QLog(val text: String, val correct: Boolean, val points: Int, val timeout: Boolean)

fun validUserChar(c: Char): Boolean =
    c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c == '_' || c == '.'

private const val DAY_MS = 86_400_000L

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("kaftan", Context.MODE_PRIVATE)
    val duel = DuelController(viewModelScope, app)
    private val firstSeen: Long

    private val legacy: Boolean = !prefs.contains("v25_init") &&
        (prefs.contains("v2_first") || prefs.contains("total2") || prefs.contains("name"))

    init {
        Sfx.enabled = prefs.getBoolean("sound", true)
        var f = prefs.getLong("v2_first", 0L)
        if (f == 0L) {
            f = System.currentTimeMillis()
            prefs.edit().putLong("v2_first", f).apply()
        }
        firstSeen = f
        if (legacy) prefs.edit().putBoolean("onboarded", true).apply()
        prefs.edit().putBoolean("v25_init", true).apply()
        QuestionBank.load(app)
    }

    var screen by mutableStateOf(Screen.INTRO)
        private set
    var somali by mutableStateOf(prefs.getBoolean("somali", true))
        private set
    var onboarded by mutableStateOf(prefs.getBoolean("onboarded", false) || legacy)
        private set
    /** Username-ka (magaca gaarka ah ee liiska hormuudka). */
    var name by mutableStateOf(prefs.getString("username", "") ?: "")
        private set
    var usernameAt by mutableLongStateOf(prefs.getLong("username_at", 0L))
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
    var flyCount by mutableIntStateOf(0)
        private set
    var flyId by mutableIntStateOf(0)
        private set
    var shownTotal by mutableIntStateOf(prefs.getInt("total2", 0))
        private set
    var chipCenter: Offset = Offset.Zero
        private set
    private var countJob: Job? = null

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
    var quizLog by mutableStateOf<List<QLog>>(emptyList())
        private set
    private var roundIds: List<Int> = emptyList()

    // ----- username -----
    var draft by mutableStateOf("")
        private set
    /** 0 = faaruq, 1 = la hubinayaa, 2 = diyaar, 3 = la qaatay, 4 = khalad internet. */
    var unStatus by mutableIntStateOf(0)
        private set
    var suggestions by mutableStateOf<List<String>>(emptyList())
        private set
    var suggesting by mutableStateOf(false)
        private set
    var unBusy by mutableStateOf(false)
        private set
    var unError by mutableStateOf(false)
        private set
    var bannerVisible by mutableStateOf(false)
        private set
    private var bannerUntil = prefs.getLong("banner_until", 0L)
    private var checkJob: Job? = null
    private var usernameReturn = Screen.LOBBY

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
        get() = name.trim().length >= 3

    /** Maalmaha ka hadhay ilaa username la bedeli karo (0 = hadda). */
    val daysLeft: Int
        get() {
            if (!nameOk) return 0
            val left = usernameAt + 14L * DAY_MS - System.currentTimeMillis()
            return if (left <= 0L) 0 else ((left + DAY_MS - 1L) / DAY_MS).toInt()
        }

    val currentQuestion: Question?
        get() = round.getOrNull(index)

    val correctShown: Int
        get() {
            val q = currentQuestion ?: return -1
            return order.indexOf(q.correct)
        }

    // ---------------- guud ----------------
    fun introDone() {
        if (screen == Screen.INTRO) screen = if (onboarded) Screen.LOBBY else Screen.WELCOME
    }

    fun goTerms() {
        screen = Screen.TERMS
    }

    fun goUsernameFromTerms() {
        openUsername(Screen.TERMS, false)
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
            Screen.TERMS -> screen = Screen.WELCOME
            Screen.USERNAME -> {
                if (!onboarded) {
                    screen = Screen.TERMS
                } else {
                    needName = false
                    screen = usernameReturn
                }
            }
            Screen.RESULTS -> leaveResults()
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

    // ---------------- username ----------------
    fun openUsername(from: Screen, need: Boolean = false) {
        usernameReturn = from
        needName = need
        unError = false
        unBusy = false
        unStatus = 0
        suggestions = emptyList()
        draft = ""
        if (!nameOk && onboarded) {
            val old = (prefs.getString("name", "") ?: "").filter { validUserChar(it) }.take(16)
            if (old.length >= 3) onDraft(old)
        }
        screen = Screen.USERNAME
    }

    fun onDraft(text: String) {
        val clean = text.filter { validUserChar(it) }.take(16)
        draft = clean
        checkJob?.cancel()
        suggestions = emptyList()
        unError = false
        if (clean.length < 3) {
            unStatus = 0
            return
        }
        unStatus = 1
        checkJob = viewModelScope.launch {
            delay(650)
            val free = Online.usernameFree(clean)
            if (draft != clean) return@launch
            if (free == null) {
                unStatus = 4
            } else if (free) {
                unStatus = 2
            } else {
                unStatus = 3
                loadSuggestions(clean)
            }
        }
    }

    fun retrySuggestions() {
        if (draft.length >= 3) loadSuggestions(draft)
    }

    private fun loadSuggestions(base: String) {
        suggesting = true
        viewModelScope.launch {
            val l = Online.suggestNames(base, 3, suggestions.toSet())
            if (draft == base) suggestions = l ?: emptyList()
            suggesting = false
        }
    }

    fun createUsername() {
        if (unStatus != 2 || unBusy) return
        val n = draft
        unBusy = true
        unError = false
        viewModelScope.launch {
            val res = Online.claimUsername(n, name, flag)
            unBusy = false
            if (res == 0) {
                val wasOnboarding = !onboarded
                name = n
                usernameAt = System.currentTimeMillis()
                onboarded = true
                bannerVisible = false
                prefs.edit()
                    .putString("username", n)
                    .putLong("username_at", usernameAt)
                    .putBoolean("onboarded", true)
                    .apply()
                needName = false
                Sfx.win()
                screen = if (wasOnboarding) Screen.LOBBY else usernameReturn
            } else if (res == 1) {
                unStatus = 3
                loadSuggestions(n)
            } else {
                unError = true
            }
        }
    }

    private fun refreshBanner() {
        bannerVisible = onboarded && !nameOk && System.currentTimeMillis() >= bannerUntil
    }

    fun dismissBanner() {
        bannerUntil = System.currentTimeMillis() + 15L * 60L * 1000L
        prefs.edit().putLong("banner_until", bannerUntil).apply()
        bannerVisible = false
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

    fun setChipCenter(o: Offset) {
        chipCenter = o
    }

    /** Dhibcaha isla markiiba ayaa la kaydiyaa; xiddigaha iyo tirada kore way isku mar dhamaadaan. */
    fun claimReward() {
        val r = reward ?: return
        reward = null
        screen = Screen.LOBBY
        val from = shownTotal
        localTotal += r.points
        val target = localTotal
        prefs.edit().putInt("total2", localTotal).apply()
        if (r.online && Online.available && nameOk) {
            Online.submitOnlinePoints(name.trim(), flag, r.points) { }
        }
        val n = r.points.coerceIn(8, 20)
        flyId += 1
        flyCount = r.points
        countJob?.cancel()
        countJob = viewModelScope.launch {
            delay(800)
            val steps = (((n - 1) * 80L) / 40L).toInt().coerceAtLeast(1)
            for (i in 1..steps) {
                delay(40)
                shownTotal = from + ((target - from) * i) / steps
            }
            shownTotal = target
        }
    }

    fun flyDone() {
        flyCount = 0
        shownTotal = localTotal
    }

    // ---------------- offline quiz ----------------
    fun startQuiz() {
        val ids = QuestionBank.pick(getApplication<Application>(), ScoreCalculator.QUESTIONS_PER_ROUND, null)
        val valid = ids.filter { QuestionBank.all.getOrNull(it) != null }
        val list = valid.map { QuestionBank.all[it] }
        if (list.isEmpty()) return
        roundIds = valid
        quizLog = emptyList()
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

    /** Jawaabta waa la xidhaa isla markiiba (sida online) oo sax/khalad ayaa la tusaa. */
    fun choose(i: Int) {
        if (revealed || paused || screen != Screen.QUIZ) return
        picked = i
        Sfx.tap()
        reveal()
    }

    private fun reveal() {
        revealed = true
        val right = picked >= 0 && picked == correctShown
        lastPoints = Native.pointsFor(right)
        score += lastPoints
        val q = currentQuestion
        if (q != null) quizLog = quizLog + QLog(q.text(true), right, lastPoints, picked < 0)
        val qi = roundIds.getOrNull(index)
        if (qi != null) QuestionBank.markSeen(getApplication<Application>(), listOf(qi))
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
        screen = Screen.RESULTS
    }

    /** Bogga natiijada -> "Next": dhibcaha ku dar, kadib lobby. */
    fun leaveResults() {
        screen = Screen.LOBBY
        if (score > 0) {
            showReward(score, false, correctCount.toString() + "/" + round.size)
        }
    }

    // ---------------- leaderboard ----------------
    fun openBoard() {
        if (!nameOk) {
            openUsername(Screen.LOBBY, true)
            return
        }
        screen = Screen.BOARD
        refreshBoard()
    }

    fun refreshBoard() {
        if (boardLoading) return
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
                    if (list != null || board == null) board = list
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
            openUsername(Screen.ONLINE_HOME, true)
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
        viewModelScope.launch {
            while (true) {
                refreshBanner()
                delay(20_000L)
            }
        }
    }
}
