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
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.expenses
import ua.vald_zx.game.rat.race.card.resources.not_for_me
import ua.vald_zx.game.rat.race.card.resources.pay
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.screen.board.cards.expensesCards
import ua.vald_zx.game.rat.race.card.screen.board.cards.needPayExpenses
import ua.vald_zx.game.rat.race.card.screen.board.visualize.getLocal
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.splitDecimal
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.formatInlineAmounts
import ua.vald_zx.game.rat.race.card.design.Design

@Composable
fun BoxWithConstraintsScope.ExpensesCardFront(
    card: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    remember(card.id, state.board.generatedCards, state.board.generatedTexts, locale) {
        state.board.cardOf(card, locale) as? BoardCard.Expenses
    }?.let { card ->
        val scale = rememberCardScale()
        CardLayout(scale) {
            CardHeader(
                title = card.name,
                scale = scale,
                stamp = { CardStamp(glyph = "НВ", unitTS = scale.unitTS, unitDp = scale.unitDp) },
                caption = if (card.name.isBlank()) {
                    { CardDescription(card.description.formatInlineAmounts(), scale) }
                } else {
                    null
                },
            )
            if (card.name.isNotBlank()) CardDescription(card.description.formatInlineAmounts(), scale)
            CardFigures(
                listOf(
                    CardFigure(
                        stringResource(Res.string.expenses),
                        card.priceTitle.ifBlank { card.price.formatAmount() }.formatInlineAmounts(),
                        accent = true,
                    )
                ),
                scale,
            )
            CardNote(card.payer.getLocal(), scale)
            if (state.currentPlayerIsActive) {
                CardActions(scale) {
                    if (state.player.needPayExpenses(card)) {
                        EButton(
                            kind = DesignButtonKind.Filled,
                            enabled = !state.isProgress,
                            onClick = { vm.sideExpenses(card) },
                            title = stringResource(Res.string.pay),
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                    } else {
                        EButton(
                            enabled = !state.isProgress,
                            onClick = { vm.skipExpenses() },
                            title = stringResource(Res.string.not_for_me),
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun CardExpensesFrontPreview() {
    InitPreviewWithVm { vm ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.background(Color.White).padding(16.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ExpensesCardFront(CardLink(BoardCardType.Expenses, 1), vm)
            }
            BoxWithConstraints(
                modifier = Modifier.width(300.dp).clip(RoundedCornerShape(16.dp))
                    .background(Design.scaffold.background)
            ) {
                ExpensesCardFront(CardLink(BoardCardType.Expenses, 2), vm)
            }
        }
    }
}
