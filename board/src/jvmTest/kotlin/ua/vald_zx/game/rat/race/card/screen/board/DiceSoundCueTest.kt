package ua.vald_zx.game.rat.race.card.screen.board

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.float
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class DiceSoundCueTest {

    @Test
    fun impactCuesLandWhereTheDiceShadowTouchesTheBoard() {
        (1..6).forEach { side ->
            val animation = Json.parseToJsonElement(
                File("../core/src/commonMain/composeResources/files/cube_$side.json").readText()
            ).jsonObject
            assertEquals(DICE_ANIMATION_FRAMES.toInt(), animation["op"]!!.jsonPrimitive.int, "cube_$side length")
            assertEquals(
                DiceSoundCue.entries.drop(1).map { it.frame },
                shadowContactFrames(animation),
                "cube_$side contacts",
            )
        }
    }

    @Test
    fun everyCueSoundsOnceInOrderAsTheAnimationPlays() {
        val heard = mutableListOf<DiceSoundCue>()
        var last = DICE_CUES_NOT_STARTED
        (0..DICE_ANIMATION_FRAMES.toInt()).map { it / DICE_ANIMATION_FRAMES }.forEach { progress ->
            heard += diceCuesPassed(last, progress)
            last = progress
        }
        assertEquals(DiceSoundCue.entries.toList(), heard)
    }

    @Test
    fun droppedFramesStillSoundEveryPassedCue() {
        val heard = listOf(0f, 0.2f, 0.9f, 1f).fold(DICE_CUES_NOT_STARTED to emptyList<DiceSoundCue>()) { (last, cues), progress ->
            progress to cues + diceCuesPassed(last, progress)
        }.second
        assertEquals(DiceSoundCue.entries.toList(), heard)
    }

    @Test
    fun cuesLeadTheirFrameSlightly() {
        DiceSoundCue.entries.drop(1).forEach { cue ->
            assertEquals((cue.frame - DICE_SOUND_LEAD_FRAMES) / DICE_ANIMATION_FRAMES, cue.progress)
        }
    }

    private fun shadowContactFrames(animation: JsonObject): List<Int> {
        val shadow = animation["layers"]!!.jsonArray.map { it.jsonObject }
            .first { it["nm"]!!.jsonPrimitive.content == "shade 2" }
        val keyframes = shadow["ks"]!!.jsonObject["s"]!!.jsonObject["k"]!!.jsonArray.map { it.jsonObject }
        val scales = keyframes.map { it["s"]!!.jsonArray.first().jsonPrimitive.float }
        val grounded = scales.max()
        return keyframes.zip(scales)
            .filter { (_, scale) -> scale == grounded }
            .map { (keyframe, _) -> keyframe["t"]!!.jsonPrimitive.float.toInt() }
            .filter { it > 0 }
    }
}
