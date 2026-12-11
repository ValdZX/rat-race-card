package ua.vald_zx.game.rat.race.card.screen.second

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resources.*
import kotlin.io.encoding.Base64

class ImportScreen : Screen {
    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val navigator = LocalNavigator.current
        val colors = Design.colors
        var invalidData by remember { mutableStateOf(false) }
        var base64Card by remember { mutableStateOf("") }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackdrop(colors)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(20.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NavigationBackButton(onClick = { navigator?.pop() })
                    Text(
                        text = stringResource(Res.string.import_card),
                        style = Design.type.title,
                        color = colors.scaffold.onSurface,
                    )
                }
                DesignTextField(
                    value = base64Card,
                    onValueChange = { base64Card = it },
                    label = stringResource(Res.string.card_code),
                    placeholder = stringResource(Res.string.card_code),
                    singleLine = false,
                    minLines = 4,
                    maxLines = 8,
                    textStyle = Design.type.monoMeta,
                )
                DesignButton(
                    text = stringResource(Res.string.import_card_label),
                    kind = DesignButtonKind.Filled,
                    enabled = base64Card.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        runCatching {
                            val importedState: RatRace2CardState =
                                Json.decodeFromString(Base64.decode(base64Card.trim()).decodeToString())
                            raceRate2store.dispatch(RatRace2CardAction.LoadState(importedState))
                            navigator?.popUntil { screen -> screen is RaceRate2Screen }
                        }.onFailure {
                            invalidData = true
                        }
                    },
                )
            }
        }

        if (invalidData) {
            DesignMessageDialog(
                title = stringResource(Res.string.import_data),
                message = stringResource(Res.string.wrong_import_data),
                onDismissRequest = { invalidData = false },
                confirmLabel = stringResource(Res.string.ok),
                onConfirm = { invalidData = false },
            )
        }
    }
}
