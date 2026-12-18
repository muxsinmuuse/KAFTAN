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

const val PICK_SECONDS = 22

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
    val winner: String
)

/** Isku-xirka laba ciyaartood: shaqooyinka lagu dhex-dhigay awoodda labada telefoon. */
fun orderFor(seed: Long, number: Int): List<Int> =
    listOf(0, 1, 2, 3).shuffled(Random(seed * 31L + number))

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
        n("hostPts"), n("guestPts"), s("result"), s("winner")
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
    var vsIntro by mutableStateOf(false)
        private set
    var secondsLeft by mutableIntStateOf(ScoreCalculator.QUESTION_SECONDS)
        private set
    var pickSeconds by mutableIntStateOf(PICK_SECONDS)
        private set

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
    private var forfeited = false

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
        startNetWatch()
        Online.ensureSignedIn { ok ->
            if (stage != DuelStage.SEARCHING) return@ensureSignedIn
            if (!ok) {
                stage = DuelStage.NOTFOUND
                return@ensureSignedIn
            }
            myUid = Online.uid() ?: ""
            searchJob = scope.launch { searchLoop() }
        }
    }

    private suspend fun searchLoop() {
        val started = System.currentTimeMillis()
        try {
            if (tryJoinExisting(null)) return

            val ref = db.collection("rooms").document()
            val qIds = (0 until ALL_QUESTIONS.size).shuffled().take(ScoreCalculator.QUESTIONS_PER_ROUND)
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

            while (stage == DuelStage.SEARCHING && System.currentTimeMillis() - started < 60000L) {
                delay(4000)
                if (stage != DuelStage.SEARCHING) break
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
            if (stage == DuelStage.SEARCHING) {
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
        val cands = snaps.documents.filter { d ->
            val host = d.getString("hostUid") ?: ""
            host.isNotEmpty() && host != myUid && (myRoomId == null || d.id < myRoomId)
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
            try {
                ref.update("status", "dead").await()
            } catch (e: Exception) {
            }
            detachListener()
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
        room = r
        if (myRole == "host" && r.status == "joined" && r.guestUid.isNotEmpty() && !confirmed) {
            confirmed = true
            snap.reference.update(mapOf<String, Any>("status" to "playing", "step" to 1))
        }
        if (r.status == "playing" && stage == DuelStage.SEARCHING) enterPlaying()
        if (r.status == "finished" && stage != DuelStage.ENDED && stage != DuelStage.IDLE) {
            stage = DuelStage.ENDED
            timerJob?.cancel()
            watchJob?.cancel()
            return
        }
        if (stage == DuelStage.PLAYING && (r.step != lastStep || r.phase != lastPhase)) {
            lastStep = r.step
            lastPhase = r.phase
            restartTimers(r)
        }
    }

    private fun enterPlaying() {
        stage = DuelStage.PLAYING
        vsIntro = true
        lastChange = System.currentTimeMillis()
        vsJob?.cancel()
        vsJob = scope.launch {
            delay(2800)
            vsIntro = false
            lastChange = System.currentTimeMillis()
        }
        watchJob?.cancel()
        watchJob = scope.launch {
            while (true) {
                delay(2000)
                stalled = stage == DuelStage.PLAYING && !vsIntro &&
                    System.currentTimeMillis() - lastChange > 40000L
            }
        }
    }

    // ---------------- waqtiyada ----------------
    private fun restartTimers(r: Room) {
        timerJob?.cancel()
        when (r.phase) {
            "ask", "steal" -> {
                secondsLeft = ScoreCalculator.QUESTION_SECONDS
                val actor = isActor(r)
                timerJob = scope.launch {
                    while (secondsLeft > 0) {
                        delay(1000)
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
                        pickSeconds -= 1
                    }
                    if (mine) {
                        val free = (1..10).filter { it !in r.used }
                        if (free.isNotEmpty()) pick(free.random())
                    }
                }
            }
            "reveal" -> {
                if (myRole == "host") {
                    val step = r.step
                    timerJob = scope.launch {
                        delay(2200)
                        hostAdvance(step)
                    }
                }
            }
            else -> {
            }
        }
    }

    // ---------------- ficil-ciyaareed ----------------
    private fun update(m: Map<String, Any>) {
        val id = roomId ?: return
        try {
            db.collection("rooms").document(id).update(m)
        } catch (e: Exception) {
        }
    }

    fun pick(n: Int) {
        val r = room ?: return
        if (stage != DuelStage.PLAYING || r.phase != "pick" || r.turn != myRole) return
        if (n !in 1..10 || n in r.used) return
        update(mapOf<String, Any>("number" to n, "phase" to "ask", "step" to r.step + 1))
    }

    /** shown = lambarka badhanka la taabtay (0..3), -1 = waqtigii dhammaaday. */
    fun answer(shown: Int) {
        val r = room ?: return
        if (stage != DuelStage.PLAYING) return
        val asking = r.phase == "ask" && r.turn == myRole
        val stealing = r.phase == "steal" && r.turn != myRole
        if (!asking && !stealing) return
        if (answeredStep == r.step) return
        if (r.number < 1 || r.number > r.qIds.size) return
        answeredStep = r.step

        val q = ALL_QUESTIONS[r.qIds[r.number - 1]]
        val order = orderFor(r.seed, r.number)
        val right = shown in 0..3 && order[shown] == q.correct
        val pts = ScoreCalculator.pointsFor(right, secondsLeft)
        val ptsField = if (myRole == "host") "hostPts" else "guestPts"

        val m = HashMap<String, Any>()
        m["step"] = r.step + 1
        if (asking) {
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
        if (r.used.size >= ScoreCalculator.QUESTIONS_PER_ROUND) {
            val w = if (r.hostPts > r.guestPts) "host" else if (r.guestPts > r.hostPts) "guest" else "draw"
            update(mapOf<String, Any>("status" to "finished", "phase" to "done", "winner" to w, "step" to r.step + 1))
        } else {
            update(
                mapOf<String, Any>(
                    "turn" to (if (r.turn == "host") "guest" else "host"),
                    "phase" to "pick",
                    "number" to 0,
                    "result" to "",
                    "step" to r.step + 1
                )
            )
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
        timerJob?.cancel()
        watchJob?.cancel()
        stalled = false
        stage = DuelStage.ENDED
    }

    // ---------------- nadiifin ----------------
    fun leave() {
        searchJob?.cancel()
        timerJob?.cancel()
        watchJob?.cancel()
        vsJob?.cancel()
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
        vsIntro = false
        netOk = true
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
