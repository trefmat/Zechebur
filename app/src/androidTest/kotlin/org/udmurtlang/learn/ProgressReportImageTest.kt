package org.udmurtlang.learn

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.udmurtlang.learn.feature.stats.ReportMetric
import org.udmurtlang.learn.feature.stats.createProgressReportImage

class ProgressReportImageTest {
    @Test
    fun reportSharesReadablePngWithLocalizedText() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val uri = createProgressReportImage(
            context,
            title = context.getString(R.string.stats_title),
            learner = "Ӟечбур",
            metrics = listOf(ReportMetric("Слов изучено", "12"), ReportMetric("Точность", "83%")),
            reviewHeading = "Темы, где стоит потренироваться",
            reviewTopics = listOf("Лыдъёс 1–10 / Числа 1–10"),
        )

        assertEquals("content", uri.scheme)
        assertEquals("image/png", context.contentResolver.getType(uri))
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }
        assertEquals(960, options.outWidth)
        assertTrue(options.outHeight > 500)
    }
}
