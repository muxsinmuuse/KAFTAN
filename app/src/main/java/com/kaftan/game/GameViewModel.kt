package com.kaftan.game

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel

enum class Screen { HOME, QUIZ, RESULT, BOARD }

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("kaftan", Context.MODE_PRIVATE)

    var screen by mutableStateOf(Screen.HOME)
        private set
    var somali by mutableStateOf(prefs.getBoolean("somali", true))
        private set
    var name by mutableStateOf(prefs.getString("name", "") ?: "")
        private set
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
    var submitState by mutableIntStateOf(0) // 0 waxba, 1 gudbinaya, 2 guuleysatay, 3 fashilmay
        private set
    var board by mutableStateOf<List<Entry>?>(null)
        private set
    var boardLoading by mutableStateOf(false)
        private set
    var localTotal by mutableIntStateOf(prefs.getInt("total", 0))
        private set
    var localBest by mutableIntStateOf(prefs.getInt("best", 0))
        private set

    val currentQuestion: Question?
        get() = round.getOrNull(index)

    val correctShown: Int
        get() {
            val q = currentQuestion ?: return -1
            return order.indexOf(q.correct)
        }

    val nameOk: Boolean
        get() = name.trim().length >= 2

    fun setLanguage(so: Boolean) {
        somali = so
        prefs.edit().putBoolean("somali", so).apply()
    }

    fun updateName(value: String) {
        name = value.take(16)
        prefs.edit().putString("name", name.trim()).apply()
    }

    fun goHome() {
        screen = Screen.HOME
    }

    fun startRound() {
        if (!nameOk) return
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
        if (secondsLeft <= 0) {
            secondsLeft = 0
            choose(-2) // waqtigii wuu dhammaaday
        }
    }

    fun choose(i: Int) {
        if (picked != -1 || screen != Screen.QUIZ) return
        picked = i
        val right = i >= 0 && i == correctShown
        lastPoints = ScoreCalculator.pointsFor(right, secondsLeft)
        score += lastPoints
        if (right) correctCount += 1
    }

    fun next() {
        if (index + 1 >= round.size) {
            finish()
            return
        }
        index += 1
        order = listOf(0, 1, 2, 3).shuffled()
        picked = -1
        secondsLeft = ScoreCalculator.QUESTION_SECONDS
    }

    private fun finish() {
        localTotal += score
        if (score > localBest) localBest = score
        prefs.edit().putInt("total", localTotal).putInt("best", localBest).apply()
        screen = Screen.RESULT
        submitState = 0
        if (Online.available) {
            submitState = 1
            val n = name.trim()
            val s = score
            Online.ensureSignedIn { ok ->
                if (!ok) {
                    submitState = 3
                } else {
                    Online.submitScore(n, s) { done -> submitState = if (done) 2 else 3 }
                }
            }
        }
    }

    fun openBoard() {
        screen = Screen.BOARD
        refreshBoard()
    }

    fun refreshBoard() {
        board = null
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
                }
            }
        }
    }
}
