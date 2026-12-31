package com.qello.presentation.screen.withdrawal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.designsystem.component.button.QelloLargeButton
import com.qello.presentation.designsystem.component.loading.QelloLoadingOverlay
import com.qello.presentation.designsystem.component.spacer.QelloSpacer
import com.qello.presentation.designsystem.component.text.QelloText
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.mapper.toDateTimeLabel
import com.qello.presentation.model.asString

@Composable
fun WithdrawalPendingScreen(
    onNavigateToLogin: () -> Unit,
    showSnackbar: suspend (message: String) -> Unit,
    viewModel: WithdrawalPendingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is WithdrawalPendingSideEffect.ShowSnackbar -> showSnackbar(effect.message.asString(resources))
                WithdrawalPendingSideEffect.NavigateToLogin -> onNavigateToLogin()
            }
        }
    }

    if (uiState.isExpired) {
        WithdrawalPendingContent(
            title = stringResource(R.string.withdrawal_expired_title),
            description = stringResource(R.string.withdrawal_expired_description),
            buttonText = stringResource(R.string.withdrawal_expired_confirm),
            onButtonClick = viewModel::onExpiredConfirmClick,
            isLoading = false,
        )
    } else {
        val deletionLabel = uiState.scheduledDeletionAt?.toDateTimeLabel().orEmpty()
        WithdrawalPendingContent(
            title = stringResource(R.string.withdrawal_pending_title),
            description = if (deletionLabel.isEmpty()) {
                stringResource(R.string.withdrawal_pending_description_unknown)
            } else {
                stringResource(R.string.withdrawal_pending_description, deletionLabel)
            },
            buttonText = stringResource(R.string.withdrawal_cancel),
            onButtonClick = viewModel::onCancelWithdrawalClick,
            isLoading = uiState.isLoading,
        )
    }
}

@Composable
private fun WithdrawalPendingContent(
    title: String,
    description: String,
    buttonText: String,
    onButtonClick: () -> Unit,
    isLoading: Boolean,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(QelloTheme.colors.background.normalStrong)
                .padding(QelloTheme.spacing.spacing20),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                QelloText(
                    text = title,
                    style = QelloTheme.typography.heading2.copy(textAlign = TextAlign.Center),
                    color = QelloTheme.colors.label.strong,
                )

                QelloSpacer(QelloTheme.spacing.spacing12)

                QelloText(
                    text = description,
                    style = QelloTheme.typography.body2.copy(textAlign = TextAlign.Center),
                    color = QelloTheme.colors.label.neutral,
                )
            }

            QelloLargeButton(text = buttonText, enabled = !isLoading, onClick = onButtonClick)
        }

        if (isLoading) {
            QelloLoadingOverlay()
        }
    }
}
