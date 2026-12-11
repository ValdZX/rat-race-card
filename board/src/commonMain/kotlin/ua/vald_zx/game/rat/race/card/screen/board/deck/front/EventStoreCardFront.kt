package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.components.OutlinedBasicTextField
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.formatInlineAmounts
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.board.EstateSelectScreen
import ua.vald_zx.game.rat.race.card.screen.board.SellLandScreen
import ua.vald_zx.game.rat.race.card.screen.board.cards.eventStoreCards
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BusinessType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.shared.shareTicker
import ua.vald_zx.game.rat.race.card.shared.isCorruptLand
import ua.vald_zx.game.rat.race.card.design.Design

@Composable
fun BoxWithConstraintsScope.EventStoreCardFront(
    cardLink: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(cardLink.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(cardLink, locale) as? BoardCard.EventStore
    }?.let { eventCard ->
        when (eventCard) {
            is BoardCard.EventStore.Estate -> {
                EstateCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.Land -> {
                LandCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.Shares -> {
                SharesCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.BusinessExtending -> {
                BusinessExtendingCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.Reelection -> {
                ReelectionCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.Announcement -> {
                AnnouncementCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.MarketCrash -> {
                MarketCrashCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.CorruptBusiness -> {
                CorruptBusinessSaleCardFront(cardLink, eventCard, vm)
            }

            is BoardCard.EventStore.CorruptLand -> {
                CorruptLandSaleCardFront(cardLink, eventCard, vm)
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.EstateCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.Estate,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val currentPlayerNotProcessed = !state.board.processedPlayerIds.contains(state.player.id)
    val canSell = state.player.estateList.isNotEmpty()
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.realEstate) },
            scale = scale,
            stamp = { CardStamp(glyph = "H", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardLink.id) },
        )
        CardDescription(card.description.formatInlineAmounts(), scale)
        CardFigures(listOf(CardFigure(stringResource(Res.string.price), card.price.formatAmount(), accent = true)), scale)
        if (state.board.takenCard != null && currentPlayerNotProcessed && (canSell || state.currentPlayerIsActive)) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.passEstate() },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                if (canSell) {
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress,
                        onClick = { bottomSheetNavigator.show(EstateSelectScreen(vm, card.price)) },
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
private fun BoxWithConstraintsScope.LandCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.Land,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val currentPlayerNotProcessed = !state.board.processedPlayerIds.contains(state.player.id)
    val canSell = state.player.landList.any { !state.board.isCorruptLand(it) }
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.land) },
            scale = scale,
            stamp = {
                CardStamp(
                    glyph = stringResource(Res.string.land_short),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                    id = cardLink.id,
                )
            },
        )
        CardDescription(card.description.formatInlineAmounts(), scale)
        CardFigures(listOf(CardFigure(stringResource(Res.string.priceOfUnit), card.price.formatAmount(), accent = true)), scale)
        if (currentPlayerNotProcessed && (canSell || state.currentPlayerIsActive)) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.passLand() },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
                if (canSell) {
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress,
                        onClick = { bottomSheetNavigator.show(SellLandScreen(vm, card.price)) },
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
private fun BoxWithConstraintsScope.SharesCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.Shares,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val currentPlayerNotProcessed = !state.board.processedPlayerIds.contains(state.player.id)
    val ownedCount = state.player.sharesList.filter { it.type == card.sharesType }.sumOf { it.count }
    val ownsShares = state.player.sharesList.any { it.type == card.sharesType }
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
                    glyphSize = 15f,
                )
            },
            caption = if (card.name.isNotBlank()) {
                { SharesCaption(scale.unitTS) }
            } else {
                null
            },
        )
        CardDescription(card.description.formatInlineAmounts(), scale)
        CardFigures(
            buildList {
                add(CardFigure(stringResource(Res.string.price), card.price.formatAmount(), accent = true))
                if (ownsShares) add(CardFigure(stringResource(Res.string.quantity), ownedCount.toString()))
            },
            scale,
        )
        if (card.forcedSale) {
            CardChip(stringResource(Res.string.forced_share_sale), scale, Design.semantic.negative.edge)
        }
        if (ownsShares && currentPlayerNotProcessed) {
            if (card.forcedSale) {
                CardActions(scale) {
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress,
                        onClick = { vm.sellShares(card, ownedCount) },
                        title = stringResource(Res.string.sell_all_shares),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                }
            } else {
                var count by remember { mutableStateOf(0L) }
                CardActions(scale) {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = { vm.passShares(card.sharesType) },
                        title = stringResource(Res.string.close),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                    DesignTextField(
                        value = if (count <= 0) "" else count.toString(),
                        onValueChange = { input ->
                            val enteredCount = input.filter(Char::isDigit).toLongOrNull() ?: 0
                            if (enteredCount <= ownedCount) count = enteredCount
                        },
                        modifier = Modifier.weight(1f),
                        placeholder = stringResource(Res.string.in_stock, ownedCount.toString()),
                        fieldHeight = scale.unitDp * 34,
                        textStyle = TextStyle(fontSize = scale.unitTS * 10, fontWeight = FontWeight.Bold),
                        contentPadding = PaddingValues(horizontal = scale.unitDp * 8, vertical = scale.unitDp * 4),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    )
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress && count > 0,
                        onClick = { vm.sellShares(card, count) },
                        title = stringResource(Res.string.sell),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                }
            }
        } else if (state.currentPlayerIsActive && currentPlayerNotProcessed) {
            CardActions(scale) {
                EButton(
                    enabled = !state.isProgress,
                    onClick = { vm.passShares(card.sharesType) },
                    title = stringResource(Res.string.close),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.BusinessExtendingCardFront(
    cardLink: CardLink,
    card: BoardCard.EventStore.BusinessExtending,
    vm: BoardViewModel
) {
    val state by vm.uiState.collectAsState()
    val scale = rememberCardScale()
    val randomSmallBusiness = remember { state.player.businesses.filter { it.type == BusinessType.SMALL }.randomOrNull() }
    val extendable = state.currentPlayerIsActive && randomSmallBusiness != null
    CardLayout(scale) {
        CardHeader(
            title = card.name.ifBlank { stringResource(Res.string.business_expansion) },
            scale = scale,
            stamp = {
                CardStamp(
                    glyph = stringResource(Res.string.business_expansion_short),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                    id = cardLink.id,
                    glyphSize = 15f,
                )
            },
        )
        CardDescription(card.description.formatInlineAmounts(), scale)
        CardNote(
            if (extendable) {
                stringResource(Res.string.business_profit_increased_to, randomSmallBusiness.name)
            } else {
                stringResource(Res.string.business_profit_increased)
            },
            scale,
        )
        CardFigures(listOf(CardFigure(stringResource(Res.string.profit), "+${card.profit.formatAmount()}", accent = true)), scale)
        if (state.currentPlayerIsActive) {
            CardActions(scale) {
                if (extendable) {
                    EButton(
                        kind = DesignButtonKind.Filled,
                        enabled = !state.isProgress,
                        onClick = { vm.extendBusiness(randomSmallBusiness, card) },
                        title = stringResource(Res.string.great),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                } else {
                    EButton(
                        enabled = !state.isProgress,
                        onClick = { vm.pass() },
                        title = stringResource(Res.string.close),
                        unitTS = scale.unitTS,
                        unitDp = scale.unitDp,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun EventEstateCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 27), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 28), vm)
            }
        }
    }
}

@Preview
@Composable
fun EventLandCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 19), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 20), vm)
            }
        }
    }
}

@Preview
@Composable
fun EventSharesCardFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 2), vm)
            }
        }
    }
}

@Preview
@Composable
fun EventBusinessExtendingPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 31), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).heightIn(min = 200.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                EventStoreCardFront(CardLink(BoardCardType.EventStore, 32), vm)
            }
        }
    }
}
