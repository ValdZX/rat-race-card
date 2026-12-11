package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import com.composables.core.BottomSheetState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.ConditionMark
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Deposit
import ua.vald_zx.game.rat.race.card.resource.images.Repay
import ua.vald_zx.game.rat.race.card.resource.images.Settings
import org.jetbrains.compose.resources.painterResource
import androidx.compose.foundation.verticalScroll
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.*
import ua.vald_zx.game.rat.race.card.screen.board.page.*
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.card.splitDecimal
import androidx.compose.ui.text.intl.Locale
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.screen.rules.RulesScreen
import ua.vald_zx.game.rat.race.card.screen.rules.RulesPresentation
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.graphics.vector.ImageVector

private const val SHEET_SCREEN_SHARE = 0.72f

@Composable
fun DesignPlayerSheet(vm: BoardViewModel, scaffoldState: BottomSheetState) {
    val colors = Design.colors
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val coroutineScope = rememberCoroutineScope()

    val screenHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(screenHeight * SHEET_SCREEN_SHARE)
            .levelSheet(colors, DesignShapes.sheetTop)
            .clip(DesignShapes.sheetTop)
            .background(colors.scaffold.surface1)
            .hairline(colors, DesignShapes.sheetTop)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (scaffoldState.currentDetent != ContentExpanded) {
                    coroutineScope.launch { scaffoldState.animateTo(ContentExpanded) }
                }
            }
            .padding(horizontal = 16.dp),
    ) {
        PlayerSheetBody(vm, stackedSummary = false) {
            SheetHandle(
                isCollapsed = scaffoldState.currentDetent == HalfExpanded,
                onToggle = {
                    coroutineScope.launch {
                        scaffoldState.animateTo(
                            if (scaffoldState.currentDetent == HalfExpanded) ContentExpanded else HalfExpanded
                        )
                    }
                },
                onOpenSettings = { bottomSheetNavigator.show(OnlineSettingsScreen(vm)) },
                onOpenRules = { bottomSheetNavigator.show(RulesScreen(RulesPresentation.Sheet)) },
            )
        }
    }
}

@Composable
fun DesignPlayerSidePanel(vm: BoardViewModel, modifier: Modifier = Modifier) {
    val colors = Design.colors
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    Box(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
            .padding(top = 12.dp, end = 12.dp, bottom = 12.dp)
            .levelCard(colors, DesignShapes.xl)
            .clip(DesignShapes.xl)
            .background(colors.scaffold.surface1)
            .hairline(colors, DesignShapes.xl)
            .padding(horizontal = 16.dp),
    ) {
        PlayerSheetBody(vm, stackedSummary = true) { player ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerHeader(player, modifier = Modifier.weight(1f))
                SheetIconButton(
                    icon = Icons.Outlined.Info,
                    description = stringResource(Res.string.rules),
                    onClick = { bottomSheetNavigator.show(RulesScreen(RulesPresentation.Sheet)) },
                )
                SheetIconButton(
                    icon = Images.Settings,
                    description = stringResource(Res.string.online_settings),
                    onClick = { bottomSheetNavigator.show(OnlineSettingsScreen(vm)) },
                )
            }
        }
    }
}

