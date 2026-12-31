package com.qello.domain.model

data class UserAccount(
    val installationId: String?,
    val userId: String?,
    val nickname: String?,
    /** 탈퇴 유예 중일 때만 값이 있다. */
    val withdrawal: Withdrawal? = null,
)
