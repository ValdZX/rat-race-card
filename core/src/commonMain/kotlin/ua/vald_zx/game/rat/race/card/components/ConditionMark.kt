package ua.vald_zx.game.rat.race.card.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun ConditionMark(
    done: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = this.size.minDimension / 8f
        val radius = (this.size.minDimension - stroke) / 2f
        drawCircle(color = color, radius = radius, style = Stroke(width = stroke))
        if (done) {
            val side = this.size.minDimension
            val check = Path().apply {
                moveTo(side * 0.28f, side * 0.52f)
                lineTo(side * 0.44f, side * 0.68f)
                lineTo(side * 0.74f, side * 0.34f)
            }
            drawPath(
                path = check,
                color = color,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}
