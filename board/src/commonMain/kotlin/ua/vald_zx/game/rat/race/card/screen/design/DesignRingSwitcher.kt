package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.accentBrush
import ua.vald_zx.game.rat.race.card.design.levelSheet
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.ring_inner_short
import ua.vald_zx.game.rat.race.card.resources.ring_outer_short
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.TrackId

internal const val ringSwitcherTag = "ring-switcher"

@Composable
internal fun RingSwitcher(
    tracks: List<TrackId>,
    viewed: TrackId,
    playerTrack: TrackId,
    playerColor: Color,
    modifier: Modifier = Modifier,
    onSelect: (TrackId) -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .testTag(ringSwitcherTag)
            .height(40.dp)
            .levelSheet(colors, DesignShapes.full)
            .clip(DesignShapes.full)
            .background(colors.scaffold.surface1)
            .border(1.dp, colors.scaffold.outlineStrong, DesignShapes.full)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        tracks.forEach { track ->
            RingOption(
                label = track.shortLabel(),
                selected = track == viewed,
                playerHere = track == playerTrack,
                playerColor = playerColor,
                onClick = {
                    playUiTap()
                    onSelect(track)
                },
            )
        }
    }
}

@Composable
private fun RingOption(
    label: String,
    selected: Boolean,
    playerHere: Boolean,
    playerColor: Color,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val textColor by animateColorAsState(
        if (selected) colors.scaffold.onAccent else colors.scaffold.onSurfaceMuted,
        label = "RingOptionText",
    )
    Row(
        modifier = Modifier
            .clip(DesignShapes.full)
            .then(if (selected) Modifier.background(colors.accentBrush) else Modifier)
            .semantics { this.selected = selected }
            .clickableSingle(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (playerHere) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(DesignShapes.full)
                    .background(playerColor)
                    .border(1.dp, colors.scaffold.surface1, DesignShapes.full)
            )
        }
        Text(text = label, style = Design.type.micro, color = textColor, maxLines = 1)
    }
}

@Composable
private fun TrackId.shortLabel(): String = when (this) {
    CoreTrackIds.Inner -> stringResource(Res.string.ring_inner_short)
    CoreTrackIds.Outer -> stringResource(Res.string.ring_outer_short)
    else -> value
}
