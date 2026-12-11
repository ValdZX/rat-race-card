package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.surfaceSheen
import ua.vald_zx.game.rat.race.card.design.hairline
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignSectionTitle
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.formatSigned
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.Business
import ua.vald_zx.game.rat.race.card.shared.BusinessType

class SellCorruptBusinessScreen(
    private val vm: BoardViewModel,
    private val salePercentage: Long,
) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        ClosableBottomSheetContainer {
            DesignSectionTitle(stringResource(Res.string.corrupt_business_sale))
            Text(
                text = stringResource(Res.string.market_pays_percentage, salePercentage),
                style = Design.type.body,
                color = Design.scaffold.onSurfaceMuted,
            )
            state.player.businesses.filter { it.type == BusinessType.CORRUPTION }.forEach { business ->
                CorruptBusinessRow(business, salePercentage) {
                    vm.sellCorruptBusiness(business, salePercentage)
                    bottomSheetNavigator.hide()
                }
            }
        }
    }
}

@Composable
private fun CorruptBusinessRow(business: Business, salePercentage: Long, onSell: () -> Unit) {
    val colors = Design.colors
    val amount = business.price * salePercentage / 100
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.md)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = business.name,
                style = Design.type.subtitle,
                color = colors.scaffold.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.profit) + ": " + business.profit.formatAmount(),
                style = Design.type.monoMeta,
                color = colors.scaffold.onSurfaceMuted,
            )
            Text(
                text = stringResource(Res.string.sale_amount) + ": " + amount.formatAmount(),
                style = Design.type.monoMeta,
                color = colors.scaffold.onSurfaceMuted,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = (amount - business.price).formatSigned(),
                style = Design.type.amountMd,
                color = if (amount >= business.price) {
                    Design.semantic.positive.edge
                } else {
                    Design.semantic.negative.edge
                },
                maxLines = 1,
                softWrap = false,
            )
            DesignButton(
                text = stringResource(Res.string.sell),
                kind = DesignButtonKind.Brass,
                height = 40.dp,
                onClick = onSell,
            )
        }
    }
}
