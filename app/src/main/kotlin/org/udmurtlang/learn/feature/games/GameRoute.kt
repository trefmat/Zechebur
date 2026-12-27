package org.udmurtlang.learn.feature.games

import androidx.compose.runtime.Composable
import org.udmurtlang.learn.feature.games.builder.BuilderScreen
import org.udmurtlang.learn.feature.games.choice.ChoiceGameScreen
import org.udmurtlang.learn.feature.games.memory.MemoryScreen
import org.udmurtlang.learn.feature.games.oddoneout.OddOneOutScreen
import org.udmurtlang.learn.feature.games.sorting.SortingScreen
import org.udmurtlang.learn.feature.games.truefalse.TrueFalseScreen
import org.udmurtlang.learn.domain.model.GameType

@Composable
fun GameRoute(
    slug: String,
    isReview: Boolean,
    onFinished: (GameEffect.Finished) -> Unit,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
) {
    val gameType = GameType.entries.find { it.slug == slug } ?: GameType.CHOICE
    if (isReview) {
        ChoiceGameScreen(onFinished = { onFinished(it.copy(slug = gameType.slug)) }, onBack = onBack)
        return
    }
    when (gameType) {
        GameType.CHOICE, GameType.LISTENING, GameType.UDMURT_CHOICE ->
            ChoiceGameScreen(onFinished = onFinished, onBack = onBack)
        GameType.ODD_ONE_OUT -> OddOneOutScreen(onFinished = onFinished, onBack = onBack, onSpeak = onSpeak)
        GameType.SORTING -> SortingScreen(onFinished = onFinished, onBack = onBack, onSpeak = onSpeak)
        GameType.MEMORY -> MemoryScreen(onFinished = onFinished, onBack = onBack)
        GameType.WORD_BUILDER -> BuilderScreen(onFinished = onFinished, onBack = onBack)
        GameType.TRUE_FALSE -> TrueFalseScreen(onFinished = onFinished, onBack = onBack)
    }
}
