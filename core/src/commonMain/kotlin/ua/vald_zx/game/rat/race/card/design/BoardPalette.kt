package ua.vald_zx.game.rat.race.card.design

import androidx.compose.runtime.Immutable

enum class BoardCellRank { Minor, Primary, Anchor }

@Immutable
data class BoardCellRamp(
    val minor: SemanticTone,
    val primary: SemanticTone,
    val anchor: SemanticTone,
) {
    operator fun get(rank: BoardCellRank): SemanticTone = when (rank) {
        BoardCellRank.Minor -> minor
        BoardCellRank.Primary -> primary
        BoardCellRank.Anchor -> anchor
    }
}

@Immutable
data class BoardCellColors(
    val service: BoardCellRamp,
    val asset: BoardCellRamp,
    val card: BoardCellRamp,
    val loss: BoardCellRamp,
    val life: BoardCellRamp,
)

private fun tone(fill: Long, edge: Long) = SemanticTone(
    androidx.compose.ui.graphics.Color(fill),
    androidx.compose.ui.graphics.Color(edge),
)

val DarkBoardCells = BoardCellColors(
    service = BoardCellRamp(
        minor = tone(0xFF4E3D08, 0xFF7F6A25),
        primary = tone(0xFF6B550B, 0xFFA78C31),
        anchor = tone(0xFF84690D, 0xFFC7A63D),
    ),
    asset = BoardCellRamp(
        minor = tone(0xFF074A2B, 0xFF247A52),
        primary = tone(0xFF0A643A, 0xFF2FA16B),
        anchor = tone(0xFF0C7D48, 0xFF38C080),
    ),
    card = BoardCellRamp(
        minor = tone(0xFF0B426B, 0xFF2F71A2),
        primary = tone(0xFF0F5993, 0xFF4B94CB),
        anchor = tone(0xFF126FB7, 0xFF7AAFD8),
    ),
    loss = BoardCellRamp(
        minor = tone(0xFF80100D, 0xFFC23D38),
        primary = tone(0xFFAD1611, 0xFFD5706D),
        anchor = tone(0xFFD51B15, 0xFFE09794),
    ),
    life = BoardCellRamp(
        minor = tone(0xFF6B0D82, 0xFFA739C3),
        primary = tone(0xFF9111B0, 0xFFC06DD5),
        anchor = tone(0xFFB215D9, 0xFFD193E0),
    ),
)

val LightBoardCells = BoardCellColors(
    service = BoardCellRamp(
        minor = tone(0xFFECD791, 0xFF997B19),
        primary = tone(0xFFDDB83D, 0xFF836A15),
        anchor = tone(0xFFBE9A22, 0xFF695411),
    ),
    asset = BoardCellRamp(
        minor = tone(0xFF8BEABE, 0xFF189158),
        primary = tone(0xFF26D683, 0xFF147C4B),
        anchor = tone(0xFF20B36F, 0xFF10633D),
    ),
    card = BoardCellRamp(
        minor = tone(0xFFBCDCF3, 0xFF2183CE),
        primary = tone(0xFF8CC1EB, 0xFF1D70B1),
        anchor = tone(0xFF55A5E1, 0xFF175A8E),
    ),
    loss = BoardCellRamp(
        minor = tone(0xFFF6CECC, 0xFFE04943),
        primary = tone(0xFFF0AAA7, 0xFFCF2822),
        anchor = tone(0xFFE87F7C, 0xFFA9201B),
    ),
    life = BoardCellRamp(
        minor = tone(0xFFEECCF6, 0xFFC144E1),
        primary = tone(0xFFE1A7F0, 0xFFAF22D3),
        anchor = tone(0xFFD27CE8, 0xFF8E1CAB),
    ),
)

val VividDarkBoardCells = BoardCellColors(
    service = BoardCellRamp(
        minor = tone(0xFF503D00, 0xFF8B6D07),
        primary = tone(0xFF6D5400, 0xFFB88F0A),
        anchor = tone(0xFF876700, 0xFFDBAB0C),
    ),
    asset = BoardCellRamp(
        minor = tone(0xFF004A27, 0xFF078249),
        primary = tone(0xFF006536, 0xFF09AB5F),
        anchor = tone(0xFF007D42, 0xFF0BCC72),
    ),
    card = BoardCellRamp(
        minor = tone(0xFF004173, 0xFF0A73C4),
        primary = tone(0xFF00589C, 0xFF259AF3),
        anchor = tone(0xFF006DC1, 0xFF67B8F7),
    ),
    loss = BoardCellRamp(
        minor = tone(0xFF850400, 0xFFE1130C),
        primary = tone(0xFFB20600, 0xFFF76660),
        anchor = tone(0xFFD90700, 0xFFF99692),
    ),
    life = BoardCellRamp(
        minor = tone(0xFF6C0088, 0xFFBB0CE6),
        primary = tone(0xFF9200B7, 0xFFD960F7),
        anchor = tone(0xFFB300E0, 0xFFE592F9),
    ),
)

val VividLightBoardCells = BoardCellColors(
    service = BoardCellRamp(
        minor = tone(0xFFF8D55F, 0xFF9E7900),
        primary = tone(0xFFE8B40A, 0xFF876700),
        anchor = tone(0xFFC39808, 0xFF6D5400),
    ),
    asset = BoardCellRamp(
        minor = tone(0xFF1BF590, 0xFF00924E),
        primary = tone(0xFF09D877, 0xFF007D42),
        anchor = tone(0xFF08B464, 0xFF006536),
    ),
    card = BoardCellRamp(
        minor = tone(0xFFB3DDFC, 0xFF0080E3),
        primary = tone(0xFF7BC2F9, 0xFF006DC1),
        anchor = tone(0xFF37A3F7, 0xFF00589C),
    ),
    loss = BoardCellRamp(
        minor = tone(0xFFFDCBCA, 0xFFFC0800),
        primary = tone(0xFFFBA5A2, 0xFFD90700),
        anchor = tone(0xFFF97470, 0xFFB20600),
    ),
    life = BoardCellRamp(
        minor = tone(0xFFF3CAFD, 0xFFCF12FF),
        primary = tone(0xFFE9A1FB, 0xFFB300E0),
        anchor = tone(0xFFDE71F9, 0xFF9200B7),
    ),
)
