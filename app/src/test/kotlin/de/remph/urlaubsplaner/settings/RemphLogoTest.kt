// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.settings

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The logo is drawn from its author's own files, which must stay as they were saved. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class RemphLogoTest {
    @get:Rule
    val compose = createComposeRule()

    private val flame = Color(0xFFE47D2C)

    /** The colours of moon and flame, read off the drawn picture at a point inside each. */
    private fun drawnColours(): Pair<Color, Color> {
        compose.setContent { RemphLogo(height = 191.dp) }
        val picture =
            compose
                .onNodeWithContentDescription("Remph")
                .captureToImage()
                .asAndroidBitmap()

        fun at(
            x: Float,
            y: Float,
        ) = Color(
            picture.getPixel(
                (x / 322.76f * picture.width).toInt(),
                (y / 382.76f * picture.height).toInt(),
            ),
        )
        return at(30f, 221f) to at(240f, 230f)
    }

    private fun assertColours(
        moon: Color,
        drawn: Pair<Color, Color>,
    ) {
        assertEquals(moon.toArgb(), drawn.first.toArgb())
        assertEquals(flame.toArgb(), drawn.second.toArgb())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun `a light ground gets the dark moon`() = assertColours(Color(0xFF1D2A6E), drawnColours())

    @Test
    @Config(qualifiers = "night")
    fun `a dark ground gets the pale moon`() = assertColours(Color(0xFFDED6EB), drawnColours())

    @Test
    fun `the files keep title and creator and carry no foreign stamp`() {
        val assets = ApplicationProvider.getApplicationContext<Context>().assets
        for (name in listOf(LOGO_ON_LIGHT, LOGO_ON_DARK)) {
            val svg = assets.open(name).bufferedReader().use { it.readText() }
            assertTrue(name, "<dc:title>Logo Remph</dc:title>" in svg)
            assertTrue(name, "<dc:date>26.12.2026</dc:date>" in svg)
            assertTrue(name, "<cc:Agent><dc:title>Remph</dc:title></cc:Agent>" in svg)
            assertFalse(name, Regex("c2pa|cabx", RegexOption.IGNORE_CASE) in svg)
        }
    }
}
