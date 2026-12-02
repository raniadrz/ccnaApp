package com.ccna.trainer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * All study content. The JSON constructor holds everything; [filtered] gives the view for one exam
 * version (its topics, questions and labs, with that version's domain weights).
 */
class ContentRepository private constructor(
    val categories: List<Category>,
    val questions: List<Question>,
    val labs: List<Lab>,
    /** null = unfiltered (all versions). */
    val examVersion: ExamVersion?,
) {
    constructor(theoryJson: String, questionsJson: String, labsJson: String) : this(
        parseTheory(JSONObject(theoryJson)),
        parseQuestions(JSONObject(questionsJson)),
        parseLabs(JSONObject(labsJson)),
        null,
    )

    fun filtered(version: ExamVersion): ContentRepository {
        fun keep(ver: String?) = ver == null || ver == version.tag
        return ContentRepository(
            categories = categories.map { c ->
                c.copy(
                    weight = if (version == ExamVersion.V2) c.weight2 else c.weight,
                    topics = c.topics.filter { keep(it.ver) },
                )
            },
            questions = questions.filter { keep(it.ver) },
            labs = labs.filter { keep(it.ver) },
            examVersion = version,
        )
    }

    /** True when the item exists only in the selected version and not in the other one (e.g. "new in v2.0"). */
    fun isVersionOnly(ver: String?) = ver != null && ver == examVersion?.tag

    private val questionIds by lazy { questions.mapTo(HashSet()) { it.id } }
    private val labIds by lazy { labs.mapTo(HashSet()) { it.id } }

    /** Number of topics in this view the user has marked as learned. */
    fun learnedCount(isLearned: (String, String) -> Boolean) =
        categories.sumOf { c -> c.topics.count { isLearned(c.id, it.id) } }
    fun countQuestions(ids: Set<String>) = ids.count { it in questionIds }
    fun countLabs(ids: Set<String>) = ids.count { it in labIds }

    companion object {
        fun fromAssets(context: Context): ContentRepository {
            fun read(name: String) = context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
            return ContentRepository(read("theory.json"), read("questions.json"), read("labs.json"))
        }

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.optStr(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun parseTheory(root: JSONObject) = root.getJSONArray("categories").objects().map { c ->
        Category(
            id = c.getString("id"),
            title = c.getString("title"),
            icon = c.getString("icon"),
            weight = c.getInt("weight"),
            weight2 = c.optInt("weight2", c.getInt("weight")),
            description = c.getString("description"),
            topics = c.getJSONArray("topics").objects().map { t ->
                Topic(
                    id = t.getString("id"),
                    title = t.getString("title"),
                    ver = t.optStr("ver"),
                    cards = t.getJSONArray("cards").objects().map { card ->
                        TheoryCard(
                            title = card.getString("title"),
                            points = card.optJSONArray("points")?.strings() ?: emptyList(),
                            code = card.optStr("code"),
                            tip = card.optStr("tip"),
                        )
                    },
                )
            },
        )
    }

    private fun parseQuestions(root: JSONObject) = root.getJSONArray("questions").objects().map { q ->
        Question(
            id = q.getString("id"),
            categoryId = q.getString("cat"),
            text = q.getString("q"),
            options = q.getJSONArray("options").strings(),
            answers = q.getJSONArray("answer").let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() },
            explanation = q.getString("expl"),
            ver = q.optStr("ver"),
        )
    }

    private fun parseLabs(root: JSONObject) = root.getJSONArray("labs").objects().map { l ->
        Lab(
            id = l.getString("id"),
            categoryId = l.getString("cat"),
            title = l.getString("title"),
            difficulty = l.getString("difficulty"),
            objective = l.getString("objective"),
            topology = l.getString("topology"),
            steps = l.getJSONArray("steps").objects().map { s ->
                LabStep(
                    task = s.getString("task"),
                    prompt = s.getString("prompt"),
                    commands = s.getJSONArray("commands").strings(),
                    hint = s.optStr("hint"),
                    output = s.optStr("output"),
                )
            },
            verify = l.optJSONArray("verify")?.strings() ?: emptyList(),
            ver = l.optStr("ver"),
            trouble = l.optBoolean("trouble", false),
        )
    }
    }

    fun category(id: String) = categories.first { it.id == id }
    fun topic(categoryId: String, topicId: String) = category(categoryId).topics.first { it.id == topicId }
    fun lab(id: String) = labs.first { it.id == id }
    fun questionsFor(categoryId: String) = questions.filter { it.categoryId == categoryId }
}
