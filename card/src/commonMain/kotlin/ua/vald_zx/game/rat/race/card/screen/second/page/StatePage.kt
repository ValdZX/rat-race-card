package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.beans.BusinessType
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.*
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.*

val greyScaleFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private class LifeItem(
    val name: String,
    val image: ImageVector,
    val owned: Boolean,
    val count: Long = 0,
    val price: Long = 0,
    val isIncome: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun StatePage(state: RatRace2CardState) {
    val raceRate2store = koinInject<RatRace2CardStore>()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val config = state.config
    val hasWork = state.business.any { it.type == BusinessType.WORK }
    val items = listOf(
        LifeItem(stringResource(Res.string.work), Images.Work, hasWork, price = state.playerCard.salary, isIncome = true) {
            if (hasWork) raceRate2store.dispatch(RatRace2CardAction.Fired)
        },
        LifeItem(stringResource(Res.string.marriage), Images.Mariage, state.isMarried) {
            bottomSheetNavigator.show(MarriageScreen())
        },
        LifeItem(stringResource(Res.string.kids), Images.Baby, state.babies > 0, state.babies, state.babies * config.babyCost) {
            bottomSheetNavigator.show(BabyScreen())
        },
        LifeItem(stringResource(Res.string.car), Images.Car, state.cars > 0, state.cars, state.cars * config.carCost) {
            bottomSheetNavigator.show(BuyCarScreen())
        },
        LifeItem(stringResource(Res.string.apartment), Images.Flat, state.apartment > 0, state.apartment, state.apartment * config.apartmentCost) {
            bottomSheetNavigator.show(BuyApartmentScreen())
        },
        LifeItem(stringResource(Res.string.estate), Images.Estate, state.cottage > 0, state.cottage, state.cottage * config.cottageCost) {
            bottomSheetNavigator.show(BuyCottageScreen())
        },
        LifeItem(stringResource(Res.string.yacht), Images.Yacht, state.yacht > 0, state.yacht, state.yacht * config.yachtCost) {
            bottomSheetNavigator.show(BuyYachtScreen())
        },
        LifeItem(stringResource(Res.string.plane), Images.Fly, state.flight > 0, state.flight, state.flight * config.flightCost) {
            bottomSheetNavigator.show(BuyFlightScreen())
        },
    )
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = (maxWidth / LIFE_TILE_MIN_WIDTH).toInt().coerceIn(MIN_LIFE_COLUMNS, items.size)
        val wide = maxWidth >= SIDE_BY_SIDE_WIDTH
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(state = rememberScrollState())
                .padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DesignTileGrid(
                        columns = MIN_LIFE_COLUMNS,
                        modifier = Modifier.weight(1.4f),
                        tiles = items.map { item -> { modifier: Modifier -> LifeTile(item, modifier) } },
                    )
                    IncomeSummary(state, modifier = Modifier.weight(1f))
                }
            } else {
                DesignTileGrid(
                    columns = columns,
                    modifier = Modifier.fillMaxWidth(),
                    tiles = items.map { item -> { modifier: Modifier -> LifeTile(item, modifier) } },
                )
                IncomeSummary(state, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun LifeTile(item: LifeItem, modifier: Modifier) {
    val colors = Design.colors
    val tone = if (item.isIncome) Design.semantic.cash.edge else colors.scaffold.brass
    val interaction = remember { MutableInteractionSource() }
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pressScale(interaction)
                .clip(DesignShapes.lg)
                .background(colors.surfaceSheen)
                .then(
                    if (item.owned) {
                        Modifier
                            .background(Brush.verticalGradient(listOf(tone.copy(alpha = colors.toneWash * 1.5f), Color.Transparent)))
                            .border(1.dp, tone.copy(alpha = 0.55f), DesignShapes.lg)
                    } else {
                        Modifier.hairline(colors, DesignShapes.lg)
                    }
                )
                .clickableSingle(interactionSource = interaction) {
                    playUiTap()
                    item.onClick()
                }
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Image(
                imageVector = item.image,
                contentDescription = null,
                colorFilter = if (item.owned) null else greyScaleFilter,
                modifier = Modifier.size(38.dp).alpha(if (item.owned) 1f else 0.45f),
            )
            Text(
                text = item.name,
                style = Design.type.micro,
                color = if (item.owned) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.price > 0) {
                Text(
                    text = if (item.isIncome) item.price.formatSigned() else (-item.price).formatSigned(),
                    style = Design.type.monoMeta,
                    color = if (item.isIncome) Design.semantic.cash.edge else Design.semantic.negative.edge,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
        if (item.count > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(DesignShapes.full)
                    .background(tone)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text("×${item.count}", style = Design.type.micro, color = colors.scaffold.brassInk)
            }
        }
    }
}

@Composable
private fun IncomeSummary(state: RatRace2CardState, modifier: Modifier) {
    val semantic = Design.semantic
    DesignCard(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(Res.string.income_and_expenses),
            style = Design.type.subtitle,
            color = Design.scaffold.onSurface,
        )
        SummaryLine(stringResource(Res.string.active_profit), state.activeProfit(), semantic.cash.edge)
        SummaryLine(stringResource(Res.string.passive_profit), state.passiveProfit(), semantic.cash.edge)
        SummaryLine(stringResource(Res.string.total_profit), state.totalProfit(), semantic.cash.edge, emphasized = true)
        HorizontalDivider(color = Design.scaffold.outline)
        SummaryLine(stringResource(Res.string.credit_expenses), -state.creditExpenses(), semantic.negative.edge)
        SummaryLine(stringResource(Res.string.total_expenses), -state.totalExpenses(), semantic.negative.edge, emphasized = true)
    }
}

@Composable
private fun SummaryLine(label: String, amount: Long, tone: Color, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = if (emphasized) Design.type.label else Design.type.body,
            color = if (emphasized) Design.scaffold.onSurface else Design.scaffold.onSurfaceMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = amount.formatSigned(),
            style = if (emphasized) Design.type.amountMd else Design.type.subtitle,
            color = tone,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private const val MIN_LIFE_COLUMNS = 4
private val LIFE_TILE_MIN_WIDTH = 120.dp
private val SIDE_BY_SIDE_WIDTH = 880.dp
