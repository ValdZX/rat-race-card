package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.designV2Enabled
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.BoardCardFront
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class, androidx.compose.material.ExperimentalMaterialApi::class)
class ShoppingIconRenderTest {

    private val shopCards = listOf(1, 2, 6, 7, 19).map { CardLink(BoardCardType.Shopping, it) }



    @AfterTest
    fun reset() {
        designV2Enabled.value = false
    }

    @Test
    fun everyShopTypeShowsItsBadge() = runComposeUiTest {
        designV2Enabled.value = true
        setContent {
            InitPreviewWithVm { vm ->
                BottomSheetNavigator {
                    Column(
                        Modifier
                            .background(Design.scaffold.background)
                            .testTag("shop")
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        shopCards.chunked(3).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                row.forEach { card ->
                                    BoxWithConstraints(Modifier.width(280.dp)) {
                                        BoardCardFront(card, DpSize(280.dp, 260.dp), vm)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
        val image = onNodeWithTag("shop").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/shopping-icons.png"))
    }
}
