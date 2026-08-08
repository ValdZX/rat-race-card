package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.Gender
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerStatus
import ua.vald_zx.game.rat.race.card.shared.status

@Composable
fun Player.statusLabel(): String {
    val female = card.gender == Gender.FEMALE
    return when (status()) {
        PlayerStatus.FINALIST -> stringResource(Res.string.status_finalist)
        PlayerStatus.MULTIMILLIONAIRE ->
            stringResource(if (female) Res.string.status_multimillionaire_f else Res.string.status_multimillionaire_m)
        PlayerStatus.CORRUPT ->
            stringResource(if (female) Res.string.status_corrupt_f else Res.string.status_corrupt_m)
        PlayerStatus.MAGNATE ->
            stringResource(if (female) Res.string.status_magnate_f else Res.string.status_magnate_m)
        PlayerStatus.MILLIONAIRE ->
            stringResource(if (female) Res.string.status_millionaire_f else Res.string.status_millionaire_m)
        PlayerStatus.BROKE -> stringResource(Res.string.status_broke)
        PlayerStatus.BUSINESSMAN ->
            stringResource(if (female) Res.string.status_businessman_f else Res.string.status_businessman_m)
        PlayerStatus.ENTREPRENEUR ->
            stringResource(if (female) Res.string.status_entrepreneur_f else Res.string.status_entrepreneur_m)
        PlayerStatus.DEPUTY ->
            stringResource(if (female) Res.string.status_deputy_f else Res.string.status_deputy_m)
        PlayerStatus.FIRED ->
            stringResource(if (female) Res.string.status_fired_f else Res.string.status_fired_m)
        PlayerStatus.FAMILY ->
            stringResource(if (female) Res.string.status_family_f else Res.string.status_family_m)
        PlayerStatus.RENTIER -> stringResource(Res.string.status_rentier)
        PlayerStatus.MARRIED ->
            stringResource(if (female) Res.string.status_married_f else Res.string.status_married_m)
        PlayerStatus.INVESTOR ->
            stringResource(if (female) Res.string.status_investor_f else Res.string.status_investor_m)
        PlayerStatus.EMPLOYEE -> card.profession
    }
}

enum class StatusRarity(val color: Color) {
    COMMON(Color(0xFF9DA3AE)),
    UNCOMMON(Color(0xFF4CAF50)),
    RARE(Color(0xFF3D8BFD)),
    EPIC(Color(0xFFA855F7)),
    LEGENDARY(Color(0xFFF59E0B)),
    MYTHIC(Color(0xFFFF4D4D)),
}

internal fun PlayerStatus.rarity(): StatusRarity = when (this) {
    PlayerStatus.BROKE, PlayerStatus.FIRED, PlayerStatus.EMPLOYEE -> StatusRarity.COMMON
    PlayerStatus.MARRIED, PlayerStatus.FAMILY, PlayerStatus.INVESTOR -> StatusRarity.UNCOMMON
    PlayerStatus.RENTIER, PlayerStatus.DEPUTY, PlayerStatus.ENTREPRENEUR -> StatusRarity.RARE
    PlayerStatus.BUSINESSMAN, PlayerStatus.MILLIONAIRE -> StatusRarity.EPIC
    PlayerStatus.MAGNATE, PlayerStatus.CORRUPT -> StatusRarity.LEGENDARY
    PlayerStatus.MULTIMILLIONAIRE, PlayerStatus.FINALIST -> StatusRarity.MYTHIC
}

@Composable
fun PlayerStatus.tierColor(): Color = rarity().color
