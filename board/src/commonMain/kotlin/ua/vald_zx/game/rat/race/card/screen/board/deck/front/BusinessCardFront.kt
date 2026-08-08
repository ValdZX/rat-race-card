package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.auction
import ua.vald_zx.game.rat.race.card.resources.buy
import ua.vald_zx.game.rat.race.card.resources.close
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.designV2Enabled
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.board.AuctionScreen
import ua.vald_zx.game.rat.race.card.screen.design.LocalAuctionPanelToggle
import ua.vald_zx.game.rat.race.card.screen.board.cards.bigBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.mediumBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.smallBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.title
import ua.vald_zx.game.rat.race.card.shared.*

@Composable
fun BoxWithConstraintsScope.SmallBusinessCardFront(
    cardLink: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(cardLink.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(cardLink, locale) as? BoardCard.SmallBusiness
    }?.let { card ->
        val density = LocalDensity.current
        val cardWidth = max(maxWidth, 100.dp)
        val unitTS = with(density) { (cardWidth.toPx() / 300).toSp() }
        val unitDp = cardWidth / 300
        val padding = unitDp * 10
        val smallPadding = unitDp * 6
        Column(modifier = Modifier.padding(padding)) {
            Row {
                Text(
                    text = card.name.ifBlank { card.type.title },
                    modifier = Modifier.weight(1f).padding(end = padding, top = smallPadding),
                    fontSize = unitTS * 14,
                    lineHeight = unitTS * 19,
                    fontWeight = FontWeight.Bold,
                )
                CardStamp(glyph = "МБ", unitTS = unitTS, unitDp = unitDp, id = cardLink.id, glyphSize = 20f)
            }
            Text(
                modifier = Modifier.padding(top = smallPadding),
                text = card.description,
                fontSize = unitTS * 12,
                lineHeight = unitTS * 16,
            )
            Row(
                modifier = Modifier.padding(top = smallPadding).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    "Початкові вкладення:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Постійний прибуток:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    card.price.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    card.profit.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            val auctionPanelToggle = LocalAuctionPanelToggle.current
            val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = smallPadding),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                if (state.currentPlayerIsActive) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = { vm.skipCardPurchase() },
                        title = stringResource(Res.string.close),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                    EButton(
                        kind = DesignButtonKind.Filled,
                        modifier = Modifier,
                        enabled = state.canBuyBusiness(card.price),
                        onClick = {
                            vm.buyBusiness(
                                Business(
                                    type = BusinessType.SMALL,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit
                                )
                            )
                        },
                        title = stringResource(Res.string.buy),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
                if (state.currentPlayerIsActive || !designV2Enabled.value && state.board.auction != null) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = {
                            val auction = Auction.BusinessAuction(
                                Business(
                                    type = BusinessType.SMALL,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit,
                                ),
                                card.price,
                            )
                            if (designV2Enabled.value) auctionPanelToggle(auction)
                            else bottomSheetNavigator.show(AuctionScreen(vm, auction))
                        },
                        title = stringResource(Res.string.auction),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
            }
        }
    }
}

@Composable
fun BoxWithConstraintsScope.MediumBusinessCardFront(
    cardLink: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(cardLink.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(cardLink, locale) as? BoardCard.MediumBusiness
    }?.let { card ->
        val density = LocalDensity.current
        val cardWidth = max(maxWidth, 100.dp)
        val unitTS = with(density) { (cardWidth.toPx() / 300).toSp() }
        val unitDp = cardWidth / 300
        val padding = unitDp * 12
        val smallPadding = unitDp * 6
        Column(modifier = Modifier.padding(padding)) {
            Row {
                Text(
                    text = card.name.ifBlank { card.type.title },
                    modifier = Modifier.weight(1f).padding(end = padding, top = smallPadding),
                    fontSize = unitTS * 14,
                    lineHeight = unitTS * 19,
                    fontWeight = FontWeight.Bold,
                )
                CardStamp(glyph = "СБ", unitTS = unitTS, unitDp = unitDp, glyphSize = 20f)
            }
            Text(
                modifier = Modifier.padding(top = smallPadding),
                text = card.description,
                fontSize = unitTS * 12,
                lineHeight = unitTS * 16,
            )
            Row(
                modifier = Modifier.padding(top = smallPadding).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    "Початкові вкладення:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Постійний прибуток:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    card.price.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    card.profit.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
            val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            val auctionPanelToggle = LocalAuctionPanelToggle.current
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = smallPadding),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                if (state.currentPlayerIsActive) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = { vm.skipCardPurchase() },
                        title = stringResource(Res.string.close),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = state.canBuyBusiness(card.price),
                        onClick = {
                            vm.buyBusiness(
                                Business(
                                    type = BusinessType.MEDIUM,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit
                                )
                            )
                        },
                        title = stringResource(Res.string.buy),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
                if (state.currentPlayerIsActive || !designV2Enabled.value && state.board.auction != null) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = {
                            val auction = Auction.BusinessAuction(
                                Business(
                                    type = BusinessType.MEDIUM,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit,
                                ),
                                card.price,
                            )
                            if (designV2Enabled.value) auctionPanelToggle(auction)
                            else bottomSheetNavigator.show(AuctionScreen(vm, auction))
                        },
                        title = stringResource(Res.string.auction),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
            }
        }
    }
}

