package com.qello.presentation.screen.main.notification.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

@Composable
fun NotificationPushOffBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(QelloTheme.radius.radius16))
            .background(QelloTheme.colors.background.normalStrong)
            .padding(vertical = QelloTheme.spacing.spacing14, horizontal = QelloTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bell),
            contentDescription = null,
            tint = QelloTheme.colors.label.assistive,
            modifier = Modifier.size(QelloTheme.iconSize.size20),
        )

        Column(verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing2)) {
            QelloText(
                text = stringResource(R.string.notification_push_off_title),
                style = QelloTheme.typography.body2.copy(fontWeight = FontWeight.Bold),
                color = QelloTheme.colors.label.normal1,
            )
            QelloText(
                text = stringResource(R.string.notification_push_off_description),
                style = QelloTheme.typography.caption2,
                color = QelloTheme.colors.label.assistive,
            )
        }
    }
}
