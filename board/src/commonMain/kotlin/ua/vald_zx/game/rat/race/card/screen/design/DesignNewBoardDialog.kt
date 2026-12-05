package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.AmountTransformation
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.getDigits
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Dice
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.InflationSettings
import ua.vald_zx.game.rat.race.card.shared.OuterCircleConditions
import ua.vald_zx.game.rat.race.card.shared.VictoryConditions
import ua.vald_zx.game.rat.race.card.shared.expectedMinutes

enum class BoardCreationMode {
    AI_WORLD,
    CLASSIC,
}

data class WorldPreset(
    val titleRes: StringResource,
    val promptRes: StringResource,
)

val worldPresets: List<WorldPreset> = listOf(
    WorldPreset(Res.string.world_preset_cyber_kyiv_title, Res.string.world_preset_cyber_kyiv_prompt),
    WorldPreset(Res.string.world_preset_odesa_title, Res.string.world_preset_odesa_prompt),
    WorldPreset(Res.string.world_preset_mars_title, Res.string.world_preset_mars_prompt),
    WorldPreset(Res.string.world_preset_arcane_london_title, Res.string.world_preset_arcane_london_prompt),
    WorldPreset(Res.string.world_preset_medieval_port_title, Res.string.world_preset_medieval_port_prompt),
    WorldPreset(Res.string.world_preset_silicon_valley_title, Res.string.world_preset_silicon_valley_prompt),
    WorldPreset(Res.string.world_preset_neo_tokyo_title, Res.string.world_preset_neo_tokyo_prompt),
    WorldPreset(Res.string.world_preset_carpathians_title, Res.string.world_preset_carpathians_prompt),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignCreateBoard(
    isLoading: Boolean = false,
    initialMode: BoardCreationMode = BoardCreationMode.AI_WORLD,
    onBack: () -> Unit,
    onCreate: (
        name: String,
        loanLimit: Long,
        businessLimit: Long,
        transportMovementBonusEnabled: Boolean,
        outerCircleConditions: OuterCircleConditions,
        victoryConditions: VictoryConditions,
        generation: BoardGeneration,
        inflation: InflationSettings,
        difficulty: GameDifficulty,
    ) -> Unit,
) {
    var mode by remember { mutableStateOf(initialMode) }
    var name by remember { mutableStateOf("") }
    var autoFilledName by remember { mutableStateOf<String?>(null) }
    var worldPrompt by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf(GameDifficulty.STANDARD) }
    var advancedExpanded by remember { mutableStateOf(false) }

    var loanLimit by remember { mutableStateOf("10000") }
    var businessLimit by remember { mutableStateOf("10") }
    var transportBonus by remember { mutableStateOf(true) }
    var minimumCashFlow by remember { mutableStateOf("50000") }
    var minimumAccountBalance by remember { mutableStateOf("2000000") }
    var apartmentRequired by remember { mutableStateOf(true) }
    var carRequired by remember { mutableStateOf(true) }
    var victoryAccountBalance by remember { mutableStateOf("20000000") }
    var dreamRequired by remember { mutableStateOf(true) }
    var planeRequired by remember { mutableStateOf(true) }
    var estateRequired by remember { mutableStateOf(true) }
    var inflationEnabled by remember { mutableStateOf(false) }
    var inflationRate by remember { mutableStateOf("5") }
    var salaryIndexation by remember { mutableStateOf("50") }

    val generateCards = mode == BoardCreationMode.AI_WORLD
    val amounts = if (generateCards) {
        emptyList()
    } else {
        listOf(loanLimit, businessLimit, minimumCashFlow, minimumAccountBalance, victoryAccountBalance)
    }
    val complete = name.isNotBlank() && amounts.none { it.isEmpty() }
    val resolvedPresets = worldPresets.map { preset ->
        stringResource(preset.titleRes) to stringResource(preset.promptRes)
    }

    val applyPreset: (String, String) -> Unit = { title, prompt ->
        playUiTap()
        worldPrompt = prompt
        if (name.isBlank() || name == autoFilledName) {
            name = title
            autoFilledName = title
        }
    }

    val colors = Design.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.scaffold.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                NavigationBackButton(onClick = onBack)
                Text(
                    text = stringResource(Res.string.new_table),
                    style = Design.type.title,
                    color = colors.scaffold.onSurface,
                )
                Spacer(Modifier.size(40.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DesignSegmented(
                    options = BoardCreationMode.entries,
                    selected = mode,
                    label = {
                        when (it) {
                            BoardCreationMode.AI_WORLD -> stringResource(Res.string.board_mode_ai)
                            BoardCreationMode.CLASSIC -> stringResource(Res.string.board_mode_classic)
                        }
                    },
                    onSelect = { mode = it },
                )

                SectionCard {
                    DesignTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (it != autoFilledName) autoFilledName = null
                        },
                        label = stringResource(Res.string.table_name),
                    )

                    if (generateCards) {
                        DesignTextField(
                            value = worldPrompt,
                            onValueChange = { worldPrompt = it },
                            label = stringResource(Res.string.world_idea_label),
                            placeholder = stringResource(Res.string.world_idea_placeholder),
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(Res.string.world_presets_label),
                                style = Design.type.label,
                                color = colors.scaffold.onSurfaceMuted,
                            )
                            Row(
                                modifier = Modifier
                                    .clip(DesignShapes.sm)
                                    .background(colors.scaffold.surface3)
                                    .border(1.dp, colors.scaffold.accent.copy(alpha = 0.5f), DesignShapes.sm)
                                    .clickableSingle {
                                        val candidates = resolvedPresets.filter { (_, p) -> p != worldPrompt }
                                        val (title, prompt) = (candidates.ifEmpty { resolvedPresets }).random()
                                        applyPreset(title, prompt)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Images.Dice,
                                    contentDescription = null,
                                    tint = colors.scaffold.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.world_surprise_me),
                                    style = Design.type.label,
                                    color = colors.scaffold.accent,
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            resolvedPresets.forEach { (title, prompt) ->
                                val isSelected = worldPrompt.trim() == prompt
                                Box(
                                    modifier = Modifier
                                        .clip(DesignShapes.sm)
                                        .background(
                                            if (isSelected) colors.scaffold.accent else colors.scaffold.surface3
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) colors.scaffold.accent else colors.scaffold.outline,
                                            shape = DesignShapes.sm,
                                        )
                                        .clickableSingle { applyPreset(title, prompt) }
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = Design.type.label,
                                        color = if (isSelected) {
                                            colors.scaffold.onAccent
                                        } else {
                                            colors.scaffold.onSurface
                                        },
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(Res.string.world_idea_hint),
                            style = Design.type.label,
                            color = colors.scaffold.onSurfaceMuted,
                        )
                    }
                }

                SectionCard {
                    DesignSectionTitle(stringResource(Res.string.difficulty))
                    DesignSegmented(
                        options = GameDifficulty.entries,
                        selected = difficulty,
                        label = { it.title() },
                        onSelect = { difficulty = it },
                    )
                    Text(
                        text = difficulty.hint(),
                        style = Design.type.label,
                        color = colors.scaffold.onSurfaceMuted,
                    )
                    Text(
                        text = stringResource(
                            Res.string.predicted_length,
                            difficulty.expectedMinutes(PREDICTION_PLAYERS).asTableTime(),
                            PREDICTION_PLAYERS,
                        ),
                        style = Design.type.label,
                        color = colors.scaffold.onSurface,
                    )
                }

                SectionCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickableSingle { advancedExpanded = !advancedExpanded },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            DesignSectionTitle(stringResource(Res.string.advanced_settings))
                            if (!advancedExpanded && inflationEnabled) {
                                Text(
                                    text = "${stringResource(Res.string.inflation)} $inflationRate%",
                                    style = Design.type.label,
                                    color = colors.scaffold.accent,
                                )
                            }
                        }
                        Icon(
                            imageVector = if (advancedExpanded) {
                                Icons.Default.KeyboardArrowUp
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = null,
                            tint = colors.scaffold.onSurfaceMuted,
                        )
                    }

                    if (advancedExpanded) {
                        HorizontalDivider(color = colors.scaffold.outline)
                        DesignToggleRow(
                            label = stringResource(Res.string.inflation_enabled),
                            checked = inflationEnabled,
                            onCheckedChange = { inflationEnabled = it },
                        )
                        Text(
                            text = stringResource(Res.string.inflation_hint),
                            style = Design.type.label,
                            color = colors.scaffold.onSurfaceMuted,
                        )
                        if (inflationEnabled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(Modifier.weight(1f)) {
                                    PercentField(stringResource(Res.string.inflation_rate), inflationRate) {
                                        inflationRate = it
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    PercentField(stringResource(Res.string.salary_indexation_rate), salaryIndexation) {
                                        salaryIndexation = it
                                    }
                                }
                            }
                        }

                        if (!generateCards) {
                            HorizontalDivider(color = colors.scaffold.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(Modifier.weight(1f)) {
                                    AmountField(stringResource(Res.string.loanLimit), loanLimit) { loanLimit = it }
                                }
                                Box(Modifier.weight(1f)) {
                                    AmountField(stringResource(Res.string.businessLimit), businessLimit) {
                                        businessLimit = it
                                    }
                                }
                            }
                            DesignToggleRow(
                                label = stringResource(Res.string.transport_movement_bonus),
                                checked = transportBonus,
                                onCheckedChange = { transportBonus = it },
                            )

                            DesignSectionTitle(stringResource(Res.string.outer_circle_conditions))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(Modifier.weight(1f)) {
                                    AmountField(stringResource(Res.string.minimum_cash_flow), minimumCashFlow) {
                                        minimumCashFlow = it
                                    }
                                }
                                Box(Modifier.weight(1f)) {
                                    AmountField(
                                        stringResource(Res.string.minimum_account_balance),
                                        minimumAccountBalance,
                                    ) {
                                        minimumAccountBalance = it
                                    }
                                }
                            }
                            DesignToggleRow(
                                label = stringResource(Res.string.apartment_required),
                                checked = apartmentRequired,
                                onCheckedChange = { apartmentRequired = it },
                            )
                            DesignToggleRow(
                                label = stringResource(Res.string.car_required),
                                checked = carRequired,
                                onCheckedChange = { carRequired = it },
                            )

                            DesignSectionTitle(stringResource(Res.string.victory_conditions))
                            AmountField(stringResource(Res.string.victory_account_balance), victoryAccountBalance) {
                                victoryAccountBalance = it
                            }
                            DesignToggleRow(
                                label = stringResource(Res.string.dream_required),
                                checked = dreamRequired,
                                onCheckedChange = { dreamRequired = it },
                            )
                            DesignToggleRow(
                                label = stringResource(Res.string.plane_required),
                                checked = planeRequired,
                                onCheckedChange = { planeRequired = it },
                            )
                            DesignToggleRow(
                                label = stringResource(Res.string.estate_required),
                                checked = estateRequired,
                                onCheckedChange = { estateRequired = it },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            HorizontalDivider(color = colors.scaffold.outline)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                DesignButton(
                    text = stringResource(Res.string.create_table),
                    modifier = Modifier.fillMaxWidth(),
                    kind = DesignButtonKind.Filled,
                    enabled = complete && !isLoading,
                    disabledReason = stringResource(Res.string.fill_all_fields),
                    onClick = {
                        onCreate(
                            name.trim(),
                            loanLimit.toLong(),
                            businessLimit.toLong(),
                            transportBonus,
                            OuterCircleConditions(
                                minimumCashFlow = minimumCashFlow.toLong(),
                                apartmentRequired = apartmentRequired,
                                carRequired = carRequired,
                                minimumAccountBalance = minimumAccountBalance.toLong(),
                            ),
                            VictoryConditions(
                                dreamRequired = dreamRequired,
                                planeRequired = planeRequired,
                                estateRequired = estateRequired,
                                minimumAccountBalance = victoryAccountBalance.toLong(),
                            ),
                            BoardGeneration(
                                enabled = generateCards,
                                prompt = worldPrompt.trim(),
                            ),
                            if (inflationEnabled) {
                                InflationSettings(
                                    enabled = true,
                                    periodRatePercent = inflationRate.toLongOrNull() ?: 0,
                                    salaryIndexationPercent = salaryIndexation.toLongOrNull() ?: 0,
                                )
                            } else {
                                InflationSettings()
                            },
                            difficulty,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    val colors = Design.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.lg)
            .background(colors.scaffold.surface2)
            .border(1.dp, colors.scaffold.outline, DesignShapes.lg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun AmountField(label: String, value: String, onValueChange: (String) -> Unit) {
    DesignTextField(
        value = value,
        onValueChange = { onValueChange(it.getDigits()) },
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        visualTransformation = AmountTransformation,
    )
}

@Composable
private fun PercentField(label: String, value: String, onValueChange: (String) -> Unit) {
    DesignTextField(
        value = value,
        onValueChange = { onValueChange(it.getDigits().take(3)) },
        label = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

private const val PREDICTION_PLAYERS = 4
