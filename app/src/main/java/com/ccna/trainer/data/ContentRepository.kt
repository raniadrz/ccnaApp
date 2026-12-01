package com.ccna.trainer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads all study content from the JSON files in assets/. */
class ContentRepository(theoryJson: String, questionsJson: String, labsJson: String) {

    val categories: List<Category> = parseTheory(JSONObject(theoryJson))
    val questions: List<Question> = parseQuestions(JSONObject(questionsJson))
    val labs: List<Lab> = parseLabs(JSONObject(labsJson))

    companion object {
        fun fromAssets(context: Context): ContentRepository {
            fun read(name: String) = context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
            return ContentRepository(read("theory.json"), read("questions.json"), read("labs.json"))
        }
    }

    fun category(id: String) = categories.first { it.id == id }
    fun topic(categoryId: String, topicId: String) = category(categoryId).topics.first { it.id == topicId }
    fun lab(id: String) = labs.first { it.id == id }
    fun questionsFor(categoryId: String) = questions.filter { it.categoryId == categoryId }

    private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
    private fun JSONObject.optStr(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null

    private fun parseTheory(root: JSONObject) = root.getJSONArray("categories").objects().map { c ->
        Category(
            id = c.getString("id"),
            title = c.getString("title"),
            icon = c.getString("icon"),
            weight = c.getInt("weight"),
            description = c.getString("description"),
            topics = c.getJSONArray("topics").objects().map { t ->
                Topic(
                    id = t.getString("id"),
                    title = t.getString("title"),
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
                )
            },
            verify = l.optJSONArray("verify")?.strings() ?: emptyList(),
        )
    }
}
