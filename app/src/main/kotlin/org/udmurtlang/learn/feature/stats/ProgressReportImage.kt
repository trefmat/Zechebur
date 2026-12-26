package org.udmurtlang.learn.feature.stats

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import org.udmurtlang.learn.R
import java.io.File
import java.io.IOException

internal data class ReportMetric(val label: String, val value: String)

internal fun createProgressReportImage(
    context: Context,
    title: String,
    learner: String,
    metrics: List<ReportMetric>,
    reviewHeading: String,
    reviewTopics: List<String>,
): Uri {
    val width = 960
    val margin = 44
    val contentWidth = width - 2 * margin
    val gap = 18
    val tileWidth = (contentWidth - gap) / 2
    val ink = Color.rgb(35, 29, 42)
    val muted = Color.rgb(91, 83, 101)
    val teal = Color.rgb(12, 103, 95)
    val regular = ResourcesCompat.getFont(context, R.font.onest_regular) ?: Typeface.DEFAULT
    val bold = ResourcesCompat.getFont(context, R.font.onest_bold) ?: Typeface.DEFAULT_BOLD

    fun layout(text: String, size: Float, color: Int, font: Typeface, available: Int): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = font
        }
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, available)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
    }

    val header = layout(title, 50f, Color.WHITE, bold, contentWidth - 64)
    val name = layout(learner, 33f, Color.WHITE, regular, contentWidth - 64)
    val headerHeight = header.height + name.height + 86
    val rows = metrics.map { metric ->
        layout(metric.value, 52f, teal, bold, tileWidth - 52) to
            layout(metric.label, 30f, muted, regular, tileWidth - 52)
    }.chunked(2)
    val rowHeights = rows.map { row -> row.maxOf { (value, label) -> value.height + label.height + 65 } }
    val reviewTitle = layout(reviewHeading, 34f, ink, bold, contentWidth - 56)
    val topics = reviewTopics.map { layout("•  $it", 29f, muted, regular, contentWidth - 56) }
    val reviewHeight = if (topics.isEmpty()) 0 else reviewTitle.height + topics.sumOf { it.height + 12 } + 64
    val height = 2 * margin + headerHeight + rowHeights.sum() + gap * rows.size +
        if (reviewHeight > 0) reviewHeight + gap else 0

    val directory = File(context.cacheDir, "progress-reports").apply {
        if (!isDirectory && !mkdirs() && !isDirectory) throw IOException("Could not create the report directory")
    }
    val file = File.createTempFile("zechebur-progress-", ".png", directory)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    fun panel(x: Int, y: Int, w: Int, h: Int, color: Int) {
        paint.color = color
        canvas.drawRoundRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), 24f, 24f, paint)
    }
    fun draw(text: StaticLayout, x: Int, y: Int) {
        canvas.save()
        canvas.translate(x.toFloat(), y.toFloat())
        text.draw(canvas)
        canvas.restore()
    }

    try {
        canvas.drawColor(Color.rgb(250, 246, 238))
        panel(margin, margin, contentWidth, headerHeight, Color.rgb(166, 42, 63))
        draw(header, margin + 32, margin + 32)
        draw(name, margin + 32, margin + 48 + header.height)

        var y = margin + headerHeight + gap
        rows.forEachIndexed { index, row ->
            row.forEachIndexed { column, (value, label) ->
                val x = margin + column * (tileWidth + gap)
                panel(x, y, tileWidth, rowHeights[index], Color.WHITE)
                draw(value, x + 26, y + 24)
                draw(label, x + 26, y + 36 + value.height)
            }
            y += rowHeights[index] + gap
        }
        if (topics.isNotEmpty()) {
            panel(margin, y, contentWidth, reviewHeight, Color.WHITE)
            draw(reviewTitle, margin + 28, y + 24)
            y += 42 + reviewTitle.height
            topics.forEach { topic ->
                draw(topic, margin + 28, y)
                y += topic.height + 12
            }
        }
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw IOException("Could not encode the report image")
            }
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.reports", file)
    } catch (error: Exception) {
        file.delete()
        throw error
    } finally {
        bitmap.recycle()
    }
}
