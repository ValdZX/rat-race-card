package ua.vald_zx.game.rat.race.card.screen.second

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.applyAppLanguage
import ua.vald_zx.game.rat.race.card.beans.Config
import ua.vald_zx.game.rat.race.card.clientVersion
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.currentAppLanguage
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.IcDarkMode
import ua.vald_zx.game.rat.race.card.resource.images.IcLightMode
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.ExportScreen
import ua.vald_zx.game.rat.race.card.musicEnabled
import ua.vald_zx.game.rat.race.card.soundEnabled
import ua.vald_zx.game.rat.race.card.updateMusicEnabled
import ua.vald_zx.game.rat.race.card.theme.LocalThemeIsDark
import ua.vald_zx.game.rat.race.card.vividPaletteEnabled

class SettingsScreen : Screen {
    @OptIn(ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val navigator = LocalNavigator.current
        var isDark by LocalThemeIsDark.current
        val colors = Design.colors
        val coroutineScope = rememberCoroutineScope()

        BottomSheetNavigator {
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scaffold.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        NavigationBackButton(onClick = { navigator?.pop() })
                        Text(
                            text = stringResource(Res.string.online_settings),
                            style = Design.type.title,
                            color = colors.scaffold.onSurface,
                        )
                        DesignIconButton(
                            icon = if (isDark) Images.IcLightMode else Images.IcDarkMode,
                            contentDescription = stringResource(Res.string.dark_theme),
                            size = 40.dp,
                            onClick = {
                                isDark = !isDark
                                coroutineScope.launch {
                                    appKStore.update { stored ->
                                        (stored ?: AppDataStorageBean("", null)).copy(theme = isDark)
                                    }
                                }
                            },
                        )
                    }

                    if (raceRate2store.statistics?.log != null) {
                        DesignButton(
                            text = stringResource(Res.string.undo_actions),
                            kind = DesignButtonKind.Tonal,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { bottomSheetNavigator.show(BackLogScreen()) },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DesignButton(
                            text = stringResource(Res.string.export_card),
                            kind = DesignButtonKind.Tonal,
                            modifier = Modifier.weight(1f),
                            onClick = { navigator?.push(ExportScreen()) },
                        )
                        DesignButton(
                            text = stringResource(Res.string.import_card),
                            kind = DesignButtonKind.Tonal,
                            modifier = Modifier.weight(1f),
                            onClick = { navigator?.push(ImportScreen()) },
                        )
                    }
                    DesignButton(
                        text = stringResource(Res.string.edit_profession_card),
                        kind = DesignButtonKind.Tonal,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { navigator?.push(EditPersonCardScreen()) },
                    )
                    var resetDialog by remember { mutableStateOf(false) }
                    DesignButton(
                        text = stringResource(Res.string.new_game),
                        kind = DesignButtonKind.Brass,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { resetDialog = true },
                    )
                    if (resetDialog) {
                        DesignMessageDialog(
                            title = stringResource(Res.string.confirm_reset),
                            message = stringResource(Res.string.reset_data_warning),
                            onDismissRequest = { resetDialog = false },
                            confirmLabel = stringResource(Res.string.yes),
                            onConfirm = {
                                navigator?.popUntil { screen -> screen is RaceRate2Screen }
                                navigator?.replace(PersonCard2Screen())
                                resetDialog = false
                            },
                            dismissLabel = stringResource(Res.string.cancel),
                            onDismissAction = { resetDialog = false },
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colors.scaffold.outline,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(DesignShapes.md)
                            .background(colors.scaffold.surface2)
                            .border(1.dp, colors.scaffold.outline, DesignShapes.md)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.language),
                            style = Design.type.body,
                            color = colors.scaffold.onSurface,
                        )
                        val language = currentAppLanguage
                        DesignLanguagePicker(
                            selected = language,
                            onSelect = { selected ->
                                if (selected != language) {
                                    coroutineScope.launch { applyAppLanguage(selected) }
                                }
                            },
                        )
                    }

                    DesignToggleRow(
                        label = stringResource(Res.string.funds),
                        checked = state.config.hasFunds,
                        onCheckedChange = {
                            raceRate2store.dispatch(
                                RatRace2CardAction.UpdateConfig(state.config.copy(hasFunds = it))
                            )
                        },
                    )
                    DesignToggleRow(
                        label = stringResource(Res.string.sound),
                        checked = soundEnabled.value,
                        onCheckedChange = { enabled ->
                            soundEnabled.value = enabled
                            coroutineScope.launch {
                                appKStore.update { stored ->
                                    (stored ?: AppDataStorageBean("", null)).copy(sound = enabled)
                                }
                            }
                        },
                    )
                    DesignToggleRow(
                        label = stringResource(Res.string.music_background),
                        checked = musicEnabled.value,
                        onCheckedChange = { enabled ->
                            updateMusicEnabled(enabled)
                            coroutineScope.launch {
                                appKStore.update { stored ->
                                    (stored ?: AppDataStorageBean("", null)).copy(music = enabled)
                                }
                            }
                        },
                    )
                    SoundPackSelector()
                    DesignToggleRow(
                        label = stringResource(Res.string.vivid_palette),
                        checked = vividPaletteEnabled.value,
                        onCheckedChange = { enabled ->
                            vividPaletteEnabled.value = enabled
                            coroutineScope.launch {
                                appKStore.update { stored ->
                                    (stored ?: AppDataStorageBean("", null)).copy(vividPalette = enabled)
                                }
                            }
                        },
                    )
                    DesignPaletteSelector()
                    DesignToggleRow(
                        label = "TTS",
                        checked = state.config.tts,
                        onCheckedChange = {
                            raceRate2store.dispatch(
                                RatRace2CardAction.UpdateConfig(state.config.copy(tts = it))
                            )
                        },
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colors.scaffold.outline,
                    )

                    var depositRate by remember { mutableStateOf(state.config.depositRate.toString()) }
                    var loadRate by remember { mutableStateOf(state.config.loadRate.toString()) }
                    var babyCost by remember { mutableStateOf(state.config.babyCost.toString()) }
                    var carCost by remember { mutableStateOf(state.config.carCost.toString()) }
                    var apartmentCost by remember { mutableStateOf(state.config.apartmentCost.toString()) }
                    var cottageCost by remember { mutableStateOf(state.config.cottageCost.toString()) }
                    var yachtCost by remember { mutableStateOf(state.config.yachtCost.toString()) }
                    var flightCost by remember { mutableStateOf(state.config.flightCost.toString()) }
                    var fundBaseRate by remember { mutableStateOf(state.config.fundBaseRate.toString()) }
                    var fundStartRate by remember { mutableStateOf(state.config.fundStartRate.toString()) }

                    ConfigNumberField(stringResource(Res.string.deposit_rate), depositRate) { depositRate = it }
                    ConfigNumberField(stringResource(Res.string.base_fund_rate), fundBaseRate) { fundBaseRate = it }
                    ConfigNumberField(stringResource(Res.string.winning_fund_rate), fundStartRate) { fundStartRate = it }
                    ConfigNumberField(stringResource(Res.string.loan_rate), loadRate) { loadRate = it }
                    ConfigNumberField(stringResource(Res.string.baby_cost), babyCost) { babyCost = it }
                    ConfigNumberField(stringResource(Res.string.car_cost), carCost) { carCost = it }
                    ConfigNumberField(stringResource(Res.string.apartment_cost), apartmentCost) { apartmentCost = it }
                    ConfigNumberField(stringResource(Res.string.cottage_cost), cottageCost) { cottageCost = it }
                    ConfigNumberField(stringResource(Res.string.yacht_cost), yachtCost) { yachtCost = it }
                    ConfigNumberField(stringResource(Res.string.flight_cost), flightCost) { flightCost = it }

                    val parsedConfig = remember(
                        depositRate, loadRate, babyCost, carCost, apartmentCost,
                        cottageCost, yachtCost, flightCost, fundBaseRate, fundStartRate,
                        state.config.hasFunds, state.config.tts,
                    ) {
                        val dep = depositRate.toLongOrNull()
                        val loan = loadRate.toLongOrNull()
                        val baby = babyCost.toLongOrNull()
                        val car = carCost.toLongOrNull()
                        val apt = apartmentCost.toLongOrNull()
                        val cottage = cottageCost.toLongOrNull()
                        val yacht = yachtCost.toLongOrNull()
                        val flight = flightCost.toLongOrNull()
                        val baseFund = fundBaseRate.toLongOrNull()
                        val startFund = fundStartRate.toLongOrNull()
                        if (dep != null && loan != null && baby != null && car != null &&
                            apt != null && cottage != null && yacht != null && flight != null &&
                            baseFund != null && startFund != null
                        ) {
                            Config(
                                depositRate = dep,
                                loadRate = loan,
                                babyCost = baby,
                                carCost = car,
                                apartmentCost = apt,
                                cottageCost = cottage,
                                yachtCost = yacht,
                                flightCost = flight,
                                fundBaseRate = baseFund,
                                fundStartRate = startFund,
                                hasFunds = state.config.hasFunds,
                                tts = state.config.tts,
                            )
                        } else {
                            null
                        }
                    }

                    DesignButton(
                        text = stringResource(Res.string.save),
                        kind = DesignButtonKind.Filled,
                        enabled = parsedConfig != null,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        onClick = {
                            parsedConfig?.let {
                                raceRate2store.dispatch(RatRace2CardAction.UpdateConfig(it))
                                navigator?.pop()
                            }
                        },
                    )

                    if (clientVersion.version != "unknown" && clientVersion.details.isNotBlank()) {
                        Text(
                            text = clientVersion.details,
                            style = Design.type.monoMeta,
                            color = colors.scaffold.onSurfaceMuted,
                            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfigNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    DesignTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter(Char::isDigit)) },
        label = label,
        fieldHeight = 48.dp,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}
