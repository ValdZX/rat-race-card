package ua.vald_zx.game.rat.race.card.screen.board

import ua.vald_zx.game.rat.race.card.AppRoute
import ua.vald_zx.game.rat.race.card.RoutedScreen
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.*
import androidx.constraintlayout.compose.ExperimentalMotionApi
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.core.screen.ScreenKey
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.composables.core.BottomSheet
import com.composables.core.BottomSheetState
import com.composables.core.SheetDetent
import com.composables.core.rememberBottomSheetState
import io.github.alexzhirkevich.compottie.rememberLottieAnimatable
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlinx.coroutines.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ua.vald_zx.game.rat.race.card.*
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.components.SkittlesRainbow
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.AdaptiveBox
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.WindowLayout
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.design.LocalDesignColors
import ua.vald_zx.game.rat.race.card.design.toDesignColors
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.accentBrush
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.design.levelCard
import ua.vald_zx.game.rat.race.card.design.surfaceSheen
import ua.vald_zx.game.rat.race.card.logic.BoardConnectionState
import ua.vald_zx.game.rat.race.card.logic.BoardUiAction
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.LocalBoardPlayers
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.ArrowUp
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.BoardListScreen
import ua.vald_zx.game.rat.race.card.screen.board.deck.CardDialog
import ua.vald_zx.game.rat.race.card.screen.board.deck.GenericInteractionDialog
import ua.vald_zx.game.rat.race.card.screen.design.*
import ua.vald_zx.game.rat.race.card.shared.*
import kotlin.math.absoluteValue
import ua.vald_zx.game.rat.race.card.formatAmount

private val WindowLayout.usesBoardSidePanel: Boolean
    get() = useTwoPanes && width > height

val navigationBarHeightState = mutableStateOf(0.dp)
val statusBarHeightState = mutableStateOf(0.dp)
val deckCoordinatesMap = mutableMapOf<BoardCardType, MutableState<Pair<DpOffset, DpSize>>>()
val discardPilesCoordinatesMap = mutableMapOf<BoardCardType, MutableState<Pair<DpOffset, DpSize>>>()
val collapsedSheetContentHeight = 140.dp
val collapsedSheetHandleHeight = 52.dp
val littleDetailsHeight
    get() = collapsedSheetContentHeight + navigationBarHeightState.value
var sheetContentSize = mutableStateOf(0.dp)
val HalfExpanded = SheetDetent("hidden") { _, _ ->
    littleDetailsHeight
}
val ContentExpanded = SheetDetent("content") { containerHeight, _ ->
    val content = sheetContentSize.value.takeIf { it > 0.dp } ?: containerHeight
    minOf(content, containerHeight - statusBarHeightState.value)
}

@Composable
fun PlayerSheetContainer(
    scaffoldState: BottomSheetState,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .heightIn(max = maxHeight - statusBarHeightState.value)
                .onSizeChanged { size ->
                    sheetContentSize.value = with(density) { size.height.toDp() }
                    scaffoldState.invalidateDetents()
                }
        ) {
            content()
        }
    }
}

