package com.kaftan.game

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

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
                .limit(20)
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
}
