package ua.vald_zx.game.rat.race.card.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.BottomSheetNavigator
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignColors
import ua.vald_zx.game.rat.race.card.design.DesignIconButton
import ua.vald_zx.game.rat.race.card.design.DesignShapes
import ua.vald_zx.game.rat.race.card.noIme
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.close

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun DesignBottomSheetNavigator(content: @Composable (BottomSheetNavigator) -> Unit) {
    val colors = Design.colors
    BottomSheetNavigator(
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.32f),
        sheetShape = DesignShapes.sheetTop,
        sheetElevation = 0.dp,
        sheetBackgroundColor = colors.scaffold.surface1,
        sheetContentColor = colors.scaffold.onSurface,
        content = content,
    )
}

@Composable
fun BottomSheetContainer(
    verticalScrollState: ScrollState? = rememberScrollState(),
    onClose: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = Design.colors
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val screenHeight = with(density) { windowInfo.containerSize.height.toDp() }
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val focusRequester = remember { FocusRequester() }
    if (onClose != null) {
        LaunchedEffect(Unit) { focusRequester.requestFocus() }
    }
    Column(
        modifier = Modifier
            .optionalModifier(onClose != null) {
                focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        val isEscape = event.type == KeyEventType.KeyUp && event.key == Key.Escape
                        if (isEscape) onClose?.invoke()
                        isEscape
                    }
                    .focusable()
            }
            .heightIn(max = screenHeight - statusBarHeight)
            .background(colors.scaffold.surface1)
            .background(colors.sheetSheen)
            .navigationBarsPadding()
            .optionalModifier(!noIme) { imePadding() }
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp, top = 10.dp)
            .fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp)) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(DesignShapes.full)
                    .background(colors.scaffold.outlineStrong)
            )
            onClose?.let { close ->
                DesignIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.close),
                    size = 36.dp,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(top = 6.dp),
                    onClick = close,
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(top = 8.dp)
                .weight(1f, fill = false)
                .optionalModifier(verticalScrollState != null) {
                    verticalScroll(verticalScrollState!!)
                }
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
            if (noIme) {
                Spacer(Modifier.fillMaxWidth().height(screenHeight / 2))
            }
        }
    }
}

private val DesignColors.sheetSheen: Brush
    get() = Brush.verticalGradient(
        listOf(scaffold.accent.copy(alpha = if (isDark) 0.06f else 0.035f), Color.Transparent),
        endY = 320f,
    )

@Composable
fun ClosableBottomSheetContainer(
    verticalScrollState: ScrollState? = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    BottomSheetContainer(
        verticalScrollState = verticalScrollState,
        onClose = { bottomSheetNavigator.hide() },
        content = content,
    )
}
