// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which layout a widget cell gets: thresholds that grow with the font scale. */
class WidgetTierTest {
    private fun size(
        width: Int,
        height: Int,
    ) = DpSize(width.dp, height.dp)

    @Test
    fun `the wide widget has its full layout from 320 x 150 at the normal font`() {
        assertEquals(WideTier.FULL, wideTier(size(320, 150), 1f))
        assertEquals(WideTier.FULL, wideTier(size(360, 200), 1f))
    }

    @Test
    fun `at its declared minimum the wide widget keeps a one line warning`() {
        assertEquals(WideTier.COMPACT, wideTier(size(250, 110), 1f))
        assertEquals(WideTier.COMPACT, wideTier(size(280, 120), 1f))
    }

    @Test
    fun `a larger font moves every threshold up`() {
        assertEquals(WideTier.COMPACT, wideTier(size(320, 150), 1.3f))
        assertEquals(WideTier.MINIMAL, wideTier(size(250, 110), 1.3f))
        assertEquals(WideTier.FULL, wideTier(size(400, 200), 1.3f))
    }

    @Test
    fun `a font scale below one changes nothing`() {
        assertEquals(wideTier(size(250, 110), 1f), wideTier(size(250, 110), 0.85f))
    }

    @Test
    fun `without a known size the layout is the full one`() {
        assertEquals(WideTier.FULL, wideTier(DpSize.Zero, 2f))
        assertEquals(WideTier.FULL, wideTier(DpSize.Unspecified, 1f))
        assertEquals(SmallTier.FULL, smallTier(DpSize.Zero, 2f))
        assertTrue(showYear(DpSize.Zero, 2f))
    }

    @Test
    fun `the small widget shows only the number and its unit below about 60 dp`() {
        assertEquals(SmallTier.NUMBER, smallTier(size(110, 40), 1f))
        assertEquals(SmallTier.NUMBER, smallTier(size(146, 60), 1f))
        assertEquals(SmallTier.FULL, smallTier(size(180, 70), 1f))
        assertEquals(SmallTier.NUMBER, smallTier(size(146, 70), 1.5f))
    }

    @Test
    fun `the number is sized to the cell in both directions`() {
        val min = size(110, 40)
        val normal = numberSize(min, 8.dp, 6.dp, 1f, "31,5", "Tage übrig").value
        // Not taller than the height allows and not wider than the room next to the unit.
        assertTrue(normal in 14f..21f)
        // A bigger cell gives a bigger number, up to 26 sp.
        assertEquals(
            26f,
            numberSize(size(200, 90), 8.dp, 6.dp, 1f, "31,5", "Tage übrig").value,
            0.01f,
        )
        // A larger font makes the same sp bigger: the sp goes down.
        assertTrue(numberSize(min, 8.dp, 6.dp, 1.3f, "31,5", "Tage übrig").value <= normal)
        // Never below 12 sp, however narrow.
        assertEquals(
            12f,
            numberSize(size(60, 20), 8.dp, 6.dp, 2f, "31,5", "Tage übrig").value,
            0.01f,
        )
    }

    @Test
    fun `the year is only written next to the number where it fits`() {
        assertTrue(showYear(size(250, 110), 1f))
        assertFalse(showYear(size(250, 110), 1.3f))
        assertTrue(showYear(size(320, 150), 1.3f))
    }

    private val figures = listOf("Genommen 8", "Geplant 5,5", "Anspruch 26")

    @Test
    fun `the figures keep their size when they fit side by side`() {
        assertEquals(12f, figuresSize(size(360, 200), 1f, 16.dp, figures)!!.value, 0f)
        assertEquals(12f, figuresSize(DpSize.Zero, 2f, 16.dp, figures)!!.value, 0f)
    }

    @Test
    fun `the figures shrink so that they fit and drop out when that would be too small`() {
        val narrow = figuresSize(size(250, 150), 1f, 16.dp, figures)!!
        assertTrue(narrow.value < 12f)
        // On a cell this narrow at 200 % the line would be under 10 dp on the screen.
        assertEquals(null, figuresSize(size(200, 260), 2f, 16.dp, figures))
        // The size on the screen does not fall under the floor when there is a size at all.
        val large = figuresSize(size(360, 260), 2f, 16.dp, figures)!!
        assertTrue(large.value * 2f >= 10f)
    }

    @Test
    fun `the trip cost keeps its size where it fits`() {
        assertEquals(12f, tripCostSize(size(360, 200), 1f, 16.dp, "4 Urlaubstage")!!.value, 0f)
        assertEquals(12f, tripCostSize(DpSize.Zero, 2f, 16.dp, "4 Urlaubstage")!!.value, 0f)
    }

    @Test
    fun `the trip cost shrinks so that it fits and drops out when that would be too small`() {
        // The narrow widget at 200 %: smaller in sp, but not under 10 dp on the screen.
        val narrow = tripCostSize(size(320, 260), 2f, 16.dp, "4 Urlaubstage")!!
        assertTrue(narrow.value < 12f)
        assertTrue(narrow.value * 2f >= 10f)
        assertEquals(null, tripCostSize(size(200, 260), 2f, 12.dp, "12,5 Urlaubstage"))
    }

    /** Every letter one em wide: a line is as wide as it has letters. */
    private fun dateSize(
        size: DpSize,
        fontScale: Float,
        text: String,
    ) = twoLineSize(size, fontScale, 16.dp, text, 17.sp) { it.length.toFloat() }.value

    @Test
    fun `the trip date keeps its size where it fits`() {
        assertEquals(17f, dateSize(size(360, 200), 1f, "1. Mai"), 0f)
        assertEquals(17f, dateSize(DpSize.Zero, 2f, "15.–18. März 2027"), 0f)
        assertEquals(17f, dateSize(DpSize.Unspecified, 2f, "15.–18. März 2027"), 0f)
    }

    @Test
    fun `the trip date shrinks so that its longer line fits the column`() {
        // Column: (320 - 32 - 1) / 2 - 16 = 127.5 dp. Best break: "aaaa bb" and "cccccc".
        val size = dateSize(size(320, 260), 1.3f, "aaaa bb cccccc")
        assertTrue(size < 17f)
        assertTrue(size * 1.3f * 7 <= 127.5f)
        assertTrue(size * 1.3f * 7 > 127.5f * 0.9f)
        // One long word has no place to break: it must fit alone.
        assertTrue(dateSize(size(320, 260), 1f, "aaaaaaaaaa") * 10 <= 127.5f)
    }

    @Test
    fun `the trip date does not fall under 9 dp on the screen`() {
        assertEquals(9f, dateSize(size(120, 260), 1f, "aaaaaaaaaaaaaaa"), 0.01f)
        assertEquals(4.5f, dateSize(size(120, 260), 2f, "aaaaaaaaaaaaaaa"), 0.01f)
    }

    @Test
    fun `the number shrinks so that it fits its column`() {
        fun numberSize(
            size: DpSize,
            fontScale: Float,
        ) = oneLineSize(size, fontScale, 16.dp, "31,5", 40.sp) { it.length * 0.5f }.value

        assertEquals(40f, numberSize(size(258, 260), 1f), 0f)
        assertEquals(40f, numberSize(DpSize.Zero, 2f), 0f)
        // Column: (258 - 32 - 1) / 2 = 112.5 dp, the number is two em wide.
        val narrow = numberSize(size(258, 260), 2f)
        assertTrue(narrow < 40f)
        assertTrue(narrow * 2f * 2 <= 112.5f)
    }
}
