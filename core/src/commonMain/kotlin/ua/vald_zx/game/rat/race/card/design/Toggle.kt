package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.clickableSingle

@Composable
fun DesignToggleRow(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(colors.surfaceSheen)
            .then(
                if (checked) Modifier.border(1.dp, colors.scaffold.accent.copy(alpha = 0.55f), DesignShapes.md)
                else Modifier.hairline(colors, DesignShapes.md)
            )
            .clickableSingle { onCheckedChange(!checked) }
            .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = Design.type.body,
            color = if (checked) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.scaffold.onAccent,
                checkedTrackColor = colors.scaffold.accent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = colors.scaffold.onSurfaceMuted,
                uncheckedTrackColor = colors.trackSurface,
                uncheckedBorderColor = colors.scaffold.outline,
            ),
        )
    }
}
