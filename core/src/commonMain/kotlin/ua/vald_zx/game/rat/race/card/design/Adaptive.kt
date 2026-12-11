package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WindowWidthClass { Compact, Medium, Expanded }

@Immutable
data class WindowLayout(val width: Dp, val height: Dp) {
    val widthClass: WindowWidthClass
        get() = when {
            width < MEDIUM_WIDTH -> WindowWidthClass.Compact
            width < EXPANDED_WIDTH -> WindowWidthClass.Medium
            else -> WindowWidthClass.Expanded
        }

    val isLandscapePhone: Boolean
        get() = height < SHORT_HEIGHT && width > height

    val useTwoPanes: Boolean
        get() = width >= TWO_PANE_WIDTH || (isLandscapePhone && width >= LANDSCAPE_TWO_PANE_WIDTH)

    val sidePaneWidth: Dp
        get() = (width * SIDE_PANE_SHARE).coerceIn(SIDE_PANE_MIN, SIDE_PANE_MAX)

    val screenPadding: Dp
        get() = when (widthClass) {
            WindowWidthClass.Compact -> 16.dp
            WindowWidthClass.Medium -> 20.dp
            WindowWidthClass.Expanded -> 28.dp
        }

    private companion object {
        val MEDIUM_WIDTH = 600.dp
        val EXPANDED_WIDTH = 840.dp
        val TWO_PANE_WIDTH = 720.dp
        val LANDSCAPE_TWO_PANE_WIDTH = 560.dp
        val SHORT_HEIGHT = 480.dp
        val SIDE_PANE_MIN = 320.dp
        val SIDE_PANE_MAX = 440.dp
        const val SIDE_PANE_SHARE = 0.38f
    }
}

val BoxWithConstraintsScope.windowLayout: WindowLayout
    get() = WindowLayout(maxWidth, maxHeight)

@Composable
fun AdaptiveBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxWithConstraintsScope.(WindowLayout) -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        content(windowLayout)
    }
}

@Composable
fun ReadableColumnBox(
    modifier: Modifier = Modifier,
    maxWidth: Dp = READABLE_WIDTH,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Box(modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

val READABLE_WIDTH = 560.dp
