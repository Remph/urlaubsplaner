// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.settings

import android.content.Context
import android.util.Xml
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import de.remph.urlaubsplaner.R
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

internal const val LOGO_ON_LIGHT = "logo/remph-logo-for-light.svg"
internal const val LOGO_ON_DARK = "logo/logo-for-dark.svg"

/** The author's logo, [height] tall, in the colours for a light or a dark ground. */
@Composable
internal fun RemphLogo(height: Dp) {
    val context = LocalContext.current
    val asset = if (isSystemInDarkTheme()) LOGO_ON_DARK else LOGO_ON_LIGHT
    val logo = remember(asset) { readLogo(context, asset) }
    Image(
        logo,
        contentDescription = stringResource(R.string.about_logo),
        modifier = Modifier.size(height * (logo.viewportWidth / logo.viewportHeight), height),
    )
}

internal fun readLogo(
    context: Context,
    asset: String,
): ImageVector = context.assets.open(asset).use(::parseLogo)

/**
 * Reads the logo from its own SVG. A converted copy (vector drawable) could drift from the
 * original and would lose the title, date and creator it carries. Only what these files use is
 * understood: a viewBox that starts at 0,0 and paths with a plain fill colour in their style.
 */
private fun parseLogo(svg: InputStream): ImageVector {
    val parser = Xml.newPullParser()
    parser.setInput(svg, null)
    var builder: ImageVector.Builder? = null
    while (parser.next() != XmlPullParser.END_DOCUMENT) {
        if (parser.eventType != XmlPullParser.START_TAG) continue
        when (parser.name) {
            "svg" -> {
                val (width, height) =
                    parser
                        .getAttributeValue(null, "viewBox")
                        .split(' ')
                        .drop(2)
                        .map { it.toFloat() }
                builder = ImageVector.Builder("RemphLogo", width.dp, height.dp, width, height)
            }

            "path" -> {
                builder?.addPath(
                    addPathNodes(parser.getAttributeValue(null, "d")),
                    fill = SolidColor(fillOf(parser.getAttributeValue(null, "style"))),
                )
            }
        }
    }
    return checkNotNull(builder) { "no <svg> in the logo" }.build()
}

private fun fillOf(style: String): Color =
    Color(style.substringAfter("fill:").substringBefore(';').toColorInt())
