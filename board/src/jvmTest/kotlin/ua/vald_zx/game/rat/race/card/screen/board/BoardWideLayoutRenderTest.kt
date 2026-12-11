package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.WindowLayout
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.design.DesignPlayerSidePanel
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.Business
import ua.vald_zx.game.rat.race.card.shared.BusinessType
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.card.shared.PlayerCard
import ua.vald_zx.game.rat.race.card.shared.PlayerLocation
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class BoardWideLayoutRenderTest {

    private val player = Player(
        id = "me",
        boardId = "b",
        attrs = PlayerAttributes(0xFF3355AA, 0),
        card = PlayerCard(name = "Olena", profession = "Engineer", salary = 4900),
        location = PlayerLocation(position = 20, level = BoardLayer.INNER.level),
        cash = 15_700,
        businesses = listOf(Business(BusinessType.SMALL, "Coffee kiosk", 12_000, 900)),
    )

    private val board = Board(
        id = "b",
        name = "b",
        loanLimit = 10_000,
        businessLimit = 10,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = setOf(player.id),
        activePlayerId = player.id,
        canRoll = true,
    )

    @Test
    fun desktop() = renderWide(DpSize(1024.dp, 700.dp), "build/board-wide-desktop.png")

    @Test
    fun landscapePhone() = renderWide(DpSize(820.dp, 380.dp), "build/board-wide-landscape.png")

    private fun renderWide(size: DpSize, target: String) = runComposeUiTest {
        mainClock.autoAdvance = false
        val layout = WindowLayout(size.width, size.height)
        setContent {
            CompositionLocalProvider(LocalBoardPlayers provides MutableStateFlow(listOf(player))) {
                AppTheme(forceDark = true) {
                    DesignBottomSheetNavigator {
                        Box(Modifier.size(size).auroraBackdrop(Design.colors).testTag("screen")) {
                            val vm = BoardViewModel(board, player, { error("офлайн-тест") })
                            Row {
                                Box(Modifier.weight(1f).fillMaxHeight()) { BoardFragment(vm) }
                                DesignPlayerSidePanel(vm, Modifier.width(layout.sidePaneWidth).fillMaxHeight())
                            }
                        }
                    }
                }
            }
        }
        settle()
        capture(target)
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeByFrame()
        waitForIdle()
    }

    private fun ComposeUiTest.capture(target: String) {
        val image = onNodeWithTag("screen").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File(target))
    }
}
