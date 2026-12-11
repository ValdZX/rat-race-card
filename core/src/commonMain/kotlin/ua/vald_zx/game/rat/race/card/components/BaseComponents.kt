package ua.vald_zx.game.rat.race.card.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.*
import androidx.compose.material.ripple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ua.vald_zx.game.rat.race.card.design.AmountQuickOption
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignChip
import ua.vald_zx.game.rat.race.card.design.DesignIconButton
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.design.fieldSurface
import ua.vald_zx.game.rat.race.card.design.glow
import ua.vald_zx.game.rat.race.card.design.hairline
import ua.vald_zx.game.rat.race.card.design.pressScale
import ua.vald_zx.game.rat.race.card.design.accentBrush
import ua.vald_zx.game.rat.race.card.design.surfaceSheen
import ua.vald_zx.game.rat.race.card.playUiTap
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ua.vald_zx.game.rat.race.card.getDigits
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.*
import ua.vald_zx.game.rat.race.card.splitDecimal
import ua.vald_zx.game.rat.race.card.theme.AppTheme
import ua.vald_zx.game.rat.race.card.vibrateClick
import kotlin.math.hypot
import ua.vald_zx.game.rat.race.card.formatAmount

@Composable
fun Button(
    text: String,
    containerColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    val tint = containerColor.takeIf { it.isSpecified }
    Row(
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .widthIn(min = 240.dp)
            .height(52.dp)
            .pressScale(interaction, enabled)
            .clip(DesignShapes.full)
            .background(colors.surfaceSheen)
            .optionalModifier(tint != null) {
                background(Brush.horizontalGradient(listOf(tint!!.copy(alpha = 0.16f), Color.Transparent)))
                    .border(1.dp, tint.copy(alpha = 0.45f), DesignShapes.full)
            }
            .optionalModifier(tint == null) { hairline(colors, DesignShapes.full) }
            .clickableSingle(enabled = enabled, interactionSource = interaction) {
                playUiTap()
                onClick()
            }
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        if (tint != null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(tint))
        }
        Text(
            text = text,
            style = Design.type.subtitle,
            color = if (enabled) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
fun TextButton(
    text: String,
    containerColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) = DesignButton(
    text = text,
    modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    kind = DesignButtonKind.Text,
    enabled = enabled,
    height = 40.dp,
    padding = 14.dp,
    onClick = onClick,
)

@Composable
fun RainbowButton(
    text: String,
    onClick: () -> Unit
) {
    val colors = Design.colors
    val sweepPx = with(LocalDensity.current) { 120.dp.toPx() }
    val infiniteTransition = rememberInfiniteTransition()
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = sweepPx * 2,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing))
    )
    val rainbow = Brush.linearGradient(
        SkittlesRainbow,
        start = Offset(offset, 0f),
        end = Offset(offset + sweepPx, sweepPx / 3),
        tileMode = TileMode.Mirror,
    )
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .widthIn(min = 240.dp)
            .height(56.dp)
            .pressScale(interaction)
            .glow(colors.scaffold.accentAlt, DesignShapes.full, strength = 0.7f)
            .clip(DesignShapes.full)
            .background(colors.surfaceSheen)
            .border(2.dp, rainbow, DesignShapes.full)
            .clickableSingle(interactionSource = interaction) {
                playUiTap()
                onClick()
            }
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        SmoothRainbowText(
            text,
            style = Design.type.subtitle,
        )
    }
}

@Composable
fun DetailsField(
    name: String,
    value: String,
    color: Color = Color.Unspecified,
) {
    SDetailsField(name, value, color, modifier = Modifier.fillMaxWidth())
    HorizontalDivider(color = Design.scaffold.outline)
}

