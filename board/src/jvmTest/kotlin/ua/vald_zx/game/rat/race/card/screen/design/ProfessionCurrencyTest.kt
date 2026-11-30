package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import ua.vald_zx.game.rat.race.card.CurrencyEffect
import ua.vald_zx.game.rat.race.card.currentCurrency
import ua.vald_zx.game.rat.race.card.shared.DEFAULT_CURRENCY
import ua.vald_zx.game.rat.race.card.shared.Gender
import ua.vald_zx.game.rat.race.card.shared.ProfessionCard
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import kotlin.test.AfterTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ProfessionCurrencyTest {

    private val card = ProfessionCard(
        id = 1,
        name = "Інженер",
        salary = 3_200,
        rent = 700,
        food = 300,
        cloth = 150,
        transport = 200,
        phone = 100,
        gender = Gender.MALE,
    )

    @AfterTest
    fun resetCurrency() {
        currentCurrency.value = DEFAULT_CURRENCY
    }

    @Test
    fun theProfessionPageSpendsTheBoardCurrency() = runComposeUiTest {
        currentCurrency.value = DEFAULT_CURRENCY
        setContent {
            AppTheme(forceDark = true) {
                CurrencyEffect("₴")
                DesignProfessionContent(card = card, onNext = {})
            }
        }
        waitForIdle()

        onNodeWithText("3 200 ₴", substring = true).assertExists()
        onAllNodes(hasText("$", substring = true)).assertCountEquals(0)
    }
}
