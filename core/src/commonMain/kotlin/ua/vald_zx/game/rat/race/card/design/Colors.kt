package ua.vald_zx.game.rat.race.card.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
enum class DesignPalette(val id: String) {
    EMERALD("emerald"),
    ROYAL_NAVY("royal_navy"),
    AMBER_GOLD("amber_gold"),
    CYBER_NEON("cyber_neon"),
    RUBY_VELVET("ruby_velvet");

    fun next(): DesignPalette = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromId(id: String?): DesignPalette = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

val DesignSeed = Color(0xFF0B8A5C)

val VividDesignSeed = Color(0xFF00D98B)

@Immutable
data class SemanticTone(
    val fill: Color,
    val edge: Color,
)

@Immutable
data class SemanticColors(
    val cash: SemanticTone,
    val positive: SemanticTone,
    val salary: SemanticTone,
    val business: SemanticTone,
    val bigBusiness: SemanticTone,
    val smallBusiness: SemanticTone,
    val negative: SemanticTone,
    val expenses: SemanticTone,
    val bankruptcy: SemanticTone,
    val action: SemanticTone,
    val buy: SemanticTone,
    val chance: SemanticTone,
    val start: SemanticTone,
    val family: SemanticTone,
    val store: SemanticTone,
    val deputy: SemanticTone,
    val divorce: SemanticTone,
    val shopping: SemanticTone,
    val inspection: SemanticTone,
    val funds: SemanticTone,
    val desire: SemanticTone,
    val love: SemanticTone,
    val dream: SemanticTone,
    val exaltation: SemanticTone,
    val rest: SemanticTone,
)

@Immutable
data class ScaffoldColors(
    val background: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val surface4: Color,
    val outline: Color,
    val outlineStrong: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val accent: Color,
    val accentAlt: Color,
    val accentDim: Color,
    val onAccent: Color,
    val brass: Color,
    val brassInk: Color,
    val onFill: Color,
    val shadow: Color,
)

@Immutable
data class DesignColors(
    val scaffold: ScaffoldColors,
    val semantic: SemanticColors,
    val boardCells: BoardCellColors,
    val isDark: Boolean,
)

private val DarkScaffold = ScaffoldColors(
    background = Color(0xFF0A0F0D),
    surface1 = Color(0xFF101614),
    surface2 = Color(0xFF161E1B),
    surface3 = Color(0xFF1D2724),
    surface4 = Color(0xFF27332F),
    outline = Color(0xFF232D29),
    outlineStrong = Color(0xFF3A4842),
    onSurface = Color(0xFFEEF5F1),
    onSurfaceMuted = Color(0xFF8FA39A),
    accent = Color(0xFF4AE3A0),
    accentAlt = Color(0xFF3CC8E8),
    accentDim = Color(0xFF1FA874),
    onAccent = Color(0xFF032217),
    brass = Color(0xFFFFC65C),
    brassInk = Color(0xFF2B1D02),
    onFill = Color(0xFFF5F8F6),
    shadow = Color(0xA6000000),
)

private val LightScaffold = ScaffoldColors(
    background = Color(0xFFF2F5F3),
    surface1 = Color(0xFFFAFCFB),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFEEF2F0),
    surface4 = Color(0xFFE3E9E6),
    outline = Color(0xFFDDE4E0),
    outlineStrong = Color(0xFFBAC6C0),
    onSurface = Color(0xFF0D1411),
    onSurfaceMuted = Color(0xFF56645D),
    accent = Color(0xFF0B8A5C),
    accentAlt = Color(0xFF0A84A8),
    accentDim = Color(0xFF12A870),
    onAccent = Color(0xFFFFFFFF),
    brass = Color(0xFFB07A00),
    brassInk = Color(0xFFFFFFFF),
    onFill = Color(0xFF121916),
    shadow = Color(0x2E10261C),
)

private fun tone(fill: Long, edge: Long) = SemanticTone(Color(fill), Color(edge))

