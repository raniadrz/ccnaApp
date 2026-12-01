package com.ccna.trainer.data

data class TheoryCard(
    val title: String,
    val points: List<String>,
    val code: String?,
    val tip: String?,
)

data class Topic(
    val id: String,
    val title: String,
    val cards: List<TheoryCard>,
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
) {
    val isMultiple: Boolean get() = answers.size > 1
}

data class LabStep(
    val task: String,
    val prompt: String,
    val commands: List<String>,
    val hint: String?,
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
)
