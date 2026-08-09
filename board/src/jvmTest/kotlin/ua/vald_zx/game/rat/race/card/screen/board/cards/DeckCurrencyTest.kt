package ua.vald_zx.game.rat.race.card.screen.board.cards

import kotlin.test.Test
import kotlin.test.assertTrue

class DeckCurrencyTest {

    private val allCards = decks.values.flatMap { it.values }

    @Test
    fun noCardHardcodesTheDollar() {
        val leaking = allCards.filter { card -> card.toString().contains('$') }

        assertTrue(
            leaking.isEmpty(),
            "картки з зашитим доларом замість валюти столу: ${leaking.take(3)}",
        )
    }

    @Test
    fun noCardSpellsOutACurrencyThePlayerNeverSees() {
        val words = listOf("доларів", "долара", "долар")
        val leaking = allCards.filter { card -> words.any { card.toString().contains(it) } }

        assertTrue(
            leaking.isEmpty(),
            "картки називають валюту словом: ${leaking.take(3)}",
        )
    }
}
