package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.*

class P2pTradeScreen(
    private val vm: BoardViewModel,
    private val buyerId: String,
    private val buyerName: String,
) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val colors = Design.colors
        val board = state.board
        val player = state.player

        val assets = remember(player) {
            buildList<TradeAsset> {
                player.businesses
                    .filter { it.type != BusinessType.WORK }
                    .forEach { add(TradeAsset.BusinessAsset(it)) }
                player.landList.forEach { add(TradeAsset.LandAsset(it)) }
                player.estateList.forEach { add(TradeAsset.EstateAsset(it)) }
                player.sharesList.groupBy { it.type }.forEach { (type, holdings) ->
                    val totalCount = holdings.sumOf { it.count }
                    if (totalCount > 0) {
                        val avgPrice = holdings.sumOf { it.price } / totalCount
                        add(TradeAsset.SharesAsset(Shares(type = type, count = totalCount, buyPrice = avgPrice.coerceAtLeast(1))))
                    }
                }
            }
        }

        var selected by remember(assets) { mutableStateOf(assets.firstOrNull()) }
        var priceText by remember(selected) { mutableStateOf(selected?.baseValue?.toString().orEmpty()) }
        val price = priceText.toLongOrNull() ?: 0L

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.scaffold.surface1)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.p2p_trade_with, buyerName),
                style = Design.type.title,
                color = colors.scaffold.onSurface,
            )

            if (assets.isEmpty()) {
                Text(
                    text = stringResource(Res.string.p2p_no_assets),
                    style = Design.type.body,
                    color = colors.scaffold.onSurfaceMuted,
                )
                DesignButton(
                    text = stringResource(Res.string.cancel),
                    kind = DesignButtonKind.Text,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { bottomSheetNavigator.hide() },
                )
                return
            }

            Text(
                text = stringResource(Res.string.p2p_select_asset),
                style = Design.type.micro,
                color = colors.scaffold.onSurfaceMuted,
            )

            assets.forEach { asset ->
                val isSelected = asset == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DesignShapes.md)
                        .background(if (isSelected) colors.scaffold.surface2 else colors.scaffold.background)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.scaffold.accent else colors.scaffold.outline,
                            shape = DesignShapes.md,
                        )
                        .clickableSingle { selected = asset }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = asset.displayLabel(board),
                        style = Design.type.body,
                        color = colors.scaffold.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = asset.baseValue.formatAmount(),
                        style = Design.type.monoMeta,
                        color = colors.scaffold.brass,
                    )
                }
            }

            DesignTextField(
                value = priceText,
                onValueChange = { input -> priceText = input.filter(Char::isDigit) },
                label = stringResource(Res.string.p2p_price),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesignButton(
                    text = stringResource(Res.string.cancel),
                    kind = DesignButtonKind.Text,
                    modifier = Modifier.weight(1f),
                    onClick = { bottomSheetNavigator.hide() },
                )
                DesignButton(
                    text = stringResource(Res.string.p2p_propose),
                    kind = DesignButtonKind.Filled,
                    enabled = selected != null && price > 0,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selected?.let { asset ->
                            bottomSheetNavigator.hide()
                            vm.proposeTrade(buyerId, asset, price)
                        }
                    },
                )
            }
        }
    }
}

internal fun TradeAsset.displayLabel(board: Board): String = when (this) {
    is TradeAsset.BusinessAsset -> business.name.ifBlank { business.type.name }
    is TradeAsset.LandAsset -> "${land.name} (${land.area})"
    is TradeAsset.EstateAsset -> estate.name
    is TradeAsset.SharesAsset -> "${board.shareTicker(shares.type)} ×${shares.count}"
}
