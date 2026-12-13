package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import ua.vald_zx.game.rat.race.card.components.preview.InitPreviewWithVm
import ua.vald_zx.game.rat.race.card.screen.board.DebugScreen
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class DebugScreenRenderTest {

    @Test
    fun debugScreenOpensInsideBottomSheetWithoutInfiniteHeightCrash() = runComposeUiTest {
        setContent {
            AppTheme(forceDark = true) {
                InitPreviewWithVm { vm ->
                    Box(Modifier.size(500.dp, 800.dp)) {
                        DesignBottomSheetNavigator {
                            DebugScreen(vm).Content()
                        }
                    }
                }
            }
        }
        waitForIdle()
    }
}
