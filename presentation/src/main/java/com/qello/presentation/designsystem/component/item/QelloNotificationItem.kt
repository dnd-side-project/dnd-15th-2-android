package com.qello.presentation.designsystem.component.item

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

private const val READ_TRANSITION_MILLIS = 220
private val UnreadDotSize = 6.dp

/**
 * 알림함의 알림 한 줄.
 *
 * 안 읽은 알림은 배경과 아이콘을 강조하고 제목 옆에 점을 붙인다.
 * 읽음으로 바뀔 때 배경과 아이콘 색은 220ms 동안 바뀐다.
 */
@Composable
fun QelloNotificationItem(
    title: String,
    description: String,
    timeAgo: String,
    isUnread: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isUnread) QelloTheme.colors.background.normalStrong else Color.Transparent,
        animationSpec = tween(READ_TRANSITION_MILLIS),
        label = "NotificationItemBackground",
    )
    val iconColor by animateColorAsState(
        targetValue = if (isUnread) QelloTheme.colors.primary.normal else QelloTheme.colors.imagefield.default,
        animationSpec = tween(READ_TRANSITION_MILLIS),
        label = "NotificationItemIcon",
    )
    val titleColor = if (isUnread) QelloTheme.colors.label.strong else QelloTheme.colors.label.alternative
    val bodyColor = if (isUnread) QelloTheme.colors.label.neutral else QelloTheme.colors.label.assistive
    val unreadState = stringResource(R.string.notification_item_unread_state)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .semantics { if (isUnread) stateDescription = unreadState }
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = QelloTheme.spacing.spacing24, vertical = QelloTheme.spacing.spacing16),
        horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
    ) {
        Box(
            modifier = Modifier
                .size(QelloTheme.iconSize.size24)
                .clip(RoundedCornerShape(QelloTheme.radius.radius8))
                .background(iconColor),
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing6),
            ) {
                QelloText(
                    text = title,
                    style = QelloTheme.typography.body1,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                if (isUnread) {
                    Box(
                        modifier = Modifier
                            .size(UnreadDotSize)
                            .clip(CircleShape)
                            .background(QelloTheme.colors.primary.normal),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = QelloTheme.spacing.spacing4),
                horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8),
            ) {
                QelloText(
                    text = description,
                    style = QelloTheme.typography.body2,
                    color = bodyColor,
                    modifier = Modifier.weight(1f),
                )

                QelloText(
                    text = timeAgo,
                    style = QelloTheme.typography.caption3,
                    color = bodyColor,
                    modifier = Modifier.align(Alignment.Bottom),
                )
            }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun QelloNotificationItemPreview() {
    QelloTheme {
        Column(modifier = Modifier.background(QelloTheme.colors.background.normalDefault)) {
            QelloNotificationItem(
                title = "새 질문이 도착했어요",
                description = "어딘가에서 보낸 질문이 도착했어요.",
                timeAgo = "1시간 전",
                isUnread = true,
                onClick = {},
            )
            QelloNotificationItem(
                title = "새 답변이 도착했어요",
                description = "내 질문에 답변이 달렸어요.",
                timeAgo = "어제",
                isUnread = false,
                onClick = {},
            )
            QelloNotificationItem(
                title = "아주 긴 제목이 들어오면 한 줄을 넘지 않고 말줄임표로 잘려야 해요",
                description = "본문은 길어지면 여러 줄로 내려가고 시간은 마지막 줄 아래쪽에 맞춰져요.",
                timeAgo = "3일 전",
                isUnread = true,
                onClick = {},
            )
        }
    }
}
