package ua.vald_zx.game.rat.race.card.screen.rules

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.*
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.sectorName
import ua.vald_zx.game.rat.race.card.screen.design.*
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.ShareSectors
import kotlin.math.pow
import kotlin.math.roundToInt

private val tileSize = 44.dp
private val panelPadding = 12.dp

@Composable
private fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignShapes.lg)
            .background(Design.scaffold.surface2)
            .border(1.dp, Design.scaffold.outline, DesignShapes.lg)
            .padding(panelPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
internal fun RulesCaption(text: StringResource) {
    Text(
        text = stringResource(text),
        style = Design.type.label,
        color = Design.scaffold.onSurfaceMuted,
    )
}

@Composable
private fun IconTile(icon: ImageVector, tone: SemanticTone, size: Dp = tileSize) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(DesignShapes.sm)
            .background(tone.fill)
            .border(1.dp, tone.edge, DesignShapes.sm),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Design.scaffold.onFill,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

@Composable
internal fun VictoryBadges() {
    val cells = Design.boardCells
    Panel {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(Images.Fly, cells.card.anchor, Res.string.rules_goal_plane),
                Triple(Images.Estate, cells.asset.anchor, Res.string.rules_goal_house),
                Triple(Images.Stars, cells.life.anchor, Res.string.rules_goal_dream),
                Triple(Images.Salary, cells.service.anchor, Res.string.rules_goal_balance),
            ).forEach { (icon, tone, label) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconTile(icon, tone, size = 52.dp)
                    Text(
                        text = stringResource(label),
                        style = Design.type.label,
                        color = Design.scaffold.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        RulesCaption(Res.string.rules_sample_caption)
    }
}

@Composable
internal fun TurnSteps() {
    Panel {
        listOf(
            Res.string.rules_turn_step_roll,
            Res.string.rules_turn_step_move,
            Res.string.rules_turn_step_land,
            Res.string.rules_turn_step_decide,
            Res.string.rules_turn_step_pass,
        ).forEachIndexed { index, step ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (index == 0) {
                    IconTile(Images.Dice, Design.boardCells.service.anchor, size = 32.dp)
                } else {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Design.scaffold.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = Design.type.subtitle,
                            color = Design.scaffold.onAccent,
                        )
                    }
                }
                Text(
                    text = stringResource(step),
                    style = Design.type.body,
                    color = Design.scaffold.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun RingsDiagram() {
    val outer = Design.scaffold.brass
    val inner = Design.scaffold.accent
    val ink = Design.scaffold.onSurface
    val band = 16.dp
    val gap = 30.dp
    Panel {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.7f)) {
            Canvas(Modifier.matchParentSize()) {
                val bandPx = band.toPx()
                val gapPx = gap.toPx()
                drawTrackBand(outer, inset = bandPx / 2, width = bandPx, cell = 9.dp.toPx())
                drawTrackBand(inner, inset = bandPx * 1.5f + gapPx, width = bandPx, cell = 7.dp.toPx())
                val y = size.height / 2
                val from = size.width - (bandPx * 2 + gapPx)
                val to = size.width - bandPx - 4.dp.toPx()
                drawExitArrow(ink, Offset(from, y), Offset(to, y))
            }
            Icon(
                imageVector = Images.Rat,
                contentDescription = null,
                tint = inner,
                modifier = Modifier.align(Alignment.Center).size(40.dp),
            )
            Text(
                text = stringResource(Res.string.rules_board_exit),
                style = Design.type.label,
                color = ink,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = band * 2 + gap + 6.dp, bottom = 26.dp),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendSwatch(inner, Res.string.rules_board_inner)
            LegendSwatch(outer, Res.string.rules_board_outer)
        }
    }
}

private fun DrawScope.drawTrackBand(color: Color, inset: Float, width: Float, cell: Float) {
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(width),
        style = Stroke(
            width = width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell, 2.dp.toPx())),
        ),
    )
}

