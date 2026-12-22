// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.widget

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * What the wide widget (4x2) shows at the size it really has. The layout was made for 320 x 150 dp
 * at the normal font; at its declared minimum (250 x 110) and at a larger font the bottom strip
 * was cut off, so it steps down: FULL has a two-line warning strip, COMPACT a
 * one-line short one, MINIMAL only the number and the next trip.
 */
internal enum class WideTier { FULL, COMPACT, MINIMAL }

/** The small widget (2x1): number, unit and the next-trip line, or at a low cell the number and unit only. */
internal enum class SmallTier { FULL, NUMBER }

// Heights in dp at the normal font that each tier needs; the text part grows with the font scale,
// the padding and gaps do not (measured with the renderer, see WidgetTierTest).
private const val WIDE_FULL_FIXED = 22f
private const val WIDE_FULL_TEXT = 128f
private const val WIDE_COMPACT_FIXED = 20f
private const val WIDE_COMPACT_TEXT = 85f
private const val SMALL_FULL_FIXED = 12f
private const val SMALL_FULL_TEXT = 54f

/** A font scale below 1 does not make the text smaller than the layout was made for. */
private fun textScale(fontScale: Float) = maxOf(1f, fontScale)

/** No size at all (a test, or a launcher that gives none): the full layout, as before. */
private fun DpSize.known() =
    width.value > 0f && height.value > 0f && width.isSpecified && height.isSpecified

internal fun wideTier(
    size: DpSize,
    fontScale: Float,
): WideTier {
    if (!size.known()) return WideTier.FULL
    val scale = textScale(fontScale)
    return when {
        size.height.value >= WIDE_FULL_FIXED + WIDE_FULL_TEXT * scale -> WideTier.FULL
        size.height.value >= WIDE_COMPACT_FIXED + WIDE_COMPACT_TEXT * scale -> WideTier.COMPACT
        else -> WideTier.MINIMAL
    }
}

internal fun smallTier(
    size: DpSize,
    fontScale: Float,
): SmallTier {
    if (!size.known()) return SmallTier.FULL
    val scale = textScale(fontScale)
    return if (size.height.value >= SMALL_FULL_FIXED + SMALL_FULL_TEXT * scale) {
        SmallTier.FULL
    } else {
        SmallTier.NUMBER
    }
}

/**
 * The number of the lowest small widget, as big as the cell allows in both directions: a line is
 * about 1.4 times the size (font padding included), and the number plus its unit must fit the
 * width (a digit is about 0.58 em wide, a comma 0.3 em, a letter of the unit 0.52 em at 10 sp).
 * A larger font scale makes the same sp bigger, so the sp goes down by it.
 */
internal fun numberSize(
    size: DpSize,
    horizontalPadding: Dp,
    verticalPadding: Dp,
    fontScale: Float,
    number: String,
    unit: String,
): TextUnit {
    val scale = textScale(fontScale)
    val byHeight = (size.height.value - 2 * verticalPadding.value) / (LINE_FACTOR * scale)
    val em = number.sumOf { if (it.isDigit()) DIGIT_EM else COMMA_EM.toDouble() }.toFloat()
    val room = size.width.value - 2 * horizontalPadding.value - UNIT_GAP_DP - unitWidth(unit, scale)
    val byWidth = room / (em.coerceAtLeast(1f) * scale)
    return minOf(byHeight, byWidth).coerceIn(MIN_NUMBER_SP, MAX_NUMBER_SP).sp
}

/** The unit's text size and its width in dp, at the given font scale. */
internal const val UNIT_SP = 10f

private fun unitWidth(
    unit: String,
    scale: Float,
) = UNIT_SP * UNIT_EM * unit.length * scale

private const val LINE_FACTOR = 1.4f
private const val DIGIT_EM = 0.58
private const val COMMA_EM = 0.3f
private const val UNIT_EM = 0.52f
internal const val UNIT_GAP_DP = 3f
private const val MIN_NUMBER_SP = 12f
private const val MAX_NUMBER_SP = 26f

/** In the lowest tier the cost line under the trip goes too when even the trip alone is a tight fit. */
internal fun showTripCost(
    size: DpSize,
    fontScale: Float,
): Boolean {
    if (!size.known()) return true
    return size.height.value >= WIDE_COST_FIXED + WIDE_COST_TEXT * textScale(fontScale)
}

private const val WIDE_COST_FIXED = 10f
private const val WIDE_COST_TEXT = 88f

/** The year fits next to the number ("Tage übrig 2027") only when the column is wide enough. */
internal fun showYear(
    size: DpSize,
    fontScale: Float,
): Boolean {
    if (!size.known()) return true
    // The text column is half of the width less the padding and the divider.
    val column = (size.width.value - 49f) / 2f
    return column >= YEAR_LINE_DP * textScale(fontScale)
}

private const val YEAR_LINE_DP = 85f

/**
 * The size of the line "Genommen 8, Geplant 5,5, Anspruch 26" under the number: 12 sp when the
 * three figures fit side by side, smaller when they would not (at a 200 % font the last one,
 * "Anspruch", was cut off), or null when even that would be too small to read, so the
 * line is left out and the number and the trip keep the widget. A larger font scale makes the same
 * sp bigger, so the sp goes down by it; what counts is the size on the screen.
 */
