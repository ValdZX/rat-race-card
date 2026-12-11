package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.glow
import ua.vald_zx.game.rat.race.card.screen.design.LocalCardTone

@Composable
fun CardStamp(
    glyph: String,
    unitTS: TextUnit,
    unitDp: Dp,
    id: Int? = null,
    glyphSize: Float = 20f,
) {
    val tone = LocalCardTone.current
    val ink = Design.scaffold.onFill
    val shape = RoundedCornerShape(unitDp * 12)
    Box(modifier = Modifier.size(unitDp * STAMP_SIZE, unitDp * (STAMP_SIZE + if (id == null) 0 else ID_OVERHANG))) {
        Box(
            modifier = Modifier
                .size(unitDp * STAMP_SIZE)
                .glow(tone.edge, shape, strength = 0.6f)
                .clip(shape)
                .background(Brush.linearGradient(listOf(lerp(tone.fill, tone.edge, 0.15f), lerp(tone.fill, tone.edge, 0.65f))))
                .border(unitDp, Color.White.copy(alpha = 0.22f), shape)
                .padding(unitDp * 4),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = glyph,
                style = TextStyle(
                    color = ink,
                    fontSize = unitTS * glyphSize,
                    lineHeight = unitTS * glyphSize,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                ),
                autoSize = TextAutoSize.StepBased(
                    minFontSize = unitTS * MIN_STAMP_GLYPH_SIZE,
                    maxFontSize = unitTS * glyphSize,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (id != null) {
            BasicText(
                text = "#$id",
                style = Design.type.monoMeta.copy(
                    color = tone.edge,
                    fontSize = unitTS * ID_SIZE,
                    lineHeight = unitTS * ID_SIZE,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = unitDp)
                    .clip(RoundedCornerShape(50))
                    .background(Design.scaffold.surface1)
                    .border(unitDp, tone.edge.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = unitDp * 5, vertical = unitDp),
            )
        }
    }
}

private const val STAMP_SIZE = 42
private const val ID_OVERHANG = 9
private const val ID_SIZE = 9f
private const val MIN_STAMP_GLYPH_SIZE = 6f
