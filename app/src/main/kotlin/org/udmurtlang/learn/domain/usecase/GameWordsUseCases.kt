package org.udmurtlang.learn.domain.usecase

import org.udmurtlang.learn.domain.game.GameRoundGenerator
import org.udmurtlang.learn.domain.model.GameRound
import org.udmurtlang.learn.domain.model.GameType
import org.udmurtlang.learn.domain.model.Word
import org.udmurtlang.learn.domain.model.pictureMeaningKey
import org.udmurtlang.learn.domain.repository.ContentRepository
import javax.inject.Inject

/** Подбор слов для игр: изучаемые темы в приоритете, без повторов внутри сессии. */
class GetGameWordsUseCase @Inject constructor(
    private val content: ContentRepository,
) {
    suspend operator fun invoke(gameType: GameType, count: Int): List<Word> {
        val words = content.allWords()
        return when (gameType) {
            GameType.WORD_BUILDER -> words.filter { it.udm.filter { c -> c.isLetter() }.length in 3..8 }
                .shuffled().take(count)
            // Some concepts (greetings, family relationships and abstract local terms)
            // are not uniquely identifiable from a single picture. Keep those words
            // in learning and text-based games, but not picture recognition rounds.
            GameType.MEMORY, GameType.TRUE_FALSE -> words
                .filterNot { it.topicId in setOf("greetings", "phrases") }
                .filterNot { it.topicId == "family" && it.id !in setOf("family_54", "family_55") }
                .filterNot { it.id in setOf("udmurt_60", "udmurt_61", "food_44", "school_98", "school_101") }
                .shuffled().distinctBy(Word::pictureMeaningKey).take(count)
            else -> words.shuffled().take(count)
        }
    }

    suspend fun forReview(wordIds: List<String>, generator: GameRoundGenerator): List<GameRound.Choice> {
        val words = content.allWords()
        val byId = words.associateBy(Word::id)
        return wordIds.distinct().mapNotNull(byId::get).map { generator.choice(it, words) }
    }
}

class GetWordsGroupedByTopicUseCase @Inject constructor(
    private val content: ContentRepository,
) {
    suspend operator fun invoke(): Map<String, List<Word>> =
        content.allWords().groupBy { it.topicId }
}
