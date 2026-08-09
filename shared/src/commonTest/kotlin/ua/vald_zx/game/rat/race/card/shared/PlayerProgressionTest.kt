package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayerProgressionTest {

    @Test
    fun defaultOuterCircleConditionsRequireEveryConfiguredMilestone() {
        val eligiblePlayer = player(
            cash = 100_000,
            deposit = 100_000,
            cars = 1,
            apartment = 1,
            businesses = listOf(
                Business(
                    type = BusinessType.MEDIUM,
                    name = "Business",
                    price = 0,
                    profit = 50_000,
                )
            ),
        )

        assertTrue(eligiblePlayer.canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions()))
        assertFalse(eligiblePlayer.copy(cars = 0).canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions()))
        assertFalse(eligiblePlayer.copy(apartment = 0).canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions()))
        assertFalse(eligiblePlayer.copy(deposit = 99_999).canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions()))
        assertFalse(
            eligiblePlayer.copy(businesses = emptyList())
                .canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions())
        )
    }

    @Test
    fun optionalAssetsCanBeDisabledForOuterCircle() {
        val player = player(
            cash = 200_000,
            businesses = listOf(
                Business(
                    type = BusinessType.MEDIUM,
                    name = "Business",
                    price = 0,
                    profit = 50_000,
                )
            ),
        )

        assertTrue(
            player.canEnterOuterCircle(
                canRoll = true,
                conditions = OuterCircleConditions(
                    apartmentRequired = false,
                    carRequired = false,
                )
            )
        )
    }

    @Test
    fun playerAlreadyOnOuterCircleCannotEnterAgain() {
        val player = player(
            cash = 200_000,
            cars = 1,
            apartment = 1,
            location = PlayerLocation(level = BoardLayer.OUTER.level),
            businesses = listOf(
                Business(
                    type = BusinessType.MEDIUM,
                    name = "Business",
                    price = 0,
                    profit = 50_000,
                )
            ),
        )

        assertFalse(player.canEnterOuterCircle(canRoll = true, conditions = OuterCircleConditions()))
    }

    @Test
    fun victoryRequiresDreamPlaneEstateAndTenMillionOnAccounts() {
        val winner = player(
            cash = 10_000_000,
            flight = 1,
            cottage = 1,
            selectedDreamId = "world_trip",
            purchasedDreamIds = setOf("world_trip"),
        )

        val conditions = VictoryConditions()

        assertTrue(winner.hasMetVictoryConditions(conditions))
        assertFalse(winner.copy(purchasedDreamIds = emptySet()).hasMetVictoryConditions(conditions))
        assertFalse(winner.copy(selectedDreamId = "another_dream").hasMetVictoryConditions(conditions))
        assertFalse(winner.copy(flight = 0).hasMetVictoryConditions(conditions))
        assertFalse(winner.copy(cottage = 0).hasMetVictoryConditions(conditions))
        assertFalse(winner.copy(cash = 9_999_999).hasMetVictoryConditions(conditions))
    }

    @Test
    fun optionalVictoryAssetsCanBeDisabledAndBalanceCanBeConfigured() {
        val player = player(cash = 500_000)

        assertTrue(
            player.hasMetVictoryConditions(
                VictoryConditions(
                    dreamRequired = false,
                    planeRequired = false,
                    estateRequired = false,
                    minimumAccountBalance = 500_000,
                )
            )
        )
        assertFalse(
            player.hasMetVictoryConditions(
                VictoryConditions(
                    dreamRequired = false,
                    planeRequired = false,
                    estateRequired = false,
                    minimumAccountBalance = 500_001,
                )
            )
        )
    }

    @Test
    fun transportChangesMovementStepsWhenBoardRuleIsEnabled() {
        assertEquals(
            4,
            player().movementSteps(dice = 4, transportMovementBonusEnabled = true),
        )
        assertEquals(
            5,
            player(cars = 1).movementSteps(dice = 4, transportMovementBonusEnabled = true),
        )
        assertEquals(
            6,
            player(cars = 1, flight = 1)
                .movementSteps(dice = 4, transportMovementBonusEnabled = true),
        )
        assertEquals(
            4,
            player(cars = 1, flight = 1)
                .movementSteps(dice = 4, transportMovementBonusEnabled = false),
        )
        assertEquals(
            9,
            player(cars = 1, flight = 1).copy(
                config = Config(carMovementBonus = 3, planeMovementBonus = 5),
            ).movementSteps(dice = 4, transportMovementBonusEnabled = true),
        )
    }

    @Test
    fun aDreamBelongsToWhoeverClaimedItFirst() {
        val board = Board(
            id = "board",
            name = "board",
            loanLimit = 0,
            businessLimit = 0,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = emptyMap(),
        )
        val dreamId = ratRaceDreams.first().id
        val owner = player().copy(id = "owner", selectedDreamId = dreamId)
        val rival = player().copy(id = "rival")

        assertTrue(board.canSelectDream(dreamId, rival.id, listOf(rival)))
        assertFalse(board.canSelectDream(dreamId, rival.id, listOf(owner, rival)))
        assertTrue(board.canSelectDream(dreamId, owner.id, listOf(owner, rival)))
        assertEquals(listOf(owner), listOf(owner, rival).dreamSelectors(dreamId))
    }

    @Test
    fun aPurchasedDreamCannotBeClaimed() {
        val dreamId = ratRaceDreams.first().id
        val board = Board(
            id = "board",
            name = "board",
            loanLimit = 0,
            businessLimit = 0,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = emptyMap(),
            purchasedDreamIds = setOf(dreamId),
        )

        assertFalse(board.canSelectDream(dreamId, "anyone", emptyList()))
    }

    @Test
    fun everyPetCostsItsOwnUpkeepEveryTurn() {
        val petless = player().let { it.copy(config = it.config.copy(animalCost = 100)) }
        val kept = petless.withPet(PetSpecies.HAMSTER).withPet(PetSpecies.DOG)

        assertEquals(50 + 200, kept.petUpkeep())
        assertEquals(petless.totalExpenses() + 250, kept.totalExpenses())
        assertEquals(petless.cashFlow() - 250, kept.cashFlow())
    }

    @Test
    fun aHorseMovesTheTokenLikeACarButDoesNotStackWithOne() {
        val rider = player().withPet(PetSpecies.HORSE)

        assertEquals(5, rider.movementSteps(dice = 4, transportMovementBonusEnabled = true))
        assertEquals(
            5,
            player(cars = 1).withPet(PetSpecies.HORSE)
                .movementSteps(dice = 4, transportMovementBonusEnabled = true),
        )
        assertEquals(5, rider.movementSteps(dice = 4, transportMovementBonusEnabled = false))
    }

    @Test
    fun anAquariumShortensRestAndNeverBelowZero() {
        val base = player().let { it.copy(config = it.config.copy(restTurnCount = 2)) }

        assertEquals(2, base.restTurns())
        assertEquals(1, base.withPet(PetSpecies.AQUARIUM).restTurns())
        assertEquals(
            0,
            base.copy(config = base.config.copy(restTurnCount = 0)).withPet(PetSpecies.AQUARIUM).restTurns(),
        )
    }

    @Test
    fun aParrotDiscountsShoppingCards() {
        assertEquals(1000, player().shoppingPrice(1000))
        assertEquals(900, player().withPet(PetSpecies.PARROT).shoppingPrice(1000))
    }

    @Test
    fun aHamsterDiscountsChildUpkeep() {
        val parent = player().let { it.copy(babies = 2, config = it.config.copy(babyCost = 300)) }

        assertEquals(600, parent.childUpkeep())
        assertEquals(480, parent.withPet(PetSpecies.HAMSTER).childUpkeep())
    }

    @Test
    fun aCatDiscountsMandatoryExpenses() {
        val expense = player().withPet(PetSpecies.CAT).expenseAfterPets(1000)

        assertEquals(900, expense.amount)
        assertEquals(1, expense.player.pets.size)
    }

    @Test
    fun aDogCancelsOneExpensePerLapAndRechargesOnSalary() {
        val owner = player().withPet(PetSpecies.DOG)

        val guarded = owner.expenseAfterPets(1000)
        assertEquals(0, guarded.amount)
        assertEquals(0, guarded.player.guardReadyCount())

        val next = guarded.player.expenseAfterPets(1000)
        assertEquals(1000, next.amount)

        assertEquals(1, next.player.restorePetGuards().guardReadyCount())
    }

    @Test
    fun theGuardOutranksTheDiscountWhenBothPetsAreKept() {
        val owner = player().withPet(PetSpecies.CAT).withPet(PetSpecies.DOG)

        assertEquals(0, owner.expenseAfterPets(1000).amount)
        assertEquals(900, owner.expenseAfterPets(1000).player.expenseAfterPets(1000).amount)
    }

    @Test
    fun debugValuesUpdatePlayerAndClampNegativeNumbers() {
        val updated = player().withDebugValues(
            DebugPlayerValues(
                cash = 1_000_000,
                deposit = 200_000,
                loan = -1,
                babies = 2,
                cars = 1,
                apartment = 3,
                cottage = 1,
                yacht = 2,
                flight = 4,
                animal = 5,
            )
        )

        assertEquals(1_000_000, updated.cash)
        assertEquals(200_000, updated.deposit)
        assertEquals(0, updated.loan)
        assertEquals(2, updated.babies)
        assertEquals(1, updated.cars)
        assertEquals(3, updated.apartment)
        assertEquals(1, updated.cottage)
        assertEquals(2, updated.yacht)
        assertEquals(4, updated.flight)
        assertEquals(5, updated.animal)
    }

    @Test
    fun nearestCardPlaceIsSelectedInForwardMovementOrder() {
        assertEquals(
            3,
            BoardLayer.INNER.nearestPlacePosition(
                currentPosition = 2,
                cardType = BoardCardType.Shopping,
            )
        )
        assertEquals(
            7,
            BoardLayer.INNER.nearestPlacePosition(
                currentPosition = 4,
                cardType = BoardCardType.Chance,
            )
        )
        assertEquals(
            4,
            BoardLayer.INNER.nearestPlacePosition(
                currentPosition = BoardLayer.INNER.places.lastIndex,
                cardType = BoardCardType.Chance,
            )
        )
        assertNull(
            BoardLayer.INNER.nearestPlacePosition(
                currentPosition = 0,
                cardType = BoardCardType.BigBusiness,
            )
        )
    }

    @Test
    fun everyDesireSpaceHasOneUniqueDream() {
        val desireIds = outPlaces.filterIsInstance<PlaceType.Desire>()
            .map { it.dreamId }
            .toSet()

        assertTrue(ratRaceDreams.map { it.id }.toSet() == desireIds)
        assertTrue(ratRaceDreams.map { it.id }.distinct().size == ratRaceDreams.size)
    }

    private fun player(
        cash: Long = 0,
        deposit: Long = 0,
        cars: Long = 0,
        apartment: Long = 0,
        cottage: Long = 0,
        flight: Long = 0,
        businesses: List<Business> = emptyList(),
        location: PlayerLocation = PlayerLocation(),
        selectedDreamId: String? = null,
        purchasedDreamIds: Set<String> = emptySet(),
    ): Player {
        return Player(
            id = "player",
            boardId = "board",
            attrs = PlayerAttributes(color = 0),
            cash = cash,
            deposit = deposit,
            cars = cars,
            apartment = apartment,
            cottage = cottage,
            flight = flight,
            businesses = businesses,
            location = location,
            selectedDreamId = selectedDreamId,
            purchasedDreamIds = purchasedDreamIds,
        )
    }
}
