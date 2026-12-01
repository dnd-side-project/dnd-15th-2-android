package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloBackButton
import com.qello.presentation.designsystem.component.selection.QelloSwitch
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.screen.main.notification.NotificationPushUiState

@Composable
fun NotificationHeader(
    push: NotificationPushUiState,
    onBack: () -> Unit,
    onPushToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = QelloTheme.spacing.spacing18,
                end = QelloTheme.spacing.spacing20,
                top = QelloTheme.spacing.spacing36,
                bottom = QelloTheme.spacing.spacing36,
            ),
    ) {
        QelloBackButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart))

        QelloText(
            text = stringResource(R.string.notification_title),
            style = QelloTheme.typography.heading2,
            color = QelloTheme.colors.label.strong,
            modifier = Modifier.align(Alignment.Center),
        )

        QelloSwitch(
            checked = push.isOn,
            onCheckedChange = onPushToggle,
            contentDescription = stringResource(R.string.notification_push_switch_description),
            enabled = push.isLoaded && !push.isUpdating,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}
