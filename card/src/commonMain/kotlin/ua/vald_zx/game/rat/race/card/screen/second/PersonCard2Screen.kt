package ua.vald_zx.game.rat.race.card.screen.second

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.AppRoute
import ua.vald_zx.game.rat.race.card.RoutedScreen
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.components.NumberTextField
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignCard
import ua.vald_zx.game.rat.race.card.design.DesignMetric
import ua.vald_zx.game.rat.race.card.design.DesignSectionTitle
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.design.ReadableColumnBox
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.design.formatSigned
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.PlayerCard

class PersonCard2Screen : Screen, RoutedScreen {

    override val appRoute: AppRoute get() = AppRoute.Card

    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val navigator = LocalNavigator.current
        ProfessionCardLayout(
            title = stringResource(Res.string.new_profession_card),
            onBack = navigator?.takeIf { it.canPop }?.let { { it.pop() } },
        ) {
            ProfessionCardForm {
                raceRate2store.dispatch(RatRace2CardAction.FillProfessionCardRat(it))
                navigator?.replace(RaceRate2Screen())
            }
        }
    }
}

class EditPersonCardScreen : Screen {
    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val navigator = LocalNavigator.current
        ProfessionCardLayout(
            title = stringResource(Res.string.edit_profession_card),
            onBack = { navigator?.pop() },
        ) {
            ProfessionCardForm(state.playerCard) {
                raceRate2store.dispatch(RatRace2CardAction.EditFillProfessionCardRat(it))
                navigator?.popUntil { screen -> screen is RaceRate2Screen }
            }
        }
    }
}

@Composable
private fun ProfessionCardLayout(
    title: String,
    onBack: (() -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Design.colors
    ReadableColumnBox(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackdrop(colors)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState()),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onBack != null) {
                    NavigationBackButton(onClick = onBack)
                }
                Text(text = title, style = Design.type.display, color = colors.scaffold.onSurface)
            }
            Text(
                text = stringResource(Res.string.profession_card_hint),
                style = Design.type.body,
                color = colors.scaffold.onSurfaceMuted,
            )
            content()
        }
    }
}

@Composable
fun ProfessionCardForm(card: PlayerCard? = null, filled: (PlayerCard) -> Unit) {
    var profession by remember { mutableStateOf(card?.profession.orEmpty()) }
    val salary = remember { mutableStateOf(TextFieldValue(card?.salary?.toString().orEmpty())) }
    val rent = remember { mutableStateOf(TextFieldValue(card?.rent?.toString().orEmpty())) }
    val food = remember { mutableStateOf(TextFieldValue(card?.food?.toString().orEmpty())) }
    val cloth = remember { mutableStateOf(TextFieldValue(card?.cloth?.toString().orEmpty())) }
    val transport = remember { mutableStateOf(TextFieldValue(card?.transport?.toString().orEmpty())) }
    val phone = remember { mutableStateOf(TextFieldValue(card?.phone?.toString().orEmpty())) }
    val expenses = listOf(rent, food, cloth, transport, phone)
    val totalExpenses = expenses.sumOf { it.value.text.toLongOrNull() ?: 0L }
    val cashFlow = (salary.value.text.toLongOrNull() ?: 0L) - totalExpenses
    val complete = profession.isNotBlank() && (expenses + salary).all { it.value.text.toLongOrNull() != null }

    DesignCard(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignTextField(
            value = profession,
            onValueChange = { profession = it },
            placeholder = stringResource(Res.string.profession),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
        )
        NumberTextField(input = salary, inputLabel = stringResource(Res.string.salary))
    }
    DesignCard(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignSectionTitle(stringResource(Res.string.expenses))
        FieldPair(
            first = { NumberTextField(modifier = it, input = rent, inputLabel = stringResource(Res.string.rent)) },
            second = { NumberTextField(modifier = it, input = food, inputLabel = stringResource(Res.string.food_cost)) },
        )
        FieldPair(
            first = { NumberTextField(modifier = it, input = cloth, inputLabel = stringResource(Res.string.cloth_cost)) },
            second = { NumberTextField(modifier = it, input = transport, inputLabel = stringResource(Res.string.transport_cost)) },
        )
        FieldPair(
            first = { NumberTextField(modifier = it, input = phone, inputLabel = stringResource(Res.string.phone_cost)) },
            second = {
                DesignMetric(
                    label = stringResource(Res.string.total_expenses),
                    value = (-totalExpenses).formatSigned(),
                    valueColor = Design.semantic.negative.edge,
                    modifier = it.padding(start = 4.dp, top = 6.dp),
                )
            },
        )
    }
    DesignCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DesignMetric(
                label = stringResource(Res.string.cash_flow),
                value = cashFlow.formatSigned(),
                valueColor = if (cashFlow < 0) Design.semantic.negative.edge else Design.scaffold.accent,
                valueStyle = Design.type.amountLg,
                modifier = Modifier.weight(1f),
            )
        }
    }
    DesignButton(
        text = stringResource(Res.string.done),
        enabled = complete,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        onClick = {
            filled(
                PlayerCard(
                    profession = profession.trim(),
                    salary = salary.value.text.toLong(),
                    rent = rent.value.text.toLong(),
                    food = food.value.text.toLong(),
                    cloth = cloth.value.text.toLong(),
                    transport = transport.value.text.toLong(),
                    phone = phone.value.text.toLong(),
                )
            )
        },
    )
}

@Composable
private fun FieldPair(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        first(Modifier.weight(1f))
        second(Modifier.weight(1f))
    }
}
