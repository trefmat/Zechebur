package org.udmurtlang.learn.feature.navigation

import android.net.Uri
import org.udmurtlang.learn.feature.games.GameEffect

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val MENU = "menu"
    const val TOPICS = "topics"
    const val CARDS = "cards/{topicId}"
    fun cards(topicId: String) = "cards/$topicId"
    const val GAMES = "games"
    const val GAME = "game/{slug}?missed={missed}"
    fun game(slug: String, missed: List<String> = emptyList()): String =
        "game/$slug" + missedArgument(missed)

    const val RESULT = "result/{slug}/{score}/{correct}/{total}?missed={missed}&review={review}"
    fun result(game: GameEffect.Finished): String =
        "result/${game.slug}/${game.score}/${game.correct}/${game.total}" +
            "?review=${game.isReview}" + missedArgument(game.missedWordIds, prefix = "&")

    private fun missedArgument(words: List<String>, prefix: String = "?"): String =
        if (words.isEmpty()) "" else "${prefix}missed=${Uri.encode(words.joinToString(","))}"
    const val STATS = "stats"
    const val REPORT = "report"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val WORD_OF_DAY = "wordofday"
}
