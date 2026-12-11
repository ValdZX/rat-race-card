package ua.vald_zx.game.rat.race.card.screen.second

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.AppRoute
import ua.vald_zx.game.rat.race.card.RoutedScreen
import ua.vald_zx.game.rat.race.card.beans.Business
import ua.vald_zx.game.rat.race.card.components.*
import ua.vald_zx.game.rat.race.card.design.AdaptiveBox
import ua.vald_zx.game.rat.race.card.design.CollapsingHeaderLayout
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignCard
import ua.vald_zx.game.rat.race.card.design.DesignIconButton
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.DesignTabs
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.design.formatSigned
import ua.vald_zx.game.rat.race.card.design.hairline
import ua.vald_zx.game.rat.race.card.design.levelCard
import ua.vald_zx.game.rat.race.card.design.pressScale
import ua.vald_zx.game.rat.race.card.design.surfaceSheen
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction.ExtendBusiness
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardSideEffect
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.logic.total
import ua.vald_zx.game.rat.race.card.playCoin
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Add
import ua.vald_zx.game.rat.race.card.resource.images.Menu
import ua.vald_zx.game.rat.race.card.resource.images.Rat
import ua.vald_zx.game.rat.race.card.resource.images.Settings
import ua.vald_zx.game.rat.race.card.resource.images.Substract
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.page.*
import ua.vald_zx.game.rat.race.card.tts
import ua.vald_zx.game.rat.race.card.ttsIsUkraineSupported

class RaceRate2Screen : Screen, RoutedScreen {

    override val appRoute: AppRoute get() = AppRoute.Card


