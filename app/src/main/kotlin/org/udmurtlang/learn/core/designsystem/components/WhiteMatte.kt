package org.udmurtlang.learn.core.designsystem.components

import kotlin.math.abs
import kotlin.math.roundToInt

private const val FOREGROUND: Byte = 1
private const val MATTE: Byte = 2

/** Remove the outer paper color and recover edge pixels that were blended onto it. */
internal fun removeWhiteMatte(
    pixels: IntArray,
    width: Int,
    height: Int,
    isProtected: (Int, Int) -> Boolean = { _, _ -> false },
): IntArray {
    val mask = ByteArray(pixels.size)
    val queue = IntArray(pixels.size)
    var pending = 0
    fun enqueue(x: Int, y: Int) {
        val index = y * width + x
        if (mask[index] != 0.toByte()) return
        val pixel = pixels[index]
        val red = pixel ushr 16 and 255
        val green = pixel ushr 8 and 255
        val blue = pixel and 255
        val darkest = minOf(red, green, blue)
        val nearWhite = pixel ushr 24 == 255 && darkest >= 222 && maxOf(red, green, blue) - darkest <= 34
        if (!isProtected(x, y) && (pixel ushr 24 == 0 || nearWhite)) {
            mask[index] = MATTE
            queue[pending++] = index
        } else {
            mask[index] = FOREGROUND
        }
    }

    for (x in 0 until width) {
        enqueue(x, 0)
        enqueue(x, height - 1)
    }
    for (y in 0 until height) {
        enqueue(0, y)
        enqueue(width - 1, y)
    }
    var head = 0
    while (head < pending) {
        val index = queue[head++]
        val x = index % width
        val y = index / width
        for (ny in (y - 1).coerceAtLeast(0)..(y + 1).coerceAtMost(height - 1)) {
            for (nx in (x - 1).coerceAtLeast(0)..(x + 1).coerceAtMost(width - 1)) enqueue(nx, ny)
        }
    }

    val cutout = pixels.copyOf()
    pixels.forEachIndexed { index, pixel ->
        if (mask[index] == MATTE) {
            cutout[index] = 0
            return@forEachIndexed
        }
        if (pixel ushr 24 != 255 || minOf(pixel ushr 16 and 255, pixel ushr 8 and 255, pixel and 255) < 180) {
            return@forEachIndexed
        }
        val x = index % width
        val y = index / width
        if (isProtected(x, y)) return@forEachIndexed

        // A genuine antialiased edge can be explained as a mix of white matte and an adjacent interior color.
        var recovered: Int? = null
        for (dy in -1..1) {
            for (dx in -1..1) {
                val outerX = x - dx
                val outerY = y - dy
                val innerX = x + dx
                val innerY = y + dy
                if (outerX !in 0 until width || innerX !in 0 until width ||
                    outerY !in 0 until height || innerY !in 0 until height
                ) continue
                if (mask[outerY * width + outerX] != MATTE || mask[innerY * width + innerX] == MATTE) continue
                val fringe = recoverFringe(pixel, pixels[innerY * width + innerX]) ?: continue
                if (recovered == null || (fringe ushr 24) > (recovered ushr 24)) recovered = fringe
            }
        }
        if (recovered != null) cutout[index] = recovered
    }
    return cutout
}

private fun recoverFringe(pixel: Int, interior: Int): Int? {
    if (interior ushr 24 != 255) return null
    val red = 255 - (pixel ushr 16 and 255)
    val green = 255 - (pixel ushr 8 and 255)
    val blue = 255 - (pixel and 255)
    val innerRed = 255 - (interior ushr 16 and 255)
    val innerGreen = 255 - (interior ushr 8 and 255)
    val innerBlue = 255 - (interior and 255)
    if (maxOf(innerRed, innerGreen, innerBlue) - maxOf(red, green, blue) < 26) return null

    val opacity = (red * innerRed + green * innerGreen + blue * innerBlue).toFloat() /
        (innerRed * innerRed + innerGreen * innerGreen + innerBlue * innerBlue)
    if (opacity <= 0f || opacity >= 0.90f ||
        maxOf(abs(red - opacity * innerRed), abs(green - opacity * innerGreen), abs(blue - opacity * innerBlue)) > 11f
    ) return null

    fun unmatte(delta: Int): Int = (255f - delta / opacity).roundToInt().coerceIn(0, 255)
    return ((opacity * 255).roundToInt() shl 24) or (unmatte(red) shl 16) or
        (unmatte(green) shl 8) or unmatte(blue)
}
