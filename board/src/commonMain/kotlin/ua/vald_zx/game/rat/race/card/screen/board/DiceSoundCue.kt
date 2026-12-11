package ua.vald_zx.game.rat.race.card.screen.board

import ua.vald_zx.game.rat.race.card.GameSound

internal const val DICE_ANIMATION_FRAMES = 180f
internal const val DICE_SOUND_LEAD_FRAMES = 2

internal enum class DiceSoundCue(val frame: Int, val sound: GameSound) {
    Throw(0, GameSound.DiceThrow),
    Impact(60, GameSound.DiceHitHard),
    Bounce(100, GameSound.DiceHitMedium),
    Hop(130, GameSound.DiceHitSoft),
    Settle(150, GameSound.DiceSettle);

    val progress: Float get() = (frame - DICE_SOUND_LEAD_FRAMES).coerceAtLeast(0) / DICE_ANIMATION_FRAMES
}

internal fun diceCuesPassed(from: Float, to: Float): List<DiceSoundCue> =
    DiceSoundCue.entries.filter { it.progress > from && it.progress <= to }

internal const val DICE_CUES_NOT_STARTED = -1f