    @OptIn(
        ExperimentalMaterialApi::class,
    )
    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val navigator = LocalNavigator.current
        DesignBottomSheetNavigator {
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            val colors = Design.colors
            val topBar: @Composable () -> Unit = {
                CardTopBar(
                    title = state.status(),
                    subtitle = state.playerCard.name,
                    connected = state.room.isNotEmpty(),
                    onMenu = { bottomSheetNavigator.show(AllActionsScreen()) },
                    onPlayers = { bottomSheetNavigator.show(PlayersScreen()) },
                    onSettings = { navigator?.push(SettingsScreen()) },
                )
            }
            val summary: @Composable () -> Unit = {
                HeroCard(
                    total = state.total(),
                    recentTotals = state.lastTotals,
                    cashFlow = state.cashFlow(),
                    recentCashFlows = state.lastCashFlows,
                    onOpenStatistics = {
                        if (raceRate2store.statistics != null) {
                            bottomSheetNavigator.show(StatisticsScreen())
                        }
                    },
                    onReceiveIncome = { raceRate2store.dispatch(RatRace2CardAction.GetSalary) },
                )
                BalanceBoard(
                    state = state,
                    onCash = { bottomSheetNavigator.show(CashActionsScreen()) },
                    onAddCash = { bottomSheetNavigator.show(SideProfitScreen()) },
                    onSubtractCash = { bottomSheetNavigator.show(SideExpensesScreen()) },
                    onDeposit = { bottomSheetNavigator.show(DepositActionsScreen()) },
                    onLoan = { bottomSheetNavigator.show(LoanActionsScreen()) },
                    onFunds = { bottomSheetNavigator.show(BuyFundScreen()) },
                )
            }
            AdaptiveBox(
                modifier = Modifier
                    .fillMaxSize()
                    .auroraBackdrop(colors)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) { layout ->
                val padding = layout.screenPadding
                if (layout.useTwoPanes) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = padding, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(padding),
                    ) {
                        Column(
                            modifier = Modifier
                                .width(layout.sidePaneWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            topBar()
                            summary()
                        }
                        CardPages(state, modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = padding, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        topBar()
                        CollapsingHeaderLayout(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            header = {
                                Column(
                                    modifier = Modifier.padding(bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    summary()
                                }
                            },
                            body = { CardPages(state, modifier = Modifier.fillMaxSize()) },
                        )
                    }
                }
            }
            var depositWithdrawDialog by remember { mutableStateOf(0L) }
            var loanAddedDialog by remember { mutableStateOf(0L) }
            var receivedCashDialog by remember { mutableStateOf(0L) }
            var salaryApproveDialog by remember { mutableStateOf(false) }
            var confirmFiredDialog by remember { mutableStateOf(false) }
            var confirmDismissalDialog: Business? by remember { mutableStateOf(null) }
            var confirmDismissalOnExtentionDialog: ExtendBusiness? by remember { mutableStateOf(null) }
            var confirmSellingAllBusinessDialog: Business? by remember { mutableStateOf(null) }
            LaunchedEffect(Unit) {
                raceRate2store.observeSideEffect().onEach { effect ->
                    when (effect) {
                        is RatRace2CardSideEffect.ShowSalaryApprove -> {
                            salaryApproveDialog = true
                        }

                        is RatRace2CardSideEffect.ConfirmDismissal -> {
                            confirmDismissalDialog = effect.business
                        }

                        is RatRace2CardSideEffect.ConfirmDismissalOnExtention -> {
                            confirmDismissalOnExtentionDialog = effect.extention
                        }

                        is RatRace2CardSideEffect.ConfirmSellingAllBusiness -> {
                            confirmSellingAllBusinessDialog = effect.business
                        }

                        is RatRace2CardSideEffect.DepositWithdraw -> {
                            depositWithdrawDialog = effect.balance
                        }

                        is RatRace2CardSideEffect.LoanAdded -> {
                            loanAddedDialog = effect.balance
                        }

                        is RatRace2CardSideEffect.ReceivedCash -> {
                            receivedCashDialog = effect.amount
                        }

                        is RatRace2CardSideEffect.AddCash -> {
                            if (state.config.tts) {
                                if (ttsIsUkraineSupported()) {
                                    tts("Зараховано ${effect.amount}")
                                } else {
                                    tts("${effect.amount} is credited")
                                }
                            } else {
                                playCoin()
                            }
                        }

                        is RatRace2CardSideEffect.SubCash -> {
                            if (state.config.tts) {
                                if (ttsIsUkraineSupported()) {
                                    tts("Списано ${effect.amount}")
                                } else {
                                    tts("${effect.amount} is debited")
                                }
                            } else {
                                playCoin()
                            }
                        }

                        is RatRace2CardSideEffect.Capitalized -> {
                            if (state.config.tts) {
                                if (ttsIsUkraineSupported()) {
                                    tts("Капіталізовано ${effect.amount}")
                                } else {
                                    tts("Capitalized ${effect.amount}")
                                }
                            } else {
                                playCoin()
                            }
                        }

                        RatRace2CardSideEffect.ConfirmFired -> {
                            confirmFiredDialog = true
                        }
                    }
                }.launchIn(this)
            }
            if (salaryApproveDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.profit),
                    message = stringResource(
                        Res.string.income_with_assets_and_loans,
                        state.cashFlow().formatAmount(),
                    ),
                    onDismissRequest = { salaryApproveDialog = false },
                    confirmLabel = stringResource(Res.string.receive),
                    onConfirm = {
                        raceRate2store.dispatch(RatRace2CardAction.GetSalaryApproved)
                        salaryApproveDialog = false
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { salaryApproveDialog = false },
                )
            }
            if (confirmDismissalDialog != null) {
                DesignMessageDialog(
                    title = stringResource(Res.string.fire_from_job),
                    message = stringResource(
                        Res.string.lose_job_on_second_business_with_salary,
                        state.playerCard.salary.formatAmount(),
                    ),
                    onDismissRequest = { confirmDismissalDialog = null },
                    confirmLabel = stringResource(Res.string.resign),
                    onConfirm = {
                        raceRate2store.dispatch(
                            RatRace2CardAction.DismissalConfirmed(confirmDismissalDialog!!)
                        )
                        confirmDismissalDialog = null
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { confirmDismissalDialog = null },
                )
            }
            if (confirmDismissalOnExtentionDialog != null) {
                DesignMessageDialog(
                    title = stringResource(Res.string.fire_from_job),
                    message = stringResource(
                        Res.string.lose_job_on_second_business_with_salary,
                        state.playerCard.salary.formatAmount(),
                    ),
                    onDismissRequest = { confirmDismissalOnExtentionDialog = null },
                    confirmLabel = stringResource(Res.string.resign),
                    onConfirm = {
                        raceRate2store.dispatch(
                            RatRace2CardAction.DismissalConfirmedOnExtention(
                                confirmDismissalOnExtentionDialog!!
                            )
                        )
                        confirmDismissalOnExtentionDialog = null
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { confirmDismissalOnExtentionDialog = null },
                )
            }
            if (confirmFiredDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.fire_from_job),
                    message = stringResource(
                        Res.string.fired_lose_income_amount,
                        state.playerCard.salary.formatAmount(),
                    ),
                    onDismissRequest = { confirmFiredDialog = false },
                    confirmLabel = stringResource(Res.string.resign),
                    onConfirm = {
                        raceRate2store.dispatch(RatRace2CardAction.FiredConfirmed)
                        confirmFiredDialog = false
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { confirmFiredDialog = false },
                )
            }
            if (confirmSellingAllBusinessDialog != null) {
                DesignMessageDialog(
                    title = stringResource(Res.string.buy_business_title),
                    message = stringResource(
                        Res.string.need_sell_all_businesses_with_sum,
                        state.business.sumOf { it.price }.formatAmount(),
                    ),
                    onDismissRequest = { confirmSellingAllBusinessDialog = null },
                    confirmLabel = stringResource(Res.string.buy),
                    onConfirm = {
                        raceRate2store.dispatch(
                            RatRace2CardAction.SellingAllBusinessConfirmed(confirmSellingAllBusinessDialog!!)
                        )
                        confirmSellingAllBusinessDialog = null
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { confirmSellingAllBusinessDialog = null },
                )
            }
            if (depositWithdrawDialog != 0L) {
                DesignMessageDialog(
                    title = stringResource(Res.string.attention),
                    message = stringResource(
                        Res.string.not_enough_cash_taken_from_deposit,
                        depositWithdrawDialog.formatAmount(),
                    ),
                    onDismissRequest = { depositWithdrawDialog = 0 },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { depositWithdrawDialog = 0 },
                )
            }
            if (loanAddedDialog != 0L) {
                DesignMessageDialog(
                    title = stringResource(Res.string.attention),
                    message = stringResource(Res.string.not_enough_cash_loan_taken, loanAddedDialog.formatAmount()),
                    onDismissRequest = { loanAddedDialog = 0 },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { loanAddedDialog = 0 },
                )
            }
            if (receivedCashDialog != 0L) {
                DesignMessageDialog(
                    message = stringResource(Res.string.cash_received_amount, receivedCashDialog.formatAmount()),
                    onDismissRequest = { receivedCashDialog = 0 },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { receivedCashDialog = 0 },
                )
            }
        }
    }
}

@Composable
private fun CardPages(state: RatRace2CardState, modifier: Modifier) {
    val coroutineScope = rememberCoroutineScope()
    val titles = buildList {
        add(stringResource(Res.string.status))
        add(stringResource(Res.string.business))
        add(stringResource(Res.string.shares))
        add(stringResource(Res.string.land))
        if (state.config.hasFunds) add(stringResource(Res.string.funds))
    }
    val pagerState = rememberPagerState(pageCount = { titles.size })
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignTabs(
            titles = titles,
            selected = pagerState.currentPage,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            onSelect = { index -> coroutineScope.launch { pagerState.animateScrollToPage(index) } },
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            pageSpacing = 16.dp,
        ) { page ->
            when (page) {
                0 -> StatePage(state)
                1 -> BusinessListPage(state)
                2 -> SharesPage(state)
                3 -> LandListPage(state)
                4 -> FundsPage(state)
            }
        }
    }
}

