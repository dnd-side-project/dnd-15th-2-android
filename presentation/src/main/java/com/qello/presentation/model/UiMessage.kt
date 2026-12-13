package com.qello.presentation.model

import android.content.res.Resources
import androidx.annotation.StringRes

/** 화면에 보여줄 문구. 서버가 보낸 문구([Text])와 앱 문자열([Resource])을 함께 다룬다. */
sealed interface UiMessage {
    data class Text(val value: String) : UiMessage

    data class Resource(@StringRes val id: Int, val args: List<Any> = emptyList()) : UiMessage
}

fun UiMessage.asString(resources: Resources): String = when (this) {
    is UiMessage.Text -> value
    is UiMessage.Resource -> resources.getString(id, *args.toTypedArray())
}
