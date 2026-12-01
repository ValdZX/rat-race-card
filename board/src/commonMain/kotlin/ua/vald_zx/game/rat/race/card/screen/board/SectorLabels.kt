package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.ShareSectors

internal fun sectorNameResource(sectorId: String): StringResource? = when (sectorId) {
    ShareSectors.ENERGY -> Res.string.sector_energy
    ShareSectors.INDUSTRY -> Res.string.sector_industry
    ShareSectors.CONSUMER -> Res.string.sector_consumer
    ShareSectors.REALTY -> Res.string.sector_realty
    ShareSectors.AGRO -> Res.string.sector_agro
    ShareSectors.TECH -> Res.string.sector_tech
    else -> null
}

@Composable
internal fun sectorName(sectorId: String): String =
    sectorNameResource(sectorId)?.let { stringResource(it) } ?: sectorId