class BoardScreen(
    private val board: Board,
    private val player: Player,
) : Screen, RoutedScreen {

    override val appRoute: AppRoute get() = AppRoute.Board(board.id)

    override val key: ScreenKey = "Board2Screen"
    private val exitRequested = mutableStateOf(false)

    fun requestExit() {
        exitRequested.value = true
    }

    @OptIn(ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val vm = koinViewModel<BoardViewModel>(
            parameters = { parametersOf(board, player) }
        )
        val state by vm.uiState.collectAsState()
        val scaffoldState = rememberBottomSheetState(
            initialDetent = HalfExpanded,
            detents = listOf(HalfExpanded, ContentExpanded)
        )
        val density = LocalDensity.current
        val navigator = LocalNavigator.currentOrThrow
        val worldStyle = state.board.generatedBalance?.anchor?.style
        val baseDesignColors = Design.colors
        val useWorldStyle = worldStyleEnabled.value && worldStyle != null
        val effectiveColors = remember(worldStyle, baseDesignColors, useWorldStyle) {
            if (useWorldStyle) worldStyle.toDesignColors(baseDesignColors) ?: baseDesignColors else baseDesignColors
        }
        DisposableEffect(worldStyle?.soundPack, useWorldStyle) {
            val savedPack = currentSoundPack.value
            val appliedWorldPack = if (useWorldStyle) {
                SoundPack.fromId(worldStyle.soundPack).takeIf { it != savedPack }
            } else {
                null
            }
            if (appliedWorldPack != null) {
                updateSoundPack(appliedWorldPack, preview = false)
            }
            onDispose {
                if (appliedWorldPack != null && currentSoundPack.value == appliedWorldPack) {
                    updateSoundPack(savedPack, preview = false)
                }
            }
        }
        CompositionLocalProvider(
            LocalBoardPlayers provides vm.players,
            LocalDesignColors provides effectiveColors,
        ) {
            Box {
                DesignBottomSheetNavigator {
                    AdaptiveBox(modifier = Modifier.fillMaxSize()) { layout ->
                        if (layout.usesBoardSidePanel) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    BoardScreenContent(vm)
                                    BoardPlayersOverlay(vm)
                                }
                                DesignPlayerSidePanel(
                                    vm = vm,
                                    modifier = Modifier.width(layout.sidePaneWidth).fillMaxHeight(),
                                )
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.padding(bottom = littleDetailsHeight)) {
                                    BoardScreenContent(vm)
                                }
                                BoardPlayersOverlay(vm)
                            }
                            BottomSheet(state = scaffoldState) {
                                PlayerSheetContainer(scaffoldState) {
                                    DesignPlayerSheet(vm, scaffoldState)
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Design.scaffold.background
                                )
                            )
                        )
                        .onGloballyPositioned {
                            with(density) {
                                navigationBarHeightState.value = it.size.height.toDp()
                                scaffoldState.invalidateDetents()
                            }
                        }
                ) {
                    Box(modifier = Modifier.navigationBarsPadding())
                }
                Box(modifier = Modifier.fillMaxWidth().onGloballyPositioned {
                    with(density) {
                        statusBarHeightState.value = it.size.height.toDp()
                        scaffoldState.invalidateDetents()
                    }
                }) {
                    Box(modifier = Modifier.statusBarsPadding())
                }
                val reconnecting = state.connectionState as? BoardConnectionState.Reconnecting
                if (reconnecting != null) {
                    val designColors = Design.colors
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(designColors.scaffold.shadow.copy(alpha = 0.62f))
                            .clickable(onClick = {}),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .widthIn(max = 380.dp)
                                .clip(DesignShapes.dialog)
                                .background(designColors.scaffold.surface1)
                                .border(1.dp, designColors.scaffold.outline, DesignShapes.dialog)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = designColors.scaffold.accent)
                            Text(
                                text = stringResource(
                                    Res.string.reconnecting_to_server,
                                    reconnecting.attempt,
                                ),
                                style = Design.type.subtitle,
                                color = designColors.scaffold.onSurface,
                            )
                            Text(
                                text = stringResource(Res.string.reconnecting_to_server_hint),
                                style = Design.type.body,
                                color = designColors.scaffold.onSurfaceMuted,
                            )
                        }
                    }
                }
                NavigationBackButton(
                    modifier = Modifier.align(Alignment.TopStart).statusBarsPadding(),
                    onClick = ::requestExit,
                )
            }

            if (exitRequested.value) {
                DesignMessageDialog(
                    title = stringResource(Res.string.confirm_leave_board),
                    message = stringResource(Res.string.leave_board_warning),
                    onDismissRequest = { exitRequested.value = false },
                    confirmLabel = stringResource(Res.string.exit),
                    onConfirm = {
                        exitRequested.value = false
                        navigator.returnToBoardList()
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { exitRequested.value = false },
                )
            }

            var confirmDismissalDialog: Business? by remember { mutableStateOf(null) }
            var firedDialog: Business? by remember { mutableStateOf(null) }
            var confirmSellingAllBusinessDialog: Business? by remember { mutableStateOf(null) }
            var bankruptBusinessDialog: Business? by remember { mutableStateOf(null) }
            var congratulationsWithBabyDialog by remember { mutableStateOf(false) }
            var congratulationsWithMarriageDialog by remember { mutableStateOf(false) }
            var playerDivorcedDialog: String? by remember { mutableStateOf(null) }
            var playerHadBabyDialog: Pair<String, Long>? by remember { mutableStateOf(null) }
            var playerMarriedDialog: String? by remember { mutableStateOf(null) }
            var youDivorcedDialog by remember { mutableStateOf(false) }
            var resignationDialog: Business? by remember { mutableStateOf(null) }
            var depositWithdrawDialog by remember { mutableStateOf(0L) }
            var investmentResultDialog: Pair<Int, Long>? by remember { mutableStateOf(null) }
            var capitalizedDialog by remember { mutableStateOf(0L) }
            var taxInspectionBribeDialog by remember { mutableStateOf(0L) }
            var inflationRaisedDialog by remember { mutableStateOf<EconomyIndex?>(null) }
            var scamResolvedDialog by remember { mutableStateOf<BoardUiAction.ScamResolved?>(null) }
            var marketCrashDialog by remember { mutableStateOf(0L) }
            var loanAddedDialog by remember { mutableStateOf(0L) }
            var simpleDialog by remember { mutableStateOf(Res.string.app_name) }
            var bankruptcyDialog by remember { mutableStateOf<BoardUiAction.PlayerBankrupt?>(null) }
            var receivedCashDialog by remember { mutableStateOf<BoardUiAction.ReceivedCash?>(null) }
            var victoryDialog by remember { mutableStateOf<BoardUiAction.PlayerWon?>(null) }
            var serverRequestFailedDialog by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                vm.init(player)
                vm.actions.collect { event ->
                    when (event) {
                        is BoardUiAction.ConfirmDismissal -> {
                            confirmDismissalDialog = event.business
                        }

                        is BoardUiAction.Fired -> {
                            firedDialog = event.business
                        }

                        is BoardUiAction.ConfirmSellingAllBusiness -> {
                            confirmSellingAllBusinessDialog = event.business
                        }

                        is BoardUiAction.HighRiskPlayed -> {
                            investmentResultDialog = event.outcome.dice to event.outcome.payout
                                .let { if (it > 0) it else -event.outcome.stake }
                        }

                        is BoardUiAction.MediumRiskPlayed -> {
                            investmentResultDialog = event.outcome.dice to event.outcome.payout
                                .let { if (it > 0) it else -event.outcome.stake }
                        }

                        is BoardUiAction.FundsCapitalized -> {
                            capitalizedDialog = event.profit
                        }

                        is BoardUiAction.TaxInspectionPaid -> {
                            taxInspectionBribeDialog = event.amount
                        }

                        is BoardUiAction.InflationRaised -> {
                            inflationRaisedDialog = event.index
                        }

                        is BoardUiAction.ScamResolved -> {
                            scamResolvedDialog = event
                        }

                        is BoardUiAction.MarketCrashed -> {
                            marketCrashDialog = event.lostValue
                        }

                        is BoardUiAction.PlayerBankrupt -> {
                            bankruptcyDialog = event
                        }

                        is BoardUiAction.DepositWithdraw -> {
                            depositWithdrawDialog = event.balance
                        }

                        is BoardUiAction.LoanAdded -> {
                            loanAddedDialog = event.balance
                        }

                        is BoardUiAction.ReceivedCash -> {
                            receivedCashDialog = event
                        }

                        is BoardUiAction.AddCash -> Unit

                        is BoardUiAction.SubCash -> Unit

                        is BoardUiAction.BankruptBusiness -> {
                            bankruptBusinessDialog = event.business
                        }

                        BoardUiAction.CongratulationsWithBaby -> {
                            congratulationsWithBabyDialog = true
                        }

                        BoardUiAction.CongratulationsWithMarriage -> {
                            congratulationsWithMarriageDialog = true
                        }

                        BoardUiAction.YouDivorced -> {
                            youDivorcedDialog = true
                        }

                        is BoardUiAction.PlayerDivorced -> {
                            playerDivorcedDialog = event.playerName
                        }

                        is BoardUiAction.PlayerHadBaby -> {
                            playerHadBabyDialog = event.playerName to event.babies
                        }

                        is BoardUiAction.PlayerMarried -> {
                            playerMarriedDialog = event.playerName
                        }

                        is BoardUiAction.Resignation -> {
                            resignationDialog = event.business
                        }

                        BoardUiAction.BidBusinessAuctionSuccessBuy -> {
                            simpleDialog = Res.string.bidBusinessAuctionSuccessBuy
                        }

                        BoardUiAction.BidEstateAuctionSuccessBuy -> {
                            simpleDialog = Res.string.bidEstateAuctionSuccessBuy
                        }

                        BoardUiAction.BidLandAuctionSuccessBuy -> {
                            simpleDialog = Res.string.bidLandAuctionSuccessBuy
                        }

                        BoardUiAction.BidSharesAuctionSuccessBuy -> {
                            simpleDialog = Res.string.bidSharesAuctionSuccessBuy
                        }

                        BoardUiAction.BidShoppingAuctionSuccessBuy -> {
                            simpleDialog = Res.string.bidShoppingAuctionSuccessBuy
                        }

                        BoardUiAction.DreamOffered -> Unit

                        is BoardUiAction.PlayerWon -> {
                            victoryDialog = event
                        }

                        BoardUiAction.ServerRequestFailed -> {
                            serverRequestFailedDialog = true
                        }

                        is BoardUiAction.Reborn -> {
                            navigator.replace(InitPlayerScreen(event.board))
                        }
                    }
                }
            }
            if (serverRequestFailedDialog) {
                DesignMessageDialog(
                    onDismissRequest = { serverRequestFailedDialog = false },
                    title = stringResource(Res.string.connection_failed),
                    message = stringResource(Res.string.server_request_failed),
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { serverRequestFailedDialog = false },
                )
            }
            inflationRaisedDialog?.let { index ->
                val parts = buildList {
                    if (index.cumulativeInflationPercent != 0L) {
                        add(
                            stringResource(
                                Res.string.inflation_raised_message,
                                index.cumulativeInflationPercent.toString(),
                                (index.salaryIndexPercent - NEUTRAL_INDEX_PERCENT).toString(),
                            )
                        )
                    }
                    if (state.board.inflation.macroCyclesEnabled) {
                        add(
                            when (index.macroCycle) {
                                MacroCyclePhase.BOOM -> stringResource(Res.string.macro_cycle_boom)
                                MacroCyclePhase.STAGNATION -> stringResource(Res.string.macro_cycle_stagnation)
                                MacroCyclePhase.RECESSION -> stringResource(Res.string.macro_cycle_recession)
                            }
                        )
                    }
                    index.activeEpochEvent?.let { epoch ->
                        val boost = (epoch.boostPercent - NEUTRAL_INDEX_PERCENT).coerceAtLeast(0)
                        val dip = (NEUTRAL_INDEX_PERCENT - epoch.dipPercent).coerceAtLeast(0)
                        val sectorLine = stringResource(
                            Res.string.epoch_event_sectors,
                            sectorName(epoch.boostedSector),
                            boost.toInt(),
                            sectorName(epoch.depressedSector),
                            dip.toInt(),
                        )
                        add(
                            if (epoch.headline.isNotBlank()) {
                                "${stringResource(Res.string.epoch_event_title)}: ${epoch.headline}\n$sectorLine"
                            } else {
                                "${stringResource(Res.string.epoch_event_title)}: $sectorLine"
                            }
                        )
                    }
                }
                val title = if (state.board.inflation.macroCyclesEnabled || index.activeEpochEvent != null) {
                    stringResource(Res.string.economy_update_title)
                } else {
                    stringResource(Res.string.inflation_raised_title)
                }
                DesignMessageDialog(
                    onDismissRequest = { inflationRaisedDialog = null },
                    title = title,
                    message = parts.joinToString("\n\n").ifBlank {
                        stringResource(
                            Res.string.inflation_raised_message,
                            index.cumulativeInflationPercent.toString(),
                            (index.salaryIndexPercent - NEUTRAL_INDEX_PERCENT).toString(),
                        )
                    },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { inflationRaisedDialog = null },
                )
            }
            scamResolvedDialog?.let { outcome ->
                DesignMessageDialog(
                    onDismissRequest = { scamResolvedDialog = null },
                    title = stringResource(Res.string.scam_offer),
                    message = if (outcome.received > 0) {
                        stringResource(
                            Res.string.scam_paid,
                            outcome.paid.formatAmount(),
                            outcome.received.formatAmount(),
                        )
                    } else {
                        stringResource(Res.string.scam_lost, outcome.paid.formatAmount())
                    },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { scamResolvedDialog = null },
                )
            }
            bankruptcyDialog?.let { bankruptcy ->
                DesignMessageDialog(
                    onDismissRequest = { bankruptcyDialog = null },
                    title = stringResource(Res.string.bankruptcy),
                    message = if (bankruptcy.remainingDebt > 0) {
                        stringResource(
                            Res.string.bankruptcy_with_debt,
                            bankruptcy.liquidatedValue.formatAmount(),
                            bankruptcy.repaidDebt.formatAmount(),
                            bankruptcy.remainingDebt.formatAmount(),
                        )
                    } else {
                        stringResource(
                            Res.string.bankruptcy_settled,
                            bankruptcy.liquidatedValue.formatAmount(),
                            bankruptcy.repaidDebt.formatAmount(),
                        )
                    },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { bankruptcyDialog = null },
                )
            }
            if (marketCrashDialog > 0) {
                DesignMessageDialog(
                    onDismissRequest = { marketCrashDialog = 0 },
                    title = stringResource(Res.string.market_crash),
                    message = stringResource(Res.string.market_crash_loss, marketCrashDialog.formatAmount()),
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { marketCrashDialog = 0 },
                )
            }
            if (taxInspectionBribeDialog > 0) {
                DesignMessageDialog(
                    onDismissRequest = { taxInspectionBribeDialog = 0 },
                    title = stringResource(Res.string.tax_inspection),
                    message = stringResource(
                        Res.string.tax_inspection_bribe,
                        taxInspectionBribeDialog.formatAmount(),
                    ),
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { taxInspectionBribeDialog = 0 },
                )
            }
            confirmDismissalDialog?.let { business ->
                DesignMessageDialog(
                    title = stringResource(Res.string.fire_from_job),
                    message = stringResource(
                        Res.string.lose_job_on_second_business_with_salary,
                        state.player.card.salary.formatAmount(),
                    ),
                    onDismissRequest = { confirmDismissalDialog = null },
                    confirmLabel = stringResource(Res.string.resign),
                    onConfirm = {
                        vm.dismissalConfirmed(business)
                        confirmDismissalDialog = null
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = {
                        vm.pass()
                        confirmDismissalDialog = null
                    },
                )
            }
            firedDialog?.let { business ->
                DesignMessageDialog(
                    title = stringResource(Res.string.fire_from_job),
                    message = stringResource(
                        Res.string.lose_job_on_second_business_with_salary,
                        business.profit.formatAmount(),
                    ),
                    onDismissRequest = { firedDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { firedDialog = null },
                )
            }
            confirmSellingAllBusinessDialog?.let { business ->
                DesignMessageDialog(
                    title = stringResource(Res.string.buy_business_title),
                    message = stringResource(
                        Res.string.need_sell_all_businesses_with_sum,
                        state.player.businesses.sumOf { it.price }.formatAmount(),
                    ),
                    onDismissRequest = { confirmSellingAllBusinessDialog = null },
                    confirmLabel = stringResource(Res.string.buy),
                    onConfirm = {
                        vm.sellingAllBusinessConfirmed(business)
                        confirmSellingAllBusinessDialog = null
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = {
                        vm.pass()
                        confirmSellingAllBusinessDialog = null
                    },
                )
            }

            if (simpleDialog != Res.string.app_name) {
                DesignMessageDialog(
                    message = stringResource(simpleDialog),
                    onDismissRequest = { simpleDialog = Res.string.app_name },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { simpleDialog = Res.string.app_name },
                )
            }
            investmentResultDialog?.let { (dice, amount) ->
                DesignMessageDialog(
                    title = stringResource(Res.string.investments),
                    message = if (amount > 0) {
                        stringResource(Res.string.investment_win, dice.toString(), amount.formatAmount())
                    } else {
                        stringResource(Res.string.investment_lose, dice.toString(), (-amount).formatAmount())
                    },
                    onDismissRequest = { investmentResultDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { investmentResultDialog = null },
                )
            }
            if (capitalizedDialog != 0L) {
                DesignMessageDialog(
                    title = stringResource(Res.string.investments),
                    message = stringResource(Res.string.funds_capitalized, capitalizedDialog.formatAmount()),
                    onDismissRequest = { capitalizedDialog = 0 },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { capitalizedDialog = 0 },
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
            val receivedCash = receivedCashDialog
            if (receivedCash != null) {
                val player = LocalBoardPlayers.current.collectAsState().value.find { it.id == receivedCash.receiverId }
                DesignMessageDialog(
                    message = stringResource(
                        Res.string.cash_received_amount,
                        player?.card?.name ?: "Incognito",
                        receivedCash.amount,
                    ),
                    onDismissRequest = { receivedCashDialog = null },
                    confirmLabel = stringResource(Res.string.great),
                    onConfirm = { receivedCashDialog = null },
                )
            }
            val incomingTrade = state.board.tradeOffers.firstOrNull { it.buyerId == state.player.id }
            if (incomingTrade != null) {
                val boardPlayers = LocalBoardPlayers.current.collectAsState().value
                val seller = boardPlayers.find { it.id == incomingTrade.sellerId }
                val sellerName = seller?.card?.name ?: "Incognito"
                val canAccept = seller != null &&
                        state.board.validateTradeAcceptance(seller, state.player, incomingTrade) is TradeValidation.Valid
                DesignMessageDialog(
                    title = stringResource(Res.string.p2p_incoming_title),
                    message = stringResource(
                        Res.string.p2p_incoming_message,
                        sellerName,
                        incomingTrade.asset.displayLabel(state.board),
                        incomingTrade.price.formatAmount(),
                    ),
                    onDismissRequest = { vm.declineTrade(incomingTrade.id) },
                    confirmLabel = if (canAccept) stringResource(Res.string.p2p_accept) else stringResource(Res.string.ok),
                    onConfirm = {
                        if (canAccept) vm.acceptTrade(incomingTrade.id) else vm.declineTrade(incomingTrade.id)
                    },
                    dismissLabel = if (canAccept) stringResource(Res.string.p2p_decline) else null,
                    onDismissAction = if (canAccept) {
                        { vm.declineTrade(incomingTrade.id) }
                    } else {
                        null
                    },
                )
            }
            bankruptBusinessDialog?.let { business ->
                DesignMessageDialog(
                    message = stringResource(
                        Res.string.business_bankruptcy,
                        business.name,
                        business.profit.formatAmount(),
                    ),
                    onDismissRequest = { bankruptBusinessDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { bankruptBusinessDialog = null },
                )
            }
            if (congratulationsWithBabyDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.сongratulations),
                    message = stringResource(
                        Res.string.congratulationsWithBaby,
                        state.player.config.childBenefit.formatAmount(),
                    ),
                    onDismissRequest = { congratulationsWithBabyDialog = false },
                    confirmLabel = stringResource(Res.string.great),
                    onConfirm = { congratulationsWithBabyDialog = false },
                )
            }
            if (congratulationsWithMarriageDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.сongratulations),
                    message = stringResource(Res.string.congratulationsWithMarriage),
                    onDismissRequest = { congratulationsWithMarriageDialog = false },
                    confirmLabel = stringResource(Res.string.great),
                    onConfirm = { congratulationsWithMarriageDialog = false },
                )
            }
            if (youDivorcedDialog) {
                DesignMessageDialog(
                    message = stringResource(Res.string.youDivorced),
                    onDismissRequest = { youDivorcedDialog = false },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { youDivorcedDialog = false },
                )
            }
            playerDivorcedDialog?.let { playerName ->
                DesignMessageDialog(
                    message = stringResource(Res.string.playerDivorced, playerName),
                    onDismissRequest = { playerDivorcedDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { playerDivorcedDialog = null },
                )
            }
            playerHadBabyDialog?.let { (playerName, babies) ->
                DesignMessageDialog(
                    title = stringResource(Res.string.kids),
                    message = stringResource(Res.string.playerHadBaby, playerName, babies),
                    onDismissRequest = { playerHadBabyDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { playerHadBabyDialog = null },
                )
            }
            playerMarriedDialog?.let { playerName ->
                DesignMessageDialog(
                    title = stringResource(Res.string.marriage),
                    message = stringResource(Res.string.playerMarried, playerName),
                    onDismissRequest = { playerMarriedDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { playerMarriedDialog = null },
                )
            }
            resignationDialog?.let { business ->
                DesignMessageDialog(
                    message = stringResource(Res.string.resignation, business.profit.formatAmount()),
                    onDismissRequest = { resignationDialog = null },
                    confirmLabel = stringResource(Res.string.ok),
                    onConfirm = { resignationDialog = null },
                )
            }
            val inspectedDreamId by vm.inspectedDreamId.collectAsState()
            val inspectedDream = inspectedDreamId?.let { dreamId ->
                state.board.dreamById(dreamId, Locale.current.language)
            }
            inspectedDream?.let { dream ->
                val allPlayers by LocalBoardPlayers.current.collectAsState()
                DesignDreamDetailsDialog(
                    dream = dream,
                    selectors = allPlayers.dreamSelectors(dream.id),
                    currentPlayerId = state.player.id,
                    isPurchased = dream.id in state.board.purchasedDreamIds,
                    canSelect = state.board.canSelectDream(dream.id, state.player.id, allPlayers),
                    onSelect = { vm.selectDream(dream.id) },
                    onDismiss = { vm.closeInspectedDream() },
                )
            }
            victoryDialog?.let { victory ->
                val bottomSheetNavigator = LocalBottomSheetNavigator.current
                DesignMessageDialog(
                    title = stringResource(Res.string.victory),
                    message = if (victory.isCurrentPlayer) {
                        stringResource(Res.string.you_won)
                    } else {
                        stringResource(Res.string.player_won, victory.playerName)
                    },
                    onDismissRequest = { victoryDialog = null },
                    confirmLabel = stringResource(Res.string.debrief_open),
                    onConfirm = {
                        victoryDialog = null
                        bottomSheetNavigator.show(DebriefScreen(vm))
                    },
                    dismissLabel = stringResource(Res.string.great),
                    onDismissAction = { victoryDialog = null },
                )
            }
        }
    }
}

private fun Navigator.returnToBoardList() {
    if (!popUntil { it is BoardListScreen }) {
        replaceAll(BoardListScreen())
    }
}

@OptIn(ExperimentalMotionApi::class, ExperimentalMaterialApi::class)
@Composable
fun BoardScreenContent(vm: BoardViewModel) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        BoardFragment(vm)
        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            Controls(vm)
        }
        CardDialog(vm)
        GenericInteractionDialog(vm)
    }
}

