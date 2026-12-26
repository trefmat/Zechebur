package org.udmurtlang.learn.core.designsystem.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WhiteMatteTest {
    @Test
    fun `removes tinted paper joined diagonally while retaining enclosed white`() {
        val paper = rgb(245, 231, 224)
        val white = rgb(255, 255, 255)
        val pixels = IntArray(36) { rgb(70, 50, 42) }
        pixels[0] = paper
        pixels[7] = paper
        pixels[14] = paper
        pixels[22] = white

        val cutout = removeWhiteMatte(pixels, 6, 6)
        assertEquals(0, cutout[0])
        assertEquals(0, cutout[7])
        assertEquals(0, cutout[14])
        assertEquals(white, cutout[22])
    }

    @Test
    fun `recovers a colored translucent edge from its pale antialias pixels`() {
        val background = rgb(255, 255, 255)
        val fringe = rgb(244, 181, 181)
        val foreground = rgb(222, 32, 32)
        val pixels = IntArray(15) {
            when (it % 5) {
                0 -> background
                1 -> fringe
                else -> foreground
            }
        }

        val cutout = removeWhiteMatte(pixels, 5, 3)
        assertTrue(cutout[6] ushr 24 in 80..90)
        assertTrue(cutout[6] and 255 < 50)
        assertEquals(foreground, cutout[7])
        assertEquals(fringe, pixels[6])
    }

    @Test
    fun `retains protected white even when it meets the paper`() {
        val white = rgb(255, 255, 255)
        val cutout = removeWhiteMatte(IntArray(9) { white }, 3, 3) { x, _ -> x == 1 }
        assertEquals(listOf(0, white, 0), cutout.slice(3..5))
    }

    private fun rgb(red: Int, green: Int, blue: Int): Int =
        (255 shl 24) or (red shl 16) or (green shl 8) or blue
}
