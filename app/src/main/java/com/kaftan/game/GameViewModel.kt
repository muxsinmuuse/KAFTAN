package com.kaftan.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope

enum class Screen { INTRO, LOBBY, QUIZ, BOARD, DUEL, SETTINGS }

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
    var secondsLeft by mutableIntStateOf(ScoreCalculator.QUESTION_SECONDS)
        private set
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
        screen = Screen.SETTINGS
    }

    fun onBack() {
        when (screen) {
            Screen.QUIZ, Screen.BOARD -> screen = Screen.LOBBY
            Screen.SETTINGS -> {
                needName = false
                screen = Screen.LOBBY
            }
            Screen.DUEL -> {
                val st = duel.stage
                if (st == DuelStage.ENDED) finishDuel()
                else if (st != DuelStage.PLAYING) leaveDuel()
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
        round = ALL_QUESTIONS.shuffled().take(ScoreCalculator.QUESTIONS_PER_ROUND)
        index = 0
        score = 0
        correctCount = 0
        lastPoints = 0
        order = listOf(0, 1, 2, 3).shuffled()
        picked = -1
        secondsLeft = ScoreCalculator.QUESTION_SECONDS
        screen = Screen.QUIZ
    }

    fun tick() {
        if (picked != -1) return
        secondsLeft -= 1
        if (secondsLeft in 1..3) Sfx.tick()
        if (secondsLeft <= 0) {
            secondsLeft = 0
            choose(-2)
        }
    }

    fun choose(i: Int) {
        if (picked != -1 || screen != Screen.QUIZ) return
        picked = i
        val right = i >= 0 && i == correctShown
        lastPoints = ScoreCalculator.pointsFor(right, secondsLeft)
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
        order = listOf(0, 1, 2, 3).shuffled()
        picked = -1
        secondsLeft = ScoreCalculator.QUESTION_SECONDS
    }

    private fun finishQuiz() {
        screen = Screen.LOBBY
        if (score > 0) {
            showReward(score, false, correctCount.toString() + "/" + round.size)
        }
    }

    // ---------------- leaderboard ----------------
    fun openBoard() {
        if (!nameOk) {
            needName = true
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
    fun openDuel() {
        if (!nameOk) {
            needName = true
            screen = Screen.SETTINGS
            return
        }
        screen = Screen.DUEL
        duel.start(name.trim(), flag)
    }

    fun retryDuel() {
        duel.start(name.trim(), flag)
    }

    fun leaveDuel() {
        duel.leave()
        screen = Screen.LOBBY
    }

    fun finishDuel() {
        val pts = duel.myPoints
        val oppName = duel.room?.let { if (duel.myRole == "host") it.guestName else it.hostName } ?: ""
        duel.leave()
        screen = Screen.LOBBY
        if (pts > 0) showReward(pts, true, oppName)
    }

    override fun onCleared() {
        duel.leave()
        super.onCleared()
    }
}
