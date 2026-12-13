package ua.vald_zx.game.rat.race.card.design

import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposePaint
import org.jetbrains.skia.Paint as SkiaPaint
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val auraGlowEffect: RuntimeEffect by lazy {
    RuntimeEffect.makeForShader(AURA_GLOW_SKSL)
}

private object SkiaAuraGlowShader : AuraGlowShader {
    override fun buildPaint(
        cardWidth: Float,
        cardHeight: Float,
        cornerRadius: Float,
        stackShift: Float,
        spread: Float,
        time: Float,
        isDark: Boolean,
    ): Paint {
        val builder = RuntimeShaderBuilder(auraGlowEffect)
        builder.uniform("uCardSize", cardWidth, cardHeight)
        builder.uniform("uCornerRadius", cornerRadius)
        builder.uniform("uStackShift", stackShift)
        builder.uniform("uSpread", spread)
        builder.uniform("uTime", time)
        builder.uniform("uIsDark", if (isDark) 1f else 0f)
        return SkiaPaint().apply {
            shader = builder.makeShader()
        }.asComposePaint()
    }
}

actual fun createAuraGlowShader(): AuraGlowShader = SkiaAuraGlowShader
