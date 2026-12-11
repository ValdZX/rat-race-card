package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.optionalModifier
import ua.vald_zx.game.rat.race.card.design.BoardCellRank
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.screen.board.RouteLayout

private val railStroke = 1.5.dp
private val railRadius = 10.dp
private val landmarkRadius = 3.dp
private val beadMinRadius = 1.5.dp
private const val RAIL_LINE_ALPHA = 0.45f
private const val LANDMARK_ALPHA = 0.95f
private const val BEAD_ALPHA = 0.55f
private const val BEAD_FRACTION = 0.16f
private const val MAX_LANDMARK_OCCURRENCES = 2

@Composable
fun BoxScope.DesignTrackRail(
    layout: RouteLayout,
    onOpen: (() -> Unit)? = null,
    tokenContent: @Composable BoxScope.() -> Unit,
) {
    val colors = Design.colors
    val cells = Design.boardCells
    val occurrences = layout.places.groupingBy { it.place.type.name }.eachCount()
    val beads = layout.places.map { (_, place) ->
        val center = DpOffset(
            place.offset.x + place.size.width / 2,
            place.offset.y + place.size.height / 2,
        )
        val landmark = place.type.rank == BoardCellRank.Anchor &&
                (occurrences[place.type.name] ?: 0) <= MAX_LANDMARK_OCCURRENCES
        RailBead(center, cells.of(place.type.family)[BoardCellRank.Anchor].edge, landmark)
    }
    val line = colors.scaffold.outlineStrong.copy(alpha = RAIL_LINE_ALPHA)
    val halo = colors.scaffold.background

    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(layout.size)
            .optionalModifier(onOpen != null) {
                pointerInput(layout.size, layout.depthCells) {
                    detectTapGestures { point ->
                        if (isOnBand(point, layout.railDepth.toPx() * BAND_HIT_SLOP)) onOpen?.invoke()
                    }
                }
            }
            .drawBehind {
                val band = layout.railDepth.toPx()
                drawRoundRect(
                    color = line,
                    topLeft = Offset(band / 2, band / 2),
                    size = Size(size.width - band, size.height - band),
                    cornerRadius = CornerRadius(railRadius.toPx()),
                    style = Stroke(width = railStroke.toPx()),
                )
                val beadRadius = (band * BEAD_FRACTION).coerceAtLeast(beadMinRadius.toPx())
                beads.forEach { bead ->
                    val center = onBand(Offset(bead.center.x.toPx(), bead.center.y.toPx()), band)
                    if (bead.landmark) {
                        drawCircle(halo, radius = landmarkRadius.toPx() + railStroke.toPx(), center = center)
                        drawCircle(bead.color.copy(alpha = LANDMARK_ALPHA), radius = landmarkRadius.toPx(), center = center)
                    } else {
                        drawCircle(bead.color.copy(alpha = BEAD_ALPHA), radius = beadRadius, center = center)
                    }
                }
            },
    ) {
        tokenContent()
    }
}

private class RailBead(val center: DpOffset, val color: Color, val landmark: Boolean)

private fun PointerInputScope.isOnBand(point: Offset, depth: Float): Boolean =
    point.x < depth || point.y < depth || point.x > size.width - depth || point.y > size.height - depth

private const val BAND_HIT_SLOP = 1.6f

private val RouteLayout.railDepth
    get() = minOf(cellSize.width, cellSize.height) * depthCells

private fun DrawScope.onBand(point: Offset, depth: Float): Offset {
    val middle = depth / 2
    val x = when {
        point.x < depth -> middle
        point.x > size.width - depth -> size.width - middle
        else -> point.x
    }
    val y = when {
        point.y < depth -> middle
        point.y > size.height - depth -> size.height - middle
        else -> point.y
    }
    return Offset(x, y)
}
