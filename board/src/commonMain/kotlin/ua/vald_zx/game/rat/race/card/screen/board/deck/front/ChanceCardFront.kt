package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.components.OutlinedBasicTextField
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.AuctionScreen
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.design.LocalAuctionPanelToggle
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.card.design.Design

@Composable
fun BoxWithConstraintsScope.ChanceCardFront(
    cardLink: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(cardLink.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(cardLink, locale) as? BoardCard.Chance
    }?.let { chanceCard ->
        when (chanceCard) {
            is BoardCard.Chance.Estate -> {
                EstateCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.Land -> {
                LandCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.RandomJob -> {
                RandomJobCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.Scam -> {
                ScamCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.Shares -> {
                SharesCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.CorruptBusiness -> {
                CorruptBusinessCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.CorruptLand -> {
                CorruptLandCardFront(cardLink, chanceCard, vm)
            }

            is BoardCard.Chance.WheelOfFortune -> {
                WheelOfFortuneCardFront(cardLink, chanceCard, vm)
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.EstateCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.Estate,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val auctionPanelToggle = LocalAuctionPanelToggle.current
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.realEstate) },
            scale = scale,
            stamp = { CardStamp(glyph = "H", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardLink.id) },
        )
        CardDescription(card.description, scale)
        CardFigures(listOf(CardFigure(stringResource(Res.string.price), card.price.formatAmount(), accent = true)), scale)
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
                    enabled = !state.isProgress,
                    onClick = {
                        auctionPanelToggle(
                            Auction.EstateAuction(Estate(name = card.name, price = card.price), card.price)
                        )
                    },
                    title = stringResource(Res.string.auction),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    onClick = { vm.buy(card) },
                    title = stringResource(Res.string.buy),
                    enabled = state.canBuy(card.price),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.LandCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.Land,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val auctionPanelToggle = LocalAuctionPanelToggle.current
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.land) },
            scale = scale,
            stamp = { CardStamp(glyph = "З", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardLink.id) },
        )
        CardDescription(card.description, scale)
        CardFigures(
            listOf(
                CardFigure(stringResource(Res.string.price), card.price.formatAmount(), accent = true),
                CardFigure(stringResource(Res.string.area), stringResource(Res.string.land_area_value, card.area.toString())),
                CardFigure(stringResource(Res.string.priceOfUnit), (card.price / card.area).formatAmount()),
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
                    enabled = !state.isProgress,
                    onClick = {
                        auctionPanelToggle(
                            Auction.LandAuction(Land(name = card.name, area = card.area, price = card.price), card.price)
                        )
                    },
                    title = stringResource(Res.string.auction),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    enabled = state.canBuy(card.price),
                    onClick = { vm.buy(card) },
                    title = stringResource(Res.string.buy),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.RandomJobCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.RandomJob,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.random_job) },
            scale = scale,
            stamp = { CardStamp(glyph = "ВЗ", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardLink.id) },
        )
        CardDescription(card.description, scale)
        CardFigures(listOf(CardFigure(stringResource(Res.string.profit), card.profit.formatAmount(), accent = true)), scale)
        if (state.currentPlayerIsActive) {
            CardActions(scale) {
                EButton(
                    kind = DesignButtonKind.Filled,
                    enabled = !state.isProgress,
                    onClick = { vm.randomJob(card) },
                    title = stringResource(Res.string.ok),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.ScamCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.Scam,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.scam_offer) },
            scale = scale,
            stamp = { CardStamp(glyph = "!", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardLink.id) },
        )
        CardDescription(card.description, scale)
        CardFigures(
            listOf(
                CardFigure(stringResource(Res.string.scam_stake_label), card.price.formatAmount()),
                CardFigure(stringResource(Res.string.scam_promise_label), "+${card.promisedReturnPercentage}%", accent = true),
            ),
            scale,
        )
        if (state.currentPlayerIsActive) {
            CardActions(scale) {
                EButton(
                    kind = DesignButtonKind.Tonal,
                    enabled = !state.isProgress,
                    onClick = { vm.declineScam() },
                    title = stringResource(Res.string.scam_decline),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    enabled = !state.isProgress && state.canBuy(card.price),
                    onClick = { vm.investInScam(card) },
                    title = stringResource(Res.string.scam_invest),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.SharesCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.Shares,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val auctionPanelToggle = LocalAuctionPanelToggle.current
    val availableCount = state.board.sharesCount ?: card.maxCount
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.shares) },
            scale = scale,
            stamp = {
                CardStamp(
                    glyph = state.board.shareTicker(card.sharesType),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                    id = cardLink.id,
                    glyphSize = 13f,
                )
            },
            caption = if (card.name.isNotBlank()) {
                { SharesCaption(scale.unitTS) }
            } else {
                null
            },
        )
        CardDescription(card.description, scale)
        CardFigures(
            listOf(
                CardFigure(stringResource(Res.string.price), card.price.formatAmount(), accent = true),
                CardFigure(
                    stringResource(Res.string.quantity),
                    "${state.board.auction?.quantity ?: state.board.sharesCount ?: card.maxCount}",
                ),
            ),
            scale,
        )
        if (state.currentPlayerIsActive) {
            var count by remember(availableCount) { mutableStateOf(0L) }
            CardActions(scale) {
                DesignTextField(
                    value = if (count <= 0) "" else count.toString(),
                    onValueChange = { input ->
                        val enteredCount = input.filter(Char::isDigit).toLongOrNull() ?: 0
                        if (enteredCount <= availableCount) count = enteredCount
                    },
                    modifier = Modifier.weight(1f),
                    placeholder = stringResource(Res.string.quantity),
                    fieldHeight = scale.unitDp * 34,
                    textStyle = TextStyle(fontSize = scale.unitTS * 10, fontWeight = FontWeight.Bold),
                    contentPadding = PaddingValues(horizontal = scale.unitDp * 8, vertical = scale.unitDp * 4),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                )
                EButton(
                    kind = DesignButtonKind.Filled,
                    onClick = { vm.buyShares(card, count) },
                    enabled = count in 1..availableCount && state.canBuy(card.price * count),
                    title = stringResource(Res.string.buy),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.pass() },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                EButton(
                    enabled = !state.isProgress,
                    onClick = {
                        auctionPanelToggle(
                            Auction.SharesAuction(
                                Shares(type = card.sharesType, count = availableCount, buyPrice = card.price),
                                card.price,
                            )
                        )
                    },
                    title = stringResource(Res.string.auction),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Preview
@Composable
fun ChanceEstateCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 52), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 53), vm)
            }
        }
    }
}

@Preview
@Composable
fun ChanceLandCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 16), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 17), vm)
            }
        }
    }
}

@Preview
@Composable
fun ChanceRandomJobCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.size(300.dp, 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 2), vm)
            }
        }
    }
}

@Preview
@Composable
fun ChanceSharesCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 36), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ChanceCardFront(CardLink(BoardCardType.Chance, 37), vm)
            }
        }
    }
}
