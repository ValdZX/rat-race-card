package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
fun DesignDialog(
    title: String?,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    confirmDisabledReason: String? = null,
    dismissLabel: String? = null,
    onDismissAction: (() -> Unit)? = null,
    dismissOnBackOrOutside: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Design.colors
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackOrOutside,
            dismissOnClickOutside = dismissOnBackOrOutside,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .levelCard(colors, DesignShapes.dialog)
                .clip(DesignShapes.dialog)
                .background(colors.scaffold.surface1)
                .background(colors.dialogSheen)
                .hairline(colors, DesignShapes.dialog)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = Design.type.title,
                    color = colors.scaffold.onSurface,
                )
            }
            content()
            if (!confirmEnabled && confirmDisabledReason != null) {
                DesignFormError(
                    message = confirmDisabledReason,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (dismissLabel != null && onDismissAction != null) {
                    DesignButton(
                        text = dismissLabel,
                        kind = DesignButtonKind.Tonal,
                        modifier = Modifier.weight(1f),
                        onClick = onDismissAction,
                    )
                }
                DesignButton(
                    text = confirmLabel,
                    enabled = confirmEnabled,
                    modifier = Modifier.weight(1.75f),
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
fun DesignMessageDialog(
    message: String,
    onDismissRequest: () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    confirmDisabledReason: String? = null,
    title: String? = null,
    dismissLabel: String? = null,
    onDismissAction: (() -> Unit)? = null,
    dismissOnBackOrOutside: Boolean = true,
) {
    DesignDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        confirmLabel = confirmLabel,
        onConfirm = onConfirm,
        confirmEnabled = confirmEnabled,
        confirmDisabledReason = confirmDisabledReason,
        dismissLabel = dismissLabel,
        onDismissAction = onDismissAction,
        dismissOnBackOrOutside = dismissOnBackOrOutside,
    ) {
        Text(
            text = message,
            style = Design.type.body,
            color = Design.colors.scaffold.onSurfaceMuted,
        )
    }
}

private val DesignColors.dialogSheen: Brush
    get() = Brush.verticalGradient(
        listOf(scaffold.accent.copy(alpha = if (isDark) 0.07f else 0.04f), Color.Transparent),
        endY = 260f,
    )
