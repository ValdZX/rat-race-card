package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
enum class WheelSectorKind {
    JACKPOT,
    CASH_BONUS,
    CASH_MULTIPLIER,
    LOAN_RELIEF,
    EMPTY,
    CASH_LOSS,
    BANKRUPT_RISK,
}

@Serializable
data class WheelSector(
    val kind: WheelSectorKind,
    val amount: Long = 0,
    val percent: Int = 0,
)

@Serializable
data class WheelSpinResult(
    val playerId: String,
    val cardId: Int,
    val sectorIndex: Int,
    val sector: WheelSector,
    val cashDelta: Long = 0,
    val loanDelta: Long = 0,
    val entryCost: Long = 0,
    val settled: Boolean = true,
)

fun defaultWheelSectors(stake: Long): List<WheelSector> {
    val unit = stake.coerceAtLeast(100L)
    return listOf(
        WheelSector(WheelSectorKind.JACKPOT, amount = unit * 5),
        WheelSector(WheelSectorKind.CASH_LOSS, amount = unit),
        WheelSector(WheelSectorKind.CASH_BONUS, amount = unit * 2),
        WheelSector(WheelSectorKind.EMPTY),
        WheelSector(WheelSectorKind.CASH_MULTIPLIER, amount = unit * 6, percent = 25),
        WheelSector(WheelSectorKind.BANKRUPT_RISK, amount = unit * 2, percent = 30),
        WheelSector(WheelSectorKind.LOAN_RELIEF, amount = unit * 2),
        WheelSector(WheelSectorKind.CASH_BONUS, amount = (unit * 3) / 2),
    )
}

fun BoardCard.Chance.WheelOfFortune.resolvedSectors(): List<WheelSector> =
    sectors.ifEmpty { defaultWheelSectors(entryCost.coerceAtLeast(500L)) }

val classicWheelOfFortuneCards: Map<Int, BoardCard.Chance.WheelOfFortune> = mapOf(
    139 to BoardCard.Chance.WheelOfFortune(
        name = "Колесо фортуни",
        description = "Вас запросили на благодійний розіграш у бізнес-клубі. Перше обертання барабана — безкоштовне!",
        entryCost = 0,
        sectors = defaultWheelSectors(500),
    ),
    140 to BoardCard.Chance.WheelOfFortune(
        name = "Промо-барабан банку",
        description = "Банк святкує річницю та дарує клієнтам безкоштовний оберт призового колеса.",
        entryCost = 0,
        sectors = defaultWheelSectors(750),
    ),
    141 to BoardCard.Chance.WheelOfFortune(
        name = "Розіграш на форумі",
        description = "На інвестиційній конференції ваш бейдж виграв безкоштовну спробу на великому барабані!",
        entryCost = 0,
        sectors = defaultWheelSectors(1000),
    ),
    142 to BoardCard.Chance.WheelOfFortune(
        name = "Ярмаркове колесо",
        description = "Невелика ставка за шанс швидко підняти готівку або списати частину кредиту.",
        entryCost = 500,
        sectors = defaultWheelSectors(500),
    ),
    143 to BoardCard.Chance.WheelOfFortune(
        name = "Барабан інвестора",
        description = "Закрита вечірка фінансистів: зробіть ставку та крутіть барабан — можна зірвати джекпот, списати кредит або влетіти в мінус.",
        entryCost = 1000,
        sectors = defaultWheelSectors(1000),
    ),
    144 to BoardCard.Chance.WheelOfFortune(
        name = "Клубний розіграш",
        description = "У приватному бізнес-лаунжі запустили вечірнє колесо удачі з підвищеними призами.",
        entryCost = 1500,
        sectors = defaultWheelSectors(1500),
    ),
    145 to BoardCard.Chance.WheelOfFortune(
        name = "Золотий барабан",
        description = "Великі ставки на фінансовому шоу! Ризикнете крутнути колесо заради великого кушу?",
        entryCost = 2000,
        sectors = defaultWheelSectors(2000),
    ),
    146 to BoardCard.Chance.WheelOfFortune(
        name = "Біржова рулетка",
        description = "Азартний вечір серед брокерів: високий вхідний квиток, але й джекпот вражає.",
        entryCost = 3000,
        sectors = defaultWheelSectors(3000),
    ),
    147 to BoardCard.Chance.WheelOfFortune(
        name = "Преміум-барабан",
        description = "Ексклюзивний розіграш для заможних гравців: шанс зірвати великий бонус або зменшити борг.",
        entryCost = 4000,
        sectors = defaultWheelSectors(4000),
    ),
    148 to BoardCard.Chance.WheelOfFortune(
        name = "VIP-колесо мільйонера",
        description = "Максимальні ставки на головній сцені! Один оберт може змінити ваш баланс назавжди.",
        entryCost = 5000,
        sectors = defaultWheelSectors(5000),
    ),
)
