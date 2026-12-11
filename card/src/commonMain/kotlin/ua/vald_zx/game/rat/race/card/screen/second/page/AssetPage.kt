package ua.vald_zx.game.rat.race.card.screen.second.page

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignBadge
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignCard
import ua.vald_zx.game.rat.race.card.design.DesignEmptyState

@Composable
fun AssetPage(
    isEmpty: Boolean,
    emptyIcon: ImageVector,
    emptyText: String,
    actions: @Composable RowScope.() -> Unit,
    content: LazyGridScope.() -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(ASSET_CARD_MIN_WIDTH),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (isEmpty) {
                item(span = { GridItemSpan(maxLineSpan) }) { DesignEmptyState(icon = emptyIcon, text = emptyText) }
            } else {
                content()
            }
        }
        Row(
            modifier = Modifier.widthIn(max = ACTION_BAR_MAX_WIDTH).fillMaxWidth().align(Alignment.CenterHorizontally).padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
fun AssetCard(
    title: String,
    tone: Color,
    modifier: Modifier = Modifier,
    badge: String? = null,
    alarmed: Boolean = false,
    onClick: (() -> Unit)? = null,
    metrics: @Composable RowScope.() -> Unit,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    DesignCard(
        modifier = modifier.fillMaxWidth(),
        tone = if (alarmed) Design.semantic.negative.edge else tone,
        outline = if (alarmed) Design.semantic.negative.edge else null,
        onClick = onClick,
    ) {
        if (badge != null) {
            DesignBadge(text = badge, tone = tone)
        }
        Text(
            text = title,
            style = Design.type.subtitle,
            color = Design.scaffold.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
            content = metrics,
        )
        if (actions != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions,
            )
        }
    }
}

@Composable
fun AssetCardAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    DesignButton(
        text = text,
        kind = DesignButtonKind.Tonal,
        height = 40.dp,
        padding = 16.dp,
        modifier = modifier,
        onClick = onClick,
    )
}

private val ASSET_CARD_MIN_WIDTH = 300.dp
private val ACTION_BAR_MAX_WIDTH = 560.dp
