package org.udmurtlang.learn.domain.game

import org.udmurtlang.learn.domain.model.GameRound
import org.udmurtlang.learn.domain.model.MemorySide
import org.udmurtlang.learn.domain.model.SortItem
import org.udmurtlang.learn.domain.model.Topic
import org.udmurtlang.learn.domain.model.Word
import org.udmurtlang.learn.domain.model.pictureMeaningKey
import kotlin.random.Random

object UdmurtAlphabet {
    val letters: List<String> = "абвгдеёжӝзӟиӥйклмноӧпрстуфхцчӵшщъыьэюя".map(Char::toString)

    fun isUdmurtLetter(letter: String): Boolean = letter in letters
}

data class SortingTheme(
    val id: String,
    val titleRu: String,
    val leftCategory: String,
    val rightCategory: String,
    val leftTopicIds: Set<String>,
    val rightTopicIds: Set<String>,
)

object SortingThemes {
    val all: List<SortingTheme> = listOf(
        SortingTheme(
            id = "animals_plants",
            titleRu = "Животные и растения",
            leftCategory = "Животные",
            rightCategory = "Растения",
            leftTopicIds = setOf("animals_wild", "animals_home"),
            rightTopicIds = setOf("vegetables", "berries"),
        ),
        SortingTheme(
            id = "edible",
            titleRu = "Съедобное и несъедобное",
            leftCategory = "Съедобное",
            rightCategory = "Несъедобное",
            leftTopicIds = setOf("food", "vegetables", "berries"),
            rightTopicIds = setOf("clothes", "animals_wild", "family"),
        ),
    )
}

class GameRoundGenerator(private val random: Random) {

    fun choice(word: Word, pool: List<Word>, optionCount: Int = 4, reverse: Boolean = false): GameRound.Choice {
        fun prompt(item: Word) = if (reverse) item.ru else item.udm
        fun answer(item: Word) = if (reverse) item.udm else item.ru
        val correct = answer(word)
        val others = pool.filterNot { prompt(it).equals(prompt(word), ignoreCase = true) }
            .shuffled(random)
            .map(::answer)
            .filterNot { it.equals(correct, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .take(optionCount - 1)
        val options = (others + correct).shuffled(random)
        return GameRound.Choice(
            wordId = word.id,
            promptUdm = word.udm,
            promptEmoji = word.emoji,
            options = options,
            correctIndex = options.indexOf(correct),
            promptRu = word.ru,
        )
    }

    fun oddOneOut(wordsByTopic: Map<String, List<Word>>, minGroup: Int = 3): GameRound.OddOneOut? {
        val groups = wordsByTopic.filterValues { it.size >= minGroup + 1 }.keys.toList()
        if (groups.size < 2) return null
        val mainTopic = groups.random(random)
        val otherTopic = (groups - mainTopic).random(random)
        val mainWords = wordsByTopic.getValue(mainTopic).shuffled(random).take(minGroup)
        val odd = wordsByTopic.getValue(otherTopic).random(random)
        val all = (mainWords + odd).shuffled(random)
        return GameRound.OddOneOut(
            wordId = odd.id,
            oddWordId = odd.id,
            words = all,
            oddIndex = all.indexOf(odd),
        )
    }

    fun sorting(
        allWords: List<Word>,
        theme: SortingTheme,
        itemCount: Int = 6,
    ): GameRound.Sorting? {
        val left = allWords.filter { it.topicId in theme.leftTopicIds }.shuffled(random)
        val right = allWords.filter { it.topicId in theme.rightTopicIds }.shuffled(random)
        if (left.isEmpty() || right.isEmpty()) return null
        val takeLeft = (itemCount / 2).coerceIn(1, left.size)
        val takeRight = (itemCount - takeLeft).coerceIn(1, right.size)
        val items = (left.take(takeLeft).map { SortItem(it.id, it.udm, it.emoji, 0) } +
            right.take(takeRight).map { SortItem(it.id, it.udm, it.emoji, 1) }).shuffled(random)
        return GameRound.Sorting(
            wordId = items.first().wordId,
            items = items,
            categoryNames = listOf(theme.leftCategory, theme.rightCategory),
        )
    }

    fun memory(words: List<Word>, pairCount: Int = 4): GameRound.MemoryCard? {
        if (words.size < pairCount) return null
        // Synonymous prompts can depict the same idea. Avoid ambiguous pairs.
        val chosen = words.shuffled(random).distinctBy(Word::pictureMeaningKey).take(pairCount)
        if (chosen.size < pairCount) return null
        val left = chosen.map { MemorySide(it.id, it.udm, isEmoji = false) }.shuffled(random)
        val right = chosen.map { MemorySide(it.id, it.emoji, isEmoji = true, pictureDescription = it.ru) }
            .shuffled(random)
        return GameRound.MemoryCard(wordId = chosen.first().id, left = left, right = right)
    }

    fun builder(word: Word): GameRound.Builder? {
        val letters = word.udm.lowercase().filter { it.isLetter() }
            .map { it.toString() }
        if (letters.size < 2) return null
        val scrambled = scramble(letters)
        return GameRound.Builder(
            wordId = word.id,
            udm = word.udm,
            ru = word.ru,
            emoji = word.emoji,
            letters = scrambled,
        )
    }

    fun trueFalse(word: Word, pool: List<Word>): GameRound.TrueFalse {
        val distractor = if (random.nextBoolean()) {
            pool.filter {
                it.id != word.id &&
                    it.pictureMeaningKey() != word.pictureMeaningKey() && !it.udm.equals(word.udm, ignoreCase = true)
            }.randomOrNull(random)
        } else null
        val picturedWord = distractor ?: word
        return GameRound.TrueFalse(
            word.id, word.udm, picturedWord.emoji,
            isTrue = distractor == null,
            pictureWordId = picturedWord.id,
            pictureDescription = picturedWord.ru,
        )
    }

    fun wordOfDayIndex(total: Int, dayEpochDay: Long): Int =
        ((dayEpochDay % total) + total).toInt() % total

    private fun scramble(letters: List<String>): List<String> {
        if (letters.size < 2) return letters
        var result = letters.shuffled(random)
        var guard = 0
        while (result == letters && guard < 8) {
            result = result.shuffled(random)
            guard++
        }
        return result
    }
}
