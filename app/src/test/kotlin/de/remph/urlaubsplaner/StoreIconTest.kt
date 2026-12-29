// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/** The store icon is the launcher icon, so the two must not drift apart. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@RunWith(AndroidJUnit4::class)
class StoreIconTest {
    /** The 72dp window of the 108dp canvas that a launcher shows, square: stores round it. */
    private fun drawLauncherIcon(): Bitmap {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val picture = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.drawColor(context.getColor(R.color.ic_launcher_background))
        val margin = SIZE * 18 / 72
        context.getDrawable(R.drawable.ic_launcher_foreground)!!.run {
            setBounds(-margin, -margin, SIZE + margin, SIZE + margin)
            draw(canvas)
        }
        return picture
    }

    @Test
    fun `the store icon of both languages is the launcher icon`() {
        val drawn = drawLauncherIcon()
        val file = File("build/store-icon/icon.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { drawn.compress(Bitmap.CompressFormat.PNG, 100, it) }

        listOf("de-DE", "en-US").forEach { locale ->
            val path = "../fastlane/metadata/android/$locale/images/icon.png"
            val store = BitmapFactory.decodeFile(path)
            assertEquals(path, SIZE, store.width)
            assertEquals(path, SIZE, store.height)
            val off = differentPixels(drawn, store)
            assertTrue("$path: $off pixels differ, copy ${file.path} there", off < SIZE)
            assertEquals("$path: copy ${file.path} there", flatColours(drawn), flatColours(store))
        }
    }

    private fun pixels(of: Bitmap) =
        IntArray(SIZE * SIZE).also { of.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }

    /**
     * The colours of whole areas; the mixed ones along the edges cover far fewer pixels each. A
     * slightly different teal is no clear difference in any single pixel, so it only shows here.
     */
    private fun flatColours(of: Bitmap): Set<String> =
        pixels(of)
            .toList()
            .groupingBy { "#%08X".format(it) }
            .eachCount()
            .filterValues { it > SIZE }
            .keys

    /** Counts clear differences only: edges are smoothed a little differently on each system. */
    private fun differentPixels(
        a: Bitmap,
        b: Bitmap,
    ): Int =
        pixels(a).zip(pixels(b)).count { (x, y) ->
            maxOf(
                abs(Color.red(x) - Color.red(y)),
                abs(Color.green(x) - Color.green(y)),
                abs(Color.blue(x) - Color.blue(y)),
            ) > 32
        }

    private companion object {
        const val SIZE = 512
    }
}
