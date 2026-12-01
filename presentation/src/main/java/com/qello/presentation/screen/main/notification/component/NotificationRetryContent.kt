package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloSmallButton
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun NotificationRetryContent(
    message: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = QelloTheme.spacing.spacing20),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing16),
    ) {
        if (message != null) {
            QelloText(
                text = message,
                style = QelloTheme.typography.caption2.copy(textAlign = TextAlign.Center),
                color = QelloTheme.colors.label.assistive,
            )
        }

        QelloSmallButton(
            text = stringResource(R.string.notification_retry),
            colors = QelloTheme.buttonColors.darkButtonColors,
            onClick = onRetry,
        )
    }
}
