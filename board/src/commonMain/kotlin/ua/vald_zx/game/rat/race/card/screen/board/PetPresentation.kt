package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.PET_CHILD_CARE_DISCOUNT_PERCENT
import ua.vald_zx.game.rat.race.card.shared.PET_EXPENSE_DISCOUNT_PERCENT
import ua.vald_zx.game.rat.race.card.shared.PET_MOVEMENT_BONUS
import ua.vald_zx.game.rat.race.card.shared.PET_SHOPPING_DISCOUNT_PERCENT
import ua.vald_zx.game.rat.race.card.shared.PET_SHORT_REST_TURNS
import ua.vald_zx.game.rat.race.card.shared.Pet
import ua.vald_zx.game.rat.race.card.shared.PetBuff
import ua.vald_zx.game.rat.race.card.shared.PetSpecies
import ua.vald_zx.game.rat.race.card.shared.buff
import ua.vald_zx.game.rat.race.card.shared.isConsumable

val PetSpecies.iconResource: DrawableResource
    get() = when (this) {
        PetSpecies.HAMSTER -> Res.drawable.pet_hamster
        PetSpecies.AQUARIUM -> Res.drawable.pet_aquarium
        PetSpecies.CAT -> Res.drawable.pet_cat
        PetSpecies.PARROT -> Res.drawable.pet_parrot
        PetSpecies.DOG -> Res.drawable.pet_dog
        PetSpecies.HORSE -> Res.drawable.pet_horse
    }

@Composable
fun PetSpecies.label(): String = stringResource(
    when (this) {
        PetSpecies.HAMSTER -> Res.string.pet_hamster
        PetSpecies.AQUARIUM -> Res.string.pet_aquarium
        PetSpecies.CAT -> Res.string.pet_cat
        PetSpecies.PARROT -> Res.string.pet_parrot
        PetSpecies.DOG -> Res.string.pet_dog
        PetSpecies.HORSE -> Res.string.pet_horse
    }
)

@Composable
fun PetBuff.description(): String = when (this) {
    PetBuff.CHILD_CARE -> stringResource(Res.string.pet_buff_child_care, percent(PET_CHILD_CARE_DISCOUNT_PERCENT))
    PetBuff.SHORT_REST -> stringResource(Res.string.pet_buff_short_rest, PET_SHORT_REST_TURNS.toInt())
    PetBuff.EXPENSE_DISCOUNT ->
        stringResource(Res.string.pet_buff_expense_discount, percent(PET_EXPENSE_DISCOUNT_PERCENT))

    PetBuff.SHOPPING_DISCOUNT ->
        stringResource(Res.string.pet_buff_shopping_discount, percent(PET_SHOPPING_DISCOUNT_PERCENT))

    PetBuff.EXPENSE_GUARD -> stringResource(Res.string.pet_buff_expense_guard)
    PetBuff.MOVEMENT -> stringResource(Res.string.pet_buff_movement, PET_MOVEMENT_BONUS)
}

private fun percent(value: Long): String = "$value%"

@Composable
fun Pet.buffStatus(): String = when {
    !species.buff.isConsumable -> stringResource(Res.string.pet_buff_active)
    guardReady -> stringResource(Res.string.pet_buff_ready)
    else -> stringResource(Res.string.pet_buff_spent)
}

val Pet.buffFulfilled: Boolean
    get() = !species.buff.isConsumable || guardReady