@Composable
private fun PlayerSheetBody(
    vm: BoardViewModel,
    stackedSummary: Boolean,
    header: @Composable (Player) -> Unit,
) {
    val state by vm.uiState.collectAsState()
    val player = state.player
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val coroutineScope = rememberCoroutineScope()
    Column(Modifier.fillMaxHeight()) {
        header(player)
        if (stackedSummary) {
            BalanceRow(
                player = player,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                onRepay = { bottomSheetNavigator.show(RepayCreditScreen(vm)) },
            )
        } else {
            Row(
                modifier = Modifier.height(collapsedSheetContentHeight - collapsedSheetHandleHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlayerHeader(player, modifier = Modifier.weight(1f))
                BalanceRow(
                    player = player,
                    onRepay = { bottomSheetNavigator.show(RepayCreditScreen(vm)) },
                )
            }
        }
        PendingSalary(vm, player)
        val pageCount = if (player.config.hasFunds) 6 else 5
        val pagerState = rememberPagerState(pageCount = { pageCount })
        TabsRow(player, pagerState.currentPage) { page ->
            coroutineScope.launch { pagerState.animateScrollToPage(page) }
        }
        DesignSheetPages(
            player = player,
            board = state.board,
            pagerState = pagerState,
            modifier = Modifier.weight(1f),
            onDeposit = { bottomSheetNavigator.show(ToDepositScreen(vm)) },
        )
    }
}

@Composable
private fun SheetHandle(
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRules: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth().height(collapsedSheetHandleHeight),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(width = 44.dp, height = 5.dp)
                .clip(DesignShapes.full)
                .background(Design.scaffold.outlineStrong)
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(36.dp)
                .clip(DesignShapes.sm)
                .background(Design.scaffold.surface3)
                .border(1.dp, Design.scaffold.outline, DesignShapes.sm)
                .clickableSingle(onClick = onToggle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isCollapsed) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(
                    if (isCollapsed) Res.string.expand else Res.string.collapse
                ),
                tint = Design.scaffold.onSurfaceMuted,
            )
        }
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SheetIconButton(
                icon = Icons.Outlined.Info,
                description = stringResource(Res.string.rules),
                onClick = onOpenRules,
            )
            SheetIconButton(
                icon = Images.Settings,
                description = stringResource(Res.string.online_settings),
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun SheetIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(DesignShapes.sm)
            .background(Design.scaffold.surface3)
            .border(1.dp, Design.scaffold.outline, DesignShapes.sm)
            .clickableSingle(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Design.scaffold.onSurfaceMuted,
        )
    }
}

@Composable
private fun PlayerHeader(player: Player, modifier: Modifier = Modifier) {
    val colors = Design.colors
    val type = Design.type
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(DesignShapes.full)
                .background(Color(player.attrs.color))
                .border(2.dp, colors.scaffold.onSurface, DesignShapes.full),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = player.card.name.take(1).uppercase(),
                style = type.subtitle,
                color = colors.scaffold.onFill,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = player.card.name,
                    style = type.title,
                    color = colors.scaffold.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                YouChip()
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = player.statusLabel(),
                    style = type.body,
                    color = player.status().tierColor(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun YouChip() {
    val colors = Design.colors
    Box(
        modifier = Modifier
            .clip(DesignShapes.xs)
            .background(colors.scaffold.onSurface)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(stringResource(Res.string.you), style = Design.type.micro, color = colors.scaffold.background)
    }
}

@Composable
internal fun BalanceRow(
    player: Player,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(10.dp),
    onRepay: () -> Unit = {},
) {
    val colors = Design.colors
    val type = Design.type
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Top,
        horizontalArrangement = horizontalArrangement,
    ) {
        AmountBlock(
            label = stringResource(Res.string.cash),
            amount = player.cash,
            color = colors.semantic.cash.edge,
            changes = emptyList(),
            withCurrency = true,
        )
        AmountBlock(
            label = stringResource(Res.string.total_assets),
            amount = player.total(),
            color = colors.scaffold.brass,
            changes = player.lastTotals,
        )
        AmountBlock(
            label = stringResource(Res.string.cash_flow),
            amount = player.cashFlow(),
            color = if (player.cashFlow() >= 0) Design.semantic.positive.edge else Design.semantic.negative.edge,
            changes = player.lastCashFlows,
        )
        if (player.loan > 0) {
            LoanBlock(player.loan, player.lastLoans, onRepay)
        }
    }
}

@Composable
private fun LoanBlock(amount: Long, changes: List<Long>, onRepay: () -> Unit) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = stringResource(Res.string.loan),
            style = Design.type.micro,
            color = Design.scaffold.onSurfaceMuted,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = amount.splitDecimal(),
                style = Design.type.amountMd,
                color = Design.semantic.negative.edge,
                maxLines = 1,
                softWrap = false,
            )
            DesignIconButton(
                icon = Images.Repay,
                contentDescription = stringResource(Res.string.repay_action),
                onClick = onRepay,
            )
        }
        RecentChanges(changes)
    }
}

@Composable
private fun AmountBlock(
    label: String,
    amount: Long,
    color: androidx.compose.ui.graphics.Color,
    changes: List<Long>,
    withCurrency: Boolean = false,
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(label, style = Design.type.micro, color = Design.scaffold.onSurfaceMuted)
        Text(
            text = if (withCurrency) amount.formatAmount() else amount.splitDecimal(),
            style = Design.type.amountMd,
            color = color,
            maxLines = 1,
            softWrap = false,
        )
        RecentChanges(changes)
    }
}

