package ua.vald_zx.game.rat.race.card

import ua.vald_zx.game.rat.race.card.design.DesignPalette
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameSoundResourcesTest {

    @Test
    fun everySoundHasAFileInEveryPack() {
        val missing = SoundPack.entries.flatMap { pack ->
            GameSound.entries.map { it.resourceFor(pack) }
        }.distinct().filterNot { File("src/commonMain/composeResources/${it}").isFile }
        assertTrue(missing.isEmpty(), "Missing sound files: $missing")
    }

    @Test
    fun everyColourThemeHasItsOwnMusic() {
        val tracks = DesignPalette.entries.map { it.musicResource }
        val missing = tracks.filterNot { File("src/commonMain/composeResources/$it").isFile }
        assertTrue(missing.isEmpty(), "Missing theme music: $missing")
        assertEquals(tracks.size, tracks.map { File("src/commonMain/composeResources/$it").readBytes().contentHashCode() }.toSet().size)
    }
}
