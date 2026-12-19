package com.kaftan.game

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.random.Random

data class Entry(val uid: String, val name: String, val flag: String, val total: Long, val best: Long)

/** Isku xirka Firebase. Haddii Firebase aan la habeyn, app-ku wuxuu u shaqeeyaa offline. */
object Online {
    var available: Boolean = false
        private set

    fun init(context: Context) {
        available = try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (e: Exception) {
            false
        }
    }

    fun uid(): String? = try {
        FirebaseAuth.getInstance().currentUser?.uid
    } catch (e: Exception) {
        null
    }

    fun ensureSignedIn(onDone: (Boolean) -> Unit) {
        if (!available) {
            onDone(false)
            return
        }
        try {
            val auth = FirebaseAuth.getInstance()
            if (auth.currentUser != null) {
                onDone(true)
                return
            }
            auth.signInAnonymously()
                .addOnSuccessListener { onDone(true) }
                .addOnFailureListener { onDone(false) }
        } catch (e: Exception) {
            onDone(false)
        }
    }

    private fun toEntry(d: DocumentSnapshot) = Entry(
        d.id,
        d.getString("name") ?: "?",
        d.getString("flag") ?: "",
        d.getLong("total") ?: 0L,
        d.getLong("best") ?: 0L
    )

    /** Ku dar dhibcaha ciyaarta online ee la helay liiska hormuudka. */
    fun submitOnlinePoints(name: String, flag: String, points: Int, onDone: (Boolean) -> Unit) {
        if (!available) {
            onDone(false)
            return
        }
        try {
            val uid = uid()
            if (uid == null) {
                onDone(false)
                return
            }
            val ref = FirebaseFirestore.getInstance().collection("players").document(uid)
            ref.get()
                .addOnSuccessListener { snap ->
                    val oldTotal = snap.getLong("total") ?: 0L
                    val oldBest = snap.getLong("best") ?: 0L
                    val data = hashMapOf<String, Any>(
                        "name" to name,
                        "flag" to flag,
                        "total" to (oldTotal + points),
                        "best" to maxOf(oldBest, points.toLong())
                    )
                    ref.set(data)
                        .addOnSuccessListener { onDone(true) }
                        .addOnFailureListener { onDone(false) }
                }
                .addOnFailureListener { onDone(false) }
        } catch (e: Exception) {
            onDone(false)
        }
    }

    fun fetchTop(onResult: (List<Entry>?) -> Unit) {
        if (!available) {
            onResult(null)
            return
        }
        try {
            FirebaseFirestore.getInstance().collection("players")
                .orderBy("total", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .addOnSuccessListener { res -> onResult(res.documents.map { d -> toEntry(d) }) }
                .addOnFailureListener { onResult(null) }
        } catch (e: Exception) {
            onResult(null)
        }
    }

    /** Dhibcaha liiska hormuudka ee qof gaar ah (uid). */
    fun fetchEntry(uid: String, onResult: (Entry?) -> Unit) {
        if (!available || uid.isEmpty()) {
            onResult(null)
            return
        }
        try {
            FirebaseFirestore.getInstance().collection("players").document(uid).get()
                .addOnSuccessListener { d -> onResult(if (d.exists()) toEntry(d) else null) }
                .addOnFailureListener { onResult(null) }
        } catch (e: Exception) {
            onResult(null)
        }
    }

    fun fetchMine(onResult: (Entry?) -> Unit) {
        val uid = uid()
        if (!available || uid == null) {
            onResult(null)
            return
        }
        try {
            FirebaseFirestore.getInstance().collection("players").document(uid).get()
                .addOnSuccessListener { d -> onResult(if (d.exists()) toEntry(d) else null) }
                .addOnFailureListener { onResult(null) }
        } catch (e: Exception) {
            onResult(null)
        }
    }

    /** Kaalinta = tirada ciyaartoyda dhibco ka badan leh + 1. */
    fun fetchRank(myTotal: Long, onResult: (Int?) -> Unit) {
        if (!available) {
            onResult(null)
            return
        }
        try {
            FirebaseFirestore.getInstance().collection("players")
                .whereGreaterThan("total", myTotal)
                .count()
                .get(AggregateSource.SERVER)
                .addOnSuccessListener { snap -> onResult(snap.count.toInt() + 1) }
                .addOnFailureListener { onResult(null) }
        } catch (e: Exception) {
            onResult(null)
        }
    }

    // ---------------- username ----------------
    suspend fun signIn(): Boolean = suspendCancellableCoroutine { cont ->
        ensureSignedIn { ok -> if (cont.isActive) cont.resume(ok) }
    }

    /** true = banaan, false = la qaatay, null = khalad internet. */
    suspend fun usernameFree(name: String): Boolean? {
        if (!available) return true
        if (!signIn()) return null
        return try {
            val d = FirebaseFirestore.getInstance().collection("usernames")
                .document(name.lowercase()).get().await()
            !d.exists() || d.getString("uid") == uid()
        } catch (e: Exception) {
            null
        }
    }

    /** Magacyo kale oo banaan oo ku salaysan magaca la qoray. */
    suspend fun suggestNames(base: String, count: Int, avoid: Set<String>): List<String>? {
        if (!available) return emptyList()
        val clean = base.filter { validUserChar(it) }.take(12).ifEmpty { "player" }
        val out = ArrayList<String>()
        val tried = HashSet<String>()
        for (k in 0 until 16) {
            if (out.size >= count) break
            val n1 = Random.nextInt(10, 100)
            val n2 = Random.nextInt(100, 1000)
            val cand = when (Random.nextInt(4)) {
                0 -> clean + n1
                1 -> clean + "_" + n1
                2 -> clean + n2
                else -> clean + "." + n1
            }
            val key = cand.lowercase()
            if (key in tried || cand in avoid) continue
            tried.add(key)
            val free = usernameFree(cand)
            if (free == null) return if (out.isEmpty()) null else out
            if (free) out.add(cand)
        }
        return out
    }

    /** 0 = guul, 1 = la qaatay, 2 = khalad internet. */
    suspend fun claimUsername(newName: String, oldName: String, flag: String): Int {
        if (!available) return 0
        if (!signIn()) return 2
        val myUid = uid() ?: return 2
        val db = FirebaseFirestore.getInstance()
        val newKey = newName.lowercase()
        val oldKey = oldName.lowercase()
        val newRef = db.collection("usernames").document(newKey)
        val oldRef = if (oldKey.isNotEmpty() && oldKey != newKey) db.collection("usernames").document(oldKey) else null
        val playerRef = db.collection("players").document(myUid)
        return try {
            val ok = db.runTransaction(Transaction.Function<Boolean> { tx ->
                val n = tx.get(newRef)
                if (n.exists() && n.getString("uid") != myUid) {
                    false
                } else {
                    val o = if (oldRef != null) tx.get(oldRef) else null
                    val p = tx.get(playerRef)
                    if (!n.exists()) {
                        tx.set(newRef, hashMapOf<String, Any>("uid" to myUid, "name" to newName))
                    }
                    if (oldRef != null && o != null && o.exists() && o.getString("uid") == myUid) {
                        tx.delete(oldRef)
                    }
                    if (p.exists()) {
                        tx.update(playerRef, mapOf<String, Any>("name" to newName, "flag" to flag))
                    }
                    true
                }
            }).await()
            if (ok) 0 else 1
        } catch (e: Exception) {
            2
        }
    }
}
