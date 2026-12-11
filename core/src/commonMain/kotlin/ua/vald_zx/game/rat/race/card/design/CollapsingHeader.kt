package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt

private class CollapsingHeaderState : NestedScrollConnection {
    var headerHeight = 0f
    var offset by mutableFloatStateOf(0f)

    private fun shift(delta: Float): Offset {
        val next = (offset + delta).coerceIn(-headerHeight, 0f)
        val consumed = next - offset
        offset = next
        return Offset(0f, consumed)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0) shift(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (available.y > 0) shift(available.y) else Offset.Zero
}

@Composable
fun CollapsingHeaderLayout(
    modifier: Modifier = Modifier,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit,
) {
    val state = remember { CollapsingHeaderState() }
    Layout(
        content = {
            Box { header() }
            Box { body() }
        },
        modifier = modifier.nestedScroll(state).clipToBounds(),
    ) { measurables, constraints ->
        val headerPlaceable = measurables[0].measure(constraints.copy(minHeight = 0))
        state.headerHeight = headerPlaceable.height.toFloat()
        val offset = state.offset.coerceAtLeast(-state.headerHeight).roundToInt()
        val visibleHeader = headerPlaceable.height + offset
        val bodyHeight = (constraints.maxHeight - visibleHeader).coerceAtLeast(0)
        val bodyPlaceable = measurables[1].measure(constraints.copy(minHeight = bodyHeight, maxHeight = bodyHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            headerPlaceable.place(0, offset)
            bodyPlaceable.place(0, visibleHeader)
        }
    }
}
