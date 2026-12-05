package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.logic.PlayerMessage
import ua.vald_zx.game.rat.race.card.shared.BotProfile
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.card.shared.PlayerCard
import ua.vald_zx.game.rat.race.card.shared.PlayerLocation
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class DesignPlayersPanelRenderTest {

    private fun samplePlayers(): List<Player> = listOf(
        Player(
            id = "p1",
            boardId = "board-1",
            card = PlayerCard(name = "Влад", profession = "Інженер", salary = 6_000),
            cash = 14_500,
            deposit = 25_000,
            attrs = PlayerAttributes(color = 0xFF34D399),
            location = PlayerLocation(position = 4, trackId = CoreTrackIds.Inner),
        ),
        Player(
            id = "p2",
            boardId = "board-1",
            card = PlayerCard(name = "Олег", profession = "Лікар", salary = 9_000),
            cash = 180_000,
            deposit = 450_000,
            attrs = PlayerAttributes(color = 0xFF60A5FA),
            location = PlayerLocation(position = 12, trackId = CoreTrackIds.Outer),
            botProfile = BotProfile.SPECULATOR,
        ),
    )

    @Test
    fun playersPanelShowsStatusAndTriggersInteractions() = runComposeUiTest {
        val players = samplePlayers()
        var moneyTarget: String? = null
        var tradeTarget: String? = null
        var messageClicks = 0

        setContent {
            AppTheme(forceDark = true) {
                Box(
                    Modifier
                        .width(380.dp)
                        .background(Design.scaffold.background)
                        .padding(12.dp)
                ) {
                    DesignPlayersPanel(
                        players = players,
                        currentPlayerId = "p1",
                        activePlayerId = "p2",
                        canTradeAssets = true,
                        messageLog = mapOf("p2" to listOf(PlayerMessage(1L, "Забираю цей актив!"))),
                        onClose = {},
                        onSendMoney = { moneyTarget = it.id },
                        onTrade = { tradeTarget = it.id },
                        onSendMessage = { messageClicks++ },
                    )
                }
            }
        }
        waitForIdle()

        onNodeWithText("Send").performClick()
        onNodeWithText("Trade").performClick()
        assertEquals("p2", moneyTarget)
        assertEquals("p2", tradeTarget)

        val image = onAllNodes(isRoot()).onLast().captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/design-players-panel.png"))
    }
}
