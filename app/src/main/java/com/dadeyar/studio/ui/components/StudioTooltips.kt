package com.dadeyar.studio.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Reusable Material 3 tooltip wrapper supporting both mouse hover (Bluetooth mouse on tablet)
 * and touch long-press for concise Persian guidance on tools and action buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioTooltip(
    textFa: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (textFa.isBlank()) {
        content()
        return
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = {
            PlainTooltip(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text(textFa, style = MaterialTheme.typography.bodySmall)
            }
        },
        state = rememberTooltipState(),
        modifier = modifier,
        content = content
    )
}

@Composable
fun StudioTooltipIconButton(
    tooltipFa: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    StudioTooltip(textFa = tooltipFa, modifier = modifier) {
        IconButton(onClick = onClick, enabled = enabled, content = content)
    }
}
