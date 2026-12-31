package com.qello.presentation.screen.main.question.compose

import com.qello.domain.model.RecommendedQuestion

data class QuestionComposeUiState(
    val questions: List<RecommendedQuestion> = emptyList(),
    val isLoadingQuestions: Boolean = false,
    val photoUri: String? = null,
    val content: String = "",
    val isUploadingPhoto: Boolean = false,
    val uploadedMediaId: Long? = null,
) {
    /** 고른 사진이 있으면 업로드 확인까지 끝나야 하고, 없으면 글이 있어야 다음 단계로 갈 수 있다. */
    val canProceed: Boolean
        get() = if (photoUri != null) uploadedMediaId != null else content.isNotBlank()
}
