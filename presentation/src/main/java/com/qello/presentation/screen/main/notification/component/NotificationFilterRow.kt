package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.selection.QelloCheckBox
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun NotificationFilterRow(
    isUnreadOnly: Boolean,
    unreadCount: Int,
    isDeleteEnabled: Boolean,
    onUnreadOnlyToggle: () -> Unit,
    onDeleteAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = QelloTheme.spacing.spacing20,
                top = QelloTheme.spacing.spacing12,
                end = QelloTheme.spacing.spacing12,
                bottom = QelloTheme.spacing.spacing8,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = QelloTheme.spacing.spacing48)
                .toggleable(
                    value = isUnreadOnly,
                    interactionSource = null,
                    indication = null,
                    role = Role.Checkbox,
                    onValueChange = { onUnreadOnlyToggle() },
                ),
            horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QelloCheckBox(checked = isUnreadOnly)
            QelloText(
                text = stringResource(R.string.notification_filter_unread_only),
                style = QelloTheme.typography.body2,
                color = QelloTheme.colors.label.normal1,
            )
            QelloText(
                text = unreadCount.toString(),
                style = QelloTheme.typography.body2.copy(fontWeight = FontWeight.Bold),
                color = QelloTheme.colors.primary.normal,
            )
        }

        Box(
            modifier = Modifier
                .heightIn(min = QelloTheme.spacing.spacing48)
                .clickable(
                    enabled = isDeleteEnabled,
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = onDeleteAllClick,
                )
                .padding(horizontal = QelloTheme.spacing.spacing8),
            contentAlignment = Alignment.Center,
        ) {
            QelloText(
                text = stringResource(R.string.notification_delete_all),
                style = QelloTheme.typography.caption1,
                color = if (isDeleteEnabled) QelloTheme.colors.label.assistive else QelloTheme.colors.label.disabled,
            )
        }
    }
}
