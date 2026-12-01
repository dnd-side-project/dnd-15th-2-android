package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

private val EmptyTopPadding = 168.dp
private val EmptyIconSize = 56.dp

@Composable
fun NotificationEmptyContent(
    isUnreadOnly: Boolean,
    modifier: Modifier = Modifier,
) {
    val (title, description) = if (isUnreadOnly) {
        R.string.notification_empty_unread_title to R.string.notification_empty_unread_description
    } else {
        R.string.notification_empty_all_title to R.string.notification_empty_all_description
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = EmptyTopPadding, start = QelloTheme.spacing.spacing20, end = QelloTheme.spacing.spacing20),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bell),
            contentDescription = null,
            tint = QelloTheme.colors.label.assistive,
            modifier = Modifier.size(EmptyIconSize),
        )

        Spacer(Modifier.height(QelloTheme.spacing.spacing16))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing2),
        ) {
            QelloText(
                text = stringResource(title),
                style = QelloTheme.typography.caption2.copy(textAlign = TextAlign.Center),
                color = QelloTheme.colors.label.assistive,
            )
            QelloText(
                text = stringResource(description),
                style = QelloTheme.typography.caption2.copy(textAlign = TextAlign.Center),
                color = QelloTheme.colors.label.assistive,
            )
        }
    }
}
