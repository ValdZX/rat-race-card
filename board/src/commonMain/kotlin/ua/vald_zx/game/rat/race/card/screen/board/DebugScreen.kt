package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import com.sebastianneubauer.jsontree.JsonTree
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.components.NumberTextField
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.apartment
import ua.vald_zx.game.rat.race.card.resources.big_business
import ua.vald_zx.game.rat.race.card.resources.car
import ua.vald_zx.game.rat.race.card.resources.cash
import ua.vald_zx.game.rat.race.card.resources.chance
import ua.vald_zx.game.rat.race.card.resources.debug_apply_changes
import ua.vald_zx.game.rat.race.card.resources.debug_assets
import ua.vald_zx.game.rat.race.card.resources.debug_browse_decks
import ua.vald_zx.game.rat.race.card.resources.debug_card_auto_move
import ua.vald_zx.game.rat.race.card.resources.debug_cards
import ua.vald_zx.game.rat.race.card.resources.debug_finances
import ua.vald_zx.game.rat.race.card.resources.debug_go_to_salary
import ua.vald_zx.game.rat.race.card.resources.debug_pets
import ua.vald_zx.game.rat.race.card.resources.debug_player_position
import ua.vald_zx.game.rat.race.card.resources.debug_show_board_state
import ua.vald_zx.game.rat.race.card.resources.debug_tools
import ua.vald_zx.game.rat.race.card.resources.deposit
import ua.vald_zx.game.rat.race.card.resources.deputies
import ua.vald_zx.game.rat.race.card.resources.estate
import ua.vald_zx.game.rat.race.card.resources.expenses
import ua.vald_zx.game.rat.race.card.resources.go_to
import ua.vald_zx.game.rat.race.card.resources.kids
import ua.vald_zx.game.rat.race.card.resources.loan
import ua.vald_zx.game.rat.race.card.resources.market
import ua.vald_zx.game.rat.race.card.resources.medium_business
import ua.vald_zx.game.rat.race.card.resources.plane
import ua.vald_zx.game.rat.race.card.resources.select_action
import ua.vald_zx.game.rat.race.card.resources.shopping
import ua.vald_zx.game.rat.race.card.resources.small_business
import ua.vald_zx.game.rat.race.card.resources.yacht
import ua.vald_zx.game.rat.race.card.screen.board.cards.cardOf
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.shared.DebugPlayerValues
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackId
import ua.vald_zx.game.rat.race.card.shared.dreamById
import ua.vald_zx.game.rat.race.card.shared.hasPlaceFor
import ua.vald_zx.game.rat.race.card.shared.nextPositionOf
import ua.vald_zx.game.rat.race.card.shared.placesOf
import ua.vald_zx.game.rat.race.card.shared.resolvedTracks
import kotlin.math.roundToInt

private val debugJson = Json { prettyPrint = true }

private enum class DebugTab {
    CARDS,
    POSITION,
    PLAYER,
    STATE,
}

private data class DebugCardItem(
    val id: Int,
    val card: BoardCard,
    val kindLabel: String,
    val summary: String,
)

