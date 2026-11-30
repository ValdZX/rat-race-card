package ua.vald_zx.game.rat.race.card.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind

@Composable
fun EButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    kind: DesignButtonKind = DesignButtonKind.Tonal,
    unitTS: TextUnit,
    unitDp: Dp,
) {
    DesignEButton(title, onClick, modifier, enabled, kind, unitTS, unitDp)
}
