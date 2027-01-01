// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.ui

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.remph.urlaubsplaner.appearance.AppearanceStore
import de.remph.urlaubsplaner.core.balance.VacationDays
import de.remph.urlaubsplaner.core.balance.YearEntitlement
import de.remph.urlaubsplaner.core.holidays.Bundesland
import de.remph.urlaubsplaner.core.settings.UserSettings
import de.remph.urlaubsplaner.planner.PlannerFixture
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Words must not break in the middle at a 150 % system font on a 360 dp phone. */
@OptIn(ExperimentalCoroutinesApi::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class LargeFontTest {
    @get:Rule
    val compose = createComposeRule()

    private val fixture = PlannerFixture()

    @After
    fun close() = fixture.close()

    private fun layoutOf(text: String) = layoutsOf(text).single()

    private fun layoutsOf(text: String): List<TextLayoutResult> {
        val results = mutableListOf<TextLayoutResult>()
        compose
            .onAllNodesWithText(text, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .forEach {
                it.config
                    .getOrNull(SemanticsActions.GetTextLayoutResult)
                    ?.action
                    ?.invoke(results)
            }
        return results
    }

    /** The widths [text] is drawn at; its layout result would tell the size before shrinking. */
    private fun widthsOf(text: String): List<Int> =
        compose
            .onAllNodesWithText(text, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { it.size.width }

    private fun lineCount(text: String) = layoutOf(text).lineCount

    private fun app(fontScale: Float) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = fixture.settingsViewModel()
        val appearance = AppearanceStore(context.getSharedPreferences("large-font-test", 0))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                AppRoot(settings, fixture.viewModel(), appearance, null)
            }
        }
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the bottom bar labels are whole at a 200 percent font`() {
        fixture.fill()
        app(2f)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Einstellungen").fetchSemanticsNodes().isNotEmpty()
        }

        for (label in listOf("Übersicht", "Kalender", "Einstellungen")) {
            val layout = layoutOf(label)
            assertEquals(label, 1, layout.lineCount)
            assertFalse("$label is cut", layout.didOverflowWidth)
        }
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the overview tile labels are whole at a 200 percent font`() {
        fixture.fill()
        app(2f)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Genommen").fetchSemanticsNodes().isNotEmpty()
        }

        for (label in listOf("Genommen", "Geplant", "Anspruch")) {
            // The same word is also the legend of the calendar, which is allowed to wrap.
            for (layout in layoutsOf(label).filter { it.layoutInput.maxLines == 1 }) {
                assertEquals(label, 1, layout.lineCount)
                assertFalse("$label is cut", layout.didOverflowWidth)
            }
        }
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the overview tile labels share one size at a 200 percent font`() {
        fixture.fill()
        app(2f)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Genommen").fetchSemanticsNodes().isNotEmpty()
        }
        // The words stand on the screen twice, in the tiles and in the calendar's legend, which has
        // room for them at the full size. Two labels of one size keep that proportion.
        val taken = widthsOf("Genommen")
        val planned = widthsOf("Geplant")
        assertEquals(
            taken.max().toFloat() / planned.max(),
            taken.min().toFloat() / planned.min(),
            0.05f,
        )
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the year grid month names are whole and different at a 200 percent font`() {
        fixture.fill()
        app(2f)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Genommen").fetchSemanticsNodes().isNotEmpty()
        }

        val names =
            (1..12).map {
                java.time.Month
                    .of(
                        it,
                    ).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.GERMAN)
                    .trimEnd('.')
            }
        for (name in names) {
            for (layout in layoutsOf(name)) {
                assertFalse("$name is cut", layout.didOverflowWidth)
                assertFalse("$name is cut at the bottom", layout.didOverflowHeight)
            }
        }
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the bottom bar labels stay on one line at a 150 percent font`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = fixture.settingsViewModel()
        val appearance = AppearanceStore(context.getSharedPreferences("large-font-test", 0))
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 1.5f)) {
                AppRoot(settings, fixture.viewModel(), appearance, null)
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Einstellungen").fetchSemanticsNodes().isNotEmpty()
        }

        assertEquals(1, lineCount("Einstellungen"))
    }

    /** The shrunk label must not run from edge to edge of its tab. */
    private fun assertBottomBarLabelsHaveRoom(
        screenWidth: Float,
        fontScale: Float,
    ) {
        fixture.fill()
        app(fontScale)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Einstellungen").fetchSemanticsNodes().isNotEmpty()
        }

        val tab = screenWidth / 3
        listOf("Übersicht", "Kalender", "Einstellungen").forEachIndexed { index, label ->
            val bounds =
                compose
                    .onNodeWithText(
                        label,
                        useUnmergedTree = true,
                    ).getUnclippedBoundsInRoot()
            val room = 4.dp
            assertTrue(
                "$label touches the left side: $bounds",
                bounds.left.value >= (tab * index) + room.value,
            )
            assertTrue(
                "$label touches the right side: $bounds",
                bounds.right.value <= (tab * (index + 1)) - room.value,
            )
        }
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the bottom bar labels keep room to the tab edges at a 200 percent font`() =
        assertBottomBarLabelsHaveRoom(360f, 2f)

    @Test
    @Config(qualifiers = "de-w320dp-h568dp-xxhdpi")
    fun `the bottom bar labels keep room to the tab edges on a small screen at 200 percent`() =
        assertBottomBarLabelsHaveRoom(320f, 2f)

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the bottom bar labels keep room to the tab edges at a 150 percent font`() =
        assertBottomBarLabelsHaveRoom(360f, 1.5f)

    @Test
    @Config(qualifiers = "de-w320dp-h568dp-xxhdpi")
    fun `the bottom bar labels keep room to the tab edges on a small screen at 130 percent`() =
        assertBottomBarLabelsHaveRoom(320f, 1.3f)

    @Test
    @Config(qualifiers = "de-w320dp-h568dp-xxhdpi")
    fun `the bottom bar labels keep room to the tab edges on a small screen at 150 percent`() =
        assertBottomBarLabelsHaveRoom(320f, 1.5f)

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the offer of a new year is whole at a 200 percent font`() {
        runBlocking {
            fixture.repository.saveSettings(UserSettings(land = Bundesland.NORDRHEIN_WESTFALEN))
            fixture.repository.saveEntitlement(
                YearEntitlement(2026, VacationDays.ofHalves(61), carryOverExpiryYears = 1),
            )
        }
        app(2f)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Aus 2026 übernehmen").fetchSemanticsNodes().isNotEmpty()
        }

        for (text in listOf(
            "Urlaubstage",
            "Resturlaub aus 2026",
            "verfällt am 31.03.2028",
            "Aus 2026 übernehmen",
            "Selbst eintragen",
        )) {
            val layout = layoutOf(text)
            // Not didOverflowWidth: it also says so for a short text in a wide slot.
            for (line in 0 until layout.lineCount) {
                val width = layout.getLineRight(line) - layout.getLineLeft(line)
                assertTrue("$text is cut", width <= layout.size.width + 1)
                val end = layout.getLineEnd(line)
                assertTrue("$text breaks in a word", end == text.length || text[end - 1] == ' ')
            }
            assertFalse("$text is cut at the bottom", layout.didOverflowHeight)
        }
        // The same amount twice: nothing of 2026 was used.
        for (layout in layoutsOf("30,5")) assertEquals(1, layout.lineCount)
    }
}
