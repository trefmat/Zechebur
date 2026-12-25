package org.udmurtlang.learn.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.udmurtlang.learn.R
import org.udmurtlang.learn.domain.repository.SettingsRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Preloaded short, soft wooden taps. Playback uses the existing sound settings. */
@Singleton
class SfxPlayer @Inject constructor(
    @ApplicationContext context: Context,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val ready = mutableSetOf<Int>()
    private val samples: List<Int>

    init {
        pool.setOnLoadCompleteListener { _, sample, status ->
            if (status == 0) scope.launch { ready.add(sample) }
        }
        samples = listOf(
            R.raw.wood_click,
            R.raw.wood_correct,
            R.raw.wood_wrong,
            R.raw.wood_complete,
        ).map { pool.load(context, it, 1) }
    }

    fun playClick() = play(samples[0])

    fun playSuccess() = play(samples[1])

    fun playError() = play(samples[2])

    fun playFanfare() = play(samples[3])

    private fun play(sample: Int) {
        scope.launch {
            val current = settings.settings.first()
            val volume = current.ttsVolume.coerceIn(0f, 1f) * 0.45f
            if (current.soundEnabled && volume > 0f && sample in ready) {
                pool.play(sample, volume, volume, 1, 0, 1f)
            }
        }
    }
}
