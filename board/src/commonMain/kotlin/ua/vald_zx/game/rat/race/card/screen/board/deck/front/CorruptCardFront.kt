package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.SellCorruptBusinessScreen
import ua.vald_zx.game.rat.race.card.screen.board.SellCorruptLandScreen
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BusinessType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.shared.isCorruptLand

@Composable
fun BoxWithConstraintsScope.CorruptBusinessCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.CorruptBusiness,
    vm: BoardViewModel,
) {
    CorruptCard(
        cardLink = cardLink,
        vm = vm,
        title = card.name.ifBlank { stringResource(Res.string.corrupt_business) },
        description = card.description,
        price = card.price,
        deputies = card.deputies,
        gainLabel = if (card.oneTimeProfit > 0) {
            stringResource(Res.string.one_time_profit)
        } else {
            stringResource(Res.string.profit)
        },
        gain = if (card.oneTimeProfit > 0) card.oneTimeProfit else card.profit,
        onBuy = { vm.buyCorrupt(card) },
    )
}

@Composable
fun BoxWithConstraintsScope.CorruptBusinessSaleCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.CorruptBusiness,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    CorruptSaleCard(
        cardLink = cardLink,
        vm = vm,
        title = card.name.ifBlank { stringResource(Res.string.corrupt_business_sale) },
        description = card.description,
        offerLabel = stringResource(Res.string.sale_amount),
        offer = "${card.salePercentage}%",
        hasAsset = state.player.businesses.any { it.type == BusinessType.CORRUPTION },
        onPass = vm::passCorruptBusiness,
        onSell = { bottomSheetNavigator.show(SellCorruptBusinessScreen(vm, card.salePercentage)) },
    )
}

@Composable
fun BoxWithConstraintsScope.CorruptLandCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.CorruptLand,
    vm: BoardViewModel,
) {
    CorruptCard(
        cardLink = cardLink,
        vm = vm,
        title = card.name.ifBlank { stringResource(Res.string.corrupt_land) },
        description = card.description,
        price = card.price,
        deputies = card.deputies,
        gainLabel = stringResource(Res.string.area),
        gain = card.area,
        gainIsMoney = false,
        onBuy = { vm.buyCorrupt(card) },
    )
}

@Composable
fun BoxWithConstraintsScope.CorruptLandSaleCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.CorruptLand,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    CorruptSaleCard(
        cardLink = cardLink,
        vm = vm,
        title = card.name.ifBlank { stringResource(Res.string.corrupt_land_sale) },
        description = card.description,
        offerLabel = stringResource(Res.string.priceOfUnit),
        offer = card.price.formatAmount(),
        hasAsset = state.player.landList.any(state.board::isCorruptLand),
        onPass = vm::passCorruptLand,
        onSell = { bottomSheetNavigator.show(SellCorruptLandScreen(vm, card.price)) },
    )
}

@Composable
private fun BoxWithConstraintsScope.CorruptSaleCard(
    cardLink: CardLink,
    vm: BoardViewModel,
    title: String,
    description: String,
    offerLabel: String,
    offer: String,
    hasAsset: Boolean,
    onPass: () -> Unit,
    onSell: () -> Unit,
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val playerNotProcessed = state.player.id !in state.board.processedPlayerIds
    CardLayout(scale) {
        CardHeader(title = title, scale = scale, stamp = { DeputyStamp(cardLink, scale) })
        CardDescription(description, scale, compact = true)
        CardFigures(listOf(CardFigure(offerLabel, offer, accent = true)), scale)
        if (playerNotProcessed && (hasAsset || state.currentPlayerIsActive)) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = onPass,
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                if (hasAsset) {
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress,
                        onClick = onSell,
                        title = stringResource(Res.string.sell),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.CorruptCard(
    cardLink: CardLink,
    vm: BoardViewModel,
    title: String,
    description: String,
    price: Long,
    deputies: Int,
    gainLabel: String,
    gain: Long,
    gainIsMoney: Boolean = true,
    onBuy: () -> Unit,
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    CardLayout(scale) {
        CardHeader(title = title, scale = scale, stamp = { DeputyStamp(cardLink, scale) })
        CardDescription(description, scale, compact = true)
        CardFigures(
            listOf(
                CardFigure(stringResource(Res.string.price), price.formatAmount()),
                CardFigure(gainLabel, if (gainIsMoney) gain.formatAmount() else gain.toString(), accent = true),
                CardFigure(
                    stringResource(Res.string.deputies_required),
                    stringResource(Res.string.deputies_of, deputies, state.player.deputies),
                ),
            ),
            scale,
        )
        if (state.currentPlayerIsActive) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.pass() },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    enabled = state.canBuyCorrupt(price, deputies),
                    onClick = onBuy,
                    title = stringResource(Res.string.buy),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun DeputyStamp(cardLink: CardLink, scale: CardScale) {
    CardStamp(
        glyph = stringResource(Res.string.deputy_short),
        unitTS = scale.unitTS,
        unitDp = scale.unitDp,
        id = cardLink.id,
    )
}
