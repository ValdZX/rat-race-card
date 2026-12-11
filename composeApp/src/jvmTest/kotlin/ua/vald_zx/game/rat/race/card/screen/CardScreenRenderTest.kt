package ua.vald_zx.game.rat.race.card.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.CurrentScreen
import cafe.adriel.voyager.navigator.Navigator
import io.github.sudarshanmhasrup.localina.api.LocalinaApp
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.dsl.koinConfiguration
import ua.vald_zx.game.rat.race.card.beans.Business
import ua.vald_zx.game.rat.race.card.beans.BusinessType
import ua.vald_zx.game.rat.race.card.beans.Fund
import ua.vald_zx.game.rat.race.card.beans.Land
import ua.vald_zx.game.rat.race.card.beans.Shares
import ua.vald_zx.game.rat.race.card.beans.SharesType
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import ua.vald_zx.game.rat.race.card.di.boardModule
import ua.vald_zx.game.rat.race.card.di.cardModule
import ua.vald_zx.game.rat.race.card.di.coreModule
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardState
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.screen.second.AllActionsScreen
import ua.vald_zx.game.rat.race.card.screen.second.PersonCard2Screen
import ua.vald_zx.game.rat.race.card.screen.second.SettingsScreen
import ua.vald_zx.game.rat.race.card.screen.second.RaceRate2Screen
import ua.vald_zx.game.rat.race.card.screen.second.page.BusinessListPage
import ua.vald_zx.game.rat.race.card.screen.second.page.FundsPage
import ua.vald_zx.game.rat.race.card.screen.second.page.SharesPage
import ua.vald_zx.game.rat.race.card.shared.PlayerCard
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CardScreenRenderTest {

    private val sampleState = RatRace2CardState(
        playerCard = PlayerCard(name = "Olena", profession = "Engineer", salary = 4_900, rent = 900, food = 600),
        cash = 15_700,
        deposit = 8_000,
        loan = 2_760,
        business = listOf(
            Business(BusinessType.WORK, "Engineer", 0, 4_900),
            Business(BusinessType.SMALL, "Coffee kiosk", 12_000, 900, extentions = listOf(300)),
            Business(BusinessType.MEDIUM, "Car wash", 60_000, 3_200, alarmed = true),
        ),
        sharesList = listOf(Shares(SharesType.GS, 400, 12)),
        lands = listOf(Land("Riverside plot", 12, 1_500)),
        funds = listOf(Fund(rate = 20, amount = 12_500)),
        isMarried = true,
        cars = 2,
        lastTotals = listOf(1_200, -350),
        lastCashFlows = listOf(160),
    )

    @Test
    fun renderDark() = renderScreen(dark = true, name = "card-main-dark") { RaceRate2Screen() }

    @Test
    fun renderLight() = renderScreen(dark = false, name = "card-main-light") { RaceRate2Screen() }

    @Test
    fun scrollingPagesCollapsesTheSummaryOnPhones() = runComposeUiTest {
        showScreen(dark = true, width = 420.dp, height = 820.dp) { RaceRate2Screen() }
        val heroTop = onNodeWithText("Total Assets").getUnclippedBoundsInRoot().top
        onNodeWithText("Apartment").performTouchInput { swipeUp(startY = centerY, endY = centerY - 400f, durationMillis = 400) }
        waitForIdle()
        capture("card-main-collapsed")
        val collapsedTop = onNodeWithText("Total Assets").getUnclippedBoundsInRoot().top
        assertTrue(collapsedTop < heroTop - 100.dp, "картка активів не згорнулась: було $heroTop, стало $collapsedTop")
        onNodeWithContentDescription("Menu").assertIsDisplayed()
    }

    @Test
    fun renderDesktopMain() = renderScreen(dark = true, name = "desktop-card-main", width = 1280.dp, height = 800.dp) { RaceRate2Screen() }

    @Test
    fun renderDesktopActions() = renderScreen(dark = true, name = "desktop-card-actions", width = 1280.dp, height = 800.dp) {
        SheetOpener { AllActionsScreen() }
    }

    @Test
    fun renderDesktopEntry() = renderScreen(dark = false, name = "desktop-entry", width = 1280.dp, height = 800.dp) { SelectTypeScreen() }

    @Test
    fun renderDesktopProfession() = renderScreen(dark = false, name = "desktop-profession", width = 1280.dp, height = 800.dp) { PersonCard2Screen() }

    @Test
    fun renderDesktopSettings() = renderScreen(dark = true, name = "desktop-settings", width = 1280.dp, height = 800.dp) { SettingsScreen() }

    @Test
    fun renderLandscapePhone() = renderScreen(dark = true, name = "landscape-card-main", width = 820.dp, height = 380.dp) { RaceRate2Screen() }

    @Test
    fun renderProfessionCard() = renderScreen(dark = true, name = "card-profession-dark", height = 900.dp) { PersonCard2Screen() }

    @Test
    fun renderSettings() = renderScreen(dark = false, name = "card-settings-light", height = 900.dp) { SettingsScreen() }

    @Test
    fun renderActions() = renderScreen(dark = true, name = "card-actions-dark", height = 900.dp) {
        SheetHost { AllActionsScreen().Content() }
    }

    @Test
    fun renderBusinessPage() = renderScreen(dark = false, name = "card-business-light", height = 560.dp) {
        SheetHost { BusinessListPage(it) }
    }

    @Test
    fun renderFundsPage() = renderScreen(dark = true, name = "card-funds-dark", height = 420.dp) {
        SheetHost { FundsPage(it) }
    }

    @Test
    fun renderSharesPage() = renderScreen(dark = true, name = "card-shares-dark", height = 420.dp) {
        SheetHost { SharesPage(it) }
    }

    private class SheetOpener(private val sheet: () -> Screen) : Screen {
        @Composable
        override fun Content() {
            DesignBottomSheetNavigator { bottomSheetNavigator ->
                Box(Modifier.fillMaxSize().auroraBackdrop(Design.colors))
                LaunchedEffect(Unit) { bottomSheetNavigator.show(sheet()) }
            }
        }
    }

    private class SheetHost(private val body: @Composable (RatRace2CardState) -> Unit) : Screen {
        @Composable
        override fun Content() {
            val state by koinInject<RatRace2CardStore>().observeState().collectAsState()
            DesignBottomSheetNavigator { body(state) }
        }
    }

    private fun renderScreen(dark: Boolean, name: String, width: Dp = 420.dp, height: Dp = 820.dp, screen: () -> Screen) = runComposeUiTest {
        showScreen(dark, width, height, screen)
        capture(name)
    }

    private fun ComposeUiTest.showScreen(dark: Boolean, width: Dp, height: Dp, screen: () -> Screen) {
        setContent {
            KoinApplication(
                configuration = koinConfiguration(declaration = { modules(coreModule, cardModule, boardModule) }),
            ) {
                val store = koinInject<RatRace2CardStore>()
                LaunchedEffect(Unit) { store.dispatch(RatRace2CardAction.LoadState(sampleState)) }
                Navigator(screen()) {
                    LocalinaApp {
                        AppTheme(forceDark = dark) {
                            Box(Modifier.size(width, height).testTag("screen")) {
                                CurrentScreen()
                            }
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.capture(name: String) {
        val image = onNodeWithTag("screen").captureToImage().toAwtImage()
        File("build").mkdirs()
        ImageIO.write(image, "png", File("build/$name.png"))
    }
}