@Composable
fun SDetailsField(
    name: String,
    value: String,
    nameColor: Color = Color.Unspecified,
    additionalValue: List<String> = emptyList(),
    modifier: Modifier
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Text(
            text = name,
            style = Design.type.label,
            color = nameColor.takeIf { it.isSpecified } ?: Design.scaffold.onSurfaceMuted,
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = value.formatAmount(),
                style = Design.type.subtitle,
                color = Design.scaffold.onSurface,
            )
            additionalValue.forEach { item ->
                Text(
                    text = "+ ${item.formatAmount()}",
                    style = Design.type.monoMeta,
                    color = Design.scaffold.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun LedgerRow(
    name: @Composable () -> Unit,
    marker: Color,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .padding(vertical = 3.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .pressScale(interaction, onClick != null)
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .background(Brush.horizontalGradient(listOf(marker.copy(alpha = if (colors.isDark) 0.12f else 0.08f), Color.Transparent)))
            .hairline(colors, DesignShapes.lg)
            .optionalModifier(onClick != null) {
                clickable(interactionSource = interaction, indication = null) { onClick?.invoke() }
            }
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(marker))
        Box(Modifier.weight(1f)) { name() }
        content()
    }
}

@Composable
private fun LedgerName(name: String) {
    Text(
        text = name,
        style = Design.type.label,
        color = Design.scaffold.onSurfaceMuted,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun LedgerValue(value: String, color: Color = Design.scaffold.onSurface, style: TextStyle = Design.type.amountMd) {
    Text(
        text = value.formatAmount(),
        style = style,
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun LedgerAction(icon: ImageVector, onClick: () -> Unit) {
    DesignIconButton(
        icon = icon,
        contentDescription = "",
        size = 40.dp,
        onClick = onClick,
    )
}

@Composable
fun PositiveField(
    name: String,
    value: String,
    fontSize: TextUnit = 16.sp,
    onClick: () -> Unit = {},
    deposit: (() -> Unit)? = null
) {
    val tone = Design.semantic.positive
    LedgerRow(name = { LedgerName(name) }, marker = tone.edge, onClick = onClick) {
        LedgerValue(value)
        if (deposit != null) LedgerAction(Images.Deposit, deposit)
    }
}

@Composable
fun FundsField(
    name: String,
    value: String,
    fontSize: TextUnit = 16.sp,
    onClick: () -> Unit
) {
    LedgerRow(name = { LedgerName(name) }, marker = Design.semantic.funds.edge, onClick = onClick) {
        LedgerValue(value)
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
fun NegativeField(
    name: String, value: String, fontSize: TextUnit = 16.sp,
    onClick: () -> Unit = {},
    repay: (() -> Unit)? = null
) {
    val tone = Design.semantic.negative
    LedgerRow(name = { LedgerName(name) }, marker = tone.edge, onClick = onClick) {
        LedgerValue(value, color = tone.edge)
        if (repay != null) LedgerAction(Images.Repay, repay)
    }
}

@Composable
fun CashFlowField(
    name: String,
    lastCashFlows: List<Long> = emptyList(),
    value: String,
    fontSize: TextUnit = 20.sp,
    rainbow: List<Color> = SkittlesRainbow,
    onClick: (() -> Unit)? = null,
    salary: (() -> Unit)? = null
) {
    val semantic = Design.semantic
    LedgerRow(
        name = {
            SmoothRainbowText(
                name,
                rainbow = rainbow,
                style = Design.type.subtitle,
            )
        },
        marker = Design.scaffold.accent,
        onClick = onClick,
    ) {
        val isNegative = (value.toLongOrNull() ?: 0L) < 0
        LedgerValue(value, color = if (isNegative) semantic.negative.edge else Design.scaffold.accent)
        RecentDiffs(lastCashFlows, semantic.cash.edge, semantic.negative.edge)
        if (salary != null) LedgerAction(Images.Salary, salary)
    }
}

@Composable
fun RecentDiffs(diffs: List<Long>, positive: Color, negative: Color) {
    if (diffs.isEmpty()) return
    Column(horizontalAlignment = Alignment.End) {
        diffs.forEach { diff ->
            Text(
                text = if (diff > 0) "+$diff" else diff.toString(),
                style = Design.type.monoMeta,
                color = if (diff > 0) positive else negative,
                lineHeight = 12.sp,
            )
        }
    }
}

@Composable
fun BalanceField(
    name: String,
    value: String,
    onClick: () -> Unit = {},
    add: (() -> Unit)? = null,
    sub: (() -> Unit)? = null,
) {
    val tone = Design.semantic.cash
    LedgerRow(name = { LedgerName(name) }, marker = tone.edge, onClick = onClick) {
        if (sub != null) LedgerAction(Images.Substract, sub)
        LedgerValue(value, color = tone.edge, style = Design.type.amountLg)
        if (add != null) LedgerAction(Images.Add, add)
    }
}

@Composable
fun NumberTextField(
    modifier: Modifier = Modifier,
    input: MutableState<TextFieldValue>,
    inputLabel: String,
    quickOptions: List<AmountQuickOption> = emptyList(),
) {
    val focusManager = LocalFocusManager.current
    val colors = Design.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth().onFocusSelectAll(input),
            label = { Text(inputLabel) },
            shape = DesignShapes.md,
            textStyle = Design.type.amountMd,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.scaffold.accent,
                unfocusedBorderColor = colors.scaffold.outline,
                focusedContainerColor = colors.scaffold.surface2,
                unfocusedContainerColor = colors.fieldSurface,
                focusedLabelColor = colors.scaffold.accent,
                unfocusedLabelColor = colors.scaffold.onSurfaceMuted,
                cursorColor = colors.scaffold.accent,
                focusedTextColor = colors.scaffold.onSurface,
                unfocusedTextColor = colors.scaffold.onSurface,
            ),
            keyboardOptions = KeyboardOptions(
                imeAction = ImeAction.Next,
                keyboardType = KeyboardType.Number
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            value = input.value,
            onValueChange = { input.value = it.copy(text = it.text.getDigits()) },
            visualTransformation = AmountTransformation
        )
        val visibleOptions = quickOptions.filter { it.amount > 0 }.distinctBy { it.amount }
        if (visibleOptions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                visibleOptions.forEach { option ->
                    DesignChip(
                        text = option.label,
                        selected = input.value.text == option.amount.toString(),
                        onClick = {
                            input.value = input.value.copy(text = option.amount.toString())
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun OutlinedText(
    text: String,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.Unspecified,
    outlineColor: Color,
    autoSize: TextAutoSize? = null,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = TextStyle.Default,
    outlineDrawStyle: Stroke = Stroke(),
) {
    Box(modifier = modifier) {
        BasicText(
            text = text,
            autoSize = autoSize,
            style = style.merge(
                color = outlineColor,
                fontWeight = fontWeight,
                textAlign = textAlign ?: TextAlign.Unspecified,
                lineHeight = lineHeight,
                fontFamily = fontFamily,
                textDecoration = textDecoration,
                fontStyle = fontStyle,
                letterSpacing = letterSpacing,
                shadow = null,
                drawStyle = outlineDrawStyle,
            ),
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
        )
        BasicText(
            text = text,
            autoSize = autoSize,
            style = style.merge(
                color = fillColor,
                fontWeight = fontWeight,
                textAlign = textAlign ?: TextAlign.Unspecified,
                lineHeight = lineHeight,
                fontFamily = fontFamily,
                textDecoration = textDecoration,
                fontStyle = fontStyle,
                letterSpacing = letterSpacing,
            ),
            overflow = overflow,
            softWrap = softWrap,
            maxLines = maxLines,
            minLines = minLines,
            onTextLayout = onTextLayout,
        )
    }
}

fun Modifier.rotateLayout(rotation: Rotation): Modifier {
    return when (rotation) {
        Rotation.ROT_0, Rotation.ROT_180 -> this
        Rotation.ROT_90, Rotation.ROT_270 -> then(HorizontalLayoutModifier)
    } then rotate(rotation.degrees)
}

enum class Rotation(val degrees: Float) {
    ROT_0(0f),
    ROT_90(90f),
    ROT_180(180f),
    ROT_270(270f),
}

private fun Constraints.transpose(): Constraints {
    return copy(
        minWidth = minHeight,
        maxWidth = maxHeight,
        minHeight = minWidth,
        maxHeight = maxWidth
    )
}

private object HorizontalLayoutModifier : LayoutModifier {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints.transpose())
        return layout(placeable.height, placeable.width) {
            placeable.place(
                x = -(placeable.width / 2 - placeable.height / 2),
                y = -(placeable.height / 2 - placeable.width / 2)
            )
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(
        measurable: IntrinsicMeasurable,
        width: Int
    ): Int {
        return measurable.maxIntrinsicWidth(width)
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(
        measurable: IntrinsicMeasurable,
        width: Int
    ): Int {
        return measurable.maxIntrinsicWidth(width)
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int
    ): Int {
        return measurable.minIntrinsicHeight(height)
    }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(
        measurable: IntrinsicMeasurable,
        height: Int
    ): Int {
        return measurable.maxIntrinsicHeight(height)
    }
}

@Composable
fun Modifier.optionalModifier(
    isNeed: Boolean,
    todo: @Composable Modifier.() -> Modifier
): Modifier {
    return if (isNeed) {
        todo()
    } else {
        this
    }
}

@Composable
fun ExtendedButton(
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp),
    content: @Composable RowScope.() -> Unit
) {
    val colors = Design.colors
    var target by remember { mutableStateOf(0f) }
    val progress by animateFloatAsState(
        target,
        animationSpec = tween(
            durationMillis = 600,
            easing = LinearEasing
        ),
        finishedListener = { value ->
            if (value == 1f) {
                onLongClick()
                vibrateClick()
            }
        }
    )
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(52.dp)
            .pressScale(interactionSource)
            .glow(colors.scaffold.accent, DesignShapes.full)
            .clip(DesignShapes.full)
            .background(colors.accentBrush)
            .pointerInput(Unit) {
                coroutineScope {
                    var startJob: Job
                    awaitEachGesture {
                        var onClickFlag = true
                        val down = awaitFirstDown()
                        down.consume()
                        val press = PressInteraction.Press(down.position)
                        startJob = launch {
                            interactionSource.emit(press)
                            delay(300)
                            target = 1f
                            onClickFlag = false
                        }
                        waitForUpOrCancellation()?.consume()
                        launch {
                            interactionSource.emit(PressInteraction.Release(press))
                        }
                        startJob.cancel()
                        target = 0f
                        if (onClickFlag) {
                            onClick()
                        }
                    }
                }
            },
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress)
                .background(colors.scaffold.brass.copy(alpha = 0.55f))
        )
        CompositionLocalProvider(LocalContentColor provides colors.scaffold.onAccent) {
            Row(
                modifier = Modifier.padding(contentPadding).align(Alignment.Center),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) { content() }
        }
    }
}

@Composable
fun GoldBackground(modifier: Modifier) {
    BoxWithConstraints(
        modifier = modifier
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()
        val centerLeftTop = Offset(0f, 0f)
        val centerRightBottom = Offset(width, height)
        val farthestRadius = hypot(width, height)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFFFFFAC),
                            Color(0xFFD1B464),
                            Color(0xFF5D4A1F),
                            Color(0xFF5D4A1F)
                        ),
                        center = centerLeftTop,
                        radius = farthestRadius
                    )
                )
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEDB37),
                            Color(0xFFFDB931),
                            Color(0xFF9F7928),
                            Color(0xFF8A6E2F),
                            Color.Transparent
                        ),
                        center = centerRightBottom,
                        radius = farthestRadius
                    )
                )
        )
    }
}

@Composable
fun SilverBackground(modifier: Modifier) {
    BoxWithConstraints(
        modifier = modifier
    ) {
        val width = constraints.maxWidth.toFloat()
        val height = constraints.maxHeight.toFloat()

        val centerLeftTop = Offset(0f, 0f)
        val centerRightBottom = Offset(width, height)
        val farthestRadius = hypot(width, height)

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFDDDDDD),
                            Color(0xFFB0B0B0),
                            Color(0xFF6E6E6E),
                            Color(0xFF6E6E6E)
                        ),
                        center = centerLeftTop,
                        radius = farthestRadius
                    )
                )
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFEDEDED),
                            Color(0xFFCFCFCF),
                            Color(0xFFA0A0A0),
                            Color(0xFF808080),
                            Color.Transparent
                        ),
                        center = centerRightBottom,
                        radius = farthestRadius
                    )
                )
        )
    }
}

@Composable
fun OutlinedBasicTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
) {
    DesignOutlinedBasicTextField(value, onValueChange, label, modifier, contentPadding)
}
