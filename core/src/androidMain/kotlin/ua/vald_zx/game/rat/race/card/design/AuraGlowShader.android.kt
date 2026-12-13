package ua.vald_zx.game.rat.race.card.design

import android.graphics.Paint as AndroidPaint
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposePaint

private class AndroidAuraGlowShader : AuraGlowShader {
    private val runtimeShader: Any? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        createRuntimeShader()
    } else {
        null
    }

    override fun buildPaint(
        cardWidth: Float,
        cardHeight: Float,
        cornerRadius: Float,
        stackShift: Float,
        spread: Float,
        time: Float,
        isDark: Boolean,
    ): Paint? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val shader = runtimeShader as? RuntimeShader ?: return null
        return updateAndWrapShader(
            shader = shader,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            cornerRadius = cornerRadius,
            stackShift = stackShift,
            spread = spread,
            time = time,
            isDark = isDark,
        )
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createRuntimeShader(): RuntimeShader = RuntimeShader(AURA_GLOW_SKSL)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun updateAndWrapShader(
        shader: RuntimeShader,
        cardWidth: Float,
        cardHeight: Float,
        cornerRadius: Float,
        stackShift: Float,
        spread: Float,
        time: Float,
        isDark: Boolean,
    ): Paint {
        shader.setFloatUniform("uCardSize", cardWidth, cardHeight)
        shader.setFloatUniform("uCornerRadius", cornerRadius)
        shader.setFloatUniform("uStackShift", stackShift)
        shader.setFloatUniform("uSpread", spread)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
        return AndroidPaint().apply {
            this.shader = shader
        }.asComposePaint()
    }
}

actual fun createAuraGlowShader(): AuraGlowShader = AndroidAuraGlowShader()