@Composable
private fun RecentChanges(changes: List<Long>) {
    val recent = changes.takeLast(RECENT_CHANGES).asReversed()
    if (recent.isEmpty()) return
    Column(horizontalAlignment = Alignment.End) {
        recent.forEach { change ->
            Text(
                text = change.formatSigned(withCurrency = false),
                style = Design.type.monoMeta.copy(lineHeight = 11.sp),
                color = if (change >= 0) {
                    Design.scaffold.accentDim
                } else {
                    Design.semantic.negative.edge
                },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private const val RECENT_CHANGES = 3

@Composable
private fun PendingSalary(vm: BoardViewModel, player: Player) {
    val pending = player.salaryPosition ?: return
    val colors = Design.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(DesignShapes.md)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.md)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.salary),
                style = Design.type.label,
                color = colors.scaffold.onSurface,
            )
            Text(
                text = "${stringResource(Res.string.cell)} $pending",
                style = Design.type.monoMeta,
                color = colors.scaffold.onSurfaceMuted,
            )
        }
        BrassToken(stringResource(Res.string.salary), player.cashFlow())
        DesignButton(
            text = stringResource(Res.string.take_salary),
            kind = DesignButtonKind.Brass,
            height = 40.dp,
            modifier = Modifier.testTag("take-salary"),
            onClick = vm::takeSalary,
        )
    }
}

@Composable
private fun TabsRow(player: Player, selected: Int, onSelect: (Int) -> Unit) {
    val titles = mutableListOf(
        stringResource(Res.string.status),
        stringResource(Res.string.business),
        stringResource(Res.string.shares),
        stringResource(Res.string.land),
        stringResource(Res.string.realEstate),
    )
    if (player.config.hasFunds) titles += stringResource(Res.string.funds)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        titles.forEachIndexed { index, title ->
            DesignChip(text = title, selected = index == selected) { onSelect(index) }
        }
    }
}

@Composable
internal fun DesignSheetPages(
    player: Player,
    board: Board,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    onDeposit: () -> Unit = {},
) {
    HorizontalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) { page ->
        when (page) {
            0 -> DesignStatePage(player, board, onDeposit)
            1 -> DesignBusinessPage(player)
            2 -> DesignSharesPage(player, board)
            3 -> DesignLandPage(player)
            4 -> DesignEstatePage(player)
            5 -> DesignFundsPage(player)
        }
    }
}

@Composable
internal fun DesignPlayerStatePageForTest(
    player: Player,
    board: Board,
    onDeposit: () -> Unit = {},
) = DesignStatePage(player, board, onDeposit)