private fun DrawScope.drawExitArrow(color: Color, from: Offset, to: Offset) {
    val stroke = 3.dp.toPx()
    val head = 8.dp.toPx()
    drawLine(color, from, to, strokeWidth = stroke, cap = StrokeCap.Round)
    val path = Path().apply {
        moveTo(to.x, to.y)
        lineTo(to.x - head, to.y - head * 0.7f)
        lineTo(to.x - head, to.y + head * 0.7f)
        close()
    }
    drawPath(path, color)
}

@Composable
private fun LegendSwatch(color: Color, label: StringResource) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(DesignShapes.full).background(color))
        Text(
            text = stringResource(label),
            style = Design.type.label,
            color = Design.scaffold.onSurface,
        )
    }
}

private val cellFamiliesInOrder = listOf(
    CellFamily.Service to Res.string.rules_family_service,
    CellFamily.Card to Res.string.rules_family_card,
    CellFamily.Asset to Res.string.rules_family_asset,
    CellFamily.Loss to Res.string.rules_family_loss,
    CellFamily.Life to Res.string.rules_family_life,
)

private val legendCells = listOf(
    PlaceType.Salary, PlaceType.Start, PlaceType.TaxInspection, PlaceType.Rest,
    PlaceType.Chance, PlaceType.Store, PlaceType.Shopping, PlaceType.Deputy,
    PlaceType.Business, PlaceType.BigBusiness,
    PlaceType.Bankruptcy, PlaceType.Expenses, PlaceType.Divorce,
    PlaceType.Desire(""), PlaceType.Child, PlaceType.Love, PlaceType.Resignation,
)

@Composable
private fun PlaceType.rulesTitle(): String =
    if (this == PlaceType.BigBusiness) stringResource(Res.string.big_business) else shortLabel()

private fun PlaceType.rulesDescription(): StringResource = when (this) {
    PlaceType.Salary -> Res.string.rules_cell_salary
    PlaceType.Start -> Res.string.rules_cell_start
    PlaceType.Rest -> Res.string.rules_cell_rest
    PlaceType.TaxInspection -> Res.string.rules_cell_tax
    PlaceType.Chance -> Res.string.rules_cell_chance
    PlaceType.Store -> Res.string.rules_cell_store
    PlaceType.Shopping -> Res.string.rules_cell_shopping
    PlaceType.Deputy -> Res.string.rules_cell_deputy
    PlaceType.Business -> Res.string.rules_cell_business
    PlaceType.BigBusiness -> Res.string.rules_cell_big_business
    PlaceType.Expenses -> Res.string.rules_cell_expenses
    PlaceType.Bankruptcy -> Res.string.rules_cell_bankruptcy
    PlaceType.Divorce -> Res.string.rules_cell_divorce
    PlaceType.Child -> Res.string.rules_cell_child
    PlaceType.Love -> Res.string.rules_cell_love
    PlaceType.Resignation -> Res.string.rules_cell_resignation
    is PlaceType.Desire -> Res.string.rules_cell_desire
    is PlaceType.Custom -> Res.string.rules_cell_chance
}

@Composable
internal fun CellLegend() {
    cellFamiliesInOrder.forEach { (family, title) ->
        Panel {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(width = 18.dp, height = 6.dp)
                        .clip(DesignShapes.full)
                        .background(Design.boardCells.of(family).anchor.fill)
                )
                Text(
                    text = stringResource(title),
                    style = Design.type.micro,
                    color = Design.scaffold.onSurfaceMuted,
                )
            }
            legendCells
                .filter { it.family == family }
                .forEach { type -> CellRow(type) }
        }
    }
}

@Composable
private fun CellRow(type: PlaceType) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(tileSize)) {
            DesignPlaceCell(type = type, label = type.rulesTitle(), modifier = Modifier.fillMaxSize())
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = type.rulesTitle(),
                style = Design.type.subtitle,
                color = Design.scaffold.onSurface,
            )
            Text(
                text = stringResource(type.rulesDescription()),
                style = Design.type.body,
                color = Design.scaffold.onSurfaceMuted,
            )
        }
    }
}

