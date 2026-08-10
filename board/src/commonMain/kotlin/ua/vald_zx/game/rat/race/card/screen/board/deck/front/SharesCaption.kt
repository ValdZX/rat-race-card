package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.designV2Enabled
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.shares

@Composable
internal fun SharesCaption(unitTS: TextUnit) {
    Text(
        text = stringResource(Res.string.shares).uppercase(),
        fontSize = unitTS * 9,
        lineHeight = unitTS * 12,
        fontWeight = FontWeight.Medium,
        color = if (designV2Enabled.value) {
            Design.scaffold.onSurfaceMuted
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}