private val DarkSemantic = SemanticColors(
    cash = tone(0xFF1B683E, 0xFF5CA477),
    positive = tone(0xFF296818, 0xFF64A556),
    salary = tone(0xFF5E5D00, 0xFF979828),
    business = tone(0xFF036946, 0xFF53A57F),
    bigBusiness = tone(0xFF006E4A, 0xFF15AB83),
    smallBusiness = tone(0xFF3F6246, 0xFF789D7F),
    negative = tone(0xFF9E2225, 0xFFE3645E),
    expenses = tone(0xFF92361F, 0xFFD5725A),
    bankruptcy = tone(0xFF814151, 0xFFC17B8B),
    action = tone(0xFF7D4C00, 0xFFBB881A),
    buy = tone(0xFF933800, 0xFFD67523),
    chance = tone(0xFF7D4A07, 0xFFBC854D),
    start = tone(0xFF735400, 0xFFAF8F00),
    family = tone(0xFF1C5C8C, 0xFF5A98CB),
    store = tone(0xFF006095, 0xFF259ED6),
    deputy = tone(0xFF425490, 0xFF7A8FD0),
    divorce = tone(0xFF1E55A4, 0xFF5992E7),
    shopping = tone(0xFF006768, 0xFF42A3A3),
    inspection = tone(0xFF29616B, 0xFF659DA7),
    funds = tone(0xFF5E4793, 0xFF9882D4),
    desire = tone(0xFF793F75, 0xFFB879B2),
    love = tone(0xFF873761, 0xFFC8729C),
    dream = tone(0xFF753A8D, 0xFFB276CD),
    exaltation = tone(0xFF555473, 0xFF8E8EB0),
    rest = tone(0xFF54595E, 0xFF8E9398),
)

private val LightSemantic = SemanticColors(
    cash = tone(0xFFB4EEC7, 0xFF438C60),
    positive = tone(0xFFC2ECB9, 0xFF4D8C3E),
    salary = tone(0xFFE1E3A6, 0xFF808000),
    business = tone(0xFFAEEFCE, 0xFF388D68),
    bigBusiness = tone(0xFFA9F0D4, 0xFF00926B),
    smallBusiness = tone(0xFFC3EAC9, 0xFF618568),
    negative = tone(0xFFFFCAC3, 0xFFC74B47),
    expenses = tone(0xFFFFCCBB, 0xFFBA5A42),
    bankruptcy = tone(0xFFFFC8D7, 0xFFA76373),
    action = tone(0xFFFAD9A2, 0xFFA27000),
    buy = tone(0xFFFFD1AC, 0xFFBB5D00),
    chance = tone(0xFFFFD4A6, 0xFFA36D34),
    start = tone(0xFFEEDEA1, 0xFF967700),
    family = tone(0xFFB2E4FF, 0xFF4280B2),
    store = tone(0xFFAAE7FF, 0xFF0085BC),
    deputy = tone(0xFFC9DCFF, 0xFF6377B6),
    divorce = tone(0xFFBEE0FF, 0xFF417ACC),
    shopping = tone(0xFF9DEFEE, 0xFF238B8B),
    inspection = tone(0xFFB0EAF4, 0xFF4D848E),
    funds = tone(0xFFE1D4FF, 0xFF806AB9),
    desire = tone(0xFFFDCBF8, 0xFF9E6199),
    love = tone(0xFFFFC9E5, 0xFFAE5A84),
    dream = tone(0xFFF2CFFF, 0xFF995EB3),
    exaltation = tone(0xFFDADAFF, 0xFF777797),
    rest = tone(0xFFD9DFE5, 0xFF767B80),
)

