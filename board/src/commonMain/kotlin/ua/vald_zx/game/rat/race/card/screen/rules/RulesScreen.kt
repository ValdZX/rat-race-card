package ua.vald_zx.game.rat.race.card.screen.rules

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.ReadableColumnBox
import ua.vald_zx.game.rat.race.card.design.DesignChip
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.PlaceType

enum class RulesPresentation { Page, Sheet }

class RulesScreen(private val presentation: RulesPresentation = RulesPresentation.Page) : Screen {
    @Composable
    override fun Content() {
        val scroll = rememberScrollState()
        when (presentation) {
            RulesPresentation.Sheet -> ClosableBottomSheetContainer(verticalScrollState = scroll) {
                RulesBody(scroll)
            }

            RulesPresentation.Page -> {
                val navigator = LocalNavigator.currentOrThrow
                ReadableColumnBox(
                    modifier = Modifier
                        .fillMaxSize()
                        .auroraBackdrop(Design.colors)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .verticalScroll(scroll),
                    maxWidth = RULES_MAX_WIDTH,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        NavigationBackButton(onClick = { navigator.pop() })
                        RulesBody(scroll)
                    }
                }
            }
        }
    }
}

internal enum class RulesTopic(val title: StringResource) {
    Goal(Res.string.rules_goal_title),
    Turn(Res.string.rules_turn_title),
    Board(Res.string.rules_board_title),
    Cells(Res.string.rules_cells_title),
    Cards(Res.string.rules_cards_title),
    Money(Res.string.rules_money_title),
    Investments(Res.string.rules_invest_title),
    Market(Res.string.rules_market_title),
    Family(Res.string.rules_family_title),
    Economy(Res.string.rules_economy_title),
    Corruption(Res.string.rules_corruption_title),
    Victory(Res.string.rules_victory_title),
    Players(Res.string.rules_players_title),
}

@Composable
internal fun ColumnScope.RulesBody(scroll: ScrollState) {
    val positions = remember { mutableStateMapOf<RulesTopic, Int>() }
    val scope = rememberCoroutineScope()
    Text(
        text = stringResource(Res.string.rules_title),
        style = Design.type.display,
        color = Design.scaffold.onSurface,
    )
    Text(
        text = stringResource(Res.string.rules_subtitle),
        style = Design.type.body,
        color = Design.scaffold.onSurfaceMuted,
        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
    )
    TopicIndex { topic ->
        positions[topic]?.let { y -> scope.launch { scroll.animateScrollTo(y) } }
    }
    RulesTopic.entries.forEach { topic ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp)
                .onGloballyPositioned { positions[topic] = it.positionInParent().y.toInt() },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(topic.title),
                style = Design.type.title,
                color = Design.scaffold.onSurface,
            )
            TopicContent(topic)
        }
    }
    Spacer(Modifier.height(32.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicIndex(onSelect: (RulesTopic) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RulesTopic.entries.forEach { topic ->
            DesignChip(text = stringResource(topic.title), selected = false) { onSelect(topic) }
        }
    }
}

@Composable
private fun TopicContent(topic: RulesTopic) {
    when (topic) {
        RulesTopic.Goal -> {
            Paragraph(Res.string.rules_goal_body)
            VictoryBadges()
        }

        RulesTopic.Turn -> {
            TurnSteps()
            Paragraph(Res.string.rules_turn_rest)
        }

        RulesTopic.Board -> {
            Paragraph(Res.string.rules_board_body)
            RingsDiagram()
            Paragraph(Res.string.rules_board_exit_body)
        }

        RulesTopic.Cells -> {
            Paragraph(Res.string.rules_cells_body)
            CellLegend()
        }

        RulesTopic.Cards -> {
            DeckLegend()
            Paragraph(Res.string.rules_cards_auction)
        }

        RulesTopic.Money -> {
            CashFlowEquation()
            Paragraph(Res.string.rules_money_payday)
            PaymentOrder()
            Paragraph(Res.string.rules_money_order)
            Paragraph(Res.string.rules_money_bankruptcy)
        }

        RulesTopic.Investments -> {
            CellStrip(PlaceType.Salary, PlaceType.Start)
            Paragraph(Res.string.rules_invest_body)
            RiskCards()
            Paragraph(Res.string.rules_invest_funds)
        }

        RulesTopic.Market -> {
            Paragraph(Res.string.rules_market_body)
            CrashBars()
            Paragraph(Res.string.rules_market_crash)
            Paragraph(Res.string.rules_market_scam)
        }

        RulesTopic.Family -> {
            CellStrip(PlaceType.Love, PlaceType.Child, PlaceType.Divorce)
            Paragraph(Res.string.rules_family_body)
        }

        RulesTopic.Economy -> {
            Paragraph(Res.string.rules_economy_body)
            InflationChart()
            Paragraph(Res.string.rules_economy_effects)
            Paragraph(Res.string.rules_economy_cycles)
        }

        RulesTopic.Corruption -> {
            CellStrip(PlaceType.Deputy, PlaceType.TaxInspection)
            Paragraph(Res.string.rules_corruption_body)
            Paragraph(Res.string.rules_corruption_risk)
        }

        RulesTopic.Victory -> {
            CellStrip(PlaceType.Desire(""))
            Paragraph(Res.string.rules_victory_body)
            Paragraph(Res.string.rules_victory_debrief)
        }

        RulesTopic.Players -> Paragraph(Res.string.rules_players_body)
    }
}

@Composable
private fun Paragraph(text: StringResource) {
    Text(
        text = stringResource(text),
        style = Design.type.body,
        color = Design.scaffold.onSurface,
    )
}

private val RULES_MAX_WIDTH = 760.dp
