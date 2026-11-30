package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.ConditionMark
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ConditionMarkRenderTest {

    @Test
    fun conditionsShowADrawnMarkInsteadOfAMissingGlyph() = runComposeUiTest {
        setContent {
            AppTheme(forceDark = true) {
                Column(
                    Modifier
                        .size(360.dp, 170.dp)
                        .background(Design.scaffold.surface1)
                        .testTag("conditions")
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        true to "Cash Flow: 21 428 \u20b4 / 55 125 \u20b4",
                        false to "\u041f\u043e\u0442\u0440\u0456\u0431\u043d\u0430 \u043a\u0443\u043f\u043b\u0435\u043d\u0430 \u043a\u0432\u0430\u0440\u0442\u0438\u0440\u0430",
                        false to "\u041f\u043e\u0442\u0440\u0456\u0431\u043d\u0430 \u043a\u0443\u043f\u043b\u0435\u043d\u0430 \u043c\u0430\u0448\u0438\u043d\u0430",
                        true to (60..65).asTableTime(),
                    ).forEach { (done, text) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ConditionMark(
                                done = done,
                                color = if (done) Design.scaffold.accent else Design.scaffold.onSurfaceMuted,
                            )
                            Text(
                                text = text,
                                style = Design.type.body,
                                color = if (done) Design.scaffold.onSurface else Design.scaffold.onSurfaceMuted,
                            )
                        }
                    }
                }
            }
        }
        waitForIdle()

        val image = onNodeWithTag("conditions").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/condition-marks.png"))
    }
}
