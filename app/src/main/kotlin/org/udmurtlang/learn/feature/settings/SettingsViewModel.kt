package org.udmurtlang.learn.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.udmurtlang.learn.core.media.SpeechAudioAssets
import org.udmurtlang.learn.core.media.WordSpeaker
import org.udmurtlang.learn.domain.model.AppSettings
import org.udmurtlang.learn.domain.model.SpeechModel
import org.udmurtlang.learn.domain.model.ThemeMode
import org.udmurtlang.learn.domain.model.UiLanguage
import org.udmurtlang.learn.domain.usecase.ObserveSettingsUseCase
import org.udmurtlang.learn.domain.usecase.UpdateSettingsUseCase
import java.time.LocalTime
import javax.inject.Inject

data class SettingsUiState(
    val notificationsDenied: Boolean = false,
    val geoDenied: Boolean = false,
)

sealed interface SettingsIntent {
    data class SoundToggled(val enabled: Boolean) : SettingsIntent
    data class VolumeChanged(val value: Float) : SettingsIntent
    data class SpeechModelSelected(val model: SpeechModel) : SettingsIntent
    data class NotificationsToggled(val enabled: Boolean) : SettingsIntent
    data class WordOfDayTimeSelected(val time: LocalTime) : SettingsIntent
    data class GeolocationToggled(val enabled: Boolean) : SettingsIntent
    data class ThemeSelected(val mode: ThemeMode) : SettingsIntent
    data class LanguageSelected(val language: UiLanguage) : SettingsIntent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val wordSpeaker: WordSpeaker,
    @ApplicationContext context: Context,
) : ViewModel() {

    val speechModels = SpeechAudioAssets.availableModels(context.assets)

    fun previewSpeech(model: SpeechModel) {
        if (model in speechModels) wordSpeaker.speak("Бур ӵукна", model)
    }

    val settings: StateFlow<AppSettings> = observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            is SettingsIntent.SoundToggled -> update { it.copy(soundEnabled = intent.enabled) }
            is SettingsIntent.VolumeChanged -> update { it.copy(ttsVolume = intent.value.coerceIn(0f, 1f)) }
            is SettingsIntent.SpeechModelSelected -> {
                if (intent.model in speechModels) update { it.copy(speechModel = intent.model) }
            }
            is SettingsIntent.NotificationsToggled -> {
                update { it.copy(notificationsEnabled = intent.enabled) }
                if (intent.enabled) _uiState.update { it.copy(notificationsDenied = false) }
            }
            is SettingsIntent.WordOfDayTimeSelected -> update { it.copy(wordOfDayTime = intent.time) }
            is SettingsIntent.GeolocationToggled -> {
                update { it.copy(geolocationEnabled = intent.enabled) }
                _uiState.update { it.copy(geoDenied = !intent.enabled) }
            }
            is SettingsIntent.ThemeSelected -> update { it.copy(themeMode = intent.mode) }
            is SettingsIntent.LanguageSelected -> update { it.copy(uiLanguage = intent.language) }
        }
    }

    fun markNotificationsDenied() {
        _uiState.update { it.copy(notificationsDenied = true) }
    }

    private fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { updateSettings(transform) }
    }
}