@Composable
private fun CardTopBar(
    title: String,
    subtitle: String,
    connected: Boolean,
    onMenu: () -> Unit,
    onPlayers: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DesignIconButton(icon = Images.Menu, contentDescription = "Menu", size = 44.dp, onClick = onMenu)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = Design.type.title,
                color = colors.scaffold.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = Design.type.label,
                    color = colors.scaffold.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        DesignIconButton(
            icon = Images.Rat,
            contentDescription = "Players",
            size = 44.dp,
            tint = if (connected) colors.semantic.cash.edge else colors.scaffold.onSurfaceMuted,
            onClick = onPlayers,
        )
        DesignIconButton(icon = Images.Settings, contentDescription = "Settings", size = 44.dp, onClick = onSettings)
    }
}

@Composable
private fun HeroCard(
    total: Long,
    recentTotals: List<Long>,
    cashFlow: Long,
    recentCashFlows: List<Long>,
    onOpenStatistics: () -> Unit,
    onReceiveIncome: () -> Unit,
) {
    val colors = Design.colors
    val semantic = Design.semantic
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .levelCard(colors, DesignShapes.xl)
            .clip(DesignShapes.xl)
            .background(colors.surfaceSheen)
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.scaffold.brass.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                        colors.scaffold.accentAlt.copy(alpha = if (colors.isDark) 0.08f else 0.05f),
                    )
                )
            )
            .hairline(colors, DesignShapes.xl),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressScale(interaction)
                .clickableSingle(interactionSource = interaction, onClick = onOpenStatistics)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.total_assets),
                    style = Design.type.label,
                    color = colors.scaffold.onSurfaceMuted,
                )
                Text(
                    text = total.formatAmount(),
                    style = Design.type.amountXl,
                    color = colors.scaffold.brass,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            RecentDiffs(recentTotals, semantic.cash.edge, semantic.negative.edge)
        }
        HorizontalDivider(color = colors.scaffold.outline, modifier = Modifier.padding(horizontal = 20.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DesignMetric(
                label = stringResource(Res.string.cash_flow),
                value = cashFlow.formatSigned(),
                valueColor = if (cashFlow < 0) semantic.negative.edge else colors.scaffold.accent,
                valueStyle = Design.type.amountMd,
            )
            RecentDiffs(recentCashFlows, semantic.cash.edge, semantic.negative.edge)
            Spacer(Modifier.weight(1f))
            DesignButton(
                text = stringResource(Res.string.receive_income),
                kind = DesignButtonKind.Brass,
                height = 44.dp,
                fontSize = 14.sp,
                padding = 18.dp,
                onClick = onReceiveIncome,
            )
        }
    }
}

