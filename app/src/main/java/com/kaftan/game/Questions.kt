package com.kaftan.game

import android.content.Context
import org.json.JSONArray

enum class Category(val en: String, val so: String) {
    GENERAL("General knowledge", "Aqoon guud"),
    SOMALIA("Somalia", "Soomaaliya"),
    ENGLISH("English", "Ingiriisi"),
    SCIENCE("Science", "Sayniska")
}

class Question(
    val category: Category,
    private val text: String,
    private val opts: List<String>,
    val correct: Int
) {
    fun text(so: Boolean): String = text
    fun options(so: Boolean): List<String> = opts
}

/** Bangiga su'aalaha: waxaa laga akhriyaa assets/questions.json (200 su'aalood). */
object QuestionBank {
    @Volatile
    var all: List<Question> = emptyList()
        private set

    fun load(ctx: Context) {
        if (all.isNotEmpty()) return
        try {
            val text = ctx.assets.open("questions.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(text)
            val list = ArrayList<Question>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cat = when (o.optString("category")) {
                    "Somalia" -> Category.SOMALIA
                    "English" -> Category.ENGLISH
                    "Science" -> Category.SCIENCE
                    else -> Category.GENERAL
                }
                val oa = o.getJSONArray("options")
                val opts = ArrayList<String>()
                for (k in 0 until oa.length()) opts.add(oa.getString(k))
                val letter = o.optString("correct", "A").trim().uppercase().firstOrNull() ?: 'A'
                val c = letter - 'A'
                if (opts.size == 4 && c in 0..3) {
                    list.add(Question(cat, o.getString("q"), opts, c))
                }
            }
            all = list
        } catch (e: Exception) {
        }
    }

    /**
     * Doorta su'aalo aan soo noqnoqon: su'aal la arkay ma soo laabanayso ilaa dhammaan la isticmaalo.
     * Su'aalaha la arkay waxay ku kaydsan yihiin taleefanka (seen_q).
     */
    @Synchronized
    fun pick(ctx: Context, count: Int, only: Category?, exclude: Set<Int> = emptySet()): List<Int> {
        load(ctx)
        val prefs = ctx.getSharedPreferences("kaftan", Context.MODE_PRIVATE)
        val seen = HashSet<Int>()
        val raw = prefs.getString("seen_q", "") ?: ""
        for (s in raw.split(",")) {
            val v = s.toIntOrNull()
            if (v != null) seen.add(v)
        }
        val pool = all.indices.filter { (only == null || all[it].category == only) && it !in exclude }
        var fresh = pool.filter { it !in seen }
        if (fresh.size < count) {
            seen.removeAll(pool.toSet())
            fresh = pool
        }
        val chosen = fresh.shuffled().take(count)
        seen.addAll(chosen)
        prefs.edit().putString("seen_q", seen.joinToString(",")).apply()
        return chosen
    }
}
