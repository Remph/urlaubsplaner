// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The tab bar's labels at a large font: all three take one size, the one the longest needs. The
 * text's semantics lay it out again at the plain style, so the size is read where it is drawn.
 */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class SharedLabelAutoSizeTest {
    @get:Rule
    val compose = createComposeRule()

    private val german = listOf("Übersicht", "Kalender", "Einstellungen")
    private val english = listOf("Overview", "Calendar", "Settings")

    /** A bar like the app's, with the font size each label is drawn at. */
    private fun bar(
        labels: List<String>,
        fontScale: Float,
        autoSize: @Composable () -> TextAutoSize = { sharedLabelAutoSize(labels) },
    ): Map<String, TextUnit> {
        val sizes = mutableMapOf<String, TextUnit>()
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                NavigationBar {
                    labels.forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = index == 0,
                            onClick = {},
                            icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                            label = {
                                Text(
                                    label,
                                    maxLines = 1,
                                    autoSize = autoSize(),
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    onTextLayout = { sizes[label] = it.layoutInput.style.fontSize },
                                )
                            },
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        return sizes
    }

    @Test
    @Config(qualifiers = "de-w320dp-h568dp-xxhdpi")
    fun `on their own the labels shrink by different amounts`() {
        val sizes =
            bar(german, 2f) {
                TextAutoSize.StepBased(minFontSize = 4.5.sp, maxFontSize = 12.sp)
            }

        assertTrue(
            "$sizes",
            sizes.getValue("Einstellungen").value < sizes.getValue("Kalender").value,
        )
    }

    @Test
    @Config(qualifiers = "de-w320dp-h568dp-xxhdpi")
    fun `the labels share one size on a small screen at 200 percent`() {
        val sizes = bar(german, 2f)

        assertEquals("$sizes", 1, sizes.values.toSet().size)
        // "Einstellungen" does not fit at 12 sp here, so all three are smaller.
        assertTrue("$sizes", sizes.values.first().value < 12f)
    }

    @Test
    @Config(qualifiers = "de-w360dp-h800dp-xxhdpi")
    fun `the labels share one size at 150 percent`() {
        assertEquals(1, bar(german, 1.5f).values.toSet().size)
    }

    @Test
    @Config(qualifiers = "en-w320dp-h568dp-xxhdpi")
    fun `the English labels share one size at 200 percent`() {
        assertEquals(1, bar(english, 2f).values.toSet().size)
    }

    @Test
    @Config(qualifiers = "de-w411dp-h891dp-xxhdpi")
    fun `at the normal font the labels keep 12 sp`() {
        assertEquals(setOf(12f), bar(german, 1f).values.map { it.value }.toSet())
    }
}
