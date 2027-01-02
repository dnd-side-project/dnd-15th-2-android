package com.qello.presentation.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.qello.presentation.R
import com.qello.presentation.common.openUriOrLog
import com.qello.presentation.navigation.login.LoginNavKey
import com.qello.presentation.navigation.login.loginEntries
import com.qello.presentation.navigation.main.MainNavKey
import com.qello.presentation.navigation.main.mainEntries
import com.qello.presentation.screen.splash.SplashScreen
import com.qello.presentation.screen.splash.component.AppUpdateDialog
import com.qello.presentation.screen.withdrawal.WithdrawalPendingScreen
import kotlinx.coroutines.launch

private val TOP_LEVEL_KEYS: Set<NavKey> = setOf(
    AppNavKey.Splash,
    AppNavKey.WithdrawalPending,
    LoginNavKey.Login,
    MainNavKey.Main,
    MainNavKey.ReceivedQuestionList,
    MainNavKey.SentQuestionList,
)

@Composable
fun AppNavHost(
    pendingDeepLink: List<NavKey>?,
    onDeepLinkHandled: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppViewModel = hiltViewModel(),
    showSnackbar: suspend (message: String) -> Unit,
) {
    val navigationState = rememberNavigationState(
        startKey = AppNavKey.Splash,
        topLevelKeys = TOP_LEVEL_KEYS,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val account by viewModel.account.collectAsStateWithLifecycle()
    val requiredUpdate by viewModel.requiredUpdate.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val activity = LocalActivity.current
    val resources = LocalResources.current
    val coroutineScope = rememberCoroutineScope()

    // 딥링크는 스플래시가 로그인 여부를 정한 뒤에 적용한다.
    LaunchedEffect(pendingDeepLink, navigationState.currentTopLevelKey) {
        val backStack = pendingDeepLink ?: return@LaunchedEffect
        when (navigationState.currentTopLevelKey) {
            AppNavKey.Splash -> Unit
            LoginNavKey.Login, AppNavKey.WithdrawalPending -> onDeepLinkHandled()
            else -> {
                navigator.applyBackStack(backStack)
                onDeepLinkHandled()
            }
        }
    }

    LaunchedEffect(account, navigationState.currentTopLevelKey) {
        val destination = account?.let { withdrawalRedirect(navigationState.currentTopLevelKey, it) }
            ?: return@LaunchedEffect
        navigator.resetTo(destination)
        if (destination == MainNavKey.Main) {
            // 화면이 바뀌면 이 effect는 취소되므로 안내는 따로 띄운다
            coroutineScope.launch { showSnackbar(resources.getString(R.string.withdrawal_cancel_success)) }
        }
    }

    val entryProvider = entryProvider {
        entry<AppNavKey.Splash> {
            SplashScreen(
                onNavigateToLogin = { navigator.resetTo(LoginNavKey.Login) },
                onNavigateToMain = { navigator.resetTo(MainNavKey.Main) },
                onNavigateToWithdrawalPending = { navigator.resetTo(AppNavKey.WithdrawalPending) },
            )
        }

        entry<AppNavKey.WithdrawalPending> {
            WithdrawalPendingScreen(
                onNavigateToLogin = { navigator.resetTo(LoginNavKey.Login) },
                showSnackbar = showSnackbar,
            )
        }

        loginEntries(navigator = navigator, showSnackbar = showSnackbar)

        mainEntries(navigator = navigator, showSnackbar = showSnackbar)
    }

    NavDisplay(
        entries = navigationState.toEntries(entryProvider),
        onBack = { navigator.goBack() },
        modifier = modifier,
        transitionSpec = { fadeIn(animationSpec = tween(300)) togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith fadeOut(animationSpec = tween(300)) },
    )

    // 스플래시는 버전을 직접 확인해 안내하므로 겹쳐 띄우지 않는다.
    requiredUpdate?.takeIf { navigationState.currentTopLevelKey != AppNavKey.Splash }?.let { update ->
        AppUpdateDialog(
            update = update,
            onUpdateClick = { uriHandler.openUriOrLog(update.storeUrl) },
            onDismissClick = { activity?.finish() },
        )
    }
}
