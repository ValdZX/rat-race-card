package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.card.shared.shopTiers
import ua.vald_zx.game.rat.race.server.generation.toBalance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Shop prices only mean something next to what the board asks of a player, so they are checked against the
 * economy's own anchors: the first business, the balance the outer circle wants, and the victory balance.
 */
class ShoppingScaleTest {

    @Test
    fun aCarCostsAboutAsMuchAsAFirstSmallBusiness() {
        eachEconomy { name, balance ->
            val car = balance.cheapest(ShopType.AUTO)
            val business = balance.smallBusinessPrices.min()

            assertTrue(car >= business / 2, "$name: авто $car надто дешеве проти бізнесу за $business")
            assertTrue(car <= business * 2, "$name: авто $car надто дороге проти бізнесу за $business")
        }
    }

    @Test
    fun whatTheOuterCircleRequiresIsFeltOnTheWayToItsBalance() {
        eachEconomy { name, balance ->
            val required = balance.cheapest(ShopType.AUTO) + balance.cheapest(ShopType.APARTMENT)
            val exit = balance.outerCircleMinimumAccountBalance

            assertTrue(required * 3 >= exit, "$name: авто з квартирою за $required не помітні проти виходу $exit")
            assertTrue(required <= exit, "$name: авто з квартирою за $required дорожчі за сам вихід $exit")
        }
    }

    @Test
    fun thePlaneIsTheDearestPurchaseAndStillWithinTheVictoryBalance() {
        eachEconomy { name, balance ->
            val plane = balance.cheapest(ShopType.FLY)
            val victory = balance.victoryMinimumAccountBalance

            assertEquals(ShopType.FLY, shopTiers.last(), "$name: найдорожча покупка більше не літак")
            assertTrue(plane <= victory, "$name: літак за $plane дорожчий за саму перемогу $victory")
            assertTrue(
                plane > balance.cheapest(ShopType.YACHT),
                "$name: літак за $plane не дорожчий за яхту",
            )
        }
    }

    /** The pet is the deliberate exception: cheap to bring home and expensive to keep is the whole joke. */
    @Test
    fun aPetIsTheOnlyPurchaseItsOwnUpkeepOvertakesQuickly() {
        eachEconomy { name, balance ->
            val pet = balance.cheapest(ShopType.ANIMAL)

            assertTrue(
                pet < balance.animalRecurringCost * TURNS_OF_UPKEEP,
                "$name: тварина за $pet більше не дешевий вхід у дорогу звичку",
            )
        }
    }

    @Test
    fun nothingElseOnSaleCostsLessThanAFewTurnsOfKeepingIt() {
        eachEconomy { name, balance ->
            val upkeep = mapOf(
                ShopType.AUTO to balance.carRecurringCost,
                ShopType.APARTMENT to balance.apartmentRecurringCost,
                ShopType.HOUSE to balance.houseRecurringCost,
                ShopType.YACHT to balance.yachtRecurringCost,
                ShopType.FLY to balance.planeRecurringCost,
            )
            upkeep.forEach { (type, perTurn) ->
                val price = balance.cheapest(type)
                assertTrue(
                    price >= perTurn * TURNS_OF_UPKEEP,
                    "$name: ${type.name} за $price дешевше за $TURNS_OF_UPKEEP ходів утримання по $perTurn",
                )
            }
        }
    }

    private fun GeneratedBalance.cheapest(type: ShopType): Long = shoppingPrices.getValue(type).min()

    private fun eachEconomy(check: (String, GeneratedBalance) -> Unit) {
        listOf(400L, 700L, 5_000L, 47_500L).forEach { median ->
            GameDifficulty.entries.forEach { difficulty ->
                val salaries = (-6..6).map { offset -> median + offset * (median / 10) }
                check("$difficulty on median $median", testAnchor(salaries = salaries).toBalance(difficulty))
            }
        }
    }

    private companion object {
        const val TURNS_OF_UPKEEP = 8
    }
}
