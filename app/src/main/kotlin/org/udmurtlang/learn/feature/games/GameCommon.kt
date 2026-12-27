package org.udmurtlang.learn.feature.games

import org.udmurtlang.learn.core.common.TimeProvider
import org.udmurtlang.learn.core.media.FeedbackPort
import org.udmurtlang.learn.domain.game.GameScoring
import org.udmurtlang.learn.domain.model.GameType
import org.udmurtlang.learn.domain.usecase.MarkAnswerUseCase
import org.udmurtlang.learn.domain.usecase.SubmitGameResultUseCase

/** Общая игровая сессия: счёт, серии, очки, итог. */
class GameSession(
    private val gameType: GameType,
    private val submit: SubmitGameResultUseCase,
    private val markAnswer: MarkAnswerUseCase,
    private val feedback: FeedbackPort,
    private val time: TimeProvider,
    private val isReview: Boolean = false,
) {
    var correct: Int = 0
        private set
    var streak: Int = 0
        private set
    var bestStreak: Int = 0
        private set

    private val startedAt = time.nowMillis()
    private val missedWords = linkedSetOf<String>()

    suspend fun answer(wordId: String, isCorrect: Boolean, pairedWordId: String? = null): Boolean {
        markAnswer(wordId, isCorrect)
        if (isCorrect) {
            correct++
            streak++
            bestStreak = maxOf(bestStreak, streak)
            feedback.onCorrect()
        } else {
            missedWords.add(wordId)
            pairedWordId?.let(missedWords::add)
            streak = 0
            feedback.onWrong()
        }
        return isCorrect
    }

    fun click() = feedback.onClick()

    fun victory() = feedback.onVictory()

    suspend fun finish(total: Int): GameEffect.Finished {
        val score = if (isReview) {
            0
        } else {
            submit(
                gameType = gameType,
                correct = correct,
                total = total,
                bestStreak = bestStreak,
                durationMs = time.nowMillis() - startedAt,
            ).score
        }
        return GameEffect.Finished(
            slug = gameType.slug,
            score = score,
            correct = correct,
            total = total,
            missedWordIds = missedWords.toList(),
            isReview = isReview,
        )
    }
}

sealed interface GameEffect {
    data class Finished(
        val slug: String,
        val score: Int,
        val correct: Int,
        val total: Int,
        val missedWordIds: List<String>,
        val isReview: Boolean,
    ) : GameEffect
}

enum class FeedbackKind { CORRECT, WRONG }

fun starsFor(correct: Int, total: Int): Int = GameScoring.stars(correct, total)
