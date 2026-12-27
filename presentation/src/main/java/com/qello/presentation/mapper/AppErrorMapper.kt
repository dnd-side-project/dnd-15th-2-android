package com.qello.presentation.mapper

import com.qello.domain.result.AppError
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage

/** 서버가 보낸 메시지를 그대로 쓴다. 메시지가 없거나 서버 응답을 받지 못한 경우에만 앱 문구를 쓴다. */
fun AppError.toUiMessage(): UiMessage = when (this) {
    is AppError.Server -> message?.takeIf { it.isNotBlank() }?.let { UiMessage.Text(it) }
        ?: UiMessage.Resource(R.string.error_request_failed)

    is AppError.Network -> UiMessage.Resource(R.string.error_network)

    is AppError.InvalidResponse -> UiMessage.Resource(R.string.error_request_failed)

    is AppError.Local -> UiMessage.Resource(R.string.error_request_failed)
}
