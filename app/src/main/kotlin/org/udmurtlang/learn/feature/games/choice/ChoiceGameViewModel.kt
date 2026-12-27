package org.udmurtlang.learn.feature.games.choice

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.udmurtlang.learn.core.common.TimeProvider
import org.udmurtlang.learn.core.media.FeedbackPort
import org.udmurtlang.learn.core.media.WordSpeaker
import org.udmurtlang.learn.core.media.hasBundledSpeech
import org.udmurtlang.learn.domain.game.GameRoundGenerator
import org.udmurtlang.learn.domain.model.GameRound
import org.udmurtlang.learn.domain.model.GameType
import org.udmurtlang.learn.domain.repository.SettingsRepository
import org.udmurtlang.learn.domain.usecase.GetGameWordsUseCase
import org.udmurtlang.learn.domain.usecase.MarkAnswerUseCase
import org.udmurtlang.learn.domain.usecase.SubmitGameResultUseCase
import org.udmurtlang.learn.feature.games.FeedbackKind
import org.udmurtlang.learn.feature.games.GameEffect
import org.udmurtlang.learn.feature.games.GameSession
import javax.inject.Inject
import kotlin.random.Random

data class ChoiceState(
    val rounds: List<GameRound.Choice> = emptyList(),
    val index: Int = 0,
    val correctCount: Int = 0,
    val feedback: FeedbackKind? = null,
    val selected: Int? = null,
    val locked: Boolean = false,
    val audioEnabled: Boolean? = null,
) {
    val current: GameRound.Choice? get() = rounds.getOrNull(index)
    val finished: Boolean get() = rounds.isNotEmpty() && index >= rounds.size
}

sealed interface ChoiceIntent {
    data class Select(val optionIndex: Int) : ChoiceIntent
    data object Next : ChoiceIntent
}

@HiltViewModel
class ChoiceGameViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext context: Context,
    getWords: GetGameWordsUseCase,
    submit: SubmitGameResultUseCase,
    markAnswer: MarkAnswerUseCase,
    feedback: FeedbackPort,
    time: TimeProvider,
    settings: SettingsRepository,
    private val speaker: WordSpeaker,
) : ViewModel() {

    private val generator = GameRoundGenerator(Random.Default)
    private val reviewWordIds = savedStateHandle.get<String>("missed")?.split(',')
        .orEmpty().filter(String::isNotBlank).distinct()
    val isReview = reviewWordIds.isNotEmpty()
    val gameType = when (savedStateHandle.get<String>("slug").takeUnless { isReview }) {
        GameType.LISTENING.slug -> GameType.LISTENING
        GameType.UDMURT_CHOICE.slug -> GameType.UDMURT_CHOICE
        else -> GameType.CHOICE
    }
    private val session = GameSession(gameType, submit, markAnswer, feedback, time, isReview = isReview)

    private val _state = MutableStateFlow(ChoiceState())
    val state: StateFlow<ChoiceState> = _state.asStateFlow()

    private val _effects = Channel<GameEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        viewModelScope.launch {
            if (isReview) {
                val rounds = getWords.forReview(reviewWordIds, generator)
                _state.update { it.copy(rounds = rounds) }
                if (rounds.isEmpty()) finish()
                return@launch
            }
            val candidates = getWords(gameType, if (gameType == GameType.CHOICE) ROUNDS else ROUNDS * 3)
            val words = if (gameType == GameType.LISTENING) withContext(Dispatchers.IO) {
                candidates.filter { hasBundledSpeech(context.assets, it.udm) }
            } else candidates
            val prompts = when (gameType) {
                GameType.LISTENING -> words.distinctBy { it.udm.lowercase() }
                GameType.UDMURT_CHOICE -> words.distinctBy { it.ru.lowercase() }
                else -> words
            }
            val rounds = prompts.take(ROUNDS).map {
                generator.choice(it, words, reverse = gameType == GameType.UDMURT_CHOICE)
            }
            _state.update { it.copy(rounds = rounds) }
            if (rounds.isEmpty()) finish()
        }
        if (gameType == GameType.LISTENING) {
            viewModelScope.launch {
                settings.settings.collect { current ->
                    _state.update { it.copy(audioEnabled = current.soundEnabled && current.ttsVolume > 0f) }
                }
            }
        }
    }

    fun onIntent(intent: ChoiceIntent) {
        when (intent) {
            is ChoiceIntent.Select -> select(intent.optionIndex)
            ChoiceIntent.Next -> next()
        }
    }

    fun speakPrompt() {
        _state.value.current?.let { speaker.speak(it.promptUdm) }
    }

    private fun select(optionIndex: Int) {
        val current = _state.value.current ?: return
        if (_state.value.locked || optionIndex !in current.options.indices) return
        val isCorrect = optionIndex == current.correctIndex
        _state.update { it.copy(locked = true) }
        viewModelScope.launch {
            session.answer(current.wordId, isCorrect)
            _state.update {
                it.copy(
                    selected = optionIndex,
                    feedback = if (isCorrect) FeedbackKind.CORRECT else FeedbackKind.WRONG,
                    correctCount = if (isCorrect) it.correctCount + 1 else it.correctCount,
                )
            }
        }
    }

    private fun next() {
        val current = _state.value
        if (current.feedback == null) return
        _state.update { it.copy(index = current.index + 1, selected = null, feedback = null, locked = false) }
        if (_state.value.finished) finish()
    }

    private fun finish() {
        viewModelScope.launch {
            session.victory()
            val total = _state.value.rounds.size
            _effects.send(session.finish(total))
        }
    }

    companion object {
        const val ROUNDS = 10
    }
}
