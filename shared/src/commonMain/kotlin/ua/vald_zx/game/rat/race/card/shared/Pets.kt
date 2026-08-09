package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
enum class PetSpecies {
    HAMSTER,
    AQUARIUM,
    CAT,
    PARROT,
    DOG,
    HORSE,
}

enum class PetBuff {
    CHILD_CARE,
    SHORT_REST,
    EXPENSE_DISCOUNT,
    SHOPPING_DISCOUNT,
    EXPENSE_GUARD,
    MOVEMENT,
}

@Serializable
data class Pet(
    val species: PetSpecies,
    val guardReady: Boolean = true,
)

const val PET_CHILD_CARE_DISCOUNT_PERCENT = 20L
const val PET_EXPENSE_DISCOUNT_PERCENT = 10L
const val PET_SHOPPING_DISCOUNT_PERCENT = 10L
const val PET_SHORT_REST_TURNS = 1L
const val PET_MOVEMENT_BONUS = 1

val PetSpecies.buff: PetBuff
    get() = when (this) {
        PetSpecies.HAMSTER -> PetBuff.CHILD_CARE
        PetSpecies.AQUARIUM -> PetBuff.SHORT_REST
        PetSpecies.CAT -> PetBuff.EXPENSE_DISCOUNT
        PetSpecies.PARROT -> PetBuff.SHOPPING_DISCOUNT
        PetSpecies.DOG -> PetBuff.EXPENSE_GUARD
        PetSpecies.HORSE -> PetBuff.MOVEMENT
    }

val PetSpecies.upkeepPercent: Long
    get() = when (this) {
        PetSpecies.HAMSTER -> 50
        PetSpecies.AQUARIUM -> 70
        PetSpecies.CAT -> 100
        PetSpecies.PARROT -> 130
        PetSpecies.DOG -> 200
        PetSpecies.HORSE -> 400
    }

val PetBuff.isConsumable: Boolean
    get() = this == PetBuff.EXPENSE_GUARD

val petSpeciesByUpkeep: List<PetSpecies> = PetSpecies.entries.sortedBy { it.upkeepPercent }

fun petSpeciesForPriceRank(rank: Int, bandSize: Int): PetSpecies {
    if (bandSize <= 1) return PetSpecies.CAT
    val position = rank.coerceIn(0, bandSize - 1) * (petSpeciesByUpkeep.size - 1)
    return petSpeciesByUpkeep[position / (bandSize - 1)]
}

fun Pet.upkeep(config: Config): Long = config.animalCost * species.upkeepPercent / 100

val Player.animal: Long
    get() = pets.size.toLong()

fun Player.hasPet(buff: PetBuff): Boolean = pets.any { it.species.buff == buff }

fun Player.petCount(species: PetSpecies): Long = pets.count { it.species == species }.toLong()

fun Player.petUpkeep(): Long = pets.sumOf { it.upkeep(config) }

fun Player.petUpkeep(species: PetSpecies): Long = pets.filter { it.species == species }.sumOf { it.upkeep(config) }

fun Player.withPet(species: PetSpecies): Player = copy(pets = pets + Pet(species))

fun Player.withPetCount(count: Long): Player {
    val target = count.coerceAtLeast(0).toInt()
    if (target <= pets.size) return copy(pets = pets.take(target))
    val added = List(target - pets.size) { Pet(PetSpecies.entries[(pets.size + it) % PetSpecies.entries.size]) }
    return copy(pets = pets + added)
}

fun Player.childUpkeep(): Long {
    val full = babies * config.babyCost
    return if (hasPet(PetBuff.CHILD_CARE)) full - full * PET_CHILD_CARE_DISCOUNT_PERCENT / 100 else full
}

fun Player.restTurns(): Long {
    val base = config.restTurnCount
    return if (hasPet(PetBuff.SHORT_REST)) (base - PET_SHORT_REST_TURNS).coerceAtLeast(0) else base
}

fun Player.shoppingPrice(price: Long): Long {
    return if (hasPet(PetBuff.SHOPPING_DISCOUNT)) price - price * PET_SHOPPING_DISCOUNT_PERCENT / 100 else price
}

fun Player.guardReadyCount(): Long = pets.count { it.species.buff == PetBuff.EXPENSE_GUARD && it.guardReady }.toLong()

fun Player.restorePetGuards(): Player {
    if (pets.none { it.species.buff == PetBuff.EXPENSE_GUARD && !it.guardReady }) return this
    return copy(pets = pets.map { if (it.species.buff == PetBuff.EXPENSE_GUARD) it.copy(guardReady = true) else it })
}

data class PetExpense(val player: Player, val amount: Long)

fun Player.expenseAfterPets(amount: Long): PetExpense {
    val guarded = pets.indexOfFirst { it.species.buff == PetBuff.EXPENSE_GUARD && it.guardReady }
    if (guarded >= 0) {
        val spent = pets.toMutableList().also { it[guarded] = it[guarded].copy(guardReady = false) }
        return PetExpense(copy(pets = spent), 0)
    }
    if (!hasPet(PetBuff.EXPENSE_DISCOUNT)) return PetExpense(this, amount)
    return PetExpense(this, amount - amount * PET_EXPENSE_DISCOUNT_PERCENT / 100)
}
