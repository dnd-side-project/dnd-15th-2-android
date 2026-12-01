package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloLargeButton
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloStateColors
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun ColumnScope.NotificationPermissionSheetContent(
    onSettingsClick: () -> Unit,
    onLaterClick: () -> Unit,
) {
    Icon(
        painter = painterResource(R.drawable.ic_bell),
        contentDescription = null,
        tint = QelloTheme.colors.primary.normal,
        modifier = Modifier
            .size(QelloTheme.iconSize.size40)
            .align(Alignment.CenterHorizontally),
    )

    QelloSpacer(QelloTheme.spacing.spacing16)

    QelloText(
        text = stringResource(R.string.notification_permission_sheet_title),
        style = QelloTheme.typography.heading1.copy(textAlign = TextAlign.Center),
        color = QelloTheme.colors.label.strong,
        modifier = Modifier.fillMaxWidth(),
    )

    QelloSpacer(QelloTheme.spacing.spacing8)

    QelloText(
        text = stringResource(R.string.notification_permission_sheet_description),
        style = QelloTheme.typography.caption1.copy(textAlign = TextAlign.Center),
        color = QelloTheme.colors.label.neutral,
        modifier = Modifier.fillMaxWidth(),
    )

    QelloSpacer(QelloTheme.spacing.spacing36)

    val settingsLabel = QelloTheme.colors.label.normal1
    QelloLargeButton(
        text = stringResource(R.string.notification_permission_sheet_settings),
        colors = QelloTheme.buttonColors.lightButtonColors.copy(
            label = QelloStateColors(default = settingsLabel, hover = settingsLabel, press = settingsLabel),
        ),
        onClick = onSettingsClick,
    )

    QelloSpacer(QelloTheme.spacing.spacing8)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = QelloTheme.spacing.spacing48)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onLaterClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        QelloText(
            text = stringResource(R.string.notification_permission_sheet_later),
            style = QelloTheme.typography.caption1,
            color = QelloTheme.colors.label.assistive,
        )
    }
}
