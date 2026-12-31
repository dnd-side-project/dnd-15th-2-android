package com.qello.presentation.screen.splash

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.R
import com.qello.presentation.common.openUriOrLog
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.screen.splash.component.AppUpdateDialog
import com.qello.presentation.screen.splash.component.NoticeDialog
import com.qello.presentation.screen.splash.component.SplashLoadError

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToMain: () -> Unit,
    onNavigateToWithdrawalPending: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SplashViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val activity = LocalActivity.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collect { sideEffect ->
            when (sideEffect) {
                SplashSideEffect.NavigateToLogin -> onNavigateToLogin()
                SplashSideEffect.NavigateToMain -> onNavigateToMain()
                SplashSideEffect.NavigateToWithdrawalPending -> onNavigateToWithdrawalPending()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QelloTheme.colors.background.normalDefault),
        contentAlignment = Alignment.Center
    ) {
        Image(
            modifier = Modifier.size(QelloTheme.iconSize.size80),
            painter = painterResource(R.drawable.img_logo),
            contentDescription = null,
        )

        if (uiState == SplashUiState.LoadFailed) {
            SplashLoadError(
                onRetryClick = viewModel::onRetryClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = QelloTheme.spacing.spacing20)
                    .padding(bottom = 120.dp),
            )
        }
    }

    when (val state = uiState) {
        SplashUiState.Loading, SplashUiState.LoadFailed -> Unit

        is SplashUiState.Update -> AppUpdateDialog(
            update = state.update,
            onUpdateClick = { uriHandler.openUriOrLog(state.update.storeUrl) },
            onDismissClick = {
                if (state.update.isRequired) activity?.finish() else viewModel.onUpdateLaterClick()
            },
        )

        is SplashUiState.NoticePopup -> key(state.notice.id) {
            NoticeDialog(
                notice = state.notice,
                onLinkClick = { state.notice.linkUrl?.let(uriHandler::openUriOrLog) },
                onHideClick = { viewModel.onNoticeHideClick(state.notice.id) },
                onCloseClick = { viewModel.onNoticeCloseClick(state.notice.id) },
            )
        }
    }
}
