package com.qello.presentation

import android.content.Intent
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.qello.presentation.designsystem.theme.QelloTheme
import com.qello.presentation.navigation.AppNavHost
import com.qello.presentation.navigation.deeplink.QelloDeepLinks
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val pendingDeepLink = MutableStateFlow<List<NavKey>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && !intent.isLaunchedFromHistory()) {
            pendingDeepLink.value = QelloDeepLinks.resolve(intent)
        }
        enableEdgeToEdge()
        setContent {
            QelloTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val deepLink by pendingDeepLink.collectAsStateWithLifecycle()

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
        QelloDeepLinks.resolve(intent)?.let { pendingDeepLink.value = it }
    }

    private fun Intent.isLaunchedFromHistory(): Boolean =
        (flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
}
