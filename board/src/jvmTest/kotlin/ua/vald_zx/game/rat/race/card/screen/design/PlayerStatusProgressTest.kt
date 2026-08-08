package ua.vald_zx.game.rat.race.card.screen.design

import ua.vald_zx.game.rat.race.card.shared.PlayerStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerStatusProgressTest {

    @Test
    fun bottomStatusesAreCommonAndTheTopIsMythic() {
        assertEquals(StatusRarity.COMMON, PlayerStatus.EMPLOYEE.rarity())
        assertEquals(StatusRarity.COMMON, PlayerStatus.BROKE.rarity())
        assertEquals(StatusRarity.MYTHIC, PlayerStatus.FINALIST.rarity())
        assertEquals(StatusRarity.MYTHIC, PlayerStatus.MULTIMILLIONAIRE.rarity())
    }

    @Test
    fun rarityRisesMonotonicallyWithTheStatusLadder() {
        val byTier = PlayerStatus.entries.sortedByDescending { it.tier }.map { it.rarity().ordinal }

        assertEquals(byTier.sorted(), byTier, "рідкість має зростати від низу до вершини")
        assertEquals(StatusRarity.entries.size, byTier.distinct().size)
    }
}
