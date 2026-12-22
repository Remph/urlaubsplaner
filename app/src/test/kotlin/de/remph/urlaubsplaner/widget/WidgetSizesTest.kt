// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.text.style.TextAppearanceSpan
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers

/**
 * The widgets drawn at the smallest cells the launcher can give: no text may be cut
 * at the bottom, not even by a pixel (a comma that loses its tail turns "31,5" into "31.5"), and
 * nothing may stand outside the cell. Real font metrics (native graphics), the app's own renderer.
 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class WidgetSizesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val renderer = WidgetRenderer()

    /** The texts about the trip: what it is, and when. On vacation and without a trip no cost. */
    private data class Trip(
        val label: String,
        val date: String,
        val hasCost: Boolean = true,
    )

    private val germanFigures = listOf("Genommen 8", "Geplant 5,5", "Anspruch 26")

    private fun model(
        warned: Boolean,
        figures: List<String> = germanFigures,
        cost: String = "4 Urlaubstage",
        trip: Trip = Trip("Nächster Urlaub", "30. März – 2. April"),
        balance: Pair<String, String> = "31,5" to "Tage übrig",
    ) = WidgetModel.Status(
        number = balance.first,
        overbooked = false,
        unit = balance.second,
        unitWithYear = "${balance.second} 2027",
        summary = "Nächster Urlaub 30.03.",
        tripLabel = trip.label,
        tripWhen = trip.date,
        tripCost = cost.takeIf { trip.hasCost },
        figures = figures,
        warning = if (warned) "3,5 Tage Resturlaub verfallen am 31.03." else null,
        warningShort = if (warned) "3,5 Tage verfallen am 31.03." else null,
    )

    private fun cell(
        layout: WidgetLayout,
        width: Int,
        height: Int,
        warned: Boolean = true,
        figures: List<String> = germanFigures,
        cost: String = "4 Urlaubstage",
        trip: Trip = Trip("Nächster Urlaub", "30. März – 2. April"),
        balance: Pair<String, String> = "31,5" to "Tage übrig",
    ): View {
        val density = context.resources.displayMetrics.density
        val views =
            runBlocking {
                renderer.render(
                    context,
                    DpSize(width.dp, height.dp),
                    WidgetSnapshot(model(warned, figures, cost, trip, balance), WidgetStyle()),
                    layout,
                )
            }
        val host = FrameLayout(context)
        host.addView(views.apply(context, host))
        val w = (width * density).toInt()
        val h = (height * density).toInt()
        host.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        host.layout(0, 0, w, h)
        return host
    }

    private fun texts(view: View): List<TextView> =
        when (view) {
            is TextView -> listOf(view)
            is ViewGroup -> (0 until view.childCount).flatMap { texts(view.getChildAt(it)) }
            else -> emptyList()
        }

    /** The texts that need more height than they have, are zero wide, or end outside the cell. */
    private fun clipped(host: View): List<String> =
        texts(host).mapNotNull {
            val layout = it.layout ?: return@mapNotNull "'${it.text}' has no layout"
            val cut = layout.height > it.height - it.paddingTop - it.paddingBottom + 1
            val bottom = IntArray(2).also { place -> it.getLocationInWindow(place) }[1] + it.height
            val outside = it.bottom > host.height || it.right > host.width || it.width == 0
            if (cut || outside || bottom <= 0) "'${it.text}' cut=$cut outside=$outside" else null
        }

    /** Texts that end in an ellipsis: cut at the side, the way "Anspruch" was at the largest font. */
    private fun ellipsized(host: View): List<String> =
        texts(host).mapNotNull {
            val layout = it.layout ?: return@mapNotNull null
            val cut = (0 until layout.lineCount).any { line -> layout.getEllipsisCount(line) > 0 }
            if (cut) "'${it.text}' is cut at the side" else null
        }

    private fun shown(host: View) = texts(host).map { it.text.toString() }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the wide widget at its minimum is not cut and keeps the short warning`() {
        val host = cell(WidgetLayout.BIG, 250, 110)

        assertEquals(emptyList<String>(), clipped(host))
        assertTrue("3,5 Tage verfallen am 31.03." in shown(host))
        assertFalse("3,5 Tage Resturlaub verfallen am 31.03." in shown(host))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the wide widget at its minimum and a 130 percent font drops the strip, not a line`() {
        val host = cell(WidgetLayout.BIG, 250, 110)

        assertEquals(emptyList<String>(), clipped(host))
        assertEquals(false, shown(host).any { it.contains("verfallen") })
        assertTrue("31,5" in shown(host))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the wide widget at 320 x 150 still has the whole warning`() {
        val host = cell(WidgetLayout.BIG, 320, 150)

        assertEquals(emptyList<String>(), clipped(host))
        assertTrue("3,5 Tage Resturlaub verfallen am 31.03." in shown(host))
        assertTrue("Tage übrig 2027" in shown(host))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the small widget at its minimum shows the whole number and its unit`() {
        val host = cell(WidgetLayout.SMALL, 110, 40)

        assertEquals(emptyList<String>(), clipped(host))
        assertEquals(listOf("31,5", "Tage übrig"), shown(host))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the small widget at its minimum and a 130 percent font is not cut either`() {
        val host = cell(WidgetLayout.SMALL, 110, 40)

        assertEquals(emptyList<String>(), clipped(host))
        assertTrue("31,5" in shown(host))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the small widget with room keeps its next trip line`() {
        val host = cell(WidgetLayout.SMALL, 180, 70)

        assertTrue("Nächster Urlaub 30.03." in shown(host))
    }

    private fun assertFiguresAreWhole(
        width: Int,
        height: Int,
        figures: List<String> = germanFigures,
    ) {
        val host = cell(WidgetLayout.BIG, width, height, warned = false, figures = figures)

        assertEquals(emptyList<String>(), clipped(host))
        assertEquals(
            emptyList<String>(),
            ellipsized(host).filter { cut -> figures.any { it in cut } },
        )
        // Whole or left out, never one of three.
        val shownFigures = shown(host).filter { it in figures }
        assertTrue("$shownFigures", shownFigures.size == 3 || shownFigures.isEmpty())
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the figures line is whole at the narrowest wide widget at the normal font`() {
        assertFiguresAreWhole(250, 150)
        assertTrue("Anspruch 26" in shown(cell(WidgetLayout.BIG, 250, 150, warned = false)))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the figures line is whole at a 130 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertFiguresAreWhole(width, 200)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f)
    fun `the figures line is whole at a 200 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertFiguresAreWhole(width, 260)
        assertTrue("Anspruch 26" in shown(cell(WidgetLayout.BIG, 360, 260, warned = false)))
    }

    // Other labels and longer numbers: the width estimate counts characters, not words.
    private val englishFigures = listOf("Taken 8", "Planned 5.5", "Entitlement 26")
    private val longFigures = listOf("Genommen 20,5", "Geplant 15,5", "Anspruch 30,5")

    @Test
    @Config(qualifiers = "en-xxhdpi")
    fun `the English figures line is whole at the narrowest wide widget`() {
        assertFiguresAreWhole(250, 150, englishFigures)
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 1.3f)
    fun `the English figures line is whole at a 130 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertFiguresAreWhole(width, 200, englishFigures)
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 2f)
    fun `the English figures line is whole at a 200 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertFiguresAreWhole(width, 260, englishFigures)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `longer numbers keep the figures line whole at the narrowest wide widget`() {
        assertFiguresAreWhole(250, 150, longFigures)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f)
    fun `longer numbers keep the figures line whole at a 200 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertFiguresAreWhole(width, 260, longFigures)
    }

    /** The trip's cost is whole or left out, never cut with an ellipsis. Returns whether it is shown. */
    private fun assertCostIsWhole(
        width: Int,
        height: Int,
        cost: String,
    ): Boolean {
        val host = cell(WidgetLayout.BIG, width, height, warned = false, cost = cost)

        assertEquals(emptyList<String>(), clipped(host))
        assertEquals(emptyList<String>(), ellipsized(host).filter { cost in it })
        return cost in shown(host)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the trip cost is whole at the normal font`() {
        for (width in listOf(250, 320)) assertTrue(assertCostIsWhole(width, 150, "4 Urlaubstage"))
        // A long one in the narrowest widget is a tight fit: smaller or left out, never cut.
        assertCostIsWhole(250, 150, "12,5 Urlaubstage")
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f)
    fun `the trip cost is whole at a 200 percent font`() {
        for (width in listOf(250, 320, 360, 400)) {
            assertCostIsWhole(width, 260, "4 Urlaubstage")
            assertCostIsWhole(width, 260, "12,5 Urlaubstage")
        }
        // The narrow widget where it used to end in an ellipsis keeps it, smaller.
        assertTrue(assertCostIsWhole(320, 260, "4 Urlaubstage"))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the trip cost is whole at a 130 percent font`() {
        for (width in listOf(
            250,
            320,
            360,
            400,
        )) {
            assertTrue(assertCostIsWhole(width, 200, "4 Urlaubstage"))
        }
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 2f)
    fun `the English trip cost is whole at a 200 percent font`() {
        for (width in listOf(250, 320, 360, 400)) assertCostIsWhole(width, 260, "4.5 vacation days")
        assertTrue(assertCostIsWhole(320, 260, "1 vacation day"))
    }

    private val germanTrips =
        listOf(
            Trip("Nächster Urlaub", "15.–18. März 2027"),
            Trip("Nächster Urlaub", "30. Dezember 2027 – 2. Januar 2028"),
            // The widest date there is, measured over every range of a year.
            Trip("Nächster Urlaub", "28. September – 10. November 2027"),
            Trip("Du bist gerade im Urlaub", "bis 28. September 2027", hasCost = false),
            Trip("Nächster Urlaub", "Noch kein Urlaub geplant", hasCost = false),
        )
    private val englishTrips =
        listOf(
            Trip("Next vacation", "15–18 March 2027"),
            Trip("Next vacation", "28 December 2027 – 10 February 2028"),
            Trip("You are on vacation now", "until 28 September 2027", hasCost = false),
            Trip("Next vacation", "No vacation planned yet", hasCost = false),
        )

    /** Nothing is cut in any width a 4x2 cell has: not the number, not the trip's label or date. */
    private fun assertTripsAreWhole(
        trips: List<Trip>,
        heights: List<Int>,
    ) {
        for (trip in trips) {
            for (width in listOf(250, 258, 292, 320, 360, 400)) {
                for (height in heights) {
                    val host =
                        cell(WidgetLayout.BIG, width, height, warned = false, trip = trip)
                    val place = "$width x $height"

                    assertEquals(place, emptyList<String>(), clipped(host))
                    assertEquals(place, emptyList<String>(), ellipsized(host))
                    assertTrue(place, shown(host).containsAll(listOf(trip.label, trip.date)))
                }
            }
        }
    }

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the trip date is whole at the normal font`() {
        assertTripsAreWhole(germanTrips, listOf(110, 150))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the trip date is whole at a 130 percent font`() {
        assertTripsAreWhole(germanTrips, listOf(150, 200))
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f)
    fun `the trip date is whole at a 200 percent font`() {
        assertTripsAreWhole(germanTrips, listOf(200, 280))
    }

    // Up to Android 13 every text is twice as big at 200 %; from Android 14 on large text grows less.
    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f, sdk = [32])
    fun `the trip date is whole at a 200 percent font on Android 12`() {
        assertTripsAreWhole(germanTrips, listOf(200, 280))
    }

    @Test
    @Config(qualifiers = "en-xxhdpi")
    fun `the English trip date is whole at the normal font`() {
        assertTripsAreWhole(englishTrips, listOf(110, 150))
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 1.3f)
    fun `the English trip date is whole at a 130 percent font`() {
        assertTripsAreWhole(englishTrips, listOf(150, 200))
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 2f)
    fun `the English trip date is whole at a 200 percent font`() {
        assertTripsAreWhole(englishTrips, listOf(200, 280))
    }

    /**
     * Many phones draw the widget in a font of their own, wider than the default one. A serif font
     * stands in for it here, under the name the phone's DeviceDefault style asks for.
     */
    private fun withPhoneFont(block: () -> Unit) {
        val fonts =
            ReflectionHelpers.getStaticField<MutableMap<String, Typeface>>(
                Typeface::class.java,
                "sSystemFontMap",
            )
        val family =
            checkNotNull(
                TextAppearanceSpan(context, android.R.style.TextAppearance_DeviceDefault).family,
            )
        val before = checkNotNull(fonts[family])
        val wide = Typeface.create("serif", Typeface.NORMAL)
        val paint = Paint().apply { textSize = 100f }
        val normalWidth = paint.apply { typeface = Typeface.DEFAULT_BOLD }.measureText("September")
        val wideWidth =
            paint
                .apply { typeface = Typeface.create(wide, Typeface.BOLD) }
                .measureText("September")
        assertTrue("$wideWidth, $normalWidth", wideWidth > normalWidth * 1.05f)
        fonts[family] = wide
        try {
            block()
        } finally {
            fonts[family] = before
        }
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the trip date is whole in a phone's own wider font`() {
        withPhoneFont { assertTripsAreWhole(germanTrips, listOf(200)) }
    }

    /** The number and what it counts are whole: "31…" would be read as 31. */
    private fun assertNumberIsWhole(
        fontScale: Float,
        balances: List<Pair<String, String>>,
    ) {
        for (balance in balances) {
            for (width in listOf(250, 258, 292, 320, 400)) {
                val height = (150 * fontScale).toInt()
                val host =
                    cell(WidgetLayout.BIG, width, height, warned = false, balance = balance)

                assertEquals("$width", emptyList<String>(), clipped(host))
                assertEquals("$width", emptyList<String>(), ellipsized(host))
                assertTrue("$width", balance.first in shown(host))
            }
        }
    }

    private val germanBalances =
        listOf("31,5" to "Tage übrig", "−12,5" to "überbucht", "100,5" to "Tage übrig")
    private val englishBalances =
        listOf("31.5" to "days left", "−12.5" to "overbooked", "100.5" to "days left")

    @Test
    @Config(qualifiers = "de-xxhdpi")
    fun `the wide widget's number is whole at the normal font`() {
        assertNumberIsWhole(1f, germanBalances)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 1.3f)
    fun `the wide widget's number is whole at a 130 percent font`() {
        assertNumberIsWhole(1.3f, germanBalances)
    }

    @Test
    @Config(qualifiers = "de-xxhdpi", fontScale = 2f, sdk = [32])
    fun `the wide widget's number is whole at a 200 percent font`() {
        assertNumberIsWhole(2f, germanBalances)
    }

    @Test
    @Config(qualifiers = "en-xxhdpi", fontScale = 2f, sdk = [32])
    fun `the English wide widget's number is whole at a 200 percent font`() {
        assertNumberIsWhole(2f, englishBalances)
    }
}
