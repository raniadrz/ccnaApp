package com.ccna.trainer.data

data class TheoryCard(
    val title: String,
    val points: List<String>,
    val code: String?,
    val tip: String?,
    val ver: String? = null,
)

/** CCNA 200-301 blueprint version. Content tagged with a version exists only in that one. */
enum class ExamVersion(val tag: String, val label: String) {
    V1("v1", "v1.1"),
    V2("v2", "v2.0");

    companion object {
        fun fromTag(tag: String?): ExamVersion? = entries.firstOrNull { it.tag == tag }
    }
}

data class Topic(
    val id: String,
    val title: String,
    val cards: List<TheoryCard>,
    val ver: String? = null,
)

data class Category(
    val id: String,
    val title: String,
    val icon: String,
    val weight: Int,
    val description: String,
    val topics: List<Topic>,
)

data class Question(
    val id: String,
    val categoryId: String,
    val text: String,
    val options: List<String>,
    val answers: Set<Int>,
    val explanation: String,
    val ver: String? = null,
) {
    val isMultiple: Boolean get() = answers.size > 1
}

data class LabStep(
    val task: String,
    val prompt: String,
    val commands: List<String>,
    val hint: String?,
    /** Simulated device output printed once the step is complete. */
    val output: String? = null,
)

data class Lab(
    val id: String,
    val categoryId: String,
    val title: String,
    val difficulty: String,
    val objective: String,
    val topology: String,
    val steps: List<LabStep>,
    val verify: List<String>,
    val ver: String? = null,
    /** "Find the fault" troubleshooting lab. */
    val trouble: Boolean = false,
)

/** A domain of the v2.0 blueprint and the topics (as "category/topic") it groups. */
data class DomainDef(
    val id: String,
    val title: String,
    val icon: String,
    val weight: Int,
    val description: String,
    val topicRefs: List<String>,
)

/** How the content maps onto the five v2.0 exam domains. */
data class V2Layout(
    val domains: List<DomainDef>,
    /** Default domain for items of a v1.1 category, when it differs from the category id. */
    val catMap: Map<String, String>,
    val questionDomain: Map<String, String>,
    val labDomain: Map<String, String>,
) {
    fun domainOfQuestion(q: Question) = questionDomain[q.id] ?: catMap[q.categoryId] ?: q.categoryId
    fun domainOfLab(l: Lab) = labDomain[l.id] ?: catMap[l.categoryId] ?: l.categoryId
}