private val VividDarkSemantic = SemanticColors(
    cash = tone(0xFF007A38, 0xFF2BE47E),
    positive = tone(0xFF2A7A00, 0xFF74F03A),
    salary = tone(0xFF6E6100, 0xFFE3D01F),
    business = tone(0xFF00754F, 0xFF19E0A0),
    bigBusiness = tone(0xFF007555, 0xFF00F5AE),
    smallBusiness = tone(0xFF3F7A1F, 0xFF9BE86B),
    negative = tone(0xFFB3001B, 0xFFFF5C6E),
    expenses = tone(0xFFB33A00, 0xFFFF7F42),
    bankruptcy = tone(0xFF9E0044, 0xFFFF5C96),
    action = tone(0xFF8A5C00, 0xFFFFC61A),
    buy = tone(0xFF9E4A00, 0xFFFF9126),
    chance = tone(0xFF8F5000, 0xFFFFAE33),
    start = tone(0xFF7A6A00, 0xFFFFE01F),
    family = tone(0xFF0F4FA8, 0xFF5AA8FF),
    store = tone(0xFF00648F, 0xFF00C2FF),
    deputy = tone(0xFF2A2FB3, 0xFF7C86FF),
    divorce = tone(0xFF0B47B3, 0xFF4D92FF),
    shopping = tone(0xFF00706F, 0xFF00E5E5),
    inspection = tone(0xFF00646E, 0xFF3FD5EC),
    funds = tone(0xFF5A18B3, 0xFFB07AFF),
    desire = tone(0xFF9E008F, 0xFFFF6BEC),
    love = tone(0xFFA8004F, 0xFFFF64A8),
    dream = tone(0xFF6E0FB3, 0xFFC97AFF),
    exaltation = tone(0xFF4442B3, 0xFF9E9CFF),
    rest = tone(0xFF44505C, 0xFF9FB0BE),
)

private val VividLightSemantic = SemanticColors(
    cash = tone(0xFF17D07A, 0xFF00794A),
    positive = tone(0xFF5DE02E, 0xFF2E7D00),
    salary = tone(0xFFE8E11A, 0xFF8A8300),
    business = tone(0xFF12C97E, 0xFF00734A),
    bigBusiness = tone(0xFF00E5A0, 0xFF00875E),
    smallBusiness = tone(0xFF8CE86B, 0xFF4F8F2E),
    negative = tone(0xFFFF4A4A, 0xFFB3000A),
    expenses = tone(0xFFFF6A2B, 0xFFB33000),
    bankruptcy = tone(0xFFFF3D7F, 0xFFB0003F),
    action = tone(0xFFFFC400, 0xFFB37A00),
    buy = tone(0xFFFF8A00, 0xFFB35400),
    chance = tone(0xFFFFA31A, 0xFFA85F00),
    start = tone(0xFFFFE000, 0xFFA38A00),
    family = tone(0xFF35B8FF, 0xFF00629E),
    store = tone(0xFF00B4FF, 0xFF0072B3),
    deputy = tone(0xFF6E7CFF, 0xFF2A2FB3),
    divorce = tone(0xFF2E8BFF, 0xFF0B4FB3),
    shopping = tone(0xFF00D8D8, 0xFF007A7A),
    inspection = tone(0xFF3FC7E8, 0xFF00708C),
    funds = tone(0xFFA45BFF, 0xFF5B18B3),
    desire = tone(0xFFFF5BE0, 0xFFA8009B),
    love = tone(0xFFFF4D94, 0xFFB3005A),
    dream = tone(0xFFC85BFF, 0xFF7A0FB3),
    exaltation = tone(0xFF8E8CFF, 0xFF4442B3),
    rest = tone(0xFFB8C4CC, 0xFF5A6672),
)

private val RoyalNavyDarkScaffold = ScaffoldColors(
    background = Color(0xFF0A0D16),
    surface1 = Color(0xFF10141F),
    surface2 = Color(0xFF161B29),
    surface3 = Color(0xFF1D2334),
    surface4 = Color(0xFF272E42),
    outline = Color(0xFF232A3C),
    outlineStrong = Color(0xFF3A4560),
    onSurface = Color(0xFFEEF2FB),
    onSurfaceMuted = Color(0xFF8E9AB8),
    accent = Color(0xFF7AA8FF),
    accentAlt = Color(0xFFA98BFF),
    accentDim = Color(0xFF4A7BE0),
    onAccent = Color(0xFF07173A),
    brass = Color(0xFFFFC65C),
    brassInk = Color(0xFF2B1D02),
    onFill = Color(0xFFF4F6FC),
    shadow = Color(0xA6000000),
)

