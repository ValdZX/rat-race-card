import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window
import ua.vald_zx.game.rat.race.card.App
import ua.vald_zx.game.rat.race.card.BuildConfig
import ua.vald_zx.game.rat.race.card.di.LOCALHOST_API
import ua.vald_zx.game.rat.race.card.di.apiUrl

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val host = window.location.hostname
    if (host == "localhost" || host == "127.0.0.1") {
        apiUrl = BuildConfig.LOCAL_API_URL.ifBlank { LOCALHOST_API }
    }
    println(
        "Rat race client v${BuildConfig.APP_VERSION} (${BuildConfig.BUILD_COMMIT}) built ${BuildConfig.BUILD_TIME} -> $apiUrl"
    )
    ComposeViewport(document.body!!) {
        App()
    }
}