@Composable
fun BoardFragment(vm: BoardViewModel) {
    val rotX = remember { Animatable(0f) }
    val rotY = remember { Animatable(0f) }
    val focus = rememberCellFocus()
    val bubble = rememberTokenBubbleState()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .rotateOnDrag(rotX, rotY)
    ) {
        val state by vm.uiState.collectAsState()
        val isVertical = maxHeight > maxWidth
        val layers = remember(state.board) { boardLayersOf(state.board) }
        BoxWithConstraints(
            modifier = Modifier
                .padding(boardFramePadding(DpSize(maxWidth, maxHeight)))
                .align(Alignment.Center)
                .fitBoardFrame(maxWidth, maxHeight, isVertical, layers)
                .graphicsLayer {
                    rotationX = (-rotX.value).coerceIn(-180f, 180f)
                    rotationY = rotY.value.coerceIn(-180f, 180f)
                    cameraDistance = 25f
                    shape = RoundedCornerShape(6.dp)
                }
        ) {
            val layout = rememberBoardLayout(vm, isVertical)
            if (layout != null) {
                BoardPanel(vm, layout, focus, bubble)
            }
            if (isFlipped(rotY, rotX)) {
                BackSide()
            }
            Dice(vm)
            if (layout != null) {
                DesignBoardOverlay(layout, vm, focus, bubble)
            }
        }
    }
}

