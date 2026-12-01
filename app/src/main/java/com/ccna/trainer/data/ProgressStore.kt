package com.ccna.trainer.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf

/** Persists study progress in SharedPreferences. */
class ProgressStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("progress", Context.MODE_PRIVATE))

    /** Bumped on each change so Compose screens re-read progress. */
    val version = mutableIntStateOf(0)

    private fun set(key: String): Set<String> = prefs.getStringSet(key, emptySet())!!.toSet()
    private fun putSet(key: String, value: Set<String>) {
        prefs.edit().putStringSet(key, value).apply()
        version.intValue++
    }

    // Theory
    fun learnedTopics(): Set<String> = set("learned")
    fun isLearned(catId: String, topicId: String) = "$catId/$topicId" in learnedTopics()
    fun setLearned(catId: String, topicId: String, learned: Boolean) {
        val s = learnedTopics().toMutableSet()
        if (learned) s += "$catId/$topicId" else s -= "$catId/$topicId"
        putSet("learned", s)
    }

    // Labs
    fun completedLabs(): Set<String> = set("labs")
    fun setLabCompleted(id: String, done: Boolean) {
        val s = completedLabs().toMutableSet()
        if (done) s += id else s -= id
        putSet("labs", s)
    }

    // Questions answered wrong (for "review mistakes" mode)
    fun wrongQuestions(): Set<String> = set("wrong")
    fun recordAnswers(correct: Collection<String>, wrong: Collection<String>) {
        val s = wrongQuestions().toMutableSet()
        s -= correct.toSet()
        s += wrong
        putSet("wrong", s)
        val seen = set("seen").toMutableSet()
        seen += correct
        seen += wrong
        putSet("seen", seen)
    }
    fun seenQuestions(): Set<String> = set("seen")

    // Scores (percent) per quiz key, e.g. "cat:network" or "exam"
    fun bestScore(key: String): Int = prefs.getInt("best_$key", -1)
    fun lastScore(key: String): Int = prefs.getInt("last_$key", -1)
    fun recordScore(key: String, percent: Int) {
        val e = prefs.edit().putInt("last_$key", percent)
        if (percent > bestScore(key)) e.putInt("best_$key", percent)
        if (key == "exam") {
            val history = prefs.getString("exam_history", "")!!
            val updated = (history.split(',').filter { it.isNotBlank() } + percent.toString()).takeLast(10)
            e.putString("exam_history", updated.joinToString(","))
        }
        e.apply()
        version.intValue++
    }
    fun examHistory(): List<Int> =
        prefs.getString("exam_history", "")!!.split(',').mapNotNull { it.toIntOrNull() }

    fun resetAll() {
        prefs.edit().clear().apply()
        version.intValue++
    }
}
