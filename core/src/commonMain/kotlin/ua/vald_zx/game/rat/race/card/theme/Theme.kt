package ua.vald_zx.game.rat.race.card.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import com.materialkolor.DynamicMaterialTheme
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicMaterialThemeState
import ua.vald_zx.game.rat.race.card.design.DarkDesignColors
import ua.vald_zx.game.rat.race.card.design.DesignSeed
import ua.vald_zx.game.rat.race.card.design.LightDesignColors
import ua.vald_zx.game.rat.race.card.design.LocalDesignColors
import ua.vald_zx.game.rat.race.card.design.LocalDesignTypography
import ua.vald_zx.game.rat.race.card.design.VividDarkDesignColors
import ua.vald_zx.game.rat.race.card.design.VividDesignSeed
import ua.vald_zx.game.rat.race.card.design.VividLightDesignColors
import ua.vald_zx.game.rat.race.card.design.designTypography
import ua.vald_zx.game.rat.race.card.vividPaletteEnabled

val LocalThemeIsDark = compositionLocalOf { mutableStateOf(true) }

@Composable
fun AppTheme(
    forceDark: Boolean? = null,
    content: @Composable () -> Unit
) {
    val systemInDarkTheme = isSystemInDarkTheme()
    val isDarkState = remember { mutableStateOf(forceDark ?: systemInDarkTheme) }
    val isDark by isDarkState
    val vivid = vividPaletteEnabled.value

    val typography = montserratTypography()
    val colors = when {
        isDark -> if (vivid) DarkVividColors else DarkIfobsColors
        else -> if (vivid) LightVividColors else LightIfobsColors
    }
    val colorPalette = remember { colors.copy() }
    colorPalette.update(colors)
    val designColors = when {
        isDark -> if (vivid) VividDarkDesignColors else DarkDesignColors
        else -> if (vivid) VividLightDesignColors else LightDesignColors
    }

    val dynamicThemeState = rememberDynamicMaterialThemeState(
        isDark = isDark,
        style = if (vivid) PaletteStyle.Vibrant else PaletteStyle.TonalSpot,
        primary = if (vivid) VividDesignSeed else DesignSeed,
    )
    CompositionLocalProvider(
        LocalThemeIsDark provides isDarkState,
        LocalAppColors provides colorPalette,
        LocalDesignColors provides designColors,
        LocalDesignTypography provides designTypography(),
    ) {
        DynamicMaterialTheme(
            state = dynamicThemeState,
            typography = typography,
            animate = true,
            content = {
                Surface(
                    color = designColors.scaffold.background,
                    contentColor = designColors.scaffold.onSurface,
                    content = content,
                )
            },
        )
    }
}

object AppTheme {
    val colors: AppColors
        @Composable
        get() = LocalAppColors.current
}

@Composable
internal expect fun SystemAppearance(isDark: Boolean)
