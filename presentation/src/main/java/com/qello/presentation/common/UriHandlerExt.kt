package com.qello.presentation.common

import androidx.compose.ui.platform.UriHandler
import timber.log.Timber

/** 주소를 연다. 열 수 있는 앱이 없으면 앱을 멈추지 않고 로그만 남긴다. */
fun UriHandler.openUriOrLog(uri: String) {
    try {
        openUri(uri)
    } catch (e: IllegalArgumentException) {
        Timber.w(e, "주소를 열 수 없습니다: %s", uri)
    }
}
