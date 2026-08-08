package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.design.DesignAmountSheet
import ua.vald_zx.game.rat.race.card.shared.isCorruptLand

class SellCorruptLandScreen(
    private val vm: BoardViewModel,
    private val price: Long,
) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val totalArea = state.player.landList.filter(state.board::isCorruptLand).sumOf { it.area }
        val action = stringResource(Res.string.sell)
        DesignAmountSheet(
            title = stringResource(Res.string.corrupt_land_sale),
            subtitle = stringResource(Res.string.market_pays_for_one, price.formatAmount()),
            available = totalArea,
            initial = totalArea,
            confirmLabel = { area -> "$action ${(area * price).formatAmount()}" },
            validate = { area -> area in 1..totalArea },
            onConfirm = { area ->
                bottomSheetNavigator.hide()
                vm.sellCorruptLands(area, price)
            },
            onCancel = { bottomSheetNavigator.hide() },
        )
    }
}
