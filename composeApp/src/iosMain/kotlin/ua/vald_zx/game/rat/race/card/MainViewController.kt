package ua.vald_zx.game.rat.race.card

import androidx.compose.ui.window.ComposeUIViewController
import ua.vald_zx.game.rat.race.card.di.LOCALHOST_API
import ua.vald_zx.game.rat.race.card.di.apiUrl
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
@Suppress("unused")
fun MainViewController() = ComposeUIViewController {
    if (Platform.isDebugBinary) {
        apiUrl = BuildConfig.LOCAL_API_URL.ifBlank { LOCALHOST_API }
    }
    App()
}
