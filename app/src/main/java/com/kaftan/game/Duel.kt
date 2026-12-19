package com.kaftan.game

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date
import kotlin.random.Random

const val PICK_SECONDS = 15
const val BOARD_SIZE = 10
const val EXTRA_COUNT = 3
const val PAUSE_MAX_SECONDS = 50
const val RESUME_WAIT_SECONDS = 20
const val LAG_LIMIT_SECONDS = 20

enum class DuelStage { IDLE, SEARCHING, PLAYING, ENDED, NOTFOUND }

data class Room(
    val id: String,
    val hostUid: String,
    val hostName: String,
    val hostFlag: String,
    val guestUid: String,
    val guestName: String,
    val guestFlag: String,
    val status: String,
    val seed: Long,
    val qIds: List<Int>,
    val turn: String,
    val phase: String,
    val number: Int,
    val used: List<Int>,
    val step: Int,
    val hostPts: Int,
    val guestPts: Int,
    val result: String,
    val winner: String,
    val pick1: Int,
    val pick2: Int,
    val paused: Boolean,
    val pauseReq: String,
    val hbHost: Long,
    val hbGuest: Long,
    val passes: Int,
    val resumeReq: String,
    val forfeitBy: String
)

/** Isku-xirka laba ciyaartood: shaqooyinka lagu dhex-dhigay awoodda labada telefoon. */
fun orderFor(seed: Long, number: Int): List<Int> = Native.orderFor(seed, number)

