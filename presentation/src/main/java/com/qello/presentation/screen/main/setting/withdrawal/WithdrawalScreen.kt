package com.qello.presentation.screen.main.setting.withdrawal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloLargeButton
import com.qello.presentation.designsystem.component.dialog.QelloDialog
import com.qello.presentation.designsystem.component.loading.QelloLoadingOverlay
import com.qello.presentation.designsystem.component.selection.QelloCheckBox
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.model.asString
import com.qello.presentation.screen.main.setting.component.SettingCard
import com.qello.presentation.screen.main.setting.component.SettingSubScreenHeader

/** 안내 하나의 제목과 설명. 좁은 화면에서도 각각 한 줄에 들어오게 짧게 쓴다. */
private val NOTICES = listOf(
    R.string.withdrawal_notice_restricted_title to R.string.withdrawal_notice_restricted_description,
    R.string.withdrawal_notice_deleted_title to R.string.withdrawal_notice_deleted_description,
    R.string.withdrawal_notice_cancel_title to R.string.withdrawal_notice_cancel_description,
    R.string.withdrawal_notice_keep_app_title to R.string.withdrawal_notice_keep_app_description,
    R.string.withdrawal_notice_answers_title to R.string.withdrawal_notice_answers_description,
)

@Composable
fun WithdrawalScreen(
    onBack: () -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: WithdrawalViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is WithdrawalSideEffect.ShowSnackbar -> showSnackbar(effect.message.asString(resources))
            }
        }
    }

    WithdrawalContent(
        uiState = uiState,
        onBack = onBack,
        onNoticeConfirmedChange = viewModel::onNoticeConfirmedChange,
        onWithdrawConfirm = viewModel::onWithdrawConfirm,
    )
}

@Composable
private fun WithdrawalContent(
    uiState: WithdrawalUiState,
    onBack: () -> Unit,
    onNoticeConfirmedChange: (Boolean) -> Unit,
    onWithdrawConfirm: () -> Unit,
) {
    var showConfirmDialog by rememberSaveable { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QelloTheme.colors.background.normalStrong),
        ) {
            SettingSubScreenHeader(title = stringResource(R.string.withdrawal_title), onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = QelloTheme.spacing.spacing20)
                    .padding(top = QelloTheme.spacing.spacing36, bottom = QelloTheme.spacing.spacing24),
            ) {
                QelloText(
                    text = stringResource(R.string.withdrawal_heading),
                    style = QelloTheme.typography.heading2,
                    color = QelloTheme.colors.label.strong,
                )

                QelloSpacer(QelloTheme.spacing.spacing20)

                Column(verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing8)) {
                    NOTICES.forEach { (titleRes, descriptionRes) ->
                        WithdrawalNoticeCard(
                            title = stringResource(titleRes),
                            description = stringResource(descriptionRes),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = uiState.isNoticeConfirmed,
                        interactionSource = null,
                        indication = null,
                        enabled = !uiState.isLoading,
                        role = Role.Checkbox,
                        onValueChange = onNoticeConfirmedChange,
                    )
                    .padding(
                        horizontal = QelloTheme.spacing.spacing20,
                        vertical = QelloTheme.spacing.spacing16,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing12),
            ) {
                QelloCheckBox(checked = uiState.isNoticeConfirmed)

                QelloText(
                    text = stringResource(R.string.withdrawal_notice_confirm),
                    style = QelloTheme.typography.body2,
                    color = QelloTheme.colors.label.normal1,
                )
            }

            QelloLargeButton(
                text = stringResource(R.string.withdrawal_submit),
                enabled = uiState.canWithdraw,
                onClick = { showConfirmDialog = true },
                modifier = Modifier
                    .padding(horizontal = QelloTheme.spacing.spacing20)
                    .padding(bottom = QelloTheme.spacing.spacing20),
            )
        }

        if (uiState.isLoading) {
            QelloLoadingOverlay()
        }
    }

    if (showConfirmDialog) {
        QelloDialog(
            title = stringResource(R.string.withdrawal_dialog_title),
            description = stringResource(R.string.withdrawal_dialog_description),
            dismissText = stringResource(R.string.withdrawal_dialog_dismiss),
            onDismissClick = { showConfirmDialog = false },
            confirmText = stringResource(R.string.withdrawal_submit),
            onConfirmClick = {
                showConfirmDialog = false
                onWithdrawConfirm()
            },
        )
    }
}

@Composable
private fun WithdrawalNoticeCard(
    title: String,
    description: String,
) {
    SettingCard {
        Column(
            modifier = Modifier.padding(QelloTheme.spacing.spacing16),
            verticalArrangement = Arrangement.spacedBy(QelloTheme.spacing.spacing4),
        ) {
            QelloText(
                text = title,
                style = QelloTheme.typography.body1,
                color = QelloTheme.colors.label.strong,
            )

            QelloText(
                text = description,
                style = QelloTheme.typography.caption1,
                color = QelloTheme.colors.label.neutral,
            )
        }
    }
}
