package com.qello.presentation.designsystem.component.selection

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.qello.presentation.designsystem.theme.QelloTheme

private val TouchWidth = 56.dp
private val TouchHeight = 48.dp
private val TrackWidth = 44.dp
private val TrackHeight = 26.dp
private val ThumbSize = 22.dp
private val ThumbInset = 2.dp
private val ThumbOffsetOn = TrackWidth - ThumbSize - ThumbInset

@Composable
fun QelloSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) ThumbOffsetOn else ThumbInset,
        label = "QelloSwitchThumbOffset",
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) {
            QelloTheme.colors.primary.normal
        } else {
            QelloTheme.buttonColors.darkButtonColors.container.default
        },
        label = "QelloSwitchTrackColor",
    )

    Box(
        modifier = modifier
            .size(width = TouchWidth, height = TouchHeight)
            .semantics { this.contentDescription = contentDescription }
            .toggleable(
                value = checked,
                interactionSource = null,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .size(width = TrackWidth, height = TrackHeight)
                .clip(RoundedCornerShape(QelloTheme.radius.radiusFull))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(ThumbSize)
                    .clip(CircleShape)
                    .background(QelloTheme.colors.label.strong),
            )
        }
    }
}

@Preview
@Composable
private fun QelloSwitchPreview() {
    QelloTheme {
        var checked by remember { mutableStateOf(true) }

        Row(
            modifier = Modifier
                .background(QelloTheme.colors.background.normalDefault)
                .padding(QelloTheme.spacing.spacing16),
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
        ) {
            QelloSwitch(checked = checked, onCheckedChange = { checked = it }, contentDescription = "")
            QelloSwitch(checked = false, onCheckedChange = {}, contentDescription = "")
            QelloSwitch(checked = true, onCheckedChange = {}, contentDescription = "", enabled = false)
        }
    }
}
