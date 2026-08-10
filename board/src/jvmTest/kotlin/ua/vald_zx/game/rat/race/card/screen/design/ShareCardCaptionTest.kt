package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.designV2Enabled
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.BoardCardFront
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, androidx.compose.material.ExperimentalMaterialApi::class)
class ShareCardCaptionTest {

    private val shareCards = listOf(
        CardLink(BoardCardType.Chance, 61),
        CardLink(BoardCardType.EventStore, 1),
    )

    private val namedShareBoard = Board(
        id = "b",
        name = "b",
        loanLimit = 0,
        businessLimit = 0,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        generatedCards = mapOf(
            BoardCardType.Chance to mapOf(
                61 to BoardCard.Chance.Shares(
                    name = "Нафтогаз",
                    description = "Держкомпанія виходить на біржу.",
                    price = 80,
                    maxCount = 800,
                    sharesType = "energy",
                ),
            ),
            BoardCardType.EventStore to mapOf(
                1 to BoardCard.EventStore.Shares(
                    name = "Шевченка-ГазПром",
                    description = "Котирування стрімко злітають угору.",
                    price = 2_800,
                    sharesType = "energy",
                ),
            ),
        ),
    )

    @AfterTest
    fun reset() {
        designV2Enabled.value = false
    }

    @Test
    fun aCompanyNameNeverHidesThatTheCardIsAboutShares() = runComposeUiTest {
        designV2Enabled.value = true
        setContent {
            InitPreviewWithVm(board = namedShareBoard) { vm ->
                BottomSheetNavigator {
                    Row(
                        Modifier
                            .background(Design.scaffold.background)
                            .testTag("shares")
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        shareCards.forEach { card ->
                            BoxWithConstraints(Modifier.width(280.dp)) {
                                BoardCardFront(card, DpSize(280.dp, 300.dp), vm)
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()

        onNodeWithText("Нафтогаз").assertExists()
        onNodeWithText("Шевченка-ГазПром").assertExists()
        onAllNodes(hasText("SHARES")).assertCountEquals(2)

        val image = onNodeWithTag("shares").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/share-cards.png"))
    }
}
