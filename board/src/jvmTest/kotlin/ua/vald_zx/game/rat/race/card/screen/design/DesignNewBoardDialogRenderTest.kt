package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.InflationSettings
import ua.vald_zx.game.rat.race.card.shared.OuterCircleConditions
import ua.vald_zx.game.rat.race.card.shared.VictoryConditions
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DesignNewBoardDialogRenderTest {

    private class Created(
        val name: String,
        val loanLimit: Long,
        val businessLimit: Long,
        val transportBonus: Boolean,
        val outerCircle: OuterCircleConditions,
        val victory: VictoryConditions,
        val generation: BoardGeneration,
        val inflation: InflationSettings,
    )

    @Test
    fun classicFormDefaultsTravelToTheServerCall() = runComposeUiTest {
        var created: Created? = null
        setContent {
            AppTheme(forceDark = true) {
                Box(
                    Modifier
                        .width(420.dp)
                        .height(780.dp)
                        .background(Design.scaffold.background)
                        .testTag("screen")
                ) {
                    DesignCreateBoard(
                        initialMode = BoardCreationMode.CLASSIC,
                        onBack = {},
                        onCreate = { name, loan, business, bonus, outer, victory, generation, inflation, _ ->
                            created = Created(name, loan, business, bonus, outer, victory, generation, inflation)
                        },
                    )
                }
            }
        }
        waitForIdle()

        onNodeWithText("Create Table").performClick()
        assertNull(created)

        onAllNodes(hasSetTextAction()).onFirst().performTextInput("Пʼятничні перегони")
        onNodeWithText("Advanced settings").performScrollTo().performClick()
        onNodeWithText("Plane required").performScrollTo().performClick()
        onNodeWithText("Create Table").performClick()

        val result = requireNotNull(created)
        assertEquals("Пʼятничні перегони", result.name)
        assertEquals(10_000L, result.loanLimit)
        assertEquals(10L, result.businessLimit)
        assertTrue(result.transportBonus)
        assertEquals(50_000L, result.outerCircle.minimumCashFlow)
        assertEquals(2_000_000L, result.outerCircle.minimumAccountBalance)
        assertTrue(result.outerCircle.apartmentRequired)
        assertEquals(20_000_000L, result.victory.minimumAccountBalance)
        assertTrue(result.victory.dreamRequired)
        assertEquals(false, result.victory.planeRequired)
        assertEquals(false, result.generation.enabled)
        assertEquals(InflationSettings(), result.inflation)
    }

    @Test
    fun inflationSettingsTravelToTheServerCall() = runComposeUiTest {
        var created: Created? = null
        setContent {
            AppTheme(forceDark = true) {
                Box(
                    Modifier
                        .width(420.dp)
                        .height(780.dp)
                        .background(Design.scaffold.background)
                ) {
                    DesignCreateBoard(
                        initialMode = BoardCreationMode.CLASSIC,
                        onBack = {},
                        onCreate = { name, loan, business, bonus, outer, victory, generation, inflation, _ ->
                            created = Created(name, loan, business, bonus, outer, victory, generation, inflation)
                        },
                    )
                }
            }
        }
        waitForIdle()

        onAllNodes(hasSetTextAction()).onFirst().performTextInput("Інфляційна партія")
        onNodeWithText("Advanced settings").performScrollTo().performClick()
        onNodeWithText("Enable inflation").performScrollTo().performClick()
        onNodeWithText("Create Table").performClick()

        val inflation = requireNotNull(created).inflation
        assertTrue(inflation.enabled)
        assertEquals(5L, inflation.periodRatePercent)
        assertEquals(50L, inflation.salaryIndexationPercent)
    }

    @Test
    fun aiPresetAutoFillsNameAndPrompt() = runComposeUiTest {
        var created: Created? = null
        setContent {
            AppTheme(forceDark = true) {
                Box(
                    Modifier
                        .width(420.dp)
                        .height(780.dp)
                        .background(Design.scaffold.background)
                ) {
                    DesignCreateBoard(
                        initialMode = BoardCreationMode.AI_WORLD,
                        onBack = {},
                        onCreate = { name, loan, business, bonus, outer, victory, generation, inflation, _ ->
                            created = Created(name, loan, business, bonus, outer, victory, generation, inflation)
                        },
                    )
                }
            }
        }
        waitForIdle()

        onNodeWithText("Mars Colony").performScrollTo().performClick()
        onNodeWithText("Create Table").performClick()

        val result = requireNotNull(created)
        assertEquals("Mars Colony", result.name)
        assertTrue(result.generation.enabled)
        assertTrue(result.generation.describesWorld)
        assertTrue(result.generation.prompt.contains("Mars"))
    }

    @Test
    fun screenRenders() = runComposeUiTest {
        setContent {
            AppTheme(forceDark = true) {
                Box(
                    Modifier
                        .width(420.dp)
                        .height(780.dp)
                        .background(Design.scaffold.background)
                        .testTag("screen")
                ) {
                    DesignCreateBoard(onBack = {}, onCreate = { _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        waitForIdle()
        val image = onAllNodes(isRoot()).onLast().captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/design-new-board.png"))
    }
}
