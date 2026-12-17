package com.kaftan.game

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class Entry(val name: String, val total: Long, val best: Long)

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

    fun submitScore(name: String, roundScore: Int, onDone: (Boolean) -> Unit) {
        if (!available) {
            onDone(false)
            return
        }
        try {
            val uid = FirebaseAuth.getInstance().currentUser?.uid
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
                        "total" to (oldTotal + roundScore),
                        "best" to maxOf(oldBest, roundScore.toLong())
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
                .addOnSuccessListener { res ->
                    onResult(
                        res.documents.map { d ->
                            Entry(
                                d.getString("name") ?: "?",
                                d.getLong("total") ?: 0L,
                                d.getLong("best") ?: 0L
                            )
                        }
                    )
                }
                .addOnFailureListener { onResult(null) }
        } catch (e: Exception) {
            onResult(null)
        }
    }
}
