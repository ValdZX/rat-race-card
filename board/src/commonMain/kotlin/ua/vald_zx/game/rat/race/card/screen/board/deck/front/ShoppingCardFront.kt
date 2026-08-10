package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.components.GoldBackground
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.designV2Enabled
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.formatInlineAmounts
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.*
import ua.vald_zx.game.rat.race.card.screen.board.AuctionScreen
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.board.cards.title
import ua.vald_zx.game.rat.race.card.screen.design.LocalAuctionPanelToggle
import ua.vald_zx.game.rat.race.card.shared.Auction
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.shared.PetSpecies
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.card.screen.board.iconResource
import ua.vald_zx.game.rat.race.card.screen.board.label
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal val ShopType.iconResource: DrawableResource
    get() = when (this) {
        ShopType.AUTO -> Res.drawable.asset_car
        ShopType.APARTMENT -> Res.drawable.asset_apartment
        ShopType.HOUSE -> Res.drawable.asset_estate
        ShopType.YACHT -> Res.drawable.asset_yacht
        ShopType.FLY -> Res.drawable.asset_plane
        ShopType.ANIMAL -> Res.drawable.pet_dog
    }

@Composable
internal fun ShopType.label(): String = when (this) {
    ShopType.AUTO -> stringResource(Res.string.car)
    ShopType.APARTMENT -> stringResource(Res.string.apartment)
    ShopType.HOUSE -> stringResource(Res.string.estate)
    ShopType.YACHT -> stringResource(Res.string.yacht)
    ShopType.FLY -> stringResource(Res.string.plane)
    ShopType.ANIMAL -> stringResource(Res.string.pets)
}

@Composable
fun BoxWithConstraintsScope.ShoppingCardFront(
    card: CardLink,
    vm: BoardViewModel,
) {

    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(card.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(card, locale) as? BoardCard.Shopping
    }?.let { card ->
        val density = LocalDensity.current
        val cardWidth = max(maxWidth, 100.dp)
        val unitTS = with(density) { (cardWidth.toPx() / 300).toSp() }
        val unitDp = cardWidth / 300
        val padding = unitDp * 12
        val smallPadding = unitDp * 6
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val auctionPanelToggle = LocalAuctionPanelToggle.current
        Column(modifier = Modifier.padding(padding)) {
            Row {
                Text(
                    text = card.name.ifBlank { card.type.title },
                    modifier = Modifier.weight(1f).padding(end = padding, top = smallPadding),
                    fontSize = unitTS * 14,
                    lineHeight = unitTS * 19,
                    fontWeight = FontWeight.Bold,
                )
                CardStamp(glyph = stringResource(Res.string.vp_short), unitTS = unitTS, unitDp = unitDp, glyphSize = 20f)
            }
            Row(
                modifier = Modifier.padding(top = smallPadding).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(smallPadding),
            ) {
                ShopBadge(card.shopType, card.petSpecies, unitDp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.petSpecies?.label() ?: card.shopType.label(),
                        fontSize = unitTS * 12,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = card.description,
                        fontSize = unitTS * 12,
                        lineHeight = unitTS * 16,
                    )
                }
            }
            Text(
                stringResource(Res.string.full_price),
                fontSize = unitTS * 10,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                card.price.formatAmount(),
                fontSize = unitTS * 12,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Text(
                modifier = Modifier.padding(top = smallPadding),
                text = card.credit.formatInlineAmounts(),
                fontSize = unitTS * 12,
                lineHeight = unitTS * 16,
            )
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
                        onClick = { vm.buy(card) },
                        enabled = state.canBuy(card.price),
                        title = stringResource(Res.string.buy),
                        unitTS = unitTS,
                        unitDp = unitDp,
                    )
                    EButton(
                        enabled = !state.isProgress,
                        onClick = {
                            val auction = Auction.ShoppingAuction(
                                shopType = card.shopType,
                                name = card.name.ifBlank { card.description },
                                price = card.price,
                                firstBid = card.price,
                                petSpecies = card.petSpecies,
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
private fun ShopBadge(shopType: ShopType, species: PetSpecies?, unitDp: Dp) {
    val icon = painterResource(species?.iconResource ?: shopType.iconResource)
    Box(
        modifier = Modifier.size(unitDp * 44),
        contentAlignment = Alignment.Center,
    ) {
        if (designV2Enabled.value) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .matchParentSize()
                    .background(Design.scaffold.brass),
            )
            Icon(
                painter = icon,
                contentDescription = null,
                tint = Design.scaffold.brassInk,
                modifier = Modifier.size(unitDp * 26),
            )
        } else {
            GoldBackground(modifier = Modifier.clip(CircleShape).matchParentSize())
            Icon(
                painter = icon,
                contentDescription = null,
                tint = Color(0xFF33240A),
                modifier = Modifier.size(unitDp * 26),
            )
        }
    }
}

@Preview
@Composable
fun CardShoppingFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ShoppingCardFront(CardLink(BoardCardType.Shopping, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ShoppingCardFront(CardLink(BoardCardType.Shopping, 2), vm)
            }
        }
    }
}
