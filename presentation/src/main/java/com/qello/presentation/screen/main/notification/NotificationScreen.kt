package com.qello.presentation.screen.main.notification

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.bottomsheet.QelloBottomSheet
import com.qello.presentation.designsystem.component.dialog.QelloDialog
import com.qello.presentation.designsystem.theme.QelloStateColors
import com.qello.presentation.designsystem.theme.QelloStateThemeColors
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.NotificationItemUiModel
import com.qello.presentation.model.asString
import com.qello.presentation.screen.main.notification.component.NotificationFilterRow
import com.qello.presentation.screen.main.notification.component.NotificationHeader
import com.qello.presentation.screen.main.notification.component.NotificationListContent
import com.qello.presentation.screen.main.notification.component.NotificationPermissionSheetContent
import com.qello.presentation.screen.main.notification.component.NotificationPushOffBanner
import com.qello.presentation.screen.main.notification.permission.rememberNotificationPermissionRequester
import kotlinx.coroutines.launch

@Composable
fun NotificationRoute(
    onBack: () -> Unit,
    onNavigate: (NotificationDestination) -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: NotificationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val notifications = viewModel.notifications.collectAsLazyPagingItems()
    val resources = LocalResources.current
    val permissionRequester = rememberNotificationPermissionRequester(onResult = viewModel::onPermissionResult)

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is NotificationSideEffect.ShowSnackbar -> launch {
                    showSnackbar(effect.message.asString(resources))
                }

                is NotificationSideEffect.NavigateTo -> onNavigate(effect.destination)

                NotificationSideEffect.RefreshNotifications -> notifications.refresh()

                NotificationSideEffect.RequestNotificationPermission -> permissionRequester.request()

                NotificationSideEffect.OpenNotificationSettings -> permissionRequester.openNotificationSettings()
            }
        }
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.onPermissionRecheck()
        onPauseOrDispose { }
    }

    NotificationScreen(
        uiState = uiState,
        notifications = notifications,
        onBack = onBack,
        onPushToggle = viewModel::onPushToggle,
        onUnreadOnlyToggle = viewModel::onUnreadOnlyToggle,
        onDeleteAllClick = viewModel::onDeleteAllClick,
        onDeleteDialogDismiss = viewModel::onDeleteDialogDismiss,
        onDeleteConfirm = viewModel::onDeleteConfirm,
        onNotificationClick = viewModel::onNotificationClick,
        onPermissionSheetSettingsClick = viewModel::onPermissionSheetSettingsClick,
        onPermissionSheetDismiss = viewModel::onPermissionSheetDismiss,
    )
}

@Composable
fun NotificationScreen(
    uiState: NotificationUiState,
    notifications: LazyPagingItems<NotificationItemUiModel>,
    onBack: () -> Unit,
    onPushToggle: (Boolean) -> Unit,
    onUnreadOnlyToggle: () -> Unit,
    onDeleteAllClick: () -> Unit,
    onDeleteDialogDismiss: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onNotificationClick: (NotificationItemUiModel) -> Unit,
    onPermissionSheetSettingsClick: () -> Unit,
    onPermissionSheetDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalDefault),
    ) {
        NotificationHeader(
            push = uiState.push,
            onBack = onBack,
            onPushToggle = onPushToggle,
        )

        if (uiState.push.isLoaded && !uiState.push.isOn) {
            NotificationPushOffBanner(
                modifier = Modifier.padding(
                    start = QelloTheme.spacing.spacing20,
                    end = QelloTheme.spacing.spacing20,
                    bottom = QelloTheme.spacing.spacing16,
                ),
            )
        }

        NotificationFilterRow(
            isUnreadOnly = uiState.isUnreadOnly,
            unreadCount = uiState.unreadCount,
            isDeleteEnabled = notifications.itemCount > 0 && !uiState.isDismissing,
            onUnreadOnlyToggle = onUnreadOnlyToggle,
            onDeleteAllClick = onDeleteAllClick,
        )

        NotificationListContent(
            notifications = notifications,
            isUnreadOnly = uiState.isUnreadOnly,
            onNotificationClick = onNotificationClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }

    if (uiState.isDeleteDialogVisible) {
        QelloDialog(
            title = stringResource(R.string.notification_delete_dialog_title),
            description = stringResource(R.string.notification_delete_dialog_description),
            dismissText = stringResource(R.string.notification_delete_dialog_cancel),
            onDismissClick = onDeleteDialogDismiss,
            confirmText = stringResource(R.string.notification_delete_dialog_confirm),
            onConfirmClick = onDeleteConfirm,
            dismissColors = solidButtonColors(
                container = QelloTheme.colors.imagefield.default,
                label = QelloTheme.colors.label.strong,
            ),
            confirmColors = solidButtonColors(
                container = QelloTheme.colors.status.destructive,
                label = QelloTheme.colors.label.strong,
            ),
        )
    }

    if (uiState.isPermissionSheetVisible) {
        QelloBottomSheet(onDismissRequest = onPermissionSheetDismiss) {
            NotificationPermissionSheetContent(
                onSettingsClick = onPermissionSheetSettingsClick,
                onLaterClick = onPermissionSheetDismiss,
            )
        }
    }
}

private fun solidButtonColors(container: Color, label: Color) = QelloStateThemeColors(
    container = QelloStateColors(default = container, hover = container, press = container),
    label = QelloStateColors(default = label, hover = label, press = label),
)
