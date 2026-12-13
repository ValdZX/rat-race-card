package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.EButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val WHEEL_FULL_SPINS = 5
private const val WHEEL_SPIN_DURATION_MS = 3200
private val WheelDecelerateEasing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1.0f)

internal fun wheelTargetRotation(sectorIndex: Int, sectorCount: Int): Float {
    if (sectorCount <= 0) return 0f
    val sweep = 360f / sectorCount
    val sliceCenter = sectorIndex * sweep + sweep / 2f
    val normalized = ((270f - sliceCenter) % 360f + 360f) % 360f
    return WHEEL_FULL_SPINS * 360f + normalized
}

@Composable
internal fun BoxWithConstraintsScope.WheelOfFortuneCardFront(
    cardLink: CardLink,
    card: BoardCard.Chance.WheelOfFortune,
    vm: BoardViewModel,
) {
    val state by vm.uiState.collectAsState()
    val spinResult = state.board.wheelSpinResult?.takeIf { it.cardId == cardLink.id }
    WheelOfFortuneCardBody(
        cardId = cardLink.id,
        card = card,
        spinResult = spinResult,
        isActivePlayer = state.currentPlayerIsActive,
        canAffordSpin = card.entryCost <= 0L || state.canBuy(card.entryCost),
        isBusy = state.isProgress,
        onSpin = { vm.spinWheel() },
        onSettle = { vm.settleWheel() },
        onSkip = { vm.declineWheel() },
        onDone = { vm.pass() },
    )
}

