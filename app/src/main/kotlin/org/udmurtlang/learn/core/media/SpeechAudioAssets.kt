package org.udmurtlang.learn.core.media

import android.content.res.AssetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.udmurtlang.learn.domain.model.SpeechModel
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.text.Normalizer
import java.util.Locale

/** Shared filename contract with tools/generate_silero_audio.py; independent of word IDs. */
object SpeechAudioAssets {
    const val DIRECTORY = "audio/silero"
    private val whitespace = Regex("[\\s\\p{Z}]+")

    fun key(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)
        .lowercase(Locale.ROOT)
        .trim()
        .replace(whitespace, " ")

    fun path(text: String, model: SpeechModel = SpeechModel.SILERO_NOSTRESS): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(key(text).toByteArray(Charsets.UTF_8))
        return "audio/${model.directory}/${digest.toHexString()}.wav"
    }

    /** Only expose packs containing every file of the original vocabulary. */
    fun availableModels(assets: AssetManager): List<SpeechModel> {
        val words = assets.open("content/content.json").bufferedReader().use { JSONObject(it.readText()).getJSONArray("words") }
        val baseline = buildSet {
            for (index in 0 until words.length()) {
                val word = words.getJSONObject(index)
                for (field in listOf("udm", "exampleUdm")) {
                    if (word.isNull(field)) continue
                    val text = word.optString(field)
                    if (text.isNotBlank()) add(path(text).substringAfterLast('/'))
                }
            }
        }
        return SpeechModel.entries.filter { model ->
            val files = assets.list("audio/${model.directory}").orEmpty().toSet()
            baseline.isNotEmpty() && "manifest.json" in files && files.containsAll(baseline)
        }.ifEmpty { listOf(SpeechModel.SILERO_NOSTRESS) }
    }
}

@Composable
fun hasBundledSpeech(text: String): Boolean {
    val assets = LocalContext.current.assets
    return remember(assets, text) { hasBundledSpeech(assets, text) }
}

internal fun hasBundledSpeech(assets: AssetManager, text: String): Boolean = try {
    assets.openFd(SpeechAudioAssets.path(text)).use { true }
} catch (_: IOException) {
    false
}
