package ua.vald_zx.game.rat.race.card.screen.design

import ua.vald_zx.game.rat.race.card.design.createAuraGlowShader
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DesignDeckGlowTest {

    @Test
    fun breathStaysVisibleThroughoutTheWholeCycle() {
        var phase = 0f
        while (phase <= 1f) {
            val breath = deckGlowBreath(phase)
            assertTrue(breath >= 0.8f, "сяйво просіло надто сильно на фазі $phase: $breath")
            assertTrue(breath <= 1.05f, "сяйво вийшло за межі на фазі $phase: $breath")
            phase += 0.02f
        }
    }

    @Test
    fun breathLoopsSeamlessly() {
        assertTrue(abs(deckGlowBreath(0f) - deckGlowBreath(1f)) < 0.001f)
    }

    @Test
    fun shaderCompilesAndBuildsPaintOnJvm() {
        val paint = createAuraGlowShader().buildPaint(
            cardWidth = 68f,
            cardHeight = 90f,
            cornerRadius = 9.5f,
            stackShift = 6f,
            spread = 19f,
            time = 0.25f,
            isDark = true,
        )
        assertNotNull(paint)
    }
}