@Composable
fun BoxScope.Controls(vm: BoardViewModel) {
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    val state by vm.uiState.collectAsState()
    Column(
        modifier = Modifier.align(Alignment.TopEnd),
        horizontalAlignment = Alignment.End,
    ) {
        if (state.currentPlayerIsActive && debugToolsUnlock.unlocked) {
            TextButton(onClick = {
                bottomSheetNavigator.show(DebugScreen(vm))
            }) { Text(stringResource(Res.string.debug_tools)) }
        }
    }
}


private const val DICE_WAVE_FRACTION = 1.15f
private const val DICE_BODY_DROP = 0.16f

@Composable
fun BoxWithConstraintsScope.Dice(vm: BoardViewModel) {
    val state by vm.uiState.collectAsState()
    val composition = lottieDiceAnimations[state.board.dice]
    val animatable = rememberLottieAnimatable()
    LaunchedEffect(Unit) {
        animatable.snapTo(composition, progress = 1f)
    }
    LaunchedEffect(state.board.dice, state.board.diceRolling) {
        if (!state.board.diceRolling) return@LaunchedEffect
        animatable.snapTo(composition, progress = 0f)
        launch { animatable.animate(composition, iterations = 1, initialProgress = 0f) }
        var heard = DICE_CUES_NOT_STARTED
        snapshotFlow { animatable.progress }.collect { progress ->
            diceCuesPassed(heard, progress).forEach { play(it.sound) }
            heard = progress
        }
    }
    val rollSize = min(maxWidth, maxHeight) / 7
    val arrowSize = rollSize * 0.7f
    Row(
        modifier = Modifier.align(Alignment.Center),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterVertically)
                .size(rollSize),
            contentAlignment = Alignment.Center,
        ) {
            if (state.canRoll) {
                DesignActiveWaves(
                    color = Design.scaffold.accentDim,
                    modifier = Modifier
                        .size(rollSize * DICE_WAVE_FRACTION)
                        .offset(y = rollSize * DICE_BODY_DROP),
                )
            }
            // An offered dream leaves nothing to roll, so the dice spot carries the way out of the offer.
            if (state.canBuyDream) {
                EButton(
                    onClick = { vm.pass() },
                    title = stringResource(Res.string.pass),
                    unitTS = with(LocalDensity.current) { (rollSize.toPx() / 100).toSp() },
                    unitDp = rollSize / 100,
                )
            } else {
                Image(
                    painter = rememberLottiePainter(
                        composition = composition,
                        progress = animatable::value
                    ),
                    contentDescription = "Lottie animation",
                    modifier = Modifier
                        .size(rollSize)
                        .clickableSingle(enabled = state.canRoll) { vm.rollDice() }
                )
            }
        }
        if (state.canSkipDeputies) {
            EButton(
                modifier = Modifier.align(Alignment.CenterVertically),
                onClick = { vm.skipDeputies() },
                title = stringResource(Res.string.skip_deputies),
                unitTS = with(LocalDensity.current) { (rollSize.toPx() / 100).toSp() },
                unitDp = rollSize / 100,
            )
        }
        if (state.canEnterOuterCircle) {
            RainbowOuterCircleButton(
                modifier = Modifier
                    .align(Alignment.Bottom)
                    .size(arrowSize),
                enabled = !state.isProgress,
                onClick = { vm.enterOuterCircle() },
                contentDescription = stringResource(Res.string.enter_outer_circle),
            )
        }
    }

}

