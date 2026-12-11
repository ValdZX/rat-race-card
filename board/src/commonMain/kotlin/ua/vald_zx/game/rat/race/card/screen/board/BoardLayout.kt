package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackId
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.TrackVisualHint
import ua.vald_zx.game.rat.race.card.shared.standardContentPackVersions
import ua.vald_zx.game.rat.race.card.shared.standardFeatureRegistry
import ua.vald_zx.game.rat.race.card.shared.toCellInstance

data class BoardLayout(
    val routes: List<RouteLayout>,
    val cardDecks: CardDeckLayout,
) {
    val outerRoute: RouteLayout
        get() = routes.first { it.trackId == CoreTrackIds.Outer }
    val innerRoute: RouteLayout
        get() = routes.first { it.trackId == CoreTrackIds.Inner }
}

data class RouteLayout(
    val trackId: TrackId,
    val order: Int,
    val isOutermost: Boolean,
    val isRail: Boolean,
    val depthCells: Float,
    val route: BoardRoute,
    val size: DpSize,
    val cellSize: DpSize,
    val places: List<BoardPlace>,
    val railness: Float = if (isRail) 1f else 0f,
) {
    val cellCount: Int
        get() = route.places.size
}

data class BoardPlace(
    val index: Int,
    val place: Place,
)

data class CardDeckLayout(
    val size: DpSize,
    val slots: List<CardDeckSlot>,
)

data class CardDeckSlot(
    val type: BoardCardType,
    val kind: CardDeckSlotKind,
    val offset: DpOffset,
    val size: DpSize,
)

enum class CardDeckSlotKind {
    DRAW, DISCARD
}

private const val CARD_AREA_PADDING_CELLS = 1
private const val CARD_AREA_DIVIDER = 5
private const val CARD_ASPECT_RATIO = 3f / 2f

private val defaultDeckTypes = standardFeatureRegistry()
    .runtime(standardContentPackVersions())
    .decks
    .map { it.type }

fun calculateBoardLayout(
    boardSize: DpSize,
    isVertical: Boolean,
    layers: BoardLayers = boardLayers,
    deckTypes: List<BoardCardType> = defaultDeckTypes,
    liveTrackId: TrackId? = null,
): BoardLayout? {
    val ordered = layers.layers.entries.sortedByDescending { layers.order[it.key] ?: 0 }
    if (ordered.isEmpty()) return null
    val definitions = ordered.map { (trackId, route) ->
        TrackDefinition(
            id = trackId,
            order = layers.order[trackId] ?: 0,
            cells = route.places.mapIndexed { index, place -> place.toCellInstance("${trackId.value}-$index") },
            visual = TrackVisualHint(route.horizontalCells, route.verticalCells),
        )
    }
    val depthOf = { id: TrackId ->
        if (liveTrackId == null || id == liveTrackId) LIVE_TRACK_DEPTH_CELLS else RAIL_TRACK_DEPTH_CELLS
    }
    val frames = TrackLayoutEngine().layout(
        tracks = definitions,
        viewport = TrackViewport(boardSize.width.value, boardSize.height.value),
        portrait = isVertical,
        depthCellsOf = depthOf,
    )
    val routes = frames.mapIndexed { index, frame ->
        val trackId = frame.trackId
        val route = layers.layers.getValue(trackId)
        val actualRoute = if (isVertical) route.rotate() else route
        val size = DpSize(frame.width.dp, frame.height.dp)
        val cell = size.cellSize(actualRoute)
        routeLayout(
            trackId = trackId,
            order = layers.order[trackId] ?: 0,
            isOutermost = index == 0,
            isRail = liveTrackId != null && trackId != liveTrackId,
            depthCells = depthOf(trackId),
            route = actualRoute,
            size = size,
            cellSize = cell,
        )
    }
    val innermost = routes.last()
    val cardAreaSize = cardAreaSize(
        innerBoardSize = innermost.size,
        innerCellSize = innermost.cellSize.width,
        depthCells = depthOf(innermost.trackId),
    )

    return BoardLayout(
        routes = routes,
        cardDecks = CardDeckLayout(
            size = cardAreaSize,
            slots = cardDeckSlots(cardAreaSize, deckTypes),
        )
    )
}

