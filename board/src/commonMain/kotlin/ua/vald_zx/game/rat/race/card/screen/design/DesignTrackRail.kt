package ua.vald_zx.game.rat.race.card.screen.design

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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.BoardCellRank
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.screen.board.RouteLayout

private val railStroke = 1.5.dp
private val railRadius = 10.dp
private val landmarkRadius = 3.dp
private const val RAIL_BAND_ALPHA = 0.75f
private const val RAIL_LINE_ALPHA = 0.9f
private const val LANDMARK_ALPHA = 0.9f
private const val CORNER_FRACTION = 0.07f
private const val MAX_LANDMARK_OCCURRENCES = 2

@Composable
fun BoxScope.DesignTrackRail(
    layout: RouteLayout,
    tokenContent: @Composable BoxScope.() -> Unit,
) {
    val colors = Design.colors
    val cells = Design.boardCells
    val occurrences = layout.places.groupingBy { it.place.type.name }.eachCount()
    val landmarks = layout.places
        .filter { it.place.type.rank == BoardCellRank.Anchor }
        .filter { (occurrences[it.place.type.name] ?: 0) <= MAX_LANDMARK_OCCURRENCES }
        .map { (_, place) ->
            val center = DpOffset(
                place.offset.x + place.size.width / 2,
                place.offset.y + place.size.height / 2,
            )
            center to cells.of(place.type.family)[BoardCellRank.Anchor].edge
        }

    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(layout.size)
            .drawBehind {
                drawRail(
                    band = colors.scaffold.surface4.copy(alpha = RAIL_BAND_ALPHA),
                    line = colors.scaffold.outlineStrong.copy(alpha = RAIL_LINE_ALPHA),
                    depth = layout.railDepth.toPx(),
                )

                val band = layout.railDepth.toPx()
                landmarks.forEach { (center, color) ->
                    drawCircle(
                        color = color.copy(alpha = LANDMARK_ALPHA),
                        radius = landmarkRadius.toPx(),
                        center = onBand(Offset(center.x.toPx(), center.y.toPx()), band),
                    )
                }
            },
    ) {
        tokenContent()
    }
}

private fun DrawScope.drawRail(band: Color, line: Color, depth: Float) {
    val radius = CornerRadius(railRadius.toPx())
    val stroke = railStroke.toPx()
    drawRoundRect(
        color = band,
        topLeft = Offset(depth / 2, depth / 2),
        size = Size(size.width - depth, size.height - depth),
        cornerRadius = radius,
        style = Stroke(width = depth),
    )
    drawRoundRect(
        color = line,
        cornerRadius = radius,
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(depth * 1.6f, depth)),
        ),
    )
    drawRoundRect(
        color = line,
        topLeft = Offset(depth, depth),
        size = Size(size.width - depth * 2, size.height - depth * 2),
        cornerRadius = radius,
        style = Stroke(width = stroke),
    )
    drawCorners(line, stroke)
}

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

private fun DrawScope.drawCorners(color: Color, stroke: Float) {
    val arm = minOf(size.width, size.height) * CORNER_FRACTION
    listOf(
        Offset(0f, 0f) to Offset(1f, 1f),
        Offset(size.width, 0f) to Offset(-1f, 1f),
        Offset(0f, size.height) to Offset(1f, -1f),
        Offset(size.width, size.height) to Offset(-1f, -1f),
    ).forEach { (corner, direction) ->
        drawLine(
            color = color,
            start = corner,
            end = Offset(corner.x + arm * direction.x, corner.y),
            strokeWidth = stroke * 2,
        )
        drawLine(
            color = color,
            start = corner,
            end = Offset(corner.x, corner.y + arm * direction.y),
            strokeWidth = stroke * 2,
        )
    }
}
