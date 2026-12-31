package com.qello.presentation.mapper

import com.qello.domain.result.AppError

private const val CODE_INVALID_STATUS_TRANSITION = "ACC-DOM-004"
private const val STATUS_UNAUTHORIZED = 401

/**
 * 삭제 예정 시각이 지나 더는 철회할 수 없는 에러.
 * 서버가 아직 삭제하지 않았으면 상태 전환을 거절하고, 삭제했으면 기기 인증이 폐기돼 401을 준다.
 */
fun AppError.isWithdrawalExpired(): Boolean =
    this is AppError.Server && (status == STATUS_UNAUTHORIZED || code == CODE_INVALID_STATUS_TRANSITION)
