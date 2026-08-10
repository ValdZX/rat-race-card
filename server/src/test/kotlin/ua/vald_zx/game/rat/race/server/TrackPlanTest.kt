package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.dreamSlotId
import ua.vald_zx.game.rat.race.card.shared.slotDemand
import ua.vald_zx.game.rat.race.card.shared.toPlaceType
import ua.vald_zx.game.rat.race.server.generation.BoardGenerator
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The ring composition is generated, so the contract is about what a lap feels like, not a fixed list. */
class TrackPlanTest {

    @Test
    fun everyRingOpensOnACornerPaydayAndHasExactlyOneStart() {
        eachRing { layer, places ->
            assertEquals(PlaceType.Salary, places.first(), "коло $layer починається не з кутової зарплатні")
            assertEquals(
                PlaceType.Start,
                places[ENTRY_CELL_INDEX],
                "коло $layer не має Старту на клітинці, з якої заходять гравці",
            )
            assertEquals(1, places.count { it == PlaceType.Start }, "на колі $layer більше одного Старту")
        }
    }

    @Test
    fun everyRingCarriesTheCellsAGameCannotWorkWithout() {
        val required = mapOf(
            BoardLayer.INNER to listOf(
                PlaceType.Salary,
                PlaceType.Business,
                PlaceType.Shopping,
                PlaceType.Chance,
                PlaceType.Store,
                PlaceType.Expenses,
            ),
            BoardLayer.OUTER to listOf(
                PlaceType.Salary,
                PlaceType.BigBusiness,
                PlaceType.Shopping,
                PlaceType.Chance,
                PlaceType.Store,
            ),
        )
        eachRing { layer, places ->
            required.getValue(layer).forEach { place ->
                assertTrue(places.any { it == place }, "на колі $layer немає жодної клітинки $place")
            }
        }
        eachRing(BoardLayer.OUTER) { _, places ->
            assertTrue(places.any { it is PlaceType.Desire }, "на зовнішньому колі немає мрій")
        }
    }

    @Test
    fun paydaysAreSpreadAroundTheRing() {
        eachRing { layer, places ->
            val salaries = places.indices.filter { places[it] == PlaceType.Salary }
            val even = places.size.toDouble() / salaries.size
            val gaps = salaries.zipWithNext { first, second -> second - first } + (places.size - salaries.last() + salaries.first())
            gaps.forEach { gap ->
                assertTrue(abs(gap - even) <= even / 2, "зарплати на колі $layer збились у купу: проміжки $gaps")
            }
        }
    }

    @Test
    fun thereIsExactlyOneDreamPerDreamCell() {
        difficulties.forEach { difficulty ->
            val generator = generator(difficulty = difficulty)
            val cells = generator.generateTracks().getValue(BoardLayer.OUTER).cells.map { it.toPlaceType() }
            val slots = cells.filterIsInstance<PlaceType.Desire>().map { it.dreamId }
            val dreams = generator.generateDreams()

            assertEquals(slots.size, dreams.size, "$difficulty: мрій не стільки, скільки клітинок Мрії")
            assertEquals(slots.sorted(), dreams.map { it.id }.sorted(), "$difficulty: мрії не збігаються зі слотами")
            assertEquals(dreams.map { dreamSlotId(dreams.indexOf(it)) }.sorted(), dreams.map { it.id }.sorted())
        }
    }

    @Test
    fun theCompositionFitsThePerimeterItAsksFor() {
        difficulties.forEach { difficulty ->
            generator(difficulty = difficulty).generateTracks().forEach { (layer, track) ->
                assertTrue(
                    track.cells.slotDemand() <= track.visual.slotCapacity,
                    "$difficulty: склад кола $layer не влазить у периметр ${track.visual}",
                )
            }
        }
    }

    @Test
    fun difficultyChangesTheCompositionNotOnlyTheOrder() {
        val counts = difficulties.associateWith { difficulty ->
            generator(difficulty = difficulty).generateTracks().getValue(BoardLayer.INNER)
                .cells.map { it.toPlaceType() }
                .groupingBy { it }.eachCount()
        }
        val fast = counts.getValue(GameDifficulty.FAST)
        val hardcore = counts.getValue(GameDifficulty.HARDCORE)

        assertTrue(
            fast.paydayShare() > hardcore.paydayShare(),
            "у швидкому режимі зарплата має приходити частіше: $fast проти $hardcore",
        )
        assertTrue(
            fast.shareOf(PlaceType.Expenses) < hardcore.shareOf(PlaceType.Expenses),
            "хардкор має тиснути витратами: $fast проти $hardcore",
        )
    }

    @Test
    fun theSameSeedRebuildsTheSameRings() {
        assertEquals(tracks(seed = 7), tracks(seed = 7))
        assertTrue(tracks(seed = 7) != tracks(seed = 8), "seed не впливає на розкладку")
    }

    @Test
    fun switchingGenerationOffKeepsTheStaticBoard() {
        assertTrue(generator(enabled = false).generateTracks().isEmpty(), "вимкнена генерація все одно зібрала кільця")
        assertTrue(generator(enabled = false).generateDreams().isEmpty(), "вимкнена генерація все одно вигадала мрії")
    }

    private fun Map<PlaceType, Int>.shareOf(place: PlaceType): Double =
        getOrElse(place) { 0 }.toDouble() / values.sum()

    private fun Map<PlaceType, Int>.paydayShare(): Double = shareOf(PlaceType.Salary)

    private fun eachRing(only: BoardLayer? = null, check: (BoardLayer, List<PlaceType>) -> Unit) {
        difficulties.forEach { difficulty ->
            generator(difficulty = difficulty).generateTracks().forEach { (layer, track) ->
                if (only == null || only == layer) check(layer, track.cells.map { it.toPlaceType() })
            }
        }
    }

    private fun tracks(seed: Long): Map<BoardLayer, TrackDefinition> = generator(seed = seed).generateTracks()

    private fun generator(
        seed: Long = 42,
        enabled: Boolean = true,
        difficulty: GameDifficulty = GameDifficulty.STANDARD,
    ) = BoardGenerator(
        BoardGeneration(enabled = enabled, theme = "космічна колонія", seed = seed),
        testBalance(),
        difficulty,
    )

    private companion object {
        val difficulties = GameDifficulty.entries
        const val ENTRY_CELL_INDEX = 1
    }
}