@Composable
internal fun BoxWithConstraintsScope.WheelOfFortuneCardBody(
    cardId: Int,
    card: BoardCard.Chance.WheelOfFortune,
    spinResult: WheelSpinResult?,
    isActivePlayer: Boolean,
    canAffordSpin: Boolean,
    isBusy: Boolean,
    onSpin: () -> Unit,
    onSettle: () -> Unit = {},
    onSkip: () -> Unit,
    onDone: () -> Unit,
) {
    val scale = rememberCardScale()
    val sectors = remember(card) { card.resolvedSectors() }
    val rotation = remember(cardId) { Animatable(0f) }
    var revealed by remember(cardId) { mutableStateOf(false) }

    LaunchedEffect(spinResult?.sectorIndex, spinResult?.playerId) {
        if (spinResult != null) {
            revealed = false
            val target = wheelTargetRotation(spinResult.sectorIndex, sectors.size)
            rotation.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = WHEEL_SPIN_DURATION_MS, easing = WheelDecelerateEasing),
            )
            revealed = true
            if (isActivePlayer && !spinResult.settled) {
                onSettle()
            }
        }
    }

    val sectorLabels = sectors.map { it.shortWheelLabel() }
    val wideLayout = maxWidth >= 420.dp
    val wheelSize = if (wideLayout) {
        min(maxWidth * 0.42f, 230.dp)
    } else {
        min(maxWidth * 0.62f, 200.dp)
    }

    val statusBlock: @Composable () -> Unit = {
        if (spinResult != null && revealed && spinResult.settled) {
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + scaleIn(initialScale = 0.92f),
            ) {
                WheelResultBanner(result = spinResult, scale = scale)
            }
        } else {
            val entryText = if (card.entryCost > 0L) {
                card.entryCost.formatAmount()
            } else {
                stringResource(Res.string.wheel_free_entry)
            }
            CardFigures(
                listOf(
                    CardFigure(
                        label = stringResource(Res.string.wheel_entry_label),
                        value = entryText,
                        accent = card.entryCost <= 0L,
                    )
                ),
                scale,
            )
        }
    }

    val actionsBlock: @Composable () -> Unit = {
        if (isActivePlayer) {
            CardActions(scale) {
                when {
                    spinResult == null -> {
                        EButton(
                            kind = DesignButtonKind.Tonal,
                            enabled = !isBusy,
                            onClick = onSkip,
                            title = stringResource(Res.string.wheel_skip),
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                        EButton(
                            kind = DesignButtonKind.Filled,
                            enabled = !isBusy && canAffordSpin,
                            onClick = onSpin,
                            title = if (card.entryCost > 0L) {
                                stringResource(Res.string.wheel_spin)
                            } else {
                                stringResource(Res.string.wheel_spin_free)
                            },
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                    }

                    !revealed || !spinResult.settled -> {
                        EButton(
                            kind = DesignButtonKind.Tonal,
                            enabled = false,
                            onClick = {},
                            title = stringResource(Res.string.wheel_spinning),
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                    }

                    else -> {
                        EButton(
                            kind = DesignButtonKind.Filled,
                            enabled = !isBusy,
                            onClick = onDone,
                            title = stringResource(Res.string.wheel_done),
                            unitTS = scale.unitTS,
                            unitDp = scale.unitDp,
                        )
                    }
                }
            }
        }
    }

    CardLayout(scale) {
        if (wideLayout) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(scale.gap * 1.5f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FortuneWheelCanvas(
                    sectors = sectors,
                    labels = sectorLabels,
                    rotationDeg = rotation.value,
                    winningIndex = if (revealed) spinResult?.sectorIndex else null,
                    wheelSize = wheelSize,
                    modifier = Modifier
                        .size(wheelSize)
                        .testTag("fortune-wheel"),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(scale.gap),
                ) {
                    CardHeader(
                        title = card.name.ifBlank { stringResource(Res.string.wheel_title) },
                        scale = scale,
                        stamp = { CardStamp(glyph = "★", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardId) },
                    )
                    if (card.description.isNotBlank()) {
                        CardDescription(card.description, scale, compact = true)
                    }
                    statusBlock()
                }
            }
            actionsBlock()
        } else {
            CardHeader(
                title = card.name.ifBlank { stringResource(Res.string.wheel_title) },
                scale = scale,
                stamp = { CardStamp(glyph = "★", unitTS = scale.unitTS, unitDp = scale.unitDp, id = cardId) },
            )
            if (card.description.isNotBlank()) {
                CardDescription(card.description, scale, compact = true)
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                FortuneWheelCanvas(
                    sectors = sectors,
                    labels = sectorLabels,
                    rotationDeg = rotation.value,
                    winningIndex = if (revealed) spinResult?.sectorIndex else null,
                    wheelSize = wheelSize,
                    modifier = Modifier
                        .size(wheelSize)
                        .testTag("fortune-wheel"),
                )
            }
            statusBlock()
            actionsBlock()
        }
    }
}

@Composable
private fun WheelResultBanner(
    result: WheelSpinResult,
    scale: CardScale,
) {
    val colors = Design.colors
    val isPositive = result.cashDelta > 0L || result.loanDelta < 0L
    val isNegative = result.cashDelta < 0L || result.loanDelta > 0L
    val accent = when {
        isPositive -> colors.semantic.positive.edge
        isNegative -> colors.semantic.negative.edge
        else -> colors.scaffold.onSurfaceMuted
    }
    val text = when {
        result.loanDelta < 0L -> stringResource(Res.string.wheel_result_loan_relief, (-result.loanDelta).formatAmount())
        result.cashDelta > 0L -> stringResource(Res.string.wheel_result_cash_gain, result.cashDelta.formatAmount())
        result.cashDelta < 0L -> stringResource(Res.string.wheel_result_cash_loss, (-result.cashDelta).formatAmount())
        result.loanDelta > 0L -> stringResource(Res.string.wheel_result_cash_loss, result.loanDelta.formatAmount())
        else -> stringResource(Res.string.wheel_result_empty)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(accent.copy(alpha = 0.16f))
            .border(1.5.dp, accent, DesignShapes.md)
            .padding(horizontal = scale.unitDp * 10, vertical = scale.unitDp * 6)
            .testTag("wheel-result-banner"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = Design.type.label.copy(
                fontSize = scale.unitTS * 12,
                fontWeight = FontWeight.Bold,
            ),
            color = colors.scaffold.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FortuneWheelCanvas(
    sectors: List<WheelSector>,
    labels: List<String>,
    rotationDeg: Float,
    winningIndex: Int?,
    wheelSize: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = Design.colors
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        color = Color.White,
        fontSize = (wheelSize.value * 0.048f).coerceIn(7f, 13f).sp,
        fontWeight = FontWeight.ExtraBold,
        textAlign = TextAlign.Center,
    )
    val brass = colors.scaffold.brass
    val rimDark = lerp(brass, Color.Black, 0.45f)
    val sliceCount = sectors.size.coerceAtLeast(1)
    val sweep = 360f / sliceCount

    val pegProgress = ((rotationDeg % sweep) + sweep) % sweep / sweep
    val pointerKickDeg = if (rotationDeg > 0f && winningIndex == null) {
        val nearPeg = 1f - (pegProgress * 4f).coerceAtMost(1f)
        nearPeg * 16f
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val radius = diameter * 0.44f
        val center = Offset(size.width / 2f, size.height / 2f + diameter * 0.03f)
        val wheelTopLeft = Offset(center.x - radius, center.y - radius)
        val wheelSize = Size(radius * 2f, radius * 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(brass.copy(alpha = 0.28f), Color.Transparent),
                center = center,
                radius = radius * 1.18f,
            ),
            radius = radius * 1.18f,
            center = center,
        )

        rotate(degrees = rotationDeg, pivot = center) {
            sectors.forEachIndexed { index, sector ->
                val startAngle = index * sweep
                val baseColor = sector.sliceColor()
                val isWinner = winningIndex == index
                val fillColor = if (isWinner) lerp(baseColor, Color.White, 0.22f) else baseColor
                drawArc(
                    color = fillColor,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = wheelTopLeft,
                    size = wheelSize,
                )
                drawArc(
                    color = Color.White.copy(alpha = if (isWinner) 0.95f else 0.32f),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = wheelTopLeft,
                    size = wheelSize,
                    style = Stroke(width = if (isWinner) radius * 0.045f else radius * 0.015f),
                )

                val midAngle = startAngle + sweep / 2f
                val label = labels.getOrElse(index) { "" }
                if (label.isNotEmpty()) {
                    val measured = textMeasurer.measure(
                        text = label,
                        style = labelStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val textRadius = radius * 0.62f
                    val rad = midAngle * PI / 180.0
                    val tx = center.x + (textRadius * cos(rad)).toFloat()
                    val ty = center.y + (textRadius * sin(rad)).toFloat()
                    rotate(degrees = midAngle, pivot = Offset(tx, ty)) {
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = tx - measured.size.width / 2f,
                                y = ty - measured.size.height / 2f,
                            ),
                        )
                    }
                }
            }
        }

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(lerp(brass, Color.White, 0.35f), brass, rimDark),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius),
            ),
            radius = radius,
            center = center,
            style = Stroke(width = radius * 0.085f),
        )

        val pegCount = sliceCount * 2
        val pegRadius = radius * 0.028f
        val pegOrbit = radius * 1.0f
        for (peg in 0 until pegCount) {
            val deg = peg * (360f / pegCount) + rotationDeg
            val rad = deg * PI / 180.0
            val px = center.x + (pegOrbit * cos(rad)).toFloat()
            val py = center.y + (pegOrbit * sin(rad)).toFloat()
            val lit = peg % 2 == 0
            drawCircle(
                color = if (lit) Color(0xFFFFF8DC) else rimDark,
                radius = pegRadius,
                center = Offset(px, py),
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lerp(brass, Color.White, 0.4f), brass, rimDark),
                center = center,
                radius = radius * 0.2f,
            ),
            radius = radius * 0.18f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = radius * 0.18f,
            center = center,
            style = Stroke(width = radius * 0.02f),
        )

        val pointerTipY = center.y - radius * 0.84f
        val pointerBaseY = center.y - radius * 1.15f
        val pointerHalfW = radius * 0.13f
        val pointerPivot = Offset(center.x, pointerBaseY)
        rotate(degrees = pointerKickDeg, pivot = pointerPivot) {
            val pointerPath = Path().apply {
                moveTo(center.x, pointerTipY)
                lineTo(center.x - pointerHalfW, pointerBaseY)
                lineTo(center.x + pointerHalfW, pointerBaseY)
                close()
            }
            drawPath(path = pointerPath, color = Color(0xFFFFD54F))
            drawPath(
                path = pointerPath,
                color = rimDark,
                style = Stroke(width = radius * 0.025f),
            )
        }
    }
}

