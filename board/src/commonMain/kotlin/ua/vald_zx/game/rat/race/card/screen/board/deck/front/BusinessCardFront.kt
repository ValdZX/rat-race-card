package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import ua.vald_zx.game.rat.race.card.resources.initial_investment
import ua.vald_zx.game.rat.race.card.resources.passive_profit
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.board.AuctionScreen
import ua.vald_zx.game.rat.race.card.screen.design.LocalAuctionPanelToggle
import ua.vald_zx.game.rat.race.card.screen.board.cards.bigBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.mediumBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.smallBusinessCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.title
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.card.design.Design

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
        BusinessCardBody(
            title = card.name.ifBlank { card.type.title },
            description = card.description,
            stamp = "МБ",
            stampId = cardLink.id,
            business = Business(type = BusinessType.SMALL, name = card.name, price = card.price, profit = card.profit),
            vm = vm,
        )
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
        BusinessCardBody(
            title = card.name.ifBlank { card.type.title },
            description = card.description,
            stamp = "СБ",
            stampId = null,
            business = Business(type = BusinessType.MEDIUM, name = card.name, price = card.price, profit = card.profit),
            vm = vm,
        )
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
        BusinessCardBody(
            title = card.name.ifBlank { card.type.title },
            description = card.description,
            stamp = "ВБ",
            stampId = null,
            business = Business(type = BusinessType.LARGE, name = card.name, price = card.price, profit = card.profit),
            vm = vm,
        )
    }
}

@Composable
private fun BoxWithConstraintsScope.BusinessCardBody(
    title: String,
    description: String,
    stamp: String,
    stampId: Int?,
    business: Business,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val auctionPanelToggle = LocalAuctionPanelToggle.current
    CardLayout(scale) {
        CardHeader(
            title = title,
            scale = scale,
            stamp = { CardStamp(glyph = stamp, unitTS = scale.unitTS, unitDp = scale.unitDp, id = stampId) },
        )
        CardDescription(description, scale)
        CardFigures(
            listOf(
                CardFigure(stringResource(Res.string.initial_investment), business.price.formatAmount()),
                CardFigure(stringResource(Res.string.passive_profit), "+${business.profit.formatAmount()}", accent = true),
            ),
            scale,
        )
        if (state.currentPlayerIsActive) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.skipCardPurchase() },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    enabled = !state.isProgress,
                    onClick = { auctionPanelToggle(Auction.BusinessAuction(business, business.price)) },
                    title = stringResource(Res.string.auction),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    enabled = state.canBuyBusiness(business.price),
                    onClick = { vm.buyBusiness(business) },
                    title = stringResource(Res.string.buy),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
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
            modifier = Modifier.background(Design.scaffold.accent).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                SmallBusinessCardFront(CardLink(BoardCardType.SmallBusiness, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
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
            modifier = Modifier.background(Design.scaffold.accent).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                MediumBusinessCardFront(CardLink(BoardCardType.MediumBusiness, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                MediumBusinessCardFront(CardLink(BoardCardType.MediumBusiness, 2), vm)
            }
        }
    }
}
