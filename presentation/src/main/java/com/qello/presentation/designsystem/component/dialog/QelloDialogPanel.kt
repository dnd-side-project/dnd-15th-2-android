package com.qello.presentation.designsystem.component.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun QelloDialogPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(QelloTheme.spacing.spacing16),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = QelloTheme.colors.background.normalDefault.copy(alpha = 0.3f),
                shape = RoundedCornerShape(QelloTheme.radius.radius16),
            )
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/** [QelloDialogPanel] 안에서 왼쪽에 라벨, 오른쪽에 값을 보여주는 줄. */
@Composable
fun QelloDialogPanelRow(
    label: String,
    value: String,
) {
    QelloDialogPanelRow(label = label) {
        QelloText(
            text = value,
            style = QelloTheme.typography.caption1,
            color = QelloTheme.colors.label.strong,
        )
    }
}

@Composable
fun QelloDialogPanelRow(
    label: String,
    value: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QelloText(
            text = label,
            style = QelloTheme.typography.caption1,
            color = QelloTheme.colors.label.neutral,
            modifier = Modifier.weight(1f),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing6),
            content = value,
        )
    }
}
