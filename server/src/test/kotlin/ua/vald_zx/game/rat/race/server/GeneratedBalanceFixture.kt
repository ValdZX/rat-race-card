package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GeneratedAnchor
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.GeneratedShare
import ua.vald_zx.game.rat.race.card.shared.ShareSectors
import ua.vald_zx.game.rat.race.server.generation.toBalance

internal fun testAnchor(
    salaries: List<Long> = listOf(300, 350, 400, 450, 500, 600, 700, 800, 1_000, 1_200, 1_500, 2_000, 2_500),
    currency: String = "₴",
    dials: EconomyDials = neutralDials(),
) = GeneratedAnchor(
    salaries = salaries,
    currency = currency,
    shares = listOf(
        GeneratedShare("aerolith", "AERO", mapOf("uk" to "Аероліт", "en" to "Aerolith"), ShareSectors.INDUSTRY),
        GeneratedShare("mars_water", "H2OM", mapOf("uk" to "Вода Марса", "en" to "Mars Water"), ShareSectors.ENERGY),
        GeneratedShare("red_harvest", "RHAR", mapOf("uk" to "Червоні жнива", "en" to "Red Harvest"), ShareSectors.AGRO),
        GeneratedShare("orbital_forge", "ORBF", mapOf("uk" to "Орбітальна кузня", "en" to "Orbital Forge"), ShareSectors.INDUSTRY),
        GeneratedShare("dust_transit", "DUST", mapOf("uk" to "Пиловий транзит", "en" to "Dust Transit"), ShareSectors.CONSUMER),
        GeneratedShare("ares_signal", "ASIG", mapOf("uk" to "Сигнал Ареса", "en" to "Ares Signal"), ShareSectors.TECH),
    ),
    dials = dials,
)

internal fun neutralDials() = EconomyDials(
    inequality = EconomyDials.NEUTRAL,
    creditAvailability = EconomyDials.NEUTRAL,
    corruption = EconomyDials.NEUTRAL,
    volatility = EconomyDials.NEUTRAL,
    costOfLiving = EconomyDials.NEUTRAL,
)

internal fun testBalance(): GeneratedBalance = testAnchor().toBalance()
