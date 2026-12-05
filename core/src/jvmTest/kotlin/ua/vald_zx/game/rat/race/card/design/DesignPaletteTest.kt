package ua.vald_zx.game.rat.race.card.design

import ua.vald_zx.game.rat.race.card.shared.GeneratedWorldStyle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DesignPaletteTest {

    @Test
    fun allPalettesHaveDistinctAccentsAndCycleCleanly() {
        val accentsDark = DesignPalette.entries.map { it.scaffold(isDark = true).accent }.toSet()
        val accentsLight = DesignPalette.entries.map { it.scaffold(isDark = false).accent }.toSet()

        assertEquals(DesignPalette.entries.size, accentsDark.size)
        assertEquals(DesignPalette.entries.size, accentsLight.size)

        var current = DesignPalette.EMERALD
        val visited = mutableListOf<DesignPalette>()
        repeat(DesignPalette.entries.size) {
            visited += current
            current = current.next()
        }
        assertEquals(DesignPalette.entries.toList(), visited)
        assertEquals(DesignPalette.EMERALD, current)
    }

    @Test
    fun unknownIdFallsBackToEmeraldAndVividCombinesWithEveryPalette() {
        assertEquals(DesignPalette.EMERALD, DesignPalette.fromId(null))
        assertEquals(DesignPalette.EMERALD, DesignPalette.fromId("unknown"))
        DesignPalette.entries.forEach { palette ->
            assertEquals(palette, DesignPalette.fromId(palette.id))
            listOf(true, false).forEach { isDark ->
                val normal = designColorsFor(palette, isDark = isDark, vivid = false)
                val vivid = designColorsFor(palette, isDark = isDark, vivid = true)
                assertEquals(normal.scaffold, vivid.scaffold)
                assertNotEquals(normal.semantic, vivid.semantic)
                assertNotEquals(normal.scaffold.background, normal.scaffold.onSurface)
                assertNotEquals(normal.scaffold.accent, normal.scaffold.onAccent)
            }
        }
    }

    @Test
    fun generatedWorldStyleProducesReadableDarkAndLightThemes() {
        val mars = GeneratedWorldStyle(
            accentHex = "#FF7849",
            brassHex = "#E5A93C",
            surfaceHex = "#2A120A",
            soundPack = "tech",
        )
        val dark = mars.toDesignColors(DarkDesignColors)
        val light = mars.toDesignColors(LightDesignColors)
        assertNotNull(dark)
        assertNotNull(light)
        assertNotEquals(DarkDesignColors.scaffold, dark.scaffold)
        assertNotEquals(LightDesignColors.scaffold, light.scaffold)
        assertNotEquals(dark.scaffold.background, dark.scaffold.onSurface)
        assertNotEquals(light.scaffold.background, light.scaffold.onSurface)

        val broken = GeneratedWorldStyle(accentHex = "not-a-hex", brassHex = "#123456", surfaceHex = "#123456")
        assertNull(broken.toDesignColors(DarkDesignColors))
    }
}
