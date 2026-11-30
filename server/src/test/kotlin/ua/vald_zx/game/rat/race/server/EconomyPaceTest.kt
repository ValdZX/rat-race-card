package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.GamePaceEstimate
import ua.vald_zx.game.rat.race.card.shared.estimateGamePace
import ua.vald_zx.game.rat.race.server.generation.BoardGenerator
import ua.vald_zx.game.rat.race.server.generation.planDeckSizes
import ua.vald_zx.game.rat.race.server.generation.planTracks
import ua.vald_zx.game.rat.race.server.generation.toBalance
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The economy and the board are tuned together, so the only honest check is to walk both rings.
 * [estimateGamePace] is the same model the create-board dialog shows to the player.
 */
class EconomyPaceTest {

    @Test
    fun theStandardModeFitsTheIntendedLength() {
        val pace = pace(GameDifficulty.STANDARD)

        assertTrue(pace.innerTurns in INNER_WINDOW, "внутрішнє коло — ${report(pace)}, ціль $INNER_WINDOW")
        assertTrue(pace.outerTurns in OUTER_WINDOW, "зовнішнє коло — ${report(pace)}, ціль $OUTER_WINDOW")
        assertTrue(pace.totalTurns in TOTAL_WINDOW, "уся партія — ${report(pace)}, ціль $TOTAL_WINDOW")
        assertTrue(
            pace.innerTurns > pace.outerTurns / 3 && pace.outerTurns > pace.innerTurns / 3,
            "жодне коло не має вироджуватись у фініш: ${report(pace)}",
        )
    }

    @Test
    fun everyModeIsWinnableAndTheyLineUpFastToHardcore() {
        val fast = pace(GameDifficulty.FAST)
        val standard = pace(GameDifficulty.STANDARD)
        val hardcore = pace(GameDifficulty.HARDCORE)

        listOf(fast, standard, hardcore).forEach { pace ->
            assertTrue(pace.totalTurns < GamePaceEstimate.UNREACHABLE, "режим непрохідний: ${report(pace)}")
        }
        assertTrue(
            fast.totalTurns < standard.totalTurns && standard.totalTurns < hardcore.totalTurns,
            "режими мають вишиковуватись: ${report(fast)} / ${report(standard)} / ${report(hardcore)}",
        )
    }

    @Test
    fun everyModeLandsInsideItsAdvertisedWindow() {
        mapOf(
            GameDifficulty.FAST to FAST_WINDOW,
            GameDifficulty.STANDARD to TOTAL_WINDOW,
            GameDifficulty.HARDCORE to HARDCORE_WINDOW,
        ).forEach { (difficulty, window) ->
            val pace = pace(difficulty)
            assertTrue(pace.totalTurns in window, "$difficulty дає ${report(pace)}, а обіцяне вікно — $window")
        }
    }

    @Test
    fun noDialSettingMakesTheGameUnwinnable() {
        (EconomyDials.MIN..EconomyDials.MAX).flatMap { value ->
            listOf(
                neutralDials().copy(inequality = value),
                neutralDials().copy(creditAvailability = value),
                neutralDials().copy(corruption = value),
                neutralDials().copy(volatility = value),
                neutralDials().copy(costOfLiving = value),
            )
        }.forEach { dials ->
            val pace = pace(GameDifficulty.STANDARD, testAnchor(dials = dials))
            assertTrue(pace.totalTurns in WIDE_WINDOW, "при $dials партія — ${report(pace)}, вікно $WIDE_WINDOW")
        }
    }

    @Test
    fun thePaceDoesNotDependOnHowBigTheNumbersAre() {
        val cheap = pace(GameDifficulty.STANDARD, testAnchor(salaries = (1..10).map { it * 100L }))
        val rich = pace(GameDifficulty.STANDARD, testAnchor(salaries = (1..10).map { it * 5_000L }))

        assertTrue(
            abs(cheap.totalTurns - rich.totalTurns) <= 12,
            "масштаб чисел не має міняти темп: ${report(cheap)} проти ${report(rich)}",
        )
    }

    @Test
    fun theEstimateTurnsIntoATableTime() {
        val pace = pace(GameDifficulty.STANDARD)

        val minutes = pace.minutesFor(players = 4)

        assertTrue(minutes in 50..140, "чотирьом гравцям обіцяно $minutes хв на ${report(pace)}")
    }

    private fun pace(
        difficulty: GameDifficulty,
        anchor: ua.vald_zx.game.rat.race.card.shared.GeneratedAnchor = testAnchor(),
    ): GamePaceEstimate {
        val balance = anchor.toBalance(difficulty)
        val world = BoardGeneration(enabled = true, theme = "тест", seed = 42)
        val generator = BoardGenerator(world, balance, difficulty)
        return estimateGamePace(
            balance = balance,
            tracks = generator.generateTracks().values.toList(),
            decks = generator.generate(planDeckSizes(planTracks(world, difficulty), difficulty)),
        )
    }

    private fun report(pace: GamePaceEstimate): String =
        "внутрішнє ${pace.innerTurns} + зовнішнє ${pace.outerTurns} = ${pace.totalTurns} ходів"

    private companion object {
        val INNER_WINDOW = 30..90
        val OUTER_WINDOW = 30..110
        val TOTAL_WINDOW = 80..160
        val FAST_WINDOW = 60..130
        val HARDCORE_WINDOW = 100..220
        val WIDE_WINDOW = 50..350
    }
}