@Composable
internal fun CellStrip(vararg types: PlaceType) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        types.forEach { type ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(Modifier.size(tileSize)) {
                    DesignPlaceCell(type = type, label = type.rulesTitle(), modifier = Modifier.fillMaxSize())
                }
                Text(
                    text = type.rulesTitle(),
                    style = Design.type.label,
                    color = Design.scaffold.onSurfaceMuted,
                )
            }
        }
    }
}

private val decksInOrder = listOf(
    BoardCardType.SmallBusiness to Res.string.rules_deck_small,
    BoardCardType.MediumBusiness to Res.string.rules_deck_medium,
    BoardCardType.BigBusiness to Res.string.rules_deck_big,
    BoardCardType.Chance to Res.string.rules_deck_chance,
    BoardCardType.EventStore to Res.string.rules_deck_store,
    BoardCardType.Shopping to Res.string.rules_deck_shopping,
    BoardCardType.Expenses to Res.string.rules_deck_expenses,
    BoardCardType.Deputy to Res.string.rules_deck_deputy,
)

@Composable
internal fun DeckLegend() {
    Panel {
        decksInOrder.forEach { (type, description) ->
            val tone = type.tone()
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 48.dp)
                        .clip(DesignShapes.sm)
                        .background(tone.fill)
                        .border(1.5.dp, tone.edge, DesignShapes.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = type.icon(),
                        contentDescription = null,
                        tint = Design.scaffold.onFill,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = type.shortLabel(),
                        style = Design.type.subtitle,
                        color = Design.scaffold.onSurface,
                    )
                    Text(
                        text = stringResource(description),
                        style = Design.type.body,
                        color = Design.scaffold.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
internal fun CashFlowEquation() {
    val semantic = Design.semantic
    Panel {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ValueBlock(Res.string.rules_money_income, "4 900", semantic.positive, Modifier.weight(1f))
            Operator("−")
            ValueBlock(Res.string.rules_money_expenses, "3 100", semantic.negative, Modifier.weight(1f))
            Operator("=")
            ValueBlock(Res.string.rules_money_cashflow, "+1 800", semantic.cash, Modifier.weight(1f))
        }
        RulesCaption(Res.string.rules_sample_caption)
    }
}

@Composable
private fun ValueBlock(label: StringResource, amount: String, tone: SemanticTone, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(DesignShapes.md)
            .background(tone.fill)
            .border(1.dp, tone.edge, DesignShapes.md)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(label),
            style = Design.type.label,
            color = Design.scaffold.onFill,
            maxLines = 1,
        )
        Text(
            text = amount,
            style = Design.type.amountMd,
            color = Design.scaffold.onFill,
            maxLines = 1,
        )
    }
}

@Composable
private fun Operator(symbol: String) {
    Text(text = symbol, style = Design.type.title, color = Design.scaffold.onSurfaceMuted)
}

@Composable
internal fun PaymentOrder() {
    val semantic = Design.semantic
    Panel {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(Images.Salary, Res.string.rules_money_cash, semantic.cash),
                Triple(Images.Deposit, Res.string.rules_money_deposit, semantic.positive),
                Triple(Images.Stars, Res.string.rules_money_funds, semantic.funds),
                Triple(Images.Repay, Res.string.rules_money_loan, semantic.negative),
            ).forEachIndexed { index, (icon, label, tone) ->
                if (index > 0) Operator("›")
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconTile(icon, tone, size = 40.dp)
                    Text(
                        text = stringResource(label),
                        style = Design.type.label,
                        color = Design.scaffold.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun RiskCards() {
    val semantic = Design.semantic
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            RiskCard(Res.string.rules_invest_high, "×6", Res.string.rules_invest_high_rule, semantic.negative),
            RiskCard(Res.string.rules_invest_medium, "×2", Res.string.rules_invest_medium_rule, semantic.chance),
            RiskCard(Res.string.rules_invest_low, "5–20%", Res.string.rules_invest_low_rule, semantic.positive),
        ).forEach { card ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(DesignShapes.md)
                    .background(Design.scaffold.surface2)
                    .border(1.5.dp, card.tone.edge, DesignShapes.md)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(card.title), style = Design.type.micro, color = card.tone.edge)
                Text(card.payout, style = Design.type.amountLg, color = Design.scaffold.onSurface, maxLines = 1)
                Text(stringResource(card.rule), style = Design.type.label, color = Design.scaffold.onSurfaceMuted)
            }
        }
    }
}

