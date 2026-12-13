package com.qello.presentation.mapper

import com.qello.domain.result.AppError
import com.qello.domain.validation.NicknameError
import com.qello.domain.validation.NicknameValidator
import com.qello.presentation.R
import com.qello.presentation.model.UiMessage

private const val FIELD_NICKNAME = "nickname"

/** 서버가 닉네임 값을 문제로 지목한 에러. 스낵바 대신 닉네임 입력란에 보여준다. */
fun AppError.isNicknameError(): Boolean = this is AppError.Server && field == FIELD_NICKNAME

fun NicknameError.toUiMessage(): UiMessage = when (this) {
    NicknameError.BLANK -> UiMessage.Resource(R.string.nickname_error_blank)
    NicknameError.OUT_OF_LENGTH -> UiMessage.Resource(
        id = R.string.nickname_error_out_of_length,
        args = listOf(NicknameValidator.MIN_LENGTH, NicknameValidator.MAX_LENGTH),
    )
}