@Composable
fun BoxWithConstraintsScope.BigBusinessCardFront(
    cardLink: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(cardLink.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(cardLink, locale) as? BoardCard.BigBusiness
    }?.let { card ->
        val density = LocalDensity.current
        val cardWidth = max(maxWidth, 100.dp)
        val unitTS = with(density) { (cardWidth.toPx() / 300).toSp() }
        val unitDp = cardWidth / 300
        val padding = unitDp * 12
        val smallPadding = unitDp * 6
        Column(modifier = Modifier.padding(padding)) {
            Row {
                Text(
                    text = card.name.ifBlank { card.type.title },
                    modifier = Modifier.weight(1f).padding(end = padding, top = smallPadding),
                    fontSize = unitTS * 14,
                    lineHeight = unitTS * 19,
                    fontWeight = FontWeight.Bold,
                )
                CardStamp(glyph = "ВБ", unitTS = unitTS, unitDp = unitDp, glyphSize = 20f)
            }
            Text(
                modifier = Modifier.padding(top = smallPadding),
                text = card.description,
                fontSize = unitTS * 12,
                lineHeight = unitTS * 16,
            )
            Row(
                modifier = Modifier.padding(top = smallPadding).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    "Початкові вкладення:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Постійний прибуток:",
                    fontSize = unitTS * 10,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Text(
                    card.price.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    card.profit.formatAmount(),
                    fontSize = unitTS * 12,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )
            }
            val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            val auctionPanelToggle = LocalAuctionPanelToggle.current
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = smallPadding),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                if (state.currentPlayerIsActive) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = { vm.skipCardPurchase() },
                        title = stringResource(Res.string.close),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                    EButton(
                        kind = DesignButtonKind.Filled,
                        modifier = Modifier,
                        enabled = state.canBuyBusiness(card.price),
                        onClick = {
                            vm.buyBusiness(
                                Business(
                                    type = BusinessType.LARGE,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit
                                )
                            )
                        },
                        title = stringResource(Res.string.buy),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
                if (state.currentPlayerIsActive || !designV2Enabled.value && state.board.auction != null) {
                    EButton(
                        modifier = Modifier,
                        onClick = {
                            val auction = Auction.BusinessAuction(
                                Business(
                                    type = BusinessType.LARGE,
                                    name = card.name,
                                    price = card.price,
                                    profit = card.profit,
                                ),
                                card.price,
                            )
                            if (designV2Enabled.value) auctionPanelToggle(auction)
                            else bottomSheetNavigator.show(AuctionScreen(vm, auction))
                        },
                        title = stringResource(Res.string.auction),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun CardSmallFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.primary).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                SmallBusinessCardFront(CardLink(BoardCardType.SmallBusiness, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                SmallBusinessCardFront(CardLink(BoardCardType.SmallBusiness, 2), vm)
            }
        }
    }
}

@Preview
@Composable
fun CardMediumFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(MaterialTheme.colorScheme.primary).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                MediumBusinessCardFront(CardLink(BoardCardType.MediumBusiness, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                MediumBusinessCardFront(CardLink(BoardCardType.MediumBusiness, 2), vm)
            }
        }
    }
}
