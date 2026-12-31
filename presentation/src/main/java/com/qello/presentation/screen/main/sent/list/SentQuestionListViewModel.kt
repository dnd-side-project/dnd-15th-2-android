package com.qello.presentation.screen.main.sent.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qello.domain.model.SentPostCard
import com.qello.domain.model.SentPostCursor
import com.qello.domain.repository.DirectionRepository
import com.qello.domain.repository.SentPostRepository
import com.qello.domain.result.AppResult
import com.qello.domain.result.asResult
import com.qello.presentation.mapper.toUiMessage
import com.qello.presentation.mapper.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SentQuestionListViewModel @Inject constructor(
    private val sentPostRepository: SentPostRepository,
    directionRepository: DirectionRepository,
) : ViewModel() {
    private val cards = MutableStateFlow(emptyList<SentPostCard>())
    private val answeredOnly = MutableStateFlow(false)
    private val isLoading = MutableStateFlow(false)
    private val isLoadingMore = MutableStateFlow(false)

    private var nextCursor: SentPostCursor? = null
    private var endReached = false

    val uiState: StateFlow<SentQuestionListUiState> = combine(
        cards,
        answeredOnly,
        isLoading,
        isLoadingMore,
    ) { cards, answeredOnly, isLoading, isLoadingMore ->
        SentQuestionListUiState(
            cards = cards.map { it.toUiModel() },
            answeredOnly = answeredOnly,
            isLoading = isLoading,
            isLoadingMore = isLoadingMore,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SentQuestionListUiState(),
    )

    private val _sideEffect = Channel<SentQuestionListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<SentQuestionListSideEffect> = _sideEffect.receiveAsFlow()

    init {
        load()
        directionRepository.answersReadPostIds
            .onEach { refreshReadCard(it) }
            .launchIn(viewModelScope)
    }

    fun onAnsweredOnlyToggled() {
        answeredOnly.value = !answeredOnly.value
    }

    fun loadMore() {
        if (isLoading.value || isLoadingMore.value || endReached) return
        val cursor = nextCursor ?: return

        suspend { sentPostRepository.getSentPosts(cursor = cursor) }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoadingMore.value = true

                    is AppResult.Success -> {
                        isLoadingMore.value = false
                        nextCursor = result.data.nextCursor
                        endReached = result.data.nextCursor == null
                        cards.value = cards.value + result.data.cards
                    }

                    is AppResult.Error -> {
                        isLoadingMore.value = false
                        _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    /** 답변을 읽은 질문의 카드만 바꿔서 이미 불러온 페이지와 스크롤 위치를 유지한다. */
    private suspend fun refreshReadCard(postId: Long) {
        if (cards.value.none { it.postId == postId }) return

        // 읽은 뒤 도착한 답변이 있을 수 있어 서버 값을 쓴다. 조회에 실패하면 읽은 배지만 없앤다.
        val latest = try {
            sentPostRepository.getSentPostDetail(postId).card
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        cards.value = cards.value.map { card ->
            if (card.postId == postId) latest ?: card.copy(unreadAnswerCount = 0) else card
        }
    }

    private fun load() {
        suspend { sentPostRepository.getSentPosts() }
            .asFlow()
            .asResult()
            .onEach { result ->
                when (result) {
                    AppResult.Loading -> isLoading.value = true

                    is AppResult.Success -> {
                        isLoading.value = false
                        nextCursor = result.data.nextCursor
                        endReached = result.data.nextCursor == null
                        cards.value = result.data.cards
                    }

                    is AppResult.Error -> {
                        isLoading.value = false
                        _sideEffect.send(SentQuestionListSideEffect.ShowSnackbar(result.error.toUiMessage()))
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