@Composable
private fun BalanceBoard(
    state: RatRace2CardState,
    onCash: () -> Unit,
    onAddCash: () -> Unit,
    onSubtractCash: () -> Unit,
    onDeposit: () -> Unit,
    onLoan: () -> Unit,
    onFunds: () -> Unit,
) {
    val semantic = Design.semantic
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BalanceTile(
            label = stringResource(Res.string.cash),
            amount = state.cash,
            tone = semantic.cash.edge,
            amountStyle = Design.type.amountLg,
            modifier = Modifier.fillMaxWidth(),
            onClick = onCash,
        ) {
            DesignIconButton(icon = Images.Substract, contentDescription = "", size = 40.dp, onClick = onSubtractCash)
            DesignIconButton(icon = Images.Add, contentDescription = "", size = 40.dp, onClick = onAddCash)
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tileModifier = Modifier.weight(1f).fillMaxHeight()
            BalanceTile(stringResource(Res.string.deposit), state.deposit, semantic.positive.edge, tileModifier, onClick = onDeposit)
            BalanceTile(stringResource(Res.string.loan), state.loan, semantic.negative.edge, tileModifier, onClick = onLoan)
            if (state.config.hasFunds) {
                BalanceTile(stringResource(Res.string.funds), state.fundAmount(), semantic.funds.edge, tileModifier, onClick = onFunds)
            }
        }
    }
}

@Composable
private fun BalanceTile(
    label: String,
    amount: Long,
    tone: Color,
    modifier: Modifier = Modifier,
    amountStyle: TextStyle = Design.type.amountMd,
    onClick: () -> Unit,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    DesignCard(
        modifier = modifier,
        tone = tone,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(DesignShapes.full).background(tone))
                    Text(label, style = Design.type.label, color = Design.scaffold.onSurfaceMuted, maxLines = 1)
                }
                BasicText(
                    text = amount.formatAmount(),
                    style = amountStyle.copy(color = tone),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = amountStyle.fontSize),
                )
            }
            if (actions != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = actions)
            }
        }
    }
}
