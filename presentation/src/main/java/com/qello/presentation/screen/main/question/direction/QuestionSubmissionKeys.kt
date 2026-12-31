package com.qello.presentation.screen.main.question.direction

import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 접수를 확인하지 못한 질문 전송의 멱등키를 기억한다.
 *
 * 서버가 접수했지만 응답만 받지 못했을 수 있다. 같은 내용은 같은 키로 보내야 서버가 새로 등록하지 않고
 * 기존 결과를 돌려준다. 방향 화면을 나갔다 와도 이어지도록 앱이 실행되는 동안 유지한다.
 */
@Singleton
class QuestionSubmissionKeys @Inject constructor() {
    private val unconfirmedKeys = ConcurrentHashMap<QuestionSubmission, String>()

    fun keyFor(submission: QuestionSubmission): String =
        unconfirmedKeys.getOrPut(submission) { UUID.randomUUID().toString() }

    /** 접수가 확인된 뒤 같은 내용을 보내면 새 질문이므로 키를 다시 쓰지 않는다. */
    fun onConfirmed(submission: QuestionSubmission) {
        unconfirmedKeys.remove(submission)
    }
}

/** 서버가 같은 요청인지 판단하는 데 쓰는 전송 내용. 같은 키로 내용이 다르면 서버가 거절한다. */
data class QuestionSubmission(
    val approvedQuestionId: Long,
    val schemeId: Long,
    val segmentKey: String,
    val bodyText: String?,
    val mediaIds: List<Long>,
)
