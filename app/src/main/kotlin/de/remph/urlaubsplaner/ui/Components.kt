// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Remph

package de.remph.urlaubsplaner.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Pieces that several screens share, moved here from the overview's file.

@Composable
fun ScreenFrame(
    outerPadding: PaddingValues,
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(outerPadding)
                .consumeWindowInsets(outerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

@Composable
fun EmptyState(
    text: String,
    buttonText: Int,
    onClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(buttonText))
        }
    }
}

@Composable
internal fun Card(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            content()
        }
    }
}

/**
 * For tests: called with a screen's name each time it composes, so a test can count how often the
 * overview composes during the intro. Null (and nothing called) in the app.
 */
internal val LocalCompositionProbe = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * Auto size for a one-line label: 12 sp down to a real 9 sp. The floor follows the font scale
 * (TextAutoSize counts in sp, so a plain 9 sp floor is 18 sp at 200 % and the label stayed cut).
 */
@Composable
fun labelAutoSize(): TextAutoSize {
    val scale = LocalDensity.current.fontScale
    return TextAutoSize.StepBased(
        minFontSize = labelFloorSp(scale).sp,
        maxFontSize = LABEL_CEILING_SP.sp,
    )
}

/**
 * [labelAutoSize] for one-line labels that stand side by side in slots of the same width, such as
 * the tab bar's: each takes the size at which all of [labels] fit, so the longest decides and the
 * row looks even. Each on its own, a short label kept a bigger size than a long one next to it.
 * Call it where the label's text style applies (inside the slot): the labels are measured with it.
 */
@Composable
fun sharedLabelAutoSize(labels: List<String>): TextAutoSize {
    val measurer = rememberTextMeasurer()
    val style = LocalTextStyle.current
    val scale = LocalDensity.current.fontScale
    return remember(measurer, style, scale, labels) {
        SharedAutoSize(measurer, style, labels, labelFloorSp(scale), LABEL_CEILING_SP)
    }
}

/**
 * Steps down from [maxSp] until every label fits. TextAutoSize's own layout can only measure the
 * text of its own node, so the others are measured with [measurer].
 */
private class SharedAutoSize(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val labels: List<String>,
    private val minSp: Float,
    private val maxSp: Float,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        // Every label of the row asks with the same slot, and the answer is the same for all of
        // them: without this, each label ran the whole step loop over all labels again.
        // A text that is not one of the labels could need a smaller size, so it is not remembered.
        val shared = text.text in labels
        val key = Triple(constraints, density, fontScale)
        if (shared) last?.takeIf { it.first == key }?.let { return it.second.sp }
        val all = (labels + text.text).distinct()
        var size = maxSp
        while (size > minSp && all.any { overflows(it, size, constraints) }) size -= STEP_SP
        val result = maxOf(size, minSp)
        if (shared) last = key to result
        return result.sp
    }

    // Layout runs on the main thread, so a plain field is enough.
    private var last: Pair<Triple<Constraints, Float, Float>, Float>? = null

    private fun Density.overflows(
        label: String,
        size: Float,
        constraints: Constraints,
    ): Boolean {
        val layout =
            measurer.measure(
                label,
                style.copy(fontSize = size.sp),
                maxLines = 1,
                constraints = constraints,
                density = this,
            )
        return layout.didOverflowWidth || layout.didOverflowHeight
    }

    override fun equals(other: Any?) =
        other is SharedAutoSize &&
            other.measurer == measurer &&
            other.style == style &&
            other.labels == labels &&
            other.minSp == minSp &&
            other.maxSp == maxSp

    override fun hashCode() = listOf(measurer, style, labels, minSp, maxSp).hashCode()
}

private const val STEP_SP = 0.25f

private fun labelFloorSp(fontScale: Float) =
    (LABEL_FLOOR_SP / fontScale).coerceAtMost(LABEL_CEILING_SP)

private const val LABEL_FLOOR_SP = 9f
private const val LABEL_CEILING_SP = 12f