@Composable
private fun DesignStatePage(player: Player, board: Board, onDeposit: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ValueField(
                label = stringResource(Res.string.cash),
                amount = player.cash,
                tone = Design.semantic.cash,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                label = stringResource(Res.string.cash_flow),
                amount = player.cashFlow(),
                tone = if (player.cashFlow() >= 0) Design.semantic.positive else Design.semantic.negative,
                signed = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ValueField(
                label = stringResource(Res.string.deposit),
                amount = player.deposit,
                tone = Design.semantic.cash,
                modifier = Modifier.weight(1f),
                trailing = if (player.cash > 0) {
                    {
                        DesignIconButton(
                            icon = Images.Deposit,
                            contentDescription = stringResource(Res.string.deposit_to_deposit),
                            onClick = onDeposit,
                        )
                    }
                } else {
                    null
                },
            )
            ValueField(
                label = stringResource(Res.string.loan),
                amount = -player.loan,
                tone = Design.semantic.negative,
                modifier = Modifier.weight(1f),
            )
        }
        ValueField(
            label = stringResource(Res.string.loanLimit),
            amount = board.loanLimit,
            tone = Design.semantic.action,
            modifier = Modifier.fillMaxWidth(),
        )
        val debts = player.resolvedDebts()
        if (debts.size > 1 || debts.any { it.kind != DebtKind.CREDIT_LINE }) {
            val costliest = debts.avalancheOrder().first()
            debts.forEach { debt ->
                ValueField(
                    label = debt.kind.label() + " · " +
                            stringResource(Res.string.debt_rate, debt.ratePercent.toString()),
                    amount = -debt.principal,
                    tone = if (debt.id == costliest.id) Design.semantic.negative else Design.semantic.action,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (board.inflation.enabled) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ValueField(
                    label = stringResource(Res.string.inflation),
                    amount = board.economy.cumulativeInflationPercent,
                    tone = Design.semantic.negative,
                    signed = true,
                    modifier = Modifier.weight(1f),
                )
                ValueField(
                    label = stringResource(Res.string.salary_indexation),
                    amount = board.economy.salaryIndexPercent - NEUTRAL_INDEX_PERCENT,
                    tone = Design.semantic.negative,
                    signed = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ValueField(
                label = stringResource(Res.string.active_profit),
                amount = player.activeProfit(),
                tone = Design.semantic.business,
                signed = true,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                label = stringResource(Res.string.passive_profit),
                amount = player.passiveProfit(),
                tone = Design.semantic.business,
                signed = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ValueField(
                label = stringResource(Res.string.total_profit),
                amount = player.totalProfit(),
                tone = Design.semantic.positive,
                signed = true,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                label = stringResource(Res.string.funds),
                amount = player.fundAmount(),
                tone = Design.semantic.funds,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ValueField(
                label = stringResource(Res.string.credit_expenses),
                amount = -player.creditExpenses(),
                tone = Design.semantic.negative,
                modifier = Modifier.weight(1f),
            )
            ValueField(
                label = stringResource(Res.string.total_expenses),
                amount = -player.totalExpenses(),
                tone = Design.semantic.expenses,
                modifier = Modifier.weight(1f),
            )
        }
        PossessionsGrid(player)
        PetsBlock(player)
        ConditionsBlock(player, board)
    }
}

@Composable
private fun PossessionsGrid(player: Player) {
    val config = player.config
    val items = listOf(
        Possession(stringResource(Res.string.work), painterResource(Res.drawable.asset_work), player.card.salary, 0, player.businesses.any { it.type == BusinessType.WORK }),
        Possession(stringResource(Res.string.marriage), painterResource(Res.drawable.cell_love), 0, 0, player.isMarried),
        Possession(stringResource(Res.string.kids), painterResource(Res.drawable.cell_child), player.childUpkeep(), player.babies, player.babies > 0),
        Possession(stringResource(Res.string.car), painterResource(Res.drawable.asset_car), player.cars * config.carCost, player.cars, player.cars > 0),
        Possession(stringResource(Res.string.apartment), painterResource(Res.drawable.asset_apartment), player.apartment * config.apartmentCost, player.apartment, player.apartment > 0),
        Possession(stringResource(Res.string.estate), painterResource(Res.drawable.asset_estate), player.cottage * config.cottageCost, player.cottage, player.cottage > 0),
        Possession(stringResource(Res.string.yacht), painterResource(Res.drawable.asset_yacht), player.yacht * config.yachtCost, player.yacht, player.yacht > 0),
        Possession(stringResource(Res.string.plane), painterResource(Res.drawable.asset_plane), player.flight * config.flightCost, player.flight, player.flight > 0),
    ) + petPossessions(player)
    SectionCard(stringResource(Res.string.status)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { PossessionTile(it) }
        }
    }
}

@Composable
private fun PetsBlock(player: Player) {
    val colors = Design.colors
    SectionCard(stringResource(Res.string.pets)) {
        if (player.pets.isEmpty()) {
            Text(
                text = stringResource(Res.string.pets_empty),
                style = Design.type.body,
                color = colors.scaffold.onSurfaceMuted,
            )
            return@SectionCard
        }
        player.pets.forEach { pet ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(pet.species.iconResource),
                    contentDescription = null,
                    tint = colors.scaffold.onSurface,
                    modifier = Modifier.size(24.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = pet.species.label(),
                            style = Design.type.label,
                            color = colors.scaffold.onSurface,
                        )
                        Text(
                            text = stringResource(
                                Res.string.pet_upkeep,
                                pet.upkeep(player.config).formatAmount(),
                            ),
                            style = Design.type.monoMeta,
                            color = colors.scaffold.brass,
                        )
                    }
                    Text(
                        text = pet.species.buff.description(),
                        style = Design.type.micro,
                        color = colors.scaffold.onSurfaceMuted,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (pet.buffFulfilled) "✓" else "○",
                        style = Design.type.body,
                        color = if (pet.buffFulfilled) colors.scaffold.accent else colors.scaffold.onSurfaceMuted,
                    )
                    Text(
                        text = pet.buffStatus(),
                        style = Design.type.micro,
                        color = if (pet.buffFulfilled) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun petPossessions(player: Player): List<Possession> {
    val owned = PetSpecies.entries.filter { player.petCount(it) > 0 }
    val shown = owned.ifEmpty { listOf(PetSpecies.CAT) }
    return shown.map { species ->
        Possession(
            label = species.label(),
            icon = painterResource(species.iconResource),
            price = player.petUpkeep(species),
            count = player.petCount(species),
            owned = player.petCount(species) > 0,
        )
    }
}

private data class Possession(
    val label: String,
    val icon: Painter,
    val price: Long,
    val count: Long,
    val owned: Boolean,
)

@Composable
private fun PossessionTile(possession: Possession) {
    val colors = Design.colors
    val ink = if (possession.owned) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted
    Column(
        modifier = Modifier
            .size(POSSESSION_TILE_WIDTH, POSSESSION_TILE_HEIGHT)
            .clip(DesignShapes.sm)
            .background(if (possession.owned) colors.scaffold.surface2 else colors.scaffold.surface1)
            .border(
                width = 1.dp,
                color = if (possession.owned) colors.scaffold.accentDim else colors.scaffold.outline,
                shape = DesignShapes.sm,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = possession.icon,
            contentDescription = possession.label,
            tint = ink,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = if (possession.count > 0) "${possession.label} ×${possession.count}" else possession.label,
            style = Design.type.micro,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (possession.price != 0L) possession.price.formatAmount() else "",
            style = Design.type.monoMeta,
            color = if (possession.owned) colors.scaffold.brass else colors.scaffold.onSurfaceMuted,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val POSSESSION_TILE_WIDTH = 80.dp
private val POSSESSION_TILE_HEIGHT = 84.dp

@Composable
private fun ConditionsBlock(player: Player, board: Board) {
    when (player.location.trackId.legacyLayerOrNull()) {
        BoardLayer.INNER -> {
            val conditions = board.outerCircleConditions
            SectionCard(stringResource(Res.string.outer_circle_conditions)) {
                Condition(
                    done = player.cashFlow() >= conditions.minimumCashFlow,
                    text = stringResource(
                        Res.string.cash_flow_progress,
                        player.cashFlow().formatAmount(),
                        conditions.minimumCashFlow.formatAmount(),
                    ),
                )
                if (conditions.apartmentRequired) {
                    Condition(player.apartment > 0, stringResource(Res.string.apartment_required))
                }
                if (conditions.carRequired) {
                    Condition(player.cars > 0, stringResource(Res.string.car_required))
                }
                Condition(
                    done = player.balance() >= conditions.minimumAccountBalance,
                    text = stringResource(
                        Res.string.account_balance_progress,
                        player.balance().formatAmount(),
                        conditions.minimumAccountBalance.formatAmount(),
                    ),
                )
            }
        }

        BoardLayer.OUTER -> {
            val conditions = board.victoryConditions
            SectionCard(stringResource(Res.string.victory_conditions)) {
                if (conditions.dreamRequired) {
                    Condition(
                        done = player.selectedDreamId != null &&
                                player.selectedDreamId in player.purchasedDreamIds,
                        text = board.dreamById(player.selectedDreamId, Locale.current.language)?.name
                            ?: stringResource(Res.string.choose_dream_on_board),
                    )
                }
                if (conditions.planeRequired) {
                    Condition(player.flight > 0, stringResource(Res.string.plane))
                }
                if (conditions.estateRequired) {
                    Condition(player.cottage > 0, stringResource(Res.string.estate))
                }
                Condition(
                    done = player.balance() >= conditions.minimumAccountBalance,
                    text = stringResource(
                        Res.string.victory_account_balance_value,
                        conditions.minimumAccountBalance.formatAmount(),
                    ),
                )
            }
        }

        null -> Unit
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = Design.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.lg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = {
            Text(text = title, style = Design.type.label, color = colors.scaffold.onSurface)
            content()
        },
    )
}

@Composable
private fun Condition(done: Boolean, text: String) {
    val colors = Design.colors
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ConditionMark(
            done = done,
            color = if (done) colors.scaffold.accent else colors.scaffold.onSurfaceMuted,
        )
        Text(
            text = text,
            style = Design.type.body,
            color = if (done) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
        )
    }
}
