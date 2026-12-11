package ua.vald_zx.game.rat.race.card.screen.second

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WorkOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.beans.BusinessType
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.components.RainbowButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignActionTile
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignSectionTitle
import ua.vald_zx.game.rat.race.card.design.DesignTileGrid
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resources.*

private class ActionItem(
    val icon: ImageVector,
    val label: String,
    val tone: Color,
    val onClick: () -> Unit,
)

class AllActionsScreen() : Screen {
    @Composable
    override fun Content() = ActionsScreen {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val navigator = LocalNavigator.currentOrThrow
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val semantic = Design.semantic
        RainbowButton(stringResource(Res.string.receive_income)) {
            bottomSheetNavigator.hide()
            raceRate2store.dispatch(RatRace2CardAction.GetSalary)
        }
        ActionSection(
            title = stringResource(Res.string.section_money),
            items = listOf(
                ActionItem(Icons.AutoMirrored.Rounded.TrendingUp, stringResource(Res.string.third_party_income), semantic.positive.edge) {
                    bottomSheetNavigator.replace(SideProfitScreen())
                },
                ActionItem(Icons.AutoMirrored.Rounded.TrendingDown, stringResource(Res.string.third_party_expense), semantic.negative.edge) {
                    bottomSheetNavigator.replace(SideExpensesScreen())
                },
                ActionItem(Icons.Rounded.Savings, stringResource(Res.string.deposit_to_deposit), semantic.positive.edge) {
                    bottomSheetNavigator.replace(ToDepositScreen())
                },
                ActionItem(Icons.Rounded.AccountBalanceWallet, stringResource(Res.string.withdraw_deposit), semantic.family.edge) {
                    bottomSheetNavigator.replace(FromDepositScreen())
                },
                ActionItem(Icons.Rounded.CreditCard, stringResource(Res.string.get_loan), semantic.negative.edge) {
                    bottomSheetNavigator.replace(GetLoanScreen())
                },
                ActionItem(Icons.Rounded.Payments, stringResource(Res.string.repay_loan), semantic.positive.edge) {
                    bottomSheetNavigator.replace(RepayCreditScreen())
                },
            ),
        )
        ActionSection(
            title = stringResource(Res.string.investments),
            items = buildList {
                add(ActionItem(Icons.Rounded.Storefront, stringResource(Res.string.buy_business), semantic.business.edge) {
                    bottomSheetNavigator.replace(BuyBusinessScreen())
                })
                add(ActionItem(Icons.AutoMirrored.Rounded.ShowChart, stringResource(Res.string.buy_shares), semantic.action.edge) {
                    bottomSheetNavigator.replace(BuySharesScreen())
                })
                if (state.sharesList.isNotEmpty()) {
                    add(ActionItem(Icons.Rounded.Sell, stringResource(Res.string.sell_shares), semantic.action.edge) {
                        bottomSheetNavigator.replace(SellSharesScreen())
                    })
                }
                if (state.config.hasFunds) {
                    add(ActionItem(Icons.Rounded.PieChart, stringResource(Res.string.invest), semantic.funds.edge) {
                        bottomSheetNavigator.replace(BuyFundScreen())
                    })
                }
            },
        )
        ActionSection(
            title = stringResource(Res.string.section_life),
            items = buildList {
                add(ActionItem(Icons.Rounded.ShoppingBag, stringResource(Res.string.purchases), semantic.buy.edge) {
                    bottomSheetNavigator.replace(BuyScreen())
                })
                add(ActionItem(Icons.Rounded.Favorite, stringResource(Res.string.marital_status), semantic.love.edge) {
                    bottomSheetNavigator.replace(MarriageScreen())
                })
                if (state.business.any { it.type == BusinessType.WORK }) {
                    add(ActionItem(Icons.Rounded.WorkOff, stringResource(Res.string.resign), semantic.negative.edge) {
                        raceRate2store.dispatch(RatRace2CardAction.Fired)
                    })
                }
            },
        )
        DesignButton(
            text = stringResource(Res.string.exit),
            kind = DesignButtonKind.Tonal,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            onClick = { navigator.parent?.pop() },
        )
    }
}

class CashActionsScreen() : Screen {
    @Composable
    override fun Content() = ActionsScreen {
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val semantic = Design.semantic
        ActionRow(
            ActionItem(Icons.AutoMirrored.Rounded.TrendingUp, stringResource(Res.string.third_party_income), semantic.positive.edge) {
                bottomSheetNavigator.replace(SideProfitScreen())
            },
            ActionItem(Icons.AutoMirrored.Rounded.TrendingDown, stringResource(Res.string.third_party_expense), semantic.negative.edge) {
                bottomSheetNavigator.replace(SideExpensesScreen())
            },
        )
    }
}

class DepositActionsScreen() : Screen {
    @Composable
    override fun Content() = ActionsScreen {
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val semantic = Design.semantic
        ActionRow(
            ActionItem(Icons.Rounded.Savings, stringResource(Res.string.deposit_to_deposit), semantic.positive.edge) {
                bottomSheetNavigator.replace(ToDepositScreen())
            },
            ActionItem(Icons.Rounded.AccountBalanceWallet, stringResource(Res.string.withdraw_deposit), semantic.family.edge) {
                bottomSheetNavigator.replace(FromDepositScreen())
            },
        )
    }
}

class LoanActionsScreen() : Screen {
    @Composable
    override fun Content() = ActionsScreen {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val semantic = Design.semantic
        val repay = ActionItem(Icons.Rounded.Payments, stringResource(Res.string.repay_loan), semantic.positive.edge) {
            bottomSheetNavigator.replace(RepayCreditScreen())
        }
        val take = ActionItem(Icons.Rounded.CreditCard, stringResource(Res.string.get_loan), semantic.negative.edge) {
            bottomSheetNavigator.replace(GetLoanScreen())
        }
        if (state.loan > 0) ActionRow(repay, take) else ActionRow(take)
    }
}

@Composable
private fun ActionSection(title: String, items: List<ActionItem>) {
    if (items.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        DesignSectionTitle(title, modifier = Modifier.padding(start = 4.dp))
        ActionGrid(items, columns = 3)
    }
}

@Composable
private fun ActionRow(vararg items: ActionItem) {
    ActionGrid(items.toList(), columns = items.size)
}

@Composable
private fun ActionGrid(items: List<ActionItem>, columns: Int) {
    DesignTileGrid(
        columns = columns,
        modifier = Modifier.fillMaxWidth(),
        tiles = items.map { item ->
            { modifier: Modifier ->
                DesignActionTile(
                    icon = item.icon,
                    label = item.label,
                    tone = item.tone,
                    modifier = modifier,
                    onClick = item.onClick,
                )
            }
        },
    )
}

@Composable
fun ActionsScreen(
    content: @Composable ColumnScope.() -> Unit
) = ClosableBottomSheetContainer(content = content)
