package ua.vald_zx.game.rat.race.card.design

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty

@Composable
fun GameDifficulty.title(): String = stringResource(
    when (this) {
        GameDifficulty.FAST -> Res.string.difficulty_fast
        GameDifficulty.STANDARD -> Res.string.difficulty_standard
        GameDifficulty.HARDCORE -> Res.string.difficulty_hardcore
    },
)

@Composable
fun GameDifficulty.hint(): String = stringResource(
    when (this) {
        GameDifficulty.FAST -> Res.string.difficulty_hint_fast
        GameDifficulty.STANDARD -> Res.string.difficulty_hint_standard
        GameDifficulty.HARDCORE -> Res.string.difficulty_hint_hardcore
    },
)

@Composable
fun IntRange.asTableTime(): String = "${first.asTableTime()} – ${last.asTableTime()}"

@Composable
fun Int.asTableTime(): String = if (this < 60) {
    stringResource(Res.string.minutes_short, this)
} else {
    stringResource(
        Res.string.hours_and_minutes_short,
        this / 60,
        (this % 60).toString().padStart(2, '0'),
    )
}
