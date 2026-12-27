package com.qello.presentation.screen.splash.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.qello.domain.model.AppUpdate
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.dialog.QelloDialog
import com.qello.presentation.designsystem.component.dialog.QelloDialogPanel
import com.qello.presentation.designsystem.component.dialog.QelloDialogPanelRow

/**
 * 업데이트 안내 다이얼로그.
 * @param onDismissClick 강제 업데이트면 [종료], 권장 업데이트면 [나중에]. 강제 업데이트는 뒤로가기와 바깥 탭으로 닫히지 않는다.
 */
@Composable
internal fun AppUpdateDialog(
    update: AppUpdate,
    onUpdateClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    QelloDialog(
        title = stringResource(
            if (update.isRequired) R.string.splash_update_required_title else R.string.splash_update_recommended_title,
        ),
        description = stringResource(
            if (update.isRequired) R.string.splash_update_required_description else R.string.splash_update_recommended_description,
        ),
        dismissText = stringResource(if (update.isRequired) R.string.splash_update_exit else R.string.splash_update_later),
        onDismissClick = onDismissClick,
        confirmText = stringResource(R.string.splash_update_confirm),
        onConfirmClick = onUpdateClick,
        onDismissRequest = if (update.isRequired) ({}) else onDismissClick,
    ) {
        QelloDialogPanel {
            QelloDialogPanelRow(
                label = stringResource(R.string.splash_update_current_version),
                value = update.currentVersion.toString(),
            )
            QelloDialogPanelRow(
                label = stringResource(R.string.splash_update_latest_version),
                value = update.latestVersion.toString(),
            )
        }
    }
}
