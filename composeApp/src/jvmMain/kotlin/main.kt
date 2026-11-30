import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ua.vald_zx.game.rat.race.card.App
import ua.vald_zx.game.rat.race.card.BuildConfig
import ua.vald_zx.game.rat.race.card.di.LOCALHOST_API
import ua.vald_zx.game.rat.race.card.di.apiUrl
import ua.vald_zx.game.rat.race.card.storageKeyPrefix
import java.awt.Dimension

fun main() {
    storageKeyPrefix = System.getenv("storage").orEmpty()
    apiUrl = System.getenv("API_URL")?.takeIf { it.isNotBlank() }
        ?: BuildConfig.LOCAL_API_URL.ifBlank { LOCALHOST_API }
    application {
        Window(
            title = "Cashflow: Rat Race Edition",
            state = rememberWindowState(width = 1000.dp, height = 800.dp),
            onCloseRequest = ::exitApplication,
        ) {
            window.minimumSize = Dimension(1000, 800)
            App()
        }
    }
}
