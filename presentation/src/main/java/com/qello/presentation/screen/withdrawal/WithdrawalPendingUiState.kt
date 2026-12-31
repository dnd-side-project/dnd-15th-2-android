package com.qello.presentation.screen.withdrawal

data class WithdrawalPendingUiState(
    /** 서버가 정한 삭제 예정 시각. 받지 못했으면 null이다. */
    val scheduledDeletionAt: String? = null,
    /** 삭제 예정 시각이 지나 철회할 수 없다. */
    val isExpired: Boolean = false,
    val isLoading: Boolean = false,
)
