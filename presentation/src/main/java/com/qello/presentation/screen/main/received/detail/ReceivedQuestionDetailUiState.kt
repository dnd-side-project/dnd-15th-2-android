package com.qello.presentation.screen.main.received.detail

import com.qello.domain.model.PostRecipientStatus
import com.qello.presentation.model.AnswerUiModel
import com.qello.presentation.model.InboxCardUiModel

/** 내 화면에만 임시로 보여주는 답변. */
data class PendingAnswerUiModel(
    val answerId: Long,
    val bodyText: String,
    /** 기기에 있는 첨부 사진. 공개 전에는 서버가 사진을 내려주지 않는다. */
    val photoUri: String? = null,
    /** 자동 확인이 끝날 때까지 공개되지 않았다. 검토 지연과 거절을 구분할 수 없으므로 결과를 단정하지 않는다. */
    val isDelayed: Boolean = false,
)

/** 답변에 첨부하려고 고른 사진. */
data class AnswerPhotoUiModel(
    val uri: String,
    /** 업로드 확인까지 끝나야 값이 생긴다. */
    val mediaId: Long? = null,
) {
    val isUploading: Boolean get() = mediaId == null
}

data class ReceivedQuestionDetailUiState(
    val card: InboxCardUiModel? = null,
    val answers: List<AnswerUiModel> = emptyList(),
    /** 접수됐지만 아직 공개를 확인하지 못한 내 답변. 답변 수에는 포함하지 않는다. */
    val pendingAnswer: PendingAnswerUiModel? = null,
    val isLoading: Boolean = false,
    val isSubmittingAnswer: Boolean = false,
    val answerPhoto: AnswerPhotoUiModel? = null,
) {
    /** 내 답변이 공개된 질문. 한 질문에는 한 번만 답할 수 있다. */
    val isAnswered: Boolean get() = card?.status == PostRecipientStatus.ANSWERED

    val isReviewingAnswer: Boolean get() = pendingAnswer?.isDelayed == false

    /** 공개가 늦어진 답변은 거절됐을 수 있고, 거절된 뒤에는 다시 답할 수 있으므로 막지 않는다. */
    val canWriteAnswer: Boolean get() = card != null && !isSubmittingAnswer && !isAnswered && !isReviewingAnswer
}
