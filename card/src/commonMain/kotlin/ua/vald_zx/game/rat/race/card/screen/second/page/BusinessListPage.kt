package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.beans.Business
import ua.vald_zx.game.rat.race.card.beans.BusinessType
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignIconButton
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.design.formatSigned
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Dice
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.BuyBusinessScreen
import ua.vald_zx.game.rat.race.card.screen.second.ExtendBusinessScreen
import ua.vald_zx.game.rat.race.card.screen.second.SellBusinessScreen

@Composable
fun BusinessListPage(state: RatRace2CardState) {
    val raceRate2store = koinInject<RatRace2CardStore>()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val businesses = state.business.filter { it.type != BusinessType.WORK }
    AssetPage(
        isEmpty = businesses.isEmpty(),
        emptyIcon = Icons.Rounded.Storefront,
        emptyText = stringResource(Res.string.no_businesses_yet),
        actions = {
            DesignButton(stringResource(Res.string.buy), modifier = Modifier.weight(1f)) {
                bottomSheetNavigator.show(BuyBusinessScreen())
            }
            if (state.business.size > 1) {
                DesignIconButton(
                    icon = Images.Dice,
                    contentDescription = "",
                    size = 50.dp,
                    onClick = { raceRate2store.dispatch(RatRace2CardAction.RandomBusiness) },
                )
            }
        },
    ) {
        itemsIndexed(businesses) { _, business ->
            BusinessCard(
                business = business,
                onHideAlarm = { raceRate2store.dispatch(RatRace2CardAction.HideAlarm) },
                onSell = { bottomSheetNavigator.show(SellBusinessScreen(business)) },
                onExpand = { bottomSheetNavigator.show(ExtendBusinessScreen(business)) },
            )
        }
    }
}

@Composable
private fun BusinessCard(
    business: Business,
    onHideAlarm: () -> Unit,
    onSell: () -> Unit,
    onExpand: () -> Unit,
) {
    val tone = business.type.tone()
    AssetCard(
        title = business.name,
        tone = tone,
        badge = business.type.title(),
        alarmed = business.alarmed,
        onClick = if (business.alarmed) onHideAlarm else null,
        metrics = {
            DesignMetric(
                label = stringResource(Res.string.price),
                value = business.price.formatAmount(),
                modifier = Modifier.weight(1f),
            )
            DesignMetric(
                label = stringResource(Res.string.salary),
                value = business.profit.formatSigned(),
                valueColor = Design.semantic.cash.edge,
                caption = business.extentions.takeIf { it.isNotEmpty() }
                    ?.joinToString(" ") { it.formatSigned() },
                modifier = Modifier.weight(1f),
            )
        },
        actions = {
            AssetCardAction(stringResource(Res.string.sell), Modifier.weight(1f), onSell)
            if (business.type == BusinessType.SMALL) {
                AssetCardAction(stringResource(Res.string.expand), Modifier.weight(1f), onExpand)
            }
        },
    )
}

@Composable
private fun BusinessType.tone(): Color = when (this) {
    BusinessType.WORK -> Design.semantic.salary.edge
    BusinessType.SMALL -> Design.semantic.smallBusiness.edge
    BusinessType.MEDIUM -> Design.semantic.business.edge
    BusinessType.LARGE -> Design.semantic.bigBusiness.edge
    BusinessType.CORRUPTION -> Design.semantic.negative.edge
}

@Composable
private fun BusinessType.title(): String = when (this) {
    BusinessType.WORK -> stringResource(Res.string.work)
    BusinessType.SMALL -> stringResource(Res.string.small_business)
    BusinessType.MEDIUM -> stringResource(Res.string.medium_business)
    BusinessType.LARGE -> stringResource(Res.string.large_business)
    BusinessType.CORRUPTION -> stringResource(Res.string.corruption_business)
}
