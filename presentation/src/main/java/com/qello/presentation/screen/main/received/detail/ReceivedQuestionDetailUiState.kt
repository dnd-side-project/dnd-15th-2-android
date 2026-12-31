package com.qello.presentation.screen.main.received.detail

import com.qello.presentation.model.AnswerUiModel
import com.qello.presentation.model.InboxCardUiModel

/** 내 화면에만 임시로 보여주는 답변. */
data class PendingAnswerUiModel(
    val answerId: Long,
    val bodyText: String,
    /** 자동 확인이 끝날 때까지 공개되지 않았다. 검토 지연과 거절을 구분할 수 없으므로 결과를 단정하지 않는다. */
    val isDelayed: Boolean = false,
)

data class ReceivedQuestionDetailUiState(
    val card: InboxCardUiModel? = null,
    val answers: List<AnswerUiModel> = emptyList(),
    /** 접수됐지만 아직 공개를 확인하지 못한 내 답변. 답변 수에는 포함하지 않는다. */
    val pendingAnswer: PendingAnswerUiModel? = null,
    val isLoading: Boolean = false,
)
