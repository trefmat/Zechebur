package org.udmurtlang.learn.core.designsystem.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.udmurtlang.learn.R

private val transparentArtwork = object : LruCache<Int, Bitmap>(4 * 1024 * 1024) {
    override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount
}

@Composable
internal fun TransparentVocabularyArtwork(resource: Int, modifier: Modifier, description: String?) {
    val resources = LocalResources.current
    key(resource) {
        val bitmap by produceState(transparentArtwork.get(resource)) {
            if (value == null) {
                value = withContext(Dispatchers.Default) {
                    val options = BitmapFactory.Options().apply { inScaled = false }
                    BitmapFactory.decodeResource(resources, resource, options)
                        ?.withTransparentBackground(preserveRectangle = resource == R.drawable.picture_udmurt_71)
                        ?.also { transparentArtwork.put(resource, it) }
                }
            }
        }
        val artwork = bitmap
        if (artwork == null) {
            Box(modifier)
        } else {
            Image(
                bitmap = artwork.asImageBitmap(),
                contentDescription = description,
                contentScale = ContentScale.Fit,
                modifier = modifier.clip(RoundedCornerShape(8.dp)),
            )
        }
    }
}

/** Fade the near-white matte reachable from the edges, keeping enclosed whites in the artwork. */
internal fun Bitmap.withTransparentBackground(preserveRectangle: Boolean = false): Bitmap {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)

    // The white stripe of the flag joins the surrounding white matte at its top and bottom.
    val protected = if (preserveRectangle) foregroundBounds(pixels, width, height) else null
    val queue = IntArray(pixels.size)
    val visited = BooleanArray(pixels.size)
    var pending = 0

    fun enqueue(x: Int, y: Int) {
        val index = y * width + x
        if (visited[index]) return
        visited[index] = true
        if (protected?.contains(x, y) == true) return

        val pixel = pixels[index]
        val red = Color.red(pixel)
        val green = Color.green(pixel)
        val blue = Color.blue(pixel)
        val darkest = minOf(red, green, blue)
        val lightest = maxOf(red, green, blue)
        if (darkest < 218 || lightest - darkest > 24) return

        // Undo the white matte on partially transparent edge pixels to avoid a pale halo.
        val alpha = ((245 - darkest) * 255 / 27).coerceIn(0, 255)
        pixels[index] = if (alpha == 0) {
            Color.TRANSPARENT
        } else {
            fun unmatte(channel: Int): Int = ((channel + alpha - 255) * 255 / alpha).coerceIn(0, 255)
            Color.argb(alpha, unmatte(red), unmatte(green), unmatte(blue))
        }
        queue[pending++] = index
    }

    for (x in 0 until width) {
        enqueue(x, 0)
        enqueue(x, height - 1)
    }
    for (y in 0 until height) {
        enqueue(0, y)
        enqueue(width - 1, y)
    }

    var index = 0
    while (index < pending) {
        val pixelIndex = queue[index++]
        val x = pixelIndex % width
        val y = pixelIndex / width
        if (x > 0) enqueue(x - 1, y)
        if (x + 1 < width) enqueue(x + 1, y)
        if (y > 0) enqueue(x, y - 1)
        if (y + 1 < height) enqueue(x, y + 1)
    }

    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun foregroundBounds(pixels: IntArray, width: Int, height: Int): Rect {
    val bounds = Rect()
    for (y in 0 until height) {
        for (x in 0 until width) {
            val pixel = pixels[y * width + x]
            val darkest = minOf(Color.red(pixel), Color.green(pixel), Color.blue(pixel))
            if (darkest < 180) bounds.union(x, y, x + 1, y + 1)
        }
    }
    return bounds
}
