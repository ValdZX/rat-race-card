package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.BuyLandScreen
import ua.vald_zx.game.rat.race.card.screen.second.SellLandScreen
import ua.vald_zx.game.rat.race.card.splitDecimal

@Composable
fun LandListPage(state: RatRace2CardState) {
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    AssetPage(
        isEmpty = state.lands.isEmpty(),
        emptyIcon = Icons.Rounded.Landscape,
        emptyText = stringResource(Res.string.no_assets),
        actions = {
            DesignButton(stringResource(Res.string.buy), modifier = Modifier.weight(1f)) {
                bottomSheetNavigator.show(BuyLandScreen())
            }
            if (state.lands.isNotEmpty()) {
                DesignButton(stringResource(Res.string.sell), kind = DesignButtonKind.Tonal, modifier = Modifier.weight(1f)) {
                    bottomSheetNavigator.show(SellLandScreen())
                }
            }
        },
    ) {
        items(state.lands) { land ->
            AssetCard(
                title = land.name,
                tone = Design.semantic.smallBusiness.edge,
                metrics = {
                    DesignMetric(
                        label = stringResource(Res.string.price),
                        value = land.price.formatAmount(),
                        valueColor = Design.semantic.smallBusiness.edge,
                        modifier = Modifier.weight(1f),
                    )
                    DesignMetric(
                        label = stringResource(Res.string.area),
                        value = land.area.splitDecimal(),
                        modifier = Modifier.weight(1f),
                    )
                    DesignMetric(
                        label = stringResource(Res.string.priceOfUnit),
                        value = land.priceOfUnit.formatAmount(),
                        modifier = Modifier.weight(1f),
                    )
                },
            )
        }
    }
}
