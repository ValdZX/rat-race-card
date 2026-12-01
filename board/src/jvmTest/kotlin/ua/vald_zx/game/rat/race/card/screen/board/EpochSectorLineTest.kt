package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.epoch_event_sectors
import ua.vald_zx.game.rat.race.card.shared.ShareSectors
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class EpochSectorLineTest {

    @Test
    fun everyCoreSectorHasAName() {
        ShareSectors.all.forEach { sector ->
            assertNotNull(sectorNameResource(sector), "сектор $sector показується гравцю як сирий id")
        }
    }

    @Test
    fun epochLineShowsSectorNamesAndSinglePercentSigns() = runComposeUiTest {
        setContent {
            AppTheme(forceDark = true) {
                Text(
                    text = stringResource(
                        Res.string.epoch_event_sectors,
                        sectorName(ShareSectors.TECH),
                        15,
                        sectorName(ShareSectors.AGRO),
                        10,
                    ),
                    modifier = Modifier.testTag("epoch"),
                )
            }
        }
        waitForIdle()
        val line = onNodeWithTag("epoch").fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)
            ?.joinToString { it.text }
            .orEmpty()

        assertTrue("+15%" in line, "очікував «+15%» у «$line»")
        assertFalse("%%" in line, "гравець бачить подвоєний відсоток: «$line»")
        assertFalse("core." in line, "гравець бачить id сектора замість назви: «$line»")
    }
}