fun Modifier.fitBoardFrame(
    maxWidth: Dp,
    maxHeight: Dp,
    isVertical: Boolean,
    layers: BoardLayers = boardLayers,
): Modifier {
    val outerTrack = layers.order.maxByOrNull { it.value }?.key
    val outRoute = outerTrack?.let(layers.layers::get) ?: return this
    val horizontalRatio = outRoute.horizontalCells.toFloat() / outRoute.verticalCells.toFloat()
    val verticalRatio = outRoute.verticalCells.toFloat() / outRoute.horizontalCells.toFloat()
    val availableRatio = maxWidth / maxHeight
    return if (isVertical) {
        if (availableRatio > horizontalRatio) {
            fillMaxWidth().aspectRatio(verticalRatio)
        } else {
            fillMaxHeight().aspectRatio(verticalRatio)
        }
    } else {
        if (availableRatio > horizontalRatio) {
            fillMaxHeight().aspectRatio(horizontalRatio)
        } else {
            fillMaxWidth().aspectRatio(horizontalRatio)
        }
    }
}

private fun DpSize.cellSize(route: BoardRoute): DpSize {
    return DpSize(
        width = width / route.horizontalCells,
        height = height / route.verticalCells,
    )
}

private fun cardAreaSize(
    innerBoardSize: DpSize,
    innerCellSize: Dp,
    depthCells: Float,
): DpSize {
    val cardsPadding = innerCellSize * CARD_AREA_PADDING_CELLS
    val margin = innerCellSize * depthCells * 2f
    return DpSize(
        width = innerBoardSize.width - margin - cardsPadding * 2,
        height = innerBoardSize.height - margin - cardsPadding * 2,
    )
}

private fun routeLayout(
    trackId: TrackId,
    order: Int,
    isOutermost: Boolean,
    isRail: Boolean,
    depthCells: Float,
    route: BoardRoute,
    size: DpSize,
    cellSize: DpSize,
): RouteLayout {
    var placeOffset = 0
    val places = route.places.mapIndexed { index, type ->
        val location = getLocationOnBoard(placeOffset, route.horizontalCells, route.verticalCells)
        val cellSizeForPlace = type.getDpSize(location, cellSize.width, cellSize.height)
        val cellOffset = type.dpOffset(
            location,
            cellSize.width,
            cellSize.height,
            route.horizontalCells,
            route.verticalCells
        )
        placeOffset += if (type.isBig) 2 else 1
        BoardPlace(index, Place(type, location, cellOffset, cellSizeForPlace))
    }.sortedBy { it.place.type.isSalary }

    return RouteLayout(
        trackId = trackId,
        order = order,
        isOutermost = isOutermost,
        isRail = isRail,
        depthCells = depthCells,
        route = route,
        size = size,
        cellSize = cellSize,
        places = places,
    )
}

private fun cardDeckSlots(areaSize: DpSize, deckTypes: List<BoardCardType>): List<CardDeckSlot> {
    val middle = (deckTypes.size + 1) / 2
    val first = deckTypes.take(middle)
    val second = deckTypes.drop(middle)
    return if (areaSize.width < areaSize.height) {
        verticalCardDeckSlots(areaSize, first, second)
    } else {
        horizontalCardDeckSlots(areaSize, first, second)
    }
}

private fun verticalCardDeckSlots(
    areaSize: DpSize,
    first: List<BoardCardType>,
    second: List<BoardCardType>,
): List<CardDeckSlot> {
    val cardWidth = areaSize.width / CARD_AREA_DIVIDER
    val cardSize = DpSize(cardWidth, cardWidth * CARD_ASPECT_RATIO)
    val rowGap = cardWidth / 2
    val topDeckY = 0.dp
    val topDiscardY = cardSize.height + rowGap
    val bottomDiscardY = areaSize.height - cardSize.height * 2 - rowGap
    val bottomDeckY = areaSize.height - cardSize.height

    return buildList {
        addRowSlots(first, CardDeckSlotKind.DRAW, spacedPositions(areaSize.width, cardSize.width, first.size), topDeckY, cardSize)
        addRowSlots(first, CardDeckSlotKind.DISCARD, spacedPositions(areaSize.width, cardSize.width, first.size), topDiscardY, cardSize)
        addRowSlots(second, CardDeckSlotKind.DISCARD, spacedPositions(areaSize.width, cardSize.width, second.size), bottomDiscardY, cardSize)
        addRowSlots(second, CardDeckSlotKind.DRAW, spacedPositions(areaSize.width, cardSize.width, second.size), bottomDeckY, cardSize)
    }
}

