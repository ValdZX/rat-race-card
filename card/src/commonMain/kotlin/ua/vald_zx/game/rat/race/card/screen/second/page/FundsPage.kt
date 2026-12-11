package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.components.ExtendedButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignIconButton
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Plus
import ua.vald_zx.game.rat.race.card.screen.second.BuyFundScreen
import ua.vald_zx.game.rat.race.card.screen.second.SellFundScreen

@Composable
fun FundsPage(state: RatRace2CardState) {
    val raceRate2store = koinInject<RatRace2CardStore>()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    var capitalizationConfirm by remember { mutableStateOf(false) }
    var capitalizationStarConfirm by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize()) {
        AssetPage(
            isEmpty = state.funds.isEmpty(),
            emptyIcon = Icons.Rounded.PieChart,
            emptyText = stringResource(Res.string.no_assets),
            actions = {
                DesignIconButton(
                    icon = Images.Plus,
                    contentDescription = stringResource(Res.string.invest),
                    size = 52.dp,
                    onClick = { bottomSheetNavigator.show(BuyFundScreen()) },
                )
                if (state.funds.isNotEmpty()) {
                    ExtendedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { capitalizationConfirm = true },
                        onLongClick = { capitalizationStarConfirm = true },
                        content = { Text(stringResource(Res.string.capitalize), style = Design.type.subtitle) },
                    )
                }
            },
        ) {
            items(state.funds) { fund ->
                AssetCard(
                    title = "${stringResource(Res.string.fund_at)} ${fund.rate}%",
                    tone = Design.semantic.funds.edge,
                    metrics = {
                        DesignMetric(
                            label = stringResource(Res.string.amount),
                            value = fund.amount.formatAmount(),
                            valueColor = Design.semantic.funds.edge,
                            valueStyle = Design.type.amountMd,
                            modifier = Modifier.weight(1f),
                        )
                        AssetCardAction(stringResource(Res.string.withdraw)) {
                            bottomSheetNavigator.show(SellFundScreen(fund))
                        }
                    },
                )
            }
        }
        if (capitalizationConfirm) {
            DesignMessageDialog(
                title = stringResource(Res.string.capitalization),
                message = stringResource(Res.string.capitalization_total, state.capitalization().toString()),
                onDismissRequest = { capitalizationConfirm = false },
                confirmLabel = stringResource(Res.string.capitalize),
                onConfirm = {
                    raceRate2store.dispatch(RatRace2CardAction.CapitalizeFunds)
                    capitalizationConfirm = false
                },
                dismissLabel = stringResource(Res.string.cancel),
                onDismissAction = { capitalizationConfirm = false },
            )
        }
        if (capitalizationStarConfirm) {
            DesignMessageDialog(
                title = stringResource(Res.string.capitalization),
                message = stringResource(
                    Res.string.capitalization_amount,
                    state.config.fundStartRate.toString(),
                    state.capitalizationStart().toString(),
                ),
                onDismissRequest = { capitalizationStarConfirm = false },
                confirmLabel = stringResource(Res.string.capitalize),
                onConfirm = {
                    raceRate2store.dispatch(RatRace2CardAction.CapitalizeStarsFunds)
                    capitalizationStarConfirm = false
                },
                dismissLabel = stringResource(Res.string.cancel),
                onDismissAction = { capitalizationStarConfirm = false },
            )
        }
    }
}
