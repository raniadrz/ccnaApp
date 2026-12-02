package com.ccna.trainer.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import java.util.Calendar

/** Persists study progress in SharedPreferences. */
class ProgressStore(private val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("progress", Context.MODE_PRIVATE))

    /** Bumped on each change so Compose screens re-read progress. */
    val version = mutableIntStateOf(0)

    /** Exam blueprint the user studies for. Defaults to the version in force on the current date. */
    val examVersion = mutableStateOf(
        ExamVersion.fromTag(prefs.getString("exam_version", null)) ?: defaultExamVersion(Calendar.getInstance())
    )
    fun setExamVersion(v: ExamVersion) {
        prefs.edit().putString("exam_version", v.tag).apply()
        examVersion.value = v
    }

    companion object {
        /** v2.0 exams start on 3 February 2027 (as yyyymmdd). */
        const val V2_START = 20270203
        fun defaultExamVersion(today: Calendar): ExamVersion {
            val ymd = today.get(Calendar.YEAR) * 10000 + (today.get(Calendar.MONTH) + 1) * 100 + today.get(Calendar.DAY_OF_MONTH)
            return if (ymd < V2_START) ExamVersion.V1 else ExamVersion.V2
        }
    }

    private fun set(key: String): Set<String> = prefs.getStringSet(key, emptySet())!!.toSet()
    private fun putSet(key: String, value: Set<String>) {
        prefs.edit().putStringSet(key, value).apply()
        version.intValue++
    }

    // Theory
    // Stored as "category/topic". Topic ids are unique, and a topic can sit in a different domain
    // in v1.1 and v2.0, so lookups match on the topic id only.
    fun learnedTopics(): Set<String> = set("learned")
    @Suppress("UNUSED_PARAMETER")
    fun isLearned(catId: String, topicId: String) = learnedTopics().any { it.substringAfter('/') == topicId }
    fun setLearned(catId: String, topicId: String, learned: Boolean) {
        val s = learnedTopics().filterTo(mutableSetOf()) { it.substringAfter('/') != topicId }
        if (learned) s += "$catId/$topicId"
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
        val keepVersion = prefs.getString("exam_version", null)
        prefs.edit().clear().apply { if (keepVersion != null) putString("exam_version", keepVersion) }.apply()
        version.intValue++
    }
}
