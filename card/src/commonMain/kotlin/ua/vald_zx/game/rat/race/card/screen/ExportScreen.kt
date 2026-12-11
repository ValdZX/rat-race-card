package ua.vald_zx.game.rat.race.card.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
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
import ua.vald_zx.game.rat.race.card.design.DesignTextField
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.card_code
import ua.vald_zx.game.rat.race.card.resources.copy
import ua.vald_zx.game.rat.race.card.resources.export_card
import ua.vald_zx.game.rat.race.card.resources.send
import ua.vald_zx.game.rat.race.card.share
import kotlin.io.encoding.Base64

class ExportScreen : Screen {
    @Suppress("DEPRECATION")
    @Composable
    override fun Content() {
        val raceRate2store = koinInject<RatRace2CardStore>()
        val state by raceRate2store.observeState().collectAsState()
        val navigator = LocalNavigator.current
        val colors = Design.colors
        val clipboardManager = LocalClipboardManager.current
        val base64Card = remember(state) {
            Base64.encode(Json.encodeToString(state).encodeToByteArray())
        }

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
                        text = stringResource(Res.string.export_card),
                        style = Design.type.title,
                        color = colors.scaffold.onSurface,
                    )
                }
                DesignTextField(
                    value = base64Card,
                    onValueChange = {},
                    label = stringResource(Res.string.card_code),
                    singleLine = false,
                    minLines = 4,
                    maxLines = 8,
                    textStyle = Design.type.monoMeta,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DesignButton(
                        text = stringResource(Res.string.send),
                        kind = DesignButtonKind.Filled,
                        enabled = base64Card.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        onClick = { share(base64Card) },
                    )
                    DesignButton(
                        text = stringResource(Res.string.copy),
                        kind = DesignButtonKind.Tonal,
                        enabled = base64Card.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        onClick = { clipboardManager.setText(AnnotatedString(base64Card)) },
                    )
                }
            }
        }
    }
}
