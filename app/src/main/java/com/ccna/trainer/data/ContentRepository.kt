package com.ccna.trainer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * All study content. The JSON constructor holds everything, grouped by the six v1.1 domains;
 * [filtered] gives the view for one exam version: its topics, cards, questions and labs, grouped
 * and weighted by that version's official domains.
 */
class ContentRepository private constructor(
    val categories: List<Category>,
    val questions: List<Question>,
    val labs: List<Lab>,
    private val v2: V2Layout?,
    /** null = unfiltered (all versions). */
    val examVersion: ExamVersion?,
) {
    constructor(theoryJson: String, questionsJson: String, labsJson: String) : this(
        JSONObject(theoryJson), parseQuestions(JSONObject(questionsJson)), parseLabs(JSONObject(labsJson)),
    )

    private constructor(theory: JSONObject, questions: List<Question>, labs: List<Lab>) : this(
        parseTheory(theory), questions, labs, theory.optJSONObject("v2")?.let(::parseV2), null,
    )

    fun filtered(version: ExamVersion): ContentRepository {
        fun keep(ver: String?) = ver == null || ver == version.tag
        fun Topic.forVersion() = copy(cards = cards.filter { keep(it.ver) })
        val layout = v2
        if (version == ExamVersion.V2 && layout != null) {
            val topicsByRef = categories.flatMap { c -> c.topics.map { "${c.id}/${it.id}" to it } }.toMap()
            return ContentRepository(
                categories = layout.domains.map { d ->
                    Category(
                        id = d.id, title = d.title, icon = d.icon, weight = d.weight, description = d.description,
                        topics = d.topicRefs.mapNotNull { topicsByRef[it] }.filter { keep(it.ver) }.map { it.forVersion() },
                    )
                },
                questions = questions.filter { keep(it.ver) }.map { it.copy(categoryId = layout.domainOfQuestion(it)) },
                labs = labs.filter { keep(it.ver) }.map { it.copy(categoryId = layout.domainOfLab(it)) },
                v2 = layout,
                examVersion = version,
            )
        }
        return ContentRepository(
            categories = categories.map { c -> c.copy(topics = c.topics.filter { keep(it.ver) }.map { it.forVersion() }) },
            questions = questions.filter { keep(it.ver) },
            labs = labs.filter { keep(it.ver) },
            v2 = v2,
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

    fun category(id: String) = categories.first { it.id == id }
    fun topic(categoryId: String, topicId: String) = category(categoryId).topics.first { it.id == topicId }
    fun lab(id: String) = labs.first { it.id == id }
    fun questionsFor(categoryId: String) = questions.filter { it.categoryId == categoryId }

    companion object {
        fun fromAssets(context: Context): ContentRepository {
            fun read(name: String) = context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
            return ContentRepository(read("theory.json"), read("questions.json"), read("labs.json"))
        }

        private fun JSONArray.strings(): List<String> = (0 until length()).map { getString(it) }
        private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
        private fun JSONObject.optStr(key: String): String? = if (has(key) && !isNull(key)) getString(key) else null
        private fun JSONObject?.stringMap(): Map<String, String> =
            this?.keys()?.asSequence()?.associateWith { getString(it) } ?: emptyMap()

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
                        ver = t.optStr("ver"),
                        cards = t.getJSONArray("cards").objects().map { card ->
                            TheoryCard(
                                title = card.getString("title"),
                                points = card.optJSONArray("points")?.strings() ?: emptyList(),
                                code = card.optStr("code"),
                                tip = card.optStr("tip"),
                                ver = card.optStr("ver"),
                            )
                        },
                    )
                },
            )
        }

        private fun parseV2(v: JSONObject) = V2Layout(
            domains = v.getJSONArray("domains").objects().map { d ->
                DomainDef(
                    id = d.getString("id"),
                    title = d.getString("title"),
                    icon = d.getString("icon"),
                    weight = d.getInt("weight"),
                    description = d.getString("description"),
                    topicRefs = d.getJSONArray("topics").strings(),
                )
            },
            catMap = v.optJSONObject("catMap").stringMap(),
            questionDomain = v.optJSONObject("questions").stringMap(),
            labDomain = v.optJSONObject("labs").stringMap(),
        )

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
}
