package com.qello.presentation.screen.main.sent.list

import com.qello.presentation.model.SentPostCardUiModel

data class SentQuestionListUiState(
    val cards: List<SentPostCardUiModel> = emptyList(),
    val answeredOnly: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    /** 불러올 질문이 더 없다. 이때 [cards]가 비어 있어야 정말로 보여줄 질문이 없는 것이다. */
    val isEndReached: Boolean = false,
    /** 조회에 실패해 멈췄다. 다시 시도하기 전까지 자동으로 요청하지 않는다. */
    val isLoadFailed: Boolean = false,
)
