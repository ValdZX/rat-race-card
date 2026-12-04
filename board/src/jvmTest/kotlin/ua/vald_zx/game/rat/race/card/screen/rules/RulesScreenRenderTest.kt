package ua.vald_zx.game.rat.race.card.screen.rules

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import kotlinx.coroutines.runBlocking
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RulesScreenRenderTest {

    @Test
    fun darkRulesPageInUkrainian() = render(dark = true, name = "dark-uk", locale = Locale.forLanguageTag("uk-UA"))

    @Test
    fun lightRulesPageInEnglish() = render(dark = false, name = "light-en", locale = Locale.ENGLISH)

    @Test
    fun noRawIdentifiersReachThePlayer() = runComposeUiTest {
        setContent {
            AppTheme(forceDark = true) {
                Column(Modifier.width(400.dp)) { RulesBody(rememberScrollState()) }
            }
        }
        waitForIdle()
        listOf("core.", "rules_", "%%").forEach { raw ->
            val leaks = onAllNodesWithText(raw, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().size
            assertTrue(leaks == 0, "на сторінці правил видно «$raw» — $leaks вузлів")
        }
    }

    private fun render(dark: Boolean, name: String, locale: Locale) {
        val previous = Locale.getDefault()
        Locale.setDefault(locale)
        try {
            capturePages(dark, name)
        } finally {
            Locale.setDefault(previous)
        }
    }

    private fun capturePages(dark: Boolean, name: String) = runComposeUiTest {
        val scroll = ScrollState(0)
        setContent {
            AppTheme(forceDark = dark) {
                Column(
                    Modifier
                        .width(400.dp)
                        .fillMaxHeight()
                        .background(Design.scaffold.background)
                        .verticalScroll(scroll)
                        .padding(16.dp)
                        .testTag("rules")
                ) {
                    RulesBody(scroll)
                }
            }
        }
        waitForIdle()
        File("build").mkdirs()
        var page = 0
        do {
            val image = onNodeWithTag("rules").captureToImage().toAwtImage()
            ImageIO.write(image, "png", File("build/rules-$name-$page.png"))
            val before = scroll.value
            runOnIdle { runBlocking { scroll.scrollTo(scroll.value + image.height - 40) } }
            waitForIdle()
            page++
        } while (scroll.value != before && page < 20)
    }
}
