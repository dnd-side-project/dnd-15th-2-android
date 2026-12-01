package com.qello.presentation.screen.main.notification.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.item.QelloNotificationItem
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toMessageRes
import com.qello.presentation.model.NotificationItemUiModel

@Composable
fun NotificationListContent(
    notifications: LazyPagingItems<NotificationItemUiModel>,
    isUnreadOnly: Boolean,
    onNotificationClick: (NotificationItemUiModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val refresh = notifications.loadState.refresh
    val append = notifications.loadState.append

    when {
        notifications.itemCount == 0 && (refresh is LoadState.Loading || append is LoadState.Loading) -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = QelloTheme.colors.label.assistive)
        }

        notifications.itemCount == 0 && refresh is LoadState.Error -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            NotificationRetryContent(
                message = stringResource(refresh.error.toLoadErrorMessageRes()),
                onRetry = notifications::retry,
            )
        }

        notifications.itemCount == 0 -> NotificationEmptyContent(
            isUnreadOnly = isUnreadOnly,
            modifier = modifier,
        )

        else -> LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(bottom = QelloTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing2),
        ) {
            items(
                count = notifications.itemCount,
                key = notifications.itemKey { it.id },
            ) { index ->
                notifications[index]?.let { item ->
                    QelloNotificationItem(
                        title = stringResource(item.titleRes),
                        description = stringResource(item.descriptionRes),
                        timeAgo = item.timeAgo,
                        isUnread = item.isUnread,
                        onClick = { onNotificationClick(item) },
                    )
                }
            }

            when (append) {
                is LoadState.Loading -> item(key = "append_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = QelloTheme.spacing.spacing16),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = QelloTheme.colors.label.assistive)
                    }
                }

                is LoadState.Error -> item(key = "append_error") {
                    NotificationRetryContent(
                        message = null,
                        onRetry = notifications::retry,
                        modifier = Modifier.padding(vertical = QelloTheme.spacing.spacing16),
                    )
                }

                is LoadState.NotLoading -> Unit
            }
        }
    }
}

@StringRes
private fun Throwable.toLoadErrorMessageRes(): Int = (this as? AppError)?.toMessageRes() ?: R.string.error_request_failed
