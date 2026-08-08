package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignSectionTitle
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.formatSigned
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.Estate

class EstateSelectScreen(private val vm: BoardViewModel, private val price: Long) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val estates = state.player.estateList
        val selected = remember(estates) { estates.toMutableStateList() }
        ClosableBottomSheetContainer {
            DesignSectionTitle(stringResource(Res.string.estate_sale))
            Text(
                text = stringResource(Res.string.market_pays_for_one, price.formatAmount()),
                style = Design.type.body,
                color = Design.scaffold.onSurfaceMuted,
            )
            estates.forEach { estate ->
                EstateSaleRow(
                    estate = estate,
                    price = price,
                    checked = estate in selected,
                    onToggle = { if (estate in selected) selected.remove(estate) else selected.add(estate) },
                )
            }
            Text(
                text = stringResource(Res.string.profit) + ": " + (price * selected.size).formatAmount(),
                style = Design.type.amountMd,
                color = Design.semantic.positive.edge,
                modifier = Modifier.padding(top = 4.dp),
            )
            DesignButton(
                text = stringResource(Res.string.sell),
                kind = DesignButtonKind.Brass,
                enabled = selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().testTag("estate-sell"),
                height = 52.dp,
            ) {
                vm.sellEstates(selected.toList(), price)
                bottomSheetNavigator.hide()
            }
        }
    }
}

@Composable
private fun EstateSaleRow(
    estate: Estate,
    price: Long,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = Design.colors
    val accent = if (checked) colors.scaffold.brass else colors.scaffold.outline
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(colors.scaffold.surface2)
            .border(if (checked) 2.dp else 1.dp, accent, DesignShapes.md)
            .clickableSingle(role = Role.Checkbox, onClick = onToggle)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(14.dp)
                .clip(DesignShapes.full)
                .background(if (checked) colors.scaffold.brass else colors.scaffold.surface1)
                .border(1.dp, colors.scaffold.outlineStrong, DesignShapes.full)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = estate.name,
                style = Design.type.subtitle,
                color = colors.scaffold.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.purchase_price) + ": " + estate.price.formatAmount(),
                style = Design.type.monoMeta,
                color = colors.scaffold.onSurfaceMuted,
            )
        }
        val profit = price - estate.price
        Text(
            text = profit.formatSigned(),
            style = Design.type.amountMd,
            color = if (profit >= 0) Design.semantic.positive.edge else Design.semantic.negative.edge,
            maxLines = 1,
            softWrap = false,
        )
    }
}