@Composable
private fun RainbowOuterCircleButton(
    modifier: Modifier,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "OuterCircleArrow")
    val gradientOffset by transition.animateFloat(
        initialValue = -100f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "OuterCircleArrowGradient",
    )
    val arrow = rememberVectorPainter(Images.ArrowUp)
    Canvas(
        modifier = modifier
            .graphicsLayer {
                alpha = if (enabled) 1f else 0.38f
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .clickableSingle(
                enabled = enabled,
                onClickLabel = contentDescription,
                role = Role.Button,
                onClick = onClick,
            )
    ) {
        with(arrow) { draw(size) }
        val unit = size.width / 100f
        drawRect(
            brush = Brush.linearGradient(
                colors = SkittlesRainbow,
                start = Offset(gradientOffset * unit, 0f),
                end = Offset((gradientOffset + 100f) * unit, size.height),
                tileMode = TileMode.Repeated,
            ),
            blendMode = BlendMode.SrcIn,
        )
    }
}

@Composable
fun BackSide() {
    val colors = Design.colors
    Box(
        modifier = Modifier.fillMaxSize()
            .levelCard(colors, DesignShapes.xl)
            .clip(DesignShapes.xl)
            .background(colors.surfaceSheen)
            .auroraBackdrop(colors)
            .border(width = 3.dp, brush = colors.accentBrush, shape = DesignShapes.xl)
    ) {
        Image(
            painter = painterResource(Res.drawable.logo),
            contentDescription = null,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun BoxScope.ColorsSelector(
    colorState: MutableState<Long>,
) {
    FlowRow(modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 64.dp)) {
        val colors = pointerColors
        LaunchedEffect(colors) {
            if (!colors.contains(colorState.value)) {
                colorState.value = colors.first()
            }
        }
        colors.forEach { color ->
            RadioButton(
                selected = color == colorState.value,
                onClick = {
                    colorState.value = color
                },
                colors = RadioButtonDefaults.colors()
                    .copy(selectedColor = Color(color), unselectedColor = Color(color)),
            )
        }
    }
}

private fun Modifier.rotateOnDrag(
    rotX: Animatable<Float, AnimationVector1D>,
    rotY: Animatable<Float, AnimationVector1D>
): Modifier = composed {
    var dRotX by remember { mutableStateOf(0f) }
    var dRotY by remember { mutableStateOf(0f) }
    pointerInput(Unit) {
        coroutineScope {
            while (true) {
                awaitPointerEventScope {
                    val pointerId = awaitFirstDown().run {
                        launch {
                            dRotX = 0f
                            dRotY = 0f
                        }
                        id
                    }
                    drag(pointerId) {
                        launch {
                            dRotX = rotX.value + it.positionChange().y * 0.09f
                            dRotY = rotY.value + it.positionChange().x * 0.09f
                            rotX.snapTo(dRotX)
                            rotY.snapTo(dRotY)
                        }
                    }
                    launch {
                        awaitAll(
                            async {
                                rotY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                                )
                            },
                            async {
                                rotX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

const val FlipThreshDeg = 90f

@Composable
fun isFlipped(
    rotY: Animatable<Float, AnimationVector1D>,
    rotX: Animatable<Float, AnimationVector1D>
) = rotY.value.absoluteValue > FlipThreshDeg || rotX.value.absoluteValue > FlipThreshDeg