private fun parseRoom(d: DocumentSnapshot): Room? {
    if (!d.exists()) return null
    fun s(k: String): String = d.getString(k) ?: ""
    fun n(k: String): Int = (d.getLong(k) ?: 0L).toInt()
    fun list(k: String): List<Int> =
        (d.get(k) as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
    return Room(
        d.id, s("hostUid"), s("hostName"), s("hostFlag"),
        s("guestUid"), s("guestName"), s("guestFlag"),
        s("status"), d.getLong("seed") ?: 1L, list("qIds"),
        s("turn"), s("phase"), n("number"), list("used"), n("step"),
        n("hostPts"), n("guestPts"), s("result"), s("winner"),
        (d.getLong("pick1") ?: -1L).toInt(), (d.getLong("pick2") ?: -1L).toInt(),
        d.getBoolean("paused") ?: false, s("pauseReq"),
        d.getLong("hbHost") ?: 0L, d.getLong("hbGuest") ?: 0L, n("passes"),
        s("resumeReq"), s("forfeitBy")
    )
}

class DuelController(private val scope: CoroutineScope, private val context: Context) {
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val mainHandler = Handler(Looper.getMainLooper())

    var stage by mutableStateOf(DuelStage.IDLE)
        private set
    var room by mutableStateOf<Room?>(null)
        private set
    var myRole by mutableStateOf("")
        private set
    var netOk by mutableStateOf(true)
        private set
    var stalled by mutableStateOf(false)
        private set
    /** 0 = ciyaar, 1 = kaararka labada qof, 2 = shaashad madow (2s). */
    var intro by mutableIntStateOf(0)
        private set
    var paused by mutableStateOf(false)
        private set
    var oppLag by mutableStateOf(false)
        private set
    var myTotal by mutableStateOf(0L)
        private set
    var oppTotal by mutableStateOf(0L)
        private set
    var secondsLeft by mutableIntStateOf(ScoreCalculator.QUESTION_SECONDS)
        private set
    var pickSeconds by mutableIntStateOf(PICK_SECONDS)
        private set
    /** 0 = hubinta internet-kaaga, 1 = raadin, 2 = qof la helay, 3 = hubinta internet-kiisa. */
    var searchStep by mutableIntStateOf(0)
        private set
    var myRank by mutableIntStateOf(0)
        private set
    var oppRank by mutableIntStateOf(0)
        private set
    /** lambar -> natiijo ("r:host", "s:guest", "n", "w"). */
    var history by mutableStateOf<Map<Int, String>>(emptyMap())
        private set
    /** Ilbiriqsiyada ka hadhay ilaa ciyaarta lagu dhammeeyo internet daciif ah (20s). */
    var lagLeft by mutableIntStateOf(LAG_LIMIT_SECONDS)
        private set
    /** Codsi joojin oo la diiday: mar dambe ma diri karo. */
    var pauseDenied by mutableStateOf(false)
        private set
    var resumeLeft by mutableIntStateOf(RESUME_WAIT_SECONDS)
        private set
    var pauseLeft by mutableIntStateOf(PAUSE_MAX_SECONDS)
        private set
    private var pauseJob: Job? = null
    private var resumeJob: Job? = null
    private var denyJob: Job? = null
    private var lastPausedSeen = false
    private var resumeCounting = false
    private var matched = false
    private var oppHbSeen = false
    private var hbOn = false
    private var matchJob: Job? = null

    private var myUid = ""
    private var myName = ""
    private var myFlag = ""
    private var roomId: String? = null
    private var listener: ListenerRegistration? = null
    private var searchJob: Job? = null
    private var timerJob: Job? = null
    private var watchJob: Job? = null
    private var vsJob: Job? = null
    private var netCb: ConnectivityManager.NetworkCallback? = null
    private var confirmed = false
    private var lastStep = -1
    private var lastPhase = ""
    private var lastChange = 0L
    private var answeredStep = -1
    var forfeited = false
        private set
    private var hbJob: Job? = null
    private var hbSeq = 0L
    private var lastOppHb = 0L
    private var lastOppHbVal = 0L

    /** Wakhtiyadu way istaagaan: pause, internet-kaaga dhib, ama ka-dheelaha dhib. */
    private val frozen: Boolean
        get() = paused || !netOk || oppLag

    val myPoints: Int
        get() {
            val r = room ?: return 0
            return if (myRole == "host") r.hostPts else r.guestPts
        }

    val outcome: String
        get() {
            if (forfeited) return "lose"
            val r = room ?: return "lose"
            if (r.winner == "draw") return "draw"
            return if (r.winner == myRole) "win" else "lose"
        }

    fun isActor(r: Room): Boolean =
        (r.phase == "ask" && r.turn == myRole) || (r.phase == "steal" && r.turn != myRole)

    // ---------------- bilaabid / raadin ----------------
    fun start(name: String, flag: String) {
        leave()
        if (!Online.available) {
            stage = DuelStage.NOTFOUND
            return
        }
        myName = name
        myFlag = flag
        stage = DuelStage.SEARCHING
        searchStep = 0
        startNetWatch()
        searchJob = scope.launch {
            val t0 = System.currentTimeMillis()
            var net = false
            for (i in 0 until 6) {
                if (hasInternet()) {
                    net = true
                    break
                }
                delay(500)
            }
            val signed = net && Online.signIn()
            if (stage != DuelStage.SEARCHING) return@launch
            if (!signed) {
                stage = DuelStage.NOTFOUND
                return@launch
            }
            myUid = Online.uid() ?: ""
            loadMyCard()
            val wait = 1300L - (System.currentTimeMillis() - t0)
            if (wait > 0L) delay(wait)
            if (stage != DuelStage.SEARCHING) return@launch
            searchStep = 1
            searchLoop()
        }
    }

    private fun hasInternet(): Boolean = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val n = cm.activeNetwork
        val c = if (n != null) cm.getNetworkCapabilities(n) else null
        c != null &&
            c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } catch (e: Exception) {
        true
    }

    private fun loadMyCard() {
        myTotal = 0L
        myRank = 0
        Online.fetchEntry(myUid) { e ->
            if (e != null) {
                myTotal = e.total
                Online.fetchRank(e.total) { rk -> myRank = rk ?: 0 }
            }
        }
    }

    private fun startHeartbeat() {
        hbJob?.cancel()
        hbJob = scope.launch {
            while (true) {
                if (hbOn && netOk) {
                    hbSeq += 1
                    update(mapOf<String, Any>((if (myRole == "host") "hbHost" else "hbGuest") to hbSeq))
                }
                delay(3000)
            }
        }
    }

    /** Labada qof way is-helaan: hubi internet-ka ka-dheelaha, kadibna bilow. */
    private fun onMatched() {
        if (matched) return
        matched = true
        searchStep = 2
        val r0 = room
        val oppUid = if (myRole == "host") (r0?.guestUid ?: "") else (r0?.hostUid ?: "")
        oppTotal = 0L
        oppRank = 0
        if (oppUid.isNotEmpty()) {
            Online.fetchEntry(oppUid) { e ->
                if (e != null) {
                    oppTotal = e.total
                    Online.fetchRank(e.total) { rk -> oppRank = rk ?: 0 }
                }
            }
        }
        hbOn = true
        startHeartbeat()
        matchJob?.cancel()
        matchJob = scope.launch {
            delay(1200)
            if (stage != DuelStage.SEARCHING) return@launch
            searchStep = 3
            val t0 = System.currentTimeMillis()
            while (!oppHbSeen && System.currentTimeMillis() - t0 < 12000L) {
                delay(200)
                if (stage != DuelStage.SEARCHING) return@launch
            }
            val rest = 1400L - (System.currentTimeMillis() - t0)
            if (rest > 0L) delay(rest)
            if (stage != DuelStage.SEARCHING) return@launch
            if (!oppHbSeen) {
                abortMatch()
                return@launch
            }
            enterPlaying()
        }
    }

    private fun abortMatch() {
        val id = roomId
        if (id != null) {
            try {
                db.collection("rooms").document(id).update("status", "dead")
            } catch (e: Exception) {
            }
        }
        detachListener()
        hbJob?.cancel()
        hbOn = false
        matched = false
        room = null
        myRole = ""
        roomId = null
        stage = DuelStage.NOTFOUND
    }

    private suspend fun searchLoop() {
        val started = System.currentTimeMillis()
        try {
            if (tryJoinExisting(null)) return

            val ref = db.collection("rooms").document()
            val board = QuestionBank.pick(context, BOARD_SIZE, null)
            val extra = QuestionBank.pick(context, EXTRA_COUNT, Category.GENERAL, board.toSet())
            val qIds = board + extra
            if (qIds.size < BOARD_SIZE) {
                if (stage == DuelStage.SEARCHING) stage = DuelStage.NOTFOUND
                return
            }
            val data = hashMapOf<String, Any>(
                "hostUid" to myUid, "hostName" to myName, "hostFlag" to myFlag,
                "guestUid" to "", "guestName" to "", "guestFlag" to "",
                "status" to "waiting",
                "seed" to Random.nextLong(1L, 1_000_000L),
                "qIds" to qIds,
                "turn" to (if (Random.nextBoolean()) "host" else "guest"),
                "phase" to "pick", "number" to 0,
                "used" to emptyList<Int>(),
                "step" to 0, "hostPts" to 0, "guestPts" to 0,
                "result" to "", "winner" to "", "forfeitBy" to "",
                "pick1" to -1, "pick2" to -1, "paused" to false, "pauseReq" to "",
                "hbHost" to 0L, "hbGuest" to 0L, "passes" to 0, "resumeReq" to "",
                "expireAt" to Timestamp(Date(System.currentTimeMillis() + 3L * 24L * 3600L * 1000L))
            )
            ref.set(data).await()
            if (stage != DuelStage.SEARCHING) {
                ref.delete()
                return
            }
            myRole = "host"
            confirmed = false
            attachListener(ref.id)

            while (stage == DuelStage.SEARCHING && !matched && System.currentTimeMillis() - started < 60000L) {
                delay(4000)
                if (stage != DuelStage.SEARCHING || matched) break
                val cur = room
                if (cur != null && cur.status != "waiting") continue
                if (tryJoinExisting(ref.id)) {
                    try {
                        ref.delete()
                    } catch (e: Exception) {
                    }
                    return
                }
            }
            if (stage == DuelStage.SEARCHING && !matched) {
                detachListener()
                try {
                    ref.delete()
                } catch (e: Exception) {
                }
                room = null
                myRole = ""
                stage = DuelStage.NOTFOUND
            }
        } catch (e: Exception) {
            if (stage == DuelStage.SEARCHING) stage = DuelStage.NOTFOUND
        }
    }

    private suspend fun tryJoinExisting(myRoomId: String?): Boolean {
        val snaps = db.collection("rooms").whereEqualTo("status", "waiting").limit(10).get().await()
        val seenMine = QuestionBank.seenSet(context)
        val cands = snaps.documents.filter { d ->
            val host = d.getString("hostUid") ?: ""
            host.isNotEmpty() && host != myUid && (myRoomId == null || d.id < myRoomId)
        }.sortedBy { d ->
            (d.get("qIds") as? List<*>)?.count { v ->
                val n = (v as? Number)?.toInt()
                n != null && n in seenMine
            } ?: 0
        }
        var attempts = 0
        for (c in cands) {
            if (stage != DuelStage.SEARCHING || attempts >= 3) break
            attempts++
            val ref = c.reference
            val ok = try {
                db.runTransaction(Transaction.Function<Boolean> { tx ->
                    val s = tx.get(ref)
                    if (s.getString("status") == "waiting" && (s.getString("guestUid") ?: "") == "") {
                        tx.update(
                            ref,
                            mapOf<String, Any>(
                                "status" to "joined",
                                "guestUid" to myUid,
                                "guestName" to myName,
                                "guestFlag" to myFlag
                            )
                        )
                        true
                    } else {
                        false
                    }
                }).await()
            } catch (e: Exception) {
                false
            }
            if (!ok) continue

            myRole = "guest"
            confirmed = false
            room = null
            attachListener(ref.id)
            val t0 = System.currentTimeMillis()
            while (System.currentTimeMillis() - t0 < 9000L && stage == DuelStage.SEARCHING) {
                if (room?.status == "playing") return true
                delay(300)
            }
            if (stage != DuelStage.SEARCHING) return stage == DuelStage.PLAYING
            // host ma xaqiijin: ka tag
            detachListener()
            try {
                ref.update("status", "dead").await()
            } catch (e: Exception) {
            }
            room = null
            myRole = ""
            if (myRoomId != null) {
                myRole = "host"
                attachListener(myRoomId)
            }
        }
        return false
    }

    // ---------------- listener ----------------
    private fun attachListener(id: String) {
        detachListener()
        roomId = id
        listener = db.collection("rooms").document(id).addSnapshotListener { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            onRoom(snap)
        }
    }

    private fun detachListener() {
        try {
            listener?.remove()
        } catch (e: Exception) {
        }
        listener = null
    }

    private fun onRoom(snap: DocumentSnapshot) {
        lastChange = System.currentTimeMillis()
        stalled = false
        val r = parseRoom(snap)
        if (r == null) {
            room = null
            if (stage == DuelStage.PLAYING) stage = DuelStage.NOTFOUND
            return
        }
        if (r.status == "dead") {
            if (stage == DuelStage.SEARCHING || stage == DuelStage.PLAYING) {
                timerJob?.cancel()
                watchJob?.cancel()
                hbJob?.cancel()
                vsJob?.cancel()
                matchJob?.cancel()
                hbOn = false
                intro = 0
                stage = DuelStage.NOTFOUND
            }
            return
        }
        room = r
        paused = r.paused
        handlePauseState(r)
        val oppHb = if (myRole == "host") r.hbGuest else r.hbHost
        if (oppHb != 0L) oppHbSeen = true
        if (oppHb != lastOppHbVal) {
            lastOppHbVal = oppHb
            lastOppHb = System.currentTimeMillis()
        }
        if (myRole == "host" && r.status == "joined" && r.guestUid.isNotEmpty() && !confirmed) {
            confirmed = true
            snap.reference.update(mapOf<String, Any>("status" to "playing", "step" to 1))
        }
        if (r.status == "playing" && stage == DuelStage.SEARCHING) onMatched()
        if (r.status == "finished" && stage == DuelStage.SEARCHING && matched) {
            matchJob?.cancel()
            hbJob?.cancel()
            hbOn = false
            stage = DuelStage.NOTFOUND
            return
        }
        if (r.status == "finished" && stage == DuelStage.PLAYING) {
            stage = DuelStage.ENDED
            pauseJob?.cancel()
            resumeJob?.cancel()
            denyJob?.cancel()
            timerJob?.cancel()
            watchJob?.cancel()
            hbJob?.cancel()
            vsJob?.cancel()
            paused = false
            oppLag = false
            intro = 0
            return
        }
        if (stage == DuelStage.PLAYING && r.phase == "reveal" && r.number >= 1 && history[r.number] != r.result) {
            history = history + (r.number to r.result)
            val qi = r.qIds.getOrNull(r.number - 1)
            if (qi != null) QuestionBank.markSeen(context, listOf(qi))
        }
        if (stage == DuelStage.PLAYING && intro == 0 && (r.step != lastStep || r.phase != lastPhase)) {
            lastStep = r.step
            lastPhase = r.phase
            restartTimers(r)
        }
    }

    private fun enterPlaying() {
        stage = DuelStage.PLAYING
        intro = 1
        paused = false
        oppLag = false
        lastChange = System.currentTimeMillis()
        vsJob?.cancel()
        vsJob = scope.launch {
            delay(6400)   // kaararka: soo gal, kala wareeg, 3s akhris
            intro = 2     // shaashad madow
            delay(2000)
            intro = 0
            val now = System.currentTimeMillis()
            lastChange = now
            lastOppHb = now
            val cur = room
            if (cur != null) {
                lastOppHbVal = if (myRole == "host") cur.hbGuest else cur.hbHost
                lastStep = cur.step
                lastPhase = cur.phase
                restartTimers(cur)
            }
        }
        watchJob?.cancel()
        watchJob = scope.launch {
            var bad = 0
            while (true) {
                delay(1000)
                if (stage != DuelStage.PLAYING) {
                    bad = 0
                    lagLeft = LAG_LIMIT_SECONDS
                    continue
                }
                if (intro != 0) {
                    lastOppHb = System.currentTimeMillis()
                    bad = 0
                    continue
                }
                val now = System.currentTimeMillis()
                oppLag = now - lastOppHb > 8000L
                stalled = now - lastChange > 40000L
                if (paused || (netOk && !oppLag)) {
                    bad = 0
                    lagLeft = LAG_LIMIT_SECONDS
                } else {
                    bad += 1
                    lagLeft = (LAG_LIMIT_SECONDS - bad).coerceAtLeast(0)
                    if (bad >= LAG_LIMIT_SECONDS) {
                        bad = 0
                        if (!netOk) {
                            forfeit()
                        } else {
                            finishByForfeit(if (myRole == "host") "guest" else "host")
                        }
                    }
                }
            }
        }
    }

    private suspend fun waitMs(ms: Long) {
        var t = 0L
        while (t < ms) {
            delay(100)
            if (!frozen) t += 100
        }
    }

    // ---------------- waqtiyada ----------------
    private fun restartTimers(r: Room) {
        timerJob?.cancel()
        val step = r.step
        when (r.phase) {
            "ask", "steal" -> {
                secondsLeft = ScoreCalculator.QUESTION_SECONDS
                val actor = isActor(r)
                timerJob = scope.launch {
                    while (secondsLeft > 0) {
                        delay(1000)
                        if (frozen) continue
                        secondsLeft -= 1
                        if (actor && secondsLeft in 1..3) Sfx.tick()
                    }
                    if (actor) answer(-1)
                }
            }
            "pick" -> {
                pickSeconds = PICK_SECONDS
                val mine = r.turn == myRole
                timerJob = scope.launch {
                    while (pickSeconds > 0) {
                        delay(1000)
                        if (frozen) continue
                        pickSeconds -= 1
                    }
                    if (mine) passTurn(step)
                }
            }
            "rolling" -> {
                if (r.turn == myRole) {
                    timerJob = scope.launch {
                        waitMs(2900)
                        toPhase(step, "rolling", "preview")
                    }
                }
            }
            "preview" -> {
                if (r.turn == myRole) {
                    timerJob = scope.launch {
                        waitMs(1500)
                        toPhase(step, "preview", "ask")
                    }
                }
            }
            "reveal" -> {
                if (myRole == "host") {
                    timerJob = scope.launch {
                        waitMs(2400)
                        hostAdvance(step)
                    }
                }
            }
            else -> {
            }
        }
    }

    /** Waxaa u wareejiya qofka tuuraya (turn): rolling -> preview -> ask. */
    private fun toPhase(step: Int, from: String, to: String) {
        val r = room ?: return
        if (r.step != step || r.phase != from || r.turn != myRole) return
        update(mapOf<String, Any>("phase" to to, "step" to (r.step + 1)))
    }

    /** Wakhtigii tuurista (15s) wuu dhamaaday: ka-dheelaha ayaa la siiyaa. */
    private fun passTurn(step: Int) {
        val r = room ?: return
        if (r.phase != "pick" || r.step != step || r.turn != myRole) return
        if (r.passes >= 3) {
            finishNow(r)
            return
        }
        update(
            mapOf<String, Any>(
                "turn" to (if (r.turn == "host") "guest" else "host"),
                "phase" to "pick",
                "number" to 0,
                "passes" to (r.passes + 1),
                "step" to (r.step + 1)
            )
        )
    }

    private fun finishNow(r: Room) {
        val w = if (r.hostPts > r.guestPts) "host" else if (r.guestPts > r.hostPts) "guest" else "draw"
        update(
            mapOf<String, Any>(
                "status" to "finished", "phase" to "done", "winner" to w, "step" to (r.step + 1)
            )
        )
    }

    // ---------------- ficil-ciyaareed ----------------
    private fun update(m: Map<String, Any>) {
        val id = roomId ?: return
        try {
            db.collection("rooms").document(id).update(m)
        } catch (e: Exception) {
        }
    }

    /** Qofka tuuraya ayaa riixa "Tuur": lambar random ah ayaa la doortaa (qofna ma taaban karo lambar). */
    fun roll() {
        val r = room ?: return
        if (stage != DuelStage.PLAYING || intro != 0 || frozen) return
        if (r.phase != "pick" || r.turn != myRole) return
        val free = (1..BOARD_SIZE).filter { it !in r.used }
        if (free.isEmpty()) return
        val n = free.random()
        update(
            mapOf<String, Any>(
                "number" to n, "phase" to "rolling", "passes" to 0, "step" to (r.step + 1)
            )
        )
    }

    /** shown = lambarka badhanka la taabtay (0..3), -1 = waqtigii dhammaaday. */
    fun answer(shown: Int) {
        val r = room ?: return
        if (stage != DuelStage.PLAYING || intro != 0) return
        val asking = r.phase == "ask" && r.turn == myRole
        val stealing = r.phase == "steal" && r.turn != myRole
        if (!asking && !stealing) return
        if (answeredStep == r.step) return
        if (r.number < 1 || r.number > r.qIds.size) return
        answeredStep = r.step

        val q = QuestionBank.all.getOrNull(r.qIds[r.number - 1]) ?: return
        val order = orderFor(r.seed, r.number)
        val right = shown in 0..3 && order[shown] == q.correct
        val pts = Native.pointsFor(right)
        val ptsField = if (myRole == "host") "hostPts" else "guestPts"

        val m = HashMap<String, Any>()
        m["step"] = r.step + 1
        if (asking) {
            m["pick1"] = shown
            if (right) {
                m["phase"] = "reveal"
                m["result"] = "r:" + myRole
                m[ptsField] = FieldValue.increment(pts.toLong())
                m["used"] = FieldValue.arrayUnion(r.number)
            } else {
                m["phase"] = "steal"
                m["result"] = "w"
            }
        } else {
            m["pick2"] = shown
            m["phase"] = "reveal"
            m["used"] = FieldValue.arrayUnion(r.number)
            if (right) {
                m["result"] = "s:" + myRole
                m[ptsField] = FieldValue.increment(pts.toLong())
            } else {
                m["result"] = "n"
            }
        }
        update(m)
    }

    private fun hostAdvance(step: Int) {
        val r = room ?: return
        if (myRole != "host" || r.phase != "reveal" || r.step != step) return
        val done = r.used.size
        if (done >= r.qIds.size) {
            finishNow(r)
            return
        }
        val m = HashMap<String, Any>()
        m["turn"] = if (r.turn == "host") "guest" else "host"
        m["result"] = ""
        m["pick1"] = -1
        m["pick2"] = -1
        m["step"] = r.step + 1
        if (done >= BOARD_SIZE) {
            // 3 su'aalood oo dheeraad ah (aqoon guud): tuur la'aan
            m["phase"] = "preview"
            m["number"] = done + 1
        } else {
            m["phase"] = "pick"
            m["number"] = 0
        }
        update(m)
    }

    // ---------------- joojin (pause) ----------------
    /** Pick/reveal: isla markiiba la joojiyaa; haddii kale codsi ayaa loo diraa ka-dheelaha. */
    fun pauseTap() {
        val r = room ?: return
        if (stage != DuelStage.PLAYING || intro != 0 || r.paused) return
        if (pauseDenied || r.pauseReq.isNotEmpty()) return
        if (r.phase == "reveal" || r.phase == "pick") {
            update(mapOf<String, Any>("paused" to true, "pauseReq" to "", "resumeReq" to ""))
        } else {
            update(mapOf<String, Any>("pauseReq" to myRole))
        }
    }

    fun cancelPauseRequest() {
        val r = room ?: return
        if (r.pauseReq == myRole) update(mapOf<String, Any>("pauseReq" to ""))
    }

    fun acceptPause() {
        update(mapOf<String, Any>("paused" to true, "pauseReq" to "", "resumeReq" to ""))
    }

    fun declinePause() {
        val opp = if (myRole == "host") "guest" else "host"
        update(mapOf<String, Any>("pauseReq" to ("no:" + opp)))
    }

    /** Resume: haddii ka-dheelaha diyaar yahay isla markiiba; haddii kale 20s ayaa la sugaa. */
    fun requestResume() {
        val r = room ?: return
        if (!r.paused) return
        if (r.resumeReq.isNotEmpty() && r.resumeReq != myRole) {
            resume()
            return
        }
        update(mapOf<String, Any>("resumeReq" to myRole))
    }

    fun cancelResume() {
        update(mapOf<String, Any>("resumeReq" to ""))
    }

    fun resume() {
        update(mapOf<String, Any>("paused" to false, "pauseReq" to "", "resumeReq" to ""))
    }

    /** Xaaladda joojinta: 50s toos u furmid, 20s sugitaanka resume, diidmada codsiga. */
    private fun handlePauseState(r: Room) {
        if (stage != DuelStage.PLAYING) return
        if (r.paused && !lastPausedSeen) {
            lastPausedSeen = true
            pauseLeft = PAUSE_MAX_SECONDS
            pauseJob?.cancel()
            pauseJob = scope.launch {
                while (pauseLeft > 0) {
                    delay(1000)
                    pauseLeft -= 1
                }
                resume()
            }
        } else if (!r.paused && lastPausedSeen) {
            lastPausedSeen = false
            pauseJob?.cancel()
        }
        val iAsked = r.paused && r.resumeReq == myRole
        if (iAsked && !resumeCounting) {
            resumeCounting = true
            resumeLeft = RESUME_WAIT_SECONDS
            resumeJob?.cancel()
            resumeJob = scope.launch {
                while (resumeLeft > 0) {
                    delay(1000)
                    resumeLeft -= 1
                }
                resume()
            }
        } else if (!iAsked && resumeCounting) {
            resumeCounting = false
            resumeJob?.cancel()
        }
        if (r.pauseReq == "no:" + myRole && !pauseDenied) {
            pauseDenied = true
            denyJob?.cancel()
            denyJob = scope.launch {
                delay(2500)
                update(mapOf<String, Any>("pauseReq" to ""))
            }
        }
    }

    /** Ciyaarta lagu dhammeeyo: loser wuu lumiyay (forfeit). Ciyaaryahan hal mar keliya ayaa guuleysta. */
    private fun finishByForfeit(loser: String) {
        val id = roomId ?: return
        val winner = if (loser == "host") "guest" else "host"
        scope.launch {
            try {
                val ref = db.collection("rooms").document(id)
                db.runTransaction(Transaction.Function<Boolean> { tx ->
                    val s = tx.get(ref)
                    if (s.getString("status") == "playing") {
                        tx.update(
                            ref,
                            mapOf<String, Any>(
                                "status" to "finished", "phase" to "done", "winner" to winner,
                                "forfeitBy" to loser, "step" to ((s.getLong("step") ?: 0L) + 1L)
                            )
                        )
                        true
                    } else {
                        false
                    }
                }).await()
            } catch (e: Exception) {
            }
        }
    }

    fun forfeit() {
        val r = room
        if (r != null && stage == DuelStage.PLAYING) {
            val opp = if (myRole == "host") "guest" else "host"
            update(
                mapOf<String, Any>(
                    "status" to "finished", "phase" to "done", "winner" to opp,
                    "forfeitBy" to myRole, "step" to r.step + 1
                )
            )
        }
        forfeited = true
        pauseJob?.cancel()
        resumeJob?.cancel()
        denyJob?.cancel()
        hbOn = false
        matchJob?.cancel()
        timerJob?.cancel()
        watchJob?.cancel()
        hbJob?.cancel()
        vsJob?.cancel()
        stalled = false
        paused = false
        oppLag = false
        intro = 0
        stage = DuelStage.ENDED
    }

    // ---------------- nadiifin ----------------
    fun leave() {
        searchJob?.cancel()
        matchJob?.cancel()
        hbOn = false
        matched = false
        oppHbSeen = false
        searchStep = 0
        history = emptyMap()
        myRank = 0
        oppRank = 0
        lastOppHbVal = 0L
        timerJob?.cancel()
        watchJob?.cancel()
        vsJob?.cancel()
        hbJob?.cancel()
        val id = roomId
        val r = room
        detachListener()
        if (id != null && myRole == "host" && (r == null || r.status == "waiting")) {
            try {
                db.collection("rooms").document(id).delete()
            } catch (e: Exception) {
            }
        }
        stopNetWatch()
        stage = DuelStage.IDLE
        room = null
        myRole = ""
        roomId = null
        forfeited = false
        stalled = false
        intro = 0
        paused = false
        oppLag = false
        hbSeq = 0L
        netOk = true
        pauseJob?.cancel()
        resumeJob?.cancel()
        denyJob?.cancel()
        pauseDenied = false
        lastPausedSeen = false
        resumeCounting = false
        lagLeft = LAG_LIMIT_SECONDS
        confirmed = false
        lastStep = -1
        lastPhase = ""
        answeredStep = -1
    }

    private fun startNetWatch() {
        if (netCb != null) return
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    mainHandler.post { netOk = true }
                }

                override fun onLost(network: Network) {
                    mainHandler.post { netOk = isOnline(cm) }
                }
            }
            if (Build.VERSION.SDK_INT >= 24) {
                cm.registerDefaultNetworkCallback(cb)
            } else {
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, cb)
            }
            netCb = cb
        } catch (e: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun isOnline(cm: ConnectivityManager): Boolean = try {
        cm.activeNetworkInfo?.isConnected == true
    } catch (e: Exception) {
        true
    }

    private fun stopNetWatch() {
        val cb = netCb ?: return
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.unregisterNetworkCallback(cb)
        } catch (e: Exception) {
        }
        netCb = null
    }
}