class DebugScreen(private val vm: BoardViewModel) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val player = state.player
        val bottomSheetNavigator = LocalBottomSheetNavigator.current
        val navigator = LocalNavigator.current
        val locale = Locale.current.language

        var activeTab by remember { mutableStateOf(DebugTab.CARDS) }
        val cash = remember(player.id) { mutableStateOf(TextFieldValue(player.cash.toString())) }
        val deposit = remember(player.id) { mutableStateOf(TextFieldValue(player.deposit.toString())) }
        val loan = remember(player.id) { mutableStateOf(TextFieldValue(player.loan.toString())) }
        var babies by remember(player.id) { mutableStateOf(player.babies) }
        var cars by remember(player.id) { mutableStateOf(player.cars) }
        var apartments by remember(player.id) { mutableStateOf(player.apartment) }
        var estates by remember(player.id) { mutableStateOf(player.cottage) }
        var yachts by remember(player.id) { mutableStateOf(player.yacht) }
        var planes by remember(player.id) { mutableStateOf(player.flight) }
        var animals by remember(player.id) { mutableStateOf(player.pets.size.toLong()) }
        var selectedTrackId by remember(player.id) { mutableStateOf(state.trackId) }
        var selectedPosition by remember(player.id) {
            mutableStateOf(player.location.position.coerceIn(0, state.places.lastIndex))
        }
        var selectedCardType by remember {
            mutableStateOf(state.board.canTakeCard.firstOrNull() ?: BoardCardType.Chance)
        }
        var selectedKindFilter by remember(selectedCardType) { mutableStateOf<String?>(null) }
        var cardQuery by remember(selectedCardType) { mutableStateOf("") }
        var selectedCardId by remember(selectedCardType) {
            mutableStateOf(state.board.cards[selectedCardType].orEmpty().minOrNull())
        }

        val sheetScrollState = rememberScrollState()
        val useSheetScroll = activeTab == DebugTab.POSITION || activeTab == DebugTab.PLAYER

        ClosableBottomSheetContainer(
            verticalScrollState = if (useSheetScroll) sheetScrollState else null,
        ) {
            Text(
                text = stringResource(Res.string.debug_tools),
                style = Design.type.title,
                color = Design.scaffold.onSurface,
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(DebugTab.entries) { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        colors = debugChipColors(),
                        onClick = { activeTab = tab },
                        label = {
                            Text(
                                when (tab) {
                                    DebugTab.CARDS -> stringResource(Res.string.debug_cards)
                                    DebugTab.POSITION -> stringResource(Res.string.debug_player_position)
                                    DebugTab.PLAYER -> stringResource(Res.string.debug_finances)
                                    DebugTab.STATE -> stringResource(Res.string.debug_show_board_state)
                                }
                            )
                        },
                    )
                }
            }

            when (activeTab) {
                DebugTab.CARDS -> {
                    val availableCardTypes = if (state.canRoll) {
                        BoardCardType.entries.filter(state.places::hasPlaceFor)
                    } else {
                        BoardCardType.entries
                    }
                    LaunchedEffect(availableCardTypes) {
                        if (selectedCardType !in availableCardTypes && availableCardTypes.isNotEmpty()) {
                            selectedCardType = availableCardTypes.first()
                        }
                    }
                    if (state.canRoll) {
                        Text(
                            text = stringResource(Res.string.debug_card_auto_move),
                            modifier = Modifier.fillMaxWidth(),
                            style = Design.type.micro,
                            color = Design.scaffold.onSurfaceMuted,
                        )
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(availableCardTypes) { cardType ->
                            val count = state.board.cards[cardType].orEmpty().size
                            FilterChip(
                                selected = selectedCardType == cardType,
                                colors = debugChipColors(),
                                onClick = { selectedCardType = cardType },
                                label = { Text("${cardType.localizedName()} ($count)") },
                            )
                        }
                    }

                    val allDeckItems = remember(state.board.cards[selectedCardType], state.board.generatedCards, state.board.generatedTexts, selectedCardType, locale) {
                        state.board.cards[selectedCardType].orEmpty()
                            .sorted()
                            .mapNotNull { id ->
                                val card = state.board.cardOf(CardLink(selectedCardType, id), locale) ?: return@mapNotNull null
                                DebugCardItem(
                                    id = id,
                                    card = card,
                                    kindLabel = card.debugKindLabel(),
                                    summary = card.debugDescription(),
                                )
                            }
                    }
                    val kindCounts = remember(allDeckItems) {
                        allDeckItems.groupingBy(DebugCardItem::kindLabel).eachCount()
                    }
                    if (kindCounts.size > 1) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedKindFilter == null,
                                    colors = debugChipColors(),
                                    onClick = { selectedKindFilter = null },
                                    label = { Text("All (${allDeckItems.size})") },
                                )
                            }
                            items(kindCounts.entries.toList()) { (kind, count) ->
                                FilterChip(
                                    selected = selectedKindFilter == kind,
                                    colors = debugChipColors(),
                                    onClick = { selectedKindFilter = if (selectedKindFilter == kind) null else kind },
                                    label = { Text("$kind ($count)") },
                                )
                            }
                        }
                    }

                    DesignTextField(
                        value = cardQuery,
                        onValueChange = { cardQuery = it },
                        placeholder = "#ID / text",
                        modifier = Modifier.fillMaxWidth(),
                        fieldHeight = 44.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    )

                    val filteredItems = remember(allDeckItems, selectedKindFilter, cardQuery) {
                        val trimmed = cardQuery.trim()
                        allDeckItems.filter { item ->
                            val matchesKind = selectedKindFilter == null || item.kindLabel == selectedKindFilter
                            val matchesQuery = trimmed.isEmpty() ||
                                item.id.toString().contains(trimmed) ||
                                item.kindLabel.contains(trimmed, ignoreCase = true) ||
                                item.summary.contains(trimmed, ignoreCase = true)
                            matchesKind && matchesQuery
                        }
                    }

                    LaunchedEffect(filteredItems) {
                        if (selectedCardId == null || filteredItems.none { it.id == selectedCardId }) {
                            selectedCardId = filteredItems.firstOrNull()?.id
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filteredItems, key = DebugCardItem::id) { item ->
                            val isSelected = item.id == selectedCardId
                            DebugCardRow(
                                item = item,
                                selected = isSelected,
                                onClick = {
                                    if (isSelected && state.currentPlayerIsActive) {
                                        vm.selectCardByNo(item.id, selectedCardType)
                                        bottomSheetNavigator.hide()
                                    } else {
                                        selectedCardId = item.id
                                    }
                                },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DesignButton(
                            text = stringResource(Res.string.debug_browse_decks),
                            modifier = Modifier.weight(1f),
                            kind = DesignButtonKind.Tonal,
                        ) {
                            bottomSheetNavigator.hide()
                            navigator?.push(DeckBrowserScreen(vm))
                        }
                        DesignButton(
                            text = selectedCardId?.let { "${stringResource(Res.string.select_action)} #$it" }
                                ?: stringResource(Res.string.select_action),
                            modifier = Modifier.weight(1f),
                            enabled = selectedCardId != null && state.currentPlayerIsActive,
                        ) {
                            selectedCardId?.let { id ->
                                vm.selectCardByNo(id, selectedCardType)
                                bottomSheetNavigator.hide()
                            }
                        }
                    }
                }

                DebugTab.POSITION -> {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.board.resolvedTracks()) { track ->
                            FilterChip(
                                selected = selectedTrackId == track.id,
                                colors = debugChipColors(),
                                onClick = {
                                    selectedTrackId = track.id
                                    selectedPosition = if (track.id == state.trackId) {
                                        player.location.position.coerceIn(0, track.cells.lastIndex)
                                    } else {
                                        0
                                    }
                                },
                                label = { Text(track.id.value) },
                            )
                        }
                    }
                    PositionSelector(
                        board = state.board,
                        trackId = selectedTrackId,
                        position = selectedPosition,
                        onPositionChanged = { selectedPosition = it },
                    )
                    DesignButton(
                        text = stringResource(Res.string.go_to),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.canRoll,
                    ) {
                        vm.debugChangePosition(selectedTrackId, selectedPosition)
                    }
                    DesignButton(
                        text = stringResource(Res.string.debug_go_to_salary),
                        modifier = Modifier.fillMaxWidth(),
                        kind = DesignButtonKind.Tonal,
                        enabled = state.canRoll,
                    ) {
                        val from = if (selectedTrackId == state.trackId) player.location.position else 0
                        val salaryPosition = state.board.placesOf(selectedTrackId).nextPositionOf(PlaceType.Salary, from)
                        selectedPosition = salaryPosition
                        vm.debugChangePosition(selectedTrackId, salaryPosition)
                    }
                }

                DebugTab.PLAYER -> {
                    NumberTextField(input = cash, inputLabel = stringResource(Res.string.cash))
                    NumberTextField(input = deposit, inputLabel = stringResource(Res.string.deposit))
                    NumberTextField(input = loan, inputLabel = stringResource(Res.string.loan))

                    DebugSectionTitle(stringResource(Res.string.debug_assets))
                    DebugCounter(stringResource(Res.string.car), cars) { cars = it }
                    DebugCounter(stringResource(Res.string.apartment), apartments) { apartments = it }
                    DebugCounter(stringResource(Res.string.estate), estates) { estates = it }
                    DebugCounter(stringResource(Res.string.yacht), yachts) { yachts = it }
                    DebugCounter(stringResource(Res.string.plane), planes) { planes = it }
                    DebugCounter(stringResource(Res.string.kids), babies) { babies = it }
                    DebugCounter(stringResource(Res.string.debug_pets), animals) { animals = it }

                    val financeValues = listOf(cash, deposit, loan).map { it.value.text.toLongOrNull() }
                    DesignButton(
                        text = stringResource(Res.string.debug_apply_changes),
                        modifier = Modifier.fillMaxWidth(),
                        enabled = financeValues.all { it != null } && state.currentPlayerIsActive,
                    ) {
                        vm.debugUpdatePlayer(
                            DebugPlayerValues(
                                cash = financeValues[0] ?: 0,
                                deposit = financeValues[1] ?: 0,
                                loan = financeValues[2] ?: 0,
                                babies = babies,
                                cars = cars,
                                apartment = apartments,
                                cottage = estates,
                                yacht = yachts,
                                flight = planes,
                                animal = animals,
                            )
                        )
                    }
                }

                DebugTab.STATE -> {
                    val boardText = remember(state.board) {
                        debugJson.encodeToString(state.board)
                    }
                    JsonTree(
                        json = boardText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .height(340.dp),
                        onLoading = {
                            Text(
                                text = "Loading...",
                                style = Design.type.body,
                                color = Design.scaffold.onSurfaceMuted,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugCardRow(
    item: DebugCardItem,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(if (selected) colors.scaffold.accent.copy(alpha = 0.14f) else colors.scaffold.surface2)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) colors.scaffold.accent else colors.scaffold.outline,
                shape = DesignShapes.md,
            )
            .clickableSingle(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "#${item.id}",
            style = Design.type.monoMeta,
            color = if (selected) colors.scaffold.accent else colors.scaffold.onSurfaceMuted,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.kindLabel,
                style = Design.type.label,
                color = colors.scaffold.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = Design.type.micro,
                    color = colors.scaffold.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DebugSectionTitle(text: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier.padding(top = 8.dp),
            color = Design.scaffold.outline,
        )
        Text(
            text = text,
            style = Design.type.subtitle,
            color = Design.scaffold.onSurface,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun DebugCounter(
    label: String,
    value: Long,
    onValueChanged: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = Design.type.body, color = Design.scaffold.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepperButton("−", enabled = value > 0) {
                onValueChanged((value - 1).coerceAtLeast(0))
            }
            Text(
                text = value.toString(),
                style = Design.type.amountMd,
                color = Design.scaffold.onSurface,
            )
            StepperButton("+", enabled = value < Long.MAX_VALUE) {
                onValueChanged(value + 1)
            }
        }
    }
}

@Composable
internal fun debugChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Design.scaffold.surface2,
    labelColor = Design.scaffold.onSurfaceMuted,
    selectedContainerColor = Design.scaffold.accent,
    selectedLabelColor = Design.scaffold.onAccent,
)

@Composable
private fun StepperButton(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(enabled = enabled, onClick = onClick) {
        Text(
            text = glyph,
            style = Design.type.amountMd,
            color = if (enabled) Design.scaffold.accent else Design.scaffold.onSurfaceMuted,
        )
    }
}

@Composable
private fun PositionSelector(
    board: Board,
    trackId: TrackId,
    position: Int,
    onPositionChanged: (Int) -> Unit,
) {
    val places = board.placesOf(trackId)
    val lastPosition = places.lastIndex
    val place = places[position.coerceIn(0, lastPosition)]
    val placeName = when (place) {
        is PlaceType.Desire -> board.dreamById(place.dreamId, Locale.current.language)?.name ?: place.name
        else -> place.name
    }
    Text(
        text = "#$position / $lastPosition · $placeName",
        style = Design.type.label,
        color = Design.scaffold.onSurface,
    )
    Slider(
        value = position.toFloat(),
        onValueChange = { onPositionChanged(it.roundToInt().coerceIn(0, lastPosition)) },
        valueRange = 0f..lastPosition.toFloat(),
        steps = (lastPosition - 1).coerceAtLeast(0),
        colors = SliderDefaults.colors(
            thumbColor = Design.scaffold.accent,
            activeTrackColor = Design.scaffold.accentDim,
            inactiveTrackColor = Design.scaffold.surface3,
            activeTickColor = Design.scaffold.onAccent,
            inactiveTickColor = Design.scaffold.outlineStrong,
        ),
    )
    ValueSelector(
        value = position,
        previousEnabled = position > 0,
        nextEnabled = position < lastPosition,
        onPrevious = { onPositionChanged((position - 1).coerceAtLeast(0)) },
        onNext = { onPositionChanged((position + 1).coerceAtMost(lastPosition)) },
    )
}

@Composable
private fun ValueSelector(
    value: Int,
    previousEnabled: Boolean,
    nextEnabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperButton("−", enabled = previousEnabled, onClick = onPrevious)
        Text(
            text = "#$value",
            style = Design.type.amountMd,
            color = Design.scaffold.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        StepperButton("+", enabled = nextEnabled, onClick = onNext)
    }
}

@Composable
internal fun BoardCardType.localizedName(): String {
    return stringResource(
        when (this) {
            BoardCardType.Chance -> Res.string.chance
            BoardCardType.SmallBusiness -> Res.string.small_business
            BoardCardType.MediumBusiness -> Res.string.medium_business
            BoardCardType.BigBusiness -> Res.string.big_business
            BoardCardType.Expenses -> Res.string.expenses
            BoardCardType.EventStore -> Res.string.market
            BoardCardType.Shopping -> Res.string.shopping
            BoardCardType.Deputy -> Res.string.deputies
        }
    )
}

private fun BoardCard.debugKindLabel(): String = when (this) {
    is BoardCard.SmallBusiness -> "Small"
    is BoardCard.MediumBusiness -> "Medium"
    is BoardCard.BigBusiness -> "Big"
    is BoardCard.Shopping -> shopType.name
    is BoardCard.Deputy -> if (corrupt) "Corrupt" else "Honest"
    is BoardCard.Expenses -> payer.name
    is BoardCard.EventStore.Shares -> if (forcedSale) "Forced Shares" else "Shares"
    is BoardCard.EventStore.Land -> "Land"
    is BoardCard.EventStore.Estate -> "Estate"
    is BoardCard.EventStore.BusinessExtending -> "Extend"
    is BoardCard.EventStore.MarketCrash -> "Crash"
    is BoardCard.EventStore.Reelection -> "Reelection"
    is BoardCard.EventStore.Announcement -> "News"
    is BoardCard.EventStore.CorruptBusiness -> "Corrupt Biz"
    is BoardCard.EventStore.CorruptLand -> "Corrupt Land"
    is BoardCard.Chance.RandomJob -> "RandomJob"
    is BoardCard.Chance.Scam -> if (venture) "Venture" else "Scam"
    is BoardCard.Chance.Land -> "Land"
    is BoardCard.Chance.Shares -> "Shares"
    is BoardCard.Chance.Estate -> "Estate"
    is BoardCard.Chance.CorruptBusiness -> "Corrupt Biz"
    is BoardCard.Chance.CorruptLand -> "Corrupt Land"
    is BoardCard.Chance.WheelOfFortune -> "Wheel ★"
}

private fun BoardCard.debugDescription(): String {
    return when (this) {
        is BoardCard.SmallBusiness -> name
        is BoardCard.MediumBusiness -> name
        is BoardCard.BigBusiness -> name
        is BoardCard.Shopping -> description
        is BoardCard.EventStore.Shares -> description
        is BoardCard.EventStore.Land -> description
        is BoardCard.EventStore.Estate -> description
        is BoardCard.EventStore.BusinessExtending -> description
        is BoardCard.EventStore.Reelection -> description
        is BoardCard.EventStore.Announcement -> description
        is BoardCard.EventStore.MarketCrash -> "$sector · -$sectorDropPercentage%"
        is BoardCard.EventStore.CorruptBusiness -> description
        is BoardCard.EventStore.CorruptLand -> description
        is BoardCard.Deputy -> description
        is BoardCard.Chance.RandomJob -> description
        is BoardCard.Chance.Scam -> "$description · +$promisedReturnPercentage%"
        is BoardCard.Chance.Land -> "$name · $description"
        is BoardCard.Chance.Shares -> description
        is BoardCard.Chance.Estate -> "$name · $description"
        is BoardCard.Chance.CorruptBusiness -> description
        is BoardCard.Chance.CorruptLand -> description
        is BoardCard.Chance.WheelOfFortune -> listOf(name, description).filter(String::isNotBlank).joinToString(" · ")
        is BoardCard.Expenses -> description
    }
}
