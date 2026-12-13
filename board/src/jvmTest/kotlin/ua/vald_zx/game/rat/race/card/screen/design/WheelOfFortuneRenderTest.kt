package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.WheelOfFortuneCardBody
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.wheelTargetRotation
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.WheelSpinResult
import ua.vald_zx.game.rat.race.card.shared.defaultWheelSectors
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class WheelOfFortuneRenderTest {

    @Test
    fun targetRotationAlignsEverySectorCenterUnderTopPointer() {
        val count = 8
        val sweep = 360f / count
        for (index in 0 until count) {
            val target = wheelTargetRotation(index, count)
            val sliceCenter = index * sweep + sweep / 2f
            val finalAngle = ((sliceCenter + target) % 360f + 360f) % 360f
            assertTrue(
                abs(finalAngle - 270f) < 0.01f,
                "сектор $index зупинився під кутом $finalAngle замість 270°",
            )
        }
    }

    @Test
    fun rendersWheelCardInIdleAndRevealedStates() = runComposeUiTest {
        mainClock.autoAdvance = false
        val sectors = defaultWheelSectors(1000)
        val card = BoardCard.Chance.WheelOfFortune(
            name = "Колесо фортуни",
            description = "Крутіть барабан та випробовуйте удачу!",
            entryCost = 1000,
            sectors = sectors,
        )
        val jackpotResult = WheelSpinResult(
            playerId = "p1",
            cardId = 140,
            sectorIndex = 0,
            sector = sectors[0],
            cashDelta = 4000,
            loanDelta = 0,
        )
        setContent {
            AppTheme(forceDark = true) {
                Row(
                    modifier = Modifier
                        .background(Design.scaffold.background)
                        .padding(16.dp)
                        .testTag("wheel-cards"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(300.dp)
                            .wrapContentHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Design.scaffold.surface2),
                    ) {
                        WheelOfFortuneCardBody(
                            cardId = 139,
                            card = card,
                            spinResult = null,
                            isActivePlayer = true,
                            canAffordSpin = true,
                            isBusy = false,
                            onSpin = {},
                            onSkip = {},
                            onDone = {},
                        )
                    }
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(560.dp)
                            .wrapContentHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Design.scaffold.surface2),
                    ) {
                        WheelOfFortuneCardBody(
                            cardId = 140,
                            card = card,
                            spinResult = jackpotResult,
                            isActivePlayer = true,
                            canAffordSpin = true,
                            isBusy = false,
                            onSpin = {},
                            onSkip = {},
                            onDone = {},
                        )
                    }
                }
            }
        }
        mainClock.advanceTimeBy(4000)
        waitForIdle()
        val image = onNodeWithTag("wheel-cards").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/wheel-of-fortune.png"))
    }
}