private val RoyalNavyLightScaffold = ScaffoldColors(
    background = Color(0xFFF2F4F9),
    surface1 = Color(0xFFFAFBFE),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFEEF1F8),
    surface4 = Color(0xFFE3E8F2),
    outline = Color(0xFFDCE2EE),
    outlineStrong = Color(0xFFB7C1D6),
    onSurface = Color(0xFF0D1220),
    onSurfaceMuted = Color(0xFF545F78),
    accent = Color(0xFF2459D6),
    accentAlt = Color(0xFF6B4BE0),
    accentDim = Color(0xFF3A70EA),
    onAccent = Color(0xFFFFFFFF),
    brass = Color(0xFFA87400),
    brassInk = Color(0xFFFFFFFF),
    onFill = Color(0xFF121826),
    shadow = Color(0x2E101A3B),
)

private val AmberGoldDarkScaffold = ScaffoldColors(
    background = Color(0xFF110D0A),
    surface1 = Color(0xFF181310),
    surface2 = Color(0xFF201A15),
    surface3 = Color(0xFF29221C),
    surface4 = Color(0xFF352C25),
    outline = Color(0xFF2E2620),
    outlineStrong = Color(0xFF4E4238),
    onSurface = Color(0xFFFBF5EF),
    onSurfaceMuted = Color(0xFFB3A393),
    accent = Color(0xFFFFB547),
    accentAlt = Color(0xFFFF7A59),
    accentDim = Color(0xFFD98A1A),
    onAccent = Color(0xFF2E1A02),
    brass = Color(0xFFFFD98A),
    brassInk = Color(0xFF2E2004),
    onFill = Color(0xFFFBF6F1),
    shadow = Color(0xA6000000),
)

private val AmberGoldLightScaffold = ScaffoldColors(
    background = Color(0xFFF8F4EF),
    surface1 = Color(0xFFFDFBF8),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFF4EEE7),
    surface4 = Color(0xFFEBE3D9),
    outline = Color(0xFFE6DDD2),
    outlineStrong = Color(0xFFCDBFAE),
    onSurface = Color(0xFF1C140C),
    onSurfaceMuted = Color(0xFF6A5948),
    accent = Color(0xFFB4610A),
    accentAlt = Color(0xFFD04A2A),
    accentDim = Color(0xFFD07A1C),
    onAccent = Color(0xFFFFFFFF),
    brass = Color(0xFF9A6400),
    brassInk = Color(0xFFFFFFFF),
    onFill = Color(0xFF1C150E),
    shadow = Color(0x2E2B1D0E),
)

private val CyberNeonDarkScaffold = ScaffoldColors(
    background = Color(0xFF0B0814),
    surface1 = Color(0xFF120E1F),
    surface2 = Color(0xFF19142A),
    surface3 = Color(0xFF211B37),
    surface4 = Color(0xFF2C2447),
    outline = Color(0xFF282042),
    outlineStrong = Color(0xFF463A6E),
    onSurface = Color(0xFFF3F0FC),
    onSurfaceMuted = Color(0xFFA096C2),
    accent = Color(0xFF4CE8FF),
    accentAlt = Color(0xFFFF5FD2),
    accentDim = Color(0xFF1BB8D6),
    onAccent = Color(0xFF03222B),
    brass = Color(0xFFFF7ADB),
    brassInk = Color(0xFF2E0624),
    onFill = Color(0xFFF6F3FC),
    shadow = Color(0xA6000000),
)

private val CyberNeonLightScaffold = ScaffoldColors(
    background = Color(0xFFF5F2FC),
    surface1 = Color(0xFFFCFBFF),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFF0ECFA),
    surface4 = Color(0xFFE6E0F5),
    outline = Color(0xFFE2DBF2),
    outlineStrong = Color(0xFFC3B8E0),
    onSurface = Color(0xFF140E26),
    onSurfaceMuted = Color(0xFF5A4F78),
    accent = Color(0xFF6D28D9),
    accentAlt = Color(0xFFDB2777),
    accentDim = Color(0xFF8B5CF6),
    onAccent = Color(0xFFFFFFFF),
    brass = Color(0xFFBE1F9B),
    brassInk = Color(0xFFFFFFFF),
    onFill = Color(0xFF171126),
    shadow = Color(0x2E201247),
)

