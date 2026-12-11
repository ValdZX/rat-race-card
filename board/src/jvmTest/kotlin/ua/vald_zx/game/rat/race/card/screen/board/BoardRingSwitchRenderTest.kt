package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.design.BoardPlayersOverlay
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.card.shared.PlayerCard
import ua.vald_zx.game.rat.race.card.shared.PlayerLocation
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class BoardRingSwitchRenderTest {

    private val player = Player(
        id = "me",
        boardId = "b",
        attrs = PlayerAttributes(0xFF3355AA, 0),
        card = PlayerCard(name = "Olena", profession = "Engineer", salary = 4900),
        location = PlayerLocation(position = 20, level = BoardLayer.INNER.level),
    )

    private val rival = Player(
        id = "rival",
        boardId = "b",
        attrs = PlayerAttributes(0xFFE0533D, 0),
        card = PlayerCard(name = "Taras", profession = "Doctor", salary = 9000),
        location = PlayerLocation(position = 12, level = BoardLayer.OUTER.level),
    )

    private val board = Board(
        id = "b",
        name = "b",
        loanLimit = 10_000,
        businessLimit = 10,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = setOf(player.id, rival.id),
        activePlayerId = rival.id,
    )

    @AfterTest
    fun reset() {
        viewedTrackOverride.value = null
        railInactiveTrackEnabled.value = true
    }

    @Test
    fun phoneSwitchesRingsWithAMorph() = renderSwitch(DpSize(420.dp, 640.dp), "phone")

    @Test
    fun desktopSwitchesRingsWithAMorph() = renderSwitch(DpSize(1000.dp, 640.dp), "desktop")

    private fun renderSwitch(size: DpSize, name: String) = runComposeUiTest {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalBoardPlayers provides MutableStateFlow(listOf(player, rival))) {
                AppTheme(forceDark = true) {
                    DesignBottomSheetNavigator {
                        Box(Modifier.size(size).auroraBackdrop(Design.colors).testTag("screen")) {
                            val vm = BoardViewModel(board, player, { error("офлайн-тест") })
                            Box(Modifier.fillMaxSize()) { BoardFragment(vm) }
                            BoardPlayersOverlay(vm)
                        }
                    }
                }
            }
        }
        settle()
        capture("build/board-ring-$name-inner.png")

        onNodeWithText("Outer").performClick()
        mainClock.advanceTimeBy(RING_HALFWAY_MILLIS)
        capture("build/board-ring-$name-morph.png")

        mainClock.advanceTimeBy(RING_SETTLE_MILLIS)
        settle()
        capture("build/board-ring-$name-outer.png")
        assertEquals(CoreTrackIds.Outer, viewedTrackOverride.value)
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

    private companion object {
        const val RING_HALFWAY_MILLIS = 300L
        const val RING_SETTLE_MILLIS = 900L
    }
}
