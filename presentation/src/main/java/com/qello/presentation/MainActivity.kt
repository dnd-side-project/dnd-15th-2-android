package com.qello.presentation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.navigation.AppNavHost
import com.qello.presentation.navigation.deeplink.QelloDeepLinks
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val pendingDeepLink = MutableStateFlow<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLink.value = when {
            savedInstanceState != null -> savedInstanceState.getString(KEY_PENDING_DEEP_LINK)?.toUri()
            !intent.isLaunchedFromHistory() -> intent.deepLinkUri()
            else -> null
        }
        enableEdgeToEdge()
        setContent {
            QelloTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val deepLinkUri by pendingDeepLink.collectAsStateWithLifecycle()
                val deepLink = remember(deepLinkUri) { deepLinkUri?.let(QelloDeepLinks::resolve) }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                ) { innerPadding ->
                    AppNavHost(
                        pendingDeepLink = deepLink,
                        onDeepLinkHandled = { pendingDeepLink.value = null },
                        modifier = Modifier.padding(innerPadding),
                    ) { message ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.deepLinkUri()?.let { pendingDeepLink.value = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingDeepLink.value?.let { outState.putString(KEY_PENDING_DEEP_LINK, it.toString()) }
    }

    private fun Intent.isLaunchedFromHistory(): Boolean =
        (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0

    private fun Intent.deepLinkUri(): Uri? = data?.takeIf { QelloDeepLinks.resolve(this) != null }

    private companion object {
        const val KEY_PENDING_DEEP_LINK = "pending_deep_link"
    }
}
