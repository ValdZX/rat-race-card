package ua.vald_zx.game.rat.race.card.shared

data class RollChoice(
    val dice: Int = 1,
    val useMovementBonus: Boolean = true,
)

private const val DIE_FACES = 6

fun Board.canRollTwoDice(player: Player): Boolean =
    hasFeature(StandardFeatures.ControlledMovement) && player.location.trackId != CoreTrackIds.Inner

fun Board.canDeclineMovementBonus(player: Player): Boolean =
    hasFeature(StandardFeatures.ControlledMovement) &&
            player.movementBonus(transportMovementBonusEnabled) > 0

fun Board.rollChoices(player: Player): List<RollChoice> {
    val diceOptions = if (canRollTwoDice(player)) listOf(1, 2) else listOf(1)
    val bonusOptions = if (canDeclineMovementBonus(player)) listOf(true, false) else listOf(true)
    return diceOptions.flatMap { dice -> bonusOptions.map { RollChoice(dice, it) } }
}

fun Board.landingChance(player: Player, targetPosition: Int, choice: RollChoice): Double {
    val cellCount = cellsOf(player.location).size
    if (cellCount == 0) return 0.0
    val bonus = if (choice.useMovementBonus) player.movementBonus(transportMovementBonusEnabled) else 0
    val sums = diceSums(choice.dice)
    val hits = sums.count { sum ->
        moveTo(player.location.position, cellCount, sum + bonus) == targetPosition
    }
    return hits.toDouble() / sums.size
}

fun Board.bestRollTowards(player: Player, targetPosition: Int): RollChoice =
    rollChoices(player).maxByOrNull { landingChance(player, targetPosition, it) } ?: RollChoice()

fun Board.selectedDreamPosition(player: Player): Int? {
    val dreamId = player.selectedDreamId?.takeIf { it !in purchasedDreamIds } ?: return null
    return placesOf(player.location)
        .indexOfFirst { it is PlaceType.Desire && it.dreamId == dreamId }
        .takeIf { it >= 0 }
}

private fun diceSums(dice: Int): List<Int> =
    (1 until dice).fold((1..DIE_FACES).toList()) { sums, _ ->
        sums.flatMap { sum -> (1..DIE_FACES).map { sum + it } }
    }
