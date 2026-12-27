package org.udmurtlang.learn.feature.games

import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.udmurtlang.learn.domain.game.GameRoundGenerator
import org.udmurtlang.learn.domain.model.GameType
import org.udmurtlang.learn.domain.model.Word
import org.udmurtlang.learn.domain.usecase.GetGameWordsUseCase
import org.udmurtlang.learn.domain.usecase.MarkAnswerUseCase
import org.udmurtlang.learn.domain.usecase.SubmitGameResultUseCase
import org.udmurtlang.learn.testing.FakeActivityRepository
import org.udmurtlang.learn.testing.FakeContentRepository
import org.udmurtlang.learn.testing.FakeFeedback
import org.udmurtlang.learn.testing.FakeGameRepository
import org.udmurtlang.learn.testing.FakeProgressRepository
import org.udmurtlang.learn.testing.FakeTimeProvider

class GameReviewTest {
    private val games = FakeGameRepository()
    private val activity = FakeActivityRepository()
    private val progress = FakeProgressRepository()
    private val time = FakeTimeProvider()

    private fun session(isReview: Boolean = false) = GameSession(
        gameType = GameType.CHOICE,
        submit = SubmitGameResultUseCase(games, activity, time),
        markAnswer = MarkAnswerUseCase(progress, activity),
        feedback = FakeFeedback(),
        time = time,
        isReview = isReview,
    )

    @Test
    fun onlyDistinctMistakesAreOfferedIncludingBothCardsOfAMissedPair() = runTest {
        val session = session()
        session.answer("right", true)
        session.answer("missed", false, pairedWordId = "other_card")
        session.answer("missed", false)
        val result = session.finish(3)

        assertEquals(listOf("missed", "other_card"), result.missedWordIds)
        assertEquals(1, games.saved.size)
    }

    @Test
    fun reviewMarksWordProgressWithoutRecordingAnotherGame() = runTest {
        val review = session(isReview = true)
        review.answer("word", false)
        val result = review.finish(1)

        assertEquals(1, progress.mistakes.getValue("word"))
        assertEquals(listOf("word"), result.missedWordIds)
        assertTrue(result.isReview)
        assertTrue(games.saved.isEmpty())
        assertEquals(0, activity.games)
    }

    @Test
    fun reviewQuestionsContainOnlyMissedWordsWithDistractorsFromVocabulary() = runTest {
        val missed = Word(id = "hare", topicId = "animals", udm = "Лудкеч", ru = "заяц", transcription = "", emoji = "🐇")
        val other = missed.copy(id = "bear", udm = "Гондыр", ru = "медведь")
        val content = FakeContentRepository(emptyList(), listOf(missed, other))

        val rounds = GetGameWordsUseCase(content).forReview(
            listOf("hare", "hare", "unavailable"),
            GameRoundGenerator(Random(1)),
        )

        val round = rounds.single()
        assertEquals("hare", round.wordId)
        assertEquals("заяц", round.options[round.correctIndex])
        assertTrue("медведь" in round.options)
    }
}
