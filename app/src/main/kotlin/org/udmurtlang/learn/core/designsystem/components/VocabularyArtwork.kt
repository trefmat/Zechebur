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

internal fun Bitmap.withTransparentBackground(preserveRectangle: Boolean = false): Bitmap {
    val pixels = IntArray(width * height)
    getPixels(pixels, 0, width, 0, 0, width, height)

    // The white stripe of the flag joins the surrounding white matte at its top and bottom.
    val protected = if (preserveRectangle) foregroundBounds(pixels, width, height) else null
    val cutout = removeWhiteMatte(pixels, width, height) { x, y -> protected?.contains(x, y) == true }
    return Bitmap.createBitmap(cutout, width, height, Bitmap.Config.ARGB_8888)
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