internal fun figuresSize(
    size: DpSize,
    fontScale: Float,
    horizontalPadding: Dp,
    figures: List<String>,
): TextUnit? {
    if (!size.known() || figures.isEmpty()) return FIGURES_SP.sp
    val scale = textScale(fontScale)
    val gaps = FIGURES_GAP_DP * (figures.size - 1)
    val room = size.width.value - 2 * horizontalPadding.value - gaps
    // A letter is about 0.52 em wide (measured with the renderer); 0.58 leaves a margin.
    val wanted = figures.sumOf { it.length } * FIGURES_SP * FIGURE_EM * scale
    val sp = FIGURES_SP * minOf(1f, room / wanted)
    return if (sp * scale >= FIGURES_MIN_DP) sp.sp else null
}

internal const val FIGURES_SP = 12f
internal const val FIGURES_GAP_DP = 12f
private const val FIGURE_EM = 0.58f

/** The smallest the line gets on the screen, in dp: about the 9 sp floor of the labels, with air. */
private const val FIGURES_MIN_DP = 10f

/**
 * The size of the trip's cost ("4 Urlaubstage") in the column next to the number: 12 sp when it
 * fits on its line, smaller when it would not (in the narrow widget at a 200 % font it ended in
 * "…"), or null when even that would be too small to read, so the line is left out. Measured like
 * [figuresSize]: what counts is the size on the screen.
 */
internal fun tripCostSize(
    size: DpSize,
    fontScale: Float,
    horizontalPadding: Dp,
    cost: String,
): TextUnit? {
    if (!size.known() || cost.isEmpty()) return FIGURES_SP.sp
    val scale = textScale(fontScale)
    val room = tripRoom(size, horizontalPadding)
    val wanted = cost.length * FIGURES_SP * FIGURE_EM * scale
    val sp = FIGURES_SP * minOf(1f, room / wanted)
    return if (sp * scale >= FIGURES_MIN_DP) sp.sp else null
}

/** The number and the trip share the width less the padding and the divider. */
private fun columnRoom(
    size: DpSize,
    horizontalPadding: Dp,
) = (size.width.value - 2 * horizontalPadding.value - DIVIDER_DP) / 2f

private fun tripRoom(
    size: DpSize,
    horizontalPadding: Dp,
) = columnRoom(size, horizontalPadding) - TRIP_GAP_DP

/**
 * The size of a line in the number's column (the number or what it counts): [normal] when it
 * fits, smaller when it would not. "31,5" ended in "31…" in the narrow widget at a 200 % font,
 * which reads as another number. [emWidth] as in [twoLineSize].
 */
internal fun oneLineSize(
    size: DpSize,
    fontScale: Float,
    horizontalPadding: Dp,
    text: String,
    normal: TextUnit,
    emWidth: (String) -> Float,
): TextUnit {
    if (!size.known() || text.isEmpty()) return normal
    val room = columnRoom(size, horizontalPadding)
    return fittingSize(room, textScale(fontScale), emWidth(text), normal)
}

/**
 * The size of a trip text that may take two lines (its label or its date): [normal] when it fits
 * in the column next to the number, smaller when it would not (in the narrow widget at a large
 * font the date ended in "…" and lost its year). It is never left out: down to the widget's
 * declared minimum width every date fits above the floor.
 *
 * [emWidth] is the width of a text at a size of 1. It is measured, not estimated by the number of
 * letters like the lines above: a date has narrow full stops and wide month names, and an estimate
 * safe for both would push the longest dates under the floor.
 */
internal fun twoLineSize(
    size: DpSize,
    fontScale: Float,
    horizontalPadding: Dp,
    text: String,
    normal: TextUnit,
    emWidth: (String) -> Float,
): TextUnit {
    if (!size.known() || text.isEmpty()) return normal
    val words = text.split(' ')
    // The best place for the line break is the one whose longer line is shortest.
    val widest =
        (1..words.size).minOf { first ->
            maxOf(
                emWidth(words.take(first).joinToString(" ")),
                emWidth(words.drop(first).joinToString(" ")),
            )
        }
    return fittingSize(tripRoom(size, horizontalPadding), textScale(fontScale), widest, normal)
}

private fun fittingSize(
    room: Float,
    scale: Float,
    emWidth: Float,
    normal: TextUnit,
): TextUnit {
    val fitting = room * MEASURED_MARGIN / (emWidth * scale)
    return minOf(normal.value, maxOf(fitting, MEASURED_MIN_DP / scale)).sp
}

/**
 * The smallest a measured text gets on the screen, in dp. Lower than [FIGURES_MIN_DP], because
 * these texts are never left out: in a wide font like Google Sans the longest date has room for a
 * little over 9 dp in the narrowest widget, and a small year reads better than none.
 */
private const val MEASURED_MIN_DP = 9f

/** The launcher draws the text, perhaps in the phone's bold-text setting, which is a little wider. */
private const val MEASURED_MARGIN = 0.96f

/** The line between the number and the trip, and the gap after it. */
internal const val DIVIDER_DP = 1f
internal const val TRIP_GAP_DP = 16f
