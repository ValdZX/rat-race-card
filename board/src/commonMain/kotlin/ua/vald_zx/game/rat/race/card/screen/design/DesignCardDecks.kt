package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.runtime.mutableStateOf
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.components.optionalModifier
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.*
import ua.vald_zx.game.rat.race.card.shared.BoardCardType

internal const val DECKS_Z = 2f
private val deckTextBaseline = 74.dp

internal fun deckSlotTag(type: BoardCardType, kind: CardDeckSlotKind) = "deck-${type.name}-${kind.name}"

@Composable
fun BoxScope.DesignCardDecks(layout: CardDeckLayout, vm: BoardViewModel) {
    val state by vm.uiState.collectAsState()
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(layout.size)
            .zIndex(DECKS_Z)
    ) {
        layout.slots.forEach { slot ->
            val count = if (slot.kind == CardDeckSlotKind.DISCARD) {
                state.board.discard[slot.type].orEmpty().size
            } else {
                state.board.cards[slot.type].orEmpty().size
            }
            val canTake = slot.kind == CardDeckSlotKind.DRAW &&
                    state.board.canTakeCard.contains(slot.type) &&
                    state.currentPlayerIsActive
            Box(
                modifier = Modifier
                    .offset(slot.offset.x, slot.offset.y)
                    .size(slot.size)
                    .zIndex(if (canTake) 1f else 0f)
                    .testTag(deckSlotTag(slot.type, slot.kind))
            ) {
                DeckSlot(
                    type = slot.type,
                    kind = slot.kind,
                    size = slot.size,
                    count = count,
                    canTake = canTake,
                    onClick = { vm.selectCard(slot.type) },
                )
            }
        }
    }
}

@Composable
internal fun DeckSlot(
    type: BoardCardType,
    kind: CardDeckSlotKind,
    size: DpSize,
    count: Int,
    canTake: Boolean,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val tone = type.tone()
    val density = LocalDensity.current
    val isDraw = kind == CardDeckSlotKind.DRAW
    val minSize = min(size.width, size.height)
    val textScale = responsiveBoardTextScale(minSize, deckTextBaseline)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                val offset = with(density) { DpOffset(position.x.toDp(), position.y.toDp()) }
                val map = if (isDraw) deckCoordinatesMap else discardPilesCoordinatesMap
                map.getOrPut(type) { mutableStateOf(offset to size) }.value = offset to size
            }
            .optionalModifier(canTake) { clickableSingle(onClick = onClick) },
        contentAlignment = Alignment.Center,
    ) {
        val hasCards = isDraw && count > 0
        val stackDepth = if (hasCards) (count - 1).coerceIn(0, MAX_STACK_DEPTH) else 0
        val stackStep = (minSize * STACK_STEP_FRACTION).coerceIn(1.dp, 3.dp)
        val cornerRadius = cardCornerRadius(minSize - stackStep * stackDepth)
        val shape = RoundedCornerShape(cornerRadius)
        if (canTake) {
            DesignActivePulse(
                shape = shape,
                color = tone.edge,
                modifier = Modifier.matchParentSize().stackLayerPadding(0, stackDepth, stackStep),
            )
        }
        for (layer in stackDepth downTo 1) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .stackLayerPadding(layer, stackDepth, stackStep)
                    .clip(shape)
                    .background(lerp(tone.fill, Color.Black, 0.18f + 0.1f * layer))
                    .border(1.dp, tone.edge.copy(alpha = 0.7f), shape),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .stackLayerPadding(0, stackDepth, stackStep)
                .then(
                    if (hasCards) {
                        Modifier.cardBackSurface(tone, cornerRadius, inset = minSize / 14, edgeWidth = if (canTake) 2.dp else 1.dp)
                    } else {
                        Modifier
                            .clip(shape)
                            .background(colors.scaffold.surface2.copy(alpha = 0.6f))
                            .dashedBorder(tone.edge.copy(alpha = 0.55f), shape)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            val ink = if (hasCards) colors.scaffold.onFill else colors.scaffold.onSurfaceMuted
            val withLabel = size.height >= 72.dp
            val iconSize = minSize * if (withLabel) 0.38f else 0.32f
            Column(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Icon(
                    painter = type.icon(),
                    contentDescription = type.shortLabel(),
                    tint = ink,
                    modifier = Modifier.size(iconSize),
                )
                if (withLabel) {
                    Text(
                        text = type.shortLabel(),
                        style = Design.type.cellSm.scaleForBoard(textScale),
                        color = ink,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = count.toString(),
                    style = Design.type.monoMeta.scaleForBoard(textScale),
                    color = ink,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(DesignShapes.full)
                        .background(Color.Black.copy(alpha = if (hasCards) 0.2f else 0.06f))
                        .padding(horizontal = 6.dp),
                )
            }
        }
    }
}

private fun Modifier.stackLayerPadding(layer: Int, depth: Int, step: Dp): Modifier = padding(
    start = step * layer,
    bottom = step * layer,
    end = step * (depth - layer),
    top = step * (depth - layer),
)

private fun Modifier.dashedBorder(color: Color, shape: Shape): Modifier = drawWithCache {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    val stroke = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
    onDrawWithContent {
        drawContent()
        drawPath(path, color, style = stroke)
    }
}

private const val MAX_STACK_DEPTH = 2
private const val STACK_STEP_FRACTION = 0.04f

@Composable
internal fun BoardCardType.tone(): SemanticTone = when (this) {
    BoardCardType.Chance -> Design.semantic.chance
    BoardCardType.Expenses -> Design.semantic.expenses
    BoardCardType.Shopping -> Design.semantic.shopping
    BoardCardType.EventStore -> Design.semantic.store
    BoardCardType.Deputy -> Design.semantic.deputy
    BoardCardType.SmallBusiness -> Design.semantic.smallBusiness
    BoardCardType.MediumBusiness -> Design.semantic.business
    BoardCardType.BigBusiness -> Design.semantic.bigBusiness
}

@Composable
internal fun BoardCardType.shortLabel(): String = when (this) {
    BoardCardType.Chance -> stringResource(Res.string.chance)
    BoardCardType.Expenses -> stringResource(Res.string.expenses)
    BoardCardType.Shopping -> stringResource(Res.string.shopping)
    BoardCardType.EventStore -> stringResource(Res.string.store)
    BoardCardType.Deputy -> stringResource(Res.string.deputy)
    BoardCardType.SmallBusiness -> stringResource(Res.string.small_business)
    BoardCardType.MediumBusiness -> stringResource(Res.string.medium_business)
    BoardCardType.BigBusiness -> stringResource(Res.string.big_business)
}