private fun WheelSector.sliceColor(): Color = when (kind) {
    WheelSectorKind.JACKPOT -> Color(0xFFE09F1F)
    WheelSectorKind.CASH_BONUS -> Color(0xFF179C66)
    WheelSectorKind.CASH_MULTIPLIER -> Color(0xFF0284C7)
    WheelSectorKind.LOAN_RELIEF -> Color(0xFF7C3AED)
    WheelSectorKind.EMPTY -> Color(0xFF475569)
    WheelSectorKind.CASH_LOSS -> Color(0xFFD92D4B)
    WheelSectorKind.BANKRUPT_RISK -> Color(0xFF881337)
}

@Composable
private fun WheelSector.shortWheelLabel(): String = when (kind) {
    WheelSectorKind.JACKPOT -> "★ ${amount.formatCompactWheel()}"
    WheelSectorKind.CASH_BONUS -> "+${amount.formatCompactWheel()}"
    WheelSectorKind.CASH_MULTIPLIER -> stringResource(Res.string.wheel_sector_multiplier, percent)
    WheelSectorKind.LOAN_RELIEF -> "${stringResource(Res.string.wheel_sector_loan_relief)}-"
    WheelSectorKind.EMPTY -> stringResource(Res.string.wheel_sector_empty)
    WheelSectorKind.CASH_LOSS -> "-${amount.formatCompactWheel()}"
    WheelSectorKind.BANKRUPT_RISK -> stringResource(Res.string.wheel_sector_risk, percent)
}

private fun Long.formatCompactWheel(): String = when {
    this >= 1_000_000L -> "${this / 1_000_000L}M"
    this >= 10_000L -> "${this / 1_000L}K"
    this >= 1_000L && this % 1_000L == 0L -> "${this / 1_000L}K"
    else -> toString()
}
