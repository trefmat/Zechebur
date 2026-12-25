package org.udmurtlang.learn.domain.model

data class Topic(
    val id: String,
    val slug: String,
    val titleUdm: String,
    val titleRu: String,
    val color: Long,
    val emoji: String,
    val sortOrder: Int,
)

data class Word(
    val id: String,
    val topicId: String,
    val udm: String,
    val ru: String,
    val transcription: String,
    val emoji: String,
    val exampleUdm: String? = null,
    val exampleRu: String? = null,
)

/** Group pictures which may reasonably be mistaken for each other in a recognition game. */
fun Word.pictureMeaningKey(): String = when (id) {
    "berries_86", "berries_89" -> "picture:red_forest_berries"
    "berries_87", "berries_88" -> "picture:strawberries"
    "animals_home_29", "animals_home_30" -> "picture:sheep"
    else -> ru.trim().lowercase()
}
