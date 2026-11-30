package com.qello.presentation.navigation.deeplink

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.withBackStack
import com.qello.presentation.navigation.main.MainNavKey
import kotlinx.serialization.serializer

/** 앱이 받는 딥링크 주소와, 각 주소를 열 화면 백스택으로 바꾸는 규칙을 모아 둔다. */
object QelloDeepLinks {
    /** 푸시 알림을 탭했을 때도 이 주소로 들어온다. */
    const val NOTIFICATION_INBOX = "qello://notifications"

    val matchers: List<DeepLinkMatcher<*, *>> = listOf(
        UriDeepLinkMatcher(
            uriPattern = DeepLinkUri(NOTIFICATION_INBOX),
            serializer = serializer<MainNavKey.Notification>(),
        ).withBackStack { match -> listOf(MainNavKey.Main, match.key) },
    )

    fun resolve(uri: Uri): List<NavKey>? = resolve(Intent(Intent.ACTION_VIEW, uri))

    fun resolve(intent: Intent): List<NavKey>? {
        if (intent.data == null) return null

        val request = DeepLinkRequest(intent = intent)
        val matchResult = matchers.mapNotNull { it.match(request) }.maxOrNull()

        return when (matchResult) {
            null -> null
            is BackStackMatchResult<*, *> -> matchResult.backStack.filterIsInstance<NavKey>()
            else -> (matchResult.key as? NavKey)?.let(::listOf)
        }?.takeIf { it.isNotEmpty() }
    }
}