private fun horizontalCardDeckSlots(
    areaSize: DpSize,
    first: List<BoardCardType>,
    second: List<BoardCardType>,
): List<CardDeckSlot> {
    val cardHeight = areaSize.height / CARD_AREA_DIVIDER
    val cardSize = DpSize(cardHeight * CARD_ASPECT_RATIO, cardHeight)
    val columnGap = cardHeight / 2
    val leftDeckX = 0.dp
    val leftDiscardX = cardSize.width + columnGap
    val rightDiscardX = areaSize.width - cardSize.width * 2 - columnGap
    val rightDeckX = areaSize.width - cardSize.width

    return buildList {
        addColumnSlots(first, CardDeckSlotKind.DRAW, leftDeckX, spacedPositions(areaSize.height, cardSize.height, first.size), cardSize)
        addColumnSlots(first, CardDeckSlotKind.DISCARD, leftDiscardX, spacedPositions(areaSize.height, cardSize.height, first.size), cardSize)
        addColumnSlots(second, CardDeckSlotKind.DISCARD, rightDiscardX, spacedPositions(areaSize.height, cardSize.height, second.size), cardSize)
        addColumnSlots(second, CardDeckSlotKind.DRAW, rightDeckX, spacedPositions(areaSize.height, cardSize.height, second.size), cardSize)
    }
}

private fun MutableList<CardDeckSlot>.addRowSlots(
    types: List<BoardCardType>,
    kind: CardDeckSlotKind,
    xPositions: List<Dp>,
    y: Dp,
    size: DpSize,
) {
    types.forEachIndexed { index, type ->
        add(CardDeckSlot(type, kind, DpOffset(xPositions[index], y), size))
    }
}

private fun MutableList<CardDeckSlot>.addColumnSlots(
    types: List<BoardCardType>,
    kind: CardDeckSlotKind,
    x: Dp,
    yPositions: List<Dp>,
    size: DpSize,
) {
    types.forEachIndexed { index, type ->
        add(CardDeckSlot(type, kind, DpOffset(x, yPositions[index]), size))
    }
}

private fun spacedPositions(
    totalSize: Dp,
    itemSize: Dp,
    count: Int,
): List<Dp> {
    if (count == 0) return emptyList()
    if (count == 1) return listOf((totalSize - itemSize) / 2)

    val gap = (totalSize - itemSize * count) / (count - 1)
    return List(count) { index ->
        (itemSize + gap) * index
    }
}

private val PlaceType.isSalary: Boolean
    get() = this == PlaceType.Salary

fun lerpBoardLayout(from: BoardLayout, to: BoardLayout, fraction: Float): BoardLayout {
    if (fraction >= 1f) return to
    val fromRoutes = from.routes.associateBy { it.trackId }
    val routes = to.routes.map { target ->
        val start = fromRoutes[target.trackId]
        if (start == null || start.route != target.route) target else lerpRoute(start, target, fraction)
    }
    return BoardLayout(routes = routes, cardDecks = lerpDecks(from.cardDecks, to.cardDecks, fraction))
}

private fun lerpRoute(from: RouteLayout, to: RouteLayout, fraction: Float): RouteLayout {
    val fromPlaces = from.places.associateBy { it.index }
    val railness = lerp(from.railness, to.railness, fraction)
    return to.copy(
        isRail = railness >= 0.5f,
        railness = railness,
        depthCells = lerp(from.depthCells, to.depthCells, fraction),
        size = lerp(from.size, to.size, fraction),
        cellSize = lerp(from.cellSize, to.cellSize, fraction),
        places = to.places.map { target ->
            val start = fromPlaces[target.index]?.place ?: return@map target
            target.copy(
                place = target.place.copy(
                    offset = lerp(start.offset, target.place.offset, fraction),
                    size = lerp(start.size, target.place.size, fraction),
                )
            )
        },
    )
}

private fun lerpDecks(from: CardDeckLayout, to: CardDeckLayout, fraction: Float): CardDeckLayout {
    if (from.slots.size != to.slots.size) return to
    return CardDeckLayout(
        size = lerp(from.size, to.size, fraction),
        slots = from.slots.zip(to.slots) { start, target ->
            target.copy(
                offset = lerp(start.offset, target.offset, fraction),
                size = lerp(start.size, target.size, fraction),
            )
        },
    )
}

private fun lerp(start: Float, stop: Float, fraction: Float) = start + (stop - start) * fraction
