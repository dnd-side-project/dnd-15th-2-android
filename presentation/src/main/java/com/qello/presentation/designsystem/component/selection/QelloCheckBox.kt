package com.qello.presentation.designsystem.component.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.qello.presentation.R
import com.qello.presentation.designsystem.theme.QelloTheme

private val BoxSize = 20.dp
private val BoxRadius = 6.dp
private val BorderWidth = 1.5.dp
private val CheckIconSize = 14.dp

@Composable
fun QelloCheckBox(
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: ((Boolean) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(BoxRadius)
    val toggleModifier = if (onCheckedChange != null) {
        Modifier.minimumInteractiveComponentSize().toggleable(
            value = checked,
            interactionSource = null,
            indication = null,
            role = Role.Checkbox,
            onValueChange = onCheckedChange,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(toggleModifier)
            .size(BoxSize)
            .clip(shape)
            .then(
                if (checked) {
                    Modifier.background(QelloTheme.colors.primary.normal)
                } else {
                    Modifier
                        .background(Color.Transparent)
                        .border(width = BorderWidth, color = QelloTheme.colors.line.strong, shape = shape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = QelloTheme.colors.label.strong,
                modifier = Modifier.size(CheckIconSize),
            )
        }
    }
}

@Preview
@Composable
private fun QelloCheckBoxPreview() {
    QelloTheme {
        Row(
            modifier = Modifier
                .background(QelloTheme.colors.background.normalDefault)
                .padding(QelloTheme.spacing.spacing16),
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16),
        ) {
            QelloCheckBox(checked = true)
            QelloCheckBox(checked = false)
        }
    }
}