private val RubyVelvetDarkScaffold = ScaffoldColors(
    background = Color(0xFF12090C),
    surface1 = Color(0xFF1A0F13),
    surface2 = Color(0xFF22151A),
    surface3 = Color(0xFF2C1C22),
    surface4 = Color(0xFF39252D),
    outline = Color(0xFF33212A),
    outlineStrong = Color(0xFF553845),
    onSurface = Color(0xFFFCF1F4),
    onSurfaceMuted = Color(0xFFBE98A5),
    accent = Color(0xFFFF7A9C),
    accentAlt = Color(0xFFFFA26B),
    accentDim = Color(0xFFE04C72),
    onAccent = Color(0xFF3A0716),
    brass = Color(0xFFF2BE5C),
    brassInk = Color(0xFF2E1F04),
    onFill = Color(0xFFFCF4F6),
    shadow = Color(0xA6000000),
)

private val RubyVelvetLightScaffold = ScaffoldColors(
    background = Color(0xFFFAF3F5),
    surface1 = Color(0xFFFEFAFB),
    surface2 = Color(0xFFFFFFFF),
    surface3 = Color(0xFFF7EDF0),
    surface4 = Color(0xFFEFE1E6),
    outline = Color(0xFFEBDCE1),
    outlineStrong = Color(0xFFD2BAC2),
    onSurface = Color(0xFF210E14),
    onSurfaceMuted = Color(0xFF6E4F59),
    accent = Color(0xFFBE1E4E),
    accentAlt = Color(0xFFE0592A),
    accentDim = Color(0xFFDA3A66),
    onAccent = Color(0xFFFFFFFF),
    brass = Color(0xFFA87400),
    brassInk = Color(0xFFFFFFFF),
    onFill = Color(0xFF211015),
    shadow = Color(0x2E36101B),
)

fun DesignPalette.scaffold(isDark: Boolean): ScaffoldColors = when (this) {
    DesignPalette.EMERALD -> if (isDark) DarkScaffold else LightScaffold
    DesignPalette.ROYAL_NAVY -> if (isDark) RoyalNavyDarkScaffold else RoyalNavyLightScaffold
    DesignPalette.AMBER_GOLD -> if (isDark) AmberGoldDarkScaffold else AmberGoldLightScaffold
    DesignPalette.CYBER_NEON -> if (isDark) CyberNeonDarkScaffold else CyberNeonLightScaffold
    DesignPalette.RUBY_VELVET -> if (isDark) RubyVelvetDarkScaffold else RubyVelvetLightScaffold
}

fun DesignPalette.seedColor(vivid: Boolean): Color = when (this) {
    DesignPalette.EMERALD -> if (vivid) VividDesignSeed else DesignSeed
    DesignPalette.ROYAL_NAVY -> if (vivid) Color(0xFF2563EB) else Color(0xFF1D4ED8)
    DesignPalette.AMBER_GOLD -> if (vivid) Color(0xFFF59E0B) else Color(0xFFB46900)
    DesignPalette.CYBER_NEON -> if (vivid) Color(0xFF06B6D4) else Color(0xFF6D28D9)
    DesignPalette.RUBY_VELVET -> if (vivid) Color(0xFFE11D48) else Color(0xFFB91C4A)
}

fun designColorsFor(palette: DesignPalette, isDark: Boolean, vivid: Boolean): DesignColors {
    val semantic = when {
        isDark -> if (vivid) VividDarkSemantic else DarkSemantic
        else -> if (vivid) VividLightSemantic else LightSemantic
    }
    val boardCells = when {
        isDark -> if (vivid) VividDarkBoardCells else DarkBoardCells
        else -> if (vivid) VividLightBoardCells else LightBoardCells
    }
    return DesignColors(
        scaffold = palette.scaffold(isDark),
        semantic = semantic,
        boardCells = boardCells,
        isDark = isDark,
    )
}

val DarkDesignColors = DesignColors(DarkScaffold, DarkSemantic, DarkBoardCells, isDark = true)
val LightDesignColors = DesignColors(LightScaffold, LightSemantic, LightBoardCells, isDark = false)
val VividDarkDesignColors = DesignColors(DarkScaffold, VividDarkSemantic, VividDarkBoardCells, isDark = true)
val VividLightDesignColors = DesignColors(LightScaffold, VividLightSemantic, VividLightBoardCells, isDark = false)

val LocalDesignColors = staticCompositionLocalOf { DarkDesignColors }
