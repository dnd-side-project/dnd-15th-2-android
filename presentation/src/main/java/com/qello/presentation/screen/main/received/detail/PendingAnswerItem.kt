package com.qello.presentation.screen.main.received.detail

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import coil3.compose.AsyncImage
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme

private const val PENDING_ALPHA = 0.5f

/** 아직 공개되지 않은 내 답변. 나에게만 보이며 공감과 더보기는 제공하지 않는다. */
@Composable
internal fun PendingAnswerItem(
    pendingAnswer: PendingAnswerUiModel,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(QelloTheme.iconSize.size32)
                .alpha(PENDING_ALPHA)
                .clip(CircleShape)
                .background(QelloTheme.colors.primary.normal),
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = QelloTheme.spacing.spacing12),
        ) {
            QelloText(
                text = stringResource(R.string.received_detail_my_answer),
                style = QelloTheme.typography.caption2,
                color = QelloTheme.colors.label.strong,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing4),
            ) {
                QelloText(
                    text = stringResource(
                        if (pendingAnswer.isDelayed) {
                            R.string.received_detail_answer_delayed
                        } else {
                            R.string.received_detail_answer_reviewing
                        },
                    ),
                    style = QelloTheme.typography.caption3,
                    color = if (pendingAnswer.isDelayed) {
                        QelloTheme.colors.label.neutral
                    } else {
                        QelloTheme.colors.primary.normal
                    },
                )

                if (pendingAnswer.isDelayed) {
                    QelloText(
                        text = stringResource(R.string.received_detail_answer_refresh),
                        style = QelloTheme.typography.caption3,
                        color = QelloTheme.colors.primary.normal,
                        modifier = Modifier
                            .clickable(role = Role.Button, onClick = onRefreshClick)
                            .padding(QelloTheme.spacing.spacing8),
                    )
                }
            }

            QelloText(
                text = pendingAnswer.bodyText,
                style = QelloTheme.typography.caption1,
                color = QelloTheme.colors.label.normal1,
                modifier = Modifier
                    .padding(top = QelloTheme.spacing.spacing8)
                    .alpha(PENDING_ALPHA),
            )

            pendingAnswer.photoUri?.let { photoUri ->
                AsyncImage(
                    model = photoUri,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = QelloTheme.spacing.spacing8)
                        .clip(RoundedCornerShape(QelloTheme.radius.radius16))
                        .alpha(PENDING_ALPHA),
                )
            }
        }
    }
}
