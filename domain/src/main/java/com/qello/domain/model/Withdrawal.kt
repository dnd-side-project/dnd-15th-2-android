package com.qello.domain.model

/** 탈퇴를 요청하고 계정 삭제를 기다리는 상태. 삭제 전까지 같은 기기에서 철회할 수 있다. */
data class Withdrawal(
    /** 서버가 정한 삭제 예정 시각. 탈퇴 요청의 응답을 받지 못했으면 null이다. */
    val scheduledDeletionAt: String?,
)
