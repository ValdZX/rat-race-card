package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.designV2Enabled
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DeckBrowserRenderTest {

    @AfterTest
    fun reset() {
        designV2Enabled.value = false
    }

    @Test
    fun everyDeckGetsATabAndListsItsCards() = runComposeUiTest {
        designV2Enabled.value = true
        setContent {
            InitPreviewWithVm { vm ->
                Box(Modifier.size(420.dp, 760.dp).testTag("decks")) {
                    Navigator(DeckBrowserScreen(vm)) { CurrentScreen() }
                }
            }
        }
        waitForIdle()

        onNodeWithText("Shopping", substring = true).assertExists()
        onNodeWithText("Market", substring = true).assertExists()
        onAllNodes(hasText("#1")).onFirst().assertExists()

        onAllNodes(hasText("Випадковий заробіток", substring = true)).onFirst().assertExists()
        capture("build/deck-browser-chance.png")

        onNodeWithText("Small Business", substring = true).performClick()
        waitForIdle()

        onAllNodes(hasText("Трав'яна лавка", substring = true)).onFirst().assertExists()
        capture("build/deck-browser-small-business.png")
    }

    private fun androidx.compose.ui.test.ComposeUiTest.capture(target: String) {
        val image = onNodeWithTag("decks").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File(target))
    }
}
