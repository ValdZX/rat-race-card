package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.label
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.BuySharesScreen
import ua.vald_zx.game.rat.race.card.screen.second.SellSharesScreen
import ua.vald_zx.game.rat.race.card.splitDecimal

@Composable
fun SharesPage(state: RatRace2CardState) {
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    AssetPage(
        isEmpty = state.sharesList.isEmpty(),
        emptyIcon = Icons.AutoMirrored.Rounded.ShowChart,
        emptyText = stringResource(Res.string.no_assets),
        actions = {
            DesignButton(stringResource(Res.string.buy), modifier = Modifier.weight(1f)) {
                bottomSheetNavigator.show(BuySharesScreen())
            }
            if (state.sharesList.isNotEmpty()) {
                DesignButton(stringResource(Res.string.sell), kind = DesignButtonKind.Tonal, modifier = Modifier.weight(1f)) {
                    bottomSheetNavigator.show(SellSharesScreen())
                }
            }
        },
    ) {
        items(state.sharesList) { shares ->
            AssetCard(
                title = shares.type.label(),
                tone = Design.semantic.action.edge,
                metrics = {
                    DesignMetric(
                        label = stringResource(Res.string.quantity),
                        value = shares.count.splitDecimal(),
                        modifier = Modifier.weight(1f),
                    )
                    DesignMetric(
                        label = stringResource(Res.string.purchase_price),
                        value = shares.buyPrice.formatAmount(),
                        modifier = Modifier.weight(1f),
                    )
                    DesignMetric(
                        label = stringResource(Res.string.total),
                        value = shares.price.formatAmount(),
                        valueColor = Design.semantic.action.edge,
                        modifier = Modifier.weight(1f),
                    )
                },
            )
        }
    }
}
