package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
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
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.BoardCardFront
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.time.Clock

@OptIn(ExperimentalTestApi::class, androidx.compose.material.ExperimentalMaterialApi::class)
class DesignCardFacesRenderTest {

    private val dealCards = listOf(
        CardLink(BoardCardType.Chance, 96),
        CardLink(BoardCardType.Chance, 16),
        CardLink(BoardCardType.Chance, 61),
        CardLink(BoardCardType.SmallBusiness, 1),
        CardLink(BoardCardType.MediumBusiness, 1),
        CardLink(BoardCardType.BigBusiness, 1),
    )

    private val eventCards = listOf(
        CardLink(BoardCardType.Expenses, 1),
        CardLink(BoardCardType.Shopping, 1),
        CardLink(BoardCardType.Deputy, 1),
        CardLink(BoardCardType.Chance, 1),
        CardLink(BoardCardType.Chance, 134),
        CardLink(BoardCardType.EventStore, 1),
    )

    @Test
    fun dealCardsDark() = runComposeUiTest { renderCards(dealCards, dark = true, "build/card-faces-deals-dark.png") }

    @Test
    fun dealCardsLight() = runComposeUiTest { renderCards(dealCards, dark = false, "build/card-faces-deals-light.png") }

    @Test
    fun eventCardsDark() = runComposeUiTest { renderCards(eventCards, dark = true, "build/card-faces-events-dark.png") }

    @Test
    fun eventCardsLight() = runComposeUiTest { renderCards(eventCards, dark = false, "build/card-faces-events-light.png") }

    private fun ComposeUiTest.renderCards(cards: List<CardLink>, dark: Boolean, target: String) {
        setContent {
            InitPreviewWithVm(board = activeBoard()) { vm ->
                AppTheme(forceDark = dark) {
                    BottomSheetNavigator {
                        Column(
                            Modifier
                                .background(Design.scaffold.background)
                                .testTag("cards")
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            cards.chunked(3).forEach { row ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    row.forEach { card ->
                                        BoxWithConstraints(Modifier.width(CARD_WIDTH)) {
                                            BoardCardFront(card = card, size = DpSize(CARD_WIDTH, 0.dp), vm = vm)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val image = onNodeWithTag("cards").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File(target))
    }

    private fun activeBoard() = Board(
        name = "",
        loanLimit = 0,
        businessLimit = 0,
        createDateTime = Clock.System.now().toLocalDateTime(TimeZone.UTC),
        id = "",
        cards = emptyMap(),
        canTakeCard = emptyList(),
        playerIds = setOf(""),
        activePlayerId = "",
    )

    private companion object {
        val CARD_WIDTH = 300.dp
    }
}