private class RiskCard(
    val title: StringResource,
    val payout: String,
    val rule: StringResource,
    val tone: SemanticTone,
)

private const val CRASH_STRUCK_PERCENT = 40
private const val CRASH_MARKET_PERCENT = 10

@Composable
internal fun CrashBars() {
    val struck = ShareSectors.TECH
    Panel {
        ShareSectors.all.forEach { sector ->
            val drop = if (sector == struck) CRASH_STRUCK_PERCENT else CRASH_MARKET_PERCENT
            val color = if (sector == struck) Design.semantic.negative.edge else Design.scaffold.outlineStrong
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sectorName(sector),
                    style = Design.type.label,
                    color = Design.scaffold.onSurface,
                    maxLines = 1,
                    modifier = Modifier.width(132.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(DesignShapes.full)
                        .background(Design.scaffold.surface4),
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((100 - drop) / 100f)
                            .clip(DesignShapes.full)
                            .background(color)
                    )
                }
                Text(
                    text = "−$drop%",
                    style = Design.type.label,
                    color = color,
                    modifier = Modifier.width(40.dp),
                    textAlign = TextAlign.End,
                )
            }
        }
        RulesCaption(Res.string.rules_sample_caption)
    }
}

private const val SAMPLE_INFLATION_PERCENT = 5.0
private const val SAMPLE_SALARY_SHARE = 0.5
private const val SAMPLE_LAPS = 10

internal fun inflationSeries(ratePercent: Double, laps: Int): List<Double> =
    (0..laps).map { lap -> 100 * (1 + ratePercent / 100).pow(lap) }

@Composable
internal fun InflationChart() {
    val prices = inflationSeries(SAMPLE_INFLATION_PERCENT, SAMPLE_LAPS)
    val salary = inflationSeries(SAMPLE_INFLATION_PERCENT * SAMPLE_SALARY_SHARE, SAMPLE_LAPS)
    val priceColor = Design.semantic.negative.edge
    val salaryColor = Design.scaffold.accent
    val grid = Design.scaffold.outline
    Panel {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val top = prices.max() * 1.05
            val bottom = 95.0
            fun point(index: Int, value: Double) = Offset(
                x = size.width * index / SAMPLE_LAPS,
                y = (size.height * (1 - (value - bottom) / (top - bottom))).toFloat(),
            )
            drawLine(grid, point(0, 100.0), point(SAMPLE_LAPS, 100.0), strokeWidth = 1.dp.toPx())
            listOf(prices to priceColor, salary to salaryColor).forEach { (series, color) ->
                val path = Path()
                series.forEachIndexed { index, value ->
                    val p = point(index, value)
                    if (index == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                }
                drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color, radius = 4.dp.toPx(), center = point(SAMPLE_LAPS, series.last()))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendValue(priceColor, stringResource(Res.string.rules_economy_prices), prices.last())
            LegendValue(salaryColor, stringResource(Res.string.rules_economy_salary), salary.last())
            Text(
                text = stringResource(Res.string.rules_economy_rounds),
                style = Design.type.label,
                color = Design.scaffold.onSurfaceMuted,
            )
        }
        RulesCaption(Res.string.rules_sample_caption)
    }
}

@Composable
private fun LegendValue(color: Color, label: String, value: Double) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(DesignShapes.full).background(color))
        Text(
            text = "$label ${value.roundToInt()}%",
            style = Design.type.label,
            color = Design.scaffold.onSurface,
        )
    }
}
