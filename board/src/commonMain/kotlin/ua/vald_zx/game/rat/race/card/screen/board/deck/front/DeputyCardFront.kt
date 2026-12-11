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
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.splitDecimal
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.formatInlineAmounts

@Composable
fun BoxWithConstraintsScope.DeputyCardFront(
    card: CardLink,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val locale = Locale.current.language
    val scale = rememberCardScale()
    val deputy = state.board.cardOf(card, locale) as? BoardCard.Deputy
    CardLayout(scale) {
        CardHeader(
            title = deputy?.name.orEmpty().ifBlank { stringResource(Res.string.deputies) },
            scale = scale,
            stamp = {
                CardStamp(
                    glyph = stringResource(Res.string.deputy_short),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                    id = card.id,
                )
            },
        )
        CardDescription(
            text = if (deputy?.corrupt == true) {
                stringResource(Res.string.deputy_bought)
            } else {
                deputy?.description.orEmpty().formatInlineAmounts()
            },
            scale = scale,
        )
        CardCallout(stringResource(Res.string.deputies_owned, state.player.deputies), scale)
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
                    enabled = state.canBuy(state.player.config.deputyCardPrice),
                    onClick = { vm.buyDeputy() },
                    title = stringResource(
                        Res.string.deputy_buy_more,
                        state.player.config.deputyCardPrice.formatAmount(),
                    ),
                    unitTS = scale.unitTS,
                    unitDp = scale.unitDp,
                )
            }
        }
    }
}
